package com.geist.homekey.network

import com.geist.homekey.data.BudgetTransactionEntity
import com.geist.homekey.data.FinancialAccountEntity
import com.geist.homekey.domain.TransactionClassifier
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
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

data class PlaidLinkedItem(
    val itemId: String,
    val accessToken: String,
    val institutionName: String,
    val environment: String, // production | sandbox
    val syncCursor: String = "",
)

data class PlaidLinkTokenSession(
    val linkToken: String,
    val hostedLinkUrl: String,
    val environment: String,
)

data class PlaidSyncBatchResult(
    val updatedItem: PlaidLinkedItem,
    val accounts: List<FinancialAccountEntity>,
    val upsertedTransactions: List<BudgetTransactionEntity>,
    val removedExternalSyncIds: List<String>,
)

object LiveBankConnectorClient {

    private val timeFmt = DateTimeFormatter.ofPattern("h:mm a")

    fun plaidBaseUrl(environment: String): String = when (environment.lowercase(Locale.US).trim()) {
        "sandbox" -> "https://sandbox.plaid.com"
        else -> "https://production.plaid.com"
    }

    fun parseSavedPlaidItems(rawJson: String?): List<PlaidLinkedItem> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(rawJson)
            val list = mutableListOf<PlaidLinkedItem>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val token = o.optString("accessToken")
                val itemId = o.optString("itemId")
                if (token.isNotBlank() && itemId.isNotBlank()) {
                    list.add(
                        PlaidLinkedItem(
                            itemId = itemId,
                            accessToken = token,
                            institutionName = o.optString("institutionName", "Plaid Bank"),
                            environment = o.optString("environment", "production"),
                            syncCursor = o.optString("syncCursor", ""),
                        )
                    )
                }
            }
            list
        }.getOrDefault(emptyList())
    }

    fun serializePlaidItems(items: List<PlaidLinkedItem>): String {
        val arr = JSONArray()
        for (item in items) {
            arr.put(
                JSONObject()
                    .put("itemId", item.itemId)
                    .put("accessToken", item.accessToken)
                    .put("institutionName", item.institutionName)
                    .put("environment", item.environment)
                    .put("syncCursor", item.syncCursor)
            )
        }
        return arr.toString()
    }

    /**
     * Step 1: Create a Plaid Link Token (`POST /link/token/create`) for In-App Plaid Link WebView
     * and Chrome Hosted Link OAuth fallback.
     */
    fun createPlaidLinkToken(
        clientId: String,
        secret: String,
        environment: String,
    ): Result<PlaidLinkTokenSession> = runCatching {
        val cleanId = clientId.trim()
        val cleanSecret = secret.trim()
        require(cleanId.isNotBlank() && cleanSecret.isNotBlank()) {
            "Enter your Plaid Client ID and Secret from dashboard.plaid.com/developers/keys."
        }
        val base = plaidBaseUrl(environment)

        val payloadWithHosted = JSONObject()
            .put("client_id", cleanId)
            .put("secret", cleanSecret)
            .put("client_name", "HomeKey Budget")
            .put("user", JSONObject().put("client_user_id", "homekey-pixel-owner"))
            .put("products", JSONArray().put("transactions"))
            .put("country_codes", JSONArray().put("US"))
            .put("language", "en")
            .put("transactions", JSONObject().put("days_requested", 90))
            .put("hosted_link", JSONObject())

        // Some Plaid accounts don't have Hosted Link enabled on their profile; fallback cleanly to standard Link token!
        val respStr = runCatching {
            httpPostJson("$base/link/token/create", payloadWithHosted.toString())
        }.getOrElse {
            val standardPayload = JSONObject(payloadWithHosted.toString()).apply { remove("hosted_link") }
            httpPostJson("$base/link/token/create", standardPayload.toString())
        }

        val resp = JSONObject(respStr)
        val linkToken = resp.getString("link_token")
        val hostedUrl = resp.optString("hosted_link_url", "")
        PlaidLinkTokenSession(
            linkToken = linkToken,
            hostedLinkUrl = hostedUrl,
            environment = environment.lowercase(Locale.US).trim(),
        )
    }

    /**
     * Optional Hosted Link completion check (`POST /link/token/get`) when user completes OAuth bank login in Chrome.
     */
    fun pollHostedLinkPublicTokens(
        clientId: String,
        secret: String,
        environment: String,
        linkToken: String,
    ): Result<List<Pair<String, String>>> = runCatching {
        val base = plaidBaseUrl(environment)
        val req = JSONObject()
            .put("client_id", clientId.trim())
            .put("secret", secret.trim())
            .put("link_token", linkToken.trim())
        val resp = JSONObject(httpPostJson("$base/link/token/get", req.toString()))
        val sessions = resp.optJSONArray("link_sessions") ?: JSONArray()
        val pairs = mutableListOf<Pair<String, String>>()
        for (i in 0 until sessions.length()) {
            val sess = sessions.optJSONObject(i) ?: continue
            val itemResults = sess.optJSONObject("results")?.optJSONArray("item_add_results") ?: continue
            for (j in 0 until itemResults.length()) {
                val r = itemResults.optJSONObject(j) ?: continue
                val pubToken = r.optString("public_token")
                val instName = r.optJSONObject("institution")?.optString("name").orEmpty().ifBlank { "Plaid Bank" }
                if (pubToken.isNotBlank()) {
                    pairs.add(pubToken to instName)
                }
            }
        }
        pairs
    }

    /**
     * Sandbox 1-Tap Instant Demo Bank (`POST /sandbox/public_token/create` with First Platypus Bank `ins_109508`).
     */
    fun createPlaidSandboxPublicToken(
        clientId: String,
        secret: String,
        institutionId: String = "ins_109508",
    ): Result<String> = runCatching {
        val cleanId = clientId.trim()
        val cleanSecret = secret.trim()
        require(cleanId.isNotBlank() && cleanSecret.isNotBlank()) {
            "Enter your Plaid Client ID and Sandbox Secret first."
        }
        val req = JSONObject()
            .put("client_id", cleanId)
            .put("secret", cleanSecret)
            .put("institution_id", institutionId)
            .put("initial_products", JSONArray().put("transactions"))
        val resp = JSONObject(httpPostJson("https://sandbox.plaid.com/sandbox/public_token/create", req.toString()))
        resp.getString("public_token")
    }

    /**
     * Step 2: Exchange short-lived `public_token` -> permanent Item `access_token` (`POST /item/public_token/exchange`).
     */
    fun exchangePlaidPublicToken(
        clientId: String,
        secret: String,
        environment: String,
        publicToken: String,
        institutionName: String,
    ): Result<PlaidLinkedItem> = runCatching {
        val base = plaidBaseUrl(environment)
        val req = JSONObject()
            .put("client_id", clientId.trim())
            .put("secret", secret.trim())
            .put("public_token", publicToken.trim())
        val resp = JSONObject(httpPostJson("$base/item/public_token/exchange", req.toString()))
        PlaidLinkedItem(
            itemId = resp.getString("item_id"),
            accessToken = resp.getString("access_token"),
            institutionName = institutionName.trim().ifBlank { "Plaid Linked Bank" },
            environment = environment.lowercase(Locale.US).trim(),
            syncCursor = "",
        )
    }

    /**
     * Step 3: Sync live account balances (`POST /accounts/get`) and incremental cursor transactions (`POST /transactions/sync`).
     */
    fun syncPlaidItem(
        clientId: String,
        secret: String,
        item: PlaidLinkedItem,
        existingAccountsByExtId: Map<String, FinancialAccountEntity>,
        diamondOnlyMode: Boolean = true,
    ): Result<PlaidSyncBatchResult> = runCatching {
        val base = plaidBaseUrl(item.environment)
        val accountsReq = JSONObject()
            .put("client_id", clientId.trim())
            .put("secret", secret.trim())
            .put("access_token", item.accessToken)
        val accountsJson = JSONObject(httpPostJson("$base/accounts/get", accountsReq.toString()))
        val stamp = "Plaid live · ${LocalTime.now().format(timeFmt)}"
        val parsedAccounts = parsePlaidAccountsJson(
            accountsRoot = accountsJson,
            institutionName = item.institutionName,
            existingAccountsByExtId = existingAccountsByExtId,
            syncedLabel = stamp,
            diamondOnlyMode = diamondOnlyMode,
        )
        val accountMapByPlaidId = parsedAccounts.associateBy { it.externalAccountId.removePrefix("plaid_") }

        // Cursor-based /transactions/sync pagination loop
        var cursor = item.syncCursor
        var hasMore = true
        var pages = 0
        val upsertedTxs = mutableListOf<BudgetTransactionEntity>()
        val removedSyncIds = mutableListOf<String>()

        while (hasMore && pages < 20) {
            pages++
            val syncReq = JSONObject()
                .put("client_id", clientId.trim())
                .put("secret", secret.trim())
                .put("access_token", item.accessToken)
                .put("count", 250)
            if (cursor.isNotBlank()) {
                syncReq.put("cursor", cursor)
            }
            val syncRespStr = try {
                httpPostJson("$base/transactions/sync", syncReq.toString())
            } catch (err: Exception) {
                // Newly linked Plaid Items can return PRODUCT_NOT_READY for a few seconds while indexing history
                if (err.message?.contains("PRODUCT_NOT_READY", ignoreCase = true) == true) {
                    break
                }
                throw err
            }
            val syncJson = JSONObject(syncRespStr)
            val pageParsed = parsePlaidTransactionsSyncPage(syncJson, accountMapByPlaidId, item.institutionName)
            upsertedTxs.addAll(pageParsed.first)
            removedSyncIds.addAll(pageParsed.second)

            val nextCursor = syncJson.optString("next_cursor", "")
            if (nextCursor.isNotBlank()) {
                cursor = nextCursor
            }
            hasMore = syncJson.optBoolean("has_more", false) && nextCursor.isNotBlank()
        }

        PlaidSyncBatchResult(
            updatedItem = item.copy(syncCursor = cursor),
            accounts = parsedAccounts,
            upsertedTransactions = upsertedTxs,
            removedExternalSyncIds = removedSyncIds,
        )
    }

    fun parsePlaidAccountsJson(
        accountsRoot: JSONObject,
        institutionName: String,
        existingAccountsByExtId: Map<String, FinancialAccountEntity>,
        syncedLabel: String = "Plaid live",
        diamondOnlyMode: Boolean = true,
    ): List<FinancialAccountEntity> {
        val arr = accountsRoot.optJSONArray("accounts") ?: JSONArray()
        val now = System.currentTimeMillis()
        val results = mutableListOf<FinancialAccountEntity>()

        for (i in 0 until arr.length()) {
            val a = arr.optJSONObject(i) ?: continue
            val plaidAccountId = a.optString("account_id")
            if (plaidAccountId.isBlank()) continue
            val extId = "plaid_$plaidAccountId"
            val name = a.optString("name").ifBlank { a.optString("official_name", "Account") }
            val mask = a.optString("mask", "")
            val type = a.optString("type", "").lowercase(Locale.US) // depository | credit | loan | investment
            val subtype = a.optString("subtype", "").lowercase(Locale.US) // checking | savings | hysa | credit card | auto | student

            val balObj = a.optJSONObject("balances")
            val currentBal = if (balObj != null && !balObj.isNull("current")) {
                balObj.optDouble("current", 0.0)
            } else if (balObj != null && !balObj.isNull("available")) {
                balObj.optDouble("available", 0.0)
            } else 0.0
            val limitVal = if (balObj != null && !balObj.isNull("limit")) {
                balObj.optDouble("limit", 0.0)
            } else 0.0

            val existing = existingAccountsByExtId[extId]
            val mappedType = existing?.accountType ?: mapPlaidAccountType(name, type, subtype)
            val id = existing?.id ?: "acct_${UUID.randomUUID().toString().take(10)}"
            val matchesDiamond = institutionName.contains("diamond", ignoreCase = true) ||
                name.contains("diamond", ignoreCase = true)
            val defaultCountInBudget = if (diamondOnlyMode) matchesDiamond else true

            results.add(
                FinancialAccountEntity(
                    id = id,
                    institutionName = institutionName,
                    accountName = name,
                    maskLast4 = mask.takeLast(4),
                    accountType = mappedType,
                    currentBalance = abs(currentBal),
                    creditLimitOrOriginalPrincipal = if (limitVal > 0.0) limitVal else (existing?.creditLimitOrOriginalPrincipal ?: 0.0),
                    aprPercent = existing?.aprPercent ?: if (mappedType == "HOUSE_HYSA") 4.35 else 0.0,
                    minimumMonthlyPayment = existing?.minimumMonthlyPayment ?: 0.0,
                    connectionSource = "PLAID",
                    externalAccountId = extId,
                    includeInHouseFund = existing?.includeInHouseFund ?: (defaultCountInBudget && mappedType == "HOUSE_HYSA"),
                    includeInBudgetAndCash = existing?.includeInBudgetAndCash ?: defaultCountInBudget,
                    lastSyncedLabel = if (!defaultCountInBudget && existing == null) "Excluded (Non-Diamond)" else syncedLabel,
                    updatedAt = now,
                )
            )
        }
        return results
    }

    fun parsePlaidTransactionsSyncPage(
        syncRoot: JSONObject,
        accountMapByPlaidId: Map<String, FinancialAccountEntity>,
        institutionName: String,
    ): Pair<List<BudgetTransactionEntity>, List<String>> {
        val now = System.currentTimeMillis()
        val upserts = mutableListOf<BudgetTransactionEntity>()
        val removedIds = mutableListOf<String>()

        fun processTxArray(arr: JSONArray?) {
            if (arr == null) return
            for (i in 0 until arr.length()) {
                val t = arr.optJSONObject(i) ?: continue
                if (t.optBoolean("pending", false)) continue
                val txId = t.optString("transaction_id")
                if (txId.isBlank()) continue
                val syncId = "plaid_tx_$txId"

                val plaidAcctId = t.optString("account_id")
                val linkedAccount = accountMapByPlaidId[plaidAcctId]
                val acctType = linkedAccount?.accountType ?: "CHECKING"

                val dateIso = t.optString("date").takeIf { it.length >= 10 } ?: LocalDate.now().toString()
                // IMPORTANT PLAID SIGN CONVENTION:
                // In Plaid Transactions API, positive amount (> 0) = money leaving account (EXPENSE),
                // negative amount (< 0) = money entering account (INCOME / deposit / refund).
                val plaidAmount = t.optDouble("amount", 0.0)
                if (abs(plaidAmount) < 0.005) continue
                val classifierSignedAmount = -plaidAmount

                val merchantName = t.optString("merchant_name").takeIf { it.isNotBlank() && it != "null" }
                    ?: t.optString("name", "Plaid Transaction")
                val pfcPrimary = t.optJSONObject("personal_finance_category")?.optString("primary").orEmpty()

                // Filter Plaid TRANSFER_IN / TRANSFER_OUT credit card bill payments so spending isn't double-counted
                if (pfcPrimary == "TRANSFER_IN" || pfcPrimary == "TRANSFER_OUT") {
                    val upperName = t.optString("name", "").uppercase(Locale.US)
                    if (upperName.contains("CREDIT") || upperName.contains("CARD") || upperName.contains("PAYMENT") || upperName.contains("AUTOPAY")) {
                        continue
                    }
                }

                val classified = TransactionClassifier.classify(
                    rawDescription = merchantName,
                    signedAmount = classifierSignedAmount,
                    accountType = acctType,
                    bankProvidedCategory = mapPlaidPfcHint(pfcPrimary),
                )
                if (classified.type == "IGNORE_TRANSFER") continue

                // Deterministic ID from Plaid transaction_id so `modified` events update cleanly in-place!
                val deterministicRowId = "tx_plaid_${txId.take(28)}"
                upserts.add(
                    BudgetTransactionEntity(
                        id = deterministicRowId,
                        dateIso = dateIso,
                        monthKey = dateIso.take(7),
                        type = classified.type,
                        categoryId = classified.categoryId,
                        title = classified.cleanTitle,
                        amount = abs(plaidAmount),
                        note = institutionName,
                        accountId = linkedAccount?.id.orEmpty(),
                        merchantRaw = t.optString("name", merchantName),
                        sourceChannel = "PLAID",
                        externalSyncId = syncId,
                        pendingCloudSync = true,
                        updatedAt = now,
                    )
                )
            }
        }

        processTxArray(syncRoot.optJSONArray("added"))
        processTxArray(syncRoot.optJSONArray("modified"))

        val removedArr = syncRoot.optJSONArray("removed")
        if (removedArr != null) {
            for (i in 0 until removedArr.length()) {
                val r = removedArr.optJSONObject(i) ?: continue
                val txId = r.optString("transaction_id")
                if (txId.isNotBlank()) {
                    removedIds.add("plaid_tx_$txId")
                }
            }
        }

        return upserts to removedIds
    }

    private fun mapPlaidAccountType(name: String, type: String, subtype: String): String {
        val u = name.uppercase(Locale.US)
        return when {
            u.contains("HOUSE") || u.contains("HOME") || u.contains("DOWN PAYMENT") -> "HOUSE_HYSA"
            type == "credit" || subtype.contains("credit") -> "CREDIT_CARD"
            type == "loan" || subtype.contains("loan") || subtype.contains("auto") || subtype.contains("student") || subtype.contains("mortgage") -> "LOAN"
            type == "investment" || subtype.contains("401k") || subtype.contains("ira") || subtype.contains("brokerage") -> "INVESTMENT"
            subtype.contains("savings") || subtype.contains("hysa") || subtype.contains("money market") -> "EMERGENCY_SAVINGS"
            else -> "CHECKING"
        }
    }

    private fun mapPlaidPfcHint(pfcPrimary: String): String = when (pfcPrimary.uppercase(Locale.US)) {
        "FOOD_AND_DRINK" -> "DINING"
        "GENERAL_MERCHANDISE" -> "SHOPPING"
        "RENT_AND_UTILITIES" -> "UTILITIES"
        "TRANSPORTATION", "TRAVEL" -> "GAS AUTO TRAVEL"
        "ENTERTAINMENT" -> "ENTERTAINMENT"
        "LOAN_PAYMENTS" -> "LOAN"
        else -> pfcPrimary
    }

    /**
     * Gmail Bank & Card Transaction Alert Scanner (uses Pixel Google Account OAuth gmail.readonly)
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

    private fun httpPostJson(urlStr: String, jsonBody: String): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 12_000
            readTimeout = 15_000
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Plaid-Version", "2020-09-14")
            setRequestProperty("User-Agent", "HomeKeyBudget-Android/1.3")
        }
        try {
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(jsonBody) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.let { BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { r -> r.readText() } }.orEmpty()
            if (code !in 200..299) {
                val plaidErr = runCatching {
                    val obj = JSONObject(text)
                    val errCode = obj.optString("error_code")
                    val errMsg = obj.optString("error_message")
                    if (errCode.isNotBlank()) "$errCode: $errMsg" else text.take(160)
                }.getOrDefault(text.take(160))
                throw IllegalStateException("Plaid API ($code) $plaidErr")
            }
            return text
        } finally {
            conn.disconnect()
        }
    }

    private fun httpGetWithAuth(urlStr: String, authHeader: String): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 12_000
            setRequestProperty("Authorization", authHeader)
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "HomeKeyBudget-Android/1.3")
        }
        try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.let { BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { r -> r.readText() } }.orEmpty()
            if (code !in 200..299) {
                throw IllegalStateException("API HTTP $code: ${text.take(160)}")
            }
            return text
        } finally {
            conn.disconnect()
        }
    }
}
