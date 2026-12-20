package com.geist.homekey.domain

import com.geist.homekey.data.BudgetCategoryEntity
import com.geist.homekey.data.BudgetTransactionEntity
import com.geist.homekey.data.FinancialAccountEntity
import com.geist.homekey.data.HouseGoalEntity
import com.geist.homekey.data.RecurringBillEntity
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.pow

// ============================================================================
// 1. AUTO-DETECT RECURRING BILLS FROM REAL DIAMOND TRANSACTIONS
// ============================================================================

data class DetectedRecurringBillCandidate(
    val merchantKey: String,
    val displayTitle: String,
    val averageAmount: Double,
    val estimatedDueDay: Int,
    val categoryId: String,
    val occurrences: Int,
    val monthsSeen: Int,
    val confidenceLabel: String,
)

// ============================================================================
// 2. DIAMOND SAFE-TO-MOVE PAYDAY TRANSFER PLANNER
// ============================================================================

data class SafeHouseTransferPlan(
    val diamondCheckingAvailable: Double,
    val upcomingBillsBeforeNextPayday: Double,
    val upcomingBillsCount: Int,
    val checkingSafetyBuffer: Double,
    val safeToTransferToHouseToday: Double,
    val nextPaydayIso: String,
    val daysUntilNextPayday: Long,
    val statusLabel: String,
    val isTight: Boolean,
)

// ============================================================================
// 3. PA CLOSING COST, TRANSFER TAX (1% SPLIT) & 2-1 BUYDOWN / SELLER-ASSIST
// ============================================================================

data class PaClosingAndBuydownReport(
    val homePrice: Double,
    val downPaymentDollars: Double,
    val buyerTransferTaxPercent: Double,
    val buyerTransferTaxDollars: Double,
    val titleAndLenderFeesDollars: Double,
    val escrowAndPrepaidsDollars: Double,
    val grossCashToCloseBeforeAssist: Double,
    val sellerAssistDollars: Double,
    val netCashToCloseAfterAssist: Double,
    // Price-cut vs. Seller-assist comparison
    val priceCutMonthlyPi: Double,
    val assistBuydownYear1Pi: Double,
    val assistBuydownYear2Pi: Double,
    val permanentPiAtBaseRate: Double,
    val year1MonthlySavingsWithBuydown: Double,
    val year2MonthlySavingsWithBuydown: Double,
    val buydownTotal2YrSubsidy: Double,
    val priceCutSavingsOver5Yrs: Double,
    val winnerLabel: String,
)

// ============================================================================
// 4. LENDER QUOTE / LOAN-ESTIMATE (LE) COMPARATOR
// ============================================================================

data class LenderQuoteInput(
    val lenderName: String,
    val interestRatePercent: Double,
    val originationAndPointsDollars: Double,
    val lenderCreditDollars: Double,
)

data class LenderQuoteComparison(
    val lenderAMonthlyPi: Double,
    val lenderBMonthlyPi: Double,
    val lenderANetUpfrontFees: Double,
    val lenderBNetUpfrontFees: Double,
    val lenderA5YrTotalCost: Double,
    val lenderB5YrTotalCost: Double,
    val monthlyPaymentDelta: Double, // positive = B is cheaper/mo
    val breakEvenMonths: Int?,
    val winningLenderName: String,
    val summaryLabel: String,
)

// ============================================================================
// 5. MERCHANT CLEANUP / AUTO-CATEGORIZATION RULE
// ============================================================================

data class MerchantCleanupRule(
    val matchSubstring: String,
    val cleanDisplayName: String,
    val categoryId: String,
)

object HomeKeyPowerPlusEngine {

    private val noiseTokensRegex = Regex("""\b(pos|debit|ach|purchase|card|visa|sq|tst|chk|pending|recurring|autopay|#?\d{3,})\b""", RegexOption.IGNORE_CASE)

    fun normalizeMerchantKey(raw: String): String {
        val cleaned = raw
            .replace(noiseTokensRegex, " ")
            .replace(Regex("[^a-zA-Z0-9 ]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .lowercase(Locale.US)
        return cleaned.take(28).trim()
    }

    fun applyMerchantRules(
        rawTitle: String,
        fallbackCategoryId: String,
        rules: List<MerchantCleanupRule>,
    ): Pair<String, String> {
        val lower = rawTitle.lowercase(Locale.US)
        for (rule in rules) {
            if (rule.matchSubstring.isNotBlank() && lower.contains(rule.matchSubstring.lowercase(Locale.US))) {
                return rule.cleanDisplayName.ifBlank { rawTitle } to rule.categoryId.ifBlank { fallbackCategoryId }
            }
        }
        return rawTitle to fallbackCategoryId
    }

    fun serializeMerchantRules(rules: List<MerchantCleanupRule>): String {
        return rules.joinToString("\n") { r ->
            val a = r.matchSubstring.replace("|", " ").trim()
            val b = r.cleanDisplayName.replace("|", " ").trim()
            val c = r.categoryId.replace("|", " ").trim()
            "$a|$b|$c"
        }
    }

    fun parseMerchantRules(raw: String?): List<MerchantCleanupRule> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.lines()
            .mapNotNull { line ->
                val parts = line.split("|")
                if (parts.size < 3) return@mapNotNull null
                val match = parts[0].trim()
                val display = parts[1].trim()
                val cat = parts[2].trim()
                if (match.isBlank() || cat.isBlank()) null
                else MerchantCleanupRule(match, display.ifBlank { match }, cat)
            }
    }

    fun detectRecurringBillsFromTransactions(
        transactions: List<BudgetTransactionEntity>,
        existingBills: List<RecurringBillEntity>,
    ): List<DetectedRecurringBillCandidate> {
        val existingKeys = existingBills.map { normalizeMerchantKey(it.title) }.filter { it.isNotBlank() }.toSet()
        val expenses = transactions.filter { it.type == "EXPENSE" && it.amount >= 5.0 }
        if (expenses.isEmpty()) return emptyList()

        val grouped = expenses.groupBy { normalizeMerchantKey(it.title.ifBlank { it.merchantRaw }) }
            .filterKeys { it.length >= 3 }

        val candidates = mutableListOf<DetectedRecurringBillCandidate>()
        for ((key, txs) in grouped) {
            // Skip already-tracked bills
            if (existingKeys.any { it.contains(key) || key.contains(it) }) continue
            val distinctMonths = txs.map { it.monthKey }.distinct()
            if (txs.size < 2 || distinctMonths.size < 2) continue

            val avgAmt = txs.map { it.amount }.average()
            val maxDeviation = txs.maxOf { abs(it.amount - avgAmt) / avgAmt.coerceAtLeast(1.0) }
            if (maxDeviation > 0.25) continue // Exclude wildly variable merchants like groceries

            val dueDays = txs.mapNotNull { runCatching { LocalDate.parse(it.dateIso).dayOfMonth }.getOrNull() }
            val estDay = if (dueDays.isNotEmpty()) dueDays.average().toInt().coerceIn(1, 28) else 1
            val dominantCat = txs.groupingBy { it.categoryId }.eachCount().maxByOrNull { it.value }?.key ?: "cat_subscriptions"
            val sampleTitle = txs.maxByOrNull { it.dateIso }?.title?.trim().orEmpty()
            val label = when {
                distinctMonths.size >= 3 && maxDeviation <= 0.05 -> "High confidence"
                maxDeviation <= 0.12 -> "Likely recurring"
                else -> "Possible bill"
            }

            candidates.add(
                DetectedRecurringBillCandidate(
                    merchantKey = key,
                    displayTitle = sampleTitle.ifBlank { key.replaceFirstChar { it.uppercase() } },
                    averageAmount = avgAmt,
                    estimatedDueDay = estDay,
                    categoryId = dominantCat,
                    occurrences = txs.size,
                    monthsSeen = distinctMonths.size,
                    confidenceLabel = label,
                )
            )
        }
        return candidates.sortedByDescending { it.monthsSeen * 1000 + it.averageAmount }
    }

    fun computeSafeHouseTransfer(
        eligibleDiamondAccounts: List<FinancialAccountEntity>,
        recurringBills: List<RecurringBillEntity>,
        checkingSafetyBuffer: Double = 500.0,
        paydayDayOfMonth: Int = 15,
        today: LocalDate = LocalDate.now(),
    ): SafeHouseTransferPlan {
        val checkingCash = eligibleDiamondAccounts
            .filter { it.accountType == "CHECKING" }
            .sumOf { it.currentBalance.coerceAtLeast(0.0) }

        val currentYm = YearMonth.from(today)
        val nextPayday = if (today.dayOfMonth < paydayDayOfMonth.coerceIn(1, 28)) {
            currentYm.atDay(paydayDayOfMonth.coerceIn(1, 28))
        } else {
            val secondPayday = (paydayDayOfMonth + 15).coerceAtMost(currentYm.lengthOfMonth())
            if (today.dayOfMonth < secondPayday) {
                currentYm.atDay(secondPayday)
            } else {
                currentYm.plusMonths(1).atDay(paydayDayOfMonth.coerceIn(1, 28))
            }
        }
        val daysToPayday = ChronoUnit.DAYS.between(today, nextPayday).coerceAtLeast(1)

        var upcomingTotal = 0.0
        var upcomingCount = 0
        for (bill in recurringBills) {
            val dueThisMonth = currentYm.atDay(bill.dueDayOfMonth.coerceIn(1, currentYm.lengthOfMonth()))
            val paidThisMonth = bill.lastPaidMonthKey == currentYm.toString()
            val candidateDate = if (!paidThisMonth && !dueThisMonth.isBefore(today)) {
                dueThisMonth
            } else {
                val nm = currentYm.plusMonths(1)
                nm.atDay(bill.dueDayOfMonth.coerceIn(1, nm.lengthOfMonth()))
            }
            if (!candidateDate.isAfter(nextPayday)) {
                upcomingTotal += bill.amount.coerceAtLeast(0.0)
                upcomingCount++
            }
        }

        val buffer = checkingSafetyBuffer.coerceAtLeast(0.0)
        val safeMove = (checkingCash - upcomingTotal - buffer).coerceAtLeast(0.0)
        val isTight = safeMove <= 0.0 && checkingCash > 0.0
        val label = when {
            checkingCash <= 0.0 -> "Link Diamond Checking to calculate"
            safeMove >= 250.0 -> "Safe to move today — bills & $${buffer.toInt()} buffer reserved"
            safeMove > 0.0 -> "Small cushion left after upcoming bills"
            else -> "Hold — reserve cash for bills due before payday"
        }

        return SafeHouseTransferPlan(
            diamondCheckingAvailable = checkingCash,
            upcomingBillsBeforeNextPayday = upcomingTotal,
            upcomingBillsCount = upcomingCount,
            checkingSafetyBuffer = buffer,
            safeToTransferToHouseToday = safeMove,
            nextPaydayIso = nextPayday.toString(),
            daysUntilNextPayday = daysToPayday,
            statusLabel = label,
            isTight = isTight,
        )
    }

    fun computePaClosingAndBuydown(
        homePrice: Double,
        downPaymentPercent: Double,
        baseInterestRatePercent: Double,
        termYears: Int = 30,
        buyerTransferTaxPercent: Double = 1.0, // PA typical 2% split 1% buyer / 1% seller
        sellerAssistDollars: Double = 10_000.0,
    ): PaClosingAndBuydownReport {
        val price = homePrice.coerceAtLeast(50_000.0)
        val downPct = downPaymentPercent.coerceIn(0.0, 100.0)
        val downDollars = price * (downPct / 100.0)
        val loanPrincipal = (price - downDollars).coerceAtLeast(0.0)
        val transferTax = price * (buyerTransferTaxPercent.coerceIn(0.0, 5.0) / 100.0)
        val titleAndLender = max(2_800.0, price * 0.0135)
        val escrowPrepaids = max(2_200.0, price * 0.0115)
        val grossCash = downDollars + transferTax + titleAndLender + escrowPrepaids
        val assist = sellerAssistDollars.coerceAtLeast(0.0)
        val netCash = (grossCash - assist).coerceAtLeast(downDollars)

        val basePi = monthlyPi(loanPrincipal, baseInterestRatePercent, termYears)
        val yr1Pi = monthlyPi(loanPrincipal, (baseInterestRatePercent - 2.0).coerceAtLeast(0.5), termYears)
        val yr2Pi = monthlyPi(loanPrincipal, (baseInterestRatePercent - 1.0).coerceAtLeast(0.5), termYears)
        val yr1Save = (basePi - yr1Pi).coerceAtLeast(0.0)
        val yr2Save = (basePi - yr2Pi).coerceAtLeast(0.0)
        val twoYrSubsidy = (yr1Save + yr2Save) * 12.0

        val reducedLoan = ((price - assist).coerceAtLeast(0.0) * (1.0 - downPct / 100.0)).coerceAtLeast(0.0)
        val priceCutPi = monthlyPi(reducedLoan, baseInterestRatePercent, termYears)
        val priceCut5YrSavings = (basePi - priceCutPi).coerceAtLeast(0.0) * 60.0

        val winner = if (twoYrSubsidy >= priceCut5YrSavings) {
            "2-1 Buydown / Seller Assist saves more over 5 yrs"
        } else {
            "Direct Price Cut saves more over 5 yrs"
        }

        return PaClosingAndBuydownReport(
            homePrice = price,
            downPaymentDollars = downDollars,
            buyerTransferTaxPercent = buyerTransferTaxPercent,
            buyerTransferTaxDollars = transferTax,
            titleAndLenderFeesDollars = titleAndLender,
            escrowAndPrepaidsDollars = escrowPrepaids,
            grossCashToCloseBeforeAssist = grossCash,
            sellerAssistDollars = assist,
            netCashToCloseAfterAssist = netCash,
            priceCutMonthlyPi = priceCutPi,
            assistBuydownYear1Pi = yr1Pi,
            assistBuydownYear2Pi = yr2Pi,
            permanentPiAtBaseRate = basePi,
            year1MonthlySavingsWithBuydown = yr1Save,
            year2MonthlySavingsWithBuydown = yr2Save,
            buydownTotal2YrSubsidy = twoYrSubsidy,
            priceCutSavingsOver5Yrs = priceCut5YrSavings,
            winnerLabel = winner,
        )
    }

    fun compareLenderQuotes(
        loanPrincipal: Double,
        termYears: Int,
        quoteA: LenderQuoteInput,
        quoteB: LenderQuoteInput,
    ): LenderQuoteComparison {
        val piA = monthlyPi(loanPrincipal, quoteA.interestRatePercent, termYears)
        val piB = monthlyPi(loanPrincipal, quoteB.interestRatePercent, termYears)
        val feeA = quoteA.originationAndPointsDollars - quoteA.lenderCreditDollars
        val feeB = quoteB.originationAndPointsDollars - quoteB.lenderCreditDollars
        val costA5Yr = feeA + piA * 60.0
        val costB5Yr = feeB + piB * 60.0
        val monthlyDelta = piA - piB // positive means B is cheaper per month

        val breakEven = when {
            monthlyDelta > 1.0 && feeB > feeA -> ((feeB - feeA) / monthlyDelta).toInt().coerceAtLeast(1)
            monthlyDelta < -1.0 && feeA > feeB -> ((feeA - feeB) / (-monthlyDelta)).toInt().coerceAtLeast(1)
            else -> null
        }

        val winner = if (costA5Yr <= costB5Yr) quoteA.lenderName else quoteB.lenderName
        val diff5Yr = abs(costA5Yr - costB5Yr)
        val summary = "$winner saves ${String.format(Locale.US, "$%,.0f", diff5Yr)} over 5 yrs" +
            (if (breakEven != null) " · Fee break-even: mo $breakEven" else "")

        return LenderQuoteComparison(
            lenderAMonthlyPi = piA,
            lenderBMonthlyPi = piB,
            lenderANetUpfrontFees = feeA,
            lenderBNetUpfrontFees = feeB,
            lenderA5YrTotalCost = costA5Yr,
            lenderB5YrTotalCost = costB5Yr,
            monthlyPaymentDelta = monthlyDelta,
            breakEvenMonths = breakEven,
            winningLenderName = winner,
            summaryLabel = summary,
        )
    }

    private fun monthlyPi(principal: Double, annualRatePct: Double, termYears: Int): Double {
        if (principal <= 0.0) return 0.0
        val n = (termYears.coerceAtLeast(5) * 12).toDouble()
        val r = (annualRatePct.coerceAtLeast(0.0) / 100.0) / 12.0
        if (r <= 1e-9) return principal / n
        val factor = (1.0 + r).pow(n)
        return principal * (r * factor) / (factor - 1.0)
    }
}
