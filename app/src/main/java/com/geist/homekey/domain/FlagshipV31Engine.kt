package com.geist.homekey.domain

import com.geist.homekey.data.BudgetTransactionEntity
import com.geist.homekey.data.FinancialAccountEntity
import com.geist.homekey.data.HouseGoalEntity
import com.geist.homekey.data.RecurringBillEntity
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.roundToLong

// ============================================================================
// 1. AUTOMATIC PAYDAY DETECTOR & 15-SECOND PAYDAY ROUTINE
// ============================================================================

data class PaydayRoutineReport(
    val hasDetectedRealPayday: Boolean,
    val isActiveBanner: Boolean,
    val latestPaydayTxId: String,
    val paydayTitle: String,
    val paydayAmount: Double,
    val paydayDateIso: String,
    val paydayDateShortLabel: String,
    val daysSincePayday: Long,
    val upcomingBills14dTotal: Double,
    val upcomingBills14dCount: Int,
    val checkingBalanceNow: Double,
    val checkingAfterBills14d: Double,
    val billsCoveredComfortably: Boolean,
    val recommendedSafeSetAside: Double,
    val alreadySetAsideSincePayday: Double,
    val freshDailySafeSpend14d: Double,
)

// ============================================================================
// 2. ANNUAL & IRREGULAR "AMBUSH EXPENSE" SINKING-FUND SHIELD
// ============================================================================

data class AnnualSinkingFundItem(
    val id: String,
    val title: String,
    val categoryLabel: String,
    val targetAmount: Double,
    val dueMonthsAway: Int,
    val savedSoFar: Double = 0.0,
) {
    val remainingNeeded: Double get() = (targetAmount - savedSoFar).coerceAtLeast(0.0)
    val monthlyHoldbackNeeded: Double get() = remainingNeeded / dueMonthsAway.coerceAtLeast(1).toDouble()
    val perPaycheckHoldbackNeeded: Double get() = monthlyHoldbackNeeded / 2.0
    val progressFraction: Float
        get() = if (targetAmount <= 0.0) 0f else (savedSoFar / targetAmount).toFloat().coerceIn(0f, 1f)
}

data class AnnualSinkingFundShieldReport(
    val items: List<AnnualSinkingFundItem>,
    val totalTargetDollars: Double,
    val totalRequestedSavedSoFar: Double,
    val availableUnallocatedDiamondCash: Double,
    val effectiveDiamondBackedSavedTotal: Double,
    val isCappedByRealDiamondCash: Boolean,
    val totalMonthlyHoldbackNeeded: Double,
    val totalPerPaycheckHoldbackNeeded: Double,
    val spendableCashAfterSinkingFunds: Double,
)

// ============================================================================
// 3. EXACT PMI DROP-OFF & FICO CREDIT-TIER OPTIMIZER
// ============================================================================

data class PmiDropOffAndCreditReport(
    val hasPmi: Boolean,
    val monthlyPmiDollars: Double,
    val currentDownPaymentPercent: Double,
    val additionalCashToEliminatePmiDayOne: Double,
    val monthsTo80LtvRequest: Int,
    val requestDropDateLabel: String,
    val monthsTo78LtvAutoDrop: Int,
    val autoDropDateLabel: String,
    val totalPmiPaidUntil80Ltv: Double,
    val acceleratedMonthsTo80LtvWith100Extra: Int,
    val acceleratedDropDateWith100ExtraLabel: String,
    val pmiMonthsSavedWith100Extra: Int,
    val pmiDollarsSavedWith100Extra: Double,
    val hasNextFicoUpgrade: Boolean,
    val nextFicoTierLabel: String,
    val nextFicoMonthlySavings: Double,
    val nextFicoLifetimeSavings: Double,
    val headlineSummary: String,
)

// ============================================================================
// 4. BI-WEEKLY MORTGAGE HACK & INTERACTIVE YEAR 1–30 EQUITY / AMORTIZATION CURVE
// ============================================================================

data class PayoffStrategyComparisonRow(
    val key: String,
    val label: String,
    val badge: String,
    val paymentDisplay: String,
    val payoffMonths: Int,
    val payoffDurationLabel: String,
    val totalInterestPaid: Double,
    val interestSavedVsStandard: Double,
    val monthsShavedVsStandard: Int,
)

data class AmortizationYearPoint(
    val year: Int,
    val remainingLoanBalance: Double,
    val homeEquityDollars: Double,
    val cumulativeInterestPaid: Double,
    val biWeeklyRemainingBalance: Double,
)

data class BiWeeklyAndAmortizationReport(
    val homePrice: Double,
    val startingLoanPrincipal: Double,
    val downPaymentDollars: Double,
    val annualRatePercent: Double,
    val termYears: Int,
    val strategies: List<PayoffStrategyComparisonRow>,
    val yearlyPoints: List<AmortizationYearPoint>,
    val equityYear5: Double,
    val equityYear10: Double,
    val equityYear15: Double,
    val biWeeklyHeadline: String,
)

object FlagshipV31Engine {

    private val shortDateFmt = DateTimeFormatter.ofPattern("MMM d", Locale.US)
    private val monthYearFmt = DateTimeFormatter.ofPattern("MMM yyyy", Locale.US)

    // ========================================================================
    // 1. AUTOMATIC PAYDAY DETECTOR & 15-SECOND PAYDAY ROUTINE
    // ========================================================================

    fun detectPaydayRoutine(
        eligibleAccounts: List<FinancialAccountEntity>,
        eligibleTransactions: List<BudgetTransactionEntity>,
        recurringBills: List<RecurringBillEntity>,
        goal: HouseGoalEntity,
        dailySafeSpendAllowance: Double,
        acknowledgedPaydayTxId: String?,
        today: LocalDate = LocalDate.now(),
    ): PaydayRoutineReport {
        val checkingBalance = eligibleAccounts
            .filter { it.accountType == "CHECKING" }
            .sumOf { it.currentBalance }

        // Only detect real synced/logged INCOME transactions — zero artificial paychecks!
        val latestIncomePair = eligibleTransactions
            .filter { it.type == "INCOME" && it.amount >= 150.0 && !it.isRecurringGenerated }
            .mapNotNull { tx ->
                runCatching { LocalDate.parse(tx.dateIso) to tx }.getOrNull()
            }
            .filter { (d, _) -> !d.isAfter(today.plusDays(1)) }
            .maxWithOrNull(compareBy<Pair<LocalDate, BudgetTransactionEntity>> { it.first }.thenBy { it.second.amount })

        if (latestIncomePair == null) {
            return PaydayRoutineReport(
                hasDetectedRealPayday = false,
                isActiveBanner = false,
                latestPaydayTxId = "",
                paydayTitle = "",
                paydayAmount = 0.0,
                paydayDateIso = "",
                paydayDateShortLabel = "",
                daysSincePayday = 0L,
                upcomingBills14dTotal = 0.0,
                upcomingBills14dCount = 0,
                checkingBalanceNow = checkingBalance,
                checkingAfterBills14d = checkingBalance,
                billsCoveredComfortably = checkingBalance >= 0.0,
                recommendedSafeSetAside = 0.0,
                alreadySetAsideSincePayday = 0.0,
                freshDailySafeSpend14d = dailySafeSpendAllowance.coerceAtLeast(0.0),
            )
        }

        val (payDate, payTx) = latestIncomePair
        val daysSince = ChronoUnit.DAYS.between(payDate, today).coerceAtLeast(0L)

        // Sum bills due in the next 14 days [today .. today + 14]
        var bills14dSum = 0.0
        var bills14dCount = 0
        for (offset in 0L..14L) {
            val d = today.plusDays(offset)
            val ym = YearMonth.from(d)
            val ymKey = ym.toString()
            for (bill in recurringBills) {
                val dueDay = bill.dueDayOfMonth.coerceIn(1, ym.lengthOfMonth())
                if (d.dayOfMonth == dueDay && bill.lastPaidMonthKey != ymKey) {
                    bills14dSum += bill.amount
                    bills14dCount += 1
                }
            }
        }

        val afterBills = roundToCents(checkingBalance - bills14dSum)
        val safetyBuffer = 400.0
        val rawSafeSurplus = (afterBills - safetyBuffer).coerceAtLeast(0.0)
        val targetPerPaycheck = if (goal.plannedMonthlyContribution > 0.0) {
            goal.plannedMonthlyContribution / 2.0
        } else {
            payTx.amount * 0.15
        }
        val recommendedSetAside = roundToCents(min(rawSafeSurplus, max(targetPerPaycheck, rawSafeSurplus * 0.5)))

        val alreadySetAside = eligibleTransactions
            .filter { tx ->
                tx.type == "HOUSE_DEPOSIT" &&
                    runCatching { !LocalDate.parse(tx.dateIso).isBefore(payDate) }.getOrDefault(false)
            }
            .sumOf { it.amount }

        val freshDaily = if (dailySafeSpendAllowance > 0.0) {
            dailySafeSpendAllowance
        } else {
            ((afterBills - recommendedSetAside - safetyBuffer).coerceAtLeast(0.0)) / 14.0
        }

        val isActive = daysSince <= 7L && payTx.id != acknowledgedPaydayTxId.orEmpty()

        return PaydayRoutineReport(
            hasDetectedRealPayday = true,
            isActiveBanner = isActive,
            latestPaydayTxId = payTx.id,
            paydayTitle = payTx.title.ifBlank { "Direct Deposit" },
            paydayAmount = payTx.amount,
            paydayDateIso = payTx.dateIso,
            paydayDateShortLabel = payDate.format(shortDateFmt),
            daysSincePayday = daysSince,
            upcomingBills14dTotal = roundToCents(bills14dSum),
            upcomingBills14dCount = bills14dCount,
            checkingBalanceNow = roundToCents(checkingBalance),
            checkingAfterBills14d = afterBills,
            billsCoveredComfortably = afterBills >= 250.0,
            recommendedSafeSetAside = recommendedSetAside,
            alreadySetAsideSincePayday = roundToCents(alreadySetAside),
            freshDailySafeSpend14d = roundToCents(freshDaily),
        )
    }

    // ========================================================================
    // 2. ANNUAL & IRREGULAR "AMBUSH EXPENSE" SINKING-FUND SHIELD
    // ========================================================================

    fun parseSinkingFunds(rawJson: String?): List<AnnualSinkingFundItem> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(rawJson)
            val list = mutableListOf<AnnualSinkingFundItem>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("id").trim()
                val title = o.optString("title").trim()
                val target = o.optDouble("targetAmount", 0.0)
                if (id.isBlank() || title.isBlank() || target <= 0.0) continue
                list.add(
                    AnnualSinkingFundItem(
                        id = id,
                        title = title,
                        categoryLabel = o.optString("categoryLabel", "Annual").ifBlank { "Annual" },
                        targetAmount = roundToCents(target),
                        dueMonthsAway = o.optInt("dueMonthsAway", 6).coerceIn(1, 36),
                        savedSoFar = roundToCents(o.optDouble("savedSoFar", 0.0).coerceIn(0.0, target)),
                    )
                )
            }
            list
        }.getOrDefault(emptyList())
    }

    fun serializeSinkingFunds(items: List<AnnualSinkingFundItem>): String {
        val arr = JSONArray()
        for (item in items) {
            arr.put(
                JSONObject()
                    .put("id", item.id)
                    .put("title", item.title)
                    .put("categoryLabel", item.categoryLabel)
                    .put("targetAmount", roundToCents(item.targetAmount))
                    .put("dueMonthsAway", item.dueMonthsAway.coerceIn(1, 36))
                    .put("savedSoFar", roundToCents(item.savedSoFar.coerceIn(0.0, item.targetAmount)))
            )
        }
        return arr.toString()
    }

    fun evaluateAnnualSinkingFunds(
        items: List<AnnualSinkingFundItem>,
        availableUnallocatedDiamondCash: Double,
    ): AnnualSinkingFundShieldReport {
        val safeAvailable = availableUnallocatedDiamondCash.coerceAtLeast(0.0)
        val totalTarget = roundToCents(items.sumOf { it.targetAmount })
        val requestedSaved = roundToCents(items.sumOf { it.savedSoFar.coerceIn(0.0, it.targetAmount) })
        // Strictly bounded by real unallocated Diamond cash — never invents artificial dollars or raids Home Bucket!
        val effectiveSaved = roundToCents(min(requestedSaved, safeAvailable))
        val monthlyHoldback = roundToCents(items.sumOf { it.monthlyHoldbackNeeded })
        val paycheckHoldback = roundToCents(monthlyHoldback / 2.0)
        val spendableLeft = roundToCents((safeAvailable - effectiveSaved).coerceAtLeast(0.0))

        return AnnualSinkingFundShieldReport(
            items = items,
            totalTargetDollars = totalTarget,
            totalRequestedSavedSoFar = requestedSaved,
            availableUnallocatedDiamondCash = roundToCents(safeAvailable),
            effectiveDiamondBackedSavedTotal = effectiveSaved,
            isCappedByRealDiamondCash = requestedSaved > safeAvailable + 0.01,
            totalMonthlyHoldbackNeeded = monthlyHoldback,
            totalPerPaycheckHoldbackNeeded = paycheckHoldback,
            spendableCashAfterSinkingFunds = spendableLeft,
        )
    }

    // ========================================================================
    // 3. EXACT PMI DROP-OFF & FICO CREDIT-TIER OPTIMIZER
    // ========================================================================

    fun evaluatePmiDropOffAndCreditOptimizer(
        homePrice: Double,
        downPaymentPercent: Double,
        annualInterestRatePercent: Double,
        termYears: Int,
        pmiRatePercent: Double,
        ficoReport: FicoAndUnderwritingReport,
        startMonth: YearMonth = YearMonth.now(),
    ): PmiDropOffAndCreditReport {
        val safePrice = homePrice.coerceAtLeast(50_000.0)
        val safeDownPct = downPaymentPercent.coerceIn(0.0, 95.0)
        val downDollars = safePrice * (safeDownPct / 100.0)
        val loanPrincipal = (safePrice - downDollars).coerceAtLeast(0.0)
        val monthlyPmi = if (safeDownPct < 20.0 && pmiRatePercent > 0.0) {
            (loanPrincipal * (pmiRatePercent / 100.0)) / 12.0
        } else 0.0

        // Check next better FICO tier above current tier
        val currentIdx = ficoReport.tierRows.indexOfFirst { it.isCurrentTier }
        val nextBetterRow = if (currentIdx > 0) ficoReport.tierRows[currentIdx - 1] else null

        if (safeDownPct >= 20.0 || monthlyPmi <= 0.05 || loanPrincipal <= 0.0) {
            return PmiDropOffAndCreditReport(
                hasPmi = false,
                monthlyPmiDollars = 0.0,
                currentDownPaymentPercent = safeDownPct,
                additionalCashToEliminatePmiDayOne = 0.0,
                monthsTo80LtvRequest = 0,
                requestDropDateLabel = "Day 1 ($0 PMI)",
                monthsTo78LtvAutoDrop = 0,
                autoDropDateLabel = "Day 1 ($0 PMI)",
                totalPmiPaidUntil80Ltv = 0.0,
                acceleratedMonthsTo80LtvWith100Extra = 0,
                acceleratedDropDateWith100ExtraLabel = "Day 1",
                pmiMonthsSavedWith100Extra = 0,
                pmiDollarsSavedWith100Extra = 0.0,
                hasNextFicoUpgrade = nextBetterRow != null,
                nextFicoTierLabel = nextBetterRow?.tierLabel.orEmpty(),
                nextFicoMonthlySavings = nextBetterRow?.monthlySavingsVsCurrent ?: 0.0,
                nextFicoLifetimeSavings = nextBetterRow?.lifetimeInterestSavingsVsCurrent ?: 0.0,
                headlineSummary = "${safeDownPct.roundToInt()}% Down eliminates PMI on Day 1 — saving 100% of mortgage insurance!",
            )
        }

        val threshold80 = safePrice * 0.80
        val threshold78 = safePrice * 0.78
        val extraCashDayOne = (safePrice * 0.20 - downDollars).coerceAtLeast(0.0)

        fun simulateMonthsToBalance(targetBalance: Double, extraMonthlyPrincipal: Double): Int {
            val totalMonths = (termYears.coerceAtLeast(5) * 12)
            val basePi = monthlyPi(loanPrincipal, annualInterestRatePercent, termYears)
            val r = (annualInterestRatePercent.coerceAtLeast(0.0) / 100.0) / 12.0
            var bal = loanPrincipal
            var month = 0
            while (bal > targetBalance + 0.01 && month < totalMonths) {
                month += 1
                val interest = bal * r
                val principalPaid = (basePi - interest + extraMonthlyPrincipal).coerceAtLeast(1.0)
                bal = (bal - principalPaid).coerceAtLeast(0.0)
            }
            return month
        }

        val m80 = simulateMonthsToBalance(threshold80, 0.0)
        val m78 = simulateMonthsToBalance(threshold78, 0.0)
        val m80Accel = simulateMonthsToBalance(threshold80, 100.0)
        val pmiMonthsSaved = (m80 - m80Accel).coerceAtLeast(0)
        val totalPmiTo80 = roundToCents(m80 * monthlyPmi)
        val pmiSavedWith100 = roundToCents(pmiMonthsSaved * monthlyPmi)

        val reqDateLbl = startMonth.plusMonths(m80.toLong()).format(monthYearFmt)
        val autoDateLbl = startMonth.plusMonths(m78.toLong()).format(monthYearFmt)
        val accelDateLbl = startMonth.plusMonths(m80Accel.toLong()).format(monthYearFmt)

        val headline = String.format(
            Locale.US,
            "PMI ($%,.0f/mo) drops at 80%% LTV in %s (%d mos) — adding +$100/mo drops PMI %d mos sooner & saves $%,.0f!",
            monthlyPmi,
            reqDateLbl,
            m80,
            pmiMonthsSaved,
            pmiSavedWith100,
        )

        return PmiDropOffAndCreditReport(
            hasPmi = true,
            monthlyPmiDollars = roundToCents(monthlyPmi),
            currentDownPaymentPercent = safeDownPct,
            additionalCashToEliminatePmiDayOne = roundToCents(extraCashDayOne),
            monthsTo80LtvRequest = m80,
            requestDropDateLabel = reqDateLbl,
            monthsTo78LtvAutoDrop = m78,
            autoDropDateLabel = autoDateLbl,
            totalPmiPaidUntil80Ltv = totalPmiTo80,
            acceleratedMonthsTo80LtvWith100Extra = m80Accel,
            acceleratedDropDateWith100ExtraLabel = accelDateLbl,
            pmiMonthsSavedWith100Extra = pmiMonthsSaved,
            pmiDollarsSavedWith100Extra = pmiSavedWith100,
            hasNextFicoUpgrade = nextBetterRow != null,
            nextFicoTierLabel = nextBetterRow?.tierLabel.orEmpty(),
            nextFicoMonthlySavings = nextBetterRow?.monthlySavingsVsCurrent ?: 0.0,
            nextFicoLifetimeSavings = nextBetterRow?.lifetimeInterestSavingsVsCurrent ?: 0.0,
            headlineSummary = headline,
        )
    }

    // ========================================================================
    // 4. BI-WEEKLY MORTGAGE HACK & INTERACTIVE AMORTIZATION / EQUITY CURVE
    // ========================================================================

    fun evaluateBiWeeklyAndAmortization(
        homePrice: Double,
        downPaymentPercent: Double,
        annualInterestRatePercent: Double,
        termYears: Int,
        rate15YrBenchmarkPercent: Double,
    ): BiWeeklyAndAmortizationReport {
        val safePrice = homePrice.coerceAtLeast(50_000.0)
        val safeDownPct = downPaymentPercent.coerceIn(0.0, 95.0)
        val downDollars = safePrice * (safeDownPct / 100.0)
        val principal = (safePrice - downDollars).coerceAtLeast(0.0)
        val safeTerm = termYears.coerceIn(10, 40)
        val basePi = monthlyPi(principal, annualInterestRatePercent, safeTerm)

        data class SimOutcome(
            val months: Int,
            val totalInterest: Double,
            val balanceByYear: Map<Int, Pair<Double, Double>>, // year -> (balance, cumInterest)
        )

        fun simulateSchedule(
            loanPrincipal: Double,
            ratePct: Double,
            maxYears: Int,
            monthlyPayment: Double,
        ): SimOutcome {
            if (loanPrincipal <= 0.01) {
                return SimOutcome(0, 0.0, (0..maxYears).associateWith { 0.0 to 0.0 })
            }
            val r = (ratePct.coerceAtLeast(0.0) / 100.0) / 12.0
            var bal = loanPrincipal
            var cumInt = 0.0
            var month = 0
            val maxMonths = maxYears * 12
            val byYear = LinkedHashMap<Int, Pair<Double, Double>>()
            byYear[0] = loanPrincipal to 0.0

            while (bal > 0.01 && month < maxMonths) {
                month += 1
                val interest = bal * r
                val rawPrincipal = (monthlyPayment - interest).coerceAtLeast(1.0)
                val principalPaid = min(bal, rawPrincipal)
                bal = (bal - principalPaid).coerceAtLeast(0.0)
                cumInt += interest
                if (month % 12 == 0) {
                    byYear[month / 12] = bal to cumInt
                }
            }
            for (y in 1..maxYears) {
                if (y !in byYear) {
                    byYear[y] = 0.0 to cumInt
                }
            }
            return SimOutcome(month, roundToCents(cumInt), byYear)
        }

        // 1. Standard Monthly
        val standardSim = simulateSchedule(principal, annualInterestRatePercent, safeTerm, basePi)
        // 2. Bi-Weekly Half-Payment: 26 half-payments/yr = 13 full monthly payments/yr (basePi * 13 / 12 per month)
        val biWeeklyHalf = basePi / 2.0
        val biWeeklyEffectiveMonthly = basePi * (13.0 / 12.0)
        val biWeeklySim = simulateSchedule(principal, annualInterestRatePercent, safeTerm, biWeeklyEffectiveMonthly)
        // 3. Monthly + $100 Extra Principal
        val plus100Sim = simulateSchedule(principal, annualInterestRatePercent, safeTerm, basePi + 100.0)
        // 4. 15-Year Term Benchmark
        val pi15 = monthlyPi(principal, rate15YrBenchmarkPercent, 15)
        val fifteenSim = simulateSchedule(principal, rate15YrBenchmarkPercent, 15, pi15)

        fun fmtDuration(months: Int): String {
            val yrs = months / 12
            val rem = months % 12
            return if (rem == 0) "${yrs}y" else "${yrs}y ${rem}m"
        }

        val strategies = listOf(
            PayoffStrategyComparisonRow(
                key = "STANDARD",
                label = "Standard Monthly ($safeTerm-Yr)",
                badge = "Baseline",
                paymentDisplay = String.format(Locale.US, "$%,.0f/mo", basePi),
                payoffMonths = standardSim.months,
                payoffDurationLabel = fmtDuration(standardSim.months),
                totalInterestPaid = standardSim.totalInterest,
                interestSavedVsStandard = 0.0,
                monthsShavedVsStandard = 0,
            ),
            PayoffStrategyComparisonRow(
                key = "BIWEEKLY",
                label = "Bi-Weekly Half-Payment",
                badge = "Paycheck Sync",
                paymentDisplay = String.format(Locale.US, "$%,.0f / 2 wks", biWeeklyHalf),
                payoffMonths = biWeeklySim.months,
                payoffDurationLabel = fmtDuration(biWeeklySim.months),
                totalInterestPaid = biWeeklySim.totalInterest,
                interestSavedVsStandard = (standardSim.totalInterest - biWeeklySim.totalInterest).coerceAtLeast(0.0),
                monthsShavedVsStandard = (standardSim.months - biWeeklySim.months).coerceAtLeast(0),
            ),
            PayoffStrategyComparisonRow(
                key = "PLUS_100",
                label = "Monthly + $100 Principal",
                badge = "+$100/mo",
                paymentDisplay = String.format(Locale.US, "$%,.0f/mo", basePi + 100.0),
                payoffMonths = plus100Sim.months,
                payoffDurationLabel = fmtDuration(plus100Sim.months),
                totalInterestPaid = plus100Sim.totalInterest,
                interestSavedVsStandard = (standardSim.totalInterest - plus100Sim.totalInterest).coerceAtLeast(0.0),
                monthsShavedVsStandard = (standardSim.months - plus100Sim.months).coerceAtLeast(0),
            ),
            PayoffStrategyComparisonRow(
                key = "TERM_15",
                label = String.format(Locale.US, "15-Year Loan (%.2f%%)", rate15YrBenchmarkPercent),
                badge = "Fastest Equity",
                paymentDisplay = String.format(Locale.US, "$%,.0f/mo", pi15),
                payoffMonths = fifteenSim.months,
                payoffDurationLabel = fmtDuration(fifteenSim.months),
                totalInterestPaid = fifteenSim.totalInterest,
                interestSavedVsStandard = (standardSim.totalInterest - fifteenSim.totalInterest).coerceAtLeast(0.0),
                monthsShavedVsStandard = (standardSim.months - fifteenSim.months).coerceAtLeast(0),
            ),
        )

        val yearlyPoints = (0..safeTerm).map { yr ->
            val (stdBal, stdCumInt) = standardSim.balanceByYear[yr] ?: (0.0 to standardSim.totalInterest)
            val (bwBal, _) = biWeeklySim.balanceByYear[yr] ?: (0.0 to biWeeklySim.totalInterest)
            AmortizationYearPoint(
                year = yr,
                remainingLoanBalance = roundToCents(stdBal),
                homeEquityDollars = roundToCents((safePrice - stdBal).coerceAtLeast(0.0)),
                cumulativeInterestPaid = roundToCents(stdCumInt),
                biWeeklyRemainingBalance = roundToCents(bwBal),
            )
        }

        fun equityAtYear(y: Int): Double =
            yearlyPoints.firstOrNull { it.year == y.coerceAtMost(safeTerm) }?.homeEquityDollars ?: safePrice

        val bwRow = strategies[1]
        val bwYearsSaved = bwRow.monthsShavedVsStandard / 12.0
        val headline = String.format(
            Locale.US,
            "Paying $%,.0f every 2 weeks shaves %.1f years (%d mos) & saves $%,.0f in interest!",
            biWeeklyHalf,
            bwYearsSaved,
            bwRow.monthsShavedVsStandard,
            bwRow.interestSavedVsStandard,
        )

        return BiWeeklyAndAmortizationReport(
            homePrice = safePrice,
            startingLoanPrincipal = principal,
            downPaymentDollars = downDollars,
            annualRatePercent = annualInterestRatePercent,
            termYears = safeTerm,
            strategies = strategies,
            yearlyPoints = yearlyPoints,
            equityYear5 = equityAtYear(5),
            equityYear10 = equityAtYear(10),
            equityYear15 = equityAtYear(15),
            biWeeklyHeadline = headline,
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

    private fun roundToCents(v: Double): Double = (v * 100.0).roundToLong() / 100.0
}
