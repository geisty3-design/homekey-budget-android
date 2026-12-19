package com.geist.homekey.network

import android.util.Base64
import com.geist.homekey.data.BudgetTransactionEntity
import com.geist.homekey.data.FinancialAccountEntity
import com.geist.homekey.domain.TransactionClassifier
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.net.URLEncoder
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID
import kotlin.math.abs

data class BankSyncBatchResult(
    val providerName: String,
    val accounts: List<FinancialAccountEntity>,
    val newTransactions: List<BudgetTransactionEntity>,
    val skippedDuplicates: Int,
)

object LiveBankConnectorClient {

    private val timeFmt = DateTimeFormatter.ofPattern("h:mm a")

    /**
     * 1. SimpleFIN Bridge (https://beta-bridge.simplefin.org)
     * Connects 12,000+ US banks & credit cards directly to the phone with a 1-paste Base64 Setup Token.
     * Step A: Exchange one-time Base64 Setup Token -> persistent HTTPS Access URL.
     */
    fun claimSimpleFinSetupToken(setupTokenOrAccessUrl: String): Result<String> = runCatching {
        val trimmed = setupTokenOrAccessUrl.trim()
        if (trimmed.startsWith("https://") && trimmed.contains("@")) {
            // Already an exchanged SimpleFIN Access URL!
            return@runCatching trimmed
        }
        val claimUrl = String(Base64.decode(trimmed, Base64.DEFAULT), Charsets.UTF_8).trim()
        require(claimUrl.startsWith("https://")) {
            "Invalid SimpleFIN Setup Token. Copy the full token from beta-bridge.simplefin.org."
        }
        val conn = (URL(claimUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 10_000
            readTimeout = 10_000
            setFixedLengthStreamingMode(0)
        }
        try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.let { BufferedReader(InputStreamReader(it)).use { r -> r.readText() } }.orEmpty().trim()
            if (code !in 200..299 || !body.startsWith("https://")) {
                throw IllegalStateException("SimpleFIN token claim failed (HTTP $code). Setup tokens are single-use — generate a fresh token if already claimed.")
            }
            body
        } finally {
            conn.disconnect()
        }
    }

    /**
     * Step B: Pull live accounts, balances, and last 90 days of transactions from SimpleFIN Access URL.
     */
    fun syncFromSimpleFin(
        accessUrl: String,
        existingAccountsByExtId: Map<String, FinancialAccountEntity>,
        existingSyncIds: Set<String>,
        lookbackDays: Long = 90L,
    ): Result<BankSyncBatchResult> = runCatching {
        val uri = URI(accessUrl.trim())
        val userInfo = uri.userInfo ?: throw IllegalArgumentException("SimpleFIN Access URL missing credentials.")
        val baseClean = "${uri.scheme}://${uri.host}${if (uri.port > 0) ":${uri.port}" else ""}${uri.path}".trimEnd('/')
        val startEpoch = Instant.now().minusSeconds(lookbackDays * 86_400L).epochSecond
        val accountsEndpoint = "$baseClean/accounts?start-date=$startEpoch"
        val basicAuth = "Basic " + Base64.encodeToString(userInfo.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)

        val body = httpGetWithAuth(accountsEndpoint, basicAuth)
        val root = JSONObject(body)
        val acctArr = root.optJSONArray("accounts") ?: JSONArray()

        val stamp = "SimpleFIN live · ${LocalTime.now().format(timeFmt)}"
        val now = System.currentTimeMillis()
        val zone = ZoneId.systemDefault()
        val syncedAccounts = mutableListOf<FinancialAccountEntity>()
        val newTxs = mutableListOf<BudgetTransactionEntity>()
        val seenIds = existingSyncIds.toMutableSet()
        var dupes = 0

        for (i in 0 until acctArr.length()) {
            val a = acctArr.optJSONObject(i) ?: continue
            val extId = "sfin_${a.optString("id")}"
            val orgObj = a.optJSONObject("org")
            val orgName = orgObj?.optString("name")?.takeIf { it.isNotBlank() }
                ?: orgObj?.optString("domain")?.takeIf { it.isNotBlank() }
                ?: "Linked Bank"
            val name = a.optString("name", "Account")
            val rawBal = a.optString("balance", "0").toDoubleOrNull() ?: 0.0

            val existing = existingAccountsByExtId[extId]
            val inferredType = existing?.accountType ?: inferAccountType(name, rawBal)
            val normalizedBal = if (inferredType == "CREDIT_CARD" || inferredType == "LOAN") abs(rawBal) else rawBal
            val acctId = existing?.id ?: "acct_${UUID.randomUUID().toString().take(10)}"

            val entity = FinancialAccountEntity(
                id = acctId,
                institutionName = orgName,
                accountName = name,
                maskLast4 = existing?.maskLast4 ?: name.filter { it.isDigit() }.takeLast(4),
                accountType = inferredType,
                currentBalance = normalizedBal,
                creditLimitOrOriginalPrincipal = existing?.creditLimitOrOriginalPrincipal ?: 0.0,
                aprPercent = existing?.aprPercent ?: if (inferredType == "HOUSE_HYSA") 4.35 else 0.0,
                minimumMonthlyPayment = existing?.minimumMonthlyPayment ?: 0.0,
                connectionSource = "SIMPLEFIN",
                externalAccountId = extId,
                includeInHouseFund = existing?.includeInHouseFund ?: (inferredType == "HOUSE_HYSA"),
                lastSyncedLabel = stamp,
                updatedAt = now,
            )
            syncedAccounts.add(entity)

            val txs = a.optJSONArray("transactions") ?: JSONArray()
            for (j in 0 until txs.length()) {
                val t = txs.optJSONObject(j) ?: continue
                if (t.optBoolean("pending", false)) continue
                val txExt = t.optString("id")
                val postedEpoch = t.optLong("posted", 0L)
                val dateIso = if (postedEpoch > 0L) {
                    Instant.ofEpochSecond(postedEpoch).atZone(zone).toLocalDate().toString()
                } else {
                    LocalDate.now().toString()
                }
                val signedAmt = t.optString("amount", "0").toDoubleOrNull() ?: continue
                if (abs(signedAmt) < 0.005) continue
                val rawDesc = t.optString("description").ifBlank { t.optString("payee", "Bank Transaction") }

                val syncId = TransactionClassifier.buildDedupeSyncId(
                    accountKey = extId,
                    dateIso = dateIso,
                    amountAbs = abs(signedAmt),
                    rawTitle = rawDesc,
                    explicitBankId = txExt,
                )
                if (!seenIds.add(syncId)) {
                    dupes++
                    continue
                }

                val classified = TransactionClassifier.classify(
                    rawDescription = rawDesc,
                    signedAmount = signedAmt,
                    accountType = inferredType,
                )
                if (classified.type == "IGNORE_TRANSFER") continue

                newTxs.add(
                    BudgetTransactionEntity(
                        id = "tx_${UUID.randomUUID()}",
                        dateIso = dateIso,
                        monthKey = dateIso.take(7),
                        type = classified.type,
                        categoryId = classified.categoryId,
                        title = classified.cleanTitle,
                        amount = abs(signedAmt),
                        note = orgName,
                        accountId = acctId,
                        merchantRaw = rawDesc,
                        sourceChannel = "SIMPLEFIN",
                        externalSyncId = syncId,
                        pendingCloudSync = true,
                        updatedAt = now,
                    )
                )
            }
        }

        BankSyncBatchResult(
            providerName = "SimpleFIN Bridge",
            accounts = syncedAccounts,
            newTransactions = newTxs,
            skippedDuplicates = dupes,
        )
    }

    /**
     * 2. Teller.io Direct Bank API (https://api.teller.io/accounts)
     */
    fun syncFromTeller(
        tellerAccessToken: String,
        existingAccountsByExtId: Map<String, FinancialAccountEntity>,
        existingSyncIds: Set<String>,
    ): Result<BankSyncBatchResult> = runCatching {
        val token = tellerAccessToken.trim()
        require(token.isNotBlank()) { "Enter your Teller Access Token." }
        val basicAuth = "Basic " + Base64.encodeToString("$token:".toByteArray(Charsets.UTF_8), Base64.NO_WRAP)

        val acctsArr = JSONArray(httpGetWithAuth("https://api.teller.io/accounts", basicAuth))
        val stamp = "Teller live · ${LocalTime.now().format(timeFmt)}"
        val now = System.currentTimeMillis()
        val syncedAccounts = mutableListOf<FinancialAccountEntity>()
        val newTxs = mutableListOf<BudgetTransactionEntity>()
        val seenIds = existingSyncIds.toMutableSet()
        var dupes = 0

        for (i in 0 until acctsArr.length()) {
            val a = acctsArr.optJSONObject(i) ?: continue
            val rawId = a.optString("id")
            val extId = "teller_$rawId"
            val instName = a.optJSONObject("institution")?.optString("name") ?: "Bank"
            val name = a.optString("name", "Account")
            val last4 = a.optString("last_four", "")
            val typeStr = a.optString("type", "") // depository | credit
            val subtypeStr = a.optString("subtype", "") // checking | savings | credit_card

            val balJson = runCatching {
                JSONObject(httpGetWithAuth("https://api.teller.io/accounts/$rawId/balances", basicAuth))
            }.getOrNull()
            val ledgerBal = balJson?.optString("ledger")?.toDoubleOrNull()
                ?: balJson?.optString("available")?.toDoubleOrNull()
                ?: 0.0

            val existing = existingAccountsByExtId[extId]
            val acctType = existing?.accountType ?: when {
                typeStr == "credit" || subtypeStr.contains("credit") -> "CREDIT_CARD"
                subtypeStr.contains("savings") -> "EMERGENCY_SAVINGS"
                else -> "CHECKING"
            }
            val acctId = existing?.id ?: "acct_${UUID.randomUUID().toString().take(10)}"

            syncedAccounts.add(
                FinancialAccountEntity(
                    id = acctId,
                    institutionName = instName,
                    accountName = name,
                    maskLast4 = last4,
                    accountType = acctType,
                    currentBalance = abs(ledgerBal),
                    creditLimitOrOriginalPrincipal = existing?.creditLimitOrOriginalPrincipal ?: 0.0,
                    aprPercent = existing?.aprPercent ?: 0.0,
                    minimumMonthlyPayment = existing?.minimumMonthlyPayment ?: 0.0,
                    connectionSource = "TELLER",
                    externalAccountId = extId,
                    includeInHouseFund = existing?.includeInHouseFund ?: (acctType == "HOUSE_HYSA"),
                    lastSyncedLabel = stamp,
                    updatedAt = now,
                )
            )

            val txArr = runCatching {
                JSONArray(httpGetWithAuth("https://api.teller.io/accounts/$rawId/transactions?count=250", basicAuth))
            }.getOrDefault(JSONArray())

            for (j in 0 until txArr.length()) {
                val t = txArr.optJSONObject(j) ?: continue
                if (t.optString("status") == "pending") continue
                val txId = t.optString("id")
                val dateIso = t.optString("date", LocalDate.now().toString())
                val rawAmt = t.optString("amount", "0").toDoubleOrNull() ?: continue
                // Teller depository: negative = outflow; Teller credit card: positive = purchase
                val signedAmt = if (acctType == "CREDIT_CARD") -rawAmt else rawAmt
                val desc = t.optString("description", "Transaction")

                val syncId = TransactionClassifier.buildDedupeSyncId(extId, dateIso, abs(signedAmt), desc, txId)
                if (!seenIds.add(syncId)) {
                    dupes++
                    continue
                }
                val classified = TransactionClassifier.classify(desc, signedAmt, acctType)
                if (classified.type == "IGNORE_TRANSFER") continue

                newTxs.add(
                    BudgetTransactionEntity(
                        id = "tx_${UUID.randomUUID()}",
                        dateIso = dateIso,
                        monthKey = dateIso.take(7),
                        type = classified.type,
                        categoryId = classified.categoryId,
                        title = classified.cleanTitle,
                        amount = abs(signedAmt),
                        note = instName,
                        accountId = acctId,
                        merchantRaw = desc,
                        sourceChannel = "TELLER",
                        externalSyncId = syncId,
                        pendingCloudSync = true,
                        updatedAt = now,
                    )
                )
            }
        }

        BankSyncBatchResult(
            providerName = "Teller Bank API",
            accounts = syncedAccounts,
            newTransactions = newTxs,
            skippedDuplicates = dupes,
        )
    }

    /**
     * 3. Gmail Bank & Card Transaction Alert Scanner (uses Pixel Google Account OAuth gmail.readonly)
     * Scans recent purchase & direct-deposit emails from major US banks when enabled.
     */
    fun scanGmailBankAlerts(
        googleAccessToken: String,
        existingSyncIds: Set<String>,
    ): Result<List<BudgetTransactionEntity>> = runCatching {
        val query = URLEncoder.encode(
            """("transaction" OR "purchase" OR "charged" OR "direct deposit") newer_than:45d""",
            "UTF-8"
        )
        val listUrl = "https://gmail.googleapis.com/gmail/v1/users/me/messages?q=$query&maxResults=40"
        val listJson = JSONObject(httpGetWithAuth(listUrl, "Bearer $googleAccessToken"))
        val messages = listJson.optJSONArray("messages") ?: return@runCatching emptyList()

        val dollarRegex = Regex("""\$\s*([0-9]{1,3}(?:,[0-9]{3})*(?:\.[0-9]{2}))""")
        val merchantAtRegex = Regex("""(?:at|to|from)\s+([A-Za-z0-9*'&.\- ]{3,32})""", RegexOption.IGNORE_CASE)
        val seenIds = existingSyncIds.toMutableSet()
        val found = mutableListOf<BudgetTransactionEntity>()
        val zone = ZoneId.systemDefault()
        val now = System.currentTimeMillis()

        for (i in 0 until messages.length()) {
            val msgId = messages.optJSONObject(i)?.optString("id").orEmpty()
            if (msgId.isBlank()) continue
            val syncId = "gmail_$msgId"
            if (syncId in seenIds) continue

            val detailUrl = "https://gmail.googleapis.com/gmail/v1/users/me/messages/$msgId?format=metadata&metadataHeaders=Subject&metadataHeaders=From"
            val detail = runCatching { JSONObject(httpGetWithAuth(detailUrl, "Bearer $googleAccessToken")) }.getOrNull() ?: continue
            val snippet = detail.optString("snippet", "")
            var subject = ""
            var from = ""
            val headers = detail.optJSONObject("payload")?.optJSONArray("headers") ?: JSONArray()
            for (h in 0 until headers.length()) {
                val hdr = headers.optJSONObject(h) ?: continue
                when (hdr.optString("name")) {
                    "Subject" -> subject = hdr.optString("value", "")
                    "From" -> from = hdr.optString("value", "")
                }
            }

            val combined = "$subject $snippet"
            val fromLower = from.lowercase(Locale.US)
            val looksLikeBankAlert = listOf(
                "chase", "capitalone", "bankofamerica", "wellsfargo", "americanexpress",
                "aexp", "citi", "discover", "ally", "sofi", "venmo", "paypal", "pnc", "usaa", "navyfederal", "google pay", "wallet"
            ).any { fromLower.contains(it) }
            if (!looksLikeBankAlert) continue

            val amountStr = dollarRegex.find(combined)?.groupValues?.getOrNull(1)?.replace(",", "") ?: continue
            val amountVal = amountStr.toDoubleOrNull() ?: continue
            if (amountVal <= 0.0) continue

            val internalDateMs = detail.optString("internalDate", "0").toLongOrNull() ?: now
            val dateIso = Instant.ofEpochMilli(if (internalDateMs > 0) internalDateMs else now).atZone(zone).toLocalDate().toString()

            val isDeposit = combined.contains("direct deposit", ignoreCase = true) ||
                combined.contains("deposit received", ignoreCase = true) ||
                combined.contains("payroll", ignoreCase = true)
            val merchant = merchantAtRegex.find(combined)?.groupValues?.getOrNull(1)?.trim()
                ?: subject.take(36).ifBlank { "Bank Email Alert" }

            val classified = TransactionClassifier.classify(
                rawDescription = merchant,
                signedAmount = if (isDeposit) amountVal else -amountVal,
            )
            if (classified.type == "IGNORE_TRANSFER") continue

            seenIds.add(syncId)
            found.add(
                BudgetTransactionEntity(
                    id = "tx_${UUID.randomUUID()}",
                    dateIso = dateIso,
                    monthKey = dateIso.take(7),
                    type = classified.type,
                    categoryId = classified.categoryId,
                    title = classified.cleanTitle,
                    amount = amountVal,
                    note = "Auto-scanned from Gmail bank alert",
                    merchantRaw = subject,
                    sourceChannel = "GMAIL_RECEIPT",
                    externalSyncId = syncId,
                    pendingCloudSync = true,
                    updatedAt = now,
                )
            )
        }
        found
    }

    private fun inferAccountType(accountName: String, rawBalance: Double): String {
        val u = accountName.uppercase(Locale.US)
        return when {
            u.contains("HOUSE") || u.contains("HOME") || u.contains("DOWN PAYMENT") -> "HOUSE_HYSA"
            u.contains("CARD") || u.contains("VISA") || u.contains("MASTERCARD") || u.contains("AMEX") || u.contains("SAPPHIRE") || rawBalance < -5.0 -> "CREDIT_CARD"
            u.contains("LOAN") || u.contains("AUTO") || u.contains("STUDENT") || u.contains("MORTGAGE") -> "LOAN"
            u.contains("401K") || u.contains("IRA") || u.contains("BROKERAGE") || u.contains("INVEST") -> "INVESTMENT"
            u.contains("SAVINGS") || u.contains("HYSA") || u.contains("RESERVE") -> "EMERGENCY_SAVINGS"
            else -> "CHECKING"
        }
    }

    private fun httpGetWithAuth(urlStr: String, authHeader: String): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 12_000
            setRequestProperty("Authorization", authHeader)
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "HomeKeyBudget-Android/1.1")
        }
        try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.let { BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { r -> r.readText() } }.orEmpty()
            if (code !in 200..299) {
                throw IllegalStateException("Bank API HTTP $code: ${text.take(160)}")
            }
            return text
        } finally {
            conn.disconnect()
        }
    }
}
