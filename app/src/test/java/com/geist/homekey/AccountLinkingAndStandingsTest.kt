package com.geist.homekey

import com.geist.homekey.autopilot.PixelBankAlertListenerService
import com.geist.homekey.data.FinancialAccountEntity
import com.geist.homekey.data.SeedData
import com.geist.homekey.domain.BankStatementParser
import com.geist.homekey.domain.WhereIStandAnalyzer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountLinkingAndStandingsTest {

    @Test
    fun bankCsvParser_categorizesMerchantsFiltersCardPayoffTransfersAndDeduplicates() {
        val sampleCsv = """
            Transaction Date,Post Date,Description,Category,Type,Amount
            12/01/2026,12/01/2026,ACH CREDIT ADP PAYROLL,,Deposit,3950.00
            12/02/2026,12/02/2026,TST* CHIPOTLE 2841,Food & Drink,Sale,-18.45
            12/03/2026,12/03/2026,TRADER JOE'S #612,Groceries,Sale,-142.80
            12/04/2026,12/04/2026,NETFLIX.COM,Entertainment,Sale,-22.99
            12/05/2026,12/05/2026,AUTOPAY PAYMENT - THANK YOU,,Payment,-1250.00
        """.trimIndent()

        val firstPass = BankStatementParser.parseStatementContent(
            rawContent = sampleCsv,
            targetAccountId = "acct_chase_chk",
            targetAccountType = "CHECKING",
        )

        assertEquals("CSV", firstPass.detectedFormat)
        // 4 real transactions imported, 1 internal credit-card payment transfer skipped!
        assertEquals(4, firstPass.parsedTransactions.size)
        assertEquals(1, firstPass.skippedTransfersCount)

        val byCat = firstPass.parsedTransactions.associateBy { it.categoryId }
        assertEquals("INCOME", byCat["income"]?.type)
        assertEquals(3950.0, byCat["income"]?.amount ?: 0.0, 0.01)
        assertNotNull(byCat["cat_dining"])
        assertNotNull(byCat["cat_groceries"])
        assertNotNull(byCat["cat_subscriptions"])

        // Second pass with existingSyncIds skips 100% of duplicates
        val existingIds = firstPass.parsedTransactions.map { it.externalSyncId }.toSet()
        val secondPass = BankStatementParser.parseStatementContent(
            rawContent = sampleCsv,
            targetAccountId = "acct_chase_chk",
            targetAccountType = "CHECKING",
            existingSyncIds = existingIds,
        )
        assertEquals(0, secondPass.parsedTransactions.size)
        assertEquals(4, secondPass.skippedDuplicatesCount)
    }

    @Test
    fun bankOfxParser_extractsBalanceAccountMaskAndTransactions() {
        val sampleOfx = """
            OFXHEADER:100
            <OFX>
            <BANKMSGSRSV1><STMTTRNRS><STMTRS>
            <BANKACCTFROM><ACCTID>9988774821</ACCTID><ACCTTYPE>CHECKING</ACCTTYPE></BANKACCTFROM>
            <BANKTRANLIST>
            <STMTTRN><TRNTYPE>DEBIT<DTPOSTED>20261210120000<TRNAMT>-64.20<FITID>FIT001<NAME>SHELL OIL 57442</STMTTRN>
            <STMTTRN><TRNTYPE>CREDIT<DTPOSTED>20261215120000<TRNAMT>3850.00<FITID>FIT002<NAME>DIRECT DEP PAYROLL</STMTTRN>
            </BANKTRANLIST>
            <LEDGERBAL><BALAMT>6420.55<DTASOF>20261216</LEDGERBAL>
            </STMTRS></STMTTRNRS></BANKMSGSRSV1>
            </OFX>
        """.trimIndent()

        val res = BankStatementParser.parseStatementContent(
            rawContent = sampleOfx,
            targetAccountId = "acct_ofx",
            targetAccountType = "CHECKING",
        )
        assertEquals("OFX/QFX", res.detectedFormat)
        assertEquals("4821", res.detectedAccountMask)
        assertEquals(6420.55, res.detectedLedgerBalance ?: 0.0, 0.01)
        assertEquals(2, res.parsedTransactions.size)
    }

    @Test
    fun pixelNotificationParser_capturesGoogleWalletPurchasesAndIgnoresOtpNoise() {
        val walletTx = PixelBankAlertListenerService.parseNotificationPayload(
            pkg = "com.google.android.apps.walletnfcrel",
            title = "Whole Foods Market",
            body = "$86.40 with Visa ••7742",
        )
        assertNotNull(walletTx)
        assertEquals("EXPENSE", walletTx?.type)
        assertEquals("cat_groceries", walletTx?.categoryId)
        assertEquals(86.40, walletTx?.amount ?: 0.0, 0.01)

        val otpIgnored = PixelBankAlertListenerService.parseNotificationPayload(
            pkg = "com.chase.sig.android",
            title = "Chase Security",
            body = "Your one-time verification code for a $50.00 request is 839201",
        )
        assertNull(otpIgnored)
    }

    @Test
    fun whereIStandAnalyzer_computesNetWorthReadinessAndAutoBudgetPlan() {
        val goal = SeedData.defaultHouseGoal()
        val accounts = listOf(
            FinancialAccountEntity(
                id = "a1",
                institutionName = "Chase",
                accountName = "Checking",
                accountType = "CHECKING",
                currentBalance = 5_500.0,
            ),
            FinancialAccountEntity(
                id = "a2",
                institutionName = "Ally",
                accountName = "House HYSA",
                accountType = "HOUSE_HYSA",
                currentBalance = 32_000.0,
                aprPercent = 4.35,
                includeInHouseFund = true,
            ),
            FinancialAccountEntity(
                id = "a3",
                institutionName = "Capital One",
                accountName = "Visa",
                accountType = "CREDIT_CARD",
                currentBalance = 900.0,
                creditLimitOrOriginalPrincipal = 15_000.0,
                aprPercent = 22.9,
                minimumMonthlyPayment = 35.0,
            ),
        )
        val cats = SeedData.defaultCategories()
        val txs = SeedData.defaultSampleTransactions()
        val bills = SeedData.defaultRecurringBills("2026-12")

        val report = WhereIStandAnalyzer.analyze(goal, accounts, cats, txs, bills)

        assertEquals(32_000.0, report.totalHouseFundCash, 0.01)
        assertEquals(36_600.0, report.netWorth, 0.01)
        assertEquals(6.0, report.creditUtilizationPercent, 0.01)
        assertTrue(report.readinessScore in 50..100)
        assertTrue(report.autoBudgetPlan.recommendedMonthlyHouseSavings >= 1_000.0)
        assertEquals(32_000.0, report.autoBudgetPlan.syncedHouseFundBalance ?: 0.0, 0.01)
    }
}
