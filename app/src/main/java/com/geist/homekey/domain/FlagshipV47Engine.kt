package com.geist.homekey.domain

import com.geist.homekey.data.BudgetCategoryEntity
import com.geist.homekey.data.BudgetTransactionEntity
import com.geist.homekey.data.HouseDepositEntity
import com.geist.homekey.data.RecurringBillEntity
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.roundToLong

// ============================================================================
// 1. ITEMIZED MULTI-CATEGORY RECEIPT OCR SPLITTER (Costco / Target / Walmart)
// ============================================================================

data class ReceiptSplitLineItem(
    val rawLabel: String,
    val amount: Double,
    val categoryId: String,
    val categoryLabel: String,
)

data class ReceiptCategorySplitTotal(
    val categoryId: String,
    val categoryLabel: String,
    val itemCount: Int,
    val subtotalDollars: Double,
    val allocatedTotalWithTaxDollars: Double,
)

data class ReceiptSplitPlanReport(
    val merchantName: String,
    val parsedLineItems: List<ReceiptSplitLineItem>,
    val categorySplits: List<ReceiptCategorySplitTotal>,
    val itemsSubtotalDollars: Double,
    val finalGrandTotalDollars: Double,
)

// ============================================================================
// 2. SEASONAL UTILITY & CATEGORY CURVE PREDICTOR
// ============================================================================

data class SeasonalCategoryCurveRow(
    val categoryId: String,
    val categoryName: String,
    val winterMonthlyAvg: Double,
    val springFallMonthlyAvg: Double,
    val summerMonthlyAvg: Double,
    val trailing3MonthAvg: Double,
    val predictedNextMonthDollars: Double,
    val predictedSwingVsTrailingDollars: Double,
)

data class SeasonalCategoryCurveReport(
    val hasMultiMonthHistory: Boolean,
    val distinctMonthsAnalyzed: Int,
    val nextMonthKey: String,
    val nextSeasonLabel: String, // Winter | Spring/Fall | Summer
    val rows: List<SeasonalCategoryCurveRow>,
    val totalPredictedSeasonalSwingDollars: Double,
    val headlineSummary: String,
)

// ============================================================================
// 3. BULK ORGANIZATION RENAME, MERGE & RETROACTIVE RULE STUDIO
// ============================================================================

data class MessyOrganizationCluster(
    val normalizedRootKey: String,
    val suggestedCleanName: String,
    val rawVariantTitles: List<String>,
    val matchingTransactionCount: Int,
    val totalHistoricalDollars: Double,
    val dominantCategoryId: String,
)

data class OrganizationMergeStudioReport(
    val clusters: List<MessyOrganizationCluster>,
    val savedRuleCount: Int,
    val multiVariantClusterCount: Int,
    val headlineSummary: String,
)

// ============================================================================
// 4. ANNUAL-BILLED SUBSCRIPTION RADAR & "COST-PER-USE" VALUE GRADER
// ============================================================================

data class GradedSubscriptionRow(
    val key: String,
    val title: String,
    val billingCycleLabel: String, // Annual | Monthly
    val chargeAmount: Double,
    val monthlyEquivalentDollars: Double,
    val nextRenewalOrDueLabel: String,
    val usageFrequency: String, // DAILY | WEEKLY | MONTHLY | RARELY
    val estimatedUsesPerMonth: Double,
    val costPerUseDollars: Double,
    val valueGrade: String, // A | B | C | D
    val gradeBadgeLabel: String,
)

data class AnnualSubAndValueGraderReport(
    val rows: List<GradedSubscriptionRow>,
    val annualBilledCount: Int,
    val totalAnnualSinkingMonthlyNeeded: Double,
    val cutCandidateCount: Int,
    val monthlyHouseBoostIfCutCandidatesTrimmed: Double,
    val headlineSummary: String,
)

// ============================================================================
// 5. 4-PAY / 0%-PROMO INSTALLMENT SCHEDULE RADAR
// ============================================================================

data class InstallmentPlanItem(
    val id: String,
    val title: String,
    val installmentAmount: Double,
    val totalInstallments: Int = 4,
    val paidInstallments: Int = 1,
    val cadenceDays: Int = 14, // 14 = Bi-weekly Pay-in-4; 30 = Monthly 0% Promo
    val nextDraftDateIso: String,
)

data class EvaluatedInstallmentRow(
    val plan: InstallmentPlanItem,
    val remainingInstallments: Int,
    val remainingBalanceDollars: Double,
    val draftDatesInNext30Days: List<String>,
    val dollarsDueInNext30Days: Double,
    val finalPayoffDateIso: String,
)

data class DetectedInstallmentCandidate(
    val transactionId: String,
    val title: String,
    val amount: Double,
    val dateIso: String,
)

data class InstallmentScheduleRadarReport(
    val activeRows: List<EvaluatedInstallmentRow>,
    val detectedUntrackedCandidates: List<DetectedInstallmentCandidate>,
    val totalRemainingInstallmentBalance: Double,
    val next30DaysInstallmentDraftTotal: Double,
    val baseline30dLowestChecking: Double,
    val installmentAdjusted30dLowestChecking: Double,
    val breaks250CushionAfterInstallments: Boolean,
    val headlineSummary: String,
)

// ============================================================================
// 6. TAX-YEAR FINANCIAL & 1099-INT HYSA DIVIDEND SUMMARY EXPORTER
// ============================================================================

data class TaxCategoryYearSlice(
    val categoryId: String,
    val categoryName: String,
    val totalDollars: Double,
    val transactionCount: Int,
)

data class TaxYearAnd1099IntReport(
    val taxYear: String,
    val availableTaxYears: List<String>,
    val verifiedIncomeTotal: Double,
    val verifiedExpensesTotal: Double,
    val verifiedHouseDepositsTotal: Double,
    val savingsAndHomeRatePercent: Double,
    val postedHysaInterestYtd: Double,
    val triggers1099IntThreshold: Boolean, // >= $10.00 IRS Form 1099-INT threshold
    val federalMarginalBracketPercent: Double,
    val paStateInterestTaxPercent: Double, // PA 3.07% flat personal income tax on bank interest
    val estimatedFederalPlusPaTaxOnInterest: Double,
    val netAfterTaxHysaYield: Double,
    val topExpenseCategories: List<TaxCategoryYearSlice>,
    val shareableTaxSummaryText: String,
    val headlineSummary: String,
)

object FlagshipV47Engine {

    private val receiptIgnoreLineRegex = Regex(
        """\b(subtotal|sub\s*total|total|tax|tend|change|balance|visa|mastercard|amex|debit|auth|approval|member|you\s*saved|discount)\b""",
        RegexOption.IGNORE_CASE,
    )
    private val trailingPriceRegex = Regex("""^(.*?)\s+\$?(\d{1,4}\.\d{2})\s*[A-Z*]?\s*$""")

    private val groceryTokens = listOf(
        "milk", "egg", "bread", "cheese", "chicken", "beef", "pork", "salmon", "fruit", "apple",
        "banana", "berry", "lettuce", "salad", "yogurt", "butter", "coffee", "water", "juice",
        "cereal", "pasta", "sauce", "snack", "chip", "organic", "kirkland", "produce", "grocery",
        "bagel", "oat", "rice", "bean", "frozen", "steak", "turkey",
    )
    private val householdUtilityTokens = listOf(
        "bounty", "charmin", "paper towel", "bath tissue", "toilet", "tide", "detergent",
        "gain", "dawn", "dish", "cascade", "trash", "hefty", "glad", "lysol", "clorox",
        "bleach", "wipe", "soap", "shampoo", "toothpaste", "crest", "colgate", "filter",
        "battery", "duracell", "energizer", "bulb", "vitamin", "tylenol", "advil", "allergy",
    )
    private val diningCafeTokens = listOf(
        "food court", "hot dog", "pizza slice", "cafe", "latte", "mocha", "combo meal", "smoothie",
    )

    private val annualSubTokens = listOf(
        "amazon prime", "prime membership", "costco annual", "costco member", "sams club",
        "sam's club", "aaa", "google one", "applecare", "ring protect", "microsoft 365",
        "dropbox", "annual", "yearly", "1-yr", "12-mo",
    )

    private val installmentDetectRegex = Regex(
        """(\b[1-4]\s*of\s*4\b|pay\s*in\s*4|affirm|klarna|afterpay|sezzle|zip\s*co)""",
        RegexOption.IGNORE_CASE,
    )

    // ========================================================================
    // 1. ITEMIZED MULTI-CATEGORY RECEIPT OCR SPLITTER
    // ========================================================================

    fun parseAndSplitReceiptItems(
        merchantName: String,
        rawReceiptText: String,
        overrideGrandTotal: Double? = null,
    ): ReceiptSplitPlanReport {
        val cleanMerchant = merchantName.trim().ifBlank { "Big-Box Receipt" }
        val parsedItems = mutableListOf<ReceiptSplitLineItem>()

        rawReceiptText.lineSequence().forEach { rawLine ->
            val trimmed = rawLine.trim()
            if (trimmed.isBlank() || receiptIgnoreLineRegex.containsMatchIn(trimmed)) return@forEach
            val match = trailingPriceRegex.find(trimmed) ?: return@forEach
            val desc = match.groupValues[1].trim().ifBlank { "Item" }
            val price = match.groupValues[2].toDoubleOrNull() ?: return@forEach
            if (price <= 0.0 || price > 5_000.0) return@forEach

            val lower = desc.lowercase(Locale.US)
            val (catId, catLabel) = when {
                diningCafeTokens.any { lower.contains(it) } ->
                    "cat_dining" to "Dining & Food Court"
                householdUtilityTokens.any { lower.contains(it) } ->
                    "cat_utilities" to "Household & Essentials"
                groceryTokens.any { lower.contains(it) } ->
                    "cat_groceries" to "Groceries & Pantry"
                else ->
                    "cat_shopping" to "Shopping & Merchandise"
            }

            parsedItems.add(
                ReceiptSplitLineItem(
                    rawLabel = desc,
                    amount = roundToCents(price),
                    categoryId = catId,
                    categoryLabel = catLabel,
                )
            )
        }

        val itemsSubtotal = roundToCents(parsedItems.sumOf { it.amount })
        val grandTotal = when {
            overrideGrandTotal != null && overrideGrandTotal >= itemsSubtotal && itemsSubtotal > 0.0 ->
                roundToCents(overrideGrandTotal)
            else -> itemsSubtotal
        }
        val taxMultiplier = if (itemsSubtotal > 0.0) grandTotal / itemsSubtotal else 1.0

        val splits = parsedItems
            .groupBy { it.categoryId to it.categoryLabel }
            .map { (keyPair, list) ->
                val sub = roundToCents(list.sumOf { it.amount })
                ReceiptCategorySplitTotal(
                    categoryId = keyPair.first,
                    categoryLabel = keyPair.second,
                    itemCount = list.size,
                    subtotalDollars = sub,
                    allocatedTotalWithTaxDollars = roundToCents(sub * taxMultiplier),
                )
            }
            .sortedByDescending { it.allocatedTotalWithTaxDollars }

        return ReceiptSplitPlanReport(
            merchantName = cleanMerchant,
            parsedLineItems = parsedItems,
            categorySplits = splits,
            itemsSubtotalDollars = itemsSubtotal,
            finalGrandTotalDollars = grandTotal,
        )
    }

    // ========================================================================
    // 2. SEASONAL UTILITY & CATEGORY CURVE PREDICTOR
    // ========================================================================

    private fun seasonForMonth(monthValue: Int): String = when (monthValue) {
        12, 1, 2 -> "WINTER"
        6, 7, 8 -> "SUMMER"
        else -> "SPRING_FALL"
    }

    fun evaluateSeasonalCategoryCurvePredictor(
        allEligibleTransactions: List<BudgetTransactionEntity>,
        categories: List<BudgetCategoryEntity>,
        today: LocalDate = LocalDate.now(),
    ): SeasonalCategoryCurveReport {
        val nextYm = YearMonth.from(today).plusMonths(1)
        val nextSeason = seasonForMonth(nextYm.monthValue)
        val nextSeasonDisplay = when (nextSeason) {
            "WINTER" -> "Winter (Dec-Feb)"
            "SUMMER" -> "Summer (Jun-Aug)"
            else -> "Spring/Fall"
        }

        val expenses = allEligibleTransactions.filter { it.type == "EXPENSE" && it.amount > 0.0 && it.categoryId != "cat_rent" }
        val distinctMonths = expenses.map { it.monthKey }.distinct().sorted()

        if (distinctMonths.size < 2) {
            return SeasonalCategoryCurveReport(
                hasMultiMonthHistory = false,
                distinctMonthsAnalyzed = distinctMonths.size,
                nextMonthKey = nextYm.toString(),
                nextSeasonLabel = nextSeasonDisplay,
                rows = emptyList(),
                totalPredictedSeasonalSwingDollars = 0.0,
                headlineSummary = "Sync 2+ months of Diamond transactions to unlock automatic Winter heating, Summer electric, and seasonal category forecasts.",
            )
        }

        val trailing3Keys = distinctMonths.takeLast(3).toSet()
        val catMap = categories.associateBy { it.id }

        val rows = expenses
            .groupBy { it.categoryId }
            .mapNotNull { (catId, txs) ->
                val catName = catMap[catId]?.name ?: return@mapNotNull null
                val byMonth = txs.groupBy { it.monthKey }.mapValues { (_, list) -> list.sumOf { it.amount } }

                fun avgForSeason(targetSeason: String, fallback: Double): Double {
                    val vals = distinctMonths.mapNotNull { mk ->
                        val ym = runCatching { YearMonth.parse(mk) }.getOrNull() ?: return@mapNotNull null
                        if (seasonForMonth(ym.monthValue) == targetSeason) (byMonth[mk] ?: 0.0) else null
                    }
                    return if (vals.isNotEmpty()) roundToCents(vals.average()) else roundToCents(fallback)
                }

                val trailingVals = trailing3Keys.map { byMonth[it] ?: 0.0 }
                val trailingAvg = roundToCents(if (trailingVals.isNotEmpty()) trailingVals.average() else 0.0)
                if (trailingAvg <= 0.0 && byMonth.values.sum() <= 0.0) return@mapNotNull null

                val winterAvg = avgForSeason("WINTER", trailingAvg)
                val springFallAvg = avgForSeason("SPRING_FALL", trailingAvg)
                val summerAvg = avgForSeason("SUMMER", trailingAvg)

                val predicted = when (nextSeason) {
                    "WINTER" -> winterAvg
                    "SUMMER" -> summerAvg
                    else -> springFallAvg
                }
                val swing = roundToCents(predicted - trailingAvg)

                SeasonalCategoryCurveRow(
                    categoryId = catId,
                    categoryName = catName,
                    winterMonthlyAvg = winterAvg,
                    springFallMonthlyAvg = springFallAvg,
                    summerMonthlyAvg = summerAvg,
                    trailing3MonthAvg = trailingAvg,
                    predictedNextMonthDollars = predicted,
                    predictedSwingVsTrailingDollars = swing,
                )
            }
            .sortedByDescending { abs(it.predictedSwingVsTrailingDollars) }

        val totalSwing = roundToCents(rows.sumOf { it.predictedSwingVsTrailingDollars })
        val headline = when {
            abs(totalSwing) < 10.0 ->
                "Seasonal Curve Steady for ${nextYm} ($nextSeasonDisplay): predicted category spend tracks within $10 of your trailing 3-month average."
            totalSwing > 0.0 ->
                String.format(
                    Locale.US,
                    "Seasonal Uptick Ahead (%s · %s): real history predicts +$%,.0f/mo higher seasonal spend vs. your trailing 3-month average.",
                    nextYm.toString(),
                    nextSeasonDisplay,
                    totalSwing,
                )
            else ->
                String.format(
                    Locale.US,
                    "Seasonal Relief Ahead (%s · %s): real history predicts -$%,.0f/mo lower spend vs. recent months — prime House HYSA sweep window!",
                    nextYm.toString(),
                    nextSeasonDisplay,
                    abs(totalSwing),
                )
        }

        return SeasonalCategoryCurveReport(
            hasMultiMonthHistory = true,
            distinctMonthsAnalyzed = distinctMonths.size,
            nextMonthKey = nextYm.toString(),
            nextSeasonLabel = nextSeasonDisplay,
            rows = rows,
            totalPredictedSeasonalSwingDollars = totalSwing,
            headlineSummary = headline,
        )
    }

    // ========================================================================
    // 3. BULK ORGANIZATION RENAME, MERGE & RETROACTIVE RULE STUDIO
    // ========================================================================

    private fun toTitleCaseWords(s: String): String =
        s.split(Regex("""\s+"""))
            .filter { it.isNotBlank() }
            .joinToString(" ") { w ->
                w.lowercase(Locale.US).replaceFirstChar { it.titlecase(Locale.US) }
            }

    fun evaluateOrganizationMergeCandidates(
        allEligibleTransactions: List<BudgetTransactionEntity>,
        existingRules: List<MerchantCleanupRule>,
    ): OrganizationMergeStudioReport {
        val expenses = allEligibleTransactions.filter { it.type == "EXPENSE" }
        val grouped = expenses
            .groupBy { tx -> HomeKeyPowerPlusEngine.normalizeMerchantKey(tx.title).take(16).trim() }
            .filterKeys { it.length >= 3 }

        val clusters = grouped.mapNotNull { (rootKey, txs) ->
            val variants = txs.map { it.title.trim() }.distinct()
            val hasMessyCode = variants.any {
                it.contains("*") || it.contains("#") || Regex("""\d{3,}""").containsMatchIn(it) ||
                    it.startsWith("POS ", ignoreCase = true) || it.startsWith("SQ ", ignoreCase = true) ||
                    it.startsWith("TST", ignoreCase = true)
            }
            if (variants.size < 2 && !hasMessyCode) return@mapNotNull null

            val dominantCat = txs.groupingBy { it.categoryId }.eachCount().maxByOrNull { it.value }?.key
                ?: "cat_shopping"
            val cleanSuggestion = toTitleCaseWords(rootKey)

            MessyOrganizationCluster(
                normalizedRootKey = rootKey,
                suggestedCleanName = cleanSuggestion,
                rawVariantTitles = variants.take(5),
                matchingTransactionCount = txs.size,
                totalHistoricalDollars = roundToCents(txs.sumOf { it.amount }),
                dominantCategoryId = dominantCat,
            )
        }.sortedWith(
            compareByDescending<MessyOrganizationCluster> { it.rawVariantTitles.size > 1 }
                .thenByDescending { it.matchingTransactionCount }
        )

        val multiCount = clusters.count { it.rawVariantTitles.size > 1 }
        val headline = when {
            clusters.isEmpty() ->
                "Organization names look clean! (${existingRules.size} active merchant rule(s)). You can still add a custom retroactive rename/category rule anytime."
            multiCount > 0 ->
                "Spotted $multiCount organization(s) with multiple bank merchant spellings — merge & recategorize all history in 1 tap."
            else ->
                "Spotted ${clusters.size} raw bank merchant code(s) (`TST*` / `#store` / `POS`) ready for 1-tap retroactive cleanup."
        }

        return OrganizationMergeStudioReport(
            clusters = clusters.take(10),
            savedRuleCount = existingRules.size,
            multiVariantClusterCount = multiCount,
            headlineSummary = headline,
        )
    }

    fun applyRetroactiveMergeToTransactions(
        allTransactions: List<BudgetTransactionEntity>,
        matchSubstring: String,
        cleanOrganizationName: String,
        targetCategoryId: String?,
        nowEpochMs: Long = System.currentTimeMillis(),
    ): List<BudgetTransactionEntity> {
        val needle = matchSubstring.trim().lowercase(Locale.US)
        val cleanTitle = cleanOrganizationName.trim()
        if (needle.length < 2 || cleanTitle.isBlank()) return emptyList()

        return allTransactions.mapNotNull { tx ->
            if (tx.type != "EXPENSE") return@mapNotNull null
            val normTitle = HomeKeyPowerPlusEngine.normalizeMerchantKey(tx.title)
            val rawLower = "${tx.title} ${tx.merchantRaw}".lowercase(Locale.US)
            if (!rawLower.contains(needle) && !normTitle.contains(needle)) return@mapNotNull null

            val nextCat = if (!targetCategoryId.isNullOrBlank()) targetCategoryId else tx.categoryId
            if (tx.title == cleanTitle && tx.categoryId == nextCat) return@mapNotNull null

            tx.copy(
                title = cleanTitle,
                merchantRaw = tx.merchantRaw.ifBlank { tx.title },
                categoryId = nextCat,
                pendingCloudSync = true,
                updatedAt = nowEpochMs,
            )
        }
    }

    // ========================================================================
    // 4. ANNUAL-BILLED SUBSCRIPTION RADAR & "COST-PER-USE" VALUE GRADER
    // ========================================================================

    fun parseUsageFrequencyMap(rawJson: String?): Map<String, String> {
        if (rawJson.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(rawJson)
            val out = LinkedHashMap<String, String>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = obj.optString(k).uppercase(Locale.US)
                if (k.isNotBlank() && v in setOf("DAILY", "WEEKLY", "MONTHLY", "RARELY")) {
                    out[k] = v
                }
            }
            out
        }.getOrDefault(emptyMap())
    }

    fun serializeUsageFrequencyMap(map: Map<String, String>): String {
        val obj = JSONObject()
        map.forEach { (k, v) -> if (k.isNotBlank()) obj.put(k, v) }
        return obj.toString()
    }

    fun evaluateAnnualSubsAndCostPerUseGrader(
        allEligibleTransactions: List<BudgetTransactionEntity>,
        recurringBills: List<RecurringBillEntity>,
        usageFrequencyJson: String?,
    ): AnnualSubAndValueGraderReport {
        val freqMap = parseUsageFrequencyMap(usageFrequencyJson)
        val rows = mutableListOf<GradedSubscriptionRow>()

        fun usesPerMonthFor(freq: String): Double = when (freq) {
            "DAILY" -> 30.0
            "WEEKLY" -> 4.33
            "MONTHLY" -> 1.0
            else -> 0.25 // RARELY (~3x/year)
        }

        fun gradeFor(costPerUse: Double, freq: String): Pair<String, String> = when {
            freq == "RARELY" || costPerUse >= 25.0 -> "D" to "D · Cut Candidate"
            costPerUse >= 10.0 -> "C" to "C · Review Value"
            costPerUse >= 2.50 -> "B" to "B · Solid Value"
            else -> "A" to "A · High Utility"
        }

        // 1. Detect annual-billed memberships/renewals from real checkbook history
        val annualCandidates = allEligibleTransactions
            .filter { tx ->
                tx.type == "EXPENSE" && tx.amount >= 35.0 &&
                    annualSubTokens.any { kw -> "${tx.title} ${tx.note}".lowercase(Locale.US).contains(kw) }
            }
            .groupBy { HomeKeyPowerPlusEngine.normalizeMerchantKey(it.title).take(18) }

        var annualMonthlySinkingSum = 0.0
        annualCandidates.forEach { (normKey, list) ->
            val latest = list.maxByOrNull { it.dateIso } ?: return@forEach
            val key = "annual_$normKey"
            val freq = freqMap[key] ?: "WEEKLY"
            val moEq = roundToCents(latest.amount / 12.0)
            annualMonthlySinkingSum += moEq
            val uses = usesPerMonthFor(freq)
            val cpu = roundToCents(moEq / uses)
            val (g, badge) = gradeFor(cpu, freq)
            val nextRenewal = runCatching { LocalDate.parse(latest.dateIso).plusYears(1).toString() }
                .getOrDefault(latest.dateIso)

            rows.add(
                GradedSubscriptionRow(
                    key = key,
                    title = latest.title,
                    billingCycleLabel = "Annual",
                    chargeAmount = roundToCents(latest.amount),
                    monthlyEquivalentDollars = moEq,
                    nextRenewalOrDueLabel = "Renews ~$nextRenewal",
                    usageFrequency = freq,
                    estimatedUsesPerMonth = uses,
                    costPerUseDollars = cpu,
                    valueGrade = g,
                    gradeBadgeLabel = badge,
                )
            )
        }

        // 2. Include discretionary / subscription recurring bills (skip core rent/debt/electric)
        recurringBills
            .filter { it.categoryId !in setOf("cat_rent", "cat_debt") }
            .forEach { bill ->
                val key = "bill_${bill.id}"
                val freq = freqMap[key] ?: "WEEKLY"
                val moEq = roundToCents(bill.amount)
                val uses = usesPerMonthFor(freq)
                val cpu = roundToCents(moEq / uses)
                val (g, badge) = gradeFor(cpu, freq)
                rows.add(
                    GradedSubscriptionRow(
                        key = key,
                        title = bill.title,
                        billingCycleLabel = "Monthly",
                        chargeAmount = moEq,
                        monthlyEquivalentDollars = moEq,
                        nextRenewalOrDueLabel = "Day ${bill.dueDayOfMonth} monthly",
                        usageFrequency = freq,
                        estimatedUsesPerMonth = uses,
                        costPerUseDollars = cpu,
                        valueGrade = g,
                        gradeBadgeLabel = badge,
                    )
                )
            }

        val sorted = rows.sortedWith(
            compareByDescending<GradedSubscriptionRow> { it.billingCycleLabel == "Annual" }
                .thenByDescending { it.costPerUseDollars }
        )
        val annualCount = sorted.count { it.billingCycleLabel == "Annual" }
        val cutRows = sorted.filter { it.valueGrade == "D" }
        val cutBoost = roundToCents(cutRows.sumOf { it.monthlyEquivalentDollars })

        val headline = when {
            sorted.isEmpty() ->
                "No annual memberships or recurring service bills spotted yet. HomeKey automatically flags yearly renewals (Prime, Costco, AAA, annual apps) as charges sync."
            cutRows.isNotEmpty() ->
                String.format(
                    Locale.US,
                    "%d annual renewal(s) ($%,.0f/mo sinking eq.) · Cutting %d low-use 'D' item(s) frees +$%,.0f/mo for your House HYSA!",
                    annualCount,
                    annualMonthlySinkingSum,
                    cutRows.size,
                    cutBoost,
                )
            else ->
                String.format(
                    Locale.US,
                    "Tracking %d service(s) (%d annual · $%,.0f/mo annual sinking eq.) — tap how often you use each to grade real cost-per-use.",
                    sorted.size,
                    annualCount,
                    annualMonthlySinkingSum,
                )
        }

        return AnnualSubAndValueGraderReport(
            rows = sorted,
            annualBilledCount = annualCount,
            totalAnnualSinkingMonthlyNeeded = roundToCents(annualMonthlySinkingSum),
            cutCandidateCount = cutRows.size,
            monthlyHouseBoostIfCutCandidatesTrimmed = cutBoost,
            headlineSummary = headline,
        )
    }

    // ========================================================================
    // 5. 4-PAY / 0%-PROMO INSTALLMENT SCHEDULE RADAR
    // ========================================================================

    fun parseInstallmentPlans(rawJson: String?): List<InstallmentPlanItem> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(rawJson)
            val out = mutableListOf<InstallmentPlanItem>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("id").trim()
                val title = o.optString("title").trim()
                val amt = o.optDouble("installmentAmount", 0.0)
                if (id.isBlank() || title.isBlank() || amt <= 0.0) continue
                out.add(
                    InstallmentPlanItem(
                        id = id,
                        title = title,
                        installmentAmount = roundToCents(amt),
                        totalInstallments = o.optInt("totalInstallments", 4).coerceIn(2, 48),
                        paidInstallments = o.optInt("paidInstallments", 1).coerceAtLeast(0),
                        cadenceDays = o.optInt("cadenceDays", 14).coerceIn(7, 31),
                        nextDraftDateIso = o.optString("nextDraftDateIso", LocalDate.now().plusDays(14).toString()),
                    )
                )
            }
            out
        }.getOrDefault(emptyList())
    }

    fun serializeInstallmentPlans(items: List<InstallmentPlanItem>): String {
        val arr = JSONArray()
        items.forEach { p ->
            arr.put(
                JSONObject()
                    .put("id", p.id)
                    .put("title", p.title)
                    .put("installmentAmount", roundToCents(p.installmentAmount))
                    .put("totalInstallments", p.totalInstallments)
                    .put("paidInstallments", p.paidInstallments)
                    .put("cadenceDays", p.cadenceDays)
                    .put("nextDraftDateIso", p.nextDraftDateIso)
            )
        }
        return arr.toString()
    }

    fun evaluateInstallmentScheduleRadar(
        savedPlansJson: String?,
        allEligibleTransactions: List<BudgetTransactionEntity>,
        baseline30dLowestChecking: Double,
        today: LocalDate = LocalDate.now(),
    ): InstallmentScheduleRadarReport {
        val plans = parseInstallmentPlans(savedPlansJson)
        val horizonEnd = today.plusDays(30)

        val activeRows = plans.mapNotNull { plan ->
            val remCount = (plan.totalInstallments - plan.paidInstallments).coerceAtLeast(0)
            if (remCount <= 0) return@mapNotNull null

            val firstNext = runCatching { LocalDate.parse(plan.nextDraftDateIso) }.getOrDefault(today.plusDays(14))
            val allRemainingDates = (0 until remCount).map { idx ->
                firstNext.plusDays((idx * plan.cadenceDays).toLong())
            }
            val datesIn30d = allRemainingDates
                .filter { !it.isBefore(today) && !it.isAfter(horizonEnd) }
                .map { it.toString() }
            val due30d = roundToCents(datesIn30d.size * plan.installmentAmount)

            EvaluatedInstallmentRow(
                plan = plan,
                remainingInstallments = remCount,
                remainingBalanceDollars = roundToCents(remCount * plan.installmentAmount),
                draftDatesInNext30Days = datesIn30d,
                dollarsDueInNext30Days = due30d,
                finalPayoffDateIso = allRemainingDates.last().toString(),
            )
        }.sortedBy { it.plan.nextDraftDateIso }

        val trackedTitlesLower = plans.map { it.title.lowercase(Locale.US).take(10) }
        val cutoff45d = today.minusDays(45).toString()
        val candidates = allEligibleTransactions
            .filter { tx ->
                tx.type == "EXPENSE" && tx.amount > 0.0 && tx.dateIso >= cutoff45d &&
                    installmentDetectRegex.containsMatchIn("${tx.title} ${tx.merchantRaw} ${tx.note}") &&
                    trackedTitlesLower.none { tracked -> tx.title.lowercase(Locale.US).contains(tracked) }
            }
            .take(4)
            .map { tx ->
                DetectedInstallmentCandidate(
                    transactionId = tx.id,
                    title = tx.title,
                    amount = roundToCents(tx.amount),
                    dateIso = tx.dateIso,
                )
            }

        val remBalanceTotal = roundToCents(activeRows.sumOf { it.remainingBalanceDollars })
        val next30dTotal = roundToCents(activeRows.sumOf { it.dollarsDueInNext30Days })
        val adjusted30dLow = roundToCents(baseline30dLowestChecking - next30dTotal)
        val breaks250 = next30dTotal > 0.0 && adjusted30dLow < 250.0

        val headline = when {
            activeRows.isEmpty() && candidates.isEmpty() ->
                "0 active 4-Pay or 0%-promo schedules — your 30-day Checking radar has zero hidden split-payment drafts."
            activeRows.isEmpty() && candidates.isNotEmpty() ->
                "Spotted ${candidates.size} possible 4-Pay charge(s) in recent activity — tap 'Track 4-Pay' to project remaining drafts onto your 30-day balance floor."
            breaks250 ->
                String.format(
                    Locale.US,
                    "Cushion Alert: $%,.2f in upcoming 30-day installment drafts drops your projected 30d Checking floor to $%,.2f (<$250 buffer)!",
                    next30dTotal,
                    adjusted30dLow,
                )
            else ->
                String.format(
                    Locale.US,
                    "$%,.2f due across %d installment plan(s) in the next 30 days · Adjusted 30d Checking floor: $%,.2f.",
                    next30dTotal,
                    activeRows.size,
                    adjusted30dLow,
                )
        }

        return InstallmentScheduleRadarReport(
            activeRows = activeRows,
            detectedUntrackedCandidates = candidates,
            totalRemainingInstallmentBalance = remBalanceTotal,
            next30DaysInstallmentDraftTotal = next30dTotal,
            baseline30dLowestChecking = roundToCents(baseline30dLowestChecking),
            installmentAdjusted30dLowestChecking = adjusted30dLow,
            breaks250CushionAfterInstallments = breaks250,
            headlineSummary = headline,
        )
    }

    // ========================================================================
    // 6. TAX-YEAR FINANCIAL & 1099-INT HYSA DIVIDEND SUMMARY EXPORTER
    // ========================================================================

    fun evaluateTaxYearAnd1099IntExporter(
        selectedTaxYear: String?,
        federalMarginalBracketPercent: Double,
        allEligibleTransactions: List<BudgetTransactionEntity>,
        houseDeposits: List<HouseDepositEntity>,
        categories: List<BudgetCategoryEntity>,
        today: LocalDate = LocalDate.now(),
    ): TaxYearAnd1099IntReport {
        val currentYr = today.year.toString()
        val txYears = allEligibleTransactions.mapNotNull { it.dateIso.take(4).takeIf { y -> y.length == 4 && y.all(Char::isDigit) } }
        val depYears = houseDeposits.mapNotNull { it.dateIso.take(4).takeIf { y -> y.length == 4 && y.all(Char::isDigit) } }
        val availYears = (txYears + depYears + currentYr).distinct().sortedDescending()
        val year = selectedTaxYear?.takeIf { it in availYears } ?: availYears.first()

        val yearTxs = allEligibleTransactions.filter { it.dateIso.startsWith(year) }
        val yearDeps = houseDeposits.filter { it.dateIso.startsWith(year) }

        val incomeTotal = roundToCents(yearTxs.filter { it.type == "INCOME" }.sumOf { it.amount })
        val expenseTotal = roundToCents(yearTxs.filter { it.type == "EXPENSE" }.sumOf { it.amount })
        val houseTransfersTotal = roundToCents(
            max(
                yearTxs.filter { it.type == "HOUSE_DEPOSIT" }.sumOf { it.amount },
                yearDeps.filter { it.sourceType != "INITIAL_BALANCE" }.sumOf { it.amount },
            )
        )
        val saveRate = if (incomeTotal > 0.0) {
            roundToCents(((incomeTotal - expenseTotal).coerceAtLeast(0.0) / incomeTotal) * 100.0)
        } else 0.0

        val depDivs = yearDeps
            .filter { it.sourceType == "HYSA_INTEREST" }
            .sumOf { it.amount }
        val txDivs = yearTxs
            .filter { tx ->
                tx.type in setOf("INCOME", "HOUSE_DEPOSIT") &&
                    (tx.title.contains("dividend", ignoreCase = true) ||
                        tx.title.contains("interest", ignoreCase = true))
            }
            .sumOf { it.amount }
        val postedHysaInterest = roundToCents(max(depDivs, txDivs))
        val triggers1099 = postedHysaInterest >= 10.0

        val fedPct = federalMarginalBracketPercent.coerceIn(10.0, 37.0)
        val paPct = 3.07 // Pennsylvania 3.07% flat personal income tax on bank/credit-union interest
        val combinedTaxOnInterest = roundToCents(postedHysaInterest * ((fedPct + paPct) / 100.0))
        val netAfterTaxYield = roundToCents((postedHysaInterest - combinedTaxOnInterest).coerceAtLeast(0.0))

        val catMap = categories.associateBy { it.id }
        val topCats = yearTxs
            .filter { it.type == "EXPENSE" }
            .groupBy { it.categoryId }
            .map { (catId, list) ->
                TaxCategoryYearSlice(
                    categoryId = catId,
                    categoryName = catMap[catId]?.name ?: catId,
                    totalDollars = roundToCents(list.sumOf { it.amount }),
                    transactionCount = list.size,
                )
            }
            .sortedByDescending { it.totalDollars }

        val exportPacket = buildString {
            appendLine("HOMEKEY BUDGET — $year TAX-YEAR & 1099-INT SUMMARY")
            appendLine("Generated: $today (Verified Diamond Vault Data Only)")
            appendLine("--------------------------------------------------")
            appendLine(String.format(Locale.US, "Verified %s Net Income Logged:     $%,.2f", year, incomeTotal))
            appendLine(String.format(Locale.US, "Verified %s Checkbook Expenses:    $%,.2f", year, expenseTotal))
            appendLine(String.format(Locale.US, "Verified %s House HYSA Deposits:   $%,.2f", year, houseTransfersTotal))
            appendLine(String.format(Locale.US, "Posted HYSA Dividends / Interest:  $%,.2f", postedHysaInterest))
            appendLine(
                String.format(
                    Locale.US,
                    "IRS Form 1099-INT Expected:        %s",
                    if (triggers1099) "YES (>= $10.00 threshold)" else "No (< $10.00 posted)",
                )
            )
            appendLine(
                String.format(
                    Locale.US,
                    "Est. Tax Set-Aside (%.0f%% Fed + 3.07%% PA): $%,.2f (Net Keep: $%,.2f)",
                    fedPct,
                    combinedTaxOnInterest,
                    netAfterTaxYield,
                )
            )
            if (topCats.isNotEmpty()) {
                appendLine("--------------------------------------------------")
                appendLine("$year Category Totals:")
                topCats.forEach { c ->
                    appendLine(String.format(Locale.US, " - %-26s $%,.2f (%d tx)", c.categoryName, c.totalDollars, c.transactionCount))
                }
            }
        }.trim()

        val headline = if (triggers1099) {
            String.format(
                Locale.US,
                "%s Form 1099-INT Watch: $%,.2f in posted HYSA dividends triggers a 1099-INT — set aside ~$%,.0f (%.0f%% Fed + 3.07%% PA) for tax time.",
                year,
                postedHysaInterest,
                combinedTaxOnInterest,
                fedPct,
            )
        } else {
            String.format(
                Locale.US,
                "%s Tax Summary Ready: $%,.0f income · $%,.0f expenses · $%,.2f posted HYSA dividends (<$10 IRS 1099-INT threshold so far).",
                year,
                incomeTotal,
                expenseTotal,
                postedHysaInterest,
            )
        }

        return TaxYearAnd1099IntReport(
            taxYear = year,
            availableTaxYears = availYears,
            verifiedIncomeTotal = incomeTotal,
            verifiedExpensesTotal = expenseTotal,
            verifiedHouseDepositsTotal = houseTransfersTotal,
            savingsAndHomeRatePercent = saveRate,
            postedHysaInterestYtd = postedHysaInterest,
            triggers1099IntThreshold = triggers1099,
            federalMarginalBracketPercent = roundToCents(fedPct),
            paStateInterestTaxPercent = paPct,
            estimatedFederalPlusPaTaxOnInterest = combinedTaxOnInterest,
            netAfterTaxHysaYield = netAfterTaxYield,
            topExpenseCategories = topCats.take(6),
            shareableTaxSummaryText = exportPacket,
            headlineSummary = headline,
        )
    }

    private fun roundToCents(v: Double): Double = (v * 100.0).roundToLong() / 100.0
}
