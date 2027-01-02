package com.geist.homekey.domain

import com.geist.homekey.data.BudgetTransactionEntity
import org.json.JSONObject
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

// ============================================================================
// WAVE 11 (v7.2.0) — CLEAN SPLIT-FRAME PHOTOGRAPHY, CUSTOM DREAM-HOME COVERS,
// BRAND IDENTITIES & 120HZ INTERACTIVE SPARKLINE ENGINE
// 1. Clean Split-Frame Dream-Home Photo Spec & Custom Gallery / Preset Registry
// 2. Saved PA Listing Multi-Photo Carousel Parser & Mutator
// 3. 120Hz 30-Day Verified Cash-Trend Sparkline (Overview Tab)
// 4. 120Hz Monthly Spending-Pace vs. Target Budget Sparkline (Budget Tab)
// 5. Canonical PA & National Merchant Brand Identity & Color Theme Resolver
// 6. Major Savings Goal Optional Clean Cover-Photo Map
// 7. 1-Tap "Photo-Accented vs. Ultra-Minimal" Clean Density Mode
// ============================================================================

enum class CleanPhotoDensityMode(val storageKey: String, val displayTitle: String) {
    PHOTO_ACCENTED("PHOTO_ACCENTED", "Photo-Accented (Clean Split-Frame)"),
    ULTRA_MINIMAL("ULTRA_MINIMAL", "Ultra-Minimal (Numbers Only)"),
}

data class EditorialCoverPreset(
    val key: String,
    val title: String,
    val subtitle: String,
)

data class SparklinePoint(
    val index: Int,
    val dateIso: String,
    val shortLabel: String,
    val primaryDollars: Double,
    val benchmarkDollars: Double? = null,
    val deltaDollars: Double = 0.0,
    val isFutureProjected: Boolean = false,
)

data class CashTrendSparklineReport(
    val hasVerifiedData: Boolean,
    val currentLiquidCashDollars: Double,
    val start30dCashDollars: Double,
    val net30dChangeDollars: Double,
    val min30dDollars: Double,
    val max30dDollars: Double,
    val summaryLabel: String,
    val points: List<SparklinePoint>,
)

data class MonthlySpendPaceSparklineReport(
    val monthKey: String,
    val daysInMonth: Int,
    val activeDayOfMonth: Int,
    val hasBudgetTarget: Boolean,
    val monthlyBudgetTargetDollars: Double,
    val spentThroughActiveDayDollars: Double,
    val targetPaceThroughActiveDayDollars: Double,
    val paceDeltaDollars: Double, // negative = UNDER budget pace (good!)
    val isUnderOrOnPace: Boolean,
    val paceStatusLabel: String,
    val points: List<SparklinePoint>,
)

data class BrandVisualIdentity(
    val canonicalBrand: String,
    val monogram: String,
    val accentHex: Long,
    val isRecognizedBrand: Boolean,
)

data class Wave11CleanVisualsBundle(
    val densityMode: CleanPhotoDensityMode,
    val isPhotoAccented: Boolean,
    val dreamHomeCoverSpec: String, // "preset:modern_home", "/data/.../media_xxx.jpg", or "none"
    val goalCoverMap: Map<String, String>,
    val overviewCashSparkline: CashTrendSparklineReport,
    val budgetPaceSparkline: MonthlySpendPaceSparklineReport,
)

object FlagshipV72Engine {

    const val DEFAULT_DREAM_HOME_COVER = "preset:modern_home"
    const val COVER_NONE = "none"

    val EDITORIAL_PRESETS: List<EditorialCoverPreset> = listOf(
        EditorialCoverPreset(
            key = "preset:modern_home",
            title = "Modern PA Home",
            subtitle = "Twilight architectural exterior",
        ),
        EditorialCoverPreset(
            key = "preset:colonial",
            title = "PA Stone Colonial",
            subtitle = "Classic two-story & green lawn",
        ),
        EditorialCoverPreset(
            key = "preset:culdesac",
            title = "Suburban Cul-de-Sac",
            subtitle = "Quiet neighborhood curb appeal",
        ),
        EditorialCoverPreset(
            key = "preset:living",
            title = "Sunlit Living Room",
            subtitle = "Warm natural-light interior",
        ),
        EditorialCoverPreset(
            key = "preset:keys",
            title = "Closing Day Keys",
            subtitle = "First house keys milestone",
        ),
        EditorialCoverPreset(
            key = "preset:desk",
            title = "Calm Planning Studio",
            subtitle = "Clean home-office aesthetic",
        ),
    )

    fun parseDensityMode(raw: String?): CleanPhotoDensityMode {
        return when (raw?.trim()?.uppercase(Locale.US)) {
            CleanPhotoDensityMode.ULTRA_MINIMAL.storageKey -> CleanPhotoDensityMode.ULTRA_MINIMAL
            else -> CleanPhotoDensityMode.PHOTO_ACCENTED
        }
    }

    fun normalizeDreamHomeCover(raw: String?): String {
        val trimmed = raw?.trim().orEmpty()
        return if (trimmed.isBlank()) DEFAULT_DREAM_HOME_COVER else trimmed
    }

    fun parseGoalCoverPhotosJson(rawJson: String?): Map<String, String> {
        if (rawJson.isNullOrBlank()) return defaultGoalCovers()
        return runCatching {
            val obj = JSONObject(rawJson)
            val result = defaultGoalCovers().toMutableMap()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next().trim()
                val v = obj.optString(k, "").trim()
                if (k.isNotEmpty() && v.isNotEmpty()) {
                    result[k] = v
                }
            }
            result
        }.getOrElse { defaultGoalCovers() }
    }

    fun serializeGoalCoverPhotosJson(map: Map<String, String>): String {
        val obj = JSONObject()
        map.entries.sortedBy { it.key }.forEach { (k, v) ->
            if (k.isNotBlank() && v.isNotBlank()) {
                obj.put(k.trim(), v.trim())
            }
        }
        return obj.toString()
    }

    private fun defaultGoalCovers(): Map<String, String> = mapOf(
        "PA_HOUSE_VAULT" to "preset:modern_home",
        "THREE_MONTH_RUNWAY" to "preset:living",
        "NEXT_VEHICLE_CASH" to "preset:culdesac",
        "STARTER_SHIELD" to "preset:desk",
        "CLOSING_KEYS" to "preset:keys",
    )

    fun parsePropertyPhotoList(rawUris: String, fallbackPresetIndex: Int = -1): List<String> {
        val parsed = rawUris
            .split('\n', '|', ',')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
        if (parsed.isNotEmpty()) return parsed
        if (fallbackPresetIndex >= 0) {
            val homePresets = listOf("preset:colonial", "preset:culdesac", "preset:modern_home", "preset:living")
            return listOf(homePresets[fallbackPresetIndex % homePresets.size])
        }
        return emptyList()
    }

    fun appendPropertyPhoto(existingRawUris: String, newPathOrPreset: String): String {
        val cleanNew = newPathOrPreset.trim()
        if (cleanNew.isBlank()) return existingRawUris
        val current = existingRawUris
            .split('\n')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toMutableList()
        current.remove(cleanNew)
        current.add(0, cleanNew) // Newest chosen cover leads the swipe carousel
        return current.joinToString("\n")
    }

    /**
     * Builds a 30-day verified daily cash-balance sparkline strictly from today's
     * verified liquid cash and actual historical checkbook cash-flow deltas.
     * Zero artificial or random points.
     */
    fun buildThirtyDayVerifiedCashSparkline(
        currentLiquidCashDollars: Double,
        eligibleTransactions: List<BudgetTransactionEntity>,
        today: LocalDate = LocalDate.now(),
    ): CashTrendSparklineReport {
        val fmt = DateTimeFormatter.ofPattern("MMM d", Locale.US)
        val hasVerified = currentLiquidCashDollars > 0.005 || eligibleTransactions.isNotEmpty()
        val windowStart = today.minusDays(29)

        // Group real net cash changes by ISO date (INCOME adds cash; EXPENSE subtracts cash;
        // internal HOUSE_DEPOSIT stays inside total liquid Diamond cash).
        val netFlowByDate = HashMap<String, Double>()
        for (tx in eligibleTransactions) {
            if (tx.dateIso.length < 10) continue
            val delta = when (tx.type.uppercase(Locale.US)) {
                "INCOME" -> tx.amount
                "EXPENSE" -> -tx.amount
                else -> 0.0
            }
            if (delta != 0.0) {
                val dKey = tx.dateIso.take(10)
                netFlowByDate[dKey] = (netFlowByDate[dKey] ?: 0.0) + delta
            }
        }

        // Reconstruct end-of-day balances walking backward from today's verified liquid balance
        val endOfDayBalances = DoubleArray(30)
        val dayDeltas = DoubleArray(30)
        var cursorBalance = currentLiquidCashDollars.coerceAtLeast(0.0)

        for (i in 29 downTo 0) {
            val d = windowStart.plusDays(i.toLong())
            val iso = d.toString()
            val netToday = if (hasVerified) (netFlowByDate[iso] ?: 0.0) else 0.0
            endOfDayBalances[i] = max(0.0, cursorBalance)
            dayDeltas[i] = netToday
            cursorBalance -= netToday
        }

        val points = (0 until 30).map { idx ->
            val d = windowStart.plusDays(idx.toLong())
            SparklinePoint(
                index = idx,
                dateIso = d.toString(),
                shortLabel = d.format(fmt),
                primaryDollars = endOfDayBalances[idx],
                benchmarkDollars = null,
                deltaDollars = dayDeltas[idx],
                isFutureProjected = false,
            )
        }

        val startVal = points.firstOrNull()?.primaryDollars ?: currentLiquidCashDollars
        val endVal = points.lastOrNull()?.primaryDollars ?: currentLiquidCashDollars
        val net30d = endVal - startVal
        val minVal = points.minOfOrNull { it.primaryDollars } ?: 0.0
        val maxVal = points.maxOfOrNull { it.primaryDollars } ?: 0.0

        val summary = when {
            !hasVerified -> "Link or add your Diamond account to track your 30-day cash curve"
            net30d >= 5.0 -> String.format(Locale.US, "+$%,d over the last 30 days", net30d.roundToInt())
            net30d <= -5.0 -> String.format(Locale.US, "-$%,d over the last 30 days", (-net30d).roundToInt())
            else -> "Steady 30-day cash balance"
        }

        return CashTrendSparklineReport(
            hasVerifiedData = hasVerified,
            currentLiquidCashDollars = currentLiquidCashDollars,
            start30dCashDollars = startVal,
            net30dChangeDollars = net30d,
            min30dDollars = minVal,
            max30dDollars = maxVal,
            summaryLabel = summary,
            points = points,
        )
    }

    /**
     * Builds a Copilot / Monarch-style cumulative monthly spending-pace curve
     * ("This Month Spend vs. Normal Daily Pace") strictly from real month transactions.
     */
    fun buildMonthlySpendPaceSparkline(
        selectedMonthKey: String,
        monthlyBudgetTargetDollars: Double,
        monthTransactions: List<BudgetTransactionEntity>,
        today: LocalDate = LocalDate.now(),
    ): MonthlySpendPaceSparklineReport {
        val ym = runCatching { YearMonth.parse(selectedMonthKey) }.getOrElse { YearMonth.from(today) }
        val daysInMonth = ym.lengthOfMonth()
        val currentYm = YearMonth.from(today)
        val activeDay = when {
            ym.isBefore(currentYm) -> daysInMonth
            ym.isAfter(currentYm) -> 1
            else -> today.dayOfMonth.coerceIn(1, daysInMonth)
        }

        val dailySpend = DoubleArray(daysInMonth + 1)
        for (tx in monthTransactions) {
            if (!tx.type.equals("EXPENSE", ignoreCase = true)) continue
            val parsedDay = runCatching { LocalDate.parse(tx.dateIso.take(10)).dayOfMonth }
                .getOrNull()
                ?.coerceIn(1, daysInMonth)
                ?: continue
            dailySpend[parsedDay] += tx.amount.coerceAtLeast(0.0)
        }

        val hasBudget = monthlyBudgetTargetDollars > 1.0
        val fmt = DateTimeFormatter.ofPattern("MMM d", Locale.US)
        val points = ArrayList<SparklinePoint>(daysInMonth)
        var cumulative = 0.0

        for (day in 1..daysInMonth) {
            val d = ym.atDay(day)
            val isFuture = ym == currentYm && day > activeDay || ym.isAfter(currentYm)
            if (!isFuture) {
                cumulative += dailySpend[day]
            }
            val benchmark = if (hasBudget) {
                monthlyBudgetTargetDollars * (day.toDouble() / daysInMonth.toDouble())
            } else null

            points.add(
                SparklinePoint(
                    index = day - 1,
                    dateIso = d.toString(),
                    shortLabel = d.format(fmt),
                    primaryDollars = cumulative,
                    benchmarkDollars = benchmark,
                    deltaDollars = if (!isFuture) dailySpend[day] else 0.0,
                    isFutureProjected = isFuture,
                )
            )
        }

        val spentAtActive = points.getOrNull(activeDay - 1)?.primaryDollars ?: cumulative
        val targetAtActive = if (hasBudget) {
            monthlyBudgetTargetDollars * (activeDay.toDouble() / daysInMonth.toDouble())
        } else 0.0
        val paceDelta = spentAtActive - targetAtActive
        val underOrOnPace = !hasBudget || paceDelta <= 5.0

        val statusLabel = when {
            !hasBudget && spentAtActive <= 0.01 -> "Log or sync expenses to track daily spending pace"
            !hasBudget -> String.format(Locale.US, "$%,d spent through Day %d", spentAtActive.roundToInt(), activeDay)
            paceDelta <= -15.0 -> String.format(Locale.US, "$%,d under normal pace", (-paceDelta).roundToInt())
            paceDelta < 15.0 -> "Right on normal monthly pace"
            else -> String.format(Locale.US, "$%,d ahead of normal pace", paceDelta.roundToInt())
        }

        return MonthlySpendPaceSparklineReport(
            monthKey = ym.toString(),
            daysInMonth = daysInMonth,
            activeDayOfMonth = activeDay,
            hasBudgetTarget = hasBudget,
            monthlyBudgetTargetDollars = monthlyBudgetTargetDollars,
            spentThroughActiveDayDollars = spentAtActive,
            targetPaceThroughActiveDayDollars = targetAtActive,
            paceDeltaDollars = paceDelta,
            isUnderOrOnPace = underOrOnPace,
            paceStatusLabel = statusLabel,
            points = points,
        )
    }

    /**
     * Resolves crisp signature brand monograms & colors for everyday PA & national merchants.
     */
    fun resolveBrandVisualIdentity(
        title: String,
        categoryId: String = "",
        type: String = "EXPENSE",
    ): BrandVisualIdentity {
        if (type.equals("INCOME", ignoreCase = true)) {
            return BrandVisualIdentity("Income", "IN", 0xFF10B981, isRecognizedBrand = false)
        }
        if (type.equals("HOUSE_DEPOSIT", ignoreCase = true) || categoryId == "house_fund") {
            return BrandVisualIdentity("House Fund", "HF", 0xFF2563EB, isRecognizedBrand = false)
        }

        val lower = title.lowercase(Locale.US)
        return when {
            lower.contains("diamond") -> BrandVisualIdentity("Diamond CU", "DC", 0xFF1D4ED8, true)
            lower.contains("wawa") -> BrandVisualIdentity("Wawa", "WA", 0xFFDC2626, true)
            lower.contains("sheetz") -> BrandVisualIdentity("Sheetz", "SH", 0xFFB91C1C, true)
            lower.contains("wegmans") -> BrandVisualIdentity("Wegmans", "WG", 0xFF059669, true)
            lower.contains("giant") -> BrandVisualIdentity("Giant", "GT", 0xFF16A34A, true)
            lower.contains("aldi") -> BrandVisualIdentity("Aldi", "AL", 0xFF0284C7, true)
            lower.contains("costco") -> BrandVisualIdentity("Costco", "CO", 0xFFE11D48, true)
            lower.contains("peco") -> BrandVisualIdentity("PECO", "PE", 0xFF0284C7, true)
            lower.contains("ppl") -> BrandVisualIdentity("PPL Electric", "PP", 0xFF0369A1, true)
            lower.contains("ugi") -> BrandVisualIdentity("UGI Gas", "UG", 0xFF0EA5E9, true)
            lower.contains("home depot") -> BrandVisualIdentity("Home Depot", "HD", 0xFFEA580C, true)
            lower.contains("lowe's") || lower.contains("lowes") -> BrandVisualIdentity("Lowe's", "LW", 0xFF1D4ED8, true)
            lower.contains("target") -> BrandVisualIdentity("Target", "TG", 0xFFE11D48, true)
            lower.contains("walmart") -> BrandVisualIdentity("Walmart", "WM", 0xFF2563EB, true)
            lower.contains("amazon") || lower.contains("amzn") -> BrandVisualIdentity("Amazon", "AM", 0xFFD97706, true)
            lower.contains("starbucks") -> BrandVisualIdentity("Starbucks", "SB", 0xFF047857, true)
            lower.contains("chipotle") -> BrandVisualIdentity("Chipotle", "CH", 0xFF9A3412, true)
            lower.contains("xfinity") || lower.contains("comcast") -> BrandVisualIdentity("Xfinity", "XF", 0xFF7C3AED, true)
            lower.contains("verizon") || lower.contains("fios") -> BrandVisualIdentity("Verizon", "VZ", 0xFFDC2626, true)
            lower.contains("e-zpass") || lower.contains("ezpass") || lower.contains("turnpike") ->
                BrandVisualIdentity("PA E-ZPass", "EZ", 0xFF7C3AED, true)
            lower.contains("cvs") -> BrandVisualIdentity("CVS", "CV", 0xFFDC2626, true)
            else -> {
                val letters = title.trim()
                    .split(Regex("\\s+"))
                    .filter { it.isNotBlank() && it.first().isLetter() }
                    .take(2)
                    .joinToString("") { it.first().uppercaseChar().toString() }
                BrandVisualIdentity(
                    canonicalBrand = title.trim(),
                    monogram = letters,
                    accentHex = 0L,
                    isRecognizedBrand = false,
                )
            }
        }
    }

    fun evaluateWave11CleanVisuals(
        settings: Map<String, String>,
        currentLiquidCashDollars: Double,
        selectedMonthKey: String,
        monthlyBudgetTargetDollars: Double,
        allEligibleTransactions: List<BudgetTransactionEntity>,
        monthTransactions: List<BudgetTransactionEntity>,
        today: LocalDate = LocalDate.now(),
    ): Wave11CleanVisualsBundle {
        val density = parseDensityMode(settings["photoDensityMode"])
        val dreamCover = normalizeDreamHomeCover(settings["dreamHomeCoverSpec"])
        val goalCovers = parseGoalCoverPhotosJson(settings["goalCoverPhotosJson"])

        val cashSparkline = buildThirtyDayVerifiedCashSparkline(
            currentLiquidCashDollars = currentLiquidCashDollars,
            eligibleTransactions = allEligibleTransactions,
            today = today,
        )
        val paceSparkline = buildMonthlySpendPaceSparkline(
            selectedMonthKey = selectedMonthKey,
            monthlyBudgetTargetDollars = monthlyBudgetTargetDollars,
            monthTransactions = monthTransactions,
            today = today,
        )

        return Wave11CleanVisualsBundle(
            densityMode = density,
            isPhotoAccented = density == CleanPhotoDensityMode.PHOTO_ACCENTED,
            dreamHomeCoverSpec = dreamCover,
            goalCoverMap = goalCovers,
            overviewCashSparkline = cashSparkline,
            budgetPaceSparkline = paceSparkline,
        )
    }
}
