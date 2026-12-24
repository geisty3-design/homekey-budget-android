package com.geist.homekey.domain

import com.geist.homekey.data.BudgetCategoryEntity
import com.geist.homekey.data.BudgetTransactionEntity
import com.geist.homekey.data.FinancialAccountEntity
import java.util.Locale

data class CheckbookLedgerEntry(
    val transaction: BudgetTransactionEntity,
    val displayTitle: String,
    val categoryLabel: String,
    val accountBadge: String,
    val sourceBadge: String,
    val checkNumber: String?,
    val signedCheckingDelta: Double,
    val runningBalanceAfter: Double,
)

data class SpendingDestinationSlice(
    val key: String,
    val label: String,
    val amount: Double,
    val shareFraction: Float,
    val sharePercent: Int,
    val transactionCount: Int,
)

data class CheckbookRegisterReport(
    val currentCheckingBalance: Double,
    val hasLinkedCheckingBalance: Boolean,
    val monthMoneyIn: Double,
    val monthMoneyOut: Double,
    val monthSetAsideForHome: Double,
    val monthNetChange: Double,
    val topCategories: List<SpendingDestinationSlice>,
    val topMerchants: List<SpendingDestinationSlice>,
    val entries: List<CheckbookLedgerEntry>,
)

object CheckbookAndCashFlowEngine {

    private val checkNumRegex = Regex("""(?:check\s*#?|#)\s*(\d{2,6})""", RegexOption.IGNORE_CASE)

    fun buildRegisterReport(
        monthTransactions: List<BudgetTransactionEntity>,
        allEligibleTransactions: List<BudgetTransactionEntity>,
        eligibleAccounts: List<FinancialAccountEntity>,
        categories: List<BudgetCategoryEntity>,
        merchantRules: List<MerchantCleanupRule> = emptyList(),
    ): CheckbookRegisterReport {
        val catMap = categories.associateBy { it.id }
        val acctMap = eligibleAccounts.associateBy { it.id }

        val checkingAccounts = eligibleAccounts.filter { it.accountType == "CHECKING" }
        val hasChecking = checkingAccounts.isNotEmpty()
        val liveCheckingBalance = checkingAccounts.sumOf { it.currentBalance }

        // Sort all eligible transactions newest -> oldest so we can anchor running balance cleanly
        val sortedAllDesc = allEligibleTransactions.sortedWith(
            compareByDescending<BudgetTransactionEntity> { it.dateIso }
                .thenByDescending { it.updatedAt }
                .thenByDescending { it.id }
        )

        // Compute running balance after each transaction across the full ledger
        val runningByTxId = HashMap<String, Double>(sortedAllDesc.size)
        if (hasChecking) {
            var cursorBalance = liveCheckingBalance
            for (tx in sortedAllDesc) {
                runningByTxId[tx.id] = cursorBalance
                val delta = checkingDeltaFor(tx, acctMap[tx.accountId])
                cursorBalance -= delta
            }
        } else {
            val asc = sortedAllDesc.asReversed()
            var cursorBalance = 0.0
            for (tx in asc) {
                cursorBalance += checkingDeltaFor(tx, acctMap[tx.accountId])
                runningByTxId[tx.id] = cursorBalance
            }
        }

        val sortedMonthDesc = monthTransactions.sortedWith(
            compareByDescending<BudgetTransactionEntity> { it.dateIso }
                .thenByDescending { it.updatedAt }
                .thenByDescending { it.id }
        )

        var moneyIn = 0.0
        var moneyOut = 0.0
        var setAside = 0.0

        val entries = sortedMonthDesc.map { tx ->
            when (tx.type) {
                "INCOME" -> moneyIn += tx.amount
                "HOUSE_DEPOSIT" -> setAside += tx.amount
                else -> moneyOut += tx.amount
            }
            val (cleanTitle, cleanCatId) = HomeKeyPowerPlusEngine.applyMerchantRules(
                rawTitle = tx.title.ifBlank { tx.merchantRaw },
                fallbackCategoryId = tx.categoryId,
                rules = merchantRules,
            )
            val catLabel = when (tx.type) {
                "INCOME" -> "Income"
                "HOUSE_DEPOSIT" -> "Home Savings"
                else -> catMap[cleanCatId]?.name ?: "Spending"
            }
            val acct = acctMap[tx.accountId]
            val acctBadge = when {
                acct != null && acct.maskLast4.isNotBlank() -> "${acct.accountName.take(14)} ••${acct.maskLast4}"
                acct != null -> acct.accountName.take(18)
                else -> ""
            }
            val checkMatch = checkNumRegex.find("${tx.title} ${tx.note}")?.groupValues?.getOrNull(1)
            val sourceBadge = when {
                checkMatch != null -> "Check #$checkMatch"
                tx.sourceChannel == "PLAID_SYNC" -> "Synced"
                tx.sourceChannel == "PIXEL_NOTIFICATION" -> "Wallet"
                tx.sourceChannel == "GMAIL_RECEIPT" -> "Receipt"
                tx.sourceChannel == "CSV_IMPORT" || tx.sourceChannel == "OFX_IMPORT" -> "Imported"
                else -> "Manual"
            }
            val delta = checkingDeltaFor(tx, acct)
            CheckbookLedgerEntry(
                transaction = tx,
                displayTitle = cleanTitle.ifBlank { catLabel },
                categoryLabel = catLabel,
                accountBadge = acctBadge,
                sourceBadge = sourceBadge,
                checkNumber = checkMatch,
                signedCheckingDelta = delta,
                runningBalanceAfter = runningByTxId[tx.id] ?: liveCheckingBalance,
            )
        }

        // Build "Where Your Money Goes" slices from monthly expenses
        val expenseEntries = entries.filter { it.transaction.type == "EXPENSE" && it.transaction.amount > 0.0 }
        val totalExpense = expenseEntries.sumOf { it.transaction.amount }.coerceAtLeast(0.01)

        val topCategories = if (expenseEntries.isEmpty()) {
            emptyList()
        } else {
            expenseEntries
                .groupBy { it.categoryLabel }
                .map { (catName, list) ->
                    val sum = list.sumOf { it.transaction.amount }
                    val frac = (sum / totalExpense).toFloat().coerceIn(0f, 1f)
                    SpendingDestinationSlice(
                        key = catName,
                        label = catName,
                        amount = sum,
                        shareFraction = frac,
                        sharePercent = ((sum / totalExpense) * 100.0).toInt().coerceIn(0, 100),
                        transactionCount = list.size,
                    )
                }
                .sortedByDescending { it.amount }
                .take(6)
        }

        val topMerchants = if (expenseEntries.isEmpty()) {
            emptyList()
        } else {
            expenseEntries
                .groupBy { normalizePlaceLabel(it.displayTitle) }
                .map { (place, list) ->
                    val sum = list.sumOf { it.transaction.amount }
                    val frac = (sum / totalExpense).toFloat().coerceIn(0f, 1f)
                    SpendingDestinationSlice(
                        key = place,
                        label = list.first().displayTitle,
                        amount = sum,
                        shareFraction = frac,
                        sharePercent = ((sum / totalExpense) * 100.0).toInt().coerceIn(0, 100),
                        transactionCount = list.size,
                    )
                }
                .sortedByDescending { it.amount }
                .take(6)
        }

        return CheckbookRegisterReport(
            currentCheckingBalance = if (hasChecking) liveCheckingBalance else (runningByTxId[sortedAllDesc.firstOrNull()?.id] ?: 0.0),
            hasLinkedCheckingBalance = hasChecking,
            monthMoneyIn = moneyIn,
            monthMoneyOut = moneyOut,
            monthSetAsideForHome = setAside,
            monthNetChange = moneyIn - moneyOut - setAside,
            topCategories = topCategories,
            topMerchants = topMerchants,
            entries = entries,
        )
    }

    private fun checkingDeltaFor(tx: BudgetTransactionEntity, account: FinancialAccountEntity?): Double {
        return when (tx.type) {
            "INCOME" -> tx.amount
            "HOUSE_DEPOSIT" -> -tx.amount // Moving money out of checking into Home Savings
            else -> {
                // Credit card purchase doesn't reduce checking until paid, unless no checking exists;
                // still show signed -amount in register for clarity, only keep checking math accurate
                if (account != null && account.accountType == "CREDIT_CARD") -tx.amount else -tx.amount
            }
        }
    }

    private fun normalizePlaceLabel(title: String): String {
        val norm = HomeKeyPowerPlusEngine.normalizeMerchantKey(title)
        return norm.ifBlank { title.trim().lowercase(Locale.US) }
    }
}
