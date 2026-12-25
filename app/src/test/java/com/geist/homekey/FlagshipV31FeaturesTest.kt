package com.geist.homekey

import com.geist.homekey.data.BudgetTransactionEntity
import com.geist.homekey.data.FinancialAccountEntity
import com.geist.homekey.data.RecurringBillEntity
import com.geist.homekey.data.SeedData
import com.geist.homekey.domain.AnnualSinkingFundItem
import com.geist.homekey.domain.CheckbookAndCashFlowEngine
import com.geist.homekey.domain.FlagshipV31Engine
import com.geist.homekey.domain.HomeBuyerPowerTools
import com.geist.homekey.ui.HomeKeyUiState
import com.geist.homekey.util.HomeKeyCsvAndDossierExporter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class FlagshipV31FeaturesTest {

    @Test
    fun sharedListingParser_extractsRealtorTruliaZillowRedfin_compactPrices_andHoaAndTaxes() {
        // Realtor.com share payload with HOA and annual taxes
        val realtorPayload = """
            Check out this home on Realtor.com: $349,900 · 4 bd · 2.5 ba · 2,140 sqft · HOA: $95/mo · Property Taxes $4,920/yr
            https://www.realtor.com/realestateandhomes-detail/142-Oak-Ridge-Dr_Boyertown_PA_19512_M12345-67890
        """.trimIndent()
        val realtorDraft = HomeBuyerPowerTools.parseSharedListingText(realtorPayload)
        assertEquals("Realtor.com", realtorDraft.sourcePortal)
        assertEquals("142 Oak Ridge Dr, Boyertown, PA 19512", realtorDraft.address)
        assertEquals(349_900.0, realtorDraft.askingPrice ?: 0.0, 0.5)
        assertEquals(4, realtorDraft.bedrooms)
        assertEquals(2.5, realtorDraft.bathrooms ?: 0.0, 0.01)
        assertEquals(2_140, realtorDraft.sqft)
        assertEquals(95.0, realtorDraft.monthlyHoa ?: 0.0, 0.01)
        assertEquals(4_920.0, realtorDraft.annualPropertyTax ?: 0.0, 0.5)

        // Compact $365K notation + Trulia URL
        val truliaPayload = "Look at this home $365.5K 3 beds 2 baths 1,820 sq ft https://www.trulia.com/p/pa/phoenixville/88-schuylkill-rd-phoenixville-pa-19460--20881234"
        val truliaDraft = HomeBuyerPowerTools.parseSharedListingText(truliaPayload)
        assertEquals("Trulia", truliaDraft.sourcePortal)
        assertEquals(365_500.0, truliaDraft.askingPrice ?: 0.0, 0.5)
        assertTrue(truliaDraft.address.contains("88 Schuylkill Rd"))
        assertTrue(truliaDraft.address.contains("PA"))
    }

    @Test
    fun paydayRoutineDetector_neverInventsFakePaydays_andComputes14DayBillsAndSetAside() {
        val checking = FinancialAccountEntity(
            id = "acct_chk",
            institutionName = "Diamond Credit Union",
            accountName = "Diamond Checking",
            maskLast4 = "4412",
            accountType = "CHECKING",
            currentBalance = 2_450.0,
            includeInBudgetAndCash = true,
        )
        val bills = listOf(
            RecurringBillEntity(
                id = "b_rent",
                title = "Rent",
                categoryId = "cat_rent",
                amount = 950.0,
                dueDayOfMonth = 1,
            ),
            RecurringBillEntity(
                id = "b_elec",
                title = "PPL Electric",
                categoryId = "cat_utilities",
                amount = 150.0,
                dueDayOfMonth = 28,
            ),
        )
        val goal = SeedData.zeroSlateHouseGoal().copy(plannedMonthlyContribution = 1_000.0)

        // 1. Zero real INCOME transactions -> zero fake paydays!
        val emptyReport = FlagshipV31Engine.detectPaydayRoutine(
            eligibleAccounts = listOf(checking),
            eligibleTransactions = emptyList(),
            recurringBills = bills,
            goal = goal,
            dailySafeSpendAllowance = 48.0,
            acknowledgedPaydayTxId = "",
            today = LocalDate.of(2026, 12, 24),
        )
        assertFalse(emptyReport.hasDetectedRealPayday)
        assertFalse(emptyReport.isActiveBanner)

        // 2. Real Diamond paycheck landed yesterday -> active Payday Routine banner!
        val paydayTx = BudgetTransactionEntity(
            id = "tx_pay_dec23",
            dateIso = "2026-12-23",
            monthKey = "2026-12",
            type = "INCOME",
            categoryId = "income",
            title = "Employer Direct Deposit",
            amount = 2_600.0,
            accountId = "acct_chk",
        )
        val activeReport = FlagshipV31Engine.detectPaydayRoutine(
            eligibleAccounts = listOf(checking),
            eligibleTransactions = listOf(paydayTx),
            recurringBills = bills,
            goal = goal,
            dailySafeSpendAllowance = 52.0,
            acknowledgedPaydayTxId = "",
            today = LocalDate.of(2026, 12, 24),
        )
        assertTrue(activeReport.hasDetectedRealPayday)
        assertTrue(activeReport.isActiveBanner)
        assertEquals(1_100.0, activeReport.upcomingBills14dTotal, 0.01) // Dec 28 ($150) + Jan 1 ($950)
        assertEquals(2, activeReport.upcomingBills14dCount)
        assertEquals(1_350.0, activeReport.checkingAfterBills14d, 0.01) // $2,450 - $1,100
        assertTrue(activeReport.billsCoveredComfortably)
        assertTrue(activeReport.recommendedSafeSetAside >= 450.0)

        // 3. Acknowledged payday tucks banner away cleanly
        val ackReport = FlagshipV31Engine.detectPaydayRoutine(
            eligibleAccounts = listOf(checking),
            eligibleTransactions = listOf(paydayTx),
            recurringBills = bills,
            goal = goal,
            dailySafeSpendAllowance = 52.0,
            acknowledgedPaydayTxId = "tx_pay_dec23",
            today = LocalDate.of(2026, 12, 24),
        )
        assertFalse(ackReport.isActiveBanner)
    }

    @Test
    fun annualSinkingFundShield_computesMonthlyHoldback_andStrictlyCapsAtRealDiamondCash() {
        val items = listOf(
            AnnualSinkingFundItem(
                id = "s1",
                title = "PA Inspection & Tires",
                categoryLabel = "Auto",
                targetAmount = 600.0,
                dueMonthsAway = 6,
                savedSoFar = 300.0,
            ),
            AnnualSinkingFundItem(
                id = "s2",
                title = "Holiday Gifts",
                categoryLabel = "Family",
                targetAmount = 400.0,
                dueMonthsAway = 4,
                savedSoFar = 250.0,
            ),
        )

        val serialized = FlagshipV31Engine.serializeSinkingFunds(items)
        val parsed = FlagshipV31Engine.parseSinkingFunds(serialized)
        assertEquals(2, parsed.size)

        // User has $380 real unallocated Diamond cash, even though savedSoFar totals $550 -> strictly capped at $380!
        val report = FlagshipV31Engine.evaluateAnnualSinkingFunds(
            items = parsed,
            availableUnallocatedDiamondCash = 380.0,
        )
        assertEquals(1_000.0, report.totalTargetDollars, 0.01)
        assertEquals(550.0, report.totalRequestedSavedSoFar, 0.01)
        assertEquals(380.0, report.effectiveDiamondBackedSavedTotal, 0.01)
        assertTrue(report.isCappedByRealDiamondCash)
        assertEquals(0.0, report.spendableCashAfterSinkingFunds, 0.01)
        // Remaining: ($600-$300)/6 = $50/mo + ($400-$250)/4 = $37.50/mo -> $87.50/mo
        assertEquals(87.50, report.totalMonthlyHoldbackNeeded, 0.01)
        assertEquals(43.75, report.totalPerPaycheckHoldbackNeeded, 0.01)
    }

    @Test
    fun pmiDropOffAndCreditOptimizer_computesExact80And78LtvMonths_andExtraPrincipalSavings() {
        val goal = SeedData.zeroSlateHouseGoal().copy(
            targetHomePrice = 350_000.0,
            downPaymentPercent = 10.0,
            mortgageRate30Yr = 6.25,
            pmiRatePercent = 0.55,
        )
        val fico = HomeBuyerPowerTools.computeFicoAndUnderwritingReport(
            currentFicoScore = 725,
            goal = goal,
            eligibleAccounts = emptyList(),
            checkedKeysCsv = "",
        )
        val pmiReport = FlagshipV31Engine.evaluatePmiDropOffAndCreditOptimizer(
            homePrice = 350_000.0,
            downPaymentPercent = 10.0,
            annualInterestRatePercent = 6.25,
            termYears = 30,
            pmiRatePercent = 0.55,
            ficoReport = fico,
            startMonth = YearMonth.of(2027, 1),
        )

        assertTrue(pmiReport.hasPmi)
        assertTrue(pmiReport.monthlyPmiDollars > 120.0)
        assertTrue(pmiReport.monthsTo80LtvRequest in 60..115)
        assertTrue(pmiReport.monthsTo78LtvAutoDrop > pmiReport.monthsTo80LtvRequest)
        assertTrue(pmiReport.acceleratedMonthsTo80LtvWith100Extra < pmiReport.monthsTo80LtvRequest)
        assertTrue(pmiReport.pmiDollarsSavedWith100Extra > 1_500.0)
        assertTrue(pmiReport.hasNextFicoUpgrade)
        assertTrue(pmiReport.nextFicoMonthlySavings > 20.0)

        // 20% down -> $0 PMI on Day 1
        val noPmi = FlagshipV31Engine.evaluatePmiDropOffAndCreditOptimizer(
            homePrice = 350_000.0,
            downPaymentPercent = 20.0,
            annualInterestRatePercent = 6.25,
            termYears = 30,
            pmiRatePercent = 0.55,
            ficoReport = fico,
        )
        assertFalse(noPmi.hasPmi)
        assertEquals(0.0, noPmi.monthlyPmiDollars, 0.001)
    }

    @Test
    fun biWeeklyAndAmortization_shavesYearsAndInterest_andBuildsEquityMilestones() {
        val report = FlagshipV31Engine.evaluateBiWeeklyAndAmortization(
            homePrice = 360_000.0,
            downPaymentPercent = 10.0,
            annualInterestRatePercent = 6.38,
            termYears = 30,
            rate15YrBenchmarkPercent = 5.72,
        )

        assertEquals(4, report.strategies.size)
        val std = report.strategies.first { it.key == "STANDARD" }
        val biWeekly = report.strategies.first { it.key == "BIWEEKLY" }
        val plus100 = report.strategies.first { it.key == "PLUS_100" }
        val term15 = report.strategies.first { it.key == "TERM_15" }

        assertEquals(360, std.payoffMonths)
        // Bi-weekly on ~6.38% 30-yr shaves ~55-70 months (~4.5 to 5.8 years) & saves > $70k interest!
        assertTrue(biWeekly.monthsShavedVsStandard in 48..80)
        assertTrue(biWeekly.interestSavedVsStandard > 65_000.0)
        assertTrue(plus100.interestSavedVsStandard > 35_000.0)
        assertEquals(180, term15.payoffMonths)
        assertEquals(31, report.yearlyPoints.size)
        assertTrue(report.equityYear10 > report.equityYear5)
        assertEquals(360_000.0, report.yearlyPoints.last().homeEquityDollars, 0.5)
    }

    @Test
    fun checkbookCsvAndHtmlExporter_escapesCommasAndQuotes_andRespectsPrivacyMasking() {
        val checking = FinancialAccountEntity(
            id = "acct_chk",
            institutionName = "Diamond Credit Union",
            accountName = "Diamond Checking",
            maskLast4 = "4412",
            accountType = "CHECKING",
            currentBalance = 1_289.00,
            includeInBudgetAndCash = true,
        )
        val txs = listOf(
            BudgetTransactionEntity(
                id = "tx_csv_1",
                dateIso = "2026-12-24",
                monthKey = "2026-12",
                type = "EXPENSE",
                categoryId = "cat_groceries",
                title = "Wegmans, Oaks \"Market\"",
                amount = 84.35,
                note = "Check #1050, weekly food",
                accountId = "acct_chk",
            )
        )
        val reg = CheckbookAndCashFlowEngine.buildRegisterReport(
            monthTransactions = txs,
            allEligibleTransactions = txs,
            eligibleAccounts = listOf(checking),
            categories = SeedData.defaultCategories(),
        )

        val csvPlain = HomeKeyCsvAndDossierExporter.buildCheckbookCsvText(reg.entries, maskAmounts = false)
        assertTrue(csvPlain.contains("\"Wegmans, Oaks \"\"Market\"\"\""))
        assertTrue(csvPlain.contains("84.35"))
        assertTrue(csvPlain.contains("1050"))

        val csvMasked = HomeKeyCsvAndDossierExporter.buildCheckbookCsvText(reg.entries, maskAmounts = true)
        assertFalse(csvMasked.contains("84.35"))
        assertTrue(csvMasked.contains("MASKED"))

        val htmlMasked = HomeKeyCsvAndDossierExporter.buildReadinessHtmlSnapshot(
            state = HomeKeyUiState(checkbookReport = reg),
            hideExactBalances = true,
            generatedDateIso = "2026-12-24",
        )
        assertFalse(htmlMasked.contains("1,289.00"))
        assertTrue(htmlMasked.contains("••••••"))
    }

    @Test
    fun appUpdaterWatchExtractor_picksWatchApkAndNeverPicksPhoneApk() {
        val releaseObj = org.json.JSONObject(
            """
            {
              "tag_name": "v3.1.1",
              "assets": [
                {"name": "HomeKeyBudget.apk", "browser_download_url": "https://example.com/HomeKeyBudget.apk"},
                {"name": "Watch-HomeKeyBudget-PixelWatch4.apk", "browser_download_url": "https://example.com/Watch-HomeKeyBudget-PixelWatch4.apk"}
              ]
            }
            """.trimIndent()
        )
        val watchUrl = com.geist.homekey.network.AppUpdater.extractWatchApkAssetUrl(
            json = releaseObj,
            cleanedRepo = "geisty3-design/homekey-budget-android",
            tagName = "v3.1.1",
        )
        assertEquals("https://example.com/Watch-HomeKeyBudget-PixelWatch4.apk", watchUrl)
        assertFalse(com.geist.homekey.network.AppUpdater.isWatchApkAssetName("HomeKeyBudget.apk"))
        assertTrue(com.geist.homekey.network.AppUpdater.isWatchApkAssetName("Watch-HomeKeyBudget-PixelWatch4.apk"))
    }
}
