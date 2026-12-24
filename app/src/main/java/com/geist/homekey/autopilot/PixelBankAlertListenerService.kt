package com.geist.homekey.autopilot

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.geist.homekey.data.BudgetTransactionEntity
import com.geist.homekey.data.HomeKeyDatabase
import com.geist.homekey.domain.TransactionClassifier
import com.geist.homekey.widget.HomeKeyWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.util.Locale
import java.util.UUID

class PixelBankAlertListenerService : NotificationListenerService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null || sbn.isOngoing) return
        val pkg = sbn.packageName.orEmpty()
        if (!isSupportedFinancialPackage(pkg)) return

        val extras = sbn.notification?.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty().trim()
        val text = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.takeIf { it.isNotBlank() }
            ?: extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty().trim()

        val parsed = parseNotificationPayload(pkg, title, text, sbn.postTime) ?: return

        scope.launch {
            runCatching {
                val dao = HomeKeyDatabase.getInstance(applicationContext).dao()
                if (dao.getSettingValue("pixelBankAlertCaptureEnabled") == "false") return@launch
                val diamondOnly = dao.getSettingValue("diamondOnlyMode") != "false"
                if (diamondOnly) {
                    val diamondAccounts = dao.getAllFinancialAccounts()
                        .filter { it.includeInBudgetAndCash && it.isDiamondAccount() }
                    val diamondMasks = diamondAccounts.mapNotNull { it.maskLast4.takeIf { m -> m.length >= 3 } }
                    val combinedLower = "$pkg $title $text".lowercase(Locale.US)
                    val matchesDiamond = combinedLower.contains("diamond") ||
                        diamondMasks.any { mask -> combinedLower.contains(mask.lowercase(Locale.US)) }
                    if (!matchesDiamond) return@launch
                }
                val existingIds = dao.getAllExternalTransactionSyncIds().toSet()
                if (parsed.externalSyncId in existingIds) return@launch

                dao.upsertTransaction(parsed)
                HomeKeyWidgetProvider.refreshAllWidgets(applicationContext)
                SetAsideReminderScheduler.evaluateAndNotifySmartGuardrails(applicationContext)
            }
        }
    }

    companion object {
        private val dollarRegex = Regex("""\$\s*([0-9]{1,3}(?:,[0-9]{3})*(?:\.[0-9]{2}))""")
        private val merchantPrepositionRegex =
            Regex("""(?:at|with|to|from)\s+([A-Za-z0-9*'&.\- ]{2,34})""", RegexOption.IGNORE_CASE)

        private val supportedBankPackages = setOf(
            "com.google.android.apps.walletnfcrel", // Google Wallet on Pixel 10 Pro XL
            "com.google.android.apps.nbu.paisa.user", // Google Pay
            "org.diamondcu.mobile",
            "com.diamondcu.mobile",
            "com.chase.sig.android",
            "com.konylabs.capitalone",
            "com.infonow.bofa",
            "com.wf.wellsfargomobile",
            "com.americanexpress.android.acctsvcs.us",
            "com.citi.citimobile",
            "com.discoverfinancial.mobile",
            "com.ally.MobileBanking",
            "com.sofi.mobile",
            "com.usaa.mobile.android.usaa",
            "com.navyfederal.android",
            "com.pnc.ecommerce.mobile",
            "com.tdbank",
            "com.venmo",
            "com.squareup.cash",
            "com.paypal.android.p2pmobile",
        )

        private val ignoredNoisePhrases = listOf(
            "verification code",
            "security code",
            "one-time passcode",
            "statement is ready",
            "statement available",
            "credit score",
            "bill is due",
            "payment due",
            "minimum payment due",
        )

        fun isSupportedFinancialPackage(pkg: String): Boolean {
            if (pkg in supportedBankPackages) return true
            val lower = pkg.lowercase(Locale.US)
            return lower.contains("diamond") || lower.contains("bank") || lower.contains("creditunion") || lower.contains("fcu")
        }

        fun parseNotificationPayload(
            pkg: String,
            title: String,
            body: String,
            postTimeMillis: Long = System.currentTimeMillis(),
        ): BudgetTransactionEntity? {
            val combined = "$title $body".trim()
            if (combined.isBlank()) return null
            val lower = combined.lowercase(Locale.US)
            if (ignoredNoisePhrases.any { lower.contains(it) }) return null

            val amtStr = dollarRegex.find(combined)?.groupValues?.getOrNull(1)?.replace(",", "") ?: return null
            val amount = amtStr.toDoubleOrNull() ?: return null
            if (amount <= 0.0) return null

            val isIncome = lower.contains("direct deposit") ||
                lower.contains("payroll") ||
                lower.contains("paid you") ||
                lower.contains("received $") ||
                lower.contains("deposit of $")

            // Google Wallet puts Merchant right in the notification title ("Trader Joe's" / "$48.72 with Visa ••7742")
            val rawMerchant = when {
                pkg.contains("wallet") && title.isNotBlank() && !title.contains("$") -> title
                else -> merchantPrepositionRegex.find(combined)?.groupValues?.getOrNull(1)?.trim()
                    ?.substringBefore(" on ")
                    ?.substringBefore(" was ")
                    ?.substringBefore(" with card")
                    ?: title.ifBlank { "Card Alert" }
            }

            val dateIso = Instant.ofEpochMilli(if (postTimeMillis > 0) postTimeMillis else System.currentTimeMillis())
                .atZone(ZoneId.systemDefault())
                .toLocalDate()
                .toString()

            val classified = TransactionClassifier.classify(
                rawDescription = rawMerchant,
                signedAmount = if (isIncome) amount else -amount,
                accountType = if (isIncome) "CHECKING" else "CREDIT_CARD",
            )
            if (classified.type == "IGNORE_TRANSFER") return null

            val syncId = TransactionClassifier.buildDedupeSyncId(
                accountKey = "notif_$pkg",
                dateIso = dateIso,
                amountAbs = amount,
                rawTitle = classified.cleanTitle,
            )

            return BudgetTransactionEntity(
                id = "tx_${UUID.randomUUID()}",
                dateIso = dateIso,
                monthKey = dateIso.take(7),
                type = classified.type,
                categoryId = classified.categoryId,
                title = classified.cleanTitle,
                amount = amount,
                note = if (pkg.contains("wallet")) "Pixel Google Wallet tap-to-pay" else "Pixel bank push alert",
                merchantRaw = combined.take(120),
                sourceChannel = "PIXEL_NOTIFICATION",
                externalSyncId = syncId,
                pendingCloudSync = true,
                updatedAt = System.currentTimeMillis(),
            )
        }

        fun isNotificationAccessGranted(context: Context): Boolean {
            val enabled = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners"
            ).orEmpty()
            val myComponent = ComponentName(context, PixelBankAlertListenerService::class.java).flattenToString()
            return enabled.contains(myComponent)
        }

        fun openNotificationAccessSettings(context: Context) {
            val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }
}
