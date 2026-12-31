package com.geist.homekey

import com.geist.homekey.data.BudgetTransactionEntity
import com.geist.homekey.data.FinancialAccountEntity
import com.geist.homekey.data.SeedData
import com.geist.homekey.domain.FlagshipV410Engine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class Wave6DebtFicoReservesV410Test {

    @Test
    fun `3-way debt engine differentiates Avalanche, Snowball, and Max-DTI-Buying-Power`() {
        val highAprCard = FinancialAccountEntity(
            id = "d_apr",
            institutionName = "Diamond Credit Union",
            accountName = "Visa Platinum",
            accountType = "CREDIT_CARD",
            currentBalance = 4_000.0,
            creditLimitOrOriginalPrincipal = 12_000.0,
            aprPercent = 21.9,
            minimumMonthlyPayment = 90.0, // ratio = 0.0225
        )
        val tinySnowballCard = FinancialAccountEntity(
            id = "d_small",
            institutionName = "Diamond Credit Union",
            accountName = "Store Line",
            accountType = "CREDIT_CARD",
            currentBalance = 500.0,
            creditLimitOrOriginalPrincipal = 2_000.0,
            aprPercent = 9.0,
            minimumMonthlyPayment = 25.0, // ratio = 0.05
        )
        val highPaymentTailLoan = FinancialAccountEntity(
            id = "d_dti_hog",
            institutionName = "Diamond Credit Union",
            accountName = "Remaining Auto Tail",
            accountType = "LOAN",
            currentBalance = 1_800.0,
            creditLimitOrOriginalPrincipal = 18_000.0,
            aprPercent = 5.2,
            minimumMonthlyPayment = 360.0, // ratio = 0.20 -> frees $360/mo DTI (~+$57k buying power!) in ~4 mo!
        )

        val report = FlagshipV410Engine.evaluateThreeStrategyDebtShowdown(
            eligibleAccounts = listOf(highAprCard, tinySnowballCard, highPaymentTailLoan),
            extraMonthlyAttackDollars = 250.0,
            activeMortgageRatePercent = 6.38,
            termYears = 30,
        )
        assertTrue(report.hasActiveDebts)

        val maxDti = report.strategies.first { it.strategyKey == "MAX_DTI_POWER" }
        val avalanche = report.strategies.first { it.strategyKey == "AVALANCHE" }
        val snowball = report.strategies.first { it.strategyKey == "SNOWBALL" }

        assertEquals("d_dti_hog", maxDti.firstTargetAccountId)
        assertEquals("d_apr", avalanche.firstTargetAccountId)
        assertEquals("d_small", snowball.firstTargetAccountId)
        assertTrue(maxDti.immediateHomeBuyingPowerBoostDollars > avalanche.immediateHomeBuyingPowerBoostDollars * 3)
        assertEquals("MAX_DTI_POWER", report.recommendedStrategyKey)
    }

    @Test
    fun `AZEO statement timing picks highest-limit card as 1-percent anchor and zeroes other cards 3 days pre-cut`() {
        val card1 = FinancialAccountEntity(
            id = "c1",
            institutionName = "Diamond Credit Union",
            accountName = "Rewards Visa",
            accountType = "CREDIT_CARD",
            currentBalance = 2_400.0,
            creditLimitOrOriginalPrincipal = 10_000.0,
        )
        val card2 = FinancialAccountEntity(
            id = "c2",
            institutionName = "Diamond Credit Union",
            accountName = "CashBack Card",
            accountType = "CREDIT_CARD",
            currentBalance = 600.0,
            creditLimitOrOriginalPrincipal = 3_000.0,
        )
        val cutJson = FlagshipV410Engine.serializeCardStatementCutDays(mapOf("c1" to 20, "c2" to 15))
        val report = FlagshipV410Engine.evaluateAzeoStatementTiming(
            eligibleAccounts = listOf(card1, card2),
            rawCutDaysJson = cutJson,
            today = LocalDate.of(2026, 12, 12),
        )
        assertTrue(report.hasCreditCards)
        val row1 = report.cardRows.first { it.accountId == "c1" }
        val row2 = report.cardRows.first { it.accountId == "c2" }
        assertTrue(row1.isAzeoOnePercentAnchorCard)
        assertFalse(row2.isAzeoOnePercentAnchorCard)
        assertEquals(45.0, row1.targetStatementReportBalanceDollars, 0.01)
        assertEquals(0.0, row2.targetStatementReportBalanceDollars, 0.01)
        assertEquals("2026-12-12", row2.payThreeDaysPriorDateIso)
        assertEquals(1, report.urgentCardsWithin5DaysCount)
        assertTrue(report.postAzeoAggregateUtilizationPercent < 1.0)
    }

    @Test
    fun `liquidity tiering freezes certificates within 90 days of buying and ladders surplus when 12+ months out`() {
        val nearClose = FlagshipV410Engine.evaluateHomeFundLiquidityTiers(
            verifiedDiamondHouseCashDollars = 60_000.0,
            emdRequiredDollars = 6_000.0,
            monthsToBuyingHorizon = 2,
            baseHysaApyPercent = 4.25,
            configuredCertificateApyPercent = 5.10,
        )
        assertTrue(nearClose.within90DayLockFreezeWindow)
        assertEquals(60_000.0, nearClose.sleeves[0].allocatedDollars, 0.01)
        assertEquals(0.0, nearClose.sleeves[2].allocatedDollars, 0.01)

        val longHorizon = FlagshipV410Engine.evaluateHomeFundLiquidityTiers(
            verifiedDiamondHouseCashDollars = 60_000.0,
            emdRequiredDollars = 6_000.0,
            monthsToBuyingHorizon = 15,
            baseHysaApyPercent = 4.25,
            configuredCertificateApyPercent = 5.10,
        )
        assertFalse(longHorizon.within90DayLockFreezeWindow)
        assertTrue(longHorizon.sleeves[2].allocatedDollars > 30_000.0)
        assertTrue(longHorizon.extraInterestBeforeClosingVsFlatHysaDollars > 200.0)
    }

    @Test
    fun `dual emergency runway and purchase round-ups compute strictly from real data without fabricated net-worth points`() {
        val categories = SeedData.defaultCategories()
        val txs = listOf(
            BudgetTransactionEntity(
                id = "t1",
                dateIso = "2026-12-28",
                monthKey = "2026-12",
                type = "EXPENSE",
                categoryId = "cat_groceries",
                title = "Giant Food Stores",
                amount = 82.35, // +$0.65 ($1), +$2.65 ($5), +$7.65 ($10)
            ),
            BudgetTransactionEntity(
                id = "t2",
                dateIso = "2026-12-29",
                monthKey = "2026-12",
                type = "EXPENSE",
                categoryId = "cat_dining",
                title = "Wawa Coffee",
                amount = 4.20, // +$0.80 ($1), +$0.80 ($5), +$5.80 ($10)
            ),
            BudgetTransactionEntity(
                id = "t3",
                dateIso = "2026-12-01",
                monthKey = "2026-12",
                type = "EXPENSE",
                categoryId = "cat_rent",
                title = "Monthly Rent",
                amount = 1_950.00, // exact whole $10 multiple -> $0.00 round-up!
            ),
        )

        val roundUp = FlagshipV410Engine.evaluateRoundUpAndSundayPulseSkim(
            monthTransactions = txs,
            allEligibleTransactions = txs,
            categories = categories,
            dailySafeAllowanceDollars = 60.0,
            selectedStepDollars = 5,
            sundaySkimPercent = 50,
            goal = SeedData.defaultHouseGoal(),
            totalCashToCloseTargetDollars = 105_000.0,
            today = LocalDate.of(2026, 12, 30),
        )
        assertEquals(1.45, roundUp.thisMonthRoundUp1DollarTotal, 0.01)
        assertEquals(3.45, roundUp.thisMonthRoundUp5DollarTotal, 0.01)
        assertEquals(13.45, roundUp.thisMonthRoundUp10DollarTotal, 0.01)
        assertTrue(roundUp.sundayPulseSkimSweepDollars > 100.0)

        val runway = FlagshipV410Engine.evaluateDualEmergencySurvivalRunway(
            verifiedDiamondLiquidCashDollars = 30_000.0,
            postClosingRemainingDiamondCashDollars = 15_000.0,
            allEligibleTransactions = txs,
            categories = categories,
            goal = SeedData.defaultHouseGoal(),
            newMonthlyPitiDollars = 2_600.0,
        )
        assertTrue(runway.currentLeanNeedsRunwayMonths >= runway.currentNormalRunwayMonths)

        // Verify sample accounts never fabricate historical net-worth points!
        val sampleOnlyCurve = FlagshipV410Engine.evaluateVerifiedNetWorthCurve(
            rawHistoryJson = "[]",
            eligibleAccounts = SeedData.defaultFinancialAccounts(),
            currentLiquidCashDollars = 28_000.0,
            currentHouseCashDollars = 24_500.0,
            currentTotalDebtDollars = 1_120.0,
            todayIso = "2026-12-30",
        )
        assertFalse(sampleOnlyCurve.hasRecordedHistory)
        assertTrue(sampleOnlyCurve.checkpoints.isEmpty())
    }
}
