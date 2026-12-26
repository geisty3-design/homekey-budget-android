package com.geist.homekey

import com.geist.homekey.data.BudgetTransactionEntity
import com.geist.homekey.data.RecurringBillEntity
import com.geist.homekey.data.SeedData
import com.geist.homekey.domain.CheckbookLedgerEntry
import com.geist.homekey.domain.FlagshipV40Engine
import com.geist.homekey.domain.FlagshipV42Engine
import com.geist.homekey.domain.HomeSavingsCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class FlagshipV42FeaturesTest {

    @Test
    fun underwritingSeasonedFunds_ignoresPayroll_flagsLargeNonPayrollDeposits_andTracks60DayCleanDates() {
        val today = LocalDate.of(2026, 12, 25)
        val goal = SeedData.zeroSlateHouseGoal().copy(
            grossAnnualIncome = 96_000.0, // $8,000/mo qualifying -> $4,000 Fannie 50% rule, $1,000 advisory threshold
            monthlyNetTakeHome = 5_800.0,
        )

        val txs = listOf(
            // Regular payroll direct deposit -> counted as payroll, NEVER flagged!
            BudgetTransactionEntity(
                id = "pay_1",
                dateIso = "2026-12-18",
                monthKey = "2026-12",
                type = "INCOME",
                categoryId = "income",
                title = "Employer Payroll Direct Dep",
                amount = 2_900.0,
            ),
            // Unexplained large deposit 15 days ago (inside active 60-day window)
            BudgetTransactionEntity(
                id = "venmo_large",
                dateIso = "2026-12-10",
                monthKey = "2026-12",
                type = "INCOME",
                categoryId = "income",
                title = "Zelle Deposit",
                amount = 4_500.0,
            ),
            // Older deposit 70 days ago (already seasoned > 60 days!)
            BudgetTransactionEntity(
                id = "old_sale",
                dateIso = "2026-10-16",
                monthKey = "2026-10",
                type = "INCOME",
                categoryId = "income",
                title = "Check Deposit Vehicle Sale",
                amount = 5_200.0,
            ),
        )

        val reportUnexplained = FlagshipV42Engine.evaluateUnderwritingSeasonedFunds(
            allEligibleTransactions = txs,
            goal = goal,
            depositTagsJson = "{}",
            today = today,
        )
        assertEquals(1, reportUnexplained.payrollDepositsLast90dCount)
        assertEquals(2, reportUnexplained.flaggedDeposits.size)
        assertEquals(1, reportUnexplained.active60DayUnexplainedCount)
        assertEquals("NEEDS_PAPER_TRAIL", reportUnexplained.readinessStatus)

        val activeFlag = reportUnexplained.flaggedDeposits.first { it.transactionId == "venmo_large" }
        assertTrue(activeFlag.isInsideActive60DayWindow)
        assertTrue(activeFlag.exceeds50PctQualifyingIncomeRule)
        assertEquals("2027-02-09", activeFlag.seasonedCleanDateIso)

        val seasonedFlag = reportUnexplained.flaggedDeposits.first { it.transactionId == "old_sale" }
        assertFalse(seasonedFlag.isInsideActive60DayWindow)

        // Once user tags the active 60d deposit as Documented Family Gift -> DOCUMENTED_READY!
        val tagsJson = FlagshipV42Engine.serializeDepositTagsMap(mapOf("venmo_large" to "GIFT_FROM_FAMILY"))
        val reportTagged = FlagshipV42Engine.evaluateUnderwritingSeasonedFunds(
            allEligibleTransactions = txs,
            goal = goal,
            depositTagsJson = tagsJson,
            today = today,
        )
        assertEquals(0, reportTagged.active60DayUnexplainedCount)
        assertEquals("DOCUMENTED_READY", reportTagged.readinessStatus)
        assertTrue(reportTagged.letterOfExplanationDraft.contains("Documented Family Gift"))
        assertTrue(reportTagged.paGiftLetterTemplate.contains("PENNSYLVANIA MORTGAGE GIFT LETTER"))
    }

    @Test
    fun paOfferAndAppraisalGap_enforcesConventionalLtvSellerAssistCaps_andProtects3MonthReserve() {
        val goal = SeedData.zeroSlateHouseGoal().copy(
            targetHomePrice = 350_000.0,
            downPaymentPercent = 5.0, // < 10% down -> 3% max Conventional LTV seller assist!
            moveInReserveAmount = 8_000.0,
        )
        val paClosing5Down = FlagshipV40Engine.evaluatePaCountyClosingBreakdown(
            profileKey = "MONTGOMERY_BERKS_STD",
            customBuyerTransferTaxPercent = 1.0,
            homePrice = 350_000.0,
            downPaymentPercent = 5.0,
            annualInterestRatePercent = 6.25,
            goal = goal,
            verifiedDiamondHomeCash = 24_000.0,
        )

        // Requesting 6% seller assist at 5% down -> capped at 3% ($10,500, or actual closing costs if smaller)
        val lowDownReport = FlagshipV42Engine.evaluatePaOfferAndAppraisalGap(
            goal = goal,
            paClosingReport = paClosing5Down,
            verifiedDiamondTotalLiquidCash = 24_000.0,
            requestedSellerAssistPercent = 6.0,
            underAskDiscountPercent = 3.0,
            activeInterestRatePercent = 6.25,
        )
        assertEquals(3.0, lowDownReport.maxAllowedLtvSellerAssistPercent, 0.01)
        assertTrue(lowDownReport.isSellerAssistCapped)
        assertTrue(lowDownReport.effectiveSellerAssistDollars <= 10_500.0)
        assertEquals(0.0, lowDownReport.safeMaxAppraisalGapDollars, 0.01) // $24k does not exceed closing + 3-mo reserve

        // Strong cash position ($65,000 verified Diamond cash) -> unlocks positive Safe Appraisal-Gap Cap while keeping 3-mo reserve untouched!
        val strongCashReport = FlagshipV42Engine.evaluatePaOfferAndAppraisalGap(
            goal = goal,
            paClosingReport = paClosing5Down,
            verifiedDiamondTotalLiquidCash = 65_000.0,
            requestedSellerAssistPercent = 3.0,
            underAskDiscountPercent = 3.0,
            activeInterestRatePercent = 6.25,
        )
        assertTrue(strongCashReport.safeMaxAppraisalGapDollars > 20_000.0)
        val underAskOpt = strongCashReport.options.first { it.key == "UNDER_ASK" }
        val fullAskOpt = strongCashReport.options.first { it.key == "FULL_ASK" }
        assertTrue(underAskOpt.monthlyPitiHoaPmi < fullAskOpt.monthlyPitiHoaPmi)
        assertTrue(underAskOpt.dayOneCashToClose < fullAskOpt.dayOneCashToClose)
    }

    @Test
    fun threePaycheckAndWindfall_neverInventsFakePaydays_detectsRealBiWeeklyMagicMonths_andShavesTimeline() {
        val goal = SeedData.zeroSlateHouseGoal().copy(
            plannedMonthlyContribution = 1_000.0,
            hysaApyPercent = 4.35,
        )

        // 1. Zero real income transactions -> zero fake 3-paycheck months!
        val emptyReport = FlagshipV42Engine.evaluateThreePaycheckAndWindfall(
            allEligibleTransactions = emptyList(),
            goal = goal,
            remainingCashToCloseGap = 40_000.0,
            windfallCandidateAmount = 2_500.0,
            homeSweepPercent = 80,
            today = LocalDate.of(2026, 12, 25),
        )
        assertFalse(emptyReport.hasDetectedBiWeeklyPaydays)
        assertTrue(emptyReport.upcomingThreePaycheckMonths.isEmpty())
        assertEquals(2_000.0, emptyReport.homeSweepDollars, 0.01)
        assertEquals(500.0, emptyReport.flexKeepDollars, 0.01)
        assertTrue(emptyReport.daysShavedByWindfall >= 55)

        // 2. Three real bi-weekly Friday direct deposits (14 days apart) -> detects bi-weekly & pinpoints 2+ magic months!
        val realPaydays = listOf(
            BudgetTransactionEntity(
                id = "p1",
                dateIso = "2026-11-20",
                monthKey = "2026-11",
                type = "INCOME",
                categoryId = "income",
                title = "Payroll Direct Deposit",
                amount = 2_400.0,
            ),
            BudgetTransactionEntity(
                id = "p2",
                dateIso = "2026-12-04",
                monthKey = "2026-12",
                type = "INCOME",
                categoryId = "income",
                title = "Payroll Direct Deposit",
                amount = 2_400.0,
            ),
            BudgetTransactionEntity(
                id = "p3",
                dateIso = "2026-12-18",
                monthKey = "2026-12",
                type = "INCOME",
                categoryId = "income",
                title = "Payroll Direct Deposit",
                amount = 2_400.0,
            ),
        )
        val biWeeklyReport = FlagshipV42Engine.evaluateThreePaycheckAndWindfall(
            allEligibleTransactions = realPaydays,
            goal = goal,
            remainingCashToCloseGap = 40_000.0,
            windfallCandidateAmount = 2_400.0,
            homeSweepPercent = 100,
            today = LocalDate.of(2026, 12, 25),
        )
        assertTrue(biWeeklyReport.hasDetectedBiWeeklyPaydays)
        assertEquals(2_400.0, biWeeklyReport.averageBiWeeklyPaycheck, 0.01)
        assertTrue(biWeeklyReport.upcomingThreePaycheckMonths.size >= 2)
        assertTrue(biWeeklyReport.annualExtraPaycheckBoostDollars >= 4_800.0)
    }

    @Test
    fun organizationTrendsAndCaps_computesMultiMonthAverageAndYtd_andFlagsOverCap() {
        fun entry(id: String, month: String, title: String, amt: Double): CheckbookLedgerEntry {
            val tx = BudgetTransactionEntity(
                id = id,
                dateIso = "$month-12",
                monthKey = month,
                type = "EXPENSE",
                categoryId = "cat_shopping",
                title = title,
                amount = amt,
            )
            return CheckbookLedgerEntry(
                transaction = tx,
                displayTitle = title,
                categoryLabel = "Shopping",
                accountBadge = "Diamond ••4821",
                sourceBadge = "Plaid",
                checkNumber = null,
                signedCheckingDelta = -amt,
                runningBalanceAfter = 2_000.0,
            )
        }

        val entries = listOf(
            entry("1", "2026-10", "Amazon #101", 100.0),
            entry("2", "2026-11", "Amazon #202", 140.0),
            entry("3", "2026-12", "Amazon", 210.0), // Total 2026 YTD = $450 across 3 months ($150/mo avg); Dec = $210
            entry("4", "2026-12", "Wawa #814", 60.0), // Total = $60 across 3 active history months ($20/mo avg)
        )
        val capsJson = FlagshipV42Engine.serializeOrganizationCaps(mapOf("amazon" to 175.0, "wawa" to 100.0))

        val report = FlagshipV42Engine.evaluateOrganizationTrendsAndCaps(
            allTimeEntries = entries,
            selectedMonthKey = "2026-12",
            organizationCapsJson = capsJson,
        )
        assertEquals(2, report.cappedCount)
        assertEquals(1, report.overCapCount)

        val amazon = report.rows.first { it.organizationKey == "amazon" }
        assertTrue(amazon.isOverCap)
        assertEquals(210.0, amazon.thisMonthSpend, 0.01)
        assertEquals(150.0, amazon.multiMonthAverageSpend, 0.01)
        assertEquals(450.0, amazon.yearToDateSpend, 0.01)

        val wawa = report.rows.first { it.organizationKey == "wawa" }
        assertFalse(wawa.isOverCap)
        assertEquals(60.0, wawa.thisMonthSpend, 0.01)
    }

    @Test
    fun dayOneMoveInPlanner_startsAtZeroWithNothingPrechecked_andTestsSelectedGearAgainstRealDiamondCash() {
        val goal = SeedData.zeroSlateHouseGoal().copy(
            targetHomePrice = 320_000.0,
            downPaymentPercent = 10.0,
            moveInReserveAmount = 8_000.0,
        )
        val paClosing = FlagshipV40Engine.evaluatePaCountyClosingBreakdown(
            profileKey = "MONTGOMERY_BERKS_STD",
            customBuyerTransferTaxPercent = 1.0,
            homePrice = 320_000.0,
            downPaymentPercent = 10.0,
            annualInterestRatePercent = 6.25,
            goal = goal,
            verifiedDiamondHomeCash = 52_000.0,
        )

        // 1. Empty CSV -> $0 artificial move-in items pre-selected!
        val cleanStart = FlagshipV42Engine.evaluateDayOneMoveInPlanner(
            selectedKeysCsv = "",
            goal = goal,
            paClosingReport = paClosing,
            verifiedDiamondTotalLiquidCash = 52_000.0,
        )
        assertEquals(0, cleanStart.selectedCount)
        assertEquals(0.0, cleanStart.selectedMoveInTotal, 0.001)

        // 2. Selecting rekey_locks ($185) + moving_truck ($450) + washer_dryer ($1,250) = $1,885
        val selected = FlagshipV42Engine.evaluateDayOneMoveInPlanner(
            selectedKeysCsv = "rekey_locks,moving_truck,washer_dryer",
            goal = goal,
            paClosingReport = paClosing,
            verifiedDiamondTotalLiquidCash = 52_000.0,
        )
        assertEquals(3, selected.selectedCount)
        assertEquals(1_885.0, selected.selectedMoveInTotal, 0.01)
        assertTrue(selected.isCoveredByRealDiamondCash)
        assertTrue(selected.remainingBufferAfterMoveInItems > 4_000.0)
    }

    @Test
    fun weeklyPulseAndTargetRateWatch_measures7DayPace_andComputesBuyingPowerAtTargetRate() {
        val today = LocalDate.of(2026, 12, 25)
        val goal = SeedData.zeroSlateHouseGoal().copy(
            targetHomePrice = 360_000.0,
            downPaymentPercent = 15.0,
            mortgageRate30Yr = 6.45,
            grossAnnualIncome = 115_000.0,
        )
        val activeMort = HomeSavingsCalculator.computeMortgageAndAffordability(goal)

        val txs = listOf(
            BudgetTransactionEntity(
                id = "t1",
                dateIso = "2026-12-22",
                monthKey = "2026-12",
                type = "EXPENSE",
                categoryId = "cat_groceries",
                title = "Wegmans",
                amount = 160.0,
            ),
            BudgetTransactionEntity(
                id = "t2",
                dateIso = "2026-12-24",
                monthKey = "2026-12",
                type = "HOUSE_DEPOSIT",
                categoryId = "house_fund",
                title = "House HYSA Sweep",
                amount = 500.0,
            ),
        )
        val bills = listOf(
            RecurringBillEntity(
                id = "b1",
                title = "PPL Electric",
                categoryId = "cat_utilities",
                amount = 145.0,
                dueDayOfMonth = 28,
            ),
        )

        val report = FlagshipV42Engine.evaluateWeeklyPulseAndTargetRateWatch(
            allEligibleTransactions = txs,
            recurringBills = bills,
            dailySafeSpendAllowance = 50.0, // $350/wk safe pace vs $160 spent -> +$190 AHEAD!
            goal = goal,
            activeMortgage = activeMort,
            targetWatchRate30Yr = 5.75,
            today = today,
        )
        assertEquals("AHEAD", report.pulseStatus)
        assertEquals(160.0, report.last7DaysSpent, 0.01)
        assertEquals(500.0, report.last7DaysHomeSetAside, 0.01)
        assertEquals(145.0, report.upcoming7DayBillsTotal, 0.01)
        assertEquals(1, report.upcoming7DayBillsCount)

        assertFalse(report.isTargetRateReached)
        assertEquals(0.70, report.rateDropNeededPercent, 0.01)
        assertTrue(report.monthlySavingsAtTargetRate > 120.0)
        assertTrue(report.thirtyYearSavingsAtTargetRate > 43_000.0)
        assertTrue(report.extraBuyingPowerUnlockedAtTarget > 15_000.0)
    }
}
