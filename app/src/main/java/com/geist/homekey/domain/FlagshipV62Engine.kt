package com.geist.homekey.domain

import com.geist.homekey.data.BudgetTransactionEntity
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

// ============================================================================
// CHAPTER 2 · WAVE 7 (v6.2.0)
// PA HOMEOWNER SEASONAL OPERATIONS, ENERGY EFFICIENCY & CONTRACTOR SHIELD
// 1. PA 4-Season Preventative Home Maintenance Checklist & Reminders
// 2. Utility Bill Weather-Anomaly & Hidden Water/HVAC Leak Detector
// 3. 3-Bid Contractor Quote Comparator & PA HICPA (>33%) Deposit Guardrail
// 4. Federal 25C Home Energy Tax-Credit (30%) & PA Act 129 Utility Rebate ROI
// 5. Local Offline Room-by-Room Home Inventory & HO-3 Claim Vault
// 6. Annual PA County Property-Tax Appeal Checkup Worksheet (Assessed ÷ CLR)
// ============================================================================

// 1. PA 4-Season Preventative Home Maintenance Checklist
data class PaSeasonalMaintTask(
    val key: String,
    val season: String, // SPRING | SUMMER | FALL | WINTER
    val title: String,
    val paRiskPreventedNote: String,
    val estimatedEmergencyAvoidedDollars: Double,
    val isCompletedThisYear: Boolean,
)

data class PaSeasonalMaintenanceReport(
    val currentSeason: String,
    val activeYear: Int,
    val tasks: List<PaSeasonalMaintTask>,
    val currentSeasonCompletedCount: Int,
    val currentSeasonTotalCount: Int,
    val totalCompletedCount: Int,
    val totalEmergencyRiskShieldedDollars: Double,
    val statusHeadline: String,
)

// 2. Utility Bill Weather-Anomaly & Hidden Water/HVAC Leak Detector
data class UtilityStreamAnomalyRow(
    val streamKey: String, // WATER_SEWER | ELECTRIC_GAS_HEAT
    val label: String,
    val latestMonthKey: String,
    val latestSpendDollars: Double,
    val baselineMedianDollars: Double,
    val spikePercent: Double,
    val spikeDeltaDollars: Double,
    val anomalyCode: String, // NORMAL | WATCH | WATER_LEAK_ALERT | HVAC_EFFICIENCY_SPIKE
    val diagnosisTip: String,
)

data class UtilityAnomalyLeakReport(
    val hasUtilityHistory: Boolean,
    val rows: List<UtilityStreamAnomalyRow>,
    val activeAlertCount: Int,
    val trailingMonthlyUtilityTotalDollars: Double,
    val statusHeadline: String,
)

// 3. 3-Bid Contractor Quote Comparator & PA HICPA Deposit Guardrail
data class ContractorBidQuote(
    val id: String,
    val contractorName: String,
    val projectScope: String,
    val totalBidDollars: Double,
    val upfrontDepositDollars: Double,
    val paHicRegistrationNumber: String = "", // e.g. PA148291
    val hasVerifiedCoiInsurance: Boolean = false,
    val includesFinalLienWaiver: Boolean = false,
    val laborWarrantyYears: Int = 1,
)

data class EvaluatedContractorBid(
    val quote: ContractorBidQuote,
    val upfrontDepositPercent: Double,
    val exceedsPaHicpaOneThirdDepositRule: Boolean,
    val hasValidPaHicFormat: Boolean,
    val safetyScoreOutOf100: Int,
    val redFlags: List<String>,
    val isRecommendedSafestValue: Boolean,
)

data class PaContractorBidComparatorReport(
    val evaluatedBids: List<EvaluatedContractorBid>,
    val lowestCompliantBidDollars: Double?,
    val spreadHighToLowDollars: Double,
    val flaggedHicpaViolationCount: Int,
    val recommendedContractorName: String?,
    val statusHeadline: String,
)

// 4. Federal 25C Home Energy Tax-Credit (30%) & PA Act 129 Utility Rebate ROI
data class PaEnergy25cConfig(
    val upgradeTypeKey: String = "HEAT_PUMP_HVAC", // HEAT_PUMP_HVAC | HEAT_PUMP_WATER_HEATER | ATTIC_INSULATION_AIR_SEAL | PANEL_200A_UPGRADE | ENERGY_STAR_WINDOWS
    val paUtilityProviderKey: String = "PECO", // PECO | PPL | MET_ED | DUQUESNE
    val projectGrossCostDollars: Double = 9_500.0,
    val estimatedMonthlyBillDropDollars: Double = 85.0,
)

data class PaEnergy25cRebateReport(
    val config: PaEnergy25cConfig,
    val upgradeDisplayLabel: String,
    val federal25cCredit30PctDollars: Double,
    val federal25cStatutoryCapDollars: Double,
    val paAct129UtilityRebateDollars: Double,
    val totalIncentivesStackedDollars: Double,
    val netOutOfPocketCostDollars: Double,
    val annualUtilitySavingsDollars: Double,
    val paybackYears: Double,
    val taxFreeAnnualRoiPercent: Double,
    val statusHeadline: String,
)

// 5. Local Offline Room-by-Room Home Inventory & HO-3 Claim Vault
data class HomeInventoryVaultItem(
    val id: String,
    val roomTag: String, // Kitchen | Living Room | Primary Bedroom | Home Office | Basement / Mech | Garage / Outdoor
    val itemName: String,
    val brandModel: String = "",
    val serialNumber: String = "",
    val replacementValueDollars: Double,
    val purchaseYear: Int = 2026,
    val localPhotoPath: String = "",
)

data class HomeInventoryHo3VaultReport(
    val items: List<HomeInventoryVaultItem>,
    val roomTotalsDollars: Map<String, Double>,
    val totalDocumentedReplacementDollars: Double,
    val estimatedHo3CoverageCLimitDollars: Double,
    val photoBackedItemCount: Int,
    val serialBackedItemCount: Int,
    val claimExportCsvText: String,
    val statusHeadline: String,
)

// 6. Annual PA County Property-Tax Appeal Checkup Worksheet
data class PaAnnualTaxAppealConfig(
    val countyKey: String = "MONTGOMERY",
    val countyAssessedValueDollars: Double = 148_000.0,
    val customClrPercentOverride: Double = 0.0, // 0 = use official county CLR default
    val estimatedCurrentMarketCompsDollars: Double = 395_000.0,
    val currentAnnualTotalPropertyTaxDollars: Double = 6_400.0,
)

data class PaAnnualTaxAppealCheckupReport(
    val config: PaAnnualTaxAppealConfig,
    val effectiveCountyClrPercent: Double,
    val impliedAssessedMarketValueDollars: Double,
    val overAssessmentDollars: Double,
    val overAssessmentPercent: Double,
    val targetFairAssessedValueDollars: Double,
    val projectedAnnualTaxSavingsDollars: Double,
    val projectedFiveYearTaxSavingsDollars: Double,
    val nextPaAppealDeadlineIso: String,
    val daysUntilAppealDeadline: Int,
    val verdictCode: String, // APPEAL_STRONG_WIN | BORDERLINE_WATCH | DO_NOT_APPEAL_UNDER_ASSESSED
    val statusHeadline: String,
)

data class Wave7PaHomeownerOpsBundle(
    val seasonalMaintReport: PaSeasonalMaintenanceReport,
    val utilityLeakReport: UtilityAnomalyLeakReport,
    val contractorBidsReport: PaContractorBidComparatorReport,
    val energy25cReport: PaEnergy25cRebateReport,
    val homeInventoryVaultReport: HomeInventoryHo3VaultReport,
    val annualTaxAppealReport: PaAnnualTaxAppealCheckupReport,
)

object FlagshipV62Engine {

    private val PA_COUNTY_CLR_DEFAULTS = mapOf(
        "MONTGOMERY" to 34.5,
        "BUCKS" to 7.0,
        "CHESTER" to 33.7,
        "DELAWARE" to 62.5,
        "BERKS" to 37.8,
        "LEHIGH" to 52.4,
        "NORTHAMPTON" to 19.6,
        "LANCASTER" to 60.4,
        "YORK" to 58.0,
        "ALLEGHENY" to 54.5,
        "PHILADELPHIA" to 100.0,
    )

    // Counties with Aug 1 annual deadline vs Sep 1 in PA
    private val PA_AUG_1_DEADLINE_COUNTIES = setOf("MONTGOMERY", "BUCKS", "CHESTER", "DELAWARE", "LEHIGH", "NORTHAMPTON")

    val INVENTORY_ROOMS = listOf(
        "Kitchen",
        "Living Room",
        "Primary Bedroom",
        "Home Office",
        "Basement / Mech",
        "Garage / Outdoor",
    )

    fun evaluateWave7PaHomeownerOps(
        allEligibleTransactions: List<BudgetTransactionEntity>,
        closedProfile: ClosedHomeProfile,
        rawSeasonalMaintDoneCsv: String? = "",
        rawContractorBidsJson: String? = "[]",
        rawEnergy25cConfigJson: String? = "{}",
        rawHomeInventoryJson: String? = "[]",
        rawAnnualTaxAppealJson: String? = "{}",
        today: LocalDate = LocalDate.now(),
    ): Wave7PaHomeownerOpsBundle {
        val realTxs = allEligibleTransactions.filter { SmartCheckbookBudgetEngine.isRealNonSampleTransaction(it) }

        val maintRep = evaluatePaSeasonalMaintenance(
            rawCompletedCsv = rawSeasonalMaintDoneCsv,
            today = today,
        )
        val leakRep = evaluateUtilityWeatherAndLeakDetector(
            realTransactions = realTxs,
            today = today,
        )
        val bidsRep = evaluatePaContractorBidComparator(
            rawBidsJson = rawContractorBidsJson,
        )
        val energyRep = evaluatePaEnergy25cAndAct129Roi(
            rawConfigJson = rawEnergy25cConfigJson,
        )
        val invRep = evaluateHomeInventoryHo3Vault(
            rawInventoryJson = rawHomeInventoryJson,
            dwellingValueDollars = closedProfile.estimatedCurrentValueDollars.takeIf { it > 50_000.0 }
                ?: closedProfile.closedPurchasePriceDollars.takeIf { it > 50_000.0 }
                ?: 400_000.0,
        )
        val appealRep = evaluateAnnualPaTaxAppealCheckup(
            rawAppealJson = rawAnnualTaxAppealJson,
            closedProfile = closedProfile,
            today = today,
        )

        return Wave7PaHomeownerOpsBundle(
            seasonalMaintReport = maintRep,
            utilityLeakReport = leakRep,
            contractorBidsReport = bidsRep,
            energy25cReport = energyRep,
            homeInventoryVaultReport = invRep,
            annualTaxAppealReport = appealRep,
        )
    }

    // ------------------------------------------------------------------------
    // 1. PA 4-SEASON PREVENTATIVE HOME MAINTENANCE CHECKLIST & REMINDERS
    // ------------------------------------------------------------------------

    fun evaluatePaSeasonalMaintenance(
        rawCompletedCsv: String?,
        today: LocalDate = LocalDate.now(),
    ): PaSeasonalMaintenanceReport {
        val activeYear = today.year
        val currentSeason = when (today.monthValue) {
            3, 4, 5 -> "SPRING"
            6, 7, 8 -> "SUMMER"
            9, 10, 11 -> "FALL"
            else -> "WINTER"
        }
        val completedTokens = rawCompletedCsv.orEmpty()
            .split(",")
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .toSet()

        fun isDone(taskKey: String): Boolean =
            "$activeYear:$taskKey" in completedTokens || taskKey in completedTokens

        val catalog = listOf(
            PaSeasonalMaintTask(
                key = "spr_sump_backup",
                season = "SPRING",
                title = "Test Sump Pump Float & Battery Backup Before PA Spring Thaw",
                paRiskPreventedNote = "Prevents finished-basement flooding during heavy PA March/April rainstorms",
                estimatedEmergencyAvoidedDollars = 4_500.0,
                isCompletedThisYear = isDone("spr_sump_backup"),
            ),
            PaSeasonalMaintTask(
                key = "spr_gutters_grade",
                season = "SPRING",
                title = "Flush Gutters & Extend Downspouts 6+ ft From Foundation",
                paRiskPreventedNote = "Stops hydrostatic foundation seepage & wet block walls",
                estimatedEmergencyAvoidedDollars = 2_200.0,
                isCompletedThisYear = isDone("spr_gutters_grade"),
            ),
            PaSeasonalMaintTask(
                key = "spr_ac_condenser",
                season = "SPRING",
                title = "Rinse Outdoor AC/Heat-Pump Condenser Coils & Check Refrigerant Delta",
                paRiskPreventedNote = "Cuts July/August PECO/PPL peak cooling kWh by 10%–15%",
                estimatedEmergencyAvoidedDollars = 850.0,
                isCompletedThisYear = isDone("spr_ac_condenser"),
            ),
            PaSeasonalMaintTask(
                key = "sum_radon_dehumidifier",
                season = "SUMMER",
                title = "Check PA Radon Mitigation U-Tube Manometer & Basement <50% RH",
                paRiskPreventedNote = "Confirms active sub-slab radon suction & prevents summer basement mold",
                estimatedEmergencyAvoidedDollars = 1_400.0,
                isCompletedThisYear = isDone("sum_radon_dehumidifier"),
            ),
            PaSeasonalMaintTask(
                key = "sum_stucco_flashing",
                season = "SUMMER",
                title = "Inspect Exterior Window Caulk, Stucco/Siding Joints & Deck Ledger",
                paRiskPreventedNote = "Critical SE/Central PA moisture barrier check against sheathing rot",
                estimatedEmergencyAvoidedDollars = 3_800.0,
                isCompletedThisYear = isDone("sum_stucco_flashing"),
            ),
            PaSeasonalMaintTask(
                key = "sum_water_heater_flush",
                season = "SUMMER",
                title = "Drain 2 Gallons Sediment From Water Heater & Inspect Anode Rod",
                paRiskPreventedNote = "Extends tank life 4+ years against hard PA municipal/well water",
                estimatedEmergencyAvoidedDollars = 1_650.0,
                isCompletedThisYear = isDone("sum_water_heater_flush"),
            ),
            PaSeasonalMaintTask(
                key = "fal_hose_bibs_freeze",
                season = "FALL",
                title = "Shut Interior Valves & Drain Exterior Hose Bibs Before PA First Freeze",
                paRiskPreventedNote = "Prevents #1 PA November–January burst copper pipe insurance claim",
                estimatedEmergencyAvoidedDollars = 3_200.0,
                isCompletedThisYear = isDone("fal_hose_bibs_freeze"),
            ),
            PaSeasonalMaintTask(
                key = "fal_furnace_chimney_co",
                season = "FALL",
                title = "Service Furnace/Boiler, Inspect Flue & Test All Smoke/CO Alarms",
                paRiskPreventedNote = "Ensures safe heat-exchanger draft before sub-freezing PA nights",
                estimatedEmergencyAvoidedDollars = 1_200.0,
                isCompletedThisYear = isDone("fal_furnace_chimney_co"),
            ),
            PaSeasonalMaintTask(
                key = "fal_heating_oil_leaves",
                season = "FALL",
                title = "Clear Final Oak/Maple Leaves From Valleys & Pre-Buy Heating Oil/Propane",
                paRiskPreventedNote = "Locks pre-winter fuel pricing & prevents roof-valley ice backups",
                estimatedEmergencyAvoidedDollars = 950.0,
                isCompletedThisYear = isDone("fal_heating_oil_leaves"),
            ),
            PaSeasonalMaintTask(
                key = "win_ice_dam_attic",
                season = "WINTER",
                title = "Check Roof Eaves & Attic Soffit Baffles After PA Snowstorms for Ice Dams",
                paRiskPreventedNote = "Catches attic heat bypass before meltwater backs under shingles",
                estimatedEmergencyAvoidedDollars = 2_800.0,
                isCompletedThisYear = isDone("win_ice_dam_attic"),
            ),
            PaSeasonalMaintTask(
                key = "win_sump_discharge_line",
                season = "WINTER",
                title = "Verify Exterior Sump Discharge Line & Freeze-Relief Air Gap Are Clear",
                paRiskPreventedNote = "Stops frozen discharge pipes from burning out sump pump motors",
                estimatedEmergencyAvoidedDollars = 1_100.0,
                isCompletedThisYear = isDone("win_sump_discharge_line"),
            ),
            PaSeasonalMaintTask(
                key = "win_hvac_filter_gfci",
                season = "WINTER",
                title = "Replace MERV-8/11 Furnace Filter & Test Kitchen/Bath/Basement GFCIs",
                paRiskPreventedNote = "Protects blower motor airflow during peak PA January heating hours",
                estimatedEmergencyAvoidedDollars = 650.0,
                isCompletedThisYear = isDone("win_hvac_filter_gfci"),
            ),
        )

        // Order current season first so the user sees immediate seasonal tasks at the top
        val ordered = catalog.sortedBy { if (it.season == currentSeason) 0 else 1 }
        val curSeasonTasks = catalog.filter { it.season == currentSeason }
        val curDone = curSeasonTasks.count { it.isCompletedThisYear }
        val totalDone = catalog.count { it.isCompletedThisYear }
        val shielded = catalog.filter { it.isCompletedThisYear }.sumOf { it.estimatedEmergencyAvoidedDollars }

        val headline = "$currentSeason $activeYear PA Checklist: $curDone/${curSeasonTasks.size} seasonal tasks done · $totalDone/12 annual ($${shielded.roundToInt()} emergency risk shielded)."
        return PaSeasonalMaintenanceReport(
            currentSeason = currentSeason,
            activeYear = activeYear,
            tasks = ordered,
            currentSeasonCompletedCount = curDone,
            currentSeasonTotalCount = curSeasonTasks.size,
            totalCompletedCount = totalDone,
            totalEmergencyRiskShieldedDollars = shielded,
            statusHeadline = headline,
        )
    }

    fun toggleSeasonalMaintCsv(
        existingCsv: String?,
        taskKey: String,
        year: Int = LocalDate.now().year,
    ): String {
        val scoped = "$year:${taskKey.trim()}"
        val set = existingCsv.orEmpty()
            .split(",")
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .toMutableSet()
        if (scoped in set || taskKey.trim() in set) {
            set.remove(scoped)
            set.remove(taskKey.trim())
        } else {
            set.add(scoped)
        }
        return set.sorted().joinToString(",")
    }

    // ------------------------------------------------------------------------
    // 2. UTILITY BILL WEATHER-ANOMALY & HIDDEN WATER/HVAC LEAK DETECTOR
    // ------------------------------------------------------------------------

    private val WATER_KEYWORDS = listOf("AQUA PA", "AMERICAN WATER", "WATER AUTH", "BOROUGH WATER", "MUNICIPAL WATER", "SEWER", "WATER BILL")
    private val ENERGY_KEYWORDS = listOf("PECO", "PPL", "MET-ED", "MET ED", "FIRSTENERGY", "DUQUESNE", "UGI", "COLUMBIA GAS", "PEOPLES GAS", "ELECTRIC", "HEATING OIL", "PROPANE", "AMERIGAS", "SUBURBAN PROPANE")
    private val TELECOM_EXCLUDES = listOf("VERIZON", "COMCAST", "XFINITY", "T-MOBILE", "TMOBILE", "AT&T", "GOOGLE FI", "YOUTUBE", "NETFLIX", "FIBER")

    fun evaluateUtilityWeatherAndLeakDetector(
        realTransactions: List<BudgetTransactionEntity>,
        today: LocalDate = LocalDate.now(),
    ): UtilityAnomalyLeakReport {
        val expenses = realTransactions.filter { it.type.equals("EXPENSE", ignoreCase = true) && it.amount > 0.0 }
        val waterByMonth = mutableMapOf<String, Double>()
        val energyByMonth = mutableMapOf<String, Double>()

        expenses.forEach { tx ->
            val upper = "${tx.title} ${tx.organizationName} ${tx.note}".uppercase(Locale.US)
            if (TELECOM_EXCLUDES.any { upper.contains(it) }) return@forEach
            val ym = tx.monthKey.ifBlank { tx.dateIso.take(7) }
            if (ym.length != 7) return@forEach

            when {
                WATER_KEYWORDS.any { upper.contains(it) } -> {
                    waterByMonth[ym] = (waterByMonth[ym] ?: 0.0) + tx.amount
                }
                ENERGY_KEYWORDS.any { upper.contains(it) } || tx.categoryId == "cat_utilities" -> {
                    energyByMonth[ym] = (energyByMonth[ym] ?: 0.0) + tx.amount
                }
            }
        }

        fun buildRow(
            key: String,
            label: String,
            byMonth: Map<String, Double>,
            isWater: Boolean,
        ): UtilityStreamAnomalyRow? {
            if (byMonth.isEmpty()) return null
            val sortedMonths = byMonth.keys.sorted()
            val latestYm = sortedMonths.last()
            val latestAmt = byMonth[latestYm] ?: 0.0
            val priorValues = sortedMonths.dropLast(1).mapNotNull { byMonth[it] }.sorted()
            val baseline = if (priorValues.isEmpty()) {
                latestAmt
            } else {
                val mid = priorValues.size / 2
                if (priorValues.size % 2 == 1) priorValues[mid] else (priorValues[mid - 1] + priorValues[mid]) / 2.0
            }
            val delta = latestAmt - baseline
            val pct = if (baseline > 1.0) (delta / baseline) * 100.0 else 0.0

            val (code, tip) = when {
                isWater && pct >= 35.0 && delta >= 30.0 ->
                    "WATER_LEAK_ALERT" to "Water/Sewer jumped +${pct.roundToInt()}% (+$${delta.roundToInt()}): check toilet flappers (food-coloring tank test), outdoor spigots & water-softener bypass!"
                !isWater && pct >= 45.0 && delta >= 55.0 ->
                    "HVAC_EFFICIENCY_SPIKE" to "Electric/Gas jumped +${pct.roundToInt()}% (+$${delta.roundToInt()}) above baseline: inspect heat-pump aux-heat strips, clogged filter, or attic air leaks."
                pct >= 20.0 && delta >= 25.0 ->
                    "WATCH" to "Seasonal weather drift (+${pct.roundToInt()}% vs. $${baseline.roundToInt()}/mo median). Monitor next billing cycle."
                else ->
                    "NORMAL" to "Tracking smoothly within seasonal baseline ($${baseline.roundToInt()}/mo median)."
            }

            return UtilityStreamAnomalyRow(
                streamKey = key,
                label = label,
                latestMonthKey = latestYm,
                latestSpendDollars = latestAmt,
                baselineMedianDollars = baseline,
                spikePercent = pct,
                spikeDeltaDollars = delta,
                anomalyCode = code,
                diagnosisTip = tip,
            )
        }

        val rows = listOfNotNull(
            buildRow("WATER_SEWER", "PA Water & Sewer Stream", waterByMonth, isWater = true),
            buildRow("ELECTRIC_GAS_HEAT", "PA Electric, Gas & Heating Fuel", energyByMonth, isWater = false),
        )
        val alerts = rows.count { it.anomalyCode == "WATER_LEAK_ALERT" || it.anomalyCode == "HVAC_EFFICIENCY_SPIKE" }
        val monthlyTotal = rows.sumOf { it.latestSpendDollars }

        val headline = when {
            rows.isEmpty() -> "No PA utility bills detected in Checkbook yet — sync PECO/PPL/UGI/Aqua bills to monitor leaks automatically."
            alerts > 0 -> "$alerts utility spike alert(s) spotted! Inspect water flappers or HVAC aux-heat settings right away."
            else -> "All PA utility streams normal ($${monthlyTotal.roundToInt()}/mo latest cycle · 0 hidden water or HVAC anomalies)."
        }

        return UtilityAnomalyLeakReport(
            hasUtilityHistory = rows.isNotEmpty(),
            rows = rows,
            activeAlertCount = alerts,
            trailingMonthlyUtilityTotalDollars = monthlyTotal,
            statusHeadline = headline,
        )
    }

    // ------------------------------------------------------------------------
    // 3. 3-BID CONTRACTOR QUOTE COMPARATOR & PA HICPA (>33%) DEPOSIT GUARDRAIL
    // ------------------------------------------------------------------------

    fun parseContractorBids(rawJson: String?): List<ContractorBidQuote> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(rawJson)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id", "").trim()
                    val name = o.optString("contractorName", "").trim()
                    val bid = o.optDouble("totalBidDollars", 0.0)
                    if (id.isNotBlank() && name.isNotBlank() && bid > 0.0) {
                        add(
                            ContractorBidQuote(
                                id = id,
                                contractorName = name,
                                projectScope = o.optString("projectScope", "Home Project").trim(),
                                totalBidDollars = bid,
                                upfrontDepositDollars = o.optDouble("upfrontDepositDollars", 0.0).coerceAtLeast(0.0),
                                paHicRegistrationNumber = o.optString("paHicRegistrationNumber", "").trim(),
                                hasVerifiedCoiInsurance = o.optBoolean("hasVerifiedCoiInsurance", false),
                                includesFinalLienWaiver = o.optBoolean("includesFinalLienWaiver", false),
                                laborWarrantyYears = o.optInt("laborWarrantyYears", 1).coerceAtLeast(0),
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun serializeContractorBids(items: List<ContractorBidQuote>): String {
        val arr = JSONArray()
        items.forEach { q ->
            arr.put(
                JSONObject().apply {
                    put("id", q.id)
                    put("contractorName", q.contractorName)
                    put("projectScope", q.projectScope)
                    put("totalBidDollars", q.totalBidDollars)
                    put("upfrontDepositDollars", q.upfrontDepositDollars)
                    put("paHicRegistrationNumber", q.paHicRegistrationNumber)
                    put("hasVerifiedCoiInsurance", q.hasVerifiedCoiInsurance)
                    put("includesFinalLienWaiver", q.includesFinalLienWaiver)
                    put("laborWarrantyYears", q.laborWarrantyYears)
                }
            )
        }
        return arr.toString()
    }

    fun evaluatePaContractorBidComparator(
        rawBidsJson: String?,
    ): PaContractorBidComparatorReport {
        val bids = parseContractorBids(rawBidsJson)
        if (bids.isEmpty()) {
            return PaContractorBidComparatorReport(
                evaluatedBids = emptyList(),
                lowestCompliantBidDollars = null,
                spreadHighToLowDollars = 0.0,
                flaggedHicpaViolationCount = 0,
                recommendedContractorName = null,
                statusHeadline = "Log up to 3+ contractor quotes to enforce PA HICPA 1/3 deposit caps, PA HIC# registration & COI checks.",
            )
        }

        val paHicRegex = Regex("""^(PA)?\s*\d{5,8}$""", RegexOption.IGNORE_CASE)
        val prelim = bids.map { q ->
            val depPct = if (q.totalBidDollars > 0.0) (q.upfrontDepositDollars / q.totalBidDollars) * 100.0 else 0.0
            // PA HICPA (73 P.S. § 517.7(f)): >1/3 deposit limit on contracts >$5,000, and best-practice >33.4% guardrail on any job
            val exceedsOneThird = depPct > 33.4
            val validHic = paHicRegex.matches(q.paHicRegistrationNumber.trim())
            val flags = buildList {
                if (exceedsOneThird) {
                    add("PA HICPA Warning: ${String.format(Locale.US, "%.0f%%", depPct)} upfront deposit exceeds PA 1/3 (33.3%) guardrail!")
                }
                if (!validHic) {
                    add("Missing/unverified PA Attorney General HIC# (e.g. PA123456)")
                }
                if (!q.hasVerifiedCoiInsurance) {
                    add("Request Certificate of Liability & Workers' Comp Insurance (COI)")
                }
                if (!q.includesFinalLienWaiver) {
                    add("Require Release of Mechanics' Liens before final payment")
                }
            }
            var score = 100
            if (exceedsOneThird) score -= 40
            if (!validHic) score -= 25
            if (!q.hasVerifiedCoiInsurance) score -= 20
            if (!q.includesFinalLienWaiver) score -= 10
            score = (score + min(5, q.laborWarrantyYears)).coerceIn(0, 100)

            Triple(q, Triple(depPct, exceedsOneThird, validHic), score to flags)
        }

        // Best value = compliant (>=65 safety score & <=33.4% deposit) with lowest bid, else highest safety score
        val bestId = prelim
            .filter { !it.second.second && it.third.first >= 65 }
            .minByOrNull { it.first.totalBidDollars }
            ?.first?.id
            ?: prelim.maxByOrNull { it.third.first }?.first?.id

        val evaluated = prelim.map { (q, meta, scoreFlags) ->
            EvaluatedContractorBid(
                quote = q,
                upfrontDepositPercent = meta.first,
                exceedsPaHicpaOneThirdDepositRule = meta.second,
                hasValidPaHicFormat = meta.third,
                safetyScoreOutOf100 = scoreFlags.first,
                redFlags = scoreFlags.second,
                isRecommendedSafestValue = q.id == bestId,
            )
        }.sortedBy { it.quote.totalBidDollars }

        val spread = (bids.maxOf { it.totalBidDollars } - bids.minOf { it.totalBidDollars }).coerceAtLeast(0.0)
        val violations = evaluated.count { it.exceedsPaHicpaOneThirdDepositRule }
        val lowestCompliant = evaluated.firstOrNull { !it.exceedsPaHicpaOneThirdDepositRule && it.hasValidPaHicFormat }?.quote?.totalBidDollars
        val winner = evaluated.firstOrNull { it.isRecommendedSafestValue }?.quote?.contractorName

        val headline = buildString {
            append("${evaluated.size} bid(s) compared (spread $${spread.roundToInt()}). ")
            if (violations > 0) append("$violations bid(s) flagged for >33% upfront deposit! ")
            if (winner != null) append("Safest value: $winner.")
        }

        return PaContractorBidComparatorReport(
            evaluatedBids = evaluated,
            lowestCompliantBidDollars = lowestCompliant,
            spreadHighToLowDollars = spread,
            flaggedHicpaViolationCount = violations,
            recommendedContractorName = winner,
            statusHeadline = headline,
        )
    }

    // ------------------------------------------------------------------------
    // 4. FEDERAL 25C HOME ENERGY TAX-CREDIT (30%) & PA ACT 129 REBATE ROI
    // ------------------------------------------------------------------------

    fun parseEnergy25cConfig(rawJson: String?): PaEnergy25cConfig {
        if (rawJson.isNullOrBlank()) return PaEnergy25cConfig()
        return runCatching {
            val o = JSONObject(rawJson)
            PaEnergy25cConfig(
                upgradeTypeKey = o.optString("upgradeTypeKey", "HEAT_PUMP_HVAC"),
                paUtilityProviderKey = o.optString("paUtilityProviderKey", "PECO"),
                projectGrossCostDollars = o.optDouble("projectGrossCostDollars", 9_500.0).coerceAtLeast(100.0),
                estimatedMonthlyBillDropDollars = o.optDouble("estimatedMonthlyBillDropDollars", 85.0).coerceAtLeast(0.0),
            )
        }.getOrDefault(PaEnergy25cConfig())
    }

    fun serializeEnergy25cConfig(cfg: PaEnergy25cConfig): String = JSONObject().apply {
        put("upgradeTypeKey", cfg.upgradeTypeKey)
        put("paUtilityProviderKey", cfg.paUtilityProviderKey)
        put("projectGrossCostDollars", cfg.projectGrossCostDollars)
        put("estimatedMonthlyBillDropDollars", cfg.estimatedMonthlyBillDropDollars)
    }.toString()

    fun evaluatePaEnergy25cAndAct129Roi(
        rawConfigJson: String?,
    ): PaEnergy25cRebateReport {
        val cfg = parseEnergy25cConfig(rawConfigJson)
        val (label, cap25c, baseAct129Rebate) = when (cfg.upgradeTypeKey) {
            "HEAT_PUMP_WATER_HEATER" -> Triple("ENERGY STAR Heat-Pump Water Heater", 2_000.0, 400.0)
            "ATTIC_INSULATION_AIR_SEAL" -> Triple("Attic Insulation & Air Sealing (IECC)", 1_200.0, 500.0)
            "PANEL_200A_UPGRADE" -> Triple("200-Amp Electrical Panel Upgrade", 600.0, 0.0)
            "ENERGY_STAR_WINDOWS" -> Triple("ENERGY STAR Most-Efficient Windows", 600.0, 150.0)
            else -> Triple("Cold-Climate Ducted/Mini-Split Heat Pump", 2_000.0, 650.0)
        }
        val utilityMultiplier = when (cfg.paUtilityProviderKey) {
            "PECO" -> 1.0
            "PPL" -> 1.05
            "MET_ED" -> 0.85
            "DUQUESNE" -> 0.90
            else -> 1.0
        }
        val paRebate = min(cfg.projectGrossCostDollars * 0.25, (baseAct129Rebate * utilityMultiplier))
        // IRS 25C rules: utility rebates that reduce purchase cost are subtracted before computing 30% 25C credit
        val netBasisFor25c = (cfg.projectGrossCostDollars - paRebate).coerceAtLeast(0.0)
        val credit25c = min(cap25c, netBasisFor25c * 0.30)
        val totalStacked = paRebate + credit25c
        val netOutOfPocket = (cfg.projectGrossCostDollars - totalStacked).coerceAtLeast(0.0)
        val annualSavings = cfg.estimatedMonthlyBillDropDollars * 12.0
        val paybackYrs = if (annualSavings > 1.0) netOutOfPocket / annualSavings else 99.0
        val roiPct = if (netOutOfPocket > 1.0) (annualSavings / netOutOfPocket) * 100.0 else 0.0

        val headline = "Stacks $${credit25c.roundToInt()} Fed 25C (30%) + $${paRebate.roundToInt()} ${cfg.paUtilityProviderKey} Act 129 rebate → $${netOutOfPocket.roundToInt()} net (${String.format(Locale.US, "%.1f", paybackYrs)}-yr payback)."

        return PaEnergy25cRebateReport(
            config = cfg,
            upgradeDisplayLabel = label,
            federal25cCredit30PctDollars = credit25c,
            federal25cStatutoryCapDollars = cap25c,
            paAct129UtilityRebateDollars = paRebate,
            totalIncentivesStackedDollars = totalStacked,
            netOutOfPocketCostDollars = netOutOfPocket,
            annualUtilitySavingsDollars = annualSavings,
            paybackYears = paybackYrs,
            taxFreeAnnualRoiPercent = roiPct,
            statusHeadline = headline,
        )
    }

    // ------------------------------------------------------------------------
    // 5. LOCAL OFFLINE ROOM-BY-ROOM HOME INVENTORY & HO-3 CLAIM VAULT
    // ------------------------------------------------------------------------

    fun parseHomeInventoryItems(rawJson: String?): List<HomeInventoryVaultItem> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(rawJson)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id", "").trim()
                    val name = o.optString("itemName", "").trim()
                    val value = o.optDouble("replacementValueDollars", 0.0)
                    if (id.isNotBlank() && name.isNotBlank() && value > 0.0) {
                        add(
                            HomeInventoryVaultItem(
                                id = id,
                                roomTag = o.optString("roomTag", "Living Room").trim(),
                                itemName = name,
                                brandModel = o.optString("brandModel", "").trim(),
                                serialNumber = o.optString("serialNumber", "").trim(),
                                replacementValueDollars = value,
                                purchaseYear = o.optInt("purchaseYear", 2026),
                                localPhotoPath = o.optString("localPhotoPath", "").trim(),
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun serializeHomeInventoryItems(items: List<HomeInventoryVaultItem>): String {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("roomTag", item.roomTag)
                    put("itemName", item.itemName)
                    put("brandModel", item.brandModel)
                    put("serialNumber", item.serialNumber)
                    put("replacementValueDollars", item.replacementValueDollars)
                    put("purchaseYear", item.purchaseYear)
                    put("localPhotoPath", item.localPhotoPath)
                }
            )
        }
        return arr.toString()
    }

    fun evaluateHomeInventoryHo3Vault(
        rawInventoryJson: String?,
        dwellingValueDollars: Double,
    ): HomeInventoryHo3VaultReport {
        val items = parseHomeInventoryItems(rawInventoryJson)
        val roomTotals = items.groupBy { it.roomTag }
            .mapValues { (_, list) -> list.sumOf { it.replacementValueDollars } }
        val totalVal = items.sumOf { it.replacementValueDollars }
        // Standard HO-3 Coverage C (Personal Property) = ~50% of Coverage A Dwelling
        val covCLimit = (dwellingValueDollars * 0.50).coerceAtLeast(50_000.0)
        val photosCount = items.count { it.localPhotoPath.isNotBlank() }
        val serialsCount = items.count { it.serialNumber.isNotBlank() }

        val csv = buildString {
            appendLine("Room,Item,Brand_Model,Serial_Number,Purchase_Year,Replacement_Value_USD,Has_Offline_Photo")
            items.forEach { i ->
                val safeRoom = i.roomTag.replace(",", " ")
                val safeName = i.itemName.replace(",", " ")
                val safeBrand = i.brandModel.replace(",", " ")
                val safeSerial = i.serialNumber.replace(",", " ")
                appendLine("$safeRoom,$safeName,$safeBrand,$safeSerial,${i.purchaseYear},${String.format(Locale.US, "%.2f", i.replacementValueDollars)},${i.localPhotoPath.isNotBlank()}")
            }
        }

        val headline = if (items.isEmpty()) {
            "100% Offline HO-3 Claim Vault: log high-value appliances, electronics & serials room-by-room (est. Coverage C cap $${covCLimit.roundToInt()})."
        } else {
            "${items.size} item(s) vaulted ($${totalVal.roundToInt()} replacement value · $serialsCount w/ serials · $photosCount w/ offline photos)."
        }

        return HomeInventoryHo3VaultReport(
            items = items,
            roomTotalsDollars = roomTotals,
            totalDocumentedReplacementDollars = totalVal,
            estimatedHo3CoverageCLimitDollars = covCLimit,
            photoBackedItemCount = photosCount,
            serialBackedItemCount = serialsCount,
            claimExportCsvText = csv,
            statusHeadline = headline,
        )
    }

    // ------------------------------------------------------------------------
    // 6. ANNUAL PA COUNTY PROPERTY-TAX APPEAL CHECKUP WORKSHEET
    // ------------------------------------------------------------------------

    fun parseAnnualTaxAppealConfig(
        rawJson: String?,
        closedProfile: ClosedHomeProfile,
    ): PaAnnualTaxAppealConfig {
        val defaultMarket = closedProfile.estimatedCurrentValueDollars.takeIf { it > 50_000.0 }
            ?: closedProfile.closedPurchasePriceDollars.takeIf { it > 50_000.0 }
            ?: 395_000.0
        val defaultTax = closedProfile.closedAnnualPropertyTaxDollars.takeIf { it > 500.0 } ?: 6_400.0
        val defaultAssessed = (defaultMarket * 0.345).roundToInt().toDouble()

        if (rawJson.isNullOrBlank() || rawJson == "{}") {
            return PaAnnualTaxAppealConfig(
                countyKey = "MONTGOMERY",
                countyAssessedValueDollars = defaultAssessed,
                customClrPercentOverride = 0.0,
                estimatedCurrentMarketCompsDollars = defaultMarket,
                currentAnnualTotalPropertyTaxDollars = defaultTax,
            )
        }
        return runCatching {
            val o = JSONObject(rawJson)
            PaAnnualTaxAppealConfig(
                countyKey = o.optString("countyKey", "MONTGOMERY").uppercase(Locale.US),
                countyAssessedValueDollars = o.optDouble("countyAssessedValueDollars", defaultAssessed).coerceAtLeast(1_000.0),
                customClrPercentOverride = o.optDouble("customClrPercentOverride", 0.0).coerceIn(0.0, 100.0),
                estimatedCurrentMarketCompsDollars = o.optDouble("estimatedCurrentMarketCompsDollars", defaultMarket).coerceAtLeast(25_000.0),
                currentAnnualTotalPropertyTaxDollars = o.optDouble("currentAnnualTotalPropertyTaxDollars", defaultTax).coerceAtLeast(100.0),
            )
        }.getOrDefault(PaAnnualTaxAppealConfig())
    }

    fun serializeAnnualTaxAppealConfig(cfg: PaAnnualTaxAppealConfig): String = JSONObject().apply {
        put("countyKey", cfg.countyKey)
        put("countyAssessedValueDollars", cfg.countyAssessedValueDollars)
        put("customClrPercentOverride", cfg.customClrPercentOverride)
        put("estimatedCurrentMarketCompsDollars", cfg.estimatedCurrentMarketCompsDollars)
        put("currentAnnualTotalPropertyTaxDollars", cfg.currentAnnualTotalPropertyTaxDollars)
    }.toString()

    fun evaluateAnnualPaTaxAppealCheckup(
        rawAppealJson: String?,
        closedProfile: ClosedHomeProfile,
        today: LocalDate = LocalDate.now(),
    ): PaAnnualTaxAppealCheckupReport {
        val cfg = parseAnnualTaxAppealConfig(rawAppealJson, closedProfile)
        val clrPct = if (cfg.customClrPercentOverride > 0.5) {
            cfg.customClrPercentOverride
        } else {
            PA_COUNTY_CLR_DEFAULTS[cfg.countyKey] ?: 34.5
        }
        val clrRatio = (clrPct / 100.0).coerceIn(0.01, 1.0)
        // PA Board of Assessment formula: Implied Market Value = Assessed Value / CLR
        val impliedMarket = cfg.countyAssessedValueDollars / clrRatio
        val overDollars = impliedMarket - cfg.estimatedCurrentMarketCompsDollars
        val overPct = if (cfg.estimatedCurrentMarketCompsDollars > 0.0) {
            (overDollars / cfg.estimatedCurrentMarketCompsDollars) * 100.0
        } else 0.0

        val targetFairAssessed = cfg.estimatedCurrentMarketCompsDollars * clrRatio
        val assessmentDropFraction = if (cfg.countyAssessedValueDollars > 0.0) {
            ((cfg.countyAssessedValueDollars - targetFairAssessed) / cfg.countyAssessedValueDollars).coerceIn(0.0, 0.75)
        } else 0.0

        val annualTaxSavings = if (overDollars > 0.0) {
            cfg.currentAnnualTotalPropertyTaxDollars * assessmentDropFraction
        } else 0.0

        val deadlineMonth = if (cfg.countyKey in PA_AUG_1_DEADLINE_COUNTIES) 8 else 9
        var nextDeadline = LocalDate.of(today.year, deadlineMonth, 1)
        if (nextDeadline.isBefore(today)) {
            nextDeadline = nextDeadline.plusYears(1)
        }
        val daysUntil = ChronoUnit.DAYS.between(today, nextDeadline).toInt()

        val (verdict, headline) = when {
            overPct >= 7.5 && annualTaxSavings >= 250.0 ->
                "APPEAL_STRONG_WIN" to "Over-Assessed by +${overPct.roundToInt()}%! Filing a ${cfg.countyKey} County CLR appeal before $nextDeadline can save ~$${annualTaxSavings.roundToInt()}/yr ($${(annualTaxSavings * 5).roundToInt()} over 5 yrs)."
            overPct > 1.5 ->
                "BORDERLINE_WATCH" to "Implied market ($${impliedMarket.roundToInt()}) is slightly above comps (+${overPct.roundToInt()}%) — monitor next STEB CLR release before $nextDeadline."
            else ->
                "DO_NOT_APPEAL_UNDER_ASSESSED" to "Favorable Assessment! Implied market ($${impliedMarket.roundToInt()}) is below comps ($${cfg.estimatedCurrentMarketCompsDollars.roundToInt()}) — DO NOT file an appeal."
        }

        return PaAnnualTaxAppealCheckupReport(
            config = cfg,
            effectiveCountyClrPercent = clrPct,
            impliedAssessedMarketValueDollars = impliedMarket,
            overAssessmentDollars = overDollars,
            overAssessmentPercent = overPct,
            targetFairAssessedValueDollars = targetFairAssessed,
            projectedAnnualTaxSavingsDollars = annualTaxSavings,
            projectedFiveYearTaxSavingsDollars = annualTaxSavings * 5.0,
            nextPaAppealDeadlineIso = nextDeadline.toString(),
            daysUntilAppealDeadline = daysUntil,
            verdictCode = verdict,
            statusHeadline = headline,
        )
    }
}
