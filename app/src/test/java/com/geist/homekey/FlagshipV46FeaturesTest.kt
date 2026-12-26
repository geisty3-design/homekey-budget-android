package com.geist.homekey

import com.geist.homekey.data.BudgetTransactionEntity
import com.geist.homekey.data.SavedPropertyEntity
import com.geist.homekey.data.SeedData
import com.geist.homekey.domain.FlagshipV46Engine
import com.geist.homekey.domain.ListingDomMeta
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class FlagshipV46FeaturesTest {

    @Test
    fun paClrSchoolTaxAppealRisk_flagsHighRiskWhenPostSaleClrTaxJumpsOver1000PerYear() {
        // $450,000 sale in Montgomery County (35.5% CLR -> $159,750 implied assessed; 44.5 mills -> ~$7,108.88/yr)
        // Seller's old 1998 assessment only pays $4,800/yr -> +$2,308.88/yr jump (>= $1,000 PA school appeal threshold!)
        val risky = FlagshipV46Engine.evaluatePaClrSchoolTaxAppealRisk(
            countyKey = "MONTGOMERY",
            customClrPercent = 35.5,
            combinedMillageOverride = 44.5,
            purchasePrice = 450_000.0,
            sellerListedAnnualTax = 4_800.0,
            fallbackTaxRatePercent = 1.35,
        )
        assertEquals(159_750.0, risky.impliedPostSaleAssessedValue, 0.5)
        assertEquals("HIGH_APPEAL_RISK", risky.appealRiskLevel)
        assertTrue(risky.annualTaxJumpIfAppealed > 2_200.0)
        assertTrue(risky.monthlyEscrowJumpIfAppealed > 180.0)

        // Seller already pays $6,950/yr -> only ~$159/yr difference -> LOW_SAFE!
        val safe = FlagshipV46Engine.evaluatePaClrSchoolTaxAppealRisk(
            countyKey = "MONTGOMERY",
            customClrPercent = 35.5,
            combinedMillageOverride = 44.5,
            purchasePrice = 450_000.0,
            sellerListedAnnualTax = 6_950.0,
            fallbackTaxRatePercent = 1.35,
        )
        assertEquals("LOW_SAFE", safe.appealRiskLevel)
    }

    @Test
    fun paLocalEitTakeHomeDelta_computesMonthlyPaycheckRaiseOrHitAcrossPaMunicipalities() {
        // Moving from Reading (3.60% EIT) to a 1.00% Berks/Montgomery township on $120,000 gross income -> +$3,120/yr (+$260/mo) net raise!
        val raise = FlagshipV46Engine.evaluatePaLocalEitTakeHomeDelta(
            grossAnnualIncome = 120_000.0,
            currentLocalEitPercent = 3.60,
            targetLocalEitPercent = 1.00,
            activeMortgageRatePercent = 6.25,
        )
        assertEquals(3_120.0, raise.annualTakeHomeDeltaDollars, 0.01)
        assertEquals(260.0, raise.monthlyTakeHomeDeltaDollars, 0.01)
        assertTrue(raise.mortgageBuyingPowerDeltaDollars > 35_000.0)

        // Moving from 1.00% township into 2.50% Coatesville -> -$150/mo take-home
        val higherTax = FlagshipV46Engine.evaluatePaLocalEitTakeHomeDelta(
            grossAnnualIncome = 120_000.0,
            currentLocalEitPercent = 1.00,
            targetLocalEitPercent = 2.50,
            activeMortgageRatePercent = 6.25,
        )
        assertEquals(-150.0, higherTax.monthlyTakeHomeDeltaDollars, 0.01)
    }

    @Test
    fun paHeatingAndWellSepticProfile_modelsHeatingOilVsNaturalGasAndSepticReserve() {
        val gasPublic = FlagshipV46Engine.evaluatePaHeatingAndWellSepticProfile(
            sqft = 1_950,
            heatingProfileKey = "NATURAL_GAS",
            waterSewerProfileKey = "PUBLIC_WATER_SEWER",
        )
        val oilWell = FlagshipV46Engine.evaluatePaHeatingAndWellSepticProfile(
            sqft = 1_950,
            heatingProfileKey = "HEATING_OIL",
            waterSewerProfileKey = "PRIVATE_WELL_SEPTIC",
        )
        assertTrue(oilWell.peakJanuaryHeatingMonthDollars > gasPublic.peakJanuaryHeatingMonthDollars + 150.0)
        assertEquals(68.0, oilWell.monthlyWaterSewerOrSepticReserveDollars, 0.01)
        assertTrue(oilWell.upfrontPaInspectionNote.contains("Septic"))
    }

    @Test
    fun paCommuteAndTurnpikeCalculator_computesFuelWearEzPassAndRealCheckbookFuelAvg() {
        val fuelTxs = listOf(
            BudgetTransactionEntity(
                id = "tx_wawa",
                dateIso = "2026-12-10",
                monthKey = "2026-12",
                type = "EXPENSE",
                categoryId = "cat_transit",
                title = "WAWA 0842 FUEL",
                amount = 180.0,
            )
        )
        val report = FlagshipV46Engine.evaluatePaCommuteAndTurnpikeCalculator(
            currentRoundTripMiles = 16.0,
            targetRoundTripMiles = 38.0,
            commuteDaysPerWeek = 5,
            dailyEzPassDollars = 4.20,
            vehicleMpg = 28.0,
            allEligibleTransactions = fuelTxs,
            today = LocalDate.of(2026, 12, 26),
        )
        assertEquals(60.0, report.realObservedMonthlyFuelSpend, 0.01)
        assertTrue(report.targetMonthlyEzPassDollars > 90.0)
        assertTrue(report.monthlyCommuteDeltaDollars > 180.0)
    }

    @Test
    fun listingDomLeverageAndUnifiedTrueCost_ranksBestAddressAfterTaxesUtilitiesEitAndCommute() {
        val propA = SavedPropertyEntity(
            id = "p_low_ask_high_hidden",
            address = "101 Oil & Toll Rd (High EIT Borough)",
            askingPrice = 375_000.0,
            annualPropertyTax = 4_100.0, // artificially low old assessment -> CLR appeal guard kicks in!
            monthlyHoa = 165.0,
            sqft = 2_100,
            roundTripCommuteMiles = 48.0,
            heatingUtilityProfile = "HEATING_OIL",
        )
        val propB = SavedPropertyEntity(
            id = "p_slightly_higher_ask_lower_true",
            address = "202 Piped Gas Ln (1.0% EIT Township)",
            askingPrice = 385_000.0,
            annualPropertyTax = 5_850.0,
            monthlyHoa = 0.0,
            sqft = 1_950,
            roundTripCommuteMiles = 14.0,
            heatingUtilityProfile = "NATURAL_GAS",
        )

        val metaJson = FlagshipV46Engine.serializePropertyDomMetaMap(
            mapOf(
                propA.id to ListingDomMeta(
                    daysOnMarket = 68,
                    originalListPrice = 399_900.0,
                    targetEitPercent = 2.50,
                    waterSewerProfile = "PUBLIC_WATER_SEWER",
                ),
                propB.id to ListingDomMeta(
                    daysOnMarket = 10,
                    originalListPrice = 385_000.0,
                    targetEitPercent = 1.00,
                    waterSewerProfile = "PUBLIC_WATER_SEWER",
                ),
            )
        )

        val domReport = FlagshipV46Engine.evaluateListingDomAndPriceCutLeverage(
            savedProperties = listOf(propA, propB),
            domMetaJson = metaJson,
            fallbackHomePrice = 385_000.0,
        )
        assertEquals(propA.address, domReport.highestLeverageAddressLabel)
        assertTrue(domReport.rows.first().leverageScore >= 70)

        val goal = SeedData.zeroSlateHouseGoal().copy(
            grossAnnualIncome = 120_000.0,
            downPaymentPercent = 20.0,
            mortgageRate30Yr = 6.25,
            homeInsuranceAnnual = 1_560.0,
        )
        val clr = FlagshipV46Engine.evaluatePaClrSchoolTaxAppealRisk(
            countyKey = "MONTGOMERY",
            customClrPercent = 35.5,
            combinedMillageOverride = 44.5,
            purchasePrice = 385_000.0,
            sellerListedAnnualTax = 0.0,
            fallbackTaxRatePercent = 1.35,
        )
        val unified = FlagshipV46Engine.evaluateUnifiedTrueMonthlyCostByAddress(
            savedProperties = listOf(propA, propB),
            goal = goal,
            activeDownPercent = 20.0,
            activeRatePercent = 6.25,
            activeTermYears = 30,
            paClrReport = clr,
            currentLocalEitPercent = 1.0,
            defaultTargetLocalEitPercent = 1.0,
            defaultHeatingProfileKey = "NATURAL_GAS",
            defaultWaterSewerProfileKey = "PUBLIC_WATER_SEWER",
            currentRoundTripMiles = 16.0,
            defaultTargetRoundTripMiles = 20.0,
            defaultCommuteDaysPerWeek = 5,
            dailyEzPassDollars = 0.0,
            vehicleMpg = 28.0,
            domMetaJson = metaJson,
        )
        // Even though Prop B has a $10k higher asking price, its lower EIT, $0 HOA, piped gas, short commute & aligned taxes make it cheaper per month!
        assertEquals(propB.id, unified.bestValuePropertyId)
        assertTrue(unified.monthlySpreadBetweenBestAndHighest > 200.0)
    }
}
