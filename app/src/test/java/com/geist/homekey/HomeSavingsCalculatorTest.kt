package com.geist.homekey

import com.geist.homekey.data.BudgetCategoryEntity
import com.geist.homekey.data.HouseGoalEntity
import com.geist.homekey.domain.AffordabilityVerdict
import com.geist.homekey.domain.HomeSavingsCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.YearMonth

class HomeSavingsCalculatorTest {

    @Test
    fun cashToClose_computesDownPaymentClosingAndReserveAccurately() {
        val goal = HouseGoalEntity(
            targetHomePrice = 400_000.0,
            downPaymentPercent = 20.0,
            closingCostPercent = 3.5,
            moveInReserveAmount = 10_000.0,
            currentSavedAmount = 52_000.0,
        )
        val res = HomeSavingsCalculator.computeCashToClose(goal)

        assertEquals(80_000.0, res.downPaymentDollars, 0.01)
        assertEquals(14_000.0, res.closingCostsDollars, 0.01)
        assertEquals(104_000.0, res.totalCashNeeded, 0.01)
        assertEquals(52_000.0, res.remainingNeeded, 0.01)
        assertEquals(0.50f, res.progressFraction, 0.001f)
        assertTrue(res.avoidsPmi)
        // 5% down ($20k) + closing ($14k) = $34k <= $52k saved -> milestone 2 reached!
        assertTrue(res.milestones[1].reached)
        // Full 20% down ($80k) > $52k saved -> milestone 3 not yet reached
        assertFalse(res.milestones[2].reached)
    }

    @Test
    fun savingsTimeline_accountsForHysaCompoundingAndShavesMonthsInCutbackSimulator() {
        val goal = HouseGoalEntity(
            targetHomePrice = 400_000.0,
            downPaymentPercent = 20.0,
            closingCostPercent = 3.0,
            moveInReserveAmount = 8_000.0, // total target = 80k + 12k + 8k = 100k
            currentSavedAmount = 25_000.0,
            plannedMonthlyContribution = 1_250.0,
            hysaApyPercent = 4.5,
            targetBuyDateIso = "2030-01-01",
        )
        val categories = listOf(
            BudgetCategoryEntity("dining", "Dining", "WANT", 600.0, "dining", "#D97706", 1),
            BudgetCategoryEntity("subs", "Subscriptions", "WANT", 200.0, "subscriptions", "#7C3AED", 2),
        )

        val sim = HomeSavingsCalculator.simulateCutbacks(
            goal = goal,
            categories = categories,
            cutbackPercentByCategoryId = mapOf("dining" to 50, "subs" to 50), // +$400/mo
            extraMonthlyIncome = 200.0, // +$200/mo -> +$600/mo total
            oneTimeWindfall = 3_000.0,
            startYearMonth = YearMonth.of(2027, 1),
        )

        assertTrue(sim.baselineTimeline.reachable)
        assertTrue(sim.acceleratedTimeline.reachable)
        assertTrue(sim.baselineTimeline.totalHysaInterestEarned > 1_000.0)
        assertEquals(400.0, sim.monthlyTrimmedFromCategories, 0.01)
        assertEquals(1_850.0, sim.newMonthlyContribution, 0.01)
        assertTrue(sim.monthsShavedOff >= 12)
    }

    @Test
    fun mortgageAndAffordability_calculatesPmiBelow20PercentAndDtiVerdict() {
        val goal = HouseGoalEntity(
            targetHomePrice = 420_000.0,
            downPaymentPercent = 10.0,
            mortgageRate30Yr = 6.5,
            loanTermYears = 30,
            propertyTaxRatePercent = 1.2,
            homeInsuranceAnnual = 1_500.0,
            hoaMonthly = 50.0,
            pmiRatePercent = 0.60,
            grossAnnualIncome = 156_000.0, // $13,000/mo gross
            existingMonthlyDebts = 350.0,
            currentMonthlyRent = 2_000.0,
        )

        val lowDown = HomeSavingsCalculator.computeMortgageAndAffordability(goal)
        assertTrue(lowDown.monthlyPmi > 150.0)
        assertTrue(lowDown.monthsUntilPmiDrops in 60..140)
        assertEquals(AffordabilityVerdict.COMFORTABLE, lowDown.verdict)
        assertTrue(lowDown.recommendedMaxHomePrice >= 420_000.0)

        val twentyDown = HomeSavingsCalculator.computeMortgageAndAffordability(
            goal = goal,
            overrideDownPercent = 20.0,
        )
        assertEquals(0.0, twentyDown.monthlyPmi, 0.01)
        assertEquals(0, twentyDown.monthsUntilPmiDrops)
        assertTrue(twentyDown.totalMonthlyPayment < lowDown.totalMonthlyPayment)
    }
}
