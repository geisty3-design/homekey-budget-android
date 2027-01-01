package com.geist.homekey.domain

import com.geist.homekey.data.FinancialAccountEntity
import com.geist.homekey.data.HouseGoalEntity
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

// ============================================================================
// SEASON 2 · WAVE 4 (v5.7.0) — HYPER-LOCAL PA HOUSE-HUNT EDGE, OFFER WIN-RATE
// & HIDDEN-RISK PROTECTION:
// 1. PA Sewer-Lateral, Stucco, Radon & Well/Septic Age-Based Risk Calculator
// 2. PA Borough / Township Use & Occupancy (U&O) Resale Code Checklist
// 3. Escalation-Clause Cap vs. Seller-Assist Net-Proceeds Offer Simulator
// 4. Head-to-Head Finalist Matrix (Compare Top 2–3 Real Saved PA Homes)
// 5. Solar Roof Lease / PPA vs. Owned-Solar PA Listing Evaluator
// 6. Showing Quick-Note & Room-Tagged Photo Organizer
// ============================================================================

// 1. PA Sewer-Lateral, Stucco, Radon & Well/Septic Age-Based Risk Calculator
data class PaPropertyRiskConfig(
    val yearBuilt: Int = 1988,
    val exteriorType: String = "VINYL_BRICK_SIDING", // STUCCO | VINYL_BRICK_SIDING | STONE_MASONRY
    val paRegionKey: String = "SE_PA", // SE_PA | BERKS_LEHIGH_LANCASTER | CENTRAL_WESTERN_PA
    val waterSewerType: String = "PUBLIC_WATER_SEWER", // PUBLIC_WATER_SEWER | WELL_AND_SEPTIC | PUBLIC_WATER_SEPTIC
    val alreadyHasRadonMitigation: Boolean = false,
)

data class PaPropertyHazardItem(
    val key: String,
    val title: String,
    val severityCode: String, // HIGH_PRIORITY | RECOMMENDED | LOW_EXPOSURE
    val inspectionAddOnFeeDollars: Double,
    val realisticRemediationReserveDollars: Double,
    val worstCaseExposureDollars: Double,
    val parContingencyGuidance: String,
)

data class PaAgeRiskReserveReport(
    val config: PaPropertyRiskConfig,
    val homeAgeYears: Int,
    val eraBadgeLabel: String,
    val hazards: List<PaPropertyHazardItem>,
    val totalInspectionAddOnFeesDollars: Double,
    val recommendedRiskReserveDollars: Double,
    val worstCaseUninspectedExposureDollars: Double,
    val overallRiskGrade: String, // LOW_MODERN | MODERATE_STANDARD | HIGH_SPECIALIST_INSPECT
    val summaryHeadline: String,
)

// 2. PA Borough / Township Use & Occupancy (U&O) Resale Code Checklist
data class PaUoInspectionItem(
    val key: String,
    val title: String,
    val codeRequirement: String,
    val typicalCureCostDollars: Double,
    val isFlaggedFailedOrMissing: Boolean,
)

data class PaMunicipalUoReport(
    val items: List<PaUoInspectionItem>,
    val flaggedCount: Int,
    val estimatedTotalCureCostDollars: Double,
    val certificatePredictionCode: String, // CLEAR_UO_LIKELY | CONDITIONAL_TEMP_UO | ESCROW_OR_SELLER_CURE_NEEDED
    val parAsrNegotiationTip: String,
)

// 3. Escalation-Clause Cap vs. Seller-Assist Net-Proceeds Offer Simulator
data class EscalationOfferConfig(
    val baseOfferDollars: Double = 395_000.0,
    val escalationIncrementDollars: Double = 2_500.0,
    val hardCeilingDollars: Double = 415_000.0,
    val requestedSellerAssistDollars: Double = 7_500.0,
    val hardMonthlyPitiCapDollars: Double = 2_850.0,
    val estSellerCommissionAndFeesPercent: Double = 5.5,
)

data class EscalationTierRow(
    val tierLabel: String, // Base Offer | Mid Escalation | Hard Ceiling
    val grossContractPriceDollars: Double,
    val allowedSellerAssistDollars: Double,
    val forfeitedAssistOverLtvCapDollars: Double,
    val sellerPaTransferTax1PctDollars: Double,
    val sellerEstCommissionDollars: Double,
    val netProceedsToSellerDollars: Double,
    val buyerExactCashToCloseDollars: Double,
    val buyerMonthlyPitiPlusHoaPmiDollars: Double,
    val buyerBackEndDtiPercent: Double,
    val staysUnderHardPitiCap: Boolean,
    val pitiCapDeltaDollars: Double,
)

data class EscalationVsSellerAssistReport(
    val config: EscalationOfferConfig,
    val maxLtvAllowedAssistPercent: Double,
    val tiers: List<EscalationTierRow>,
    val cleanNoAssistEquivalentAtCeilingDollars: Double,
    val recommendationHeadline: String,
)

// 4. Head-to-Head Finalist Matrix (Top 2–3 Real Saved PA Homes)
data class FinalistHomeColumn(
    val propertyId: String,
    val address: String,
    val letterGrade: String,
    val askingPriceDollars: Double,
    val pricePerSqFtDollars: Double,
    val downPaymentDollars: Double,
    val exactClosingWireNeededDollars: Double,
    val trueAllInMonthlyCostDollars: Double, // PITI + HOA + PMI + Utilities + Commute
    val backEndDtiPercent: Double,
    val tourConsensusPercent: Int?, // null if unrated
    val postCloseLiquidReserveDollars: Double,
    val postCloseRunwayMonths: Double,
    val compositeWinnerScore: Double,
    val isRecommendedWinner: Boolean,
)

data class HeadToHeadFinalistMatrixReport(
    val hasTwoOrMoreRealSavedHomes: Boolean,
    val finalistColumns: List<FinalistHomeColumn>,
    val winnerPropertyId: String?,
    val winnerAddress: String?,
    val monthlySpreadBestVsWorstDollars: Double,
    val closingWireSpreadBestVsWorstDollars: Double,
    val summaryVerdict: String,
)

// 5. Solar Roof Lease / PPA vs. Owned-Solar PA Listing Evaluator
data class PaSolarListingConfig(
    val ownershipType: String = "OWNED_OUTRIGHT", // OWNED_OUTRIGHT | SOLAR_LOAN_SELLER_PAYOFF | ASSUMABLE_LEASE_OR_PPA
    val systemSizeKw: Double = 8.0,
    val monthlyLeaseOrPpaDollars: Double = 165.0,
    val annualLeaseEscalatorPercent: Double = 2.9,
    val remainingLeaseYears: Int = 18,
    val currentRoofAgeYears: Int = 12,
)

data class PaSolarEvaluationReport(
    val config: PaSolarListingConfig,
    val estAnnualProductionKwh: Int,
    val estMonthlyPecoPplNetMeteringSavingsDollars: Double,
    val estAnnualPaSrecValueDollars: Double,
    val monthlyNetElectricBenefitOrDragDollars: Double,
    val remainingLeaseTotalObligationDollars: Double,
    val addsToMortgageMonthlyDtiDollars: Double,
    val buyingPowerLostFromLeaseDtiDollars: Double,
    val roofRemovalReinstallRiskDollars: Double,
    val verdictCode: String, // ASSET_BOOSTER | REQUIRE_SELLER_LOAN_PAYOFF | LEASE_DTI_AND_ROOF_WARNING
    val verdictHeadline: String,
    val titleAndContractChecklist: List<String>,
)

// 6. Showing Quick-Note & Room-Tagged Photo Organizer
data class RoomTaggedTourNote(
    val id: String,
    val propertyId: String,
    val propertyLabel: String,
    val roomTag: String, // BASEMENT | MECHANICALS_HVAC | ROOF_YARD | KITCHEN_BATH | LIVING_LAYOUT
    val noteText: String,
    val photoUri: String = "",
    val isRedFlag: Boolean = false,
    val createdDateIso: String,
)

data class ShowingRoomOrganizerReport(
    val allNotes: List<RoomTaggedTourNote>,
    val notesByRoomTag: Map<String, List<RoomTaggedTourNote>>,
    val redFlagCount: Int,
    val photoTaggedCount: Int,
)

data class Wave4PaHouseHuntEdgeBundle(
    val ageRiskReserveReport: PaAgeRiskReserveReport,
    val municipalUoReport: PaMunicipalUoReport,
    val escalationOfferReport: EscalationVsSellerAssistReport,
    val finalistMatrixReport: HeadToHeadFinalistMatrixReport,
    val solarEvaluationReport: PaSolarEvaluationReport,
    val roomOrganizerReport: ShowingRoomOrganizerReport,
)

object FlagshipV57Engine {

    val canonicalRoomTags: List<Pair<String, String>> = listOf(
        "BASEMENT" to "Basement & Foundation",
        "MECHANICALS_HVAC" to "Mechanicals / HVAC",
        "ROOF_YARD" to "Roof, Siding & Yard",
        "KITCHEN_BATH" to "Kitchen & Baths",
        "LIVING_LAYOUT" to "Living & Layout",
    )

    // ------------------------------------------------------------------------
    // JSON PARSERS & SERIALIZERS
    // ------------------------------------------------------------------------

    fun parsePaPropertyRiskConfig(rawJson: String?): PaPropertyRiskConfig {
        if (rawJson.isNullOrBlank()) return PaPropertyRiskConfig()
        return runCatching {
            val o = JSONObject(rawJson)
            PaPropertyRiskConfig(
                yearBuilt = o.optInt("yearBuilt", 1988).coerceIn(1750, 2030),
                exteriorType = o.optString("exteriorType", "VINYL_BRICK_SIDING"),
                paRegionKey = o.optString("paRegionKey", "SE_PA"),
                waterSewerType = o.optString("waterSewerType", "PUBLIC_WATER_SEWER"),
                alreadyHasRadonMitigation = o.optBoolean("alreadyHasRadonMitigation", false),
            )
        }.getOrDefault(PaPropertyRiskConfig())
    }

    fun serializePaPropertyRiskConfig(cfg: PaPropertyRiskConfig): String =
        JSONObject()
            .put("yearBuilt", cfg.yearBuilt)
            .put("exteriorType", cfg.exteriorType)
            .put("paRegionKey", cfg.paRegionKey)
            .put("waterSewerType", cfg.waterSewerType)
            .put("alreadyHasRadonMitigation", cfg.alreadyHasRadonMitigation)
            .toString()

    fun parseEscalationOfferConfig(rawJson: String?, goal: HouseGoalEntity): EscalationOfferConfig {
        val defaultBase = (goal.targetHomePrice * 0.98).coerceAtLeast(100_000.0)
        val defaultCeil = (goal.targetHomePrice * 1.03).coerceAtLeast(defaultBase + 5_000.0)
        if (rawJson.isNullOrBlank() || rawJson == "{}") {
            return EscalationOfferConfig(
                baseOfferDollars = roundDollars(defaultBase),
                escalationIncrementDollars = 2_500.0,
                hardCeilingDollars = roundDollars(defaultCeil),
                requestedSellerAssistDollars = 7_500.0,
                hardMonthlyPitiCapDollars = roundDollars((goal.monthlyNetTakeHome * 0.34).coerceAtLeast(1_800.0)),
                estSellerCommissionAndFeesPercent = 5.5,
            )
        }
        return runCatching {
            val o = JSONObject(rawJson)
            val base = o.optDouble("baseOfferDollars", defaultBase).coerceAtLeast(50_000.0)
            val ceil = o.optDouble("hardCeilingDollars", max(defaultCeil, base)).coerceAtLeast(base)
            EscalationOfferConfig(
                baseOfferDollars = base,
                escalationIncrementDollars = o.optDouble("escalationIncrementDollars", 2_500.0).coerceIn(500.0, 25_000.0),
                hardCeilingDollars = ceil,
                requestedSellerAssistDollars = o.optDouble("requestedSellerAssistDollars", 7_500.0).coerceAtLeast(0.0),
                hardMonthlyPitiCapDollars = o.optDouble("hardMonthlyPitiCapDollars", 2_850.0).coerceAtLeast(500.0),
                estSellerCommissionAndFeesPercent = o.optDouble("estSellerCommissionAndFeesPercent", 5.5).coerceIn(0.0, 10.0),
            )
        }.getOrDefault(EscalationOfferConfig())
    }

    fun serializeEscalationOfferConfig(cfg: EscalationOfferConfig): String =
        JSONObject()
            .put("baseOfferDollars", cfg.baseOfferDollars)
            .put("escalationIncrementDollars", cfg.escalationIncrementDollars)
            .put("hardCeilingDollars", cfg.hardCeilingDollars)
            .put("requestedSellerAssistDollars", cfg.requestedSellerAssistDollars)
            .put("hardMonthlyPitiCapDollars", cfg.hardMonthlyPitiCapDollars)
            .put("estSellerCommissionAndFeesPercent", cfg.estSellerCommissionAndFeesPercent)
            .toString()

    fun parsePaSolarConfig(rawJson: String?): PaSolarListingConfig {
        if (rawJson.isNullOrBlank()) return PaSolarListingConfig()
        return runCatching {
            val o = JSONObject(rawJson)
            PaSolarListingConfig(
                ownershipType = o.optString("ownershipType", "OWNED_OUTRIGHT"),
                systemSizeKw = o.optDouble("systemSizeKw", 8.0).coerceIn(2.0, 30.0),
                monthlyLeaseOrPpaDollars = o.optDouble("monthlyLeaseOrPpaDollars", 165.0).coerceAtLeast(0.0),
                annualLeaseEscalatorPercent = o.optDouble("annualLeaseEscalatorPercent", 2.9).coerceIn(0.0, 8.0),
                remainingLeaseYears = o.optInt("remainingLeaseYears", 18).coerceIn(1, 25),
                currentRoofAgeYears = o.optInt("currentRoofAgeYears", 12).coerceIn(0, 40),
            )
        }.getOrDefault(PaSolarListingConfig())
    }

    fun serializePaSolarConfig(cfg: PaSolarListingConfig): String =
        JSONObject()
            .put("ownershipType", cfg.ownershipType)
            .put("systemSizeKw", cfg.systemSizeKw)
            .put("monthlyLeaseOrPpaDollars", cfg.monthlyLeaseOrPpaDollars)
            .put("annualLeaseEscalatorPercent", cfg.annualLeaseEscalatorPercent)
            .put("remainingLeaseYears", cfg.remainingLeaseYears)
            .put("currentRoofAgeYears", cfg.currentRoofAgeYears)
            .toString()

    fun parseRoomTaggedTourNotes(rawJson: String?): List<RoomTaggedTourNote> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(rawJson)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id", "").trim()
                    val note = o.optString("noteText", "").trim()
                    if (id.isNotBlank() && note.isNotBlank()) {
                        add(
                            RoomTaggedTourNote(
                                id = id,
                                propertyId = o.optString("propertyId", ""),
                                propertyLabel = o.optString("propertyLabel", "Open House Tour"),
                                roomTag = o.optString("roomTag", "LIVING_LAYOUT"),
                                noteText = note,
                                photoUri = o.optString("photoUri", ""),
                                isRedFlag = o.optBoolean("isRedFlag", false),
                                createdDateIso = o.optString("createdDateIso", ""),
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun serializeRoomTaggedTourNotes(notes: List<RoomTaggedTourNote>): String {
        val arr = JSONArray()
        notes.forEach { n ->
            arr.put(
                JSONObject()
                    .put("id", n.id)
                    .put("propertyId", n.propertyId)
                    .put("propertyLabel", n.propertyLabel)
                    .put("roomTag", n.roomTag)
                    .put("noteText", n.noteText)
                    .put("photoUri", n.photoUri)
                    .put("isRedFlag", n.isRedFlag)
                    .put("createdDateIso", n.createdDateIso)
            )
        }
        return arr.toString()
    }

    // ------------------------------------------------------------------------
    // MASTER WAVE 4 EVALUATOR
    // ------------------------------------------------------------------------

    fun evaluateWave4PaHouseHuntEdge(
        goal: HouseGoalEntity,
        eligibleAccounts: List<FinancialAccountEntity>,
        evaluatedProperties: List<PropertyAffordabilityEvaluation>,
        dualBuyerTourReport: DualBuyerTourScorecardReport,
        monthlyEssentialNeedsFloorDollars: Double,
        paTransferTaxBuyerPercent: Double = 1.0,
        rawRiskConfigJson: String? = "{}",
        rawUoFlaggedCsv: String? = "",
        rawEscalationConfigJson: String? = "{}",
        rawFinalistIdsCsv: String? = "",
        rawSolarConfigJson: String? = "{}",
        rawRoomNotesJson: String? = "[]",
        today: LocalDate = LocalDate.now(),
    ): Wave4PaHouseHuntEdgeBundle {
        val riskReport = evaluatePaAgeBasedRiskReserve(
            rawRiskConfigJson = rawRiskConfigJson,
            currentYear = today.year,
        )
        val uoReport = evaluatePaMunicipalUoChecklist(rawUoFlaggedCsv)
        val escalationReport = evaluateEscalationVsSellerAssist(
            rawConfigJson = rawEscalationConfigJson,
            goal = goal,
            buyerPaTransferTaxPercent = paTransferTaxBuyerPercent,
        )
        val finalistReport = evaluateHeadToHeadFinalistMatrix(
            evaluatedProperties = evaluatedProperties,
            eligibleAccounts = eligibleAccounts,
            dualBuyerTourReport = dualBuyerTourReport,
            goal = goal,
            monthlyEssentialNeedsFloorDollars = monthlyEssentialNeedsFloorDollars,
            rawFinalistIdsCsv = rawFinalistIdsCsv,
        )
        val solarReport = evaluatePaSolarListing(
            rawSolarConfigJson = rawSolarConfigJson,
            goal = goal,
        )
        val roomReport = evaluateShowingRoomOrganizer(rawRoomNotesJson)

        return Wave4PaHouseHuntEdgeBundle(
            ageRiskReserveReport = riskReport,
            municipalUoReport = uoReport,
            escalationOfferReport = escalationReport,
            finalistMatrixReport = finalistReport,
            solarEvaluationReport = solarReport,
            roomOrganizerReport = roomReport,
        )
    }

    // ------------------------------------------------------------------------
    // 1. PA SEWER-LATERAL, STUCCO, RADON & WELL/SEPTIC AGE-BASED RISK RESERVE
    // ------------------------------------------------------------------------

    fun evaluatePaAgeBasedRiskReserve(
        rawRiskConfigJson: String?,
        currentYear: Int = LocalDate.now().year,
    ): PaAgeRiskReserveReport {
        val cfg = parsePaPropertyRiskConfig(rawRiskConfigJson)
        val age = (currentYear - cfg.yearBuilt).coerceAtLeast(0)
        val eraLabel = when {
            cfg.yearBuilt < 1950 -> "Pre-1950 Historic / Cast-Iron & Knob-and-Tube Era (${age}y)"
            cfg.yearBuilt <= 1978 -> "1950–1978 Cast-Iron Sewer & Pre-Lead-Ban Era (${age}y)"
            cfg.yearBuilt <= 1994 -> "1979–1994 Copper/PVC Transition Era (${age}y)"
            cfg.yearBuilt <= 2010 -> "1995–2010 Peak SE-PA Stucco & Builder Boom Era (${age}y)"
            else -> "2011+ Modern PA UCC Code Era (${age}y)"
        }

        val hazards = mutableListOf<PaPropertyHazardItem>()

        // A. Cast-Iron / Terra-Cotta Sewer Lateral Risk
        if (cfg.waterSewerType == "PUBLIC_WATER_SEWER") {
            val isOldLateral = cfg.yearBuilt <= 1982
            hazards.add(
                PaPropertyHazardItem(
                    key = "PA_SEWER_LATERAL_CAM",
                    title = if (isOldLateral) "Cast-Iron / Clay Street Sewer-Lateral Camera Scope" else "PVC Sewer-Lateral Camera Scope",
                    severityCode = if (isOldLateral) "HIGH_PRIORITY" else "RECOMMENDED",
                    inspectionAddOnFeeDollars = 325.0,
                    realisticRemediationReserveDollars = if (isOldLateral) 3_500.0 else 500.0,
                    worstCaseExposureDollars = if (isOldLateral) 11_500.0 else 4_500.0,
                    parContingencyGuidance = "Check PAR Plumbing/Sewer-Scope box — PA boroughs hold the homeowner 100% liable for the underground pipe all the way to the street main!",
                )
            )
        }

        // B. 1995–2012 SE-PA Stucco Moisture Intrusion Risk
        if (cfg.exteriorType == "STUCCO") {
            val isPeakDangerStucco = cfg.yearBuilt in 1992..2013 && cfg.paRegionKey in setOf("SE_PA", "BERKS_LEHIGH_LANCASTER")
            hazards.add(
                PaPropertyHazardItem(
                    key = "PA_STUCCO_MOISTURE",
                    title = if (isPeakDangerStucco) "Invasive Stucco Moisture Probe (1992–2013 SE-PA Alert!)" else "Exterior Stucco & Window-Flashing Envelope Check",
                    severityCode = if (isPeakDangerStucco) "HIGH_PRIORITY" else "RECOMMENDED",
                    inspectionAddOnFeeDollars = if (isPeakDangerStucco) 795.0 else 450.0,
                    realisticRemediationReserveDollars = if (isPeakDangerStucco) 18_000.0 else 4_000.0,
                    worstCaseExposureDollars = if (isPeakDangerStucco) 55_000.0 else 18_000.0,
                    parContingencyGuidance = "Never rely on visual-only stucco inspection in SE-PA — require written seller permission for invasive OSB moisture probing around windows!",
                )
            )
        }

        // C. Pennsylvania Radon Gas (Reading Prong / Limestone Belt -> ~40% of PA basements >= 4.0 pCi/L)
        if (!cfg.alreadyHasRadonMitigation) {
            hazards.add(
                PaPropertyHazardItem(
                    key = "PA_RADON_TEST",
                    title = "48h Continuous PA Basement Radon Test (>= 4.0 pCi/L EPA Action)",
                    severityCode = "HIGH_PRIORITY",
                    inspectionAddOnFeeDollars = 155.0,
                    realisticRemediationReserveDollars = 1_450.0,
                    worstCaseExposureDollars = 2_200.0,
                    parContingencyGuidance = "Include PAR Radon Contingency — if >= 4.0 pCi/L, demand seller credit or certified PA DEP sub-slab mitigation (~$1,450).",
                )
            )
        }

        // D. Private Well & Septic Systems
        if (cfg.waterSewerType in setOf("WELL_AND_SEPTIC", "PUBLIC_WATER_SEPTIC")) {
            hazards.add(
                PaPropertyHazardItem(
                    key = "PA_SEPTIC_HYDRAULIC",
                    title = "PSMA Septic Pump, Baffle & Hydraulic-Load Inspection",
                    severityCode = "HIGH_PRIORITY",
                    inspectionAddOnFeeDollars = 675.0,
                    realisticRemediationReserveDollars = 3_000.0,
                    worstCaseExposureDollars = 28_000.0,
                    parContingencyGuidance = "Never accept a simple dye test — require a full PSMA open-tank & absorption-field hydraulic load inspection.",
                )
            )
        }
        if (cfg.waterSewerType == "WELL_AND_SEPTIC") {
            hazards.add(
                PaPropertyHazardItem(
                    key = "PA_WELL_LAB",
                    title = "PA Accredited Lab Well-Water Test (Coliform, Nitrates, Lead, PFAS) & Flow Rate",
                    severityCode = "HIGH_PRIORITY",
                    inspectionAddOnFeeDollars = 295.0,
                    realisticRemediationReserveDollars = 1_650.0,
                    worstCaseExposureDollars = 6_500.0,
                    parContingencyGuidance = "Verify >= 5 GPM sustained yield + UV sterilizer / acid neutralizer budget.",
                )
            )
        }

        // E. Pre-1978 Electrical / Lead / Oil-Tank Sweep
        if (cfg.yearBuilt <= 1978) {
            hazards.add(
                PaPropertyHazardItem(
                    key = "PRE_1978_ELEC_TANK",
                    title = "Pre-1978 Electrical Panel (FPE/Zinsco/100A) & Buried Oil-Tank Sweep",
                    severityCode = if (cfg.yearBuilt < 1960) "HIGH_PRIORITY" else "RECOMMENDED",
                    inspectionAddOnFeeDollars = 250.0,
                    realisticRemediationReserveDollars = 2_800.0,
                    worstCaseExposureDollars = 9_500.0,
                    parContingencyGuidance = "Check yard fill/vent pipes for abandoned underground heating-oil tanks and verify grounded 200A service.",
                )
            )
        }

        val totalInspFees = roundCents(hazards.sumOf { it.inspectionAddOnFeeDollars })
        val totalReserve = roundCents(hazards.sumOf { it.realisticRemediationReserveDollars })
        val totalWorstCase = roundCents(hazards.sumOf { it.worstCaseExposureDollars })
        val highCnt = hazards.count { it.severityCode == "HIGH_PRIORITY" }

        val grade = when {
            hazards.any { it.key == "PA_STUCCO_MOISTURE" && it.severityCode == "HIGH_PRIORITY" } || highCnt >= 3 ->
                "HIGH_SPECIALIST_INSPECT"
            highCnt >= 1 -> "MODERATE_STANDARD"
            else -> "LOW_MODERN"
        }

        val headline =
            "Invest ${fmtWhole(totalInspFees)} in targeted PA specialist add-ons to shield against ${fmtWhole(totalWorstCase)} in worst-case hidden defects (keep ${fmtWhole(totalReserve)} realistic post-close risk buffer)."

        return PaAgeRiskReserveReport(
            config = cfg,
            homeAgeYears = age,
            eraBadgeLabel = eraLabel,
            hazards = hazards,
            totalInspectionAddOnFeesDollars = totalInspFees,
            recommendedRiskReserveDollars = totalReserve,
            worstCaseUninspectedExposureDollars = totalWorstCase,
            overallRiskGrade = grade,
            summaryHeadline = headline,
        )
    }

    // ------------------------------------------------------------------------
    // 2. PA BOROUGH / TOWNSHIP USE & OCCUPANCY (U&O) RESALE CODE CHECKLIST
    // ------------------------------------------------------------------------

    fun evaluatePaMunicipalUoChecklist(rawFlaggedCsv: String?): PaMunicipalUoReport {
        val flaggedKeys = (rawFlaggedCsv ?: "")
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()

        val catalog = listOf(
            Triple("UO_SIDEWALK_BLOCKS", "Concrete Sidewalk & Curb-Apron Trip Hazards", "PA boroughs fail slabs with >= 1/2-inch vertical heave or spalling (~$350–$450 per concrete block).") to 750.0,
            Triple("UO_GFCI_OUTLETS", "GFCI Protection Within 6 ft of All Water Sources", "Required in kitchen, baths, basement, garage, laundry & exterior outlets.") to 280.0,
            Triple("UO_SMOKE_CO_10YR", "10-Year Sealed-Battery Smoke & Carbon-Monoxide Alarms", "Smoke detector on every level + inside/outside bedrooms; CO alarm near fuel appliances & attached garage.") to 220.0,
            Triple("UO_SUMP_DISCHARGE", "Sump-Pump & Downspout Sanitary-Sewer Disconnect", "PA townships strictly prohibit sump pumps discharging into the sanitary sewer lateral.") to 450.0,
            Triple("UO_HANDRAILS_GUARDS", "Interior/Exterior Stair Handrails (4+ Risers) & Porch Guards", "Continuous graspable handrail on all basement, main & porch stairs with >= 4 risers.") to 340.0,
            Triple("UO_HOUSE_NUMBERS_TPR", "4-Inch Reflective Street Numbers & Water-Heater TPR Pipe", "Visible 911 house numbers + metal/CPVC relief pipe terminating within 6 inches of floor.") to 140.0,
            Triple("UO_OPEN_PERMITS", "Zero Open / Unclosed Township Building Permits", "Verify finished basements, decks, sheds & HVAC swaps were closed out with the township code officer.") to 650.0,
        )

        val items = catalog.map { (meta, cost) ->
            PaUoInspectionItem(
                key = meta.first,
                title = meta.second,
                codeRequirement = meta.third,
                typicalCureCostDollars = cost,
                isFlaggedFailedOrMissing = meta.first in flaggedKeys,
            )
        }

        val flagged = items.filter { it.isFlaggedFailedOrMissing }
        val cureCost = roundCents(flagged.sumOf { it.typicalCureCostDollars })

        val certCode = when {
            flagged.isEmpty() -> "CLEAR_UO_LIKELY"
            "UO_SIDEWALK_BLOCKS" in flaggedKeys || "UO_OPEN_PERMITS" in flaggedKeys -> "ESCROW_OR_SELLER_CURE_NEEDED"
            else -> "CONDITIONAL_TEMP_UO"
        }

        val tip = if (flagged.isEmpty()) {
            "PAR Agreement of Sale Tip: Keep Paragraph 14 Municipal U&O seller-compliance language intact (never check 'Buyer assumes U&O repairs without cap' in boroughs with concrete sidewalks!)."
        } else {
            "${flagged.size} PA municipal U&O item(s) flagged (~${fmtWhole(cureCost)} est. cure). Under PAR ASR, require Seller to cure prior to settlement or credit ${fmtWhole(cureCost)} under a Temporary Access Certificate."
        }

        return PaMunicipalUoReport(
            items = items,
            flaggedCount = flagged.size,
            estimatedTotalCureCostDollars = cureCost,
            certificatePredictionCode = certCode,
            parAsrNegotiationTip = tip,
        )
    }

    // ------------------------------------------------------------------------
    // 3. ESCALATION-CLAUSE CAP VS. SELLER-ASSIST NET-PROCEEDS OFFER SIMULATOR
    // ------------------------------------------------------------------------

    fun evaluateEscalationVsSellerAssist(
        rawConfigJson: String?,
        goal: HouseGoalEntity,
        buyerPaTransferTaxPercent: Double = 1.0,
    ): EscalationVsSellerAssistReport {
        val cfg = parseEscalationOfferConfig(rawConfigJson, goal)
        val downPct = goal.downPaymentPercent.coerceIn(3.0, 80.0)

        // Conventional IPC (Interested Party Contribution / Seller Assist) maximum caps by Down Payment:
        // < 10% down (>90% LTV) = 3% max; 10%..24.99% down = 6% max; >= 25% down = 9% max
        val maxAssistPct = when {
            downPct >= 25.0 -> 9.0
            downPct >= 10.0 -> 6.0
            else -> 3.0
        }

        val steps = max(1, ((cfg.hardCeilingDollars - cfg.baseOfferDollars) / cfg.escalationIncrementDollars).roundToInt())
        val midPrice = min(
            cfg.hardCeilingDollars,
            cfg.baseOfferDollars + ((steps / 2).coerceAtLeast(1) * cfg.escalationIncrementDollars),
        )

        val candidatePrices = listOf(
            "Base Offer" to cfg.baseOfferDollars,
            "Mid Escalation (+${fmtWhole(cfg.escalationIncrementDollars)} steps)" to midPrice,
            "Hard Ceiling Cap" to cfg.hardCeilingDollars,
        )

        val grossMonthlyIncome = (goal.grossAnnualIncome / 12.0).coerceAtLeast(1.0)

        val tiers = candidatePrices.map { (label, price) ->
            val maxAllowedAssist = roundCents(price * (maxAssistPct / 100.0))
            val allowedAssist = min(cfg.requestedSellerAssistDollars, maxAllowedAssist)
            val forfeitedAssist = (cfg.requestedSellerAssistDollars - allowedAssist).coerceAtLeast(0.0)

            val sellerTransferTax = roundCents(price * 0.01) // PA standard 1% seller half
            val sellerComm = roundCents(price * (cfg.estSellerCommissionAndFeesPercent / 100.0))
            val netToSeller = roundCents(price - allowedAssist - sellerTransferTax - sellerComm)

            val downDollars = roundCents(price * (downPct / 100.0))
            val loanAmt = (price - downDollars).coerceAtLeast(0.0)
            val buyerClosingCosts = roundCents(price * ((goal.closingCostPercent.coerceAtLeast(2.5) + buyerPaTransferTaxPercent - 1.0) / 100.0))
            val exactWire = roundCents(downDollars + (buyerClosingCosts - allowedAssist).coerceAtLeast(0.0))

            val monthlyRate = (goal.mortgageRate30Yr.coerceAtLeast(1.0) / 100.0) / 12.0
            val nMonths = (goal.loanTermYears.coerceIn(10, 30) * 12)
            val pi = if (loanAmt <= 0.0) 0.0 else {
                val factor = (1.0 + monthlyRate).pow(nMonths.toDouble())
                loanAmt * (monthlyRate * factor) / (factor - 1.0)
            }
            val monthlyTax = (price * (goal.propertyTaxRatePercent / 100.0)) / 12.0
            val monthlyIns = goal.homeInsuranceAnnual / 12.0
            val monthlyPmi = if (downPct < 20.0) (loanAmt * (goal.pmiRatePercent / 100.0)) / 12.0 else 0.0
            val totalPiti = roundCents(pi + monthlyTax + monthlyIns + monthlyPmi + goal.hoaMonthly)

            val backDti = roundCents(((totalPiti + goal.existingMonthlyDebts) / grossMonthlyIncome) * 100.0)
            val pitiDelta = roundCents(cfg.hardMonthlyPitiCapDollars - totalPiti)

            EscalationTierRow(
                tierLabel = label,
                grossContractPriceDollars = roundCents(price),
                allowedSellerAssistDollars = allowedAssist,
                forfeitedAssistOverLtvCapDollars = roundCents(forfeitedAssist),
                sellerPaTransferTax1PctDollars = sellerTransferTax,
                sellerEstCommissionDollars = sellerComm,
                netProceedsToSellerDollars = netToSeller,
                buyerExactCashToCloseDollars = exactWire,
                buyerMonthlyPitiPlusHoaPmiDollars = totalPiti,
                buyerBackEndDtiPercent = backDti,
                staysUnderHardPitiCap = totalPiti <= cfg.hardMonthlyPitiCapDollars + 0.5,
                pitiCapDeltaDollars = pitiDelta,
            )
        }

        val ceilingTier = tiers.last()
        // What clean $0-assist offer price nets the seller the exact same proceeds as Hard Ceiling w/ assist?
        val sellerRetentionFactor = (1.0 - 0.01 - (cfg.estSellerCommissionAndFeesPercent / 100.0)).coerceAtLeast(0.80)
        val cleanNoAssistEquiv = roundDollars(ceilingTier.netProceedsToSellerDollars / sellerRetentionFactor)

        val headline = when {
            ceilingTier.forfeitedAssistOverLtvCapDollars > 1.0 ->
                "LTV Cap Alert: At ${downPct.toInt()}% down, lender rules cap Seller Assist at ${maxAssistPct.toInt()}% (${fmtWhole(ceilingTier.allowedSellerAssistDollars)}) — trim assist by ${fmtWhole(ceilingTier.forfeitedAssistOverLtvCapDollars)} so $0 is forfeited!"
            !ceilingTier.staysUnderHardPitiCap ->
                "Ceiling PITI Alert: Hard Ceiling (${fmtWhole(cfg.hardCeilingDollars)}) puts PITI at ${fmtWhole(ceilingTier.buyerMonthlyPitiPlusHoaPmiDollars)}/mo (${fmtWhole(-ceilingTier.pitiCapDeltaDollars)} above your ${fmtWhole(cfg.hardMonthlyPitiCapDollars)}/mo cap)."
            cfg.requestedSellerAssistDollars > 0.0 ->
                "Clean-Offer Insight: ${fmtWhole(cfg.hardCeilingDollars)} with ${fmtWhole(ceilingTier.allowedSellerAssistDollars)} assist nets the seller ${fmtWhole(ceilingTier.netProceedsToSellerDollars)} (same seller net as a ${fmtWhole(cleanNoAssistEquiv)} $0-assist offer) while keeping your PITI inside cap!"
            else ->
                "Strong Clean Escalation: Escalating in +${fmtWhole(cfg.escalationIncrementDollars)} steps to ${fmtWhole(cfg.hardCeilingDollars)} keeps PITI at ${fmtWhole(ceilingTier.buyerMonthlyPitiPlusHoaPmiDollars)}/mo (${fmtWhole(ceilingTier.pitiCapDeltaDollars)} below your cap)."
        }

        return EscalationVsSellerAssistReport(
            config = cfg,
            maxLtvAllowedAssistPercent = maxAssistPct,
            tiers = tiers,
            cleanNoAssistEquivalentAtCeilingDollars = cleanNoAssistEquiv,
            recommendationHeadline = headline,
        )
    }

    // ------------------------------------------------------------------------
    // 4. HEAD-TO-HEAD FINALIST MATRIX (TOP 2–3 REAL SAVED PA HOMES)
    // ------------------------------------------------------------------------

    fun evaluateHeadToHeadFinalistMatrix(
        evaluatedProperties: List<PropertyAffordabilityEvaluation>,
        eligibleAccounts: List<FinancialAccountEntity>,
        dualBuyerTourReport: DualBuyerTourScorecardReport,
        goal: HouseGoalEntity,
        monthlyEssentialNeedsFloorDollars: Double,
        rawFinalistIdsCsv: String? = "",
    ): HeadToHeadFinalistMatrixReport {
        // Strictly exclude sample properties when real saved properties exist; never invent artificial homes!
        val realProps = evaluatedProperties.filterNot { it.property.id.startsWith("prop_sample_") }
        if (realProps.size < 2) {
            return HeadToHeadFinalistMatrixReport(
                hasTwoOrMoreRealSavedHomes = false,
                finalistColumns = emptyList(),
                winnerPropertyId = null,
                winnerAddress = null,
                monthlySpreadBestVsWorstDollars = 0.0,
                closingWireSpreadBestVsWorstDollars = 0.0,
                summaryVerdict = if (realProps.isEmpty()) {
                    "Save 2 or 3 real PA homes in '3. Hunt' to unlock your side-by-side Head-to-Head Finalist Matrix."
                } else {
                    "1 real PA home shortlisted (${realProps.first().property.address}) — save 1 more contender to compare finalists side-by-side!"
                },
            )
        }

        val pinnedIds = (rawFinalistIdsCsv ?: "")
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        val chosenEvaluations = if (pinnedIds.size >= 2) {
            val matched = realProps.filter { it.property.id in pinnedIds }.take(3)
            if (matched.size >= 2) matched else realProps.take(3)
        } else {
            realProps.take(3)
        }

        val hasRealBank = eligibleAccounts.any {
            !it.id.endsWith("_sample") && !it.lastSyncedLabel.contains("sample", ignoreCase = true)
        }
        val totalLiquidDiamondCash = if (hasRealBank) {
            eligibleAccounts
                .filter { !it.id.endsWith("_sample") && it.accountType in setOf("CHECKING", "HOUSE_HYSA", "EMERGENCY_SAVINGS") }
                .sumOf { it.currentBalance.coerceAtLeast(0.0) }
        } else {
            chosenEvaluations.first().diamondHouseCashAvailable
        }

        val tourMap = dualBuyerTourReport.rows.associateBy { it.propertyId }
        val downFrac = (goal.downPaymentPercent.coerceIn(3.0, 80.0)) / 100.0
        val nonHousingNeeds = (monthlyEssentialNeedsFloorDollars - goal.currentMonthlyRent).coerceAtLeast(900.0)

        val preliminary = chosenEvaluations.map { ev ->
            val p = ev.property
            val sqft = p.sqft.coerceAtLeast(400)
            val ppsf = roundCents(p.askingPrice / sqft.toDouble())
            val downDollars = roundCents(p.askingPrice * downFrac)
            val wireNeeded = roundCents(ev.cashToCloseNeeded)
            val allInMonthly = roundCents(
                if (ev.allInMonthlyWithCommuteAndUtilities > 0.0) ev.allInMonthlyWithCommuteAndUtilities
                else ev.trueMonthlyHomeownerCost
            )
            val tourRow = tourMap[p.id]
            val consensus: Int? = if (tourRow != null && tourRow.alignmentCode != "UNRATED") {
                tourRow.combinedConsensusPercent
            } else null

            val postCloseReserve = roundCents((totalLiquidDiamondCash - wireNeeded).coerceAtLeast(0.0))
            val monthlyBurnPostClose = (allInMonthly + nonHousingNeeds).coerceAtLeast(1_500.0)
            val runwayMo = roundCents(postCloseReserve / monthlyBurnPostClose)

            // Higher composite score = better overall balance of low monthly burden, healthy post-close runway & high tour score
            val dtiScore = (50.0 - ev.backEndDtiPercent).coerceIn(0.0, 35.0) * 1.4
            val runwayScore = min(runwayMo, 9.0) * 4.0
            val tourBonus = ((consensus ?: 70) * 0.25)
            val dealBreakerPenalty = if (tourRow?.hasAnyDealBreaker == true) 35.0 else 0.0
            val composite = roundCents(dtiScore + runwayScore + tourBonus - dealBreakerPenalty)

            FinalistHomeColumn(
                propertyId = p.id,
                address = p.address,
                letterGrade = ev.letterGrade,
                askingPriceDollars = p.askingPrice,
                pricePerSqFtDollars = ppsf,
                downPaymentDollars = downDollars,
                exactClosingWireNeededDollars = wireNeeded,
                trueAllInMonthlyCostDollars = allInMonthly,
                backEndDtiPercent = roundCents(ev.backEndDtiPercent),
                tourConsensusPercent = consensus,
                postCloseLiquidReserveDollars = postCloseReserve,
                postCloseRunwayMonths = runwayMo,
                compositeWinnerScore = composite,
                isRecommendedWinner = false,
            )
        }

        val bestId = preliminary.maxByOrNull { it.compositeWinnerScore }?.propertyId
        val finalCols = preliminary.map { col ->
            col.copy(isRecommendedWinner = col.propertyId == bestId)
        }
        val winner = finalCols.first { it.isRecommendedWinner }
        val monthlySpread = roundCents(
            finalCols.maxOf { it.trueAllInMonthlyCostDollars } - finalCols.minOf { it.trueAllInMonthlyCostDollars }
        )
        val wireSpread = roundCents(
            finalCols.maxOf { it.exactClosingWireNeededDollars } - finalCols.minOf { it.exactClosingWireNeededDollars }
        )

        val verdict =
            "Top Pick: ${winner.address} (${winner.letterGrade}) at ${fmtWhole(winner.trueAllInMonthlyCostDollars)}/mo all-in with ${String.format(Locale.US, "%.1f", winner.postCloseRunwayMonths)} mo post-close Diamond runway (${fmtWhole(monthlySpread)}/mo spread across finalists)."

        return HeadToHeadFinalistMatrixReport(
            hasTwoOrMoreRealSavedHomes = true,
            finalistColumns = finalCols,
            winnerPropertyId = winner.propertyId,
            winnerAddress = winner.address,
            monthlySpreadBestVsWorstDollars = monthlySpread,
            closingWireSpreadBestVsWorstDollars = wireSpread,
            summaryVerdict = verdict,
        )
    }

    // ------------------------------------------------------------------------
    // 5. SOLAR ROOF LEASE / PPA VS. OWNED-SOLAR PA LISTING EVALUATOR
    // ------------------------------------------------------------------------

    fun evaluatePaSolarListing(
        rawSolarConfigJson: String?,
        goal: HouseGoalEntity,
    ): PaSolarEvaluationReport {
        val cfg = parsePaSolarConfig(rawSolarConfigJson)
        // Typical Pennsylvania solar insolation: ~1,180 kWh per kW DC per year
        val annualKwh = (cfg.systemSizeKw * 1_180.0).roundToInt()
        // Typical PECO / PPL full retail net-metering value ~ $0.175/kWh
        val monthlyElectricSaved = roundCents((annualKwh * 0.175) / 12.0)
        // PA SREC value (~1 SREC per 1,000 kWh @ ~$32/SREC; note leased systems give SRECs to the leasing company!)
        val annualSrecDollars = if (cfg.ownershipType == "ASSUMABLE_LEASE_OR_PPA") {
            0.0
        } else {
            roundCents((annualKwh / 1_000.0) * 32.0)
        }

        var remainingLeaseSum = 0.0
        if (cfg.ownershipType == "ASSUMABLE_LEASE_OR_PPA") {
            var curMonthly = cfg.monthlyLeaseOrPpaDollars
            val esc = 1.0 + (cfg.annualLeaseEscalatorPercent / 100.0)
            for (yr in 0 until cfg.remainingLeaseYears) {
                remainingLeaseSum += curMonthly * 12.0
                curMonthly *= esc
            }
        }
        remainingLeaseSum = roundCents(remainingLeaseSum)

        val dtiHitMonthly = if (cfg.ownershipType == "ASSUMABLE_LEASE_OR_PPA") {
            roundCents(cfg.monthlyLeaseOrPpaDollars)
        } else 0.0

        // Approximate mortgage buying power lost per $1/mo of DTI obligation at user's 30-yr rate
        val monthlyRate = (goal.mortgageRate30Yr.coerceAtLeast(1.0) / 100.0) / 12.0
        val factor = (1.0 + monthlyRate).pow(360.0)
        val loanPerMonthlyDollar = if (monthlyRate > 0.0) (factor - 1.0) / (monthlyRate * factor) else 160.0
        val buyingPowerLost = roundDollars(dtiHitMonthly * loanPerMonthlyDollar)

        // If roof is >= 10 years old under solar panels, future re-roofing requires solar detach & reset (~$550/kW, min $3,800)
        val roofDetachRisk = if (cfg.currentRoofAgeYears >= 10) {
            roundDollars(max(3_800.0, cfg.systemSizeKw * 550.0))
        } else 0.0

        val netMonthly = when (cfg.ownershipType) {
            "ASSUMABLE_LEASE_OR_PPA" -> roundCents(monthlyElectricSaved - cfg.monthlyLeaseOrPpaDollars)
            else -> roundCents(monthlyElectricSaved + (annualSrecDollars / 12.0))
        }

        val (verdictCode, headline) = when (cfg.ownershipType) {
            "OWNED_OUTRIGHT" -> "ASSET_BOOSTER" to
                "Owned PA Solar Asset ✓: Generates ~${String.format(Locale.US, "%,d", annualKwh)} kWh/yr (~${fmtWhole(netMonthly)}/mo PA net-metering + SREC value) with $0 DTI drag!"
            "SOLAR_LOAN_SELLER_PAYOFF" -> "REQUIRE_SELLER_LOAN_PAYOFF" to
                "Financed Solar UCC-1 Alert: Require Seller to pay off 100% of the solar loan from Seller's closing proceeds & terminate the UCC-1 lien at title!"
            else -> "LEASE_DTI_AND_ROOF_WARNING" to
                "20-Yr Solar Lease Warning: ${fmtWhole(dtiHitMonthly)}/mo lease adds directly to mortgage DTI (-${fmtWhole(buyingPowerLost)} buying power) with ${fmtWhole(remainingLeaseSum)} remaining escalated payments!"
        }

        val checklist = buildList {
            add("Verify PECO/PPL/Met-Ed bidirectional net-metering interconnection approval transfers to new owner.")
            if (cfg.ownershipType == "OWNED_OUTRIGHT") {
                add("Request PA Alternative Energy Credit (SREC) aggregator login transfer & inverter warranty transfer.")
            } else if (cfg.ownershipType == "SOLAR_LOAN_SELLER_PAYOFF") {
                add("Write into PAR ASR: 'Seller shall pay off solar financing in full at settlement and deliver UCC-3 termination.'")
            } else {
                add("Send full 20-year Lease/PPA contract + ${String.format(Locale.US, "%.1f%%", cfg.annualLeaseEscalatorPercent)} escalator schedule to your Loan Officer immediately for DTI inclusion.")
            }
            if (roofDetachRisk > 0.0) {
                add("Roof under panels is ${cfg.currentRoofAgeYears}y old — budget ${fmtWhole(roofDetachRisk)} just to unbolt & re-mount panels when re-roofing!")
            }
        }

        return PaSolarEvaluationReport(
            config = cfg,
            estAnnualProductionKwh = annualKwh,
            estMonthlyPecoPplNetMeteringSavingsDollars = monthlyElectricSaved,
            estAnnualPaSrecValueDollars = annualSrecDollars,
            monthlyNetElectricBenefitOrDragDollars = netMonthly,
            remainingLeaseTotalObligationDollars = remainingLeaseSum,
            addsToMortgageMonthlyDtiDollars = dtiHitMonthly,
            buyingPowerLostFromLeaseDtiDollars = buyingPowerLost,
            roofRemovalReinstallRiskDollars = roofDetachRisk,
            verdictCode = verdictCode,
            verdictHeadline = headline,
            titleAndContractChecklist = checklist,
        )
    }

    // ------------------------------------------------------------------------
    // 6. SHOWING QUICK-NOTE & ROOM-TAGGED PHOTO ORGANIZER
    // ------------------------------------------------------------------------

    fun evaluateShowingRoomOrganizer(rawRoomNotesJson: String?): ShowingRoomOrganizerReport {
        val all = parseRoomTaggedTourNotes(rawRoomNotesJson)
            .sortedByDescending { it.createdDateIso }
        val grouped = canonicalRoomTags.associate { (tagKey, _) ->
            tagKey to all.filter { it.roomTag == tagKey }
        }
        return ShowingRoomOrganizerReport(
            allNotes = all,
            notesByRoomTag = grouped,
            redFlagCount = all.count { it.isRedFlag },
            photoTaggedCount = all.count { it.photoUri.isNotBlank() },
        )
    }

    private fun roundCents(v: Double): Double = (v * 100.0).roundToInt() / 100.0

    private fun roundDollars(v: Double): Double = v.roundToInt().toDouble()

    private fun fmtWhole(v: Double): String {
        val rounded = v.roundToInt()
        return if (rounded < 0) {
            "-$" + String.format(Locale.US, "%,d", -rounded)
        } else {
            "$" + String.format(Locale.US, "%,d", rounded)
        }
    }
}
