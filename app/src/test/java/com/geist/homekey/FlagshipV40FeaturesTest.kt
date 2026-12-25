package com.geist.homekey

import com.geist.homekey.data.BudgetTransactionEntity
import com.geist.homekey.data.RecurringBillEntity
import com.geist.homekey.data.SeedData
import com.geist.homekey.domain.CoolingOffImpulseItem
import com.geist.homekey.domain.DayCushionHeatTier
import com.geist.homekey.domain.DetectedRecurringBillCandidate
import com.geist.homekey.domain.FlagshipV40Engine
import com.geist.homekey.domain.ForecastDayPoint
import com.geist.homekey.domain.HomeSavingsCalculator
import com.geist.homekey.domain.PriceHikeAlert
import com.geist.homekey.domain.PurchaseSafetyLevel
import com.geist.homekey.domain.ThirtyDayCashForecastReport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class FlagshipV40FeaturesTest {

    private fun sampleForecast(lowestBalance: Double): ThirtyDayCashForecastReport {
        val baseDate = LocalDate.of(2026, 12, 25)
        val points = (0 until 30).map { idx ->
            val d = baseDate.plusDays(idx.toLong())
            val bal = when (idx) {
                5 -> lowestBalance
                10 -> 600.0
                else -> 1_400.0
            }
            ForecastDayPoint(
                dayOffset = idx,
                dateIso = d.toString(),
                shortDateLabel = "Dec ${d.dayOfMonth}",
                projectedBalance = bal,
                inflowDollars = if (idx == 14) 2_400.0 else 0.0,
                outflowDollars = if (idx == 5) 950.0 else 0.0,
                eventsSummary = if (idx == 5) listOf("-Rent ($950)") else emptyList(),
            )
        }
        return ThirtyDayCashForecastReport(
            hasLinkedChecking = true,
            startingCheckingBalance = 1_400.0,
            endingBalanceDay30 = 1_850.0,
            lowestProjectedBalance = lowestBalance,
            lowestBalanceDateIso = baseDate.plusDays(5).toString(),
            lowestBalanceShortLabel = "Dec 30",
            totalProjectedInflows30d = 2_400.0,
            totalProjectedBills30d = 1_950.0,
            isLowCushionRisk = lowestBalance < 250.0,
            safestSetAsideDateLabel = "Jan 8",
            safestSetAsideAmount = 400.0,
            statusHeadline = "Healthy 30-day cushion",
            dailyPoints = points,
        )
    }

    @Test
    fun purchaseGuardrailAndCoolingOffVault_flags250CushionBreach_andTracksSkippedImpulseSavings() {
        val goal = SeedData.zeroSlateHouseGoal().copy(
            plannedMonthlyContribution = 913.125, // ~$30/day house save rate
            hysaApyPercent = 4.35,
        )
        val forecast = sampleForecast(lowestBalance = 620.0)

        // 1. $120 purchase keeps 30d low at $500 (>= $250) and fits inside $400 Safe-to-Spend -> SAFE_GREEN
        val safeEval = FlagshipV40Engine.evaluatePurchaseGuardrail(
            candidateAmount = 120.0,
            thirtyDayForecast = forecast,
            monthlySafeToSpendRemaining = 400.0,
            spendableUnallocatedDiamondCash = 550.0,
            goal = goal,
        )
        assertEquals(PurchaseSafetyLevel.SAFE_GREEN, safeEval.level)
        assertEquals(500.0, safeEval.new30DayLowestBalanceAfterPurchase, 0.01)
        assertEquals(280.0, safeEval.remainingSafeToSpendAfterPurchase, 0.01)
        assertEquals(4, safeEval.houseTimelineDaysAdded)
        assertTrue(safeEval.fiveYearCompoundedHomeCost > 145.0)

        // 2. $300 purchase keeps 30d low at $320 (>= $250), but exceeds $200 Safe-to-Spend -> CAUTION_AMBER
        val cautionEval = FlagshipV40Engine.evaluatePurchaseGuardrail(
            candidateAmount = 300.0,
            thirtyDayForecast = forecast,
            monthlySafeToSpendRemaining = 200.0,
            spendableUnallocatedDiamondCash = 550.0,
            goal = goal,
        )
        assertEquals(PurchaseSafetyLevel.CAUTION_AMBER, cautionEval.level)
        assertEquals(320.0, cautionEval.new30DayLowestBalanceAfterPurchase, 0.01)

        // 3. $420 purchase drops 30d low to $200 (< $250 safety buffer) -> HOLD_RED
        val holdEval = FlagshipV40Engine.evaluatePurchaseGuardrail(
            candidateAmount = 420.0,
            thirtyDayForecast = forecast,
            monthlySafeToSpendRemaining = 500.0,
            spendableUnallocatedDiamondCash = 600.0,
            goal = goal,
        )
        assertEquals(PurchaseSafetyLevel.HOLD_RED, holdEval.level)
        assertEquals(200.0, holdEval.new30DayLowestBalanceAfterPurchase, 0.01)

        // 4. 72-Hour Cooling-Off Vault JSON round-trip & skipped dollars/days saved
        val nowMs = 1_798_000_000_000L
        val items = listOf(
            CoolingOffImpulseItem(
                id = "c1",
                title = "OLED Monitor Upgrade",
                amount = 450.0,
                createdAtEpochMs = nowMs - (12L * 3_600_000L),
                status = "COOLING",
            ),
            CoolingOffImpulseItem(
                id = "c2",
                title = "Impulse Jacket",
                amount = 180.0,
                createdAtEpochMs = nowMs - (80L * 3_600_000L),
                status = "SKIPPED_FOR_HOME",
            ),
            CoolingOffImpulseItem(
                id = "c3",
                title = "Espresso Grinder",
                amount = 120.0,
                createdAtEpochMs = nowMs - (90L * 3_600_000L),
                status = "SKIPPED_FOR_HOME",
            ),
        )
        assertEquals(60, items[0].hoursRemaining72h(nowMs))
        assertEquals(0, items[1].hoursRemaining72h(nowMs))

        val json = FlagshipV40Engine.serializeCoolingOffItems(items)
        val parsed = FlagshipV40Engine.parseCoolingOffItems(json)
        assertEquals(3, parsed.size)

        val summary = FlagshipV40Engine.summarizeCoolingOffVault(
            items = parsed,
            plannedMonthlyHouseContribution = 913.125, // $30/day
        )
        assertEquals(1, summary.activeCoolingItems.size)
        assertEquals(2, summary.skippedForHomeCount)
        assertEquals(300.0, summary.totalDollarsSavedBySkipping, 0.01)
        assertEquals(10, summary.daysShavedBySkippedPurchases)
    }

    @Test
    fun afterKeysHomeownerBudget_neverGuessesArtificialLifestyle_andSwapsRentForPitiAndMaintenance() {
        val goal = SeedData.zeroSlateHouseGoal().copy(
            targetHomePrice = 330_000.0,
            downPaymentPercent = 15.0,
            mortgageRate30Yr = 6.25,
            currentMonthlyRent = 1_350.0,
            monthlyNetTakeHome = 5_800.0,
        )
        val categories = SeedData.defaultCategories()
        val mortgage = HomeSavingsCalculator.computeMortgageAndAffordability(goal)

        // 1. Zero real expenses -> zero artificial lifestyle guesses (AWAITING_DATA)
        val emptyReport = FlagshipV40Engine.evaluateRealLifeAfterKeysBudget(
            goal = goal,
            mortgageBreakdown = mortgage,
            allEligibleTransactions = emptyList(),
            categories = categories,
        )
        assertFalse(emptyReport.hasRealSpendingHistory)
        assertEquals(0, emptyReport.monthsOfRealHistoryAnalyzed)
        assertEquals(0.0, emptyReport.realAvgMonthlyNonRentLifestyleSpend, 0.001)
        assertEquals("AWAITING_DATA", emptyReport.statusTier)

        // 2. Two months of real Diamond history (including rent, which MUST be excluded from post-closing lifestyle!)
        val realTxs = listOf(
            BudgetTransactionEntity(
                id = "inc_1",
                dateIso = "2026-11-15",
                monthKey = "2026-11",
                type = "INCOME",
                categoryId = "income",
                title = "Payroll Direct Deposit",
                amount = 6_000.0,
            ),
            BudgetTransactionEntity(
                id = "inc_2",
                dateIso = "2026-12-15",
                monthKey = "2026-12",
                type = "INCOME",
                categoryId = "income",
                title = "Payroll Direct Deposit",
                amount = 6_200.0,
            ),
            // Rent in Nov & Dec ($1,350/mo) -> must NOT be counted in non-rent lifestyle!
            BudgetTransactionEntity(
                id = "rent_nov",
                dateIso = "2026-11-01",
                monthKey = "2026-11",
                type = "EXPENSE",
                categoryId = "cat_rent",
                title = "Apartment Rent",
                amount = 1_350.0,
            ),
            BudgetTransactionEntity(
                id = "rent_dec",
                dateIso = "2026-12-01",
                monthKey = "2026-12",
                type = "EXPENSE",
                categoryId = "cat_rent",
                title = "Apartment Rent",
                amount = 1_350.0,
            ),
            // Non-rent expenses: Nov = $1,100, Dec = $1,300 -> 2-mo real avg = $1,200/mo
            BudgetTransactionEntity(
                id = "groc_nov",
                dateIso = "2026-11-10",
                monthKey = "2026-11",
                type = "EXPENSE",
                categoryId = "cat_groceries",
                title = "Giant Food Stores",
                amount = 700.0,
            ),
            BudgetTransactionEntity(
                id = "din_nov",
                dateIso = "2026-11-18",
                monthKey = "2026-11",
                type = "EXPENSE",
                categoryId = "cat_dining",
                title = "Local Diner",
                amount = 400.0,
            ),
            BudgetTransactionEntity(
                id = "groc_dec",
                dateIso = "2026-12-11",
                monthKey = "2026-12",
                type = "EXPENSE",
                categoryId = "cat_groceries",
                title = "Wegmans",
                amount = 800.0,
            ),
            BudgetTransactionEntity(
                id = "auto_dec",
                dateIso = "2026-12-19",
                monthKey = "2026-12",
                type = "EXPENSE",
                categoryId = "cat_transport",
                title = "Wawa Fuel",
                amount = 500.0,
            ),
        )

        val realReport = FlagshipV40Engine.evaluateRealLifeAfterKeysBudget(
            goal = goal,
            mortgageBreakdown = mortgage,
            allEligibleTransactions = realTxs,
            categories = categories,
        )
        assertTrue(realReport.hasRealSpendingHistory)
        assertEquals(2, realReport.monthsOfRealHistoryAnalyzed)
        assertEquals(6_100.0, realReport.effectiveMonthlyTakeHome, 0.01)
        assertEquals(1_200.0, realReport.realAvgMonthlyNonRentLifestyleSpend, 0.01)
        assertEquals(275.0, realReport.monthlyOnePercentMaintenanceReserve, 0.01) // $330k * 1% / 12
        assertEquals(145.0, realReport.estimatedHomeUtilityJumpVsRent, 0.01)
        assertTrue(realReport.projectedMonthlyHomeownerSurplus > 1_500.0)
        assertEquals("COMFORTABLE", realReport.statusTier)
    }

    @Test
    fun paCountyClosingEngine_appliesLocalityTransferTax_statutoryTitleCurve_andEscrowPrepaids() {
        val goal = SeedData.zeroSlateHouseGoal().copy(
            targetHomePrice = 350_000.0,
            downPaymentPercent = 10.0,
            propertyTaxRatePercent = 1.58,
            homeInsuranceAnnual = 1_500.0,
            moveInReserveAmount = 8_000.0,
        )

        val montco = FlagshipV40Engine.evaluatePaCountyClosingBreakdown(
            profileKey = "MONTGOMERY_BERKS_STD",
            customBuyerTransferTaxPercent = 1.0,
            homePrice = 350_000.0,
            downPaymentPercent = 10.0,
            annualInterestRatePercent = 6.25,
            goal = goal,
            verifiedDiamondHomeCash = 25_000.0,
        )
        // 1.0% buyer transfer tax on $350,000 = $3,500
        assertEquals(3_500.0, montco.buyerRealtyTransferTaxDollars, 0.01)
        assertEquals(35_000.0, montco.downPaymentDollars, 0.01)
        assertTrue(montco.paStatutoryTitleInsuranceDollars in 1_800.0..2_600.0)
        assertEquals(6, montco.lineItems.size)
        assertEquals(
            montco.totalAllInPaCashToClose - 25_000.0,
            montco.remainingPaCashGap,
            0.02,
        )

        // Reading City Home-Rule (2.5% buyer share) -> $8,750 transfer tax ($5,250 higher than standard 1.0% PA!)
        val reading = FlagshipV40Engine.evaluatePaCountyClosingBreakdown(
            profileKey = "READING_CITY",
            customBuyerTransferTaxPercent = 1.0,
            homePrice = 350_000.0,
            downPaymentPercent = 10.0,
            annualInterestRatePercent = 6.25,
            goal = goal,
            verifiedDiamondHomeCash = 25_000.0,
        )
        assertEquals(8_750.0, reading.buyerRealtyTransferTaxDollars, 0.01)
        assertEquals(5_250.0, reading.totalAllInPaCashToClose - montco.totalAllInPaCashToClose, 0.02)

        // Custom PA locality override (1.75%)
        val custom = FlagshipV40Engine.evaluatePaCountyClosingBreakdown(
            profileKey = "CUSTOM",
            customBuyerTransferTaxPercent = 1.75,
            homePrice = 350_000.0,
            downPaymentPercent = 10.0,
            annualInterestRatePercent = 6.25,
            goal = goal,
            verifiedDiamondHomeCash = 25_000.0,
        )
        assertEquals(6_125.0, custom.buyerRealtyTransferTaxDollars, 0.01)
    }

    @Test
    fun subscriptionCommandCenter_excludesRent_flags7DayRenewalsAndPriceCreep_andComputesTrimAcceleration() {
        val goal = SeedData.zeroSlateHouseGoal().copy(
            plannedMonthlyContribution = 1_000.0,
            hysaApyPercent = 4.35,
        )
        val bills = listOf(
            RecurringBillEntity(
                id = "b_rent",
                title = "Rent",
                categoryId = "cat_rent",
                amount = 1_300.0,
                dueDayOfMonth = 1,
            ),
            RecurringBillEntity(
                id = "b_fiber",
                title = "Verizon Fios",
                categoryId = "cat_utilities",
                amount = 89.99,
                dueDayOfMonth = 28,
            ),
            RecurringBillEntity(
                id = "b_stream",
                title = "YouTube TV",
                categoryId = "cat_subscriptions",
                amount = 82.99,
                dueDayOfMonth = 27,
            ),
        )
        val detected = listOf(
            DetectedRecurringBillCandidate(
                merchantKey = "gym_club",
                displayTitle = "Unused Gym Club",
                averageAmount = 49.99,
                estimatedDueDay = 12,
                categoryId = "cat_wants",
                occurrences = 3,
                monthsSeen = 3,
                confidenceLabel = "3 consecutive months",
            ),
        )
        val hikes = listOf(
            PriceHikeAlert(
                merchantTitle = "YouTube TV",
                previousAvgAmount = 72.99,
                latestAmount = 82.99,
                monthlyIncrease = 10.00,
                annualExtraCost = 120.00,
                daysShavedIfTrimmed = 4,
            ),
        )

        val report = FlagshipV40Engine.evaluateSubscriptionCommandCenter(
            recurringBills = bills,
            detectedRecurringBills = detected,
            priceHikeAlerts = hikes,
            trimmedKeysCsv = "bill_b_stream,det_gym_club",
            goal = goal,
            remainingCashToCloseGap = 36_000.0,
            today = LocalDate.of(2026, 12, 25),
        )

        // Rent ($1,300) excluded; 3 non-rent recurring items included ($89.99 + $82.99 + $49.99 = $222.97/mo)
        assertEquals(3, report.items.size)
        assertEquals(222.97, report.totalMonthlyRecurringBurn, 0.01)
        assertEquals(2_675.64, report.totalAnnualRecurringBurn, 0.02)

        // Both Dec 27 (2 days) and Dec 28 (3 days) fall inside the 7-day renewal radar
        assertEquals(2, report.upcoming7DayRenewals.size)
        assertTrue(report.items.first { it.title == "YouTube TV" }.hasPriceCreepAlert)

        // Trimming YouTube TV ($82.99) + Gym ($49.99) = $132.98/mo ($1,595.76/yr) swept into Home HYSA
        assertEquals(2, report.selectedTrimCount)
        assertEquals(132.98, report.selectedMonthlyTrimSavings, 0.01)
        assertEquals(1_595.76, report.selectedAnnualTrimSavings, 0.02)
        assertTrue(report.monthsShavedOffHouseTimeline >= 3)
        assertTrue(report.daysShavedOffHouseTimeline >= 90)
        assertTrue(report.fiveYearCompoundedHomeGain > 8_800.0)
    }

    @Test
    fun thirtyDayHeatMapAndBillBalancer_assignsCushionHeatTiers_andDetectsHalfMonthPaycheckSqueeze() {
        // Lowest balance $180 on dayOffset 5 (< $250 RED), $600 on dayOffset 10 ($250..$749 AMBER), 28 days at $1,400 (GREEN)
        val forecast = sampleForecast(lowestBalance = 180.0)

        // Front-loaded bills in Days 1..15: Rent $1,200 (day 1, fixed) + Auto Ins $220 (day 6, movable) + Electric $180 (day 10, movable)
        // Light second half Days 16..31: Internet $70 (day 22)
        val bills = listOf(
            RecurringBillEntity(id = "1", title = "Rent", categoryId = "cat_rent", amount = 1_200.0, dueDayOfMonth = 1),
            RecurringBillEntity(id = "2", title = "Erie Auto Insurance", categoryId = "cat_transport", amount = 220.0, dueDayOfMonth = 6),
            RecurringBillEntity(id = "3", title = "PPL Electric", categoryId = "cat_utilities", amount = 180.0, dueDayOfMonth = 10),
            RecurringBillEntity(id = "4", title = "Fios Internet", categoryId = "cat_utilities", amount = 70.0, dueDayOfMonth = 22),
        )

        val report = FlagshipV40Engine.evaluateHeatMapAndBillBalancer(
            thirtyDayForecast = forecast,
            recurringBills = bills,
            detectedRecurringBills = emptyList(),
        )

        assertTrue(report.hasLinkedChecking)
        assertEquals(30, report.cells.size)
        assertEquals(28, report.greenDayCount)
        assertEquals(1, report.amberDayCount)
        assertEquals(1, report.redDayCount)
        assertEquals(DayCushionHeatTier.DANGER_RED, report.cells[5].heatTier)
        assertEquals(DayCushionHeatTier.WATCH_AMBER, report.cells[10].heatTier)

        assertEquals(1_600.0, report.firstHalfBillsDollars, 0.01)
        assertEquals(70.0, report.secondHalfBillsDollars, 0.01)
        assertTrue(report.isClusteredImbalance)
        assertEquals("Days 1–15", report.heavierHalfLabel)
        // Movable bills suggested should include Erie Auto Insurance & PPL Electric (never fixed Rent!)
        assertEquals(2, report.suggestedBillsToMove.size)
        assertTrue(report.suggestedBillsToMove[0].contains("Erie Auto Insurance"))
        assertFalse(report.suggestedBillsToMove.any { it.contains("Rent") })
    }
}
