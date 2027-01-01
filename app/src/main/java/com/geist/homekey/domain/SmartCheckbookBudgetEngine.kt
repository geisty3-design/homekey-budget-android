package com.geist.homekey.domain

import com.geist.homekey.data.BudgetCategoryEntity
import com.geist.homekey.data.BudgetTransactionEntity
import com.geist.homekey.data.FinancialAccountEntity
import com.geist.homekey.data.HouseGoalEntity
import com.geist.homekey.data.RecurringBillEntity
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToLong

// ============================================================================
// SMART CHECKBOOK-DRIVEN BUDGET BUILDER (v5.7.1)
// Builds a realistic, personalized monthly & bi-weekly budget strictly from
// the user's real previous Checkbook deposits, category spending & active debts.
// Zero artificial sample transactions or leftover seed category limits.
// ============================================================================

data class SmartCheckbookCategoryRow(
    val categoryId: String,
    val categoryName: String,
    val groupType: String, // NEED | WANT | DEBT
    val previousCheckbookMonthlyAvgDollars: Double,
    val lastCompletedMonthSpendDollars: Double,
    val currentEnvelopeLimitDollars: Double,
    val smartRecommendedLimitDollars: Double,
    val monthlySavingsVsPreviousSpendDollars: Double,
    val transactionCount: Int,
    val topCheckbookMerchants: String,
    val rationaleNote: String,
)

data class SmartCheckbookBudgetPlanReport(
    val hasRealCheckbookHistory: Boolean,
    val modeKey: String, // SMART_BALANCED | AGGRESSIVE_SAVE_AND_DEBT | EXACT_CHECKBOOK_BASELINE
    val modeTitle: String,
    val analyzedTransactionCount: Int,
    val effectiveMonthsSpan: Double,
    val historyWindowLabel: String,
    // Income & Previous Checkbook Reality
    val verifiedCheckbookMonthlyIncomeDollars: Double,
    val previousMonthlyTotalSpendDollars: Double,
    val previousMonthlyNeedsDollars: Double,
    val previousMonthlyWantsDollars: Double,
    val previousMonthlyDebtDollars: Double,
    // Smart Budget Targets
    val smartMonthlyTotalSpendDollars: Double,
    val smartMonthlyNeedsDollars: Double,
    val smartMonthlyWantsDollars: Double,
    val smartMonthlyDebtBudgetDollars: Double,
    val recommendedMonthlyHouseAndSavingsDollars: Double,
    val recommendedMonthlyExtraDebtKillDollars: Double,
    val totalMonthlyWealthBuildDollars: Double, // House/Savings + Debt-Kill (incl. minimums + extra)
    val freedMonthlyCashVsPreviousSpendDollars: Double,
    // Bi-Weekly Paycheck & Weekly Fun Guardrails
    val perPaycheckBillsAndNeedsDollars: Double,
    val perPaycheckFunWantsDollars: Double,
    val perPaycheckSavingsAndDebtDollars: Double,
    val weeklySafeFunSpendingDollars: Double,
    val dailySafeFunSpendingDollars: Double,
    // Category Rows & Status
    val categoryRows: List<SmartCheckbookCategoryRow>,
    val activeCategoryCount: Int,
    val zeroedUnusedCategoryCount: Int,
    val detectedUntrackedRecurringBillsCount: Int,
    val isAlreadyAppliedToEnvelopes: Boolean,
    val looksLikeUntouchedSeedDefaults: Boolean,
    val coachSummaryHeadline: String,
)

object SmartCheckbookBudgetEngine {

    private val seedSampleTxIds = setOf(
        "tx_paycheck_1",
        "tx_rent_1",
        "tx_groc_1",
        "tx_dining_1",
        "tx_sub_1",
        "tx_gas_1",
        "tx_util_1",
        "tx_paycheck_2",
        "tx_house_1",
    )

    private val seedSampleBillIds = setOf(
        "bill_rent",
        "bill_electric",
        "bill_fiber",
        "bill_car_loan",
        "bill_streaming",
    )

    private val seedDefaultLimitsById = mapOf(
        "cat_rent" to 1_950.0,
        "cat_groceries" to 780.0,
        "cat_utilities" to 340.0,
        "cat_transport" to 420.0,
        "cat_debt" to 385.0,
        "cat_dining" to 480.0,
        "cat_shopping" to 360.0,
        "cat_subscriptions" to 145.0,
        "cat_fun" to 280.0,
    )

    private val fixedNeedCategoryIds = setOf(
        "cat_rent",
        "cat_utilities",
        "cat_insurance",
    )

    private val monthFmt = DateTimeFormatter.ofPattern("MMM yyyy", Locale.US)

    private fun roundCents(v: Double): Double = (v * 100.0).roundToLong() / 100.0

    private fun roundNearestFive(v: Double): Double {
        if (v <= 2.49) return 0.0
        return ((v / 5.0).roundToLong() * 5L).toDouble().coerceAtLeast(5.0)
    }

    private fun fmtWhole(v: Double): String = String.format(Locale.US, "$%,.0f", v)

    fun isRealNonSampleTransaction(tx: BudgetTransactionEntity): Boolean {
        if (tx.id in seedSampleTxIds) return false
        if (tx.accountId.endsWith("_sample")) return false
        return true
    }

    fun areCategoriesStillOnSeedOrZeroDefaults(categories: List<BudgetCategoryEntity>): Boolean {
        if (categories.isEmpty()) return false
        val allZero = categories.all { it.monthlyLimit <= 0.01 }
        if (allZero) return true
        val matchingSeed = categories.count { cat ->
            val seedLim = seedDefaultLimitsById[cat.id]
            seedLim != null && abs(cat.monthlyLimit - seedLim) < 0.5
        }
        return matchingSeed >= 7 && categories.size <= 12
    }

    fun evaluateSmartCheckbookBudget(
        allEligibleTransactions: List<BudgetTransactionEntity>,
        categories: List<BudgetCategoryEntity>,
        eligibleAccounts: List<FinancialAccountEntity>,
        recurringBills: List<RecurringBillEntity>,
        detectedRecurringBills: List<DetectedRecurringBillCandidate> = emptyList(),
        goal: HouseGoalEntity,
        selectedMonthKey: String,
        modeKeyRaw: String? = "SMART_BALANCED",
        rawSharedIousJson: String? = "[]",
    ): SmartCheckbookBudgetPlanReport {
        val modeKey = when (modeKeyRaw?.trim()?.uppercase(Locale.US)) {
            "AGGRESSIVE_SAVE_AND_DEBT" -> "AGGRESSIVE_SAVE_AND_DEBT"
            "EXACT_CHECKBOOK_BASELINE" -> "EXACT_CHECKBOOK_BASELINE"
            else -> "SMART_BALANCED"
        }
        val modeTitle = when (modeKey) {
            "AGGRESSIVE_SAVE_AND_DEBT" -> "Aggressive Save & Debt-Kill (-28% Wants)"
            "EXACT_CHECKBOOK_BASELINE" -> "Exact Checkbook Baseline (0% Trim)"
            else -> "Smart Balanced (-15% Wants · Protects Essentials)"
        }

        val realTxs = allEligibleTransactions.filter { isRealNonSampleTransaction(it) }
        val activeSelectedYm = runCatching { YearMonth.parse(selectedMonthKey) }.getOrElse { YearMonth.now() }

        val hasRealBankAccount = eligibleAccounts.any {
            !it.id.endsWith("_sample") && !it.lastSyncedLabel.contains("sample", ignoreCase = true)
        }
        val realRecurringBills = if (hasRealBankAccount || realTxs.isNotEmpty()) {
            recurringBills.filterNot { it.id in seedSampleBillIds }
        } else emptyList()

        // Active live debts from real linked/added accounts
        val activeDebts = eligibleAccounts.filter { acct ->
            !acct.id.endsWith("_sample") &&
                !acct.lastSyncedLabel.contains("sample", ignoreCase = true) &&
                acct.accountType in setOf("CREDIT_CARD", "LOAN") &&
                acct.currentBalance > 0.5
        }
        val totalMinDebtPayments = roundCents(
            activeDebts.sumOf { acct ->
                when {
                    acct.minimumMonthlyPayment > 0.0 -> acct.minimumMonthlyPayment
                    acct.accountType == "CREDIT_CARD" -> max(25.0, acct.currentBalance * 0.025)
                    else -> max(35.0, acct.currentBalance * 0.02)
                }
            }
        )
        val hasHighAprDebt = activeDebts.any { it.aprPercent >= 8.0 }

        // Shared IOU reimbursements map so a friend's half of dinner doesn't inflate personal Dining budget
        val iouFriendPortionByTxId: Map<String, Double> = FlagshipV56Engine.parseSharedIouRecords(rawSharedIousJson)
            .filter { it.expenseTxId.isNotBlank() && it.friendOwesDollars > 0.0 }
            .groupBy { it.expenseTxId }
            .mapValues { (_, list) -> list.sumOf { it.friendOwesDollars } }

        val realExpensesAll = realTxs.filter { it.type == "EXPENSE" && it.amount > 0.0 }
        val realIncomesAll = realTxs.filter { it.type == "INCOME" && it.amount > 0.0 }

        if (realExpensesAll.isEmpty() && realIncomesAll.isEmpty()) {
            return SmartCheckbookBudgetPlanReport(
                hasRealCheckbookHistory = false,
                modeKey = modeKey,
                modeTitle = modeTitle,
                analyzedTransactionCount = 0,
                effectiveMonthsSpan = 0.0,
                historyWindowLabel = "No real Checkbook transactions yet — sync Diamond via Plaid or import a statement CSV",
                verifiedCheckbookMonthlyIncomeDollars = roundCents(goal.monthlyNetTakeHome.coerceAtLeast(0.0)),
                previousMonthlyTotalSpendDollars = 0.0,
                previousMonthlyNeedsDollars = 0.0,
                previousMonthlyWantsDollars = 0.0,
                previousMonthlyDebtDollars = 0.0,
                smartMonthlyTotalSpendDollars = 0.0,
                smartMonthlyNeedsDollars = 0.0,
                smartMonthlyWantsDollars = 0.0,
                smartMonthlyDebtBudgetDollars = totalMinDebtPayments,
                recommendedMonthlyHouseAndSavingsDollars = 0.0,
                recommendedMonthlyExtraDebtKillDollars = 0.0,
                totalMonthlyWealthBuildDollars = totalMinDebtPayments,
                freedMonthlyCashVsPreviousSpendDollars = 0.0,
                perPaycheckBillsAndNeedsDollars = 0.0,
                perPaycheckFunWantsDollars = 0.0,
                perPaycheckSavingsAndDebtDollars = 0.0,
                weeklySafeFunSpendingDollars = 0.0,
                dailySafeFunSpendingDollars = 0.0,
                categoryRows = emptyList(),
                activeCategoryCount = 0,
                zeroedUnusedCategoryCount = 0,
                detectedUntrackedRecurringBillsCount = 0,
                isAlreadyAppliedToEnvelopes = false,
                looksLikeUntouchedSeedDefaults = areCategoriesStillOnSeedOrZeroDefaults(categories),
                coachSummaryHeadline = "Sync or log your Checkbook entries and HomeKey will automatically build a tailored budget from your real spending.",
            )
        }

        // --------------------------------------------------------------------
        // 1. DETERMINE HISTORICAL CHECKBOOK WINDOW (NEW-MONTH / JAN-1 SAFE!)
        // Prefer up to 6 completed calendar months prior to activeSelectedYm
        // whenever completed-month transactions exist, so Day 1 of a brand-new
        // month never dilutes historical averages by an unfinished 1-day month!
        // If transactions span < 1 full prior month, normalize by elapsed days.
        // --------------------------------------------------------------------
        val priorSixMonths: Set<YearMonth> = (1L..6L).map { activeSelectedYm.minusMonths(it) }.toSet()
        val priorExpenses = realExpensesAll.filter { tx ->
            runCatching { YearMonth.parse(tx.monthKey) }.getOrNull() in priorSixMonths
        }
        val priorIncomes = realIncomesAll.filter { tx ->
            runCatching { YearMonth.parse(tx.monthKey) }.getOrNull() in priorSixMonths
        }

        val usePriorCompletedWindow = priorExpenses.size >= 4 ||
            (priorExpenses.isNotEmpty() && priorExpenses.map { it.monthKey }.distinct().size >= 1 &&
                realExpensesAll.count { it.monthKey == activeSelectedYm.toString() } <= priorExpenses.size)

        val windowExpenses = if (usePriorCompletedWindow) priorExpenses else realExpensesAll
        val windowIncomes = if (priorIncomes.isNotEmpty()) priorIncomes else realIncomesAll

        val allParsedDates = (windowExpenses + windowIncomes).mapNotNull {
            runCatching { LocalDate.parse(it.dateIso) }.getOrNull()
        }
        val earliestCheckbookDate = allParsedDates.minOrNull()
        val latestCheckbookDate = allParsedDates.maxOrNull()
        val elapsedDays = if (earliestCheckbookDate != null && latestCheckbookDate != null) {
            (ChronoUnit.DAYS.between(earliestCheckbookDate, latestCheckbookDate) + 1L).coerceAtLeast(14L)
        } else 30L

        fun computeEffectiveMonthCount(distinctMonths: List<YearMonth>): Double {
            if (distinctMonths.isEmpty()) return 1.0
            val earliestYm = distinctMonths.first()
            var totalMonths = 0.0
            for (ym in distinctMonths) {
                val monthWeight = when {
                    // Current in-progress month (only reached when no prior completed months exist)
                    ym == activeSelectedYm && latestCheckbookDate != null && YearMonth.from(latestCheckbookDate) == ym ->
                        (latestCheckbookDate.dayOfMonth.toDouble() / ym.lengthOfMonth().toDouble()).coerceIn(0.5, 1.0)
                    // Earliest month in a mid-month Plaid pull (first transaction in the entire checkbook starts after the 15th)
                    ym == earliestYm && earliestCheckbookDate != null &&
                        YearMonth.from(earliestCheckbookDate) == ym && earliestCheckbookDate.dayOfMonth > 15 ->
                        ((ym.lengthOfMonth() - earliestCheckbookDate.dayOfMonth + 1).toDouble() / ym.lengthOfMonth().toDouble())
                            .coerceIn(0.25, 1.0)
                    // Full completed month (including bi-weekly paycheck months like Nov 6 + Nov 20)
                    else -> 1.0
                }
                totalMonths += monthWeight
            }
            return totalMonths.coerceAtLeast(0.5)
        }

        val distinctExpenseMonths = windowExpenses.mapNotNull {
            runCatching { YearMonth.parse(it.monthKey) }.getOrNull()
        }.distinct().sorted()

        val effectiveExpenseMonths = computeEffectiveMonthCount(distinctExpenseMonths).coerceAtLeast(
            if (distinctExpenseMonths.size <= 1) 1.0 else 0.75
        )

        val windowLabel = when {
            distinctExpenseMonths.size >= 2 -> {
                val firstLbl = distinctExpenseMonths.first().format(monthFmt)
                val lastLbl = distinctExpenseMonths.last().format(monthFmt)
                "$firstLbl – $lastLbl · ${windowExpenses.size + windowIncomes.size} Checkbook entries"
            }
            distinctExpenseMonths.size == 1 -> {
                "${distinctExpenseMonths.first().format(monthFmt)} · ${windowExpenses.size + windowIncomes.size} Checkbook entries"
            }
            else -> "${windowExpenses.size + windowIncomes.size} Checkbook entries (${elapsedDays}d span)"
        }

        // --------------------------------------------------------------------
        // 2. VERIFIED MONTHLY NET INCOME FROM CHECKBOOK DEPOSITS
        // --------------------------------------------------------------------
        val distinctIncomeMonths = windowIncomes.mapNotNull {
            runCatching { YearMonth.parse(it.monthKey) }.getOrNull()
        }.distinct().sorted()
        val effectiveIncomeMonths = computeEffectiveMonthCount(distinctIncomeMonths).coerceAtLeast(1.0)

        val fullCompletedIncomeMonths = distinctIncomeMonths.filter { ym ->
            ym != activeSelectedYm && !(
                ym == distinctIncomeMonths.firstOrNull() &&
                    earliestCheckbookDate != null &&
                    YearMonth.from(earliestCheckbookDate) == ym &&
                    earliestCheckbookDate.dayOfMonth > 15
                )
        }

        val checkbookMonthlyIncome = if (windowIncomes.isNotEmpty()) {
            if (fullCompletedIncomeMonths.size >= 2) {
                val monthlyTotals = fullCompletedIncomeMonths.map { ym ->
                    windowIncomes.filter { it.monthKey == ym.toString() }.sumOf { it.amount }
                }.sorted()
                val meanVal = monthlyTotals.average()
                val medianVal = if (monthlyTotals.size % 2 == 1) {
                    monthlyTotals[monthlyTotals.size / 2]
                } else {
                    (monthlyTotals[monthlyTotals.size / 2 - 1] + monthlyTotals[monthlyTotals.size / 2]) / 2.0
                }
                // Blend median & mean so a 3-paycheck bonus month doesn't over-commit regular 2-paycheck months
                roundCents(medianVal * 0.6 + meanVal * 0.4)
            } else {
                roundCents(windowIncomes.sumOf { it.amount } / effectiveIncomeMonths)
            }
        } else {
            roundCents(goal.monthlyNetTakeHome.coerceAtLeast(0.0))
        }

        // --------------------------------------------------------------------
        // 3. PREVIOUS CHECKBOOK MONTHLY SPENDING BY CATEGORY & TOP MERCHANTS
        // --------------------------------------------------------------------
        val lastCompletedYmKey = distinctExpenseMonths.lastOrNull()?.toString().orEmpty()

        data class RawCatStats(
            val cat: BudgetCategoryEntity,
            val monthlyAvg: Double,
            val lastMonthSpend: Double,
            val txCount: Int,
            val topMerchants: String,
            val recurringBillFloor: Double,
        )

        val rawStats: List<RawCatStats> = categories.sortedBy { it.sortOrder }.map { cat ->
            val catTxs = windowExpenses.filter { it.categoryId == cat.id }
            val netSum = catTxs.sumOf { tx ->
                val friendShare = iouFriendPortionByTxId[tx.id] ?: 0.0
                (tx.amount - friendShare).coerceAtLeast(0.0)
            }
            val monthlyAvg = if (netSum > 0.0) roundCents(netSum / effectiveExpenseMonths) else 0.0
            val lastMo = if (lastCompletedYmKey.isNotBlank()) {
                roundCents(
                    catTxs.filter { it.monthKey == lastCompletedYmKey }.sumOf { tx ->
                        val friendShare = iouFriendPortionByTxId[tx.id] ?: 0.0
                        (tx.amount - friendShare).coerceAtLeast(0.0)
                    }
                )
            } else monthlyAvg

            val topMerchants = catTxs
                .groupBy { cleanMerchantDisplay(it.title) }
                .entries
                .sortedByDescending { (_, l) -> l.sumOf { it.amount } }
                .take(2)
                .map { it.key }
                .filter { it.isNotBlank() }
                .joinToString(" · ")

            val billFloor = roundCents(
                realRecurringBills.filter { it.categoryId == cat.id }.sumOf { it.amount.coerceAtLeast(0.0) }
            )

            RawCatStats(
                cat = cat,
                monthlyAvg = monthlyAvg,
                lastMonthSpend = lastMo,
                txCount = catTxs.size,
                topMerchants = topMerchants,
                recurringBillFloor = billFloor,
            )
        }

        val prevNeeds = roundCents(rawStats.filter { it.cat.groupType == "NEED" }.sumOf { it.monthlyAvg })
        val prevWants = roundCents(rawStats.filter { it.cat.groupType == "WANT" }.sumOf { it.monthlyAvg })
        val prevDebt = roundCents(rawStats.filter { it.cat.groupType !in setOf("NEED", "WANT") }.sumOf { it.monthlyAvg })
        val prevTotalSpend = roundCents(prevNeeds + prevWants + prevDebt)

        val effectiveIncome = when {
            checkbookMonthlyIncome > 0.0 -> checkbookMonthlyIncome
            goal.monthlyNetTakeHome > 0.0 -> roundCents(goal.monthlyNetTakeHome)
            else -> roundCents(prevTotalSpend * 1.18) // Fallback if user only imported expenses so far
        }

        // --------------------------------------------------------------------
        // 4. SMART ENVELOPE SIZING BY MODE
        // --------------------------------------------------------------------
        val biggestWantCatId = rawStats
            .filter { it.cat.groupType == "WANT" && it.monthlyAvg >= 40.0 }
            .maxByOrNull { it.monthlyAvg }
            ?.cat
            ?.id

        // Step 4a: Preliminary smart Needs & Wants
        val prelimNeedsByCat = mutableMapOf<String, Double>()
        val prelimWantsByCat = mutableMapOf<String, Double>()

        for (st in rawStats) {
            when (st.cat.groupType) {
                "NEED" -> {
                    val baseNeed = max(st.monthlyAvg, st.recurringBillFloor)
                    val sized = when {
                        baseNeed <= 2.0 -> 0.0
                        st.cat.id in fixedNeedCategoryIds || st.recurringBillFloor >= st.monthlyAvg * 0.85 ->
                            roundNearestFive(baseNeed)
                        modeKey == "AGGRESSIVE_SAVE_AND_DEBT" ->
                            roundNearestFive(baseNeed * 0.94)
                        modeKey == "EXACT_CHECKBOOK_BASELINE" ->
                            roundNearestFive(baseNeed)
                        // SMART_BALANCED: realistic 100% of historical essential spend (gentle 5% efficiency only if 1 variable need > 22% of income)
                        effectiveIncome > 0.0 && baseNeed > effectiveIncome * 0.22 ->
                            roundNearestFive(baseNeed * 0.95)
                        else ->
                            roundNearestFive(baseNeed)
                    }
                    prelimNeedsByCat[st.cat.id] = sized
                }
                "WANT" -> {
                    val baseWant = max(st.monthlyAvg, st.recurringBillFloor)
                    val factor = when (modeKey) {
                        "EXACT_CHECKBOOK_BASELINE" -> 1.00
                        "AGGRESSIVE_SAVE_AND_DEBT" -> if (st.cat.id == biggestWantCatId) 0.68 else 0.74
                        else -> if (st.cat.id == biggestWantCatId) 0.82 else 0.88 // -18% on #1 Want leak, -12% on other Wants
                    }
                    val sized = when {
                        baseWant <= 2.0 -> 0.0
                        st.cat.id == "cat_subscriptions" && st.recurringBillFloor > 0.0 ->
                            roundNearestFive(max(st.recurringBillFloor, baseWant * factor))
                        else ->
                            roundNearestFive(baseWant * factor)
                    }
                    prelimWantsByCat[st.cat.id] = sized
                }
            }
        }

        val smartNeedsTotal = roundCents(prelimNeedsByCat.values.sum())
        val baseDebtFloor = roundCents(max(prevDebt, totalMinDebtPayments))

        // Ensure Wants leave room for a real Savings + Extra Debt-Kill buffer (target >= 18% in Smart, >= 25% in Aggressive)
        val rawPrelimWantsSum = prelimWantsByCat.values.sum()
        val targetSaveAndExtraRatio = when (modeKey) {
            "EXACT_CHECKBOOK_BASELINE" -> 0.0
            "AGGRESSIVE_SAVE_AND_DEBT" -> 0.25
            else -> 0.18
        }
        val maxAffordableWants = if (effectiveIncome > 0.0 && modeKey != "EXACT_CHECKBOOK_BASELINE") {
            val ceilingAfterGoal = effectiveIncome * (1.0 - targetSaveAndExtraRatio) - smartNeedsTotal - baseDebtFloor
            // Never crush Wants below 50% of real history unless hard cash-flow ceiling requires it
            val hardCashCeiling = (effectiveIncome - smartNeedsTotal - baseDebtFloor).coerceAtLeast(0.0)
            min(hardCashCeiling, max(ceilingAfterGoal, rawPrelimWantsSum * 0.55))
        } else {
            rawPrelimWantsSum
        }

        val wantFitScale = if (rawPrelimWantsSum > maxAffordableWants && rawPrelimWantsSum > 0.0) {
            (maxAffordableWants / rawPrelimWantsSum).coerceIn(0.40, 1.0)
        } else 1.0

        val finalWantsByCat = prelimWantsByCat.mapValues { (_, v) ->
            if (v <= 0.0) 0.0 else roundNearestFive(v * wantFitScale)
        }
        val smartWantsTotal = roundCents(finalWantsByCat.values.sum())

        // Step 4b: Split remaining monthly cash flow between House/Savings & Extra Debt-Kill!
        val surplusAfterNeedsWantsAndMinDebt = roundCents(
            (effectiveIncome - smartNeedsTotal - smartWantsTotal - baseDebtFloor).coerceAtLeast(0.0)
        )
        val extraDebtShare = when {
            activeDebts.isEmpty() -> 0.0
            modeKey == "AGGRESSIVE_SAVE_AND_DEBT" -> if (hasHighAprDebt) 0.75 else 0.60
            hasHighAprDebt -> 0.60
            else -> 0.45
        }
        val recommendedExtraDebt = roundCents(
            if (activeDebts.isNotEmpty()) roundNearestFive(surplusAfterNeedsWantsAndMinDebt * extraDebtShare) else 0.0
        )
        val recommendedHouseAndSavings = roundCents(
            (surplusAfterNeedsWantsAndMinDebt - recommendedExtraDebt).coerceAtLeast(0.0)
        )

        // Size Debt category(ies) to baseDebtFloor + recommendedExtraDebt
        val debtCats = rawStats.filter { it.cat.groupType !in setOf("NEED", "WANT") }
        val targetDebtEnvelopeTotal = roundCents(baseDebtFloor + recommendedExtraDebt)
        val finalDebtByCat = mutableMapOf<String, Double>()
        if (debtCats.isNotEmpty()) {
            val prevDebtWeightSum = debtCats.sumOf { it.monthlyAvg }
            debtCats.forEachIndexed { idx, st ->
                val share = when {
                    targetDebtEnvelopeTotal <= 0.0 -> 0.0
                    prevDebtWeightSum > 0.0 -> targetDebtEnvelopeTotal * (st.monthlyAvg / prevDebtWeightSum)
                    idx == 0 -> targetDebtEnvelopeTotal
                    else -> 0.0
                }
                finalDebtByCat[st.cat.id] = if (share <= 2.0) 0.0 else roundNearestFive(share)
            }
        }
        val smartDebtTotal = roundCents(finalDebtByCat.values.sum())
        val smartTotalOutflow = roundCents(smartNeedsTotal + smartWantsTotal + smartDebtTotal)
        val totalWealthBuild = roundCents(recommendedHouseAndSavings + smartDebtTotal)
        val freedVsPrevious = roundCents((prevNeeds + prevWants) - (smartNeedsTotal + smartWantsTotal))

        // Build per-category breakdown rows
        val rows = rawStats.map { st ->
            val rec = when (st.cat.groupType) {
                "NEED" -> prelimNeedsByCat[st.cat.id] ?: 0.0
                "WANT" -> finalWantsByCat[st.cat.id] ?: 0.0
                else -> finalDebtByCat[st.cat.id] ?: 0.0
            }
            val savedVsPrev = roundCents(st.monthlyAvg - rec)
            val rationale = when {
                rec <= 0.0 && st.monthlyAvg <= 0.0 ->
                    "No Checkbook spending found — set to $0 (removes unused artificial limit)"
                st.cat.groupType == "NEED" && st.cat.id in fixedNeedCategoryIds ->
                    "100% of verified Checkbook housing/utility average"
                st.cat.groupType == "NEED" && savedVsPrev > 5.0 ->
                    "Gentle ${((savedVsPrev / st.monthlyAvg.coerceAtLeast(1.0)) * 100).toInt()}% efficiency trim on variable essential"
                st.cat.groupType == "NEED" ->
                    "Matched to your real Checkbook essential average"
                st.cat.groupType == "WANT" && st.cat.id == biggestWantCatId && savedVsPrev >= 5.0 ->
                    "Smart -${((savedVsPrev / st.monthlyAvg.coerceAtLeast(1.0)) * 100).toInt()}% trim on #1 discretionary category"
                st.cat.groupType == "WANT" && savedVsPrev >= 5.0 ->
                    "Smart -${((savedVsPrev / st.monthlyAvg.coerceAtLeast(1.0)) * 100).toInt()}% discretionary trim -> Savings/Debt"
                st.cat.groupType == "WANT" ->
                    "Mirrors your Checkbook average"
                activeDebts.isNotEmpty() && recommendedExtraDebt > 0.0 ->
                    "Covers debt minimums + ${fmtWhole(recommendedExtraDebt)}/mo extra principal attack"
                else ->
                    "Matched to verified Checkbook debt payments"
            }

            SmartCheckbookCategoryRow(
                categoryId = st.cat.id,
                categoryName = st.cat.name,
                groupType = st.cat.groupType,
                previousCheckbookMonthlyAvgDollars = st.monthlyAvg,
                lastCompletedMonthSpendDollars = st.lastMonthSpend,
                currentEnvelopeLimitDollars = roundCents(st.cat.monthlyLimit),
                smartRecommendedLimitDollars = rec,
                monthlySavingsVsPreviousSpendDollars = savedVsPrev,
                transactionCount = st.txCount,
                topCheckbookMerchants = st.topMerchants,
                rationaleNote = rationale,
            )
        }

        val alreadyApplied = rows.isNotEmpty() && rows.all {
            abs(it.currentEnvelopeLimitDollars - it.smartRecommendedLimitDollars) <= 2.5
        }

        val perPayBillsAndNeeds = roundCents((smartNeedsTotal + baseDebtFloor) / 2.0)
        val perPayFun = roundCents(smartWantsTotal / 2.0)
        val perPaySaveAndExtraDebt = roundCents((recommendedHouseAndSavings + recommendedExtraDebt) / 2.0)
        val weeklyFun = roundCents(smartWantsTotal / 4.333)
        val dailyFun = roundCents(smartWantsTotal / 30.4375)

        val headline = buildString {
            append("From ${fmtWhole(effectiveIncome)}/mo Checkbook income: ")
            append("Essentials ${fmtWhole(smartNeedsTotal)}/mo · Fun ${fmtWhole(smartWantsTotal)}/mo (${fmtWhole(weeklyFun)}/wk) · ")
            if (smartDebtTotal > 0.0) {
                append("Debt Attack ${fmtWhole(smartDebtTotal)}/mo · ")
            }
            append("Savings/House ${fmtWhole(recommendedHouseAndSavings)}/mo")
            if (freedVsPrevious >= 10.0) {
                append(" (+${fmtWhole(freedVsPrevious)}/mo freed vs. previous spending!)")
            }
        }

        return SmartCheckbookBudgetPlanReport(
            hasRealCheckbookHistory = true,
            modeKey = modeKey,
            modeTitle = modeTitle,
            analyzedTransactionCount = windowExpenses.size + windowIncomes.size,
            effectiveMonthsSpan = roundCents(effectiveExpenseMonths),
            historyWindowLabel = windowLabel,
            verifiedCheckbookMonthlyIncomeDollars = effectiveIncome,
            previousMonthlyTotalSpendDollars = prevTotalSpend,
            previousMonthlyNeedsDollars = prevNeeds,
            previousMonthlyWantsDollars = prevWants,
            previousMonthlyDebtDollars = prevDebt,
            smartMonthlyTotalSpendDollars = smartTotalOutflow,
            smartMonthlyNeedsDollars = smartNeedsTotal,
            smartMonthlyWantsDollars = smartWantsTotal,
            smartMonthlyDebtBudgetDollars = smartDebtTotal,
            recommendedMonthlyHouseAndSavingsDollars = recommendedHouseAndSavings,
            recommendedMonthlyExtraDebtKillDollars = recommendedExtraDebt,
            totalMonthlyWealthBuildDollars = totalWealthBuild,
            freedMonthlyCashVsPreviousSpendDollars = freedVsPrevious.coerceAtLeast(0.0),
            perPaycheckBillsAndNeedsDollars = perPayBillsAndNeeds,
            perPaycheckFunWantsDollars = perPayFun,
            perPaycheckSavingsAndDebtDollars = perPaySaveAndExtraDebt,
            weeklySafeFunSpendingDollars = weeklyFun,
            dailySafeFunSpendingDollars = dailyFun,
            categoryRows = rows,
            activeCategoryCount = rows.count { it.smartRecommendedLimitDollars > 0.0 || it.previousCheckbookMonthlyAvgDollars > 0.0 },
            zeroedUnusedCategoryCount = rows.count { it.smartRecommendedLimitDollars <= 0.0 && it.previousCheckbookMonthlyAvgDollars <= 0.0 },
            detectedUntrackedRecurringBillsCount = detectedRecurringBills.size,
            isAlreadyAppliedToEnvelopes = alreadyApplied,
            looksLikeUntouchedSeedDefaults = areCategoriesStillOnSeedOrZeroDefaults(categories),
            coachSummaryHeadline = headline,
        )
    }

    private fun cleanMerchantDisplay(rawTitle: String): String {
        val cleaned = rawTitle
            .replace(Regex("""#\s*\d+|\b\d{3,}\b"""), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
        return cleaned.take(22).trim()
    }
}
