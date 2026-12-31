package com.geist.homekey

import com.geist.homekey.data.BudgetTransactionEntity
import com.geist.homekey.data.FinancialAccountEntity
import com.geist.homekey.data.SeedData
import com.geist.homekey.domain.AnnualFeeCardAuditInput
import com.geist.homekey.domain.FlagshipV53Engine
import com.geist.homekey.domain.FlagshipV55Engine
import com.geist.homekey.domain.PromoAprCliffRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class Season2Wave2DebtKillMasteryV55Test {

    private fun multiDebtLiveAccounts(): List<FinancialAccountEntity> = listOf(
        FinancialAccountEntity(
            id = "acct_diamond_chk_real",
            institutionName = "Diamond Credit Union",
            accountName = "Diamond Everyday Checking",
            accountType = "CHECKING",
            currentBalance = 4_200.0,
            includeInBudgetAndCash = true,
            connectionSource = "PLAID",
            lastSyncedLabel = "Live Plaid",
        ),
        FinancialAccountEntity(
            id = "acct_diamond_hysa_real",
            institutionName = "Diamond Credit Union",
            accountName = "Diamond House HYSA",
            accountType = "HOUSE_HYSA",
            currentBalance = 5_000.0,
            aprPercent = 4.35,
            includeInHouseFund = true,
            includeInBudgetAndCash = true,
            connectionSource = "PLAID",
            lastSyncedLabel = "Live Plaid",
        ),
        FinancialAccountEntity(
            id = "acct_diamond_high_apr_real",
            institutionName = "Diamond Credit Union",
            accountName = "Diamond Rewards Visa",
            accountType = "CREDIT_CARD",
            currentBalance = 4_800.0,
            aprPercent = 24.99,
            minimumMonthlyPayment = 145.0,
            includeInBudgetAndCash = true,
            connectionSource = "PLAID",
            lastSyncedLabel = "Live Plaid",
        ),
        FinancialAccountEntity(
            id = "acct_diamond_auto_real",
            institutionName = "Diamond Credit Union",
            accountName = "Diamond Auto Loan",
            accountType = "LOAN",
            currentBalance = 3_200.0,
            aprPercent = 5.49,
            minimumMonthlyPayment = 210.0,
            includeInBudgetAndCash = true,
            connectionSource = "PLAID",
            lastSyncedLabel = "Live Plaid",
        ),
    )

    private fun samplePaycheckTxs(): List<BudgetTransactionEntity> = listOf(
        BudgetTransactionEntity(
            id = "pay_1",
            dateIso = "2026-12-04",
            monthKey = "2026-12",
            type = "INCOME",
            categoryId = "income",
            title = "Payroll Direct Dep",
            amount = 2_850.0,
            accountId = "acct_diamond_chk_real",
        ),
        BudgetTransactionEntity(
            id = "pay_2",
            dateIso = "2026-12-18",
            monthKey = "2026-12",
            type = "INCOME",
            categoryId = "income",
            title = "Payroll Direct Dep",
            amount = 2_850.0,
            accountId = "acct_diamond_chk_real",
        ),
    )

    @Test
    fun `0-percent Balance Transfer Break-Even recommends TRANSFER_WINS on 24_99 APR card and LOW_APR_SKIP on 5_49 loan`() {
        val today = LocalDate.of(2026, 12, 20)
        val accounts = multiDebtLiveAccounts()
        val txs = samplePaycheckTxs()
        val threeAcct = FlagshipV53Engine.evaluateThreeAccountSmartBudgetAndTransfers(
            eligibleAccounts = accounts,
            recurringBills = emptyList(),
            detectedRecurringBills = emptyList(),
            monthTransactions = txs,
            allEligibleTransactions = txs,
            categories = SeedData.defaultCategories(),
            goal = SeedData.zeroSlateHouseGoal().copy(currentMonthlyRent = 1_500.0),
            selectedMonthKey = "2026-12",
            today = today,
        )

        val report = FlagshipV55Engine.evaluateBalanceTransferBreakEven(
            threeAcctReport = threeAcct,
            transferFeePercentRaw = 3.0,
            promoMonthsRaw = 18,
        )

        assertTrue(report.hasActiveDebts)
        assertEquals(2, report.rows.size)

        val highAprRow = report.rows.first { it.accountId == "acct_diamond_high_apr_real" }
        assertEquals(144.0, highAprRow.upfrontTransferFeeDollars, 0.01)
        assertEquals("TRANSFER_WINS", highAprRow.verdictCode)
        assertTrue(highAprRow.netSavingsWithBalanceTransferDollars > 100.0)
        assertTrue(highAprRow.breakEvenMonths in 1..3)

        val lowAprRow = report.rows.first { it.accountId == "acct_diamond_auto_real" }
        assertEquals("LOW_APR_SKIP", lowAprRow.verdictCode)
        assertTrue(report.mortgageUnderwritingGuardNote.contains("90–120 days"))
    }

    @Test
    fun `Promo-APR Cliff Shield enforces 30-day early safe-zero schedule and computes Day-1 retroactive penalty`() {
        val today = LocalDate.of(2026, 12, 20)
        val rawJson = FlagshipV55Engine.serializePromoCliffRecords(
            listOf(
                PromoAprCliffRecord(
                    id = "cliff_critical",
                    title = "Store Appliance Promo",
                    currentBalanceDollars = 600.0,
                    originalPromoPurchaseDollars = 2_400.0,
                    expirationDateIso = "2027-01-15",
                    deferredRetroactiveAprPercent = 29.99,
                    isDeferredRetroactiveInterest = true,
                ),
                PromoAprCliffRecord(
                    id = "cliff_safe",
                    title = "0% Intro Balance Card",
                    currentBalanceDollars = 1_800.0,
                    originalPromoPurchaseDollars = 1_800.0,
                    expirationDateIso = "2027-07-20",
                    deferredRetroactiveAprPercent = 24.99,
                    isDeferredRetroactiveInterest = false,
                ),
            )
        )

        val report = FlagshipV55Engine.evaluatePromoAprCliffShield(rawJson, today)
        assertEquals(2, report.rows.size)
        assertEquals(2_400.0, report.totalPromoBalanceAtRiskDollars, 0.01)
        assertEquals(1, report.urgentCount)

        val critical = report.rows.first()
        assertEquals("cliff_critical", critical.record.id)
        assertEquals("CRITICAL_30D", critical.urgencyCode)
        assertEquals("2026-12-16", critical.safeZeroTargetDateIso)
        // Retroactive penalty on Day-1 $2,400 purchase at 29.99% = $719.76
        assertEquals(719.76, critical.estimatedRetroactiveInterestPenaltyDollars, 0.01)

        val safePace = report.rows[1]
        assertEquals("SAFE_PACE", safePace.urgencyCode)
        assertEquals("2027-06-20", safePace.safeZeroTargetDateIso)
        assertTrue(safePace.requiredMonthlyPaymentForSafeZeroDollars > 0.0)
    }

    @Test
    fun `Per-Diem Interest Burn Ticker and Micro-Payment Meter compute daily burn and positive lifetime interest saved`() {
        val today = LocalDate.of(2026, 12, 20)
        val threeAcct = FlagshipV53Engine.evaluateThreeAccountSmartBudgetAndTransfers(
            eligibleAccounts = multiDebtLiveAccounts(),
            recurringBills = emptyList(),
            detectedRecurringBills = emptyList(),
            monthTransactions = samplePaycheckTxs(),
            allEligibleTransactions = samplePaycheckTxs(),
            categories = SeedData.defaultCategories(),
            goal = SeedData.zeroSlateHouseGoal().copy(currentMonthlyRent = 1_500.0),
            selectedMonthKey = "2026-12",
            today = today,
        )

        val report = FlagshipV55Engine.evaluatePerDiemInterestAndMicroPay(
            threeAcctReport = threeAcct,
            microPaymentCandidateRaw = 100.0,
        )

        assertTrue(report.hasActiveDebts)
        // $4,800 * 24.99% = $1,199.52/yr + $3,200 * 5.49% = $175.68/yr -> $1,375.20/yr -> $3.77/day
        assertEquals(1_375.20, report.totalAnnualInterestRunRateDollars, 0.02)
        assertEquals(3.77, report.totalDailyInterestBurnDollars, 0.02)
        assertEquals(25.0, report.annualInterestKilledPerMicroPayDollars, 0.05)
        assertTrue(report.lifetimePayoffInterestSavedByOneMicroPayDollars > 0.0)
        assertTrue(report.daysOfInterestBurnEliminatedPerYear > 5.0)
    }

    @Test
    fun `Debt Rollover Cascade rolls Debt 1 freed minimum into Debt 2 and 100-percent into Savings and PA House HYSA`() {
        val today = LocalDate.of(2026, 12, 20)
        val threeAcct = FlagshipV53Engine.evaluateThreeAccountSmartBudgetAndTransfers(
            eligibleAccounts = multiDebtLiveAccounts(),
            recurringBills = emptyList(),
            detectedRecurringBills = emptyList(),
            monthTransactions = samplePaycheckTxs(),
            allEligibleTransactions = samplePaycheckTxs(),
            categories = SeedData.defaultCategories(),
            goal = SeedData.zeroSlateHouseGoal().copy(currentMonthlyRent = 1_500.0),
            selectedMonthKey = "2026-12",
            today = today,
        )

        val cascade = FlagshipV55Engine.evaluateDebtRolloverCascade(threeAcct, today)
        assertTrue(cascade.hasActiveDebts)
        assertEquals(3, cascade.stages.size)

        val stage1 = cascade.stages[0]
        val stage2 = cascade.stages[1]
        val stage3 = cascade.stages[2]

        assertEquals("DEBT_PAYOFF", stage1.stageType)
        assertEquals(0.0, stage1.rolledInFromPriorDebtsDollars, 0.01)

        assertEquals("DEBT_PAYOFF", stage2.stageType)
        assertEquals(145.0, stage2.rolledInFromPriorDebtsDollars, 0.01)

        assertEquals("HOUSE_VAULT_ROLLOVER", stage3.stageType)
        assertEquals(
            cascade.baseMonthlySavingsBeforeDebtFreeDollars + cascade.lockedMonthlyDebtAttackBudgetDollars,
            cascade.postDebtFreeTotalMonthlyHouseAndSavingsDollars,
            0.02,
        )
        assertTrue(cascade.annualExtraWealthUnlockedAfterDebtFreeDollars > 4_000.0)
    }

    @Test
    fun `Annual-Fee Card ROI Grader and Trailing-12-Month Fee Leakage Detector flag downgrade and refundable waivers`() {
        val today = LocalDate.of(2026, 12, 20)
        val accounts = multiDebtLiveAccounts()
        val rawAudits = FlagshipV55Engine.serializeAnnualFeeAudits(
            listOf(
                AnnualFeeCardAuditInput(
                    id = "card_high_roi",
                    cardName = "Everyday Groceries Plus",
                    linkedAccountId = "acct_diamond_high_apr_real",
                    annualFeeDollars = 95.0,
                    avgRewardsRatePercent = 3.0,
                    annualCreditsActuallyUsedDollars = 50.0,
                ),
                AnnualFeeCardAuditInput(
                    id = "card_fee_drain",
                    cardName = "Unused Luxury Lounge Card",
                    linkedAccountId = "acct_diamond_auto_real",
                    annualFeeDollars = 550.0,
                    avgRewardsRatePercent = 1.5,
                    annualCreditsActuallyUsedDollars = 0.0,
                ),
            )
        )

        val txs = samplePaycheckTxs() + listOf(
            BudgetTransactionEntity(
                id = "tx_groceries_card",
                dateIso = "2026-12-10",
                monthKey = "2026-12",
                type = "EXPENSE",
                categoryId = "cat_groceries",
                title = "Wegmans Groceries",
                amount = 900.0, // annualized = $10,800/yr * 3% = $324 + $50 credit - $95 fee = +$279 (A+)
                accountId = "acct_diamond_high_apr_real",
            ),
            BudgetTransactionEntity(
                id = "tx_unused_card_small",
                dateIso = "2026-12-11",
                monthKey = "2026-12",
                type = "EXPENSE",
                categoryId = "cat_dining",
                title = "Airport Coffee",
                amount = 20.0, // annualized = $240/yr * 1.5% = $3.60 - $550 fee = -$546.40 (D_DOWNGRADE)
                accountId = "acct_diamond_auto_real",
            ),
            BudgetTransactionEntity(
                id = "tx_late_fee",
                dateIso = "2026-12-05",
                monthKey = "2026-12",
                type = "EXPENSE",
                categoryId = "cat_debt",
                title = "Credit Card Late Payment Fee",
                amount = 39.0,
                accountId = "acct_diamond_high_apr_real",
            ),
            BudgetTransactionEntity(
                id = "tx_interest_charge",
                dateIso = "2026-11-28",
                monthKey = "2026-11",
                type = "EXPENSE",
                categoryId = "cat_debt",
                title = "Purchase Interest Charge",
                amount = 64.50,
                accountId = "acct_diamond_high_apr_real",
            ),
            BudgetTransactionEntity(
                id = "tx_atm_fee",
                dateIso = "2026-10-14",
                monthKey = "2026-10",
                type = "EXPENSE",
                categoryId = "cat_misc",
                title = "Non-Network ATM Fee",
                amount = 3.50,
                accountId = "acct_diamond_chk_real",
            ),
            // Sample transaction MUST be ignored when real accounts exist
            BudgetTransactionEntity(
                id = "tx_sample_ignored",
                dateIso = "2026-12-01",
                monthKey = "2026-12",
                type = "EXPENSE",
                categoryId = "cat_misc",
                title = "Sample Overdraft Fee",
                amount = 999.0,
                accountId = "acct_checking_sample",
            ),
        )

        val threeAcct = FlagshipV53Engine.evaluateThreeAccountSmartBudgetAndTransfers(
            eligibleAccounts = accounts,
            recurringBills = emptyList(),
            detectedRecurringBills = emptyList(),
            monthTransactions = txs.filter { it.monthKey == "2026-12" && !it.accountId.endsWith("_sample") },
            allEligibleTransactions = txs,
            categories = SeedData.defaultCategories(),
            goal = SeedData.zeroSlateHouseGoal(),
            selectedMonthKey = "2026-12",
            today = today,
        )

        val bundle = FlagshipV55Engine.evaluateWave2DebtKillMastery(
            threeAcctReport = threeAcct,
            eligibleAccounts = accounts,
            allEligibleTransactions = txs,
            categories = SeedData.defaultCategories(),
            rawAnnualFeeAuditsJson = rawAudits,
            today = today,
        )

        val roiRows = bundle.annualFeeRoiReport.rows
        assertEquals(2, roiRows.size)
        assertEquals("A+", roiRows.first { it.input.id == "card_high_roi" }.grade)
        val downgradeCard = roiRows.first { it.input.id == "card_fee_drain" }
        assertEquals("D_DOWNGRADE", downgradeCard.grade)
        assertTrue(downgradeCard.ficoSafeRecommendation.contains("do NOT close the line"))
        assertEquals(1, bundle.annualFeeRoiReport.downgradeCandidatesCount)

        val leakage = bundle.feeLeakageReport
        assertEquals(3, leakage.trailing12MonthsItems.size)
        assertEquals(64.50, leakage.postedInterestChargesDollars, 0.01)
        assertEquals(39.00, leakage.lateAndOverdraftFeesDollars, 0.01)
        assertEquals(3.50, leakage.atmAndServiceFeesDollars, 0.01)
        assertEquals(107.00, leakage.totalTrailing12MonthLeakageDollars, 0.01)
        // Late fee ($39) + Interest charge ($64.50) are courtesy waiver candidates; out-of-network ATM ($3.50) is not
        assertEquals(103.50, leakage.refundableWaiverCandidatesDollars, 0.01)
        assertTrue(leakage.courtesyWaiverCallScript.contains("Credit Card Late Payment Fee"))
    }
}
