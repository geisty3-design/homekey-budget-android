package com.geist.homekey

import com.geist.homekey.data.BudgetTransactionEntity
import com.geist.homekey.data.FinancialAccountEntity
import com.geist.homekey.data.SeedData
import com.geist.homekey.domain.FlagshipV45Engine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class FlagshipV45FeaturesTest {

    @Test
    fun loanProgramShowdown_comparesConventionalHomeReadyFhaAndPhfaKfit() {
        val goal = SeedData.zeroSlateHouseGoal().copy(
            targetHomePrice = 350_000.0,
            downPaymentPercent = 20.0,
            mortgageRate30Yr = 6.25,
            propertyTaxRatePercent = 1.40,
            homeInsuranceAnnual = 1_560.0,
            pmiRatePercent = 0.55,
        )

        val report = FlagshipV45Engine.evaluateLoanProgramShowdown(
            goal = goal,
            activeHomePrice = 350_000.0,
            activeDownPercent = 20.0,
            activeRatePercent = 6.25,
            activeTermYears = 30,
            paClosingCostsDollars = 13_500.0,
            verifiedDiamondHouseCash = 26_000.0,
        )

        assertEquals(4, report.programs.size)
        val conv = report.programs.first { it.key == "CONVENTIONAL_STD" }
        val homeReady = report.programs.first { it.key == "HOMEREADY_3" }
        val fha = report.programs.first { it.key == "FHA_3_5" }
        val phfa = report.programs.first { it.key == "PHFA_KFIT" }

        // 20% Conventional needs $70k + $13.5k = $83.5k Day-1 (not yet ready at $26k), 0 PMI
        assertFalse(conv.diamondCashReadyNow)
        assertEquals(0.0, conv.monthlyMortgageInsurance, 0.01)

        // PHFA + K-FIT 5% forgivable ($17.5k credit) offsets the 5% down payment -> $13.5k Day-1 cash (Ready at $26k!)
        assertEquals("PHFA_KFIT", report.lowestDayOneCashProgramKey)
        assertTrue(phfa.diamondCashReadyNow)
        assertEquals(13_500.0, phfa.dayOneCashNeeded, 0.01)

        // HomeReady 3% down ($10.5k + $13.5k = $24.0k) is also ready at $26k!
        assertTrue(homeReady.diamondCashReadyNow)
        assertNotNull(homeReady.pmiDropsAt78LtvMonth)

        // FHA 3.5% rolls 1.75% UFMIP into loan principal and keeps MIP for life of loan
        assertNull(fha.pmiDropsAt78LtvMonth)
        assertTrue(fha.financedLoanPrincipal > 350_000.0 * 0.965)
    }

    @Test
    fun underwriting90DayRedFlagMonitor_isCleanWhenHealthy_andCatchesCardUtilBnplAndNsf() {
        val healthyChecking = FinancialAccountEntity(
            id = "chk_1",
            institutionName = "Diamond Credit Union",
            accountName = "Diamond Checking",
            accountType = "CHECKING",
            currentBalance = 5_400.0,
        )
        val healthyCard = FinancialAccountEntity(
            id = "cc_1",
            institutionName = "Diamond Credit Union",
            accountName = "Diamond Visa",
            accountType = "CREDIT_CARD",
            currentBalance = 350.0,
            creditLimitOrOriginalPrincipal = 10_000.0, // 3.5% utilization (< 10%)
        )

        val cleanReport = FlagshipV45Engine.evaluateUnderwriting90DayRedFlagMonitor(
            allAccounts = listOf(healthyChecking, healthyCard),
            allEligibleTransactions = emptyList(),
            today = LocalDate.of(2026, 12, 26),
        )
        assertEquals("CLEAN", cleanReport.readinessGrade)
        assertTrue(cleanReport.flags.isEmpty())

        // High card utilization (38%) + Klarna BNPL + NSF fee -> ACTION_NEEDED with 3 flags
        val hotCard = healthyCard.copy(currentBalance = 3_800.0)
        val riskyTxs = listOf(
            BudgetTransactionEntity(
                id = "tx_bnpl",
                dateIso = "2026-12-10",
                monthKey = "2026-12",
                type = "EXPENSE",
                categoryId = "cat_shopping",
                title = "KLARNA*INST 2 OF 4",
                amount = 94.0,
            ),
            BudgetTransactionEntity(
                id = "tx_nsf",
                dateIso = "2026-11-18",
                monthKey = "2026-11",
                type = "EXPENSE",
                categoryId = "cat_debt",
                title = "NSF FEE RETURNED ITEM",
                amount = 32.0,
            ),
        )
        val flagged = FlagshipV45Engine.evaluateUnderwriting90DayRedFlagMonitor(
            allAccounts = listOf(healthyChecking, hotCard),
            allEligibleTransactions = riskyTxs,
            today = LocalDate.of(2026, 12, 26),
        )
        assertEquals("ACTION_NEEDED", flagged.readinessGrade)
        assertEquals(3, flagged.flags.size)
        assertEquals(1, flagged.bnplChargeCount90d)
        assertEquals(1, flagged.nsfOrOverdraftCount90d)
    }

    @Test
    fun earnestMoneyAndWireShield_checksLiquidCheckingBuffer_andStartsWithZeroPrecheckedSteps() {
        val checking = FinancialAccountEntity(
            id = "chk_1",
            institutionName = "Diamond Credit Union",
            accountName = "Diamond Checking",
            accountType = "CHECKING",
            currentBalance = 2_000.0,
        )
        val hysa = FinancialAccountEntity(
            id = "hysa_1",
            institutionName = "Diamond Credit Union",
            accountName = "Diamond House HYSA",
            accountType = "HOUSE_HYSA",
            currentBalance = 35_000.0,
            includeInHouseFund = true,
        )

        // 1.5% EMD on $360k = $5,400 (+ $250 buffer = $5,650 needed in Checking -> $3,650 HYSA->Checking internal transfer)
        val report = FlagshipV45Engine.evaluateEarnestMoneyAndWireShield(
            homePrice = 360_000.0,
            emdPercent = 1.5,
            totalCashToCloseNeeded = 48_000.0,
            eligibleAccounts = listOf(checking, hysa),
            verifiedDiamondHouseCash = 35_000.0,
            checkedWireKeysCsv = "",
        )
        assertEquals(5_400.0, report.emdDollars, 0.01)
        assertFalse(report.readyInCheckingWith250Buffer)
        assertTrue(report.coveredByTotalDiamondCash)
        assertEquals(3_650.0, report.internalHysaToCheckingTransferNeeded, 0.01)
        assertEquals(42_600.0, report.remainingCashToCloseAfterEmdCredit, 0.01)
        assertEquals(0, report.wireShieldCompletedCount)
    }

    @Test
    fun pointsVsDownVsHysaRoi_detectsPmiKillAt20PercentLtv() {
        // At 18.5% down on $300k ($55.5k down), an extra $5,000 brings down payment to $60.5k (>20%!), killing PMI immediately!
        val report = FlagshipV45Engine.evaluatePointsVsDownVsHysaRoi(
            extraCapitalDollars = 5_000.0,
            homePrice = 300_000.0,
            currentDownPercent = 18.5,
            baseInterestRatePercent = 6.35,
            termYears = 30,
            hysaApyPercent = 4.35,
            pmiRatePercent = 0.65,
        )
        val downOpt = report.options.first { it.key == "BIGGER_DOWN" }
        assertTrue(downOpt.eliminatesPmiImmediately)
        assertEquals("BIGGER_DOWN", report.winningOptionKey)
    }

    @Test
    fun rateLockPlanner_flagsExtensionFeeWhen30DayLockExpiresBefore42DayClose() {
        val report = FlagshipV45Engine.evaluateRateLockAndFloatDownPlanner(
            loanPrincipal = 320_000.0,
            activeRatePercent = 6.38,
            termYears = 30,
            selectedWindowDays = 30,
            lockStartDateIso = "2027-03-01",
            plannedCloseDateIso = "2027-04-08", // 38 days -> 30d lock needs 8d extension, 45d lock gives +7d buffer!
            today = LocalDate.of(2027, 3, 1),
        )
        assertEquals(38, report.daysUntilTargetClose)
        assertEquals(45, report.recommendedWindowDays)
        val win30 = report.windows.first { it.windowDays == 30 }
        assertEquals(8, win30.extensionDaysRequired)
        assertTrue(win30.estimatedExtensionFeeDollars > 400.0)
        assertEquals(6.13, report.floatDownTriggerRatePercent, 0.01)
    }

    @Test
    fun underwritingDocStalenessTracker_startsAtZero_andFlags30DayPaystubsWhenStale() {
        val empty = FlagshipV45Engine.evaluateUnderwritingDocStalenessTracker(
            docStampsJson = "{}",
            today = LocalDate.of(2026, 12, 26),
        )
        assertEquals(0, empty.freshCount)
        assertEquals(0, empty.staleCount)
        assertEquals(7, empty.missingCount)

        val stamps = FlagshipV45Engine.serializeUnderwritingDocStamps(
            mapOf(
                "gov_photo_id" to "2026-11-10",   // 46d old, max 365d -> FRESH
                "paystubs_30d" to "2026-11-10",   // 46d old, max 30d  -> STALE!
                "diamond_stmts_60d" to "2026-12-20", // 6d old, max 35d -> FRESH
            )
        )
        val active = FlagshipV45Engine.evaluateUnderwritingDocStalenessTracker(
            docStampsJson = stamps,
            today = LocalDate.of(2026, 12, 26),
        )
        assertEquals(2, active.freshCount)
        assertEquals(1, active.staleCount)
        assertEquals("STALE", active.rows.first { it.key == "paystubs_30d" }.status)
    }
}
