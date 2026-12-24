package com.geist.homekey.domain

import com.geist.homekey.data.BudgetCategoryEntity
import com.geist.homekey.data.BudgetTransactionEntity
import com.geist.homekey.data.FinancialAccountEntity
import com.geist.homekey.data.HouseGoalEntity
import com.geist.homekey.data.RecurringBillEntity
import org.json.JSONObject
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

// ============================================================================
// 1. 30-DAY FORWARD CHECKING FORECAST & LOWEST-BALANCE RADAR
// ============================================================================

data class ForecastDayPoint(
    val dayOffset: Int,
    val dateIso: String,
    val shortDateLabel: String,
    val projectedBalance: Double,
    val inflowDollars: Double,
    val outflowDollars: Double,
    val eventsSummary: List<String>,
)

data class ThirtyDayCashForecastReport(
    val hasLinkedChecking: Boolean,
    val startingCheckingBalance: Double,
    val endingBalanceDay30: Double,
    val lowestProjectedBalance: Double,
    val lowestBalanceDateIso: String,
    val lowestBalanceShortLabel: String,
    val totalProjectedInflows30d: Double,
    val totalProjectedBills30d: Double,
    val isLowCushionRisk: Boolean,
    val safestSetAsideDateLabel: String,
    val safestSetAsideAmount: Double,
    val statusHeadline: String,
    val dailyPoints: List<ForecastDayPoint>,
)

// ============================================================================
// 2. DUPLICATE-CHARGE, REFUND & MONTH-OVER-MONTH PACE WATCHDOG
// ============================================================================

data class DuplicateChargeAlert(
    val firstTxId: String,
    val secondTxId: String,
    val merchantTitle: String,
    val amount: Double,
    val firstDateIso: String,
    val secondDateIso: String,
    val daysApart: Long,
)

data class SpendWatchdogAndVelocityReport(
    val duplicateAlerts: List<DuplicateChargeAlert>,
    val sameDayCutoff: Int,
    val currentMonthKey: String,
    val priorMonthKey: String,
    val hasPriorMonthHistory: Boolean,
    val currentMonthSpendThroughDay: Double,
    val priorMonthSpendThroughDay: Double,
    val spendDeltaVsPriorMonth: Double, // negative = spending LESS than last month (good!)
    val monthCalendarProgressPct: Int,
    val budgetUsedProgressPct: Int,
    val paceHeadline: String,
)

// ============================================================================
// 3. NATURAL PHRASE / VOICE QUICK-LOG PARSER
// ============================================================================

data class NaturalQuickPhraseDraft(
    val rawPhrase: String,
    val type: String, // EXPENSE | INCOME | HOUSE_DEPOSIT
    val amount: Double,
    val cleanTitle: String,
    val categoryId: String,
    val checkNumberNote: String,
    val parsedSummary: String,
)

// ============================================================================
// 4. 60-SECOND MONTHLY STATEMENT RECONCILIATION
// ============================================================================

data class StatementReconciliationReport(
    val monthKey: String,
    val statementTargetBalance: Double,
    val liveCheckingBalance: Double,
    val clearedEntryCount: Int,
    val pendingEntryCount: Int,
    val pendingNetAdjustment: Double,
    val registerClearedBalance: Double,
    val discrepancyDollars: Double,
    val isBalancedToPenny: Boolean,
    val previouslyReconciledStamp: String,
)

object CashFlowIntelligenceV3Engine {

    private val shortDateFmt = DateTimeFormatter.ofPattern("MMM d", Locale.US)
    private val checkPhraseRegex = Regex("""(?:\bcheck\s*#?|\bchk\s*#?|#)\s*(\d{2,6})\b""", RegexOption.IGNORE_CASE)
    private val dollarTokenRegex = Regex("""\$?\s*(\d{1,6}(?:,\d{3})*(?:\.\d{1,2})?)\b""")

    private val categoryHintKeywords: List<Pair<List<String>, String>> = listOf(
        listOf("grocery", "groceries", "wegmans", "giant", "aldi", "trader", "whole foods", "market", "supermarket") to "cat_groceries",
        listOf("gas", "fuel", "wawa", "sheetz", "shell", "exxon", "sunoco", "uber", "lyft", "toll", "auto", "parking") to "cat_transport",
        listOf("electric", "water", "sewer", "fiber", "internet", "comcast", "xfinity", "verizon", "mobile", "phone", "utility", "utilities", "ppl", "peco") to "cat_utilities",
        listOf("rent", "landlord", "lease", "housing") to "cat_rent",
        listOf("loan", "debt", "payment", "principal") to "cat_debt",
        listOf("netflix", "spotify", "hulu", "youtube", "icloud", "prime", "subscription", "streaming", "gym") to "cat_subscriptions",
        listOf("coffee", "lunch", "dinner", "breakfast", "pizza", "doordash", "chipotle", "starbucks", "dunkin", "dining", "restaurant", "cafe") to "cat_dining",
        listOf("movie", "concert", "tickets", "golf", "bowling", "weekend", "fun") to "cat_fun",
        listOf("target", "amazon", "walmart", "costco", "home depot", "lowes", "clothing", "gear", "shopping") to "cat_shopping",
    )

    // ========================================================================
    // 1. 30-DAY FORWARD CHECKING FORECAST
    // ========================================================================

    fun buildThirtyDayCheckingForecast(
        eligibleAccounts: List<FinancialAccountEntity>,
        recurringBills: List<RecurringBillEntity>,
        detectedRecurringBills: List<DetectedRecurringBillCandidate>,
        eligibleTransactions: List<BudgetTransactionEntity>,
        goal: HouseGoalEntity,
        today: LocalDate = LocalDate.now(),
    ): ThirtyDayCashForecastReport {
        val checkingAccts = eligibleAccounts.filter { it.accountType == "CHECKING" }
        val hasChecking = checkingAccts.isNotEmpty()
        val startBalance = checkingAccts.sumOf { it.currentBalance }

        // Infer recurring paydays ONLY from real INCOME transactions (or user-entered net take-home if > 0)
        val recentIncomes = eligibleTransactions
            .filter { it.type == "INCOME" && it.amount >= 100.0 }
            .mapNotNull { tx ->
                runCatching { LocalDate.parse(tx.dateIso) to tx.amount }.getOrNull()
            }
            .sortedByDescending { it.first }
            .take(6)

        val expectedPaychecksByDate = HashMap<LocalDate, Pair<Double, String>>()
        if (recentIncomes.size >= 2) {
            val latestDate = recentIncomes[0].first
            val prevDate = recentIncomes[1].first
            val gapDays = ChronoUnit.DAYS.between(prevDate, latestDate).coerceIn(7L, 31L)
            val avgPaycheck = roundToCents(recentIncomes.take(4).map { it.second }.average())
            var cursor = latestDate
            while (!cursor.isAfter(today.plusDays(30))) {
                cursor = cursor.plusDays(gapDays)
                if (!cursor.isBefore(today) && !cursor.isAfter(today.plusDays(30))) {
                    expectedPaychecksByDate[cursor] = avgPaycheck to "Projected Paycheck"
                }
            }
        } else if (recentIncomes.size == 1) {
            val (lastDate, amt) = recentIncomes.first()
            var cursor = lastDate.plusDays(14)
            while (cursor.isBefore(today)) cursor = cursor.plusDays(14)
            while (!cursor.isAfter(today.plusDays(30))) {
                expectedPaychecksByDate[cursor] = amt to "Projected Paycheck"
                cursor = cursor.plusDays(14)
            }
        } else if (goal.monthlyNetTakeHome > 0.0) {
            val halfNet = roundToCents(goal.monthlyNetTakeHome / 2.0)
            for (dOffset in 0L..30L) {
                val d = today.plusDays(dOffset)
                if (d.dayOfMonth == 1 || d.dayOfMonth == 15) {
                    expectedPaychecksByDate[d] = halfNet to "Planned Payday"
                }
            }
        }

        // Combine user's saved recurring bills + high-confidence auto-detected recurring charges
        data class ScheduledOutflow(val title: String, val dueDay: Int, val amount: Double, val lastPaidMonthKey: String)

        val combinedBills = buildList {
            recurringBills.forEach { b ->
                add(ScheduledOutflow(b.title, b.dueDayOfMonth, b.amount, b.lastPaidMonthKey))
            }
            detectedRecurringBills
                .filter { it.monthsSeen >= 2 && it.averageAmount >= 5.0 }
                .take(8)
                .forEach { det ->
                    add(ScheduledOutflow(det.displayTitle, det.estimatedDueDay, det.averageAmount, ""))
                }
        }

        var running = startBalance
        var lowestBal = startBalance
        var lowestDate = today
        var totalIn30 = 0.0
        var totalOut30 = 0.0
        var peakPostPaydayDate = today
        var peakPostPaydayBal = startBalance

        val points = (0..30).map { offset ->
            val date = today.plusDays(offset.toLong())
            val ym = YearMonth.from(date)
            val ymKey = ym.toString()
            val events = mutableListOf<String>()
            var dayIn = 0.0
            var dayOut = 0.0

            // Paydays (for future/today dates; don't double-count if an INCOME tx already posted today)
            val alreadyPostedIncomeToday = offset == 0 && eligibleTransactions.any {
                it.type == "INCOME" && it.dateIso == date.toString()
            }
            if (!alreadyPostedIncomeToday) {
                expectedPaychecksByDate[date]?.let { (payAmt, payLbl) ->
                    dayIn += payAmt
                    events.add("+$${payAmt.toInt()} $payLbl")
                }
            }

            // Bills due on this calendar day
            for (bill in combinedBills) {
                val effectiveDueDay = bill.dueDayOfMonth.coerceIn(1, ym.lengthOfMonth())
                if (date.dayOfMonth == effectiveDueDay) {
                    val alreadyPaidThisMonth = bill.lastPaidMonthKey == ymKey ||
                        (offset == 0 && eligibleTransactions.any {
                            it.type == "EXPENSE" && it.dateIso == date.toString() &&
                                it.title.equals(bill.title, ignoreCase = true)
                        })
                    if (!alreadyPaidThisMonth) {
                        dayOut += bill.amount
                        events.add("-$${bill.amount.toInt()} ${bill.title}")
                    }
                }
            }

            running = roundToCents(running + dayIn - dayOut)
            totalIn30 = roundToCents(totalIn30 + dayIn)
            totalOut30 = roundToCents(totalOut30 + dayOut)

            if (running < lowestBal) {
                lowestBal = running
                lowestDate = date
            }
            if (dayIn > 0.0 && running >= peakPostPaydayBal) {
                peakPostPaydayBal = running
                peakPostPaydayDate = date
            }

            ForecastDayPoint(
                dayOffset = offset,
                dateIso = date.toString(),
                shortDateLabel = date.format(shortDateFmt),
                projectedBalance = running,
                inflowDollars = dayIn,
                outflowDollars = dayOut,
                eventsSummary = events,
            )
        }

        // Compute safest Set-Aside amount that still keeps lowest 30-day balance >= $400 buffer
        val safetyFloor = 400.0
        val safeSetAside = if (hasChecking) {
            roundToCents((lowestBal - safetyFloor).coerceAtLeast(0.0))
        } else 0.0
        val bestSetAsideLabel = if (peakPostPaydayDate.isAfter(today)) {
            peakPostPaydayDate.format(shortDateFmt)
        } else {
            "Today (${today.format(shortDateFmt)})"
        }

        val isRisk = hasChecking && lowestBal < 250.0
        val headline = when {
            !hasChecking -> "Link Diamond Checking to see your live 30-day daily balance forecast"
            lowestBal < 0.0 ->
                String.format(Locale.US, "Overdraft Warning: Projected dip to -$%,.0f on %s", -lowestBal, lowestDate.format(shortDateFmt))
            lowestBal < 250.0 ->
                String.format(Locale.US, "Tight Cushion Alert: Lowest balance $%,.0f on %s — hold extra transfers", lowestBal, lowestDate.format(shortDateFmt))
            else ->
                String.format(Locale.US, "Healthy 30-Day Runway · Lowest balance $%,.0f on %s", lowestBal, lowestDate.format(shortDateFmt))
        }

        return ThirtyDayCashForecastReport(
            hasLinkedChecking = hasChecking,
            startingCheckingBalance = startBalance,
            endingBalanceDay30 = points.last().projectedBalance,
            lowestProjectedBalance = lowestBal,
            lowestBalanceDateIso = lowestDate.toString(),
            lowestBalanceShortLabel = lowestDate.format(shortDateFmt),
            totalProjectedInflows30d = totalIn30,
            totalProjectedBills30d = totalOut30,
            isLowCushionRisk = isRisk,
            safestSetAsideDateLabel = bestSetAsideLabel,
            safestSetAsideAmount = safeSetAside,
            statusHeadline = headline,
            dailyPoints = points,
        )
    }

    // ========================================================================
    // 2. DUPLICATE-CHARGE & SAME-DAY-OF-MONTH PACE WATCHDOG
    // ========================================================================

    fun analyzeWatchdogAndVelocity(
        selectedMonthKey: String,
        allEligibleTransactions: List<BudgetTransactionEntity>,
        monthlyBudgetLimitTotal: Double,
        today: LocalDate = LocalDate.now(),
    ): SpendWatchdogAndVelocityReport {
        val selYm = runCatching { YearMonth.parse(selectedMonthKey) }.getOrDefault(YearMonth.from(today))
        val priorYm = selYm.minusMonths(1)
        val priorMonthKey = priorYm.toString()

        // 1. Detect 48-hour duplicate charges (same normalized merchant + exact cent amount within 0..2 days)
        val recentExpenses = allEligibleTransactions
            .filter { it.type == "EXPENSE" && it.amount >= 1.0 && !it.isRecurringGenerated }
            .sortedByDescending { it.dateIso }
            .take(160)

        val duplicateAlerts = mutableListOf<DuplicateChargeAlert>()
        val seenPairs = HashSet<String>()
        val groupedByMerchant = recentExpenses.groupBy {
            HomeKeyPowerPlusEngine.normalizeMerchantKey(it.title.ifBlank { it.merchantRaw })
        }.filterKeys { it.length >= 3 }

        for ((_, list) in groupedByMerchant) {
            if (list.size < 2) continue
            val sorted = list.sortedBy { it.dateIso }
            for (i in 0 until sorted.size - 1) {
                val a = sorted[i]
                val b = sorted[i + 1]
                if (a.id == b.id) continue
                if (abs(a.amount - b.amount) >= 0.005) continue
                val d1 = runCatching { LocalDate.parse(a.dateIso) }.getOrNull() ?: continue
                val d2 = runCatching { LocalDate.parse(b.dateIso) }.getOrNull() ?: continue
                val daysApart = abs(ChronoUnit.DAYS.between(d1, d2))
                if (daysApart <= 2L) {
                    val key = listOf(a.id, b.id).sorted().joinToString("|")
                    if (seenPairs.add(key)) {
                        duplicateAlerts.add(
                            DuplicateChargeAlert(
                                firstTxId = a.id,
                                secondTxId = b.id,
                                merchantTitle = b.title.ifBlank { a.title },
                                amount = b.amount,
                                firstDateIso = a.dateIso,
                                secondDateIso = b.dateIso,
                                daysApart = daysApart,
                            )
                        )
                    }
                }
            }
        }

        // 2. Same-Day-of-Month Pace Comparison (e.g. Day 24 of Dec vs Day 24 of Nov)
        val isCurrentCalendarMonth = selYm == YearMonth.from(today)
        val dayCutoff = if (isCurrentCalendarMonth) today.dayOfMonth else selYm.lengthOfMonth()

        fun spendThroughDay(ymKey: String, cutoffDay: Int): Double {
            return allEligibleTransactions
                .filter { tx ->
                    tx.monthKey == ymKey && tx.type == "EXPENSE" &&
                        (runCatching { LocalDate.parse(tx.dateIso).dayOfMonth }.getOrDefault(1) <= cutoffDay)
                }
                .sumOf { it.amount }
        }

        val currentSpend = roundToCents(spendThroughDay(selYm.toString(), dayCutoff))
        val priorMonthHasAny = allEligibleTransactions.any { it.monthKey == priorMonthKey && it.type == "EXPENSE" }
        val priorSpend = if (priorMonthHasAny) {
            roundToCents(spendThroughDay(priorMonthKey, dayCutoff.coerceAtMost(priorYm.lengthOfMonth())))
        } else 0.0

        val delta = roundToCents(currentSpend - priorSpend)
        val calPct = ((dayCutoff.toDouble() / selYm.lengthOfMonth().toDouble()) * 100.0).toInt().coerceIn(1, 100)
        val budgetPct = if (monthlyBudgetLimitTotal > 0.0) {
            ((currentSpend / monthlyBudgetLimitTotal) * 100.0).toInt().coerceIn(0, 999)
        } else 0

        val paceHeadline = when {
            allEligibleTransactions.isEmpty() -> "No transactions synced yet — link Diamond to activate Watchdog"
            priorMonthHasAny && delta <= -10.0 ->
                String.format(Locale.US, "Ahead of last month! Spending is $%,.0f lower than %s through day %d.", -delta, priorMonthKey, dayCutoff)
            priorMonthHasAny && delta >= 10.0 ->
                String.format(Locale.US, "Heads up: Spending is +$%,.0f higher than %s through day %d.", delta, priorMonthKey, dayCutoff)
            monthlyBudgetLimitTotal > 0.0 ->
                "Day $dayCutoff ($calPct% of month) · $budgetPct% of monthly category limits used."
            else ->
                String.format(Locale.US, "$%,.0f spent through day %d of %s.", currentSpend, dayCutoff, selYm)
        }

        return SpendWatchdogAndVelocityReport(
            duplicateAlerts = duplicateAlerts.sortedByDescending { it.secondDateIso }.take(6),
            sameDayCutoff = dayCutoff,
            currentMonthKey = selYm.toString(),
            priorMonthKey = priorMonthKey,
            hasPriorMonthHistory = priorMonthHasAny,
            currentMonthSpendThroughDay = currentSpend,
            priorMonthSpendThroughDay = priorSpend,
            spendDeltaVsPriorMonth = delta,
            monthCalendarProgressPct = calPct,
            budgetUsedProgressPct = budgetPct,
            paceHeadline = paceHeadline,
        )
    }

    // ========================================================================
    // 3. NATURAL PHRASE / VOICE QUICK-LOG PARSER
    // ========================================================================

    fun parseNaturalQuickPhrase(
        phrase: String,
        categories: List<BudgetCategoryEntity> = emptyList(),
    ): NaturalQuickPhraseDraft? {
        val raw = phrase.trim()
        if (raw.isBlank()) return null

        // Extract optional check # first so "check 1045 185 electric" doesn't treat 1045 as $1,045!
        val checkMatch = checkPhraseRegex.find(raw)
        val checkNum = checkMatch?.groupValues?.getOrNull(1).orEmpty()
        val withoutCheck = if (checkMatch != null) raw.removeRange(checkMatch.range).trim() else raw

        val amountMatch = dollarTokenRegex.find(withoutCheck) ?: return null
        val amount = amountMatch.groupValues[1].replace(",", "").toDoubleOrNull() ?: return null
        if (amount <= 0.0) return null

        val lower = withoutCheck.lowercase(Locale.US)
        val type = when {
            lower.contains("set aside") || lower.contains("house fund") || lower.contains("home goal") ||
                lower.contains("down payment") || lower.startsWith("save ") -> "HOUSE_DEPOSIT"
            lower.contains("paycheck") || lower.contains("payroll") || lower.contains("income") ||
                lower.contains("direct deposit") || lower.contains("salary") -> "INCOME"
            else -> "EXPENSE"
        }

        var titleCandidate = withoutCheck.removeRange(amountMatch.range)
            .replace(Regex("""\b(set\s+aside|for\s+house|for\s+home|spent|at|on|paid)\b""", RegexOption.IGNORE_CASE), " ")
            .replace("$", " ")
            .replace(Regex("""\s+"""), " ")
            .trim()

        var matchedCatId = "cat_shopping"
        for ((keywords, catId) in categoryHintKeywords) {
            if (keywords.any { kw -> lower.contains(kw) }) {
                matchedCatId = catId
                break
            }
        }
        // Also check user's custom category names
        if (categories.isNotEmpty()) {
            categories.firstOrNull { cat ->
                lower.contains(cat.name.substringBefore(" ").lowercase(Locale.US))
            }?.let { matchedCatId = it.id }
        }

        // Strip trailing category hint word if user typed "Wegmans groceries" -> "Wegmans"
        val catWordStrip = listOf("groceries", "grocery", "dining", "utilities", "shopping", "subscriptions", "transport")
        for (cw in catWordStrip) {
            val words = titleCandidate.split(" ")
            if (words.size >= 2 && words.last().equals(cw, ignoreCase = true)) {
                titleCandidate = words.dropLast(1).joinToString(" ").trim()
            }
        }

        val finalTitle = titleCandidate.ifBlank {
            when (type) {
                "HOUSE_DEPOSIT" -> "Home Goal Set-Aside"
                "INCOME" -> "Paycheck / Income"
                else -> "Quick Entry"
            }
        }.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString() }

        val resolvedCatId = when (type) {
            "INCOME" -> "income"
            "HOUSE_DEPOSIT" -> "house_fund"
            else -> matchedCatId
        }
        val checkNote = if (checkNum.isNotBlank()) "Check #$checkNum" else ""
        val catDisplay = when (type) {
            "INCOME" -> "Income"
            "HOUSE_DEPOSIT" -> "Home Set-Aside"
            else -> categories.firstOrNull { it.id == resolvedCatId }?.name ?: resolvedCatId.removePrefix("cat_")
        }

        return NaturalQuickPhraseDraft(
            rawPhrase = raw,
            type = type,
            amount = roundToCents(amount),
            cleanTitle = finalTitle,
            categoryId = resolvedCatId,
            checkNumberNote = checkNote,
            parsedSummary = String.format(
                Locale.US,
                "%s · $%,.2f · %s%s",
                finalTitle,
                amount,
                catDisplay,
                if (checkNote.isNotBlank()) " ($checkNote)" else ""
            ),
        )
    }

    // ========================================================================
    // 4. 60-SECOND MONTHLY STATEMENT RECONCILIATION
    // ========================================================================

    fun evaluateStatementReconciliation(
        monthKey: String,
        statementTargetBalance: Double,
        liveCheckingBalance: Double,
        monthEntries: List<CheckbookLedgerEntry>,
        reconciledMonthsJson: String?,
    ): StatementReconciliationReport {
        val clearedCount = monthEntries.count { it.transaction.isCleared }
        val pendingEntries = monthEntries.filter { !it.transaction.isCleared }
        val pendingDelta = roundToCents(pendingEntries.sumOf { it.signedCheckingDelta })

        // Live checking balance reflects posted bank balance; if user marked manual checks/charges as Pending (!isCleared),
        // the register balance including pending items is liveCheckingBalance + pendingDelta, whereas cleared-only register balance
        // removes pending adjustments relative to the register's ending balance.
        val registerLatestBalance = monthEntries.firstOrNull()?.runningBalanceAfter ?: liveCheckingBalance
        val registerClearedBalance = roundToCents(registerLatestBalance - pendingDelta)
        val discrepancy = roundToCents(statementTargetBalance - registerClearedBalance)
        val prevMap = parseReconciledMonths(reconciledMonthsJson)

        return StatementReconciliationReport(
            monthKey = monthKey,
            statementTargetBalance = roundToCents(statementTargetBalance),
            liveCheckingBalance = roundToCents(liveCheckingBalance),
            clearedEntryCount = clearedCount,
            pendingEntryCount = pendingEntries.size,
            pendingNetAdjustment = pendingDelta,
            registerClearedBalance = registerClearedBalance,
            discrepancyDollars = discrepancy,
            isBalancedToPenny = abs(discrepancy) < 0.005,
            previouslyReconciledStamp = prevMap[monthKey].orEmpty(),
        )
    }

    fun parseReconciledMonths(rawJson: String?): Map<String, String> {
        if (rawJson.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(rawJson)
            val out = LinkedHashMap<String, String>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                out[k] = obj.optString(k, "")
            }
            out
        }.getOrDefault(emptyMap())
    }

    fun recordReconciledMonth(
        existingJson: String?,
        monthKey: String,
        statementBalance: Double,
        todayIso: String = LocalDate.now().toString(),
    ): String {
        val current = parseReconciledMonths(existingJson).toMutableMap()
        current[monthKey] = String.format(Locale.US, "Reconciled at $%,.2f on %s", statementBalance, todayIso)
        val obj = JSONObject()
        for ((k, v) in current) obj.put(k, v)
        return obj.toString()
    }

    private fun roundToCents(v: Double): Double = (v * 100.0).roundToLong() / 100.0
}
