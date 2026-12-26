package com.geist.homekey

import com.geist.homekey.data.BudgetTransactionEntity
import com.geist.homekey.data.FinancialAccountEntity
import com.geist.homekey.data.HouseDepositEntity
import com.geist.homekey.data.RecurringBillEntity
import com.geist.homekey.data.SeedData
import com.geist.homekey.domain.FlagshipV44Engine
import com.geist.homekey.domain.HomeSavingsCalculator
import com.geist.homekey.domain.PendingRefundItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class FlagshipV44FeaturesTest {

    @Test
    fun pendingFloatShield_subtractsUnclearedChecksAndHolds_andFlagsBelow250Buffer() {
        val diamondChecking = FinancialAccountEntity(
            id = "acct_chk",
            institutionName = "Diamond Credit Union",
            accountName = "Diamond Free Checking",
            accountType = "CHECKING",
            currentBalance = 1_200.0,
        )

        // Zero uncleared -> full $1,200 settled
        val settled = FlagshipV44Engine.evaluatePendingFloatShield(
            eligibleAccounts = listOf(diamondChecking),
            allEligibleTransactions = emptyList(),
            today = LocalDate.of(2026, 12, 20),
        )
        assertTrue(settled.hasLinkedChecking)
        assertEquals(0.0, settled.unclearedOutflowTotal, 0.01)
        assertEquals(1_200.0, settled.trueAvailableCheckingAfterFloat, 0.01)
        assertFalse(settled.breaks250SafetyCushion)

        // Uncleared Check #1048 ($850) + Pending Card Hold ($175) = $1,025 float -> $175 true available (< $250!)
        val txs = listOf(
            BudgetTransactionEntity(
                id = "tx_chk_1048",
                dateIso = "2026-12-14",
                monthKey = "2026-12",
                type = "EXPENSE",
                categoryId = "cat_utilities",
                title = "Check #1048 Township Sewer",
                amount = 850.0,
                accountId = "acct_chk",
                isCleared = false,
            ),
            BudgetTransactionEntity(
                id = "tx_hold_1",
                dateIso = "2026-12-19",
                monthKey = "2026-12",
                type = "EXPENSE",
                categoryId = "cat_groceries",
                title = "Giant Food Stores Pending",
                amount = 175.0,
                accountId = "acct_chk",
                isCleared = false,
            ),
        )
        val report = FlagshipV44Engine.evaluatePendingFloatShield(
            eligibleAccounts = listOf(diamondChecking),
            allEligibleTransactions = txs,
            today = LocalDate.of(2026, 12, 20),
        )
        assertEquals(1_025.0, report.unclearedOutflowTotal, 0.01)
        assertEquals(175.0, report.trueAvailableCheckingAfterFloat, 0.01)
        assertEquals(1, report.unclearedCheckCount)
        assertEquals(1, report.pendingHoldCount)
        assertEquals(6, report.oldestPendingDays)
        assertTrue(report.breaks250SafetyCushion)
        assertEquals("1048", report.unclearedItems.first().checkNumber)
    }

    @Test
    fun payPeriodEnvelopeSlicer_detectsBiweeklyPaydayFromRealIncome_andSlicesRemainingEnvelopes() {
        val goal = SeedData.zeroSlateHouseGoal().copy(
            monthlyNetTakeHome = 5_000.0,
            plannedMonthlyContribution = 1_200.0,
            currentMonthlyRent = 1_500.0,
        )
        val cats = SeedData.defaultCategories()
        val paydays = listOf(
            BudgetTransactionEntity(
                id = "pay_1",
                dateIso = "2026-11-20",
                monthKey = "2026-11",
                type = "INCOME",
                categoryId = "income",
                title = "Diamond Direct Deposit Payroll",
                amount = 2_500.0,
            ),
            BudgetTransactionEntity(
                id = "pay_2",
                dateIso = "2026-12-04",
                monthKey = "2026-12",
                type = "INCOME",
                categoryId = "income",
                title = "Diamond Direct Deposit Payroll",
                amount = 2_500.0,
            ),
        )
        val today = LocalDate.of(2026, 12, 11) // Next biweekly payday = 2026-12-18 (7 days away!)
        val budgetSummary = HomeSavingsCalculator.computeMonthlyBudgetSummary(
            monthKey = "2026-12",
            goal = goal,
            categories = cats,
            monthTransactions = paydays.filter { it.monthKey == "2026-12" },
            today = today,
        )

        val slicer = FlagshipV44Engine.evaluatePayPeriodEnvelopeSlicer(
            monthlyBudget = budgetSummary,
            allEligibleTransactions = paydays,
            today = today,
        )
        assertEquals("2026-12-18", slicer.nextPaydayDateIso)
        assertEquals(7, slicer.daysUntilNextPayday)
        assertTrue(slicer.totalSafeToSpendUntilNextPayday > 0.0)
        assertTrue(slicer.totalSafeToSpendUntilNextPayday < budgetSummary.safeToSpendRemaining)
        assertTrue(slicer.categorySlices.isNotEmpty())
    }

    @Test
    fun recurringBillAutoMatcher_pairsPostedCharges_andDetectsPriceVarianceSpikes() {
        val bills = listOf(
            RecurringBillEntity(
                id = "bill_elec",
                title = "PECO Electric",
                categoryId = "cat_utilities",
                amount = 135.0,
                dueDayOfMonth = 14,
                lastPaidMonthKey = "",
            ),
            RecurringBillEntity(
                id = "bill_fios",
                title = "Verizon Fios",
                categoryId = "cat_utilities",
                amount = 79.99,
                dueDayOfMonth = 24,
                lastPaidMonthKey = "",
            ),
        )
        val monthTxs = listOf(
            BudgetTransactionEntity(
                id = "tx_peco",
                dateIso = "2026-12-14",
                monthKey = "2026-12",
                type = "EXPENSE",
                categoryId = "cat_utilities",
                title = "PECO ELECTRIC AUTOPAY",
                amount = 168.50, // +$33.50 spike (> 12% and > $10)
            ),
        )

        val report = FlagshipV44Engine.evaluateRecurringBillAutoMatcher(
            selectedMonthKey = "2026-12",
            recurringBills = bills,
            monthTransactions = monthTxs,
        )
        assertEquals(1, report.matchedBills.size)
        assertEquals(1, report.autoMarkableCount)
        assertEquals(1, report.spikeCount)
        assertEquals(33.50, report.matchedBills.first().varianceDollars, 0.01)
        assertTrue(report.matchedBills.first().isVarianceSpike)
        assertEquals(1, report.unmatchedBillsStillDue.size)
        assertEquals(79.99, report.totalRemainingUnpaidBillsDollars, 0.01)
    }

    @Test
    fun smartRefundTracker_roundTripsJson_flags14DayOverdue_andDetectsIncomingCredit() {
        // Starts 100% empty on blank JSON (zero artificial data)
        assertTrue(FlagshipV44Engine.parsePendingRefunds("[]").isEmpty())

        val items = listOf(
            PendingRefundItem(
                id = "ref_1",
                title = "Home Depot Tool Return",
                expectedAmount = 124.50,
                taggedDateIso = "2026-12-01",
                kind = "STORE_RETURN",
                status = "AWAITING",
            ),
            PendingRefundItem(
                id = "ref_2",
                title = "Work Mileage Reimbursement",
                expectedAmount = 88.00,
                taggedDateIso = "2026-12-18",
                kind = "WORK_REIMBURSEMENT",
                status = "AWAITING",
            ),
        )
        val raw = FlagshipV44Engine.serializePendingRefunds(items)
        val reparsed = FlagshipV44Engine.parsePendingRefunds(raw)
        assertEquals(2, reparsed.size)

        val txs = listOf(
            BudgetTransactionEntity(
                id = "tx_hd_credit",
                dateIso = "2026-12-19",
                monthKey = "2026-12",
                type = "INCOME",
                categoryId = "income",
                title = "HOME DEPOT REFUND CREDIT",
                amount = 124.50,
            )
        )
        val report = FlagshipV44Engine.evaluateSmartRefundTracker(
            items = reparsed,
            allEligibleTransactions = txs,
            rawMonthSpentDollars = 1_400.0,
            today = LocalDate.of(2026, 12, 20),
        )
        assertEquals(2, report.awaitingCount)
        assertEquals(1, report.overdue14dCount)
        assertEquals(212.50, report.totalAwaitingRefundDollars, 0.01)
        assertEquals(1_187.50, report.adjustedMonthSpendAfterExpectedRefunds, 0.01)
        val hdRow = report.rows.first { it.item.id == "ref_1" }
        assertTrue(hdRow.isOverdue14Days)
        assertNotNull(hdRow.detectedMatchingCreditTitle)
    }

    @Test
    fun hysaDailyInterestMeter_returnsZeroWhenNoHouseCash_andComputesDailyYieldFromDiamondHysa() {
        val goal = SeedData.zeroSlateHouseGoal().copy(
            plannedMonthlyContribution = 1_200.0,
            hysaApyPercent = 4.35,
        )

        val zeroReport = FlagshipV44Engine.evaluateHysaDailyInterestMeter(
            verifiedDiamondHouseCash = 0.0,
            eligibleAccounts = emptyList(),
            houseDeposits = emptyList(),
            allEligibleTransactions = emptyList(),
            goal = goal,
            today = LocalDate.of(2026, 12, 15),
        )
        assertEquals(0.0, zeroReport.dailyInterestAccrualDollars, 0.001)
        assertEquals(0.0, zeroReport.projectedAnnualPassiveYield, 0.001)

        val hysaAcct = FinancialAccountEntity(
            id = "acct_hysa",
            institutionName = "Diamond Credit Union",
            accountName = "Diamond High-Yield Savings",
            accountType = "HOUSE_HYSA",
            currentBalance = 36_500.0,
            aprPercent = 4.50,
            includeInHouseFund = true,
        )
        val deposits = listOf(
            HouseDepositEntity(
                id = "dep_div",
                dateIso = "2026-11-30",
                sourceType = "HYSA_INTEREST",
                title = "Monthly Dividend Credit",
                amount = 132.40,
            )
        )
        val activeReport = FlagshipV44Engine.evaluateHysaDailyInterestMeter(
            verifiedDiamondHouseCash = 36_500.0,
            eligibleAccounts = listOf(hysaAcct),
            houseDeposits = deposits,
            allEligibleTransactions = emptyList(),
            goal = goal,
            today = LocalDate.of(2026, 12, 15),
        )
        assertEquals(4.50, activeReport.effectiveApyPercent, 0.01)
        assertTrue(activeReport.dailyInterestAccrualDollars in 4.30..4.60)
        assertEquals(1_642.50, activeReport.projectedAnnualPassiveYield, 0.01)
        assertEquals(132.40, activeReport.postedInterestCreditsYtd, 0.01)
        assertTrue(activeReport.passiveShareOfMonthlyGoalPercent > 10.0)
    }
}
