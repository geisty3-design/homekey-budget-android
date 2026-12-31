package com.geist.homekey

import com.geist.homekey.data.BudgetTransactionEntity
import com.geist.homekey.data.SeedData
import com.geist.homekey.domain.FlagshipV52Engine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class Wave9OcrAndAnalystV52Test {

    @Test
    fun `paystub OCR separates base pay from overtime under Fannie-Freddie 24-month rule`() {
        val samplePaystubOcr = """
            EMPLOYER: KEYSTONE ENGINEERING GROUP
            PAY FREQUENCY: BI-WEEKLY
            Regular Pay        $3,600.00
            Overtime Pay         $550.00
            Total Gross Pay    $4,150.00
            Net Pay            $2,890.00
        """.trimIndent()

        val without24Mo = FlagshipV52Engine.parseAndVerifyPaystubOrW2Income(
            rawOcrText = samplePaystubOcr,
            has24MonthVariableHistory = false,
            existingMonthlyDebtsDollars = 350.0,
            activeMortgageRatePercent = 6.25,
            downPaymentPercent = 20.0,
        )
        assertTrue(without24Mo.hasScannedText)
        assertEquals("PAYSTUB", without24Mo.detectedDocType)
        assertEquals("BIWEEKLY", without24Mo.detectedPayFrequency)
        assertEquals(3_600.0, without24Mo.extractedPeriodBaseGrossDollars, 0.01)
        assertEquals(550.0, without24Mo.extractedPeriodOvertimeBonusDollars, 0.01)
        assertEquals(7_800.0, without24Mo.baseOnlyQualifyingMonthlyGrossDollars, 0.01) // 3600 * 26 / 12
        assertEquals(8_991.67, without24Mo.fullWith24MoVariableMonthlyGrossDollars, 0.02) // 4150 * 26 / 12
        assertTrue(without24Mo.maxHomeBuyingPowerWithVariableDollars > without24Mo.maxHomeBuyingPowerBaseOnlyDollars)
    }

    @Test
    fun `printed bank statement OCR extracts valid rows, detects credits, and skips duplicates`() {
        val existing = listOf(
            BudgetTransactionEntity(
                id = "e1",
                dateIso = "2026-12-18",
                monthKey = "2026-12",
                type = "EXPENSE",
                categoryId = "cat_groceries",
                title = "GIANT FOOD #6421",
                amount = 94.32,
            )
        )
        val ocrLines = """
            Beginning Balance 4,210.00
            12/18/2026 GIANT FOOD #6421 94.32
            12/20/2026 WAWA 8042 PHOENIXVILLE 38.50
            12/24/2026 PAYROLL DIRECT DEP 2,950.00 CR
            Ending Balance 7,027.18
        """.trimIndent()

        val report = FlagshipV52Engine.parseBankStatementOcrRows(
            rawStatementText = ocrLines,
            existingTransactions = existing,
            categories = SeedData.defaultCategories(),
            referenceYear = 2026,
        )
        assertEquals(3, report.parsedRows.size)
        assertEquals(2, report.newImportableCount)
        assertEquals(1, report.duplicateSkippedCount)
        assertEquals(38.50, report.totalNewExpensesDollars, 0.01)
        assertEquals(2_950.00, report.totalNewIncomeDollars, 0.01)
    }

    @Test
    fun `offline Ask My Checkbook answers merchant totals, averages, and largest expenses deterministically`() {
        val cats = SeedData.defaultCategories()
        val txs = listOf(
            BudgetTransactionEntity(id = "1", dateIso = "2026-11-10", monthKey = "2026-11", type = "EXPENSE", categoryId = "cat_transport", title = "Wawa #8042", amount = 42.00),
            BudgetTransactionEntity(id = "2", dateIso = "2026-12-05", monthKey = "2026-12", type = "EXPENSE", categoryId = "cat_transport", title = "Wawa #8042", amount = 18.00),
            BudgetTransactionEntity(id = "3", dateIso = "2026-12-14", monthKey = "2026-12", type = "EXPENSE", categoryId = "cat_utilities", title = "PPL Electric", amount = 164.00),
            BudgetTransactionEntity(id = "4", dateIso = "2026-11-14", monthKey = "2026-11", type = "EXPENSE", categoryId = "cat_utilities", title = "PPL Electric", amount = 136.00),
        )

        val wawa = FlagshipV52Engine.answerOfflineCheckbookQuery(
            rawQuery = "Total at Wawa in 2026",
            allEligibleTransactions = txs,
            categories = cats,
            today = LocalDate.of(2026, 12, 30),
        )
        assertEquals(60.0, wawa.primaryDollarFigure, 0.01)
        assertEquals(2, wawa.matchedTransactionCount)

        val avgPpl = FlagshipV52Engine.answerOfflineCheckbookQuery(
            rawQuery = "Average PPL Electric",
            allEligibleTransactions = txs,
            categories = cats,
            today = LocalDate.of(2026, 12, 30),
        )
        assertEquals(150.0, avgPpl.primaryDollarFigure, 0.01)

        val biggest = FlagshipV52Engine.answerOfflineCheckbookQuery(
            rawQuery = "Largest expense this month",
            allEligibleTransactions = txs,
            categories = cats,
            today = LocalDate.of(2026, 12, 30),
        )
        assertEquals(164.0, biggest.primaryDollarFigure, 0.01)
    }

    @Test
    fun `PA seller disclosure OCR flags real hazards while ignoring negated No checkboxes and auto-tuner locks Home goal first`() {
        val disclosure = """
            Section 4: Basement & Crawlspace — Seller notes minor water seepage after hurricane remnants in 2023.
            Section 8: Electrical — No knob and tube. 200-amp breaker installed 2019.
            Section 12: Fuel Tank — Seller aware of abandoned underground storage tank in side yard.
            Section 16: Environmental — Prior radon test measured 6.2 pCi/L.
        """.trimIndent()

        val scan = FlagshipV52Engine.scanPaSellerDisclosureRedFlags(disclosure)
        assertEquals("HIGH_RISK_INSPECT", scan.riskGrade)
        assertTrue(scan.hits.any { it.code == "BASEMENT_WATER_SEEPAGE" })
        assertTrue(scan.hits.any { it.code == "UNDERGROUND_OIL_TANK" })
        assertTrue(scan.hits.any { it.code == "RADON_ENVIRONMENTAL" })
        // Must NOT trigger false positive on "No knob and tube"!
        assertFalse(scan.hits.any { it.code == "LEGACY_WIRING_HAZARD" })

        // Trailing-3-Month Auto-Tuner locks Home HYSA goal first
        val txs = listOf(
            BudgetTransactionEntity(id = "a", dateIso = "2026-10-10", monthKey = "2026-10", type = "EXPENSE", categoryId = "cat_dining", title = "Cafe", amount = 650.0),
            BudgetTransactionEntity(id = "b", dateIso = "2026-11-10", monthKey = "2026-11", type = "EXPENSE", categoryId = "cat_dining", title = "Cafe", amount = 610.0),
            BudgetTransactionEntity(id = "c", dateIso = "2026-12-10", monthKey = "2026-12", type = "EXPENSE", categoryId = "cat_dining", title = "Cafe", amount = 630.0),
        )
        val goal = SeedData.defaultHouseGoal().copy(plannedMonthlyContribution = 1_500.0)
        val tuner = FlagshipV52Engine.evaluateTrailing3MonthEnvelopeAutoTuner(
            allEligibleTransactions = txs,
            categories = SeedData.defaultCategories(),
            goal = goal,
            verifiedAvgMonthlyIncomeDollars = 7_500.0,
            referenceMonth = YearMonth.of(2026, 12),
        )
        assertEquals(3, tuner.monthsAnalyzedCount)
        assertEquals(1_500.0, tuner.lockedMonthlyHomeGoalDollars, 0.01)
        assertEquals(6_000.0, tuner.spendableEnvelopeCeilingDollars, 0.01)
    }
}
