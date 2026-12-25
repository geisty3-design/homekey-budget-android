package com.geist.homekey.domain

import com.geist.homekey.data.BudgetCategoryEntity
import com.geist.homekey.data.BudgetTransactionEntity
import com.geist.homekey.data.HouseGoalEntity
import com.geist.homekey.data.RecurringBillEntity
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.roundToLong

// ============================================================================
// 1. "CAN I BUY THIS?" REAL-TIME PURCHASE GUARDRAIL & 72-HR COOLING-OFF VAULT
// ============================================================================

enum class PurchaseSafetyLevel {
    SAFE_GREEN,
    CAUTION_AMBER,
    HOLD_RED,
}

data class PurchaseImpactEvaluation(
    val candidateAmount: Double,
    val level: PurchaseSafetyLevel,
    val badgeTitle: String,
    val reasonSummary: String,
    val current30DayLowestBalance: Double,
    val new30DayLowestBalanceAfterPurchase: Double,
    val lowestBalanceDateLabel: String,
    val remainingSafeToSpendAfterPurchase: Double,
    val houseTimelineDaysAdded: Int,
    val fiveYearCompoundedHomeCost: Double,
)

data class CoolingOffImpulseItem(
    val id: String,
    val title: String,
    val amount: Double,
    val createdAtEpochMs: Long,
    val status: String = "COOLING", // COOLING | SKIPPED_FOR_HOME | BOUGHT
) {
    fun hoursRemaining72h(nowEpochMs: Long = System.currentTimeMillis()): Int {
        val elapsedHours = ((nowEpochMs - createdAtEpochMs).coerceAtLeast(0L) / 3_600_000L).toInt()
        return (72 - elapsedHours).coerceAtLeast(0)
    }
}

data class CoolingOffVaultSummary(
    val allItems: List<CoolingOffImpulseItem>,
    val activeCoolingItems: List<CoolingOffImpulseItem>,
    val skippedForHomeCount: Int,
    val totalDollarsSavedBySkipping: Double,
    val daysShavedBySkippedPurchases: Int,
)

// ============================================================================
// 2. REAL-LIFE "AFTER YOU GET THE KEYS" HOMEOWNER BUDGET PREVIEW
// ============================================================================

data class RealCategoryAverageRow(
    val categoryName: String,
    val realMonthlyAverage: Double,
)

data class AfterKeysHomeownerBudgetReport(
    val hasRealSpendingHistory: Boolean,
    val monthsOfRealHistoryAnalyzed: Int,
    val effectiveMonthlyTakeHome: Double,
    val takeHomeSourceLabel: String,
    val currentRentReplaced: Double,
    val targetMonthlyPitiHoaPmi: Double,
    val monthlyOnePercentMaintenanceReserve: Double,
    val estimatedHomeUtilityJumpVsRent: Double,
    val totalProjectedHomeHousingCost: Double,
    val realAvgMonthlyNonRentLifestyleSpend: Double,
    val topRealLifestyleCategories: List<RealCategoryAverageRow>,
    val totalProjectedHomeownerMonthlyOutflow: Double,
    val projectedMonthlyHomeownerSurplus: Double,
    val statusTier: String, // COMFORTABLE | TIGHT | DEFICIT | AWAITING_DATA
    val verdictSummary: String,
)

// ============================================================================
// 3. PA COUNTY & SCHOOL-DISTRICT TRANSFER-TAX, TITLE-TABLE & ESCROW ENGINE
// ============================================================================

data class PaLocalityClosingProfile(
    val key: String,
    val displayName: String,
    val subtitle: String,
    val buyerTransferTaxPercent: Double,
    val typicalEffectivePropertyTaxPercent: Double,
)

data class PaClosingLineItem(
    val label: String,
    val note: String,
    val amount: Double,
)

data class PaCountyClosingBreakdownReport(
    val selectedProfile: PaLocalityClosingProfile,
    val effectiveBuyerTransferTaxPercent: Double,
    val homePrice: Double,
    val downPaymentPercent: Double,
    val downPaymentDollars: Double,
    val buyerRealtyTransferTaxDollars: Double,
    val paStatutoryTitleInsuranceDollars: Double,
    val countyRecordingAndSettlementDollars: Double,
    val lenderOriginationAndUnderwritingDollars: Double,
    val upfrontInspectionsRadonAppraisalDollars: Double,
    val initialTaxInsuranceInterestPrepaidsDollars: Double,
    val totalPaClosingCostsAndPrepaids: Double,
    val moveInReserveDollars: Double,
    val totalAllInPaCashToClose: Double,
    val verifiedDiamondHomeCash: Double,
    val remainingPaCashGap: Double,
    val lineItems: List<PaClosingLineItem>,
)

// ============================================================================
// 4. SUBSCRIPTION & RECURRING-BURN COMMAND CENTER ("SWAP FOR HOUSE KEYS")
// ============================================================================

data class RecurringCommandItem(
    val key: String,
    val title: String,
    val monthlyAmount: Double,
    val annualAmount: Double,
    val dueDayOfMonth: Int,
    val daysUntilNextRenewal: Int,
    val sourceBadge: String, // Saved Bill | Auto-Detected
    val hasPriceCreepAlert: Boolean,
    val priceCreepMonthlyDelta: Double,
    val isTrimSelected: Boolean,
)

data class SubscriptionCommandCenterReport(
    val items: List<RecurringCommandItem>,
    val upcoming7DayRenewals: List<RecurringCommandItem>,
    val totalMonthlyRecurringBurn: Double,
    val totalAnnualRecurringBurn: Double,
    val selectedTrimCount: Int,
    val selectedMonthlyTrimSavings: Double,
    val selectedAnnualTrimSavings: Double,
    val monthsShavedOffHouseTimeline: Int,
    val daysShavedOffHouseTimeline: Int,
    val fiveYearCompoundedHomeGain: Double,
)

// ============================================================================
// 5. 30-DAY DAILY BALANCE HEAT-MAP CALENDAR & BILL DUE-DATE BALANCER
// ============================================================================

enum class DayCushionHeatTier {
    HEALTHY_GREEN,
    WATCH_AMBER,
    DANGER_RED,
}

data class HeatMapForecastCell(
    val dayOffset: Int,
    val dateIso: String,
    val shortDateLabel: String,
    val dayOfMonthNumber: Int,
    val projectedBalance: Double,
    val inflowDollars: Double,
    val outflowDollars: Double,
    val eventsSummary: List<String>,
    val heatTier: DayCushionHeatTier,
)

data class HeatMapAndBillBalancerReport(
    val hasLinkedChecking: Boolean,
    val cells: List<HeatMapForecastCell>,
    val greenDayCount: Int,
    val amberDayCount: Int,
    val redDayCount: Int,
    val firstHalfBillsDollars: Double,  // Days 1..15
    val secondHalfBillsDollars: Double, // Days 16..31
    val heavierHalfLabel: String,
    val halfMonthImbalanceDollars: Double,
    val isClusteredImbalance: Boolean,
    val suggestedBillsToMove: List<String>,
    val balancerRecommendation: String,
)

object FlagshipV40Engine {

    val paLocalityCatalog: List<PaLocalityClosingProfile> = listOf(
        PaLocalityClosingProfile(
            key = "MONTGOMERY_BERKS_STD",
            displayName = "Montgomery & Berks Standard",
            subtitle = "Boyertown, Royersford, Pottstown, Collegeville, Exeter (1.0% buyer transfer tax)",
            buyerTransferTaxPercent = 1.00,
            typicalEffectivePropertyTaxPercent = 1.58,
        ),
        PaLocalityClosingProfile(
            key = "CHESTER_STD",
            displayName = "Chester County Standard",
            subtitle = "Phoenixville, Spring City, Downingtown, West Chester (1.0% buyer transfer tax)",
            buyerTransferTaxPercent = 1.00,
            typicalEffectivePropertyTaxPercent = 1.36,
        ),
        PaLocalityClosingProfile(
            key = "BUCKS_LEHIGH_STD",
            displayName = "Bucks & Lehigh Valley",
            subtitle = "Quakertown, Doylestown, Macungie, Allentown suburbs (1.0% buyer transfer tax)",
            buyerTransferTaxPercent = 1.00,
            typicalEffectivePropertyTaxPercent = 1.50,
        ),
        PaLocalityClosingProfile(
            key = "HOME_RULE_15",
            displayName = "PA Home-Rule Township (1.5%)",
            subtitle = "Higher local transfer-tax municipalities (e.g. Upper Darby / Radnor 1.5% buyer share)",
            buyerTransferTaxPercent = 1.50,
            typicalEffectivePropertyTaxPercent = 1.72,
        ),
        PaLocalityClosingProfile(
            key = "READING_CITY",
            displayName = "City of Reading (2.5%)",
            subtitle = "Reading Home-Rule 5% total / 2.5% typical buyer share transfer tax",
            buyerTransferTaxPercent = 2.50,
            typicalEffectivePropertyTaxPercent = 2.15,
        ),
        PaLocalityClosingProfile(
            key = "PHILA_CITY",
            displayName = "Philadelphia City (2.14%)",
            subtitle = "Philadelphia 4.278% total / ~2.139% typical 50-50 buyer share",
            buyerTransferTaxPercent = 2.139,
            typicalEffectivePropertyTaxPercent = 1.10,
        ),
        PaLocalityClosingProfile(
            key = "CUSTOM",
            displayName = "Custom PA Locality %",
            subtitle = "Enter your exact township/borough buyer transfer tax %",
            buyerTransferTaxPercent = 1.00,
            typicalEffectivePropertyTaxPercent = 1.45,
        ),
    )

    // ========================================================================
    // 1. "CAN I BUY THIS?" PURCHASE GUARDRAIL & 72-HR COOLING-OFF VAULT
    // ========================================================================

    fun evaluatePurchaseGuardrail(
        candidateAmount: Double,
        thirtyDayForecast: ThirtyDayCashForecastReport,
        monthlySafeToSpendRemaining: Double,
        spendableUnallocatedDiamondCash: Double,
        goal: HouseGoalEntity,
    ): PurchaseImpactEvaluation {
        val amt = candidateAmount.coerceAtLeast(0.0)
        val lowNow = thirtyDayForecast.lowestProjectedBalance
        val lowAfter = roundToCents(lowNow - amt)
        val safeLeftAfter = roundToCents(monthlySafeToSpendRemaining - amt)
        val dailyHouseSaveRate = (goal.plannedMonthlyContribution.coerceAtLeast(100.0)) / 30.4375
        val daysDelayed = if (amt > 0.0) (amt / dailyHouseSaveRate).roundToInt() else 0
        val fiveYrCost = roundToCents(amt * (1.0 + (goal.hysaApyPercent.coerceAtLeast(0.0) / 100.0)).pow(5.0))

        val (level, badge, reason) = when {
            !thirtyDayForecast.hasLinkedChecking -> Triple(
                PurchaseSafetyLevel.CAUTION_AMBER,
                "Link Diamond Checking First",
                "Connect Diamond Checking to verify your 30-day bill cushion before spending.",
            )
            amt <= 0.0 -> Triple(
                PurchaseSafetyLevel.SAFE_GREEN,
                "Enter Price Above",
                "Type any purchase price to test against your real 30-day Diamond Checking low & Home Goal.",
            )
            lowAfter < 0.0 -> Triple(
                PurchaseSafetyLevel.HOLD_RED,
                "Hold · Overdraft Risk",
                String.format(
                    Locale.US,
                    "Drops your 30-day projected Checking balance to -$%,.0f on %s after upcoming bills.",
                    -lowAfter,
                    thirtyDayForecast.lowestBalanceShortLabel,
                ),
            )
            lowAfter < 250.0 -> Triple(
                PurchaseSafetyLevel.HOLD_RED,
                "Hold · Breaks $250 Cushion",
                String.format(
                    Locale.US,
                    "Pushes your 30-day Checking low to $%,.0f on %s (below your $250 safety buffer). Park for 72 hrs!",
                    lowAfter,
                    thirtyDayForecast.lowestBalanceShortLabel,
                ),
            )
            amt > spendableUnallocatedDiamondCash + 0.01 || safeLeftAfter < 0.0 -> Triple(
                PurchaseSafetyLevel.CAUTION_AMBER,
                "Caution · Over Monthly Safe Room",
                String.format(
                    Locale.US,
                    "30-day Checking stays at $%,.0f+, but exceeds your remaining monthly Safe-to-Spend by $%,.0f (+%d days to Home Goal).",
                    lowAfter,
                    abs(min(safeLeftAfter, spendableUnallocatedDiamondCash - amt)),
                    daysDelayed,
                ),
            )
            else -> Triple(
                PurchaseSafetyLevel.SAFE_GREEN,
                "Safe to Buy · Guardrails Clear",
                String.format(
                    Locale.US,
                    "30-day Checking low stays healthy at $%,.0f (%s) with $%,.0f left in monthly Safe-to-Spend.",
                    lowAfter,
                    thirtyDayForecast.lowestBalanceShortLabel,
                    safeLeftAfter,
                ),
            )
        }

        return PurchaseImpactEvaluation(
            candidateAmount = roundToCents(amt),
            level = level,
            badgeTitle = badge,
            reasonSummary = reason,
            current30DayLowestBalance = lowNow,
            new30DayLowestBalanceAfterPurchase = lowAfter,
            lowestBalanceDateLabel = thirtyDayForecast.lowestBalanceShortLabel,
            remainingSafeToSpendAfterPurchase = safeLeftAfter,
            houseTimelineDaysAdded = daysDelayed,
            fiveYearCompoundedHomeCost = fiveYrCost,
        )
    }

    fun parseCoolingOffItems(rawJson: String?): List<CoolingOffImpulseItem> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(rawJson)
            val out = mutableListOf<CoolingOffImpulseItem>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("id").trim()
                val title = o.optString("title").trim()
                val amt = o.optDouble("amount", 0.0)
                if (id.isBlank() || title.isBlank() || amt <= 0.0) continue
                out.add(
                    CoolingOffImpulseItem(
                        id = id,
                        title = title,
                        amount = roundToCents(amt),
                        createdAtEpochMs = o.optLong("createdAtEpochMs", System.currentTimeMillis()),
                        status = o.optString("status", "COOLING"),
                    )
                )
            }
            out
        }.getOrDefault(emptyList())
    }

    fun serializeCoolingOffItems(items: List<CoolingOffImpulseItem>): String {
        val arr = JSONArray()
        for (item in items) {
            arr.put(
                JSONObject()
                    .put("id", item.id)
                    .put("title", item.title)
                    .put("amount", roundToCents(item.amount))
                    .put("createdAtEpochMs", item.createdAtEpochMs)
                    .put("status", item.status)
            )
        }
        return arr.toString()
    }

    fun summarizeCoolingOffVault(
        items: List<CoolingOffImpulseItem>,
        plannedMonthlyHouseContribution: Double,
    ): CoolingOffVaultSummary {
        val cooling = items.filter { it.status == "COOLING" }.sortedByDescending { it.createdAtEpochMs }
        val skipped = items.filter { it.status == "SKIPPED_FOR_HOME" }
        val savedTotal = roundToCents(skipped.sumOf { it.amount })
        val dailyRate = (plannedMonthlyHouseContribution.coerceAtLeast(100.0)) / 30.4375
        val daysShaved = if (savedTotal > 0.0) (savedTotal / dailyRate).roundToInt() else 0

        return CoolingOffVaultSummary(
            allItems = items,
            activeCoolingItems = cooling,
            skippedForHomeCount = skipped.size,
            totalDollarsSavedBySkipping = savedTotal,
            daysShavedBySkippedPurchases = daysShaved,
        )
    }

    // ========================================================================
    // 2. REAL-LIFE "AFTER YOU GET THE KEYS" HOMEOWNER BUDGET PREVIEW
    // ========================================================================

    fun evaluateRealLifeAfterKeysBudget(
        goal: HouseGoalEntity,
        mortgageBreakdown: MortgageBreakdown,
        allEligibleTransactions: List<BudgetTransactionEntity>,
        categories: List<BudgetCategoryEntity>,
    ): AfterKeysHomeownerBudgetReport {
        val catMap = categories.associateBy { it.id }

        fun isRentTx(tx: BudgetTransactionEntity): Boolean {
            if (tx.categoryId == "cat_rent") return true
            val low = tx.title.lowercase(Locale.US)
            return low == "rent" || low.contains("apartment rent") || low.contains("monthly rent")
        }

        val nonRentExpenses = allEligibleTransactions.filter {
            it.type == "EXPENSE" && it.amount > 0.0 && !isRentTx(it)
        }
        val distinctExpenseMonths = nonRentExpenses.map { it.monthKey }.distinct()
        val monthsCount = distinctExpenseMonths.size

        // Real average monthly net income from actual INCOME transactions if present
        val realIncomes = allEligibleTransactions.filter { it.type == "INCOME" && it.amount > 0.0 }
        val incomeMonths = realIncomes.map { it.monthKey }.distinct().size
        val (effectiveTakeHome, takeHomeSource) = if (incomeMonths >= 1) {
            roundToCents(realIncomes.sumOf { it.amount } / incomeMonths.toDouble()) to
                "Real Diamond deposits ($incomeMonths mo avg)"
        } else {
            roundToCents(goal.monthlyNetTakeHome) to "Goal take-home setting"
        }

        val piti = roundToCents(mortgageBreakdown.totalMonthlyPayment)
        val onePctMaint = roundToCents((mortgageBreakdown.homePrice * 0.01) / 12.0)
        val utilJump = 145.0 // Typical single-family PA water/sewer/trash + heating jump vs apartment
        val allInHousing = roundToCents(piti + onePctMaint + utilJump)

        if (monthsCount == 0) {
            return AfterKeysHomeownerBudgetReport(
                hasRealSpendingHistory = false,
                monthsOfRealHistoryAnalyzed = 0,
                effectiveMonthlyTakeHome = effectiveTakeHome,
                takeHomeSourceLabel = takeHomeSource,
                currentRentReplaced = goal.currentMonthlyRent,
                targetMonthlyPitiHoaPmi = piti,
                monthlyOnePercentMaintenanceReserve = onePctMaint,
                estimatedHomeUtilityJumpVsRent = utilJump,
                totalProjectedHomeHousingCost = allInHousing,
                realAvgMonthlyNonRentLifestyleSpend = 0.0,
                topRealLifestyleCategories = emptyList(),
                totalProjectedHomeownerMonthlyOutflow = allInHousing,
                projectedMonthlyHomeownerSurplus = roundToCents(effectiveTakeHome - allInHousing),
                statusTier = "AWAITING_DATA",
                verdictSummary = "No artificial spending guessed — sync or log Diamond expenses to preview your real post-closing lifestyle surplus.",
            )
        }

        val realAvgLifestyle = roundToCents(nonRentExpenses.sumOf { it.amount } / monthsCount.toDouble())
        val topCategories = nonRentExpenses
            .groupBy { catMap[it.categoryId]?.name ?: "Everyday Spending" }
            .map { (name, list) ->
                RealCategoryAverageRow(
                    categoryName = name,
                    realMonthlyAverage = roundToCents(list.sumOf { it.amount } / monthsCount.toDouble()),
                )
            }
            .sortedByDescending { it.realMonthlyAverage }
            .take(5)

        val totalOutflow = roundToCents(allInHousing + realAvgLifestyle)
        val surplus = roundToCents(effectiveTakeHome - totalOutflow)

        val (tier, summary) = when {
            surplus >= 600.0 -> "COMFORTABLE" to String.format(
                Locale.US,
                "Comfortable Homeowner Fit: Even with your real $%,.0f/mo Diamond lifestyle + PITI + 1%% repair reserve, you keep +$%,.0f/mo leftover!",
                realAvgLifestyle,
                surplus,
            )
            surplus >= 150.0 -> "TIGHT" to String.format(
                Locale.US,
                "Manageable but Tight: +$%,.0f/mo leftover after your real $%,.0f/mo Diamond spending + full homeowner costs.",
                surplus,
                realAvgLifestyle,
            )
            else -> "DEFICIT" to String.format(
                Locale.US,
                "House-Poor Warning: Your real $%,.0f/mo non-rent spending + $%,.0f/mo homeowner costs exceeds take-home by $%,.0f/mo.",
                realAvgLifestyle,
                allInHousing,
                abs(surplus),
            )
        }

        return AfterKeysHomeownerBudgetReport(
            hasRealSpendingHistory = true,
            monthsOfRealHistoryAnalyzed = monthsCount,
            effectiveMonthlyTakeHome = effectiveTakeHome,
            takeHomeSourceLabel = takeHomeSource,
            currentRentReplaced = goal.currentMonthlyRent,
            targetMonthlyPitiHoaPmi = piti,
            monthlyOnePercentMaintenanceReserve = onePctMaint,
            estimatedHomeUtilityJumpVsRent = utilJump,
            totalProjectedHomeHousingCost = allInHousing,
            realAvgMonthlyNonRentLifestyleSpend = realAvgLifestyle,
            topRealLifestyleCategories = topCategories,
            totalProjectedHomeownerMonthlyOutflow = totalOutflow,
            projectedMonthlyHomeownerSurplus = surplus,
            statusTier = tier,
            verdictSummary = summary,
        )
    }

    // ========================================================================
    // 3. PA COUNTY & SCHOOL-DISTRICT TRANSFER-TAX, STATUTORY TITLE & ESCROW
    // ========================================================================

    fun estimatePaStatutoryTitleInsurance(homePrice: Double): Double {
        val p = homePrice.coerceAtLeast(50_000.0)
        // Tiered PA TIRBOP all-inclusive Owner + Lender Simultaneous Issue approximation + standard PA 100/300/900 endorsements
        val tier1 = min(p, 100_000.0) * 0.00575
        val tier2 = (min(p, 500_000.0) - 100_000.0).coerceAtLeast(0.0) * 0.00465
        val tier3 = (p - 500_000.0).coerceAtLeast(0.0) * 0.00360
        val paEndorsementsAndBinder = 325.0
        return roundToCents(tier1 + tier2 + tier3 + paEndorsementsAndBinder)
    }

    fun evaluatePaCountyClosingBreakdown(
        profileKey: String?,
        customBuyerTransferTaxPercent: Double,
        homePrice: Double,
        downPaymentPercent: Double,
        annualInterestRatePercent: Double,
        goal: HouseGoalEntity,
        verifiedDiamondHomeCash: Double,
    ): PaCountyClosingBreakdownReport {
        val profile = paLocalityCatalog.firstOrNull { it.key == profileKey }
            ?: paLocalityCatalog.first()
        val buyerTransferPct = if (profile.key == "CUSTOM") {
            customBuyerTransferTaxPercent.coerceIn(0.0, 6.0)
        } else {
            profile.buyerTransferTaxPercent
        }

        val price = homePrice.coerceAtLeast(50_000.0)
        val downPct = downPaymentPercent.coerceIn(0.0, 95.0)
        val downDollars = roundToCents(price * (downPct / 100.0))
        val loanAmt = (price - downDollars).coerceAtLeast(0.0)

        val transferTaxDollars = roundToCents(price * (buyerTransferPct / 100.0))
        val titleInsDollars = estimatePaStatutoryTitleInsurance(price)
        val recordingAndSettlement = 485.0
        val lenderUnderwritingFees = 1_295.0
        val inspectionsRadonAppraisal = 1_250.0

        // PA Lender Escrow Prepaids: 12 mos Homeowners Insurance + 4 mos Property Tax cushion + 15 days per-diem interest
        val effectivePropTaxPct = if (goal.propertyTaxRatePercent > 0.2) {
            goal.propertyTaxRatePercent
        } else {
            profile.typicalEffectivePropertyTaxPercent
        }
        val fourMonthsPropTaxEscrow = (price * (effectivePropTaxPct / 100.0)) * (4.0 / 12.0)
        val oneYearHomeownersIns = goal.homeInsuranceAnnual.coerceAtLeast(900.0)
        val fifteenDaysPrepaidInterest = (loanAmt * (annualInterestRatePercent.coerceAtLeast(0.0) / 100.0) / 365.0) * 15.0
        val prepaidsTotal = roundToCents(fourMonthsPropTaxEscrow + oneYearHomeownersIns + fifteenDaysPrepaidInterest)

        val totalClosingAndPrepaids = roundToCents(
            transferTaxDollars + titleInsDollars + recordingAndSettlement +
                lenderUnderwritingFees + inspectionsRadonAppraisal + prepaidsTotal
        )
        val reserve = roundToCents(goal.moveInReserveAmount.coerceAtLeast(0.0))
        val allInCashNeeded = roundToCents(downDollars + totalClosingAndPrepaids + reserve)
        val gap = roundToCents((allInCashNeeded - verifiedDiamondHomeCash).coerceAtLeast(0.0))

        val lines = listOf(
            PaClosingLineItem(
                label = String.format(Locale.US, "PA Realty Transfer Tax (%.2f%% Buyer Share)", buyerTransferPct),
                note = profile.displayName,
                amount = transferTaxDollars,
            ),
            PaClosingLineItem(
                label = "PA Statutory Owner + Lender Title Insurance",
                note = "PA TIRBOP all-inclusive table + endorsements",
                amount = titleInsDollars,
            ),
            PaClosingLineItem(
                label = "PA County Deed/Mortgage Recording & Settlement",
                note = "County Recorder of Deeds + notary/wire fee",
                amount = recordingAndSettlement,
            ),
            PaClosingLineItem(
                label = "Lender Origination, Underwriting & Credit",
                note = "Section A + B lender processing estimate",
                amount = lenderUnderwritingFees,
            ),
            PaClosingLineItem(
                label = "Home, PA Radon, Sewer Inspection & Appraisal",
                note = "Paid during inspection/underwriting window",
                amount = inspectionsRadonAppraisal,
            ),
            PaClosingLineItem(
                label = "Escrow Prepaids (1-Yr Ins + 4-Mo PA Tax + 15d Int)",
                note = "Seeds your initial tax & insurance escrow account",
                amount = prepaidsTotal,
            ),
        )

        return PaCountyClosingBreakdownReport(
            selectedProfile = profile,
            effectiveBuyerTransferTaxPercent = buyerTransferPct,
            homePrice = price,
            downPaymentPercent = downPct,
            downPaymentDollars = downDollars,
            buyerRealtyTransferTaxDollars = transferTaxDollars,
            paStatutoryTitleInsuranceDollars = titleInsDollars,
            countyRecordingAndSettlementDollars = recordingAndSettlement,
            lenderOriginationAndUnderwritingDollars = lenderUnderwritingFees,
            upfrontInspectionsRadonAppraisalDollars = inspectionsRadonAppraisal,
            initialTaxInsuranceInterestPrepaidsDollars = prepaidsTotal,
            totalPaClosingCostsAndPrepaids = totalClosingAndPrepaids,
            moveInReserveDollars = reserve,
            totalAllInPaCashToClose = allInCashNeeded,
            verifiedDiamondHomeCash = roundToCents(verifiedDiamondHomeCash),
            remainingPaCashGap = gap,
            lineItems = lines,
        )
    }

    // ========================================================================
    // 4. SUBSCRIPTION & RECURRING-BURN COMMAND CENTER ("SWAP FOR HOUSE KEYS")
    // ========================================================================

    fun evaluateSubscriptionCommandCenter(
        recurringBills: List<RecurringBillEntity>,
        detectedRecurringBills: List<DetectedRecurringBillCandidate>,
        priceHikeAlerts: List<PriceHikeAlert>,
        trimmedKeysCsv: String?,
        goal: HouseGoalEntity,
        remainingCashToCloseGap: Double,
        today: LocalDate = LocalDate.now(),
    ): SubscriptionCommandCenterReport {
        val trimmedSet = trimmedKeysCsv.orEmpty()
            .split(",")
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .toSet()

        fun daysUntilDue(dueDay: Int): Int {
            val ym = YearMonth.from(today)
            val thisMonthDate = ym.atDay(dueDay.coerceIn(1, ym.lengthOfMonth()))
            val nextDate = if (thisMonthDate.isBefore(today)) {
                val nYm = ym.plusMonths(1)
                nYm.atDay(dueDay.coerceIn(1, nYm.lengthOfMonth()))
            } else {
                thisMonthDate
            }
            return java.time.temporal.ChronoUnit.DAYS.between(today, nextDate).toInt().coerceAtLeast(0)
        }

        val items = mutableListOf<RecurringCommandItem>()

        // Strictly real recurring bills (excluding rent/housing so recurring burn reflects bills & subscriptions)
        recurringBills
            .filter { it.categoryId != "cat_rent" && !it.title.equals("Rent", ignoreCase = true) && it.amount > 0.0 }
            .forEach { b ->
                val key = "bill_${b.id}"
                val hike = priceHikeAlerts.firstOrNull {
                    it.merchantTitle.contains(b.title, ignoreCase = true) || b.title.contains(it.merchantTitle, ignoreCase = true)
                }
                items.add(
                    RecurringCommandItem(
                        key = key,
                        title = b.title,
                        monthlyAmount = roundToCents(b.amount),
                        annualAmount = roundToCents(b.amount * 12.0),
                        dueDayOfMonth = b.dueDayOfMonth,
                        daysUntilNextRenewal = daysUntilDue(b.dueDayOfMonth),
                        sourceBadge = "Saved Bill",
                        hasPriceCreepAlert = hike != null,
                        priceCreepMonthlyDelta = hike?.monthlyIncrease ?: 0.0,
                        isTrimSelected = key in trimmedSet,
                    )
                )
            }

        detectedRecurringBills
            .filter { it.averageAmount > 0.0 && !it.displayTitle.equals("Rent", ignoreCase = true) }
            .forEach { d ->
                val normKey = "det_${d.merchantKey}"
                val hike = priceHikeAlerts.firstOrNull {
                    it.merchantTitle.contains(d.displayTitle, ignoreCase = true) ||
                        d.displayTitle.contains(it.merchantTitle, ignoreCase = true)
                }
                items.add(
                    RecurringCommandItem(
                        key = normKey,
                        title = d.displayTitle,
                        monthlyAmount = roundToCents(d.averageAmount),
                        annualAmount = roundToCents(d.averageAmount * 12.0),
                        dueDayOfMonth = d.estimatedDueDay,
                        daysUntilNextRenewal = daysUntilDue(d.estimatedDueDay),
                        sourceBadge = "Auto-Detected",
                        hasPriceCreepAlert = hike != null,
                        priceCreepMonthlyDelta = hike?.monthlyIncrease ?: 0.0,
                        isTrimSelected = normKey in trimmedSet,
                    )
                )
            }

        val sortedItems = items.sortedByDescending { it.monthlyAmount }
        val upcoming7d = sortedItems.filter { it.daysUntilNextRenewal in 0..7 }.sortedBy { it.daysUntilNextRenewal }
        val totalMo = roundToCents(sortedItems.sumOf { it.monthlyAmount })
        val totalYr = roundToCents(totalMo * 12.0)

        val selectedItems = sortedItems.filter { it.isTrimSelected }
        val trimMo = roundToCents(selectedItems.sumOf { it.monthlyAmount })
        val trimYr = roundToCents(trimMo * 12.0)

        // Exact months & days shaved off remaining Cash-to-Close timeline if trimmed dollars sweep into House HYSA!
        val baseContrib = goal.plannedMonthlyContribution.coerceAtLeast(100.0)
        val baseProj = HomeSavingsCalculator.projectSavingsTimeline(
            currentSaved = 0.0,
            totalTarget = remainingCashToCloseGap.coerceAtLeast(0.0),
            monthlyContribution = baseContrib,
            annualApyPercent = goal.hysaApyPercent,
        )
        val boostedProj = HomeSavingsCalculator.projectSavingsTimeline(
            currentSaved = 0.0,
            totalTarget = remainingCashToCloseGap.coerceAtLeast(0.0),
            monthlyContribution = baseContrib + trimMo,
            annualApyPercent = goal.hysaApyPercent,
        )
        val monthsShaved = if (trimMo > 0.0) (baseProj.monthsToGoal - boostedProj.monthsToGoal).coerceAtLeast(0) else 0
        val daysShaved = if (trimMo > 0.0) {
            max(monthsShaved * 30, ((trimYr / (baseContrib * 12.0)) * 365.0).roundToInt().coerceAtMost(max(30, baseProj.monthsToGoal * 30)))
        } else 0

        // 5-year monthly compounding at goal HYSA APY
        val rMo = (goal.hysaApyPercent.coerceAtLeast(0.0) / 100.0) / 12.0
        val fiveYrGain = if (trimMo <= 0.0) {
            0.0
        } else if (rMo <= 1e-6) {
            trimMo * 60.0
        } else {
            roundToCents(trimMo * (((1.0 + rMo).pow(60.0) - 1.0) / rMo))
        }

        return SubscriptionCommandCenterReport(
            items = sortedItems,
            upcoming7DayRenewals = upcoming7d,
            totalMonthlyRecurringBurn = totalMo,
            totalAnnualRecurringBurn = totalYr,
            selectedTrimCount = selectedItems.size,
            selectedMonthlyTrimSavings = trimMo,
            selectedAnnualTrimSavings = trimYr,
            monthsShavedOffHouseTimeline = monthsShaved,
            daysShavedOffHouseTimeline = daysShaved,
            fiveYearCompoundedHomeGain = fiveYrGain,
        )
    }

    // ========================================================================
    // 5. 30-DAY DAILY BALANCE HEAT-MAP CALENDAR & BILL DUE-DATE BALANCER
    // ========================================================================

    fun evaluateHeatMapAndBillBalancer(
        thirtyDayForecast: ThirtyDayCashForecastReport,
        recurringBills: List<RecurringBillEntity>,
        detectedRecurringBills: List<DetectedRecurringBillCandidate>,
    ): HeatMapAndBillBalancerReport {
        val cells = thirtyDayForecast.dailyPoints.take(30).map { pt ->
            val dom = runCatching { LocalDate.parse(pt.dateIso).dayOfMonth }.getOrDefault(1)
            val tier = when {
                pt.projectedBalance < 250.0 -> DayCushionHeatTier.DANGER_RED
                pt.projectedBalance < 750.0 -> DayCushionHeatTier.WATCH_AMBER
                else -> DayCushionHeatTier.HEALTHY_GREEN
            }
            HeatMapForecastCell(
                dayOffset = pt.dayOffset,
                dateIso = pt.dateIso,
                shortDateLabel = pt.shortDateLabel,
                dayOfMonthNumber = dom,
                projectedBalance = pt.projectedBalance,
                inflowDollars = pt.inflowDollars,
                outflowDollars = pt.outflowDollars,
                eventsSummary = pt.eventsSummary,
                heatTier = tier,
            )
        }

        val greenCount = cells.count { it.heatTier == DayCushionHeatTier.HEALTHY_GREEN }
        val amberCount = cells.count { it.heatTier == DayCushionHeatTier.WATCH_AMBER }
        val redCount = cells.count { it.heatTier == DayCushionHeatTier.DANGER_RED }

        data class BillRow(val title: String, val amount: Double, val dueDay: Int, val movable: Boolean)
        val allBills = buildList {
            recurringBills.forEach { b ->
                val isRent = b.categoryId == "cat_rent" || b.title.equals("Rent", ignoreCase = true)
                add(BillRow(b.title, b.amount, b.dueDayOfMonth, movable = !isRent))
            }
            detectedRecurringBills.take(8).forEach { d ->
                val isRent = d.displayTitle.equals("Rent", ignoreCase = true)
                add(BillRow(d.displayTitle, d.averageAmount, d.estimatedDueDay, movable = !isRent))
            }
        }

        val firstHalf = roundToCents(allBills.filter { it.dueDay in 1..15 }.sumOf { it.amount })
        val secondHalf = roundToCents(allBills.filter { it.dueDay >= 16 }.sumOf { it.amount })
        val totalBills = firstHalf + secondHalf
        val diff = roundToCents(abs(firstHalf - secondHalf))
        val firstIsHeavier = firstHalf >= secondHalf
        val heavierShare = if (totalBills > 0.0) max(firstHalf, secondHalf) / totalBills else 0.5
        val isImbalanced = totalBills >= 200.0 && heavierShare >= 0.65 && diff >= 150.0

        val movableCandidates = if (isImbalanced) {
            val fromRange = if (firstIsHeavier) 1..15 else 16..31
            allBills
                .filter { it.movable && it.dueDay in fromRange && it.amount >= 20.0 }
                .sortedByDescending { it.amount }
                .take(2)
                .map { String.format(Locale.US, "%s ($%,.0f on day %d)", it.title, it.amount, it.dueDay) }
        } else emptyList()

        val recommendation = when {
            allBills.isEmpty() ->
                "Add or auto-detect recurring bills to check paycheck-half balance."
            !isImbalanced ->
                String.format(
                    Locale.US,
                    "Well-balanced across the month: Days 1–15 ($%,.0f) vs. Days 16–31 ($%,.0f).",
                    firstHalf,
                    secondHalf,
                )
            movableCandidates.isNotEmpty() -> {
                val targetWindow = if (firstIsHeavier) "18th–24th" else "5th–11th"
                String.format(
                    Locale.US,
                    "Paycheck Squeeze Detected: $%,.0f more bills hit %s. Requesting a due-date move on %s to the %s flattens your Checking dip!",
                    diff,
                    if (firstIsHeavier) "Days 1–15" else "Days 16–31",
                    movableCandidates.joinToString(" or "),
                    targetWindow,
                )
            }
            else ->
                String.format(
                    Locale.US,
                    "Days 1–15 ($%,.0f) carry more due to fixed housing — keep half of Rent held back from your prior paycheck.",
                    firstHalf,
                )
        }

        return HeatMapAndBillBalancerReport(
            hasLinkedChecking = thirtyDayForecast.hasLinkedChecking,
            cells = cells,
            greenDayCount = greenCount,
            amberDayCount = amberCount,
            redDayCount = redCount,
            firstHalfBillsDollars = firstHalf,
            secondHalfBillsDollars = secondHalf,
            heavierHalfLabel = if (firstIsHeavier) "Days 1–15" else "Days 16–31",
            halfMonthImbalanceDollars = diff,
            isClusteredImbalance = isImbalanced,
            suggestedBillsToMove = movableCandidates,
            balancerRecommendation = recommendation,
        )
    }

    private fun roundToCents(v: Double): Double = (v * 100.0).roundToLong() / 100.0
}
