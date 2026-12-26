package com.geist.homekey.domain

import com.geist.homekey.data.BudgetTransactionEntity
import com.geist.homekey.data.FinancialAccountEntity
import com.geist.homekey.data.HouseDepositEntity
import com.geist.homekey.data.HouseGoalEntity
import com.geist.homekey.data.RecurringBillEntity
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToLong

// ============================================================================
// 1. PENDING-CHECK & UNCLEARED-HOLD FLOAT SHIELD
// ============================================================================

data class UnclearedFloatItem(
    val transactionId: String,
    val dateIso: String,
    val title: String,
    val checkNumber: String?,
    val amount: Double,
    val isOutflow: Boolean,
    val daysPending: Int,
)

data class PendingFloatShieldReport(
    val hasLinkedChecking: Boolean,
    val postedCheckingBalance: Double,
    val unclearedOutflowTotal: Double,
    val pendingInflowTotal: Double,
    val trueAvailableCheckingAfterFloat: Double,
    val unclearedCheckCount: Int,
    val pendingHoldCount: Int,
    val oldestPendingDays: Int,
    val breaks250SafetyCushion: Boolean,
    val unclearedItems: List<UnclearedFloatItem>,
    val statusHeadline: String,
)

// ============================================================================
// 2. PAYCHECK-TO-PAYCHECK "CURRENT PAY-PERIOD" ENVELOPE SLICER
// ============================================================================

data class PayPeriodCategorySlice(
    val categoryId: String,
    val categoryName: String,
    val groupType: String,
    val monthlyRemainingDollars: Double,
    val safeAllowanceUntilNextPayday: Double,
    val perDayUntilPaydayDollars: Double,
)

data class PayPeriodEnvelopeSlicerReport(
    val nextPaydayDateIso: String,
    val nextPaydaySourceLabel: String,
    val daysUntilNextPayday: Int,
    val daysRemainingInMonth: Int,
    val payPeriodFractionOfRemainingMonth: Double,
    val totalSafeToSpendUntilNextPayday: Double,
    val dailySafeAllowanceUntilPayday: Double,
    val categorySlices: List<PayPeriodCategorySlice>,
)

// ============================================================================
// 3. AUTOMATIC RECURRING-BILL MATCHER & VARIANCE WATCHDOG
// ============================================================================

data class MatchedRecurringBillRow(
    val billId: String,
    val billTitle: String,
    val matchedTransactionId: String,
    val matchedTransactionTitle: String,
    val matchedDateIso: String,
    val expectedAmount: Double,
    val actualPaidAmount: Double,
    val varianceDollars: Double, // positive = cost MORE than expected
    val isVarianceSpike: Boolean,
    val alreadyMarkedPaid: Boolean,
)

data class RecurringBillAutoMatchReport(
    val selectedMonthKey: String,
    val matchedBills: List<MatchedRecurringBillRow>,
    val autoMarkableCount: Int,
    val spikeCount: Int,
    val unmatchedBillsStillDue: List<RecurringBillEntity>,
    val totalRemainingUnpaidBillsDollars: Double,
)

// ============================================================================
// 4. SMART REFUND, RETURN & WORK-REIMBURSEMENT TRACKER
// ============================================================================

data class PendingRefundItem(
    val id: String,
    val linkedTransactionId: String = "",
    val title: String,
    val expectedAmount: Double,
    val taggedDateIso: String,
    val kind: String = "STORE_RETURN", // STORE_RETURN | WORK_REIMBURSEMENT
    val status: String = "AWAITING",   // AWAITING | CREDITED
)

data class EvaluatedRefundRow(
    val item: PendingRefundItem,
    val daysWaiting: Int,
    val isOverdue14Days: Boolean,
    val detectedMatchingCreditTitle: String?,
)

data class SmartRefundTrackerReport(
    val rows: List<EvaluatedRefundRow>,
    val awaitingCount: Int,
    val overdue14dCount: Int,
    val totalAwaitingRefundDollars: Double,
    val totalCreditedRefundDollars: Double,
    val adjustedMonthSpendAfterExpectedRefunds: Double,
)

// ============================================================================
// 5. DIAMOND HYSA DAILY INTEREST ACCRUAL & PASSIVE-YIELD METER
// ============================================================================

data class HysaDailyInterestReport(
    val verifiedDiamondHouseCash: Double,
    val effectiveApyPercent: Double,
    val apySourceLabel: String,
    val dailyInterestAccrualDollars: Double,
    val monthToDateAccruedInterest: Double,
    val projectedFullMonthInterest: Double,
    val projectedAnnualPassiveYield: Double,
    val postedInterestCreditsYtd: Double,
    val passiveShareOfMonthlyGoalPercent: Double,
    val headlineSummary: String,
)

object FlagshipV44Engine {

    private val checkNumRegex = Regex("""(?:check\s*#?|#)\s*(\d{2,6})""", RegexOption.IGNORE_CASE)

    // ========================================================================
    // 1. PENDING-CHECK & UNCLEARED-HOLD FLOAT SHIELD
    // ========================================================================

    fun evaluatePendingFloatShield(
        eligibleAccounts: List<FinancialAccountEntity>,
        allEligibleTransactions: List<BudgetTransactionEntity>,
        today: LocalDate = LocalDate.now(),
    ): PendingFloatShieldReport {
        val checkingAccounts = eligibleAccounts.filter { it.accountType == "CHECKING" }
        val hasChecking = checkingAccounts.isNotEmpty()
        val postedChecking = roundToCents(checkingAccounts.sumOf { it.currentBalance })

        val checkingIds = checkingAccounts.map { it.id }.toSet()
        val unclearedTxs = allEligibleTransactions.filter { tx ->
            !tx.isCleared && (tx.accountId.isBlank() || checkingIds.isEmpty() || tx.accountId in checkingIds)
        }

        var outflowFloat = 0.0
        var inflowPending = 0.0
        var checkCount = 0
        var holdCount = 0
        var oldestDays = 0

        val items = unclearedTxs.map { tx ->
            val combined = "${tx.title} ${tx.note}"
            val chkMatch = checkNumRegex.find(combined)?.groupValues?.getOrNull(1)
            val isOut = tx.type != "INCOME"
            val d = runCatching { LocalDate.parse(tx.dateIso) }.getOrDefault(today)
            val days = ChronoUnit.DAYS.between(d, today).toInt().coerceAtLeast(0)
            if (days > oldestDays) oldestDays = days

            if (isOut) {
                outflowFloat += tx.amount
                if (chkMatch != null) checkCount++ else holdCount++
            } else {
                inflowPending += tx.amount
            }

            UnclearedFloatItem(
                transactionId = tx.id,
                dateIso = tx.dateIso,
                title = tx.title,
                checkNumber = chkMatch,
                amount = roundToCents(tx.amount),
                isOutflow = isOut,
                daysPending = days,
            )
        }.sortedByDescending { it.daysPending }

        // Conservative banking rule: subtract uncleared outflows immediately, don't spend unposted inflows until cleared
        val trueAvailable = roundToCents(postedChecking - outflowFloat)
        val breaksCushion = hasChecking && outflowFloat > 0.0 && trueAvailable < 250.0

        val headline = when {
            !hasChecking ->
                "Link Diamond Checking to monitor uncleared checks and pending card holds against your real balance."
            items.isEmpty() ->
                String.format(
                    Locale.US,
                    "All Clear: $0 in uncleared checks or pending holds — your full $%,.2f posted Checking balance is settled.",
                    postedChecking,
                )
            breaksCushion ->
                String.format(
                    Locale.US,
                    "Float Warning: $%,.2f in uncleared checks/holds drops your true available Checking to $%,.2f (below $250 buffer)!",
                    outflowFloat,
                    trueAvailable,
                )
            else ->
                String.format(
                    Locale.US,
                    "Posted $%,.2f minus $%,.2f uncleared float = $%,.2f true available Checking.",
                    postedChecking,
                    outflowFloat,
                    trueAvailable,
                )
        }

        return PendingFloatShieldReport(
            hasLinkedChecking = hasChecking,
            postedCheckingBalance = postedChecking,
            unclearedOutflowTotal = roundToCents(outflowFloat),
            pendingInflowTotal = roundToCents(inflowPending),
            trueAvailableCheckingAfterFloat = trueAvailable,
            unclearedCheckCount = checkCount,
            pendingHoldCount = holdCount,
            oldestPendingDays = oldestDays,
            breaks250SafetyCushion = breaksCushion,
            unclearedItems = items,
            statusHeadline = headline,
        )
    }

    // ========================================================================
    // 2. PAYCHECK-TO-PAYCHECK "CURRENT PAY-PERIOD" ENVELOPE SLICER
    // ========================================================================

    fun evaluatePayPeriodEnvelopeSlicer(
        monthlyBudget: MonthlyBudgetSummary,
        allEligibleTransactions: List<BudgetTransactionEntity>,
        today: LocalDate = LocalDate.now(),
    ): PayPeriodEnvelopeSlicerReport {
        val daysLeftInMonth = monthlyBudget.daysRemainingInMonth.coerceAtLeast(1)

        // Detect next expected payday strictly from real INCOME history (>= $350)
        val paydays = allEligibleTransactions
            .filter { it.type == "INCOME" && it.amount >= 350.0 }
            .mapNotNull { runCatching { LocalDate.parse(it.dateIso) }.getOrNull() }
            .distinct()
            .sorted()

        val (nextPayday, sourceLabel) = if (paydays.size >= 2) {
            val recent = paydays.takeLast(6)
            val gaps = recent.zipWithNext { a, b -> ChronoUnit.DAYS.between(a, b) }
                .filter { it in 7..35 }
                .sorted()
            val medianGap = if (gaps.isNotEmpty()) gaps[gaps.size / 2] else 14L
            val stepDays = when {
                medianGap in 12L..16L -> 14L
                medianGap in 26L..33L -> 30L
                else -> 15L
            }
            var candidate = recent.last().plusDays(stepDays)
            while (!candidate.isAfter(today)) {
                candidate = candidate.plusDays(stepDays)
            }
            candidate to "Detected from real Diamond paydays"
        } else {
            val fallbackDays = min(14, daysLeftInMonth).toLong().coerceAtLeast(1L)
            today.plusDays(fallbackDays) to "14-day half-month window (sync 2+ paydays for exact date)"
        }

        val rawDaysToPayday = ChronoUnit.DAYS.between(today, nextPayday).toInt().coerceAtLeast(1)
        val effectiveDaysInThisMonthWindow = min(rawDaysToPayday, daysLeftInMonth).coerceAtLeast(1)
        val shareFrac = (effectiveDaysInThisMonthWindow.toDouble() / daysLeftInMonth.toDouble()).coerceIn(0.0, 1.0)

        val safeUntilPayday = roundToCents(monthlyBudget.safeToSpendRemaining.coerceAtLeast(0.0) * shareFrac)
        val perDayUntilPayday = roundToCents(safeUntilPayday / effectiveDaysInThisMonthWindow.toDouble())

        val slices = monthlyBudget.categoryStatuses
            .filter { it.category.id != "cat_rent" }
            .map { st ->
                val remMo = st.remainingThisMonth.coerceAtLeast(0.0)
                val sliceAmt = roundToCents(remMo * shareFrac)
                PayPeriodCategorySlice(
                    categoryId = st.category.id,
                    categoryName = st.category.name,
                    groupType = st.category.groupType,
                    monthlyRemainingDollars = roundToCents(remMo),
                    safeAllowanceUntilNextPayday = sliceAmt,
                    perDayUntilPaydayDollars = roundToCents(sliceAmt / effectiveDaysInThisMonthWindow.toDouble()),
                )
            }
            .sortedByDescending { it.safeAllowanceUntilNextPayday }

        return PayPeriodEnvelopeSlicerReport(
            nextPaydayDateIso = nextPayday.toString(),
            nextPaydaySourceLabel = sourceLabel,
            daysUntilNextPayday = rawDaysToPayday,
            daysRemainingInMonth = daysLeftInMonth,
            payPeriodFractionOfRemainingMonth = roundToCents(shareFrac),
            totalSafeToSpendUntilNextPayday = safeUntilPayday,
            dailySafeAllowanceUntilPayday = perDayUntilPayday,
            categorySlices = slices,
        )
    }

    // ========================================================================
    // 3. AUTOMATIC RECURRING-BILL MATCHER & VARIANCE WATCHDOG
    // ========================================================================

    fun evaluateRecurringBillAutoMatcher(
        selectedMonthKey: String,
        recurringBills: List<RecurringBillEntity>,
        monthTransactions: List<BudgetTransactionEntity>,
    ): RecurringBillAutoMatchReport {
        val expenses = monthTransactions.filter { it.type == "EXPENSE" && it.amount > 0.0 }
        val usedTxIds = HashSet<String>()
        val matched = mutableListOf<MatchedRecurringBillRow>()
        val unmatched = mutableListOf<RecurringBillEntity>()

        fun normTokens(s: String): List<String> =
            s.lowercase(Locale.US)
                .replace(Regex("""\.(com|net|org)\b"""), " ")
                .replace(Regex("""[^a-z0-9\s]"""), " ")
                .split(Regex("""\s+"""))
                .filter { it.length >= 3 && it !in setOf("the", "bill", "monthly", "payment", "inc", "llc") }

        for (bill in recurringBills) {
            val billNorm = bill.title.lowercase(Locale.US).replace(Regex("""[^a-z0-9]"""), "")
            val billTokens = normTokens(bill.title)

            val hit = expenses
                .filter { it.id !in usedTxIds }
                .firstOrNull { tx ->
                    val txNorm = tx.title.lowercase(Locale.US).replace(Regex("""[^a-z0-9]"""), "")
                    val directSub = (billNorm.length >= 4 && txNorm.contains(billNorm)) ||
                        (txNorm.length >= 4 && billNorm.contains(txNorm))
                    val txTokens = normTokens(tx.title)
                    val tokenOverlap = billTokens.isNotEmpty() && billTokens.any { bt -> txTokens.any { tt -> tt.contains(bt) || bt.contains(tt) } }
                    val reasonableAmt = tx.amount in (bill.amount * 0.40)..(bill.amount * 2.50)
                    (directSub || tokenOverlap) && reasonableAmt
                }

            if (hit != null) {
                usedTxIds.add(hit.id)
                val variance = roundToCents(hit.amount - bill.amount)
                val isSpike = variance >= max(10.0, bill.amount * 0.12)
                matched.add(
                    MatchedRecurringBillRow(
                        billId = bill.id,
                        billTitle = bill.title,
                        matchedTransactionId = hit.id,
                        matchedTransactionTitle = hit.title,
                        matchedDateIso = hit.dateIso,
                        expectedAmount = roundToCents(bill.amount),
                        actualPaidAmount = roundToCents(hit.amount),
                        varianceDollars = variance,
                        isVarianceSpike = isSpike,
                        alreadyMarkedPaid = bill.lastPaidMonthKey == selectedMonthKey,
                    )
                )
            } else if (bill.lastPaidMonthKey != selectedMonthKey) {
                unmatched.add(bill)
            }
        }

        val sortedUnmatched = unmatched.sortedBy { it.dueDayOfMonth }
        val remainingUnpaidDollars = roundToCents(sortedUnmatched.sumOf { it.amount })

        return RecurringBillAutoMatchReport(
            selectedMonthKey = selectedMonthKey,
            matchedBills = matched.sortedByDescending { abs(it.varianceDollars) },
            autoMarkableCount = matched.count { !it.alreadyMarkedPaid },
            spikeCount = matched.count { it.isVarianceSpike },
            unmatchedBillsStillDue = sortedUnmatched,
            totalRemainingUnpaidBillsDollars = remainingUnpaidDollars,
        )
    }

    // ========================================================================
    // 4. SMART REFUND, RETURN & WORK-REIMBURSEMENT TRACKER
    // ========================================================================

    fun parsePendingRefunds(rawJson: String?): List<PendingRefundItem> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(rawJson)
            val out = mutableListOf<PendingRefundItem>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("id").trim()
                val title = o.optString("title").trim()
                val amt = o.optDouble("expectedAmount", 0.0)
                if (id.isBlank() || title.isBlank() || amt <= 0.0) continue
                out.add(
                    PendingRefundItem(
                        id = id,
                        linkedTransactionId = o.optString("linkedTransactionId"),
                        title = title,
                        expectedAmount = roundToCents(amt),
                        taggedDateIso = o.optString("taggedDateIso", LocalDate.now().toString()),
                        kind = o.optString("kind", "STORE_RETURN"),
                        status = o.optString("status", "AWAITING"),
                    )
                )
            }
            out
        }.getOrDefault(emptyList())
    }

    fun serializePendingRefunds(items: List<PendingRefundItem>): String {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject()
                    .put("id", item.id)
                    .put("linkedTransactionId", item.linkedTransactionId)
                    .put("title", item.title)
                    .put("expectedAmount", roundToCents(item.expectedAmount))
                    .put("taggedDateIso", item.taggedDateIso)
                    .put("kind", item.kind)
                    .put("status", item.status)
            )
        }
        return arr.toString()
    }

    fun evaluateSmartRefundTracker(
        items: List<PendingRefundItem>,
        allEligibleTransactions: List<BudgetTransactionEntity>,
        rawMonthSpentDollars: Double,
        today: LocalDate = LocalDate.now(),
    ): SmartRefundTrackerReport {
        val credits = allEligibleTransactions.filter { it.type == "INCOME" && it.amount > 0.0 }

        val rows = items.map { item ->
            val taggedDate = runCatching { LocalDate.parse(item.taggedDateIso) }.getOrDefault(today)
            val daysWaiting = ChronoUnit.DAYS.between(taggedDate, today).toInt().coerceAtLeast(0)
            val isAwaiting = item.status == "AWAITING"
            val overdue = isAwaiting && daysWaiting >= 14

            val firstWord = item.title.trim().split(Regex("""\s+""")).firstOrNull()?.lowercase(Locale.US).orEmpty()
            val candidateCredit = if (isAwaiting && firstWord.length >= 3) {
                credits.firstOrNull { c ->
                    val cDate = runCatching { LocalDate.parse(c.dateIso) }.getOrNull()
                    val dateOk = cDate == null || !cDate.isBefore(taggedDate)
                    val titleOk = c.title.lowercase(Locale.US).contains(firstWord) ||
                        c.title.contains("refund", ignoreCase = true) ||
                        c.title.contains("reimb", ignoreCase = true)
                    val amtOk = abs(c.amount - item.expectedAmount) <= max(5.0, item.expectedAmount * 0.10)
                    dateOk && titleOk && amtOk
                }?.let { "${it.title} (+$${String.format(Locale.US, "%,.2f", it.amount)} on ${it.dateIso})" }
            } else null

            EvaluatedRefundRow(
                item = item,
                daysWaiting = daysWaiting,
                isOverdue14Days = overdue,
                detectedMatchingCreditTitle = candidateCredit,
            )
        }.sortedWith(
            compareByDescending<EvaluatedRefundRow> { it.item.status == "AWAITING" }
                .thenByDescending { it.isOverdue14Days }
                .thenByDescending { it.daysWaiting }
        )

        val awaiting = rows.filter { it.item.status == "AWAITING" }
        val credited = rows.filter { it.item.status == "CREDITED" }
        val awaitingSum = roundToCents(awaiting.sumOf { it.item.expectedAmount })
        val creditedSum = roundToCents(credited.sumOf { it.item.expectedAmount })
        val adjustedSpend = roundToCents((rawMonthSpentDollars - awaitingSum).coerceAtLeast(0.0))

        return SmartRefundTrackerReport(
            rows = rows,
            awaitingCount = awaiting.size,
            overdue14dCount = awaiting.count { it.isOverdue14Days },
            totalAwaitingRefundDollars = awaitingSum,
            totalCreditedRefundDollars = creditedSum,
            adjustedMonthSpendAfterExpectedRefunds = adjustedSpend,
        )
    }

    // ========================================================================
    // 5. DIAMOND HYSA DAILY INTEREST ACCRUAL & PASSIVE-YIELD METER
    // ========================================================================

    fun evaluateHysaDailyInterestMeter(
        verifiedDiamondHouseCash: Double,
        eligibleAccounts: List<FinancialAccountEntity>,
        houseDeposits: List<HouseDepositEntity>,
        allEligibleTransactions: List<BudgetTransactionEntity>,
        goal: HouseGoalEntity,
        today: LocalDate = LocalDate.now(),
    ): HysaDailyInterestReport {
        val safeCash = verifiedDiamondHouseCash.coerceAtLeast(0.0)
        val houseAcct = eligibleAccounts.firstOrNull { it.accountType == "HOUSE_HYSA" && it.aprPercent > 0.0 }
        val (apy, source) = if (houseAcct != null) {
            houseAcct.aprPercent to "${houseAcct.accountName} (${houseAcct.aprPercent}% APY)"
        } else {
            goal.hysaApyPercent.coerceAtLeast(0.0) to "Goal HYSA rate (${goal.hysaApyPercent}% APY)"
        }

        // Exact daily compounding equivalent: (1 + APY)^(1/365) - 1
        val dailyRate = if (apy > 0.0) (1.0 + apy / 100.0).pow(1.0 / 365.0) - 1.0 else 0.0
        val dailyDollars = roundToCents(safeCash * dailyRate)
        val mtdAccrued = roundToCents(dailyDollars * today.dayOfMonth.toDouble())
        val daysInMonth = YearMonth.from(today).lengthOfMonth()
        val fullMonthProjected = roundToCents(dailyDollars * daysInMonth.toDouble())
        val annualYield = roundToCents(safeCash * (apy / 100.0))

        val yearPrefix = today.year.toString()
        val depositDivs = houseDeposits
            .filter { it.sourceType == "HYSA_INTEREST" && it.dateIso.startsWith(yearPrefix) }
            .sumOf { it.amount }
        val txDivs = allEligibleTransactions
            .filter { tx ->
                tx.dateIso.startsWith(yearPrefix) &&
                    tx.type in setOf("INCOME", "HOUSE_DEPOSIT") &&
                    (tx.title.contains("dividend", ignoreCase = true) ||
                        tx.title.contains("interest", ignoreCase = true))
            }
            .sumOf { it.amount }
        val postedYtd = roundToCents(max(depositDivs, txDivs))

        val plannedMo = goal.plannedMonthlyContribution.coerceAtLeast(1.0)
        val passivePct = roundToCents((fullMonthProjected / plannedMo) * 100.0)

        val summary = if (safeCash <= 0.0) {
            "Link or earmark your Diamond House HYSA balance to watch daily passive interest accrue toward your home goal."
        } else {
            String.format(
                Locale.US,
                "Earning +$%,.2f/day (+$%,.0f/mo · +$%,.0f/yr) passively — funding %.1f%% of your monthly house goal automatically!",
                dailyDollars,
                fullMonthProjected,
                annualYield,
                passivePct,
            )
        }

        return HysaDailyInterestReport(
            verifiedDiamondHouseCash = roundToCents(safeCash),
            effectiveApyPercent = roundToCents(apy),
            apySourceLabel = source,
            dailyInterestAccrualDollars = dailyDollars,
            monthToDateAccruedInterest = mtdAccrued,
            projectedFullMonthInterest = fullMonthProjected,
            projectedAnnualPassiveYield = annualYield,
            postedInterestCreditsYtd = postedYtd,
            passiveShareOfMonthlyGoalPercent = passivePct,
            headlineSummary = summary,
        )
    }

    private fun roundToCents(v: Double): Double = (v * 100.0).roundToLong() / 100.0
}
