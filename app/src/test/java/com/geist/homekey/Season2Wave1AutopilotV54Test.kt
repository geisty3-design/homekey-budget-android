package com.geist.homekey

import com.geist.homekey.data.BudgetTransactionEntity
import com.geist.homekey.data.FinancialAccountEntity
import com.geist.homekey.data.HouseDepositEntity
import com.geist.homekey.data.RecurringBillEntity
import com.geist.homekey.data.SeedData
import com.geist.homekey.domain.FlagshipV53Engine
import com.geist.homekey.domain.FlagshipV54Engine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class Season2Wave1AutopilotV54Test {

    private fun sampleLiveAccounts(checkingBalance: Double = 3_800.0): List<FinancialAccountEntity> = listOf(
        FinancialAccountEntity(
            id = "acct_diamond_chk_real",
            institutionName = "Diamond Credit Union",
            accountName = "Diamond Everyday Checking",
            accountType = "CHECKING",
            currentBalance = checkingBalance,
            includeInBudgetAndCash = true,
            connectionSource = "PLAID",
            lastSyncedLabel = "Live Plaid",
        ),
        FinancialAccountEntity(
            id = "acct_diamond_sav_real",
            institutionName = "Diamond Credit Union",
            accountName = "Diamond House HYSA",
            accountType = "HOUSE_HYSA",
            currentBalance = 4_500.0,
            aprPercent = 4.35,
            includeInHouseFund = true,
            includeInBudgetAndCash = true,
            connectionSource = "PLAID",
            lastSyncedLabel = "Live Plaid",
        ),
        FinancialAccountEntity(
            id = "acct_diamond_card_real",
            institutionName = "Diamond Credit Union",
            accountName = "Diamond Visa",
            accountType = "CREDIT_CARD",
            currentBalance = 1_650.0,
            aprPercent = 16.99,
            minimumMonthlyPayment = 55.0,
            includeInBudgetAndCash = true,
            connectionSource = "PLAID",
            lastSyncedLabel = "Live Plaid",
        ),
    )

    @Test
    fun `Payday 3-Account Checklist detects real paycheck, auto-verifies transfers, and persists manual toggles`() {
        val today = LocalDate.of(2026, 12, 20)
        val accounts = sampleLiveAccounts(checkingBalance = 3_800.0)
        val txs = listOf(
            BudgetTransactionEntity(
                id = "pay_prev",
                dateIso = "2026-12-04",
                monthKey = "2026-12",
                type = "INCOME",
                categoryId = "income",
                title = "Payroll Direct Dep",
                amount = 2_900.0,
                accountId = "acct_diamond_chk_real",
            ),
            BudgetTransactionEntity(
                id = "pay_latest",
                dateIso = "2026-12-18",
                monthKey = "2026-12",
                type = "INCOME",
                categoryId = "income",
                title = "Payroll Direct Dep",
                amount = 2_900.0,
                accountId = "acct_diamond_chk_real",
            ),
        )
        val deposits = listOf(
            HouseDepositEntity(
                id = "dep_real_1",
                dateIso = "2026-12-19",
                sourceType = "MONTHLY_CONTRIBUTION",
                title = "Payday Savings Transfer",
                amount = 1_500.0,
            )
        )

        val threeAcct = FlagshipV53Engine.evaluateThreeAccountSmartBudgetAndTransfers(
            eligibleAccounts = accounts,
            recurringBills = emptyList(),
            detectedRecurringBills = emptyList(),
            monthTransactions = txs,
            allEligibleTransactions = txs,
            categories = SeedData.defaultCategories(),
            goal = SeedData.zeroSlateHouseGoal().copy(currentMonthlyRent = 1_400.0),
            selectedMonthKey = "2026-12",
            today = today,
        )

        var rawChecked = FlagshipV54Engine.toggleCheckedPaydayStepJson("{}", "pay_latest", "STEP_FUN")
        val bundle = FlagshipV54Engine.evaluateWave1ThreeAccountAutopilot(
            threeAcctReport = threeAcct,
            allEligibleTransactions = txs,
            recurringBills = emptyList(),
            detectedRecurringBills = emptyList(),
            houseDeposits = deposits,
            categories = SeedData.defaultCategories(),
            goal = SeedData.zeroSlateHouseGoal().copy(currentMonthlyRent = 1_400.0),
            rawCheckedPaydayJson = rawChecked,
            today = today,
        )

        assertTrue(bundle.paydayChecklist.hasDetectedPaycheck)
        assertEquals("pay_latest", bundle.paydayChecklist.paydayTxId)
        assertEquals("2027-01-01", bundle.paydayChecklist.nextExpectedPaydayIso)
        assertEquals(3, bundle.paydayChecklist.steps.size)
        assertTrue(bundle.paydayChecklist.steps.first { it.stepKey == "STEP_BILLS" }.isAutoVerifiedInLedger)
        assertTrue(bundle.paydayChecklist.steps.first { it.stepKey == "STEP_FUN" }.isManuallyChecked)
        assertTrue(bundle.paydayChecklist.steps.first { it.stepKey == "STEP_WEALTH" }.isAutoVerifiedInLedger)
        assertTrue(bundle.paydayChecklist.allStepsComplete)

        // Toggling STEP_FUN a second time unchecks it cleanly
        rawChecked = FlagshipV54Engine.toggleCheckedPaydayStepJson(rawChecked, "pay_latest", "STEP_FUN")
        assertFalse("STEP_FUN" in FlagshipV54Engine.parseCheckedPaydaySteps(rawChecked, "pay_latest"))
    }

    @Test
    fun `Fun Account Runway triggers WATCH_80_PCT and FREEZE_UNTIL_PAYDAY with Debt-Free days saved`() {
        val today = LocalDate.of(2026, 12, 22)
        val accounts = sampleLiveAccounts(checkingBalance = 3_200.0)
        val baseTxs = listOf(
            BudgetTransactionEntity(
                id = "pay_1",
                dateIso = "2026-12-18",
                monthKey = "2026-12",
                type = "INCOME",
                categoryId = "income",
                title = "Payroll Direct Dep",
                amount = 2_800.0,
                accountId = "acct_diamond_chk_real",
            ),
        )
        val threeAcct = FlagshipV53Engine.evaluateThreeAccountSmartBudgetAndTransfers(
            eligibleAccounts = accounts,
            recurringBills = emptyList(),
            detectedRecurringBills = emptyList(),
            monthTransactions = baseTxs,
            allEligibleTransactions = baseTxs,
            categories = SeedData.defaultCategories(),
            goal = SeedData.zeroSlateHouseGoal().copy(currentMonthlyRent = 1_300.0),
            selectedMonthKey = "2026-12",
            funAllowancePercentRaw = 15,
            today = today,
        )
        val periodCap = maxOf(
            threeAcct.perPaycheckFunDollars,
            threeAcct.funBucket.recommendedTodayBalanceDollars,
        )
        val heavyWantSpendTx = BudgetTransactionEntity(
            id = "tx_dining_heavy",
            dateIso = "2026-12-20",
            monthKey = "2026-12",
            type = "EXPENSE",
            categoryId = "cat_dining",
            title = "Steakhouse Dinner",
            amount = periodCap * 0.86,
            accountId = "acct_diamond_chk_real",
        )

        val bundle80 = FlagshipV54Engine.evaluateWave1ThreeAccountAutopilot(
            threeAcctReport = threeAcct,
            allEligibleTransactions = baseTxs + heavyWantSpendTx,
            recurringBills = emptyList(),
            detectedRecurringBills = emptyList(),
            houseDeposits = emptyList(),
            categories = SeedData.defaultCategories(),
            goal = SeedData.zeroSlateHouseGoal(),
            today = today,
        )
        assertEquals("WATCH_80_PCT", bundle80.funRunwayAndFreeze.freezeStatusCode)
        assertTrue(bundle80.funRunwayAndFreeze.debtFreeDaysAcceleratedIfFrozen >= 1)
        assertTrue(bundle80.funRunwayAndFreeze.houseKeysDaysAcceleratedIfFrozen >= 1)

        val depletedTx = heavyWantSpendTx.copy(id = "tx_depleted", amount = periodCap + 40.0)
        val bundleDepleted = FlagshipV54Engine.evaluateWave1ThreeAccountAutopilot(
            threeAcctReport = threeAcct,
            allEligibleTransactions = baseTxs + depletedTx,
            recurringBills = emptyList(),
            detectedRecurringBills = emptyList(),
            houseDeposits = emptyList(),
            categories = SeedData.defaultCategories(),
            goal = SeedData.zeroSlateHouseGoal(),
            today = today,
        )
        assertEquals("FREEZE_UNTIL_PAYDAY", bundleDepleted.funRunwayAndFreeze.freezeStatusCode)
        assertEquals(0.0, bundleDepleted.funRunwayAndFreeze.funRemainingUntilPaydayDollars, 0.01)
    }

    @Test
    fun `Bills Account Mid-Cycle Timing Guardrail flags pre-payday bill cluster dipping below 250 floor`() {
        val today = LocalDate.of(2026, 12, 20)
        val tightAccounts = sampleLiveAccounts(checkingBalance = 1_550.0)
        val payTx = listOf(
            BudgetTransactionEntity(
                id = "pay_dec18",
                dateIso = "2026-12-18",
                monthKey = "2026-12",
                type = "INCOME",
                categoryId = "income",
                title = "Payroll Direct Dep",
                amount = 2_600.0,
                accountId = "acct_diamond_chk_real",
            ),
        )
        val clusterBills = listOf(
            RecurringBillEntity(
                id = "b_rent_real",
                title = "Apartment Rent",
                categoryId = "cat_rent",
                amount = 1_320.0,
                dueDayOfMonth = 24,
            ),
            RecurringBillEntity(
                id = "b_elec_real",
                title = "PECO Electric",
                categoryId = "cat_utilities",
                amount = 140.0,
                dueDayOfMonth = 26,
            ),
        )

        val threeAcct = FlagshipV53Engine.evaluateThreeAccountSmartBudgetAndTransfers(
            eligibleAccounts = tightAccounts,
            recurringBills = clusterBills,
            detectedRecurringBills = emptyList(),
            monthTransactions = payTx,
            allEligibleTransactions = payTx,
            categories = SeedData.defaultCategories(),
            goal = SeedData.zeroSlateHouseGoal(),
            selectedMonthKey = "2026-12",
            today = today,
        )
        val bundle = FlagshipV54Engine.evaluateWave1ThreeAccountAutopilot(
            threeAcctReport = threeAcct,
            allEligibleTransactions = payTx,
            recurringBills = clusterBills,
            detectedRecurringBills = emptyList(),
            houseDeposits = emptyList(),
            categories = SeedData.defaultCategories(),
            goal = SeedData.zeroSlateHouseGoal(),
            today = today,
        )

        assertEquals("HOLD_EXTRA_IN_BILLS", bundle.billsTimingGuardrail.guardrailStatusCode)
        assertEquals(2, bundle.billsTimingGuardrail.billsDraftingBeforePayday.size)
        assertTrue(bundle.billsTimingGuardrail.extraHoldbackRequiredForFloorDollars > 0.0)
    }

    @Test
    fun `Overtime and Side-Cash Splitter detects excess inflow and builds 1-tap bank clipboard specs`() {
        val today = LocalDate.of(2026, 12, 22)
        val accounts = sampleLiveAccounts(checkingBalance = 4_600.0)
        val txs = listOf(
            BudgetTransactionEntity(
                id = "p1",
                dateIso = "2026-11-20",
                monthKey = "2026-11",
                type = "INCOME",
                categoryId = "income",
                title = "Payroll Direct Dep",
                amount = 2_800.0,
                accountId = "acct_diamond_chk_real",
            ),
            BudgetTransactionEntity(
                id = "p2",
                dateIso = "2026-12-04",
                monthKey = "2026-12",
                type = "INCOME",
                categoryId = "income",
                title = "Payroll Direct Dep",
                amount = 2_800.0,
                accountId = "acct_diamond_chk_real",
            ),
            BudgetTransactionEntity(
                id = "p3_ot",
                dateIso = "2026-12-18",
                monthKey = "2026-12",
                type = "INCOME",
                categoryId = "income",
                title = "Payroll Direct Dep",
                amount = 3_400.0, // +$600 overtime spike above $2,800 base!
                accountId = "acct_diamond_chk_real",
            ),
        )
        val threeAcct = FlagshipV53Engine.evaluateThreeAccountSmartBudgetAndTransfers(
            eligibleAccounts = accounts,
            recurringBills = emptyList(),
            detectedRecurringBills = emptyList(),
            monthTransactions = txs.filter { it.monthKey == "2026-12" },
            allEligibleTransactions = txs,
            categories = SeedData.defaultCategories(),
            goal = SeedData.zeroSlateHouseGoal().copy(currentMonthlyRent = 1_450.0),
            selectedMonthKey = "2026-12",
            today = today,
        )
        val bundle = FlagshipV54Engine.evaluateWave1ThreeAccountAutopilot(
            threeAcctReport = threeAcct,
            allEligibleTransactions = txs,
            recurringBills = emptyList(),
            detectedRecurringBills = emptyList(),
            houseDeposits = emptyList(),
            categories = SeedData.defaultCategories(),
            goal = SeedData.zeroSlateHouseGoal(),
            extraInflowFunRewardPercentRaw = 15,
            today = today,
        )

        assertEquals(2_800.0, bundle.extraInflowSplitter.baselineRegularPaycheckDollars, 0.01)
        assertEquals(600.0, bundle.extraInflowSplitter.activeExtraInflowDollars, 0.01)
        assertEquals(90.0, bundle.extraInflowSplitter.guiltFreeFunRewardDollars, 0.01)
        assertTrue(bundle.extraInflowSplitter.extraDebtKillDollars > 0.0)
        assertEquals(
            600.0,
            bundle.extraInflowSplitter.guiltFreeFunRewardDollars +
                bundle.extraInflowSplitter.extraDebtKillDollars +
                bundle.extraInflowSplitter.extraSavingsVaultDollars,
            0.05,
        )

        // Clipboard helper rows include Bills, Fun, Savings, and Debt-Kill
        assertEquals(4, bundle.clipboardRows.size)
        assertTrue(bundle.clipboardRows.all { it.rawNumericCopyText.matches(Regex("\\d+\\.\\d{2}")) })
        assertTrue(bundle.clipboardRows.any { it.key == "DEBT_KILL" })
    }
}
