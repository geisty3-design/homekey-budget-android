package com.geist.homekey

import com.geist.homekey.autopilot.PixelBankAlertListenerService
import com.geist.homekey.data.FinancialAccountEntity
import com.geist.homekey.data.SeedData
import com.geist.homekey.domain.BankStatementParser
import com.geist.homekey.domain.WhereIStandAnalyzer
import com.geist.homekey.network.LiveBankConnectorClient
import com.geist.homekey.network.PlaidBuildDefaults
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountLinkingAndStandingsTest {

    @Test
    fun xorDecoder_roundTripsSamplePlaidCredentials() {
        val mask = byteArrayOf(0x5A, 0x3C, 0x71, 0x19)
        val maskHex = mask.joinToString("") { "%02x".format(it.toInt() and 0xFF) }
        val sample = "sample_plaid_hex_0123456789abcdef"
        val encodedHex = sample.toByteArray(Charsets.UTF_8).indices.joinToString("") { idx ->
            val b = sample.toByteArray(Charsets.UTF_8)[idx].toInt() and 0xFF
            val m = mask[idx % mask.size].toInt() and 0xFF
            "%02x".format(b xor m)
        }
        assertEquals(sample, PlaidBuildDefaults.decodeXorHex(encodedHex, maskHex))
    }

    @Test
    fun plaidParser_mapsAccountsCreditLimitsAndTransactionsSyncSignConvention() {
        val accountsJson = JSONObject(
            """
            {
              "accounts": [
                {
                  "account_id": "plaid_chk_1",
                  "name": "Plaid Checking",
                  "mask": "0000",
                  "type": "depository",
                  "subtype": "checking",
                  "balances": { "current": 6200.50, "available": 6100.50 }
                },
                {
                  "account_id": "plaid_hysa_1",
                  "name": "House Down Payment Savings",
                  "mask": "1111",
                  "type": "depository",
                  "subtype": "savings",
                  "balances": { "current": 34500.00 }
                },
                {
                  "account_id": "plaid_cc_1",
                  "name": "Plaid Sapphire Credit Card",
                  "mask": "3333",
                  "type": "credit",
                  "subtype": "credit card",
                  "balances": { "current": 1200.00, "limit": 15000.00 }
                }
              ]
            }
            """.trimIndent()
        )

        val parsedAccounts = LiveBankConnectorClient.parsePlaidAccountsJson(
            accountsRoot = accountsJson,
            institutionName = "Chase",
            existingAccountsByExtId = emptyMap(),
        )
        assertEquals(3, parsedAccounts.size)
        assertEquals("HOUSE_HYSA", parsedAccounts[1].accountType)
        assertTrue(parsedAccounts[1].includeInHouseFund)
        assertEquals("CREDIT_CARD", parsedAccounts[2].accountType)
        assertEquals(15_000.0, parsedAccounts[2].creditLimitOrOriginalPrincipal, 0.01)

        val byPlaidId = parsedAccounts.associateBy { it.externalAccountId.removePrefix("plaid_") }
        val syncJson = JSONObject(
            """
            {
              "added": [
                {
                  "transaction_id": "tx_out_grocery",
                  "account_id": "plaid_cc_1",
                  "date": "2026-12-12",
                  "amount": 134.80,
                  "merchant_name": "Trader Joe's",
                  "name": "TRADER JOES #612",
                  "pending": false,
                  "personal_finance_category": { "primary": "FOOD_AND_DRINK" }
                },
                {
                  "transaction_id": "tx_in_payroll",
                  "account_id": "plaid_chk_1",
                  "date": "2026-12-15",
                  "amount": -4100.00,
                  "name": "ADP PAYROLL DIRECT DEP",
                  "pending": false,
                  "personal_finance_category": { "primary": "INCOME" }
                },
                {
                  "transaction_id": "tx_card_autopay",
                  "account_id": "plaid_chk_1",
                  "date": "2026-12-16",
                  "amount": 1200.00,
                  "name": "AUTOMATIC PAYMENT - THANK YOU",
                  "pending": false,
                  "personal_finance_category": { "primary": "TRANSFER_OUT" }
                }
              ],
              "modified": [],
              "removed": [
                { "transaction_id": "tx_reversed_old" }
              ],
              "next_cursor": "cursor_page_2",
              "has_more": false
            }
            """.trimIndent()
        )

        val (upserts, removedIds) = LiveBankConnectorClient.parsePlaidTransactionsSyncPage(
            syncRoot = syncJson,
            accountMapByPlaidId = byPlaidId,
            institutionName = "Chase",
        )

        // Positive Plaid amount -> EXPENSE; Negative Plaid amount -> INCOME; Credit card autopay transfer skipped!
        assertEquals(2, upserts.size)
        val grocery = upserts.first { it.externalSyncId == "plaid_tx_tx_out_grocery" }
        val payroll = upserts.first { it.externalSyncId == "plaid_tx_tx_in_payroll" }
        assertEquals("EXPENSE", grocery.type)
        assertEquals("cat_groceries", grocery.categoryId)
        assertEquals(134.80, grocery.amount, 0.01)
        assertEquals("INCOME", payroll.type)
        assertEquals(4100.0, payroll.amount, 0.01)
        assertEquals(listOf("plaid_tx_tx_reversed_old"), removedIds)
    }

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
        assertEquals(4, firstPass.parsedTransactions.size)
        assertEquals(1, firstPass.skippedTransfersCount)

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

    @Test
    fun googleWorkspaceBridge_classifiesGmailAndCalendarAndBuildsSchedulePayloads() {
        val (houseTag, houseAmt) = com.geist.homekey.network.GoogleWorkspaceBridge.classifyCalendarEventForBudget(
            title = "Open House Tour & Lender Pre-Approval",
            description = "Target price $425,000",
        )
        assertEquals("HOUSE", houseTag)
        assertEquals(425_000.0, houseAmt ?: 0.0, 0.01)

        val (spendTag, spendAmt) = com.geist.homekey.network.GoogleWorkspaceBridge.classifyCalendarEventForBudget(
            title = "Anniversary Dinner Reservation ($180)",
            description = "",
        )
        assertEquals("SPEND_HEADS_UP", spendTag)
        assertEquals(180.0, spendAmt ?: 0.0, 0.01)

        val (gmailCat, gmailAmt) = com.geist.homekey.network.GoogleWorkspaceBridge.classifyFinancialGmailThread(
            subject = "Your PECO Electric statement is ready - Payment Due $142.65",
            from = "PECO Billing",
            snippet = "AutoPay scheduled for Dec 24 for $142.65",
        )
        assertEquals("BILL_DUE", gmailCat)
        assertEquals(142.65, gmailAmt ?: 0.0, 0.01)

        val calApiJson = JSONObject(
            """
            {
              "items": [
                {
                  "id": "ev_1",
                  "status": "confirmed",
                  "summary": "💳 Bill Due: Rent ($1,950)",
                  "description": "Monthly rent\n[HOMEKEY_ID:bill_rent_2026-12]",
                  "start": { "date": "2026-12-28" },
                  "end": { "date": "2026-12-29" }
                },
                {
                  "id": "ev_cancelled",
                  "status": "cancelled",
                  "summary": "Old Event",
                  "start": { "date": "2026-12-28" }
                }
              ]
            }
            """.trimIndent()
        )
        val parsedEvents = com.geist.homekey.network.GoogleWorkspaceBridge.parseGoogleCalendarApiEventsJson(
            eventsJson = calApiJson,
            accountEmail = "geisty3@gmail.com",
            calendarName = "Primary",
        )
        assertEquals(1, parsedEvents.size)
        assertEquals("BILL", parsedEvents[0].budgetTag)
        assertEquals("bill_rent_2026-12", parsedEvents[0].homeKeySyncKey)
        assertEquals(1950.0, parsedEvents[0].estimatedAmount ?: 0.0, 0.01)

        val goal = SeedData.defaultHouseGoal()
        val cash = com.geist.homekey.domain.HomeSavingsCalculator.computeCashToClose(goal)
        val timeline = com.geist.homekey.domain.HomeSavingsCalculator.projectSavingsTimeline(
            currentSaved = goal.currentSavedAmount,
            totalTarget = cash.totalCashNeeded,
            monthlyContribution = goal.plannedMonthlyContribution,
            annualApyPercent = goal.hysaApyPercent,
            targetBuyDateIso = goal.targetBuyDateIso,
        )
        val bills = SeedData.defaultRecurringBills("2026-12")
        val payloads = com.geist.homekey.network.GoogleWorkspaceBridge.buildBudgetScheduleCalendarPayloads(
            goal = goal,
            cashToClose = cash,
            timeline = timeline,
            recurringBills = bills,
            today = java.time.LocalDate.of(2026, 12, 19),
        )
        assertTrue(payloads.any { it.syncKey.startsWith("bill_") })
        assertTrue(payloads.any { it.syncKey.startsWith("house_sweep_") })
        assertTrue(payloads.any { it.syncKey == "house_keys_projected_target" })
    }
}
