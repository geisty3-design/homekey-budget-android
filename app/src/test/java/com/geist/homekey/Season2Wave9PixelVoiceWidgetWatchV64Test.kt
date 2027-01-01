package com.geist.homekey

import com.geist.homekey.data.BudgetTransactionEntity
import com.geist.homekey.data.FinancialAccountEntity
import com.geist.homekey.data.RecurringBillEntity
import com.geist.homekey.data.SeedData
import com.geist.homekey.domain.FlagshipV53Engine
import com.geist.homekey.domain.FlagshipV54Engine
import com.geist.homekey.domain.FlagshipV64Engine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class Season2Wave9PixelVoiceWidgetWatchV64Test {

    @Test
    fun `Wave 9 Voice Quick-Log, 4x1 3-Account Ribbon Widget, Opt-In Clipboard Quick-Test, Watch Haptic Nudges, Sunlight Mode & SQLite Integrity Auditor work end-to-end`() {
        val cats = SeedData.defaultCategories()
        val goal = SeedData.zeroSlateHouseGoal().copy(
            targetHomePrice = 390_000.0,
            downPaymentPercent = 20.0,
            mortgageRate30Yr = 6.25,
            grossAnnualIncome = 108_000.0,
            monthlyNetTakeHome = 6_400.0,
        )
        val accounts = listOf(
            FinancialAccountEntity(
                id = "acct_chk",
                institutionName = "Diamond Credit Union",
                accountName = "Diamond Checking",
                accountType = "CHECKING",
                currentBalance = 5_200.0,
                includeInHouseFund = false,
            )
        )
        val bills = listOf(
            RecurringBillEntity(
                id = "bill_peco",
                title = "PECO Electric",
                categoryId = "cat_utilities",
                amount = 185.0,
                dueDayOfMonth = 16, // Due tomorrow relative to Jan 15!
                autoPay = true,
                lastPaidMonthKey = "2026-12",
            )
        )
        val txs = listOf(
            BudgetTransactionEntity(
                id = "tx_pay",
                dateIso = "2027-01-08",
                monthKey = "2027-01",
                type = "INCOME",
                categoryId = "income",
                title = "PAYROLL DIRECT DEP",
                amount = 3_200.0,
                accountId = "acct_chk",
                externalSyncId = "plaid_tx_1001",
            ),
            BudgetTransactionEntity(
                id = "tx_fun_heavy",
                dateIso = "2027-01-11",
                monthKey = "2027-01",
                type = "EXPENSE",
                categoryId = "cat_dining",
                title = "FRIDAY STEAKHOUSE",
                amount = 860.0,
                accountId = "acct_chk",
                externalSyncId = "plaid_tx_1002",
            ),
        )

        val today = LocalDate.of(2027, 1, 15)
        val threeAcct = FlagshipV53Engine.evaluateThreeAccountSmartBudgetAndTransfers(
            eligibleAccounts = accounts,
            recurringBills = bills,
            detectedRecurringBills = emptyList(),
            monthTransactions = txs,
            allEligibleTransactions = txs,
            categories = cats,
            goal = goal,
            selectedMonthKey = "2027-01",
            today = today,
        )
        val wave1 = FlagshipV54Engine.evaluateWave1ThreeAccountAutopilot(
            threeAcctReport = threeAcct,
            allEligibleTransactions = txs,
            recurringBills = bills,
            detectedRecurringBills = emptyList(),
            houseDeposits = emptyList(),
            categories = cats,
            goal = goal,
            today = today,
        )

        val bundle = FlagshipV64Engine.evaluateWave9PixelVoiceWidgetWatch(
            lastVoiceTranscript = "Log 38 dollars and 50 cents at Wawa for gas",
            clipboardOptInEnabled = true,
            lastInspectedClipboardText = "412 Creek Rd, Gilbertsville, PA 19525 · Listed at $395,000",
            watchHapticsEnabled = true,
            themeMode = "sunlight",
            goal = goal,
            activeMortgageRatePercent = 6.25,
            eligibleAccounts = accounts,
            allEligibleTransactions = txs,
            categories = cats,
            recurringBills = bills,
            houseDeposits = emptyList(),
            threeAcctReport = threeAcct,
            wave1Autopilot = wave1,
            rollingSnapshotCount = 5,
            pendingOfflineSyncCount = 0,
            diamondOnlyModeEnabled = true,
            privacyBlur = false,
            today = today,
        )

        // 1. Voice Quick-Log parses spoken dollars + cents + merchant
        assertEquals("LOG_TRANSACTION", bundle.lastVoiceResult.intentKind)
        assertEquals(38.50, bundle.lastVoiceResult.amountDollars, 0.01)
        assertTrue(bundle.lastVoiceResult.cleanMerchantOrTitle.contains("Wawa", ignoreCase = true))
        assertTrue(bundle.lastVoiceResult.isReadyToCommitTx)

        // 1b. Voice "Ask My Checkbook" answers Fun account balance question directly
        val spokenQuery = FlagshipV64Engine.parseSpokenVoiceCommand(
            transcript = "How much is left in my Fun account?",
            categories = cats,
            allEligibleTransactions = txs,
            threeAcctReport = threeAcct,
            wave1Autopilot = wave1,
        )
        assertEquals("ASK_CHECKBOOK_QUERY", spokenQuery.intentKind)
        assertFalse(spokenQuery.isReadyToCommitTx)
        assertTrue(spokenQuery.spokenAnswerText.contains("Fun Account"))

        // 2. 4x1 3-Account Live Ribbon Widget model populates Bills, Fun & Save/Debt values
        assertTrue(bundle.ribbonWidgetModel.billsDisplayValue.startsWith("$"))
        assertTrue(bundle.ribbonWidgetModel.saveDebtDisplayValue.startsWith("$"))

        // 3. Opt-In Clipboard Quick-Test parses PA address + $395,000 price & computes PITI
        assertEquals("PA_HOME_PRICE", bundle.clipboardQuickTestReport.detectedKind)
        assertEquals(395_000.0, bundle.clipboardQuickTestReport.detectedHomePriceDollars, 0.01)
        assertTrue(bundle.clipboardQuickTestReport.instantMonthlyPitiDollars > 1_800.0)

        // 4. Pixel Watch 4 Gentle Haptic Nudge triggers on Bill-Eve (PECO due Jan 16)
        assertTrue(bundle.watchHapticEvaluation.hasBillDueTomorrow)
        assertTrue(bundle.watchHapticEvaluation.shouldTriggerGentleWristTick)
        assertTrue(bundle.watchHapticEvaluation.alertSignature.contains("BILLEVE:2027-01-16:bill_peco"))

        // 5. Outdoor Sunlight High-Contrast Mode flag
        assertTrue(bundle.isSunlightHighContrastActive)

        // 6. Offline SQLite Vault Integrity Auditor scores 100/100 on clean ledger
        assertEquals(100, bundle.vaultIntegrityReport.healthScoreOutOf100)
        assertEquals(0, bundle.vaultIntegrityReport.duplicateExternalIdCount)
    }
}
