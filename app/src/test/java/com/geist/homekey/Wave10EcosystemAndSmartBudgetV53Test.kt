package com.geist.homekey

import com.geist.homekey.data.BudgetTransactionEntity
import com.geist.homekey.data.FinancialAccountEntity
import com.geist.homekey.data.RecurringBillEntity
import com.geist.homekey.data.SeedData
import com.geist.homekey.domain.CompleteDossierPacketInput
import com.geist.homekey.domain.FlagshipV53Engine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.nio.file.Files
import java.time.LocalDate
import java.util.zip.ZipInputStream

class Wave10EcosystemAndSmartBudgetV53Test {

    @Test
    fun `3-Account Smart Budget enforces zero artificial data when only sample seed accounts exist`() {
        val sampleOnly = SeedData.defaultFinancialAccounts()
        val report = FlagshipV53Engine.evaluateThreeAccountSmartBudgetAndTransfers(
            eligibleAccounts = sampleOnly,
            recurringBills = emptyList(),
            detectedRecurringBills = emptyList(),
            monthTransactions = emptyList(),
            allEligibleTransactions = emptyList(),
            categories = SeedData.defaultCategories(),
            goal = SeedData.zeroSlateHouseGoal(),
            selectedMonthKey = "2026-12",
            today = LocalDate.of(2026, 12, 15),
        )
        assertFalse(report.hasVerifiedLiveAccounts)
        assertEquals(0.0, report.totalLiveLiquidCashDollars, 0.01)
        assertEquals(0.0, report.billsBucket.recommendedTodayBalanceDollars, 0.01)
        assertEquals(0.0, report.funBucket.recommendedTodayBalanceDollars, 0.01)
        assertEquals(0.0, report.savingsBucket.recommendedTodayBalanceDollars, 0.01)
        assertEquals(0.0, report.immediateExtraDebtKillTodayDollars, 0.01)
    }

    @Test
    fun `3-Account Smart Budget sizes Bills, Fun, Starter Shield and High-APR Debt-Kill from live Diamond cash`() {
        val liveAccounts = listOf(
            FinancialAccountEntity(
                id = "acct_diamond_chk",
                institutionName = "Diamond Credit Union",
                accountName = "Diamond Everyday Checking",
                accountType = "CHECKING",
                currentBalance = 5_200.0,
                includeInBudgetAndCash = true,
                connectionSource = "PLAID",
                lastSyncedLabel = "Synced via Plaid",
            ),
            FinancialAccountEntity(
                id = "acct_diamond_sav",
                institutionName = "Diamond Credit Union",
                accountName = "Diamond Share Savings",
                accountType = "EMERGENCY_SAVINGS",
                currentBalance = 600.0,
                aprPercent = 4.25,
                includeInBudgetAndCash = true,
                connectionSource = "PLAID",
                lastSyncedLabel = "Synced via Plaid",
            ),
            FinancialAccountEntity(
                id = "acct_diamond_visa",
                institutionName = "Diamond Credit Union",
                accountName = "Diamond Visa Rewards",
                accountType = "CREDIT_CARD",
                currentBalance = 2_400.0,
                aprPercent = 18.99,
                minimumMonthlyPayment = 75.0,
                includeInBudgetAndCash = true,
                connectionSource = "PLAID",
                lastSyncedLabel = "Synced via Plaid",
            ),
        )
        val bills = listOf(
            RecurringBillEntity(
                id = "b_rent_real",
                title = "Apartment Rent",
                categoryId = "cat_rent",
                amount = 1_450.0,
                dueDayOfMonth = 25,
                lastPaidMonthKey = "",
            ),
            RecurringBillEntity(
                id = "b_pecol",
                title = "PECO Electric",
                categoryId = "cat_utilities",
                amount = 135.0,
                dueDayOfMonth = 22,
                lastPaidMonthKey = "",
            ),
        )
        val txs = listOf(
            BudgetTransactionEntity(
                id = "t_pay1",
                dateIso = "2026-12-04",
                monthKey = "2026-12",
                type = "INCOME",
                categoryId = "income",
                title = "Payroll Direct Dep",
                amount = 3_100.0,
                accountId = "acct_diamond_chk",
            ),
            BudgetTransactionEntity(
                id = "t_pay2",
                dateIso = "2026-12-18",
                monthKey = "2026-12",
                type = "INCOME",
                categoryId = "income",
                title = "Payroll Direct Dep",
                amount = 3_100.0,
                accountId = "acct_diamond_chk",
            ),
            BudgetTransactionEntity(
                id = "t_groc",
                dateIso = "2026-12-10",
                monthKey = "2026-12",
                type = "EXPENSE",
                categoryId = "cat_groceries",
                title = "Wegmans",
                amount = 420.0,
                accountId = "acct_diamond_chk",
            ),
        )

        val report = FlagshipV53Engine.evaluateThreeAccountSmartBudgetAndTransfers(
            eligibleAccounts = liveAccounts,
            recurringBills = bills,
            detectedRecurringBills = emptyList(),
            monthTransactions = txs,
            allEligibleTransactions = txs,
            categories = SeedData.defaultCategories(),
            goal = SeedData.zeroSlateHouseGoal(),
            selectedMonthKey = "2026-12",
            strategyModeRaw = "BALANCED_DEBT_AND_SAVE",
            funAllowancePercentRaw = 15,
            starterEmergencyShieldRaw = 1_000.0,
            today = LocalDate.of(2026, 12, 19),
        )

        assertTrue(report.hasVerifiedLiveAccounts)
        assertEquals(5_800.0, report.totalLiveLiquidCashDollars, 0.01)
        assertEquals(2_400.0, report.totalActiveDebtDollars, 0.01)
        assertTrue(report.hasHighAprDebt)
        assertNotNull(report.primaryTargetDebt)
        assertEquals("acct_diamond_visa", report.primaryTargetDebt?.accountId)

        // Conservation of live dollars across Bills + Fun + Savings + Immediate Debt-Kill
        val allocatedSum = report.billsBucket.recommendedTodayBalanceDollars +
            report.funBucket.recommendedTodayBalanceDollars +
            report.savingsBucket.recommendedTodayBalanceDollars +
            report.immediateExtraDebtKillTodayDollars
        assertEquals(report.totalLiveLiquidCashDollars, allocatedSum, 0.05)

        // Starter $1,000 Emergency Shield funded before debt attack, plus positive Fun & Debt-Kill
        assertTrue(report.starterShieldFundedAfterToday)
        assertTrue(report.savingsBucket.recommendedTodayBalanceDollars >= 1_000.0)
        assertTrue(report.funBucket.recommendedTodayBalanceDollars > 0.0)
        assertTrue(report.funWeeklySafeLimitDollars > 0.0)
        assertTrue(report.immediateExtraDebtKillTodayDollars > 0.0)

        // Accelerates debt payoff & saves real interest vs minimum payments only
        assertTrue(report.projectedMonthsToDebtFree < report.baselineMinOnlyMonthsToDebtFree)
        assertTrue(report.projectedInterestSavedDollars > 0.0)
        assertTrue(report.postDebtFreeMonthlySavingsPowerDollars > report.monthlySavingsTransferDollars)
        assertTrue(report.recommendedCategoryLimits.isNotEmpty())
    }

    @Test
    fun `3-Account Smart Budget routes 100 percent of post-Fun surplus to Savings when debt-free`() {
        val debtFreeAccounts = listOf(
            FinancialAccountEntity(
                id = "acct_chk_real",
                institutionName = "Diamond Credit Union",
                accountName = "Diamond Checking",
                accountType = "CHECKING",
                currentBalance = 4_000.0,
                includeInBudgetAndCash = true,
                connectionSource = "PLAID",
                lastSyncedLabel = "Live",
            ),
            FinancialAccountEntity(
                id = "acct_hysa_real",
                institutionName = "Diamond Credit Union",
                accountName = "Diamond House HYSA",
                accountType = "HOUSE_HYSA",
                currentBalance = 12_000.0,
                aprPercent = 4.35,
                includeInHouseFund = true,
                includeInBudgetAndCash = true,
                connectionSource = "PLAID",
                lastSyncedLabel = "Live",
            ),
        )
        val report = FlagshipV53Engine.evaluateThreeAccountSmartBudgetAndTransfers(
            eligibleAccounts = debtFreeAccounts,
            recurringBills = emptyList(),
            detectedRecurringBills = emptyList(),
            monthTransactions = emptyList(),
            allEligibleTransactions = emptyList(),
            categories = SeedData.defaultCategories(),
            goal = SeedData.zeroSlateHouseGoal().copy(monthlyNetTakeHome = 6_000.0, currentMonthlyRent = 1_500.0),
            selectedMonthKey = "2026-12",
            today = LocalDate.of(2026, 12, 15),
        )

        assertTrue(report.activeDebts.isEmpty())
        assertEquals(0.0, report.immediateExtraDebtKillTodayDollars, 0.01)
        assertEquals(0.0, report.monthlyExtraDebtKillDollars, 0.01)
        assertTrue(report.monthlySavingsTransferDollars > 0.0)
        assertEquals(
            16_000.0,
            report.billsBucket.recommendedTodayBalanceDollars +
                report.funBucket.recommendedTodayBalanceDollars +
                report.savingsBucket.recommendedTodayBalanceDollars,
            0.05,
        )
    }

    @Test
    fun `Complete 5-file Realtor and Loan-Officer zip dossier packs all 5 expected documents`() {
        val dummyBudget = FlagshipV53Engine.evaluateThreeAccountSmartBudgetAndTransfers(
            eligibleAccounts = emptyList(),
            recurringBills = emptyList(),
            detectedRecurringBills = emptyList(),
            monthTransactions = emptyList(),
            allEligibleTransactions = emptyList(),
            categories = SeedData.defaultCategories(),
            goal = SeedData.zeroSlateHouseGoal(),
            selectedMonthKey = "2026-12",
            today = LocalDate.of(2026, 12, 31),
        )
        val zipBytes = FlagshipV53Engine.buildCompleteDossierZipBytes(
            CompleteDossierPacketInput(
                generatedDateIso = "2026-12-31",
                goalName = "Boyertown PA Home Fund",
                targetHomePriceDollars = 415_000.0,
                downPaymentPercent = 20.0,
                verifiedLiquidCashDollars = 48_200.0,
                verifiedHouseSavedDollars = 41_000.0,
                cashToCloseNeededDollars = 97_500.0,
                ficoScore = 758,
                frontEndDtiPercent = 24.5,
                backEndDtiPercent = 29.0,
                qualifyingAnnualGrossDollars = 138_000.0,
                verifiedMonthlyNetDollars = 7_900.0,
                seasonedFundsSummaryLines = listOf("100% seasoned over trailing 60 days."),
                paClosingAndWireLines = listOf("Exact Final Wire: $88,410"),
                threeAccountBudgetReport = dummyBudget,
                checkbookCsvContent = "Date,Month,Type,Account,Category,Group,Title,Amount,Source,Note\n2026-12-20,2026-12,INCOME,Diamond,Income,INCOME,Payroll,3950.00,PLAID,\n",
            )
        )

        val entries = mutableMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                entries[entry.name] = zis.readBytes().toString(Charsets.UTF_8)
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        assertEquals(5, entries.size)
        assertTrue(entries.containsKey("01_PreApproval_And_Income_Summary.txt"))
        assertTrue(entries.containsKey("02_Seasoned_Funds_And_Gift_LOE.txt"))
        assertTrue(entries.containsKey("03_PA_Offer_And_Closing_Wire_Worksheet.txt"))
        assertTrue(entries.containsKey("04_Three_Account_Smart_Budget_And_Debt_Plan.txt"))
        assertTrue(entries.containsKey("05_Verified_Checkbook_Ledger.csv"))
        assertTrue(entries["01_PreApproval_And_Income_Summary.txt"]!!.contains("$415,000"))
        assertTrue(entries["05_Verified_Checkbook_Ledger.csv"]!!.contains("Payroll"))
    }

    @Test
    fun `7-day rolling snapshot pruner retains newest 7 files and context shortcuts adapt to live state`() {
        val tempDir = Files.createTempDirectory("hk_snaps_test").toFile()
        try {
            for (i in 1..10) {
                val f = java.io.File(tempDir, "snap_$i.json")
                f.writeText("{\"snapshotId\":\"snap_$i\"}")
                f.setLastModified(1_700_000_000_000L + i * 1_000L)
            }
            val retained = FlagshipV53Engine.pruneRollingSnapshotFiles(tempDir, maxRetainedCount = 7)
            assertEquals(7, retained.size)
            assertEquals("snap_10.json", retained.first().name)
            assertFalse(java.io.File(tempDir, "snap_1.json").exists())
            assertFalse(java.io.File(tempDir, "snap_3.json").exists())
        } finally {
            tempDir.deleteRecursively()
        }

        val paydayAndHomeownerShortcuts = FlagshipV53Engine.evaluateContextSmartShortcuts(
            hasActivePaydayBanner = true,
            isHomeownerModeActive = true,
            hasActiveDebts = true,
            hasSavedProperties = false,
        )
        assertEquals(4, paydayAndHomeownerShortcuts.size)
        assertEquals("hk_three_account_budget", paydayAndHomeownerShortcuts[0].shortcutId)
        assertEquals("3-Acct Debt Plan", paydayAndHomeownerShortcuts[0].shortLabel)
        assertEquals("hk_payday_split", paydayAndHomeownerShortcuts[1].shortcutId)
        assertEquals("hk_homeowner_equity", paydayAndHomeownerShortcuts[3].shortcutId)
    }
}
