package com.geist.homekey

import com.geist.homekey.data.BudgetTransactionEntity
import com.geist.homekey.data.FinancialAccountEntity
import com.geist.homekey.data.SeedData
import com.geist.homekey.domain.FlagshipV53Engine
import com.geist.homekey.domain.SmartCheckbookBudgetEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class SmartCheckbookBudgetV571Test {

    private fun liveAccountsWithDebt(): List<FinancialAccountEntity> = listOf(
        FinancialAccountEntity(
            id = "acct_diamond_chk",
            institutionName = "Diamond Credit Union",
            accountName = "Diamond Checking",
            accountType = "CHECKING",
            currentBalance = 5_400.0,
            includeInBudgetAndCash = true,
            connectionSource = "PLAID",
            lastSyncedLabel = "Live Plaid",
        ),
        FinancialAccountEntity(
            id = "acct_diamond_sav",
            institutionName = "Diamond Credit Union",
            accountName = "Diamond Savings",
            accountType = "HOUSE_HYSA",
            currentBalance = 12_800.0,
            aprPercent = 4.35,
            includeInHouseFund = true,
            includeInBudgetAndCash = true,
            connectionSource = "PLAID",
            lastSyncedLabel = "Live Plaid",
        ),
        FinancialAccountEntity(
            id = "acct_diamond_visa",
            institutionName = "Diamond Credit Union",
            accountName = "Diamond Visa",
            accountType = "CREDIT_CARD",
            currentBalance = 2_400.0,
            aprPercent = 15.99,
            minimumMonthlyPayment = 75.0,
            includeInBudgetAndCash = true,
            connectionSource = "PLAID",
            lastSyncedLabel = "Live Plaid",
        ),
    )

    @Test
    fun `Sample transactions alone are strictly excluded from Smart Checkbook Budget`() {
        val sampleTxs = SeedData.defaultSampleTransactions(LocalDate.of(2026, 12, 20))
        val cats = SeedData.defaultCategories()
        val rep = SmartCheckbookBudgetEngine.evaluateSmartCheckbookBudget(
            allEligibleTransactions = sampleTxs,
            categories = cats,
            eligibleAccounts = SeedData.defaultFinancialAccounts(),
            recurringBills = emptyList(),
            goal = SeedData.zeroSlateHouseGoal(),
            selectedMonthKey = "2027-01",
        )
        assertFalse(rep.hasRealCheckbookHistory)
        assertTrue(rep.looksLikeUntouchedSeedDefaults)
    }

    @Test
    fun `Jan 1 new month uses completed Oct-Dec Checkbook history without diluting by 1-day January and zeroes unused categories`() {
        val cats = SeedData.defaultCategories() // Has $1,950 Rent, $780 Groceries, $480 Dining, etc.
        // User has NO rent in Checkbook (e.g., lives rent-free or pays differently), real paychecks, groceries, gas, utilities, dining, shopping
        val realTxs = listOf(
            // Nov 2026
            BudgetTransactionEntity(id = "tx_nov_pay1", dateIso = "2026-11-06", monthKey = "2026-11", type = "INCOME", categoryId = "income", title = "Payroll Direct Deposit", amount = 2_600.0, accountId = "acct_diamond_chk"),
            BudgetTransactionEntity(id = "tx_nov_pay2", dateIso = "2026-11-20", monthKey = "2026-11", type = "INCOME", categoryId = "income", title = "Payroll Direct Deposit", amount = 2_600.0, accountId = "acct_diamond_chk"),
            BudgetTransactionEntity(id = "tx_nov_g1", dateIso = "2026-11-08", monthKey = "2026-11", type = "EXPENSE", categoryId = "cat_groceries", title = "GIANT #6421", amount = 310.0, accountId = "acct_diamond_chk"),
            BudgetTransactionEntity(id = "tx_nov_g2", dateIso = "2026-11-22", monthKey = "2026-11", type = "EXPENSE", categoryId = "cat_groceries", title = "WEGMANS #044", amount = 290.0, accountId = "acct_diamond_chk"),
            BudgetTransactionEntity(id = "tx_nov_u1", dateIso = "2026-11-14", monthKey = "2026-11", type = "EXPENSE", categoryId = "cat_utilities", title = "MET-ED ELECTRIC", amount = 180.0, accountId = "acct_diamond_chk"),
            BudgetTransactionEntity(id = "tx_nov_t1", dateIso = "2026-11-16", monthKey = "2026-11", type = "EXPENSE", categoryId = "cat_transport", title = "WAWA 8042", amount = 220.0, accountId = "acct_diamond_chk"),
            BudgetTransactionEntity(id = "tx_nov_d1", dateIso = "2026-11-18", monthKey = "2026-11", type = "EXPENSE", categoryId = "cat_dining", title = "DOORDASH", amount = 420.0, accountId = "acct_diamond_chk"),
            BudgetTransactionEntity(id = "tx_nov_s1", dateIso = "2026-11-25", monthKey = "2026-11", type = "EXPENSE", categoryId = "cat_shopping", title = "AMAZON MKTPLC", amount = 260.0, accountId = "acct_diamond_chk"),
            // Dec 2026
            BudgetTransactionEntity(id = "tx_dec_pay1", dateIso = "2026-12-04", monthKey = "2026-12", type = "INCOME", categoryId = "income", title = "Payroll Direct Deposit", amount = 2_600.0, accountId = "acct_diamond_chk"),
            BudgetTransactionEntity(id = "tx_dec_pay2", dateIso = "2026-12-18", monthKey = "2026-12", type = "INCOME", categoryId = "income", title = "Payroll Direct Deposit", amount = 2_600.0, accountId = "acct_diamond_chk"),
            BudgetTransactionEntity(id = "tx_dec_g1", dateIso = "2026-12-07", monthKey = "2026-12", type = "EXPENSE", categoryId = "cat_groceries", title = "GIANT #6012", amount = 320.0, accountId = "acct_diamond_chk"),
            BudgetTransactionEntity(id = "tx_dec_g2", dateIso = "2026-12-21", monthKey = "2026-12", type = "EXPENSE", categoryId = "cat_groceries", title = "WEGMANS #044", amount = 280.0, accountId = "acct_diamond_chk"),
            BudgetTransactionEntity(id = "tx_dec_u1", dateIso = "2026-12-14", monthKey = "2026-12", type = "EXPENSE", categoryId = "cat_utilities", title = "MET-ED ELECTRIC", amount = 190.0, accountId = "acct_diamond_chk"),
            BudgetTransactionEntity(id = "tx_dec_t1", dateIso = "2026-12-16", monthKey = "2026-12", type = "EXPENSE", categoryId = "cat_transport", title = "WAWA 0193", amount = 200.0, accountId = "acct_diamond_chk"),
            BudgetTransactionEntity(id = "tx_dec_d1", dateIso = "2026-12-19", monthKey = "2026-12", type = "EXPENSE", categoryId = "cat_dining", title = "STARBUCKS", amount = 380.0, accountId = "acct_diamond_chk"),
            BudgetTransactionEntity(id = "tx_dec_s1", dateIso = "2026-12-24", monthKey = "2026-12", type = "EXPENSE", categoryId = "cat_shopping", title = "TARGET", amount = 240.0, accountId = "acct_diamond_chk"),
            // Jan 1, 2027 morning coffee (must NOT dilute Nov-Dec 2-month averages by 3!)
            BudgetTransactionEntity(id = "tx_jan1_coffee", dateIso = "2027-01-01", monthKey = "2027-01", type = "EXPENSE", categoryId = "cat_dining", title = "WAWA COFFEE", amount = 4.50, accountId = "acct_diamond_chk"),
        )

        val rep = SmartCheckbookBudgetEngine.evaluateSmartCheckbookBudget(
            allEligibleTransactions = realTxs,
            categories = cats,
            eligibleAccounts = liveAccountsWithDebt(),
            recurringBills = emptyList(),
            goal = SeedData.zeroSlateHouseGoal().copy(monthlyNetTakeHome = 0.0, plannedMonthlyContribution = 0.0),
            selectedMonthKey = "2027-01",
            modeKeyRaw = "SMART_BALANCED",
        )

        assertTrue(rep.hasRealCheckbookHistory)
        // Verified monthly income from Checkbook = $5,200/mo!
        assertEquals(5_200.0, rep.verifiedCheckbookMonthlyIncomeDollars, 1.0)

        // Unused cat_rent ($1,950 seed limit!) MUST be set to $0.00!
        val rentRow = rep.categoryRows.first { it.categoryId == "cat_rent" }
        assertEquals(0.0, rentRow.previousCheckbookMonthlyAvgDollars, 0.01)
        assertEquals(0.0, rentRow.smartRecommendedLimitDollars, 0.01)

        // Groceries previous avg = ($600 + $600) / 2 = $600/mo (NOT diluted by Jan 1!)
        val grocRow = rep.categoryRows.first { it.categoryId == "cat_groceries" }
        assertEquals(600.0, grocRow.previousCheckbookMonthlyAvgDollars, 1.0)
        assertEquals(600.0, grocRow.smartRecommendedLimitDollars, 5.0)
        assertTrue(grocRow.topCheckbookMerchants.contains("GIANT"))

        // Dining (#1 Want = $400/mo avg) gets smart -18% trim (~$330/mo)
        val diningRow = rep.categoryRows.first { it.categoryId == "cat_dining" }
        assertEquals(400.0, diningRow.previousCheckbookMonthlyAvgDollars, 1.0)
        assertTrue(diningRow.smartRecommendedLimitDollars in 320.0..335.0)
        assertTrue(diningRow.monthlySavingsVsPreviousSpendDollars >= 65.0)

        // Freed cash + surplus flows into Savings & Extra Debt-Kill!
        assertTrue(rep.freedMonthlyCashVsPreviousSpendDollars >= 90.0)
        assertTrue(rep.recommendedMonthlyHouseAndSavingsDollars > 800.0)
        assertTrue(rep.recommendedMonthlyExtraDebtKillDollars > 800.0)
    }

    @Test
    fun `FlagshipV53Engine 3-Account envelope limits weight by real Checkbook spend and zero unused categories`() {
        val cats = SeedData.defaultCategories()
        val realTxs = listOf(
            BudgetTransactionEntity(id = "tx_p1", dateIso = "2026-12-05", monthKey = "2026-12", type = "INCOME", categoryId = "income", title = "Payroll", amount = 5_000.0, accountId = "acct_diamond_chk"),
            BudgetTransactionEntity(id = "tx_g1", dateIso = "2026-12-10", monthKey = "2026-12", type = "EXPENSE", categoryId = "cat_groceries", title = "GIANT", amount = 650.0, accountId = "acct_diamond_chk"),
            BudgetTransactionEntity(id = "tx_t1", dateIso = "2026-12-12", monthKey = "2026-12", type = "EXPENSE", categoryId = "cat_transport", title = "WAWA", amount = 220.0, accountId = "acct_diamond_chk"),
            BudgetTransactionEntity(id = "tx_d1", dateIso = "2026-12-15", monthKey = "2026-12", type = "EXPENSE", categoryId = "cat_dining", title = "CHIPOTLE", amount = 280.0, accountId = "acct_diamond_chk"),
        )
        val v53 = FlagshipV53Engine.evaluateThreeAccountSmartBudgetAndTransfers(
            eligibleAccounts = liveAccountsWithDebt(),
            recurringBills = emptyList(),
            detectedRecurringBills = emptyList(),
            monthTransactions = emptyList(),
            allEligibleTransactions = realTxs,
            categories = cats,
            goal = SeedData.zeroSlateHouseGoal(),
            selectedMonthKey = "2027-01",
        )
        // Unused cat_rent and cat_shopping had $0 Checkbook spend -> 3-Account envelope limits must set them to $0.0!
        assertEquals(0.0, v53.recommendedCategoryLimits["cat_rent"] ?: -1.0, 0.01)
        assertEquals(0.0, v53.recommendedCategoryLimits["cat_shopping"] ?: -1.0, 0.01)
        assertTrue((v53.recommendedCategoryLimits["cat_groceries"] ?: 0.0) > (v53.recommendedCategoryLimits["cat_transport"] ?: 0.0))
        assertTrue((v53.recommendedCategoryLimits["cat_dining"] ?: 0.0) > 0.0)
    }
}
