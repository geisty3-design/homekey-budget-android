package com.geist.homekey

import com.geist.homekey.data.BudgetTransactionEntity
import com.geist.homekey.data.SeedData
import com.geist.homekey.domain.CharitableDonationRecord
import com.geist.homekey.domain.FlagshipV63Engine
import com.geist.homekey.domain.HsaMedicalVaultRecord
import com.geist.homekey.domain.PaTaxWithholdingConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.time.LocalDate
import java.util.zip.ZipInputStream

class Season2Wave8PaTaxPrecisionV63Test {

    @Test
    fun `Wave 8 W-4 Projector, PA 3_07 + Act 32 Local EIT Auditor, HSA Auto-Vault, Charity Form 8283, 1099 Safe-Harbor & 6-File CPA Zip work end-to-end`() {
        val taxCfgJson = FlagshipV63Engine.serializePaTaxConfig(
            PaTaxWithholdingConfig(
                filingStatus = "SINGLE",
                paychecksPerYear = 26,
                grossAnnualW2WagesDollars = 100_000.0,
                annualPreTax401kDollars = 6_000.0,
                annualPreTaxHsaSection125Dollars = 3_000.0,
                perPaycheckFedWithheldDollars = 350.0, // $9,100 withheld vs ~$11,700 tax -> under-withheld!
                perPaycheckPaStateWithheldDollars = 114.50,
                residentTownshipLocalEitPercent = 1.65, // Resident township levies 1.65%
                employerWithheldLocalEitPercent = 1.00, // Employer only withholds 1.00% -> Act 32 shortfall!
                annualHealthDeductibleTargetDollars = 3_000.0,
                sideIncomeGross1099AnnualDollars = 12_000.0,
                sideIncomeDeductibleExpensesDollars = 2_000.0,
            )
        )

        val hsaJson = FlagshipV63Engine.serializeHsaVaultRecords(
            listOf(
                HsaMedicalVaultRecord(
                    id = "h1",
                    dateIso = "2026-06-10",
                    providerName = "Lehigh Valley Orthodontics",
                    category = "DENTAL",
                    amountDollars = 850.0,
                )
            )
        )

        val charityJson = FlagshipV63Engine.serializeCharitableRecords(
            listOf(
                CharitableDonationRecord(
                    id = "c1",
                    dateIso = "2026-11-28",
                    charityName = "Habitat for Humanity ReStore",
                    donationType = "NON_CASH_GOODS",
                    amountDollars = 720.0, // > $500 triggers IRS Form 8283 flag!
                )
            )
        )

        val txs = listOf(
            BudgetTransactionEntity(
                id = "t_rx",
                dateIso = "2026-09-14",
                monthKey = "2026-09",
                type = "EXPENSE",
                categoryId = "cat_shopping",
                title = "CVS PHARMACY #1042",
                amount = 65.0,
                accountId = "acct_chk",
            ),
            BudgetTransactionEntity(
                id = "t_groc",
                dateIso = "2026-10-05",
                monthKey = "2026-10",
                type = "EXPENSE",
                categoryId = "cat_groceries",
                title = "ALDI #412",
                amount = 142.0,
                accountId = "acct_chk",
            ),
        )

        val bundle = FlagshipV63Engine.evaluateWave8PaTaxPrecision(
            allEligibleTransactions = txs,
            categories = SeedData.defaultCategories(),
            rawTaxConfigJson = taxCfgJson,
            rawHsaVaultJson = hsaJson,
            rawCharitableJson = charityJson,
            form1098MortgageInterestDollars = 18_500.0,
            deductibleSaltDollars = 10_000.0,
            taxYearOverride = "2026",
            today = LocalDate.of(2027, 1, 1),
        )

        // 1. W-4 Projector uses itemized deduction ($18.5k + $10k SALT + $720 charity = $29,220 > $15,000 Std Ded)
        assertTrue(bundle.w4WithholdingReport.usesItemizedDeduction)
        assertEquals(29_220.0, bundle.w4WithholdingReport.appliedDeductionDollars, 0.01)

        // 2. PA 3.07% & Act 32 Local EIT Auditor taxes 401(k) ($100k - $3k HSA = $97,000 PA taxable) and flags 0.65% township gap
        assertEquals(97_000.0, bundle.paStateAndLocalEitReport.paTaxableWagesDollars, 0.01)
        assertTrue(bundle.paStateAndLocalEitReport.hasLocalEitMismatchWarning)
        assertEquals(-630.50, bundle.paStateAndLocalEitReport.localEitAct32GapDollars, 0.50)

        // 3. HSA Vault combines manual Orthodontics ($850) + auto-detected CVS Pharmacy ($65) = $915
        assertEquals(1, bundle.hsaMedicalVaultReport.autoDetectedCheckbookCount)
        assertEquals(915.0, bundle.hsaMedicalVaultReport.totalEligibleMedicalYtdDollars, 0.01)

        // 4. Charitable Tracker flags Form 8283 for >$500 non-cash donation
        assertTrue(bundle.charitableTrackerReport.requiresIrsForm8283NonCashOver500)

        // 5. 1099 Safe-Harbor computes SE 15.3% + Fed + PA 3.07% + 1.65% Local EIT on $10,000 net profit
        assertEquals(10_000.0, bundle.sideIncome1099Report.netScheduleCProfitDollars, 0.01)
        assertEquals(307.0, bundle.sideIncome1099Report.paStateTax307Dollars, 0.01)
        assertEquals(165.0, bundle.sideIncome1099Report.paLocalEitTaxDollars, 0.01)
        assertTrue(bundle.sideIncome1099Report.totalAnnualTaxReserveNeededDollars > 3_000.0)

        // 6. 1-Tap CPA .zip Bundle Exporter produces a valid 6-entry .zip archive
        val zipBytes = FlagshipV63Engine.buildAnnualCpaTaxBundleZipBytes(
            wave8 = bundle,
            tax1099IntSummaryText = "2026 HYSA Interest: $1,120.00",
            form1098MortgageInterestDollars = 18_500.0,
            paPropertyTaxPaidDollars = 6_400.0,
            federal25cEnergyCreditDollars = 2_000.0,
            allEligibleTransactions = txs,
            categories = SeedData.defaultCategories(),
        )
        val entryNames = mutableListOf<String>()
        ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                entryNames.add(entry.name)
                entry = zis.nextEntry
            }
        }
        assertEquals(6, entryNames.size)
        assertTrue(entryNames.any { it.contains("04_HSA_FSA_Medical_Receipts_2026.csv") })
        assertTrue(entryNames.any { it.contains("06_Categorized_Checkbook_Ledger_2026.csv") })
    }
}
