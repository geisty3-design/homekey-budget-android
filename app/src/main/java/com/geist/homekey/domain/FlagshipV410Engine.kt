package com.geist.homekey.domain

import com.geist.homekey.data.BudgetCategoryEntity
import com.geist.homekey.data.BudgetTransactionEntity
import com.geist.homekey.data.FinancialAccountEntity
import com.geist.homekey.data.HouseGoalEntity
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.pow
import kotlin.math.roundToLong

// ============================================================================
// WAVE 6 (v4.10.0) — DEBT ELIMINATION, FICO STATEMENT TIMING & RESERVE OPTIMIZATION
// Zero Artificial Data · Strict Diamond-Only Guardrail Respect · Pure Math
// ============================================================================

// 1. Avalanche vs. Snowball vs. "Max-DTI-Buying-Power" Debt Payoff Engine
data class DebtPayoffStrategyOutcome(
    val strategyKey: String, // "MAX_DTI_POWER", "AVALANCHE", "SNOWBALL"
    val strategyTitle: String,
    val strategySubtitle: String,
    val firstTargetAccountId: String,
    val firstTargetAccountName: String,
    val firstTargetBalanceDollars: Double,
    val firstTargetMinPaymentDollars: Double,
    val firstTargetAprPercent: Double,
    val monthsToClearFirstDebt: Int,
    val monthlyDtiFreedOnFirstPayoffDollars: Double,
    val immediateHomeBuyingPowerBoostDollars: Double,
    val totalMonthsToDebtFree: Int,
    val totalInterestPaidDollars: Double,
    val orderedPayoffNames: List<String>,
    val isRecommendedForHomebuyer: Boolean,
)

data class DebtEliminationShowdownReport(
    val hasActiveDebts: Boolean,
    val totalDebtBalanceDollars: Double,
    val totalMinimumMonthlyPaymentsDollars: Double,
    val extraMonthlyAttackDollars: Double,
    val fullDebtFreeBuyingPowerBoostDollars: Double,
    val strategies: List<DebtPayoffStrategyOutcome>,
    val recommendedStrategyKey: String?,
    val statusHeadline: String,
)

// 2. Credit-Card Statement-Closing-Date ("AZEO") FICO Optimizer
data class AzeoCardTimingRow(
    val accountId: String,
    val displayTitle: String,
    val currentBalanceDollars: Double,
    val creditLimitDollars: Double,
    val currentUtilizationPercent: Double,
    val isAzeoOnePercentAnchorCard: Boolean,
    val targetStatementReportBalanceDollars: Double,
    val preCutPaydownNeededDollars: Double,
    val configuredStatementCutDay: Int?, // 1..28 or null if unset
    val nextStatementCutDateIso: String?,
    val payThreeDaysPriorDateIso: String?,
    val daysUntilPreCutAction: Long?,
)

data class AzeoStatementTimingReport(
    val hasCreditCards: Boolean,
    val cardRows: List<AzeoCardTimingRow>,
    val totalCurrentRevolvingBalanceDollars: Double,
    val totalRevolvingLimitDollars: Double,
    val currentAggregateUtilizationPercent: Double,
    val postAzeoAggregateUtilizationPercent: Double,
    val totalPreCutPaydownNeededDollars: Double,
    val estimatedFicoScoreGainMin: Int,
    val estimatedFicoScoreGainMax: Int,
    val urgentCardsWithin5DaysCount: Int,
    val statusHeadline: String,
)

// 3. Home-Fund Liquidity Tiering (Liquid HYSA vs. Share-Certificate Ladder)
data class LiquiditySleeveRow(
    val tierKey: String,
    val title: String,
    val horizonLabel: String,
    val purposeNote: String,
    val allocatedDollars: Double,
    val shareOfVaultPercent: Int,
    val effectiveApyPercent: Double,
    val annualYieldDollars: Double,
)

data class HomeFundLiquidityTierReport(
    val verifiedDiamondHouseCashDollars: Double,
    val monthsToBuyingHorizon: Int,
    val baseHysaApyPercent: Double,
    val certificatePromoApyPercent: Double,
    val blendedVaultApyPercent: Double,
    val within90DayLockFreezeWindow: Boolean,
    val sleeves: List<LiquiditySleeveRow>,
    val annualPassiveYieldDollars: Double,
    val extraInterestBeforeClosingVsFlatHysaDollars: Double,
    val statusHeadline: String,
)

// 4. "Normal Lifestyle" vs. "Lean Needs-Only" Dual Emergency Survival Runway
data class DualEmergencyRunwayReport(
    val verifiedDiamondLiquidCashDollars: Double,
    val postClosingRemainingDiamondCashDollars: Double,
    val normalLifestyleMonthlyBurnDollars: Double,
    val leanEssentialNeedsMonthlyBurnDollars: Double,
    val postClosingNormalMonthlyBurnDollars: Double,
    val postClosingLeanNeedsMonthlyBurnDollars: Double,
    val currentNormalRunwayMonths: Double,
    val currentLeanNeedsRunwayMonths: Double,
    val postClosingNormalRunwayMonths: Double,
    val postClosingLeanNeedsRunwayMonths: Double,
    val passesPostClosing3MoLeanBenchmark: Boolean,
    val passesPostClosing6MoLeanBenchmark: Boolean,
    val statusHeadline: String,
)

// 5. Purchase Round-Up ($1/$5/$10) & Sunday Unspent-Pulse Skim Simulator
data class RoundUpAndPulseSkimReport(
    val selectedRoundUpStepDollars: Int, // 1, 5, or 10
    val sundaySkimPercent: Int, // 0..100
    val monthPurchaseCount: Int,
    val thisMonthRoundUp1DollarTotal: Double,
    val thisMonthRoundUp5DollarTotal: Double,
    val thisMonthRoundUp10DollarTotal: Double,
    val activeThisMonthRoundUpDollars: Double,
    val trailing7DayDiscretionarySpendDollars: Double,
    val sevenDaySafeAllowanceBudgetDollars: Double,
    val weeklyUnspentPulseSurplusDollars: Double,
    val sundayPulseSkimSweepDollars: Double,
    val projectedMonthlyCombinedBoostDollars: Double,
    val baselineMonthsToGoal: Int,
    val acceleratedMonthsToGoal: Int,
    val monthsShavedOffHouseGoal: Int,
    val statusHeadline: String,
)

// 6. Historical Verified Diamond Net-Worth & Home-Cash Curve Tracker
data class VerifiedNetWorthCheckpoint(
    val dateIso: String,
    val liquidCashDollars: Double,
    val houseCashDollars: Double,
    val totalDebtDollars: Double,
    val netWorthDollars: Double,
    val sourceLabel: String = "Verified Sync",
)

data class VerifiedNetWorthCurveReport(
    val checkpoints: List<VerifiedNetWorthCheckpoint>,
    val hasRecordedHistory: Boolean,
    val latestNetWorthDollars: Double,
    val latestHouseCashDollars: Double,
    val netWorthDeltaSinceFirstDollars: Double,
    val houseCashDeltaSinceFirstDollars: Double,
    val peakNetWorthDollars: Double,
    val statusHeadline: String,
)

object FlagshipV410Engine {

    private fun roundToCents(value: Double): Double =
        (value * 100.0).roundToLong() / 100.0

    fun mortgageBuyingPowerPerMonthlyDollar(
        annualInterestRatePercent: Double,
        termYears: Int = 30,
    ): Double {
        val n = (termYears.coerceAtLeast(5) * 12)
        val r = (annualInterestRatePercent.coerceAtLeast(0.5) / 100.0) / 12.0
        // Monthly P&I = L * [r(1+r)^n] / [(1+r)^n - 1] => L per $1/mo P&I = [(1+r)^n - 1] / [r(1+r)^n]
        val factor = (1.0 + r).pow(n.toDouble())
        return if (factor > 1.0 && r > 0.0) {
            (factor - 1.0) / (r * factor)
        } else {
            n.toDouble()
        }
    }

    // ------------------------------------------------------------------------
    // JSON Parsers & Serializers
    // ------------------------------------------------------------------------

    fun parseCardStatementCutDays(rawJson: String?): Map<String, Int> {
        if (rawJson.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(rawJson)
            buildMap {
                obj.keys().forEach { k ->
                    val d = obj.optInt(k, 0)
                    if (d in 1..28) put(k, d)
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun serializeCardStatementCutDays(map: Map<String, Int>): String {
        val obj = JSONObject()
        map.forEach { (k, v) ->
            if (k.isNotBlank() && v in 1..28) obj.put(k, v)
        }
        return obj.toString()
    }

    fun parseNetWorthCheckpoints(rawJson: String?): List<VerifiedNetWorthCheckpoint> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(rawJson)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val date = o.optString("dateIso").trim()
                    if (date.isNotBlank()) {
                        add(
                            VerifiedNetWorthCheckpoint(
                                dateIso = date,
                                liquidCashDollars = o.optDouble("liquidCash", 0.0),
                                houseCashDollars = o.optDouble("houseCash", 0.0),
                                totalDebtDollars = o.optDouble("totalDebt", 0.0),
                                netWorthDollars = o.optDouble("netWorth", 0.0),
                                sourceLabel = o.optString("sourceLabel", "Verified Sync"),
                            )
                        )
                    }
                }
            }.sortedBy { it.dateIso }
        }.getOrDefault(emptyList())
    }

    fun serializeNetWorthCheckpoints(list: List<VerifiedNetWorthCheckpoint>): String {
        val arr = JSONArray()
        list.sortedBy { it.dateIso }.takeLast(120).forEach { cp ->
            val o = JSONObject()
            o.put("dateIso", cp.dateIso)
            o.put("liquidCash", roundToCents(cp.liquidCashDollars))
            o.put("houseCash", roundToCents(cp.houseCashDollars))
            o.put("totalDebt", roundToCents(cp.totalDebtDollars))
            o.put("netWorth", roundToCents(cp.netWorthDollars))
            o.put("sourceLabel", cp.sourceLabel)
            arr.put(o)
        }
        return arr.toString()
    }

    fun upsertNetWorthCheckpointJson(
        existingRawJson: String?,
        dateIso: String,
        liquidCashDollars: Double,
        houseCashDollars: Double,
        totalDebtDollars: Double,
        sourceLabel: String = "Verified Sync",
    ): String {
        val existing = parseNetWorthCheckpoints(existingRawJson).filterNot { it.dateIso == dateIso }.toMutableList()
        val nw = roundToCents(liquidCashDollars - totalDebtDollars)
        existing.add(
            VerifiedNetWorthCheckpoint(
                dateIso = dateIso,
                liquidCashDollars = roundToCents(liquidCashDollars),
                houseCashDollars = roundToCents(houseCashDollars),
                totalDebtDollars = roundToCents(totalDebtDollars),
                netWorthDollars = nw,
                sourceLabel = sourceLabel,
            )
        )
        return serializeNetWorthCheckpoints(existing)
    }

    // ------------------------------------------------------------------------
    // 1. Avalanche vs. Snowball vs. Max-DTI-Buying-Power Debt Engine
    // ------------------------------------------------------------------------

    fun evaluateThreeStrategyDebtShowdown(
        eligibleAccounts: List<FinancialAccountEntity>,
        extraMonthlyAttackDollars: Double,
        activeMortgageRatePercent: Double,
        termYears: Int = 30,
    ): DebtEliminationShowdownReport {
        val debts = eligibleAccounts.filter {
            (it.accountType == "CREDIT_CARD" || it.accountType == "LOAN") && it.currentBalance > 0.50
        }
        val extra = extraMonthlyAttackDollars.coerceAtLeast(0.0)
        val buyingPowerMult = mortgageBuyingPowerPerMonthlyDollar(activeMortgageRatePercent, termYears)

        if (debts.isEmpty()) {
            return DebtEliminationShowdownReport(
                hasActiveDebts = false,
                totalDebtBalanceDollars = 0.0,
                totalMinimumMonthlyPaymentsDollars = 0.0,
                extraMonthlyAttackDollars = extra,
                fullDebtFreeBuyingPowerBoostDollars = 0.0,
                strategies = emptyList(),
                recommendedStrategyKey = null,
                statusHeadline = "Debt-Free Advantage: $0 monthly debt obligations dragging on your 36% mortgage DTI!",
            )
        }

        val totalBal = roundToCents(debts.sumOf { it.currentBalance })
        val totalMin = roundToCents(
            debts.sumOf { acct -> effectiveMinPayment(acct) }
        )
        val fullBoost = roundToCents(totalMin * buyingPowerMult)

        data class StrategyDef(
            val key: String,
            val title: String,
            val subtitle: String,
            val ordered: List<FinancialAccountEntity>,
        )

        val defs = listOf(
            StrategyDef(
                key = "MAX_DTI_POWER",
                title = "Max-DTI Mortgage Buying Power",
                subtitle = "Targets highest monthly payment per dollar of balance to unlock mortgage capacity fastest",
                ordered = debts.sortedByDescending { effectiveMinPayment(it) / it.currentBalance.coerceAtLeast(1.0) },
            ),
            StrategyDef(
                key = "AVALANCHE",
                title = "APR Avalanche (Lowest Interest)",
                subtitle = "Targets highest APR first to minimize total lifetime interest paid",
                ordered = debts.sortedWith(compareByDescending<FinancialAccountEntity> { it.aprPercent }.thenBy { it.currentBalance }),
            ),
            StrategyDef(
                key = "SNOWBALL",
                title = "Balance Snowball (Quickest Win)",
                subtitle = "Targets smallest balance first for rapid account closure momentum",
                ordered = debts.sortedBy { it.currentBalance },
            ),
        )

        val rawOutcomes = defs.map { def ->
            simulateDebtOrdering(
                key = def.key,
                title = def.title,
                subtitle = def.subtitle,
                orderedDebts = def.ordered,
                extraMonthlyDollars = extra,
                buyingPowerMult = buyingPowerMult,
            )
        }

        // Recommend MAX_DTI_POWER whenever it unlocks >= buying power per month waited on first payoff, else AVALANCHE
        val maxDti = rawOutcomes.first { it.strategyKey == "MAX_DTI_POWER" }
        val avalanche = rawOutcomes.first { it.strategyKey == "AVALANCHE" }
        val recKey = if (
            maxDti.immediateHomeBuyingPowerBoostDollars / maxDti.monthsToClearFirstDebt.coerceAtLeast(1) >=
            avalanche.immediateHomeBuyingPowerBoostDollars / avalanche.monthsToClearFirstDebt.coerceAtLeast(1)
        ) "MAX_DTI_POWER" else "AVALANCHE"

        val finalStrategies = rawOutcomes.map { it.copy(isRecommendedForHomebuyer = it.strategyKey == recKey) }
        val winner = finalStrategies.first { it.strategyKey == recKey }

        val headline = String.format(
            Locale.US,
            "Attacking %s first clears it in %d mo, freeing $%,.0f/mo DTI (+$%,.0f PA home buying power).",
            winner.firstTargetAccountName,
            winner.monthsToClearFirstDebt,
            winner.monthlyDtiFreedOnFirstPayoffDollars,
            winner.immediateHomeBuyingPowerBoostDollars,
        )

        return DebtEliminationShowdownReport(
            hasActiveDebts = true,
            totalDebtBalanceDollars = totalBal,
            totalMinimumMonthlyPaymentsDollars = totalMin,
            extraMonthlyAttackDollars = extra,
            fullDebtFreeBuyingPowerBoostDollars = fullBoost,
            strategies = finalStrategies,
            recommendedStrategyKey = recKey,
            statusHeadline = headline,
        )
    }

    private fun effectiveMinPayment(acct: FinancialAccountEntity): Double {
        if (acct.minimumMonthlyPayment > 0.5) return acct.minimumMonthlyPayment
        return if (acct.accountType == "CREDIT_CARD") {
            (acct.currentBalance * 0.025).coerceAtLeast(25.0).coerceAtMost(acct.currentBalance)
        } else {
            (acct.currentBalance * 0.02).coerceAtLeast(35.0).coerceAtMost(acct.currentBalance)
        }
    }

    private fun simulateDebtOrdering(
        key: String,
        title: String,
        subtitle: String,
        orderedDebts: List<FinancialAccountEntity>,
        extraMonthlyDollars: Double,
        buyingPowerMult: Double,
    ): DebtPayoffStrategyOutcome {
        val balances = orderedDebts.map { it.currentBalance }.toDoubleArray()
        val mins = orderedDebts.map { effectiveMinPayment(it) }.toDoubleArray()
        val monthlyRates = orderedDebts.map { (it.aprPercent.coerceAtLeast(0.0) / 100.0) / 12.0 }.toDoubleArray()
        val totalMonthlyBudget = mins.sum() + extraMonthlyDollars

        var month = 0
        var totalInterest = 0.0
        var firstClearedMonth: Int? = null

        while (month < 360 && balances.any { it > 0.01 }) {
            month++
            var remainingPool = totalMonthlyBudget

            // 1. Accrue interest
            for (i in balances.indices) {
                if (balances[i] > 0.01) {
                    val interest = balances[i] * monthlyRates[i]
                    balances[i] += interest
                    totalInterest += interest
                }
            }

            // 2. Pay required minimums on all open debts
            for (i in balances.indices) {
                if (balances[i] > 0.01) {
                    val pay = minOf(balances[i], mins[i], remainingPool.coerceAtLeast(0.0))
                    balances[i] -= pay
                    remainingPool -= pay
                }
            }

            // 3. Funnel all extra + freed snowball cash into top-priority open debt(s)
            for (i in balances.indices) {
                if (remainingPool <= 0.01) break
                if (balances[i] > 0.01) {
                    val extraPay = minOf(balances[i], remainingPool)
                    balances[i] -= extraPay
                    remainingPool -= extraPay
                }
            }

            if (firstClearedMonth == null && balances[0] <= 0.01) {
                firstClearedMonth = month
            }
        }

        val firstAcct = orderedDebts.first()
        val firstMin = roundToCents(mins[0])
        val firstCleared = firstClearedMonth ?: month.coerceAtLeast(1)

        return DebtPayoffStrategyOutcome(
            strategyKey = key,
            strategyTitle = title,
            strategySubtitle = subtitle,
            firstTargetAccountId = firstAcct.id,
            firstTargetAccountName = "${firstAcct.institutionName} ${firstAcct.accountName}".trim(),
            firstTargetBalanceDollars = roundToCents(firstAcct.currentBalance),
            firstTargetMinPaymentDollars = firstMin,
            firstTargetAprPercent = firstAcct.aprPercent,
            monthsToClearFirstDebt = firstCleared,
            monthlyDtiFreedOnFirstPayoffDollars = firstMin,
            immediateHomeBuyingPowerBoostDollars = roundToCents(firstMin * buyingPowerMult),
            totalMonthsToDebtFree = month.coerceAtLeast(1),
            totalInterestPaidDollars = roundToCents(totalInterest),
            orderedPayoffNames = orderedDebts.map { it.accountName },
            isRecommendedForHomebuyer = false,
        )
    }

    // ------------------------------------------------------------------------
    // 2. Credit-Card Statement-Closing-Date ("AZEO") FICO Optimizer
    // ------------------------------------------------------------------------

    fun evaluateAzeoStatementTiming(
        eligibleAccounts: List<FinancialAccountEntity>,
        rawCutDaysJson: String?,
        today: LocalDate = LocalDate.now(),
    ): AzeoStatementTimingReport {
        val cards = eligibleAccounts.filter { it.accountType == "CREDIT_CARD" }
        if (cards.isEmpty()) {
            return AzeoStatementTimingReport(
                hasCreditCards = false,
                cardRows = emptyList(),
                totalCurrentRevolvingBalanceDollars = 0.0,
                totalRevolvingLimitDollars = 0.0,
                currentAggregateUtilizationPercent = 0.0,
                postAzeoAggregateUtilizationPercent = 0.0,
                totalPreCutPaydownNeededDollars = 0.0,
                estimatedFicoScoreGainMin = 0,
                estimatedFicoScoreGainMax = 0,
                urgentCardsWithin5DaysCount = 0,
                statusHeadline = "No credit cards linked in your active Diamond scope.",
            )
        }

        val cutDays = parseCardStatementCutDays(rawCutDaysJson)
        val anchorCard = cards.maxWithOrNull(
            compareBy<FinancialAccountEntity> { it.creditLimitOrOriginalPrincipal }.thenBy { it.id }
        ) ?: cards.first()

        val rows = cards.map { card ->
            val limit = card.creditLimitOrOriginalPrincipal.coerceAtLeast(0.0)
            val bal = card.currentBalance.coerceAtLeast(0.0)
            val utilPct = if (limit > 0.0) (bal / limit) * 100.0 else 0.0
            val isAnchor = card.id == anchorCard.id
            val targetReportBal = if (isAnchor) {
                if (limit > 0.0) roundToCents((limit * 0.01).coerceIn(15.0, 45.0)) else 20.0
            } else {
                0.0
            }
            val paydownNeeded = roundToCents((bal - targetReportBal).coerceAtLeast(0.0))

            val cutDay = cutDays[card.id]
            val nextCutDate = cutDay?.let { day ->
                val clampedThisMonth = day.coerceAtMost(today.lengthOfMonth())
                val candidate = today.withDayOfMonth(clampedThisMonth)
                if (!candidate.isBefore(today)) {
                    candidate
                } else {
                    val nextMonth = today.plusMonths(1)
                    nextMonth.withDayOfMonth(day.coerceAtMost(nextMonth.lengthOfMonth()))
                }
            }
            val preCutPayDate = nextCutDate?.minusDays(3)
            val daysUntilAction = preCutPayDate?.let { ChronoUnit.DAYS.between(today, it) }

            AzeoCardTimingRow(
                accountId = card.id,
                displayTitle = buildString {
                    append(card.institutionName.trim())
                    append(" · ")
                    append(card.accountName.trim())
                    if (card.maskLast4.isNotBlank()) append(" ••${card.maskLast4}")
                },
                currentBalanceDollars = roundToCents(bal),
                creditLimitDollars = roundToCents(limit),
                currentUtilizationPercent = roundToCents(utilPct),
                isAzeoOnePercentAnchorCard = isAnchor,
                targetStatementReportBalanceDollars = targetReportBal,
                preCutPaydownNeededDollars = paydownNeeded,
                configuredStatementCutDay = cutDay,
                nextStatementCutDateIso = nextCutDate?.toString(),
                payThreeDaysPriorDateIso = preCutPayDate?.toString(),
                daysUntilPreCutAction = daysUntilAction,
            )
        }

        val totalBal = roundToCents(rows.sumOf { it.currentBalanceDollars })
        val totalLimit = roundToCents(rows.sumOf { it.creditLimitDollars })
        val curAggUtil = if (totalLimit > 0.0) roundToCents((totalBal / totalLimit) * 100.0) else 0.0
        val postAzeoBal = rows.sumOf { minOf(it.currentBalanceDollars, it.targetStatementReportBalanceDollars) }
        val postAggUtil = if (totalLimit > 0.0) roundToCents((postAzeoBal / totalLimit) * 100.0) else 0.0
        val totalPaydown = roundToCents(rows.sumOf { it.preCutPaydownNeededDollars })
        val maxSingleCardUtil = rows.maxOfOrNull { it.currentUtilizationPercent } ?: 0.0

        val (gainMin, gainMax) = when {
            curAggUtil >= 30.0 || maxSingleCardUtil >= 50.0 -> 25 to 45
            curAggUtil >= 10.0 || maxSingleCardUtil >= 25.0 -> 12 to 24
            curAggUtil > 3.5 || rows.count { it.currentBalanceDollars > 1.0 } > 1 -> 5 to 12
            else -> 0 to 4
        }

        val urgentCount = rows.count { r ->
            r.preCutPaydownNeededDollars > 1.0 && r.daysUntilPreCutAction != null && r.daysUntilPreCutAction <= 5L
        }

        val headline = when {
            urgentCount > 0 ->
                "Action Alert: $urgentCount card statement cut(s) within 5 days! Pay before the statement closing date (not due date) to report <1% utilization."
            totalPaydown > 1.0 ->
                String.format(
                    Locale.US,
                    "Pay $%,.2f 3 days before statement cut dates to drop bureau utilization from %.1f%% -> %.1f%% (est. +%d–%d FICO pts).",
                    totalPaydown,
                    curAggUtil,
                    postAggUtil,
                    gainMin,
                    gainMax,
                )
            else ->
                String.format(
                    Locale.US,
                    "Peak AZEO utilization locked (%.1f%% reported) — optimal for 760+ mortgage LLPA pricing!",
                    curAggUtil,
                )
        }

        return AzeoStatementTimingReport(
            hasCreditCards = true,
            cardRows = rows,
            totalCurrentRevolvingBalanceDollars = totalBal,
            totalRevolvingLimitDollars = totalLimit,
            currentAggregateUtilizationPercent = curAggUtil,
            postAzeoAggregateUtilizationPercent = postAggUtil,
            totalPreCutPaydownNeededDollars = totalPaydown,
            estimatedFicoScoreGainMin = gainMin,
            estimatedFicoScoreGainMax = gainMax,
            urgentCardsWithin5DaysCount = urgentCount,
            statusHeadline = headline,
        )
    }

    // ------------------------------------------------------------------------
    // 3. Home-Fund Liquidity Tiering (Liquid HYSA vs. Share-Certificate Ladder)
    // ------------------------------------------------------------------------

    fun evaluateHomeFundLiquidityTiers(
        verifiedDiamondHouseCashDollars: Double,
        emdRequiredDollars: Double,
        monthsToBuyingHorizon: Int,
        baseHysaApyPercent: Double,
        configuredCertificateApyPercent: Double = 0.0,
    ): HomeFundLiquidityTierReport {
        val cash = roundToCents(verifiedDiamondHouseCashDollars.coerceAtLeast(0.0))
        val hysaApy = baseHysaApyPercent.coerceIn(0.0, 15.0)
        val certApy = if (configuredCertificateApyPercent > 0.1) {
            configuredCertificateApyPercent.coerceIn(0.1, 15.0)
        } else {
            roundToCents(hysaApy + 0.65)
        }
        val months = monthsToBuyingHorizon.coerceAtLeast(0)
        val freezeLock = months <= 3

        val upfrontImmediateNeed = (emdRequiredDollars.coerceAtLeast(0.0) + 1_650.0)

        val tier1Dollars: Double
        val tier2Dollars: Double
        val tier3Dollars: Double

        if (freezeLock) {
            tier1Dollars = cash
            tier2Dollars = 0.0
            tier3Dollars = 0.0
        } else if (months <= 6) {
            tier1Dollars = roundToCents(minOf(cash, upfrontImmediateNeed))
            tier2Dollars = roundToCents((cash - tier1Dollars).coerceAtLeast(0.0))
            tier3Dollars = 0.0
        } else {
            tier1Dollars = roundToCents(minOf(cash, upfrontImmediateNeed))
            val rem1 = (cash - tier1Dollars).coerceAtLeast(0.0)
            tier2Dollars = roundToCents(minOf(rem1, cash * 0.25))
            tier3Dollars = roundToCents((rem1 - tier2Dollars).coerceAtLeast(0.0))
        }

        fun pct(part: Double): Int = if (cash > 0.01) ((part / cash) * 100.0).toInt() else 0

        val sleeves = listOf(
            LiquiditySleeveRow(
                tierKey = "TIER_1_INSTANT_EMD",
                title = "Tier 1 · Instant-Access Earnest & Inspection Cash",
                horizonLabel = "0–90 Days",
                purposeNote = "100% liquid Diamond HYSA/Checking for 5-day EMD delivery & PA inspections",
                allocatedDollars = tier1Dollars,
                shareOfVaultPercent = pct(tier1Dollars),
                effectiveApyPercent = hysaApy,
                annualYieldDollars = roundToCents(tier1Dollars * (hysaApy / 100.0)),
            ),
            LiquiditySleeveRow(
                tierKey = "TIER_2_SETTLEMENT_BUFFER",
                title = "Tier 2 · Closing Wire & Seasoned Reserve Sleeve",
                horizonLabel = "3–6 Months",
                purposeNote = "Liquid HYSA or no-penalty certificate seasoning cleanly for 60-day underwriting",
                allocatedDollars = tier2Dollars,
                shareOfVaultPercent = pct(tier2Dollars),
                effectiveApyPercent = hysaApy,
                annualYieldDollars = roundToCents(tier2Dollars * (hysaApy / 100.0)),
            ),
            LiquiditySleeveRow(
                tierKey = "TIER_3_SHARE_CERT_LADDER",
                title = "Tier 3 · Diamond Share-Certificate Yield Sleeve",
                horizonLabel = "6+ Months",
                purposeNote = "Higher-yield 6–12 mo certificate maturing ≥90 days before target settlement",
                allocatedDollars = tier3Dollars,
                shareOfVaultPercent = pct(tier3Dollars),
                effectiveApyPercent = certApy,
                annualYieldDollars = roundToCents(tier3Dollars * (certApy / 100.0)),
            ),
        )

        val totalAnnualYield = roundToCents(sleeves.sumOf { it.annualYieldDollars })
        val blendedApy = if (cash > 0.01) roundToCents((totalAnnualYield / cash) * 100.0) else hysaApy
        val safeCertMonths = if (months > 6) (months - 3).coerceAtMost(24) else 0
        val extraVsFlatHysa = if (tier3Dollars > 0.0 && certApy > hysaApy && safeCertMonths > 0) {
            roundToCents(tier3Dollars * ((certApy - hysaApy) / 100.0) * (safeCertMonths / 12.0))
        } else 0.0

        val headline = when {
            cash <= 0.0 ->
                "Add or sync your Diamond House HYSA balance to partition instant EMD cash vs. certificate yield."
            freezeLock ->
                "90-Day Liquidity Lock Freeze: Keep 100% of your house fund in instant-access Diamond HYSA/Checking — do not open time-locked certificates right before closing."
            tier3Dollars > 0.0 && extraVsFlatHysa > 0.0 ->
                String.format(
                    Locale.US,
                    "Ladder $%,.0f into a %.2f%% Share Certificate for %d mo to earn +$%,.0f extra interest while keeping $%,.0f instant-liquid.",
                    tier3Dollars,
                    certApy,
                    safeCertMonths,
                    extraVsFlatHysa,
                    tier1Dollars + tier2Dollars,
                )
            else ->
                String.format(
                    Locale.US,
                    "Keep $%,.0f liquid at %.2f%% APY ($%,.0f/yr passive yield) across Tiers 1 & 2.",
                    cash,
                    hysaApy,
                    totalAnnualYield,
                )
        }

        return HomeFundLiquidityTierReport(
            verifiedDiamondHouseCashDollars = cash,
            monthsToBuyingHorizon = months,
            baseHysaApyPercent = hysaApy,
            certificatePromoApyPercent = certApy,
            blendedVaultApyPercent = blendedApy,
            within90DayLockFreezeWindow = freezeLock,
            sleeves = sleeves,
            annualPassiveYieldDollars = totalAnnualYield,
            extraInterestBeforeClosingVsFlatHysaDollars = extraVsFlatHysa,
            statusHeadline = headline,
        )
    }

    // ------------------------------------------------------------------------
    // 4. "Normal Lifestyle" vs. "Lean Needs-Only" Dual Emergency Survival Months
    // ------------------------------------------------------------------------

    fun evaluateDualEmergencySurvivalRunway(
        verifiedDiamondLiquidCashDollars: Double,
        postClosingRemainingDiamondCashDollars: Double,
        allEligibleTransactions: List<BudgetTransactionEntity>,
        categories: List<BudgetCategoryEntity>,
        goal: HouseGoalEntity,
        newMonthlyPitiDollars: Double,
    ): DualEmergencyRunwayReport {
        val catGroupById = categories.associate { it.id to it.groupType }
        val expenseTxs = allEligibleTransactions.filter { it.type == "EXPENSE" && it.amount > 0.0 }
        val distinctMonths = expenseTxs.map { it.monthKey }.filter { it.isNotBlank() }.distinct().size

        val plannedLean = categories
            .filter { it.groupType != "WANT" }
            .sumOf { it.monthlyLimit.coerceAtLeast(0.0) }
        val plannedTotal = categories.sumOf { it.monthlyLimit.coerceAtLeast(0.0) }

        val (leanMonthly, normalMonthly) = if (distinctMonths >= 1) {
            val denom = distinctMonths.toDouble()
            val realLeanAvg = expenseTxs
                .filter { tx -> (catGroupById[tx.categoryId] ?: "NEED") != "WANT" }
                .sumOf { it.amount } / denom
            val realTotalAvg = expenseTxs.sumOf { it.amount } / denom
            val resolvedLean = if (realLeanAvg >= 200.0) realLeanAvg else maxOf(realLeanAvg, plannedLean)
            val resolvedNormal = maxOf(realTotalAvg, resolvedLean)
            roundToCents(resolvedLean) to roundToCents(resolvedNormal)
        } else {
            val fallbackLean = if (plannedLean > 0.0) plannedLean else (goal.currentMonthlyRent + goal.existingMonthlyDebts)
            val fallbackNormal = maxOf(plannedTotal, fallbackLean)
            roundToCents(fallbackLean) to roundToCents(fallbackNormal)
        }

        val housingSwapDelta = newMonthlyPitiDollars - goal.currentMonthlyRent
        val postLeanMonthly = roundToCents((leanMonthly + housingSwapDelta).coerceAtLeast(newMonthlyPitiDollars.coerceAtLeast(1.0)))
        val postNormalMonthly = roundToCents(maxOf(normalMonthly + housingSwapDelta, postLeanMonthly))

        val curCash = verifiedDiamondLiquidCashDollars.coerceAtLeast(0.0)
        val postCash = postClosingRemainingDiamondCashDollars.coerceAtLeast(0.0)

        val curNormalMo = if (normalMonthly > 1.0) roundToCents(curCash / normalMonthly) else 0.0
        val curLeanMo = if (leanMonthly > 1.0) roundToCents(curCash / leanMonthly) else 0.0
        val postNormalMo = if (postNormalMonthly > 1.0) roundToCents(postCash / postNormalMonthly) else 0.0
        val postLeanMo = if (postLeanMonthly > 1.0) roundToCents(postCash / postLeanMonthly) else 0.0

        val passes3Mo = postLeanMo >= 3.0
        val passes6Mo = postLeanMo >= 6.0

        val headline = when {
            curCash <= 0.0 ->
                "Sync your Diamond accounts to measure Normal Lifestyle vs. Lean Needs-Only survival months."
            passes6Mo ->
                String.format(
                    Locale.US,
                    "Rock-solid post-closing cushion: %.1f mo Normal lifestyle or %.1f mo Lean Needs-Only runway after buying!",
                    postNormalMo,
                    postLeanMo,
                )
            passes3Mo ->
                String.format(
                    Locale.US,
                    "Healthy 3+ mo underwriter reserve: %.1f mo Lean Needs-Only runway after closing (%.1f mo Normal lifestyle).",
                    postLeanMo,
                    postNormalMo,
                )
            else ->
                String.format(
                    Locale.US,
                    "Today: %.1f mo Lean runway · Post-closing cash leaves %.1f mo Lean runway (aim for ≥3.0 mo after wire).",
                    curLeanMo,
                    postLeanMo,
                )
        }

        return DualEmergencyRunwayReport(
            verifiedDiamondLiquidCashDollars = roundToCents(curCash),
            postClosingRemainingDiamondCashDollars = roundToCents(postCash),
            normalLifestyleMonthlyBurnDollars = normalMonthly,
            leanEssentialNeedsMonthlyBurnDollars = leanMonthly,
            postClosingNormalMonthlyBurnDollars = postNormalMonthly,
            postClosingLeanNeedsMonthlyBurnDollars = postLeanMonthly,
            currentNormalRunwayMonths = curNormalMo,
            currentLeanNeedsRunwayMonths = curLeanMo,
            postClosingNormalRunwayMonths = postNormalMo,
            postClosingLeanNeedsRunwayMonths = postLeanMo,
            passesPostClosing3MoLeanBenchmark = passes3Mo,
            passesPostClosing6MoLeanBenchmark = passes6Mo,
            statusHeadline = headline,
        )
    }

    // ------------------------------------------------------------------------
    // 5. Purchase Round-Up ($1/$5/$10) & Sunday Unspent-Pulse Skim Simulator
    // ------------------------------------------------------------------------

    fun evaluateRoundUpAndSundayPulseSkim(
        monthTransactions: List<BudgetTransactionEntity>,
        allEligibleTransactions: List<BudgetTransactionEntity>,
        categories: List<BudgetCategoryEntity>,
        dailySafeAllowanceDollars: Double,
        selectedStepDollars: Int,
        sundaySkimPercent: Int,
        goal: HouseGoalEntity,
        totalCashToCloseTargetDollars: Double,
        today: LocalDate = LocalDate.now(),
    ): RoundUpAndPulseSkimReport {
        val step = when (selectedStepDollars) {
            1 -> 1
            10 -> 10
            else -> 5
        }
        val skimPct = sundaySkimPercent.coerceIn(0, 100)

        val monthExpenses = monthTransactions.filter { it.type == "EXPENSE" && it.amount > 0.0 }
        fun sumRoundUps(txs: List<BudgetTransactionEntity>, stepInt: Int): Double {
            val s = stepInt.toDouble()
            return roundToCents(
                txs.sumOf { tx ->
                    val rem = tx.amount % s
                    if (rem > 0.005 && (s - rem) > 0.005) (s - rem) else 0.0
                }
            )
        }

        val r1 = sumRoundUps(monthExpenses, 1)
        val r5 = sumRoundUps(monthExpenses, 5)
        val r10 = sumRoundUps(monthExpenses, 10)
        val activeMonthRoundUp = when (step) {
            1 -> r1
            10 -> r10
            else -> r5
        }

        // Trailing 7-day discretionary / everyday spend (excluding monthly Rent/Mortgage category so rent week doesn't zero out weekly pulse)
        val rentCatIds = categories
            .filter { it.name.contains("rent", ignoreCase = true) || it.name.contains("housing", ignoreCase = true) }
            .map { it.id }
            .toSet()
        val sevenDaysAgo = today.minusDays(6)
        val trailing7dSpend = roundToCents(
            allEligibleTransactions
                .filter { tx ->
                    tx.type == "EXPENSE" &&
                        tx.categoryId !in rentCatIds &&
                        runCatching {
                            val d = LocalDate.parse(tx.dateIso)
                            !d.isBefore(sevenDaysAgo) && !d.isAfter(today)
                        }.getOrDefault(false)
                }
                .sumOf { it.amount }
        )

        val sevenDayBudget = roundToCents((dailySafeAllowanceDollars.coerceAtLeast(0.0)) * 7.0)
        val weeklySurplus = roundToCents((sevenDayBudget - trailing7dSpend).coerceAtLeast(0.0))
        val sundaySkim = roundToCents(weeklySurplus * (skimPct / 100.0))

        val projectedMonthlyBoost = roundToCents(activeMonthRoundUp + (sundaySkim * 4.33))

        val baseTimeline = HomeSavingsCalculator.projectSavingsTimeline(
            currentSaved = goal.currentSavedAmount,
            totalTarget = totalCashToCloseTargetDollars,
            monthlyContribution = goal.plannedMonthlyContribution,
            annualApyPercent = goal.hysaApyPercent,
            targetBuyDateIso = goal.targetBuyDateIso,
        )
        val boostedTimeline = HomeSavingsCalculator.projectSavingsTimeline(
            currentSaved = goal.currentSavedAmount,
            totalTarget = totalCashToCloseTargetDollars,
            monthlyContribution = goal.plannedMonthlyContribution + projectedMonthlyBoost,
            annualApyPercent = goal.hysaApyPercent,
            targetBuyDateIso = goal.targetBuyDateIso,
        )
        val shaved = (baseTimeline.monthsToGoal - boostedTimeline.monthsToGoal).coerceAtLeast(0)

        val headline = when {
            monthExpenses.isEmpty() && weeklySurplus <= 0.0 ->
                "Sync or log checkbook purchases to calculate real spare-change round-ups and Sunday pulse skims."
            shaved > 0 ->
                String.format(
                    Locale.US,
                    "$%d round-ups ($%,.2f) + %d%% Sunday pulse skims ($%,.2f/wk) add +$%,.0f/mo and shave %d mo off your keys date!",
                    step,
                    activeMonthRoundUp,
                    skimPct,
                    sundaySkim,
                    projectedMonthlyBoost,
                    shaved,
                )
            else ->
                String.format(
                    Locale.US,
                    "$%d round-ups ($%,.2f this mo) + %d%% Sunday pulse skim ($%,.2f/wk) unlock +$%,.0f/mo in effortless house deposits.",
                    step,
                    activeMonthRoundUp,
                    skimPct,
                    sundaySkim,
                    projectedMonthlyBoost,
                )
        }

        return RoundUpAndPulseSkimReport(
            selectedRoundUpStepDollars = step,
            sundaySkimPercent = skimPct,
            monthPurchaseCount = monthExpenses.size,
            thisMonthRoundUp1DollarTotal = r1,
            thisMonthRoundUp5DollarTotal = r5,
            thisMonthRoundUp10DollarTotal = r10,
            activeThisMonthRoundUpDollars = activeMonthRoundUp,
            trailing7DayDiscretionarySpendDollars = trailing7dSpend,
            sevenDaySafeAllowanceBudgetDollars = sevenDayBudget,
            weeklyUnspentPulseSurplusDollars = weeklySurplus,
            sundayPulseSkimSweepDollars = sundaySkim,
            projectedMonthlyCombinedBoostDollars = projectedMonthlyBoost,
            baselineMonthsToGoal = baseTimeline.monthsToGoal,
            acceleratedMonthsToGoal = boostedTimeline.monthsToGoal,
            monthsShavedOffHouseGoal = shaved,
            statusHeadline = headline,
        )
    }

    // ------------------------------------------------------------------------
    // 6. Historical Verified Diamond Net-Worth & Home-Cash Curve Tracker
    // ------------------------------------------------------------------------

    fun evaluateVerifiedNetWorthCurve(
        rawHistoryJson: String?,
        eligibleAccounts: List<FinancialAccountEntity>,
        currentLiquidCashDollars: Double,
        currentHouseCashDollars: Double,
        currentTotalDebtDollars: Double,
        todayIso: String = LocalDate.now().toString(),
    ): VerifiedNetWorthCurveReport {
        val saved = parseNetWorthCheckpoints(rawHistoryJson).toMutableList()
        val hasRealNonSampleAccount = eligibleAccounts.any { !it.id.endsWith("_sample") }

        // Overlay live today point ONLY when user has real non-sample accounts (never fabricate points from initial seed!)
        if (hasRealNonSampleAccount) {
            val idx = saved.indexOfFirst { it.dateIso == todayIso }
            val livePoint = VerifiedNetWorthCheckpoint(
                dateIso = todayIso,
                liquidCashDollars = roundToCents(currentLiquidCashDollars),
                houseCashDollars = roundToCents(currentHouseCashDollars),
                totalDebtDollars = roundToCents(currentTotalDebtDollars),
                netWorthDollars = roundToCents(currentLiquidCashDollars - currentTotalDebtDollars),
                sourceLabel = "Live Verified",
            )
            if (idx >= 0) saved[idx] = livePoint else saved.add(livePoint)
        }

        val ordered = saved.sortedBy { it.dateIso }
        if (ordered.isEmpty()) {
            return VerifiedNetWorthCurveReport(
                checkpoints = emptyList(),
                hasRecordedHistory = false,
                latestNetWorthDollars = roundToCents(currentLiquidCashDollars - currentTotalDebtDollars),
                latestHouseCashDollars = roundToCents(currentHouseCashDollars),
                netWorthDeltaSinceFirstDollars = 0.0,
                houseCashDeltaSinceFirstDollars = 0.0,
                peakNetWorthDollars = roundToCents(currentLiquidCashDollars - currentTotalDebtDollars),
                statusHeadline = "Zero fabricated history: checkpoints record automatically each time your real Diamond accounts sync (or tap Record Checkpoint below).",
            )
        }

        val first = ordered.first()
        val latest = ordered.last()
        val nwDelta = roundToCents(latest.netWorthDollars - first.netWorthDollars)
        val houseDelta = roundToCents(latest.houseCashDollars - first.houseCashDollars)
        val peak = ordered.maxOf { it.netWorthDollars }

        val headline = if (ordered.size == 1) {
            String.format(
                Locale.US,
                "Baseline checkpoint recorded on %s (Net Worth $%,.0f · Home Cash $%,.0f). Future syncs build your growth curve automatically!",
                latest.dateIso,
                latest.netWorthDollars,
                latest.houseCashDollars,
            )
        } else {
            String.format(
                Locale.US,
                "%d verified checkpoints since %s · Net Worth %s$%,.0f · Home Cash %s$%,.0f.",
                ordered.size,
                first.dateIso,
                if (nwDelta >= 0) "+" else "−",
                kotlin.math.abs(nwDelta),
                if (houseDelta >= 0) "+" else "−",
                kotlin.math.abs(houseDelta),
            )
        }

        return VerifiedNetWorthCurveReport(
            checkpoints = ordered,
            hasRecordedHistory = true,
            latestNetWorthDollars = latest.netWorthDollars,
            latestHouseCashDollars = latest.houseCashDollars,
            netWorthDeltaSinceFirstDollars = nwDelta,
            houseCashDeltaSinceFirstDollars = houseDelta,
            peakNetWorthDollars = peak,
            statusHeadline = headline,
        )
    }
}
