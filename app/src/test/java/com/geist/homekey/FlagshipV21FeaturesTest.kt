package com.geist.homekey

import com.geist.homekey.data.BudgetTransactionEntity
import com.geist.homekey.data.FinancialAccountEntity
import com.geist.homekey.data.SavedPropertyEntity
import com.geist.homekey.data.SeedData
import com.geist.homekey.domain.AiMoneyHomeCoachEngine
import com.geist.homekey.domain.CheckbookAndCashFlowEngine
import com.geist.homekey.domain.CoachFinancialContext
import com.geist.homekey.domain.DocumentOcrParser
import com.geist.homekey.domain.HomeBuyerPowerTools
import com.geist.homekey.domain.HomeKeyPowerPlusEngine
import com.geist.homekey.domain.HomeSavingsCalculator
import com.geist.homekey.domain.TourCheckStatus
import com.geist.homekey.domain.VirtualBucketsAllocation
import com.geist.homekey.domain.VirtualBucketsEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FlagshipV21FeaturesTest {

    @Test
    fun virtualBuckets_strictlyBoundedByRealDiamondCash_andFeedsHomeSaved() {
        val alloc = VirtualBucketsAllocation(
            homeDownPaymentDollars = 450.0,
            billsHoldbackDollars = 300.0,
            emergencyCushionDollars = 200.0,
        )
        val summary = VirtualBucketsEngine.evaluateBuckets(
            totalRealDiamondCash = 1_289.0,
            dedicatedHouseAccountCash = 0.0,
            allocation = alloc,
        )
        assertEquals(450.0, summary.earmarkedHomeDownPayment, 0.001)
        assertEquals(300.0, summary.earmarkedBillsHoldback, 0.001)
        assertEquals(200.0, summary.earmarkedEmergencyCushion, 0.001)
        assertEquals(339.0, summary.spendableUnallocatedCash, 0.001)
        assertEquals(450.0, summary.effectiveHouseSavedCash, 0.001)

        // Never invent artificial money if user enters more than real Diamond balance
        val overAllocated = VirtualBucketsEngine.evaluateBuckets(
            totalRealDiamondCash = 1_289.0,
            dedicatedHouseAccountCash = 0.0,
            allocation = VirtualBucketsAllocation(
                homeDownPaymentDollars = 1_100.0,
                billsHoldbackDollars = 500.0,
                emergencyCushionDollars = 400.0,
            ),
        )
        assertEquals(1_289.0, overAllocated.totalEarmarked, 0.001)
        assertEquals(1_100.0, overAllocated.earmarkedHomeDownPayment, 0.001)
        assertEquals(189.0, overAllocated.earmarkedBillsHoldback, 0.001)
        assertEquals(0.0, overAllocated.earmarkedEmergencyCushion, 0.001)
        assertEquals(0.0, overAllocated.spendableUnallocatedCash, 0.001)
    }

    @Test
    fun splitTransactionExact_preservesEveryCent_andProtectsPlaidSyncId() {
        val original = BudgetTransactionEntity(
            id = "tx_target_1",
            dateIso = "2026-12-24",
            monthKey = "2026-12",
            type = "EXPENSE",
            categoryId = "cat_groceries",
            title = "Target",
            amount = 140.01,
            accountId = "acct_diamond_chk",
            externalSyncId = "plaid_tx_abc123",
        )
        val split = VirtualBucketsEngine.splitTransactionExact(
            original = original,
            firstCategoryId = "cat_groceries",
            firstAmount = 95.34,
            firstTitle = "Target Groceries",
            secondCategoryId = "cat_shopping",
            secondTitle = "Target Home Goods",
        )
        assertNotNull(split)
        val (first, second) = split!!
        assertEquals(140.01, first.amount + second.amount, 0.0001)
        assertEquals(95.34, first.amount, 0.0001)
        assertEquals(44.67, second.amount, 0.0001)
        assertEquals("plaid_tx_abc123", first.externalSyncId)
        assertEquals("", second.externalSyncId)
        assertEquals("cat_shopping", second.categoryId)
    }

    @Test
    fun documentOcrParser_extractsReceiptMerchantDateAndFinalTotal() {
        val receiptText = """
            WEGMANS FOOD MARKETS
            123 MARKET ST
            12/24/2026  14:22
            ORGANIC MILK         5.49
            ROAST CHICKEN       12.99
            PRODUCE             21.35
            SUBTOTAL            39.83
            SALES TAX            2.39
            TOTAL              $42.22
            VISA DEBIT          42.22
        """.trimIndent()

        val parsed = DocumentOcrParser.parseReceiptText(receiptText)
        assertEquals("WEGMANS FOOD MARKETS", parsed.merchantName)
        assertEquals("2026-12-24", parsed.dateIso)
        assertEquals(42.22, parsed.totalAmount, 0.001)
        assertEquals(2.39, parsed.taxAmount ?: 0.0, 0.001)
    }

    @Test
    fun documentOcrParser_extractsLoanEstimateAndFlagsHighOriginationFees() {
        val leText = """
            Loan Estimate
            Lender: Horizon Retail Mortgage LLC
            Loan Amount $340,000
            Interest Rate 6.125%
            Monthly Principal & Interest $2,065.88
            Closing Cost Details
            A. Origination Charges $5,950
            B. Services You Cannot Shop For $1,420
            C. Services You Can Shop For $2,180
            J. TOTAL CLOSING COSTS $13,450
            Lender Credits $500
            Estimated Cash to Close $81,450
        """.trimIndent()

        val parsed = DocumentOcrParser.parseLoanEstimateText(leText)
        assertEquals("Horizon Retail Mortgage LLC", parsed.lenderName)
        assertEquals(340_000.0, parsed.loanAmount ?: 0.0, 0.5)
        assertEquals(6.125, parsed.interestRatePercent ?: 0.0, 0.001)
        assertEquals(2_065.88, parsed.monthlyPrincipalAndInterest ?: 0.0, 0.01)
        assertEquals(5_950.0, parsed.originationChargesDollars ?: 0.0, 0.5)
        assertEquals(500.0, parsed.lenderCreditsDollars, 0.5)
        assertNotNull(parsed.junkFeeFlagMessage)
        assertTrue(parsed.junkFeeFlagMessage!!.contains("High Origination Alert"))
    }

    @Test
    fun aiCoach_answersGroundedInRealDiamondData_andCustomHomePrice() {
        val diamondChecking = FinancialAccountEntity(
            id = "acct_diamond_1",
            institutionName = "Diamond Credit Union",
            accountName = "Diamond Checking",
            maskLast4 = "4412",
            accountType = "CHECKING",
            currentBalance = 1_289.0,
            includeInBudgetAndCash = true,
        )
        val scope = HomeBuyerPowerTools.evaluateDiamondScope(listOf(diamondChecking), diamondOnlyMode = true)
        val vb = VirtualBucketsEngine.evaluateBuckets(
            totalRealDiamondCash = scope.eligibleDiamondCashTotal,
            dedicatedHouseAccountCash = scope.eligibleDiamondHouseCash,
            allocation = VirtualBucketsAllocation(homeDownPaymentDollars = 500.0),
        )
        val goal = SeedData.zeroSlateHouseGoal().copy(currentSavedAmount = vb.effectiveHouseSavedCash)
        val categories = SeedData.defaultCategories()
        val txs = listOf(
            BudgetTransactionEntity(
                id = "tx_1",
                dateIso = "2026-12-20",
                monthKey = "2026-12",
                type = "EXPENSE",
                categoryId = "cat_groceries",
                title = "Giant Food",
                amount = 124.50,
                accountId = diamondChecking.id,
            )
        )
        val checkbook = CheckbookAndCashFlowEngine.buildRegisterReport(txs, txs, scope.eligibleAccounts, categories)
        val safeTransfer = HomeKeyPowerPlusEngine.computeSafeHouseTransfer(scope.eligibleAccounts, emptyList())
        val cash = HomeSavingsCalculator.computeCashToClose(goal)
        val timeline = HomeSavingsCalculator.projectSavingsTimeline(goal.currentSavedAmount, cash.totalCashNeeded, 500.0, 4.35)
        val mortgage = HomeSavingsCalculator.computeMortgageAndAffordability(goal)

        val ctx = CoachFinancialContext(
            selectedMonthKey = "2026-12",
            houseGoal = goal,
            diamondScope = scope,
            virtualBuckets = vb,
            checkbookReport = checkbook,
            safeTransferPlan = safeTransfer,
            categories = categories,
            monthTransactions = txs,
            allTransactionsCount = txs.size,
            recurringBills = emptyList(),
            detectedRecurringBills = emptyList(),
            priceHikes = emptyList(),
            cashToClose = cash,
            timeline = timeline,
            mortgageBreakdown = mortgage,
        )

        val priceReply = AiMoneyHomeCoachEngine.answerLocally("Can I afford a $375k home?", ctx)
        assertTrue(priceReply.contains("$375,000"))
        assertTrue(priceReply.contains("$500"))

        val spendReply = AiMoneyHomeCoachEngine.answerLocally("Where did my money go this month?", ctx)
        assertTrue(spendReply.contains("Groceries"))
        assertTrue(spendReply.contains("Giant Food"))
    }

    @Test
    fun homeTourScorecard_addsEstimatedRepairsIntoCashToClose() {
        val goal = SeedData.zeroSlateHouseGoal().copy(
            downPaymentPercent = 20.0,
            closingCostPercent = 3.5,
            moveInReserveAmount = 5_000.0,
        )
        val checklistCsv = HomeBuyerPowerTools.serializeTourChecklist(
            mapOf(
                "roof" to TourCheckStatus.NEEDS_REPAIR,
                "hvac" to TourCheckStatus.PASS,
                "electrical" to TourCheckStatus.PASS,
            )
        )
        val prop = SavedPropertyEntity(
            id = "prop_tour_1",
            address = "55 Maple Ave, Pottstown, PA",
            askingPrice = 300_000.0,
            tourChecklistCsv = checklistCsv,
            estimatedRepairCost = 12_000.0,
        )

        val eval = HomeBuyerPowerTools.evaluateSavedProperties(
            properties = listOf(prop),
            goal = goal,
            diamondHouseCash = 10_000.0,
            effectiveGrossMonthlyIncome = 10_000.0,
            effectiveMonthlyDebts = 200.0,
            effectiveMonthlyHouseSavings = 1_200.0,
        ).single()

        // 20% down ($60,000) + 3.5% closing ($10,500) + $5,000 reserve + $12,000 tour repairs = $87,500
        assertEquals(87_500.0, eval.cashToCloseNeeded, 0.5)
        assertEquals(12_000.0, eval.estimatedRepairCost, 0.01)
        assertEquals(2, eval.tourPassCount)
        assertEquals(1, eval.tourFlagCount)
    }
}
