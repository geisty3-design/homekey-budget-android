package com.geist.homekey.domain

import com.geist.homekey.data.FinancialAccountEntity
import com.geist.homekey.data.HouseGoalEntity
import com.geist.homekey.data.RecurringBillEntity
import org.json.JSONArray
import org.json.JSONObject
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.roundToLong

// ============================================================================
// SEASON 2 · WAVE 5 (v6.0.0 MAJOR UPGRADE #1)
// "WEALTH & FREEDOM MODE" + MULTI-GOAL WATERFALL ENGINE
// 1. Optional 4th Workspace Mode: Wealth & Freedom (Daily Money · Homebuyer · Homeowner · Wealth)
// 2. Ranked Multi-Goal Savings Waterfall inside Savings Account
// 3. Paycheck Pre-Tax 401(k) Employer-Match & HSA vs. House-Timeline Optimizer (PA Tax Accurate)
// 4. Debt-Free Next-Vehicle Sinking Fund & Auto-Loan Prevention Planner
// 5. Unified Verified Net-Worth & Milestone Dashboard (Diamond Spendable Vault Strictly Isolated)
// 6. Passive-Yield Coverage & "Bills Independence Ratio" Meter
// 7. v6.0 Interactive Master Life-Milestone Timeline
// ============================================================================

// 1. Optional Custom Waterfall Goal Model
data class CustomWaterfallGoal(
    val id: String,
    val title: String,
    val targetDollars: Double,
    val savedDollars: Double = 0.0,
)

data class WaterfallGoalStageRow(
    val rank: Int,
    val stageKey: String,
    val title: String,
    val subtitle: String,
    val targetDollars: Double,
    val currentFundedDollars: Double,
    val remainingGapDollars: Double,
    val progressFraction: Float,
    val activeMonthlyAllocationDollars: Double,
    val projectedMonthsFromNow: Int,
    val projectedCompletionMonthLabel: String,
    val statusCode: String, // COMPLETED | ACTIVE_FOCUS | QUEUED_NEXT
    val isCustomGoal: Boolean = false,
    val customGoalId: String = "",
)

data class MultiGoalSavingsWaterfallReport(
    val hasVerifiedLiveData: Boolean,
    val cascadeModeKey: String, // STRICT_WATERFALL | PARALLEL_HOUSE_AND_RUNWAY
    val cascadeModeTitle: String,
    val monthlyWealthWaterfallPoolDollars: Double,
    val postDebtRolloverMonthlyPoolDollars: Double,
    val stages: List<WaterfallGoalStageRow>,
    val completedStagesCount: Int,
    val activeFocusStageTitle: String,
    val summaryHeadline: String,
)

// 3. Paycheck Pre-Tax 401(k) Employer-Match & HSA vs. PA House-Timeline Optimizer
data class PreTaxOptimizerConfig(
    val grossAnnualSalaryOverrideDollars: Double = 0.0, // 0 = auto from HouseGoal or verified Checkbook net
    val employee401kContributionPercent: Double = 5.0,
    val employerMatchRatePercent: Double = 100.0, // e.g., 100% dollar-for-dollar (or 50%)
    val employerMatchCapPercentOfSalary: Double = 4.0, // up to 4% of salary
    val annualHsaContributionDollars: Double = 1_800.0, // $4,300 individual / $8,550 family max
    val federalMarginalTaxBracketPercent: Double = 22.0, // 12% | 22% | 24% | 32%
    val paLocalEitPercent: Double = 1.0, // PA flat 3.07% state + ~1.0% township EIT
)

data class PreTax401kAndHsaOptimizerReport(
    val config: PreTaxOptimizerConfig,
    val effectiveGrossAnnualSalaryDollars: Double,
    val annualEmployee401kDollars: Double,
    val annualFreeEmployerMatchDollars: Double,
    val unclaimedFreeEmployerMatchAnnualDollars: Double,
    val minimumPercentToCaptureFullMatch: Double,
    val annualHsaContributionDollars: Double,
    val annualFederalAndPaTaxSavedDollars: Double,
    val monthlyPreTaxGrossSavedDollars: Double,
    val monthlyEmployerMatchDollars: Double,
    val monthlyTaxShieldSavingsDollars: Double,
    val trueNetPaycheckCostMonthlyDollars: Double,
    val totalMonthlyWealthCreatedDollars: Double,
    val instantReturnOnNetPaycheckPercent: Double,
    val houseTimelineDeltaMonths: Int,
    val recommendationCode: String, // CAPTURE_FREE_MATCH | OPTIMAL_MATCH_CAPTURED | STRONG_TAX_SHIELD
    val recommendationHeadline: String,
    val paTaxLawNote: String,
)

// 4. Debt-Free Next-Vehicle Sinking Fund & Auto-Loan Prevention Planner
data class VehicleSinkingFundConfig(
    val vehicleNickname: String = "Primary Vehicle",
    val currentMileage: Int = 92_000,
    val annualMilesDriven: Int = 12_500,
    val targetReplacementMileage: Int = 175_000,
    val targetReplacementCashPriceDollars: Double = 22_000.0,
    val expectedTradeInOrSaleDollars: Double = 4_000.0,
    val earmarkedVehicleSavingsDollars: Double = 0.0,
    val comparisonAutoLoanAprPercent: Double = 7.25,
    val comparisonAutoLoanTermMonths: Int = 60,
)

data class VehicleSinkingFundReport(
    val config: VehicleSinkingFundConfig,
    val remainingMilesLife: Int,
    val projectedMonthsUntilReplacement: Int,
    val projectedReplacementMonthLabel: String,
    val netReplacementCashNeededDollars: Double,
    val remainingSinkingGapDollars: Double,
    val requiredMonthlySinkingDepositDollars: Double,
    val avoidedMonthlyAutoLoanPaymentDollars: Double,
    val avoidedTotalAutoLoanInterestDollars: Double,
    val paMortgageBuyingPowerProtectedDollars: Double,
    val underwritingShieldHeadline: String,
)

// 5. Unified Verified Net-Worth & Milestone Dashboard (Diamond Spendable Vault Strictly Isolated)
data class IsolatedWealthAsset(
    val id: String,
    val name: String,
    val assetCategory: String, // RETIREMENT_401K_IRA | HSA_MEDICAL | BROKERAGE_INDEX | CASH_CD_TREASURY
    val balanceDollars: Double,
    val annualYieldOrDividendPercent: Double = 0.0,
)

data class NetWorthMilestoneBadge(
    val targetDollars: Double,
    val label: String,
    val isUnlocked: Boolean,
    val progressFraction: Float,
)

data class UnifiedVerifiedNetWorthReport(
    val hasVerifiedDiamondAccounts: Boolean,
    val spendableDiamondCheckingAndFunDollars: Double,
    val verifiedDiamondSavingsAndHouseVaultDollars: Double,
    val totalVerifiedLiquidDiamondDollars: Double,
    val verifiedHomeEquityDollars: Double,
    val isolatedRetirementAndLongTermDollars: Double,
    val isolatedAssets: List<IsolatedWealthAsset>,
    val totalActiveNonMortgageDebtDollars: Double,
    val unifiedNetWorthDollars: Double,
    val isSpendableBudgetStrictlyIsolated: Boolean,
    val milestones: List<NetWorthMilestoneBadge>,
    val unlockedMilestonesCount: Int,
    val nextMilestoneLabel: String,
    val nextMilestoneTargetDollars: Double,
    val remainingToNextMilestoneDollars: Double,
    val progressToNextMilestoneFraction: Float,
    val summaryHeadline: String,
)

// 6. Passive-Yield Coverage & "Bills Independence Ratio" Meter
data class CoveredBillChip(
    val title: String,
    val monthlyAmountDollars: Double,
    val isFullyCoveredByPassiveYield: Boolean,
)

data class PassiveYieldIndependenceReport(
    val totalYieldBearingPrincipalDollars: Double,
    val weightedAverageYieldAprPercent: Double,
    val annualPassiveYieldDollars: Double,
    val monthlyPassiveYieldDollars: Double,
    val dailyPassiveYieldDollars: Double,
    val verifiedEssentialMonthlyBillsDollars: Double,
    val billsIndependenceRatioPercent: Double,
    val permanentlyCoveredBills: List<CoveredBillChip>,
    val permanentlyCoveredBillsCount: Int,
    val nextBillToConquerTitle: String?,
    val additionalSavingsNeededForNextBillDollars: Double,
    val summaryHeadline: String,
)

// 7. v6.0 Interactive Master Life-Milestone Timeline
data class MasterLifeMilestoneNode(
    val stepNumber: Int,
    val key: String,
    val title: String,
    val projectedDateLabel: String,
    val monthsFromNow: Int,
    val dollarHighlightLabel: String,
    val detailNote: String,
    val isAchieved: Boolean,
)

data class MasterLifeMilestoneTimelineReport(
    val extraMonthlyMortgagePrincipalPreviewDollars: Double,
    val nodes: List<MasterLifeMilestoneNode>,
    val monthsShavedOffMortgageByExtraPrincipal: Int,
    val mortgageInterestSavedByExtraPrincipalDollars: Double,
    val pmiMonthsShavedByExtraPrincipal: Int,
    val timelineSummaryHeadline: String,
)

data class Wave5WealthAndFreedomBundle(
    val isWealthModeTabVisible: Boolean,
    val waterfallReport: MultiGoalSavingsWaterfallReport,
    val preTax401kHsaReport: PreTax401kAndHsaOptimizerReport,
    val vehicleSinkingFundReport: VehicleSinkingFundReport,
    val unifiedNetWorthReport: UnifiedVerifiedNetWorthReport,
    val passiveYieldReport: PassiveYieldIndependenceReport,
    val masterTimelineReport: MasterLifeMilestoneTimelineReport,
)

object FlagshipV60Engine {

    private const val PA_STATE_FLAT_TAX_PCT = 3.07
    private const val FICA_PAYROLL_TAX_PCT = 7.65

    private val seedSampleBillIds = setOf(
        "bill_rent",
        "bill_electric",
        "bill_fiber",
        "bill_car_loan",
        "bill_streaming",
    )

    private val monthFmt = DateTimeFormatter.ofPattern("MMM yyyy", Locale.US)

    private fun roundCents(v: Double): Double = (v * 100.0).roundToLong() / 100.0

    private fun fmtWhole(v: Double): String = String.format(Locale.US, "$%,.0f", v)

    // ------------------------------------------------------------------------
    // JSON PARSERS & SERIALIZERS
    // ------------------------------------------------------------------------

    fun parseCustomWaterfallGoals(rawJson: String?): List<CustomWaterfallGoal> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(rawJson)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id", "").trim()
                    val title = o.optString("title", "").trim()
                    val target = o.optDouble("targetDollars", 0.0)
                    if (id.isNotBlank() && title.isNotBlank() && target > 0.0) {
                        add(
                            CustomWaterfallGoal(
                                id = id,
                                title = title,
                                targetDollars = target,
                                savedDollars = o.optDouble("savedDollars", 0.0).coerceAtLeast(0.0),
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun serializeCustomWaterfallGoals(list: List<CustomWaterfallGoal>): String {
        val arr = JSONArray()
        list.forEach { g ->
            arr.put(
                JSONObject().apply {
                    put("id", g.id)
                    put("title", g.title)
                    put("targetDollars", g.targetDollars)
                    put("savedDollars", g.savedDollars)
                }
            )
        }
        return arr.toString()
    }

    fun parsePreTaxOptimizerConfig(rawJson: String?): PreTaxOptimizerConfig {
        if (rawJson.isNullOrBlank()) return PreTaxOptimizerConfig()
        return runCatching {
            val o = JSONObject(rawJson)
            PreTaxOptimizerConfig(
                grossAnnualSalaryOverrideDollars = o.optDouble("grossAnnualSalaryOverrideDollars", 0.0).coerceAtLeast(0.0),
                employee401kContributionPercent = o.optDouble("employee401kContributionPercent", 5.0).coerceIn(0.0, 50.0),
                employerMatchRatePercent = o.optDouble("employerMatchRatePercent", 100.0).coerceIn(0.0, 200.0),
                employerMatchCapPercentOfSalary = o.optDouble("employerMatchCapPercentOfSalary", 4.0).coerceIn(0.0, 15.0),
                annualHsaContributionDollars = o.optDouble("annualHsaContributionDollars", 1_800.0).coerceIn(0.0, 9_550.0),
                federalMarginalTaxBracketPercent = o.optDouble("federalMarginalTaxBracketPercent", 22.0).coerceIn(10.0, 37.0),
                paLocalEitPercent = o.optDouble("paLocalEitPercent", 1.0).coerceIn(0.0, 4.5),
            )
        }.getOrDefault(PreTaxOptimizerConfig())
    }

    fun serializePreTaxOptimizerConfig(cfg: PreTaxOptimizerConfig): String =
        JSONObject().apply {
            put("grossAnnualSalaryOverrideDollars", cfg.grossAnnualSalaryOverrideDollars)
            put("employee401kContributionPercent", cfg.employee401kContributionPercent)
            put("employerMatchRatePercent", cfg.employerMatchRatePercent)
            put("employerMatchCapPercentOfSalary", cfg.employerMatchCapPercentOfSalary)
            put("annualHsaContributionDollars", cfg.annualHsaContributionDollars)
            put("federalMarginalTaxBracketPercent", cfg.federalMarginalTaxBracketPercent)
            put("paLocalEitPercent", cfg.paLocalEitPercent)
        }.toString()

    fun parseVehicleSinkingConfig(rawJson: String?): VehicleSinkingFundConfig {
        if (rawJson.isNullOrBlank()) return VehicleSinkingFundConfig()
        return runCatching {
            val o = JSONObject(rawJson)
            VehicleSinkingFundConfig(
                vehicleNickname = o.optString("vehicleNickname", "Primary Vehicle").trim().ifBlank { "Primary Vehicle" },
                currentMileage = o.optInt("currentMileage", 92_000).coerceIn(0, 500_000),
                annualMilesDriven = o.optInt("annualMilesDriven", 12_500).coerceIn(1_000, 100_000),
                targetReplacementMileage = o.optInt("targetReplacementMileage", 175_000).coerceIn(25_000, 500_000),
                targetReplacementCashPriceDollars = o.optDouble("targetReplacementCashPriceDollars", 22_000.0).coerceIn(3_000.0, 150_000.0),
                expectedTradeInOrSaleDollars = o.optDouble("expectedTradeInOrSaleDollars", 4_000.0).coerceAtLeast(0.0),
                earmarkedVehicleSavingsDollars = o.optDouble("earmarkedVehicleSavingsDollars", 0.0).coerceAtLeast(0.0),
                comparisonAutoLoanAprPercent = o.optDouble("comparisonAutoLoanAprPercent", 7.25).coerceIn(1.0, 25.0),
                comparisonAutoLoanTermMonths = o.optInt("comparisonAutoLoanTermMonths", 60).coerceIn(24, 84),
            )
        }.getOrDefault(VehicleSinkingFundConfig())
    }

    fun serializeVehicleSinkingConfig(cfg: VehicleSinkingFundConfig): String =
        JSONObject().apply {
            put("vehicleNickname", cfg.vehicleNickname)
            put("currentMileage", cfg.currentMileage)
            put("annualMilesDriven", cfg.annualMilesDriven)
            put("targetReplacementMileage", cfg.targetReplacementMileage)
            put("targetReplacementCashPriceDollars", cfg.targetReplacementCashPriceDollars)
            put("expectedTradeInOrSaleDollars", cfg.expectedTradeInOrSaleDollars)
            put("earmarkedVehicleSavingsDollars", cfg.earmarkedVehicleSavingsDollars)
            put("comparisonAutoLoanAprPercent", cfg.comparisonAutoLoanAprPercent)
            put("comparisonAutoLoanTermMonths", cfg.comparisonAutoLoanTermMonths)
        }.toString()

    fun parseIsolatedWealthAssets(rawJson: String?): List<IsolatedWealthAsset> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(rawJson)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id", "").trim()
                    val name = o.optString("name", "").trim()
                    if (id.isNotBlank() && name.isNotBlank()) {
                        add(
                            IsolatedWealthAsset(
                                id = id,
                                name = name,
                                assetCategory = o.optString("assetCategory", "RETIREMENT_401K_IRA").trim(),
                                balanceDollars = o.optDouble("balanceDollars", 0.0).coerceAtLeast(0.0),
                                annualYieldOrDividendPercent = o.optDouble("annualYieldOrDividendPercent", 0.0).coerceIn(0.0, 25.0),
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun serializeIsolatedWealthAssets(list: List<IsolatedWealthAsset>): String {
        val arr = JSONArray()
        list.forEach { a ->
            arr.put(
                JSONObject().apply {
                    put("id", a.id)
                    put("name", a.name)
                    put("assetCategory", a.assetCategory)
                    put("balanceDollars", a.balanceDollars)
                    put("annualYieldOrDividendPercent", a.annualYieldOrDividendPercent)
                }
            )
        }
        return arr.toString()
    }

    // ------------------------------------------------------------------------
    // MASTER BUNDLE EVALUATOR
    // ------------------------------------------------------------------------

    fun evaluateWave5WealthAndFreedom(
        goal: HouseGoalEntity,
        cashToClose: CashToCloseBreakdown,
        eligibleAccounts: List<FinancialAccountEntity>,
        recurringBills: List<RecurringBillEntity>,
        threeAcctReport: ThreeAccountSmartBudgetReport,
        smartCheckbookReport: SmartCheckbookBudgetPlanReport,
        homeownerGraduationReport: HomeownerGraduationReport,
        liveMortgageEquityReport: LiveMortgageEquityAndPmiReport,
        wealthModeTabVisibleRaw: String? = "true",
        waterfallModeRaw: String? = "STRICT_WATERFALL",
        rawCustomWaterfallGoalsJson: String? = "[]",
        rawPreTaxConfigJson: String? = "{}",
        rawVehicleConfigJson: String? = "{}",
        rawIsolatedAssetsJson: String? = "[]",
        extraMortgagePrincipalPreviewDollars: Double = 0.0,
        referenceMonth: YearMonth = YearMonth.now(),
    ): Wave5WealthAndFreedomBundle {
        val isTabVisible = wealthModeTabVisibleRaw != "false"

        val vehicleReport = evaluateVehicleSinkingFund(
            rawConfigJson = rawVehicleConfigJson,
            hysaApyPercent = goal.hysaApyPercent,
            activeMortgageRatePercent = goal.mortgageRate30Yr,
            downPaymentPercent = goal.downPaymentPercent,
            referenceMonth = referenceMonth,
        )

        val waterfallReport = evaluateMultiGoalWaterfall(
            goal = goal,
            cashToClose = cashToClose,
            eligibleAccounts = eligibleAccounts,
            threeAcctReport = threeAcctReport,
            smartCheckbookReport = smartCheckbookReport,
            vehicleReport = vehicleReport,
            waterfallModeRaw = waterfallModeRaw,
            rawCustomWaterfallGoalsJson = rawCustomWaterfallGoalsJson,
            referenceMonth = referenceMonth,
        )

        val preTaxReport = evaluatePreTax401kAndHsaOptimizer(
            rawConfigJson = rawPreTaxConfigJson,
            goal = goal,
            smartCheckbookReport = smartCheckbookReport,
            cashToClose = cashToClose,
            monthlyHouseSavingsDollars = max(
                threeAcctReport.monthlySavingsTransferDollars,
                smartCheckbookReport.recommendedMonthlyHouseAndSavingsDollars,
            ),
        )

        val netWorthReport = evaluateUnifiedVerifiedNetWorth(
            eligibleAccounts = eligibleAccounts,
            threeAcctReport = threeAcctReport,
            homeownerGraduationReport = homeownerGraduationReport,
            liveMortgageEquityReport = liveMortgageEquityReport,
            rawIsolatedAssetsJson = rawIsolatedAssetsJson,
        )

        val passiveYieldReport = evaluatePassiveYieldIndependence(
            eligibleAccounts = eligibleAccounts,
            recurringBills = recurringBills,
            threeAcctReport = threeAcctReport,
            smartCheckbookReport = smartCheckbookReport,
            isolatedAssets = netWorthReport.isolatedAssets,
            defaultHysaApyPercent = goal.hysaApyPercent,
        )

        val masterTimelineReport = evaluateMasterLifeMilestoneTimeline(
            goal = goal,
            waterfallReport = waterfallReport,
            threeAcctReport = threeAcctReport,
            homeownerGraduationReport = homeownerGraduationReport,
            liveMortgageEquityReport = liveMortgageEquityReport,
            extraMonthlyMortgagePrincipalPreviewDollars = extraMortgagePrincipalPreviewDollars,
            referenceMonth = referenceMonth,
        )

        return Wave5WealthAndFreedomBundle(
            isWealthModeTabVisible = isTabVisible,
            waterfallReport = waterfallReport,
            preTax401kHsaReport = preTaxReport,
            vehicleSinkingFundReport = vehicleReport,
            unifiedNetWorthReport = netWorthReport,
            passiveYieldReport = passiveYieldReport,
            masterTimelineReport = masterTimelineReport,
        )
    }

    // ------------------------------------------------------------------------
    // 2. RANKED MULTI-GOAL SAVINGS WATERFALL ENGINE
    // ------------------------------------------------------------------------

    fun evaluateMultiGoalWaterfall(
        goal: HouseGoalEntity,
        cashToClose: CashToCloseBreakdown,
        eligibleAccounts: List<FinancialAccountEntity>,
        threeAcctReport: ThreeAccountSmartBudgetReport,
        smartCheckbookReport: SmartCheckbookBudgetPlanReport,
        vehicleReport: VehicleSinkingFundReport,
        waterfallModeRaw: String? = "STRICT_WATERFALL",
        rawCustomWaterfallGoalsJson: String? = "[]",
        referenceMonth: YearMonth = YearMonth.now(),
    ): MultiGoalSavingsWaterfallReport {
        val realAccounts = eligibleAccounts.filter {
            !it.id.endsWith("_sample") && !it.lastSyncedLabel.contains("sample", ignoreCase = true)
        }
        val hasVerified = realAccounts.isNotEmpty() || smartCheckbookReport.hasRealCheckbookHistory

        val cascadeMode = if (waterfallModeRaw?.trim()?.uppercase(Locale.US) == "PARALLEL_HOUSE_AND_RUNWAY") {
            "PARALLEL_HOUSE_AND_RUNWAY"
        } else {
            "STRICT_WATERFALL"
        }
        val cascadeTitle = if (cascadeMode == "PARALLEL_HOUSE_AND_RUNWAY") {
            "Parallel House (65%) + 3-Mo Runway (35%) After High-APR Debt"
        } else {
            "Strict Sequential Waterfall (100% Laser-Focus Per Goal)"
        }

        val emergencySavingsCash = realAccounts
            .filter { it.accountType == "EMERGENCY_SAVINGS" && !it.includeInHouseFund }
            .sumOf { it.currentBalance.coerceAtLeast(0.0) }
        val dedicatedHouseHysaCash = realAccounts
            .filter { it.accountType == "HOUSE_HYSA" || it.includeInHouseFund }
            .sumOf { it.currentBalance.coerceAtLeast(0.0) }

        // If user has 1 combined savings share (marked HOUSE_HYSA), Starter Shield sits first inside total savings unless separate Emergency share exists
        val totalRealSavingsCash = roundCents(emergencySavingsCash + dedicatedHouseHysaCash)
        val starterTarget = threeAcctReport.starterEmergencyShieldTargetDollars.coerceAtLeast(1_000.0)

        val starterFunded = if (emergencySavingsCash >= starterTarget) {
            starterTarget
        } else {
            min(starterTarget, totalRealSavingsCash)
        }
        val starterGap = roundCents((starterTarget - starterFunded).coerceAtLeast(0.0))

        // Remaining Emergency Runway pool (separate from dedicated House HYSA unless Emergency share holds more than starterTarget)
        val emergencyAboveStarter = roundCents((emergencySavingsCash - starterTarget).coerceAtLeast(0.0))
        val houseDedicatedNet = if (emergencySavingsCash >= starterTarget) {
            roundCents(dedicatedHouseHysaCash)
        } else {
            roundCents((totalRealSavingsCash - starterFunded).coerceAtLeast(0.0))
        }

        // Stage 2: High-APR Debt (>= 8% APR)
        val highAprDebts = threeAcctReport.activeDebts.filter { it.aprPercent >= 8.0 }
        val highAprBalance = roundCents(highAprDebts.sumOf { it.balanceDollars })
        val highAprMins = roundCents(highAprDebts.sumOf { it.minimumMonthlyPaymentDollars })

        // Stage 3: 3-Month Essential Runway (above Starter Shield so total emergency = 3x monthly essentials)
        val monthlyEssentialsBase = when {
            smartCheckbookReport.smartMonthlyNeedsDollars > 0.0 ->
                smartCheckbookReport.smartMonthlyNeedsDollars + threeAcctReport.totalMinMonthlyDebtPaymentsDollars
            threeAcctReport.monthlyBillsTransferDollars > 0.0 ->
                threeAcctReport.monthlyBillsTransferDollars
            else -> 2_200.0
        }
        val full3MoTarget = roundCents((monthlyEssentialsBase * 3.0).coerceAtLeast(starterTarget + 1_500.0))
        val additionalRunwayTargetAboveStarter = roundCents((full3MoTarget - starterTarget).coerceAtLeast(0.0))
        val runwayFundedAboveStarter = min(additionalRunwayTargetAboveStarter, emergencyAboveStarter)
        val runwayGap = roundCents((additionalRunwayTargetAboveStarter - runwayFundedAboveStarter).coerceAtLeast(0.0))

        // Stage 4: PA House Down Payment & Closing Vault
        val houseTarget = roundCents(cashToClose.totalCashNeeded.coerceAtLeast(0.0))
        val houseFunded = min(houseTarget, houseDedicatedNet)
        val houseGap = roundCents((houseTarget - houseFunded).coerceAtLeast(0.0))

        // Stage 5: Debt-Free Next-Vehicle Sinking Fund
        val vehicleTarget = roundCents(vehicleReport.netReplacementCashNeededDollars)
        val vehicleFunded = min(vehicleTarget, vehicleReport.config.earmarkedVehicleSavingsDollars)
        val vehicleGap = roundCents((vehicleTarget - vehicleFunded).coerceAtLeast(0.0))

        // Monthly Wealth Pool available to cascade across stages
        val baseMonthlyPool = roundCents(
            max(
                threeAcctReport.monthlySavingsTransferDollars + threeAcctReport.monthlyExtraDebtKillDollars,
                smartCheckbookReport.recommendedMonthlyHouseAndSavingsDollars + smartCheckbookReport.recommendedMonthlyExtraDebtKillDollars,
            ).let { p ->
                if (p > 0.0) p else goal.plannedMonthlyContribution.coerceAtLeast(0.0)
            }
        )
        val effectiveSimPool = baseMonthlyPool.coerceAtLeast(if (hasVerified) 150.0 else 500.0)
        val postDebtPool = roundCents(baseMonthlyPool + highAprMins)
        val effectivePostDebtSimPool = roundCents(effectiveSimPool + highAprMins)

        // Month-by-month cascade simulation
        var cumulativeMonths = 0

        // 1. Starter Shield
        val s1Months = if (starterGap <= 0.5) 0 else ceil(starterGap / effectiveSimPool).toInt().coerceAtMost(240)
        cumulativeMonths += s1Months
        val s1ActiveAlloc = if (starterGap > 0.5) baseMonthlyPool else 0.0

        // 2. High-APR Debt Zero
        val s2MonthsOnly = if (highAprBalance <= 0.5) {
            0
        } else {
            simulateDebtGroupMonths(highAprDebts, extraMonthlyDollars = effectiveSimPool)
        }
        val s2FinishMonth = cumulativeMonths + s2MonthsOnly
        val s2ActiveAlloc = if (starterGap <= 0.5 && highAprBalance > 0.5) roundCents(baseMonthlyPool + highAprMins) else 0.0
        cumulativeMonths = s2FinishMonth

        // 3 & 4: 3-Month Emergency Runway & PA House Vault
        val hysaMonthlyRate = (goal.hysaApyPercent.coerceIn(0.0, 12.0) / 100.0) / 12.0
        val s3FinishMonth: Int
        val s4FinishMonth: Int
        val s3ActiveAlloc: Double
        val s4ActiveAlloc: Double

        val stages1And2Clear = starterGap <= 0.5 && highAprBalance <= 0.5
        if (cascadeMode == "PARALLEL_HOUSE_AND_RUNWAY" && runwayGap > 0.5 && houseGap > 0.5) {
            val runwayShare = effectivePostDebtSimPool * 0.35
            val houseShare = effectivePostDebtSimPool * 0.65
            val mRunway = monthsWithCompoundInterest(runwayFundedAboveStarter, additionalRunwayTargetAboveStarter, runwayShare, hysaMonthlyRate)
            // During first mRunway months, House grows at houseShare; then 100% effectivePostDebtSimPool!
            var houseBal = houseFunded
            var mHouse = 0
            while (houseBal + 0.5 < houseTarget && mHouse < 360) {
                mHouse++
                val contrib = if (mHouse <= mRunway) houseShare else effectivePostDebtSimPool
                houseBal = houseBal * (1.0 + hysaMonthlyRate) + contrib
            }
            s3FinishMonth = cumulativeMonths + mRunway
            s4FinishMonth = cumulativeMonths + mHouse
            s3ActiveAlloc = if (stages1And2Clear) roundCents(postDebtPool * 0.35) else 0.0
            s4ActiveAlloc = if (stages1And2Clear) roundCents(postDebtPool * 0.65) else 0.0
            cumulativeMonths = max(s3FinishMonth, s4FinishMonth)
        } else {
            val mRunway = if (runwayGap <= 0.5) 0 else monthsWithCompoundInterest(
                runwayFundedAboveStarter,
                additionalRunwayTargetAboveStarter,
                effectivePostDebtSimPool,
                hysaMonthlyRate,
            )
            s3FinishMonth = cumulativeMonths + mRunway
            val mHouse = if (houseGap <= 0.5) 0 else monthsWithCompoundInterest(
                houseFunded,
                houseTarget,
                effectivePostDebtSimPool,
                hysaMonthlyRate,
            )
            s4FinishMonth = s3FinishMonth + mHouse
            s3ActiveAlloc = if (stages1And2Clear && runwayGap > 0.5) postDebtPool else 0.0
            s4ActiveAlloc = if (stages1And2Clear && runwayGap <= 0.5 && houseGap > 0.5) postDebtPool else 0.0
            cumulativeMonths = s4FinishMonth
        }

        // 5. Debt-Free Next-Vehicle Sinking Fund
        val mVehicle = if (vehicleGap <= 0.5) 0 else monthsWithCompoundInterest(
            vehicleFunded,
            vehicleTarget,
            effectivePostDebtSimPool,
            hysaMonthlyRate,
        )
        val s5FinishMonth = cumulativeMonths + mVehicle
        val s5ActiveAlloc = if (stages1And2Clear && runwayGap <= 0.5 && houseGap <= 0.5 && vehicleGap > 0.5) postDebtPool else 0.0
        cumulativeMonths = s5FinishMonth

        fun dateLabel(done: Boolean, monthsOut: Int): String =
            if (done) "Funded ✓" else referenceMonth.plusMonths(monthsOut.toLong()).format(monthFmt)

        fun statusFor(done: Boolean, activeAlloc: Double): String = when {
            done -> "COMPLETED"
            activeAlloc > 0.5 -> "ACTIVE_FOCUS"
            else -> "QUEUED_NEXT"
        }

        val stages = mutableListOf<WaterfallGoalStageRow>()

        // Stage 1
        stages.add(
            WaterfallGoalStageRow(
                rank = 1,
                stageKey = "STARTER_SHIELD",
                title = "1. Starter Emergency Shield",
                subtitle = "First buffer in Savings so surprise car/medical bills never go back on cards",
                targetDollars = starterTarget,
                currentFundedDollars = roundCents(starterFunded),
                remainingGapDollars = starterGap,
                progressFraction = (starterFunded / starterTarget.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f),
                activeMonthlyAllocationDollars = s1ActiveAlloc,
                projectedMonthsFromNow = s1Months,
                projectedCompletionMonthLabel = dateLabel(starterGap <= 0.5, s1Months),
                statusCode = statusFor(starterGap <= 0.5, s1ActiveAlloc),
            )
        )

        // Stage 2
        val origHighAprEst = max(highAprBalance, 1.0)
        val s2Done = highAprBalance <= 0.5
        stages.add(
            WaterfallGoalStageRow(
                rank = 2,
                stageKey = "HIGH_APR_DEBT_ZERO",
                title = "2. High-APR Debt Zero (>= 8% APR)",
                subtitle = if (s2Done) {
                    "$0 high-APR debt — 100% of surplus unlocked for Runway & PA House!"
                } else {
                    "${highAprDebts.size} active high-APR balance(s) · Frees +${fmtWhole(highAprMins)}/mo minimums on payoff"
                },
                targetDollars = if (s2Done) 0.0 else highAprBalance,
                currentFundedDollars = 0.0,
                remainingGapDollars = highAprBalance,
                progressFraction = if (s2Done) 1f else (1.0 - (highAprBalance / (origHighAprEst * 1.15))).toFloat().coerceIn(0.08f, 0.95f),
                activeMonthlyAllocationDollars = s2ActiveAlloc,
                projectedMonthsFromNow = if (s2Done) 0 else s2FinishMonth,
                projectedCompletionMonthLabel = if (s2Done) "Debt-Free ✓" else referenceMonth.plusMonths(s2FinishMonth.toLong()).format(monthFmt),
                statusCode = statusFor(s2Done, s2ActiveAlloc),
            )
        )

        // Stage 3
        val s3FullFunded = roundCents(starterFunded + runwayFundedAboveStarter)
        val s3Done = runwayGap <= 0.5 && starterGap <= 0.5
        stages.add(
            WaterfallGoalStageRow(
                rank = 3,
                stageKey = "THREE_MONTH_RUNWAY",
                title = "3. Full 3-Month Essential Runway",
                subtitle = "3x verified monthly bills & essentials (${fmtWhole(monthlyEssentialsBase)}/mo)",
                targetDollars = full3MoTarget,
                currentFundedDollars = s3FullFunded,
                remainingGapDollars = roundCents((full3MoTarget - s3FullFunded).coerceAtLeast(0.0)),
                progressFraction = (s3FullFunded / full3MoTarget.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f),
                activeMonthlyAllocationDollars = s3ActiveAlloc,
                projectedMonthsFromNow = if (s3Done) 0 else s3FinishMonth,
                projectedCompletionMonthLabel = dateLabel(s3Done, s3FinishMonth),
                statusCode = statusFor(s3Done, s3ActiveAlloc),
            )
        )

        // Stage 4
        val s4Done = houseTarget > 0.0 && houseGap <= 0.5
        stages.add(
            WaterfallGoalStageRow(
                rank = 4,
                stageKey = "PA_HOUSE_VAULT",
                title = "4. PA House Down Payment & Closing Vault",
                subtitle = "${fmtWhole(goal.targetHomePrice)} target · ${goal.downPaymentPercent.toInt()}% down + PA closing & reserve",
                targetDollars = houseTarget,
                currentFundedDollars = houseFunded,
                remainingGapDollars = houseGap,
                progressFraction = if (houseTarget > 0.0) (houseFunded / houseTarget).toFloat().coerceIn(0f, 1f) else 0f,
                activeMonthlyAllocationDollars = s4ActiveAlloc,
                projectedMonthsFromNow = if (s4Done) 0 else s4FinishMonth,
                projectedCompletionMonthLabel = if (houseTarget <= 0.0) "Set Home Target" else dateLabel(s4Done, s4FinishMonth),
                statusCode = statusFor(s4Done, s4ActiveAlloc),
            )
        )

        // Stage 5
        val s5Done = vehicleGap <= 0.5
        stages.add(
            WaterfallGoalStageRow(
                rank = 5,
                stageKey = "NEXT_VEHICLE_CASH",
                title = "5. Debt-Free ${vehicleReport.config.vehicleNickname} Replacement",
                subtitle = "Pay cash at ${String.format(Locale.US, "%,d", vehicleReport.config.targetReplacementMileage)} mi — saves ${fmtWhole(vehicleReport.avoidedTotalAutoLoanInterestDollars)} loan interest",
                targetDollars = vehicleTarget,
                currentFundedDollars = vehicleFunded,
                remainingGapDollars = vehicleGap,
                progressFraction = if (vehicleTarget > 0.0) (vehicleFunded / vehicleTarget).toFloat().coerceIn(0f, 1f) else 1f,
                activeMonthlyAllocationDollars = s5ActiveAlloc,
                projectedMonthsFromNow = if (s5Done) 0 else s5FinishMonth,
                projectedCompletionMonthLabel = dateLabel(s5Done, s5FinishMonth),
                statusCode = statusFor(s5Done, s5ActiveAlloc),
            )
        )

        // Stage 6+: Custom User Waterfall Goals
        val customGoals = parseCustomWaterfallGoals(rawCustomWaterfallGoalsJson)
        var priorAllDone = stages1And2Clear && runwayGap <= 0.5 && houseGap <= 0.5 && vehicleGap <= 0.5
        customGoals.forEachIndexed { idx, cg ->
            val gap = roundCents((cg.targetDollars - cg.savedDollars).coerceAtLeast(0.0))
            val mCustom = if (gap <= 0.5) 0 else monthsWithCompoundInterest(
                cg.savedDollars,
                cg.targetDollars,
                effectivePostDebtSimPool,
                hysaMonthlyRate,
            )
            cumulativeMonths += mCustom
            val activeAlloc = if (priorAllDone && gap > 0.5) postDebtPool else 0.0
            if (gap > 0.5) priorAllDone = false
            stages.add(
                WaterfallGoalStageRow(
                    rank = 6 + idx,
                    stageKey = "CUSTOM_${cg.id}",
                    title = "${6 + idx}. ${cg.title}",
                    subtitle = "Custom Savings Waterfall Goal",
                    targetDollars = cg.targetDollars,
                    currentFundedDollars = cg.savedDollars,
                    remainingGapDollars = gap,
                    progressFraction = (cg.savedDollars / cg.targetDollars.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f),
                    activeMonthlyAllocationDollars = activeAlloc,
                    projectedMonthsFromNow = if (gap <= 0.5) 0 else cumulativeMonths,
                    projectedCompletionMonthLabel = dateLabel(gap <= 0.5, cumulativeMonths),
                    statusCode = statusFor(gap <= 0.5, activeAlloc),
                    isCustomGoal = true,
                    customGoalId = cg.id,
                )
            )
        }

        val completedCnt = stages.count { it.statusCode == "COMPLETED" }
        val focusStage = stages.firstOrNull { it.statusCode == "ACTIVE_FOCUS" }
            ?: stages.firstOrNull { it.statusCode != "COMPLETED" }

        val headline = if (!hasVerified) {
            "Sync or add your real Diamond balances to activate exact completion dates across all ${stages.size} cascading goals."
        } else {
            "${completedCnt}/${stages.size} stages complete · ${fmtWhole(baseMonthlyPool)}/mo active waterfall -> Focus: ${focusStage?.title ?: "All Goals Funded!"}"
        }

        return MultiGoalSavingsWaterfallReport(
            hasVerifiedLiveData = hasVerified,
            cascadeModeKey = cascadeMode,
            cascadeModeTitle = cascadeTitle,
            monthlyWealthWaterfallPoolDollars = baseMonthlyPool,
            postDebtRolloverMonthlyPoolDollars = postDebtPool,
            stages = stages,
            completedStagesCount = completedCnt,
            activeFocusStageTitle = focusStage?.title ?: "All Goals Funded",
            summaryHeadline = headline,
        )
    }

    private fun simulateDebtGroupMonths(
        debts: List<DebtTargetAccountSummary>,
        extraMonthlyDollars: Double,
    ): Int {
        if (debts.isEmpty()) return 0
        val balances = debts.map { it.balanceDollars }.toDoubleArray()
        var months = 0
        while (balances.any { it > 0.5 } && months < 300) {
            months++
            var extraPool = extraMonthlyDollars.coerceAtLeast(0.0)
            for (i in balances.indices) {
                if (balances[i] <= 0.5) {
                    extraPool += debts[i].minimumMonthlyPaymentDollars
                    continue
                }
                balances[i] += balances[i] * ((debts[i].aprPercent.coerceAtLeast(0.0) / 100.0) / 12.0)
                val minPay = min(balances[i], debts[i].minimumMonthlyPaymentDollars)
                balances[i] -= minPay
            }
            for (i in balances.indices) {
                if (extraPool <= 0.0) break
                if (balances[i] > 0.5) {
                    val pay = min(balances[i], extraPool)
                    balances[i] -= pay
                    extraPool -= pay
                }
            }
        }
        return months
    }

    private fun monthsWithCompoundInterest(
        startBalance: Double,
        targetBalance: Double,
        monthlyContribution: Double,
        monthlyRate: Double,
    ): Int {
        if (startBalance + 0.5 >= targetBalance) return 0
        val safeContrib = monthlyContribution.coerceAtLeast(25.0)
        var bal = startBalance.coerceAtLeast(0.0)
        var m = 0
        while (bal + 0.5 < targetBalance && m < 360) {
            m++
            bal = bal * (1.0 + monthlyRate) + safeContrib
        }
        return m
    }

    // ------------------------------------------------------------------------
    // 3. PAYCHECK PRE-TAX 401(k) EMPLOYER-MATCH & HSA vs. HOUSE-TIMELINE
    // ------------------------------------------------------------------------

    fun evaluatePreTax401kAndHsaOptimizer(
        rawConfigJson: String?,
        goal: HouseGoalEntity,
        smartCheckbookReport: SmartCheckbookBudgetPlanReport,
        cashToClose: CashToCloseBreakdown,
        monthlyHouseSavingsDollars: Double,
    ): PreTax401kAndHsaOptimizerReport {
        val cfg = parsePreTaxOptimizerConfig(rawConfigJson)
        val salary = when {
            cfg.grossAnnualSalaryOverrideDollars > 1_000.0 -> cfg.grossAnnualSalaryOverrideDollars
            goal.grossAnnualIncome > 1_000.0 -> goal.grossAnnualIncome
            smartCheckbookReport.verifiedCheckbookMonthlyIncomeDollars > 500.0 ->
                roundCents(smartCheckbookReport.verifiedCheckbookMonthlyIncomeDollars * 12.0 * 1.27)
            goal.monthlyNetTakeHome > 500.0 ->
                roundCents(goal.monthlyNetTakeHome * 12.0 * 1.27)
            else -> 85_000.0
        }

        val emp401kAnnual = roundCents(salary * (cfg.employee401kContributionPercent / 100.0))
        val matchedSalaryPct = min(cfg.employee401kContributionPercent, cfg.employerMatchCapPercentOfSalary)
        val employerMatchAnnual = roundCents(salary * (matchedSalaryPct / 100.0) * (cfg.employerMatchRatePercent / 100.0))
        val maxPossibleMatchAnnual = roundCents(
            salary * (cfg.employerMatchCapPercentOfSalary / 100.0) * (cfg.employerMatchRatePercent / 100.0)
        )
        val unclaimedMatchAnnual = roundCents((maxPossibleMatchAnnual - employerMatchAnnual).coerceAtLeast(0.0))

        val hsaAnnual = roundCents(cfg.annualHsaContributionDollars)

        // Exact PA + Federal Tax Shield Math:
        // - Traditional 401(k) deferral shields Federal marginal income tax (PA 3.07% & Local EIT still apply to 401(k) contributions in PA!)
        // - Payroll-deducted Section 125 HSA shields Federal marginal + 7.65% FICA + PA 3.07% State Income Tax!
        val fedRate = cfg.federalMarginalTaxBracketPercent / 100.0
        val hsaCombinedShieldRate = (cfg.federalMarginalTaxBracketPercent + FICA_PAYROLL_TAX_PCT + PA_STATE_FLAT_TAX_PCT) / 100.0

        val taxSavedOn401kAnnual = roundCents(emp401kAnnual * fedRate)
        val taxSavedOnHsaAnnual = roundCents(hsaAnnual * hsaCombinedShieldRate)
        val totalTaxSavedAnnual = roundCents(taxSavedOn401kAnnual + taxSavedOnHsaAnnual)

        val monthlyGrossContrib = roundCents((emp401kAnnual + hsaAnnual) / 12.0)
        val monthlyMatch = roundCents(employerMatchAnnual / 12.0)
        val monthlyTaxShield = roundCents(totalTaxSavedAnnual / 12.0)
        val trueNetPaycheckCostMonthly = roundCents((monthlyGrossContrib - monthlyTaxShield).coerceAtLeast(0.0))
        val totalMonthlyWealthCreated = roundCents(monthlyGrossContrib + monthlyMatch)

        val instantRoiPct = if (trueNetPaycheckCostMonthly > 0.0) {
            roundCents(((totalMonthlyWealthCreated - trueNetPaycheckCostMonthly) / trueNetPaycheckCostMonthly) * 100.0)
        } else 0.0

        // Compare House-Timeline months if 0% pre-tax vs current pre-tax setting
        val baseHouseMonthly = monthlyHouseSavingsDollars.coerceAtLeast(350.0)
        val hysaMonthlyRate = (goal.hysaApyPercent.coerceIn(0.0, 12.0) / 100.0) / 12.0
        val mWithPreTax = monthsWithCompoundInterest(
            goal.currentSavedAmount,
            cashToClose.totalCashNeeded,
            baseHouseMonthly,
            hysaMonthlyRate,
        )
        val mIfPausedPreTax = monthsWithCompoundInterest(
            goal.currentSavedAmount,
            cashToClose.totalCashNeeded,
            baseHouseMonthly + trueNetPaycheckCostMonthly,
            hysaMonthlyRate,
        )
        val houseDeltaMonths = (mWithPreTax - mIfPausedPreTax).coerceAtLeast(0)

        val (recCode, recHeadline) = when {
            unclaimedMatchAnnual >= 25.0 ->
                "CAPTURE_FREE_MATCH" to "Raise 401(k) from ${String.format(Locale.US, "%.1f%%", cfg.employee401kContributionPercent)} to ${String.format(Locale.US, "%.1f%%", cfg.employerMatchCapPercentOfSalary)} to claim +${fmtWhole(unclaimedMatchAnnual)}/yr of 100% free employer match!"
            employerMatchAnnual > 0.0 ->
                "OPTIMAL_MATCH_CAPTURED" to "100% of free employer match captured (+${fmtWhole(employerMatchAnnual)}/yr)! ${fmtWhole(totalMonthlyWealthCreated)}/mo invested costs only ${fmtWhole(trueNetPaycheckCostMonthly)}/mo net take-home."
            else ->
                "STRONG_TAX_SHIELD" to "Pre-tax 401(k) + HSA shields ${fmtWhole(totalTaxSavedAnnual)}/yr in Federal, FICA & PA 3.07% taxes."
        }

        return PreTax401kAndHsaOptimizerReport(
            config = cfg,
            effectiveGrossAnnualSalaryDollars = salary,
            annualEmployee401kDollars = emp401kAnnual,
            annualFreeEmployerMatchDollars = employerMatchAnnual,
            unclaimedFreeEmployerMatchAnnualDollars = unclaimedMatchAnnual,
            minimumPercentToCaptureFullMatch = cfg.employerMatchCapPercentOfSalary,
            annualHsaContributionDollars = hsaAnnual,
            annualFederalAndPaTaxSavedDollars = totalTaxSavedAnnual,
            monthlyPreTaxGrossSavedDollars = monthlyGrossContrib,
            monthlyEmployerMatchDollars = monthlyMatch,
            monthlyTaxShieldSavingsDollars = monthlyTaxShield,
            trueNetPaycheckCostMonthlyDollars = trueNetPaycheckCostMonthly,
            totalMonthlyWealthCreatedDollars = totalMonthlyWealthCreated,
            instantReturnOnNetPaycheckPercent = instantRoiPct,
            houseTimelineDeltaMonths = houseDeltaMonths,
            recommendationCode = recCode,
            recommendationHeadline = recHeadline,
            paTaxLawNote = "PA Tax Accuracy: Traditional 401(k) shields Federal (${cfg.federalMarginalTaxBracketPercent.toInt()}%) while PA 3.07% still applies; payroll Sec. 125 HSA shields Federal + 7.65% FICA + PA 3.07%!",
        )
    }

    // ------------------------------------------------------------------------
    // 4. DEBT-FREE NEXT-VEHICLE SINKING FUND & AUTO-LOAN PREVENTION PLANNER
    // ------------------------------------------------------------------------

    fun evaluateVehicleSinkingFund(
        rawConfigJson: String?,
        hysaApyPercent: Double,
        activeMortgageRatePercent: Double,
        downPaymentPercent: Double,
        referenceMonth: YearMonth = YearMonth.now(),
    ): VehicleSinkingFundReport {
        val cfg = parseVehicleSinkingConfig(rawConfigJson)
        val remainingMiles = (cfg.targetReplacementMileage - cfg.currentMileage).coerceAtLeast(0)
        val monthsLeft = if (remainingMiles <= 0) {
            1
        } else {
            ((remainingMiles.toDouble() / cfg.annualMilesDriven.coerceAtLeast(1_000).toDouble()) * 12.0)
                .roundToInt()
                .coerceIn(1, 240)
        }
        val replaceDateLbl = referenceMonth.plusMonths(monthsLeft.toLong()).format(monthFmt)
        val netCashNeeded = roundCents(
            (cfg.targetReplacementCashPriceDollars - cfg.expectedTradeInOrSaleDollars).coerceAtLeast(0.0)
        )
        val gap = roundCents((netCashNeeded - cfg.earmarkedVehicleSavingsDollars).coerceAtLeast(0.0))

        // Monthly sinking deposit with HYSA compounding
        val rHysa = (hysaApyPercent.coerceIn(0.0, 12.0) / 100.0) / 12.0
        val reqMonthly = if (gap <= 0.5) {
            0.0
        } else if (rHysa <= 1e-6) {
            roundCents(gap / monthsLeft.toDouble())
        } else {
            val growth = (1.0 + rHysa).pow(monthsLeft.toDouble())
            val fvCurrent = cfg.earmarkedVehicleSavingsDollars * growth
            val shortfall = (netCashNeeded - fvCurrent).coerceAtLeast(0.0)
            val annuity = (growth - 1.0) / rHysa
            roundCents(if (annuity > 0.0) shortfall / annuity else shortfall / monthsLeft.toDouble())
        }

        // Compare against taking an auto loan for netCashNeeded
        val rLoan = (cfg.comparisonAutoLoanAprPercent / 100.0) / 12.0
        val nLoan = cfg.comparisonAutoLoanTermMonths
        val factorLoan = (1.0 + rLoan).pow(nLoan.toDouble())
        val monthlyAutoLoan = if (netCashNeeded <= 0.0) {
            0.0
        } else if (rLoan > 0.0) {
            roundCents(netCashNeeded * (rLoan * factorLoan) / (factorLoan - 1.0))
        } else {
            roundCents(netCashNeeded / nLoan.toDouble())
        }
        val totalLoanPaid = monthlyAutoLoan * nLoan
        val avoidedInterest = roundCents((totalLoanPaid - netCashNeeded).coerceAtLeast(0.0))

        // How much PA home buying power would a monthlyAutoLoan destroy during mortgage underwriting?
        val rMort = (activeMortgageRatePercent.coerceAtLeast(3.0) / 100.0) / 12.0
        val fMort = (1.0 + rMort).pow(360.0)
        val piCapacity = monthlyAutoLoan * 0.78
        val loanPowerLost = if (rMort > 0.0) piCapacity * (fMort - 1.0) / (rMort * fMort) else piCapacity * 360.0
        val ltvFrac = (1.0 - (downPaymentPercent.coerceIn(3.0, 80.0) / 100.0)).coerceAtLeast(0.2)
        val buyingPowerProtected = roundCents(loanPowerLost / ltvFrac)

        val headline = if (gap <= 0.5) {
            "${cfg.vehicleNickname} cash replacement fund (${fmtWhole(netCashNeeded)}) is 100% funded — zero auto-loan risk!"
        } else {
            "Saving ${fmtWhole(reqMonthly)}/mo until $replaceDateLbl avoids a ${fmtWhole(monthlyAutoLoan)}/mo (${String.format(Locale.US, "%.2f%%", cfg.comparisonAutoLoanAprPercent)}) auto loan, saves ${fmtWhole(avoidedInterest)} interest & protects ~${fmtWhole(buyingPowerProtected)} of PA mortgage DTI!"
        }

        return VehicleSinkingFundReport(
            config = cfg,
            remainingMilesLife = remainingMiles,
            projectedMonthsUntilReplacement = monthsLeft,
            projectedReplacementMonthLabel = replaceDateLbl,
            netReplacementCashNeededDollars = netCashNeeded,
            remainingSinkingGapDollars = gap,
            requiredMonthlySinkingDepositDollars = reqMonthly,
            avoidedMonthlyAutoLoanPaymentDollars = monthlyAutoLoan,
            avoidedTotalAutoLoanInterestDollars = avoidedInterest,
            paMortgageBuyingPowerProtectedDollars = buyingPowerProtected,
            underwritingShieldHeadline = headline,
        )
    }

    // ------------------------------------------------------------------------
    // 5. UNIFIED VERIFIED NET-WORTH & MILESTONE DASHBOARD
    //    (DIAMOND SPENDABLE VAULT KEPT STRICTLY ISOLATED!)
    // ------------------------------------------------------------------------

    fun evaluateUnifiedVerifiedNetWorth(
        eligibleAccounts: List<FinancialAccountEntity>,
        threeAcctReport: ThreeAccountSmartBudgetReport,
        homeownerGraduationReport: HomeownerGraduationReport,
        liveMortgageEquityReport: LiveMortgageEquityAndPmiReport,
        rawIsolatedAssetsJson: String?,
    ): UnifiedVerifiedNetWorthReport {
        val realAccounts = eligibleAccounts.filter {
            !it.id.endsWith("_sample") && !it.lastSyncedLabel.contains("sample", ignoreCase = true)
        }
        val hasVerified = realAccounts.isNotEmpty()

        val spendableCheckingAndFun = roundCents(
            realAccounts.filter { it.accountType == "CHECKING" }.sumOf { it.currentBalance.coerceAtLeast(0.0) }
        )
        val savingsAndHouseVault = roundCents(
            realAccounts.filter { it.accountType in setOf("HOUSE_HYSA", "EMERGENCY_SAVINGS") }
                .sumOf { it.currentBalance.coerceAtLeast(0.0) }
        )
        val totalLiquidDiamond = roundCents(spendableCheckingAndFun + savingsAndHouseVault)

        val homeEquity = if (homeownerGraduationReport.isHomeownerModeActive) {
            roundCents(liveMortgageEquityReport.currentHomeEquityDollars.coerceAtLeast(0.0))
        } else 0.0

        val isolatedAssets = parseIsolatedWealthAssets(rawIsolatedAssetsJson)
        val isolatedTotal = roundCents(isolatedAssets.sumOf { it.balanceDollars })

        val activeDebts = roundCents(
            if (hasVerified) threeAcctReport.totalActiveDebtDollars else 0.0
        )

        val unifiedNetWorth = roundCents(
            totalLiquidDiamond + homeEquity + isolatedTotal - activeDebts
        )

        val thresholds = listOf(
            10_000.0 to "$10k Foundation",
            25_000.0 to "$25k Momentum",
            50_000.0 to "$50k House Builder",
            100_000.0 to "$100k Six-Figure Club",
            250_000.0 to "$250k Quarter-Million",
            500_000.0 to "$500k Half-Million",
            1_000_000.0 to "$1M Freedom Club",
        )

        val badges = thresholds.map { (target, label) ->
            val unlocked = unifiedNetWorth + 0.01 >= target
            val prog = if (unifiedNetWorth <= 0.0) 0f else (unifiedNetWorth / target).toFloat().coerceIn(0f, 1f)
            NetWorthMilestoneBadge(
                targetDollars = target,
                label = label,
                isUnlocked = unlocked,
                progressFraction = prog,
            )
        }

        val unlockedCnt = badges.count { it.isUnlocked }
        val nextBadge = badges.firstOrNull { !it.isUnlocked } ?: badges.last()
        val prevTarget = if (unlockedCnt > 0) badges[min(unlockedCnt - 1, badges.lastIndex)].targetDollars else 0.0
        val span = (nextBadge.targetDollars - prevTarget).coerceAtLeast(1.0)
        val progToNext = if (nextBadge.isUnlocked) {
            1f
        } else {
            ((unifiedNetWorth - prevTarget).coerceAtLeast(0.0) / span).toFloat().coerceIn(0f, 1f)
        }
        val remToNext = roundCents((nextBadge.targetDollars - unifiedNetWorth).coerceAtLeast(0.0))

        val headline = if (!hasVerified && isolatedAssets.isEmpty() && homeEquity <= 0.0) {
            "Link your real Diamond accounts (and optionally log isolated 401(k)/HSA balances) to track verified Net-Worth milestones."
        } else {
            "Verified Net Worth: ${fmtWhole(unifiedNetWorth)} (${unlockedCnt}/${badges.size} milestones unlocked · Diamond Spendable Budget 100% isolated from retirement/equity)."
        }

        return UnifiedVerifiedNetWorthReport(
            hasVerifiedDiamondAccounts = hasVerified,
            spendableDiamondCheckingAndFunDollars = spendableCheckingAndFun,
            verifiedDiamondSavingsAndHouseVaultDollars = savingsAndHouseVault,
            totalVerifiedLiquidDiamondDollars = totalLiquidDiamond,
            verifiedHomeEquityDollars = homeEquity,
            isolatedRetirementAndLongTermDollars = isolatedTotal,
            isolatedAssets = isolatedAssets,
            totalActiveNonMortgageDebtDollars = activeDebts,
            unifiedNetWorthDollars = unifiedNetWorth,
            isSpendableBudgetStrictlyIsolated = true,
            milestones = badges,
            unlockedMilestonesCount = unlockedCnt,
            nextMilestoneLabel = nextBadge.label,
            nextMilestoneTargetDollars = nextBadge.targetDollars,
            remainingToNextMilestoneDollars = remToNext,
            progressToNextMilestoneFraction = progToNext,
            summaryHeadline = headline,
        )
    }

    // ------------------------------------------------------------------------
    // 6. PASSIVE-YIELD COVERAGE & "BILLS INDEPENDENCE RATIO" METER
    // ------------------------------------------------------------------------

    fun evaluatePassiveYieldIndependence(
        eligibleAccounts: List<FinancialAccountEntity>,
        recurringBills: List<RecurringBillEntity>,
        threeAcctReport: ThreeAccountSmartBudgetReport,
        smartCheckbookReport: SmartCheckbookBudgetPlanReport,
        isolatedAssets: List<IsolatedWealthAsset>,
        defaultHysaApyPercent: Double,
    ): PassiveYieldIndependenceReport {
        val realAccounts = eligibleAccounts.filter {
            !it.id.endsWith("_sample") && !it.lastSyncedLabel.contains("sample", ignoreCase = true)
        }

        var totalPrincipal = 0.0
        var annualYield = 0.0

        realAccounts
            .filter { it.accountType in setOf("HOUSE_HYSA", "EMERGENCY_SAVINGS", "CHECKING") && it.currentBalance > 0.0 }
            .forEach { acct ->
                val effectiveApr = when {
                    acct.aprPercent > 0.0 -> acct.aprPercent
                    acct.accountType in setOf("HOUSE_HYSA", "EMERGENCY_SAVINGS") -> defaultHysaApyPercent.coerceAtLeast(3.5)
                    else -> 0.0
                }
                if (effectiveApr > 0.0) {
                    totalPrincipal += acct.currentBalance
                    annualYield += acct.currentBalance * (effectiveApr / 100.0)
                }
            }

        isolatedAssets
            .filter { it.balanceDollars > 0.0 && it.annualYieldOrDividendPercent > 0.0 }
            .forEach { asset ->
                totalPrincipal += asset.balanceDollars
                annualYield += asset.balanceDollars * (asset.annualYieldOrDividendPercent / 100.0)
            }

        val roundedPrincipal = roundCents(totalPrincipal)
        val roundedAnnualYield = roundCents(annualYield)
        val monthlyYield = roundCents(roundedAnnualYield / 12.0)
        val dailyYield = roundCents(roundedAnnualYield / 365.0)
        val weightedApr = if (roundedPrincipal > 0.0) roundCents((roundedAnnualYield / roundedPrincipal) * 100.0) else 0.0

        val realBills = if (realAccounts.isNotEmpty() || smartCheckbookReport.hasRealCheckbookHistory) {
            recurringBills.filterNot { it.id in seedSampleBillIds }.filter { it.amount > 0.0 }
        } else emptyList()

        val essentialMonthlyDenominator = when {
            smartCheckbookReport.smartMonthlyNeedsDollars > 0.0 -> smartCheckbookReport.smartMonthlyNeedsDollars
            threeAcctReport.monthlyBillsTransferDollars > 0.0 -> threeAcctReport.monthlyBillsTransferDollars
            realBills.isNotEmpty() -> realBills.sumOf { it.amount }
            else -> 2_000.0
        }

        val ratioPct = roundCents(((monthlyYield / essentialMonthlyDenominator.coerceAtLeast(1.0)) * 100.0).coerceAtLeast(0.0))

        // Greedy match real recurring bills smallest -> largest to show exact bills permanently paid by passive dividends!
        val sortedBills = realBills.sortedBy { it.amount }
        var yieldPoolLeft = monthlyYield
        val chips = mutableListOf<CoveredBillChip>()
        var nextBillTitle: String? = null
        var nextBillGapMonthly = 0.0

        for (bill in sortedBills) {
            if (yieldPoolLeft + 0.01 >= bill.amount) {
                yieldPoolLeft -= bill.amount
                chips.add(CoveredBillChip(bill.title, roundCents(bill.amount), true))
            } else {
                if (nextBillTitle == null) {
                    nextBillTitle = bill.title
                    nextBillGapMonthly = (bill.amount - yieldPoolLeft).coerceAtLeast(0.0)
                }
                chips.add(CoveredBillChip(bill.title, roundCents(bill.amount), false))
            }
        }

        val refApr = (if (weightedApr > 0.5) weightedApr else defaultHysaApyPercent.coerceAtLeast(4.0)) / 100.0
        val addPrincipalForNextBill = if (nextBillGapMonthly > 0.0 && refApr > 0.0) {
            roundCents((nextBillGapMonthly * 12.0) / refApr)
        } else 0.0

        val coveredCnt = chips.count { it.isFullyCoveredByPassiveYield }
        val headline = when {
            roundedPrincipal <= 0.0 ->
                "Add or sync your HYSA / dividend balances to see which monthly bills your passive interest already pays for forever."
            coveredCnt > 0 ->
                "Passive yield (${fmtWhole(monthlyYield)}/mo · ${fmtWhole(roundedAnnualYield)}/yr) permanently covers ${String.format(Locale.US, "%.1f%%", ratioPct)} of essential bills — paying $coveredCnt recurring bill(s) forever!"
            else ->
                "Earning ${fmtWhole(monthlyYield)}/mo (${fmtWhole(roundedAnnualYield)}/yr at ${String.format(Locale.US, "%.2f%%", weightedApr)} APY) -> covers ${String.format(Locale.US, "%.1f%%", ratioPct)} of monthly essentials."
        }

        return PassiveYieldIndependenceReport(
            totalYieldBearingPrincipalDollars = roundedPrincipal,
            weightedAverageYieldAprPercent = weightedApr,
            annualPassiveYieldDollars = roundedAnnualYield,
            monthlyPassiveYieldDollars = monthlyYield,
            dailyPassiveYieldDollars = dailyYield,
            verifiedEssentialMonthlyBillsDollars = roundCents(essentialMonthlyDenominator),
            billsIndependenceRatioPercent = ratioPct,
            permanentlyCoveredBills = chips,
            permanentlyCoveredBillsCount = coveredCnt,
            nextBillToConquerTitle = nextBillTitle,
            additionalSavingsNeededForNextBillDollars = addPrincipalForNextBill,
            summaryHeadline = headline,
        )
    }

    // ------------------------------------------------------------------------
    // 7. v6.0 INTERACTIVE MASTER LIFE-MILESTONE TIMELINE
    // ------------------------------------------------------------------------

    fun evaluateMasterLifeMilestoneTimeline(
        goal: HouseGoalEntity,
        waterfallReport: MultiGoalSavingsWaterfallReport,
        threeAcctReport: ThreeAccountSmartBudgetReport,
        homeownerGraduationReport: HomeownerGraduationReport,
        liveMortgageEquityReport: LiveMortgageEquityAndPmiReport,
        extraMonthlyMortgagePrincipalPreviewDollars: Double = 0.0,
        referenceMonth: YearMonth = YearMonth.now(),
    ): MasterLifeMilestoneTimelineReport {
        val extraPreview = extraMonthlyMortgagePrincipalPreviewDollars.coerceIn(0.0, 10_000.0)
        val byKey = waterfallReport.stages.associateBy { it.stageKey }

        val s1 = byKey["STARTER_SHIELD"]
        val s3 = byKey["THREE_MONTH_RUNWAY"]
        val s4 = byKey["PA_HOUSE_VAULT"]

        // Consumer Debt-Free Date (all active non-mortgage debts)
        val allDebtsClear = threeAcctReport.activeDebts.isEmpty()
        val debtFreeMonths = if (allDebtsClear) 0 else threeAcctReport.projectedMonthsToDebtFree.coerceAtLeast(1)
        val debtFreeLbl = if (allDebtsClear) "Achieved ✓" else referenceMonth.plusMonths(debtFreeMonths.toLong()).format(monthFmt)

        // House Keys offset (0 if already graduated to Homeowner Mode!)
        val isGraduated = homeownerGraduationReport.isHomeownerModeActive
        val houseKeysMonths = when {
            isGraduated -> 0
            s4 != null -> s4.projectedMonthsFromNow
            else -> 24
        }
        val houseKeysLbl = if (isGraduated) "Keys Owned ✓" else referenceMonth.plusMonths(houseKeysMonths.toLong()).format(monthFmt)

        // Mortgage Amortization Simulation (from HouseKeys month forward, or from current Homeowner balance)
        val homePrice = if (isGraduated && liveMortgageEquityReport.homeValueForEquityDollars > 25_000.0) {
            liveMortgageEquityReport.homeValueForEquityDollars
        } else {
            goal.targetHomePrice.coerceAtLeast(150_000.0)
        }
        val startLoanPrincipal = if (isGraduated && liveMortgageEquityReport.currentRemainingPrincipalDollars > 1_000.0) {
            liveMortgageEquityReport.currentRemainingPrincipalDollars
        } else {
            roundCents(homePrice * (1.0 - (goal.downPaymentPercent.coerceIn(3.0, 80.0) / 100.0)))
        }
        val mortRatePct = if (isGraduated && homeownerGraduationReport.effectiveProfile.closedInterestRatePercent > 0.5) {
            homeownerGraduationReport.effectiveProfile.closedInterestRatePercent
        } else if (goal.loanTermYears == 15) {
            goal.mortgageRate15Yr.coerceAtLeast(3.0)
        } else {
            goal.mortgageRate30Yr.coerceAtLeast(3.0)
        }
        val termMonths = if (isGraduated) {
            liveMortgageEquityReport.remainingMonthsToFullPayoff.coerceIn(12, 360)
        } else {
            (if (goal.loanTermYears == 15) 180 else 360)
        }

        val baseSim = simulateMortgageTimeline(
            startPrincipal = startLoanPrincipal,
            homeValue = homePrice,
            annualRatePct = mortRatePct,
            termMonths = termMonths,
            extraMonthlyPrincipal = 0.0,
        )
        val accelSim = simulateMortgageTimeline(
            startPrincipal = startLoanPrincipal,
            homeValue = homePrice,
            annualRatePct = mortRatePct,
            termMonths = termMonths,
            extraMonthlyPrincipal = extraPreview,
        )

        val pmiDropMonthsFromNow = houseKeysMonths + accelSim.monthsTo78Ltv
        val mortgageFreeMonthsFromNow = houseKeysMonths + accelSim.monthsToPayoff
        val monthsShaved = (baseSim.monthsToPayoff - accelSim.monthsToPayoff).coerceAtLeast(0)
        val pmiMonthsShaved = (baseSim.monthsTo78Ltv - accelSim.monthsTo78Ltv).coerceAtLeast(0)
        val interestSaved = roundCents((baseSim.totalInterest - accelSim.totalInterest).coerceAtLeast(0.0))

        val estMonthlyPmi = roundCents((startLoanPrincipal * (goal.pmiRatePercent.coerceAtLeast(0.45) / 100.0)) / 12.0)
        val alreadyUnder78Ltv = startLoanPrincipal <= homePrice * 0.78 + 1.0

        val rawNodes = listOf(
            Triple(
                "STARTER_SHIELD",
                s1?.projectedMonthsFromNow ?: 0,
                MasterLifeMilestoneNode(
                    stepNumber = 1,
                    key = "STARTER_SHIELD",
                    title = "Starter Emergency Shield Funded",
                    projectedDateLabel = s1?.projectedCompletionMonthLabel ?: "Funded ✓",
                    monthsFromNow = s1?.projectedMonthsFromNow ?: 0,
                    dollarHighlightLabel = fmtWhole(s1?.targetDollars ?: 1_000.0),
                    detailNote = "Protects Checking & stops unexpected bills from ever creating new card debt.",
                    isAchieved = s1?.statusCode == "COMPLETED",
                ),
            ),
            Triple(
                "DEBT_FREE",
                debtFreeMonths,
                MasterLifeMilestoneNode(
                    stepNumber = 2,
                    key = "DEBT_FREE",
                    title = "100% Consumer Debt-Free Day",
                    projectedDateLabel = debtFreeLbl,
                    monthsFromNow = debtFreeMonths,
                    dollarHighlightLabel = if (allDebtsClear) "$0 Debt" else "+${fmtWhole(threeAcctReport.totalMinMonthlyDebtPaymentsDollars)}/mo Freed",
                    detailNote = if (allDebtsClear) {
                        "Zero credit-card or installment debt dragging down DTI or cash flow."
                    } else {
                        "Eliminates ${fmtWhole(threeAcctReport.totalActiveDebtDollars)} across ${threeAcctReport.activeDebts.size} debt(s) & rolls freed payments into Savings."
                    },
                    isAchieved = allDebtsClear,
                ),
            ),
            Triple(
                "EMERGENCY_RUNWAY",
                s3?.projectedMonthsFromNow ?: 0,
                MasterLifeMilestoneNode(
                    stepNumber = 3,
                    key = "EMERGENCY_RUNWAY",
                    title = "Full 3-Month Essential Emergency Runway",
                    projectedDateLabel = s3?.projectedCompletionMonthLabel ?: "Funded ✓",
                    monthsFromNow = s3?.projectedMonthsFromNow ?: 0,
                    dollarHighlightLabel = fmtWhole(s3?.targetDollars ?: 6_600.0),
                    detailNote = "3 full months of verified bills & essentials safely ring-fenced from House closing wire.",
                    isAchieved = s3?.statusCode == "COMPLETED",
                ),
            ),
            Triple(
                "PA_HOUSE_KEYS",
                houseKeysMonths,
                MasterLifeMilestoneNode(
                    stepNumber = 4,
                    key = "PA_HOUSE_KEYS",
                    title = "Pennsylvania House Closing & Keys Day",
                    projectedDateLabel = houseKeysLbl,
                    monthsFromNow = houseKeysMonths,
                    dollarHighlightLabel = fmtWhole(homePrice),
                    detailNote = if (isGraduated) {
                        "Graduated to Homeowner Mode — actively building equity!"
                    } else {
                        "Full down payment + PA transfer tax + closing costs + post-close reserve funded."
                    },
                    isAchieved = isGraduated || (s4?.statusCode == "COMPLETED"),
                ),
            ),
            Triple(
                "PMI_78_DROP",
                if (alreadyUnder78Ltv && isGraduated) 0 else pmiDropMonthsFromNow,
                MasterLifeMilestoneNode(
                    stepNumber = 5,
                    key = "PMI_78_DROP",
                    title = "78% LTV Automatic PMI Drop",
                    projectedDateLabel = when {
                        alreadyUnder78Ltv && isGraduated -> "No PMI ✓"
                        alreadyUnder78Ltv -> "$houseKeysLbl (20%+ Down — No PMI!)"
                        else -> referenceMonth.plusMonths(pmiDropMonthsFromNow.toLong()).format(monthFmt)
                    },
                    monthsFromNow = if (alreadyUnder78Ltv && isGraduated) 0 else pmiDropMonthsFromNow,
                    dollarHighlightLabel = if (alreadyUnder78Ltv) "$0/mo PMI" else "+${fmtWhole(estMonthlyPmi)}/mo Freed",
                    detailNote = if (alreadyUnder78Ltv) {
                        "Loan starts at <= 78–80% LTV — zero private mortgage insurance wasted!"
                    } else {
                        "Federal Homeowners Protection Act auto-terminates PMI at 78% LTV${if (pmiMonthsShaved > 0) " ($pmiMonthsShaved mo earlier with extra principal)" else ""}."
                    },
                    isAchieved = alreadyUnder78Ltv && isGraduated,
                ),
            ),
            Triple(
                "MORTGAGE_FREE",
                mortgageFreeMonthsFromNow,
                MasterLifeMilestoneNode(
                    stepNumber = 6,
                    key = "MORTGAGE_FREE",
                    title = "100% Mortgage-Free Homeownership",
                    projectedDateLabel = referenceMonth.plusMonths(mortgageFreeMonthsFromNow.toLong()).format(monthFmt),
                    monthsFromNow = mortgageFreeMonthsFromNow,
                    dollarHighlightLabel = if (interestSaved >= 100.0) {
                        "Saves ${fmtWhole(interestSaved)} Interest"
                    } else {
                        "Paid Off Free & Clear"
                    },
                    detailNote = if (monthsShaved > 0) {
                        "Adding +${fmtWhole(extraPreview)}/mo principal shaves ${monthsShaved / 12}y ${monthsShaved % 12}m off your mortgage & saves ${fmtWhole(interestSaved)}!"
                    } else {
                        "Final mortgage dollar retired — your home is owned 100% free & clear."
                    },
                    isAchieved = startLoanPrincipal <= 1.0 && isGraduated,
                ),
            ),
        )

        val sortedNodes = rawNodes
            .sortedWith(compareBy<Triple<String, Int, MasterLifeMilestoneNode>> { it.second }.thenBy { it.third.stepNumber })
            .mapIndexed { idx, triple -> triple.third.copy(stepNumber = idx + 1) }

        val headline = if (extraPreview > 0.0 && monthsShaved > 0) {
            "Master Timeline active: +${fmtWhole(extraPreview)}/mo extra mortgage principal shaves ${monthsShaved / 12}y ${monthsShaved % 12}m & saves ${fmtWhole(interestSaved)} lifetime interest!"
        } else {
            "6 chronological milestones united from your live Checkbook, Debt-Kill, HYSA & PA Mortgage math."
        }

        return MasterLifeMilestoneTimelineReport(
            extraMonthlyMortgagePrincipalPreviewDollars = extraPreview,
            nodes = sortedNodes,
            monthsShavedOffMortgageByExtraPrincipal = monthsShaved,
            mortgageInterestSavedByExtraPrincipalDollars = interestSaved,
            pmiMonthsShavedByExtraPrincipal = pmiMonthsShaved,
            timelineSummaryHeadline = headline,
        )
    }

    private data class MortgageTimelineSim(
        val monthsTo78Ltv: Int,
        val monthsToPayoff: Int,
        val totalInterest: Double,
    )

    private fun simulateMortgageTimeline(
        startPrincipal: Double,
        homeValue: Double,
        annualRatePct: Double,
        termMonths: Int,
        extraMonthlyPrincipal: Double,
    ): MortgageTimelineSim {
        if (startPrincipal <= 1.0) return MortgageTimelineSim(0, 0, 0.0)
        val r = (annualRatePct.coerceAtLeast(1.0) / 100.0) / 12.0
        val n = termMonths.coerceAtLeast(12)
        val factor = (1.0 + r).pow(n.toDouble())
        val basePi = if (r > 0.0) startPrincipal * (r * factor) / (factor - 1.0) else startPrincipal / n.toDouble()

        val ltv78Ceiling = homeValue * 0.78
        var bal = startPrincipal
        var months = 0
        var m78: Int? = if (bal <= ltv78Ceiling) 0 else null
        var totInt = 0.0

        while (bal > 0.5 && months < 480) {
            months++
            val interest = bal * r
            totInt += interest
            val scheduledPrin = (basePi - interest).coerceAtLeast(10.0)
            val totalPrin = min(bal, scheduledPrin + extraMonthlyPrincipal.coerceAtLeast(0.0))
            bal -= totalPrin
            if (m78 == null && bal <= ltv78Ceiling) {
                m78 = months
            }
        }
        return MortgageTimelineSim(
            monthsTo78Ltv = m78 ?: months,
            monthsToPayoff = months,
            totalInterest = roundCents(totInt),
        )
    }
}
