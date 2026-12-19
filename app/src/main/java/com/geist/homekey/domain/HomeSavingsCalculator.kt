package com.geist.homekey.domain

import com.geist.homekey.data.BudgetCategoryEntity
import com.geist.homekey.data.BudgetTransactionEntity
import com.geist.homekey.data.HouseGoalEntity
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToLong

data class HouseMilestone(
    val id: String,
    val title: String,
    val subtitle: String,
    val targetAmount: Double,
    val reached: Boolean,
    val progressFraction: Float,
)

data class CashToCloseBreakdown(
    val targetHomePrice: Double,
    val downPaymentPercent: Double,
    val downPaymentDollars: Double,
    val closingCostPercent: Double,
    val closingCostsDollars: Double,
    val moveInReserveDollars: Double,
    val totalCashNeeded: Double,
    val currentSaved: Double,
    val remainingNeeded: Double,
    val progressFraction: Float,
    val avoidsPmi: Boolean,
    val milestones: List<HouseMilestone>,
)

data class ProjectionPoint(
    val monthOffset: Int,
    val yearMonthLabel: String,
    val totalBalance: Double,
    val principalOnlyBalance: Double,
)

data class SavingsTimelineProjection(
    val monthsToGoal: Int,
    val reachable: Boolean,
    val projectedBuyMonthLabel: String,
    val projectedBuyYearMonth: YearMonth?,
    val totalPrincipalAdded: Double,
    val totalHysaInterestEarned: Double,
    val finalProjectedBalance: Double,
    val targetDateLabel: String,
    val monthsUntilTargetDate: Int,
    val monthsAheadOfTarget: Int, // positive = ahead, negative = behind
    val requiredMonthlyForTargetDate: Double,
    val curvePoints: List<ProjectionPoint>,
)

enum class AffordabilityVerdict {
    COMFORTABLE,
    STRETCH,
    OVEREXTENDED,
}

data class MortgageBreakdown(
    val homePrice: Double,
    val downPaymentPercent: Double,
    val downPaymentDollars: Double,
    val loanPrincipal: Double,
    val interestRatePercent: Double,
    val termYears: Int,
    val monthlyPrincipalAndInterest: Double,
    val monthlyPropertyTax: Double,
    val monthlyHomeInsurance: Double,
    val monthlyPmi: Double,
    val monthlyHoa: Double,
    val totalMonthlyPayment: Double,
    val monthsUntilPmiDrops: Int,
    val totalInterestOverLife: Double,
    val grossMonthlyIncome: Double,
    val frontEndDtiPercent: Double,
    val backEndDtiPercent: Double,
    val verdict: AffordabilityVerdict,
    val recommendedMaxHomePrice: Double,
    val vsCurrentRentDelta: Double, // positive = costs more than current rent
)

data class CategoryBudgetStatus(
    val category: BudgetCategoryEntity,
    val spentThisMonth: Double,
    val remainingThisMonth: Double,
    val usageFraction: Float,
    val isOverBudget: Boolean,
)

data class MonthlyBudgetSummary(
    val monthKey: String,
    val effectiveMonthlyIncome: Double,
    val loggedIncomeThisMonth: Double,
    val totalCategoryBudgeted: Double,
    val totalSpentThisMonth: Double,
    val houseDepositsThisMonth: Double,
    val plannedHouseContribution: Double,
    val needsSpent: Double,
    val wantsSpent: Double,
    val debtSpent: Double,
    val safeToSpendRemaining: Double,
    val dailySafeAllowance: Double,
    val daysRemainingInMonth: Int,
    val unspentCategorySurplus: Double,
    val categoryStatuses: List<CategoryBudgetStatus>,
)

data class CutbackSimulationResult(
    val baselineTimeline: SavingsTimelineProjection,
    val acceleratedTimeline: SavingsTimelineProjection,
    val monthlyTrimmedFromCategories: Double,
    val extraMonthlyIncome: Double,
    val oneTimeWindfall: Double,
    val newMonthlyContribution: Double,
    val monthsShavedOff: Int,
    val annualSavingsBoost: Double,
)

object HomeSavingsCalculator {

    private val monthYearFmt = DateTimeFormatter.ofPattern("MMM yyyy")
    private const val MAX_PROJECTION_MONTHS = 360

    fun computeCashToClose(goal: HouseGoalEntity): CashToCloseBreakdown {
        val homePrice = goal.targetHomePrice.coerceAtLeast(10_000.0)
        val downPct = goal.downPaymentPercent.coerceIn(0.0, 100.0)
        val closePct = goal.closingCostPercent.coerceIn(0.0, 15.0)
        val reserve = goal.moveInReserveAmount.coerceAtLeast(0.0)
        val saved = goal.currentSavedAmount.coerceAtLeast(0.0)

        val downDollars = homePrice * (downPct / 100.0)
        val closeDollars = homePrice * (closePct / 100.0)
        val totalNeeded = (downDollars + closeDollars + reserve).coerceAtLeast(1.0)
        val remaining = (totalNeeded - saved).coerceAtLeast(0.0)
        val progress = (saved / totalNeeded).toFloat().coerceIn(0f, 1f)

        val earnestTarget = homePrice * 0.015
        val fivePctDownAndClosing = (homePrice * 0.05) + closeDollars
        val targetDownOnly = downDollars
        val downAndClosing = downDollars + closeDollars

        fun milestone(id: String, title: String, subtitle: String, target: Double): HouseMilestone {
            val safeTarget = target.coerceAtLeast(1.0)
            return HouseMilestone(
                id = id,
                title = title,
                subtitle = subtitle,
                targetAmount = target,
                reached = saved >= target - 0.5,
                progressFraction = (saved / safeTarget).toFloat().coerceIn(0f, 1f),
            )
        }

        val milestones = listOf(
            milestone(
                id = "earnest",
                title = "1. Earnest Money Deposit Ready",
                subtitle = "1.5% good-faith deposit to lock an accepted offer",
                target = earnestTarget,
            ),
            milestone(
                id = "min_conv",
                title = "2. Minimum 5% Down + Closing Costs",
                subtitle = "Minimum cash threshold to qualify for a 5%-down conventional loan",
                target = fivePctDownAndClosing,
            ),
            milestone(
                id = "down_payment",
                title = "3. Full ${formatPercent(downPct)} Down Payment Funded",
                subtitle = if (downPct >= 20.0) "Eliminates monthly PMI insurance permanently" else "Hits your target down payment equity",
                target = targetDownOnly,
            ),
            milestone(
                id = "cash_to_close",
                title = "4. Down Payment + Closing Costs Covered",
                subtitle = "Covers lender fees, title insurance, escrow & transfer taxes",
                target = downAndClosing,
            ),
            milestone(
                id = "keys_ready",
                title = "5. Keys-Ready + Move-In Emergency Reserve",
                subtitle = "Full cash-to-close plus post-closing repair & safety cushion",
                target = totalNeeded,
            ),
        )

        return CashToCloseBreakdown(
            targetHomePrice = homePrice,
            downPaymentPercent = downPct,
            downPaymentDollars = downDollars,
            closingCostPercent = closePct,
            closingCostsDollars = closeDollars,
            moveInReserveDollars = reserve,
            totalCashNeeded = totalNeeded,
            currentSaved = saved,
            remainingNeeded = remaining,
            progressFraction = progress,
            avoidsPmi = downPct >= 20.0,
            milestones = milestones,
        )
    }

    fun projectSavingsTimeline(
        currentSaved: Double,
        totalTarget: Double,
        monthlyContribution: Double,
        annualApyPercent: Double,
        targetBuyDateIso: String = "",
        startYearMonth: YearMonth = YearMonth.now(),
    ): SavingsTimelineProjection {
        val safeSaved = currentSaved.coerceAtLeast(0.0)
        val safeTarget = totalTarget.coerceAtLeast(1.0)
        val safeMonthly = monthlyContribution.coerceAtLeast(0.0)
        val monthlyRate = annualApyPercent.coerceIn(0.0, 25.0) / 100.0 / 12.0

        val parsedTargetYm = runCatching {
            if (targetBuyDateIso.isNotBlank()) YearMonth.from(LocalDate.parse(targetBuyDateIso)) else null
        }.getOrNull() ?: startYearMonth.plusMonths(36)

        val monthsUntilTarget = ChronoUnit.MONTHS.between(startYearMonth, parsedTargetYm).toInt().coerceAtLeast(1)
        val requiredMonthly = computeRequiredMonthlyContribution(
            currentSaved = safeSaved,
            totalTarget = safeTarget,
            monthsAvailable = monthsUntilTarget,
            monthlyRate = monthlyRate,
        )

        if (safeSaved >= safeTarget) {
            val pt = ProjectionPoint(0, startYearMonth.format(monthYearFmt), safeSaved, safeSaved)
            return SavingsTimelineProjection(
                monthsToGoal = 0,
                reachable = true,
                projectedBuyMonthLabel = "Ready Now!",
                projectedBuyYearMonth = startYearMonth,
                totalPrincipalAdded = 0.0,
                totalHysaInterestEarned = 0.0,
                finalProjectedBalance = safeSaved,
                targetDateLabel = parsedTargetYm.format(monthYearFmt),
                monthsUntilTargetDate = monthsUntilTarget,
                monthsAheadOfTarget = monthsUntilTarget,
                requiredMonthlyForTargetDate = 0.0,
                curvePoints = listOf(pt),
            )
        }

        if (safeMonthly <= 0.0 && (safeSaved <= 0.0 || monthlyRate <= 0.0)) {
            val pt0 = ProjectionPoint(0, startYearMonth.format(monthYearFmt), safeSaved, safeSaved)
            val ptEnd = ProjectionPoint(36, startYearMonth.plusMonths(36).format(monthYearFmt), safeSaved, safeSaved)
            return SavingsTimelineProjection(
                monthsToGoal = MAX_PROJECTION_MONTHS,
                reachable = false,
                projectedBuyMonthLabel = "Add monthly savings",
                projectedBuyYearMonth = null,
                totalPrincipalAdded = 0.0,
                totalHysaInterestEarned = 0.0,
                finalProjectedBalance = safeSaved,
                targetDateLabel = parsedTargetYm.format(monthYearFmt),
                monthsUntilTargetDate = monthsUntilTarget,
                monthsAheadOfTarget = -MAX_PROJECTION_MONTHS,
                requiredMonthlyForTargetDate = requiredMonthly,
                curvePoints = listOf(pt0, ptEnd),
            )
        }

        var balance = safeSaved
        var principalOnly = safeSaved
        var totalInterest = 0.0
        var totalAdded = 0.0
        var months = 0
        val points = mutableListOf(
            ProjectionPoint(
                monthOffset = 0,
                yearMonthLabel = startYearMonth.format(monthYearFmt),
                totalBalance = balance,
                principalOnlyBalance = principalOnly,
            )
        )

        while (balance < safeTarget && months < MAX_PROJECTION_MONTHS) {
            months++
            val interestThisMonth = balance * monthlyRate
            balance += interestThisMonth + safeMonthly
            principalOnly += safeMonthly
            totalInterest += interestThisMonth
            totalAdded += safeMonthly

            val ym = startYearMonth.plusMonths(months.toLong())
            points.add(
                ProjectionPoint(
                    monthOffset = months,
                    yearMonthLabel = ym.format(monthYearFmt),
                    totalBalance = balance,
                    principalOnlyBalance = principalOnly,
                )
            )
        }

        val reached = balance >= safeTarget
        val projectedYm = if (reached) startYearMonth.plusMonths(months.toLong()) else null
        val label = if (reached && projectedYm != null) {
            projectedYm.format(monthYearFmt)
        } else {
            "30+ yrs (raise monthly savings)"
        }

        return SavingsTimelineProjection(
            monthsToGoal = months,
            reachable = reached,
            projectedBuyMonthLabel = label,
            projectedBuyYearMonth = projectedYm,
            totalPrincipalAdded = totalAdded,
            totalHysaInterestEarned = totalInterest,
            finalProjectedBalance = balance,
            targetDateLabel = parsedTargetYm.format(monthYearFmt),
            monthsUntilTargetDate = monthsUntilTarget,
            monthsAheadOfTarget = monthsUntilTarget - months,
            requiredMonthlyForTargetDate = requiredMonthly,
            curvePoints = downsampleCurve(points, maxPoints = 32),
        )
    }

    private fun computeRequiredMonthlyContribution(
        currentSaved: Double,
        totalTarget: Double,
        monthsAvailable: Int,
        monthlyRate: Double,
    ): Double {
        if (currentSaved >= totalTarget) return 0.0
        val n = monthsAvailable.coerceAtLeast(1)
        if (monthlyRate <= 1e-7) {
            return ((totalTarget - currentSaved) / n).coerceAtLeast(0.0)
        }
        val growthFactor = (1.0 + monthlyRate).pow(n.toDouble())
        val futureValueOfCurrent = currentSaved * growthFactor
        if (futureValueOfCurrent >= totalTarget) return 0.0
        val shortfall = totalTarget - futureValueOfCurrent
        val annuityFactor = (growthFactor - 1.0) / monthlyRate
        return (shortfall / annuityFactor).coerceAtLeast(0.0)
    }

    private fun downsampleCurve(points: List<ProjectionPoint>, maxPoints: Int): List<ProjectionPoint> {
        if (points.size <= maxPoints) return points
        val step = ceil((points.size - 1).toDouble() / (maxPoints - 1).toDouble()).toInt().coerceAtLeast(1)
        val sampled = mutableListOf<ProjectionPoint>()
        var idx = 0
        while (idx < points.size - 1) {
            sampled.add(points[idx])
            idx += step
        }
        sampled.add(points.last())
        return sampled
    }

    fun computeMortgageAndAffordability(
        goal: HouseGoalEntity,
        overrideHomePrice: Double? = null,
        overrideDownPercent: Double? = null,
        overrideInterestRate: Double? = null,
        overrideTermYears: Int? = null,
        overrideHoaMonthly: Double? = null,
    ): MortgageBreakdown {
        val price = (overrideHomePrice ?: goal.targetHomePrice).coerceAtLeast(25_000.0)
        val downPct = (overrideDownPercent ?: goal.downPaymentPercent).coerceIn(0.0, 95.0)
        val termYears = (overrideTermYears ?: goal.loanTermYears).let { if (it == 15) 15 else 30 }
        val defaultRate = if (termYears == 15) goal.mortgageRate15Yr else goal.mortgageRate30Yr
        val ratePct = (overrideInterestRate ?: defaultRate).coerceIn(0.0, 20.0)
        val hoa = (overrideHoaMonthly ?: goal.hoaMonthly).coerceAtLeast(0.0)

        val downDollars = price * (downPct / 100.0)
        val loanPrincipal = (price - downDollars).coerceAtLeast(0.0)
        val nMonths = termYears * 12
        val monthlyRate = ratePct / 100.0 / 12.0

        val monthlyPi = computeMonthlyPi(loanPrincipal, monthlyRate, nMonths)
        val monthlyTax = price * (goal.propertyTaxRatePercent.coerceAtLeast(0.0) / 100.0) / 12.0
        val monthlyIns = goal.homeInsuranceAnnual.coerceAtLeast(0.0) / 12.0
        val monthlyPmi = if (downPct < 20.0 && loanPrincipal > 0.0) {
            loanPrincipal * (goal.pmiRatePercent.coerceAtLeast(0.0) / 100.0) / 12.0
        } else {
            0.0
        }

        val pmiDropMonths = if (downPct >= 20.0 || loanPrincipal <= 0.0) {
            0
        } else {
            computeMonthsToReach80Ltv(loanPrincipal, price * 0.80, monthlyRate, monthlyPi, nMonths)
        }

        val totalMonthly = monthlyPi + monthlyTax + monthlyIns + monthlyPmi + hoa
        val totalInterest = ((monthlyPi * nMonths) - loanPrincipal).coerceAtLeast(0.0)

        val grossMonthly = (goal.grossAnnualIncome.coerceAtLeast(12_000.0)) / 12.0
        val frontEnd = (totalMonthly / grossMonthly) * 100.0
        val backEnd = ((totalMonthly + goal.existingMonthlyDebts.coerceAtLeast(0.0)) / grossMonthly) * 100.0

        val verdict = when {
            frontEnd <= 28.5 && backEnd <= 36.5 -> AffordabilityVerdict.COMFORTABLE
            frontEnd <= 33.5 && backEnd <= 43.0 -> AffordabilityVerdict.STRETCH
            else -> AffordabilityVerdict.OVEREXTENDED
        }

        val maxMonthlyHousingByFront28 = grossMonthly * 0.28
        val maxMonthlyHousingByBack36 = (grossMonthly * 0.36 - goal.existingMonthlyDebts.coerceAtLeast(0.0))
            .coerceAtLeast(250.0)
        val safeMonthlyHousingBudget = min(maxMonthlyHousingByFront28, maxMonthlyHousingByBack36)

        val recommendedMaxPrice = solveMaxAffordableHomePrice(
            targetMonthlyPiti = safeMonthlyHousingBudget,
            downPaymentPercent = downPct,
            monthlyRate = monthlyRate,
            nMonths = nMonths,
            annualTaxRatePct = goal.propertyTaxRatePercent,
            annualInsurance = goal.homeInsuranceAnnual,
            annualPmiRatePct = goal.pmiRatePercent,
            monthlyHoa = hoa,
        )

        return MortgageBreakdown(
            homePrice = price,
            downPaymentPercent = downPct,
            downPaymentDollars = downDollars,
            loanPrincipal = loanPrincipal,
            interestRatePercent = ratePct,
            termYears = termYears,
            monthlyPrincipalAndInterest = monthlyPi,
            monthlyPropertyTax = monthlyTax,
            monthlyHomeInsurance = monthlyIns,
            monthlyPmi = monthlyPmi,
            monthlyHoa = hoa,
            totalMonthlyPayment = totalMonthly,
            monthsUntilPmiDrops = pmiDropMonths,
            totalInterestOverLife = totalInterest,
            grossMonthlyIncome = grossMonthly,
            frontEndDtiPercent = frontEnd,
            backEndDtiPercent = backEnd,
            verdict = verdict,
            recommendedMaxHomePrice = recommendedMaxPrice,
            vsCurrentRentDelta = totalMonthly - goal.currentMonthlyRent,
        )
    }

    private fun computeMonthlyPi(principal: Double, monthlyRate: Double, nMonths: Int): Double {
        if (principal <= 0.0 || nMonths <= 0) return 0.0
        if (monthlyRate <= 1e-7) return principal / nMonths
        val factor = (1.0 + monthlyRate).pow(nMonths.toDouble())
        return principal * (monthlyRate * factor) / (factor - 1.0)
    }

    private fun computeMonthsToReach80Ltv(
        initialLoan: Double,
        eightyPctPrice: Double,
        monthlyRate: Double,
        monthlyPi: Double,
        maxMonths: Int,
    ): Int {
        var balance = initialLoan
        var m = 0
        while (balance > eightyPctPrice && m < maxMonths) {
            m++
            val interest = balance * monthlyRate
            val principalPaid = (monthlyPi - interest).coerceAtLeast(0.0)
            if (principalPaid <= 0.0) return maxMonths
            balance -= principalPaid
        }
        return m
    }

    private fun solveMaxAffordableHomePrice(
        targetMonthlyPiti: Double,
        downPaymentPercent: Double,
        monthlyRate: Double,
        nMonths: Int,
        annualTaxRatePct: Double,
        annualInsurance: Double,
        annualPmiRatePct: Double,
        monthlyHoa: Double,
    ): Double {
        val fixedMonthly = (annualInsurance.coerceAtLeast(0.0) / 12.0) + monthlyHoa.coerceAtLeast(0.0)
        if (targetMonthlyPiti <= fixedMonthly + 50.0) return 50_000.0

        var low = 50_000.0
        var high = 3_500_000.0
        repeat(42) {
            val mid = (low + high) / 2.0
            val down = mid * (downPaymentPercent / 100.0)
            val loan = (mid - down).coerceAtLeast(0.0)
            val pi = computeMonthlyPi(loan, monthlyRate, nMonths)
            val tax = mid * (annualTaxRatePct.coerceAtLeast(0.0) / 100.0) / 12.0
            val pmi = if (downPaymentPercent < 20.0) loan * (annualPmiRatePct.coerceAtLeast(0.0) / 100.0) / 12.0 else 0.0
            val piti = pi + tax + pmi + fixedMonthly
            if (piti <= targetMonthlyPiti) {
                low = mid
            } else {
                high = mid
            }
        }
        // Round neatly to nearest $1,000
        return ((low / 1000.0).roundToLong() * 1000L).toDouble()
    }

    fun computeMonthlyBudgetSummary(
        monthKey: String,
        goal: HouseGoalEntity,
        categories: List<BudgetCategoryEntity>,
        monthTransactions: List<BudgetTransactionEntity>,
        today: LocalDate = LocalDate.now(),
    ): MonthlyBudgetSummary {
        val loggedIncome = monthTransactions
            .filter { it.type == "INCOME" }
            .sumOf { it.amount }
        val effectiveIncome = max(goal.monthlyNetTakeHome, loggedIncome)

        val expensesByCat = monthTransactions
            .filter { it.type == "EXPENSE" }
            .groupBy { it.categoryId }
            .mapValues { (_, list) -> list.sumOf { it.amount } }

        val houseDepositsThisMonth = monthTransactions
            .filter { it.type == "HOUSE_DEPOSIT" }
            .sumOf { it.amount }

        val statuses = categories.map { cat ->
            val spent = expensesByCat[cat.id] ?: 0.0
            val limit = cat.monthlyLimit.coerceAtLeast(0.0)
            val rem = limit - spent
            val usage = if (limit > 0.0) (spent / limit).toFloat() else if (spent > 0.0) 1.2f else 0f
            CategoryBudgetStatus(
                category = cat,
                spentThisMonth = spent,
                remainingThisMonth = rem,
                usageFraction = usage.coerceAtLeast(0f),
                isOverBudget = spent > limit + 0.01,
            )
        }

        val catMap = categories.associateBy { it.id }
        var needsSpent = 0.0
        var wantsSpent = 0.0
        var debtSpent = 0.0
        for (tx in monthTransactions.filter { it.type == "EXPENSE" }) {
            when (catMap[tx.categoryId]?.groupType) {
                "WANT" -> wantsSpent += tx.amount
                "DEBT" -> debtSpent += tx.amount
                else -> needsSpent += tx.amount
            }
        }

        val totalBudgeted = categories.sumOf { it.monthlyLimit }
        val totalSpent = monthTransactions.filter { it.type == "EXPENSE" }.sumOf { it.amount }
        val houseReserved = max(goal.plannedMonthlyContribution, houseDepositsThisMonth)
        val safeToSpend = effectiveIncome - totalSpent - houseReserved

        val ym = runCatching { YearMonth.parse(monthKey) }.getOrElse { YearMonth.from(today) }
        val daysLeft = if (ym == YearMonth.from(today)) {
            (ym.lengthOfMonth() - today.dayOfMonth + 1).coerceAtLeast(1)
        } else {
            ym.lengthOfMonth()
        }
        val dailyAllowance = (safeToSpend / daysLeft).coerceAtLeast(0.0)

        val unspentSurplus = statuses
            .filter { it.category.groupType == "WANT" && it.remainingThisMonth > 0.0 }
            .sumOf { it.remainingThisMonth }

        return MonthlyBudgetSummary(
            monthKey = monthKey,
            effectiveMonthlyIncome = effectiveIncome,
            loggedIncomeThisMonth = loggedIncome,
            totalCategoryBudgeted = totalBudgeted,
            totalSpentThisMonth = totalSpent,
            houseDepositsThisMonth = houseDepositsThisMonth,
            plannedHouseContribution = goal.plannedMonthlyContribution,
            needsSpent = needsSpent,
            wantsSpent = wantsSpent,
            debtSpent = debtSpent,
            safeToSpendRemaining = safeToSpend,
            dailySafeAllowance = dailyAllowance,
            daysRemainingInMonth = daysLeft,
            unspentCategorySurplus = unspentSurplus,
            categoryStatuses = statuses,
        )
    }

    fun simulateCutbacks(
        goal: HouseGoalEntity,
        categories: List<BudgetCategoryEntity>,
        cutbackPercentByCategoryId: Map<String, Int>,
        extraMonthlyIncome: Double = 0.0,
        oneTimeWindfall: Double = 0.0,
        startYearMonth: YearMonth = YearMonth.now(),
    ): CutbackSimulationResult {
        val cashBreakdown = computeCashToClose(goal)
        val baseline = projectSavingsTimeline(
            currentSaved = goal.currentSavedAmount,
            totalTarget = cashBreakdown.totalCashNeeded,
            monthlyContribution = goal.plannedMonthlyContribution,
            annualApyPercent = goal.hysaApyPercent,
            targetBuyDateIso = goal.targetBuyDateIso,
            startYearMonth = startYearMonth,
        )

        var trimmedMonthly = 0.0
        for (cat in categories) {
            val pct = (cutbackPercentByCategoryId[cat.id] ?: 0).coerceIn(0, 100)
            if (pct > 0) {
                trimmedMonthly += cat.monthlyLimit * (pct / 100.0)
            }
        }

        val newMonthly = goal.plannedMonthlyContribution + trimmedMonthly + extraMonthlyIncome.coerceAtLeast(0.0)
        val boostedStartBalance = goal.currentSavedAmount + oneTimeWindfall.coerceAtLeast(0.0)

        val accelerated = projectSavingsTimeline(
            currentSaved = boostedStartBalance,
            totalTarget = cashBreakdown.totalCashNeeded,
            monthlyContribution = newMonthly,
            annualApyPercent = goal.hysaApyPercent,
            targetBuyDateIso = goal.targetBuyDateIso,
            startYearMonth = startYearMonth,
        )

        val monthsShaved = (baseline.monthsToGoal - accelerated.monthsToGoal).coerceAtLeast(0)

        return CutbackSimulationResult(
            baselineTimeline = baseline,
            acceleratedTimeline = accelerated,
            monthlyTrimmedFromCategories = trimmedMonthly,
            extraMonthlyIncome = extraMonthlyIncome.coerceAtLeast(0.0),
            oneTimeWindfall = oneTimeWindfall.coerceAtLeast(0.0),
            newMonthlyContribution = newMonthly,
            monthsShavedOff = monthsShaved,
            annualSavingsBoost = (trimmedMonthly + extraMonthlyIncome.coerceAtLeast(0.0)) * 12.0,
        )
    }

    private fun formatPercent(pct: Double): String =
        if (pct % 1.0 == 0.0) "${pct.toInt()}%" else String.format(java.util.Locale.US, "%.1f%%", pct)
}
