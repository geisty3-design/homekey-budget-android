package com.geist.homekey

import com.geist.homekey.data.BudgetTransactionEntity
import com.geist.homekey.data.HouseDepositEntity
import com.geist.homekey.data.RecurringBillEntity
import com.geist.homekey.data.SeedData
import com.geist.homekey.domain.FlagshipV47Engine
import com.geist.homekey.domain.InstallmentPlanItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class FlagshipV47FeaturesTest {

    @Test
    fun receiptSplitter_splitsBigBoxItemsAcrossGroceriesHouseholdDiningAndShopping_andAllocatesTax() {
        val rawOcr = """
            COSTCO WHOLESALE #0319
            KIRKLAND ORGANIC MILK        7.49
            ORGANIC BANANAS              2.99
            BOUNTY PAPER TOWELS         21.99
            TIDE LIQUID DETERGENT       19.49
            LEGO STAR WARS SET          44.99
            FOOD COURT PIZZA SLICE       1.99
            SUBTOTAL                    98.94
            PA SALES TAX                 3.84
            TOTAL                      102.78
        """.trimIndent()

        val plan = FlagshipV47Engine.parseAndSplitReceiptItems(
            merchantName = "Costco",
            rawReceiptText = rawOcr,
            overrideGrandTotal = 102.78,
        )

        assertEquals(6, plan.parsedLineItems.size)
        assertEquals(98.94, plan.itemsSubtotalDollars, 0.01)
        assertEquals(102.78, plan.finalGrandTotalDollars, 0.01)
        assertEquals(4, plan.categorySplits.size)

        val splitIds = plan.categorySplits.map { it.categoryId }.toSet()
        assertTrue("cat_groceries" in splitIds)
        assertTrue("cat_utilities" in splitIds)
        assertTrue("cat_shopping" in splitIds)
        assertTrue("cat_dining" in splitIds)
        assertEquals(102.78, plan.categorySplits.sumOf { it.allocatedTotalWithTaxDollars }, 0.05)
    }

    @Test
    fun seasonalCurvePredictor_requires2MonthsHistory_andPredictsWinterUtilityUptick() {
        val cats = SeedData.defaultCategories()
        val empty = FlagshipV47Engine.evaluateSeasonalCategoryCurvePredictor(
            allEligibleTransactions = emptyList(),
            categories = cats,
            today = LocalDate.of(2026, 11, 25),
        )
        assertFalse(empty.hasMultiMonthHistory)

        // Real multi-month history: Jan winter utilities $320 vs Sep/Oct/Nov shoulder utilities $150 -> Dec winter forecast jumps!
        val txs = listOf(
            BudgetTransactionEntity("t1", "2026-01-15", "2026-01", "EXPENSE", "cat_utilities", "PECO Winter Heat", 320.0),
            BudgetTransactionEntity("t2", "2026-09-15", "2026-09", "EXPENSE", "cat_utilities", "PECO Fall", 150.0),
            BudgetTransactionEntity("t3", "2026-10-15", "2026-10", "EXPENSE", "cat_utilities", "PECO Fall", 145.0),
            BudgetTransactionEntity("t4", "2026-11-15", "2026-11", "EXPENSE", "cat_utilities", "PECO Fall", 155.0),
        )
        val report = FlagshipV47Engine.evaluateSeasonalCategoryCurvePredictor(
            allEligibleTransactions = txs,
            categories = cats,
            today = LocalDate.of(2026, 11, 25), // Next month = 2026-12 (WINTER!)
        )
        assertTrue(report.hasMultiMonthHistory)
        assertEquals("2026-12", report.nextMonthKey)
        val utilRow = report.rows.first { it.categoryId == "cat_utilities" }
        assertEquals(320.0, utilRow.predictedNextMonthDollars, 0.01)
        assertTrue(utilRow.predictedSwingVsTrailingDollars > 150.0)
    }

    @Test
    fun organizationMergeStudio_clustersMessyVariants_andAppliesRetroactiveHistoryCleanup() {
        val messyTxs = listOf(
            BudgetTransactionEntity("w1", "2026-12-01", "2026-12", "EXPENSE", "cat_dining", "WAWA #0842 POS DEBIT", 11.40),
            BudgetTransactionEntity("w2", "2026-12-08", "2026-12", "EXPENSE", "cat_shopping", "TST* WAWA 0411", 18.20),
            BudgetTransactionEntity("g1", "2026-12-10", "2026-12", "EXPENSE", "cat_groceries", "Giant Food", 92.00),
        )

        val studio = FlagshipV47Engine.evaluateOrganizationMergeCandidates(
            allEligibleTransactions = messyTxs,
            existingRules = emptyList(),
        )
        assertEquals(1, studio.multiVariantClusterCount)
        assertEquals(2, studio.clusters.first().matchingTransactionCount)

        val cleaned = FlagshipV47Engine.applyRetroactiveMergeToTransactions(
            allTransactions = messyTxs,
            matchSubstring = "wawa",
            cleanOrganizationName = "Wawa",
            targetCategoryId = "cat_transit",
        )
        assertEquals(2, cleaned.size)
        assertTrue(cleaned.all { it.title == "Wawa" && it.categoryId == "cat_transit" })
    }

    @Test
    fun annualSubsAndCostPerUseGrader_detectsAnnualRenewals_andGradesRarelyUsedAsCutCandidate() {
        val txs = listOf(
            BudgetTransactionEntity("p1", "2026-08-12", "2026-08", "EXPENSE", "cat_subscriptions", "AMAZON PRIME ANNUAL", 139.00),
        )
        val bills = listOf(
            RecurringBillEntity("b_gym", "Luxury Box Gym", "cat_fun", 59.00, 10),
        )
        val freqJson = FlagshipV47Engine.serializeUsageFrequencyMap(
            mapOf(
                "annual_amazon prime" to "DAILY",
                "bill_b_gym" to "RARELY",
            )
        )

        val report = FlagshipV47Engine.evaluateAnnualSubsAndCostPerUseGrader(
            allEligibleTransactions = txs,
            recurringBills = bills,
            usageFrequencyJson = freqJson,
        )
        assertEquals(1, report.annualBilledCount)
        assertEquals(11.58, report.totalAnnualSinkingMonthlyNeeded, 0.02)
        assertEquals(1, report.cutCandidateCount)
        assertEquals(59.0, report.monthlyHouseBoostIfCutCandidatesTrimmed, 0.01)
    }

    @Test
    fun installmentScheduleRadar_startsAtZero_andProjectsBiweeklyDraftsOnto30DayFloor() {
        val empty = FlagshipV47Engine.evaluateInstallmentScheduleRadar(
            savedPlansJson = "[]",
            allEligibleTransactions = emptyList(),
            baseline30dLowestChecking = 600.0,
            today = LocalDate.of(2026, 12, 26),
        )
        assertEquals(0, empty.activeRows.size)
        assertEquals(600.0, empty.installmentAdjusted30dLowestChecking, 0.01)

        // 1 paid of 4 ($110 every 14 days, next draft 2027-01-03 -> 2 drafts in next 30d: Jan 3 & Jan 17 = $220!)
        val plansJson = FlagshipV47Engine.serializeInstallmentPlans(
            listOf(
                InstallmentPlanItem(
                    id = "inst_1",
                    title = "Apple Pay-in-4 AirPods",
                    installmentAmount = 110.0,
                    totalInstallments = 4,
                    paidInstallments = 1,
                    cadenceDays = 14,
                    nextDraftDateIso = "2027-01-03",
                )
            )
        )
        val active = FlagshipV47Engine.evaluateInstallmentScheduleRadar(
            savedPlansJson = plansJson,
            allEligibleTransactions = emptyList(),
            baseline30dLowestChecking = 420.0, // 420 - 220 = $200 (< $250 buffer!)
            today = LocalDate.of(2026, 12, 26),
        )
        assertEquals(220.0, active.next30DaysInstallmentDraftTotal, 0.01)
        assertEquals(330.0, active.totalRemainingInstallmentBalance, 0.01)
        assertEquals(200.0, active.installmentAdjusted30dLowestChecking, 0.01)
        assertTrue(active.breaks250CushionAfterInstallments)
    }

    @Test
    fun taxYearAnd1099IntExporter_computesFederalPlusPa307TaxSetAsideOnHysaDividends() {
        val cats = SeedData.defaultCategories()
        val txs = listOf(
            BudgetTransactionEntity("inc1", "2026-06-15", "2026-06", "INCOME", "income", "Diamond Direct Deposit", 6_000.0),
            BudgetTransactionEntity("exp1", "2026-06-18", "2026-06", "EXPENSE", "cat_groceries", "Giant Food", 420.0),
        )
        val deps = listOf(
            HouseDepositEntity("d1", "2026-11-30", "HYSA_INTEREST", "Diamond HYSA Dividend", 1_000.0),
        )

        val report = FlagshipV47Engine.evaluateTaxYearAnd1099IntExporter(
            selectedTaxYear = "2026",
            federalMarginalBracketPercent = 22.0, // 22% Federal + 3.07% PA = 25.07% -> $250.70 tax set-aside on $1,000 dividends!
            allEligibleTransactions = txs,
            houseDeposits = deps,
            categories = cats,
            today = LocalDate.of(2026, 12, 26),
        )
        assertTrue(report.triggers1099IntThreshold)
        assertEquals(1_000.0, report.postedHysaInterestYtd, 0.01)
        assertEquals(250.70, report.estimatedFederalPlusPaTaxOnInterest, 0.01)
        assertEquals(749.30, report.netAfterTaxHysaYield, 0.01)
        assertTrue(report.shareableTaxSummaryText.contains("1099-INT"))
    }
}
