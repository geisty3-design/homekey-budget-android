package com.geist.homekey

import com.geist.homekey.data.BudgetTransactionEntity
import com.geist.homekey.domain.ClosedHomeProfile
import com.geist.homekey.domain.ContractorBidQuote
import com.geist.homekey.domain.FlagshipV62Engine
import com.geist.homekey.domain.HomeInventoryVaultItem
import com.geist.homekey.domain.PaAnnualTaxAppealConfig
import com.geist.homekey.domain.PaEnergy25cConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class Season2Wave7PaHomeownerOpsV62Test {

    @Test
    fun `Wave 7 PA Seasonal Maint, Water-Leak Anomaly, HICPA 33-Pct Deposit Shield, 25C Energy ROI, HO-3 Vault & CLR Appeal Checkup work end-to-end`() {
        val profile = ClosedHomeProfile(
            propertyAddress = "142 Maple Ave, Boyertown, PA",
            closedPurchasePriceDollars = 410_000.0,
            estimatedCurrentValueDollars = 420_000.0,
            closedAnnualPropertyTaxDollars = 6_800.0,
        )

        val txs = listOf(
            // Normal baseline water & PECO bills in Oct/Nov, then a huge December water leak!
            BudgetTransactionEntity(id = "u1", dateIso = "2026-10-15", monthKey = "2026-10", type = "EXPENSE", categoryId = "cat_utilities", title = "AQUA PA WATER", amount = 62.0, accountId = "acct_chk"),
            BudgetTransactionEntity(id = "u2", dateIso = "2026-11-15", monthKey = "2026-11", type = "EXPENSE", categoryId = "cat_utilities", title = "AQUA PA WATER", amount = 64.0, accountId = "acct_chk"),
            BudgetTransactionEntity(id = "u3", dateIso = "2026-12-15", monthKey = "2026-12", type = "EXPENSE", categoryId = "cat_utilities", title = "AQUA PA WATER", amount = 148.0, accountId = "acct_chk"),
            BudgetTransactionEntity(id = "u4", dateIso = "2026-11-18", monthKey = "2026-11", type = "EXPENSE", categoryId = "cat_utilities", title = "PECO ENERGY", amount = 175.0, accountId = "acct_chk"),
            BudgetTransactionEntity(id = "u5", dateIso = "2026-12-18", monthKey = "2026-12", type = "EXPENSE", categoryId = "cat_utilities", title = "PECO ENERGY", amount = 190.0, accountId = "acct_chk"),
        )

        val bidsJson = FlagshipV62Engine.serializeContractorBids(
            listOf(
                ContractorBidQuote(
                    id = "b_shady",
                    contractorName = "QuickFix Storm Roofers",
                    projectScope = "Architectural Roof",
                    totalBidDollars = 11_800.0,
                    upfrontDepositDollars = 5_900.0, // 50% -> violates PA HICPA 1/3 rule!
                    paHicRegistrationNumber = "",
                    hasVerifiedCoiInsurance = false,
                ),
                ContractorBidQuote(
                    id = "b_compliant",
                    contractorName = "Keystone Ridge Roofing LLC",
                    projectScope = "Architectural Roof",
                    totalBidDollars = 12_600.0,
                    upfrontDepositDollars = 3_500.0, // 27.8% <= 33.3%
                    paHicRegistrationNumber = "PA148920",
                    hasVerifiedCoiInsurance = true,
                    includesFinalLienWaiver = true,
                    laborWarrantyYears = 10,
                ),
            )
        )

        val energyJson = FlagshipV62Engine.serializeEnergy25cConfig(
            PaEnergy25cConfig(
                upgradeTypeKey = "HEAT_PUMP_HVAC",
                paUtilityProviderKey = "PECO",
                projectGrossCostDollars = 10_000.0,
                estimatedMonthlyBillDropDollars = 95.0,
            )
        )

        val invJson = FlagshipV62Engine.serializeHomeInventoryItems(
            listOf(
                HomeInventoryVaultItem(
                    id = "inv1",
                    roomTag = "Kitchen",
                    itemName = "Bosch 800 Dishwasher",
                    brandModel = "SHX78CM5N",
                    serialNumber = "FD04029182",
                    replacementValueDollars = 1_350.0,
                    localPhotoPath = "/data/user/0/com.geist.homekey/files/ho3_inv_1.jpg",
                )
            )
        )

        // Over-assessed Montgomery County property: Assessed $175,000 / 34.5% CLR = $507,246 implied > $420,000 comps!
        val appealJson = FlagshipV62Engine.serializeAnnualTaxAppealConfig(
            PaAnnualTaxAppealConfig(
                countyKey = "MONTGOMERY",
                countyAssessedValueDollars = 175_000.0,
                estimatedCurrentMarketCompsDollars = 420_000.0,
                currentAnnualTotalPropertyTaxDollars = 6_800.0,
            )
        )

        val maintCsv = FlagshipV62Engine.toggleSeasonalMaintCsv("", "win_ice_dam_attic", year = 2027)

        val bundle = FlagshipV62Engine.evaluateWave7PaHomeownerOps(
            allEligibleTransactions = txs,
            closedProfile = profile,
            rawSeasonalMaintDoneCsv = maintCsv,
            rawContractorBidsJson = bidsJson,
            rawEnergy25cConfigJson = energyJson,
            rawHomeInventoryJson = invJson,
            rawAnnualTaxAppealJson = appealJson,
            today = LocalDate.of(2027, 1, 15),
        )

        // 1. Seasonal maintenance identifies WINTER in January & tracks completion
        assertEquals("WINTER", bundle.seasonalMaintReport.currentSeason)
        assertEquals(1, bundle.seasonalMaintReport.currentSeasonCompletedCount)

        // 2. Utility anomaly detector flags Aqua PA water spike (+135%) while PECO stays normal
        assertEquals(1, bundle.utilityLeakReport.activeAlertCount)
        assertTrue(bundle.utilityLeakReport.rows.any { it.streamKey == "WATER_SEWER" && it.anomalyCode == "WATER_LEAK_ALERT" })

        // 3. Contractor comparator flags 50% deposit HICPA violation & picks Keystone Ridge Roofing LLC
        assertEquals(1, bundle.contractorBidsReport.flaggedHicpaViolationCount)
        assertEquals("Keystone Ridge Roofing LLC", bundle.contractorBidsReport.recommendedContractorName)
        val shady = bundle.contractorBidsReport.evaluatedBids.first { it.quote.id == "b_shady" }
        assertTrue(shady.exceedsPaHicpaOneThirdDepositRule)
        assertFalse(shady.hasValidPaHicFormat)

        // 4. Federal 25C Heat Pump hits $2,000 statutory cap + $650 PECO Act 129 rebate = $2,650 stacked
        assertEquals(2_000.0, bundle.energy25cReport.federal25cCredit30PctDollars, 0.01)
        assertEquals(650.0, bundle.energy25cReport.paAct129UtilityRebateDollars, 0.01)
        assertEquals(7_350.0, bundle.energy25cReport.netOutOfPocketCostDollars, 0.01)

        // 5. Offline HO-3 Claim Vault tracks serial + photo + CSV export
        assertEquals(1_350.0, bundle.homeInventoryVaultReport.totalDocumentedReplacementDollars, 0.01)
        assertEquals(1, bundle.homeInventoryVaultReport.photoBackedItemCount)
        assertTrue(bundle.homeInventoryVaultReport.claimExportCsvText.contains("SHX78CM5N"))

        // 6. Annual PA County Tax Appeal spots +20.8% over-assessment & Aug 1 deadline
        assertEquals("APPEAL_STRONG_WIN", bundle.annualTaxAppealReport.verdictCode)
        assertEquals("2027-08-01", bundle.annualTaxAppealReport.nextPaAppealDeadlineIso)
        assertTrue(bundle.annualTaxAppealReport.projectedAnnualTaxSavingsDollars > 1_000.0)
    }
}
