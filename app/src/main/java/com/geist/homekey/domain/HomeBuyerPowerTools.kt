package com.geist.homekey.domain

import com.geist.homekey.data.BudgetCategoryEntity
import com.geist.homekey.data.BudgetTransactionEntity
import com.geist.homekey.data.FinancialAccountEntity
import com.geist.homekey.data.HouseGoalEntity
import com.geist.homekey.data.RecurringBillEntity
import com.geist.homekey.data.SavedPropertyEntity
import java.net.URLDecoder
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt

// ============================================================================
// 0. STRICT DIAMOND-ONLY VAULT FILTER
// ============================================================================

data class DiamondVaultScopeSummary(
    val diamondOnlyMode: Boolean,
    val eligibleAccounts: List<FinancialAccountEntity>,
    val excludedAccounts: List<FinancialAccountEntity>,
    val eligibleDiamondCashTotal: Double,
    val eligibleDiamondHouseCash: Double,
    val excludedNonDiamondCashTotal: Double,
)

// ============================================================================
// 1. ZILLOW / REDFIN PROPERTY SHORTLIST & GRADER MODELS
// ============================================================================

data class ParsedSharedListingDraft(
    val address: String,
    val listingUrl: String,
    val askingPrice: Double?,
    val bedrooms: Int?,
    val bathrooms: Double?,
    val sqft: Int?,
    val annualPropertyTax: Double? = null,
    val monthlyHoa: Double? = null,
    val sourcePortal: String = "Listing",
)

enum class TourCheckStatus {
    UNCHECKED,
    PASS,
    NEEDS_REPAIR,
}

data class TourInspectionTemplateItem(
    val key: String,
    val label: String,
    val hint: String,
    val typicalRepairCost: Double,
)

data class PropertyAffordabilityEvaluation(
    val property: SavedPropertyEntity,
    val letterGrade: String, // A+ | A | B | C | D | F
    val verdictHeadline: String,
    val cashToCloseNeeded: Double,
    val diamondHouseCashAvailable: Double,
    val diamondCashGap: Double,
    val monthsUntilCashReady: Int,
    val projectedReadyDateLabel: String,
    val monthlyPitiPlusHoaAndPmi: Double,
    val monthlyMaintenanceReserve: Double,
    val trueMonthlyHomeownerCost: Double,
    val deltaVsCurrentRent: Double,
    val backEndDtiPercent: Double,
    val estimatedRepairCost: Double = 0.0,
    val tourPassCount: Int = 0,
    val tourFlagCount: Int = 0,
    val tourPhotoPaths: List<String> = emptyList(),
    val heatingProfileLabel: String = "Natural Gas + Electric",
    val monthlyUtilitiesEstimate: Double = 0.0,
    val monthlyCommuteFuelCost: Double = 0.0,
    val allInMonthlyWithCommuteAndUtilities: Double = 0.0,
)

// ============================================================================
// 2. VISUAL BILL CALENDAR & SILENT PRICE-HIKE DETECTOR MODELS
// ============================================================================

data class BillCalendarDayCell(
    val dayOfMonth: Int,
    val billTitles: List<String>,
    val billsTotal: Double,
    val hasPayday: Boolean,
    val hasHouseSweep: Boolean,
)

data class PriceHikeAlert(
    val merchantTitle: String,
    val previousAvgAmount: Double,
    val latestAmount: Double,
    val monthlyIncrease: Double,
    val annualExtraCost: Double,
    val daysShavedIfTrimmed: Int,
)

data class BillCalendarAndPriceHikeReport(
    val monthKey: String,
    val daysInMonth: Int,
    val firstDayOfWeekOffset: Int, // 0 = Sunday .. 6 = Saturday
    val dayCells: List<BillCalendarDayCell>,
    val billsDueNext14Days: Double,
    val diamondCheckingBalance: Double,
    val checkingCushionAfterUpcomingBills: Double,
    val priceHikeAlerts: List<PriceHikeAlert>,
)

// ============================================================================
// 3. YNAB-STYLE DIAMOND PAYCHECK SPLITTER & UNSPENT ENVELOPE SWEEP MODELS
// ============================================================================

data class PaycheckSplitAndRolloverPlan(
    val referencePaycheckAmount: Double,
    val paycheckSourceLabel: String,
    val billsAndNeedsAllocation: Double,
    val discretionaryWantsAllocation: Double,
    val diamondHouseSweepAllocation: Double,
    val unspentMonthDiscretionarySweepable: Double,
    val unspentCategoryBreakdown: List<Pair<String, Double>>,
)

// ============================================================================
// 4. FICO MORTGAGE-TIER OPTIMIZER & UNDERWRITING CHECKLIST MODELS
// ============================================================================

data class FicoTierRateRow(
    val tierLabel: String,
    val minScore: Int,
    val estimatedAprPercent: Double,
    val monthlyPiti: Double,
    val monthlySavingsVsCurrent: Double,
    val lifetimeInterestSavingsVsCurrent: Double,
    val isCurrentTier: Boolean,
)

data class UnderwritingChecklistItem(
    val key: String,
    val title: String,
    val subtitle: String,
    val checked: Boolean,
)

data class FicoAndUnderwritingReport(
    val currentFicoScore: Int,
    val currentUtilizationPercent: Double,
    val cardPaydownForUnder10PercentUtil: Double,
    val targetCardActionNote: String,
    val tierRows: List<FicoTierRateRow>,
    val checklist: List<UnderwritingChecklistItem>,
    val completedChecklistCount: Int,
)

// ============================================================================
// 5. "NEVER HOUSE-POOR" POST-CLOSING STRESS TEST & CO-BUYER MODELS
// ============================================================================

data class PostClosingStressTestReport(
    val coBuyerEnabled: Boolean,
    val effectiveMonthlyNetIncome: Double,
    val effectiveMonthlyDebts: Double,
    val effectiveMonthlyHouseContribution: Double,
    val monthlyPitiHoaPmi: Double,
    val monthlyOnePercentMaintenanceReserve: Double,
    val estimatedUtilityIncreaseVsRent: Double,
    val allInMonthlyHousingCost: Double,
    val normalMonthSurplusAfterHousingAndNeeds: Double,
    val toughMonthMinus20PctIncomeSurplus: Double,
    val postClosingDiamondReserveCash: Double,
    val postClosingEmergencyMonthsCovered: Double,
    val stressVerdictLabel: String,
    val isHousePoorRisk: Boolean,
)

object HomeBuyerPowerTools {

    private val monthYearFmt = DateTimeFormatter.ofPattern("MMM yyyy", Locale.US)
    private val urlRegex = Regex("""https?://[^\s<>"]+""", RegexOption.IGNORE_CASE)
    private val priceRegex = Regex("""\$\s*([0-9]{2,3}(?:,[0-9]{3})+)""")
    private val bedsRegex = Regex("""(\d+)\s*(?:bd|bed|beds|br)\b""", RegexOption.IGNORE_CASE)
    private val bathsRegex = Regex("""(\d+(?:\.\d+)?)\s*(?:ba|bath|baths)\b""", RegexOption.IGNORE_CASE)
    private val sqftRegex = Regex("""([0-9]{1,2},?[0-9]{3})\s*(?:sq\.?\s*ft|sqft)\b""", RegexOption.IGNORE_CASE)

    // ========================================================================
    // 0. STRICT DIAMOND ACCOUNT GUARDRAIL
    // ========================================================================

    fun isAccountEligibleForMoney(
        account: FinancialAccountEntity,
        diamondOnlyMode: Boolean,
    ): Boolean {
        if (!account.includeInBudgetAndCash) return false
        if (diamondOnlyMode && !account.isDiamondAccount()) return false
        return true
    }

    fun evaluateDiamondScope(
        allAccounts: List<FinancialAccountEntity>,
        diamondOnlyMode: Boolean,
    ): DiamondVaultScopeSummary {
        val eligible = allAccounts.filter { isAccountEligibleForMoney(it, diamondOnlyMode) }
        val excluded = allAccounts.filterNot { isAccountEligibleForMoney(it, diamondOnlyMode) }

        fun cashOf(list: List<FinancialAccountEntity>): Double =
            list.filter {
                it.accountType in setOf("CHECKING", "HOUSE_HYSA", "EMERGENCY_SAVINGS")
            }.sumOf { it.currentBalance.coerceAtLeast(0.0) }

        val diamondHouseCash = eligible
            .filter { it.accountType == "HOUSE_HYSA" || it.includeInHouseFund }
            .sumOf { it.currentBalance.coerceAtLeast(0.0) }

        return DiamondVaultScopeSummary(
            diamondOnlyMode = diamondOnlyMode,
            eligibleAccounts = eligible,
            excludedAccounts = excluded,
            eligibleDiamondCashTotal = cashOf(eligible),
            eligibleDiamondHouseCash = diamondHouseCash,
            excludedNonDiamondCashTotal = cashOf(excluded),
        )
    }

    fun filterEligibleTransactions(
        transactions: List<BudgetTransactionEntity>,
        allAccounts: List<FinancialAccountEntity>,
        diamondOnlyMode: Boolean,
    ): List<BudgetTransactionEntity> {
        val accountsById = allAccounts.associateBy { it.id }
        val eligibleIds = allAccounts
            .filter { isAccountEligibleForMoney(it, diamondOnlyMode) }
            .map { it.id }
            .toSet()
        val diamondMasks = allAccounts
            .filter { isAccountEligibleForMoney(it, diamondOnlyMode) && it.maskLast4.length >= 3 }
            .map { it.maskLast4.uppercase(Locale.US) }

        return transactions.filter { tx ->
            if (tx.accountId.isNotBlank() && tx.accountId in accountsById) {
                tx.accountId in eligibleIds
            } else if (diamondOnlyMode &&
                (tx.sourceChannel == "GMAIL_RECEIPT" || tx.sourceChannel == "PIXEL_NOTIFICATION")
            ) {
                val combined = "${tx.title} ${tx.note} ${tx.merchantRaw}".uppercase(Locale.US)
                combined.contains("DIAMOND") || diamondMasks.any { combined.contains(it) }
            } else {
                true
            }
        }
    }

    // ========================================================================
    // 1. ZILLOW / REDFIN / REALTOR.COM / TRULIA SHARE-SHEET PARSER & GRADER
    // ========================================================================

    private val compactPriceRegex = Regex("""\$\s*(\d{2,4}(?:\.\d{1,2})?)\s*([kKmM])\b""")
    private val hoaForwardRegex = Regex("""\bhoa\b[^0-9$\n]{0,16}\$\s*([0-9]{1,4}(?:,[0-9]{3})*)""", RegexOption.IGNORE_CASE)
    private val hoaBackwardRegex = Regex("""\$\s*([0-9]{1,4}(?:,[0-9]{3})*)\s*(?:/\s*mo(?:nth)?|\bmonthly\b)?\s*\bhoa\b""", RegexOption.IGNORE_CASE)
    private val propTaxForwardRegex = Regex("""\b(?:property\s+)?tax(?:es)?\b[^0-9$\n]{0,18}\$\s*([0-9]{1,3}(?:,[0-9]{3})+|[0-9]{3,5})""", RegexOption.IGNORE_CASE)
    private val propTaxBackwardRegex = Regex("""\$\s*([0-9]{1,3}(?:,[0-9]{3})+|[0-9]{3,5})\s*(?:/\s*yr|\bannual\b)?\s*\b(?:property\s+)?tax(?:es)?\b""", RegexOption.IGNORE_CASE)

    fun parseSharedListingText(sharedText: String): ParsedSharedListingDraft {
        val clean = sharedText.trim()
        val url = urlRegex.find(clean)?.value.orEmpty().trimEnd('.', ',', ')', ']')

        // Prefer large full dollar amounts >= $25,000 first so HOA/tax tokens aren't mistaken for asking price
        val fullPriceCandidates = priceRegex.findAll(clean)
            .mapNotNull { it.groupValues.getOrNull(1)?.replace(",", "")?.toDoubleOrNull() }
            .filter { it >= 25_000.0 }
            .toList()

        val compactPrice = compactPriceRegex.find(clean)?.let { m ->
            val base = m.groupValues[1].toDoubleOrNull() ?: return@let null
            val mult = if (m.groupValues[2].equals("m", ignoreCase = true)) 1_000_000.0 else 1_000.0
            (base * mult).takeIf { it >= 25_000.0 }
        }
        val price = fullPriceCandidates.firstOrNull() ?: compactPrice

        val beds = bedsRegex.find(clean)?.groupValues?.getOrNull(1)?.toIntOrNull()
        val baths = bathsRegex.find(clean)?.groupValues?.getOrNull(1)?.toDoubleOrNull()
        val sqft = sqftRegex.find(clean)?.groupValues?.getOrNull(1)?.replace(",", "")?.toIntOrNull()

        val hoa = (hoaForwardRegex.find(clean) ?: hoaBackwardRegex.find(clean))
            ?.groupValues?.getOrNull(1)?.replace(",", "")?.toDoubleOrNull()
            ?.takeIf { it in 5.0..3_500.0 }

        val tax = (propTaxForwardRegex.find(clean) ?: propTaxBackwardRegex.find(clean))
            ?.groupValues?.getOrNull(1)?.replace(",", "")?.toDoubleOrNull()
            ?.takeIf { it in 300.0..40_000.0 }

        val lowerUrl = url.lowercase(Locale.US)
        val portal = when {
            lowerUrl.contains("zillow.com") -> "Zillow"
            lowerUrl.contains("redfin.com") -> "Redfin"
            lowerUrl.contains("realtor.com") -> "Realtor.com"
            lowerUrl.contains("trulia.com") -> "Trulia"
            lowerUrl.contains("homes.com") -> "Homes.com"
            url.isNotBlank() -> "Web Listing"
            else -> "Shared Listing"
        }

        var address = extractAddressFromListingUrl(url)
        if (address.isBlank()) {
            val firstLine = clean
                .replace(url, "")
                .lines()
                .map { it.trim() }
                .firstOrNull { it.isNotBlank() }
                .orEmpty()
                .replace(Regex("""^(Check out(?: this home)?(?:\s+on\s+\w+(?:\.com)?)?:?|See|Take a look at|Look at this home)\s*""", RegexOption.IGNORE_CASE), "")
                .substringBefore(" | ")
                .substringBefore(" - Zillow")
                .substringBefore(" - Redfin")
                .substringBefore(" - Realtor")
                .substringBefore(" - Trulia")
                .substringBefore(" | Zillow")
                .substringBefore(" | Redfin")
                .substringBefore(" | Realtor")
                .trim()
                .trim('-', ':', ',')
                .trim()
            address = firstLine.ifBlank { "Shared Home Listing" }
        }

        return ParsedSharedListingDraft(
            address = address.take(90),
            listingUrl = url,
            askingPrice = price,
            bedrooms = beds,
            bathrooms = baths,
            sqft = sqft,
            annualPropertyTax = tax,
            monthlyHoa = hoa,
            sourcePortal = portal,
        )
    }

    private fun extractAddressFromListingUrl(url: String): String {
        if (url.isBlank()) return ""
        return runCatching {
            val decoded = URLDecoder.decode(url, "UTF-8")
            // 1. Zillow: .../homedetails/142-Oak-Ridge-Dr-Boyertown-PA-19512/12345_zpid/
            val zillowMatch = Regex("""/homedetails/([^/?#]+)/""", RegexOption.IGNORE_CASE).find(decoded)
            if (zillowMatch != null) {
                return@runCatching zillowMatch.groupValues[1].replace("-", " ").trim()
            }
            // 2. Redfin: .../PA/Boyertown/142-Oak-Ridge-Dr-19512/home/12345
            val redfinMatch = Regex("""/([A-Z]{2})/([^/]+)/([^/]+)/home/""", RegexOption.IGNORE_CASE).find(decoded)
            if (redfinMatch != null) {
                val state = redfinMatch.groupValues[1].uppercase(Locale.US)
                val city = redfinMatch.groupValues[2].replace("-", " ")
                val streetZip = redfinMatch.groupValues[3].replace("-", " ")
                return@runCatching "$streetZip, $city, $state"
            }
            // 3. Realtor.com: .../realestateandhomes-detail/142-Oak-Ridge-Dr_Boyertown_PA_19512_M12345-67890
            val realtorMatch = Regex("""/realestateandhomes-detail/([^/?#]+)""", RegexOption.IGNORE_CASE).find(decoded)
            if (realtorMatch != null) {
                val segs = realtorMatch.groupValues[1]
                    .substringBefore("_M")
                    .split("_")
                    .map { it.replace("-", " ").trim() }
                    .filter { it.isNotBlank() }
                if (segs.size >= 3) {
                    val street = segs[0]
                    val city = segs[1]
                    val stateZip = segs.drop(2).joinToString(" ")
                    return@runCatching "$street, $city, $stateZip"
                } else if (segs.isNotEmpty()) {
                    return@runCatching segs.joinToString(", ")
                }
            }
            val streetSuffixes2 = setOf("rd", "dr", "st", "ln", "ct", "pl", "av", "wy", "cir", "ave")
            fun formatAddressSlug(slug: String): String =
                slug.split(" ").filter { it.isNotBlank() }.joinToString(" ") { tok ->
                    val low = tok.lowercase(Locale.US)
                    if (low.length == 2 && low.all { it.isLetter() } && low !in streetSuffixes2) {
                        low.uppercase(Locale.US)
                    } else {
                        low.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString() }
                    }
                }

            // 4. Trulia: .../p/pa/boyertown/142-oak-ridge-dr-boyertown-pa-19512--2012345678
            val truliaMatch = Regex("""/p/[a-z]{2}/[^/]+/([^/?#]+)""", RegexOption.IGNORE_CASE).find(decoded)
            if (truliaMatch != null) {
                val rawSlug = truliaMatch.groupValues[1].substringBefore("--").replace("-", " ").trim()
                if (rawSlug.isNotBlank()) {
                    return@runCatching formatAddressSlug(rawSlug)
                }
            }
            // 5. Homes.com: .../property/142-oak-ridge-dr-boyertown-pa/...
            val homesMatch = Regex("""/property/([^/?#]+)""", RegexOption.IGNORE_CASE).find(decoded)
            if (homesMatch != null) {
                val slug = homesMatch.groupValues[1].replace("-", " ").trim()
                if (slug.any { it.isDigit() }) {
                    return@runCatching formatAddressSlug(slug)
                }
            }
            ""
        }.getOrDefault("")
    }

    val tourInspectionCatalog: List<TourInspectionTemplateItem> = listOf(
        TourInspectionTemplateItem("roof", "Roof & Shingles", "Check age (<15 yrs), curling, flashing & gutters", 11_500.0),
        TourInspectionTemplateItem("hvac", "HVAC & Water Heater", "Check manufacture sticker dates & airflow", 7_500.0),
        TourInspectionTemplateItem("foundation", "Foundation & Basement Moisture", "Look for cracks, efflorescence, sump pump & dehumidifier", 6_500.0),
        TourInspectionTemplateItem("electrical", "Electrical Panel & Outlets", "200A panel, GFCI in kitchen/bath, no knob-and-tube", 3_800.0),
        TourInspectionTemplateItem("plumbing", "Plumbing & Water Pressure", "Run shower + sink together; check under sinks for leaks", 3_200.0),
        TourInspectionTemplateItem("windows", "Windows & Exterior Siding", "Check double-pane seals, fogging & wood rot", 6_000.0),
        TourInspectionTemplateItem("appliances", "Kitchen & Laundry Appliances", "Test range, fridge, dishwasher & dryer vent", 2_800.0),
        TourInspectionTemplateItem("drainage", "Yard Grading & Drainage", "Ground slopes away from house; no standing water", 2_500.0),
        TourInspectionTemplateItem("cell_signal", "5G Signal & Fiber Availability", "Check Pixel bars in basement/office & fiber hookup", 400.0),
        TourInspectionTemplateItem("street_noise", "Street Noise & Neighbors", "Listen with windows open; check parking & traffic", 0.0),
    )

    fun parseTourChecklist(csv: String): Map<String, TourCheckStatus> {
        if (csv.isBlank()) return emptyMap()
        return csv.split(",")
            .mapNotNull { token ->
                val parts = token.split(":")
                if (parts.size != 2) return@mapNotNull null
                val key = parts[0].trim()
                val status = runCatching { TourCheckStatus.valueOf(parts[1].trim()) }.getOrDefault(TourCheckStatus.UNCHECKED)
                if (key.isBlank() || status == TourCheckStatus.UNCHECKED) null else key to status
            }
            .toMap()
    }

    fun serializeTourChecklist(map: Map<String, TourCheckStatus>): String {
        return map.entries
            .filter { it.key.isNotBlank() && it.value != TourCheckStatus.UNCHECKED }
            .joinToString(",") { "${it.key}:${it.value.name}" }
    }

    fun parseTourPhotos(raw: String): List<String> =
        raw.lines().map { it.trim() }.filter { it.isNotBlank() }

    fun evaluateSavedProperties(
        properties: List<SavedPropertyEntity>,
        goal: HouseGoalEntity,
        diamondHouseCash: Double,
        effectiveGrossMonthlyIncome: Double,
        effectiveMonthlyDebts: Double,
        effectiveMonthlyHouseSavings: Double,
    ): List<PropertyAffordabilityEvaluation> {
        return properties.map { prop ->
            val repairCost = prop.estimatedRepairCost.coerceAtLeast(0.0)
            val tourMap = parseTourChecklist(prop.tourChecklistCsv)
            val passCount = tourMap.values.count { it == TourCheckStatus.PASS }
            val flagCount = tourMap.values.count { it == TourCheckStatus.NEEDS_REPAIR }
            val photos = parseTourPhotos(prop.tourPhotoUris)

            val downAmt = prop.askingPrice * (goal.downPaymentPercent / 100.0)
            val closeAmt = prop.askingPrice * (goal.closingCostPercent / 100.0)
            val cashNeeded = downAmt + closeAmt + goal.moveInReserveAmount + repairCost
            val gap = (cashNeeded - diamondHouseCash).coerceAtLeast(0.0)

            val timeline = HomeSavingsCalculator.projectSavingsTimeline(
                currentSaved = diamondHouseCash,
                totalTarget = cashNeeded,
                monthlyContribution = effectiveMonthlyHouseSavings.coerceAtLeast(50.0),
                annualApyPercent = goal.hysaApyPercent,
            )
            val readyLabel = if (gap <= 0.5) {
                "Cash Ready Now!"
            } else {
                YearMonth.now().plusMonths(timeline.monthsToGoal.toLong()).format(monthYearFmt)
            }

            val loanAmt = (prop.askingPrice - downAmt).coerceAtLeast(0.0)
            val rate = if (goal.loanTermYears == 15) goal.mortgageRate15Yr else goal.mortgageRate30Yr
            val pi = computeMonthlyPrincipalAndInterest(loanAmt, rate, goal.loanTermYears)
            val propTaxMonthly = if (prop.annualPropertyTax > 0.0) {
                prop.annualPropertyTax / 12.0
            } else {
                (prop.askingPrice * (goal.propertyTaxRatePercent / 100.0)) / 12.0
            }
            val insMonthly = goal.homeInsuranceAnnual / 12.0
            val pmiMonthly = if (goal.downPaymentPercent < 20.0) {
                (loanAmt * (goal.pmiRatePercent / 100.0)) / 12.0
            } else 0.0
            val pitiHoaPmi = pi + propTaxMonthly + insMonthly + pmiMonthly + prop.monthlyHoa
            val maintMonthly = (prop.askingPrice * 0.01) / 12.0
            val trueOwnership = pitiHoaPmi + maintMonthly
            val footprint = HomeMasteryV3Engine.computePropertyCommuteAndUtilities(prop)
            val allInLiving = trueOwnership + footprint.combinedMonthlyCommuteAndUtilities

            val grossMonthly = effectiveGrossMonthlyIncome.coerceAtLeast(1.0)
            val backEndDti = ((pitiHoaPmi + effectiveMonthlyDebts) / grossMonthly) * 100.0

            val repairSuffix = if (repairCost >= 500.0) {
                String.format(Locale.US, " (incl. $%,.0f tour repairs)", repairCost)
            } else ""

            val (grade, headline) = when {
                backEndDti <= 30.0 && gap <= 0.5 && flagCount <= 1 -> "A+" to "Ready Now in Diamond Cash & Well Under 36% DTI$repairSuffix"
                backEndDti <= 33.0 && timeline.monthsToGoal <= 18 && flagCount <= 2 -> "A" to "Strong Fit · Comfortable Payment & Fast Runway$repairSuffix"
                backEndDti <= 36.0 && timeline.monthsToGoal <= 36 -> "B" to "Solid Fit · Passes 28/36 Lender DTI Rule$repairSuffix"
                backEndDti <= 41.0 -> "C" to "Moderate Stretch · Above 36% DTI Target$repairSuffix"
                backEndDti <= 45.0 -> "D" to "Tight Budget Risk · High DTI or Repair/Cash Gap$repairSuffix"
                else -> "F" to "House-Poor Warning · Exceeds Safe Diamond Cash Flow$repairSuffix"
            }

            PropertyAffordabilityEvaluation(
                property = prop,
                letterGrade = grade,
                verdictHeadline = headline,
                cashToCloseNeeded = cashNeeded,
                diamondHouseCashAvailable = diamondHouseCash,
                diamondCashGap = gap,
                monthsUntilCashReady = if (gap <= 0.5) 0 else timeline.monthsToGoal,
                projectedReadyDateLabel = readyLabel,
                monthlyPitiPlusHoaAndPmi = pitiHoaPmi,
                monthlyMaintenanceReserve = maintMonthly,
                trueMonthlyHomeownerCost = trueOwnership,
                deltaVsCurrentRent = pitiHoaPmi - goal.currentMonthlyRent,
                backEndDtiPercent = backEndDti,
                estimatedRepairCost = repairCost,
                tourPassCount = passCount,
                tourFlagCount = flagCount,
                tourPhotoPaths = photos,
                heatingProfileLabel = footprint.heatingProfileLabel,
                monthlyUtilitiesEstimate = footprint.totalMonthlyUtilitiesEstimate,
                monthlyCommuteFuelCost = footprint.monthlyCommuteFuelCost,
                allInMonthlyWithCommuteAndUtilities = allInLiving,
            )
        }
    }

    // ========================================================================
    // 2. VISUAL BILL CALENDAR & SILENT SUBSCRIPTION PRICE-HIKE DETECTOR
    // ========================================================================

    fun buildBillCalendarAndPriceHikes(
        selectedMonthKey: String,
        recurringBills: List<RecurringBillEntity>,
        eligibleTransactions: List<BudgetTransactionEntity>,
        diamondCheckingBalance: Double,
        plannedMonthlyHouseContribution: Double,
        remainingCashToCloseGap: Double,
        today: LocalDate = LocalDate.now(),
    ): BillCalendarAndPriceHikeReport {
        val ym = runCatching { YearMonth.parse(selectedMonthKey) }.getOrDefault(YearMonth.from(today))
        val daysInMonth = ym.lengthOfMonth()
        // DayOfWeek.value: Mon=1..Sun=7 -> Sunday=0..Saturday=6
        val firstDow = ym.atDay(1).dayOfWeek.value % 7

        val monthTxs = eligibleTransactions.filter { it.monthKey == ym.toString() }
        val paydayDays = monthTxs
            .filter { it.type == "INCOME" }
            .mapNotNull { runCatching { LocalDate.parse(it.dateIso).dayOfMonth }.getOrNull() }
            .toSet()
        val houseSweepDays = monthTxs
            .filter { it.type == "HOUSE_DEPOSIT" }
            .mapNotNull { runCatching { LocalDate.parse(it.dateIso).dayOfMonth }.getOrNull() }
            .toSet() + setOf(1)

        val cells = (1..daysInMonth).map { day ->
            val matchingBills = recurringBills.filter { bill ->
                bill.dueDayOfMonth.coerceIn(1, daysInMonth) == day
            }
            BillCalendarDayCell(
                dayOfMonth = day,
                billTitles = matchingBills.map { it.title },
                billsTotal = matchingBills.sumOf { it.amount },
                hasPayday = day in paydayDays,
                hasHouseSweep = day in houseSweepDays && plannedMonthlyHouseContribution > 0.0,
            )
        }

        // Bills due in the next 14 days from today
        var upcoming14Total = 0.0
        for (bill in recurringBills) {
            val curYm = YearMonth.from(today)
            val thisMonthDue = curYm.atDay(bill.dueDayOfMonth.coerceIn(1, curYm.lengthOfMonth()))
            val nextDue = if (thisMonthDue.isBefore(today)) {
                val nYm = curYm.plusMonths(1)
                nYm.atDay(bill.dueDayOfMonth.coerceIn(1, nYm.lengthOfMonth()))
            } else {
                thisMonthDue
            }
            if (!nextDue.isAfter(today.plusDays(14))) {
                upcoming14Total += bill.amount
            }
        }

        // Silent Price-Hike Detector across months
        val hikes = detectSilentPriceHikes(
            eligibleTransactions = eligibleTransactions,
            plannedMonthlyContribution = plannedMonthlyHouseContribution,
            remainingGap = remainingCashToCloseGap,
        )

        return BillCalendarAndPriceHikeReport(
            monthKey = ym.toString(),
            daysInMonth = daysInMonth,
            firstDayOfWeekOffset = firstDow,
            dayCells = cells,
            billsDueNext14Days = upcoming14Total,
            diamondCheckingBalance = diamondCheckingBalance,
            checkingCushionAfterUpcomingBills = diamondCheckingBalance - upcoming14Total,
            priceHikeAlerts = hikes,
        )
    }

    private fun detectSilentPriceHikes(
        eligibleTransactions: List<BudgetTransactionEntity>,
        plannedMonthlyContribution: Double,
        remainingGap: Double,
    ): List<PriceHikeAlert> {
        val expenses = eligibleTransactions.filter { it.type == "EXPENSE" && it.amount >= 5.0 }
        val byMerchant = expenses.groupBy { it.title.trim().lowercase(Locale.US) }
        val alerts = mutableListOf<PriceHikeAlert>()

        val dailyHousePace = (plannedMonthlyContribution.coerceAtLeast(100.0)) / 30.4375

        for ((_, txs) in byMerchant) {
            val distinctMonths = txs.map { it.monthKey }.distinct().sorted()
            if (distinctMonths.size < 2) continue
            val latestMonth = distinctMonths.last()
            val latestTx = txs.filter { it.monthKey == latestMonth }.maxByOrNull { it.amount } ?: continue
            val priorTxs = txs.filter { it.monthKey != latestMonth }
            if (priorTxs.isEmpty()) continue
            val priorAvg = priorTxs.sumOf { it.amount } / priorTxs.size
            val diff = latestTx.amount - priorAvg
            // Flag recurring charges that crept up by >= $2.00 and >= 4%, but aren't wildly variable grocery runs (>65% jump)
            if (diff >= 2.0 && priorAvg > 0.0 && (diff / priorAvg) in 0.04..0.65) {
                val annualExtra = diff * 12.0
                val daysShaved = if (remainingGap > 0.0) {
                    ((annualExtra / dailyHousePace)).roundToInt().coerceAtLeast(1)
                } else 0
                alerts.add(
                    PriceHikeAlert(
                        merchantTitle = latestTx.title,
                        previousAvgAmount = priorAvg,
                        latestAmount = latestTx.amount,
                        monthlyIncrease = diff,
                        annualExtraCost = annualExtra,
                        daysShavedIfTrimmed = daysShaved,
                    )
                )
            }
        }
        return alerts.sortedByDescending { it.monthlyIncrease }.take(6)
    }

    // ========================================================================
    // 3. YNAB-STYLE DIAMOND PAYCHECK SPLITTER & UNSPENT ENVELOPE SWEEP
    // ========================================================================

    fun computePaycheckSplitAndRollover(
        goal: HouseGoalEntity,
        categories: List<BudgetCategoryEntity>,
        monthTransactions: List<BudgetTransactionEntity>,
    ): PaycheckSplitAndRolloverPlan {
        val monthIncomeTxs = monthTransactions.filter { it.type == "INCOME" }.sortedByDescending { it.dateIso }
        val latestPaycheck = monthIncomeTxs.firstOrNull()
        val paycheckAmt = latestPaycheck?.amount ?: (goal.monthlyNetTakeHome / 2.0).coerceAtLeast(500.0)
        val sourceLbl = latestPaycheck?.let { "${it.title} (${it.dateIso})" }
            ?: "Estimated Bi-Weekly Diamond Paycheck"

        val totalNeedsLimit = categories.filter { it.groupType == "NEED" || it.groupType == "DEBT" }
            .sumOf { it.monthlyLimit }
        val totalWantsLimit = categories.filter { it.groupType == "WANT" }
            .sumOf { it.monthlyLimit }
        val monthlyPlannedTotal = (totalNeedsLimit + totalWantsLimit + goal.plannedMonthlyContribution)
            .coerceAtLeast(1.0)

        val needsShare = paycheckAmt * (totalNeedsLimit / monthlyPlannedTotal)
        val houseShare = paycheckAmt * (goal.plannedMonthlyContribution / monthlyPlannedTotal)
        val wantsShare = (paycheckAmt - needsShare - houseShare).coerceAtLeast(0.0)

        // Unspent discretionary ("WANT") envelope room this month
        val spentByCat = monthTransactions
            .filter { it.type == "EXPENSE" }
            .groupBy { it.categoryId }
            .mapValues { (_, list) -> list.sumOf { it.amount } }

        val unspentPairs = categories
            .filter { it.groupType == "WANT" && it.monthlyLimit > 0.0 }
            .mapNotNull { cat ->
                val spent = spentByCat[cat.id] ?: 0.0
                val leftover = cat.monthlyLimit - spent
                if (leftover >= 10.0) cat.name to leftover else null
            }
            .sortedByDescending { it.second }

        return PaycheckSplitAndRolloverPlan(
            referencePaycheckAmount = paycheckAmt,
            paycheckSourceLabel = sourceLbl,
            billsAndNeedsAllocation = needsShare,
            discretionaryWantsAllocation = wantsShare,
            diamondHouseSweepAllocation = houseShare,
            unspentMonthDiscretionarySweepable = unspentPairs.sumOf { it.second },
            unspentCategoryBreakdown = unspentPairs,
        )
    }

    // ========================================================================
    // 4. FICO MORTGAGE-TIER OPTIMIZER & UNDERWRITING READINESS CHECKLIST
    // ========================================================================

    fun computeFicoAndUnderwritingReport(
        currentFicoScore: Int,
        goal: HouseGoalEntity,
        eligibleAccounts: List<FinancialAccountEntity>,
        checkedKeysCsv: String,
    ): FicoAndUnderwritingReport {
        val clampedFico = currentFicoScore.coerceIn(580, 850)
        val cards = eligibleAccounts.filter { it.accountType == "CREDIT_CARD" }
        val totalBal = cards.sumOf { it.currentBalance.coerceAtLeast(0.0) }
        val totalLim = cards.sumOf { it.creditLimitOrOriginalPrincipal.coerceAtLeast(0.0) }
        val utilPct = if (totalLim > 0.0) (totalBal / totalLim) * 100.0 else 0.0
        val targetTenPctBal = totalLim * 0.095
        val paydownNeeded = (totalBal - targetTenPctBal).coerceAtLeast(0.0)

        val highestUtilCard = cards
            .filter { it.creditLimitOrOriginalPrincipal > 0.0 }
            .maxByOrNull { it.currentBalance / it.creditLimitOrOriginalPrincipal }

        val cardNote = when {
            cards.isEmpty() || totalLim <= 0.0 ->
                "Keep credit card utilization under 10% for 60 days before lender pull for peak FICO 760+ pricing."
            paydownNeeded <= 1.0 ->
                "Utilization is ${String.format(Locale.US, "%.1f%%", utilPct)} (<10% elite tier) — optimal for FICO mortgage pricing!"
            highestUtilCard != null ->
                "Pay down ${highestUtilCard.accountName} by $${paydownNeeded.roundToInt()} to drop utilization under 10% (+15 to +35 FICO pts typical)."
            else ->
                "Pay down $${paydownNeeded.roundToInt()} across cards to reach <10% utilization."
        }

        // Conventional LLPA rate adjustments relative to 740-759 baseline rate
        val tiers = listOf(
            Triple("760+ Elite", 760, -0.18),
            Triple("740–759 Very Good", 740, 0.00),
            Triple("720–739 Good", 720, +0.18),
            Triple("700–719 Solid", 700, +0.38),
            Triple("680–699 Fair", 680, +0.62),
            Triple("660–679 Qualifying", 660, +0.98),
        )

        val baseRateAt740 = (if (goal.loanTermYears == 15) goal.mortgageRate15Yr else goal.mortgageRate30Yr)
        val currentBucketMin = when {
            clampedFico >= 760 -> 760
            clampedFico >= 740 -> 740
            clampedFico >= 720 -> 720
            clampedFico >= 700 -> 700
            clampedFico >= 680 -> 680
            else -> 660
        }

        val loanPrincipal = (goal.targetHomePrice * (1.0 - goal.downPaymentPercent / 100.0)).coerceAtLeast(0.0)
        val taxInsHoaPmi = ((goal.targetHomePrice * (goal.propertyTaxRatePercent / 100.0)) / 12.0) +
            (goal.homeInsuranceAnnual / 12.0) + goal.hoaMonthly +
            (if (goal.downPaymentPercent < 20.0) (loanPrincipal * (goal.pmiRatePercent / 100.0)) / 12.0 else 0.0)

        val totalMonths = goal.loanTermYears * 12
        val currentDelta = tiers.first { it.second == currentBucketMin }.third
        val currentApr = (baseRateAt740 + currentDelta).coerceAtLeast(2.0)
        val currentPi = computeMonthlyPrincipalAndInterest(loanPrincipal, currentApr, goal.loanTermYears)

        val rows = tiers.map { (label, minScore, delta) ->
            val apr = (baseRateAt740 + delta).coerceAtLeast(2.0)
            val pi = computeMonthlyPrincipalAndInterest(loanPrincipal, apr, goal.loanTermYears)
            val monthlyDiff = currentPi - pi
            FicoTierRateRow(
                tierLabel = label,
                minScore = minScore,
                estimatedAprPercent = apr,
                monthlyPiti = pi + taxInsHoaPmi,
                monthlySavingsVsCurrent = monthlyDiff,
                lifetimeInterestSavingsVsCurrent = monthlyDiff * totalMonths,
                isCurrentTier = minScore == currentBucketMin,
            )
        }

        val checkedSet = checkedKeysCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }.toSet()
        val checklistItems = listOf(
            UnderwritingChecklistItem(
                key = "seasoned_diamond_funds",
                title = "60-Day Seasoned Funds in Diamond Account",
                subtitle = "Down payment & closing cash sitting cleanly in Diamond Credit Union with no unverified cash deposits.",
                checked = "seasoned_diamond_funds" in checkedSet,
            ),
            UnderwritingChecklistItem(
                key = "no_new_credit_6mo",
                title = "Zero New Credit Inquiries (6 Months Out)",
                subtitle = "Freeze new credit cards, auto loans, or Buy-Now-Pay-Later lines before pre-approval.",
                checked = "no_new_credit_6mo" in checkedSet,
            ),
            UnderwritingChecklistItem(
                key = "two_months_statements",
                title = "2 Months Official Diamond Statements Ready",
                subtitle = "PDF statements for your Diamond checking & down-payment share accounts.",
                checked = "two_months_statements" in checkedSet,
            ),
            UnderwritingChecklistItem(
                key = "w2_tax_paystubs",
                title = "Last 2 Years W-2s / Tax Returns & 30-Day Paystubs",
                subtitle = "Standard Fannie/Freddie income verification packet.",
                checked = "w2_tax_paystubs" in checkedSet,
            ),
            UnderwritingChecklistItem(
                key = "card_util_under_10",
                title = "Credit Card Utilization Under 10%",
                subtitle = "Pay statement balances 3 days before statement close date to maximize FICO.",
                checked = "card_util_under_10" in checkedSet || (totalLim > 0.0 && utilPct < 10.0),
            ),
            UnderwritingChecklistItem(
                key = "lender_preapproval_quotes",
                title = "Compare 3 Lender Loan Estimates (Same 14-Day Window)",
                subtitle = "Compare Diamond Credit Union mortgage vs. local broker & online lender within one FICO shopping window.",
                checked = "lender_preapproval_quotes" in checkedSet,
            ),
        )

        return FicoAndUnderwritingReport(
            currentFicoScore = clampedFico,
            currentUtilizationPercent = utilPct,
            cardPaydownForUnder10PercentUtil = paydownNeeded,
            targetCardActionNote = cardNote,
            tierRows = rows,
            checklist = checklistItems,
            completedChecklistCount = checklistItems.count { it.checked },
        )
    }

    // ========================================================================
    // 5. "NEVER HOUSE-POOR" POST-CLOSING STRESS TEST & OPTIONAL CO-BUYER MODE
    // ========================================================================

    fun computePostClosingStressTest(
        goal: HouseGoalEntity,
        mortgageBreakdown: MortgageBreakdown,
        cashToClose: CashToCloseBreakdown,
        eligibleDiamondAccounts: List<FinancialAccountEntity>,
        categories: List<BudgetCategoryEntity>,
        coBuyerEnabled: Boolean,
        coBuyerMonthlyNetIncome: Double,
        coBuyerMonthlyDebts: Double,
        coBuyerMonthlyHouseContribution: Double,
    ): PostClosingStressTestReport {
        val extraNet = if (coBuyerEnabled) coBuyerMonthlyNetIncome.coerceAtLeast(0.0) else 0.0
        val extraDebt = if (coBuyerEnabled) coBuyerMonthlyDebts.coerceAtLeast(0.0) else 0.0
        val extraContrib = if (coBuyerEnabled) coBuyerMonthlyHouseContribution.coerceAtLeast(0.0) else 0.0

        val effectiveNet = goal.monthlyNetTakeHome + extraNet
        val effectiveDebts = goal.existingMonthlyDebts + extraDebt
        val effectiveHouseContrib = goal.plannedMonthlyContribution + extraContrib

        val pitiHoaPmi = mortgageBreakdown.totalMonthlyPayment
        val onePctMaint = (goal.targetHomePrice * 0.01) / 12.0
        val utilityJump = 165.0
        val allInHousing = pitiHoaPmi + onePctMaint + utilityJump

        // Non-rent essential needs (groceries, transport, current utilities, debt)
        val nonRentNeeds = categories
            .filter { (it.groupType == "NEED" || it.groupType == "DEBT") && it.id != "cat_rent" }
            .sumOf { it.monthlyLimit } + extraDebt

        val normalSurplus = effectiveNet - allInHousing - nonRentNeeds
        val toughMonthSurplus = (effectiveNet * 0.80) - allInHousing - nonRentNeeds

        // Post-closing Diamond reserve cash = Total Diamond Liquid Cash + Move-In Reserve kept - Cash Spent at Closing
        val totalDiamondLiquid = eligibleDiamondAccounts
            .filter { it.accountType in setOf("CHECKING", "HOUSE_HYSA", "EMERGENCY_SAVINGS") }
            .sumOf { it.currentBalance.coerceAtLeast(0.0) }
        val diamondEmergencyAndChecking = eligibleDiamondAccounts
            .filter { it.accountType == "CHECKING" || (it.accountType == "EMERGENCY_SAVINGS" && !it.includeInHouseFund) }
            .sumOf { it.currentBalance.coerceAtLeast(0.0) }

        val postClosingReserve = max(
            diamondEmergencyAndChecking + goal.moveInReserveAmount,
            (totalDiamondLiquid - cashToClose.downPaymentDollars - cashToClose.closingCostsDollars).coerceAtLeast(0.0)
        )
        val monthlyCoreBurn = (allInHousing + nonRentNeeds).coerceAtLeast(1.0)
        val postClosingMonths = postClosingReserve / monthlyCoreBurn

        val isRisk = normalSurplus < 400.0 || postClosingMonths < 2.0
        val verdict = when {
            toughMonthSurplus >= 0.0 && postClosingMonths >= 3.0 ->
                "Bulletproof — Positive cash flow even on a -20% income month with ${String.format(Locale.US, "%.1f", postClosingMonths)} mo Diamond reserve!"
            normalSurplus >= 700.0 && postClosingMonths >= 2.5 ->
                "Healthy Cushion — ${String.format(Locale.US, "$%,.0f/mo", normalSurplus)} left after PITI, 1% maintenance & non-rent essentials."
            normalSurplus >= 250.0 ->
                "Tight Cushion — Build extra Diamond emergency reserve so repairs don't squeeze monthly cash flow."
            else ->
                "House-Poor Alert — All-in ownership + maintenance exceeds safe Diamond monthly cash flow."
        }

        return PostClosingStressTestReport(
            coBuyerEnabled = coBuyerEnabled,
            effectiveMonthlyNetIncome = effectiveNet,
            effectiveMonthlyDebts = effectiveDebts,
            effectiveMonthlyHouseContribution = effectiveHouseContrib,
            monthlyPitiHoaPmi = pitiHoaPmi,
            monthlyOnePercentMaintenanceReserve = onePctMaint,
            estimatedUtilityIncreaseVsRent = utilityJump,
            allInMonthlyHousingCost = allInHousing,
            normalMonthSurplusAfterHousingAndNeeds = normalSurplus,
            toughMonthMinus20PctIncomeSurplus = toughMonthSurplus,
            postClosingDiamondReserveCash = postClosingReserve,
            postClosingEmergencyMonthsCovered = postClosingMonths,
            stressVerdictLabel = verdict,
            isHousePoorRisk = isRisk,
        )
    }

    private fun computeMonthlyPrincipalAndInterest(
        principal: Double,
        annualRatePercent: Double,
        termYears: Int,
    ): Double {
        if (principal <= 0.0) return 0.0
        val n = (termYears * 12).coerceAtLeast(1)
        val r = (annualRatePercent / 100.0) / 12.0
        if (r <= 0.000001) return principal / n
        val factor = (1.0 + r).pow(n.toDouble())
        return principal * (r * factor) / (factor - 1.0)
    }
}
