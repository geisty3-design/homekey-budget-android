package com.geist.homekey

import com.geist.homekey.data.BudgetTransactionEntity
import com.geist.homekey.data.FinancialAccountEntity
import com.geist.homekey.data.SavedPropertyEntity
import com.geist.homekey.data.SeedData
import com.geist.homekey.domain.ClosedHomeProfile
import com.geist.homekey.domain.FlagshipV410Engine
import com.geist.homekey.domain.FlagshipV50Engine
import com.geist.homekey.domain.FlagshipV53Engine
import com.geist.homekey.domain.FlagshipV60Engine
import com.geist.homekey.domain.FlagshipV70Engine
import com.geist.homekey.domain.HomeSavingsCalculator
import com.geist.homekey.domain.LocalAutopilotMoneyRule
import com.geist.homekey.domain.PreTaxOptimizerConfig
import com.geist.homekey.domain.SmartCheckbookBudgetEngine
import com.geist.homekey.domain.WhatIfLifeDecisionConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class Season2Wave10DigitalTwinMajorV70Test {

    private fun sampleAccounts(): List<FinancialAccountEntity> = listOf(
        FinancialAccountEntity(
            id = "acct_chk_real",
            institutionName = "Diamond Credit Union",
            accountName = "Diamond Checking",
            accountType = "CHECKING",
            currentBalance = 5_800.0,
            includeInBudgetAndCash = true,
            connectionSource = "PLAID",
            lastSyncedLabel = "Live Plaid",
        ),
        FinancialAccountEntity(
            id = "acct_emg_real",
            institutionName = "Diamond Credit Union",
            accountName = "Diamond Emergency Savings",
            accountType = "EMERGENCY_SAVINGS",
            currentBalance = 2_200.0,
            aprPercent = 4.25,
            includeInBudgetAndCash = true,
            connectionSource = "PLAID",
            lastSyncedLabel = "Live Plaid",
        ),
        FinancialAccountEntity(
            id = "acct_hysa_real",
            institutionName = "Diamond Credit Union",
            accountName = "Diamond House HYSA",
            accountType = "HOUSE_HYSA",
            currentBalance = 38_000.0,
            aprPercent = 4.40,
            includeInHouseFund = true,
            includeInBudgetAndCash = true,
            connectionSource = "PLAID",
            lastSyncedLabel = "Live Plaid",
        ),
        FinancialAccountEntity(
            id = "acct_card_real",
            institutionName = "Diamond Credit Union",
            accountName = "Diamond Rewards Visa",
            accountType = "CREDIT_CARD",
            currentBalance = 1_650.0,
            creditLimitOrOriginalPrincipal = 10_000.0,
            aprPercent = 22.90,
            minimumMonthlyPayment = 55.0,
            includeInBudgetAndCash = true,
            connectionSource = "PLAID",
            lastSyncedLabel = "Live Plaid",
        ),
    )

    private fun sampleTransactions(): List<BudgetTransactionEntity> = listOf(
        BudgetTransactionEntity(
            id = "tx_real_in_1",
            dateIso = "2026-12-04",
            monthKey = "2026-12",
            type = "INCOME",
            categoryId = "income",
            title = "Direct Deposit Payroll",
            merchantRaw = "EMPLOYER PAYROLL",
            amount = 3_450.0,
            accountId = "acct_chk_real",
        ),
        BudgetTransactionEntity(
            id = "tx_real_in_2",
            dateIso = "2026-12-18",
            monthKey = "2026-12",
            type = "INCOME",
            categoryId = "income",
            title = "Direct Deposit Payroll",
            merchantRaw = "EMPLOYER PAYROLL",
            amount = 3_450.0,
            accountId = "acct_chk_real",
        ),
        BudgetTransactionEntity(
            id = "tx_real_wawa_fuel",
            dateIso = "2026-12-08",
            monthKey = "2026-12",
            type = "EXPENSE",
            categoryId = "cat_dining",
            title = "Wawa #8142 Royersford",
            merchantRaw = "WAWA 8142",
            amount = 42.75,
            accountId = "acct_chk_real",
        ),
        BudgetTransactionEntity(
            id = "tx_real_wawa_coffee",
            dateIso = "2026-12-09",
            monthKey = "2026-12",
            type = "EXPENSE",
            categoryId = "cat_dining",
            title = "Wawa Coffee",
            merchantRaw = "WAWA 8142",
            amount = 4.85,
            accountId = "acct_chk_real",
        ),
        BudgetTransactionEntity(
            id = "tx_real_dining_early",
            dateIso = "2026-12-10",
            monthKey = "2026-12",
            type = "EXPENSE",
            categoryId = "cat_dining",
            title = "Limestone Grill Dinner",
            merchantRaw = "LIMESTONE GRILL",
            amount = 165.0,
            accountId = "acct_chk_real",
        ),
    )

    @Test
    fun `30-Year Digital Twin, What-If Sandbox, and Universal Next-Dollar ROI Router rank mathematically`() {
        val goal = SeedData.zeroSlateHouseGoal().copy(
            targetHomePrice = 375_000.0,
            downPaymentPercent = 10.0,
            currentSavedAmount = 38_000.0,
            hysaApyPercent = 4.40,
            mortgageRate30Yr = 6.25,
            grossAnnualIncome = 96_000.0,
            monthlyNetTakeHome = 6_900.0,
        )
        val cashToClose = HomeSavingsCalculator.computeCashToClose(goal)
        val accounts = sampleAccounts()
        val txs = sampleTransactions()
        val cats = SeedData.defaultCategories()

        val threeAcct = FlagshipV53Engine.evaluateThreeAccountSmartBudgetAndTransfers(
            eligibleAccounts = accounts,
            recurringBills = emptyList(),
            detectedRecurringBills = emptyList(),
            monthTransactions = txs,
            allEligibleTransactions = txs,
            categories = cats,
            goal = goal,
            selectedMonthKey = "2026-12",
        )
        val smartBudget = SmartCheckbookBudgetEngine.evaluateSmartCheckbookBudget(
            allEligibleTransactions = txs,
            categories = cats,
            eligibleAccounts = accounts,
            recurringBills = emptyList(),
            goal = goal,
            selectedMonthKey = "2026-12",
        )
        val homeownerGrad = FlagshipV50Engine.evaluateHomeownerGraduation(
            isHomeownerModeActive = false,
            rawClosedProfileJson = "{}",
            goal = goal,
            savedProperties = emptyList(),
        )
        val liveMtg = FlagshipV50Engine.evaluateLiveMortgageEquityAndPmiCountdown(
            profile = ClosedHomeProfile(),
            rawExtraPrincipalJson = "[]",
            allEligibleTransactions = txs,
        )
        val azeo = FlagshipV410Engine.evaluateAzeoStatementTiming(
            eligibleAccounts = accounts,
            rawCutDaysJson = "{}",
        )

        // Employee contributing 2% when employer matches 100% up to 4% -> unclaimed free match exists!
        val preTaxJson = FlagshipV60Engine.serializePreTaxOptimizerConfig(
            PreTaxOptimizerConfig(
                grossAnnualSalaryOverrideDollars = 96_000.0,
                employee401kContributionPercent = 2.0,
                employerMatchRatePercent = 100.0,
                employerMatchCapPercentOfSalary = 4.0,
                annualHsaContributionDollars = 1_500.0,
                federalMarginalTaxBracketPercent = 22.0,
                paLocalEitPercent = 1.0,
            )
        )
        val wave5 = FlagshipV60Engine.evaluateWave5WealthAndFreedom(
            goal = goal,
            cashToClose = cashToClose,
            eligibleAccounts = accounts,
            recurringBills = emptyList(),
            threeAcctReport = threeAcct,
            smartCheckbookReport = smartBudget,
            homeownerGraduationReport = homeownerGrad,
            liveMortgageEquityReport = liveMtg,
            rawPreTaxConfigJson = preTaxJson,
        )

        val whatIfJson = FlagshipV70Engine.serializeWhatIfConfig(
            WhatIfLifeDecisionConfig(
                presetName = "Career / Commute Upgrade",
                monthlyNetIncomeDeltaDollars = 600.0,
                partnerMonthlyNetDeltaDollars = 0.0,
                monthlyCommuteOrAutoDeltaDollars = -80.0,
                monthlyFamilyOrChildcareDeltaDollars = 0.0,
                oneTimeRenoOrMoveOutlayDollars = 0.0,
                extraMonthlyMortgageOrSavingsDollars = 300.0,
            )
        )

        val bundle = FlagshipV70Engine.evaluateWave10DigitalTwinMajor(
            goal = goal,
            cashToClose = cashToClose,
            eligibleAccounts = accounts,
            allEligibleTransactions = txs,
            monthTransactions = txs,
            categories = cats,
            savedProperties = emptyList(),
            threeAcctReport = threeAcct,
            smartCheckbookReport = smartBudget,
            homeownerGraduationReport = homeownerGrad,
            liveMortgageEquityReport = liveMtg,
            azeoReport = azeo,
            wave5Wealth = wave5,
            selectedScenarioKey = "ACCELERATED",
            rawWhatIfConfigJson = whatIfJson,
            selectedMonthKey = "2026-12",
            today = LocalDate.of(2026, 12, 20),
        )

        // 1. 30-Year Digital Twin Checkpoints & Stress Survival
        assertEquals(7, bundle.digitalTwinReport.baselineTrack.checkpoints.size)
        assertTrue(bundle.digitalTwinReport.acceleratedTrack.year30NetWorthDollars > bundle.digitalTwinReport.baselineTrack.year30NetWorthDollars)
        assertTrue(bundle.digitalTwinReport.toughYearStressTrack.survivedStressWithZeroMissedBills)

        // 2. What-If Life Decision Sandbox
        assertEquals("GREEN_LIGHT_UPGRADE", bundle.whatIfSandboxReport.verdictCode)
        assertEquals(680.0, bundle.whatIfSandboxReport.netMonthlyCashFlowDeltaDollars, 0.01)
        assertTrue(bundle.whatIfSandboxReport.thirtyYearNetWorthDeltaDollars > 50_000.0)

        // 3. Universal Next-Dollar ROI Router (#1 = 100% Free Employer 401(k) Match)
        val ranked = bundle.nextDollarRoiReport.rankedDestinations
        assertTrue(ranked.size >= 4)
        assertEquals("EMPLOYER_401K_MATCH", ranked.first().key)
        assertEquals(100.0, ranked.first().effectiveAnnualizedRoiPercent, 0.01)
        assertTrue(ranked.any { it.key == "HIGH_APR_DEBT_PRINCIPAL" && it.effectiveAnnualizedRoiPercent >= 22.8 })
        assertEquals("DIAMOND_HOUSE_HYSA", ranked.last().key)

        // 4. Personal CFO Executive Briefing Summary
        assertTrue(bundle.personalCfoSummary.threeAccountExecutionScoreOutOf100 >= 80)
        assertTrue(bundle.personalCfoSummary.monthlySavingsRatePercent > 50.0)
    }

    @Test
    fun `Direct Pixel-to-Pixel Wi-Fi AES-256-GCM Household Sync round-trips homes and rejects wrong passphrase`() {
        val homes = listOf(
            SavedPropertyEntity(
                id = "prop_pa_royersford_1",
                address = "412 Walnut Ridge, Royersford, PA 19468",
                listingUrl = "https://example.com/412-walnut",
                askingPrice = 398_000.0,
                annualPropertyTax = 6_420.0,
                monthlyHoa = 45.0,
                bedrooms = 4,
                bathrooms = 2.5,
                sqft = 2_240,
                prosNote = "Spring-Ford SD, new heat pump",
            )
        )
        val armored = FlagshipV70Engine.buildEncryptedP2pHouseholdPacket(
            passphrase = "RoyersfordKeys2027!",
            senderDeviceLabel = "Pixel 10 Pro XL",
            savedProperties = homes,
            dualBuyerTourRatingsJson = """{"prop_pa_royersford_1":{"buyerA":24}}""",
            buyerANickname = "Buyer A",
            buyerBNickname = "Partner",
            householdSplitMode = "PROPORTIONAL",
            householdSplitCustomBuyerAPct = "58",
            householdSharedUtilitiesMonthlyDollars = "480",
        )
        assertTrue(armored.startsWith("HOMEKEY_AES256GCM_V1:"))
        assertFalse(armored.contains("Walnut Ridge"))

        val decoded = FlagshipV70Engine.decryptAndParseP2pHouseholdPacket(armored, "RoyersfordKeys2027!")
        assertTrue(decoded.isSuccess)
        val packet = decoded.getOrThrow()
        assertEquals(1, packet.savedProperties.size)
        assertEquals("412 Walnut Ridge, Royersford, PA 19468", packet.savedProperties.first().address)
        assertEquals("58", packet.householdSplitCustomBuyerAPct)

        val wrong = FlagshipV70Engine.decryptAndParseP2pHouseholdPacket(armored, "WrongPassphrase!")
        assertTrue(wrong.isFailure)
    }

    @Test
    fun `Local Money-Rule Studio matches Wawa fuel over 25, paycheck excess over 3200, and mid-month dining pace`() {
        val rules = listOf(
            LocalAutopilotMoneyRule(
                id = "r_wawa_fuel",
                name = "Wawa > $25 → Gas",
                ruleKind = "MERCHANT_AMOUNT_CATEGORY",
                merchantContains = "Wawa",
                thresholdDollars = 25.0,
                targetCategoryId = "cat_transport",
                enabled = true,
            ),
            LocalAutopilotMoneyRule(
                id = "r_paycheck_excess",
                name = "Paycheck > $3,200 → 80% Debt-Kill",
                ruleKind = "PAYCHECK_EXCESS_SPLIT",
                thresholdDollars = 3_200.0,
                excessToWealthPercent = 80,
                enabled = true,
            ),
            LocalAutopilotMoneyRule(
                id = "r_midmonth_dining",
                name = "Dining > $150 before day 15",
                ruleKind = "MID_MONTH_CATEGORY_PACE_ALERT",
                targetCategoryId = "cat_dining",
                thresholdDollars = 150.0,
                beforeDayOfMonth = 15,
                enabled = true,
            ),
        )
        val rulesJson = FlagshipV70Engine.serializeLocalMoneyRules(rules)
        val txs = sampleTransactions()
        val cats = SeedData.defaultCategories()

        val updates = FlagshipV70Engine.findRuleCategoryUpdates(rules, txs)
        // Wawa $42.75 matches (> $25), while Wawa Coffee $4.85 stays in Dining!
        assertEquals(mapOf("tx_real_wawa_fuel" to "cat_transport"), updates)

        val report = FlagshipV70Engine.evaluateLocalMoneyRuleStudio(
            rawRulesJson = rulesJson,
            realTransactions = txs,
            monthTransactions = txs,
            categories = cats,
            today = LocalDate.of(2026, 12, 12),
        )
        assertEquals(3, report.activeRulesCount)
        assertEquals(1, report.retroactiveCategoryMatchesCount)
        assertEquals(3, report.triggeredHits.size)
    }
}
