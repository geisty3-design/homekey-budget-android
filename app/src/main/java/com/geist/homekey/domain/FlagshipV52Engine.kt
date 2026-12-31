package com.geist.homekey.domain

import com.geist.homekey.data.BudgetCategoryEntity
import com.geist.homekey.data.BudgetTransactionEntity
import com.geist.homekey.data.HouseGoalEntity
import com.geist.homekey.data.RecurringBillEntity
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToLong

// ============================================================================
// WAVE 9 (v5.2.0) — ON-DEVICE DOCUMENT OCR & LOCAL FINANCIAL QUERY ANALYST
// Zero Cloud Uploads · Zero Artificial Data · Pure Deterministic Local Math
// ============================================================================

// 1. Paystub & W-2 Camera OCR Qualifying-Income Verifier (Fannie/Freddie 24-Mo Rule)
data class PaystubW2QualifyingIncomeReport(
    val hasScannedText: Boolean,
    val detectedDocType: String, // "PAYSTUB" | "W2_FORM" | "NONE"
    val detectedPayFrequency: String, // "BIWEEKLY" | "SEMIMONTHLY" | "WEEKLY" | "MONTHLY" | "ANNUAL_W2"
    val payPeriodsPerYear: Int,
    val extractedPeriodBaseGrossDollars: Double,
    val extractedPeriodOvertimeBonusDollars: Double,
    val extractedNetPayDollars: Double,
    val has24MonthVariableHistoryConfirmed: Boolean,
    val baseOnlyQualifyingMonthlyGrossDollars: Double,
    val fullWith24MoVariableMonthlyGrossDollars: Double,
    val annualizedBaseOnlyGrossDollars: Double,
    val annualizedFullQualifyingGrossDollars: Double,
    val maxHomeBuyingPowerBaseOnlyDollars: Double,
    val maxHomeBuyingPowerWithVariableDollars: Double,
    val statusHeadline: String,
)

// 2. Printed / PDF Bank Statement Table OCR Importer
data class ParsedStatementOcrRow(
    val rowId: String,
    val dateIso: String,
    val merchantTitle: String,
    val amountDollars: Double,
    val txType: String, // "EXPENSE" | "INCOME"
    val suggestedCategoryId: String,
    val alreadyExistsInCheckbook: Boolean,
)

data class BankStatementOcrParseReport(
    val parsedRows: List<ParsedStatementOcrRow>,
    val newImportableCount: Int,
    val duplicateSkippedCount: Int,
    val totalNewExpensesDollars: Double,
    val totalNewIncomeDollars: Double,
    val statusHeadline: String,
)

// 3. Instant Offline "Ask My Checkbook" Natural Search Analyst
data class OfflineCheckbookQueryMatchRow(
    val dateIso: String,
    val title: String,
    val categoryName: String,
    val amountDollars: Double,
    val type: String,
)

data class OfflineCheckbookQueryAnswer(
    val query: String,
    val intentLabel: String,
    val headlineAnswer: String,
    val detailExplanation: String,
    val primaryDollarFigure: Double,
    val matchedTransactionCount: Int,
    val topMatchedRows: List<OfflineCheckbookQueryMatchRow>,
    val suggestedQueries: List<String>,
)

// 4. PA Seller's Property Disclosure OCR Red-Flag Highlighter
data class PaDisclosureRedFlagHit(
    val code: String,
    val categoryTitle: String,
    val severity: String, // "HIGH" | "MEDIUM"
    val matchedKeyword: String,
    val contextSnippet: String,
    val recommendedPaInspectionAction: String,
)

data class PaSellerDisclosureOcrReport(
    val hasScannedText: Boolean,
    val riskGrade: String, // "NO_SCAN" | "CLEAN_SCAN" | "MODERATE_FOLLOWUP" | "HIGH_RISK_INSPECT"
    val riskBadgeLabel: String,
    val highSeverityCount: Int,
    val mediumSeverityCount: Int,
    val hits: List<PaDisclosureRedFlagHit>,
    val statusHeadline: String,
)

// 5. Weekly Deterministic "3 Smart Moves" Briefing
data class SmartMoveItem(
    val rank: Int,
    val tag: String, // "BILLS_SHIELD" | "PACE_DELTA" | "HOME_MOMENTUM"
    val title: String,
    val detail: String,
    val impactLabel: String,
    val targetToolKey: String,
    val isBuyerTool: Boolean,
)

data class WeeklyThreeSmartMovesReport(
    val moves: List<SmartMoveItem>,
    val generatedDateIso: String,
    val statusHeadline: String,
)

// 6. Trailing-3-Month Category Envelope Auto-Tuner
data class CategoryAutoTuneRow(
    val categoryId: String,
    val categoryName: String,
    val groupType: String,
    val currentMonthlyLimitDollars: Double,
    val trailing3MoAverageDollars: Double,
    val recommendedLimitDollars: Double,
    val monthlyDeltaDollars: Double,
    val actionTag: String, // "KEEP" | "TRIM_TO_FIT_GOAL" | "RAISE_REALISTIC" | "LOWER_SURPLUS"
)

data class Trailing3MonthAutoTunerReport(
    val monthsAnalyzedCount: Int,
    val verifiedMonthlyNetIncomeDollars: Double,
    val lockedMonthlyHomeGoalDollars: Double,
    val spendableEnvelopeCeilingDollars: Double,
    val currentTotalEnvelopeLimitsDollars: Double,
    val recommendedTotalEnvelopeLimitsDollars: Double,
    val rows: List<CategoryAutoTuneRow>,
    val statusHeadline: String,
)

object FlagshipV52Engine {

    private fun roundToCents(value: Double): Double =
        (value * 100.0).roundToLong() / 100.0

    private fun roundToNearestFive(value: Double): Double =
        ((value / 5.0).roundToLong() * 5.0).coerceAtLeast(10.0)

    // ------------------------------------------------------------------------
    // 1. Paystub & W-2 Camera OCR Qualifying-Income Verifier
    // ------------------------------------------------------------------------

    fun parseAndVerifyPaystubOrW2Income(
        rawOcrText: String?,
        overrideFrequency: String? = null,
        has24MonthVariableHistory: Boolean = false,
        existingMonthlyDebtsDollars: Double = 0.0,
        activeMortgageRatePercent: Double = 6.38,
        downPaymentPercent: Double = 20.0,
    ): PaystubW2QualifyingIncomeReport {
        val text = rawOcrText.orEmpty().trim()
        if (text.isEmpty()) {
            return PaystubW2QualifyingIncomeReport(
                hasScannedText = false,
                detectedDocType = "NONE",
                detectedPayFrequency = overrideFrequency ?: "BIWEEKLY",
                payPeriodsPerYear = 26,
                extractedPeriodBaseGrossDollars = 0.0,
                extractedPeriodOvertimeBonusDollars = 0.0,
                extractedNetPayDollars = 0.0,
                has24MonthVariableHistoryConfirmed = has24MonthVariableHistory,
                baseOnlyQualifyingMonthlyGrossDollars = 0.0,
                fullWith24MoVariableMonthlyGrossDollars = 0.0,
                annualizedBaseOnlyGrossDollars = 0.0,
                annualizedFullQualifyingGrossDollars = 0.0,
                maxHomeBuyingPowerBaseOnlyDollars = 0.0,
                maxHomeBuyingPowerWithVariableDollars = 0.0,
                statusHeadline = "Scan a paystub or W-2 with on-device ML Kit OCR (or paste text) to verify Fannie/Freddie lender-qualifying gross income.",
            )
        }

        val lower = text.lowercase(Locale.US)
        val isW2 = lower.contains("w-2") || lower.contains("wage and tax statement") || lower.contains("box 1")

        val detectedFreq = when {
            !overrideFrequency.isNullOrBlank() && overrideFrequency != "AUTO" -> overrideFrequency
            isW2 -> "ANNUAL_W2"
            lower.contains("semi-monthly") || lower.contains("semimonthly") -> "SEMIMONTHLY"
            lower.contains("bi-weekly") || lower.contains("biweekly") -> "BIWEEKLY"
            lower.contains("weekly") && !lower.contains("bi") -> "WEEKLY"
            lower.contains("monthly") -> "MONTHLY"
            else -> "BIWEEKLY"
        }

        val periods = when (detectedFreq) {
            "ANNUAL_W2" -> 1
            "WEEKLY" -> 52
            "BIWEEKLY" -> 26
            "SEMIMONTHLY" -> 24
            "MONTHLY" -> 12
            else -> 26
        }

        fun extractFirstAmountNear(patterns: List<Regex>): Double {
            for (rx in patterns) {
                val m = rx.find(text)
                if (m != null) {
                    val rawNum = m.groupValues.last().replace(",", "").replace("$", "").trim()
                    val v = rawNum.toDoubleOrNull()
                    if (v != null && v > 0.0) return roundToCents(v)
                }
            }
            return 0.0
        }

        val moneyToken = """\$?\s*([0-9]{1,3}(?:,[0-9]{3})+|[0-9]{3,6})(?:\.[0-9]{2})?"""
        val moneyWithCents = """\$?\s*([0-9]{1,3}(?:,[0-9]{3})*\.[0-9]{2}|[0-9]{2,6}\.[0-9]{2})"""

        val w2Wages = if (isW2) {
            extractFirstAmountNear(
                listOf(
                    Regex("""(?:wages,?\s*tips|box\s*1\b)[^\n0-9]{0,35}$moneyToken""", RegexOption.IGNORE_CASE),
                    Regex("""(?:social\s*security\s*wages|box\s*3\b)[^\n0-9]{0,35}$moneyToken""", RegexOption.IGNORE_CASE),
                )
            )
        } else 0.0

        val regularBase = if (isW2 && w2Wages > 0.0) {
            w2Wages
        } else {
            extractFirstAmountNear(
                listOf(
                    Regex("""(?:regular|base\s*pay|salary|hourly\s*pay)[^\n0-9]{0,30}$moneyWithCents""", RegexOption.IGNORE_CASE),
                    Regex("""(?:gross\s*pay|current\s*gross|total\s*gross)[^\n0-9]{0,30}$moneyWithCents""", RegexOption.IGNORE_CASE),
                )
            )
        }

        val overtimeBonus = extractFirstAmountNear(
            listOf(
                Regex("""(?:overtime|o/t\s*pay|ot\s*earnings)[^\n0-9]{0,30}$moneyWithCents""", RegexOption.IGNORE_CASE),
            )
        ) + extractFirstAmountNear(
            listOf(
                Regex("""(?:bonus|commission|shift\s*diff)[^\n0-9]{0,30}$moneyWithCents""", RegexOption.IGNORE_CASE),
            )
        )

        val totalGrossLine = extractFirstAmountNear(
            listOf(
                Regex("""(?:gross\s*pay|total\s*gross|current\s*gross)[^\n0-9]{0,30}$moneyWithCents""", RegexOption.IGNORE_CASE),
            )
        )

        val netPay = extractFirstAmountNear(
            listOf(
                Regex("""(?:net\s*pay|take\s*home|direct\s*deposit\s*total)[^\n0-9]{0,30}$moneyWithCents""", RegexOption.IGNORE_CASE),
            )
        )

        val effectiveBasePeriod = when {
            regularBase > 0.0 && totalGrossLine > regularBase && overtimeBonus > 0.0 -> regularBase
            regularBase > 0.0 -> regularBase
            totalGrossLine > overtimeBonus -> roundToCents(totalGrossLine - overtimeBonus)
            else -> totalGrossLine
        }

        val annualBase = roundToCents(effectiveBasePeriod * periods)
        val annualVariable = roundToCents(overtimeBonus * periods)
        val annualFull = roundToCents(annualBase + annualVariable)

        val monthlyBase = roundToCents(annualBase / 12.0)
        val monthlyFull = roundToCents(annualFull / 12.0)
        val lenderAcceptedMonthly = if (has24MonthVariableHistory) monthlyFull else monthlyBase

        fun maxHomePriceForGrossMonthly(monthlyGross: Double): Double {
            if (monthlyGross <= 0.0) return 0.0
            // Standard 36% back-end DTI allowance minus existing debts, ~78% of PITI allocated to P&I
            val maxPiti = ((monthlyGross * 0.36) - existingMonthlyDebtsDollars.coerceAtLeast(0.0)).coerceAtLeast(0.0)
            val maxPi = maxPiti * 0.78
            val r = (activeMortgageRatePercent.coerceAtLeast(2.0) / 100.0) / 12.0
            val n = 360
            val factor = (1.0 + r).pow(n)
            val maxLoan = if (r > 0) maxPi * (factor - 1.0) / (r * factor) else maxPi * n
            val ltvFrac = (1.0 - (downPaymentPercent.coerceIn(3.0, 80.0) / 100.0)).coerceAtLeast(0.1)
            return roundToCents(maxLoan / ltvFrac)
        }

        val powerBase = maxHomePriceForGrossMonthly(monthlyBase)
        val powerFull = maxHomePriceForGrossMonthly(monthlyFull)

        val headline = when {
            monthlyBase <= 0.0 && monthlyFull <= 0.0 ->
                "Could not locate labeled gross pay lines — check OCR text for 'Regular / Gross Pay / Net Pay' amounts."
            overtimeBonus > 0.0 && !has24MonthVariableHistory ->
                String.format(
                    Locale.US,
                    "Underwriter Alert: Base qualifying gross is $%,.0f/mo ($%,.0f/yr). Overtime/Bonus (+$%,.0f/mo) requires 24-month W-2 history to count!",
                    monthlyBase,
                    annualBase,
                    monthlyFull - monthlyBase,
                )
            else ->
                String.format(
                    Locale.US,
                    "Verified %s Qualifying Gross: $%,.0f/mo ($%,.0f/yr) -> supports up to ~$%,.0f PA home at 36%% DTI.",
                    if (isW2) "W-2" else detectedFreq,
                    lenderAcceptedMonthly,
                    lenderAcceptedMonthly * 12.0,
                    if (has24MonthVariableHistory) powerFull else powerBase,
                )
        }

        return PaystubW2QualifyingIncomeReport(
            hasScannedText = true,
            detectedDocType = if (isW2) "W2_FORM" else "PAYSTUB",
            detectedPayFrequency = detectedFreq,
            payPeriodsPerYear = periods,
            extractedPeriodBaseGrossDollars = effectiveBasePeriod,
            extractedPeriodOvertimeBonusDollars = roundToCents(overtimeBonus),
            extractedNetPayDollars = netPay,
            has24MonthVariableHistoryConfirmed = has24MonthVariableHistory,
            baseOnlyQualifyingMonthlyGrossDollars = monthlyBase,
            fullWith24MoVariableMonthlyGrossDollars = monthlyFull,
            annualizedBaseOnlyGrossDollars = annualBase,
            annualizedFullQualifyingGrossDollars = annualFull,
            maxHomeBuyingPowerBaseOnlyDollars = powerBase,
            maxHomeBuyingPowerWithVariableDollars = powerFull,
            statusHeadline = headline,
        )
    }

    // ------------------------------------------------------------------------
    // 2. Printed / PDF Bank Statement Table OCR Importer
    // ------------------------------------------------------------------------

    fun parseBankStatementOcrRows(
        rawStatementText: String?,
        existingTransactions: List<BudgetTransactionEntity>,
        categories: List<BudgetCategoryEntity>,
        referenceYear: Int = LocalDate.now().year,
    ): BankStatementOcrParseReport {
        val text = rawStatementText.orEmpty().trim()
        if (text.isEmpty()) {
            return BankStatementOcrParseReport(
                parsedRows = emptyList(),
                newImportableCount = 0,
                duplicateSkippedCount = 0,
                totalNewExpensesDollars = 0.0,
                totalNewIncomeDollars = 0.0,
                statusHeadline = "Scan a printed bank statement page or paste PDF statement lines to extract checkbook rows.",
            )
        }

        val existingFingerprints = existingTransactions.map { tx ->
            "${tx.dateIso}|${String.format(Locale.US, "%.2f", tx.amount)}|${tx.title.take(8).lowercase(Locale.US)}"
        }.toSet()

        val defaultCatId = categories.firstOrNull { it.id == "cat_shopping" }?.id
            ?: categories.firstOrNull()?.id
            ?: "cat_groceries"

        // Matches lines starting with YYYY-MM-DD or MM/DD/YYYY or MM/DD/YY or MM/DD followed by description and trailing amount
        val rowRegex = Regex(
            """^\s*(\d{4}-\d{2}-\d{2}|\d{1,2}/\d{1,2}(?:/\d{2,4})?)\s+(.+?)\s+(-?\$?\s*[0-9]{1,3}(?:,[0-9]{3})*\.[0-9]{2}|-?\$?\s*[0-9]+\.[0-9]{2})(\s*(?:CR|CREDIT|DR|DEBIT|\+|-))?\s*$""",
            RegexOption.IGNORE_CASE,
        )

        val rows = mutableListOf<ParsedStatementOcrRow>()
        text.lines().forEachIndexed { idx, rawLine ->
            val line = rawLine.trim()
            if (line.length < 10) return@forEachIndexed
            val lowerLine = line.lowercase(Locale.US)
            if (lowerLine.contains("beginning balance") ||
                lowerLine.contains("ending balance") ||
                lowerLine.contains("closing balance") ||
                lowerLine.contains("previous balance")
            ) return@forEachIndexed

            val m = rowRegex.find(line) ?: return@forEachIndexed
            val rawDate = m.groupValues[1].trim()
            val rawDesc = m.groupValues[2].trim().replace(Regex("""\s+"""), " ")
            val rawAmt = m.groupValues[3].replace("$", "").replace(",", "").replace(" ", "")
            val suffix = m.groupValues[4].trim().uppercase(Locale.US)

            val dateIso = normalizeStatementDate(rawDate, referenceYear) ?: return@forEachIndexed
            val signedVal = rawAmt.toDoubleOrNull() ?: return@forEachIndexed
            val absAmt = roundToCents(abs(signedVal))
            if (absAmt <= 0.0) return@forEachIndexed

            val isIncome = suffix in setOf("CR", "CREDIT", "+") ||
                rawDesc.contains("PAYROLL", ignoreCase = true) ||
                rawDesc.contains("DIRECT DEP", ignoreCase = true) ||
                rawDesc.contains("DIVIDEND", ignoreCase = true) ||
                (signedVal > 0 && rawLine.contains("+"))

            val txType = if (isIncome) "INCOME" else "EXPENSE"
            val catId = if (isIncome) "income" else guessCategoryForMerchant(rawDesc, defaultCatId)
            val fp = "$dateIso|${String.format(Locale.US, "%.2f", absAmt)}|${rawDesc.take(8).lowercase(Locale.US)}"
            val isDup = fp in existingFingerprints

            rows.add(
                ParsedStatementOcrRow(
                    rowId = "stmt_${idx}_${dateIso}_$absAmt",
                    dateIso = dateIso,
                    merchantTitle = rawDesc.take(60),
                    amountDollars = absAmt,
                    txType = txType,
                    suggestedCategoryId = catId,
                    alreadyExistsInCheckbook = isDup,
                )
            )
        }

        val newRows = rows.filterNot { it.alreadyExistsInCheckbook }
        val dupCount = rows.size - newRows.size
        val newExp = roundToCents(newRows.filter { it.txType == "EXPENSE" }.sumOf { it.amountDollars })
        val newInc = roundToCents(newRows.filter { it.txType == "INCOME" }.sumOf { it.amountDollars })

        val headline = if (rows.isEmpty()) {
            "No date + merchant + amount table lines detected yet. Try a clearer crop of the transaction columns."
        } else {
            String.format(
                Locale.US,
                "Extracted %d statement row(s): %d ready to import ($%,.2f expenses, $%,.2f deposits) · %d duplicate(s) skipped.",
                rows.size,
                newRows.size,
                newExp,
                newInc,
                dupCount,
            )
        }

        return BankStatementOcrParseReport(
            parsedRows = rows,
            newImportableCount = newRows.size,
            duplicateSkippedCount = dupCount,
            totalNewExpensesDollars = newExp,
            totalNewIncomeDollars = newInc,
            statusHeadline = headline,
        )
    }

    private fun normalizeStatementDate(raw: String, fallbackYear: Int): String? {
        if (raw.matches(Regex("""\d{4}-\d{2}-\d{2}"""))) {
            return runCatching { LocalDate.parse(raw).toString() }.getOrNull()
        }
        val parts = raw.split("/")
        if (parts.size !in 2..3) return null
        val m = parts[0].toIntOrNull() ?: return null
        val d = parts[1].toIntOrNull() ?: return null
        val y = when {
            parts.size == 2 -> fallbackYear
            parts[2].length == 2 -> 2000 + (parts[2].toIntOrNull() ?: return null)
            else -> parts[2].toIntOrNull() ?: return null
        }
        return runCatching { LocalDate.of(y, m, d).toString() }.getOrNull()
    }

    private fun guessCategoryForMerchant(desc: String, fallback: String): String {
        val d = desc.lowercase(Locale.US)
        return when {
            listOf("giant", "wegmans", "aldi", "trader joe", "grocery", "market", "acme", "weis").any { d.contains(it) } -> "cat_groceries"
            listOf("wawa", "sunoco", "sheetz", "exxon", "shell", "ezpass", "e-zpass", "turnpike", "auto").any { d.contains(it) } -> "cat_transport"
            listOf("peco", "ppl", "electric", "water", "sewer", "comcast", "xfinity", "verizon", "fios", "ugas", "ugi").any { d.contains(it) } -> "cat_utilities"
            listOf("starbucks", "coffee", "chipotle", "pizza", "cafe", "diner", "grill", "doordash", "uber eats", "restaurant").any { d.contains(it) } -> "cat_dining"
            listOf("netflix", "spotify", "youtube", "hulu", "apple.com/bill", "prime video").any { d.contains(it) } -> "cat_subscriptions"
            listOf("rent", "apartments", "mortgage").any { d.contains(it) } -> "cat_rent"
            else -> fallback
        }
    }

    // ------------------------------------------------------------------------
    // 3. Instant Offline "Ask My Checkbook" Natural Search Bar
    // ------------------------------------------------------------------------

    fun answerOfflineCheckbookQuery(
        rawQuery: String?,
        allEligibleTransactions: List<BudgetTransactionEntity>,
        categories: List<BudgetCategoryEntity>,
        today: LocalDate = LocalDate.now(),
    ): OfflineCheckbookQueryAnswer {
        val suggestions = listOf(
            "Total at Wawa in ${today.year}",
            "Largest expense this month",
            "Top 5 merchants",
            "How much on dining this month",
            "Total house deposits",
        )
        val q = rawQuery.orEmpty().trim()
        val catNameById = categories.associate { it.id to it.name }

        if (q.isEmpty()) {
            val totalTx = allEligibleTransactions.size
            val ytdSpent = roundToCents(
                allEligibleTransactions.filter { it.type == "EXPENSE" && it.dateIso.startsWith(today.year.toString()) }
                    .sumOf { it.amount }
            )
            return OfflineCheckbookQueryAnswer(
                query = "",
                intentLabel = "Ready Offline",
                headlineAnswer = "$totalTx verified checkbook entries indexed locally",
                detailExplanation = String.format(
                    Locale.US,
                    "Ask any question about merchants, categories, years, averages, or largest purchases (YTD %d expenses: $%,.2f). 100%% offline.",
                    today.year,
                    ytdSpent,
                ),
                primaryDollarFigure = ytdSpent,
                matchedTransactionCount = totalTx,
                topMatchedRows = emptyList(),
                suggestedQueries = suggestions,
            )
        }

        val lower = q.lowercase(Locale.US)
        val thisYm = YearMonth.from(today).toString()
        val lastYm = YearMonth.from(today).minusMonths(1).toString()
        val explicitYear = Regex("""\b(20\d{2})\b""").find(lower)?.groupValues?.get(1)
        val explicitYm = Regex("""\b(20\d{2}-\d{2})\b""").find(lower)?.groupValues?.get(1)

        // Time filter
        val timeFiltered = allEligibleTransactions.filter { tx ->
            when {
                explicitYm != null -> tx.monthKey == explicitYm
                lower.contains("this month") || lower.contains("mtd") -> tx.monthKey == thisYm
                lower.contains("last month") || lower.contains("prior month") -> tx.monthKey == lastYm
                lower.contains("this year") || lower.contains("ytd") -> tx.dateIso.startsWith(today.year.toString())
                lower.contains("last year") -> tx.dateIso.startsWith((today.year - 1).toString())
                explicitYear != null -> tx.dateIso.startsWith(explicitYear)
                else -> true
            }
        }
        val periodLabel = when {
            explicitYm != null -> explicitYm
            lower.contains("this month") || lower.contains("mtd") -> "this month ($thisYm)"
            lower.contains("last month") || lower.contains("prior month") -> "last month ($lastYm)"
            lower.contains("this year") || lower.contains("ytd") -> "${today.year} YTD"
            lower.contains("last year") -> "${today.year - 1}"
            explicitYear != null -> explicitYear
            else -> "all verified history"
        }

        // Intent A: Top merchants ranking
        if (lower.contains("top ") && (lower.contains("merchant") || lower.contains("organization") || lower.contains("place") || lower.contains("store")) ||
            lower.contains("where did my money go")
        ) {
            val grouped = timeFiltered
                .filter { it.type == "EXPENSE" }
                .groupBy { it.title.trim() }
                .map { (name, list) -> Triple(name, roundToCents(list.sumOf { it.amount }), list.size) }
                .sortedByDescending { it.second }
                .take(5)
            val topSum = roundToCents(grouped.sumOf { it.second })
            val topRows = grouped.map { (name, amt, cnt) ->
                OfflineCheckbookQueryMatchRow(
                    dateIso = "$cnt tx(s)",
                    title = name,
                    categoryName = "Merchant Total",
                    amountDollars = amt,
                    type = "EXPENSE",
                )
            }
            return OfflineCheckbookQueryAnswer(
                query = q,
                intentLabel = "Top Merchants ($periodLabel)",
                headlineAnswer = if (grouped.isEmpty()) "No expenses in $periodLabel"
                else String.format(Locale.US, "#1 %s ($%,.2f)", grouped.first().first, grouped.first().second),
                detailExplanation = if (grouped.isEmpty()) "No matching expense transactions found."
                else "Top ${grouped.size} merchants totaled ${String.format(Locale.US, "$%,.2f", topSum)} in $periodLabel.",
                primaryDollarFigure = grouped.firstOrNull()?.second ?: 0.0,
                matchedTransactionCount = grouped.sumOf { it.third },
                topMatchedRows = topRows,
                suggestedQueries = suggestions,
            )
        }

        // Intent B: House deposits / savings
        if (lower.contains("house deposit") || lower.contains("home deposit") || lower.contains("set aside")) {
            val matches = timeFiltered.filter { it.type == "HOUSE_DEPOSIT" }.sortedByDescending { it.dateIso }
            val sum = roundToCents(matches.sumOf { it.amount })
            return OfflineCheckbookQueryAnswer(
                query = q,
                intentLabel = "House HYSA Set-Asides ($periodLabel)",
                headlineAnswer = String.format(Locale.US, "$%,.2f across %d deposit(s)", sum, matches.size),
                detailExplanation = "Summed verified HOUSE_DEPOSIT checkbook entries for $periodLabel.",
                primaryDollarFigure = sum,
                matchedTransactionCount = matches.size,
                topMatchedRows = matches.take(6).map {
                    OfflineCheckbookQueryMatchRow(it.dateIso, it.title, "House HYSA", it.amount, it.type)
                },
                suggestedQueries = suggestions,
            )
        }

        // Intent C: Largest / Biggest single transaction
        if (lower.contains("largest") || lower.contains("biggest") || lower.contains("highest")) {
            val wantIncome = lower.contains("income") || lower.contains("paycheck")
            val pool = timeFiltered.filter { it.type == if (wantIncome) "INCOME" else "EXPENSE" }
                .sortedByDescending { it.amount }
            val top = pool.firstOrNull()
            return OfflineCheckbookQueryAnswer(
                query = q,
                intentLabel = "Largest ${if (wantIncome) "Income" else "Expense"} ($periodLabel)",
                headlineAnswer = if (top == null) "No matching entries in $periodLabel"
                else String.format(Locale.US, "$%,.2f at %s", top.amount, top.title),
                detailExplanation = if (top == null) "0 entries found."
                else "Recorded on ${top.dateIso} (${catNameById[top.categoryId] ?: top.categoryId}) out of ${pool.size} transaction(s).",
                primaryDollarFigure = top?.amount ?: 0.0,
                matchedTransactionCount = pool.size,
                topMatchedRows = pool.take(5).map {
                    OfflineCheckbookQueryMatchRow(it.dateIso, it.title, catNameById[it.categoryId] ?: "General", it.amount, it.type)
                },
                suggestedQueries = suggestions,
            )
        }

        // Intent D: Category match (e.g. "dining", "groceries", "utilities")
        val matchedCategory = categories.firstOrNull { cat ->
            val words = cat.name.lowercase(Locale.US).split(Regex("""[^a-z0-9]+""")).filter { it.length >= 3 }
            words.any { w -> lower.contains(w) }
        }

        // Extract possible merchant keyword (strip stop words, years, and operators)
        val stopWords = setOf(
            "total", "sum", "average", "avg", "mean", "how", "much", "did", "i", "we", "spend", "spent",
            "at", "on", "for", "in", "during", "from", "the", "my", "this", "last", "prior", "month", "year",
            "ytd", "mtd", "transactions", "expenses", "bills", "bill", "cost", "paid", "pay",
        )
        val merchantTokens = lower
            .replace(Regex("""20\d{2}(-\d{2})?"""), " ")
            .split(Regex("""[^a-z0-9]+"""))
            .filter { it.length >= 2 && it !in stopWords }

        val isAverageQuery = lower.contains("average") || lower.contains("avg")

        val matchedTxs = if (matchedCategory != null && merchantTokens.all { tok ->
                matchedCategory.name.lowercase(Locale.US).contains(tok)
            }
        ) {
            timeFiltered.filter { it.type == "EXPENSE" && it.categoryId == matchedCategory.id }
        } else if (merchantTokens.isNotEmpty()) {
            val needle = merchantTokens.joinToString(" ")
            val exactPhrase = timeFiltered.filter {
                it.title.lowercase(Locale.US).contains(needle) || it.merchantRaw.lowercase(Locale.US).contains(needle)
            }
            if (exactPhrase.isNotEmpty()) {
                exactPhrase
            } else {
                timeFiltered.filter { tx ->
                    val hay = "${tx.title} ${tx.merchantRaw} ${tx.note}".lowercase(Locale.US)
                    merchantTokens.all { tok -> hay.contains(tok) }
                }
            }
        } else if (matchedCategory != null) {
            timeFiltered.filter { it.type == "EXPENSE" && it.categoryId == matchedCategory.id }
        } else {
            timeFiltered.filter { it.type == "EXPENSE" }
        }.sortedByDescending { it.dateIso }

        val totalDollars = roundToCents(matchedTxs.sumOf { it.amount })
        val avgDollars = if (matchedTxs.isNotEmpty()) roundToCents(totalDollars / matchedTxs.size) else 0.0
        val primaryVal = if (isAverageQuery) avgDollars else totalDollars
        val targetLabel = matchedCategory?.name?.takeIf { merchantTokens.isEmpty() }
            ?: merchantTokens.joinToString(" ").replaceFirstChar { it.uppercase() }.ifBlank { "All Expenses" }

        val headline = when {
            matchedTxs.isEmpty() -> "0 matching transactions for \"$targetLabel\" ($periodLabel)"
            isAverageQuery -> String.format(Locale.US, "$%,.2f avg across %d entry/entries", avgDollars, matchedTxs.size)
            else -> String.format(Locale.US, "$%,.2f total across %d entry/entries", totalDollars, matchedTxs.size)
        }

        val detail = if (matchedTxs.isEmpty()) {
            "Checked ${timeFiltered.size} verified transaction(s) in $periodLabel — try a shorter merchant name."
        } else {
            String.format(
                Locale.US,
                "Total: $%,.2f · Average: $%,.2f · Range: %s to %s (%s).",
                totalDollars,
                avgDollars,
                matchedTxs.last().dateIso,
                matchedTxs.first().dateIso,
                periodLabel,
            )
        }

        return OfflineCheckbookQueryAnswer(
            query = q,
            intentLabel = "${if (isAverageQuery) "Average" else "Total"} · $targetLabel",
            headlineAnswer = headline,
            detailExplanation = detail,
            primaryDollarFigure = primaryVal,
            matchedTransactionCount = matchedTxs.size,
            topMatchedRows = matchedTxs.take(6).map {
                OfflineCheckbookQueryMatchRow(
                    dateIso = it.dateIso,
                    title = it.title,
                    categoryName = catNameById[it.categoryId] ?: it.type,
                    amountDollars = it.amount,
                    type = it.type,
                )
            },
            suggestedQueries = suggestions,
        )
    }

    // ------------------------------------------------------------------------
    // 4. PA Seller's Property Disclosure OCR Red-Flag Highlighter
    // ------------------------------------------------------------------------

    private data class PaDisclosureRule(
        val code: String,
        val title: String,
        val severity: String,
        val keywords: List<String>,
        val paAction: String,
    )

    private val PA_DISCLOSURE_RULES = listOf(
        PaDisclosureRule(
            code = "UNDERGROUND_OIL_TANK",
            title = "Buried / Abandoned Underground Oil Tank",
            severity = "HIGH",
            keywords = listOf("underground tank", "buried oil tank", "underground storage tank", "abandoned tank", "ust "),
            paAction = "Require soil-remediation clearance certificate or seller tank removal escrow prior to closing.",
        ),
        PaDisclosureRule(
            code = "LEGACY_WIRING_HAZARD",
            title = "Knob-and-Tube / Aluminum / Recalled Panel",
            severity = "HIGH",
            keywords = listOf("knob and tube", "knob-and-tube", "aluminum wiring", "federal pacific", "zinsco", "60 amp"),
            paAction = "Many PA HO-3 insurers deny active Knob-and-Tube! Obtain licensed electrician quote for BRI credit.",
        ),
        PaDisclosureRule(
            code = "STRUCTURAL_FOUNDATION",
            title = "Foundation Movement, Bowing Wall or Wood Pests",
            severity = "HIGH",
            keywords = listOf("foundation crack", "bowing", "structural movement", "settlement crack", "termite", "powderpost"),
            paAction = "Order PE structural engineer review + NPMA-33 wood-destroying insect certification.",
        ),
        PaDisclosureRule(
            code = "SEPTIC_WELL_SYSTEM",
            title = "PA Septic / Cesspool / Private Well Issue",
            severity = "HIGH",
            keywords = listOf("cesspool", "septic backup", "drainfield", "hydraulic load", "coliform", "nitrates", "failed perc"),
            paAction = "Add PSMA hydraulic load septic inspection + PA DEP potable water lab test contingency.",
        ),
        PaDisclosureRule(
            code = "BASEMENT_WATER_SEEPAGE",
            title = "Basement Water Intrusion / Sump Seepage",
            severity = "HIGH",
            keywords = listOf("water seepage", "basement water", "water intrusion", "dampness", "sump failure", "flooding"),
            paAction = "Inspect grading, French drain & battery-backup sump; ensure HO-3 policy includes Water/Sewer Backup rider.",
        ),
        PaDisclosureRule(
            code = "LEGACY_PLUMBING_PIPE",
            title = "Polybutylene / Galvanized / Cast-Iron Sewer",
            severity = "MEDIUM",
            keywords = listOf("polybutylene", "galvanized", "orangeburg", "tree root", "sewer lateral", "lead pipe"),
            paAction = "Order $275 HD sewer-lateral camera scope from house trap to street main.",
        ),
        PaDisclosureRule(
            code = "RADON_ENVIRONMENTAL",
            title = "PA Radon (>= 4.0 pCi/L), Asbestos or Mold",
            severity = "MEDIUM",
            keywords = listOf("radon", "pci/l", "asbestos", "vermiculite", "lead-based paint", "mold"),
            paAction = "Run 48-hr continuous PA DEP radon test; request ~$1,350 seller mitigation credit if >= 4.0 pCi/L.",
        ),
        PaDisclosureRule(
            code = "ROOF_STUCCO_MOISTURE",
            title = "Roof Leak, Flashing or SE-PA Stucco Moisture",
            severity = "MEDIUM",
            keywords = listOf("roof leak", "active leak", "ice dam", "stucco", "efis", "eifs", "missing shingle"),
            paAction = "Verify roof age & flashing; for 1995–2012 PA stucco exteriors, order invasive stucco moisture probe.",
        ),
        PaDisclosureRule(
            code = "MUNICIPAL_HOA_ASSESSMENT",
            title = "Special Assessment, Open Permit or U&O Issue",
            severity = "MEDIUM",
            keywords = listOf("special assessment", "unpermitted", "without permit", "code violation", "use and occupancy"),
            paAction = "Verify PA township Use & Occupancy (U&O) resale inspection requirements and HOA resale certificate.",
        ),
        PaDisclosureRule(
            code = "MINE_SUBSIDENCE_FLOOD",
            title = "PA Mine Subsidence / Sinkhole / FEMA Flood Zone",
            severity = "HIGH",
            keywords = listOf("mine subsidence", "sinkhole", "flood zone", "flood insurance", "100-year flood"),
            paAction = "Check FEMA flood map & PA DEP Mine Subsidence Insurance (MSI) eligibility before waiving contingencies.",
        ),
    )

    fun scanPaSellerDisclosureRedFlags(rawDisclosureText: String?): PaSellerDisclosureOcrReport {
        val text = rawDisclosureText.orEmpty().trim()
        if (text.isEmpty()) {
            return PaSellerDisclosureOcrReport(
                hasScannedText = false,
                riskGrade = "NO_SCAN",
                riskBadgeLabel = "Ready to Scan",
                highSeverityCount = 0,
                mediumSeverityCount = 0,
                hits = emptyList(),
                statusHeadline = "Photograph or paste pages from a PA Seller's Property Disclosure Statement to highlight hidden underwriting & inspection red flags.",
            )
        }

        val lower = text.lowercase(Locale.US)
        val hits = mutableListOf<PaDisclosureRedFlagHit>()

        for (rule in PA_DISCLOSURE_RULES) {
            val matchedKw = rule.keywords.firstOrNull { kw -> lower.contains(kw) } ?: continue
            val idx = lower.indexOf(matchedKw)
            // Ignore obvious negative checkboxes like "No knob and tube" or "None known: radon"
            val prefixWindow = lower.substring((idx - 22).coerceAtLeast(0), idx)
            val negated = Regex("""\b(no|none|never|not\s+aware|n/a)\s*[:\-]?\s*$""").containsMatchIn(prefixWindow)
            if (negated) continue

            val start = (idx - 35).coerceAtLeast(0)
            val end = (idx + matchedKw.length + 55).coerceAtMost(text.length)
            val snippet = text.substring(start, end).replace("\n", " ").trim()

            hits.add(
                PaDisclosureRedFlagHit(
                    code = rule.code,
                    categoryTitle = rule.title,
                    severity = rule.severity,
                    matchedKeyword = matchedKw,
                    contextSnippet = "…$snippet…",
                    recommendedPaInspectionAction = rule.paAction,
                )
            )
        }

        val highCount = hits.count { it.severity == "HIGH" }
        val medCount = hits.count { it.severity == "MEDIUM" }

        val (grade, badge, headline) = when {
            highCount > 0 -> Triple(
                "HIGH_RISK_INSPECT",
                "$highCount High-Risk Flag(s)",
                "High-Alert PA Disclosure: $highCount major red flag(s) and $medCount medium item(s) detected — review specialist addenda below before signing.",
            )
            medCount > 0 -> Triple(
                "MODERATE_FOLLOWUP",
                "$medCount Follow-Up(s)",
                "Detected $medCount PA disclosure item(s) to verify during your general/radon/sewer inspection window.",
            )
            else -> Triple(
                "CLEAN_SCAN",
                "0 Red Flags",
                "Clean Scan: 0 high-risk PA disclosure keywords triggered on this page (still complete full home + radon inspections).",
            )
        }

        return PaSellerDisclosureOcrReport(
            hasScannedText = true,
            riskGrade = grade,
            riskBadgeLabel = badge,
            highSeverityCount = highCount,
            mediumSeverityCount = medCount,
            hits = hits,
            statusHeadline = headline,
        )
    }

    // ------------------------------------------------------------------------
    // 5. Weekly Deterministic "3 Smart Moves" Briefing
    // ------------------------------------------------------------------------

    fun evaluateWeeklyThreeSmartMoves(
        selectedMonthKey: String,
        verifiedCheckingCashDollars: Double,
        recurringBills: List<RecurringBillEntity>,
        monthTransactions: List<BudgetTransactionEntity>,
        categories: List<BudgetCategoryEntity>,
        unspent7DayPulseSurplusDollars: Double,
        currentNoWantStreakDays: Int,
        today: LocalDate = LocalDate.now(),
    ): WeeklyThreeSmartMovesReport {
        val moves = mutableListOf<SmartMoveItem>()
        val dom = today.dayOfMonth

        // Move 1: 14-day upcoming bills vs. Checking floor
        val upcoming14dBills = recurringBills.filter { bill ->
            bill.lastPaidMonthKey != selectedMonthKey &&
                ((bill.dueDayOfMonth >= dom && bill.dueDayOfMonth <= dom + 14) ||
                    (dom > 18 && bill.dueDayOfMonth <= (dom + 14 - today.lengthOfMonth())))
        }
        val upcomingBillsSum = roundToCents(upcoming14dBills.sumOf { it.amount })
        val postBillsChecking = roundToCents(verifiedCheckingCashDollars - upcomingBillsSum)

        moves.add(
            if (upcoming14dBills.isNotEmpty()) {
                SmartMoveItem(
                    rank = 1,
                    tag = "BILLS_SHIELD",
                    title = if (postBillsChecking < 250.0) {
                        "Protect Checking Before ${upcoming14dBills.size} Upcoming Bill(s)"
                    } else {
                        "${upcoming14dBills.size} Upcoming 14-Day Bill(s) Covered"
                    },
                    detail = String.format(
                        Locale.US,
                        "$%,.0f due in the next 14 days (%s). Projected post-bill Checking floor: $%,.0f.",
                        upcomingBillsSum,
                        upcoming14dBills.take(2).joinToString(", ") { "${it.title} (Day ${it.dueDayOfMonth})" },
                        postBillsChecking,
                    ),
                    impactLabel = String.format(Locale.US, "$%,.0f Floor", postBillsChecking),
                    targetToolKey = "FORECAST_30D",
                    isBuyerTool = false,
                )
            } else {
                SmartMoveItem(
                    rank = 1,
                    tag = "BILLS_SHIELD",
                    title = "14-Day Bill Window Clear",
                    detail = String.format(
                        Locale.US,
                        "All near-term recurring bills are marked clear for %s · Verified Checking stands at $%,.0f.",
                        selectedMonthKey,
                        verifiedCheckingCashDollars,
                    ),
                    impactLabel = "All Clear",
                    targetToolKey = "FORECAST_30D",
                    isBuyerTool = false,
                )
            }
        )

        // Move 2: Biggest category envelope pace delta
        val monthFraction = (dom.toDouble() / today.lengthOfMonth().toDouble()).coerceIn(0.1, 1.0)
        val spendByCat = monthTransactions.filter { it.type == "EXPENSE" }
            .groupBy { it.categoryId }
            .mapValues { (_, l) -> l.sumOf { it.amount } }
        val hottestWantOrNeed = categories
            .filter { it.groupType != "DEBT" && it.monthlyLimit > 0.0 && it.id != "cat_rent" }
            .maxByOrNull { cat -> (spendByCat[cat.id] ?: 0.0) / cat.monthlyLimit }

        if (hottestWantOrNeed != null) {
            val spent = roundToCents(spendByCat[hottestWantOrNeed.id] ?: 0.0)
            val usedRatio = spent / hottestWantOrNeed.monthlyLimit
            moves.add(
                SmartMoveItem(
                    rank = 2,
                    tag = "PACE_DELTA",
                    title = if (usedRatio > monthFraction + 0.15) {
                        "Cool Down ${hottestWantOrNeed.name} (${(usedRatio * 100).toInt()}% Used)"
                    } else {
                        "${hottestWantOrNeed.name} Pacing On Track (${(usedRatio * 100).toInt()}%)"
                    },
                    detail = String.format(
                        Locale.US,
                        "$%,.0f of $%,.0f spent at %d%% through the month (%s$%,.0f left until next month).",
                        spent,
                        hottestWantOrNeed.monthlyLimit,
                        (monthFraction * 100).toInt(),
                        if (hottestWantOrNeed.monthlyLimit >= spent) "" else "-",
                        abs(hottestWantOrNeed.monthlyLimit - spent),
                    ),
                    impactLabel = "${(usedRatio * 100).toInt()}% Cap",
                    targetToolKey = "ENVELOPE_AUTO_TUNER",
                    isBuyerTool = false,
                )
            )
        } else {
            moves.add(
                SmartMoveItem(
                    rank = 2,
                    tag = "PACE_DELTA",
                    title = "Tune Category Envelopes From Real 90-Day Data",
                    detail = "Run the Trailing-3-Month Envelope Auto-Tuner to right-size your monthly budget caps.",
                    impactLabel = "Auto-Tune",
                    targetToolKey = "ENVELOPE_AUTO_TUNER",
                    isBuyerTool = false,
                )
            )
        }

        // Move 3: House-fund & streak momentum
        val pulseSweep = roundToCents((unspent7DayPulseSurplusDollars.coerceAtLeast(0.0)) * 0.5)
        moves.add(
            if (pulseSweep >= 15.0) {
                SmartMoveItem(
                    rank = 3,
                    tag = "HOME_MOMENTUM",
                    title = "Skim +${String.format(Locale.US, "$%,.0f", pulseSweep)} Unspent 7-Day Surplus to House HYSA",
                    detail = String.format(
                        Locale.US,
                        "You stayed $%,.0f under your 7-day safe pulse allowance (${currentNoWantStreakDays}d Zero-Wants streak). Sweep 50%% straight to Home cash!",
                        unspent7DayPulseSurplusDollars,
                    ),
                    impactLabel = String.format(Locale.US, "+$%,.0f", pulseSweep),
                    targetToolKey = "ROUNDUP_PULSE_SKIM",
                    isBuyerTool = false,
                )
            } else {
                SmartMoveItem(
                    rank = 3,
                    tag = "HOME_MOMENTUM",
                    title = "Check AZEO Card Statement Cut Dates for +FICO Pricing",
                    detail = "Paying revolving cards 3 days before statement closing dates keeps reported bureau utilization <1%.",
                    impactLabel = "<1% Util",
                    targetToolKey = "AZEO_STATEMENT_FICO",
                    isBuyerTool = true,
                )
            }
        )

        return WeeklyThreeSmartMovesReport(
            moves = moves,
            generatedDateIso = today.toString(),
            statusHeadline = "3 deterministic moves generated offline from your live Diamond Checking floor, MTD pace & 7-day pulse.",
        )
    }

    // ------------------------------------------------------------------------
    // 6. Trailing-3-Month Category Envelope Auto-Tuner (Locks Home Goal First!)
    // ------------------------------------------------------------------------

    fun evaluateTrailing3MonthEnvelopeAutoTuner(
        allEligibleTransactions: List<BudgetTransactionEntity>,
        categories: List<BudgetCategoryEntity>,
        goal: HouseGoalEntity,
        verifiedAvgMonthlyIncomeDollars: Double,
        referenceMonth: YearMonth = YearMonth.now(),
    ): Trailing3MonthAutoTunerReport {
        val trailingMonths = setOf(
            referenceMonth.toString(),
            referenceMonth.minusMonths(1).toString(),
            referenceMonth.minusMonths(2).toString(),
        )
        val trailingExpenses = allEligibleTransactions.filter {
            it.type == "EXPENSE" && it.monthKey in trailingMonths
        }
        val distinctMonthsPresent = trailingExpenses.map { it.monthKey }.distinct().size.coerceAtLeast(1)

        val netIncome = verifiedAvgMonthlyIncomeDollars.takeIf { it > 500.0 } ?: goal.monthlyNetTakeHome
        val lockedHomeTarget = roundToCents(goal.plannedMonthlyContribution.coerceAtLeast(0.0))
        val spendableCeiling = roundToCents((netIncome - lockedHomeTarget).coerceAtLeast(500.0))

        // Compute raw trailing average per category
        val rawAvgByCat = categories.associate { cat ->
            val catSum = trailingExpenses.filter { it.categoryId == cat.id }.sumOf { it.amount }
            val avg = if (catSum > 0.0) roundToCents(catSum / distinctMonthsPresent.toDouble()) else cat.monthlyLimit
            cat.id to avg
        }

        // Needs & Debts get realistic 103% of trailing average (or current limit if no data); Wants scale to fit spendableCeiling!
        val fixedNeedsAndDebts = categories.filter { it.groupType != "WANT" }.sumOf { cat ->
            val avg = rawAvgByCat[cat.id] ?: cat.monthlyLimit
            if (trailingExpenses.any { it.categoryId == cat.id }) roundToNearestFive(avg * 1.03) else cat.monthlyLimit
        }
        val rawWantsTotal = categories.filter { it.groupType == "WANT" }.sumOf { cat ->
            rawAvgByCat[cat.id] ?: cat.monthlyLimit
        }
        val remainingForWants = (spendableCeiling - fixedNeedsAndDebts).coerceAtLeast(150.0)
        val wantScale = if (rawWantsTotal > remainingForWants && rawWantsTotal > 0.0) {
            (remainingForWants / rawWantsTotal).coerceIn(0.45, 1.0)
        } else 1.0

        val rows = categories.sortedBy { it.sortOrder }.map { cat ->
            val hasData = trailingExpenses.any { it.categoryId == cat.id }
            val trailingAvg = roundToCents(
                if (hasData) (rawAvgByCat[cat.id] ?: 0.0) else 0.0
            )
            val rec = when {
                !hasData -> cat.monthlyLimit
                cat.groupType == "WANT" -> roundToNearestFive(trailingAvg * wantScale)
                else -> roundToNearestFive(trailingAvg * 1.03)
            }
            val delta = roundToCents(rec - cat.monthlyLimit)
            val tag = when {
                abs(delta) < 10.0 -> "KEEP"
                cat.groupType == "WANT" && delta < 0 -> "TRIM_TO_FIT_GOAL"
                delta > 0 -> "RAISE_REALISTIC"
                else -> "LOWER_SURPLUS"
            }
            CategoryAutoTuneRow(
                categoryId = cat.id,
                categoryName = cat.name,
                groupType = cat.groupType,
                currentMonthlyLimitDollars = roundToCents(cat.monthlyLimit),
                trailing3MoAverageDollars = trailingAvg,
                recommendedLimitDollars = rec,
                monthlyDeltaDollars = delta,
                actionTag = tag,
            )
        }

        val curTotal = roundToCents(rows.sumOf { it.currentMonthlyLimitDollars })
        val recTotal = roundToCents(rows.sumOf { it.recommendedLimitDollars })

        val headline = if (trailingExpenses.isEmpty()) {
            "Log or sync checkbook expenses across 1–3 months to unlock personalized trailing-90-day envelope tuning."
        } else {
            String.format(
                Locale.US,
                "Locked $%,.0f/mo Home HYSA goal first -> tuned %d envelopes from $%,.0f/mo to $%,.0f/mo using %d month(s) of real Diamond spending.",
                lockedHomeTarget,
                rows.count { it.actionTag != "KEEP" },
                curTotal,
                recTotal,
                distinctMonthsPresent,
            )
        }

        return Trailing3MonthAutoTunerReport(
            monthsAnalyzedCount = if (trailingExpenses.isEmpty()) 0 else distinctMonthsPresent,
            verifiedMonthlyNetIncomeDollars = roundToCents(netIncome),
            lockedMonthlyHomeGoalDollars = lockedHomeTarget,
            spendableEnvelopeCeilingDollars = spendableCeiling,
            currentTotalEnvelopeLimitsDollars = curTotal,
            recommendedTotalEnvelopeLimitsDollars = recTotal,
            rows = rows,
            statusHeadline = headline,
        )
    }
}
