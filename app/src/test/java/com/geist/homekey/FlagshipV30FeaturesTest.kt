package com.geist.homekey

import com.geist.homekey.data.BudgetTransactionEntity
import com.geist.homekey.data.FinancialAccountEntity
import com.geist.homekey.data.RecurringBillEntity
import com.geist.homekey.data.SavedPropertyEntity
import com.geist.homekey.data.SeedData
import com.geist.homekey.domain.CashFlowIntelligenceV3Engine
import com.geist.homekey.domain.CheckbookAndCashFlowEngine
import com.geist.homekey.domain.HomeBuyerPowerTools
import com.geist.homekey.domain.HomeMasteryV3Engine
import com.geist.homekey.domain.HomeSavingsCalculator
import com.geist.homekey.domain.PaAssistanceConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class FlagshipV30FeaturesTest {

    @Test
    fun thirtyDayForecast_computesLowestBalance_andNeverInventsFakePaychecks() {
        val checking = FinancialAccountEntity(
            id = "acct_diamond_chk",
            institutionName = "Diamond Credit Union",
            accountName = "Diamond Checking",
            maskLast4 = "4412",
            accountType = "CHECKING",
            currentBalance = 1_289.0,
            includeInBudgetAndCash = true,
        )
        val bills = listOf(
            RecurringBillEntity(
                id = "bill_elec",
                title = "PPL Electric",
                categoryId = "cat_utilities",
                amount = 189.0,
                dueDayOfMonth = 28,
            ),
            RecurringBillEntity(
                id = "bill_rent",
                title = "Rent",
                categoryId = "cat_rent",
                amount = 900.0,
                dueDayOfMonth = 1,
            ),
        )
        // Zero-slate goal with $0 monthlyNetTakeHome and zero income transactions -> 0 fake paychecks!
        val goal = SeedData.zeroSlateHouseGoal()
        val forecast = CashFlowIntelligenceV3Engine.buildThirtyDayCheckingForecast(
            eligibleAccounts = listOf(checking),
            recurringBills = bills,
            detectedRecurringBills = emptyList(),
            eligibleTransactions = emptyList(),
            goal = goal,
            today = LocalDate.of(2026, 12, 24),
        )

        assertTrue(forecast.hasLinkedChecking)
        assertEquals(1_289.0, forecast.startingCheckingBalance, 0.01)
        assertEquals(0.0, forecast.totalProjectedInflows30d, 0.01)
        assertEquals(1_089.0, forecast.totalProjectedBills30d, 0.01)
        assertEquals(200.0, forecast.lowestProjectedBalance, 0.01)
        assertEquals("2027-01-01", forecast.lowestBalanceDateIso)
        assertTrue(forecast.isLowCushionRisk) // $200 < $250 cushion threshold
        assertEquals(31, forecast.dailyPoints.size)
    }

    @Test
    fun spendWatchdog_detects48HourDuplicateCharge_andSameDayMonthPace() {
        val txs = listOf(
            BudgetTransactionEntity(
                id = "tx_dup_1",
                dateIso = "2026-12-20",
                monthKey = "2026-12",
                type = "EXPENSE",
                categoryId = "cat_subscriptions",
                title = "Netflix",
                amount = 22.99,
                accountId = "acct_chk",
            ),
            BudgetTransactionEntity(
                id = "tx_dup_2",
                dateIso = "2026-12-21",
                monthKey = "2026-12",
                type = "EXPENSE",
                categoryId = "cat_subscriptions",
                title = "NETFLIX.COM #8841",
                amount = 22.99,
                accountId = "acct_chk",
            ),
            BudgetTransactionEntity(
                id = "tx_dec_groc",
                dateIso = "2026-12-10",
                monthKey = "2026-12",
                type = "EXPENSE",
                categoryId = "cat_groceries",
                title = "Wegmans",
                amount = 140.0,
                accountId = "acct_chk",
            ),
            BudgetTransactionEntity(
                id = "tx_nov_groc",
                dateIso = "2026-11-12",
                monthKey = "2026-11",
                type = "EXPENSE",
                categoryId = "cat_groceries",
                title = "Wegmans",
                amount = 250.0,
                accountId = "acct_chk",
            ),
        )

        val report = CashFlowIntelligenceV3Engine.analyzeWatchdogAndVelocity(
            selectedMonthKey = "2026-12",
            allEligibleTransactions = txs,
            monthlyBudgetLimitTotal = 1_000.0,
            today = LocalDate.of(2026, 12, 24),
        )

        assertEquals(1, report.duplicateAlerts.size)
        assertEquals(22.99, report.duplicateAlerts.first().amount, 0.001)
        assertEquals(1L, report.duplicateAlerts.first().daysApart)
        assertTrue(report.hasPriorMonthHistory)
        assertEquals(185.98, report.currentMonthSpendThroughDay, 0.01)
        assertEquals(250.0, report.priorMonthSpendThroughDay, 0.01)
        assertTrue(report.spendDeltaVsPriorMonth < 0.0) // Spending less than Nov!
    }

    @Test
    fun naturalPhraseParser_extractsCheckNumberWithoutConfusingAmount_andClassifiesCategories() {
        val cats = SeedData.defaultCategories()

        val groceryDraft = CashFlowIntelligenceV3Engine.parseNaturalQuickPhrase("42.50 Wegmans groceries", cats)
        assertNotNull(groceryDraft)
        assertEquals("EXPENSE", groceryDraft!!.type)
        assertEquals(42.50, groceryDraft.amount, 0.001)
        assertEquals("Wegmans", groceryDraft.cleanTitle)
        assertEquals("cat_groceries", groceryDraft.categoryId)
        assertEquals("", groceryDraft.checkNumberNote)

        val checkDraft = CashFlowIntelligenceV3Engine.parseNaturalQuickPhrase("check 1045 185.25 PPL electric", cats)
        assertNotNull(checkDraft)
        assertEquals("EXPENSE", checkDraft!!.type)
        assertEquals(185.25, checkDraft.amount, 0.001)
        assertEquals("Check #1045", checkDraft.checkNumberNote)
        assertEquals("cat_utilities", checkDraft.categoryId)

        val setAsideDraft = CashFlowIntelligenceV3Engine.parseNaturalQuickPhrase("set aside 350 for house fund", cats)
        assertNotNull(setAsideDraft)
        assertEquals("HOUSE_DEPOSIT", setAsideDraft!!.type)
        assertEquals(350.0, setAsideDraft.amount, 0.001)
        assertEquals("house_fund", setAsideDraft.categoryId)
    }

    @Test
    fun statementReconciliation_computesPennyExactClearedBalance_andRecordsStamp() {
        val checking = FinancialAccountEntity(
            id = "acct_chk",
            institutionName = "Diamond Credit Union",
            accountName = "Diamond Checking",
            maskLast4 = "4412",
            accountType = "CHECKING",
            currentBalance = 1_200.00,
            includeInBudgetAndCash = true,
        )
        // Live bank balance is $1,200.00, and user logged an uncashed paper check for $150.00 (isCleared = false).
        // The register anchors latest balance at $1,200.00; removing the pending -$150.00 delta yields $1,350.00 cleared bank statement balance.
        val txs = listOf(
            BudgetTransactionEntity(
                id = "tx_pending_chk",
                dateIso = "2026-12-23",
                monthKey = "2026-12",
                type = "EXPENSE",
                categoryId = "cat_utilities",
                title = "Township Sewer",
                amount = 150.00,
                note = "Check #1048",
                accountId = "acct_chk",
                isCleared = false,
            ),
            BudgetTransactionEntity(
                id = "tx_cleared_groc",
                dateIso = "2026-12-20",
                monthKey = "2026-12",
                type = "EXPENSE",
                categoryId = "cat_groceries",
                title = "Giant",
                amount = 88.40,
                accountId = "acct_chk",
                isCleared = true,
            ),
        )
        val reg = CheckbookAndCashFlowEngine.buildRegisterReport(
            monthTransactions = txs,
            allEligibleTransactions = txs,
            eligibleAccounts = listOf(checking),
            categories = SeedData.defaultCategories(),
        )
        val recon = CashFlowIntelligenceV3Engine.evaluateStatementReconciliation(
            monthKey = "2026-12",
            statementTargetBalance = 1_350.00,
            liveCheckingBalance = reg.currentCheckingBalance,
            monthEntries = reg.entries,
            reconciledMonthsJson = "",
        )

        assertEquals(1, recon.clearedEntryCount)
        assertEquals(1, recon.pendingEntryCount)
        assertEquals(-150.00, recon.pendingNetAdjustment, 0.001)
        assertEquals(1_350.00, recon.registerClearedBalance, 0.001)
        assertEquals(0.00, recon.discrepancyDollars, 0.001)
        assertTrue(recon.isBalancedToPenny)

        val stampedJson = CashFlowIntelligenceV3Engine.recordReconciledMonth("", "2026-12", 1_350.00, "2026-12-24")
        val parsedMap = CashFlowIntelligenceV3Engine.parseReconciledMonths(stampedJson)
        assertTrue(parsedMap["2026-12"].orEmpty().contains("$1,350.00"))
    }

    @Test
    fun makeAnOfferPlaybook_generatesThreeTiers_andChecksEarnestAgainstRealDiamondCash() {
        val prop = SavedPropertyEntity(
            id = "prop_1",
            address = "142 Oak Ridge Ln, Royersford, PA",
            askingPrice = 350_000.0,
            annualPropertyTax = 5_400.0,
            bedrooms = 3,
            bathrooms = 2.0,
            sqft = 1_950,
            estimatedRepairCost = 4_500.0,
        )
        val goal = SeedData.zeroSlateHouseGoal().copy(
            downPaymentPercent = 10.0,
            closingCostPercent = 3.5,
        )
        val playbook = HomeMasteryV3Engine.buildOfferPlaybook(
            property = prop,
            goal = goal,
            realDiamondLiquidCash = 5_200.0,
        )

        assertEquals(3, playbook.tiers.size)
        val valueTier = playbook.tiers[0]
        val balancedTier = playbook.tiers[1]
        val competitiveTier = playbook.tiers[2]

        assertTrue(valueTier.offerPrice < balancedTier.offerPrice)
        assertEquals(350_000.0, competitiveTier.offerPrice, 0.5)
        // Value tier 1% earnest on ~$336,000 = $3,400 <= $5,200 real Diamond cash (covered!)
        assertTrue(valueTier.earnestCoveredByRealDiamondCash)
        // Competitive tier 2% earnest on $350,000 = $7,000 > $5,200 real Diamond cash (flagged!)
        assertFalse(competitiveTier.earnestCoveredByRealDiamondCash)
        assertTrue(playbook.shareableAgentBrief.contains("142 Oak Ridge Ln"))
    }

    @Test
    fun paAssistanceAndTaxShield_keepsRealDiamondCashStrictlySeparateFromGrants() {
        val goal = SeedData.zeroSlateHouseGoal().copy(
            targetHomePrice = 320_000.0,
            downPaymentPercent = 5.0,
            closingCostPercent = 3.5,
            moveInReserveAmount = 3_000.0,
            currentSavedAmount = 4_500.0,
            grossAnnualIncome = 105_000.0,
        )
        val cashToClose = HomeSavingsCalculator.computeCashToClose(goal)
        val report = HomeMasteryV3Engine.evaluatePaAssistance(
            goal = goal,
            cashToClose = cashToClose,
            pureDiamondCashSaved = 4_500.0,
            coBuyerEnabled = false,
            config = PaAssistanceConfig(
                includeKfitFivePercentForgivable = true,
                includeKeystoneAdvantageLoan = false,
                localGrantDollars = 2_500.0,
            ),
        )

        // Pure Diamond cash saved remains untouched at $4,500 (never inflated by grants!)
        assertEquals(4_500.0, report.pureDiamondCashSaved, 0.01)
        // 5% K-FIT on $320k = $16,000 + $2,500 local grant = $18,500 assistance
        assertEquals(16_000.0, report.kfitFivePercentDollars, 0.01)
        assertEquals(18_500.0, report.totalAssistanceSelected, 0.01)
        assertEquals(report.baseTotalCashNeeded - 18_500.0, report.assistedOutOfPocketCashNeeded, 0.5)
    }

    @Test
    fun commuteAndUtilities_andDebtToDti_andMultiMonthWrapped_computeAccurateOutputs() {
        val prop = SavedPropertyEntity(
            id = "prop_commute",
            address = "88 Schuylkill Rd, Phoenixville, PA",
            askingPrice = 340_000.0,
            sqft = 1_950,
            roundTripCommuteMiles = 28.0,
            commuteDaysPerWeek = 5,
            heatingUtilityProfile = "HEAT_PUMP",
        )
        val footprint = HomeMasteryV3Engine.computePropertyCommuteAndUtilities(prop)
        assertEquals("Heat Pump + Central A/C", footprint.heatingProfileLabel)
        assertTrue(footprint.monthlyCommuteFuelCost > 60.0)

        val eval = HomeBuyerPowerTools.evaluateSavedProperties(
            properties = listOf(prop),
            goal = SeedData.zeroSlateHouseGoal(),
            diamondHouseCash = 5_000.0,
            effectiveGrossMonthlyIncome = 8_500.0,
            effectiveMonthlyDebts = 0.0,
            effectiveMonthlyHouseSavings = 800.0,
        ).single()
        assertEquals(
            eval.trueMonthlyHomeownerCost + footprint.combinedMonthlyCommuteAndUtilities,
            eval.allInMonthlyWithCommuteAndUtilities,
            0.05
        )

        // Debt-to-DTI Unlocker
        val autoLoan = FinancialAccountEntity(
            id = "loan_1",
            institutionName = "Diamond Credit Union",
            accountName = "Auto Loan",
            maskLast4 = "9910",
            accountType = "LOAN",
            currentBalance = 4_200.0,
            minimumMonthlyPayment = 280.0,
            aprPercent = 5.9,
        )
        val dti = HomeMasteryV3Engine.evaluateDebtToDtiAccelerator(
            goal = SeedData.zeroSlateHouseGoal(),
            eligibleAccounts = listOf(autoLoan),
        )
        assertTrue(dti.buyingPowerPer100MonthlyDebtCut > 10_000.0)
        assertEquals(1, dti.rankedPayoffRows.size)
        assertTrue(dti.rankedPayoffRows.first().buyingPowerUnlockedDollars > 28_000.0)

        // Multi-Month Wrapped
        val wrapped = HomeMasteryV3Engine.buildMultiMonthWrapped(
            allEligibleTransactions = listOf(
                BudgetTransactionEntity(
                    id = "w1",
                    dateIso = "2026-11-15",
                    monthKey = "2026-11",
                    type = "INCOME",
                    categoryId = "income",
                    title = "Payroll",
                    amount = 3_200.0,
                ),
                BudgetTransactionEntity(
                    id = "w2",
                    dateIso = "2026-11-18",
                    monthKey = "2026-11",
                    type = "EXPENSE",
                    categoryId = "cat_groceries",
                    title = "Wegmans",
                    amount = 210.0,
                ),
                BudgetTransactionEntity(
                    id = "w3",
                    dateIso = "2026-12-15",
                    monthKey = "2026-12",
                    type = "INCOME",
                    categoryId = "income",
                    title = "Payroll",
                    amount = 3_200.0,
                ),
                BudgetTransactionEntity(
                    id = "w4",
                    dateIso = "2026-12-20",
                    monthKey = "2026-12",
                    type = "HOUSE_DEPOSIT",
                    categoryId = "house_fund",
                    title = "Home Set-Aside",
                    amount = 500.0,
                ),
            ),
            categories = SeedData.defaultCategories(),
        )
        assertEquals(2, wrapped.monthsAnalyzedCount)
        assertEquals(6_400.0, wrapped.allTimeMoneyIn, 0.01)
        assertEquals(210.0, wrapped.allTimeMoneyOut, 0.01)
        assertEquals(500.0, wrapped.allTimeSetAside, 0.01)
    }
}
