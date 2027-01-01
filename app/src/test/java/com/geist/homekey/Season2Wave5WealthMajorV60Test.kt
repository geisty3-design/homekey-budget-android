package com.geist.homekey

import com.geist.homekey.data.BudgetTransactionEntity
import com.geist.homekey.data.FinancialAccountEntity
import com.geist.homekey.data.RecurringBillEntity
import com.geist.homekey.data.SeedData
import com.geist.homekey.domain.ClosedHomeProfile
import com.geist.homekey.domain.CustomWaterfallGoal
import com.geist.homekey.domain.FlagshipV50Engine
import com.geist.homekey.domain.FlagshipV53Engine
import com.geist.homekey.domain.FlagshipV60Engine
import com.geist.homekey.domain.HomeSavingsCalculator
import com.geist.homekey.domain.IsolatedWealthAsset
import com.geist.homekey.domain.PreTaxOptimizerConfig
import com.geist.homekey.domain.SmartCheckbookBudgetEngine
import com.geist.homekey.domain.VehicleSinkingFundConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.YearMonth

class Season2Wave5WealthMajorV60Test {

    private fun verifiedAccountsWithCard(): List<FinancialAccountEntity> = listOf(
        FinancialAccountEntity(
            id = "acct_diamond_chk_real",
            institutionName = "Diamond Credit Union",
            accountName = "Diamond Checking",
            accountType = "CHECKING",
            currentBalance = 6_200.0,
            includeInBudgetAndCash = true,
            connectionSource = "PLAID",
            lastSyncedLabel = "Live Plaid",
        ),
        FinancialAccountEntity(
            id = "acct_diamond_emg_real",
            institutionName = "Diamond Credit Union",
            accountName = "Diamond Emergency Savings",
            accountType = "EMERGENCY_SAVINGS",
            currentBalance = 2_400.0,
            aprPercent = 4.25,
            includeInBudgetAndCash = true,
            connectionSource = "PLAID",
            lastSyncedLabel = "Live Plaid",
        ),
        FinancialAccountEntity(
            id = "acct_diamond_hysa_real",
            institutionName = "Diamond Credit Union",
            accountName = "Diamond House HYSA",
            accountType = "HOUSE_HYSA",
            currentBalance = 36_000.0,
            aprPercent = 4.40,
            includeInHouseFund = true,
            includeInBudgetAndCash = true,
            connectionSource = "PLAID",
            lastSyncedLabel = "Live Plaid",
        ),
        FinancialAccountEntity(
            id = "acct_diamond_visa_real",
            institutionName = "Diamond Credit Union",
            accountName = "Diamond Visa",
            accountType = "CREDIT_CARD",
            currentBalance = 1_800.0,
            aprPercent = 16.99,
            minimumMonthlyPayment = 65.0,
            includeInBudgetAndCash = true,
            connectionSource = "PLAID",
            lastSyncedLabel = "Live Plaid",
        ),
    )

    private fun realCheckbookTxs(): List<BudgetTransactionEntity> = listOf(
        BudgetTransactionEntity(id = "t1", dateIso = "2026-11-06", monthKey = "2026-11", type = "INCOME", categoryId = "income", title = "Payroll", amount = 3_200.0, accountId = "acct_diamond_chk_real"),
        BudgetTransactionEntity(id = "t2", dateIso = "2026-11-20", monthKey = "2026-11", type = "INCOME", categoryId = "income", title = "Payroll", amount = 3_200.0, accountId = "acct_diamond_chk_real"),
        BudgetTransactionEntity(id = "t3", dateIso = "2026-11-12", monthKey = "2026-11", type = "EXPENSE", categoryId = "cat_groceries", title = "GIANT", amount = 620.0, accountId = "acct_diamond_chk_real"),
        BudgetTransactionEntity(id = "t4", dateIso = "2026-11-15", monthKey = "2026-11", type = "EXPENSE", categoryId = "cat_utilities", title = "PPL ELECTRIC", amount = 210.0, accountId = "acct_diamond_chk_real"),
        BudgetTransactionEntity(id = "t5", dateIso = "2026-11-18", monthKey = "2026-11", type = "EXPENSE", categoryId = "cat_dining", title = "CHIPOTLE", amount = 260.0, accountId = "acct_diamond_chk_real"),
        BudgetTransactionEntity(id = "t6", dateIso = "2026-12-04", monthKey = "2026-12", type = "INCOME", categoryId = "income", title = "Payroll", amount = 3_200.0, accountId = "acct_diamond_chk_real"),
        BudgetTransactionEntity(id = "t7", dateIso = "2026-12-18", monthKey = "2026-12", type = "INCOME", categoryId = "income", title = "Payroll", amount = 3_200.0, accountId = "acct_diamond_chk_real"),
        BudgetTransactionEntity(id = "t8", dateIso = "2026-12-11", monthKey = "2026-12", type = "EXPENSE", categoryId = "cat_groceries", title = "WEGMANS", amount = 640.0, accountId = "acct_diamond_chk_real"),
        BudgetTransactionEntity(id = "t9", dateIso = "2026-12-15", monthKey = "2026-12", type = "EXPENSE", categoryId = "cat_utilities", title = "PPL ELECTRIC", amount = 220.0, accountId = "acct_diamond_chk_real"),
        BudgetTransactionEntity(id = "t10", dateIso = "2026-12-20", monthKey = "2026-12", type = "EXPENSE", categoryId = "cat_dining", title = "STARBUCKS", amount = 240.0, accountId = "acct_diamond_chk_real"),
    )

    @Test
    fun `Multi-Goal Waterfall marks Starter Shield funded, focuses High-APR Debt next, and cascades freed minimums`() {
        val goal = SeedData.zeroSlateHouseGoal().copy(
            targetHomePrice = 385_000.0,
            downPaymentPercent = 10.0,
            currentSavedAmount = 36_000.0,
            hysaApyPercent = 4.40,
        )
        val accounts = verifiedAccountsWithCard()
        val txs = realCheckbookTxs()
        val cats = SeedData.defaultCategories()
        val threeAcct = FlagshipV53Engine.evaluateThreeAccountSmartBudgetAndTransfers(
            eligibleAccounts = accounts,
            recurringBills = emptyList(),
            detectedRecurringBills = emptyList(),
            monthTransactions = emptyList(),
            allEligibleTransactions = txs,
            categories = cats,
            goal = goal,
            selectedMonthKey = "2027-01",
        )
        val smartChk = SmartCheckbookBudgetEngine.evaluateSmartCheckbookBudget(
            allEligibleTransactions = txs,
            categories = cats,
            eligibleAccounts = accounts,
            recurringBills = emptyList(),
            goal = goal,
            selectedMonthKey = "2027-01",
        )
        val vehicleRep = FlagshipV60Engine.evaluateVehicleSinkingFund("{}", 4.40, 6.25, 10.0, YearMonth.of(2027, 1))
        val customJson = FlagshipV60Engine.serializeCustomWaterfallGoals(
            listOf(CustomWaterfallGoal(id = "cg1", title = "Patio Deck Upgrade", targetDollars = 8_500.0, savedDollars = 500.0))
        )

        val wf = FlagshipV60Engine.evaluateMultiGoalWaterfall(
            goal = goal,
            cashToClose = HomeSavingsCalculator.computeCashToClose(goal),
            eligibleAccounts = accounts,
            threeAcctReport = threeAcct,
            smartCheckbookReport = smartChk,
            vehicleReport = vehicleRep,
            waterfallModeRaw = "STRICT_WATERFALL",
            rawCustomWaterfallGoalsJson = customJson,
            referenceMonth = YearMonth.of(2027, 1),
        )

        assertTrue(wf.hasVerifiedLiveData)
        assertEquals(6, wf.stages.size)
        // Stage 1 Starter Shield ($1,000) is already covered by $2,400 Emergency Savings!
        assertEquals("COMPLETED", wf.stages[0].statusCode)
        // Stage 2 High-APR Debt ($1,800 @ 16.99% APR) is the immediate ACTIVE_FOCUS!
        assertEquals("ACTIVE_FOCUS", wf.stages[1].statusCode)
        assertTrue(wf.postDebtRolloverMonthlyPoolDollars > wf.monthlyWealthWaterfallPoolDollars)
        // Monotonic completion months in STRICT_WATERFALL
        assertTrue(wf.stages[2].projectedMonthsFromNow >= wf.stages[1].projectedMonthsFromNow)
        assertTrue(wf.stages[3].projectedMonthsFromNow >= wf.stages[2].projectedMonthsFromNow)
        assertTrue(wf.stages[5].isCustomGoal)
    }

    @Test
    fun `Pre-Tax 401k and PA Sec-125 HSA Optimizer detects unclaimed match and models PA vs Federal tax shielding`() {
        val goal = SeedData.zeroSlateHouseGoal().copy(
            grossAnnualIncome = 100_000.0,
            targetHomePrice = 380_000.0,
            currentSavedAmount = 32_000.0,
        )
        val smartEmpty = SmartCheckbookBudgetEngine.evaluateSmartCheckbookBudget(
            allEligibleTransactions = emptyList(),
            categories = emptyList(),
            eligibleAccounts = emptyList(),
            recurringBills = emptyList(),
            goal = goal,
            selectedMonthKey = "2027-01",
        )

        // Employee only contributing 2% when employer matches 100% up to 4% -> $2,000/yr unclaimed!
        val underMatchCfg = FlagshipV60Engine.serializePreTaxOptimizerConfig(
            PreTaxOptimizerConfig(
                grossAnnualSalaryOverrideDollars = 100_000.0,
                employee401kContributionPercent = 2.0,
                employerMatchRatePercent = 100.0,
                employerMatchCapPercentOfSalary = 4.0,
                annualHsaContributionDollars = 2_000.0,
                federalMarginalTaxBracketPercent = 22.0,
            )
        )
        val repUnder = FlagshipV60Engine.evaluatePreTax401kAndHsaOptimizer(
            rawConfigJson = underMatchCfg,
            goal = goal,
            smartCheckbookReport = smartEmpty,
            cashToClose = HomeSavingsCalculator.computeCashToClose(goal),
            monthlyHouseSavingsDollars = 1_500.0,
        )
        assertEquals("CAPTURE_FREE_MATCH", repUnder.recommendationCode)
        assertEquals(2_000.0, repUnder.unclaimedFreeEmployerMatchAnnualDollars, 0.01)
        // Tax saved: 401(k) $2,000 * 22% = $440 + HSA $2,000 * (22% + 7.65% + 3.07% = 32.72%) = $654.40 -> Total $1,094.40!
        assertEquals(1_094.40, repUnder.annualFederalAndPaTaxSavedDollars, 0.5)
        assertTrue(repUnder.trueNetPaycheckCostMonthlyDollars < repUnder.monthlyPreTaxGrossSavedDollars)
    }

    @Test
    fun `Vehicle Sinking Fund computes avoided 7-25pct auto loan interest and PA mortgage DTI buying power protected`() {
        val rawVeh = FlagshipV60Engine.serializeVehicleSinkingConfig(
            VehicleSinkingFundConfig(
                vehicleNickname = "Civic Hatchback",
                currentMileage = 115_000,
                annualMilesDriven = 15_000,
                targetReplacementMileage = 175_000, // 60,000 mi = 48 months
                targetReplacementCashPriceDollars = 25_000.0,
                expectedTradeInOrSaleDollars = 5_000.0, // $20,000 net needed
                earmarkedVehicleSavingsDollars = 2_000.0,
                comparisonAutoLoanAprPercent = 7.25,
                comparisonAutoLoanTermMonths = 60,
            )
        )
        val rep = FlagshipV60Engine.evaluateVehicleSinkingFund(
            rawConfigJson = rawVeh,
            hysaApyPercent = 4.35,
            activeMortgageRatePercent = 6.25,
            downPaymentPercent = 10.0,
            referenceMonth = YearMonth.of(2027, 1),
        )
        assertEquals(48, rep.projectedMonthsUntilReplacement)
        assertEquals(20_000.0, rep.netReplacementCashNeededDollars, 0.01)
        assertTrue(rep.requiredMonthlySinkingDepositDollars in 320.0..380.0)
        assertTrue(rep.avoidedTotalAutoLoanInterestDollars > 3_500.0)
        assertTrue(rep.paMortgageBuyingPowerProtectedDollars > 45_000.0)
    }

    @Test
    fun `Unified Net Worth strictly excludes sample accounts, isolates 401k-HSA from spendable cash, and Passive Yield conquers bills`() {
        // Sample accounts MUST NOT count in Unified Verified Net Worth!
        val sampleAccts = SeedData.defaultFinancialAccounts()
        val emptyThree = FlagshipV53Engine.evaluateThreeAccountSmartBudgetAndTransfers(
            eligibleAccounts = sampleAccts,
            recurringBills = emptyList(),
            detectedRecurringBills = emptyList(),
            monthTransactions = emptyList(),
            allEligibleTransactions = emptyList(),
            categories = emptyList(),
            goal = SeedData.zeroSlateHouseGoal(),
            selectedMonthKey = "2027-01",
        )
        val gradOff = FlagshipV50Engine.evaluateHomeownerGraduation(false, "{}", SeedData.zeroSlateHouseGoal(), emptyList())
        val eqEmpty = FlagshipV50Engine.evaluateLiveMortgageEquityAndPmiCountdown(ClosedHomeProfile(), "[]", emptyList())

        val sampleNw = FlagshipV60Engine.evaluateUnifiedVerifiedNetWorth(
            eligibleAccounts = sampleAccts,
            threeAcctReport = emptyThree,
            homeownerGraduationReport = gradOff,
            liveMortgageEquityReport = eqEmpty,
            rawIsolatedAssetsJson = "[]",
        )
        assertFalse(sampleNw.hasVerifiedDiamondAccounts)
        assertEquals(0.0, sampleNw.unifiedNetWorthDollars, 0.01)

        // Real accounts ($6,200 chk + $2,400 emg + $36,000 hysa = $44,600 liquid - $1,800 debt = $42,800) + $62,000 isolated 401(k)/CD = $104,800!
        val realAccts = verifiedAccountsWithCard()
        val realThree = FlagshipV53Engine.evaluateThreeAccountSmartBudgetAndTransfers(
            eligibleAccounts = realAccts,
            recurringBills = emptyList(),
            detectedRecurringBills = emptyList(),
            monthTransactions = emptyList(),
            allEligibleTransactions = realCheckbookTxs(),
            categories = SeedData.defaultCategories(),
            goal = SeedData.zeroSlateHouseGoal(),
            selectedMonthKey = "2027-01",
        )
        val isoJson = FlagshipV60Engine.serializeIsolatedWealthAssets(
            listOf(
                IsolatedWealthAsset("i1", "Employer 401(k)", "RETIREMENT_401K_IRA", 52_000.0, 0.0),
                IsolatedWealthAsset("i2", "Diamond 12-Mo Certificate", "CASH_CD_TREASURY", 10_000.0, 4.75),
            )
        )
        val realNw = FlagshipV60Engine.evaluateUnifiedVerifiedNetWorth(
            eligibleAccounts = realAccts,
            threeAcctReport = realThree,
            homeownerGraduationReport = gradOff,
            liveMortgageEquityReport = eqEmpty,
            rawIsolatedAssetsJson = isoJson,
        )
        assertTrue(realNw.hasVerifiedDiamondAccounts)
        assertTrue(realNw.isSpendableBudgetStrictlyIsolated)
        assertEquals(6_200.0, realNw.spendableDiamondCheckingAndFunDollars, 0.01)
        assertEquals(62_000.0, realNw.isolatedRetirementAndLongTermDollars, 0.01)
        assertEquals(104_800.0, realNw.unifiedNetWorthDollars, 0.01)
        // $10k, $25k, $50k, $100k unlocked = 4 milestones!
        assertEquals(4, realNw.unlockedMilestonesCount)

        // Passive Yield covers real recurring bills!
        val realBills = listOf(
            RecurringBillEntity(id = "bill_real_cloud", title = "Google One Storage", categoryId = "cat_subscriptions", amount = 19.99, dueDayOfMonth = 5),
            RecurringBillEntity(id = "bill_real_mobile", title = "Google Fi Wireless", categoryId = "cat_utilities", amount = 65.0, dueDayOfMonth = 14),
            RecurringBillEntity(id = "bill_real_fiber", title = "Fiber Internet", categoryId = "cat_utilities", amount = 79.99, dueDayOfMonth = 18),
            RecurringBillEntity(id = "bill_real_elec", title = "PPL Electric", categoryId = "cat_utilities", amount = 185.0, dueDayOfMonth = 22),
        )
        val smartChk = SmartCheckbookBudgetEngine.evaluateSmartCheckbookBudget(
            allEligibleTransactions = realCheckbookTxs(),
            categories = SeedData.defaultCategories(),
            eligibleAccounts = realAccts,
            recurringBills = realBills,
            goal = SeedData.zeroSlateHouseGoal(),
            selectedMonthKey = "2027-01",
        )
        val py = FlagshipV60Engine.evaluatePassiveYieldIndependence(
            eligibleAccounts = realAccts,
            recurringBills = realBills,
            threeAcctReport = realThree,
            smartCheckbookReport = smartChk,
            isolatedAssets = realNw.isolatedAssets,
            defaultHysaApyPercent = 4.35,
        )
        // ($2,400 * 4.25% + $36,000 * 4.40% + $10,000 * 4.75%) / 12 = ($102 + $1,584 + $475)/12 = $180.08/mo!
        // Covers $19.99 + $65.00 + $79.99 = $164.98 (3 real recurring bills permanently paid!)
        assertTrue(py.monthlyPassiveYieldDollars >= 179.0)
        assertEquals(3, py.permanentlyCoveredBillsCount)
        assertEquals("PPL Electric", py.nextBillToConquerTitle)
    }

    @Test
    fun `Master Life-Milestone Timeline unites all 6 checkpoints and accelerates Mortgage-Free date with extra principal`() {
        val goal = SeedData.zeroSlateHouseGoal().copy(
            targetHomePrice = 385_000.0,
            downPaymentPercent = 10.0,
            currentSavedAmount = 36_000.0,
            mortgageRate30Yr = 6.25,
            loanTermYears = 30,
        )
        val bundleStd = FlagshipV60Engine.evaluateWave5WealthAndFreedom(
            goal = goal,
            cashToClose = HomeSavingsCalculator.computeCashToClose(goal),
            eligibleAccounts = verifiedAccountsWithCard(),
            recurringBills = emptyList(),
            threeAcctReport = FlagshipV53Engine.evaluateThreeAccountSmartBudgetAndTransfers(
                eligibleAccounts = verifiedAccountsWithCard(),
                recurringBills = emptyList(),
                detectedRecurringBills = emptyList(),
                monthTransactions = emptyList(),
                allEligibleTransactions = realCheckbookTxs(),
                categories = SeedData.defaultCategories(),
                goal = goal,
                selectedMonthKey = "2027-01",
            ),
            smartCheckbookReport = SmartCheckbookBudgetEngine.evaluateSmartCheckbookBudget(
                allEligibleTransactions = realCheckbookTxs(),
                categories = SeedData.defaultCategories(),
                eligibleAccounts = verifiedAccountsWithCard(),
                recurringBills = emptyList(),
                goal = goal,
                selectedMonthKey = "2027-01",
            ),
            homeownerGraduationReport = FlagshipV50Engine.evaluateHomeownerGraduation(false, "{}", goal, emptyList()),
            liveMortgageEquityReport = FlagshipV50Engine.evaluateLiveMortgageEquityAndPmiCountdown(ClosedHomeProfile(), "[]", emptyList()),
            extraMortgagePrincipalPreviewDollars = 250.0,
            referenceMonth = YearMonth.of(2027, 1),
        )
        val tl = bundleStd.masterTimelineReport
        assertEquals(6, tl.nodes.size)
        assertTrue(tl.monthsShavedOffMortgageByExtraPrincipal >= 48)
        assertTrue(tl.mortgageInterestSavedByExtraPrincipalDollars > 50_000.0)
    }
}
