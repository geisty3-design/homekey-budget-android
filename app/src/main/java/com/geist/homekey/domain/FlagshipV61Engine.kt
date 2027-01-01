package com.geist.homekey.domain

import com.geist.homekey.data.BudgetCategoryEntity
import com.geist.homekey.data.BudgetTransactionEntity
import com.geist.homekey.data.HouseGoalEntity
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.roundToLong

// ============================================================================
// CHAPTER 2 · WAVE 6 (v6.1.0)
// EVERYDAY INFLATION DEFENSE: GROCERIES, FUEL & LIFESTYLE-CREEP LOCK
// 1. Scanned-Receipt Grocery Staple & PA Store Price Comparator
// 2. "Cook 2 More Nights" Grocery vs. Dining/Takeout Optimizer
// 3. Hidden "Convenience & Delivery Fee Tax" Leakage Meter
// 4. Vehicle Fuel Spend, Seasonal Gas Curve & Cost-Per-Mile Tracker
// 5. Automatic Raise & Pay-Bump "Zero Lifestyle Creep" Splitter
// 6. Personal-Best "Lean Month" Category Benchmarks
// ============================================================================

// 1. Scanned-Receipt Grocery Staple & PA Store Price Comparator
data class GroceryStapleObservation(
    val id: String,
    val stapleName: String,
    val storeName: String,
    val unitPriceDollars: Double,
    val dateIso: String,
    val sourceLabel: String = "OCR", // OCR | MANUAL
)

data class PaGroceryStoreSummaryRow(
    val storeName: String,
    val visitCount: Int,
    val totalSpendDollars: Double,
    val averageBasketDollars: Double,
    val trackedStaplesCount: Int,
)

data class StaplePriceDriftRow(
    val stapleName: String,
    val earliestPriceDollars: Double,
    val latestPriceDollars: Double,
    val driftPercent: Double,
    val lowestPriceStore: String,
    val lowestPriceDollars: Double,
)

data class GroceryStapleComparatorReport(
    val storeRows: List<PaGroceryStoreSummaryRow>,
    val stapleDriftRows: List<StaplePriceDriftRow>,
    val lowestAvgBasketStore: String?,
    val totalTrailing90dGroceryDollars: Double,
    val statusHeadline: String,
)

// 2. "Cook 2 More Nights" Grocery vs. Dining/Takeout Optimizer
data class CookMoreNightsTier(
    val mealsShiftedPerWeek: Int,
    val netMonthlySavingsUnlockedDollars: Double,
    val annualWealthUnlockedDollars: Double,
    val newMonthlyDiningDollars: Double,
    val addedMonthlyGroceryIngredientDollars: Double,
)

data class CookMoreNightsOptimizerReport(
    val hasRealDiningOrGroceryData: Boolean,
    val activeMealsShiftedPerWeek: Int,
    val trailingMonthlyGroceriesDollars: Double,
    val trailingMonthlyDiningAndDeliveryDollars: Double,
    val diningToGroceryRatioPercent: Double,
    val averageDiningTicketDollars: Double,
    val estimatedHomeCookedMealCostDollars: Double,
    val tiers: List<CookMoreNightsTier>,
    val selectedTierNetMonthlySavingsDollars: Double,
    val houseTimelineMonthsShaved: Int,
    val statusHeadline: String,
)

// 3. Hidden "Convenience & Delivery Fee Tax" Leakage Meter
data class ConvenienceLeakageBucket(
    val bucketKey: String,
    val label: String,
    val trailing90dTotalDollars: Double,
    val monthlyAverageDollars: Double,
    val hitCount: Int,
    val topMerchantsPreview: String,
)

data class ConvenienceAndDeliveryLeakageReport(
    val buckets: List<ConvenienceLeakageBucket>,
    val trailing90dEstimatedFrictionTaxDollars: Double,
    val monthlyFrictionTaxDollars: Double,
    val annualizedFrictionTaxDollars: Double,
    val statusHeadline: String,
)

// 4. Vehicle Fuel Spend, Seasonal Gas Curve & Cost-Per-Mile Tracker
data class MonthlyFuelCurvePoint(
    val monthKey: String,
    val monthLabel: String,
    val fuelSpendDollars: Double,
    val fillUpCount: Int,
)

data class FuelSpendAndCostPerMileReport(
    val monthlyCurve: List<MonthlyFuelCurvePoint>,
    val averageMonthlyFuelSpendDollars: Double,
    val averageFillUpTicketDollars: Double,
    val monthlyFillUpsAverage: Double,
    val estimatedMonthlyMilesDriven: Double,
    val verifiedFuelCostPerMileDollars: Double,
    val seasonalPeakToLowSwingDollars: Double,
    val topFuelStationsPreview: String,
    val statusHeadline: String,
)

// 5. Automatic Raise & Pay-Bump "Zero Lifestyle Creep" Splitter
data class PayRaiseLifestyleCreepReport(
    val hasDetectedPayRaiseInCheckbook: Boolean,
    val baselinePaycheckDollars: Double,
    val latestOrPreviewPaycheckDollars: Double,
    val perPaycheckRaiseDeltaDollars: Double,
    val monthlyRaiseDeltaDollars: Double,
    val lockToWealthPercent: Int, // 70..90%
    val monthlyLockedToSavingsAndDebtDollars: Double,
    val monthlyGuiltFreeFunUpgradeDollars: Double,
    val annualWealthCompoundedFromRaiseDollars: Double,
    val statusHeadline: String,
)

// 6. Personal-Best "Lean Month" Category Benchmarks
data class PersonalBestCategoryBenchmarkRow(
    val categoryId: String,
    val categoryName: String,
    val groupType: String,
    val personalBestMonthLabel: String,
    val personalBestSpendDollars: Double,
    val trailingAverageSpendDollars: Double,
    val potentialMonthlySavingsIfMatchedDollars: Double,
)

data class PersonalBestLeanMonthReport(
    val completedMonthsEvaluated: Int,
    val rows: List<PersonalBestCategoryBenchmarkRow>,
    val totalMonthlyPotentialIfMatchedWantsBestDollars: Double,
    val statusHeadline: String,
)

data class Wave6InflationDefenseBundle(
    val groceryComparatorReport: GroceryStapleComparatorReport,
    val cookMoreNightsReport: CookMoreNightsOptimizerReport,
    val convenienceLeakageReport: ConvenienceAndDeliveryLeakageReport,
    val fuelCostPerMileReport: FuelSpendAndCostPerMileReport,
    val payRaiseSplitterReport: PayRaiseLifestyleCreepReport,
    val leanMonthBenchmarksReport: PersonalBestLeanMonthReport,
)

object FlagshipV61Engine {

    private val paGrocerKeywords = listOf(
        "WEGMANS" to "Wegmans",
        "GIANT" to "Giant",
        "ALDI" to "Aldi",
        "COSTCO" to "Costco",
        "WALMART" to "Walmart",
        "TRADER JOE" to "Trader Joe's",
        "WEIS" to "Weis Markets",
        "REDNER" to "Redner's",
        "SHOPRITE" to "ShopRite",
        "ACME" to "Acme",
        "TARGET" to "Target Grocery",
        "SPROUTS" to "Sprouts",
        "WHOLE FOODS" to "Whole Foods",
        "BJ'S" to "BJ's Wholesale",
        "SAM'S CLUB" to "Sam's Club",
    )

    private val stapleKeywords = listOf(
        "MILK" to "Milk (Gal/Half)",
        "EGG" to "Eggs (Dozen)",
        "BREAD" to "Bread Loaf",
        "CHICKEN" to "Chicken Breast",
        "GROUND BEEF" to "Ground Beef",
        "BUTTER" to "Butter",
        "COFFEE" to "Coffee Bag",
        "BANANA" to "Bananas",
        "CHEESE" to "Cheese",
        "YOGURT" to "Greek Yogurt",
    )

    private val deliveryKeywords = listOf("DOORDASH", "UBER EATS", "UBEREATS", "GRUBHUB", "INSTACART", "POSTMATES", "GOPUFF")
    private val convenienceStoreKeywords = listOf("WAWA", "SHEETZ", "RUTTER", "7-ELEVEN", "7 ELEVEN", "ROYAL FARMS", "TURKEY HILL", "SPEEDWAY")
    private val fuelStationKeywords = listOf("WAWA", "SHEETZ", "SUNOCO", "EXXON", "SHELL", "MOBIL", "BP ", "LUKOIL", "COSTCO GAS", "GIANT GAS", "GULF", "ROYAL FARMS", "SPEEDWAY")

    private val monthFmt = DateTimeFormatter.ofPattern("MMM yyyy", Locale.US)
    private val priceOnLineRegex = Regex("""\$?\s*(\d{1,2}\.\d{2})\b""")

    private fun roundCents(v: Double): Double = (v * 100.0).roundToLong() / 100.0
    private fun fmtWhole(v: Double): String = String.format(Locale.US, "$%,.0f", v)

    fun parseManualStapleLogs(rawJson: String?): List<GroceryStapleObservation> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(rawJson)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id", "").trim()
                    val staple = o.optString("stapleName", "").trim()
                    val store = o.optString("storeName", "").trim()
                    val price = o.optDouble("unitPriceDollars", 0.0)
                    if (id.isNotBlank() && staple.isNotBlank() && store.isNotBlank() && price > 0.0) {
                        add(
                            GroceryStapleObservation(
                                id = id,
                                stapleName = staple,
                                storeName = store,
                                unitPriceDollars = price,
                                dateIso = o.optString("dateIso", LocalDate.now().toString()),
                                sourceLabel = o.optString("sourceLabel", "MANUAL"),
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun serializeManualStapleLogs(list: List<GroceryStapleObservation>): String {
        val arr = JSONArray()
        list.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("stapleName", item.stapleName)
                    put("storeName", item.storeName)
                    put("unitPriceDollars", item.unitPriceDollars)
                    put("dateIso", item.dateIso)
                    put("sourceLabel", item.sourceLabel)
                }
            )
        }
        return arr.toString()
    }

    fun evaluateWave6InflationDefense(
        allEligibleTransactions: List<BudgetTransactionEntity>,
        categories: List<BudgetCategoryEntity>,
        goal: HouseGoalEntity,
        cashToClose: CashToCloseBreakdown,
        rawReceiptOcrIndexJson: String? = "{}",
        rawGroceryStapleLogJson: String? = "[]",
        cookMealsShiftedPerWeekRaw: Int = 2,
        annualMilesDriven: Int = 12_500,
        raisePreviewPerPaycheckDollars: Double = 0.0,
        raiseLockPercentRaw: Int = 80,
        selectedMonthKey: String = YearMonth.now().toString(),
        today: LocalDate = LocalDate.now(),
    ): Wave6InflationDefenseBundle {
        val realTxs = allEligibleTransactions.filter { SmartCheckbookBudgetEngine.isRealNonSampleTransaction(it) }
        val activeYm = runCatching { YearMonth.parse(selectedMonthKey) }.getOrElse { YearMonth.from(today) }

        val groceryRep = evaluateGroceryStapleAndStoreComparator(
            realTransactions = realTxs,
            rawReceiptOcrIndexJson = rawReceiptOcrIndexJson,
            rawManualStaplesJson = rawGroceryStapleLogJson,
            today = today,
        )
        val cookRep = evaluateCookMoreNightsOptimizer(
            realTransactions = realTxs,
            goal = goal,
            cashToClose = cashToClose,
            mealsShiftedPerWeekRaw = cookMealsShiftedPerWeekRaw,
            activeYm = activeYm,
        )
        val leakageRep = evaluateConvenienceAndDeliveryLeakage(
            realTransactions = realTxs,
            rawReceiptOcrIndexJson = rawReceiptOcrIndexJson,
            today = today,
        )
        val fuelRep = evaluateFuelSpendAndCostPerMile(
            realTransactions = realTxs,
            annualMilesDriven = annualMilesDriven,
            activeYm = activeYm,
        )
        val raiseRep = evaluatePayRaiseLifestyleCreepLock(
            realTransactions = realTxs,
            previewRaisePerPaycheckDollars = raisePreviewPerPaycheckDollars,
            lockPercentRaw = raiseLockPercentRaw,
        )
        val leanRep = evaluatePersonalBestLeanMonthBenchmarks(
            realTransactions = realTxs,
            categories = categories,
            activeYm = activeYm,
        )

        return Wave6InflationDefenseBundle(
            groceryComparatorReport = groceryRep,
            cookMoreNightsReport = cookRep,
            convenienceLeakageReport = leakageRep,
            fuelCostPerMileReport = fuelRep,
            payRaiseSplitterReport = raiseRep,
            leanMonthBenchmarksReport = leanRep,
        )
    }

    // ------------------------------------------------------------------------
    // 1. SCANNED-RECEIPT GROCERY STAPLE & PA STORE PRICE COMPARATOR
    // ------------------------------------------------------------------------

    fun evaluateGroceryStapleAndStoreComparator(
        realTransactions: List<BudgetTransactionEntity>,
        rawReceiptOcrIndexJson: String?,
        rawManualStaplesJson: String?,
        today: LocalDate = LocalDate.now(),
    ): GroceryStapleComparatorReport {
        val cutoff90d = today.minusDays(90)
        val ocrMap = FlagshipV56Engine.parseReceiptOcrIndex(rawReceiptOcrIndexJson)
        val txById = realTransactions.associateBy { it.id }

        fun detectPaGrocer(title: String, catId: String): String? {
            val up = title.uppercase(Locale.US)
            paGrocerKeywords.firstOrNull { (kw, _) -> up.contains(kw) }?.let { return it.second }
            return if (catId == "cat_groceries") title.replace(Regex("""#\s*\d+|\b\d{3,}\b"""), "").trim().take(18).ifBlank { "Local Grocer" } else null
        }

        // Extract staple observations from real OCR receipt text + manual staple logs
        val ocrObservations = mutableListOf<GroceryStapleObservation>()
        for ((txId, ocrText) in ocrMap) {
            val tx = txById[txId]
            val store = tx?.let { detectPaGrocer(it.title, it.categoryId) }
                ?: detectPaGrocer(ocrText.lineSequence().firstOrNull().orEmpty(), "cat_groceries")
                ?: "PA Grocer"
            val dateIso = tx?.dateIso ?: today.toString()
            val upperOcr = ocrText.uppercase(Locale.US)
            stapleKeywords.forEachIndexed { kwIdx, (kw, stapleLabel) ->
                val kwRegex = Regex("""\b${Regex.escape(kw)}[A-Z]*\b""")
                kwRegex.findAll(upperOcr).forEachIndexed { hitIdx, m ->
                    val windowEnd = min(ocrText.length, m.range.last + 1 + 32)
                    val trailingWindow = ocrText.substring(m.range.last + 1, windowEnd)
                    // Stop window at the start of any next staple keyword so prices never bleed across items
                    val cutWindow = stapleKeywords
                        .mapNotNull { (otherKw, _) ->
                            val idx = trailingWindow.uppercase(Locale.US).indexOf(otherKw)
                            if (idx >= 0) idx else null
                        }
                        .minOrNull()
                        ?.let { trailingWindow.substring(0, it) }
                        ?: trailingWindow
                    val price = priceOnLineRegex.find(cutWindow)
                        ?.groupValues?.getOrNull(1)?.toDoubleOrNull()
                        ?.takeIf { it in 0.49..39.99 }
                    if (price != null) {
                        ocrObservations.add(
                            GroceryStapleObservation(
                                id = "ocr_${txId}_${kwIdx}_$hitIdx",
                                stapleName = stapleLabel,
                                storeName = store,
                                unitPriceDollars = price,
                                dateIso = dateIso,
                                sourceLabel = "OCR",
                            )
                        )
                    }
                }
            }
        }

        val allStaples = (ocrObservations + parseManualStapleLogs(rawManualStaplesJson))
            .sortedBy { it.dateIso }

        val grocery90dTxs = realTransactions.filter { tx ->
            tx.type == "EXPENSE" && tx.amount > 0.0 &&
                runCatching { !LocalDate.parse(tx.dateIso).isBefore(cutoff90d) }.getOrDefault(true) &&
                detectPaGrocer(tx.title, tx.categoryId) != null
        }

        val storeRows = grocery90dTxs
            .groupBy { detectPaGrocer(it.title, it.categoryId) ?: "Local Grocer" }
            .map { (store, list) ->
                val sum = roundCents(list.sumOf { it.amount })
                val avg = roundCents(sum / list.size.toDouble())
                val stapleCnt = allStaples.count { it.storeName.equals(store, ignoreCase = true) }
                PaGroceryStoreSummaryRow(
                    storeName = store,
                    visitCount = list.size,
                    totalSpendDollars = sum,
                    averageBasketDollars = avg,
                    trackedStaplesCount = stapleCnt,
                )
            }
            .sortedByDescending { it.totalSpendDollars }

        val stapleDriftRows = allStaples
            .groupBy { it.stapleName }
            .map { (staple, list) ->
                val first = list.first().unitPriceDollars
                val last = list.last().unitPriceDollars
                val driftPct = if (first > 0.0) roundCents(((last - first) / first) * 100.0) else 0.0
                val cheapest = list.minBy { it.unitPriceDollars }
                StaplePriceDriftRow(
                    stapleName = staple,
                    earliestPriceDollars = roundCents(first),
                    latestPriceDollars = roundCents(last),
                    driftPercent = driftPct,
                    lowestPriceStore = cheapest.storeName,
                    lowestPriceDollars = roundCents(cheapest.unitPriceDollars),
                )
            }
            .sortedByDescending { abs(it.driftPercent) }

        val total90d = roundCents(storeRows.sumOf { it.totalSpendDollars })
        val cheapestBasketStore = storeRows.filter { it.visitCount >= 1 }.minByOrNull { it.averageBasketDollars }?.storeName

        val headline = when {
            storeRows.isEmpty() && stapleDriftRows.isEmpty() ->
                "Scan grocery receipts or sync Checkbook grocery runs to compare Wegmans, Giant, Aldi, Costco & Walmart prices."
            stapleDriftRows.isNotEmpty() ->
                "Tracking ${stapleDriftRows.size} staple(s) across ${storeRows.size.coerceAtLeast(1)} PA store(s) · 90d grocery spend ${fmtWhole(total90d)}."
            else ->
                "${storeRows.size} PA grocer(s) compared over 90 days (${fmtWhole(total90d)} total · Lowest avg basket: ${cheapestBasketStore ?: "N/A"})."
        }

        return GroceryStapleComparatorReport(
            storeRows = storeRows,
            stapleDriftRows = stapleDriftRows,
            lowestAvgBasketStore = cheapestBasketStore,
            totalTrailing90dGroceryDollars = total90d,
            statusHeadline = headline,
        )
    }

    // ------------------------------------------------------------------------
    // 2. "COOK 2 MORE NIGHTS" GROCERY vs. DINING/TAKEOUT OPTIMIZER
    // ------------------------------------------------------------------------

    fun evaluateCookMoreNightsOptimizer(
        realTransactions: List<BudgetTransactionEntity>,
        goal: HouseGoalEntity,
        cashToClose: CashToCloseBreakdown,
        mealsShiftedPerWeekRaw: Int,
        activeYm: YearMonth,
    ): CookMoreNightsOptimizerReport {
        val shifted = mealsShiftedPerWeekRaw.coerceIn(1, 5)
        val priorMonths = (1L..3L).map { activeYm.minusMonths(it).toString() }.toSet()
        val priorExpenses = realTransactions.filter { it.type == "EXPENSE" && it.monthKey in priorMonths }
        val pool = if (priorExpenses.isNotEmpty()) priorExpenses else realTransactions.filter { it.type == "EXPENSE" }
        val monthDivisor = pool.map { it.monthKey }.distinct().size.coerceAtLeast(1).toDouble()

        val grocTxs = pool.filter { it.categoryId == "cat_groceries" }
        val diningTxs = pool.filter { tx ->
            tx.categoryId == "cat_dining" ||
                deliveryKeywords.any { tx.title.uppercase(Locale.US).contains(it) }
        }

        val hasData = grocTxs.isNotEmpty() || diningTxs.isNotEmpty()
        val monthlyGroc = roundCents(grocTxs.sumOf { it.amount } / monthDivisor)
        val monthlyDining = roundCents(diningTxs.sumOf { it.amount } / monthDivisor)
        val ratioPct = if (monthlyGroc > 0.0) roundCents((monthlyDining / monthlyGroc) * 100.0) else 0.0

        val avgDiningTicket = if (diningTxs.isNotEmpty()) {
            roundCents((diningTxs.sumOf { it.amount } / diningTxs.size.toDouble()).coerceIn(14.0, 75.0))
        } else 28.0
        val homeMealIngredientCost = roundCents((avgDiningTicket * 0.30).coerceIn(6.50, 14.00))
        val netSavedPerMeal = (avgDiningTicket - homeMealIngredientCost).coerceAtLeast(7.0)

        val tiers = (1..3).map { mealsPerWk ->
            val monthlyMeals = mealsPerWk * 4.333
            val maxPossibleDiningCut = monthlyDining.coerceAtLeast(if (hasData) 0.0 else avgDiningTicket * monthlyMeals)
            val grossDiningCut = min(maxPossibleDiningCut, roundCents(avgDiningTicket * monthlyMeals))
            val effectiveMealsShifted = if (avgDiningTicket > 0.0) grossDiningCut / avgDiningTicket else 0.0
            val addedGroceries = roundCents(effectiveMealsShifted * homeMealIngredientCost)
            val netUnlocked = roundCents((grossDiningCut - addedGroceries).coerceAtLeast(0.0))
            CookMoreNightsTier(
                mealsShiftedPerWeek = mealsPerWk,
                netMonthlySavingsUnlockedDollars = netUnlocked,
                annualWealthUnlockedDollars = roundCents(netUnlocked * 12.0),
                newMonthlyDiningDollars = roundCents((monthlyDining - grossDiningCut).coerceAtLeast(0.0)),
                addedMonthlyGroceryIngredientDollars = addedGroceries,
            )
        }

        val activeTier = tiers.firstOrNull { it.mealsShiftedPerWeek == shifted.coerceIn(1, 3) } ?: tiers[1]
        val baseTimeline = HomeSavingsCalculator.projectSavingsTimeline(
            currentSaved = goal.currentSavedAmount,
            totalTarget = cashToClose.totalCashNeeded,
            monthlyContribution = goal.plannedMonthlyContribution.coerceAtLeast(250.0),
            annualApyPercent = goal.hysaApyPercent,
        )
        val boostedTimeline = HomeSavingsCalculator.projectSavingsTimeline(
            currentSaved = goal.currentSavedAmount,
            totalTarget = cashToClose.totalCashNeeded,
            monthlyContribution = goal.plannedMonthlyContribution.coerceAtLeast(250.0) + activeTier.netMonthlySavingsUnlockedDollars,
            annualApyPercent = goal.hysaApyPercent,
        )
        val shaved = (baseTimeline.monthsToGoal - boostedTimeline.monthsToGoal).coerceAtLeast(0)

        val headline = if (!hasData) {
            "Sync Checkbook grocery & dining entries to calculate exact monthly cash unlocked by cooking 1–3 more nights/week."
        } else {
            "Cooking ${activeTier.mealsShiftedPerWeek} more night(s)/wk unlocks +${fmtWhole(activeTier.netMonthlySavingsUnlockedDollars)}/mo (+${fmtWhole(activeTier.annualWealthUnlockedDollars)}/yr) after grocery ingredients!"
        }

        return CookMoreNightsOptimizerReport(
            hasRealDiningOrGroceryData = hasData,
            activeMealsShiftedPerWeek = activeTier.mealsShiftedPerWeek,
            trailingMonthlyGroceriesDollars = monthlyGroc,
            trailingMonthlyDiningAndDeliveryDollars = monthlyDining,
            diningToGroceryRatioPercent = ratioPct,
            averageDiningTicketDollars = avgDiningTicket,
            estimatedHomeCookedMealCostDollars = homeMealIngredientCost,
            tiers = tiers,
            selectedTierNetMonthlySavingsDollars = activeTier.netMonthlySavingsUnlockedDollars,
            houseTimelineMonthsShaved = shaved,
            statusHeadline = headline,
        )
    }

    // ------------------------------------------------------------------------
    // 3. HIDDEN "CONVENIENCE & DELIVERY FEE TAX" LEAKAGE METER
    // ------------------------------------------------------------------------

    fun evaluateConvenienceAndDeliveryLeakage(
        realTransactions: List<BudgetTransactionEntity>,
        rawReceiptOcrIndexJson: String?,
        today: LocalDate = LocalDate.now(),
    ): ConvenienceAndDeliveryLeakageReport {
        val cutoff90d = today.minusDays(90)
        val ocrMap = FlagshipV56Engine.parseReceiptOcrIndex(rawReceiptOcrIndexJson)
        val recentExpenses = realTransactions.filter { tx ->
            tx.type == "EXPENSE" && tx.amount > 0.0 &&
                runCatching { !LocalDate.parse(tx.dateIso).isBefore(cutoff90d) }.getOrDefault(true)
        }

        // Bucket 1: Delivery App Markups & Service Fees (~28% of DoorDash/UberEats/Instacart order or explicit OCR fee)
        val deliveryTxs = recentExpenses.filter { tx ->
            val up = tx.title.uppercase(Locale.US)
            deliveryKeywords.any { up.contains(it) }
        }
        val deliveryMarkup90d = roundCents(
            deliveryTxs.sumOf { tx ->
                val ocr = ocrMap[tx.id].orEmpty()
                val explicitFee = Regex("""(?:delivery|service)\s*fee[^\n0-9]{0,20}(\d{1,2}\.\d{2})""", RegexOption.IGNORE_CASE)
                    .findAll(ocr)
                    .sumOf { it.groupValues[1].toDoubleOrNull() ?: 0.0 }
                if (explicitFee > 0.0) explicitFee else tx.amount * 0.28
            }
        )

        // Bucket 2: Convenience-Store Impulse Runs (< $20 non-fuel tickets at Wawa / Sheetz / 7-Eleven)
        val convTxs = recentExpenses.filter { tx ->
            val up = tx.title.uppercase(Locale.US)
            tx.amount < 20.0 && tx.categoryId != "cat_transport" &&
                convenienceStoreKeywords.any { up.contains(it) }
        }
        val conv90d = roundCents(convTxs.sumOf { it.amount })

        // Bucket 3: ATM, Out-of-Network & Convenience Payment Surcharges
        val atmFeeTxs = recentExpenses.filter { tx ->
            val up = "${tx.title} ${tx.note}".uppercase(Locale.US)
            up.contains("ATM FEE") || up.contains("CONVENIENCE FEE") || up.contains("SERVICE FEE") || up.contains("NON-NETWORK ATM")
        }
        val atm90d = roundCents(atmFeeTxs.sumOf { it.amount })

        fun topPreview(list: List<BudgetTransactionEntity>): String =
            list.groupBy { it.title.replace(Regex("""#\s*\d+|\b\d{3,}\b"""), "").trim().take(16) }
                .entries
                .sortedByDescending { (_, l) -> l.sumOf { it.amount } }
                .take(2)
                .joinToString(" · ") { it.key }

        val buckets = listOf(
            ConvenienceLeakageBucket(
                bucketKey = "DELIVERY_MARKUPS",
                label = "Delivery App Markups & Service Fees",
                trailing90dTotalDollars = deliveryMarkup90d,
                monthlyAverageDollars = roundCents(deliveryMarkup90d / 3.0),
                hitCount = deliveryTxs.size,
                topMerchantsPreview = topPreview(deliveryTxs),
            ),
            ConvenienceLeakageBucket(
                bucketKey = "CONVENIENCE_RUNS",
                label = "Under-$20 Convenience-Store Runs",
                trailing90dTotalDollars = conv90d,
                monthlyAverageDollars = roundCents(conv90d / 3.0),
                hitCount = convTxs.size,
                topMerchantsPreview = topPreview(convTxs),
            ),
            ConvenienceLeakageBucket(
                bucketKey = "ATM_SURCHARGES",
                label = "ATM & Convenience Surcharges",
                trailing90dTotalDollars = atm90d,
                monthlyAverageDollars = roundCents(atm90d / 3.0),
                hitCount = atmFeeTxs.size,
                topMerchantsPreview = topPreview(atmFeeTxs),
            ),
        )

        val tot90d = roundCents(deliveryMarkup90d + conv90d + atm90d)
        val monthly = roundCents(tot90d / 3.0)
        val annual = roundCents(monthly * 12.0)

        val headline = if (tot90d <= 0.5) {
            "$0 delivery markups, ATM fees, or convenience-store leakage detected over the last 90 days!"
        } else {
            "Invisible Convenience Tax: ${fmtWhole(monthly)}/mo (${fmtWhole(annual)}/yr) across delivery fees, quick stops & surcharges."
        }

        return ConvenienceAndDeliveryLeakageReport(
            buckets = buckets,
            trailing90dEstimatedFrictionTaxDollars = tot90d,
            monthlyFrictionTaxDollars = monthly,
            annualizedFrictionTaxDollars = annual,
            statusHeadline = headline,
        )
    }

    // ------------------------------------------------------------------------
    // 4. VEHICLE FUEL SPEND, SEASONAL GAS CURVE & COST-PER-MILE TRACKER
    // ------------------------------------------------------------------------

    fun evaluateFuelSpendAndCostPerMile(
        realTransactions: List<BudgetTransactionEntity>,
        annualMilesDriven: Int,
        activeYm: YearMonth,
    ): FuelSpendAndCostPerMileReport {
        val last6Months = (5L downTo 0L).map { activeYm.minusMonths(it) }
        val last6Keys = last6Months.map { it.toString() }.toSet()

        val fuelTxs = realTransactions.filter { tx ->
            if (tx.type != "EXPENSE" || tx.monthKey !in last6Keys) return@filter false
            val up = tx.title.uppercase(Locale.US)
            val isStation = fuelStationKeywords.any { up.contains(it) }
            (tx.categoryId == "cat_transport" && tx.amount in 18.0..145.0) || (isStation && tx.amount >= 20.0)
        }

        val curve = last6Months.map { ym ->
            val key = ym.toString()
            val list = fuelTxs.filter { it.monthKey == key }
            MonthlyFuelCurvePoint(
                monthKey = key,
                monthLabel = ym.format(monthFmt),
                fuelSpendDollars = roundCents(list.sumOf { it.amount }),
                fillUpCount = list.size,
            )
        }

        val activePoints = curve.filter { it.fuelSpendDollars > 0.0 }
        val avgMonthlyFuel = if (activePoints.isNotEmpty()) {
            roundCents(activePoints.sumOf { it.fuelSpendDollars } / activePoints.size.toDouble())
        } else 0.0
        val avgFillTicket = if (fuelTxs.isNotEmpty()) {
            roundCents(fuelTxs.sumOf { it.amount } / fuelTxs.size.toDouble())
        } else 0.0
        val avgFillCount = if (activePoints.isNotEmpty()) {
            roundCents(activePoints.sumOf { it.fillUpCount }.toDouble() / activePoints.size.toDouble())
        } else 0.0

        val monthlyMiles = roundCents(annualMilesDriven.coerceAtLeast(1_000).toDouble() / 12.0)
        val costPerMile = if (avgMonthlyFuel > 0.0 && monthlyMiles > 0.0) {
            roundCents(avgMonthlyFuel / monthlyMiles)
        } else 0.0

        val swing = if (activePoints.size >= 2) {
            roundCents(activePoints.maxOf { it.fuelSpendDollars } - activePoints.minOf { it.fuelSpendDollars })
        } else 0.0

        val topStations = fuelTxs
            .groupBy { it.title.replace(Regex("""#\s*\d+|\b\d{3,}\b"""), "").trim().take(16) }
            .entries
            .sortedByDescending { (_, l) -> l.sumOf { it.amount } }
            .take(2)
            .joinToString(" · ") { it.key }

        val headline = if (fuelTxs.isEmpty()) {
            "Sync Checkbook gas fill-ups to track your PA seasonal fuel curve & exact fuel cost-per-mile."
        } else {
            "Avg fuel ${fmtWhole(avgMonthlyFuel)}/mo (${String.format(Locale.US, "$%.2f/mi", costPerMile)} across ~${monthlyMiles.roundToInt()} mi/mo · Avg tank ${fmtWhole(avgFillTicket)})."
        }

        return FuelSpendAndCostPerMileReport(
            monthlyCurve = curve,
            averageMonthlyFuelSpendDollars = avgMonthlyFuel,
            averageFillUpTicketDollars = avgFillTicket,
            monthlyFillUpsAverage = avgFillCount,
            estimatedMonthlyMilesDriven = monthlyMiles,
            verifiedFuelCostPerMileDollars = costPerMile,
            seasonalPeakToLowSwingDollars = swing,
            topFuelStationsPreview = topStations,
            statusHeadline = headline,
        )
    }

    // ------------------------------------------------------------------------
    // 5. AUTOMATIC RAISE & PAY-BUMP "ZERO LIFESTYLE CREEP" SPLITTER
    // ------------------------------------------------------------------------

    fun evaluatePayRaiseLifestyleCreepLock(
        realTransactions: List<BudgetTransactionEntity>,
        previewRaisePerPaycheckDollars: Double,
        lockPercentRaw: Int,
    ): PayRaiseLifestyleCreepReport {
        val lockPct = lockPercentRaw.coerceIn(50, 95)
        val paychecks = realTransactions
            .filter { tx ->
                tx.type == "INCOME" && tx.amount >= 600.0 &&
                    !tx.title.contains("REFUND", ignoreCase = true) &&
                    !tx.title.contains("VENMO", ignoreCase = true) &&
                    !tx.title.contains("ZELLE", ignoreCase = true)
            }
            .sortedBy { it.dateIso }

        var detectedRaise = false
        var basePay = 0.0
        var latestPay = 0.0

        if (paychecks.size >= 4) {
            val mid = paychecks.size / 2
            val earlierMedian = paychecks.subList(0, mid).map { it.amount }.sorted().let { it[it.size / 2] }
            val recentAvg = paychecks.takeLast(2).map { it.amount }.average()
            basePay = roundCents(earlierMedian)
            if (recentAvg - earlierMedian >= 35.0 && recentAvg <= earlierMedian * 1.45) {
                detectedRaise = true
                latestPay = roundCents(recentAvg)
            } else {
                latestPay = roundCents(earlierMedian)
            }
        } else if (paychecks.isNotEmpty()) {
            basePay = roundCents(paychecks.map { it.amount }.average())
            latestPay = basePay
        }

        val effectivePerPayRaise = when {
            previewRaisePerPaycheckDollars > 0.0 -> roundCents(previewRaisePerPaycheckDollars)
            detectedRaise -> roundCents((latestPay - basePay).coerceAtLeast(0.0))
            else -> 0.0
        }
        val effectiveLatest = if (previewRaisePerPaycheckDollars > 0.0 && basePay > 0.0) {
            roundCents(basePay + previewRaisePerPaycheckDollars)
        } else latestPay

        // Bi-weekly (26 paychecks/yr = 2.1667/mo) if >= 2 paychecks/mo, else 2.0/mo
        val monthlyRaise = roundCents(effectivePerPayRaise * 2.1667)
        val lockedWealthMonthly = roundCents(monthlyRaise * (lockPct / 100.0))
        val funUpgradeMonthly = roundCents((monthlyRaise - lockedWealthMonthly).coerceAtLeast(0.0))
        val annualWealth = roundCents(lockedWealthMonthly * 12.0 * 1.022) // incl. ~4.35% mid-year HYSA yield

        val headline = when {
            detectedRaise ->
                "Pay Raise Detected in Checkbook (+${fmtWhole(effectivePerPayRaise)}/paycheck)! Locking $lockPct% routes +${fmtWhole(lockedWealthMonthly)}/mo (+${fmtWhole(annualWealth)}/yr) straight to Savings/Debt-Kill!"
            effectivePerPayRaise > 0.0 ->
                "Previewing +${fmtWhole(effectivePerPayRaise)}/paycheck raise: $lockPct% lock sends +${fmtWhole(lockedWealthMonthly)}/mo to Savings/Debt & +${fmtWhole(funUpgradeMonthly)}/mo to Fun."
            else ->
                "Monitoring Checkbook paychecks for automatic raise detection — or preview an upcoming raise to lock $lockPct% against lifestyle creep."
        }

        return PayRaiseLifestyleCreepReport(
            hasDetectedPayRaiseInCheckbook = detectedRaise,
            baselinePaycheckDollars = basePay,
            latestOrPreviewPaycheckDollars = effectiveLatest,
            perPaycheckRaiseDeltaDollars = effectivePerPayRaise,
            monthlyRaiseDeltaDollars = monthlyRaise,
            lockToWealthPercent = lockPct,
            monthlyLockedToSavingsAndDebtDollars = lockedWealthMonthly,
            monthlyGuiltFreeFunUpgradeDollars = funUpgradeMonthly,
            annualWealthCompoundedFromRaiseDollars = annualWealth,
            statusHeadline = headline,
        )
    }

    // ------------------------------------------------------------------------
    // 6. PERSONAL-BEST "LEAN MONTH" CATEGORY BENCHMARKS
    // ------------------------------------------------------------------------

    fun evaluatePersonalBestLeanMonthBenchmarks(
        realTransactions: List<BudgetTransactionEntity>,
        categories: List<BudgetCategoryEntity>,
        activeYm: YearMonth,
    ): PersonalBestLeanMonthReport {
        val completedByMonth = realTransactions
            .filter { tx ->
                tx.type == "EXPENSE" && tx.amount > 0.0 &&
                    runCatching { YearMonth.parse(tx.monthKey).isBefore(activeYm) }.getOrDefault(false)
            }
            .groupBy { it.monthKey }
            .filter { (_, list) -> list.size >= 3 } // Require real multi-transaction completed months

        if (completedByMonth.size < 2) {
            return PersonalBestLeanMonthReport(
                completedMonthsEvaluated = completedByMonth.size,
                rows = emptyList(),
                totalMonthlyPotentialIfMatchedWantsBestDollars = 0.0,
                statusHeadline = "Complete 2+ months of Checkbook history to unlock your personal-best 'Lean Month' category records.",
            )
        }

        val rows = categories
            .filter { it.groupType in setOf("NEED", "WANT") && it.id != "cat_rent" }
            .sortedBy { it.sortOrder }
            .mapNotNull { cat ->
                val monthTotals = completedByMonth.mapValues { (_, list) ->
                    roundCents(list.filter { it.categoryId == cat.id }.sumOf { it.amount })
                }.filter { it.value > 0.0 }

                if (monthTotals.size < 2) return@mapNotNull null
                val bestEntry = monthTotals.minBy { it.value }
                val avg = roundCents(monthTotals.values.average())
                val bestLbl = runCatching { YearMonth.parse(bestEntry.key).format(monthFmt) }.getOrDefault(bestEntry.key)
                val potential = roundCents((avg - bestEntry.value).coerceAtLeast(0.0))

                PersonalBestCategoryBenchmarkRow(
                    categoryId = cat.id,
                    categoryName = cat.name,
                    groupType = cat.groupType,
                    personalBestMonthLabel = bestLbl,
                    personalBestSpendDollars = bestEntry.value,
                    trailingAverageSpendDollars = avg,
                    potentialMonthlySavingsIfMatchedDollars = potential,
                )
            }

        val wantsPotential = roundCents(
            rows.filter { it.groupType == "WANT" }.sumOf { it.potentialMonthlySavingsIfMatchedDollars }
        )

        val headline = if (rows.isEmpty()) {
            "Accumulating multi-month category history for your personal-best Lean Month benchmarks."
        } else {
            "${rows.size} category personal-bests found across ${completedByMonth.size} completed months · Matching your own Lean-Month Wants frees +${fmtWhole(wantsPotential)}/mo!"
        }

        return PersonalBestLeanMonthReport(
            completedMonthsEvaluated = completedByMonth.size,
            rows = rows,
            totalMonthlyPotentialIfMatchedWantsBestDollars = wantsPotential,
            statusHeadline = headline,
        )
    }
}
