package com.geist.homekey

import com.geist.homekey.data.BudgetTransactionEntity
import com.geist.homekey.data.SeedData
import com.geist.homekey.domain.FlagshipV40Engine
import com.geist.homekey.domain.FlagshipV43Engine
import com.geist.homekey.domain.HomeSavingsCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class FlagshipV43FeaturesTest {

    @Test
    fun leaseVsClosingTiming_computesArrearsSkipMonth_zeroDoublePayMonths_andNoticeDeadline() {
        val goal = SeedData.zeroSlateHouseGoal().copy(
            targetHomePrice = 350_000.0,
            downPaymentPercent = 15.0,
            mortgageRate30Yr = 6.25,
            currentMonthlyRent = 1_650.0,
        )
        val mortgage = HomeSavingsCalculator.computeMortgageAndAffordability(goal)

        // Close May 5, 2027 with lease ending May 31, 2027 -> June 2027 is $0 mortgage skip month, 1st bill July 1, 2027 (0 double-pay months!)
        val sweetSpot = FlagshipV43Engine.evaluateLeaseVsClosingTiming(
            goal = goal,
            activeMortgage = mortgage,
            leaseEndDateIso = "2027-05-31",
            noticeDaysRequired = 60,
            earlyBreakFeeMonths = 2.0,
            plannedCloseDateIso = "2027-05-05",
            today = LocalDate.of(2026, 12, 25),
        )
        assertEquals("June 2027", sweetSpot.paymentFreeSkipMonthLabel)
        assertEquals("2027-07-01", sweetSpot.firstMortgagePaymentDueDateIso)
        assertEquals("2027-04-01", sweetSpot.noticeDeadlineDateIso)
        assertEquals(27, sweetSpot.prepaidInterestDaysAtClosing)
        assertEquals(0, sweetSpot.doublePaymentMonthsCount)
        assertTrue(sweetSpot.rentOverlapTotalCost < sweetSpot.earlyLeaseBreakFeeCost)

        // Close May 5, 2027 with lease running through Sep 30, 2027 -> 3 double-pay months (Jul, Aug, Sep) & early break fee is cheaper!
        val longOverlap = FlagshipV43Engine.evaluateLeaseVsClosingTiming(
            goal = goal,
            activeMortgage = mortgage,
            leaseEndDateIso = "2027-09-30",
            noticeDaysRequired = 60,
            earlyBreakFeeMonths = 2.0,
            plannedCloseDateIso = "2027-05-05",
            today = LocalDate.of(2026, 12, 25),
        )
        assertEquals(3, longOverlap.doublePaymentMonthsCount)
        assertTrue(longOverlap.earlyLeaseBreakFeeCost < longOverlap.rentOverlapTotalCost)
    }

    @Test
    fun refinanceBreakEven_computesPaybackMonths_andNetFiveYearSavingsAfterPaRefiFees() {
        val goal = SeedData.zeroSlateHouseGoal().copy(
            targetHomePrice = 375_000.0,
            downPaymentPercent = 15.0,
            mortgageRate30Yr = 6.45,
        )
        val activeMort = HomeSavingsCalculator.computeMortgageAndAffordability(goal)

        val refi = FlagshipV43Engine.evaluateRefinanceBreakEven(
            goal = goal,
            activeMortgage = activeMort,
            futureRefiRatePercent = 5.25,
            estimatedPaRefiClosingCosts = 3_800.0,
        )

        assertEquals(1.20, refi.rateDropPercent, 0.01)
        assertTrue(refi.monthlyRefiSavings > 220.0)
        assertTrue(refi.breakEvenMonths in 10..20)
        assertTrue(refi.isWorthRefinancing)
        assertTrue(refi.netFiveYearSavingsAfterFees > 9_000.0)
    }

    @Test
    fun inspectionNegotiationBuilder_startsAtZeroWithNothingPrechecked_andSplitsExcessAboveLtvCreditCap() {
        val goal = SeedData.zeroSlateHouseGoal().copy(
            targetHomePrice = 300_000.0,
            downPaymentPercent = 5.0, // 3% Conventional LTV cap = $9,000 max total seller credits
        )
        val paClosing = FlagshipV40Engine.evaluatePaCountyClosingBreakdown(
            profileKey = "MONTGOMERY_BERKS_STD",
            customBuyerTransferTaxPercent = 1.0,
            homePrice = 300_000.0,
            downPaymentPercent = 5.0,
            annualInterestRatePercent = 6.25,
            goal = goal,
            verifiedDiamondHomeCash = 30_000.0,
        )

        // 1. Empty CSV -> $0 pre-checked
        val empty = FlagshipV43Engine.evaluateInspectionNegotiationBuilder(
            selectedKeysCsv = "",
            goal = goal,
            paClosingReport = paClosing,
            existingSellerAssistDollars = 0.0,
            activeInterestRatePercent = 6.25,
        )
        assertEquals(0, empty.selectedCount)
        assertEquals(0.0, empty.totalEstimatedRepairDollars, 0.001)

        // 2. Radon ($1,350) + Sewer ($2,400) = $3,750 with $0 existing assist -> 100% fits as Day-1 seller credit!
        val fitsCap = FlagshipV43Engine.evaluateInspectionNegotiationBuilder(
            selectedKeysCsv = "pa_radon_system,sewer_lateral",
            goal = goal,
            paClosingReport = paClosing,
            existingSellerAssistDollars = 0.0,
            activeInterestRatePercent = 6.25,
        )
        assertEquals(2, fitsCap.selectedCount)
        assertEquals(3_750.0, fitsCap.totalEstimatedRepairDollars, 0.01)
        assertEquals(3_750.0, fitsCap.effectiveDayOneSellerCreditDollars, 0.01)
        assertEquals(0.0, fitsCap.unappliedExcessOverCapDollars, 0.01)
        assertTrue(fitsCap.shareableInspectionAddendumText.contains("PA Active Radon Mitigation"))

        // 3. With $7,000 existing seller assist on a $9,000 3% LTV cap, only $2,000 credit room remains -> $1,750 splits to price cut!
        val splitCap = FlagshipV43Engine.evaluateInspectionNegotiationBuilder(
            selectedKeysCsv = "pa_radon_system,sewer_lateral",
            goal = goal,
            paClosingReport = paClosing,
            existingSellerAssistDollars = 7_000.0,
            activeInterestRatePercent = 6.25,
        )
        assertEquals(2_000.0, splitCap.effectiveDayOneSellerCreditDollars, 0.01)
        assertEquals(1_750.0, splitCap.unappliedExcessOverCapDollars, 0.01)
    }

    @Test
    fun noSpendStreak_neverInventsFakeStreakWhenEmpty_andCountsRealZeroWantDaysIgnoringNeeds() {
        val today = LocalDate.of(2026, 12, 25)
        val categories = SeedData.defaultCategories()

        // 1. Zero real expenses -> 0 streak (zero artificial streaks!)
        val empty = FlagshipV43Engine.evaluateNoSpendStreakAndChallenge(
            allEligibleTransactions = emptyList(),
            categories = categories,
            today = today,
        )
        assertFalse(empty.hasRealExpenseHistory)
        assertEquals(0, empty.currentNoWantStreakDays)
        assertEquals(0.0, empty.estimatedSavedDuringCurrentStreak, 0.001)

        // 2. Dining WANT on Dec 21, Groceries NEED on Dec 24 (Needs do NOT break a zero-Wants streak!), $0 Wants Dec 22, 23, 24, 25 -> 4-day streak!
        val realTxs = listOf(
            BudgetTransactionEntity(
                id = "w0",
                dateIso = "2026-12-15",
                monthKey = "2026-12",
                type = "EXPENSE",
                categoryId = "cat_shopping", // WANT
                title = "Target",
                amount = 110.0,
            ),
            BudgetTransactionEntity(
                id = "w1",
                dateIso = "2026-12-21",
                monthKey = "2026-12",
                type = "EXPENSE",
                categoryId = "cat_dining", // WANT
                title = "Local Pizza",
                amount = 55.0,
            ),
            BudgetTransactionEntity(
                id = "n1",
                dateIso = "2026-12-24",
                monthKey = "2026-12",
                type = "EXPENSE",
                categoryId = "cat_groceries", // NEED -> does not break zero-Want streak!
                title = "Giant Groceries",
                amount = 140.0,
            ),
        )
        val active = FlagshipV43Engine.evaluateNoSpendStreakAndChallenge(
            allEligibleTransactions = realTxs,
            categories = categories,
            today = today,
        )
        assertTrue(active.hasRealExpenseHistory)
        assertEquals(4, active.currentNoWantStreakDays) // Dec 22, 23, 24, 25
        assertTrue(active.bestNoWantStreakLast30d >= 5) // Dec 16..20 = 5 days
        assertTrue(active.estimatedSavedDuringCurrentStreak > 40.0)
    }

    @Test
    fun paHomesteadAndEscrowGuard_reducesMonthlyPiti_andComputesYear2DriftBuffer() {
        val goal = SeedData.zeroSlateHouseGoal().copy(
            targetHomePrice = 350_000.0,
            propertyTaxRatePercent = 1.58,
        )
        val mort = HomeSavingsCalculator.computeMortgageAndAffordability(goal)

        val report = FlagshipV43Engine.evaluatePaHomesteadAndEscrowGuard(
            goal = goal,
            activeMortgage = mort,
            annualHomesteadReductionDollars = 360.0,
            today = LocalDate.of(2026, 12, 25),
        )

        assertEquals(30.0, report.monthlyPitiReductionFromHomestead, 0.01)
        assertEquals(3_600.0, report.tenYearHomesteadTaxSavings, 0.01)
        assertEquals("March 1, 2027", report.marchFirstFilingDeadlineLabel)
        assertTrue(report.recommendedMonthlyEscrowShockBuffer >= 15.0)
    }
}
