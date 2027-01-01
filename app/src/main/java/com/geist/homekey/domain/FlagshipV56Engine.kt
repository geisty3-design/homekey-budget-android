package com.geist.homekey.domain

import com.geist.homekey.data.BudgetCategoryEntity
import com.geist.homekey.data.BudgetTransactionEntity
import com.geist.homekey.data.FinancialAccountEntity
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

// ============================================================================
// SEASON 2 · WAVE 3 (v5.6.0) — FRICTIONLESS CHECKBOOK SEARCH (RECEIPT OCR
// VAULT), SHARED IOUs & VENMO/ZELLE PAYBACK MATCHER, MULTI-BRANCH CHAIN
// CONSOLIDATOR, 1-CLICK BALANCE DISCREPANCY PINPOINTER, 48H FREE-TRIAL
// LOCK-SCREEN ALARM & MULTI-SELECT BATCH CHECKBOOK EDITOR
// ============================================================================

// 1. Offline Full-Text Receipt OCR Vault & Search
data class ReceiptOcrSearchHit(
    val transactionId: String,
    val dateIso: String,
    val merchantTitle: String,
    val amountDollars: Double,
    val receiptUri: String,
    val matchedSnippet: String,
)

data class ReceiptOcrVaultReport(
    val totalReceiptsAttachedCount: Int,
    val indexedOcrReceiptsCount: Int,
    val unindexedReceiptsCount: Int,
    val ocrTextByTxId: Map<String, String>,
    val activeSearchQuery: String,
    val searchHits: List<ReceiptOcrSearchHit>,
)

// 2. Split-With-Friends / Family IOU & Venmo/Zelle Payback Matcher
data class SharedIouRecord(
    val id: String,
    val expenseTxId: String = "",
    val friendName: String,
    val title: String,
    val dateIso: String,
    val totalBillDollars: Double,
    val friendOwesDollars: Double,
    val categoryId: String = "cat_dining",
    val isSettled: Boolean = false,
    val settledByIncomeTxId: String = "",
    val settledDateIso: String = "",
)

data class SuggestedIouPaybackMatch(
    val iouId: String,
    val friendName: String,
    val iouTitle: String,
    val friendOwesDollars: Double,
    val incomeTxId: String,
    val incomeTitle: String,
    val incomeDateIso: String,
    val incomeAmountDollars: Double,
    val confidenceBadge: String,
)

data class SharedIouAndPaybackReport(
    val allRecords: List<SharedIouRecord>,
    val openRecords: List<SharedIouRecord>,
    val settledRecords: List<SharedIouRecord>,
    val suggestedPaybackMatches: List<SuggestedIouPaybackMatch>,
    val openUnsettledTotalDollars: Double,
    val openUnsettledFunBudgetProtectedDollars: Double,
    val rawSelectedMonthWantSpendDollars: Double,
    val truePersonalNetWantSpendDollars: Double,
)

// 3. Multi-Branch Chain Consolidator & Visit-Frequency Analytics
data class ConsolidatedBrandAnalyticsRow(
    val brandKey: String,
    val brandDisplayName: String,
    val distinctBranchCount: Int,
    val branchExamples: List<String>,
    val visitsTrailing90d: Int,
    val visitsPerMonth: Double,
    val totalSpend90dDollars: Double,
    val averageTicketDollars: Double,
    val recent45dSpendDollars: Double,
    val prior45dSpendDollars: Double,
    val drift90dPercent: Int,
    val driftStatusCode: String, // COOLING | STEADY | CREEPING_UP
    val driftBadge: String,
)

data class MultiBranchChainAnalyticsReport(
    val consolidatedBrands: List<ConsolidatedBrandAnalyticsRow>,
    val multiLocationBrandsCount: Int,
    val totalBranchesConsolidatedCount: Int,
    val topVisitedBrandName: String?,
)

// 4. 1-Click Checkbook-vs-Bank Balance Discrepancy Pinpointer
data class DuplicateManualSyncPair(
    val manualTxId: String,
    val manualTitle: String,
    val manualDateIso: String,
    val syncedTxId: String,
    val syncedTitle: String,
    val syncedDateIso: String,
    val syncedSource: String,
    val amountDollars: Double,
)

data class DiscrepancySuspectItem(
    val transactionId: String,
    val dateIso: String,
    val title: String,
    val amountDollars: Double,
    val reasonType: String, // UNCLEARED_CHECK_OR_HOLD | DUPLICATE_MANUAL_ENTRY | EXACT_GAP_AMOUNT_MATCH
    val reasonBadge: String,
)

data class BalanceDiscrepancyPinpointerReport(
    val hasLiveCheckingAccount: Boolean,
    val liveSyncedCheckingDollars: Double,
    val comparisonTargetBankDollars: Double,
    val isUsingManualBankStatementOverride: Boolean,
    val trueAvailableAfterPendingFloatDollars: Double,
    val checkbookClearedImpliedDollars: Double,
    val rawDiscrepancyDollars: Double, // comparisonTargetBankDollars - checkbookClearedImpliedDollars (or float/dup gap)
    val unclearedFloatTotalDollars: Double,
    val duplicateManualTotalDollars: Double,
    val statusCode: String, // ALIGNED_EXACT | EXPLAINED_BY_FLOAT | EXPLAINED_BY_DUPLICATE | EXACT_ENTRY_PINPOINTED | UNEXPLAINED_GAP | AWAITING_CHECKING
    val statusHeadline: String,
    val divergedDateRangeLabel: String,
    val duplicatePairs: List<DuplicateManualSyncPair>,
    val suspectItems: List<DiscrepancySuspectItem>,
)

// 5. Free-Trial & Promo-Rate "Cancel 48h Before Charge" Lock-Screen Alarm
data class FreeTrialCancelAlarmRecord(
    val id: String,
    val serviceName: String,
    val firstChargeDateIso: String,
    val postTrialAmountDollars: Double,
    val billingCadence: String = "MONTHLY", // MONTHLY | ANNUAL
    val cancelNote: String = "",
    val isCanceled: Boolean = false,
)

data class EvaluatedFreeTrialAlarmRow(
    val record: FreeTrialCancelAlarmRecord,
    val daysUntilFirstCharge: Int,
    val hoursUntilFirstChargeApprox: Int,
    val annualizedCostIfKeptDollars: Double,
    val statusCode: String, // CANCELED_SAFE | FIRE_48H_ALERT | DUE_WITHIN_7D | WATCHING | PAST_DRAFT_CHECK
    val urgencyBadge: String,
)

data class FreeTrialCancelAlarmReport(
    val rows: List<EvaluatedFreeTrialAlarmRow>,
    val activeTrialsCount: Int,
    val urgent48hAlertRows: List<EvaluatedFreeTrialAlarmRow>,
    val annualizedDollarsProtectedByCanceledTrials: Double,
)

// 6. Multi-Select Batch Checkbook Summary
data class BatchCheckbookSelectionSummary(
    val selectedCount: Int,
    val grossExpensesDollars: Double,
    val grossIncomeDollars: Double,
    val netSignedCheckingDeltaDollars: Double,
    val unclearedSelectedCount: Int,
    val suggestedSliceFilename: String,
)

data class Wave3SmartCheckbookBundle(
    val receiptOcrVaultReport: ReceiptOcrVaultReport,
    val sharedIouReport: SharedIouAndPaybackReport,
    val multiBranchAnalyticsReport: MultiBranchChainAnalyticsReport,
    val balanceDiscrepancyReport: BalanceDiscrepancyPinpointerReport,
    val freeTrialAlarmReport: FreeTrialCancelAlarmReport,
)

object FlagshipV56Engine {

    private val p2pKeywords = listOf(
        "venmo", "zelle", "cash app", "cashapp", "paypal", "apple cash", "reimburse", "payback", "split", "iou",
    )

    private val posPrefixRegex = Regex(
        """^(?:tst\*|sq\s*\*|sp\s*\*|pos\s+debit\s+|pos\s+purchase\s+|ach\s+debit\s+|visa\s+|dd\s*[\*/]\s*|uber\s*\*\s*|amzn\s+mktp\s+)""",
        RegexOption.IGNORE_CASE,
    )

    // ------------------------------------------------------------------------
    // JSON PARSERS & SERIALIZERS
    // ------------------------------------------------------------------------

    fun parseReceiptOcrIndex(rawJson: String?): Map<String, String> {
        if (rawJson.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(rawJson)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val v = obj.optString(k, "").trim()
                    if (k.isNotBlank() && v.isNotBlank()) {
                        put(k, v)
                    }
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun upsertReceiptOcrIndexJson(
        existingRawJson: String?,
        key: String,
        extractedOcrText: String,
    ): String {
        val cleanKey = key.trim()
        val cleanText = extractedOcrText
            .replace(Regex("""\s+"""), " ")
            .trim()
            .take(2_500)
        if (cleanKey.isBlank() || cleanText.isBlank()) return existingRawJson ?: "{}"
        val current = parseReceiptOcrIndex(existingRawJson).toMutableMap()
        current[cleanKey] = cleanText
        val obj = JSONObject()
        current.forEach { (k, v) -> obj.put(k, v) }
        return obj.toString()
    }

    fun parseSharedIouRecords(rawJson: String?): List<SharedIouRecord> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(rawJson)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id", "").trim()
                    val friend = o.optString("friendName", "").trim()
                    if (id.isNotBlank() && friend.isNotBlank()) {
                        add(
                            SharedIouRecord(
                                id = id,
                                expenseTxId = o.optString("expenseTxId", ""),
                                friendName = friend,
                                title = o.optString("title", "Shared Tab"),
                                dateIso = o.optString("dateIso", ""),
                                totalBillDollars = o.optDouble("totalBillDollars", 0.0).coerceAtLeast(0.0),
                                friendOwesDollars = o.optDouble("friendOwesDollars", 0.0).coerceAtLeast(0.0),
                                categoryId = o.optString("categoryId", "cat_dining"),
                                isSettled = o.optBoolean("isSettled", false),
                                settledByIncomeTxId = o.optString("settledByIncomeTxId", ""),
                                settledDateIso = o.optString("settledDateIso", ""),
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun serializeSharedIouRecords(records: List<SharedIouRecord>): String {
        val arr = JSONArray()
        records.forEach { r ->
            arr.put(
                JSONObject()
                    .put("id", r.id)
                    .put("expenseTxId", r.expenseTxId)
                    .put("friendName", r.friendName)
                    .put("title", r.title)
                    .put("dateIso", r.dateIso)
                    .put("totalBillDollars", r.totalBillDollars)
                    .put("friendOwesDollars", r.friendOwesDollars)
                    .put("categoryId", r.categoryId)
                    .put("isSettled", r.isSettled)
                    .put("settledByIncomeTxId", r.settledByIncomeTxId)
                    .put("settledDateIso", r.settledDateIso)
            )
        }
        return arr.toString()
    }

    fun parseFreeTrialAlarms(rawJson: String?): List<FreeTrialCancelAlarmRecord> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(rawJson)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id", "").trim()
                    val name = o.optString("serviceName", "").trim()
                    if (id.isNotBlank() && name.isNotBlank()) {
                        add(
                            FreeTrialCancelAlarmRecord(
                                id = id,
                                serviceName = name,
                                firstChargeDateIso = o.optString("firstChargeDateIso", ""),
                                postTrialAmountDollars = o.optDouble("postTrialAmountDollars", 0.0).coerceAtLeast(0.0),
                                billingCadence = o.optString("billingCadence", "MONTHLY"),
                                cancelNote = o.optString("cancelNote", ""),
                                isCanceled = o.optBoolean("isCanceled", false),
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun serializeFreeTrialAlarms(records: List<FreeTrialCancelAlarmRecord>): String {
        val arr = JSONArray()
        records.forEach { r ->
            arr.put(
                JSONObject()
                    .put("id", r.id)
                    .put("serviceName", r.serviceName)
                    .put("firstChargeDateIso", r.firstChargeDateIso)
                    .put("postTrialAmountDollars", r.postTrialAmountDollars)
                    .put("billingCadence", r.billingCadence)
                    .put("cancelNote", r.cancelNote)
                    .put("isCanceled", r.isCanceled)
            )
        }
        return arr.toString()
    }

    // ------------------------------------------------------------------------
    // MASTER WAVE 3 BUNDLE EVALUATOR
    // ------------------------------------------------------------------------

    fun evaluateWave3SmartCheckbook(
        eligibleAccounts: List<FinancialAccountEntity>,
        allEligibleTransactions: List<BudgetTransactionEntity>,
        categories: List<BudgetCategoryEntity>,
        selectedMonthKey: String,
        rawReceiptOcrIndexJson: String? = "{}",
        receiptSearchQuery: String = "",
        rawSharedIousJson: String? = "[]",
        rawFreeTrialAlarmsJson: String? = "[]",
        rawBankBalanceOverride: String? = "",
        today: LocalDate = LocalDate.now(),
    ): Wave3SmartCheckbookBundle {
        val seedSampleTxIds = setOf(
            "tx_paycheck_1", "tx_rent_1", "tx_groc_1", "tx_dining_1", "tx_sub_1",
            "tx_gas_1", "tx_util_1", "tx_paycheck_2", "tx_house_1",
        )
        val hasRealAccount = eligibleAccounts.any {
            !it.id.endsWith("_sample") && !it.lastSyncedLabel.contains("sample", ignoreCase = true)
        }
        val cleanTxs = allEligibleTransactions.filterNot {
            it.accountId.endsWith("_sample") || it.id in seedSampleTxIds
        }

        val ocrVault = evaluateReceiptOcrVault(
            cleanTxs = cleanTxs,
            rawReceiptOcrIndexJson = rawReceiptOcrIndexJson,
            searchQuery = receiptSearchQuery,
        )
        val iouReport = evaluateSharedIousAndPaybackMatcher(
            cleanTxs = cleanTxs,
            categories = categories,
            selectedMonthKey = selectedMonthKey,
            rawSharedIousJson = rawSharedIousJson,
        )
        val branchReport = evaluateMultiBranchChainAnalytics(
            cleanTxs = cleanTxs,
            today = today,
        )
        val discrepancyReport = evaluateBalanceDiscrepancyPinpointer(
            eligibleAccounts = if (hasRealAccount) {
                eligibleAccounts.filterNot {
                    it.id.endsWith("_sample") || it.lastSyncedLabel.contains("sample", ignoreCase = true)
                }
            } else emptyList(),
            cleanTxs = cleanTxs,
            rawBankBalanceOverride = rawBankBalanceOverride,
            today = today,
        )
        val trialReport = evaluateFreeTrialCancelAlarms(
            rawFreeTrialAlarmsJson = rawFreeTrialAlarmsJson,
            today = today,
        )

        return Wave3SmartCheckbookBundle(
            receiptOcrVaultReport = ocrVault,
            sharedIouReport = iouReport,
            multiBranchAnalyticsReport = branchReport,
            balanceDiscrepancyReport = discrepancyReport,
            freeTrialAlarmReport = trialReport,
        )
    }

    // ------------------------------------------------------------------------
    // 1. OFFLINE FULL-TEXT RECEIPT OCR VAULT & SEARCH
    // ------------------------------------------------------------------------

    fun evaluateReceiptOcrVault(
        cleanTxs: List<BudgetTransactionEntity>,
        rawReceiptOcrIndexJson: String?,
        searchQuery: String = "",
    ): ReceiptOcrVaultReport {
        val rawIndex = parseReceiptOcrIndex(rawReceiptOcrIndexJson)
        val txsWithReceipts = cleanTxs.filter { it.receiptUri.isNotBlank() }

        val ocrByTxId = buildMap {
            cleanTxs.forEach { tx ->
                val byTx = rawIndex[tx.id].orEmpty()
                val byPath = if (tx.receiptUri.isNotBlank()) rawIndex[tx.receiptUri].orEmpty() else ""
                val combined = listOf(byTx, byPath)
                    .filter { it.isNotBlank() }
                    .distinct()
                    .joinToString(" ")
                    .trim()
                if (combined.isNotBlank()) {
                    put(tx.id, combined)
                }
            }
        }

        val indexedReceiptCount = txsWithReceipts.count { tx -> ocrByTxId[tx.id]?.isNotBlank() == true }
        val unindexedCount = (txsWithReceipts.size - indexedReceiptCount).coerceAtLeast(0)

        val q = searchQuery.trim()
        val qLower = q.lowercase(Locale.US)
        val hits = if (qLower.isEmpty()) {
            // Show most recent OCR-indexed receipts when query is blank so user can browse their vault
            cleanTxs
                .filter { ocrByTxId[it.id]?.isNotBlank() == true }
                .sortedByDescending { it.dateIso }
                .take(15)
                .map { tx ->
                    val full = ocrByTxId[tx.id].orEmpty()
                    ReceiptOcrSearchHit(
                        transactionId = tx.id,
                        dateIso = tx.dateIso,
                        merchantTitle = tx.title,
                        amountDollars = tx.amount,
                        receiptUri = tx.receiptUri,
                        matchedSnippet = full.take(110),
                    )
                }
        } else {
            cleanTxs
                .sortedByDescending { it.dateIso }
                .mapNotNull { tx ->
                    val ocrText = ocrByTxId[tx.id].orEmpty()
                    val searchable = "$ocrText ${tx.note} ${tx.title}".trim()
                    val idx = searchable.lowercase(Locale.US).indexOf(qLower)
                    if (idx < 0 || (ocrText.isBlank() && tx.receiptUri.isBlank())) {
                        null
                    } else {
                        val start = (idx - 36).coerceAtLeast(0)
                        val end = (idx + qLower.length + 54).coerceAtMost(searchable.length)
                        val prefix = if (start > 0) "…" else ""
                        val suffix = if (end < searchable.length) "…" else ""
                        ReceiptOcrSearchHit(
                            transactionId = tx.id,
                            dateIso = tx.dateIso,
                            merchantTitle = tx.title,
                            amountDollars = tx.amount,
                            receiptUri = tx.receiptUri,
                            matchedSnippet = "$prefix${searchable.substring(start, end).trim()}$suffix",
                        )
                    }
                }
        }

        return ReceiptOcrVaultReport(
            totalReceiptsAttachedCount = txsWithReceipts.size,
            indexedOcrReceiptsCount = indexedReceiptCount,
            unindexedReceiptsCount = unindexedCount,
            ocrTextByTxId = ocrByTxId,
            activeSearchQuery = q,
            searchHits = hits,
        )
    }

    // ------------------------------------------------------------------------
    // 2. SPLIT-WITH-FRIENDS / FAMILY IOU & VENMO/ZELLE PAYBACK MATCHER
    // ------------------------------------------------------------------------

    fun evaluateSharedIousAndPaybackMatcher(
        cleanTxs: List<BudgetTransactionEntity>,
        categories: List<BudgetCategoryEntity>,
        selectedMonthKey: String,
        rawSharedIousJson: String?,
    ): SharedIouAndPaybackReport {
        val allRecords = parseSharedIouRecords(rawSharedIousJson)
            .sortedWith(compareBy<SharedIouRecord> { it.isSettled }.thenByDescending { it.dateIso })
        val openRecords = allRecords.filterNot { it.isSettled }
        val settledRecords = allRecords.filter { it.isSettled }
        val alreadyMatchedIncomeIds = settledRecords
            .map { it.settledByIncomeTxId }
            .filter { it.isNotBlank() }
            .toSet()

        val incomeTxs = cleanTxs.filter {
            it.type == "INCOME" && it.amount > 0.0 && it.id !in alreadyMatchedIncomeIds
        }

        val matches = mutableListOf<SuggestedIouPaybackMatch>()
        openRecords.forEach { iou ->
            val friendFirstToken = iou.friendName
                .trim()
                .split(Regex("""\s+"""))
                .firstOrNull()
                ?.lowercase(Locale.US)
                .orEmpty()

            val bestCandidate = incomeTxs
                .filter { inc ->
                    (iou.dateIso.isBlank() || inc.dateIso >= iou.dateIso) &&
                        abs(inc.amount - iou.friendOwesDollars) <= 1.50
                }
                .maxByOrNull { inc ->
                    val hay = "${inc.title} ${inc.merchantRaw} ${inc.note}".lowercase(Locale.US)
                    var score = 0
                    if (abs(inc.amount - iou.friendOwesDollars) <= 0.02) score += 50
                    if (p2pKeywords.any { hay.contains(it) }) score += 35
                    if (friendFirstToken.length >= 2 && hay.contains(friendFirstToken)) score += 45
                    score
                }

            if (bestCandidate != null) {
                val hay = "${bestCandidate.title} ${bestCandidate.merchantRaw} ${bestCandidate.note}".lowercase(Locale.US)
                val badge = when {
                    friendFirstToken.length >= 2 && hay.contains(friendFirstToken) -> "Name + Amount Match"
                    p2pKeywords.any { hay.contains(it) } -> "Venmo / Zelle Match"
                    else -> "Exact Amount Match"
                }
                matches.add(
                    SuggestedIouPaybackMatch(
                        iouId = iou.id,
                        friendName = iou.friendName,
                        iouTitle = iou.title,
                        friendOwesDollars = iou.friendOwesDollars,
                        incomeTxId = bestCandidate.id,
                        incomeTitle = bestCandidate.title,
                        incomeDateIso = bestCandidate.dateIso,
                        incomeAmountDollars = bestCandidate.amount,
                        confidenceBadge = badge,
                    )
                )
            }
        }

        val wantCatIds = categories
            .filter { it.groupType == "WANT" }
            .map { it.id }
            .toSet() + setOf("cat_dining", "cat_fun", "cat_shopping", "cat_subscriptions")

        val openTotal = roundCents(openRecords.sumOf { it.friendOwesDollars })
        val openFunProtectedAll = roundCents(
            openRecords
                .filter { it.categoryId in wantCatIds }
                .sumOf { it.friendOwesDollars }
        )

        val rawMonthWantSpend = roundCents(
            cleanTxs
                .filter { it.monthKey == selectedMonthKey && it.type == "EXPENSE" && it.categoryId in wantCatIds }
                .sumOf { it.amount }
        )
        val monthWantIouOffset = roundCents(
            allRecords
                .filter { it.dateIso.startsWith(selectedMonthKey) && it.categoryId in wantCatIds }
                .sumOf { it.friendOwesDollars }
        )
        val netPersonalWantSpend = roundCents((rawMonthWantSpend - monthWantIouOffset).coerceAtLeast(0.0))

        return SharedIouAndPaybackReport(
            allRecords = allRecords,
            openRecords = openRecords,
            settledRecords = settledRecords,
            suggestedPaybackMatches = matches,
            openUnsettledTotalDollars = openTotal,
            openUnsettledFunBudgetProtectedDollars = openFunProtectedAll,
            rawSelectedMonthWantSpendDollars = rawMonthWantSpend,
            truePersonalNetWantSpendDollars = netPersonalWantSpend,
        )
    }

    // ------------------------------------------------------------------------
    // 3. MULTI-BRANCH CHAIN CONSOLIDATOR & VISIT-FREQUENCY ANALYTICS
    // ------------------------------------------------------------------------

    fun normalizeParentBrandName(rawMerchantOrTitle: String): Pair<String, String> {
        var working = rawMerchantOrTitle.trim()
        if (working.isBlank()) return "unknown" to "Unknown Merchant"

        working = posPrefixRegex.replace(working, "").trim()
        // Strip store/branch codes like "#8042", "STORE 0193", "T-1284", "0006421", trailing state abbreviations & phone numbers
        working = working
            .replace(Regex("""(?i)\b(?:store|branch|unit|loc|location|ste|suite)\s*#?\s*[a-z0-9-]+"""), " ")
            .replace(Regex("""#[a-zA-Z0-9-]+"""), " ")
            .replace(Regex("""\b[tT]-\d{2,6}\b"""), " ")
            .replace(Regex("""\b\d{2,}\b"""), " ")
            .replace(Regex("""\b\d{3}-\d{3}-\d{4}\b"""), " ")
            .replace(Regex("""(?i)\s+(?:PA|NJ|DE|MD|NY|US|USA)\s*$"""), " ")
            .replace(Regex("""[/\*_]+"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()

        val lower = working.lowercase(Locale.US)
        val canonicalDisplay = when {
            lower.startsWith("wawa") -> "Wawa"
            lower.startsWith("giant") -> "Giant"
            lower.startsWith("wegmans") -> "Wegmans"
            lower.startsWith("target") -> "Target"
            lower.startsWith("walmart") || lower.startsWith("wal-mart") || lower.startsWith("wm supercenter") -> "Walmart"
            lower.startsWith("costco") -> "Costco"
            lower.startsWith("cvs") -> "CVS Pharmacy"
            lower.startsWith("walgreens") -> "Walgreens"
            lower.startsWith("home depot") || lower.startsWith("the home depot") -> "Home Depot"
            lower.startsWith("lowe's") || lower.startsWith("lowes") -> "Lowe's"
            lower.startsWith("sheetz") -> "Sheetz"
            lower.startsWith("starbucks") -> "Starbucks"
            lower.startsWith("dunkin") -> "Dunkin'"
            lower.startsWith("aldi") -> "Aldi"
            lower.startsWith("trader joe") -> "Trader Joe's"
            lower.startsWith("acme") -> "Acme Markets"
            lower.startsWith("chick-fil-a") || lower.startsWith("chickfila") -> "Chick-fil-A"
            lower.startsWith("chipotle") -> "Chipotle"
            lower.startsWith("amazon") -> "Amazon"
            working.isNotBlank() -> working.split(" ")
                .take(3)
                .joinToString(" ") { token ->
                    if (token.length <= 2 && token == token.uppercase(Locale.US)) {
                        token
                    } else {
                        token.lowercase(Locale.US).replaceFirstChar { it.titlecase(Locale.US) }
                    }
                }
            else -> rawMerchantOrTitle.trim()
        }
        val key = canonicalDisplay.lowercase(Locale.US).replace(Regex("""[^a-z0-9]+"""), "_").trim('_')
        return key.ifBlank { "merchant" } to canonicalDisplay
    }

    fun evaluateMultiBranchChainAnalytics(
        cleanTxs: List<BudgetTransactionEntity>,
        today: LocalDate = LocalDate.now(),
    ): MultiBranchChainAnalyticsReport {
        val floor90Iso = today.minusDays(90).toString()
        val mid45Iso = today.minusDays(45).toString()
        val todayIso = today.toString()

        val recent90Expenses = cleanTxs.filter {
            it.type == "EXPENSE" && it.amount > 0.0 && it.dateIso in floor90Iso..todayIso
        }

        if (recent90Expenses.isEmpty()) {
            return MultiBranchChainAnalyticsReport(
                consolidatedBrands = emptyList(),
                multiLocationBrandsCount = 0,
                totalBranchesConsolidatedCount = 0,
                topVisitedBrandName = null,
            )
        }

        val grouped = recent90Expenses.groupBy { tx ->
            normalizeParentBrandName(tx.merchantRaw.ifBlank { tx.title }).first
        }

        val rows = grouped.map { (brandKey, txs) ->
            val displayName = normalizeParentBrandName(
                txs.first().merchantRaw.ifBlank { txs.first().title }
            ).second
            val distinctBranches = txs
                .map { it.merchantRaw.ifBlank { it.title }.trim() }
                .filter { it.isNotBlank() }
                .distinctBy { it.uppercase(Locale.US) }

            val visits = txs.size
            val visitsPerMo = roundCents(visits / 3.0)
            val total90 = roundCents(txs.sumOf { it.amount })
            val avgTicket = roundCents(total90 / visits.toDouble())
            val recent45 = roundCents(txs.filter { it.dateIso > mid45Iso }.sumOf { it.amount })
            val prior45 = roundCents(txs.filter { it.dateIso <= mid45Iso }.sumOf { it.amount })

            val driftPct = when {
                prior45 >= 5.0 -> (((recent45 - prior45) / prior45) * 100.0).roundToInt()
                recent45 > 0.0 && visits >= 2 -> 0
                else -> 0
            }

            val (driftCode, driftBadge) = when {
                driftPct >= 15 -> "CREEPING_UP" to "Drift +$driftPct% (45d)"
                driftPct <= -15 -> "COOLING" to "Down $driftPct% (45d)"
                else -> "STEADY" to "Steady 90d Pace"
            }

            ConsolidatedBrandAnalyticsRow(
                brandKey = brandKey,
                brandDisplayName = displayName,
                distinctBranchCount = distinctBranches.size,
                branchExamples = distinctBranches.take(4),
                visitsTrailing90d = visits,
                visitsPerMonth = visitsPerMo,
                totalSpend90dDollars = total90,
                averageTicketDollars = avgTicket,
                recent45dSpendDollars = recent45,
                prior45dSpendDollars = prior45,
                drift90dPercent = driftPct,
                driftStatusCode = driftCode,
                driftBadge = driftBadge,
            )
        }.sortedWith(
            compareByDescending<ConsolidatedBrandAnalyticsRow> { it.distinctBranchCount > 1 }
                .thenByDescending { it.visitsTrailing90d }
                .thenByDescending { it.totalSpend90dDollars }
        )

        val multiLocRows = rows.filter { it.distinctBranchCount > 1 }
        val topVisited = rows.maxByOrNull { it.visitsTrailing90d }?.brandDisplayName

        return MultiBranchChainAnalyticsReport(
            consolidatedBrands = rows,
            multiLocationBrandsCount = multiLocRows.size,
            totalBranchesConsolidatedCount = multiLocRows.sumOf { it.distinctBranchCount },
            topVisitedBrandName = topVisited,
        )
    }

    // ------------------------------------------------------------------------
    // 4. 1-CLICK CHECKBOOK-VS-BANK BALANCE DISCREPANCY PINPOINTER
    // ------------------------------------------------------------------------

    fun evaluateBalanceDiscrepancyPinpointer(
        eligibleAccounts: List<FinancialAccountEntity>,
        cleanTxs: List<BudgetTransactionEntity>,
        rawBankBalanceOverride: String? = "",
        today: LocalDate = LocalDate.now(),
    ): BalanceDiscrepancyPinpointerReport {
        val checkingAccounts = eligibleAccounts.filter { it.accountType == "CHECKING" }
        if (checkingAccounts.isEmpty()) {
            return BalanceDiscrepancyPinpointerReport(
                hasLiveCheckingAccount = false,
                liveSyncedCheckingDollars = 0.0,
                comparisonTargetBankDollars = 0.0,
                isUsingManualBankStatementOverride = false,
                trueAvailableAfterPendingFloatDollars = 0.0,
                checkbookClearedImpliedDollars = 0.0,
                rawDiscrepancyDollars = 0.0,
                unclearedFloatTotalDollars = 0.0,
                duplicateManualTotalDollars = 0.0,
                statusCode = "AWAITING_CHECKING",
                statusHeadline = "Link or add your Diamond Checking account to run 1-click balance discrepancy diagnostics.",
                divergedDateRangeLabel = "—",
                duplicatePairs = emptyList(),
                suspectItems = emptyList(),
            )
        }

        val checkingIds = checkingAccounts.map { it.id }.toSet()
        val liveSynced = roundCents(checkingAccounts.sumOf { it.currentBalance })
        val overrideVal = rawBankBalanceOverride?.trim()?.toDoubleOrNull()
        val isOverride = overrideVal != null
        val targetBankDollars = roundCents(overrideVal ?: liveSynced)

        val checkingTxs = cleanTxs.filter { it.accountId.isBlank() || it.accountId in checkingIds }
        val floor45Iso = today.minusDays(45).toString()

        // 1. Uncleared checks / holds on Checking
        val unclearedTxs = checkingTxs.filter { !it.isCleared }
        val unclearedNetOutflow = roundCents(
            unclearedTxs.sumOf { tx ->
                if (tx.type == "INCOME") -tx.amount else tx.amount
            }
        )
        val trueAvailableAfterFloat = roundCents(liveSynced - unclearedNetOutflow)

        // 2. Suspected duplicate Manual + Synced entries (same amount within +-4 days)
        val recentCheckingTxs = checkingTxs.filter { it.dateIso >= floor45Iso }
        val manualTxs = recentCheckingTxs.filter { it.sourceChannel == "MANUAL" && it.isCleared }
        val syncedTxs = recentCheckingTxs.filter { it.sourceChannel != "MANUAL" }

        val usedSyncedIds = mutableSetOf<String>()
        val dupPairs = mutableListOf<DuplicateManualSyncPair>()

        manualTxs.forEach { mTx ->
            val mDate = runCatching { LocalDate.parse(mTx.dateIso) }.getOrNull() ?: return@forEach
            val matchingSync = syncedTxs.firstOrNull { sTx ->
                sTx.id !in usedSyncedIds &&
                    sTx.type == mTx.type &&
                    abs(sTx.amount - mTx.amount) <= 0.02 &&
                    runCatching {
                        abs(ChronoUnit.DAYS.between(mDate, LocalDate.parse(sTx.dateIso))) <= 4L
                    }.getOrDefault(false)
            }
            if (matchingSync != null) {
                usedSyncedIds.add(matchingSync.id)
                dupPairs.add(
                    DuplicateManualSyncPair(
                        manualTxId = mTx.id,
                        manualTitle = mTx.title,
                        manualDateIso = mTx.dateIso,
                        syncedTxId = matchingSync.id,
                        syncedTitle = matchingSync.title,
                        syncedDateIso = matchingSync.dateIso,
                        syncedSource = matchingSync.sourceChannel,
                        amountDollars = roundCents(mTx.amount),
                    )
                )
            }
        }

        val dupNetOutflow = roundCents(
            dupPairs.sumOf { pair ->
                val mTx = manualTxs.first { it.id == pair.manualTxId }
                if (mTx.type == "INCOME") -pair.amountDollars else pair.amountDollars
            }
        )

        // Implied Checkbook register balance (subtracting uncleared float & duplicate manual double-counts from live synced anchor)
        val impliedCheckbookBalance = roundCents(liveSynced - unclearedNetOutflow - dupNetOutflow)
        val gapDollars = roundCents(targetBankDollars - impliedCheckbookBalance)
        val absGap = abs(gapDollars)

        val suspects = mutableListOf<DiscrepancySuspectItem>()
        unclearedTxs.sortedBy { it.dateIso }.forEach { tx ->
            suspects.add(
                DiscrepancySuspectItem(
                    transactionId = tx.id,
                    dateIso = tx.dateIso,
                    title = tx.title,
                    amountDollars = roundCents(tx.amount),
                    reasonType = "UNCLEARED_CHECK_OR_HOLD",
                    reasonBadge = "Uncleared / Pending Float",
                )
            )
        }
        dupPairs.forEach { pair ->
            suspects.add(
                DiscrepancySuspectItem(
                    transactionId = pair.manualTxId,
                    dateIso = pair.manualDateIso,
                    title = pair.manualTitle,
                    amountDollars = pair.amountDollars,
                    reasonType = "DUPLICATE_MANUAL_ENTRY",
                    reasonBadge = "Duplicate of ${pair.syncedSource} (${pair.syncedDateIso})",
                )
            )
        }

        // If user entered an explicit bank balance override with an unexplained residual gap, check for single-entry exact match!
        if (isOverride && abs(targetBankDollars - liveSynced) > 0.05) {
            val rawOverrideDiff = abs(targetBankDollars - liveSynced)
            val exactMatchTx = recentCheckingTxs
                .filter { tx -> suspects.none { it.transactionId == tx.id } }
                .firstOrNull { tx -> abs(tx.amount - rawOverrideDiff) <= 0.05 }
            if (exactMatchTx != null) {
                suspects.add(
                    0,
                    DiscrepancySuspectItem(
                        transactionId = exactMatchTx.id,
                        dateIso = exactMatchTx.dateIso,
                        title = exactMatchTx.title,
                        amountDollars = roundCents(exactMatchTx.amount),
                        reasonType = "EXACT_GAP_AMOUNT_MATCH",
                        reasonBadge = "Exact ${fmtCents(rawOverrideDiff)} Gap Match!",
                    )
                )
            }
        }

        val suspectDates = suspects.map { it.dateIso }.filter { it.isNotBlank() }.sorted()
        val dateRangeLabel = when {
            suspectDates.isEmpty() -> "Aligned through $today"
            suspectDates.size == 1 -> suspectDates.first()
            else -> "${suspectDates.first()} → ${suspectDates.last()}"
        }

        val (statusCode, headline) = when {
            absGap <= 0.02 && suspects.isEmpty() -> "ALIGNED_EXACT" to
                "Penny-Exact Match ✓: Your Checkbook register and Diamond Checking (${fmtCents(targetBankDollars)}) align to $0.00!"
            dupPairs.isNotEmpty() && abs(absGap - abs(dupNetOutflow)) <= 0.05 -> "EXPLAINED_BY_DUPLICATE" to
                "Pinpointed ${dupPairs.size} duplicate manual + bank-sync entry (${fmtCents(abs(dupNetOutflow))}) between $dateRangeLabel."
            unclearedTxs.isNotEmpty() && abs(absGap - abs(unclearedNetOutflow)) <= 0.05 -> "EXPLAINED_BY_FLOAT" to
                "100% of the ${fmtCents(absGap)} difference is explained by ${unclearedTxs.size} uncleared check/hold(s) ($dateRangeLabel)."
            suspects.any { it.reasonType == "EXACT_GAP_AMOUNT_MATCH" } -> "EXACT_ENTRY_PINPOINTED" to
                "Pinpointed exact ${fmtCents(abs(targetBankDollars - liveSynced))} transaction match causing the statement gap!"
            dupPairs.isNotEmpty() || unclearedTxs.isNotEmpty() -> "EXPLAINED_BY_FLOAT" to
                "Isolated ${suspects.size} float/duplicate item(s) totaling ${fmtCents(absGap)} across $dateRangeLabel."
            else -> "UNEXPLAINED_GAP" to
                "Gap of ${fmtCents(absGap)} vs. ${fmtCents(targetBankDollars)} target — run a Plaid sync or check unposted holds."
        }

        return BalanceDiscrepancyPinpointerReport(
            hasLiveCheckingAccount = true,
            liveSyncedCheckingDollars = liveSynced,
            comparisonTargetBankDollars = targetBankDollars,
            isUsingManualBankStatementOverride = isOverride,
            trueAvailableAfterPendingFloatDollars = trueAvailableAfterFloat,
            checkbookClearedImpliedDollars = impliedCheckbookBalance,
            rawDiscrepancyDollars = gapDollars,
            unclearedFloatTotalDollars = roundCents(abs(unclearedNetOutflow)),
            duplicateManualTotalDollars = roundCents(abs(dupNetOutflow)),
            statusCode = statusCode,
            statusHeadline = headline,
            divergedDateRangeLabel = dateRangeLabel,
            duplicatePairs = dupPairs,
            suspectItems = suspects,
        )
    }

    // ------------------------------------------------------------------------
    // 5. FREE-TRIAL & PROMO-RATE "CANCEL 48H BEFORE CHARGE" LOCK-SCREEN ALARM
    // ------------------------------------------------------------------------

    fun evaluateFreeTrialCancelAlarms(
        rawFreeTrialAlarmsJson: String?,
        today: LocalDate = LocalDate.now(),
    ): FreeTrialCancelAlarmReport {
        val records = parseFreeTrialAlarms(rawFreeTrialAlarmsJson)
        if (records.isEmpty()) {
            return FreeTrialCancelAlarmReport(
                rows = emptyList(),
                activeTrialsCount = 0,
                urgent48hAlertRows = emptyList(),
                annualizedDollarsProtectedByCanceledTrials = 0.0,
            )
        }

        val rows = records.map { rec ->
            val chargeDate = runCatching { LocalDate.parse(rec.firstChargeDateIso) }
                .getOrElse { today.plusDays(7) }
            val daysLeft = ChronoUnit.DAYS.between(today, chargeDate).toInt()
            val hoursApprox = (daysLeft * 24).coerceAtLeast(0)
            val annualCost = if (rec.billingCadence.equals("ANNUAL", ignoreCase = true)) {
                roundCents(rec.postTrialAmountDollars)
            } else {
                roundCents(rec.postTrialAmountDollars * 12.0)
            }

            val (statusCode, badge) = when {
                rec.isCanceled -> "CANCELED_SAFE" to "Canceled ✓ (Saved ${fmtWhole(annualCost)}/yr)"
                daysLeft in 0..2 -> "FIRE_48H_ALERT" to
                    if (daysLeft == 0) "CANCEL TODAY · Drafts Today!" else "48H ALARM · Cancel in ${daysLeft}d (${hoursApprox}h)!"
                daysLeft in 3..7 -> "DUE_WITHIN_7D" to "Drafts in ${daysLeft}d (${rec.firstChargeDateIso})"
                daysLeft > 7 -> "WATCHING" to "${daysLeft}d left · 48h alarm armed"
                else -> "PAST_DRAFT_CHECK" to "Draft date passed (${rec.firstChargeDateIso}) — verify!"
            }

            EvaluatedFreeTrialAlarmRow(
                record = rec,
                daysUntilFirstCharge = daysLeft,
                hoursUntilFirstChargeApprox = hoursApprox,
                annualizedCostIfKeptDollars = annualCost,
                statusCode = statusCode,
                urgencyBadge = badge,
            )
        }.sortedWith(
            compareBy<EvaluatedFreeTrialAlarmRow> { it.record.isCanceled }
                .thenBy { it.daysUntilFirstCharge }
        )

        val urgent48h = rows.filter { it.statusCode == "FIRE_48H_ALERT" }
        val protectedAnnual = roundCents(
            rows.filter { it.record.isCanceled }.sumOf { it.annualizedCostIfKeptDollars }
        )

        return FreeTrialCancelAlarmReport(
            rows = rows,
            activeTrialsCount = rows.count { !it.record.isCanceled },
            urgent48hAlertRows = urgent48h,
            annualizedDollarsProtectedByCanceledTrials = protectedAnnual,
        )
    }

    // ------------------------------------------------------------------------
    // 6. MULTI-SELECT BATCH CHECKBOOK EDITOR SLICE SUMMARY
    // ------------------------------------------------------------------------

    fun evaluateBatchSelectionSummary(
        selectedEntries: List<CheckbookLedgerEntry>,
        selectedMonthKey: String,
    ): BatchCheckbookSelectionSummary {
        val expenses = roundCents(
            selectedEntries.filter { it.transaction.type != "INCOME" }.sumOf { it.transaction.amount }
        )
        val income = roundCents(
            selectedEntries.filter { it.transaction.type == "INCOME" }.sumOf { it.transaction.amount }
        )
        val netDelta = roundCents(selectedEntries.sumOf { it.signedCheckingDelta })
        val unclearedCnt = selectedEntries.count { !it.transaction.isCleared }
        return BatchCheckbookSelectionSummary(
            selectedCount = selectedEntries.size,
            grossExpensesDollars = expenses,
            grossIncomeDollars = income,
            netSignedCheckingDeltaDollars = netDelta,
            unclearedSelectedCount = unclearedCnt,
            suggestedSliceFilename = "Checkbook-Slice-$selectedMonthKey-${selectedEntries.size}rows",
        )
    }

    private fun roundCents(v: Double): Double = (v * 100.0).roundToInt() / 100.0

    private fun fmtWhole(v: Double): String {
        val rounded = v.roundToInt()
        return if (rounded < 0) {
            "-$" + String.format(Locale.US, "%,d", -rounded)
        } else {
            "$" + String.format(Locale.US, "%,d", rounded)
        }
    }

    private fun fmtCents(v: Double): String {
        return if (v < 0.0) {
            "-$" + String.format(Locale.US, "%,.2f", -v)
        } else {
            "$" + String.format(Locale.US, "%,.2f", v)
        }
    }
}
