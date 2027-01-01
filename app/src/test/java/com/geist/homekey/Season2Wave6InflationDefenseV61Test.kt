package com.geist.homekey

import com.geist.homekey.data.BudgetTransactionEntity
import com.geist.homekey.data.SeedData
import com.geist.homekey.domain.FlagshipV56Engine
import com.geist.homekey.domain.FlagshipV61Engine
import com.geist.homekey.domain.HomeSavingsCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class Season2Wave6InflationDefenseV61Test {

    @Test
    fun `Wave 6 Grocery Comparator, Cook More Nights, Convenience Tax, Fuel Cost-Per-Mile, Pay Raise & Lean Benchmarks work off real Checkbook`() {
        val goal = SeedData.zeroSlateHouseGoal().copy(
            targetHomePrice = 380_000.0,
            currentSavedAmount = 30_000.0,
            plannedMonthlyContribution = 1_200.0,
        )
        val txs = listOf(
            // Oct 2026 Paychecks ($2,500)
            BudgetTransactionEntity(id = "r1", dateIso = "2026-10-09", monthKey = "2026-10", type = "INCOME", categoryId = "income", title = "PAYROLL DIRECT DEP", amount = 2_500.0, accountId = "acct_chk"),
            BudgetTransactionEntity(id = "r2", dateIso = "2026-10-23", monthKey = "2026-10", type = "INCOME", categoryId = "income", title = "PAYROLL DIRECT DEP", amount = 2_500.0, accountId = "acct_chk"),
            BudgetTransactionEntity(id = "r3", dateIso = "2026-10-12", monthKey = "2026-10", type = "EXPENSE", categoryId = "cat_groceries", title = "ALDI #412", amount = 380.0, accountId = "acct_chk"),
            BudgetTransactionEntity(id = "r4", dateIso = "2026-10-18", monthKey = "2026-10", type = "EXPENSE", categoryId = "cat_dining", title = "DOORDASH CHIPOTLE", amount = 140.0, accountId = "acct_chk"),
            BudgetTransactionEntity(id = "r5", dateIso = "2026-10-22", monthKey = "2026-10", type = "EXPENSE", categoryId = "cat_transport", title = "WAWA 8042", amount = 165.0, accountId = "acct_chk"),
            // Dec 2026 Paychecks with +$180/paycheck Raise! ($2,680)
            BudgetTransactionEntity(id = "r6", dateIso = "2026-12-04", monthKey = "2026-12", type = "INCOME", categoryId = "income", title = "PAYROLL DIRECT DEP", amount = 2_680.0, accountId = "acct_chk"),
            BudgetTransactionEntity(id = "r7", dateIso = "2026-12-18", monthKey = "2026-12", type = "INCOME", categoryId = "income", title = "PAYROLL DIRECT DEP", amount = 2_680.0, accountId = "acct_chk"),
            BudgetTransactionEntity(id = "r8", dateIso = "2026-12-10", monthKey = "2026-12", type = "EXPENSE", categoryId = "cat_groceries", title = "WEGMANS #044", amount = 510.0, accountId = "acct_chk"),
            BudgetTransactionEntity(id = "r9", dateIso = "2026-12-14", monthKey = "2026-12", type = "EXPENSE", categoryId = "cat_dining", title = "DOORDASH THAI", amount = 280.0, accountId = "acct_chk"),
            BudgetTransactionEntity(id = "r10", dateIso = "2026-12-16", monthKey = "2026-12", type = "EXPENSE", categoryId = "cat_fun", title = "WAWA 0193", amount = 11.50, accountId = "acct_chk"),
            BudgetTransactionEntity(id = "r11", dateIso = "2026-12-20", monthKey = "2026-12", type = "EXPENSE", categoryId = "cat_transport", title = "SHEETZ #210", amount = 195.0, accountId = "acct_chk"),
        )
        val ocrJsonStep1 = FlagshipV56Engine.upsertReceiptOcrIndexJson(
            existingRawJson = "{}",
            key = "r3",
            extractedOcrText = "ALDI ORGANIC EGGS 3.29 WHOLE MILK 2.89",
        )
        val ocrJson = FlagshipV56Engine.upsertReceiptOcrIndexJson(
            existingRawJson = ocrJsonStep1,
            key = "r8",
            extractedOcrText = "WEGMANS ORGANIC EGGS 4.49 WHOLE MILK 3.39",
        )

        val bundle = FlagshipV61Engine.evaluateWave6InflationDefense(
            allEligibleTransactions = txs,
            categories = SeedData.defaultCategories(),
            goal = goal,
            cashToClose = HomeSavingsCalculator.computeCashToClose(goal),
            rawReceiptOcrIndexJson = ocrJson,
            cookMealsShiftedPerWeekRaw = 2,
            annualMilesDriven = 12_000, // 1,000 mi/mo
            raiseLockPercentRaw = 80,
            selectedMonthKey = "2027-01",
            today = LocalDate.of(2027, 1, 1),
        )

        // 1. Grocery Comparator extracts Eggs & Milk from OCR and compares Aldi vs Wegmans
        assertEquals(2, bundle.groceryComparatorReport.storeRows.size)
        assertEquals("Aldi", bundle.groceryComparatorReport.lowestAvgBasketStore)
        assertTrue(bundle.groceryComparatorReport.stapleDriftRows.any { it.stapleName.contains("Eggs") && it.lowestPriceStore == "Aldi" })

        // 2. Cook 2 More Nights unlocks net savings after home meal ingredients
        assertTrue(bundle.cookMoreNightsReport.selectedTierNetMonthlySavingsDollars > 50.0)

        // 3. Convenience & Delivery Fee Tax spots DoorDash markups + under-$20 Wawa run
        assertTrue(bundle.convenienceLeakageReport.trailing90dEstimatedFrictionTaxDollars > 80.0)

        // 4. Fuel Cost-Per-Mile = avg($165, $195) = $180 / 1,000 mi = $0.18/mi
        assertEquals(0.18, bundle.fuelCostPerMileReport.verifiedFuelCostPerMileDollars, 0.02)

        // 5. Pay Raise Detector catches +$180/paycheck raise & locks 80%
        assertTrue(bundle.payRaiseSplitterReport.hasDetectedPayRaiseInCheckbook)
        assertEquals(180.0, bundle.payRaiseSplitterReport.perPaycheckRaiseDeltaDollars, 1.0)
        assertTrue(bundle.payRaiseSplitterReport.monthlyLockedToSavingsAndDebtDollars > 300.0)

        // 6. Personal-Best Lean Month finds Oct 2026 ($140 Dining vs $210 avg)
        assertEquals(2, bundle.leanMonthBenchmarksReport.completedMonthsEvaluated)
        assertTrue(bundle.leanMonthBenchmarksReport.totalMonthlyPotentialIfMatchedWantsBestDollars >= 65.0)
    }
}
