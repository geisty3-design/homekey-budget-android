package com.geist.homekey.domain

import com.geist.homekey.data.BudgetCategoryEntity
import com.geist.homekey.data.BudgetTransactionEntity
import com.geist.homekey.data.FinancialAccountEntity
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

// ============================================================================
// SEASON 2 · WAVE 2 (v5.5.0) — AGGRESSIVE DEBT-KILL MASTERY, 0%-APR BALANCE
// TRANSFER BREAK-EVEN, DEFERRED-INTEREST CLIFF SHIELD, PER-DIEM BURN TICKER,
// ROLLOVER CASCADE, ANNUAL-FEE CARD ROI GRADER & BANK-FEE LEAKAGE DETECTOR
// ============================================================================

// 1. 0%-APR Balance-Transfer vs. Keep-Current-Card Break-Even
data class BalanceTransferCardEvaluation(
    val accountId: String,
    val accountLabel: String,
    val currentBalanceDollars: Double,
    val currentAprPercent: Double,
    val transferFeePercent: Double,
    val promoWindowMonths: Int,
    val upfrontTransferFeeDollars: Double,
    val monthlyPaymentAllocatedDollars: Double,
    val requiredMonthlyToClearInPromoDollars: Double,
    val clears100PctInsidePromoWindow: Boolean,
    val keepCurrentCardTotalInterestDollars: Double,
    val keepCurrentCardMonthsToPayoff: Int,
    val transferTotalCostFeesPlusResidualInterestDollars: Double,
    val netSavingsWithBalanceTransferDollars: Double,
    val breakEvenMonths: Int,
    val verdictCode: String, // TRANSFER_WINS | KEEP_CURRENT_FAST_PAYOFF | LOW_APR_SKIP
    val verdictSummary: String,
)

data class BalanceTransferBreakEvenReport(
    val hasActiveDebts: Boolean,
    val configuredFeePercent: Double,
    val configuredPromoMonths: Int,
    val rows: List<BalanceTransferCardEvaluation>,
    val totalPotentialNetSavingsDollars: Double,
    val mortgageUnderwritingGuardNote: String,
)

// 2. Promo-APR & Store-Card Deferred-Interest Cliff Shield
data class PromoAprCliffRecord(
    val id: String,
    val title: String,
    val currentBalanceDollars: Double,
    val originalPromoPurchaseDollars: Double,
    val expirationDateIso: String,
    val deferredRetroactiveAprPercent: Double = 29.99,
    val isDeferredRetroactiveInterest: Boolean = true,
)

data class EvaluatedPromoCliffRow(
    val record: PromoAprCliffRecord,
    val daysUntilExpiration: Int,
    val safeZeroTargetDateIso: String, // 30 days before expiration
    val monthsUntilSafeZero: Int,
    val requiredMonthlyPaymentForSafeZeroDollars: Double,
    val estimatedRetroactiveInterestPenaltyDollars: Double,
    val urgencyCode: String, // CLEARED | CRITICAL_30D | URGENT_90D | SAFE_PACE
    val urgencyBadge: String,
)

data class PromoAprCliffShieldReport(
    val rows: List<EvaluatedPromoCliffRow>,
    val totalPromoBalanceAtRiskDollars: Double,
    val totalRetroactivePenaltyProtectedDollars: Double,
    val urgentCount: Int,
)

// 3. Daily Per-Diem Interest Burn Ticker & Micro-Payment Impact Meter
data class PerDebtDailyBurnRow(
    val accountId: String,
    val accountLabel: String,
    val balanceDollars: Double,
    val aprPercent: Double,
    val dailyInterestBurnDollars: Double,
    val monthlyInterestBurnDollars: Double,
)

data class PerDiemInterestBurnAndMicroPayReport(
    val hasActiveDebts: Boolean,
    val totalDailyInterestBurnDollars: Double,
    val totalMonthlyInterestBurnDollars: Double,
    val totalAnnualInterestRunRateDollars: Double,
    val perDebtRows: List<PerDebtDailyBurnRow>,
    val microPaymentCandidateDollars: Double,
    val targetDebtLabel: String?,
    val targetDebtAprPercent: Double,
    val annualInterestKilledPerMicroPayDollars: Double,
    val lifetimePayoffInterestSavedByOneMicroPayDollars: Double,
    val daysOfInterestBurnEliminatedPerYear: Double,
    val headlineTickerSummary: String,
)

// 4. Debt Rollover Cascade Visualizer (Debt #1 -> Debt #2 -> PA House HYSA)
data class DebtCascadeStage(
    val stageNumber: Int,
    val stageType: String, // DEBT_PAYOFF | HOUSE_VAULT_ROLLOVER
    val targetTitle: String,
    val startingBalanceDollars: Double,
    val aprPercent: Double,
    val monthlyPaymentFocusedDollars: Double,
    val rolledInFromPriorDebtsDollars: Double,
    val payoffMonthOffset: Int,
    val projectedCompletionMonthLabel: String,
    val summaryDescription: String,
)

data class DebtRolloverCascadeReport(
    val hasActiveDebts: Boolean,
    val lockedMonthlyDebtAttackBudgetDollars: Double,
    val baseMonthlySavingsBeforeDebtFreeDollars: Double,
    val stages: List<DebtCascadeStage>,
    val finalDebtFreeMonthLabel: String,
    val postDebtFreeTotalMonthlyHouseAndSavingsDollars: Double,
    val annualExtraWealthUnlockedAfterDebtFreeDollars: Double,
)

// 5. Credit-Card Annual-Fee vs. Real Checkbook Rewards ROI Grader
data class AnnualFeeCardAuditInput(
    val id: String,
    val cardName: String,
    val linkedAccountId: String = "",
    val annualFeeDollars: Double,
    val avgRewardsRatePercent: Double = 2.0,
    val annualCreditsActuallyUsedDollars: Double = 0.0,
)

data class EvaluatedAnnualFeeCardRow(
    val input: AnnualFeeCardAuditInput,
    val verifiedAnnualizedCardSpendDollars: Double,
    val spendSourceLabel: String,
    val earnedRewardsDollars: Double,
    val totalAnnualValueDollars: Double,
    val netGainOrLossDollars: Double,
    val breakEvenAnnualSpendRequiredDollars: Double,
    val grade: String, // A+ | B | C | D_DOWNGRADE
    val ficoSafeRecommendation: String,
)

data class AnnualFeeCardRoiReport(
    val rows: List<EvaluatedAnnualFeeCardRow>,
    val totalAnnualFeesDollars: Double,
    val totalNetRewardsAfterFeesDollars: Double,
    val downgradeCandidatesCount: Int,
)

// 6. Posted Interest, Bank-Fee & Late-Fee Leakage Detector + Waiver Script
data class DetectedFeeLeakageItem(
    val transactionId: String,
    val dateIso: String,
    val title: String,
    val amountDollars: Double,
    val bucketType: String, // INTEREST_CHARGE | LATE_OR_OVERDRAFT_FEE | ATM_OR_SERVICE_FEE
    val bucketLabel: String,
    val isCourtesyWaiverCandidate: Boolean,
)

data class FeeAndInterestLeakageReport(
    val trailing12MonthsItems: List<DetectedFeeLeakageItem>,
    val totalTrailing12MonthLeakageDollars: Double,
    val postedInterestChargesDollars: Double,
    val lateAndOverdraftFeesDollars: Double,
    val atmAndServiceFeesDollars: Double,
    val refundableWaiverCandidatesDollars: Double,
    val courtesyWaiverCallScript: String,
)

data class Wave2DebtKillMasteryBundle(
    val balanceTransferReport: BalanceTransferBreakEvenReport,
    val promoCliffShieldReport: PromoAprCliffShieldReport,
    val perDiemBurnAndMicroPayReport: PerDiemInterestBurnAndMicroPayReport,
    val rolloverCascadeReport: DebtRolloverCascadeReport,
    val annualFeeRoiReport: AnnualFeeCardRoiReport,
    val feeLeakageReport: FeeAndInterestLeakageReport,
)

object FlagshipV55Engine {

    private val monthFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM yyyy", Locale.US)

    fun parsePromoCliffRecords(rawJson: String?): List<PromoAprCliffRecord> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(rawJson)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id", "").trim()
                    val title = o.optString("title", "").trim()
                    if (id.isNotBlank() && title.isNotBlank()) {
                        add(
                            PromoAprCliffRecord(
                                id = id,
                                title = title,
                                currentBalanceDollars = o.optDouble("currentBalanceDollars", 0.0).coerceAtLeast(0.0),
                                originalPromoPurchaseDollars = o.optDouble("originalPromoPurchaseDollars", 0.0).coerceAtLeast(0.0),
                                expirationDateIso = o.optString("expirationDateIso", ""),
                                deferredRetroactiveAprPercent = o.optDouble("deferredRetroactiveAprPercent", 29.99).coerceAtLeast(0.0),
                                isDeferredRetroactiveInterest = o.optBoolean("isDeferredRetroactiveInterest", true),
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun serializePromoCliffRecords(records: List<PromoAprCliffRecord>): String {
        val arr = JSONArray()
        records.forEach { r ->
            arr.put(
                JSONObject()
                    .put("id", r.id)
                    .put("title", r.title)
                    .put("currentBalanceDollars", r.currentBalanceDollars)
                    .put("originalPromoPurchaseDollars", r.originalPromoPurchaseDollars)
                    .put("expirationDateIso", r.expirationDateIso)
                    .put("deferredRetroactiveAprPercent", r.deferredRetroactiveAprPercent)
                    .put("isDeferredRetroactiveInterest", r.isDeferredRetroactiveInterest)
            )
        }
        return arr.toString()
    }

    fun parseAnnualFeeAudits(rawJson: String?): List<AnnualFeeCardAuditInput> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(rawJson)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id", "").trim()
                    val cardName = o.optString("cardName", "").trim()
                    if (id.isNotBlank() && cardName.isNotBlank()) {
                        add(
                            AnnualFeeCardAuditInput(
                                id = id,
                                cardName = cardName,
                                linkedAccountId = o.optString("linkedAccountId", ""),
                                annualFeeDollars = o.optDouble("annualFeeDollars", 95.0).coerceAtLeast(0.0),
                                avgRewardsRatePercent = o.optDouble("avgRewardsRatePercent", 2.0).coerceAtLeast(0.1),
                                annualCreditsActuallyUsedDollars = o.optDouble("annualCreditsActuallyUsedDollars", 0.0).coerceAtLeast(0.0),
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun serializeAnnualFeeAudits(items: List<AnnualFeeCardAuditInput>): String {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject()
                    .put("id", item.id)
                    .put("cardName", item.cardName)
                    .put("linkedAccountId", item.linkedAccountId)
                    .put("annualFeeDollars", item.annualFeeDollars)
                    .put("avgRewardsRatePercent", item.avgRewardsRatePercent)
                    .put("annualCreditsActuallyUsedDollars", item.annualCreditsActuallyUsedDollars)
            )
        }
        return arr.toString()
    }

    fun evaluateWave2DebtKillMastery(
        threeAcctReport: ThreeAccountSmartBudgetReport,
        eligibleAccounts: List<FinancialAccountEntity>,
        allEligibleTransactions: List<BudgetTransactionEntity>,
        categories: List<BudgetCategoryEntity>,
        balanceTransferFeePercentRaw: Double = 3.0,
        balanceTransferPromoMonthsRaw: Int = 18,
        rawPromoCliffJson: String? = "[]",
        microPaymentCandidateRaw: Double = 50.0,
        rawAnnualFeeAuditsJson: String? = "[]",
        today: LocalDate = LocalDate.now(),
    ): Wave2DebtKillMasteryBundle {
        val hasRealAccount = eligibleAccounts.any {
            !it.id.endsWith("_sample") && !it.lastSyncedLabel.contains("sample", ignoreCase = true)
        }
        val cleanTxs = if (hasRealAccount) {
            allEligibleTransactions.filterNot { it.accountId.endsWith("_sample") }
        } else {
            emptyList()
        }

        val btReport = evaluateBalanceTransferBreakEven(
            threeAcctReport = threeAcctReport,
            transferFeePercentRaw = balanceTransferFeePercentRaw,
            promoMonthsRaw = balanceTransferPromoMonthsRaw,
        )
        val cliffReport = evaluatePromoAprCliffShield(
            rawPromoCliffJson = rawPromoCliffJson,
            today = today,
        )
        val perDiemReport = evaluatePerDiemInterestAndMicroPay(
            threeAcctReport = threeAcctReport,
            microPaymentCandidateRaw = microPaymentCandidateRaw,
        )
        val cascadeReport = evaluateDebtRolloverCascade(
            threeAcctReport = threeAcctReport,
            today = today,
        )
        val annualFeeReport = evaluateAnnualFeeCardRoi(
            rawAnnualFeeAuditsJson = rawAnnualFeeAuditsJson,
            cleanTxs = cleanTxs,
            categories = categories,
        )
        val leakageReport = evaluateFeeAndInterestLeakage(
            cleanTxs = cleanTxs,
            today = today,
        )

        return Wave2DebtKillMasteryBundle(
            balanceTransferReport = btReport,
            promoCliffShieldReport = cliffReport,
            perDiemBurnAndMicroPayReport = perDiemReport,
            rolloverCascadeReport = cascadeReport,
            annualFeeRoiReport = annualFeeReport,
            feeLeakageReport = leakageReport,
        )
    }

    // ------------------------------------------------------------------------
    // 1. 0%-APR BALANCE-TRANSFER VS. KEEP-CURRENT-CARD BREAK-EVEN
    // ------------------------------------------------------------------------
    fun evaluateBalanceTransferBreakEven(
        threeAcctReport: ThreeAccountSmartBudgetReport,
        transferFeePercentRaw: Double = 3.0,
        promoMonthsRaw: Int = 18,
    ): BalanceTransferBreakEvenReport {
        val feePct = transferFeePercentRaw.coerceIn(0.0, 10.0)
        val promoMonths = promoMonthsRaw.coerceIn(6, 30)
        val debts = threeAcctReport.activeDebts

        val mortgageGuardNote =
            "PA Mortgage Underwriting Rule: Avoid applying for any new 0%-transfer credit card within 90–120 days of mortgage pre-approval or closing so hard inquiries & new-account age never ding your FICO tier."

        if (debts.isEmpty()) {
            return BalanceTransferBreakEvenReport(
                hasActiveDebts = false,
                configuredFeePercent = feePct,
                configuredPromoMonths = promoMonths,
                rows = emptyList(),
                totalPotentialNetSavingsDollars = 0.0,
                mortgageUnderwritingGuardNote = mortgageGuardNote,
            )
        }

        val extraMonthlyPool = max(threeAcctReport.monthlyExtraDebtKillDollars, 50.0)

        val rows = debts.mapIndexed { idx, d ->
            // Highest-APR target gets primary extra attack pool; secondary debts get their minimum + modest share
            val allocatedMonthly = if (idx == 0) {
                d.minimumMonthlyPaymentDollars + extraMonthlyPool
            } else {
                d.minimumMonthlyPaymentDollars + roundCents(extraMonthlyPool * 0.35)
            }

            val keepSim = simulateSingleDebtPayoff(
                startingBalance = d.balanceDollars,
                aprPercent = d.aprPercent,
                monthlyPayment = allocatedMonthly,
            )

            val upfrontFee = roundCents(d.balanceDollars * (feePct / 100.0))
            val transferredStart = d.balanceDollars + upfrontFee
            val reqMonthlyForPromoZero = roundCents(transferredStart / promoMonths.toDouble())
            val paidDuringPromo = min(transferredStart, allocatedMonthly * promoMonths)
            val residualAfterPromo = (transferredStart - paidDuringPromo).coerceAtLeast(0.0)
            val clearsInsidePromo = residualAfterPromo <= 0.5

            val residualInterest = if (residualAfterPromo > 0.5) {
                // Post-promo go-to APR conservatively modeled at current card APR (or 19.99% floor for promo cards)
                simulateSingleDebtPayoff(
                    startingBalance = residualAfterPromo,
                    aprPercent = max(d.aprPercent, 19.99),
                    monthlyPayment = allocatedMonthly,
                ).second
            } else 0.0

            val totalTransferCost = roundCents(upfrontFee + residualInterest)
            val netSavings = roundCents(keepSim.second - totalTransferCost)

            val firstMonthInterest = d.balanceDollars * ((d.aprPercent / 100.0) / 12.0)
            val breakEvenMo = if (firstMonthInterest > 0.5) {
                ceil(upfrontFee / firstMonthInterest).toInt().coerceAtLeast(1)
            } else 99

            val (verdictCode, summary) = when {
                d.aprPercent < 8.0 -> "LOW_APR_SKIP" to
                    "Keep ${d.accountLabel}: ${String.format(Locale.US, "%.2f%%", d.aprPercent)} APR is already low — skip the ${fmtWhole(upfrontFee)} transfer fee."
                netSavings >= 35.0 -> "TRANSFER_WINS" to
                    "0% Transfer Saves ${fmtWhole(netSavings)} net (after ${fmtWhole(upfrontFee)} fee · breaks even in ${breakEvenMo} mo). Pay ${fmtWhole(reqMonthlyForPromoZero)}/mo to hit $0 inside ${promoMonths} mo."
                else -> "KEEP_CURRENT_FAST_PAYOFF" to
                    "Keep & Attack Directly: At ${fmtWhole(allocatedMonthly)}/mo you wipe this out in ${keepSim.first} mo (${fmtWhole(keepSim.second)} interest), beating a ${fmtWhole(upfrontFee)} upfront fee."
            }

            BalanceTransferCardEvaluation(
                accountId = d.accountId,
                accountLabel = d.accountLabel,
                currentBalanceDollars = d.balanceDollars,
                currentAprPercent = d.aprPercent,
                transferFeePercent = feePct,
                promoWindowMonths = promoMonths,
                upfrontTransferFeeDollars = upfrontFee,
                monthlyPaymentAllocatedDollars = roundCents(allocatedMonthly),
                requiredMonthlyToClearInPromoDollars = reqMonthlyForPromoZero,
                clears100PctInsidePromoWindow = clearsInsidePromo,
                keepCurrentCardTotalInterestDollars = keepSim.second,
                keepCurrentCardMonthsToPayoff = keepSim.first,
                transferTotalCostFeesPlusResidualInterestDollars = totalTransferCost,
                netSavingsWithBalanceTransferDollars = netSavings,
                breakEvenMonths = breakEvenMo,
                verdictCode = verdictCode,
                verdictSummary = summary,
            )
        }

        val totalNetGain = roundCents(
            rows.filter { it.netSavingsWithBalanceTransferDollars > 0.0 }
                .sumOf { it.netSavingsWithBalanceTransferDollars }
        )

        return BalanceTransferBreakEvenReport(
            hasActiveDebts = true,
            configuredFeePercent = feePct,
            configuredPromoMonths = promoMonths,
            rows = rows,
            totalPotentialNetSavingsDollars = totalNetGain,
            mortgageUnderwritingGuardNote = mortgageGuardNote,
        )
    }

    // ------------------------------------------------------------------------
    // 2. PROMO-APR & STORE-CARD DEFERRED-INTEREST CLIFF SHIELD
    // ------------------------------------------------------------------------
    fun evaluatePromoAprCliffShield(
        rawPromoCliffJson: String?,
        today: LocalDate = LocalDate.now(),
    ): PromoAprCliffShieldReport {
        val records = parsePromoCliffRecords(rawPromoCliffJson)
        if (records.isEmpty()) {
            return PromoAprCliffShieldReport(
                rows = emptyList(),
                totalPromoBalanceAtRiskDollars = 0.0,
                totalRetroactivePenaltyProtectedDollars = 0.0,
                urgentCount = 0,
            )
        }

        val rows = records.map { rec ->
            val expDate = runCatching { LocalDate.parse(rec.expirationDateIso) }.getOrElse { today.plusMonths(6) }
            val daysLeft = ChronoUnit.DAYS.between(today, expDate).toInt()
            val safeZeroDate = expDate.minusDays(30)
            val safeDaysLeft = ChronoUnit.DAYS.between(today, safeZeroDate).toInt().coerceAtLeast(1)
            val monthsForSafeZero = max(1, ceil(safeDaysLeft / 30.0).toInt())

            val reqMonthly = if (rec.currentBalanceDollars <= 0.01) {
                0.0
            } else {
                roundCents(rec.currentBalanceDollars / monthsForSafeZero.toDouble())
            }

            // Deferred-interest store promos charge retroactive APR on the ORIGINAL purchase from Day 1 (typically 12 mo) if $1 remains!
            val basePrincipalForPenalty = max(rec.originalPromoPurchaseDollars, rec.currentBalanceDollars)
            val estPenalty = if (rec.currentBalanceDollars <= 0.01) {
                0.0
            } else if (rec.isDeferredRetroactiveInterest) {
                roundCents(basePrincipalForPenalty * (rec.deferredRetroactiveAprPercent / 100.0))
            } else {
                roundCents(rec.currentBalanceDollars * (rec.deferredRetroactiveAprPercent / 100.0) * 0.5)
            }

            val (urgencyCode, badge) = when {
                rec.currentBalanceDollars <= 0.01 -> "CLEARED" to "Paid In Full ✓"
                daysLeft <= 35 -> "CRITICAL_30D" to "CRITICAL · ${daysLeft.coerceAtLeast(0)}d Left!"
                daysLeft <= 95 -> "URGENT_90D" to "Due in ${daysLeft}d · ${fmtWhole(reqMonthly)}/mo"
                else -> "SAFE_PACE" to "${fmtWhole(reqMonthly)}/mo -> $0 by $safeZeroDate"
            }

            EvaluatedPromoCliffRow(
                record = rec,
                daysUntilExpiration = daysLeft,
                safeZeroTargetDateIso = safeZeroDate.toString(),
                monthsUntilSafeZero = monthsForSafeZero,
                requiredMonthlyPaymentForSafeZeroDollars = reqMonthly,
                estimatedRetroactiveInterestPenaltyDollars = estPenalty,
                urgencyCode = urgencyCode,
                urgencyBadge = badge,
            )
        }.sortedBy { it.daysUntilExpiration }

        val atRisk = roundCents(rows.sumOf { it.record.currentBalanceDollars })
        val penaltyProtected = roundCents(rows.sumOf { it.estimatedRetroactiveInterestPenaltyDollars })
        val urgentCnt = rows.count { it.urgencyCode in setOf("CRITICAL_30D", "URGENT_90D") }

        return PromoAprCliffShieldReport(
            rows = rows,
            totalPromoBalanceAtRiskDollars = atRisk,
            totalRetroactivePenaltyProtectedDollars = penaltyProtected,
            urgentCount = urgentCnt,
        )
    }

    // ------------------------------------------------------------------------
    // 3. DAILY PER-DIEM INTEREST BURN TICKER & MICRO-PAYMENT IMPACT METER
    // ------------------------------------------------------------------------
    fun evaluatePerDiemInterestAndMicroPay(
        threeAcctReport: ThreeAccountSmartBudgetReport,
        microPaymentCandidateRaw: Double = 50.0,
    ): PerDiemInterestBurnAndMicroPayReport {
        val microAmt = microPaymentCandidateRaw.coerceIn(10.0, 10_000.0)
        val debts = threeAcctReport.activeDebts
        if (debts.isEmpty()) {
            return PerDiemInterestBurnAndMicroPayReport(
                hasActiveDebts = false,
                totalDailyInterestBurnDollars = 0.0,
                totalMonthlyInterestBurnDollars = 0.0,
                totalAnnualInterestRunRateDollars = 0.0,
                perDebtRows = emptyList(),
                microPaymentCandidateDollars = microAmt,
                targetDebtLabel = null,
                targetDebtAprPercent = 0.0,
                annualInterestKilledPerMicroPayDollars = 0.0,
                lifetimePayoffInterestSavedByOneMicroPayDollars = 0.0,
                daysOfInterestBurnEliminatedPerYear = 0.0,
                headlineTickerSummary = "$0.00/day interest burn — 100% of your money works for you!",
            )
        }

        val rows = debts.map { d ->
            val annual = d.balanceDollars * (d.aprPercent / 100.0)
            PerDebtDailyBurnRow(
                accountId = d.accountId,
                accountLabel = d.accountLabel,
                balanceDollars = d.balanceDollars,
                aprPercent = d.aprPercent,
                dailyInterestBurnDollars = roundCents(annual / 365.0),
                monthlyInterestBurnDollars = roundCents(annual / 12.0),
            )
        }

        val totalAnnual = debts.sumOf { it.balanceDollars * (it.aprPercent / 100.0) }
        val totalDaily = roundCents(totalAnnual / 365.0)
        val totalMonthly = roundCents(totalAnnual / 12.0)

        val top = debts.first()
        val effectiveMicro = min(microAmt, top.balanceDollars)
        val annualKilled = roundCents(effectiveMicro * (top.aprPercent / 100.0))

        val plannedMonthlyOnTop = top.minimumMonthlyPaymentDollars +
            max(threeAcctReport.monthlyExtraDebtKillDollars, 25.0)
        val baseInterest = simulateSingleDebtPayoff(top.balanceDollars, top.aprPercent, plannedMonthlyOnTop).second
        val afterMicroInterest = simulateSingleDebtPayoff(
            (top.balanceDollars - effectiveMicro).coerceAtLeast(0.0),
            top.aprPercent,
            plannedMonthlyOnTop,
        ).second
        val lifetimeSaved = roundCents((baseInterest - afterMicroInterest).coerceAtLeast(0.0))
        val daysBurnKilled = if (totalDaily > 0.01) {
            roundCents(annualKilled / totalDaily)
        } else 0.0

        val tickerHeadline =
            "Active debt burns ${String.format(Locale.US, "$%,.2f", totalDaily)}/day (${fmtWhole(totalMonthly)}/mo). " +
                "One ${fmtWhole(effectiveMicro)} micro-payment to ${top.accountLabel} permanently erases ${String.format(Locale.US, "$%,.2f", lifetimeSaved)} in payoff interest!"

        return PerDiemInterestBurnAndMicroPayReport(
            hasActiveDebts = true,
            totalDailyInterestBurnDollars = totalDaily,
            totalMonthlyInterestBurnDollars = totalMonthly,
            totalAnnualInterestRunRateDollars = roundCents(totalAnnual),
            perDebtRows = rows,
            microPaymentCandidateDollars = microAmt,
            targetDebtLabel = top.accountLabel,
            targetDebtAprPercent = top.aprPercent,
            annualInterestKilledPerMicroPayDollars = annualKilled,
            lifetimePayoffInterestSavedByOneMicroPayDollars = lifetimeSaved,
            daysOfInterestBurnEliminatedPerYear = daysBurnKilled,
            headlineTickerSummary = tickerHeadline,
        )
    }

    // ------------------------------------------------------------------------
    // 4. DEBT ROLLOVER CASCADE VISUALIZER (DEBT #1 -> DEBT #2 -> PA HOUSE HYSA)
    // ------------------------------------------------------------------------
    fun evaluateDebtRolloverCascade(
        threeAcctReport: ThreeAccountSmartBudgetReport,
        today: LocalDate = LocalDate.now(),
    ): DebtRolloverCascadeReport {
        val debts = threeAcctReport.activeDebts
        val lockedDebtBudget = roundCents(
            threeAcctReport.totalMinMonthlyDebtPaymentsDollars + threeAcctReport.monthlyExtraDebtKillDollars
        )
        val baseSavings = threeAcctReport.monthlySavingsTransferDollars

        if (debts.isEmpty()) {
            return DebtRolloverCascadeReport(
                hasActiveDebts = false,
                lockedMonthlyDebtAttackBudgetDollars = 0.0,
                baseMonthlySavingsBeforeDebtFreeDollars = baseSavings,
                stages = emptyList(),
                finalDebtFreeMonthLabel = "Debt-Free Today",
                postDebtFreeTotalMonthlyHouseAndSavingsDollars = baseSavings,
                annualExtraWealthUnlockedAfterDebtFreeDollars = roundCents(baseSavings * 12.0),
            )
        }

        val balances = debts.map { it.balanceDollars }.toDoubleArray()
        val clearedAtMonth = IntArray(debts.size) { -1 }
        val effectiveExtra = max(threeAcctReport.monthlyExtraDebtKillDollars, 25.0)
        val totalPoolPerMonth = debts.sumOf { it.minimumMonthlyPaymentDollars } + effectiveExtra

        var month = 0
        while (month < 360 && balances.any { it > 0.01 }) {
            month++
            var pool = totalPoolPerMonth
            for (i in balances.indices) {
                if (balances[i] > 0.01) {
                    balances[i] += balances[i] * ((debts[i].aprPercent / 100.0) / 12.0)
                }
            }
            for (i in balances.indices) {
                if (balances[i] > 0.01 && pool > 0.0) {
                    val pay = min(balances[i], min(pool, debts[i].minimumMonthlyPaymentDollars))
                    balances[i] -= pay
                    pool -= pay
                    if (balances[i] <= 0.01 && clearedAtMonth[i] == -1) {
                        clearedAtMonth[i] = month
                    }
                }
            }
            for (i in balances.indices) {
                if (balances[i] > 0.01 && pool > 0.0) {
                    val extra = min(balances[i], pool)
                    balances[i] -= extra
                    pool -= extra
                    if (balances[i] <= 0.01 && clearedAtMonth[i] == -1) {
                        clearedAtMonth[i] = month
                    }
                }
            }
        }

        val startYm = YearMonth.from(today)
        val stages = mutableListOf<DebtCascadeStage>()
        var cumulativeFreedMinimums = 0.0

        debts.forEachIndexed { idx, d ->
            val clearMo = if (clearedAtMonth[idx] > 0) clearedAtMonth[idx] else month.coerceAtLeast(1)
            val label = startYm.plusMonths(clearMo.toLong()).format(monthFmt)
            val focusedPay = roundCents(d.minimumMonthlyPaymentDollars + effectiveExtra + cumulativeFreedMinimums)
            stages.add(
                DebtCascadeStage(
                    stageNumber = idx + 1,
                    stageType = "DEBT_PAYOFF",
                    targetTitle = "Stage ${idx + 1}: Wipe Out ${d.accountLabel}",
                    startingBalanceDollars = d.balanceDollars,
                    aprPercent = d.aprPercent,
                    monthlyPaymentFocusedDollars = focusedPay,
                    rolledInFromPriorDebtsDollars = roundCents(cumulativeFreedMinimums),
                    payoffMonthOffset = clearMo,
                    projectedCompletionMonthLabel = label,
                    summaryDescription = if (cumulativeFreedMinimums > 0.0) {
                        "Rolls +${fmtWhole(cumulativeFreedMinimums)}/mo freed from prior debt(s) -> ${fmtWhole(focusedPay)}/mo total attack until $0 in $label."
                    } else {
                        "Fires ${fmtWhole(focusedPay)}/mo (${fmtWhole(d.minimumMonthlyPaymentDollars)} min + ${fmtWhole(effectiveExtra)} extra) until $0 in $label."
                    },
                )
            )
            cumulativeFreedMinimums += d.minimumMonthlyPaymentDollars
        }

        val finalDebtFreeMo = stages.maxOfOrNull { it.payoffMonthOffset } ?: 1
        val finalLabel = startYm.plusMonths(finalDebtFreeMo.toLong()).format(monthFmt)
        val totalFreedDebtBudget = roundCents(lockedDebtBudget.coerceAtLeast(totalPoolPerMonth))
        val newTotalHouseAndSavings = roundCents(baseSavings + totalFreedDebtBudget)

        stages.add(
            DebtCascadeStage(
                stageNumber = debts.size + 1,
                stageType = "HOUSE_VAULT_ROLLOVER",
                targetTitle = "Stage ${debts.size + 1}: 100% Cascade -> Savings & PA House HYSA",
                startingBalanceDollars = 0.0,
                aprPercent = 4.35,
                monthlyPaymentFocusedDollars = newTotalHouseAndSavings,
                rolledInFromPriorDebtsDollars = totalFreedDebtBudget,
                payoffMonthOffset = finalDebtFreeMo,
                projectedCompletionMonthLabel = "Starts $finalLabel",
                summaryDescription = "100% of your ${fmtWhole(totalFreedDebtBudget)}/mo debt budget cascades into Savings, boosting monthly wealth flow from ${fmtWhole(baseSavings)}/mo -> ${fmtWhole(newTotalHouseAndSavings)}/mo!",
            )
        )

        return DebtRolloverCascadeReport(
            hasActiveDebts = true,
            lockedMonthlyDebtAttackBudgetDollars = totalFreedDebtBudget,
            baseMonthlySavingsBeforeDebtFreeDollars = baseSavings,
            stages = stages,
            finalDebtFreeMonthLabel = finalLabel,
            postDebtFreeTotalMonthlyHouseAndSavingsDollars = newTotalHouseAndSavings,
            annualExtraWealthUnlockedAfterDebtFreeDollars = roundCents(totalFreedDebtBudget * 12.0),
        )
    }

    // ------------------------------------------------------------------------
    // 5. CREDIT-CARD ANNUAL-FEE VS. REAL CHECKBOOK REWARDS ROI GRADER
    // ------------------------------------------------------------------------
    fun evaluateAnnualFeeCardRoi(
        rawAnnualFeeAuditsJson: String?,
        cleanTxs: List<BudgetTransactionEntity>,
        categories: List<BudgetCategoryEntity>,
    ): AnnualFeeCardRoiReport {
        val inputs = parseAnnualFeeAudits(rawAnnualFeeAuditsJson)
        if (inputs.isEmpty()) {
            return AnnualFeeCardRoiReport(
                rows = emptyList(),
                totalAnnualFeesDollars = 0.0,
                totalNetRewardsAfterFeesDollars = 0.0,
                downgradeCandidatesCount = 0,
            )
        }

        val expenseTxs = cleanTxs.filter { it.type == "EXPENSE" && it.amount > 0.0 }
        val distinctMonths = expenseTxs.map { it.monthKey }.distinct().size.coerceAtLeast(1)
        val annualizationFactor = 12.0 / distinctMonths.toDouble()

        val cardEligibleCatIds = categories
            .filter { !it.id.contains("rent", ignoreCase = true) && !it.id.contains("debt", ignoreCase = true) }
            .map { it.id }
            .toSet()
        val annualizedAllCardEligibleSpend = roundCents(
            expenseTxs.filter { it.categoryId in cardEligibleCatIds }.sumOf { it.amount } * annualizationFactor
        )

        val rows = inputs.map { item ->
            val acctTxs = if (item.linkedAccountId.isNotBlank()) {
                expenseTxs.filter { it.accountId == item.linkedAccountId && it.categoryId in cardEligibleCatIds }
            } else emptyList()

            val (annualSpend, sourceLabel) = if (acctTxs.isNotEmpty()) {
                val acctMonths = acctTxs.map { it.monthKey }.distinct().size.coerceAtLeast(1)
                roundCents(acctTxs.sumOf { it.amount } * (12.0 / acctMonths.toDouble())) to "Verified Linked Card Spend"
            } else {
                annualizedAllCardEligibleSpend to "Verified Checkbook Card-Eligible Spend"
            }

            val earnedRewards = roundCents(annualSpend * (item.avgRewardsRatePercent / 100.0))
            val totalVal = roundCents(earnedRewards + item.annualCreditsActuallyUsedDollars)
            val netGain = roundCents(totalVal - item.annualFeeDollars)
            val netFeeAfterCredits = (item.annualFeeDollars - item.annualCreditsActuallyUsedDollars).coerceAtLeast(0.0)
            val breakEvenSpend = if (item.avgRewardsRatePercent > 0.01) {
                roundCents(netFeeAfterCredits / (item.avgRewardsRatePercent / 100.0))
            } else 0.0

            val (grade, advice) = when {
                netGain >= 150.0 -> "A+" to
                    "Keeper ✓: Nets +${fmtWhole(netGain)}/yr above its ${fmtWhole(item.annualFeeDollars)} fee from your real spending."
                netGain >= 25.0 -> "B" to
                    "Positive (+${fmtWhole(netGain)}/yr), though verify whether a $0-fee 2% cashback card would net even more."
                netGain >= -15.0 -> "C" to
                    "Break-Even (${fmtWhole(netGain)}/yr): Needs ${fmtWhole(breakEvenSpend)}/yr spend to justify ${fmtWhole(item.annualFeeDollars)} fee."
                else -> "D_DOWNGRADE" to
                    "Fee Drain (${fmtWhole(netGain)}/yr): Call issuer for a FICO-safe product downgrade to a $0-fee card (do NOT close the line — keep credit limit & age intact!)."
            }

            EvaluatedAnnualFeeCardRow(
                input = item,
                verifiedAnnualizedCardSpendDollars = annualSpend,
                spendSourceLabel = sourceLabel,
                earnedRewardsDollars = earnedRewards,
                totalAnnualValueDollars = totalVal,
                netGainOrLossDollars = netGain,
                breakEvenAnnualSpendRequiredDollars = breakEvenSpend,
                grade = grade,
                ficoSafeRecommendation = advice,
            )
        }

        return AnnualFeeCardRoiReport(
            rows = rows,
            totalAnnualFeesDollars = roundCents(rows.sumOf { it.input.annualFeeDollars }),
            totalNetRewardsAfterFeesDollars = roundCents(rows.sumOf { it.netGainOrLossDollars }),
            downgradeCandidatesCount = rows.count { it.grade in setOf("C", "D_DOWNGRADE") },
        )
    }

    // ------------------------------------------------------------------------
    // 6. POSTED INTEREST, BANK-FEE & LATE-FEE LEAKAGE DETECTOR + WAIVER SCRIPT
    // ------------------------------------------------------------------------
    fun evaluateFeeAndInterestLeakage(
        cleanTxs: List<BudgetTransactionEntity>,
        today: LocalDate = LocalDate.now(),
    ): FeeAndInterestLeakageReport {
        val floorIso = today.minusDays(365).toString()
        val interestPatterns = listOf(
            "interest charge", "finance charge", "purchase interest", "cash advance interest", "debit interest",
        )
        val lateOverdraftPatterns = listOf(
            "late fee", "late payment fee", "overdraft fee", "nsf fee", "insufficient funds", "returned item fee",
        )
        val atmServicePatterns = listOf(
            "atm fee", "non-network atm", "out-of-network atm", "monthly maintenance fee",
            "account maintenance fee", "monthly service fee", "foreign transaction fee", "wire fee", "paper statement fee",
        )

        val detected = mutableListOf<DetectedFeeLeakageItem>()
        cleanTxs
            .filter { it.type == "EXPENSE" && it.amount > 0.0 && it.dateIso >= floorIso && it.dateIso <= today.toString() }
            .sortedByDescending { it.dateIso }
            .forEach { tx ->
                val haystack = "${tx.title} ${tx.merchantRaw} ${tx.note}".lowercase(Locale.US)
                when {
                    interestPatterns.any { haystack.contains(it) } -> detected.add(
                        DetectedFeeLeakageItem(
                            transactionId = tx.id,
                            dateIso = tx.dateIso,
                            title = tx.title,
                            amountDollars = roundCents(tx.amount),
                            bucketType = "INTEREST_CHARGE",
                            bucketLabel = "Interest / Finance Charge",
                            isCourtesyWaiverCandidate = true,
                        )
                    )
                    lateOverdraftPatterns.any { haystack.contains(it) } -> detected.add(
                        DetectedFeeLeakageItem(
                            transactionId = tx.id,
                            dateIso = tx.dateIso,
                            title = tx.title,
                            amountDollars = roundCents(tx.amount),
                            bucketType = "LATE_OR_OVERDRAFT_FEE",
                            bucketLabel = "Late / Overdraft Fee",
                            isCourtesyWaiverCandidate = true,
                        )
                    )
                    atmServicePatterns.any { haystack.contains(it) } -> detected.add(
                        DetectedFeeLeakageItem(
                            transactionId = tx.id,
                            dateIso = tx.dateIso,
                            title = tx.title,
                            amountDollars = roundCents(tx.amount),
                            bucketType = "ATM_OR_SERVICE_FEE",
                            bucketLabel = "ATM / Maintenance Fee",
                            isCourtesyWaiverCandidate = haystack.contains("maintenance") || haystack.contains("service fee"),
                        )
                    )
                }
            }

        val interestSum = roundCents(detected.filter { it.bucketType == "INTEREST_CHARGE" }.sumOf { it.amountDollars })
        val lateSum = roundCents(detected.filter { it.bucketType == "LATE_OR_OVERDRAFT_FEE" }.sumOf { it.amountDollars })
        val atmSum = roundCents(detected.filter { it.bucketType == "ATM_OR_SERVICE_FEE" }.sumOf { it.amountDollars })
        val totalLeak = roundCents(interestSum + lateSum + atmSum)
        val refundableSum = roundCents(detected.filter { it.isCourtesyWaiverCandidate }.sumOf { it.amountDollars })

        val latestCandidate = detected.firstOrNull { it.isCourtesyWaiverCandidate }
        val waiverScript = if (latestCandidate != null) {
            "Hi! I've been a loyal member in good standing and noticed '${latestCandidate.title}' for ${String.format(Locale.US, "$%,.2f", latestCandidate.amountDollars)} posted on ${latestCandidate.dateIso}. " +
                "I've set up automatic payments from my Bills Checking account going forward — would you be able to apply a one-time courtesy fee/interest waiver on my account today? Thank you!"
        } else {
            "Zero refundable late, maintenance, or finance fees detected in your verified trailing-12-month checkbook!"
        }

        return FeeAndInterestLeakageReport(
            trailing12MonthsItems = detected,
            totalTrailing12MonthLeakageDollars = totalLeak,
            postedInterestChargesDollars = interestSum,
            lateAndOverdraftFeesDollars = lateSum,
            atmAndServiceFeesDollars = atmSum,
            refundableWaiverCandidatesDollars = refundableSum,
            courtesyWaiverCallScript = waiverScript,
        )
    }

    private fun simulateSingleDebtPayoff(
        startingBalance: Double,
        aprPercent: Double,
        monthlyPayment: Double,
    ): Pair<Int, Double> {
        if (startingBalance <= 0.01) return 0 to 0.0
        var bal = startingBalance
        var months = 0
        var totalInterest = 0.0
        val effPayment = max(monthlyPayment, startingBalance * ((aprPercent / 100.0) / 12.0) + 10.0)
        while (months < 360 && bal > 0.01) {
            months++
            val interest = bal * ((aprPercent / 100.0) / 12.0)
            bal += interest
            totalInterest += interest
            val pay = min(bal, effPayment)
            bal -= pay
        }
        return months to roundCents(totalInterest)
    }

    private fun roundCents(v: Double): Double = (v * 100.0).roundToInt() / 100.0

    private fun fmtWhole(v: Double): String {
        val rounded = v.roundToInt()
        return if (rounded < 0) {
            "-$" + String.format(Locale.US, "%,d", -rounded)
        } else {
            "$" + String.format(Locale.US, "%,d", rounded)
        }
    }
}
