package com.geist.homekey.autopilot

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.geist.homekey.MainActivity
import com.geist.homekey.data.AppSettingEntity
import com.geist.homekey.data.HomeKeyDatabase
import com.geist.homekey.data.SeedData
import com.geist.homekey.domain.CashFlowIntelligenceV3Engine
import com.geist.homekey.domain.HomeBuyerPowerTools
import com.geist.homekey.domain.HomeKeyPowerPlusEngine
import com.geist.homekey.ui.theme.MoneyFormat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

object SetAsideReminderScheduler {

    const val ACTION_FIRE_REMINDER = "com.geist.homekey.ACTION_SET_ASIDE_REMINDER"
    const val CHANNEL_ID = "homekey_set_aside_alerts"
    const val GUARDRAIL_CHANNEL_ID = "homekey_guardrail_alerts"
    private const val REQUEST_CODE = 42019
    private const val NOTIFICATION_ID = 42020
    private const val NOTIFICATION_ID_DUP = 42025
    private const val NOTIFICATION_ID_CUSHION = 42026

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Home Goal Set-Aside Reminders",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Scheduled reminders to set money aside for your home savings goal"
            }
            val guardrailChannel = NotificationChannel(
                GUARDRAIL_CHANNEL_ID,
                "Smart Spend & Cushion Guardrails",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Opt-in alerts for 48-hour duplicate charges and 5-day low-cushion bill warnings"
            }
            mgr.createNotificationChannel(channel)
            mgr.createNotificationChannel(guardrailChannel)
        }
    }

    /**
     * Computes the next trigger epoch millis for:
     * - "PAYDAY"  -> 1st & 15th of the month
     * - "WEEKLY"  -> Every Friday
     * - "MONTHLY" -> 1st of the month
     */
    fun computeNextTriggerMillis(
        frequency: String,
        hourOfDay: Int,
        now: LocalDateTime = LocalDateTime.now(),
    ): Long {
        val safeHour = hourOfDay.coerceIn(6, 22)
        val nextDateTime = when (frequency.uppercase()) {
            "WEEKLY" -> {
                val thisFriday = now.with(TemporalAdjusters.nextOrSame(DayOfWeek.FRIDAY))
                    .withHour(safeHour).withMinute(0).withSecond(0).withNano(0)
                if (thisFriday.isAfter(now.plusMinutes(1))) thisFriday
                else thisFriday.plusWeeks(1)
            }
            "MONTHLY" -> {
                val firstThisMonth = now.withDayOfMonth(1)
                    .withHour(safeHour).withMinute(0).withSecond(0).withNano(0)
                if (firstThisMonth.isAfter(now.plusMinutes(1))) firstThisMonth
                else firstThisMonth.plusMonths(1).withDayOfMonth(1)
            }
            else -> { // "PAYDAY" (1st & 15th)
                val first = now.withDayOfMonth(1).withHour(safeHour).withMinute(0).withSecond(0).withNano(0)
                val fifteenth = now.withDayOfMonth(15).withHour(safeHour).withMinute(0).withSecond(0).withNano(0)
                val nextFirst = now.plusMonths(1).withDayOfMonth(1).withHour(safeHour).withMinute(0).withSecond(0).withNano(0)
                when {
                    first.isAfter(now.plusMinutes(1)) -> first
                    fifteenth.isAfter(now.plusMinutes(1)) -> fifteenth
                    else -> nextFirst
                }
            }
        }
        return nextDateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }

    fun scheduleOrCancel(
        context: Context,
        enabled: Boolean,
        frequency: String,
        hourOfDay: Int,
    ): Long? {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, SetAsideReminderReceiver::class.java).apply {
            action = ACTION_FIRE_REMINDER
        }
        val pi = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        if (!enabled) {
            alarmManager.cancel(pi)
            return null
        }
        ensureChannel(context)
        val triggerAt = computeNextTriggerMillis(frequency, hourOfDay)
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        return triggerAt
    }

    suspend fun evaluateAndNotifySmartGuardrails(
        context: Context,
        forceTestPreview: Boolean = false,
    ): Int {
        if (!hasNotificationPermission(context)) return 0
        ensureChannel(context)

        val dao = HomeKeyDatabase.getInstance(context).dao()
        val settings = dao.getAllSettings().associate { it.key to it.value }
        val dupEnabled = settings["guardrailDuplicateAlertEnabled"] != "false"
        val cushionEnabled = settings["guardrailLowCushionAlertEnabled"] != "false"
        if (!dupEnabled && !cushionEnabled && !forceTestPreview) return 0

        val privacyBlur = settings["privacyBlurEnabled"] == "true"
        val diamondOnly = settings["diamondOnlyMode"] != "false"
        val accounts = dao.getAllFinancialAccounts()
        val scope = HomeBuyerPowerTools.evaluateDiamondScope(accounts, diamondOnly)
        val eligibleTxs = HomeBuyerPowerTools.filterEligibleTransactions(
            transactions = dao.getAllTransactions(),
            allAccounts = accounts,
            diamondOnlyMode = diamondOnly,
        )
        val today = LocalDate.now()
        var postedCount = 0

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openAppPi = PendingIntent.getActivity(
            context,
            REQUEST_CODE + 5,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        if (dupEnabled && eligibleTxs.isNotEmpty()) {
            val watchdog = CashFlowIntelligenceV3Engine.analyzeWatchdogAndVelocity(
                selectedMonthKey = YearMonth.from(today).toString(),
                allEligibleTransactions = eligibleTxs,
                monthlyBudgetLimitTotal = 0.0,
                today = today,
            )
            val topDup = watchdog.duplicateAlerts.firstOrNull()
            if (topDup != null) {
                val dupKey = "${topDup.firstTxId}|${topDup.secondTxId}"
                if (forceTestPreview || dupKey != settings["lastAlertedDuplicateKey"]) {
                    dao.upsertSetting(AppSettingEntity("lastAlertedDuplicateKey", dupKey))
                    val body = if (privacyBlur) {
                        "Two identical charges posted within 48 hours. Tap to review in HomeKey Watchdog."
                    } else {
                        "${topDup.merchantTitle} posted ${MoneyFormat.dollarsAndCents(topDup.amount)} twice (${topDup.firstDateIso} & ${topDup.secondDateIso})."
                    }
                    val watchdogPi = PendingIntent.getActivity(
                        context,
                        REQUEST_CODE + 11,
                        Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse("com.geist.homekey://tool/WATCHDOG_DUPLICATES"),
                            context,
                            MainActivity::class.java,
                        ).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        },
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                    )
                    val notif = NotificationCompat.Builder(context, GUARDRAIL_CHANNEL_ID)
                        .setSmallIcon(android.R.drawable.ic_dialog_alert)
                        .setContentTitle("Possible 48-Hour Duplicate Charge")
                        .setContentText(body)
                        .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                        .setAutoCancel(true)
                        .setContentIntent(watchdogPi)
                        .addAction(0, "Inspect Watchdog", watchdogPi)
                        .build()
                    runCatching {
                        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_DUP, notif)
                        postedCount += 1
                    }
                }
            }
        }

        if (cushionEnabled && scope.eligibleAccounts.any { it.accountType == "CHECKING" }) {
            val bills = dao.getAllRecurringBills()
            val detected = HomeKeyPowerPlusEngine.detectRecurringBillsFromTransactions(eligibleTxs, bills)
            val goal = dao.getHouseGoal() ?: SeedData.zeroSlateHouseGoal()
            val forecast = CashFlowIntelligenceV3Engine.buildThirtyDayCheckingForecast(
                eligibleAccounts = scope.eligibleAccounts,
                recurringBills = bills,
                detectedRecurringBills = detected,
                eligibleTransactions = eligibleTxs,
                goal = goal,
                today = today,
            )
            val fiveDayDip = forecast.dailyPoints
                .take(6)
                .firstOrNull { it.dayOffset in 1..5 && it.outflowDollars > 0.0 && it.projectedBalance < 250.0 }

            if (fiveDayDip != null) {
                val todayIso = today.toString()
                if (forceTestPreview || todayIso != settings["lastLowCushionAlertDateIso"]) {
                    dao.upsertSetting(AppSettingEntity("lastLowCushionAlertDateIso", todayIso))
                    val body = if (privacyBlur) {
                        "Upcoming bills in the next 5 days dip Checking below your safety cushion. Tap to view 30-Day Radar."
                    } else {
                        "Bills on ${fiveDayDip.shortDateLabel} project Checking down to ${MoneyFormat.wholeDollars(fiveDayDip.projectedBalance)} — hold extra transfers."
                    }
                    val radarPi = PendingIntent.getActivity(
                        context,
                        REQUEST_CODE + 12,
                        Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse("com.geist.homekey://tool/FORECAST_30D"),
                            context,
                            MainActivity::class.java,
                        ).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        },
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                    )
                    val threeAcctPi = PendingIntent.getActivity(
                        context,
                        REQUEST_CODE + 13,
                        Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse("com.geist.homekey://tool/THREE_ACCOUNT_SMART_BUDGET"),
                            context,
                            MainActivity::class.java,
                        ).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        },
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                    )
                    val notif = NotificationCompat.Builder(context, GUARDRAIL_CHANNEL_ID)
                        .setSmallIcon(android.R.drawable.ic_dialog_info)
                        .setContentTitle("5-Day Checking Cushion Alert")
                        .setContentText(body)
                        .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                        .setAutoCancel(true)
                        .setContentIntent(radarPi)
                        .addAction(0, "30-Day Radar", radarPi)
                        .addAction(0, "3-Acct Plan", threeAcctPi)
                        .build()
                    runCatching {
                        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_CUSHION, notif)
                        postedCount += 1
                    }
                }
            }
        }

        val funFreezeEnabled = settings["guardrailFunFreezeAlertEnabled"] != "false"
        if (funFreezeEnabled && scope.eligibleAccounts.isNotEmpty()) {
            val bills = dao.getAllRecurringBills()
            val detected = HomeKeyPowerPlusEngine.detectRecurringBillsFromTransactions(eligibleTxs, bills)
            val categories = dao.getAllCategories()
            val goal = dao.getHouseGoal() ?: SeedData.zeroSlateHouseGoal()
            val ym = YearMonth.from(today).toString()
            val threeAcct = com.geist.homekey.domain.FlagshipV53Engine.evaluateThreeAccountSmartBudgetAndTransfers(
                eligibleAccounts = scope.eligibleAccounts,
                recurringBills = bills,
                detectedRecurringBills = detected,
                monthTransactions = eligibleTxs.filter { it.monthKey == ym },
                allEligibleTransactions = eligibleTxs,
                categories = categories,
                goal = goal,
                selectedMonthKey = ym,
                strategyModeRaw = settings["threeAccountStrategyMode"] ?: "BALANCED_DEBT_AND_SAVE",
                funAllowancePercentRaw = settings["threeAccountFunAllowancePct"]?.toIntOrNull() ?: 15,
                starterEmergencyShieldRaw = settings["threeAccountStarterShieldDollars"]?.toDoubleOrNull() ?: 1_000.0,
                rawRoleAssignmentsJson = settings["threeAccountRoleAssignmentsJson"],
                today = today,
            )
            if (threeAcct.hasVerifiedLiveAccounts) {
                val autopilot = com.geist.homekey.domain.FlagshipV54Engine.evaluateWave1ThreeAccountAutopilot(
                    threeAcctReport = threeAcct,
                    allEligibleTransactions = eligibleTxs,
                    recurringBills = bills,
                    detectedRecurringBills = detected,
                    houseDeposits = dao.getAllHouseDeposits(),
                    categories = categories,
                    goal = goal,
                    rawCheckedPaydayJson = settings["payday3AcctCheckedJson"],
                    rawSharedIousJson = settings["sharedIouRecordsJson"],
                    today = today,
                )
                val funRep = autopilot.funRunwayAndFreeze
                if (funRep.freezeStatusCode in setOf("WATCH_80_PCT", "FREEZE_UNTIL_PAYDAY")) {
                    val periodAlertKey = "${funRep.payPeriodStartIso}|${funRep.freezeStatusCode}"
                    if (forceTestPreview || periodAlertKey != settings["lastFunFreezeAlertKey"]) {
                        dao.upsertSetting(AppSettingEntity("lastFunFreezeAlertKey", periodAlertKey))
                        val title = if (funRep.freezeStatusCode == "FREEZE_UNTIL_PAYDAY") {
                            "Fun Account At $0 — Hold Wants Until Payday"
                        } else {
                            "Fun Account ${funRep.funPercentUsed}% Used (${funRep.daysUntilNextPayday}d to Payday)"
                        }
                        val body = if (privacyBlur) {
                            "Tap to review your Fun / Spending runway and keep your Bills & Savings untouched."
                        } else {
                            funRep.freezeGuidanceMessage
                        }
                        val autopilotPi = PendingIntent.getActivity(
                            context,
                            REQUEST_CODE + 14,
                            Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("com.geist.homekey://tool/THREE_ACCOUNT_AUTOPILOT_V54"),
                                context,
                                MainActivity::class.java,
                            ).apply {
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                            },
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                        )
                        val notif = NotificationCompat.Builder(context, GUARDRAIL_CHANNEL_ID)
                            .setSmallIcon(android.R.drawable.ic_dialog_info)
                            .setContentTitle(title)
                            .setContentText(body)
                            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                            .setVisibility(if (privacyBlur) NotificationCompat.VISIBILITY_PRIVATE else NotificationCompat.VISIBILITY_PUBLIC)
                            .setAutoCancel(true)
                            .setContentIntent(autopilotPi)
                            .addAction(0, "Fun Runway & 3-Acct", autopilotPi)
                            .build()
                        runCatching {
                            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_CUSHION + 20, notif)
                            postedCount += 1
                        }
                    }
                }
            }
        }

        val freeTrial48hEnabled = settings["guardrailFreeTrial48hAlertEnabled"] != "false"
        if (freeTrial48hEnabled) {
            val trialReport = com.geist.homekey.domain.FlagshipV56Engine.evaluateFreeTrialCancelAlarms(
                rawFreeTrialAlarmsJson = settings["freeTrialAlarmsJson"],
                today = today,
            )
            val topUrgentTrial = trialReport.urgent48hAlertRows.firstOrNull()
            if (topUrgentTrial != null) {
                val trialAlertKey = "${topUrgentTrial.record.id}|${topUrgentTrial.daysUntilFirstCharge}"
                if (forceTestPreview || trialAlertKey != settings["lastFreeTrial48hAlertKey"]) {
                    dao.upsertSetting(AppSettingEntity("lastFreeTrial48hAlertKey", trialAlertKey))
                    val title = if (topUrgentTrial.daysUntilFirstCharge == 0) {
                        "Cancel Today: ${topUrgentTrial.record.serviceName} Drafts Today!"
                    } else {
                        "48h Cancel Alarm: ${topUrgentTrial.record.serviceName} (${topUrgentTrial.daysUntilFirstCharge}d Left)"
                    }
                    val body = if (privacyBlur) {
                        "A tracked free trial or promo rate drafts within 48 hours. Tap to cancel or mark canceled."
                    } else {
                        "${topUrgentTrial.record.serviceName} bills ${MoneyFormat.dollarsAndCents(topUrgentTrial.record.postTrialAmountDollars)} on ${topUrgentTrial.record.firstChargeDateIso} (${MoneyFormat.wholeDollars(topUrgentTrial.annualizedCostIfKeptDollars)}/yr). Cancel now to protect your budget!"
                    }
                    val trialPi = PendingIntent.getActivity(
                        context,
                        REQUEST_CODE + 15,
                        Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse("com.geist.homekey://tool/FREE_TRIAL_ALARM_V56"),
                            context,
                            MainActivity::class.java,
                        ).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        },
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                    )
                    val notif = NotificationCompat.Builder(context, GUARDRAIL_CHANNEL_ID)
                        .setSmallIcon(android.R.drawable.ic_dialog_alert)
                        .setContentTitle(title)
                        .setContentText(body)
                        .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                        .setVisibility(if (privacyBlur) NotificationCompat.VISIBILITY_PRIVATE else NotificationCompat.VISIBILITY_PUBLIC)
                        .setAutoCancel(true)
                        .setContentIntent(trialPi)
                        .addAction(0, "Open Trial Alarm", trialPi)
                        .build()
                    runCatching {
                        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_CUSHION + 25, notif)
                        postedCount += 1
                    }
                }
            }
        }

        return postedCount
    }

    suspend fun postSetAsideNotification(
        context: Context,
        isTest: Boolean = false,
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannel(context)

        val dao = HomeKeyDatabase.getInstance(context).dao()
        val settings = dao.getAllSettings().associate { it.key to it.value }
        val privacyBlur = settings["privacyBlurEnabled"] == "true"
        val diamondOnly = settings["diamondOnlyMode"] != "false"
        val mode = settings["setAsideAmountMode"] ?: "AUTO"
        val customAmt = settings["setAsideCustomAmount"]?.toDoubleOrNull() ?: 500.0

        val accounts = dao.getAllFinancialAccounts()
        val bills = dao.getAllRecurringBills()
        val scope = HomeBuyerPowerTools.evaluateDiamondScope(accounts, diamondOnly)
        val safePlan = HomeKeyPowerPlusEngine.computeSafeHouseTransfer(
            eligibleDiamondAccounts = scope.eligibleAccounts,
            recurringBills = bills,
        )

        val recommendedAmount = if (mode == "CUSTOM" && customAmt > 0.0) {
            customAmt
        } else {
            safePlan.safeToTransferToHouseToday.takeIf { it > 0.0 }
                ?: (dao.getHouseGoal()?.plannedMonthlyContribution?.div(2.0)?.takeIf { it > 0.0 } ?: customAmt)
        }

        val title = when {
            privacyBlur -> if (isTest) "Test: Time for your Home Goal set-aside" else "Time for your Home Goal set-aside"
            recommendedAmount > 0.0 -> {
                val prefix = if (isTest) "Test · " else ""
                "${prefix}Set aside ${MoneyFormat.wholeDollars(recommendedAmount)} for your home"
            }
            else -> "Check your Home Goal set-aside"
        }

        val body = when {
            privacyBlur -> "Tap a lock-screen button below to log a set-aside, open your 3-Account Plan, or run a Spend Check."
            safePlan.diamondCheckingAvailable > 0.0 ->
                "Checking has ${MoneyFormat.wholeDollars(safePlan.diamondCheckingAvailable)} (${MoneyFormat.wholeDollars(safePlan.upcomingBillsBeforeNextPayday)} reserved for upcoming bills)."
            else -> "Tap below to open your 3-Account Smart Budget or log a House set-aside."
        }

        fun buildDeepLinkPi(reqOffset: Int, uriStr: String): PendingIntent {
            val intent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse(uriStr),
                context,
                MainActivity::class.java,
            ).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            return PendingIntent.getActivity(
                context,
                REQUEST_CODE + reqOffset,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        val contentPi = buildDeepLinkPi(1, "com.geist.homekey://quick/HOUSE_DEPOSIT")
        val threeAcctPi = buildDeepLinkPi(2, "com.geist.homekey://tool/THREE_ACCOUNT_SMART_BUDGET")
        val spendCheckPi = buildDeepLinkPi(3, "com.geist.homekey://section/GUARDRAILS")

        val setAsideAction = NotificationCompat.Action.Builder(0, "Log Set-Aside", contentPi).build()
        val threeAcctAction = NotificationCompat.Action.Builder(0, "3-Acct Plan", threeAcctPi).build()
        val spendCheckAction = NotificationCompat.Action.Builder(0, "Spend Check", spendCheckPi).build()

        val notif = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setVisibility(if (privacyBlur) NotificationCompat.VISIBILITY_PRIVATE else NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(threeAcctPi)
            .addAction(setAsideAction)
            .addAction(threeAcctAction)
            .addAction(spendCheckAction)
            .extend(
                NotificationCompat.WearableExtender()
                    .addAction(setAsideAction)
                    .addAction(threeAcctAction)
            )
            .build()

        return runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notif)
            true
        }.getOrDefault(false)
    }
}

class SetAsideReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action.orEmpty()
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dao = HomeKeyDatabase.getInstance(context).dao()
                val settings = dao.getAllSettings().associate { it.key to it.value }
                val enabled = settings["setAsideAlertEnabled"] == "true"
                val freq = settings["setAsideFrequency"] ?: "PAYDAY"
                val hour = settings["setAsideHour"]?.toIntOrNull() ?: 9

                if (action == SetAsideReminderScheduler.ACTION_FIRE_REMINDER && enabled) {
                    SetAsideReminderScheduler.postSetAsideNotification(context, isTest = false)
                }
                SetAsideReminderScheduler.evaluateAndNotifySmartGuardrails(context)
                if (enabled) {
                    SetAsideReminderScheduler.scheduleOrCancel(context, true, freq, hour)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
