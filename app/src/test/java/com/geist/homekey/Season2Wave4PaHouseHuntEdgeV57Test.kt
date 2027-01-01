package com.geist.homekey

import com.geist.homekey.data.FinancialAccountEntity
import com.geist.homekey.data.SavedPropertyEntity
import com.geist.homekey.data.SeedData
import com.geist.homekey.domain.EscalationOfferConfig
import com.geist.homekey.domain.FlagshipV51Engine
import com.geist.homekey.domain.FlagshipV57Engine
import com.geist.homekey.domain.HomeBuyerPowerTools
import com.geist.homekey.domain.PaPropertyRiskConfig
import com.geist.homekey.domain.PaSolarListingConfig
import com.geist.homekey.domain.RoomTaggedTourNote
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class Season2Wave4PaHouseHuntEdgeV57Test {

    private fun liveDiamondAccounts(): List<FinancialAccountEntity> = listOf(
        FinancialAccountEntity(
            id = "acct_diamond_chk_real",
            institutionName = "Diamond Credit Union",
            accountName = "Diamond Everyday Checking",
            accountType = "CHECKING",
            currentBalance = 14_000.0,
            includeInBudgetAndCash = true,
            connectionSource = "PLAID",
            lastSyncedLabel = "Live Plaid",
        ),
        FinancialAccountEntity(
            id = "acct_diamond_hysa_real",
            institutionName = "Diamond Credit Union",
            accountName = "Diamond House HYSA",
            accountType = "HOUSE_HYSA",
            currentBalance = 58_000.0,
            aprPercent = 4.35,
            includeInHouseFund = true,
            includeInBudgetAndCash = true,
            connectionSource = "PLAID",
            lastSyncedLabel = "Live Plaid",
        ),
    )

    @Test
    fun `PA Age-Based Risk Calculator flags 2003 SE-PA Stucco, Radon, and Well-Septic hazards`() {
        val rawCfg = FlagshipV57Engine.serializePaPropertyRiskConfig(
            PaPropertyRiskConfig(
                yearBuilt = 2003,
                exteriorType = "STUCCO",
                paRegionKey = "SE_PA",
                waterSewerType = "WELL_AND_SEPTIC",
                alreadyHasRadonMitigation = false,
            )
        )
        val rep = FlagshipV57Engine.evaluatePaAgeBasedRiskReserve(rawCfg, currentYear = 2027)
        assertEquals(24, rep.homeAgeYears)
        assertEquals("HIGH_SPECIALIST_INSPECT", rep.overallRiskGrade)
        assertTrue(rep.hazards.any { it.key == "PA_STUCCO_MOISTURE" && it.severityCode == "HIGH_PRIORITY" })
        assertTrue(rep.hazards.any { it.key == "PA_RADON_TEST" })
        assertTrue(rep.hazards.any { it.key == "PA_SEPTIC_HYDRAULIC" })
        assertTrue(rep.hazards.any { it.key == "PA_WELL_LAB" })
        assertTrue(rep.recommendedRiskReserveDollars >= 20_000.0)
        assertTrue(rep.worstCaseUninspectedExposureDollars >= 80_000.0)
    }

    @Test
    fun `PA Municipal U-and-O Checklist computes cure costs and flags sidewalk and open-permit holdbacks`() {
        val clearRep = FlagshipV57Engine.evaluatePaMunicipalUoChecklist("")
        assertEquals(0, clearRep.flaggedCount)
        assertEquals("CLEAR_UO_LIKELY", clearRep.certificatePredictionCode)

        val flaggedRep = FlagshipV57Engine.evaluatePaMunicipalUoChecklist("UO_SIDEWALK_BLOCKS,UO_GFCI_OUTLETS,UO_SMOKE_CO_10YR")
        assertEquals(3, flaggedRep.flaggedCount)
        assertEquals(1_250.0, flaggedRep.estimatedTotalCureCostDollars, 0.01)
        assertEquals("ESCROW_OR_SELLER_CURE_NEEDED", flaggedRep.certificatePredictionCode)
        assertTrue(flaggedRep.parAsrNegotiationTip.contains("Temporary Access Certificate"))
    }

    @Test
    fun `Escalation-Clause vs Seller-Assist Simulator enforces 3-percent LTV cap at 5-percent down and computes seller net`() {
        val goal5Down = SeedData.zeroSlateHouseGoal().copy(
            targetHomePrice = 400_000.0,
            downPaymentPercent = 5.0,
            grossAnnualIncome = 132_000.0,
            existingMonthlyDebts = 250.0,
            mortgageRate30Yr = 6.25,
            propertyTaxRatePercent = 1.45,
            homeInsuranceAnnual = 1_500.0,
        )
        val rawCfg = FlagshipV57Engine.serializeEscalationOfferConfig(
            EscalationOfferConfig(
                baseOfferDollars = 395_000.0,
                escalationIncrementDollars = 2_500.0,
                hardCeilingDollars = 410_000.0,
                requestedSellerAssistDollars = 16_000.0, // Exceeds 3% cap ($12,300 at $410k)!
                hardMonthlyPitiCapDollars = 3_400.0,
                estSellerCommissionAndFeesPercent = 5.5,
            )
        )

        val rep = FlagshipV57Engine.evaluateEscalationVsSellerAssist(rawCfg, goal5Down, buyerPaTransferTaxPercent = 1.0)
        assertEquals(3.0, rep.maxLtvAllowedAssistPercent, 0.01)
        assertEquals(3, rep.tiers.size)

        val ceiling = rep.tiers.last()
        assertEquals(410_000.0, ceiling.grossContractPriceDollars, 0.01)
        // 3% of $410,000 = $12,300 allowed; $3,700 forfeited!
        assertEquals(12_300.0, ceiling.allowedSellerAssistDollars, 0.01)
        assertEquals(3_700.0, ceiling.forfeitedAssistOverLtvCapDollars, 0.01)
        assertTrue(ceiling.staysUnderHardPitiCap)
        assertTrue(rep.cleanNoAssistEquivalentAtCeilingDollars < 410_000.0)
    }

    @Test
    fun `Head-to-Head Finalist Matrix excludes sample properties and crowns best real PA home by all-in cost and runway`() {
        val goal = SeedData.zeroSlateHouseGoal().copy(
            targetHomePrice = 390_000.0,
            downPaymentPercent = 10.0,
            grossAnnualIncome = 135_000.0,
            monthlyNetTakeHome = 7_800.0,
            currentMonthlyRent = 1_650.0,
        )
        val accounts = liveDiamondAccounts()

        val sampleOnlyProps = SeedData.defaultSavedProperties(LocalDate.of(2026, 12, 20))
        val sampleEvals = HomeBuyerPowerTools.evaluateSavedProperties(
            properties = sampleOnlyProps,
            goal = goal,
            diamondHouseCash = 58_000.0,
            effectiveGrossMonthlyIncome = 11_250.0,
            effectiveMonthlyDebts = 250.0,
            effectiveMonthlyHouseSavings = 1_500.0,
        )
        val dualEmpty = FlagshipV51Engine.evaluateDualBuyerTourScorecards(sampleOnlyProps, "{}", "Me", "Partner")

        // Sample properties MUST NOT populate the Finalist Matrix!
        val emptyMatrix = FlagshipV57Engine.evaluateHeadToHeadFinalistMatrix(
            evaluatedProperties = sampleEvals,
            eligibleAccounts = accounts,
            dualBuyerTourReport = dualEmpty,
            goal = goal,
            monthlyEssentialNeedsFloorDollars = 3_200.0,
        )
        assertFalse(emptyMatrix.hasTwoOrMoreRealSavedHomes)

        // Add 2 real user-saved PA homes
        val realProps = listOf(
            SavedPropertyEntity(
                id = "prop_real_boyertown",
                address = "214 Chestnut St, Boyertown, PA",
                askingPrice = 365_000.0,
                annualPropertyTax = 4_950.0,
                sqft = 2_100,
                roundTripCommuteMiles = 16.0,
            ),
            SavedPropertyEntity(
                id = "prop_real_collegeville",
                address = "89 Ridge Pike, Collegeville, PA",
                askingPrice = 445_000.0,
                annualPropertyTax = 7_400.0,
                monthlyHoa = 145.0,
                sqft = 2_350,
                roundTripCommuteMiles = 28.0,
            ),
        )
        val realEvals = HomeBuyerPowerTools.evaluateSavedProperties(
            properties = realProps,
            goal = goal,
            diamondHouseCash = 58_000.0,
            effectiveGrossMonthlyIncome = 11_250.0,
            effectiveMonthlyDebts = 250.0,
            effectiveMonthlyHouseSavings = 1_500.0,
        )
        val dualReal = FlagshipV51Engine.evaluateDualBuyerTourScorecards(realProps, "{}", "Me", "Partner")

        val realMatrix = FlagshipV57Engine.evaluateHeadToHeadFinalistMatrix(
            evaluatedProperties = realEvals,
            eligibleAccounts = accounts,
            dualBuyerTourReport = dualReal,
            goal = goal,
            monthlyEssentialNeedsFloorDollars = 3_200.0,
        )
        assertTrue(realMatrix.hasTwoOrMoreRealSavedHomes)
        assertEquals(2, realMatrix.finalistColumns.size)
        assertEquals("prop_real_boyertown", realMatrix.winnerPropertyId)
        assertTrue(realMatrix.monthlySpreadBestVsWorstDollars > 300.0)
    }

    @Test
    fun `Solar Evaluator distinguishes Owned PA SREC asset from 20-Yr Lease DTI hit and Room Organizer groups notes`() {
        val goal = SeedData.zeroSlateHouseGoal().copy(mortgageRate30Yr = 6.25)

        val ownedRep = FlagshipV57Engine.evaluatePaSolarListing(
            FlagshipV57Engine.serializePaSolarConfig(
                PaSolarListingConfig(
                    ownershipType = "OWNED_OUTRIGHT",
                    systemSizeKw = 9.0,
                    currentRoofAgeYears = 4,
                )
            ),
            goal,
        )
        assertEquals("ASSET_BOOSTER", ownedRep.verdictCode)
        assertEquals(0.0, ownedRep.addsToMortgageMonthlyDtiDollars, 0.01)
        assertTrue(ownedRep.estAnnualPaSrecValueDollars > 250.0)
        assertEquals(0.0, ownedRep.roofRemovalReinstallRiskDollars, 0.01)

        val leaseRep = FlagshipV57Engine.evaluatePaSolarListing(
            FlagshipV57Engine.serializePaSolarConfig(
                PaSolarListingConfig(
                    ownershipType = "ASSUMABLE_LEASE_OR_PPA",
                    systemSizeKw = 8.5,
                    monthlyLeaseOrPpaDollars = 180.0,
                    annualLeaseEscalatorPercent = 2.9,
                    remainingLeaseYears = 18,
                    currentRoofAgeYears = 14,
                )
            ),
            goal,
        )
        assertEquals("LEASE_DTI_AND_ROOF_WARNING", leaseRep.verdictCode)
        assertEquals(180.0, leaseRep.addsToMortgageMonthlyDtiDollars, 0.01)
        assertTrue(leaseRep.buyingPowerLostFromLeaseDtiDollars > 25_000.0)
        assertTrue(leaseRep.remainingLeaseTotalObligationDollars > 45_000.0)
        assertTrue(leaseRep.roofRemovalReinstallRiskDollars >= 3_800.0)

        // Room-Tagged Tour Organizer
        val rawNotes = FlagshipV57Engine.serializeRoomTaggedTourNotes(
            listOf(
                RoomTaggedTourNote(
                    id = "rn_1",
                    propertyId = "prop_real_boyertown",
                    propertyLabel = "214 Chestnut St",
                    roomTag = "BASEMENT",
                    noteText = "Poured concrete walls, active radon fan reads 1.4 WC, dry sump pit",
                    createdDateIso = "2026-12-28",
                ),
                RoomTaggedTourNote(
                    id = "rn_2",
                    propertyId = "prop_real_collegeville",
                    propertyLabel = "89 Ridge Pike",
                    roomTag = "ROOF_YARD",
                    noteText = "Curling 3-tab shingles on south slope",
                    isRedFlag = true,
                    photoUri = "/data/user/0/com.geist.homekey/files/media/roof_south.jpg",
                    createdDateIso = "2026-12-29",
                ),
            )
        )
        val roomRep = FlagshipV57Engine.evaluateShowingRoomOrganizer(rawNotes)
        assertEquals(2, roomRep.allNotes.size)
        assertEquals(1, roomRep.redFlagCount)
        assertEquals(1, roomRep.photoTaggedCount)
        assertEquals(1, roomRep.notesByRoomTag["BASEMENT"]?.size)
        assertEquals(1, roomRep.notesByRoomTag["ROOF_YARD"]?.size)
    }
}
