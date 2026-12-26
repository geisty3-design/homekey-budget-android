package com.geist.homekey.domain

import com.geist.homekey.data.BudgetTransactionEntity
import com.geist.homekey.data.HouseGoalEntity
import com.geist.homekey.data.SavedPropertyEntity
import org.json.JSONObject
import java.time.LocalDate
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.roundToLong

// ============================================================================
// 1. PA COMMON LEVEL RATIO (CLR) & POST-SALE SCHOOL-TAX APPEAL RISK CHECKER
// ============================================================================

data class PaCountyClrPreset(
    val key: String,
    val countyLabel: String,
    val clrPercent: Double,          // PA STEB Common Level Ratio %
    val typicalCombinedMills: Double, // School + County + Township mills per $1,000 assessed
)

data class PaClrSchoolTaxAppealReport(
    val selectedCounty: PaCountyClrPreset,
    val presets: List<PaCountyClrPreset>,
    val purchasePrice: Double,
    val effectiveClrPercent: Double,
    val effectiveCombinedMillage: Double,
    val impliedPostSaleAssessedValue: Double,
    val sellerCurrentAnnualTax: Double,
    val reassessedPostAppealAnnualTax: Double,
    val annualTaxJumpIfAppealed: Double,
    val monthlyEscrowJumpIfAppealed: Double,
    val appealRiskLevel: String, // LOW_SAFE | MODERATE_WATCH | HIGH_APPEAL_RISK
    val riskBadgeLabel: String,
    val statusHeadline: String,
)

// ============================================================================
// 2. PA LOCAL EARNED INCOME TAX (EIT 1.0%-3.75%) TAKE-HOME DELTA CALCULATOR
// ============================================================================

data class PaEitMunicipalityPreset(
    val label: String,
    val eitPercent: Double,
)

data class PaLocalEitDeltaReport(
    val grossAnnualIncome: Double,
    val currentLocalEitPercent: Double,
    val targetLocalEitPercent: Double,
    val currentAnnualEitDollars: Double,
    val targetAnnualEitDollars: Double,
    val annualTakeHomeDeltaDollars: Double,  // positive = MORE take-home pay in target municipality
    val monthlyTakeHomeDeltaDollars: Double, // positive = MORE take-home pay per month
    val mortgageBuyingPowerDeltaDollars: Double,
    val presets: List<PaEitMunicipalityPreset>,
    val statusHeadline: String,
)

// ============================================================================
// 3. PA HEATING SYSTEM (GAS / OIL / PROPANE / HEAT PUMP) & WELL/SEPTIC ENGINE
// ============================================================================

data class PaHeatingAndWaterCostReport(
    val sqft: Int,
    val heatingProfileKey: String,     // NATURAL_GAS | HEAT_PUMP | PROPANE | HEATING_OIL | ELECTRIC_BASEBOARD
    val heatingProfileLabel: String,
    val waterSewerProfileKey: String,  // PUBLIC_WATER_SEWER | PRIVATE_WELL_SEPTIC
    val waterSewerProfileLabel: String,
    val avgMonthlyHeatingAndElectricDollars: Double,
    val peakJanuaryHeatingMonthDollars: Double,
    val monthlyWaterSewerOrSepticReserveDollars: Double,
    val totalMonthlyUtilityAndSystemReserveDollars: Double,
    val deltaVsNaturalGasPublicBaselineMonthly: Double,
    val upfrontPaInspectionNote: String,
)

// ============================================================================
// 4. DAILY COMMUTE FUEL, PA TURNPIKE E-ZPASS & VEHICLE WEAR CALCULATOR
// ============================================================================

data class PaCommuteCostReport(
    val realObservedMonthlyFuelSpend: Double,
    val currentRoundTripMiles: Double,
    val targetRoundTripMiles: Double,
    val commuteDaysPerWeek: Int,
    val dailyEzPassDollars: Double,
    val vehicleMpg: Double,
    val currentMonthlyMiles: Double,
    val targetMonthlyMiles: Double,
    val targetMonthlyFuelDollars: Double,
    val targetMonthlyWearAndTearDollars: Double,
    val targetMonthlyEzPassDollars: Double,
    val currentTotalMonthlyCommuteDollars: Double,
    val targetTotalMonthlyCommuteDollars: Double,
    val monthlyCommuteDeltaDollars: Double, // positive = target costs MORE per month
    val monthlyDriveHoursDelta: Double,
    val statusHeadline: String,
)

// ============================================================================
// 5. LISTING PRICE-CUT HISTORY & DAYS-ON-MARKET (DOM) SELLER-LEVERAGE METER
// ============================================================================

data class ListingDomMeta(
    val daysOnMarket: Int = 0,
    val originalListPrice: Double = 0.0,
    val targetEitPercent: Double = 1.0,
    val waterSewerProfile: String = "PUBLIC_WATER_SEWER",
)

data class EvaluatedListingLeverageRow(
    val propertyId: String,
    val addressLabel: String,
    val askingPrice: Double,
    val originalListPrice: Double,
    val priceCutDollars: Double,
    val priceCutPercent: Double,
    val daysOnMarket: Int,
    val leverageScore: Int, // 0..100
    val leverageTierLabel: String,
    val suggestedOfferDiscountPercent: Double,
    val suggestedNegotiatedOfferPrice: Double,
    val suggestedSellerAssistPercent: Double,
)

data class ListingDomLeverageReport(
    val rows: List<EvaluatedListingLeverageRow>,
    val highestLeverageAddressLabel: String,
    val summaryHeadline: String,
)

// ============================================================================
// 6. UNIFIED "TRUE MONTHLY COST BY ADDRESS" SCORECARD
// ============================================================================

data class AddressTrueMonthlyCostRow(
    val propertyId: String,
    val addressLabel: String,
    val isBaselineModel: Boolean,
    val askingPrice: Double,
    val monthlyPitiWithTaxGuard: Double,
    val monthlyHoa: Double,
    val monthlyHeatingAndWaterReserve: Double,
    val monthlyCommuteAndEzPass: Double,
    val monthlyLocalEitTaxEffect: Double, // >0 if target EIT > current EIT; <0 if moving lowers EIT!
    val trueAllInMonthlyLocationCost: Double,
)

data class UnifiedTrueLocationCostReport(
    val rows: List<AddressTrueMonthlyCostRow>,
    val bestValuePropertyId: String,
    val bestValueAddressLabel: String,
    val monthlySpreadBetweenBestAndHighest: Double,
    val summaryHeadline: String,
)

object FlagshipV46Engine {

    val paCountyClrPresets: List<PaCountyClrPreset> = listOf(
        PaCountyClrPreset("MONTGOMERY", "Montgomery County", 35.5, 44.5),
        PaCountyClrPreset("BERKS", "Berks County", 37.0, 43.2),
        PaCountyClrPreset("CHESTER", "Chester County", 37.8, 39.8),
        PaCountyClrPreset("BUCKS", "Bucks County", 7.7, 178.0),
        PaCountyClrPreset("LEHIGH", "Lehigh County", 55.4, 29.5),
        PaCountyClrPreset("LANCASTER", "Lancaster County", 64.8, 25.4),
        PaCountyClrPreset("DELAWARE", "Delaware County", 69.9, 28.2),
        PaCountyClrPreset("PHILADELPHIA", "Philadelphia", 100.0, 13.998),
        PaCountyClrPreset("CUSTOM", "Custom PA County / District", 35.5, 44.5),
    )

    val paEitPresets: List<PaEitMunicipalityPreset> = listOf(
        PaEitMunicipalityPreset("Std PA Twp / Boyertown / Pottstown (1.0%)", 1.00),
        PaEitMunicipalityPreset("Norristown (1.5%)", 1.50),
        PaEitMunicipalityPreset("Allentown (2.05%)", 2.05),
        PaEitMunicipalityPreset("Coatesville (2.5%)", 2.50),
        PaEitMunicipalityPreset("Reading (3.6%)", 3.60),
        PaEitMunicipalityPreset("Philadelphia Resident (3.75%)", 3.75),
    )

    private val fuelKeywords = listOf(
        "wawa",
        "sheetz",
        "sunoco",
        "exxon",
        "shell",
        "lukoil",
        "costco gas",
        "bjs fuel",
        "turkey hill",
        "rutters",
        "giant gas",
        "mobil",
    )

    // ========================================================================
    // 1. PA COMMON LEVEL RATIO (CLR) & POST-SALE SCHOOL-TAX APPEAL RISK
    // ========================================================================

    fun evaluatePaClrSchoolTaxAppealRisk(
        countyKey: String?,
        customClrPercent: Double,
        combinedMillageOverride: Double,
        purchasePrice: Double,
        sellerListedAnnualTax: Double,
        fallbackTaxRatePercent: Double,
    ): PaClrSchoolTaxAppealReport {
        val preset = paCountyClrPresets.firstOrNull { it.key == countyKey } ?: paCountyClrPresets.first()
        val price = purchasePrice.coerceAtLeast(50_000.0)
        val clrPct = if (preset.key == "CUSTOM") {
            customClrPercent.coerceIn(3.0, 120.0)
        } else {
            preset.clrPercent
        }
        val mills = if (combinedMillageOverride > 0.0 && preset.key == "CUSTOM") {
            combinedMillageOverride.coerceIn(5.0, 350.0)
        } else if (combinedMillageOverride > 0.0 && abs(combinedMillageOverride - 44.5) > 0.01 && preset.key == "MONTGOMERY") {
            combinedMillageOverride.coerceIn(5.0, 350.0)
        } else {
            preset.typicalCombinedMills
        }

        val impliedAssessed = roundToCents(price * (clrPct / 100.0))
        val reassessedTax = roundToCents(impliedAssessed * (mills / 1_000.0))
        val currentSellerTax = if (sellerListedAnnualTax > 0.0) {
            roundToCents(sellerListedAnnualTax)
        } else {
            roundToCents(price * (fallbackTaxRatePercent.coerceAtLeast(0.5) / 100.0))
        }

        val annualJump = roundToCents((reassessedTax - currentSellerTax).coerceAtLeast(0.0))
        val monthlyJump = roundToCents(annualJump / 12.0)

        // PA school districts commonly file assessment appeals when post-CLR tax jump exceeds ~$1,000/yr
        val (riskLevel, badge) = when {
            annualJump >= 1_000.0 -> "HIGH_APPEAL_RISK" to "Appeal Risk +$${annualJump.toInt()}/yr"
            annualJump >= 400.0 -> "MODERATE_WATCH" to "Watch +$${annualJump.toInt()}/yr"
            else -> "LOW_SAFE" to "CLR Aligned"
        }

        val headline = when (riskLevel) {
            "HIGH_APPEAL_RISK" ->
                String.format(
                    Locale.US,
                    "PA School-Tax Appeal Warning: At %s %.1f%% CLR (%.1f mills), sale price implies $%,.0f/yr tax (+$%,.0f/yr or +$%,.0f/mo above seller's $%,.0f bill).",
                    preset.countyLabel,
                    clrPct,
                    mills,
                    reassessedTax,
                    annualJump,
                    monthlyJump,
                    currentSellerTax,
                )
            "MODERATE_WATCH" ->
                String.format(
                    Locale.US,
                    "Moderate Gap: CLR-adjusted tax is $%,.0f/yr (+$%,.0f/yr above current $%,.0f bill) — usually below PA school-district legal appeal thresholds.",
                    reassessedTax,
                    annualJump,
                    currentSellerTax,
                )
            else ->
                String.format(
                    Locale.US,
                    "Safe Assessment: Current tax ($%,.0f/yr) already aligns with %s %.1f%% CLR ($%,.0f/yr) — minimal post-sale appeal risk.",
                    currentSellerTax,
                    preset.countyLabel,
                    clrPct,
                    reassessedTax,
                )
        }

        return PaClrSchoolTaxAppealReport(
            selectedCounty = preset,
            presets = paCountyClrPresets,
            purchasePrice = roundToCents(price),
            effectiveClrPercent = roundToCents(clrPct),
            effectiveCombinedMillage = roundToCents(mills),
            impliedPostSaleAssessedValue = impliedAssessed,
            sellerCurrentAnnualTax = currentSellerTax,
            reassessedPostAppealAnnualTax = reassessedTax,
            annualTaxJumpIfAppealed = annualJump,
            monthlyEscrowJumpIfAppealed = monthlyJump,
            appealRiskLevel = riskLevel,
            riskBadgeLabel = badge,
            statusHeadline = headline,
        )
    }

    // ========================================================================
    // 2. PA LOCAL EARNED INCOME TAX (EIT) TAKE-HOME DELTA CALCULATOR
    // ========================================================================

    fun evaluatePaLocalEitTakeHomeDelta(
        grossAnnualIncome: Double,
        currentLocalEitPercent: Double,
        targetLocalEitPercent: Double,
        activeMortgageRatePercent: Double,
    ): PaLocalEitDeltaReport {
        val gross = grossAnnualIncome.coerceAtLeast(0.0)
        val curPct = currentLocalEitPercent.coerceIn(0.0, 5.0)
        val tgtPct = targetLocalEitPercent.coerceIn(0.0, 5.0)

        val curAnnual = roundToCents(gross * (curPct / 100.0))
        val tgtAnnual = roundToCents(gross * (tgtPct / 100.0))
        val annualDelta = roundToCents(curAnnual - tgtAnnual) // + means target saves tax -> raises take-home!
        val monthlyDelta = roundToCents(annualDelta / 12.0)

        // How much 30-yr mortgage principal $1/mo supports at active rate
        val oneDollarLoan = inverseLoanFromMonthlyPi(abs(monthlyDelta), activeMortgageRatePercent, 30)
        val buyingPowerDelta = roundToCents(if (monthlyDelta >= 0.0) oneDollarLoan else -oneDollarLoan)

        val headline = when {
            gross <= 0.0 ->
                "Sync Diamond direct-deposit paydays or set gross annual income to see your exact PA township local EIT paycheck change."
            abs(monthlyDelta) < 2.0 ->
                String.format(
                    Locale.US,
                    "Same PA Local EIT (%.2f%% -> %.2f%%): $0/mo paycheck difference ($%,.0f/yr local wage tax).",
                    curPct,
                    tgtPct,
                    tgtAnnual,
                )
            monthlyDelta > 0.0 ->
                String.format(
                    Locale.US,
                    "Paycheck Raise! Moving %.2f%% -> %.2f%% PA EIT puts +$%,.0f/mo (+$%,.0f/yr) back in your paycheck (~+$%,.0f buying power).",
                    curPct,
                    tgtPct,
                    monthlyDelta,
                    annualDelta,
                    abs(buyingPowerDelta),
                )
            else ->
                String.format(
                    Locale.US,
                    "Higher Borough/City EIT: Moving %.2f%% -> %.2f%% reduces net pay by -$%,.0f/mo (-$%,.0f/yr) — factor this into your address budget.",
                    curPct,
                    tgtPct,
                    abs(monthlyDelta),
                    abs(annualDelta),
                )
        }

        return PaLocalEitDeltaReport(
            grossAnnualIncome = roundToCents(gross),
            currentLocalEitPercent = roundToCents(curPct),
            targetLocalEitPercent = roundToCents(tgtPct),
            currentAnnualEitDollars = curAnnual,
            targetAnnualEitDollars = tgtAnnual,
            annualTakeHomeDeltaDollars = annualDelta,
            monthlyTakeHomeDeltaDollars = monthlyDelta,
            mortgageBuyingPowerDeltaDollars = buyingPowerDelta,
            presets = paEitPresets,
            statusHeadline = headline,
        )
    }

    // ========================================================================
    // 3. PA HEATING SYSTEM & WELL / SEPTIC COST ENGINE
    // ========================================================================

    fun evaluatePaHeatingAndWellSepticProfile(
        sqft: Int,
        heatingProfileKey: String?,
        waterSewerProfileKey: String?,
    ): PaHeatingAndWaterCostReport {
        val safeSqft = sqft.coerceIn(700, 7_500)
        val sizeScale = safeSqft.toDouble() / 1_950.0

        val heatKey = heatingProfileKey?.uppercase(Locale.US) ?: "NATURAL_GAS"
        val (heatLabel, baseAvgMo, baseJanPeak) = when (heatKey) {
            "HEAT_PUMP" -> Triple("Electric Heat Pump + Central AC", 172.0, 265.0)
            "PROPANE" -> Triple("Delivered Propane Tank + Electric", 228.0, 395.0)
            "HEATING_OIL" -> Triple("PA Heating Oil (275-Gal Tank) + Electric", 252.0, 440.0)
            "ELECTRIC_BASEBOARD" -> Triple("Electric Baseboard Resistance", 282.0, 475.0)
            else -> Triple("Public Natural Gas Furnace + Electric", 150.0, 240.0)
        }

        val waterKey = if (waterSewerProfileKey == "PRIVATE_WELL_SEPTIC") {
            "PRIVATE_WELL_SEPTIC"
        } else {
            "PUBLIC_WATER_SEWER"
        }
        val (waterLabel, waterMo) = if (waterKey == "PRIVATE_WELL_SEPTIC") {
            "Private Well & On-Lot Septic (3-Yr Pump + Filter/Pump Reserve)" to 68.0
        } else {
            "Municipal Public Water & Sewer Bill" to 92.0
        }

        val avgHeat = roundToCents(baseAvgMo * sizeScale)
        val peakHeat = roundToCents(baseJanPeak * sizeScale)
        val totalMo = roundToCents(avgHeat + waterMo)
        val baselineGasPublic = roundToCents((150.0 * sizeScale) + 92.0)
        val delta = roundToCents(totalMo - baselineGasPublic)

        val note = when {
            waterKey == "PRIVATE_WELL_SEPTIC" && heatKey == "HEATING_OIL" ->
                "PA Due-Diligence Alert: Order PSMA Hydraulic Septic Inspection + Well Water (coliform/nitrates) + buried oil-tank sweep before BRI deadline."
            waterKey == "PRIVATE_WELL_SEPTIC" ->
                "PA Well/Septic Note: $0 municipal water bill, but set aside $68/mo for 3-yr septic pumping ($425), UV/filter media & well-pump CapEx."
            heatKey == "HEATING_OIL" || heatKey == "PROPANE" ->
                "PA Tank Proration Note: At PA closing, buyer reimburses seller at market $/gal for remaining oil/propane measured on tank gauge."
            else ->
                "Lowest-surprise PA utility profile: public water/sewer + piped gas/heat pump avoids lump-sum winter tank deliveries."
        }

        return PaHeatingAndWaterCostReport(
            sqft = safeSqft,
            heatingProfileKey = heatKey,
            heatingProfileLabel = heatLabel,
            waterSewerProfileKey = waterKey,
            waterSewerProfileLabel = waterLabel,
            avgMonthlyHeatingAndElectricDollars = avgHeat,
            peakJanuaryHeatingMonthDollars = peakHeat,
            monthlyWaterSewerOrSepticReserveDollars = waterMo,
            totalMonthlyUtilityAndSystemReserveDollars = totalMo,
            deltaVsNaturalGasPublicBaselineMonthly = delta,
            upfrontPaInspectionNote = note,
        )
    }

    // ========================================================================
    // 4. DAILY COMMUTE FUEL, PA TURNPIKE E-ZPASS & VEHICLE WEAR CALCULATOR
    // ========================================================================

    fun evaluatePaCommuteAndTurnpikeCalculator(
        currentRoundTripMiles: Double,
        targetRoundTripMiles: Double,
        commuteDaysPerWeek: Int,
        dailyEzPassDollars: Double,
        vehicleMpg: Double,
        allEligibleTransactions: List<BudgetTransactionEntity>,
        today: LocalDate = LocalDate.now(),
    ): PaCommuteCostReport {
        val curRt = currentRoundTripMiles.coerceIn(0.0, 250.0)
        val tgtRt = targetRoundTripMiles.coerceIn(0.0, 250.0)
        val daysWk = commuteDaysPerWeek.coerceIn(0, 7)
        val dailyTolls = dailyEzPassDollars.coerceIn(0.0, 60.0)
        val mpg = vehicleMpg.coerceIn(10.0, 120.0)

        val cutoff90d = today.minusDays(90).toString()
        val fuelTxs90d = allEligibleTransactions.filter { tx ->
            tx.type == "EXPENSE" && tx.dateIso >= cutoff90d &&
                fuelKeywords.any { kw -> "${tx.title} ${tx.merchantRaw}".lowercase(Locale.US).contains(kw) }
        }
        val observedMonthlyFuel = roundToCents(fuelTxs90d.sumOf { it.amount } / 3.0)

        val tripsPerMonth = daysWk * 4.33
        val curMilesMo = roundToCents(curRt * tripsPerMonth)
        val tgtMilesMo = roundToCents(tgtRt * tripsPerMonth)

        val paGasPricePerGal = 3.45
        val fuelPerMile = paGasPricePerGal / mpg
        val wearPerMile = 0.18 // tires, brakes, oil & mileage depreciation

        val curFuel = curMilesMo * fuelPerMile
        val curWear = curMilesMo * wearPerMile
        val curTotal = roundToCents(curFuel + curWear)

        val tgtFuel = roundToCents(tgtMilesMo * fuelPerMile)
        val tgtWear = roundToCents(tgtMilesMo * wearPerMile)
        val tgtTolls = roundToCents(dailyTolls * tripsPerMonth)
        val tgtTotal = roundToCents(tgtFuel + tgtWear + tgtTolls)

        val deltaDollars = roundToCents(tgtTotal - curTotal)
        val hoursDelta = roundToCents((tgtMilesMo - curMilesMo) / 34.0)

        val headline = when {
            abs(deltaDollars) < 5.0 ->
                String.format(
                    Locale.US,
                    "Commute Neutral: $%,.0f/mo fuel + wear + E-ZPass (%.0f mi/mo).",
                    tgtTotal,
                    tgtMilesMo,
                )
            deltaDollars > 0.0 ->
                String.format(
                    Locale.US,
                    "Adds +$%,.0f/mo (+%.1f hrs/mo driving) in fuel, vehicle wear & PA Turnpike tolls vs. current commute.",
                    deltaDollars,
                    max(0.0, hoursDelta),
                )
            else ->
                String.format(
                    Locale.US,
                    "Saves -$%,.0f/mo (and %.1f hrs/mo in the car!) vs. your current commute.",
                    abs(deltaDollars),
                    abs(hoursDelta),
                )
        }

        return PaCommuteCostReport(
            realObservedMonthlyFuelSpend = observedMonthlyFuel,
            currentRoundTripMiles = roundToCents(curRt),
            targetRoundTripMiles = roundToCents(tgtRt),
            commuteDaysPerWeek = daysWk,
            dailyEzPassDollars = roundToCents(dailyTolls),
            vehicleMpg = roundToCents(mpg),
            currentMonthlyMiles = curMilesMo,
            targetMonthlyMiles = tgtMilesMo,
            targetMonthlyFuelDollars = tgtFuel,
            targetMonthlyWearAndTearDollars = tgtWear,
            targetMonthlyEzPassDollars = tgtTolls,
            currentTotalMonthlyCommuteDollars = curTotal,
            targetTotalMonthlyCommuteDollars = tgtTotal,
            monthlyCommuteDeltaDollars = deltaDollars,
            monthlyDriveHoursDelta = hoursDelta,
            statusHeadline = headline,
        )
    }

    // ========================================================================
    // 5. LISTING PRICE-CUT HISTORY & DAYS-ON-MARKET (DOM) SELLER-LEVERAGE METER
    // ========================================================================

    fun parsePropertyDomMetaMap(rawJson: String?): Map<String, ListingDomMeta> {
        if (rawJson.isNullOrBlank()) return emptyMap()
        return runCatching {
            val root = JSONObject(rawJson)
            val out = LinkedHashMap<String, ListingDomMeta>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val o = root.optJSONObject(k) ?: continue
                out[k] = ListingDomMeta(
                    daysOnMarket = o.optInt("daysOnMarket", 0).coerceAtLeast(0),
                    originalListPrice = o.optDouble("originalListPrice", 0.0).coerceAtLeast(0.0),
                    targetEitPercent = o.optDouble("targetEitPercent", 1.0).coerceIn(0.0, 5.0),
                    waterSewerProfile = o.optString("waterSewerProfile", "PUBLIC_WATER_SEWER"),
                )
            }
            out
        }.getOrDefault(emptyMap())
    }

    fun serializePropertyDomMetaMap(map: Map<String, ListingDomMeta>): String {
        val root = JSONObject()
        map.forEach { (k, v) ->
            if (k.isNotBlank()) {
                root.put(
                    k,
                    JSONObject()
                        .put("daysOnMarket", v.daysOnMarket.coerceAtLeast(0))
                        .put("originalListPrice", roundToCents(v.originalListPrice))
                        .put("targetEitPercent", roundToCents(v.targetEitPercent))
                        .put("waterSewerProfile", v.waterSewerProfile),
                )
            }
        }
        return root.toString()
    }

    fun evaluateListingDomAndPriceCutLeverage(
        savedProperties: List<SavedPropertyEntity>,
        domMetaJson: String?,
        fallbackHomePrice: Double,
    ): ListingDomLeverageReport {
        val metaMap = parsePropertyDomMetaMap(domMetaJson)

        fun scoreSingle(id: String, label: String, ask: Double, meta: ListingDomMeta): EvaluatedListingLeverageRow {
            val safeAsk = ask.coerceAtLeast(50_000.0)
            val orig = if (meta.originalListPrice >= safeAsk) meta.originalListPrice else safeAsk
            val cutDollars = roundToCents((orig - safeAsk).coerceAtLeast(0.0))
            val cutPct = if (orig > 0.0) roundToCents((cutDollars / orig) * 100.0) else 0.0
            val dom = meta.daysOnMarket.coerceAtLeast(0)

            val domPoints = when {
                dom >= 75 -> 62
                dom >= 45 -> 48
                dom >= 25 -> 32
                dom >= 12 -> 16
                else -> 6
            }
            val cutPoints = when {
                cutPct >= 5.0 -> 35
                cutPct >= 2.0 -> 24
                cutPct > 0.1 -> 15
                else -> 0
            }
            val score = (domPoints + cutPoints).coerceIn(0, 100)

            val (tier, discPct, assistPct) = when {
                score >= 70 -> Triple("High Seller Pressure (60d+ / Price Cuts)", 4.5, 4.0)
                score >= 45 -> Triple("Strong Buyer Leverage (30-60d DOM)", 3.0, 3.0)
                score >= 22 -> Triple("Balanced Negotiation Window", 1.5, 2.0)
                else -> Triple("Fresh / Competitive Listing (<15d)", 0.0, 1.0)
            }
            val suggestedOffer = roundToCents(safeAsk * (1.0 - discPct / 100.0))

            return EvaluatedListingLeverageRow(
                propertyId = id,
                addressLabel = label,
                askingPrice = roundToCents(safeAsk),
                originalListPrice = roundToCents(orig),
                priceCutDollars = cutDollars,
                priceCutPercent = cutPct,
                daysOnMarket = dom,
                leverageScore = score,
                leverageTierLabel = tier,
                suggestedOfferDiscountPercent = discPct,
                suggestedNegotiatedOfferPrice = suggestedOffer,
                suggestedSellerAssistPercent = assistPct,
            )
        }

        val rows = if (savedProperties.isNotEmpty()) {
            savedProperties.map { prop ->
                scoreSingle(
                    id = prop.id,
                    label = prop.address,
                    ask = prop.askingPrice,
                    meta = metaMap[prop.id] ?: ListingDomMeta(),
                )
            }.sortedByDescending { it.leverageScore }
        } else {
            listOf(
                scoreSingle(
                    id = "_baseline_model",
                    label = "Candidate Listing Model (Save Zillow/Redfin homes to track multiple)",
                    ask = fallbackHomePrice,
                    meta = metaMap["_baseline_model"] ?: ListingDomMeta(),
                )
            )
        }

        val top = rows.first()
        val summary = if (top.daysOnMarket == 0 && top.priceCutDollars == 0.0) {
            "Enter Days on Market (DOM) and original list price for any shortlisted home to calculate seller carrying pressure and realistic PA discount + Seller Assist leverage."
        } else {
            String.format(
                Locale.US,
                "Top Leverage: %s (%dd DOM · -$%,.0f cut) -> Score %d/100 · Target $%,.0f offer + %.1f%% PA Seller Assist.",
                top.addressLabel,
                top.daysOnMarket,
                top.priceCutDollars,
                top.leverageScore,
                top.suggestedNegotiatedOfferPrice,
                top.suggestedSellerAssistPercent,
            )
        }

        return ListingDomLeverageReport(
            rows = rows,
            highestLeverageAddressLabel = top.addressLabel,
            summaryHeadline = summary,
        )
    }

    // ========================================================================
    // 6. UNIFIED "TRUE MONTHLY COST BY ADDRESS" SCORECARD
    // ========================================================================

    fun evaluateUnifiedTrueMonthlyCostByAddress(
        savedProperties: List<SavedPropertyEntity>,
        goal: HouseGoalEntity,
        activeDownPercent: Double,
        activeRatePercent: Double,
        activeTermYears: Int,
        paClrReport: PaClrSchoolTaxAppealReport,
        currentLocalEitPercent: Double,
        defaultTargetLocalEitPercent: Double,
        defaultHeatingProfileKey: String,
        defaultWaterSewerProfileKey: String,
        currentRoundTripMiles: Double,
        defaultTargetRoundTripMiles: Double,
        defaultCommuteDaysPerWeek: Int,
        dailyEzPassDollars: Double,
        vehicleMpg: Double,
        domMetaJson: String?,
    ): UnifiedTrueLocationCostReport {
        val metaMap = parsePropertyDomMetaMap(domMetaJson)
        val downPct = activeDownPercent.coerceIn(3.0, 60.0)
        val rate = activeRatePercent.coerceIn(2.0, 12.0)
        val years = activeTermYears.coerceIn(10, 30)

        fun buildRow(
            id: String,
            label: String,
            isBaseline: Boolean,
            price: Double,
            listedAnnualTax: Double,
            hoaMo: Double,
            sqft: Int,
            heatKey: String,
            waterKey: String,
            rtMiles: Double,
            daysPerWk: Int,
            targetEitPct: Double,
        ): AddressTrueMonthlyCostRow {
            val safePrice = price.coerceAtLeast(50_000.0)
            val downDollars = safePrice * (downPct / 100.0)
            val loan = (safePrice - downDollars).coerceAtLeast(0.0)
            val pi = computeMonthlyPi(loan, rate, years)
            val pmi = if (downPct < 20.0) (loan * (goal.pmiRatePercent / 100.0)) / 12.0 else 0.0

            // Guard against low seller taxes using PA CLR reassessment when gap >= $1,000/yr
            val clrCheck = evaluatePaClrSchoolTaxAppealRisk(
                countyKey = paClrReport.selectedCounty.key,
                customClrPercent = paClrReport.effectiveClrPercent,
                combinedMillageOverride = paClrReport.effectiveCombinedMillage,
                purchasePrice = safePrice,
                sellerListedAnnualTax = listedAnnualTax,
                fallbackTaxRatePercent = goal.propertyTaxRatePercent,
            )
            val effectiveAnnualTax = if (clrCheck.appealRiskLevel == "HIGH_APPEAL_RISK") {
                clrCheck.reassessedPostAppealAnnualTax
            } else {
                clrCheck.sellerCurrentAnnualTax
            }
            val piti = roundToCents(pi + pmi + (effectiveAnnualTax / 12.0) + (goal.homeInsuranceAnnual / 12.0))

            val utilReport = evaluatePaHeatingAndWellSepticProfile(
                sqft = sqft,
                heatingProfileKey = heatKey,
                waterSewerProfileKey = waterKey,
            )
            val commuteReport = evaluatePaCommuteAndTurnpikeCalculator(
                currentRoundTripMiles = currentRoundTripMiles,
                targetRoundTripMiles = rtMiles,
                commuteDaysPerWeek = daysPerWk,
                dailyEzPassDollars = dailyEzPassDollars,
                vehicleMpg = vehicleMpg,
                allEligibleTransactions = emptyList(),
            )
            val eitReport = evaluatePaLocalEitTakeHomeDelta(
                grossAnnualIncome = goal.grossAnnualIncome,
                currentLocalEitPercent = currentLocalEitPercent,
                targetLocalEitPercent = targetEitPct,
                activeMortgageRatePercent = rate,
            )
            // If moving reduces take-home pay (monthlyTakeHomeDeltaDollars < 0), that's an extra monthly cost (+); if it raises take-home pay, it reduces true monthly cost (-)!
            val eitCostEffect = roundToCents(-eitReport.monthlyTakeHomeDeltaDollars)

            val allIn = roundToCents(
                piti + hoaMo + utilReport.totalMonthlyUtilityAndSystemReserveDollars +
                    commuteReport.targetTotalMonthlyCommuteDollars + eitCostEffect
            )

            return AddressTrueMonthlyCostRow(
                propertyId = id,
                addressLabel = label,
                isBaselineModel = isBaseline,
                askingPrice = roundToCents(safePrice),
                monthlyPitiWithTaxGuard = piti,
                monthlyHoa = roundToCents(hoaMo),
                monthlyHeatingAndWaterReserve = utilReport.totalMonthlyUtilityAndSystemReserveDollars,
                monthlyCommuteAndEzPass = commuteReport.targetTotalMonthlyCommuteDollars,
                monthlyLocalEitTaxEffect = eitCostEffect,
                trueAllInMonthlyLocationCost = allIn,
            )
        }

        val rows = if (savedProperties.isNotEmpty()) {
            savedProperties.map { prop ->
                val meta = metaMap[prop.id]
                buildRow(
                    id = prop.id,
                    label = prop.address,
                    isBaseline = false,
                    price = prop.askingPrice,
                    listedAnnualTax = prop.annualPropertyTax,
                    hoaMo = prop.monthlyHoa,
                    sqft = prop.sqft,
                    heatKey = prop.heatingUtilityProfile.ifBlank { defaultHeatingProfileKey },
                    waterKey = meta?.waterSewerProfile ?: defaultWaterSewerProfileKey,
                    rtMiles = if (prop.roundTripCommuteMiles > 0.0) prop.roundTripCommuteMiles else defaultTargetRoundTripMiles,
                    daysPerWk = prop.commuteDaysPerWeek,
                    targetEitPct = meta?.targetEitPercent ?: defaultTargetLocalEitPercent,
                )
            }.sortedBy { it.trueAllInMonthlyLocationCost }
        } else {
            listOf(
                buildRow(
                    id = "_baseline_target",
                    label = "${goal.goalName} (Baseline Target Model)",
                    isBaseline = true,
                    price = goal.targetHomePrice,
                    listedAnnualTax = 0.0,
                    hoaMo = goal.hoaMonthly,
                    sqft = 1_950,
                    heatKey = defaultHeatingProfileKey,
                    waterKey = defaultWaterSewerProfileKey,
                    rtMiles = defaultTargetRoundTripMiles,
                    daysPerWk = defaultCommuteDaysPerWeek,
                    targetEitPct = defaultTargetLocalEitPercent,
                )
            )
        }

        val best = rows.first()
        val highest = rows.last()
        val spread = roundToCents((highest.trueAllInMonthlyLocationCost - best.trueAllInMonthlyLocationCost).coerceAtLeast(0.0))

        val headline = if (rows.size >= 2) {
            String.format(
                Locale.US,
                "#1 True-Cost Winner: %s at $%,.0f/mo all-in (saves $%,.0f/mo vs. highest shortlisted home after PA taxes, EIT, heat/water & commute).",
                best.addressLabel,
                best.trueAllInMonthlyLocationCost,
                spread,
            )
        } else {
            String.format(
                Locale.US,
                "All-In True Location Cost: $%,.0f/mo (PITI + PA CLR Tax Guard + Heat/Water + Commute + Local EIT). Share Zillow/Redfin listings to compare addresses side-by-side!",
                best.trueAllInMonthlyLocationCost,
            )
        }

        return UnifiedTrueLocationCostReport(
            rows = rows,
            bestValuePropertyId = best.propertyId,
            bestValueAddressLabel = best.addressLabel,
            monthlySpreadBetweenBestAndHighest = spread,
            summaryHeadline = headline,
        )
    }

    // ========================================================================
    // SHARED HELPERS
    // ========================================================================

    private fun computeMonthlyPi(principal: Double, annualRatePct: Double, termYears: Int): Double {
        if (principal <= 0.0) return 0.0
        val n = (termYears * 12).coerceAtLeast(1)
        val r = (annualRatePct / 100.0) / 12.0
        if (r <= 0.000001) return principal / n
        val factor = (1.0 + r).pow(n)
        return principal * (r * factor) / (factor - 1.0)
    }

    private fun inverseLoanFromMonthlyPi(monthlyPi: Double, annualRatePct: Double, termYears: Int): Double {
        if (monthlyPi <= 0.0) return 0.0
        val n = (termYears * 12).coerceAtLeast(1)
        val r = (annualRatePct / 100.0) / 12.0
        if (r <= 0.000001) return monthlyPi * n
        val factor = (1.0 + r).pow(n)
        return monthlyPi * (factor - 1.0) / (r * factor)
    }

    private fun roundToCents(v: Double): Double = (v * 100.0).roundToLong() / 100.0
}
