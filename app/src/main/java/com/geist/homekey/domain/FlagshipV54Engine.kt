package com.geist.homekey.domain

import com.geist.homekey.data.BudgetCategoryEntity
import com.geist.homekey.data.BudgetTransactionEntity
import com.geist.homekey.data.HouseDepositEntity
import com.geist.homekey.data.HouseGoalEntity
import com.geist.homekey.data.RecurringBillEntity
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

// ============================================================================
// SEASON 2 · WAVE 1 (v5.4.0) — 3-ACCOUNT AUTOPILOT, PAYDAY EXECUTION,
// FUN-CARD WEEKEND RUNWAY, MID-CYCLE BILLS TIMING & CLIPBOARD TRANSFER ENGINE
// ============================================================================

data class PaydayThreeAccountStep(
    val stepKey: String, // STEP_BILLS | STEP_FUN | STEP_WEALTH
    val stepNumber: Int,
    val title: String,
    val targetDollars: Double,
    val instruction: String,
    val isManuallyChecked: Boolean,
    val isAutoVerifiedInLedger: Boolean,
    val verificationBadge: String,
) {
    val isCompleted: Boolean get() = isManuallyChecked || isAutoVerifiedInLedger
}

data class PaydayThreeAccountChecklistReport(
    val hasDetectedPaycheck: Boolean,
    val paydayTxId: String,
    val paydayTitle: String,
    val paydayDateIso: String,
    val paydayAmountDollars: Double,
    val daysSincePayday: Int,
    val nextExpectedPaydayIso: String,
    val daysUntilNextPayday: Int,
    val steps: List<PaydayThreeAccountStep>,
    val completedStepsCount: Int,
    val allStepsComplete: Boolean,
    val statusHeadline: String,
)

data class FunAccountRunwayAndFreezeReport(
    val hasVerifiedLiveData: Boolean,
    val payPeriodStartIso: String,
    val nextPaydayIso: String,
    val daysUntilNextPayday: Int,
    val payPeriodFunAllowanceDollars: Double,
    val payPeriodFunSpentDollars: Double,
    val funRemainingUntilPaydayDollars: Double,
    val funPercentUsed: Int,
    val dailyFunSafeAllowanceDollars: Double,
    val weekendFriSunSafeBudgetDollars: Double,
    val freezeStatusCode: String, // HEALTHY | WATCH_80_PCT | FREEZE_UNTIL_PAYDAY
    val freezeBadgeLabel: String,
    val freezeGuidanceMessage: String,
    val redirectAmountIfFrozenDollars: Double,
    val debtFreeDaysAcceleratedIfFrozen: Int,
    val houseKeysDaysAcceleratedIfFrozen: Int,
)

data class UpcomingPayCycleBillDraft(
    val title: String,
    val draftDateIso: String,
    val amountDollars: Double,
    val projectedBillsBalanceAfterDollars: Double,
)

data class BillsAccountTimingGuardrailReport(
    val hasVerifiedLiveData: Boolean,
    val currentBillsCheckingDollars: Double,
    val nextPaydayIso: String,
    val daysUntilNextPayday: Int,
    val billsDraftingBeforePayday: List<UpcomingPayCycleBillDraft>,
    val totalBillsDraftingBeforePaydayDollars: Double,
    val estimatedVariableEssentialsBeforePaydayDollars: Double,
    val lowestProjectedBillsBalanceBeforePaydayDollars: Double,
    val lowestBalanceDateIso: String,
    val safetyFloorDollars: Double,
    val extraHoldbackRequiredForFloorDollars: Double,
    val guardrailStatusCode: String, // TIMING_SAFE | HOLD_EXTRA_IN_BILLS | AWAITING_ACCOUNTS
    val statusHeadline: String,
)

data class DetectedExtraInflowCandidate(
    val transactionId: String,
    val dateIso: String,
    val title: String,
    val totalDepositDollars: Double,
    val extraPortionDollars: Double,
    val kindLabel: String, // "Overtime / Pay Bump" | "Side-Cash / Irregular Credit"
)

data class ExtraInflowThreeAccountSplitReport(
    val detectedCandidates: List<DetectedExtraInflowCandidate>,
    val baselineRegularPaycheckDollars: Double,
    val activeExtraInflowDollars: Double,
    val activeSourceLabel: String,
    val funRewardSharePercent: Int,
    val guiltFreeFunRewardDollars: Double,
    val extraDebtKillDollars: Double,
    val extraSavingsVaultDollars: Double,
    val primaryDebtLabel: String?,
    val summaryRecommendation: String,
)

data class TransferClipboardHelperRow(
    val key: String, // BILLS | FUN | SAVINGS | DEBT_KILL
    val bucketTitle: String,
    val amountDollars: Double,
    val rawNumericCopyText: String, // e.g. "340.00"
    val memoCopyText: String,       // e.g. "HomeKey Fun Allowance ($85/wk cap)"
    val fullSummaryCopyText: String,
)

data class Wave1ThreeAccountAutopilotBundle(
    val paydayChecklist: PaydayThreeAccountChecklistReport,
    val funRunwayAndFreeze: FunAccountRunwayAndFreezeReport,
    val billsTimingGuardrail: BillsAccountTimingGuardrailReport,
    val extraInflowSplitter: ExtraInflowThreeAccountSplitReport,
    val clipboardRows: List<TransferClipboardHelperRow>,
)

object FlagshipV54Engine {

    fun parseCheckedPaydaySteps(rawJson: String?, paydayTxId: String): Set<String> {
        if (rawJson.isNullOrBlank() || paydayTxId.isBlank()) return emptySet()
        return runCatching {
            val obj = JSONObject(rawJson)
            val csv = obj.optString(paydayTxId, "")
            csv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        }.getOrDefault(emptySet())
    }

    fun toggleCheckedPaydayStepJson(
        existingRawJson: String?,
        paydayTxId: String,
        stepKey: String,
    ): String {
        if (paydayTxId.isBlank() || stepKey.isBlank()) return existingRawJson ?: "{}"
        val obj = runCatching { JSONObject(existingRawJson ?: "{}") }.getOrElse { JSONObject() }
        val current = obj.optString(paydayTxId, "")
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toMutableSet()
        if (!current.add(stepKey)) {
            current.remove(stepKey)
        }
        obj.put(paydayTxId, current.joinToString(","))
        return obj.toString()
    }

    fun evaluateWave1ThreeAccountAutopilot(
        threeAcctReport: ThreeAccountSmartBudgetReport,
        allEligibleTransactions: List<BudgetTransactionEntity>,
        recurringBills: List<RecurringBillEntity>,
        detectedRecurringBills: List<DetectedRecurringBillCandidate>,
        houseDeposits: List<HouseDepositEntity>,
        categories: List<BudgetCategoryEntity>,
        goal: HouseGoalEntity,
        rawCheckedPaydayJson: String? = "{}",
        customExtraInflowDollars: Double = 0.0,
        extraInflowFunRewardPercentRaw: Int = 15,
        rawSharedIousJson: String? = "[]",
        today: LocalDate = LocalDate.now(),
    ): Wave1ThreeAccountAutopilotBundle {
        val cleanTxs = if (threeAcctReport.hasVerifiedLiveAccounts) {
            allEligibleTransactions.filterNot { it.accountId.endsWith("_sample") }
        } else {
            emptyList()
        }

        val paydayChecklist = evaluatePaydayChecklist(
            threeAcctReport = threeAcctReport,
            cleanTxs = cleanTxs,
            houseDeposits = houseDeposits,
            categories = categories,
            rawCheckedPaydayJson = rawCheckedPaydayJson,
            today = today,
        )

        val nextPaydayDate = runCatching {
            LocalDate.parse(paydayChecklist.nextExpectedPaydayIso)
        }.getOrElse { today.plusDays(14) }

        val funRunway = evaluateFunRunwayAndFreeze(
            threeAcctReport = threeAcctReport,
            cleanTxs = cleanTxs,
            categories = categories,
            goal = goal,
            paydayChecklist = paydayChecklist,
            nextPaydayDate = nextPaydayDate,
            rawSharedIousJson = rawSharedIousJson,
            today = today,
        )

        val billsTiming = evaluateBillsTimingGuardrail(
            threeAcctReport = threeAcctReport,
            cleanTxs = cleanTxs,
            recurringBills = recurringBills,
            detectedRecurringBills = detectedRecurringBills,
            nextPaydayDate = nextPaydayDate,
            today = today,
        )

        val extraSplitter = evaluateExtraInflowSplitter(
            threeAcctReport = threeAcctReport,
            cleanTxs = cleanTxs,
            customCandidateDollars = customExtraInflowDollars,
            funRewardPercentRaw = extraInflowFunRewardPercentRaw,
            today = today,
        )

        val clipboardRows = buildClipboardTransferSpecs(threeAcctReport)

        return Wave1ThreeAccountAutopilotBundle(
            paydayChecklist = paydayChecklist,
            funRunwayAndFreeze = funRunway,
            billsTimingGuardrail = billsTiming,
            extraInflowSplitter = extraSplitter,
            clipboardRows = clipboardRows,
        )
    }

    // ------------------------------------------------------------------------
    // 1. INTERACTIVE PAYDAY 3-ACCOUNT TRANSFER CHECKLIST & CLEAR-VERIFIER
    // ------------------------------------------------------------------------
    private fun evaluatePaydayChecklist(
        threeAcctReport: ThreeAccountSmartBudgetReport,
        cleanTxs: List<BudgetTransactionEntity>,
        houseDeposits: List<HouseDepositEntity>,
        categories: List<BudgetCategoryEntity>,
        rawCheckedPaydayJson: String?,
        today: LocalDate,
    ): PaydayThreeAccountChecklistReport {
        val paychecks = cleanTxs
            .filter { it.type == "INCOME" && it.amount >= 350.0 }
            .mapNotNull { tx ->
                runCatching { LocalDate.parse(tx.dateIso) to tx }.getOrNull()
            }
            .sortedByDescending { it.first }

        val latestPair = paychecks.firstOrNull()
        val cadenceDays = if (paychecks.size >= 2) {
            val gaps = paychecks.zipWithNext { newer, older ->
                ChronoUnit.DAYS.between(older.first, newer.first).toInt()
            }.filter { it in 6..35 }
            if (gaps.isNotEmpty()) gaps.sorted()[gaps.size / 2] else 14
        } else {
            14
        }

        val nextPaydayDate = if (latestPair != null) {
            var candidate = latestPair.first.plusDays(cadenceDays.toLong())
            while (!candidate.isAfter(today)) {
                candidate = candidate.plusDays(cadenceDays.toLong())
            }
            candidate
        } else {
            // Next Friday fallback when no paycheck logged yet
            var d = today.plusDays(1)
            while (d.dayOfWeek != DayOfWeek.FRIDAY) {
                d = d.plusDays(1)
            }
            d
        }
        val daysUntilNext = ChronoUnit.DAYS.between(today, nextPaydayDate).toInt().coerceAtLeast(1)

        if (!threeAcctReport.hasVerifiedLiveAccounts || latestPair == null) {
            return PaydayThreeAccountChecklistReport(
                hasDetectedPaycheck = false,
                paydayTxId = "",
                paydayTitle = "Awaiting Next Paycheck Deposit",
                paydayDateIso = "",
                paydayAmountDollars = 0.0,
                daysSincePayday = 0,
                nextExpectedPaydayIso = nextPaydayDate.toString(),
                daysUntilNextPayday = daysUntilNext,
                steps = emptyList(),
                completedStepsCount = 0,
                allStepsComplete = false,
                statusHeadline = if (!threeAcctReport.hasVerifiedLiveAccounts) {
                    "Link your Diamond account to activate automatic Payday 3-Account transfer detection."
                } else {
                    "Ready for your next paycheck deposit (est. $nextPaydayDate in ${daysUntilNext}d)."
                },
            )
        }

        val (payDate, payTx) = latestPair
        val daysSince = ChronoUnit.DAYS.between(payDate, today).toInt().coerceAtLeast(0)
        val manualChecked = parseCheckedPaydaySteps(rawCheckedPaydayJson, payTx.id)

        val billsTarget = max(
            threeAcctReport.perPaycheckBillsDollars,
            min(threeAcctReport.billsBucket.recommendedTodayBalanceDollars, payTx.amount),
        ).let { if (it > 0.0) it else threeAcctReport.billsBucket.recommendedTodayBalanceDollars }
        val funTarget = if (threeAcctReport.perPaycheckFunDollars > 0.0) {
            threeAcctReport.perPaycheckFunDollars
        } else {
            threeAcctReport.funBucket.recommendedTodayBalanceDollars
        }
        val wealthTarget = roundCents(
            (if (threeAcctReport.perPaycheckSavingsDollars + threeAcctReport.perPaycheckExtraDebtKillDollars > 0.0) {
                threeAcctReport.perPaycheckSavingsDollars + threeAcctReport.perPaycheckExtraDebtKillDollars
            } else {
                threeAcctReport.savingsBucket.transferDeltaTodayDollars.coerceAtLeast(0.0) +
                    threeAcctReport.immediateExtraDebtKillTodayDollars
            })
        )

        // Auto-verification signals from real balances & ledger rows posted on/after payDate
        val billsAutoVerified = threeAcctReport.billsShortfallTodayDollars <= 0.5 &&
            threeAcctReport.liveCheckingCashDollars + 0.5 >= threeAcctReport.billsBucket.recommendedTodayBalanceDollars &&
            threeAcctReport.billsBucket.recommendedTodayBalanceDollars > 0.0

        val funAutoVerified = (!threeAcctReport.funBucket.isVirtualSubBucket &&
            threeAcctReport.funBucket.currentBalanceDollars >= funTarget * 0.75 && funTarget > 0.0) ||
            cleanTxs.any {
                it.dateIso >= payTx.dateIso &&
                    it.title.contains("fun", ignoreCase = true) &&
                    it.title.contains("transfer", ignoreCase = true)
            }

        val debtCatIds = categories
            .filter { it.groupType !in setOf("NEED", "WANT") || it.id.contains("debt", ignoreCase = true) }
            .map { it.id }
            .toSet()
        val postedHouseDepSincePayday = houseDeposits
            .filter { !it.id.startsWith("dep_seed_") && it.dateIso >= payTx.dateIso }
            .sumOf { it.amount }
        val postedDebtPaySincePayday = cleanTxs
            .filter { it.type == "EXPENSE" && it.dateIso >= payTx.dateIso && it.categoryId in debtCatIds }
            .sumOf { it.amount }
        val wealthAutoVerified = wealthTarget > 0.0 &&
            (postedHouseDepSincePayday + postedDebtPaySincePayday) >= wealthTarget * 0.75

        val steps = listOf(
            PaydayThreeAccountStep(
                stepKey = "STEP_BILLS",
                stepNumber = 1,
                title = "1. Lock ${fmtWhole(billsTarget)} in Bills Account",
                targetDollars = roundCents(billsTarget),
                instruction = "Keep ${fmtWhole(threeAcctReport.billsBucket.recommendedTodayBalanceDollars)} protected in ${threeAcctReport.billsBucket.assignedAccountLabel} for autopays + ${fmtWhole(threeAcctReport.checkingSafetyFloorDollars)} cushion.",
                isManuallyChecked = "STEP_BILLS" in manualChecked,
                isAutoVerifiedInLedger = billsAutoVerified,
                verificationBadge = when {
                    billsAutoVerified -> "Balance Verified ✓"
                    "STEP_BILLS" in manualChecked -> "Checked Off ✓"
                    else -> "Step 1"
                },
            ),
            PaydayThreeAccountStep(
                stepKey = "STEP_FUN",
                stepNumber = 2,
                title = "2. Transfer ${fmtWhole(funTarget)} -> Fun / Spending",
                targetDollars = roundCents(funTarget),
                instruction = "Move ${fmtWhole(funTarget)} to ${threeAcctReport.funBucket.assignedAccountLabel} (${fmtWhole(threeAcctReport.funWeeklySafeLimitDollars)}/wk safe card cap).",
                isManuallyChecked = "STEP_FUN" in manualChecked,
                isAutoVerifiedInLedger = funAutoVerified,
                verificationBadge = when {
                    funAutoVerified -> "Verified ✓"
                    "STEP_FUN" in manualChecked -> "Checked Off ✓"
                    else -> "Step 2"
                },
            ),
            PaydayThreeAccountStep(
                stepKey = "STEP_WEALTH",
                stepNumber = 3,
                title = if (threeAcctReport.activeDebts.isNotEmpty()) {
                    "3. Route ${fmtWhole(wealthTarget)} -> Savings + Debt-Kill"
                } else {
                    "3. Transfer ${fmtWhole(wealthTarget)} -> Savings Vault"
                },
                targetDollars = wealthTarget,
                instruction = if (threeAcctReport.activeDebts.isNotEmpty() && threeAcctReport.primaryTargetDebt != null) {
                    "Move ${fmtWhole(threeAcctReport.perPaycheckSavingsDollars)} to Savings + pay ${fmtWhole(threeAcctReport.perPaycheckExtraDebtKillDollars)} extra principal to ${threeAcctReport.primaryTargetDebt.accountLabel}."
                } else {
                    "Move ${fmtWhole(wealthTarget)} into ${threeAcctReport.savingsBucket.assignedAccountLabel} toward your PA Home & Emergency Vault."
                },
                isManuallyChecked = "STEP_WEALTH" in manualChecked,
                isAutoVerifiedInLedger = wealthAutoVerified,
                verificationBadge = when {
                    wealthAutoVerified -> "Ledger Verified ✓"
                    "STEP_WEALTH" in manualChecked -> "Checked Off ✓"
                    else -> "Step 3"
                },
            ),
        )

        val doneCount = steps.count { it.isCompleted }
        val allDone = doneCount == steps.size

        val headline = when {
            allDone -> "All 3 Payday transfers complete for ${payTx.title} (${fmtWhole(payTx.amount)} on ${payTx.dateIso})!"
            daysSince <= 5 -> "Paycheck landed (${fmtWhole(payTx.amount)} · ${daysSince}d ago) — $doneCount/3 transfers complete."
            else -> "$doneCount/3 transfers verified since ${payTx.dateIso} · Next payday est. $nextPaydayDate (${daysUntilNext}d)."
        }

        return PaydayThreeAccountChecklistReport(
            hasDetectedPaycheck = true,
            paydayTxId = payTx.id,
            paydayTitle = payTx.title,
            paydayDateIso = payTx.dateIso,
            paydayAmountDollars = roundCents(payTx.amount),
            daysSincePayday = daysSince,
            nextExpectedPaydayIso = nextPaydayDate.toString(),
            daysUntilNextPayday = daysUntilNext,
            steps = steps,
            completedStepsCount = doneCount,
            allStepsComplete = allDone,
            statusHeadline = headline,
        )
    }

    // ------------------------------------------------------------------------
    // 2 & 4. FUN ACCOUNT WEEKEND RUNWAY METER + 80% FREEZE & REDIRECT NUDGE
    // ------------------------------------------------------------------------
    private fun evaluateFunRunwayAndFreeze(
        threeAcctReport: ThreeAccountSmartBudgetReport,
        cleanTxs: List<BudgetTransactionEntity>,
        categories: List<BudgetCategoryEntity>,
        goal: HouseGoalEntity,
        paydayChecklist: PaydayThreeAccountChecklistReport,
        nextPaydayDate: LocalDate,
        rawSharedIousJson: String? = "[]",
        today: LocalDate,
    ): FunAccountRunwayAndFreezeReport {
        val daysUntilPayday = ChronoUnit.DAYS.between(today, nextPaydayDate).toInt().coerceAtLeast(1)
        val periodStartDate = if (paydayChecklist.hasDetectedPaycheck && paydayChecklist.daysSincePayday <= 16) {
            runCatching { LocalDate.parse(paydayChecklist.paydayDateIso) }.getOrElse { today.minusDays(7) }
        } else {
            if (today.dayOfMonth >= 15) today.withDayOfMonth(15) else today.withDayOfMonth(1)
        }
        val periodStartIso = periodStartDate.toString()

        if (!threeAcctReport.hasVerifiedLiveAccounts) {
            return FunAccountRunwayAndFreezeReport(
                hasVerifiedLiveData = false,
                payPeriodStartIso = periodStartIso,
                nextPaydayIso = nextPaydayDate.toString(),
                daysUntilNextPayday = daysUntilPayday,
                payPeriodFunAllowanceDollars = 0.0,
                payPeriodFunSpentDollars = 0.0,
                funRemainingUntilPaydayDollars = 0.0,
                funPercentUsed = 0,
                dailyFunSafeAllowanceDollars = 0.0,
                weekendFriSunSafeBudgetDollars = 0.0,
                freezeStatusCode = "HEALTHY",
                freezeBadgeLabel = "Link Account",
                freezeGuidanceMessage = "Link your Diamond account to track your live Fun/Spending weekend & daily runway.",
                redirectAmountIfFrozenDollars = 0.0,
                debtFreeDaysAcceleratedIfFrozen = 0,
                houseKeysDaysAcceleratedIfFrozen = 0,
            )
        }

        val wantCatIds = categories.filter { it.groupType == "WANT" }.map { it.id }.toSet()
        val rawFunSpentInPeriod = cleanTxs.filter {
            it.type == "EXPENSE" &&
                it.dateIso >= periodStartIso &&
                it.dateIso <= today.toString() &&
                it.categoryId in wantCatIds
        }.sumOf { it.amount }
        val iouFunOffsetInPeriod = FlagshipV56Engine.parseSharedIouRecords(rawSharedIousJson)
            .filter {
                it.dateIso >= periodStartIso &&
                    it.dateIso <= today.toString() &&
                    it.categoryId in wantCatIds
            }
            .sumOf { it.friendOwesDollars }
        val funSpentInPeriod = roundCents((rawFunSpentInPeriod - iouFunOffsetInPeriod).coerceAtLeast(0.0))

        val dedicatedFunAcct = !threeAcctReport.funBucket.isVirtualSubBucket
        val funPool = if (dedicatedFunAcct && threeAcctReport.funBucket.currentBalanceDollars > 0.0) {
            roundCents(threeAcctReport.funBucket.currentBalanceDollars + funSpentInPeriod)
        } else {
            val base = max(
                threeAcctReport.perPaycheckFunDollars,
                threeAcctReport.funBucket.recommendedTodayBalanceDollars,
            )
            roundCents(max(base, 25.0))
        }

        val funRemaining = if (dedicatedFunAcct && threeAcctReport.funBucket.currentBalanceDollars > 0.0) {
            roundCents(threeAcctReport.funBucket.currentBalanceDollars)
        } else {
            roundCents((funPool - funSpentInPeriod).coerceAtLeast(0.0))
        }

        val pctUsed = if (funPool > 0.01) {
            ((funSpentInPeriod / funPool) * 100.0).roundToInt().coerceIn(0, 199)
        } else 0

        val dailySafe = roundCents(funRemaining / daysUntilPayday.toDouble())
        val weekendDaysInWindow = min(3, daysUntilPayday)
        val weekendSafe = roundCents(min(funRemaining, dailySafe * weekendDaysInWindow * 1.20))

        // Redirect acceleration math if user freezes Wants until next payday
        val redirectCandidate = roundCents(max(funRemaining, min(100.0, funPool * 0.25)))
        val monthlyDebtAttackPower = (threeAcctReport.totalMinMonthlyDebtPaymentsDollars +
            threeAcctReport.monthlyExtraDebtKillDollars).coerceAtLeast(50.0)
        val debtDaysSaved = if (threeAcctReport.activeDebts.isNotEmpty()) {
            ((redirectCandidate / monthlyDebtAttackPower) * 30.0).roundToInt().coerceAtLeast(1)
        } else 0

        val monthlyHousePower = max(
            threeAcctReport.monthlySavingsTransferDollars,
            goal.plannedMonthlyContribution.coerceAtLeast(100.0),
        )
        val houseDaysSaved = ((redirectCandidate / monthlyHousePower) * 30.0).roundToInt().coerceAtLeast(1)

        val (statusCode, badge, msg) = when {
            funRemaining <= 5.0 || pctUsed >= 100 -> Triple(
                "FREEZE_UNTIL_PAYDAY",
                "Fun Card At $0 · Hold Wants",
                "Your pay-period Fun budget (${fmtWhole(funPool)}) is 100% spent! Pause dining/shopping for ${daysUntilPayday}d until $nextPaydayDate so your Bills & Savings stay 100% untouched.",
            )
            pctUsed >= 80 -> Triple(
                "WATCH_80_PCT",
                "${pctUsed}% Fun Used · ${fmtWhole(funRemaining)} Left",
                "Heads-up: ${fmtWhole(funRemaining)} left in Fun for the next ${daysUntilPayday}d (${fmtWhole(dailySafe)}/day). Freezing Wants now & sweeping ${fmtWhole(funRemaining)} shaves " +
                    (if (debtDaysSaved > 0) "${debtDaysSaved}d off Debt-Free & " else "") +
                    "${houseDaysSaved}d off PA House Keys!",
            )
            else -> Triple(
                "HEALTHY",
                "${fmtWhole(funRemaining)} Fun Left (${100 - pctUsed}%)",
                "Guilt-free Fun runway is healthy: ${fmtWhole(dailySafe)}/day (${fmtWhole(weekendSafe)} safe for Fri–Sun weekend) with zero impact on Bills or Savings.",
            )
        }

        return FunAccountRunwayAndFreezeReport(
            hasVerifiedLiveData = true,
            payPeriodStartIso = periodStartIso,
            nextPaydayIso = nextPaydayDate.toString(),
            daysUntilNextPayday = daysUntilPayday,
            payPeriodFunAllowanceDollars = funPool,
            payPeriodFunSpentDollars = funSpentInPeriod,
            funRemainingUntilPaydayDollars = funRemaining,
            funPercentUsed = pctUsed,
            dailyFunSafeAllowanceDollars = dailySafe,
            weekendFriSunSafeBudgetDollars = weekendSafe,
            freezeStatusCode = statusCode,
            freezeBadgeLabel = badge,
            freezeGuidanceMessage = msg,
            redirectAmountIfFrozenDollars = redirectCandidate,
            debtFreeDaysAcceleratedIfFrozen = debtDaysSaved,
            houseKeysDaysAcceleratedIfFrozen = houseDaysSaved,
        )
    }

    // ------------------------------------------------------------------------
    // 3. BILLS ACCOUNT CALENDAR-DAY TIMING & MID-CYCLE DIP GUARDRAIL
    // ------------------------------------------------------------------------
    private fun evaluateBillsTimingGuardrail(
        threeAcctReport: ThreeAccountSmartBudgetReport,
        cleanTxs: List<BudgetTransactionEntity>,
        recurringBills: List<RecurringBillEntity>,
        detectedRecurringBills: List<DetectedRecurringBillCandidate>,
        nextPaydayDate: LocalDate,
        today: LocalDate,
    ): BillsAccountTimingGuardrailReport {
        val daysUntilPayday = ChronoUnit.DAYS.between(today, nextPaydayDate).toInt().coerceIn(1, 35)
        if (!threeAcctReport.hasVerifiedLiveAccounts) {
            return BillsAccountTimingGuardrailReport(
                hasVerifiedLiveData = false,
                currentBillsCheckingDollars = 0.0,
                nextPaydayIso = nextPaydayDate.toString(),
                daysUntilNextPayday = daysUntilPayday,
                billsDraftingBeforePayday = emptyList(),
                totalBillsDraftingBeforePaydayDollars = 0.0,
                estimatedVariableEssentialsBeforePaydayDollars = 0.0,
                lowestProjectedBillsBalanceBeforePaydayDollars = 0.0,
                lowestBalanceDateIso = today.toString(),
                safetyFloorDollars = 250.0,
                extraHoldbackRequiredForFloorDollars = 0.0,
                guardrailStatusCode = "AWAITING_ACCOUNTS",
                statusHeadline = "Link your Diamond Checking account to simulate exact bill draft dates before next payday.",
            )
        }

        val startBalance = if (threeAcctReport.billsBucket.currentBalanceDollars > 0.0) {
            threeAcctReport.billsBucket.currentBalanceDollars
        } else {
            threeAcctReport.liveCheckingCashDollars
        }
        val floor = threeAcctReport.checkingSafetyFloorDollars.coerceAtLeast(250.0)
        val curYmStr = YearMonth.from(today).toString()
        val recentMonthExpenseTitles = cleanTxs
            .filter { it.type == "EXPENSE" && it.monthKey == curYmStr }
            .map { it.title.lowercase(Locale.US) }

        val cleanBills = recurringBills.filterNot {
            it.id in setOf("bill_rent", "bill_electric", "bill_fiber", "bill_car_loan", "bill_streaming") &&
                cleanTxs.isNotEmpty()
        }

        // Map upcoming drafts strictly inside [today .. nextPaydayDate.minusDays(1)]
        val draftsByDate = mutableMapOf<LocalDate, MutableList<Pair<String, Double>>>()

        for (bill in cleanBills) {
            val d = resolveNextBillDraftDate(bill.dueDayOfMonth, bill.lastPaidMonthKey == curYmStr, today)
            val alreadyInLedger = d.month == today.month && recentMonthExpenseTitles.any { t ->
                val p = bill.title.lowercase(Locale.US).take(6).trim()
                p.length >= 3 && t.contains(p)
            }
            if (!alreadyInLedger && !d.isBefore(today) && d.isBefore(nextPaydayDate)) {
                draftsByDate.getOrPut(d) { mutableListOf() }.add(bill.title to bill.amount.coerceAtLeast(0.0))
            }
        }

        for (cand in detectedRecurringBills) {
            val alreadyInLedger = recentMonthExpenseTitles.any { t ->
                val p = cand.displayTitle.lowercase(Locale.US).take(6).trim()
                p.length >= 3 && t.contains(p)
            }
            val d = resolveNextBillDraftDate(cand.estimatedDueDay, alreadyInLedger, today)
            if (!d.isBefore(today) && d.isBefore(nextPaydayDate)) {
                draftsByDate.getOrPut(d) { mutableListOf() }.add(cand.displayTitle to cand.averageAmount.coerceAtLeast(0.0))
            }
        }

        val dailyEssentialBurn = if (threeAcctReport.remainingEssentialNeedsThisMonthDollars > 0.0) {
            val daysLeftInMo = (YearMonth.from(today).lengthOfMonth() - today.dayOfMonth + 1).coerceAtLeast(1)
            threeAcctReport.remainingEssentialNeedsThisMonthDollars / daysLeftInMo.toDouble()
        } else 0.0

        var running = startBalance
        var lowest = startBalance
        var lowestDate = today
        val recordedDrafts = mutableListOf<UpcomingPayCycleBillDraft>()
        var totalBillsBeforePayday = 0.0

        for (offset in 0 until daysUntilPayday) {
            val d = today.plusDays(offset.toLong())
            running -= dailyEssentialBurn
            draftsByDate[d]?.forEach { (title, amt) ->
                running -= amt
                totalBillsBeforePayday += amt
                recordedDrafts.add(
                    UpcomingPayCycleBillDraft(
                        title = title,
                        draftDateIso = d.toString(),
                        amountDollars = roundCents(amt),
                        projectedBillsBalanceAfterDollars = roundCents(running),
                    )
                )
            }
            if (running < lowest) {
                lowest = running
                lowestDate = d
            }
        }

        val estEssentialsWindow = roundCents(dailyEssentialBurn * daysUntilPayday)
        val extraHoldback = roundCents((floor - lowest).coerceAtLeast(0.0))
        val status = if (extraHoldback > 0.5) "HOLD_EXTRA_IN_BILLS" else "TIMING_SAFE"
        val headline = if (status == "HOLD_EXTRA_IN_BILLS") {
            "Mid-Cycle Dip Alert: ${recordedDrafts.size} bill(s) (${fmtWhole(totalBillsBeforePayday)}) + essentials draft before $nextPaydayDate, dipping Bills Checking to ${fmtWhole(lowest)} on $lowestDate. Hold ${fmtWhole(extraHoldback)} extra in Bills Checking until payday!"
        } else {
            "Timing Safe ✓: After ${recordedDrafts.size} bill draft(s) (${fmtWhole(totalBillsBeforePayday)}) + ${fmtWhole(estEssentialsWindow)} essentials before $nextPaydayDate, Bills Checking stays at ${fmtWhole(lowest)} (above your ${fmtWhole(floor)} floor)."
        }

        return BillsAccountTimingGuardrailReport(
            hasVerifiedLiveData = true,
            currentBillsCheckingDollars = roundCents(startBalance),
            nextPaydayIso = nextPaydayDate.toString(),
            daysUntilNextPayday = daysUntilPayday,
            billsDraftingBeforePayday = recordedDrafts,
            totalBillsDraftingBeforePaydayDollars = roundCents(totalBillsBeforePayday),
            estimatedVariableEssentialsBeforePaydayDollars = estEssentialsWindow,
            lowestProjectedBillsBalanceBeforePaydayDollars = roundCents(lowest),
            lowestBalanceDateIso = lowestDate.toString(),
            safetyFloorDollars = roundCents(floor),
            extraHoldbackRequiredForFloorDollars = extraHoldback,
            guardrailStatusCode = status,
            statusHeadline = headline,
        )
    }

    private fun resolveNextBillDraftDate(
        dueDayOfMonth: Int,
        alreadyPaidThisMonth: Boolean,
        today: LocalDate,
    ): LocalDate {
        val ym = YearMonth.from(today)
        val thisMoDate = ym.atDay(dueDayOfMonth.coerceIn(1, ym.lengthOfMonth()))
        return if (alreadyPaidThisMonth || thisMoDate.isBefore(today)) {
            val nextYm = ym.plusMonths(1)
            nextYm.atDay(dueDayOfMonth.coerceIn(1, nextYm.lengthOfMonth()))
        } else {
            thisMoDate
        }
    }

    // ------------------------------------------------------------------------
    // 5. OVERTIME, SIDE-CASH & IRREGULAR DEPOSIT INSTANT 3-ACCOUNT SPLITTER
    // ------------------------------------------------------------------------
    private fun evaluateExtraInflowSplitter(
        threeAcctReport: ThreeAccountSmartBudgetReport,
        cleanTxs: List<BudgetTransactionEntity>,
        customCandidateDollars: Double,
        funRewardPercentRaw: Int,
        today: LocalDate,
    ): ExtraInflowThreeAccountSplitReport {
        val funRewardPct = funRewardPercentRaw.coerceIn(5, 35)
        val payrollKeywords = listOf("payroll", "direct dep", "salary", "paycheck", "ach credit", "employer", "wages")
        val sideCashKeywords = listOf("venmo", "zelle", "cash app", "cashapp", "paypal", "rebate", "bonus", "refund", "side", "overtime", "commission", "tip")

        val allIncomes = cleanTxs.filter { it.type == "INCOME" && it.amount > 15.0 }
        val regularPaychecks = allIncomes.filter { tx ->
            val low = tx.title.lowercase(Locale.US)
            tx.amount >= 400.0 && (payrollKeywords.any { low.contains(it) } || sideCashKeywords.none { low.contains(it) })
        }
        val sortedAmounts = regularPaychecks.map { it.amount }.sorted()
        val baselinePaycheck = if (sortedAmounts.isNotEmpty()) {
            // Lower-median baseline so overtime spikes stand out above base paycheck
            sortedAmounts[(sortedAmounts.size - 1) / 2]
        } else 0.0

        val windowFloorIso = today.minusDays(30).toString()
        val candidates = mutableListOf<DetectedExtraInflowCandidate>()

        allIncomes
            .filter { it.dateIso >= windowFloorIso && it.dateIso <= today.toString() }
            .sortedByDescending { it.dateIso }
            .forEach { tx ->
                val low = tx.title.lowercase(Locale.US)
                val isSideKeyword = sideCashKeywords.any { low.contains(it) }
                if (isSideKeyword && !payrollKeywords.any { low.contains(it) }) {
                    candidates.add(
                        DetectedExtraInflowCandidate(
                            transactionId = tx.id,
                            dateIso = tx.dateIso,
                            title = tx.title,
                            totalDepositDollars = roundCents(tx.amount),
                            extraPortionDollars = roundCents(tx.amount),
                            kindLabel = "Side-Cash / Irregular Credit",
                        )
                    )
                } else if (baselinePaycheck > 0.0 && tx.amount - baselinePaycheck >= 75.0) {
                    val excess = roundCents(tx.amount - baselinePaycheck)
                    candidates.add(
                        DetectedExtraInflowCandidate(
                            transactionId = tx.id,
                            dateIso = tx.dateIso,
                            title = tx.title,
                            totalDepositDollars = roundCents(tx.amount),
                            extraPortionDollars = excess,
                            kindLabel = "Overtime / Paycheck Boost (+${fmtWhole(excess)} above ${fmtWhole(baselinePaycheck)} base)",
                        )
                    )
                }
            }

        val topDetected = candidates.firstOrNull()
        val activeDollars = when {
            customCandidateDollars > 0.0 -> roundCents(customCandidateDollars)
            topDetected != null -> topDetected.extraPortionDollars
            else -> 0.0
        }
        val activeLabel = when {
            customCandidateDollars > 0.0 -> "Custom Extra Cash / Overtime (${fmtWhole(customCandidateDollars)})"
            topDetected != null -> "${topDetected.title} (${topDetected.dateIso}) · ${topDetected.kindLabel}"
            else -> "No irregular/overtime deposit detected in last 30 days (test any amount below)"
        }

        val funReward = roundCents(activeDollars * (funRewardPct / 100.0))
        val wealthRemainder = roundCents((activeDollars - funReward).coerceAtLeast(0.0))

        val debtShare = when {
            threeAcctReport.activeDebts.isEmpty() -> 0.0
            threeAcctReport.strategyModeKey == "AGGRESSIVE_DEBT_KILL" -> 0.85
            threeAcctReport.strategyModeKey == "MAX_HOUSE_SAVINGS" -> 0.35
            else -> 0.70
        }
        val extraDebt = roundCents(min(threeAcctReport.totalActiveDebtDollars, wealthRemainder * debtShare))
        val extraSavings = roundCents((wealthRemainder - extraDebt).coerceAtLeast(0.0))

        val targetDebtName = threeAcctReport.primaryTargetDebt?.accountLabel
        val summary = when {
            activeDollars <= 0.0 ->
                "Whenever overtime, side-work, Venmo/Zelle, or a bonus lands above your regular ${fmtWhole(baselinePaycheck)} paycheck, HomeKey splits it automatically."
            extraDebt > 0.0 && targetDebtName != null ->
                "Split ${fmtWhole(activeDollars)}: Enjoy ${fmtWhole(funReward)} ($funRewardPct%) guilt-free in Fun, fire ${fmtWhole(extraDebt)} straight at $targetDebtName principal, and bank ${fmtWhole(extraSavings)} in Savings!"
            else ->
                "Split ${fmtWhole(activeDollars)}: Enjoy ${fmtWhole(funReward)} ($funRewardPct%) guilt-free in Fun and sweep ${fmtWhole(extraSavings)} straight into your Savings / PA House Vault!"
        }

        return ExtraInflowThreeAccountSplitReport(
            detectedCandidates = candidates,
            baselineRegularPaycheckDollars = roundCents(baselinePaycheck),
            activeExtraInflowDollars = activeDollars,
            activeSourceLabel = activeLabel,
            funRewardSharePercent = funRewardPct,
            guiltFreeFunRewardDollars = funReward,
            extraDebtKillDollars = extraDebt,
            extraSavingsVaultDollars = extraSavings,
            primaryDebtLabel = targetDebtName,
            summaryRecommendation = summary,
        )
    }

    // ------------------------------------------------------------------------
    // 7. 1-TAP TRANSFER AMOUNT & MEMO CLIPBOARD HELPER
    // ------------------------------------------------------------------------
    fun buildClipboardTransferSpecs(
        threeAcctReport: ThreeAccountSmartBudgetReport,
    ): List<TransferClipboardHelperRow> {
        if (!threeAcctReport.hasVerifiedLiveAccounts) return emptyList()
        val rows = mutableListOf<TransferClipboardHelperRow>()

        val billsAmt = if (threeAcctReport.billsBucket.transferDeltaTodayDollars > 1.0) {
            threeAcctReport.billsBucket.transferDeltaTodayDollars
        } else {
            threeAcctReport.billsBucket.recommendedTodayBalanceDollars
        }
        rows.add(
            TransferClipboardHelperRow(
                key = "BILLS",
                bucketTitle = "1. Bills Account Reserve",
                amountDollars = billsAmt,
                rawNumericCopyText = String.format(Locale.US, "%.2f", billsAmt),
                memoCopyText = "HomeKey Bills & Cushion Reserve (${fmtWhole(billsAmt)})",
                fullSummaryCopyText = "${threeAcctReport.billsBucket.assignedAccountLabel}: ${String.format(Locale.US, "$%,.2f", billsAmt)} — Bills & $250 Floor Reserve",
            )
        )

        val funAmt = if (threeAcctReport.funBucket.transferDeltaTodayDollars > 1.0) {
            threeAcctReport.funBucket.transferDeltaTodayDollars
        } else if (threeAcctReport.funBucket.recommendedTodayBalanceDollars > 0.0) {
            threeAcctReport.funBucket.recommendedTodayBalanceDollars
        } else {
            threeAcctReport.perPaycheckFunDollars
        }
        rows.add(
            TransferClipboardHelperRow(
                key = "FUN",
                bucketTitle = "2. Fun / Spending Transfer",
                amountDollars = funAmt,
                rawNumericCopyText = String.format(Locale.US, "%.2f", funAmt),
                memoCopyText = "HomeKey Fun Allowance (${fmtWhole(threeAcctReport.funWeeklySafeLimitDollars)}/wk cap)",
                fullSummaryCopyText = "${threeAcctReport.funBucket.assignedAccountLabel}: ${String.format(Locale.US, "$%,.2f", funAmt)} — Guilt-Free Fun Allowance",
            )
        )

        val savAmt = if (threeAcctReport.savingsBucket.transferDeltaTodayDollars > 1.0) {
            threeAcctReport.savingsBucket.transferDeltaTodayDollars
        } else if (threeAcctReport.perPaycheckSavingsDollars > 0.0) {
            threeAcctReport.perPaycheckSavingsDollars
        } else {
            threeAcctReport.savingsBucket.recommendedTodayBalanceDollars
        }
        rows.add(
            TransferClipboardHelperRow(
                key = "SAVINGS",
                bucketTitle = "3. Savings Vault Transfer",
                amountDollars = savAmt,
                rawNumericCopyText = String.format(Locale.US, "%.2f", savAmt),
                memoCopyText = "HomeKey Savings & Emergency Shield",
                fullSummaryCopyText = "${threeAcctReport.savingsBucket.assignedAccountLabel}: ${String.format(Locale.US, "$%,.2f", savAmt)} — Savings & House Vault",
            )
        )

        if (threeAcctReport.activeDebts.isNotEmpty() && threeAcctReport.primaryTargetDebt != null) {
            val debtAmt = if (threeAcctReport.immediateExtraDebtKillTodayDollars >= 1.0) {
                threeAcctReport.immediateExtraDebtKillTodayDollars
            } else {
                threeAcctReport.perPaycheckExtraDebtKillDollars
            }
            if (debtAmt > 0.0) {
                val target = threeAcctReport.primaryTargetDebt
                rows.add(
                    TransferClipboardHelperRow(
                        key = "DEBT_KILL",
                        bucketTitle = "Debt-Kill -> ${target.accountLabel}",
                        amountDollars = debtAmt,
                        rawNumericCopyText = String.format(Locale.US, "%.2f", debtAmt),
                        memoCopyText = "HomeKey Extra Principal Debt-Kill (${String.format(Locale.US, "%.2f%%", target.aprPercent)} APR)",
                        fullSummaryCopyText = "${target.accountLabel}: ${String.format(Locale.US, "$%,.2f", debtAmt)} — Extra Principal Attack",
                    )
                )
            }
        }

        return rows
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
