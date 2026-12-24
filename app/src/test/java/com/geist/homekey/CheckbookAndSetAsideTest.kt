package com.geist.homekey

import com.geist.homekey.autopilot.SetAsideReminderScheduler
import com.geist.homekey.data.BudgetTransactionEntity
import com.geist.homekey.data.FinancialAccountEntity
import com.geist.homekey.data.SeedData
import com.geist.homekey.domain.CheckbookAndCashFlowEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

class CheckbookAndSetAsideTest {

    @Test
    fun checkbookEngine_computesAnchoredRunningBalancesAndWhereMoneyGoesSlices() {
        val accounts = listOf(
            FinancialAccountEntity(
                id = "chk_1",
                institutionName = "Diamond Credit Union",
                accountName = "Diamond Checking",
                maskLast4 = "4821",
                accountType = "CHECKING",
                currentBalance = 5_000.0,
            )
        )
        val txs = listOf(
            BudgetTransactionEntity(
                id = "t1",
                dateIso = "2026-12-01",
                monthKey = "2026-12",
                type = "INCOME",
                categoryId = "income",
                title = "Paycheck",
                amount = 3_000.0,
                accountId = "chk_1",
                updatedAt = 100L,
            ),
            BudgetTransactionEntity(
                id = "t2",
                dateIso = "2026-12-05",
                monthKey = "2026-12",
                type = "EXPENSE",
                categoryId = "cat_groceries",
                title = "Giant Food Stores",
                amount = 200.0,
                note = "Check #1042",
                accountId = "chk_1",
                updatedAt = 200L,
            ),
            BudgetTransactionEntity(
                id = "t3",
                dateIso = "2026-12-10",
                monthKey = "2026-12",
                type = "HOUSE_DEPOSIT",
                categoryId = "house_fund",
                title = "Payday Set-Aside",
                amount = 800.0,
                accountId = "chk_1",
                updatedAt = 300L,
            ),
        )

        val report = CheckbookAndCashFlowEngine.buildRegisterReport(
            monthTransactions = txs,
            allEligibleTransactions = txs,
            eligibleAccounts = accounts,
            categories = SeedData.defaultCategories(),
        )

        assertEquals(5_000.0, report.currentCheckingBalance, 0.01)
        assertEquals(3_000.0, report.monthMoneyIn, 0.01)
        assertEquals(200.0, report.monthMoneyOut, 0.01)
        assertEquals(800.0, report.monthSetAsideForHome, 0.01)

        // Newest entry (t3: -$800) ends at live $5,000.00; before t3 was $5,800.00; before t2 (-$200) was $6,000.00
        assertEquals("t3", report.entries[0].transaction.id)
        assertEquals(5_000.0, report.entries[0].runningBalanceAfter, 0.01)
        assertEquals("t2", report.entries[1].transaction.id)
        assertEquals(5_800.0, report.entries[1].runningBalanceAfter, 0.01)
        assertEquals("1042", report.entries[1].checkNumber)
        assertEquals("Check #1042", report.entries[1].sourceBadge)
        assertEquals(6_000.0, report.entries[2].runningBalanceAfter, 0.01)

        assertEquals(1, report.topCategories.size)
        assertEquals(100, report.topCategories[0].sharePercent)
        assertEquals("Giant Food Stores", report.topMerchants[0].label)
    }

    @Test
    fun setAsideScheduler_schedulesNextPaydayAndWeeklyFridayCorrectly() {
        val sampleNow = LocalDateTime.of(2026, 12, 10, 10, 0) // Thursday Dec 10
        val nextPaydayMillis = SetAsideReminderScheduler.computeNextTriggerMillis(
            frequency = "PAYDAY",
            hourOfDay = 9,
            now = sampleNow,
        )
        val nextPaydayLdt = Instant.ofEpochMilli(nextPaydayMillis).atZone(ZoneId.systemDefault()).toLocalDateTime()
        assertEquals(15, nextPaydayLdt.dayOfMonth)
        assertEquals(9, nextPaydayLdt.hour)

        val nextFridayMillis = SetAsideReminderScheduler.computeNextTriggerMillis(
            frequency = "WEEKLY",
            hourOfDay = 12,
            now = sampleNow,
        )
        val nextFridayLdt = Instant.ofEpochMilli(nextFridayMillis).atZone(ZoneId.systemDefault()).toLocalDateTime()
        assertEquals(11, nextFridayLdt.dayOfMonth) // Friday Dec 11
        assertEquals(12, nextFridayLdt.hour)
        assertTrue(nextFridayMillis > 0L)
    }
}
