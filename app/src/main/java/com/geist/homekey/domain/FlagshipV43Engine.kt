package com.geist.homekey.domain

import com.geist.homekey.data.BudgetCategoryEntity
import com.geist.homekey.data.BudgetTransactionEntity
import com.geist.homekey.data.HouseGoalEntity
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.roundToLong

// ============================================================================
// 1. RENT-LEASE VS. HOME-CLOSING OVERLAP & FIRST-PAYMENT SKIP PLANNER
// ============================================================================

data class LeaseVsClosingTimingReport(
    val effectiveCloseDateIso: String,
    val effectiveLeaseEndDateIso: String,
    val noticeRequiredDays: Int,
    val noticeDeadlineDateIso: String,
    val paymentFreeSkipMonthLabel: String,
    val firstMortgagePaymentDueDateIso: String,
    val firstMortgagePaymentDisplayLabel: String,
    val prepaidInterestDaysAtClosing: Int,
    val prepaidInterestDollarsAtClosing: Double,
    val remainingRentOverlapMonths: Double,
    val rentOverlapTotalCost: Double,
    val earlyLeaseBreakFeeCost: Double,
    val cheaperLeaseStrategyLabel: String,
    val doublePaymentMonthsCount: Int,
    val idealCloseWindowRecommendation: String,
    val estimatedSmartTimingSavings: Double,
)

// ============================================================================
// 2. FUTURE REFINANCE BREAK-EVEN & "DATE THE RATE" PAYBACK CALCULATOR
// ============================================================================

data class RefinanceBreakEvenReport(
    val currentRatePercent: Double,
    val futureRefiRatePercent: Double,
    val rateDropPercent: Double,
    val estimatedPaRefiClosingCosts: Double,
    val monthlyPaymentNow: Double,
    val monthlyPaymentAfterRefi: Double,
    val monthlyRefiSavings: Double,
    val breakEvenMonths: Int,
    val isWorthRefinancing: Boolean,
    val netThreeYearSavingsAfterFees: Double,
    val netFiveYearSavingsAfterFees: Double,
    val netLifetimeSavingsAfterFees: Double,
    val verdictHeadline: String,
)

// ============================================================================
// 3. PA INSPECTION NEGOTIATION & REPAIR-CREDIT BUILDER
// ============================================================================

data class InspectionRepairTemplateItem(
    val key: String,
    val title: String,
    val categoryBadge: String,
    val typicalPaRepairCost: Double,
    val selected: Boolean,
)

data class InspectionNegotiationReport(
    val items: List<InspectionRepairTemplateItem>,
    val selectedCount: Int,
    val totalEstimatedRepairDollars: Double,
    val maxRemainingLtvSellerCreditRoom: Double,
    val effectiveDayOneSellerCreditDollars: Double,
    val unappliedExcessOverCapDollars: Double,
    val monthlyPitiSavedViaPriceReduction: Double,
    val thirtyYearSavedViaPriceReduction: Double,
    val recommendedNegotiationRoute: String,
    val shareableInspectionAddendumText: String,
)

// ============================================================================
// 4. REAL NO-SPEND STREAK & WEEKEND DISCRETIONARY CHALLENGE TRACKER
// ============================================================================

data class NoSpendStreakReport(
    val hasRealExpenseHistory: Boolean,
    val currentNoWantStreakDays: Int,
    val bestNoWantStreakLast30d: Int,
    val zeroWantDaysInLast30d: Int,
    val realAvgDailyWantSpend: Double,
    val estimatedSavedDuringCurrentStreak: Double,
    val suggestedStreakSweepToHouseDollars: Double,
    val streakBadgeLabel: String,
    val headlineSummary: String,
)

// ============================================================================
// 5. PA ACT 1 HOMESTEAD PROPERTY-TAX EXCLUSION & YEAR-2 ESCROW SHOCK GUARD
// ============================================================================

data class PaHomesteadAndEscrowGuardReport(
    val annualBasePropertyTaxDollars: Double,
    val annualHomesteadTaxReductionDollars: Double,
    val netAnnualPropertyTaxAfterHomestead: Double,
    val monthlyPitiReductionFromHomestead: Double,
    val tenYearHomesteadTaxSavings: Double,
    val estimatedAnnualSchoolMillageDriftDollars: Double,
    val recommendedMonthlyEscrowShockBuffer: Double,
    val marchFirstFilingDeadlineLabel: String,
    val guidanceSummary: String,
)

object FlagshipV43Engine {

    private val monthYearFmt = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US)
    private val shortDateFmt = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US)

    private data class InspectionTemplate(
        val key: String,
        val title: String,
        val badge: String,
        val cost: Double,
    )

    private val inspectionTemplates: List<InspectionTemplate> = listOf(
        InspectionTemplate("pa_radon_system", "PA Active Radon Mitigation Fan & Vent (>4.0 pCi/L)", "PA Radon", 1_350.0),
        InspectionTemplate("sewer_lateral", "Sewer Scope Lateral Repair / Root Clearing", "Plumbing", 2_400.0),
        InspectionTemplate("electrical_panel", "Electrical Panel / Double-Tap & GFCI Safety Fixes", "Electrical", 1_850.0),
        InspectionTemplate("roof_flashing", "Roof Flashing, Boot Seals & Shingle Allowance", "Roof", 2_800.0),
        InspectionTemplate("hvac_aging", "Aging HVAC / Heat Exchanger Service Credit", "HVAC", 3_200.0),
        InspectionTemplate("chimney_liner", "Chimney Flue Liner & Masonry Crown Seal", "Exterior", 1_450.0),
        InspectionTemplate("water_heater", "End-of-Life Water Heater Replacement Credit", "Plumbing", 1_550.0),
        InspectionTemplate("grading_sump", "Basement Downspout Grading & Sump Discharge", "Drainage", 950.0),
        InspectionTemplate("wdi_treatment", "PA Wood-Destroying Insect / Termite Treatment", "Pest", 850.0),
    )

    // ========================================================================
    // 1. RENT-LEASE VS. HOME-CLOSING OVERLAP & FIRST-PAYMENT SKIP PLANNER
    // ========================================================================

    fun evaluateLeaseVsClosingTiming(
        goal: HouseGoalEntity,
        activeMortgage: MortgageBreakdown,
        leaseEndDateIso: String?,
        noticeDaysRequired: Int,
        earlyBreakFeeMonths: Double,
        plannedCloseDateIso: String?,
        today: LocalDate = LocalDate.now(),
    ): LeaseVsClosingTimingReport {
        val defaultLeaseEnd = today.plusMonths(5).withDayOfMonth(1).minusDays(1) // End of month ~4 mos out
        val leaseEnd = runCatching {
            if (!leaseEndDateIso.isNullOrBlank()) LocalDate.parse(leaseEndDateIso.trim()) else null
        }.getOrNull() ?: defaultLeaseEnd

        // Ideal sweet-spot close date is ~5th of the month, 1 month prior to lease end!
        val defaultIdealClose = YearMonth.from(leaseEnd).minusMonths(1).atDay(5).let {
            if (it.isBefore(today)) today.plusDays(35).withDayOfMonth(5) else it
        }
        val closeDate = runCatching {
            if (!plannedCloseDateIso.isNullOrBlank()) LocalDate.parse(plannedCloseDateIso.trim()) else null
        }.getOrNull() ?: defaultIdealClose

        val safeNoticeDays = noticeDaysRequired.coerceIn(15, 120)
        val noticeDeadline = leaseEnd.minusDays(safeNoticeDays.toLong())

        // Mortgage arrears rule: closing any day in Month M -> prepaid interest through end of Month M,
        // Month M+1 has $0 mortgage bill ("Skip Month"), and first full PITI payment is due on the 1st of Month M+2!
        val closeYm = YearMonth.from(closeDate)
        val skipYm = closeYm.plusMonths(1)
        val firstMortgageDueDate = closeYm.plusMonths(2).atDay(1)

        val daysInCloseMonth = closeYm.lengthOfMonth()
        val prepaidDays = (daysInCloseMonth - closeDate.dayOfMonth + 1).coerceAtLeast(1)
        val dailyInterest = (activeMortgage.loanPrincipal * (activeMortgage.interestRatePercent / 100.0)) / 365.0
        val prepaidInterestDollars = roundToCents(dailyInterest * prepaidDays.toDouble())

        // Remaining rent from closeDate until leaseEnd
        val overlapDays = ChronoUnit.DAYS.between(closeDate, leaseEnd).coerceAtLeast(0L)
        val overlapMonths = roundToCents(overlapDays.toDouble() / 30.4375)
        val rent = goal.currentMonthlyRent.coerceAtLeast(0.0)
        val rentOverlapCost = roundToCents(overlapMonths * rent)
        val breakFeeCost = roundToCents(rent * earlyBreakFeeMonths.coerceIn(0.0, 6.0))

        val cheaperExit = when {
            overlapDays <= 0L -> "Lease ends on/before closing ($0 overlap)"
            rentOverlapCost <= breakFeeCost ->
                String.format(Locale.US, "Ride out remaining %.1f mo lease ($%,.0f vs. $%,.0f break fee)", overlapMonths, rentOverlapCost, breakFeeCost)
            else ->
                String.format(Locale.US, "Use early lease break ($%,.0f break fee saves $%,.0f vs. riding lease)", breakFeeCost, rentOverlapCost - breakFeeCost)
        }

        // Count how many calendar months require BOTH rent AND a full mortgage payment
        // Rent is paid through YearMonth.from(leaseEnd); full mortgage starts YearMonth.from(firstMortgageDueDate)
        val firstMortYm = YearMonth.from(firstMortgageDueDate)
        val leaseEndYm = YearMonth.from(leaseEnd)
        val doublePayMonths = if (leaseEnd.isBefore(firstMortgageDueDate)) {
            0
        } else {
            (ChronoUnit.MONTHS.between(firstMortYm, leaseEndYm).toInt() + 1).coerceAtLeast(0)
        }

        val idealCloseStart = YearMonth.from(leaseEnd).minusMonths(1).atDay(3)
        val idealCloseEnd = YearMonth.from(leaseEnd).minusMonths(1).atDay(12)
        val smartSavings = roundToCents(max(rent, activeMortgage.totalMonthlyPayment * 0.75))

        val recommendation = String.format(
            Locale.US,
            "Sweet-Spot Closing Window: %s – %s gives you 3+ weeks to paint & move before your lease ends on %s, while %s has $0 mortgage bill (1st payment %s)!",
            idealCloseStart.format(DateTimeFormatter.ofPattern("MMM d", Locale.US)),
            idealCloseEnd.format(shortDateFmt),
            leaseEnd.format(shortDateFmt),
            skipYm.format(monthYearFmt),
            firstMortgageDueDate.format(shortDateFmt),
        )

        return LeaseVsClosingTimingReport(
            effectiveCloseDateIso = closeDate.toString(),
            effectiveLeaseEndDateIso = leaseEnd.toString(),
            noticeRequiredDays = safeNoticeDays,
            noticeDeadlineDateIso = noticeDeadline.toString(),
            paymentFreeSkipMonthLabel = skipYm.format(monthYearFmt),
            firstMortgagePaymentDueDateIso = firstMortgageDueDate.toString(),
            firstMortgagePaymentDisplayLabel = firstMortgageDueDate.format(shortDateFmt),
            prepaidInterestDaysAtClosing = prepaidDays,
            prepaidInterestDollarsAtClosing = prepaidInterestDollars,
            remainingRentOverlapMonths = overlapMonths,
            rentOverlapTotalCost = rentOverlapCost,
            earlyLeaseBreakFeeCost = breakFeeCost,
            cheaperLeaseStrategyLabel = cheaperExit,
            doublePaymentMonthsCount = doublePayMonths,
            idealCloseWindowRecommendation = recommendation,
            estimatedSmartTimingSavings = smartSavings,
        )
    }

    // ========================================================================
    // 2. FUTURE REFINANCE BREAK-EVEN & "DATE THE RATE" PAYBACK CALCULATOR
    // ========================================================================

    fun evaluateRefinanceBreakEven(
        goal: HouseGoalEntity,
        activeMortgage: MortgageBreakdown,
        futureRefiRatePercent: Double,
        estimatedPaRefiClosingCosts: Double,
    ): RefinanceBreakEvenReport {
        val currentRate = activeMortgage.interestRatePercent
        val targetRate = futureRefiRatePercent.coerceIn(2.0, 10.5)
        val rateDrop = roundToCents((currentRate - targetRate).coerceAtLeast(0.0))
        val safeCosts = roundToCents(estimatedPaRefiClosingCosts.coerceIn(500.0, 25_000.0))

        val refiMort = HomeSavingsCalculator.computeMortgageAndAffordability(
            goal = goal,
            overrideHomePrice = activeMortgage.homePrice,
            overrideDownPercent = activeMortgage.downPaymentPercent,
            overrideInterestRate = targetRate,
            overrideTermYears = activeMortgage.termYears,
            overrideHoaMonthly = activeMortgage.monthlyHoa,
        )

        val monthlyNow = roundToCents(activeMortgage.totalMonthlyPayment)
        val monthlyAfter = roundToCents(refiMort.totalMonthlyPayment)
        val monthlySavings = roundToCents((monthlyNow - monthlyAfter).coerceAtLeast(0.0))

        val breakEvenMos = if (monthlySavings > 1.0) {
            ceil(safeCosts / monthlySavings).toInt()
        } else {
            999
        }
        val worthIt = monthlySavings >= 50.0 && breakEvenMos <= 36

        val net3Yr = roundToCents((monthlySavings * 36.0) - safeCosts)
        val net5Yr = roundToCents((monthlySavings * 60.0) - safeCosts)
        val netLife = roundToCents((monthlySavings * (activeMortgage.termYears * 12).toDouble()) - safeCosts)

        val headline = when {
            monthlySavings <= 1.0 ->
                "Set a target refi rate below your current ${String.format(Locale.US, "%.2f%%", currentRate)} rate to model payback."
            breakEvenMos <= 24 ->
                String.format(
                    Locale.US,
                    "Fast Payback (%d mos): Saves $%,.0f/mo and puts you +$%,.0f net ahead after PA refi fees by Year 5 (0%% PA transfer tax on refis!).",
                    breakEvenMos,
                    monthlySavings,
                    net5Yr,
                )
            breakEvenMos <= 42 ->
                String.format(
                    Locale.US,
                    "Moderate Payback (%d mos): Saves $%,.0f/mo (+$%,.0f net over 5 yrs) — worthwhile if staying 4+ years.",
                    breakEvenMos,
                    monthlySavings,
                    net5Yr,
                )
            else ->
                String.format(
                    Locale.US,
                    "Long Payback (%d mos): Wait for at least a 0.75%%+ rate drop before paying $%,.0f in refi closing costs.",
                    breakEvenMos,
                    safeCosts,
                )
        }

        return RefinanceBreakEvenReport(
            currentRatePercent = roundToCents(currentRate),
            futureRefiRatePercent = roundToCents(targetRate),
            rateDropPercent = rateDrop,
            estimatedPaRefiClosingCosts = safeCosts,
            monthlyPaymentNow = monthlyNow,
            monthlyPaymentAfterRefi = monthlyAfter,
            monthlyRefiSavings = monthlySavings,
            breakEvenMonths = breakEvenMos,
            isWorthRefinancing = worthIt,
            netThreeYearSavingsAfterFees = net3Yr,
            netFiveYearSavingsAfterFees = net5Yr,
            netLifetimeSavingsAfterFees = netLife,
            verdictHeadline = headline,
        )
    }

    // ========================================================================
    // 3. PA INSPECTION NEGOTIATION & REPAIR-CREDIT BUILDER
    // ========================================================================

    fun evaluateInspectionNegotiationBuilder(
        selectedKeysCsv: String?,
        goal: HouseGoalEntity,
        paClosingReport: PaCountyClosingBreakdownReport,
        existingSellerAssistDollars: Double,
        activeInterestRatePercent: Double,
    ): InspectionNegotiationReport {
        val selectedSet = selectedKeysCsv.orEmpty()
            .split(",")
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .toSet()

        val items = inspectionTemplates.map { t ->
            InspectionRepairTemplateItem(
                key = t.key,
                title = t.title,
                categoryBadge = t.badge,
                typicalPaRepairCost = t.cost,
                selected = t.key in selectedSet,
            )
        }
        val selected = items.filter { it.selected }
        val repairTotal = roundToCents(selected.sumOf { it.typicalPaRepairCost })

        // LTV max seller concession cap minus any existing upfront seller assist
        val maxPct = when {
            paClosingReport.downPaymentPercent < 10.0 -> 3.0
            paClosingReport.downPaymentPercent < 25.0 -> 6.0
            else -> 9.0
        }
        val maxTotalCreditsAllowed = min(
            paClosingReport.homePrice * (maxPct / 100.0),
            paClosingReport.totalPaClosingCostsAndPrepaids,
        )
        val remainingCreditRoom = roundToCents((maxTotalCreditsAllowed - existingSellerAssistDollars).coerceAtLeast(0.0))
        val effectiveCredit = roundToCents(min(repairTotal, remainingCreditRoom))
        val excessOverCap = roundToCents((repairTotal - effectiveCredit).coerceAtLeast(0.0))

        // Compare against taking repairTotal as a Purchase Price Reduction instead
        val baseMort = HomeSavingsCalculator.computeMortgageAndAffordability(
            goal = goal,
            overrideHomePrice = paClosingReport.homePrice,
            overrideDownPercent = paClosingReport.downPaymentPercent,
            overrideInterestRate = activeInterestRatePercent,
        )
        val reducedPrice = (paClosingReport.homePrice - repairTotal).coerceAtLeast(50_000.0)
        val reducedMort = HomeSavingsCalculator.computeMortgageAndAffordability(
            goal = goal,
            overrideHomePrice = reducedPrice,
            overrideDownPercent = paClosingReport.downPaymentPercent,
            overrideInterestRate = activeInterestRatePercent,
        )
        val moSavedViaPriceCut = roundToCents((baseMort.totalMonthlyPayment - reducedMort.totalMonthlyPayment).coerceAtLeast(0.0))
        val lifeSavedViaPriceCut = roundToCents(moSavedViaPriceCut * 360.0)

        val routeNote = when {
            selected.isEmpty() ->
                "Tap any flagged PA inspection items below (radon, sewer scope, roof, HVAC, panel) — zero artificial repairs pre-checked."
            excessOverCap <= 0.0 ->
                String.format(
                    Locale.US,
                    "Take as PA Seller Closing-Cost Credit: Keeps +$%,.0f cash in your Diamond account on Day 1 to pay your own contractors (vs. only -$%,.0f/mo from a price cut).",
                    effectiveCredit,
                    moSavedViaPriceCut,
                )
            else ->
                String.format(
                    Locale.US,
                    "Split Strategy: Take $%,.0f up to your remaining PA closing-cost credit cap + apply the remaining $%,.0f as a Purchase Price Reduction!",
                    effectiveCredit,
                    excessOverCap,
                )
        }

        val addendumText = buildString {
            appendLine("PENNSYLVANIA BUYER'S REPLY TO INSPECTIONS (BRI) — CREDIT WORKSHEET")
            appendLine(String.format(Locale.US, "Target Home Price: $%,.0f", paClosingReport.homePrice))
            appendLine()
            if (selected.isEmpty()) {
                appendLine("• No inspection credit items currently selected.")
            } else {
                appendLine("Flagged Inspection Items:")
                selected.forEach { item ->
                    appendLine(String.format(Locale.US, "• %s (%s): Est. $%,.0f", item.title, item.categoryBadge, item.typicalPaRepairCost))
                }
                appendLine()
                appendLine(String.format(Locale.US, "Total Estimated Repair Allowance: $%,.0f", repairTotal))
                appendLine(String.format(Locale.US, "Requested Seller Closing-Cost Credit: $%,.0f", effectiveCredit))
                if (excessOverCap > 0.0) {
                    appendLine(String.format(Locale.US, "Requested Additional Purchase Price Reduction: $%,.0f", excessOverCap))
                }
            }
        }.trim()

        return InspectionNegotiationReport(
            items = items,
            selectedCount = selected.size,
            totalEstimatedRepairDollars = repairTotal,
            maxRemainingLtvSellerCreditRoom = remainingCreditRoom,
            effectiveDayOneSellerCreditDollars = effectiveCredit,
            unappliedExcessOverCapDollars = excessOverCap,
            monthlyPitiSavedViaPriceReduction = moSavedViaPriceCut,
            thirtyYearSavedViaPriceReduction = lifeSavedViaPriceCut,
            recommendedNegotiationRoute = routeNote,
            shareableInspectionAddendumText = addendumText,
        )
    }

    // ========================================================================
    // 4. REAL NO-SPEND STREAK & WEEKEND DISCRETIONARY CHALLENGE TRACKER
    // ========================================================================

    fun evaluateNoSpendStreakAndChallenge(
        allEligibleTransactions: List<BudgetTransactionEntity>,
        categories: List<BudgetCategoryEntity>,
        today: LocalDate = LocalDate.now(),
    ): NoSpendStreakReport {
        val wantCatIds = categories
            .filter { it.groupType == "WANT" }
            .map { it.id }
            .toSet()

        val realExpenses = allEligibleTransactions.filter { it.type == "EXPENSE" && it.amount > 0.0 }
        if (realExpenses.isEmpty()) {
            return NoSpendStreakReport(
                hasRealExpenseHistory = false,
                currentNoWantStreakDays = 0,
                bestNoWantStreakLast30d = 0,
                zeroWantDaysInLast30d = 0,
                realAvgDailyWantSpend = 0.0,
                estimatedSavedDuringCurrentStreak = 0.0,
                suggestedStreakSweepToHouseDollars = 0.0,
                streakBadgeLabel = "Awaiting Sync",
                headlineSummary = "Sync or log Diamond checkbook activity to track real consecutive zero-discretionary-spend days.",
            )
        }

        val start30d = today.minusDays(29)
        val wantSpendByDate = HashMap<LocalDate, Double>()
        var totalWantLast30d = 0.0

        realExpenses.forEach { tx ->
            if (tx.categoryId in wantCatIds) {
                val d = runCatching { LocalDate.parse(tx.dateIso) }.getOrNull() ?: return@forEach
                if (!d.isBefore(start30d) && !d.isAfter(today)) {
                    wantSpendByDate[d] = (wantSpendByDate[d] ?: 0.0) + tx.amount
                    totalWantLast30d += tx.amount
                }
            }
        }

        // Earliest real expense date so we never count pre-history days as a fake streak!
        val earliestRealExpenseDate = realExpenses
            .mapNotNull { runCatching { LocalDate.parse(it.dateIso) }.getOrNull() }
            .minOrNull() ?: today
        val floorDate = maxOf(start30d, earliestRealExpenseDate)

        var currentStreak = 0
        var cursor = today
        while (!cursor.isBefore(floorDate)) {
            if ((wantSpendByDate[cursor] ?: 0.0) <= 0.01) {
                currentStreak++
                cursor = cursor.minusDays(1)
            } else {
                break
            }
        }

        var bestStreak = 0
        var running = 0
        var zeroWantDays = 0
        var walk = floorDate
        while (!walk.isAfter(today)) {
            if ((wantSpendByDate[walk] ?: 0.0) <= 0.01) {
                zeroWantDays++
                running++
                if (running > bestStreak) bestStreak = running
            } else {
                running = 0
            }
            walk = walk.plusDays(1)
        }

        val activeSpanDays = (ChronoUnit.DAYS.between(floorDate, today).toInt() + 1).coerceAtLeast(1)
        val avgDailyWant = roundToCents(totalWantLast30d / activeSpanDays.toDouble())
        val savedInStreak = roundToCents(currentStreak * avgDailyWant)
        val suggestedSweep = roundToCents(if (savedInStreak >= 20.0) savedInStreak else 0.0)

        val badge = when {
            currentStreak >= 5 -> "🔥 ${currentStreak}-Day Streak"
            currentStreak >= 2 -> "✨ ${currentStreak}-Day Streak"
            currentStreak == 1 -> "1-Day Clean"
            else -> "Reset Today"
        }

        val summary = if (currentStreak >= 2 && savedInStreak >= 15.0) {
            String.format(
                Locale.US,
                "%d consecutive days with $0 discretionary Wants! Based on your real $%,.0f/day Wants average, you kept ~$%,.0f unspent.",
                currentStreak,
                avgDailyWant,
                savedInStreak,
            )
        } else if (currentStreak >= 1) {
            "$currentStreak day(s) without discretionary Wants spending ($zeroWantDays zero-Want days in this window · best streak ${bestStreak}d)."
        } else {
            "Logged Wants spending today — $zeroWantDays zero-Want days recorded so far (best streak ${bestStreak}d)."
        }

        return NoSpendStreakReport(
            hasRealExpenseHistory = true,
            currentNoWantStreakDays = currentStreak,
            bestNoWantStreakLast30d = bestStreak,
            zeroWantDaysInLast30d = zeroWantDays,
            realAvgDailyWantSpend = avgDailyWant,
            estimatedSavedDuringCurrentStreak = savedInStreak,
            suggestedStreakSweepToHouseDollars = suggestedSweep,
            streakBadgeLabel = badge,
            headlineSummary = summary,
        )
    }

    // ========================================================================
    // 5. PA ACT 1 HOMESTEAD PROPERTY-TAX EXCLUSION & ESCROW SHOCK GUARD
    // ========================================================================

    fun evaluatePaHomesteadAndEscrowGuard(
        goal: HouseGoalEntity,
        activeMortgage: MortgageBreakdown,
        annualHomesteadReductionDollars: Double,
        today: LocalDate = LocalDate.now(),
    ): PaHomesteadAndEscrowGuardReport {
        val baseAnnualTax = roundToCents(activeMortgage.monthlyPropertyTax * 12.0)
        val safeHomestead = roundToCents(min(annualHomesteadReductionDollars.coerceIn(0.0, 1_500.0), baseAnnualTax))
        val netAnnualTax = roundToCents((baseAnnualTax - safeHomestead).coerceAtLeast(0.0))
        val monthlyDrop = roundToCents(safeHomestead / 12.0)
        val tenYearSaved = roundToCents(safeHomestead * 10.0)

        // Typical 3.8%/yr PA school-district millage drift protection buffer
        val annualMillageDrift = roundToCents(netAnnualTax * 0.038)
        val monthlyEscrowBuffer = roundToCents((annualMillageDrift / 12.0).coerceAtLeast(15.0))

        val nextMarchFirst = LocalDate.of(today.year, 3, 1).let {
            if (it.isBefore(today)) it.plusYears(1) else it
        }
        val deadlineLabel = "March 1, ${nextMarchFirst.year}"

        val guidance = String.format(
            Locale.US,
            "File your PA County Act 1 Homestead Application by %s after closing to cut school taxes by ~$%,.0f/yr (-$%,.0f/mo PITI), and keep +$%,.0f/mo buffered against Year-2 school-tax drift.",
            deadlineLabel,
            safeHomestead,
            monthlyDrop,
            monthlyEscrowBuffer,
        )

        return PaHomesteadAndEscrowGuardReport(
            annualBasePropertyTaxDollars = baseAnnualTax,
            annualHomesteadTaxReductionDollars = safeHomestead,
            netAnnualPropertyTaxAfterHomestead = netAnnualTax,
            monthlyPitiReductionFromHomestead = monthlyDrop,
            tenYearHomesteadTaxSavings = tenYearSaved,
            estimatedAnnualSchoolMillageDriftDollars = annualMillageDrift,
            recommendedMonthlyEscrowShockBuffer = monthlyEscrowBuffer,
            marchFirstFilingDeadlineLabel = deadlineLabel,
            guidanceSummary = guidance,
        )
    }

    private fun roundToCents(v: Double): Double = (v * 100.0).roundToLong() / 100.0
}
