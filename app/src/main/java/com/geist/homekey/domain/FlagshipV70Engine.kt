package com.geist.homekey.domain

import com.geist.homekey.data.BudgetCategoryEntity
import com.geist.homekey.data.BudgetTransactionEntity
import com.geist.homekey.data.FinancialAccountEntity
import com.geist.homekey.data.HouseGoalEntity
import com.geist.homekey.data.SavedPropertyEntity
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
// CHAPTER 2 · WAVE 10 (v7.0.0 🌟 MAJOR UPGRADE #2)
// AUTONOMOUS OFFLINE FINANCIAL DIGITAL-TWIN & 30-YEAR LIFE SIMULATOR
// 1. 30-Year Offline Financial Digital-Twin & Stress-Scenario Simulator
// 2. "What-If Life Decision" Sandbox Studio (Side-by-Side vs. Live Baseline)
// 3. Universal "Next Best $100 / $1,000" Mathematical ROI Router
// 4. Automated Monthly "Personal CFO Briefing" Executive Model (for 2-Page PDF)
// 5. Direct Pixel-to-Pixel Local Wi-Fi Encrypted Household Sync (AES-256-GCM)
// 6. Pixel Watch 4 v7.0 Offline Store-and-Forward Idempotency Support
// 7. Custom Local Money-Rule & Trigger Studio ("No-Code Autopilot Rules")
// ============================================================================

// 1. 30-Year Offline Financial Digital-Twin & Stress-Scenario Simulator
data class DigitalTwinCheckpointYear(
    val yearOffset: Int, // 1, 3, 5, 10, 15, 20, 30
    val calendarYear: Int,
    val liquidCashAndHysaDollars: Double,
    val remainingConsumerDebtDollars: Double,
    val homeEquityDollars: Double,
    val remainingMortgagePrincipalDollars: Double,
    val cumulativeRetirementAndWealthDollars: Double,
    val totalNetWorthDollars: Double,
    val ownsHomeAtCheckpoint: Boolean,
    val isMortgageFreeAtCheckpoint: Boolean,
)

data class DigitalTwinScenarioTrack(
    val scenarioKey: String, // BASELINE | ACCELERATED | TOUGH_YEAR_STRESS
    val label: String,
    val subtitle: String,
    val checkpoints: List<DigitalTwinCheckpointYear>,
    val debtFreeMonthOffset: Int,
    val housePurchaseMonthOffset: Int,
    val pmiDropMonthOffset: Int,
    val mortgageFreeMonthOffset: Int,
    val year10NetWorthDollars: Double,
    val year30NetWorthDollars: Double,
    val survivedStressWithZeroMissedBills: Boolean,
    val lowestLiquidCashDuring30YrDollars: Double,
)

data class ThirtyYearDigitalTwinReport(
    val selectedScenarioKey: String,
    val baselineTrack: DigitalTwinScenarioTrack,
    val acceleratedTrack: DigitalTwinScenarioTrack,
    val toughYearStressTrack: DigitalTwinScenarioTrack,
    val acceleratedVsBaseline30YrGainDollars: Double,
    val acceleratedMonthsSavedToMortgageFree: Int,
    val statusHeadline: String,
)

// 2. "What-If Life Decision" Sandbox Studio
data class WhatIfLifeDecisionConfig(
    val presetName: String = "Career / Commute Upgrade",
    val monthlyNetIncomeDeltaDollars: Double = 450.0,
    val partnerMonthlyNetDeltaDollars: Double = 0.0,
    val monthlyCommuteOrAutoDeltaDollars: Double = -60.0,
    val monthlyFamilyOrChildcareDeltaDollars: Double = 0.0,
    val oneTimeRenoOrMoveOutlayDollars: Double = 0.0,
    val extraMonthlyMortgageOrSavingsDollars: Double = 250.0,
)

data class WhatIfLifeDecisionReport(
    val config: WhatIfLifeDecisionConfig,
    val baselineMonthlySurplusDollars: Double,
    val whatIfMonthlySurplusDollars: Double,
    val netMonthlyCashFlowDeltaDollars: Double,
    val baselineHouseKeysMonths: Int,
    val whatIfHouseKeysMonths: Int,
    val baselineYear10NetWorthDollars: Double,
    val whatIfYear10NetWorthDollars: Double,
    val baselineYear30NetWorthDollars: Double,
    val whatIfYear30NetWorthDollars: Double,
    val thirtyYearNetWorthDeltaDollars: Double,
    val verdictCode: String, // GREEN_LIGHT_UPGRADE | NEUTRAL_TRADEOFF | CAUTION_CASHFLOW_SQUEEZE
    val statusHeadline: String,
)

// 3. Universal "Next Best $100 / $1,000" Mathematical ROI Router
data class RankedRoiDestination(
    val rank: Int,
    val key: String,
    val title: String,
    val effectiveAnnualizedRoiPercent: Double,
    val guaranteedOrRiskAdjustedTag: String,
    val remainingCapacityDollars: Double,
    val firstYearDollarGainOn1000: Double,
    val actionDeepLinkToolOrTab: String,
    val rationale: String,
)

data class NextBestDollarRoiReport(
    val rankedDestinations: List<RankedRoiDestination>,
    val bestForNext100Title: String,
    val bestForNext100RoiPercent: Double,
    val bestForNext1000Title: String,
    val bestForNext1000RoiPercent: Double,
    val statusHeadline: String,
)

// 4. Automated Monthly "Personal CFO Briefing" Multi-Page PDF Summary
data class PersonalCfoBriefingSummary(
    val monthKey: String,
    val threeAccountExecutionScoreOutOf100: Int,
    val executionGradeLabel: String,
    val monthlyVerifiedIncomeDollars: Double,
    val monthlyVerifiedSpendDollars: Double,
    val monthlySavingsRatePercent: Double,
    val topNextDollarMoveHeadline: String,
    val year10BaselineNetWorthDollars: Double,
    val year30BaselineNetWorthDollars: Double,
    val statusHeadline: String,
)

// 5. Direct Pixel-to-Pixel Local Wi-Fi Encrypted Household Sync
data class P2pHouseholdSyncPacket(
    val senderDeviceLabel: String,
    val buyerANickname: String,
    val buyerBNickname: String,
    val householdSplitMode: String,
    val householdSplitCustomBuyerAPct: String,
    val householdSharedUtilitiesMonthlyDollars: String,
    val dualBuyerTourRatingsJson: String,
    val savedProperties: List<SavedPropertyEntity>,
    val exportedAtEpochMs: Long,
)

data class P2pHouseholdSyncStatus(
    val localPhoneLanIp: String,
    val localLanPort: Int,
    val partnerPixelIp: String,
    val hasSyncPassphraseConfigured: Boolean,
    val shareableHomesCount: Int,
    val lastSyncSummaryLabel: String,
)

// 7. Custom Local Money-Rule & Trigger Studio ("No-Code Autopilot Rules")
data class LocalAutopilotMoneyRule(
    val id: String,
    val name: String,
    val ruleKind: String, // MERCHANT_AMOUNT_CATEGORY | PAYCHECK_EXCESS_SPLIT | MID_MONTH_CATEGORY_PACE_ALERT
    val merchantContains: String = "",
    val thresholdDollars: Double = 25.0,
    val beforeDayOfMonth: Int = 15,
    val targetCategoryId: String = "cat_transport",
    val excessToWealthPercent: Int = 80,
    val enabled: Boolean = true,
)

data class TriggeredAutopilotRuleHit(
    val ruleId: String,
    val ruleName: String,
    val ruleKind: String,
    val matchingTxCount: Int,
    val actionableSummary: String,
)

data class LocalMoneyRuleStudioReport(
    val rules: List<LocalAutopilotMoneyRule>,
    val activeRulesCount: Int,
    val triggeredHits: List<TriggeredAutopilotRuleHit>,
    val retroactiveCategoryMatchesCount: Int,
    val statusHeadline: String,
)

data class Wave10DigitalTwinMajorBundle(
    val digitalTwinReport: ThirtyYearDigitalTwinReport,
    val whatIfSandboxReport: WhatIfLifeDecisionReport,
    val nextDollarRoiReport: NextBestDollarRoiReport,
    val personalCfoSummary: PersonalCfoBriefingSummary,
    val p2pHouseholdSyncStatus: P2pHouseholdSyncStatus,
    val localMoneyRulesReport: LocalMoneyRuleStudioReport,
)

object FlagshipV70Engine {

    private fun roundCents(v: Double): Double = (v * 100.0).roundToLong() / 100.0
    private fun fmtWhole(v: Double): String = String.format(Locale.US, "$%,.0f", v)

    fun evaluateWave10DigitalTwinMajor(
        goal: HouseGoalEntity,
        cashToClose: CashToCloseBreakdown,
        eligibleAccounts: List<FinancialAccountEntity>,
        allEligibleTransactions: List<BudgetTransactionEntity>,
        monthTransactions: List<BudgetTransactionEntity>,
        categories: List<BudgetCategoryEntity>,
        savedProperties: List<SavedPropertyEntity>,
        threeAcctReport: ThreeAccountSmartBudgetReport,
        smartCheckbookReport: SmartCheckbookBudgetPlanReport,
        homeownerGraduationReport: HomeownerGraduationReport,
        liveMortgageEquityReport: LiveMortgageEquityAndPmiReport,
        azeoReport: AzeoStatementTimingReport,
        wave5Wealth: Wave5WealthAndFreedomBundle,
        selectedScenarioKey: String = "BASELINE",
        rawWhatIfConfigJson: String? = "{}",
        rawLocalMoneyRulesJson: String? = "[]",
        localPhoneLanIp: String = "",
        partnerPixelIp: String = "",
        hasP2pPassphraseConfigured: Boolean = false,
        lastP2pSyncSummary: String = "",
        selectedMonthKey: String = YearMonth.now().toString(),
        today: LocalDate = LocalDate.now(),
    ): Wave10DigitalTwinMajorBundle {
        val realTxs = allEligibleTransactions.filter { SmartCheckbookBudgetEngine.isRealNonSampleTransaction(it) }

        val twinRep = evaluateThirtyYearDigitalTwin(
            goal = goal,
            cashToClose = cashToClose,
            eligibleAccounts = eligibleAccounts,
            threeAcctReport = threeAcctReport,
            smartCheckbookReport = smartCheckbookReport,
            homeownerGraduationReport = homeownerGraduationReport,
            liveMortgageEquityReport = liveMortgageEquityReport,
            wave5Wealth = wave5Wealth,
            selectedScenarioKey = selectedScenarioKey,
            startYear = today.year,
        )

        val whatIfRep = evaluateWhatIfLifeDecisionSandbox(
            rawConfigJson = rawWhatIfConfigJson,
            goal = goal,
            cashToClose = cashToClose,
            eligibleAccounts = eligibleAccounts,
            threeAcctReport = threeAcctReport,
            smartCheckbookReport = smartCheckbookReport,
            homeownerGraduationReport = homeownerGraduationReport,
            liveMortgageEquityReport = liveMortgageEquityReport,
            wave5Wealth = wave5Wealth,
            baselineTrack = twinRep.baselineTrack,
            startYear = today.year,
        )

        val roiRep = evaluateUniversalNextBestDollarRoi(
            goal = goal,
            eligibleAccounts = eligibleAccounts,
            threeAcctReport = threeAcctReport,
            homeownerGraduationReport = homeownerGraduationReport,
            liveMortgageEquityReport = liveMortgageEquityReport,
            azeoReport = azeoReport,
            wave5Wealth = wave5Wealth,
        )

        val rulesRep = evaluateLocalMoneyRuleStudio(
            rawRulesJson = rawLocalMoneyRulesJson,
            realTransactions = realTxs,
            monthTransactions = monthTransactions.filter { SmartCheckbookBudgetEngine.isRealNonSampleTransaction(it) },
            categories = categories,
            today = today,
        )

        val cfoSummary = buildPersonalCfoBriefingSummary(
            selectedMonthKey = selectedMonthKey,
            threeAcctReport = threeAcctReport,
            smartCheckbookReport = smartCheckbookReport,
            monthTransactions = monthTransactions.filter { SmartCheckbookBudgetEngine.isRealNonSampleTransaction(it) },
            roiRep = roiRep,
            twinRep = twinRep,
        )

        val realHomesCount = savedProperties.count { !it.id.startsWith("prop_sample_") }
        val p2pStatus = P2pHouseholdSyncStatus(
            localPhoneLanIp = localPhoneLanIp,
            localLanPort = 19519,
            partnerPixelIp = partnerPixelIp.trim(),
            hasSyncPassphraseConfigured = hasP2pPassphraseConfigured,
            shareableHomesCount = if (realHomesCount > 0) realHomesCount else savedProperties.size,
            lastSyncSummaryLabel = lastP2pSyncSummary.ifBlank {
                "Zero-Server AES-256-GCM Wi-Fi Sync ready on port 19519"
            },
        )

        return Wave10DigitalTwinMajorBundle(
            digitalTwinReport = twinRep,
            whatIfSandboxReport = whatIfRep,
            nextDollarRoiReport = roiRep,
            personalCfoSummary = cfoSummary,
            p2pHouseholdSyncStatus = p2pStatus,
            localMoneyRulesReport = rulesRep,
        )
    }

    // ------------------------------------------------------------------------
    // 1. 30-YEAR OFFLINE FINANCIAL DIGITAL-TWIN & STRESS-SCENARIO SIMULATOR
    // ------------------------------------------------------------------------

    fun evaluateThirtyYearDigitalTwin(
        goal: HouseGoalEntity,
        cashToClose: CashToCloseBreakdown,
        eligibleAccounts: List<FinancialAccountEntity>,
        threeAcctReport: ThreeAccountSmartBudgetReport,
        smartCheckbookReport: SmartCheckbookBudgetPlanReport,
        homeownerGraduationReport: HomeownerGraduationReport,
        liveMortgageEquityReport: LiveMortgageEquityAndPmiReport,
        wave5Wealth: Wave5WealthAndFreedomBundle,
        selectedScenarioKey: String = "BASELINE",
        startYear: Int = LocalDate.now().year,
    ): ThirtyYearDigitalTwinReport {
        val baseMonthlyNet = smartCheckbookReport.verifiedCheckbookMonthlyIncomeDollars.takeIf { it > 500.0 }
            ?: threeAcctReport.verifiedMonthlyTakeHomeDollars.takeIf { it > 500.0 }
            ?: goal.monthlyNetTakeHome.coerceAtLeast(3_800.0)

        val baseMonthlySurplus = threeAcctReport.monthlySavingsTransferDollars.takeIf { it > 100.0 }
            ?: smartCheckbookReport.totalMonthlyWealthBuildDollars.takeIf { it > 100.0 }
            ?: goal.plannedMonthlyContribution.coerceAtLeast(600.0)

        val startLiquidCash = eligibleAccounts
            .filter { it.accountType in setOf("CHECKING", "HOUSE_HYSA", "EMERGENCY_SAVINGS") }
            .sumOf { it.currentBalance.coerceAtLeast(0.0) }
            .takeIf { it > 0.0 }
            ?: goal.currentSavedAmount.coerceAtLeast(0.0)

        val startDebt = threeAcctReport.totalActiveDebtDollars.coerceAtLeast(0.0)
        val weightedDebtApr = if (threeAcctReport.activeDebts.isNotEmpty() && startDebt > 0.0) {
            threeAcctReport.activeDebts.sumOf { it.balanceDollars * it.aprPercent } / startDebt
        } else 18.5
        val baseDebtMinPayments = threeAcctReport.activeDebts.sumOf { it.minimumMonthlyPaymentDollars }

        val startIsolatedRetirement = wave5Wealth.unifiedNetWorthReport.isolatedRetirementAndLongTermDollars
        val monthlyRetirementContrib = (wave5Wealth.preTax401kHsaReport.annualEmployee401kDollars / 12.0) +
            (wave5Wealth.preTax401kHsaReport.annualFreeEmployerMatchDollars / 12.0) +
            (wave5Wealth.preTax401kHsaReport.annualHsaContributionDollars / 12.0)

        val baseline = simulate30YearScenarioInternal(
            scenarioKey = "BASELINE",
            label = "Baseline Trajectory",
            subtitle = "Current 3-Account cash flow, HYSA yield & PA housing schedule",
            startYear = startYear,
            monthlyNetIncome = baseMonthlyNet,
            monthlyWealthSurplus = baseMonthlySurplus,
            startLiquidCash = startLiquidCash,
            startConsumerDebt = startDebt,
            consumerDebtAprPct = weightedDebtApr,
            consumerDebtMinMonthly = baseDebtMinPayments,
            startRetirement = startIsolatedRetirement,
            monthlyRetirementContrib = monthlyRetirementContrib,
            goal = goal,
            cashToClose = cashToClose,
            homeownerGraduationReport = homeownerGraduationReport,
            liveMortgageEquityReport = liveMortgageEquityReport,
            annualSurplusGrowthPct = 2.0,
            extraMortgageCurtailmentAfterBuy = 0.0,
            applyToughYear2Shock = false,
            rateShiftPct = 0.0,
        )

        val accelerated = simulate30YearScenarioInternal(
            scenarioKey = "ACCELERATED",
            label = "Accelerated Freedom (+10% Discipline)",
            subtitle = "Locks pay raises + rolls 100% of freed debt payments into PA House & Mortgage Principal",
            startYear = startYear,
            monthlyNetIncome = baseMonthlyNet,
            monthlyWealthSurplus = baseMonthlySurplus + (baseMonthlyNet * 0.08),
            startLiquidCash = startLiquidCash,
            startConsumerDebt = startDebt,
            consumerDebtAprPct = weightedDebtApr,
            consumerDebtMinMonthly = baseDebtMinPayments,
            startRetirement = startIsolatedRetirement,
            monthlyRetirementContrib = monthlyRetirementContrib * 1.15,
            goal = goal,
            cashToClose = cashToClose,
            homeownerGraduationReport = homeownerGraduationReport,
            liveMortgageEquityReport = liveMortgageEquityReport,
            annualSurplusGrowthPct = 3.0,
            extraMortgageCurtailmentAfterBuy = max(250.0, baseDebtMinPayments * 0.75),
            applyToughYear2Shock = false,
            rateShiftPct = 0.0,
        )

        val toughYear = simulate30YearScenarioInternal(
            scenarioKey = "TOUGH_YEAR_STRESS",
            label = "Tough-Year Stress Test",
            subtitle = "Tests 3-month Year-2 job gap + +0.75% rate shift + $4,500 PA emergency repair",
            startYear = startYear,
            monthlyNetIncome = baseMonthlyNet,
            monthlyWealthSurplus = baseMonthlySurplus,
            startLiquidCash = startLiquidCash,
            startConsumerDebt = startDebt,
            consumerDebtAprPct = weightedDebtApr,
            consumerDebtMinMonthly = baseDebtMinPayments,
            startRetirement = startIsolatedRetirement,
            monthlyRetirementContrib = monthlyRetirementContrib,
            goal = goal,
            cashToClose = cashToClose,
            homeownerGraduationReport = homeownerGraduationReport,
            liveMortgageEquityReport = liveMortgageEquityReport,
            annualSurplusGrowthPct = 1.5,
            extraMortgageCurtailmentAfterBuy = 0.0,
            applyToughYear2Shock = true,
            rateShiftPct = 0.75,
        )

        val gain30 = (accelerated.year30NetWorthDollars - baseline.year30NetWorthDollars).coerceAtLeast(0.0)
        val monthsSavedMtg = (baseline.mortgageFreeMonthOffset - accelerated.mortgageFreeMonthOffset).coerceAtLeast(0)
        val headline = "30-Yr Digital Twin: Baseline ${fmtWhole(baseline.year30NetWorthDollars)} → Accelerated ${fmtWhole(accelerated.year30NetWorthDollars)} (+${fmtWhole(gain30)} · Mortgage-free ${monthsSavedMtg / 12}y ${monthsSavedMtg % 12}m sooner)."

        return ThirtyYearDigitalTwinReport(
            selectedScenarioKey = selectedScenarioKey,
            baselineTrack = baseline,
            acceleratedTrack = accelerated,
            toughYearStressTrack = toughYear,
            acceleratedVsBaseline30YrGainDollars = roundCents(gain30),
            acceleratedMonthsSavedToMortgageFree = monthsSavedMtg,
            statusHeadline = headline,
        )
    }

    internal fun simulate30YearScenarioInternal(
        scenarioKey: String,
        label: String,
        subtitle: String,
        startYear: Int,
        monthlyNetIncome: Double,
        monthlyWealthSurplus: Double,
        startLiquidCash: Double,
        startConsumerDebt: Double,
        consumerDebtAprPct: Double,
        consumerDebtMinMonthly: Double,
        startRetirement: Double,
        monthlyRetirementContrib: Double,
        goal: HouseGoalEntity,
        cashToClose: CashToCloseBreakdown,
        homeownerGraduationReport: HomeownerGraduationReport,
        liveMortgageEquityReport: LiveMortgageEquityAndPmiReport,
        annualSurplusGrowthPct: Double,
        extraMortgageCurtailmentAfterBuy: Double,
        applyToughYear2Shock: Boolean,
        rateShiftPct: Double,
        oneTimeOutlayMonth1Dollars: Double = 0.0,
    ): DigitalTwinScenarioTrack {
        val hysaMonthlyRate = (goal.hysaApyPercent.coerceIn(0.5, 10.0) / 100.0) / 12.0
        val debtMonthlyRate = (consumerDebtAprPct.coerceIn(0.0, 36.0) / 100.0) / 12.0
        val homeAppreciationMonthly = (0.032 / 12.0) // Conservative 3.2%/yr PA home appreciation
        val retirementMonthlyRate = (0.068 / 12.0)   // Conservative 6.8%/yr long-term real-adjusted return

        var liquid = (startLiquidCash - oneTimeOutlayMonth1Dollars).coerceAtLeast(0.0)
        var debt = startConsumerDebt.coerceAtLeast(0.0)
        var retirement = startRetirement.coerceAtLeast(0.0)

        var ownsHome = homeownerGraduationReport.isHomeownerModeActive
        var homeValue = if (ownsHome) {
            homeownerGraduationReport.effectiveProfile.estimatedCurrentValueDollars.takeIf { it > 50_000.0 }
                ?: homeownerGraduationReport.effectiveProfile.closedPurchasePriceDollars.takeIf { it > 50_000.0 }
                ?: goal.targetHomePrice
        } else {
            goal.targetHomePrice.coerceAtLeast(180_000.0)
        }
        val origPurchasePrice = homeValue

        val effectiveMtgRatePct = if (ownsHome) {
            homeownerGraduationReport.effectiveProfile.closedInterestRatePercent.takeIf { it > 1.0 } ?: goal.mortgageRate30Yr
        } else {
            (goal.mortgageRate30Yr + rateShiftPct).coerceIn(2.5, 12.0)
        }
        val mtgMonthlyRate = (effectiveMtgRatePct / 100.0) / 12.0
        val termMonths = (if (ownsHome) homeownerGraduationReport.effectiveProfile.loanTermYears else goal.loanTermYears)
            .coerceIn(10, 30) * 12

        var mtgPrincipal = if (ownsHome) {
            liveMortgageEquityReport.currentRemainingPrincipalDollars
        } else 0.0

        fun computeMonthlyPi(principal: Double, r: Double, n: Int): Double {
            if (principal <= 0.0) return 0.0
            if (r <= 0.00001) return principal / n
            val factor = (1.0 + r).pow(n.toDouble())
            return principal * (r * factor) / (factor - 1.0)
        }

        var scheduledMonthlyPi = if (ownsHome) {
            computeMonthlyPi(
                homeownerGraduationReport.effectiveProfile.initialLoanPrincipalDollars.takeIf { it > 0.0 } ?: mtgPrincipal,
                mtgMonthlyRate,
                termMonths,
            )
        } else 0.0

        var debtFreeMonth = if (debt <= 0.5) 0 else 360
        var houseBuyMonth = if (ownsHome) 0 else 360
        var pmiDropMonth = if (ownsHome && mtgPrincipal <= origPurchasePrice * 0.78) 0 else 360
        var mtgFreeMonth = if (ownsHome && mtgPrincipal <= 0.5) 0 else 360

        var lowestLiquid = liquid
        var survivedZeroMissed = true
        val essentialMonthlyLivingBurn = (monthlyNetIncome - monthlyWealthSurplus).coerceAtLeast(1_800.0)
        val starterFloor = 1_500.0
        val targetCashToClose = cashToClose.totalCashNeeded.coerceAtLeast(15_000.0)

        val checkpointYears = setOf(1, 3, 5, 10, 15, 20, 30)
        val checkpoints = mutableListOf<DigitalTwinCheckpointYear>()

        for (m in 1..360) {
            val yearIdx = (m - 1) / 12
            val growthFactor = (1.0 + annualSurplusGrowthPct / 100.0).pow(yearIdx.toDouble())
            var monthSurplus = monthlyWealthSurplus * growthFactor

            // Tough-Year Shock: Months 16..18 (3-mo job loss gap) + Month 24 ($4,500 PA roof/HVAC repair)
            if (applyToughYear2Shock) {
                if (m in 16..18) {
                    monthSurplus = -essentialMonthlyLivingBurn * 0.65 // UI / emergency burn gap
                }
                if (m == 24) {
                    liquid -= 4_500.0
                }
            }

            if (monthSurplus < 0.0) {
                liquid += monthSurplus
                if (liquid < 0.0) {
                    survivedZeroMissed = false
                    debt += abs(liquid)
                    liquid = 0.0
                }
            } else {
                // 1) Keep $1,500 Starter Shield first
                if (liquid < starterFloor) {
                    val topUp = min(monthSurplus, starterFloor - liquid)
                    liquid += topUp
                    monthSurplus -= topUp
                }
                // 2) Attack High-APR Consumer Debt
                if (debt > 0.5) {
                    debt *= (1.0 + debtMonthlyRate)
                    val pay = min(debt, consumerDebtMinMonthly + monthSurplus)
                    val surplusUsed = (pay - consumerDebtMinMonthly).coerceAtLeast(0.0)
                    debt = (debt - pay).coerceAtLeast(0.0)
                    monthSurplus = (monthSurplus - surplusUsed).coerceAtLeast(0.0)
                    if (debt <= 0.5 && debtFreeMonth == 360) {
                        debt = 0.0
                        debtFreeMonth = m
                    }
                } else {
                    // Freed consumer debt minimum rolls into wealth surplus!
                    monthSurplus += consumerDebtMinMonthly
                }

                // 3) Accumulate HYSA & trigger PA Home Purchase once Cash-to-Close + 2-mo cushion reached!
                liquid = liquid * (1.0 + hysaMonthlyRate) + monthSurplus
            }

            if (!ownsHome && debt <= 0.5 && liquid >= targetCashToClose + 3_000.0) {
                ownsHome = true
                houseBuyMonth = m
                liquid -= (cashToClose.downPaymentDollars + cashToClose.closingCostsDollars)
                    .coerceAtMost(liquid - 2_500.0)
                val downRatio = (goal.downPaymentPercent / 100.0).coerceIn(0.03, 0.80)
                mtgPrincipal = homeValue * (1.0 - downRatio)
                scheduledMonthlyPi = computeMonthlyPi(mtgPrincipal, mtgMonthlyRate, termMonths)
                if (downRatio >= 0.20 && pmiDropMonth == 360) {
                    pmiDropMonth = m
                }
            } else if (!ownsHome) {
                homeValue *= (1.0 + homeAppreciationMonthly * 0.65)
            }

            // 4) If homeowner: amortize mortgage + CapEx reserve cycle (1% of home value/yr) + home appreciation
            if (ownsHome) {
                homeValue *= (1.0 + homeAppreciationMonthly)
                // Annual PA CapEx upkeep draw (~0.6%/yr average out of HYSA reserve)
                val monthlyCapEx = (homeValue * 0.006) / 12.0
                liquid = (liquid - monthlyCapEx).coerceAtLeast(0.0)

                if (mtgPrincipal > 0.5) {
                    val interest = mtgPrincipal * mtgMonthlyRate
                    var extraPrin = extraMortgageCurtailmentAfterBuy
                    // Keep 3 months runway before sending extra principal
                    if (liquid < essentialMonthlyLivingBurn * 3.0) extraPrin = 0.0
                    else if (extraPrin > 0.0) {
                        val draw = min(extraPrin, (liquid - essentialMonthlyLivingBurn * 3.0).coerceAtLeast(0.0))
                        liquid -= draw
                        extraPrin = draw
                    }
                    val principalPaid = (scheduledMonthlyPi - interest).coerceAtLeast(50.0) + extraPrin
                    mtgPrincipal = (mtgPrincipal - principalPaid).coerceAtLeast(0.0)

                    if (pmiDropMonth == 360 && mtgPrincipal <= origPurchasePrice * 0.78) {
                        pmiDropMonth = m
                    }
                    if (mtgPrincipal <= 0.5 && mtgFreeMonth == 360) {
                        mtgPrincipal = 0.0
                        mtgFreeMonth = m
                    }
                } else {
                    // Mortgage-free! Former P&I payment compounds straight into liquid wealth!
                    liquid += scheduledMonthlyPi * 0.75
                }
            }

            // 5) Compound isolated retirement / HSA wealth
            retirement = retirement * (1.0 + retirementMonthlyRate) + monthlyRetirementContrib
            lowestLiquid = min(lowestLiquid, liquid)

            if (m % 12 == 0) {
                val yr = m / 12
                if (yr in checkpointYears) {
                    val eq = if (ownsHome) (homeValue - mtgPrincipal).coerceAtLeast(0.0) else 0.0
                    val nw = liquid + eq + retirement - debt
                    checkpoints.add(
                        DigitalTwinCheckpointYear(
                            yearOffset = yr,
                            calendarYear = startYear + yr,
                            liquidCashAndHysaDollars = roundCents(liquid),
                            remainingConsumerDebtDollars = roundCents(debt),
                            homeEquityDollars = roundCents(eq),
                            remainingMortgagePrincipalDollars = roundCents(mtgPrincipal),
                            cumulativeRetirementAndWealthDollars = roundCents(retirement),
                            totalNetWorthDollars = roundCents(nw),
                            ownsHomeAtCheckpoint = ownsHome,
                            isMortgageFreeAtCheckpoint = ownsHome && mtgPrincipal <= 0.5,
                        )
                    )
                }
            }
        }

        val yr10 = checkpoints.firstOrNull { it.yearOffset == 10 }?.totalNetWorthDollars ?: 0.0
        val yr30 = checkpoints.lastOrNull()?.totalNetWorthDollars ?: 0.0

        return DigitalTwinScenarioTrack(
            scenarioKey = scenarioKey,
            label = label,
            subtitle = subtitle,
            checkpoints = checkpoints,
            debtFreeMonthOffset = debtFreeMonth,
            housePurchaseMonthOffset = houseBuyMonth,
            pmiDropMonthOffset = pmiDropMonth,
            mortgageFreeMonthOffset = mtgFreeMonth,
            year10NetWorthDollars = yr10,
            year30NetWorthDollars = yr30,
            survivedStressWithZeroMissedBills = survivedZeroMissed,
            lowestLiquidCashDuring30YrDollars = roundCents(lowestLiquid),
        )
    }

    // ------------------------------------------------------------------------
    // 2. "WHAT-IF LIFE DECISION" SANDBOX STUDIO
    // ------------------------------------------------------------------------

    fun parseWhatIfConfig(rawJson: String?): WhatIfLifeDecisionConfig {
        if (rawJson.isNullOrBlank() || rawJson == "{}") return WhatIfLifeDecisionConfig()
        return runCatching {
            val o = JSONObject(rawJson)
            WhatIfLifeDecisionConfig(
                presetName = o.optString("presetName", "Career / Commute Upgrade"),
                monthlyNetIncomeDeltaDollars = o.optDouble("monthlyNetIncomeDeltaDollars", 450.0),
                partnerMonthlyNetDeltaDollars = o.optDouble("partnerMonthlyNetDeltaDollars", 0.0),
                monthlyCommuteOrAutoDeltaDollars = o.optDouble("monthlyCommuteOrAutoDeltaDollars", -60.0),
                monthlyFamilyOrChildcareDeltaDollars = o.optDouble("monthlyFamilyOrChildcareDeltaDollars", 0.0),
                oneTimeRenoOrMoveOutlayDollars = o.optDouble("oneTimeRenoOrMoveOutlayDollars", 0.0).coerceAtLeast(0.0),
                extraMonthlyMortgageOrSavingsDollars = o.optDouble("extraMonthlyMortgageOrSavingsDollars", 250.0).coerceAtLeast(0.0),
            )
        }.getOrDefault(WhatIfLifeDecisionConfig())
    }

    fun serializeWhatIfConfig(cfg: WhatIfLifeDecisionConfig): String = JSONObject().apply {
        put("presetName", cfg.presetName)
        put("monthlyNetIncomeDeltaDollars", cfg.monthlyNetIncomeDeltaDollars)
        put("partnerMonthlyNetDeltaDollars", cfg.partnerMonthlyNetDeltaDollars)
        put("monthlyCommuteOrAutoDeltaDollars", cfg.monthlyCommuteOrAutoDeltaDollars)
        put("monthlyFamilyOrChildcareDeltaDollars", cfg.monthlyFamilyOrChildcareDeltaDollars)
        put("oneTimeRenoOrMoveOutlayDollars", cfg.oneTimeRenoOrMoveOutlayDollars)
        put("extraMonthlyMortgageOrSavingsDollars", cfg.extraMonthlyMortgageOrSavingsDollars)
    }.toString()

    fun evaluateWhatIfLifeDecisionSandbox(
        rawConfigJson: String?,
        goal: HouseGoalEntity,
        cashToClose: CashToCloseBreakdown,
        eligibleAccounts: List<FinancialAccountEntity>,
        threeAcctReport: ThreeAccountSmartBudgetReport,
        smartCheckbookReport: SmartCheckbookBudgetPlanReport,
        homeownerGraduationReport: HomeownerGraduationReport,
        liveMortgageEquityReport: LiveMortgageEquityAndPmiReport,
        wave5Wealth: Wave5WealthAndFreedomBundle,
        baselineTrack: DigitalTwinScenarioTrack,
        startYear: Int = LocalDate.now().year,
    ): WhatIfLifeDecisionReport {
        val cfg = parseWhatIfConfig(rawConfigJson)
        val baseMonthlyNet = smartCheckbookReport.verifiedCheckbookMonthlyIncomeDollars.takeIf { it > 500.0 }
            ?: threeAcctReport.verifiedMonthlyTakeHomeDollars.takeIf { it > 500.0 }
            ?: goal.monthlyNetTakeHome.coerceAtLeast(3_800.0)
        val baseSurplus = threeAcctReport.monthlySavingsTransferDollars.takeIf { it > 100.0 }
            ?: smartCheckbookReport.totalMonthlyWealthBuildDollars.takeIf { it > 100.0 }
            ?: goal.plannedMonthlyContribution.coerceAtLeast(600.0)

        // Positive income deltas minus expense deltas = net monthly cash flow change
        val netMonthlyDelta = cfg.monthlyNetIncomeDeltaDollars +
            cfg.partnerMonthlyNetDeltaDollars -
            cfg.monthlyCommuteOrAutoDeltaDollars -
            cfg.monthlyFamilyOrChildcareDeltaDollars
        val whatIfSurplus = (baseSurplus + netMonthlyDelta).coerceAtLeast(-2_500.0)

        val startLiquidCash = eligibleAccounts
            .filter { it.accountType in setOf("CHECKING", "HOUSE_HYSA", "EMERGENCY_SAVINGS") }
            .sumOf { it.currentBalance.coerceAtLeast(0.0) }
            .takeIf { it > 0.0 }
            ?: goal.currentSavedAmount.coerceAtLeast(0.0)
        val startDebt = threeAcctReport.totalActiveDebtDollars.coerceAtLeast(0.0)
        val weightedDebtApr = if (threeAcctReport.activeDebts.isNotEmpty() && startDebt > 0.0) {
            threeAcctReport.activeDebts.sumOf { it.balanceDollars * it.aprPercent } / startDebt
        } else 18.5
        val baseDebtMin = threeAcctReport.activeDebts.sumOf { it.minimumMonthlyPaymentDollars }
        val monthlyRetirementContrib = (wave5Wealth.preTax401kHsaReport.annualEmployee401kDollars / 12.0) +
            (wave5Wealth.preTax401kHsaReport.annualFreeEmployerMatchDollars / 12.0)

        val whatIfTrack = simulate30YearScenarioInternal(
            scenarioKey = "WHAT_IF",
            label = cfg.presetName,
            subtitle = "Custom What-If Life Decision",
            startYear = startYear,
            monthlyNetIncome = (baseMonthlyNet + cfg.monthlyNetIncomeDeltaDollars + cfg.partnerMonthlyNetDeltaDollars).coerceAtLeast(1_500.0),
            monthlyWealthSurplus = whatIfSurplus,
            startLiquidCash = startLiquidCash,
            startConsumerDebt = startDebt,
            consumerDebtAprPct = weightedDebtApr,
            consumerDebtMinMonthly = baseDebtMin,
            startRetirement = wave5Wealth.unifiedNetWorthReport.isolatedRetirementAndLongTermDollars,
            monthlyRetirementContrib = monthlyRetirementContrib,
            goal = goal,
            cashToClose = cashToClose,
            homeownerGraduationReport = homeownerGraduationReport,
            liveMortgageEquityReport = liveMortgageEquityReport,
            annualSurplusGrowthPct = 2.0,
            extraMortgageCurtailmentAfterBuy = cfg.extraMonthlyMortgageOrSavingsDollars,
            applyToughYear2Shock = false,
            rateShiftPct = 0.0,
            oneTimeOutlayMonth1Dollars = cfg.oneTimeRenoOrMoveOutlayDollars,
        )

        val delta30 = whatIfTrack.year30NetWorthDollars - baselineTrack.year30NetWorthDollars
        val verdict = when {
            whatIfSurplus < 150.0 -> "CAUTION_CASHFLOW_SQUEEZE"
            delta30 >= 15_000.0 -> "GREEN_LIGHT_UPGRADE"
            else -> "NEUTRAL_TRADEOFF"
        }

        val sign = if (delta30 >= 0) "+" else "-"
        val headline = "${cfg.presetName}: ${if (netMonthlyDelta >= 0) "+" else "-"}${fmtWhole(abs(netMonthlyDelta))}/mo cash flow → $sign${fmtWhole(abs(delta30))} 30-yr Net Worth impact ($verdict)."

        return WhatIfLifeDecisionReport(
            config = cfg,
            baselineMonthlySurplusDollars = roundCents(baseSurplus),
            whatIfMonthlySurplusDollars = roundCents(whatIfSurplus),
            netMonthlyCashFlowDeltaDollars = roundCents(netMonthlyDelta),
            baselineHouseKeysMonths = baselineTrack.housePurchaseMonthOffset,
            whatIfHouseKeysMonths = whatIfTrack.housePurchaseMonthOffset,
            baselineYear10NetWorthDollars = baselineTrack.year10NetWorthDollars,
            whatIfYear10NetWorthDollars = whatIfTrack.year10NetWorthDollars,
            baselineYear30NetWorthDollars = baselineTrack.year30NetWorthDollars,
            whatIfYear30NetWorthDollars = whatIfTrack.year30NetWorthDollars,
            thirtyYearNetWorthDeltaDollars = roundCents(delta30),
            verdictCode = verdict,
            statusHeadline = headline,
        )
    }

    // ------------------------------------------------------------------------
    // 3. UNIVERSAL "NEXT BEST $100 / $1,000" MATHEMATICAL ROI ROUTER
    // ------------------------------------------------------------------------

    fun evaluateUniversalNextBestDollarRoi(
        goal: HouseGoalEntity,
        eligibleAccounts: List<FinancialAccountEntity>,
        threeAcctReport: ThreeAccountSmartBudgetReport,
        homeownerGraduationReport: HomeownerGraduationReport,
        liveMortgageEquityReport: LiveMortgageEquityAndPmiReport,
        azeoReport: AzeoStatementTimingReport,
        wave5Wealth: Wave5WealthAndFreedomBundle,
    ): NextBestDollarRoiReport {
        val candidates = mutableListOf<RankedRoiDestination>()

        // 1. Unclaimed Free Employer 401(k) Match (50%–100% instant guaranteed ROI)
        val unclaimedMatch = wave5Wealth.preTax401kHsaReport.unclaimedFreeEmployerMatchAnnualDollars
        if (unclaimedMatch >= 25.0) {
            val matchRatePct = (wave5Wealth.preTax401kHsaReport.config.employerMatchRatePercent).coerceIn(50.0, 100.0)
            candidates.add(
                RankedRoiDestination(
                    rank = 0,
                    key = "EMPLOYER_401K_MATCH",
                    title = "Capture Free Employer 401(k) Match",
                    effectiveAnnualizedRoiPercent = matchRatePct,
                    guaranteedOrRiskAdjustedTag = "100% Instant Match + Tax Shield",
                    remainingCapacityDollars = roundCents(unclaimedMatch),
                    firstYearDollarGainOn1000 = roundCents(min(1_000.0, unclaimedMatch) * (matchRatePct / 100.0)),
                    actionDeepLinkToolOrTab = "PRETAX_401K_HSA_V60",
                    rationale = "${fmtWhole(unclaimedMatch)}/yr of free employer match is sitting on the table.",
                )
            )
        }

        // 2. Starter Emergency Shield Gap ($1,000/$1,500 floor prevents 29.99% card / $35 overdraft)
        val starterGap = (threeAcctReport.starterEmergencyShieldTargetDollars - threeAcctReport.liveSavingsCashDollars)
            .coerceAtLeast(0.0)
        if (starterGap >= 25.0) {
            candidates.add(
                RankedRoiDestination(
                    rank = 0,
                    key = "STARTER_EMERGENCY_SHIELD",
                    title = "Fill Starter Emergency Shield (${fmtWhole(starterGap)} gap)",
                    effectiveAnnualizedRoiPercent = 34.0,
                    guaranteedOrRiskAdjustedTag = "Blocks 29.9% Card / $35 Overdrafts",
                    remainingCapacityDollars = roundCents(starterGap),
                    firstYearDollarGainOn1000 = roundCents(min(1_000.0, starterGap) * 0.34),
                    actionDeepLinkToolOrTab = "THREE_ACCOUNT_SMART_BUDGET",
                    rationale = "Completing your ${fmtWhole(threeAcctReport.starterEmergencyShieldTargetDollars)} shield prevents unexpected car/PA utility bills from creating new high-APR debt.",
                )
            )
        }

        // 3. Highest-APR Verified Debt Principal (Exact guaranteed tax-free APR return)
        val topDebt = threeAcctReport.activeDebts.maxByOrNull { it.aprPercent }
        if (topDebt != null && topDebt.balanceDollars >= 10.0) {
            val apr = topDebt.aprPercent.coerceAtLeast(4.0)
            candidates.add(
                RankedRoiDestination(
                    rank = 0,
                    key = "HIGH_APR_DEBT_PRINCIPAL",
                    title = "Pay Principal on ${topDebt.accountLabel} (${String.format(Locale.US, "%.1f%%", apr)} APR)",
                    effectiveAnnualizedRoiPercent = roundCents(apr),
                    guaranteedOrRiskAdjustedTag = "Guaranteed Tax-Free Interest Erased",
                    remainingCapacityDollars = roundCents(topDebt.balanceDollars),
                    firstYearDollarGainOn1000 = roundCents(min(1_000.0, topDebt.balanceDollars) * (apr / 100.0)),
                    actionDeepLinkToolOrTab = "DEBT_KILL_MASTERY_V55",
                    rationale = "Every dollar paid erases ${String.format(Locale.US, "%.1f%%", apr)} annual interest after-tax with zero market risk.",
                )
            )
        }

        // 4. AZEO <1% Bureau Utilization FICO Tier Boost (when cards report >9% utilization)
        if (azeoReport.hasCreditCards && azeoReport.currentAggregateUtilizationPercent > 9.0) {
            val paydownNeeded = azeoReport.totalPreCutPaydownNeededDollars.coerceAtLeast(100.0)
            val estRoi = if (azeoReport.currentAggregateUtilizationPercent >= 28.0) 26.5 else 16.5
            candidates.add(
                RankedRoiDestination(
                    rank = 0,
                    key = "AZEO_FICO_TIER_BOOST",
                    title = "AZEO Pre-Statement Card Cut (<1% Bureau Util)",
                    effectiveAnnualizedRoiPercent = estRoi,
                    guaranteedOrRiskAdjustedTag = "Mortgage FICO Tier Rate Leverage",
                    remainingCapacityDollars = roundCents(paydownNeeded),
                    firstYearDollarGainOn1000 = roundCents(min(1_000.0, paydownNeeded) * (estRoi / 100.0)),
                    actionDeepLinkToolOrTab = "AZEO_STATEMENT_FICO",
                    rationale = "Current utilization is ${String.format(Locale.US, "%.1f%%", azeoReport.currentAggregateUtilizationPercent)} — paying before statement cut lifts FICO 2/4/5 for lower 30-yr mortgage pricing.",
                )
            )
        }

        // 5. Crossing 80% LTV to Eliminate Monthly PMI Early (Homeowner Mode)
        val gap80Ltv = (liveMortgageEquityReport.currentRemainingPrincipalDollars -
            (liveMortgageEquityReport.homeValueForEquityDollars * 0.80)).coerceAtLeast(0.0)
        if (homeownerGraduationReport.isHomeownerModeActive &&
            liveMortgageEquityReport.hasActivePmi &&
            gap80Ltv in 50.0..18_000.0 &&
            liveMortgageEquityReport.monthlyPmiDollars > 20.0
        ) {
            val annualPmiSaved = liveMortgageEquityReport.monthlyPmiDollars * 12.0
            val pmiYieldPct = ((annualPmiSaved / gap80Ltv) * 100.0 + homeownerGraduationReport.effectiveProfile.closedInterestRatePercent)
                .coerceIn(7.0, 48.0)
            candidates.add(
                RankedRoiDestination(
                    rank = 0,
                    key = "PMI_80_LTV_DROP",
                    title = "Principal Curtailment to Drop Monthly PMI (80% LTV)",
                    effectiveAnnualizedRoiPercent = roundCents(pmiYieldPct),
                    guaranteedOrRiskAdjustedTag = "Erases PMI + Mortgage Interest",
                    remainingCapacityDollars = roundCents(gap80Ltv),
                    firstYearDollarGainOn1000 = roundCents(min(1_000.0, gap80Ltv) * (pmiYieldPct / 100.0)),
                    actionDeepLinkToolOrTab = "HOMEOWNER_LIVE_PRINCIPAL_PMI",
                    rationale = "Only ${fmtWhole(gap80Ltv)} away from 80% LTV — eliminating ${fmtWhole(liveMortgageEquityReport.monthlyPmiDollars)}/mo PMI yields ${String.format(Locale.US, "%.1f%%", pmiYieldPct)} effective return!",
                )
            )
        }

        // 6. PA Sec. 125 Payroll HSA Contribution (Fed + 7.65% FICA + PA 3.07% tax shield)
        val hsaCfg = wave5Wealth.preTax401kHsaReport.config
        val hsaCap = if (hsaCfg.annualHsaContributionDollars > 4_300.0) 8_550.0 else 4_300.0
        val hsaRoom = (hsaCap - hsaCfg.annualHsaContributionDollars).coerceAtLeast(0.0)
        if (hsaRoom >= 100.0) {
            val combinedTaxShieldPct = (hsaCfg.federalMarginalTaxBracketPercent + 7.65 + 3.07).coerceIn(18.0, 45.0)
            candidates.add(
                RankedRoiDestination(
                    rank = 0,
                    key = "PA_SEC125_HSA_SHIELD",
                    title = "PA Sec. 125 Payroll HSA Tax-Free Shield",
                    effectiveAnnualizedRoiPercent = roundCents(combinedTaxShieldPct),
                    guaranteedOrRiskAdjustedTag = "Fed + FICA 7.65% + PA 3.07% Exempt",
                    remainingCapacityDollars = roundCents(hsaRoom),
                    firstYearDollarGainOn1000 = roundCents(min(1_000.0, hsaRoom) * (combinedTaxShieldPct / 100.0)),
                    actionDeepLinkToolOrTab = "PRETAX_401K_HSA_V60",
                    rationale = "PA exempts IRC Sec. 125 HSA payroll deductions from 3.07% state tax on top of Federal & FICA savings.",
                )
            )
        }

        // 7. Always-available Liquid PA House Down-Payment HYSA (Risk-free FDIC/NCUA yield)
        val hysaApy = goal.hysaApyPercent.coerceIn(3.0, 7.5)
        candidates.add(
            RankedRoiDestination(
                rank = 0,
                key = "DIAMOND_HOUSE_HYSA",
                title = "PA House Vault / Diamond High-Yield Savings (${String.format(Locale.US, "%.2f%%", hysaApy)} APY)",
                effectiveAnnualizedRoiPercent = roundCents(hysaApy),
                guaranteedOrRiskAdjustedTag = "100% Liquid NCUA/FDIC Seasoned Cash",
                remainingCapacityDollars = 250_000.0,
                firstYearDollarGainOn1000 = roundCents(1_000.0 * (hysaApy / 100.0)),
                actionDeepLinkToolOrTab = "HOME_FUND",
                rationale = "Builds 60-day underwriter-seasoned PA closing reserves while earning risk-free daily dividends.",
            )
        )

        val ranked = candidates
            .sortedByDescending { it.effectiveAnnualizedRoiPercent }
            .mapIndexed { index, item -> item.copy(rank = index + 1) }

        val best100 = ranked.firstOrNull { it.remainingCapacityDollars >= 50.0 } ?: ranked.first()
        val best1000 = ranked.firstOrNull { it.remainingCapacityDollars >= 400.0 } ?: best100

        val headline = "Next $100 → ${best100.title} (${String.format(Locale.US, "%.1f%%", best100.effectiveAnnualizedRoiPercent)} ROI) · Next $1,000 → ${best1000.title}."

        return NextBestDollarRoiReport(
            rankedDestinations = ranked,
            bestForNext100Title = best100.title,
            bestForNext100RoiPercent = best100.effectiveAnnualizedRoiPercent,
            bestForNext1000Title = best1000.title,
            bestForNext1000RoiPercent = best1000.effectiveAnnualizedRoiPercent,
            statusHeadline = headline,
        )
    }

    // ------------------------------------------------------------------------
    // 4. AUTOMATED MONTHLY "PERSONAL CFO BRIEFING" SUMMARY (FOR 2-PAGE PDF)
    // ------------------------------------------------------------------------

    private fun buildPersonalCfoBriefingSummary(
        selectedMonthKey: String,
        threeAcctReport: ThreeAccountSmartBudgetReport,
        smartCheckbookReport: SmartCheckbookBudgetPlanReport,
        monthTransactions: List<BudgetTransactionEntity>,
        roiRep: NextBestDollarRoiReport,
        twinRep: ThirtyYearDigitalTwinReport,
    ): PersonalCfoBriefingSummary {
        val monthIn = monthTransactions.filter { it.type == "INCOME" }.sumOf { it.amount }
            .takeIf { it > 0.0 } ?: smartCheckbookReport.verifiedCheckbookMonthlyIncomeDollars
        val monthOut = monthTransactions.filter { it.type == "EXPENSE" }.sumOf { it.amount }
        val savingsRate = if (monthIn > 1.0) (((monthIn - monthOut) / monthIn) * 100.0).coerceIn(-100.0, 95.0) else 0.0

        var score = 70
        if (threeAcctReport.hasVerifiedLiveAccounts) score += 10
        if (savingsRate >= 20.0) score += 12 else if (savingsRate >= 10.0) score += 6
        if (threeAcctReport.activeDebts.isEmpty()) score += 8
        score = score.coerceIn(0, 100)

        val grade = when {
            score >= 90 -> "A+ Executive Precision"
            score >= 80 -> "A Strong 3-Account Discipline"
            score >= 70 -> "B+ Building Momentum"
            else -> "B Actionable Tuning Ready"
        }

        return PersonalCfoBriefingSummary(
            monthKey = selectedMonthKey,
            threeAccountExecutionScoreOutOf100 = score,
            executionGradeLabel = grade,
            monthlyVerifiedIncomeDollars = roundCents(monthIn),
            monthlyVerifiedSpendDollars = roundCents(monthOut),
            monthlySavingsRatePercent = roundCents(savingsRate),
            topNextDollarMoveHeadline = roiRep.statusHeadline,
            year10BaselineNetWorthDollars = twinRep.baselineTrack.year10NetWorthDollars,
            year30BaselineNetWorthDollars = twinRep.baselineTrack.year30NetWorthDollars,
            statusHeadline = "$selectedMonthKey Personal CFO Briefing Ready ($score/100 · $grade · 2-Page Native PDF).",
        )
    }

    // ------------------------------------------------------------------------
    // 5. DIRECT PIXEL-TO-PIXEL LOCAL WI-FI ENCRYPTED HOUSEHOLD SYNC (AES-256-GCM)
    // ------------------------------------------------------------------------

    fun buildEncryptedP2pHouseholdPacket(
        passphrase: String,
        senderDeviceLabel: String,
        savedProperties: List<SavedPropertyEntity>,
        dualBuyerTourRatingsJson: String,
        buyerANickname: String,
        buyerBNickname: String,
        householdSplitMode: String,
        householdSplitCustomBuyerAPct: String,
        householdSharedUtilitiesMonthlyDollars: String,
    ): String {
        val cleanPass = passphrase.trim()
        require(cleanPass.length >= 4) { "Household Wi-Fi Sync passphrase must be at least 4 characters." }

        val realProps = savedProperties.filterNot { it.id.startsWith("prop_sample_") }
        val propsToExport = if (realProps.isNotEmpty()) realProps else savedProperties
        val propsArr = JSONArray()
        propsToExport.forEach { p ->
            propsArr.put(
                JSONObject()
                    .put("id", p.id)
                    .put("address", p.address)
                    .put("listingUrl", p.listingUrl)
                    .put("askingPrice", p.askingPrice)
                    .put("annualPropertyTax", p.annualPropertyTax)
                    .put("monthlyHoa", p.monthlyHoa)
                    .put("bedrooms", p.bedrooms)
                    .put("bathrooms", p.bathrooms)
                    .put("sqft", p.sqft)
                    .put("prosNote", p.prosNote)
                    .put("consNote", p.consNote)
                    .put("openHouseDateIso", p.openHouseDateIso)
                    .put("updatedAt", p.updatedAt)
            )
        }

        val payloadJson = JSONObject()
            .put("schema", "homekey-p2p-household-v70")
            .put("senderDeviceLabel", senderDeviceLabel)
            .put("buyerANickname", buyerANickname)
            .put("buyerBNickname", buyerBNickname)
            .put("householdSplitMode", householdSplitMode)
            .put("householdSplitCustomBuyerAPct", householdSplitCustomBuyerAPct)
            .put("householdSharedUtilitiesMonthlyDollars", householdSharedUtilitiesMonthlyDollars)
            .put("dualBuyerTourRatingsJson", dualBuyerTourRatingsJson.ifBlank { "{}" })
            .put("savedProperties", propsArr)
            .put("exportedAtEpochMs", System.currentTimeMillis())
            .toString()

        return FlagshipV51Engine.encryptHomeKeyPayload(payloadJson, cleanPass)
    }

    fun decryptAndParseP2pHouseholdPacket(
        armoredPacket: String,
        passphrase: String,
    ): Result<P2pHouseholdSyncPacket> = runCatching {
        val plaintext = FlagshipV51Engine.decryptHomeKeyPayload(armoredPacket, passphrase.trim()).getOrThrow()
        val obj = JSONObject(plaintext)
        require(obj.optString("schema") == "homekey-p2p-household-v70") {
            "Invalid P2P Household packet schema."
        }
        val propsArr = obj.optJSONArray("savedProperties") ?: JSONArray()
        val props = buildList {
            for (i in 0 until propsArr.length()) {
                val p = propsArr.optJSONObject(i) ?: continue
                val id = p.optString("id").trim()
                val addr = p.optString("address").trim()
                if (id.isNotBlank() && addr.isNotBlank()) {
                    add(
                        SavedPropertyEntity(
                            id = id,
                            address = addr,
                            listingUrl = p.optString("listingUrl", ""),
                            askingPrice = p.optDouble("askingPrice", 0.0),
                            annualPropertyTax = p.optDouble("annualPropertyTax", 0.0),
                            monthlyHoa = p.optDouble("monthlyHoa", 0.0),
                            bedrooms = p.optInt("bedrooms", 3),
                            bathrooms = p.optDouble("bathrooms", 2.0),
                            sqft = p.optInt("sqft", 1_800),
                            prosNote = p.optString("prosNote", ""),
                            consNote = p.optString("consNote", ""),
                            openHouseDateIso = p.optString("openHouseDateIso", ""),
                            updatedAt = p.optLong("updatedAt", System.currentTimeMillis()),
                        )
                    )
                }
            }
        }
        P2pHouseholdSyncPacket(
            senderDeviceLabel = obj.optString("senderDeviceLabel", "Partner Pixel"),
            buyerANickname = obj.optString("buyerANickname", "Buyer A"),
            buyerBNickname = obj.optString("buyerBNickname", "Partner"),
            householdSplitMode = obj.optString("householdSplitMode", "PROPORTIONAL"),
            householdSplitCustomBuyerAPct = obj.optString("householdSplitCustomBuyerAPct", "50"),
            householdSharedUtilitiesMonthlyDollars = obj.optString("householdSharedUtilitiesMonthlyDollars", "450"),
            dualBuyerTourRatingsJson = obj.optString("dualBuyerTourRatingsJson", "{}"),
            savedProperties = props,
            exportedAtEpochMs = obj.optLong("exportedAtEpochMs", 0L),
        )
    }

    // ------------------------------------------------------------------------
    // 7. CUSTOM LOCAL MONEY-RULE & TRIGGER STUDIO ("NO-CODE AUTOPILOT RULES")
    // ------------------------------------------------------------------------

    fun parseLocalMoneyRules(rawJson: String?): List<LocalAutopilotMoneyRule> {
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
                            LocalAutopilotMoneyRule(
                                id = id,
                                name = name,
                                ruleKind = o.optString("ruleKind", "MERCHANT_AMOUNT_CATEGORY"),
                                merchantContains = o.optString("merchantContains", "").trim(),
                                thresholdDollars = o.optDouble("thresholdDollars", 25.0).coerceAtLeast(0.0),
                                beforeDayOfMonth = o.optInt("beforeDayOfMonth", 15).coerceIn(1, 31),
                                targetCategoryId = o.optString("targetCategoryId", "cat_transport"),
                                excessToWealthPercent = o.optInt("excessToWealthPercent", 80).coerceIn(10, 100),
                                enabled = o.optBoolean("enabled", true),
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun serializeLocalMoneyRules(rules: List<LocalAutopilotMoneyRule>): String {
        val arr = JSONArray()
        rules.forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("name", r.name)
                    put("ruleKind", r.ruleKind)
                    put("merchantContains", r.merchantContains)
                    put("thresholdDollars", r.thresholdDollars)
                    put("beforeDayOfMonth", r.beforeDayOfMonth)
                    put("targetCategoryId", r.targetCategoryId)
                    put("excessToWealthPercent", r.excessToWealthPercent)
                    put("enabled", r.enabled)
                }
            )
        }
        return arr.toString()
    }

    /**
     * Returns map of transactionId -> newCategoryId for active MERCHANT_AMOUNT_CATEGORY rules
     * so 1-tap "Apply Active Rules to Checkbook" updates matching transactions deterministically.
     */
    fun findRuleCategoryUpdates(
        rules: List<LocalAutopilotMoneyRule>,
        transactions: List<BudgetTransactionEntity>,
    ): Map<String, String> {
        val activeCatRules = rules.filter {
            it.enabled && it.ruleKind == "MERCHANT_AMOUNT_CATEGORY" && it.merchantContains.isNotBlank()
        }
        if (activeCatRules.isEmpty()) return emptyMap()
        val updates = mutableMapOf<String, String>()
        transactions.forEach { tx ->
            if (!tx.type.equals("EXPENSE", ignoreCase = true)) return@forEach
            val hay = "${tx.title} ${tx.merchantRaw}".uppercase(Locale.US)
            val matched = activeCatRules.firstOrNull { r ->
                hay.contains(r.merchantContains.uppercase(Locale.US)) && tx.amount > r.thresholdDollars
            }
            if (matched != null && tx.categoryId != matched.targetCategoryId) {
                updates[tx.id] = matched.targetCategoryId
            }
        }
        return updates
    }

    fun evaluateLocalMoneyRuleStudio(
        rawRulesJson: String?,
        realTransactions: List<BudgetTransactionEntity>,
        monthTransactions: List<BudgetTransactionEntity>,
        categories: List<BudgetCategoryEntity>,
        today: LocalDate = LocalDate.now(),
    ): LocalMoneyRuleStudioReport {
        val rules = parseLocalMoneyRules(rawRulesJson)
        val catNameById = categories.associate { it.id to it.name }
        val activeRules = rules.filter { it.enabled }
        val hits = mutableListOf<TriggeredAutopilotRuleHit>()

        activeRules.forEach { r ->
            when (r.ruleKind) {
                "MERCHANT_AMOUNT_CATEGORY" -> {
                    if (r.merchantContains.isNotBlank()) {
                        val matches = realTransactions.filter { tx ->
                            tx.type == "EXPENSE" &&
                                "${tx.title} ${tx.merchantRaw}".contains(r.merchantContains, ignoreCase = true) &&
                                tx.amount > r.thresholdDollars &&
                                tx.categoryId != r.targetCategoryId
                        }
                        if (matches.isNotEmpty()) {
                            val catLbl = catNameById[r.targetCategoryId] ?: r.targetCategoryId
                            hits.add(
                                TriggeredAutopilotRuleHit(
                                    ruleId = r.id,
                                    ruleName = r.name,
                                    ruleKind = r.ruleKind,
                                    matchingTxCount = matches.size,
                                    actionableSummary = "${matches.size} '${r.merchantContains}' entry/entries > ${fmtWhole(r.thresholdDollars)} ready to recategorize → $catLbl.",
                                )
                            )
                        }
                    }
                }
                "PAYCHECK_EXCESS_SPLIT" -> {
                    val bigChecks = monthTransactions.filter { tx ->
                        tx.type == "INCOME" && tx.amount > r.thresholdDollars
                    }
                    if (bigChecks.isNotEmpty()) {
                        val excess = bigChecks.sumOf { (it.amount - r.thresholdDollars).coerceAtLeast(0.0) }
                        val routeAmt = excess * (r.excessToWealthPercent / 100.0)
                        hits.add(
                            TriggeredAutopilotRuleHit(
                                ruleId = r.id,
                                ruleName = r.name,
                                ruleKind = r.ruleKind,
                                matchingTxCount = bigChecks.size,
                                actionableSummary = "Paycheck exceeded ${fmtWhole(r.thresholdDollars)} by +${fmtWhole(excess)} → Route ${r.excessToWealthPercent}% (${fmtWhole(routeAmt)}) to Debt-Kill / House HYSA!",
                            )
                        )
                    }
                }
                "MID_MONTH_CATEGORY_PACE_ALERT" -> {
                    val spentBeforeCutoff = monthTransactions
                        .filter { tx ->
                            tx.type == "EXPENSE" && tx.categoryId == r.targetCategoryId &&
                                (tx.dateIso.takeLast(2).toIntOrNull() ?: 99) <= r.beforeDayOfMonth
                        }
                        .sumOf { it.amount }
                    if (spentBeforeCutoff > r.thresholdDollars) {
                        val catLbl = catNameById[r.targetCategoryId] ?: r.targetCategoryId
                        hits.add(
                            TriggeredAutopilotRuleHit(
                                ruleId = r.id,
                                ruleName = r.name,
                                ruleKind = r.ruleKind,
                                matchingTxCount = 1,
                                actionableSummary = "Mid-Month Alert: $catLbl hit ${fmtWhole(spentBeforeCutoff)} before day ${r.beforeDayOfMonth} (threshold ${fmtWhole(r.thresholdDollars)}).",
                            )
                        )
                    }
                }
            }
        }

        val pendingUpdates = findRuleCategoryUpdates(rules, realTransactions)
        val headline = when {
            rules.isEmpty() -> "Create deterministic No-Code Autopilot Rules (e.g. 'Wawa > $25 → Gas', 'Paycheck > $3,200 → 80% excess to Debt-Kill')."
            hits.isNotEmpty() -> "${hits.size} rule trigger(s) active across ${activeRules.size} enabled rule(s) (${pendingUpdates.size} Checkbook row(s) ready for 1-tap auto-categorize)."
            else -> "${activeRules.size} No-Code Autopilot Rule(s) armed & monitoring 100% offline."
        }

        return LocalMoneyRuleStudioReport(
            rules = rules,
            activeRulesCount = activeRules.size,
            triggeredHits = hits,
            retroactiveCategoryMatchesCount = pendingUpdates.size,
            statusHeadline = headline,
        )
    }
}
