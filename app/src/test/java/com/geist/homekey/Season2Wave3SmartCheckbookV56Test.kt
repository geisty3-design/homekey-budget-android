package com.geist.homekey

import com.geist.homekey.data.BudgetTransactionEntity
import com.geist.homekey.data.FinancialAccountEntity
import com.geist.homekey.data.SeedData
import com.geist.homekey.domain.CheckbookAndCashFlowEngine
import com.geist.homekey.domain.FlagshipV53Engine
import com.geist.homekey.domain.FlagshipV54Engine
import com.geist.homekey.domain.FlagshipV56Engine
import com.geist.homekey.domain.FreeTrialCancelAlarmRecord
import com.geist.homekey.domain.SharedIouRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class Season2Wave3SmartCheckbookV56Test {

    private fun sampleLiveDiamondAccounts(checkingBalance: Double = 3_600.0): List<FinancialAccountEntity> = listOf(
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
            id = "acct_diamond_hysa_real",
            institutionName = "Diamond Credit Union",
            accountName = "Diamond House HYSA",
            accountType = "HOUSE_HYSA",
            currentBalance = 6_200.0,
            aprPercent = 4.35,
            includeInHouseFund = true,
            includeInBudgetAndCash = true,
            connectionSource = "PLAID",
            lastSyncedLabel = "Live Plaid",
        ),
    )

    @Test
    fun `Offline Receipt OCR Vault indexes line-item text and matches brake pads and pharmacy queries`() {
        val txs = listOf(
            BudgetTransactionEntity(
                id = "tx_auto_real",
                dateIso = "2026-12-18",
                monthKey = "2026-12",
                type = "EXPENSE",
                categoryId = "cat_transport",
                title = "AutoZone #1492",
                amount = 84.97,
                accountId = "acct_diamond_chk_real",
                receiptUri = "/data/user/0/com.geist.homekey/files/media/receipt_autozone.jpg",
            ),
            BudgetTransactionEntity(
                id = "tx_cvs_real",
                dateIso = "2026-12-21",
                monthKey = "2026-12",
                type = "EXPENSE",
                categoryId = "cat_groceries",
                title = "CVS #04912",
                amount = 29.40,
                accountId = "acct_diamond_chk_real",
                receiptUri = "/data/user/0/com.geist.homekey/files/media/receipt_cvs.jpg",
            ),
            BudgetTransactionEntity(
                id = "tx_unindexed_real",
                dateIso = "2026-12-22",
                monthKey = "2026-12",
                type = "EXPENSE",
                categoryId = "cat_shopping",
                title = "Best Buy",
                amount = 119.00,
                accountId = "acct_diamond_chk_real",
                receiptUri = "/data/user/0/com.geist.homekey/files/media/receipt_bestbuy.jpg",
            ),
        )

        var rawIndex = "{}"
        rawIndex = FlagshipV56Engine.upsertReceiptOcrIndexJson(
            rawIndex,
            "tx_auto_real",
            "AUTOZONE 1492 CERAMIC BRAKE PADS FRONT SET $64.99 ROTOR CLEANER $19.98 TOTAL $84.97",
        )
        rawIndex = FlagshipV56Engine.upsertReceiptOcrIndexJson(
            rawIndex,
            "/data/user/0/com.geist.homekey/files/media/receipt_cvs.jpg",
            "CVS PHARMACY RX COPAY AMOXICILLIN $12.00 COLD FLU RELIEF $17.40",
        )

        val brakeSearch = FlagshipV56Engine.evaluateReceiptOcrVault(
            cleanTxs = txs,
            rawReceiptOcrIndexJson = rawIndex,
            searchQuery = "brake pads",
        )
        assertEquals(3, brakeSearch.totalReceiptsAttachedCount)
        assertEquals(2, brakeSearch.indexedOcrReceiptsCount)
        assertEquals(1, brakeSearch.unindexedReceiptsCount)
        assertEquals(1, brakeSearch.searchHits.size)
        assertEquals("tx_auto_real", brakeSearch.searchHits.first().transactionId)
        assertTrue(brakeSearch.searchHits.first().matchedSnippet.lowercase().contains("brake pads"))

        val rxSearch = FlagshipV56Engine.evaluateReceiptOcrVault(
            cleanTxs = txs,
            rawReceiptOcrIndexJson = rawIndex,
            searchQuery = "pharmacy",
        )
        assertEquals(1, rxSearch.searchHits.size)
        assertEquals("tx_cvs_real", rxSearch.searchHits.first().transactionId)
    }

    @Test
    fun `Shared IOU Matcher matches Venmo payback and shields personal Fun Account from friend share`() {
        val today = LocalDate.of(2026, 12, 22)
        val accounts = sampleLiveDiamondAccounts(checkingBalance = 3_400.0)
        val payTx = BudgetTransactionEntity(
            id = "pay_dec18",
            dateIso = "2026-12-18",
            monthKey = "2026-12",
            type = "INCOME",
            categoryId = "income",
            title = "Payroll Direct Dep",
            amount = 2_400.0,
            accountId = "acct_diamond_chk_real",
        )

        val threeAcct = FlagshipV53Engine.evaluateThreeAccountSmartBudgetAndTransfers(
            eligibleAccounts = accounts,
            recurringBills = emptyList(),
            detectedRecurringBills = emptyList(),
            monthTransactions = listOf(payTx),
            allEligibleTransactions = listOf(payTx),
            categories = SeedData.defaultCategories(),
            goal = SeedData.zeroSlateHouseGoal().copy(currentMonthlyRent = 1_300.0),
            selectedMonthKey = "2026-12",
            funAllowancePercentRaw = 10,
            today = today,
        )
        val funCap = maxOf(threeAcct.perPaycheckFunDollars, threeAcct.funBucket.recommendedTodayBalanceDollars)

        // Group dinner is 92% of personal Fun cap, but Sam owes half (46%), so personal share is only 46% (HEALTHY!)
        val groupDinnerAmount = funCap * 0.92
        val samShare = groupDinnerAmount / 2.0

        val dinnerTx = BudgetTransactionEntity(
            id = "tx_group_dinner",
            dateIso = "2026-12-19",
            monthKey = "2026-12",
            type = "EXPENSE",
            categoryId = "cat_dining",
            title = "Downtown Grill Group Tab",
            amount = groupDinnerAmount,
            accountId = "acct_diamond_chk_real",
        )
        val venmoCreditTx = BudgetTransactionEntity(
            id = "tx_venmo_sam",
            dateIso = "2026-12-21",
            monthKey = "2026-12",
            type = "INCOME",
            categoryId = "income",
            title = "Venmo Cashout - Sam Dinner",
            amount = samShare,
            accountId = "acct_diamond_chk_real",
        )

        val rawIous = FlagshipV56Engine.serializeSharedIouRecords(
            listOf(
                SharedIouRecord(
                    id = "iou_sam_1",
                    expenseTxId = "tx_group_dinner",
                    friendName = "Sam Carter",
                    title = "Downtown Grill",
                    dateIso = "2026-12-19",
                    totalBillDollars = groupDinnerAmount,
                    friendOwesDollars = samShare,
                    categoryId = "cat_dining",
                )
            )
        )

        val iouReport = FlagshipV56Engine.evaluateSharedIousAndPaybackMatcher(
            cleanTxs = listOf(payTx, dinnerTx, venmoCreditTx),
            categories = SeedData.defaultCategories(),
            selectedMonthKey = "2026-12",
            rawSharedIousJson = rawIous,
        )

        assertEquals(1, iouReport.openRecords.size)
        assertEquals(1, iouReport.suggestedPaybackMatches.size)
        assertEquals("tx_venmo_sam", iouReport.suggestedPaybackMatches.first().incomeTxId)
        assertEquals(samShare, iouReport.openUnsettledFunBudgetProtectedDollars, 0.05)
        assertEquals(samShare, iouReport.truePersonalNetWantSpendDollars, 0.05)

        // Verify Wave 1 Fun Runway stays HEALTHY when rawSharedIousJson shields Sam's half!
        val withoutIouShield = FlagshipV54Engine.evaluateWave1ThreeAccountAutopilot(
            threeAcctReport = threeAcct,
            allEligibleTransactions = listOf(payTx, dinnerTx),
            recurringBills = emptyList(),
            detectedRecurringBills = emptyList(),
            houseDeposits = emptyList(),
            categories = SeedData.defaultCategories(),
            goal = SeedData.zeroSlateHouseGoal(),
            today = today,
        )
        assertEquals("WATCH_80_PCT", withoutIouShield.funRunwayAndFreeze.freezeStatusCode)

        val withIouShield = FlagshipV54Engine.evaluateWave1ThreeAccountAutopilot(
            threeAcctReport = threeAcct,
            allEligibleTransactions = listOf(payTx, dinnerTx),
            recurringBills = emptyList(),
            detectedRecurringBills = emptyList(),
            houseDeposits = emptyList(),
            categories = SeedData.defaultCategories(),
            goal = SeedData.zeroSlateHouseGoal(),
            rawSharedIousJson = rawIous,
            today = today,
        )
        assertEquals("HEALTHY", withIouShield.funRunwayAndFreeze.freezeStatusCode)
    }

    @Test
    fun `Multi-Branch Chain Consolidator groups numbered Wawa and Giant stores with avg ticket and 90d drift`() {
        val today = LocalDate.of(2026, 12, 25)
        val txs = listOf(
            BudgetTransactionEntity(
                id = "w1",
                dateIso = "2026-10-15",
                monthKey = "2026-10",
                type = "EXPENSE",
                categoryId = "cat_transport",
                title = "WAWA 8042 POTTSTOWN PA",
                merchantRaw = "WAWA 8042",
                amount = 35.0,
                accountId = "acct_diamond_chk_real",
            ),
            BudgetTransactionEntity(
                id = "w2",
                dateIso = "2026-12-05",
                monthKey = "2026-12",
                type = "EXPENSE",
                categoryId = "cat_dining",
                title = "TST* WAWA #0193 BOYERTOWN PA",
                merchantRaw = "TST* WAWA #0193",
                amount = 45.0,
                accountId = "acct_diamond_chk_real",
            ),
            BudgetTransactionEntity(
                id = "w3",
                dateIso = "2026-12-19",
                monthKey = "2026-12",
                type = "EXPENSE",
                categoryId = "cat_transport",
                title = "WAWA STORE 0277",
                merchantRaw = "WAWA STORE 0277",
                amount = 40.0,
                accountId = "acct_diamond_chk_real",
            ),
            BudgetTransactionEntity(
                id = "g1",
                dateIso = "2026-11-01",
                monthKey = "2026-11",
                type = "EXPENSE",
                categoryId = "cat_groceries",
                title = "GIANT #6421",
                merchantRaw = "GIANT #6421",
                amount = 140.0,
                accountId = "acct_diamond_chk_real",
            ),
            BudgetTransactionEntity(
                id = "g2",
                dateIso = "2026-12-12",
                monthKey = "2026-12",
                type = "EXPENSE",
                categoryId = "cat_groceries",
                title = "GIANT FOOD 6012",
                merchantRaw = "GIANT FOOD 6012",
                amount = 130.0,
                accountId = "acct_diamond_chk_real",
            ),
        )

        val rep = FlagshipV56Engine.evaluateMultiBranchChainAnalytics(txs, today)
        assertEquals(2, rep.multiLocationBrandsCount)
        assertEquals(5, rep.totalBranchesConsolidatedCount)
        assertEquals("Wawa", rep.topVisitedBrandName)

        val wawa = rep.consolidatedBrands.first { it.brandDisplayName == "Wawa" }
        assertEquals(3, wawa.distinctBranchCount)
        assertEquals(3, wawa.visitsTrailing90d)
        assertEquals(120.0, wawa.totalSpend90dDollars, 0.01)
        assertEquals(40.0, wawa.averageTicketDollars, 0.01)
        // Prior 45d = $35, Recent 45d = $85 -> CREEPING_UP
        assertEquals("CREEPING_UP", wawa.driftStatusCode)

        val giant = rep.consolidatedBrands.first { it.brandDisplayName == "Giant" }
        assertEquals(2, giant.distinctBranchCount)
        assertEquals(270.0, giant.totalSpend90dDollars, 0.01)
    }

    @Test
    fun `1-Click Balance Discrepancy Pinpointer isolates uncleared float and duplicate manual-vs-Plaid entries`() {
        val today = LocalDate.of(2026, 12, 22)
        val accounts = sampleLiveDiamondAccounts(checkingBalance = 3_000.0)
        val txs = listOf(
            // Uncleared paper check for $125.00
            BudgetTransactionEntity(
                id = "tx_check_1044",
                dateIso = "2026-12-16",
                monthKey = "2026-12",
                type = "EXPENSE",
                categoryId = "cat_utilities",
                title = "Borough Water Check #1044",
                amount = 125.00,
                accountId = "acct_diamond_chk_real",
                sourceChannel = "MANUAL",
                isCleared = false,
            ),
            // Manual cleared entry of $62.40 AND Plaid synced entry of $62.40 two days later -> duplicate!
            BudgetTransactionEntity(
                id = "tx_manual_dup",
                dateIso = "2026-12-18",
                monthKey = "2026-12",
                type = "EXPENSE",
                categoryId = "cat_dining",
                title = "Trattoria Dinner",
                amount = 62.40,
                accountId = "acct_diamond_chk_real",
                sourceChannel = "MANUAL",
                isCleared = true,
            ),
            BudgetTransactionEntity(
                id = "tx_plaid_posted",
                dateIso = "2026-12-20",
                monthKey = "2026-12",
                type = "EXPENSE",
                categoryId = "cat_dining",
                title = "TST* TRATTORIA",
                amount = 62.40,
                accountId = "acct_diamond_chk_real",
                sourceChannel = "PLAID",
                isCleared = true,
            ),
        )

        val rep = FlagshipV56Engine.evaluateBalanceDiscrepancyPinpointer(
            eligibleAccounts = accounts,
            cleanTxs = txs,
            today = today,
        )

        assertTrue(rep.hasLiveCheckingAccount)
        assertEquals(125.00, rep.unclearedFloatTotalDollars, 0.01)
        assertEquals(62.40, rep.duplicateManualTotalDollars, 0.01)
        assertEquals(1, rep.duplicatePairs.size)
        assertEquals("tx_manual_dup", rep.duplicatePairs.first().manualTxId)
        assertEquals(187.40, rep.rawDiscrepancyDollars, 0.01)
        assertEquals("2026-12-16 → 2026-12-18", rep.divergedDateRangeLabel)
    }

    @Test
    fun `48h Free-Trial Cancel Alarm triggers FIRE_48H_ALERT and Batch Checkbook Slice Summary computes exact totals`() {
        val today = LocalDate.of(2026, 12, 22)
        val rawTrials = FlagshipV56Engine.serializeFreeTrialAlarms(
            listOf(
                FreeTrialCancelAlarmRecord(
                    id = "tr_urgent",
                    serviceName = "Streaming Sports Pass",
                    firstChargeDateIso = "2026-12-23", // 1 day (24h) away -> FIRE_48H_ALERT!
                    postTrialAmountDollars = 24.99,
                    billingCadence = "MONTHLY",
                ),
                FreeTrialCancelAlarmRecord(
                    id = "tr_canceled",
                    serviceName = "Cloud Photo Pro Trial",
                    firstChargeDateIso = "2026-12-29",
                    postTrialAmountDollars = 99.00,
                    billingCadence = "ANNUAL",
                    isCanceled = true,
                ),
            )
        )

        val trialRep = FlagshipV56Engine.evaluateFreeTrialCancelAlarms(rawTrials, today)
        assertEquals(1, trialRep.activeTrialsCount)
        assertEquals(1, trialRep.urgent48hAlertRows.size)
        assertEquals("FIRE_48H_ALERT", trialRep.urgent48hAlertRows.first().statusCode)
        assertEquals(299.88, trialRep.urgent48hAlertRows.first().annualizedCostIfKeptDollars, 0.02)
        assertEquals(99.00, trialRep.annualizedDollarsProtectedByCanceledTrials, 0.01)

        // Multi-Select Batch Checkbook Slice Summary
        val accounts = sampleLiveDiamondAccounts(checkingBalance = 2_500.0)
        val batchTxs = listOf(
            BudgetTransactionEntity(
                id = "b1",
                dateIso = "2026-12-10",
                monthKey = "2026-12",
                type = "EXPENSE",
                categoryId = "cat_groceries",
                title = "Wegmans",
                amount = 110.50,
                accountId = "acct_diamond_chk_real",
                isCleared = true,
            ),
            BudgetTransactionEntity(
                id = "b2",
                dateIso = "2026-12-12",
                monthKey = "2026-12",
                type = "EXPENSE",
                categoryId = "cat_utilities",
                title = "Check #1050",
                amount = 89.50,
                accountId = "acct_diamond_chk_real",
                isCleared = false,
            ),
        )
        val register = CheckbookAndCashFlowEngine.buildRegisterReport(
            monthTransactions = batchTxs,
            allEligibleTransactions = batchTxs,
            eligibleAccounts = accounts,
            categories = SeedData.defaultCategories(),
        )
        val sliceSummary = FlagshipV56Engine.evaluateBatchSelectionSummary(register.entries, "2026-12")
        assertEquals(2, sliceSummary.selectedCount)
        assertEquals(200.00, sliceSummary.grossExpensesDollars, 0.01)
        assertEquals(-200.00, sliceSummary.netSignedCheckingDeltaDollars, 0.01)
        assertEquals(1, sliceSummary.unclearedSelectedCount)
        assertEquals("Checkbook-Slice-2026-12-2rows", sliceSummary.suggestedSliceFilename)
    }
}
