package com.geist.homekey

import com.geist.homekey.data.BudgetTransactionEntity
import com.geist.homekey.data.FinancialAccountEntity
import com.geist.homekey.data.RecurringBillEntity
import com.geist.homekey.domain.HomeKeyPowerPlusEngine
import com.geist.homekey.domain.LenderQuoteInput
import com.geist.homekey.domain.MerchantCleanupRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class HomeKeyPowerPlusEngineTest {

    @Test
    fun detectRecurringBills_identifiesMonthlyChargesAndSkipsTracked() {
        val txs = listOf(
            BudgetTransactionEntity(id = "1", dateIso = "2026-10-12", monthKey = "2026-10", type = "EXPENSE", categoryId = "cat_utilities", title = "PECO ELECTRIC #4412", amount = 148.0),
            BudgetTransactionEntity(id = "2", dateIso = "2026-11-12", monthKey = "2026-11", type = "EXPENSE", categoryId = "cat_utilities", title = "PECO ELECTRIC #4412", amount = 152.0),
            BudgetTransactionEntity(id = "3", dateIso = "2026-12-12", monthKey = "2026-12", type = "EXPENSE", categoryId = "cat_utilities", title = "PECO ELECTRIC #4412", amount = 150.0),
            BudgetTransactionEntity(id = "4", dateIso = "2026-11-05", monthKey = "2026-11", type = "EXPENSE", categoryId = "cat_subscriptions", title = "Spotify", amount = 11.99),
            BudgetTransactionEntity(id = "5", dateIso = "2026-12-05", monthKey = "2026-12", type = "EXPENSE", categoryId = "cat_subscriptions", title = "Spotify", amount = 11.99),
        )
        val tracked = listOf(
            RecurringBillEntity(id = "b1", title = "Spotify", categoryId = "cat_subscriptions", amount = 11.99, dueDayOfMonth = 5)
        )
        val detected = HomeKeyPowerPlusEngine.detectRecurringBillsFromTransactions(txs, tracked)
        assertEquals(1, detected.size)
        assertEquals(150.0, detected[0].averageAmount, 0.01)
        assertEquals(12, detected[0].estimatedDueDay)
    }

    @Test
    fun safeHouseTransfer_subtractsUpcomingBillsAndBuffer() {
        val accounts = listOf(
            FinancialAccountEntity(id = "d1", institutionName = "Diamond Credit Union", accountName = "Checking", accountType = "CHECKING", currentBalance = 2_600.0)
        )
        val bills = listOf(
            RecurringBillEntity(id = "b1", title = "Car Payment", categoryId = "cat_debt", amount = 400.0, dueDayOfMonth = 22)
        )
        val plan = HomeKeyPowerPlusEngine.computeSafeHouseTransfer(
            eligibleDiamondAccounts = accounts,
            recurringBills = bills,
            checkingSafetyBuffer = 500.0,
            paydayDayOfMonth = 15,
            today = LocalDate.of(2026, 12, 18),
        )
        assertEquals(400.0, plan.upcomingBillsBeforeNextPayday, 0.01)
        assertEquals(1_700.0, plan.safeToTransferToHouseToday, 0.01)
    }

    @Test
    fun paClosingAndBuydown_andLenderQuotes_computeExpectedMetrics() {
        val pa = HomeKeyPowerPlusEngine.computePaClosingAndBuydown(
            homePrice = 400_000.0,
            downPaymentPercent = 20.0,
            baseInterestRatePercent = 6.5,
            termYears = 30,
            buyerTransferTaxPercent = 1.0,
            sellerAssistDollars = 10_000.0,
        )
        assertEquals(4_000.0, pa.buyerTransferTaxDollars, 0.01)
        assertTrue(pa.buydownTotal2YrSubsidy > 5_000.0)
        assertTrue(pa.assistBuydownYear1Pi < pa.permanentPiAtBaseRate)

        val comp = HomeKeyPowerPlusEngine.compareLenderQuotes(
            loanPrincipal = 320_000.0,
            termYears = 30,
            quoteA = LenderQuoteInput("Diamond CU", 6.50, 2_000.0, 0.0),
            quoteB = LenderQuoteInput("Lender B", 6.00, 6_000.0, 0.0),
        )
        assertTrue(comp.monthlyPaymentDelta > 90.0)
        assertNotNull(comp.breakEvenMonths)
    }

    @Test
    fun merchantRules_roundTripAndRewriteMessyStrings() {
        val rules = listOf(MerchantCleanupRule("WAWA", "Wawa Gas", "cat_transport"))
        val encoded = HomeKeyPowerPlusEngine.serializeMerchantRules(rules)
        val decoded = HomeKeyPowerPlusEngine.parseMerchantRules(encoded)
        val (cleanName, cat) = HomeKeyPowerPlusEngine.applyMerchantRules("POS DEBIT 4829 WAWA #812", "cat_shopping", decoded)
        assertEquals("Wawa Gas", cleanName)
        assertEquals("cat_transport", cat)
    }
}
