package com.geist.homekey.domain

import com.geist.homekey.data.BudgetCategoryEntity
import com.geist.homekey.data.BudgetTransactionEntity
import com.geist.homekey.data.FinancialAccountEntity
import com.geist.homekey.data.HouseGoalEntity
import com.geist.homekey.data.RecurringBillEntity
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

// ============================================================================
// WAVE 10 (v5.3.0) — LIVE-ACCOUNT 3-ACCOUNT SMART BUDGET & DEBT-KILL ROUTER
// + PIXEL 10 PRO XL & PIXEL WATCH 4 ECOSYSTEM MASTERY ENGINE
// ============================================================================

data class DebtTargetAccountSummary(
    val accountId: String,
    val accountLabel: String,
    val accountType: String, // CREDIT_CARD | LOAN
    val balanceDollars: Double,
    val aprPercent: Double,
    val minimumMonthlyPaymentDollars: Double,
)

data class ThreeAccountBucketAllocation(
    val roleKey: String, // BILLS | FUN | SAVINGS
    val title: String,
    val subtitle: String,
    val assignedAccountId: String,
    val assignedAccountLabel: String,
    val isVirtualSubBucket: Boolean,
    val currentBalanceDollars: Double,
    val recommendedTodayBalanceDollars: Double,
    val transferDeltaTodayDollars: Double, // >0 move INTO this account, <0 move OUT of this account
    val actionInstruction: String,
    val monthlyRecurringTransferDollars: Double,
    val biWeeklyPaycheckTransferDollars: Double,
)

data class ThreeAccountSmartBudgetReport(
    val hasVerifiedLiveAccounts: Boolean,
    val strategyModeKey: String, // BALANCED_DEBT_AND_SAVE | AGGRESSIVE_DEBT_KILL | MAX_HOUSE_SAVINGS
    val strategyTitle: String,
    val funAllowancePercent: Int,
    val starterEmergencyShieldTargetDollars: Double,
    // Live Account Balances & Debts
    val totalLiveLiquidCashDollars: Double,
    val liveCheckingCashDollars: Double,
    val liveSavingsCashDollars: Double,
    val activeDebts: List<DebtTargetAccountSummary>,
    val totalActiveDebtDollars: Double,
    val totalMinMonthlyDebtPaymentsDollars: Double,
    val hasHighAprDebt: Boolean, // >= 8.0% APR
    val primaryTargetDebt: DebtTargetAccountSummary?,
    // Bill & Essential Breakdown for Remainder of Month
    val unpaidBillsRemainingThisMonthDollars: Double,
    val remainingEssentialNeedsThisMonthDollars: Double,
    val checkingSafetyFloorDollars: Double,
    val billsShortfallTodayDollars: Double,
    val availableCashAboveBillsTodayDollars: Double,
    // Today's Exact 3-Account + Debt-Kill Plan
    val billsBucket: ThreeAccountBucketAllocation,
    val funBucket: ThreeAccountBucketAllocation,
    val savingsBucket: ThreeAccountBucketAllocation,
    val immediateExtraDebtKillTodayDollars: Double,
    val immediateDebtKillInstruction: String,
    val funWeeklySafeLimitDollars: Double,
    val funDailySafeLimitDollars: Double,
    val starterShieldFundedAfterToday: Boolean,
    // Going-Forward Monthly & Bi-Weekly Paycheck Plan
    val verifiedMonthlyTakeHomeDollars: Double,
    val monthlyBillsTransferDollars: Double,
    val monthlyFunTransferDollars: Double,
    val monthlySavingsTransferDollars: Double,
    val monthlyExtraDebtKillDollars: Double,
    val perPaycheckBillsDollars: Double,
    val perPaycheckFunDollars: Double,
    val perPaycheckSavingsDollars: Double,
    val perPaycheckExtraDebtKillDollars: Double,
    // Debt Payoff & Rollover Impact
    val projectedMonthsToDebtFree: Int,
    val baselineMinOnlyMonthsToDebtFree: Int,
    val projectedInterestSavedDollars: Double,
    val postDebtFreeMonthlySavingsPowerDollars: Double,
    // Tuned Envelope Limits for 1-Tap Apply
    val recommendedCategoryLimits: Map<String, Double>,
    val setupTipNote: String,
)

data class RollingVaultSnapshotMeta(
    val snapshotId: String,
    val fileName: String,
    val reasonLabel: String,
    val createdAtEpochMs: Long,
    val createdAtDisplayLabel: String,
    val accountsCount: Int,
    val transactionsCount: Int,
    val fileSizeBytes: Long,
)

data class DynamicPixelShortcutSpec(
    val shortcutId: String,
    val shortLabel: String,
    val longLabel: String,
    val deepLinkUri: String,
    val rank: Int,
)

data class CompleteDossierPacketInput(
    val generatedDateIso: String,
    val goalName: String,
    val targetHomePriceDollars: Double,
    val downPaymentPercent: Double,
    val verifiedLiquidCashDollars: Double,
    val verifiedHouseSavedDollars: Double,
    val cashToCloseNeededDollars: Double,
    val ficoScore: Int,
    val frontEndDtiPercent: Double,
    val backEndDtiPercent: Double,
    val qualifyingAnnualGrossDollars: Double,
    val verifiedMonthlyNetDollars: Double,
    val seasonedFundsSummaryLines: List<String>,
    val paClosingAndWireLines: List<String>,
    val threeAccountBudgetReport: ThreeAccountSmartBudgetReport,
    val checkbookCsvContent: String,
)

object FlagshipV53Engine {

    private val LIQUID_ACCOUNT_TYPES = setOf("CHECKING", "HOUSE_HYSA", "EMERGENCY_SAVINGS")
    private val DEBT_ACCOUNT_TYPES = setOf("CREDIT_CARD", "LOAN")

    fun parseRoleAssignments(rawJson: String?): Map<String, String> {
        if (rawJson.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(rawJson)
            buildMap {
                for (role in listOf("BILLS", "FUN", "SAVINGS")) {
                    val acctId = obj.optString(role, "").trim()
                    if (acctId.isNotBlank()) put(role, acctId)
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun serializeRoleAssignments(assignments: Map<String, String>): String {
        val obj = JSONObject()
        assignments.forEach { (role, acctId) ->
            if (role in setOf("BILLS", "FUN", "SAVINGS") && acctId.isNotBlank()) {
                obj.put(role, acctId)
            }
        }
        return obj.toString()
    }

    private fun isSampleAccount(acct: FinancialAccountEntity): Boolean {
        return acct.id.endsWith("_sample") ||
            acct.lastSyncedLabel.contains("sample", ignoreCase = true)
    }

    /**
     * Evaluates a live-account 3-Account Smart Budget (`1. Bills Account`,
     * `2. Fun / Spending Account`, `3. Savings + Debt-Kill Account`) strictly from
     * verified eligible accounts, recurring bills, and real checkbook history.
     */
    fun evaluateThreeAccountSmartBudgetAndTransfers(
        eligibleAccounts: List<FinancialAccountEntity>,
        recurringBills: List<RecurringBillEntity>,
        detectedRecurringBills: List<DetectedRecurringBillCandidate>,
        monthTransactions: List<BudgetTransactionEntity>,
        allEligibleTransactions: List<BudgetTransactionEntity>,
        categories: List<BudgetCategoryEntity>,
        goal: HouseGoalEntity,
        selectedMonthKey: String,
        strategyModeRaw: String = "BALANCED_DEBT_AND_SAVE",
        funAllowancePercentRaw: Int = 15,
        starterEmergencyShieldRaw: Double = 1_000.0,
        rawRoleAssignmentsJson: String? = "{}",
        today: LocalDate = LocalDate.now(),
    ): ThreeAccountSmartBudgetReport {
        val hasRealNonSampleAccount = eligibleAccounts.any { !isSampleAccount(it) }
        val cleanAccounts = if (hasRealNonSampleAccount) {
            eligibleAccounts.filterNot { isSampleAccount(it) }
        } else {
            emptyList()
        }

        val strategyMode = when (strategyModeRaw.uppercase(Locale.US)) {
            "AGGRESSIVE_DEBT_KILL" -> "AGGRESSIVE_DEBT_KILL"
            "MAX_HOUSE_SAVINGS" -> "MAX_HOUSE_SAVINGS"
            else -> "BALANCED_DEBT_AND_SAVE"
        }
        val strategyTitle = when (strategyMode) {
            "AGGRESSIVE_DEBT_KILL" -> "Aggressive Debt-Kill First (85% Debt / 15% Save)"
            "MAX_HOUSE_SAVINGS" -> "House Savings Priority (70% Save / 30% Extra Debt)"
            else -> "Balanced Debt-Kill + Save (65% Debt / 35% Save)"
        }
        val funPct = funAllowancePercentRaw.coerceIn(5, 35)
        val starterShieldTarget = starterEmergencyShieldRaw.coerceIn(0.0, 25_000.0)

        // 1. Live Liquid Cash & Active Debts
        val liquidAccounts = cleanAccounts.filter { it.accountType in LIQUID_ACCOUNT_TYPES }
        val checkingAccounts = liquidAccounts
            .filter { it.accountType == "CHECKING" }
            .sortedByDescending { it.currentBalance }
        val savingsAccounts = liquidAccounts
            .filter { it.accountType == "HOUSE_HYSA" || it.accountType == "EMERGENCY_SAVINGS" }
            .sortedByDescending { it.currentBalance }

        val liveCheckingCash = checkingAccounts.sumOf { it.currentBalance.coerceAtLeast(0.0) }
        val liveSavingsCash = savingsAccounts.sumOf { it.currentBalance.coerceAtLeast(0.0) }
        val totalLiveLiquidCash = roundCents(liveCheckingCash + liveSavingsCash)

        val activeDebts = cleanAccounts
            .filter { it.accountType in DEBT_ACCOUNT_TYPES && it.currentBalance > 0.01 }
            .map { d ->
                val estMin = if (d.minimumMonthlyPayment > 0.0) {
                    d.minimumMonthlyPayment
                } else if (d.accountType == "CREDIT_CARD") {
                    max(25.0, roundCents(d.currentBalance * 0.025))
                } else {
                    max(50.0, roundCents(d.currentBalance * 0.02))
                }
                DebtTargetAccountSummary(
                    accountId = d.id,
                    accountLabel = "${d.institutionName} ${d.accountName}".trim(),
                    accountType = d.accountType,
                    balanceDollars = roundCents(d.currentBalance),
                    aprPercent = d.aprPercent.coerceAtLeast(0.0),
                    minimumMonthlyPaymentDollars = roundCents(estMin),
                )
            }
            .sortedWith(
                compareByDescending<DebtTargetAccountSummary> { it.aprPercent }
                    .thenBy { it.balanceDollars }
            )

        val totalActiveDebt = roundCents(activeDebts.sumOf { it.balanceDollars })
        val totalMinDebtPayments = roundCents(activeDebts.sumOf { it.minimumMonthlyPaymentDollars })
        val hasHighAprDebt = activeDebts.any { it.aprPercent >= 8.0 }
        val primaryDebt = activeDebts.firstOrNull()

        // 2. Role Mapping Across the 3 Accounts
        val savedRoles = parseRoleAssignments(rawRoleAssignmentsJson)
        val acctById = liquidAccounts.associateBy { it.id }

        val billsAcct = savedRoles["BILLS"]?.let { acctById[it] } ?: checkingAccounts.firstOrNull()
        val funAcct = savedRoles["FUN"]?.let { acctById[it] }?.takeIf { it.id != billsAcct?.id }
            ?: checkingAccounts.getOrNull(1)?.takeIf { it.id != billsAcct?.id }
        val savingsAcct = savedRoles["SAVINGS"]?.let { acctById[it] }
            ?.takeIf { it.id != billsAcct?.id && it.id != funAcct?.id }
            ?: savingsAccounts.firstOrNull()

        val isVirtualFunSplit = funAcct == null
        val isVirtualSavingsSplit = savingsAcct == null

        val currentBillsBalance = when {
            billsAcct != null && funAcct == null && savingsAcct == null -> totalLiveLiquidCash
            billsAcct != null && funAcct == null -> liveCheckingCash
            billsAcct != null -> billsAcct.currentBalance.coerceAtLeast(0.0)
            else -> 0.0
        }
        val currentFunBalance = funAcct?.currentBalance?.coerceAtLeast(0.0) ?: 0.0
        val currentSavingsBalance = if (savingsAcct != null) {
            liveSavingsCash
        } else {
            0.0
        }

        // 3. Verified Monthly Income & Bills / Essential Needs Calculation
        val activeYm = runCatching { YearMonth.parse(selectedMonthKey) }.getOrElse { YearMonth.from(today) }
        val daysInMonth = activeYm.lengthOfMonth().coerceAtLeast(28)
        val daysRemaining = if (activeYm == YearMonth.from(today)) {
            (daysInMonth - today.dayOfMonth + 1).coerceIn(1, daysInMonth)
        } else {
            daysInMonth
        }
        val remainingMonthFraction = (daysRemaining.toDouble() / daysInMonth.toDouble()).coerceIn(0.08, 1.0)

        val cleanTxs = if (hasRealNonSampleAccount) {
            allEligibleTransactions.filterNot { it.accountId.endsWith("_sample") }
        } else {
            emptyList()
        }
        val cleanMonthTxs = if (hasRealNonSampleAccount) {
            monthTransactions.filterNot { it.accountId.endsWith("_sample") }
        } else {
            emptyList()
        }

        val incomeByMonth = cleanTxs
            .filter { it.type == "INCOME" && it.amount > 0.0 }
            .groupBy { it.monthKey }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
        val verifiedMonthlyIncome = when {
            incomeByMonth.isNotEmpty() -> roundCents(incomeByMonth.values.average())
            hasRealNonSampleAccount && goal.monthlyNetTakeHome > 0.0 -> roundCents(goal.monthlyNetTakeHome)
            else -> 0.0
        }

        val cleanBills = if (hasRealNonSampleAccount) {
            recurringBills.filterNot {
                it.id in setOf("bill_rent", "bill_electric", "bill_fiber", "bill_car_loan", "bill_streaming") &&
                    cleanTxs.isNotEmpty()
            }
        } else {
            emptyList()
        }

        val monthExpenseTitlesLower = cleanMonthTxs
            .filter { it.type == "EXPENSE" }
            .map { it.title.lowercase(Locale.US) }

        val unpaidExplicitBills = cleanBills.filter { bill ->
            val markedPaid = bill.lastPaidMonthKey == selectedMonthKey
            val matchedInLedger = monthExpenseTitlesLower.any { t ->
                val prefix = bill.title.lowercase(Locale.US).take(6).trim()
                prefix.length >= 3 && t.contains(prefix)
            }
            val dueStillAhead = activeYm != YearMonth.from(today) || bill.dueDayOfMonth >= today.dayOfMonth
            !markedPaid && !matchedInLedger && dueStillAhead
        }.sumOf { it.amount.coerceAtLeast(0.0) }

        val unpaidDetectedBills = detectedRecurringBills.filter { cand ->
            val dueStillAhead = activeYm != YearMonth.from(today) || cand.estimatedDueDay >= today.dayOfMonth
            val matchedInLedger = monthExpenseTitlesLower.any { t ->
                val prefix = cand.displayTitle.lowercase(Locale.US).take(6).trim()
                prefix.length >= 3 && t.contains(prefix)
            }
            dueStillAhead && !matchedInLedger
        }.sumOf { it.averageAmount.coerceAtLeast(0.0) }

        val unpaidBillsRemaining = roundCents(unpaidExplicitBills + unpaidDetectedBills)

        // Variable daily living essentials (Groceries, Gas/Transport, Utilities not in recurring bills)
        val variableNeedCats = categories.filter {
            it.groupType == "NEED" && !it.id.contains("rent", ignoreCase = true)
        }
        val monthlyVariableNeedsTarget = if (cleanTxs.isNotEmpty()) {
            val needIds = variableNeedCats.map { it.id }.toSet()
            val needByMo = cleanTxs
                .filter { it.type == "EXPENSE" && it.categoryId in needIds }
                .groupBy { it.monthKey }
                .mapValues { (_, list) -> list.sumOf { it.amount } }
            if (needByMo.isNotEmpty()) {
                needByMo.values.average()
            } else {
                variableNeedCats.sumOf { it.monthlyLimit }.coerceAtMost(max(verifiedMonthlyIncome * 0.25, 600.0))
            }
        } else if (hasRealNonSampleAccount) {
            variableNeedCats.sumOf { it.monthlyLimit }.coerceAtMost(max(verifiedMonthlyIncome * 0.25, 500.0))
        } else {
            0.0
        }
        val remainingEssentialNeeds = if (hasRealNonSampleAccount) {
            roundCents(monthlyVariableNeedsTarget * remainingMonthFraction)
        } else {
            0.0
        }

        // Unpaid minimum debt payments remaining this month
        val debtPaidThisMonth = cleanMonthTxs
            .filter {
                it.type == "EXPENSE" && (
                    it.categoryId.contains("debt", ignoreCase = true) ||
                        categories.firstOrNull { c -> c.id == it.categoryId }?.groupType == "DEBT"
                    )
            }
            .sumOf { it.amount }
        val unpaidMinDebtThisMonth = roundCents((totalMinDebtPayments - debtPaidThisMonth).coerceAtLeast(0.0))

        val safetyFloor = when {
            !hasRealNonSampleAccount || totalLiveLiquidCash <= 0.0 -> 0.0
            totalLiveLiquidCash >= 750.0 -> 250.0
            else -> roundCents(totalLiveLiquidCash * 0.12)
        }

        // 4. PART A: TODAY'S EXACT LIVE-BALANCE ALLOCATION & TRANSFERS
        val rawBillsRequiredToday = roundCents(
            unpaidBillsRemaining + remainingEssentialNeeds + unpaidMinDebtThisMonth + safetyFloor
        )
        val billsShortfallToday = roundCents((rawBillsRequiredToday - totalLiveLiquidCash).coerceAtLeast(0.0))
        val recommendedBillsToday = roundCents(min(totalLiveLiquidCash, rawBillsRequiredToday))
        val availableAboveBillsToday = roundCents((totalLiveLiquidCash - recommendedBillsToday).coerceAtLeast(0.0))

        // Preserve existing savings unless needed to cover Bills shortfall, then allocate Checking surplus
        val protectedExistingSavings = roundCents(min(liveSavingsCash, availableAboveBillsToday))
        val liquidSurplusToDistribute = roundCents((availableAboveBillsToday - protectedExistingSavings).coerceAtLeast(0.0))

        // Today's Fun / Guilt-Free Spending Account allocation
        val referenceMonthlyForFun = if (verifiedMonthlyIncome > 0.0) {
            verifiedMonthlyIncome
        } else {
            totalLiveLiquidCash
        }
        val proRatedMonthlyFunCap = roundCents(referenceMonthlyForFun * (funPct / 100.0) * remainingMonthFraction)
        val maxFunShareOfSurplus = if (activeDebts.isNotEmpty()) 0.30 else 0.40
        val recommendedFunToday = when {
            !hasRealNonSampleAccount || availableAboveBillsToday <= 0.0 -> 0.0
            liquidSurplusToDistribute > 0.0 -> roundCents(
                min(proRatedMonthlyFunCap.coerceAtLeast(25.0), liquidSurplusToDistribute * maxFunShareOfSurplus)
            )
            // If all surplus cash is already sitting in Savings, allow a modest carve-out only above Starter Shield
            availableAboveBillsToday > starterShieldTarget -> roundCents(
                min(proRatedMonthlyFunCap, (availableAboveBillsToday - starterShieldTarget) * 0.25)
            )
            else -> 0.0
        }

        val remainingAfterBillsAndFun = roundCents((availableAboveBillsToday - recommendedFunToday).coerceAtLeast(0.0))

        // Starter Emergency Shield in Savings first, then split surplus between Debt-Kill & Savings
        val effectiveStarterShield = if (activeDebts.isNotEmpty()) {
            min(starterShieldTarget, remainingAfterBillsAndFun)
        } else {
            remainingAfterBillsAndFun
        }
        val baseSavingsFloorToday = max(protectedExistingSavings.coerceAtMost(remainingAfterBillsAndFun), effectiveStarterShield)
        val attackableSurplusToday = roundCents((remainingAfterBillsAndFun - baseSavingsFloorToday).coerceAtLeast(0.0))

        val debtShareOfSurplus = when {
            activeDebts.isEmpty() -> 0.0
            strategyMode == "AGGRESSIVE_DEBT_KILL" -> 0.85
            strategyMode == "MAX_HOUSE_SAVINGS" -> 0.30
            hasHighAprDebt -> 0.65
            else -> 0.50
        }

        val rawExtraDebtKillToday = roundCents(attackableSurplusToday * debtShareOfSurplus)
        val immediateExtraDebtKillToday = roundCents(min(totalActiveDebt, rawExtraDebtKillToday))
        val recommendedSavingsToday = roundCents(
            (remainingAfterBillsAndFun - immediateExtraDebtKillToday).coerceAtLeast(0.0)
        )

        val starterShieldFundedAfterToday = recommendedSavingsToday + 0.01 >= starterShieldTarget || starterShieldTarget <= 0.0

        val weeksLeftInMonth = (daysRemaining / 7.0).coerceAtLeast(1.0)
        val funWeeklySafeLimit = roundCents(recommendedFunToday / weeksLeftInMonth)
        val funDailySafeLimit = roundCents(recommendedFunToday / daysRemaining.toDouble())

        // Exact transfer deltas from current account balances
        val billsDeltaToday = roundCents(recommendedBillsToday - currentBillsBalance)
        val funDeltaToday = roundCents(recommendedFunToday - currentFunBalance)
        val savingsDeltaToday = roundCents(recommendedSavingsToday - currentSavingsBalance)

        val billsAcctLabel = billsAcct?.let { "${it.institutionName} ${it.accountName}".trim() }
            ?: "Bills & Essentials Checking"
        val funAcctLabel = funAcct?.let { "${it.institutionName} ${it.accountName}".trim() }
            ?: "Fun / Guilt-Free Spending Account"
        val savingsAcctLabel = savingsAcct?.let { "${it.institutionName} ${it.accountName}".trim() }
            ?: "Savings & House HYSA Account"

        val billsInstruction = when {
            !hasRealNonSampleAccount -> "Link or add your Diamond account to calculate your exact Bills Checking reserve."
            billsShortfallToday > 0.5 ->
                "Hold all transfers right now: keep ${fmtWhole(recommendedBillsToday)} in $billsAcctLabel (short by ${fmtWhole(billsShortfallToday)} until next deposit)."
            billsDeltaToday > 1.0 ->
                "Transfer ${fmtWhole(billsDeltaToday)} INTO $billsAcctLabel so upcoming bills, groceries/gas & your ${fmtWhole(safetyFloor)} cushion are 100% covered."
            else ->
                "Keep ${fmtWhole(recommendedBillsToday)} in $billsAcctLabel (covers upcoming bills, essentials, debt minimums & ${fmtWhole(safetyFloor)} cushion)."
        }

        val funInstruction = when {
            !hasRealNonSampleAccount -> "Link your Diamond account to size your guilt-free Fun spending card."
            recommendedFunToday <= 0.5 -> "Pause Fun transfers until Bills Checking cushion is topped up on payday."
            isVirtualFunSplit ->
                "Transfer ${fmtWhole(recommendedFunToday)} to a dedicated Fun / Spending Checking card (${fmtWhole(funWeeklySafeLimit)}/wk · ${fmtWhole(funDailySafeLimit)}/day cap)."
            funDeltaToday > 1.0 ->
                "Transfer ${fmtWhole(funDeltaToday)} from Checking -> $funAcctLabel (${fmtWhole(funWeeklySafeLimit)}/wk · ${fmtWhole(funDailySafeLimit)}/day safe limit)."
            funDeltaToday < -1.0 ->
                "Sweep ${fmtWhole(-funDeltaToday)} excess from $funAcctLabel -> Savings / Debt-Kill."
            else ->
                "$funAcctLabel is right on target at ${fmtWhole(recommendedFunToday)} (${fmtWhole(funWeeklySafeLimit)}/wk)."
        }

        val savingsInstruction = when {
            !hasRealNonSampleAccount -> "Link your Diamond account to route surplus cash into Savings & Debt-Kill."
            savingsDeltaToday > 1.0 ->
                "Transfer ${fmtWhole(savingsDeltaToday)} INTO $savingsAcctLabel (brings Savings to ${fmtWhole(recommendedSavingsToday)})."
            savingsDeltaToday < -1.0 ->
                "Move ${fmtWhole(-savingsDeltaToday)} from $savingsAcctLabel to cover required Bills reserve."
            else ->
                "Keep ${fmtWhole(recommendedSavingsToday)} protected in $savingsAcctLabel."
        }

        val immediateDebtInstruction = when {
            !hasRealNonSampleAccount -> "Add any credit cards or loans to generate an automatic Debt-Kill transfer plan."
            activeDebts.isEmpty() -> "You have $0 active debt in your eligible accounts — 100% of surplus flows to Savings!"
            immediateExtraDebtKillToday >= 1.0 && primaryDebt != null ->
                "Send ${fmtWhole(immediateExtraDebtKillToday)} extra principal payment today to ${primaryDebt.accountLabel} (${String.format(Locale.US, "%.2f%%", primaryDebt.aprPercent)} APR)."
            !starterShieldFundedAfterToday ->
                "Pay required minimums (${fmtWhole(totalMinDebtPayments)}/mo) while finishing your ${fmtWhole(starterShieldTarget)} Starter Emergency Shield first."
            else ->
                "Pay required minimums (${fmtWhole(totalMinDebtPayments)}/mo) today, then attack ${primaryDebt?.accountLabel ?: "debt"} on each paycheck below."
        }

        // 5. PART B: GOING-FORWARD MONTHLY & BI-WEEKLY PAYCHECK 3-ACCOUNT SPLIT
        val fullMonthlyFixedBills = roundCents(
            cleanBills.sumOf { it.amount.coerceAtLeast(0.0) } +
                detectedRecurringBills.sumOf { it.averageAmount.coerceAtLeast(0.0) }
        ).let { explicit ->
            if (explicit > 0.0) explicit
            else if (hasRealNonSampleAccount) goal.currentMonthlyRent.coerceAtLeast(0.0)
            else 0.0
        }
        val monthlyBillsNeed = roundCents(fullMonthlyFixedBills + monthlyVariableNeedsTarget + totalMinDebtPayments)

        val monthlyBillsTransfer = if (verifiedMonthlyIncome > 0.0) {
            roundCents(min(verifiedMonthlyIncome, monthlyBillsNeed))
        } else {
            roundCents(monthlyBillsNeed)
        }
        val monthlySurplusAfterBills = roundCents((verifiedMonthlyIncome - monthlyBillsTransfer).coerceAtLeast(0.0))

        val desiredMonthlyFun = roundCents(verifiedMonthlyIncome * (funPct / 100.0))
        val monthlyFunTransfer = roundCents(
            min(desiredMonthlyFun, monthlySurplusAfterBills * (if (activeDebts.isNotEmpty()) 0.45 else 0.55))
        )
        val monthlyWealthPool = roundCents((monthlySurplusAfterBills - monthlyFunTransfer).coerceAtLeast(0.0))

        val monthlyExtraDebtKill = if (activeDebts.isNotEmpty()) {
            roundCents(monthlyWealthPool * debtShareOfSurplus)
        } else {
            0.0
        }
        val monthlySavingsTransfer = roundCents((monthlyWealthPool - monthlyExtraDebtKill).coerceAtLeast(0.0))

        val perPayBills = roundCents(monthlyBillsTransfer / 2.0)
        val perPayFun = roundCents(monthlyFunTransfer / 2.0)
        val perPaySavings = roundCents(monthlySavingsTransfer / 2.0)
        val perPayExtraDebt = roundCents(monthlyExtraDebtKill / 2.0)

        // 6. Debt Payoff Simulation (Immediate Lump-Sum + Monthly Extra Attack vs. Minimums Only)
        val baselineSim = simulateAvalanchePayoff(
            debts = activeDebts,
            immediateLumpSumDollars = 0.0,
            monthlyExtraDollars = 0.0,
        )
        val smartPlanSim = simulateAvalanchePayoff(
            debts = activeDebts,
            immediateLumpSumDollars = immediateExtraDebtKillToday,
            monthlyExtraDollars = max(monthlyExtraDebtKill, if (immediateExtraDebtKillToday > 0.0) 50.0 else 0.0),
        )
        val interestSaved = roundCents((baselineSim.second - smartPlanSim.second).coerceAtLeast(0.0))
        val postDebtFreeMonthlySavingsPower = roundCents(
            monthlySavingsTransfer + monthlyExtraDebtKill + totalMinDebtPayments
        )

        // 7. Recommended Envelope Limits Aligned to the 3-Account Smart Budget & Real Checkbook Spending
        val recommendedCategoryLimits = computeAlignedCategoryLimits(
            categories = categories,
            cleanTransactions = cleanTxs,
            cleanBills = cleanBills,
            monthlyBillsBucketDollars = monthlyBillsTransfer,
            monthlyFunBucketDollars = monthlyFunTransfer,
            totalMinDebtDollars = totalMinDebtPayments,
            monthlyExtraDebtDollars = monthlyExtraDebtKill,
        )

        val setupTipNote = when {
            !hasRealNonSampleAccount ->
                "Connect your Diamond account via Plaid or add your real account balances in Today -> Banks & Accounts to unlock live dollar-for-dollar transfer numbers."
            isVirtualFunSplit && isVirtualSavingsSplit ->
                "You currently have 1 Checking account linked: opening a free 2nd Checking share for Fun/Spending + 1 Savings share at Diamond lets you automate these 3 exact transfers every payday so bill money can never be accidentally spent."
            isVirtualFunSplit ->
                "Account Tip: Your Bills (${billsAcctLabel}) and Savings (${savingsAcctLabel}) are linked! Open a free 2nd Diamond Checking share (or dedicated debit card) for your Fun/Spending Account so when Fun hits $0, your Bills & Savings stay untouched."
            else ->
                "All 3 accounts are mapped (${billsAcctLabel} · ${funAcctLabel} · ${savingsAcctLabel})! Move the exact amounts above right now, then set automatic payday transfers for the bi-weekly amounts."
        }

        val billsBucket = ThreeAccountBucketAllocation(
            roleKey = "BILLS",
            title = "1. Bills & Essentials Account",
            subtitle = "Autopay bills, groceries/gas, debt minimums & ${fmtWhole(safetyFloor)} cushion",
            assignedAccountId = billsAcct?.id.orEmpty(),
            assignedAccountLabel = billsAcctLabel,
            isVirtualSubBucket = billsAcct == null,
            currentBalanceDollars = roundCents(currentBillsBalance),
            recommendedTodayBalanceDollars = recommendedBillsToday,
            transferDeltaTodayDollars = billsDeltaToday,
            actionInstruction = billsInstruction,
            monthlyRecurringTransferDollars = monthlyBillsTransfer,
            biWeeklyPaycheckTransferDollars = perPayBills,
        )

        val funBucket = ThreeAccountBucketAllocation(
            roleKey = "FUN",
            title = "2. Fun / Guilt-Free Spending Account",
            subtitle = "Dining, coffee, shopping & weekend fun (${fmtWhole(funWeeklySafeLimit)}/wk cap)",
            assignedAccountId = funAcct?.id.orEmpty(),
            assignedAccountLabel = funAcctLabel,
            isVirtualSubBucket = isVirtualFunSplit,
            currentBalanceDollars = roundCents(currentFunBalance),
            recommendedTodayBalanceDollars = recommendedFunToday,
            transferDeltaTodayDollars = funDeltaToday,
            actionInstruction = funInstruction,
            monthlyRecurringTransferDollars = monthlyFunTransfer,
            biWeeklyPaycheckTransferDollars = perPayFun,
        )

        val savingsBucket = ThreeAccountBucketAllocation(
            roleKey = "SAVINGS",
            title = "3. Savings & House Vault Account",
            subtitle = if (activeDebts.isNotEmpty()) {
                "${fmtWhole(starterShieldTarget)} Starter Shield + steady savings alongside Debt-Kill"
            } else {
                "100% debt-free surplus building Emergency & PA House Down Payment"
            },
            assignedAccountId = savingsAcct?.id.orEmpty(),
            assignedAccountLabel = savingsAcctLabel,
            isVirtualSubBucket = isVirtualSavingsSplit,
            currentBalanceDollars = roundCents(currentSavingsBalance),
            recommendedTodayBalanceDollars = recommendedSavingsToday,
            transferDeltaTodayDollars = savingsDeltaToday,
            actionInstruction = savingsInstruction,
            monthlyRecurringTransferDollars = monthlySavingsTransfer,
            biWeeklyPaycheckTransferDollars = perPaySavings,
        )

        return ThreeAccountSmartBudgetReport(
            hasVerifiedLiveAccounts = hasRealNonSampleAccount,
            strategyModeKey = strategyMode,
            strategyTitle = strategyTitle,
            funAllowancePercent = funPct,
            starterEmergencyShieldTargetDollars = starterShieldTarget,
            totalLiveLiquidCashDollars = totalLiveLiquidCash,
            liveCheckingCashDollars = roundCents(liveCheckingCash),
            liveSavingsCashDollars = roundCents(liveSavingsCash),
            activeDebts = activeDebts,
            totalActiveDebtDollars = totalActiveDebt,
            totalMinMonthlyDebtPaymentsDollars = totalMinDebtPayments,
            hasHighAprDebt = hasHighAprDebt,
            primaryTargetDebt = primaryDebt,
            unpaidBillsRemainingThisMonthDollars = unpaidBillsRemaining,
            remainingEssentialNeedsThisMonthDollars = remainingEssentialNeeds,
            checkingSafetyFloorDollars = safetyFloor,
            billsShortfallTodayDollars = billsShortfallToday,
            availableCashAboveBillsTodayDollars = availableAboveBillsToday,
            billsBucket = billsBucket,
            funBucket = funBucket,
            savingsBucket = savingsBucket,
            immediateExtraDebtKillTodayDollars = immediateExtraDebtKillToday,
            immediateDebtKillInstruction = immediateDebtInstruction,
            funWeeklySafeLimitDollars = funWeeklySafeLimit,
            funDailySafeLimitDollars = funDailySafeLimit,
            starterShieldFundedAfterToday = starterShieldFundedAfterToday,
            verifiedMonthlyTakeHomeDollars = verifiedMonthlyIncome,
            monthlyBillsTransferDollars = monthlyBillsTransfer,
            monthlyFunTransferDollars = monthlyFunTransfer,
            monthlySavingsTransferDollars = monthlySavingsTransfer,
            monthlyExtraDebtKillDollars = monthlyExtraDebtKill,
            perPaycheckBillsDollars = perPayBills,
            perPaycheckFunDollars = perPayFun,
            perPaycheckSavingsDollars = perPaySavings,
            perPaycheckExtraDebtKillDollars = perPayExtraDebt,
            projectedMonthsToDebtFree = smartPlanSim.first,
            baselineMinOnlyMonthsToDebtFree = baselineSim.first,
            projectedInterestSavedDollars = interestSaved,
            postDebtFreeMonthlySavingsPowerDollars = postDebtFreeMonthlySavingsPower,
            recommendedCategoryLimits = recommendedCategoryLimits,
            setupTipNote = setupTipNote,
        )
    }

    private fun simulateAvalanchePayoff(
        debts: List<DebtTargetAccountSummary>,
        immediateLumpSumDollars: Double,
        monthlyExtraDollars: Double,
    ): Pair<Int, Double> {
        if (debts.isEmpty()) return 0 to 0.0
        val balances = debts.map { it.balanceDollars }.toDoubleArray()
        var lumpLeft = immediateLumpSumDollars.coerceAtLeast(0.0)
        for (i in balances.indices) {
            if (lumpLeft <= 0.0) break
            val pay = min(balances[i], lumpLeft)
            balances[i] -= pay
            lumpLeft -= pay
        }
        if (balances.all { it <= 0.01 }) return 0 to 0.0

        var months = 0
        var totalInterest = 0.0
        val baseMonthlyBudget = debts.sumOf { it.minimumMonthlyPaymentDollars } + monthlyExtraDollars.coerceAtLeast(0.0)

        while (months < 360 && balances.any { it > 0.01 }) {
            months++
            var pool = baseMonthlyBudget
            // Accrue monthly interest
            for (i in balances.indices) {
                if (balances[i] > 0.01) {
                    val monthlyRate = (debts[i].aprPercent / 100.0) / 12.0
                    val interest = balances[i] * monthlyRate
                    balances[i] += interest
                    totalInterest += interest
                }
            }
            // Pay minimums first
            for (i in balances.indices) {
                if (balances[i] > 0.01 && pool > 0.0) {
                    val minPay = min(balances[i], min(pool, debts[i].minimumMonthlyPaymentDollars))
                    balances[i] -= minPay
                    pool -= minPay
                }
            }
            // Attack highest-APR remaining debt with leftover snowball/avalanche pool
            for (i in balances.indices) {
                if (balances[i] > 0.01 && pool > 0.0) {
                    val extraPay = min(balances[i], pool)
                    balances[i] -= extraPay
                    pool -= extraPay
                }
            }
        }
        return months to roundCents(totalInterest)
    }

    private fun computeAlignedCategoryLimits(
        categories: List<BudgetCategoryEntity>,
        cleanTransactions: List<BudgetTransactionEntity>,
        cleanBills: List<RecurringBillEntity>,
        monthlyBillsBucketDollars: Double,
        monthlyFunBucketDollars: Double,
        totalMinDebtDollars: Double,
        monthlyExtraDebtDollars: Double,
    ): Map<String, Double> {
        if (categories.isEmpty()) return emptyMap()
        val result = mutableMapOf<String, Double>()

        val realExpenses = cleanTransactions.filter {
            it.type == "EXPENSE" && it.amount > 0.0 && SmartCheckbookBudgetEngine.isRealNonSampleTransaction(it)
        }
        val hasRealCheckbookExpenses = realExpenses.isNotEmpty()
        val spendByCat: Map<String, Double> = realExpenses
            .groupBy { it.categoryId }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
        val billsByCat: Map<String, Double> = cleanBills
            .groupBy { it.categoryId }
            .mapValues { (_, list) -> list.sumOf { it.amount.coerceAtLeast(0.0) } }

        val needCats = categories.filter { it.groupType == "NEED" }
        val wantCats = categories.filter { it.groupType == "WANT" }
        val debtCats = categories.filter { it.groupType !in setOf("NEED", "WANT") }

        val targetNeedsPool = (monthlyBillsBucketDollars - totalMinDebtDollars).coerceAtLeast(0.0)
        val needWeights: Map<String, Double> = needCats.associate { c ->
            val w = if (hasRealCheckbookExpenses) {
                max(spendByCat[c.id] ?: 0.0, billsByCat[c.id] ?: 0.0)
            } else {
                c.monthlyLimit.coerceAtLeast(1.0)
            }
            c.id to w
        }
        val needWeightSum = needWeights.values.sum()
        if (targetNeedsPool > 0.0 && needCats.isNotEmpty()) {
            needCats.forEach { c ->
                val w = needWeights[c.id] ?: 0.0
                result[c.id] = when {
                    needWeightSum > 0.0 && w <= 0.0 -> 0.0
                    needWeightSum > 0.0 -> max(10.0, roundWholeFive(targetNeedsPool * (w / needWeightSum)))
                    else -> max(25.0, roundWholeFive(targetNeedsPool * (c.monthlyLimit.coerceAtLeast(1.0) / needCats.sumOf { it.monthlyLimit.coerceAtLeast(1.0) })))
                }
            }
        }

        val wantWeights: Map<String, Double> = wantCats.associate { c ->
            val w = if (hasRealCheckbookExpenses) {
                max(spendByCat[c.id] ?: 0.0, billsByCat[c.id] ?: 0.0)
            } else {
                c.monthlyLimit.coerceAtLeast(1.0)
            }
            c.id to w
        }
        val wantWeightSum = wantWeights.values.sum()
        if (monthlyFunBucketDollars > 0.0 && wantCats.isNotEmpty()) {
            wantCats.forEach { c ->
                val w = wantWeights[c.id] ?: 0.0
                result[c.id] = when {
                    wantWeightSum > 0.0 && w <= 0.0 -> 0.0
                    wantWeightSum > 0.0 -> max(10.0, roundWholeFive(monthlyFunBucketDollars * (w / wantWeightSum)))
                    else -> max(15.0, roundWholeFive(monthlyFunBucketDollars * (c.monthlyLimit.coerceAtLeast(1.0) / wantCats.sumOf { it.monthlyLimit.coerceAtLeast(1.0) })))
                }
            }
        }

        val targetDebtPool = totalMinDebtDollars + monthlyExtraDebtDollars
        debtCats.forEachIndexed { idx, c ->
            result[c.id] = if (targetDebtPool <= 0.0) {
                0.0
            } else if (debtCats.size == 1 || idx == 0) {
                max(10.0, roundWholeFive(targetDebtPool))
            } else {
                0.0
            }
        }

        return result
    }

    // ========================================================================
    // WAVE 10 FEATURE #5 — 1-TAP COMPLETE REALTOR & LOAN-OFFICER .ZIP DOSSIER
    // ========================================================================

    fun buildCompleteDossierZipBytes(input: CompleteDossierPacketInput): ByteArray {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            fun addTextEntry(fileName: String, body: String) {
                val entry = ZipEntry(fileName)
                zos.putNextEntry(entry)
                zos.write(body.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }

            // File 1: Pre-Approval & Income Summary
            val preApprovalTxt = buildString {
                appendLine("==================================================================")
                appendLine("HOMEKEY PA HOMEBUYER PRE-APPROVAL & QUALIFYING INCOME SUMMARY")
                appendLine("Generated: ${input.generatedDateIso} | Goal: ${input.goalName}")
                appendLine("==================================================================")
                appendLine("Target Home Price:        ${fmtWhole(input.targetHomePriceDollars)}")
                appendLine("Planned Down Payment:     ${String.format(Locale.US, "%.1f%%", input.downPaymentPercent)}")
                appendLine("Verified Liquid Cash:     ${fmtWhole(input.verifiedLiquidCashDollars)}")
                appendLine("Verified House Vault:     ${fmtWhole(input.verifiedHouseSavedDollars)} / ${fmtWhole(input.cashToCloseNeededDollars)}")
                appendLine("Tracked FICO Score:       ${input.ficoScore}")
                appendLine("Qualifying Annual Gross:  ${fmtWhole(input.qualifyingAnnualGrossDollars)}/yr")
                appendLine("Verified Monthly Net:     ${fmtWhole(input.verifiedMonthlyNetDollars)}/mo")
                appendLine("Projected Front-End DTI:  ${String.format(Locale.US, "%.1f%%", input.frontEndDtiPercent)}")
                appendLine("Projected Back-End DTI:   ${String.format(Locale.US, "%.1f%%", input.backEndDtiPercent)}")
                appendLine()
                appendLine("All figures derived strictly from verified Diamond accounts (Zero artificial data).")
            }
            addTextEntry("01_PreApproval_And_Income_Summary.txt", preApprovalTxt)

            // File 2: Seasoned Funds & Underwriting LOE
            val loeTxt = buildString {
                appendLine("==================================================================")
                appendLine("60-DAY SEASONED FUNDS & LARGE-DEPOSIT LETTER OF EXPLANATION (LOE)")
                appendLine("Generated: ${input.generatedDateIso}")
                appendLine("==================================================================")
                if (input.seasonedFundsSummaryLines.isEmpty()) {
                    appendLine("No unseasoned large non-payroll deposits flagged in trailing 60 days.")
                } else {
                    input.seasonedFundsSummaryLines.forEach { appendLine(it) }
                }
            }
            addTextEntry("02_Seasoned_Funds_And_Gift_LOE.txt", loeTxt)

            // File 3: PA Offer & Exact Closing Wire Worksheet
            val paClosingTxt = buildString {
                appendLine("==================================================================")
                appendLine("PENNSYLVANIA OFFER STRATEGY & EXACT CLOSING WIRE WORKSHEET")
                appendLine("Generated: ${input.generatedDateIso}")
                appendLine("==================================================================")
                input.paClosingAndWireLines.forEach { appendLine(it) }
            }
            addTextEntry("03_PA_Offer_And_Closing_Wire_Worksheet.txt", paClosingTxt)

            // File 4: 3-Account Smart Budget & Debt-Kill Plan
            val r = input.threeAccountBudgetReport
            val budgetPlanTxt = buildString {
                appendLine("==================================================================")
                appendLine("3-ACCOUNT SMART BUDGET & DEBT-ELIMINATION TRANSFER PLAN")
                appendLine("Strategy: ${r.strategyTitle}")
                appendLine("==================================================================")
                appendLine("Live Liquid Cash Today:   ${fmtWhole(r.totalLiveLiquidCashDollars)} (Checking ${fmtWhole(r.liveCheckingCashDollars)} · Savings ${fmtWhole(r.liveSavingsCashDollars)})")
                appendLine("Active Debt Balance:      ${fmtWhole(r.totalActiveDebtDollars)} (${fmtWhole(r.totalMinMonthlyDebtPaymentsDollars)}/mo minimums)")
                appendLine()
                appendLine("--- TODAY'S EXACT ACCOUNT ALLOCATION ---")
                appendLine("1. Bills Account:         ${fmtWhole(r.billsBucket.recommendedTodayBalanceDollars)} -> ${r.billsBucket.actionInstruction}")
                appendLine("2. Fun/Spending Account:  ${fmtWhole(r.funBucket.recommendedTodayBalanceDollars)} -> ${r.funBucket.actionInstruction}")
                appendLine("3. Savings Account:       ${fmtWhole(r.savingsBucket.recommendedTodayBalanceDollars)} -> ${r.savingsBucket.actionInstruction}")
                appendLine("   Immediate Debt-Kill:   ${fmtWhole(r.immediateExtraDebtKillTodayDollars)} -> ${r.immediateDebtKillInstruction}")
                appendLine()
                appendLine("--- GOING-FORWARD BI-WEEKLY PAYCHECK & MONTHLY SPLIT ---")
                appendLine("Bills Account:            ${fmtWhole(r.perPaycheckBillsDollars)}/paycheck (${fmtWhole(r.monthlyBillsTransferDollars)}/mo)")
                appendLine("Fun/Spending Account:     ${fmtWhole(r.perPaycheckFunDollars)}/paycheck (${fmtWhole(r.monthlyFunTransferDollars)}/mo)")
                appendLine("Savings Account:          ${fmtWhole(r.perPaycheckSavingsDollars)}/paycheck (${fmtWhole(r.monthlySavingsTransferDollars)}/mo)")
                appendLine("Extra Debt-Kill Attack:   ${fmtWhole(r.perPaycheckExtraDebtKillDollars)}/paycheck (${fmtWhole(r.monthlyExtraDebtKillDollars)}/mo)")
                if (r.activeDebts.isNotEmpty()) {
                    appendLine("Projected Debt-Free In:   ${r.projectedMonthsToDebtFree} months (saves ${fmtWhole(r.projectedInterestSavedDollars)} interest)")
                    appendLine("Post-Debt Monthly Save:   ${fmtWhole(r.postDebtFreeMonthlySavingsPowerDollars)}/mo into Savings/House!")
                }
            }
            addTextEntry("04_Three_Account_Smart_Budget_And_Debt_Plan.txt", budgetPlanTxt)

            // File 5: Verified Checkbook CSV
            addTextEntry(
                "05_Verified_Checkbook_Ledger.csv",
                input.checkbookCsvContent.ifBlank { "Date,Month,Type,Account,Category,Group,Title,Amount,Source,Note\n" },
            )
        }
        return baos.toByteArray()
    }

    // ========================================================================
    // WAVE 10 FEATURE #4 — ROLLING 7-SNAPSHOT RETENTION PRUNER
    // ========================================================================

    fun pruneRollingSnapshotFiles(
        snapshotDir: File,
        maxRetainedCount: Int = 7,
    ): List<File> {
        if (!snapshotDir.exists() || !snapshotDir.isDirectory) return emptyList()
        val files = snapshotDir.listFiles { f -> f.isFile && f.name.endsWith(".json") }
            ?.sortedByDescending { it.lastModified() }
            ?: emptyList()
        if (files.size > maxRetainedCount) {
            files.drop(maxRetainedCount).forEach { old -> runCatching { old.delete() } }
        }
        return files.take(maxRetainedCount)
    }

    // ========================================================================
    // WAVE 10 FEATURE #6 — CONTEXT-SMART DYNAMIC PIXEL LAUNCHER SHORTCUTS
    // ========================================================================

    fun evaluateContextSmartShortcuts(
        hasActivePaydayBanner: Boolean,
        isHomeownerModeActive: Boolean,
        hasActiveDebts: Boolean,
        hasSavedProperties: Boolean,
    ): List<DynamicPixelShortcutSpec> {
        val list = mutableListOf<DynamicPixelShortcutSpec>()

        // #1 Always put the 3-Account Smart Budget & Debt/Savings Transfer Router first!
        list.add(
            DynamicPixelShortcutSpec(
                shortcutId = "hk_three_account_budget",
                shortLabel = if (hasActiveDebts) "3-Acct Debt Plan" else "3-Acct Transfers",
                longLabel = "3-Account Smart Budget & Transfers",
                deepLinkUri = "com.geist.homekey://tool/THREE_ACCOUNT_SMART_BUDGET",
                rank = 0,
            )
        )

        // #2 Payday Transfer Split if payday just landed, otherwise Quick Log Expense
        if (hasActivePaydayBanner) {
            list.add(
                DynamicPixelShortcutSpec(
                    shortcutId = "hk_payday_split",
                    shortLabel = "Payday Split",
                    longLabel = "Run Payday Transfer Routine",
                    deepLinkUri = "com.geist.homekey://tool/PAYDAY_SPLITTER",
                    rank = 1,
                )
            )
        } else {
            list.add(
                DynamicPixelShortcutSpec(
                    shortcutId = "hk_quick_expense",
                    shortLabel = "Log Spend",
                    longLabel = "Quick Log Checkbook Expense",
                    deepLinkUri = "com.geist.homekey://quick/EXPENSE",
                    rank = 1,
                )
            )
        }

        // #3 Offline "Ask My Checkbook" Analyst
        list.add(
            DynamicPixelShortcutSpec(
                shortcutId = "hk_ask_checkbook",
                shortLabel = "Ask Checkbook",
                longLabel = "Offline Ask My Checkbook Analyst",
                deepLinkUri = "com.geist.homekey://tool/ASK_MY_CHECKBOOK_OFFLINE",
                rank = 2,
            )
        )

        // #4 Mode-Aware 4th Shortcut (Homeowner Equity, Tour Scorecard, or House Deposit)
        when {
            isHomeownerModeActive -> list.add(
                DynamicPixelShortcutSpec(
                    shortcutId = "hk_homeowner_equity",
                    shortLabel = "Home Equity",
                    longLabel = "Live Mortgage Principal & PMI",
                    deepLinkUri = "com.geist.homekey://tab/HOMEOWNER_EQUITY",
                    rank = 3,
                )
            )
            hasSavedProperties -> list.add(
                DynamicPixelShortcutSpec(
                    shortcutId = "hk_tour_scorecard",
                    shortLabel = "Tour Scores",
                    longLabel = "Dual-Buyer House Tour Scorecard",
                    deepLinkUri = "com.geist.homekey://tool/DUAL_BUYER_TOUR_SCORECARD",
                    rank = 3,
                )
            )
            else -> list.add(
                DynamicPixelShortcutSpec(
                    shortcutId = "hk_set_aside",
                    shortLabel = "Log Set-Aside",
                    longLabel = "Log House Savings Transfer",
                    deepLinkUri = "com.geist.homekey://quick/HOUSE_DEPOSIT",
                    rank = 3,
                )
            )
        }

        return list.take(4)
    }

    private fun roundCents(v: Double): Double = (v * 100.0).roundToInt() / 100.0

    private fun roundWholeFive(v: Double): Double = ((v / 5.0).roundToInt() * 5.0)

    private fun fmtWhole(v: Double): String {
        val rounded = v.roundToInt()
        return if (rounded < 0) {
            "-$" + String.format(Locale.US, "%,d", -rounded)
        } else {
            "$" + String.format(Locale.US, "%,d", rounded)
        }
    }
}
