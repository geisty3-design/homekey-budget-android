package com.geist.homekey.domain

import com.geist.homekey.data.FinancialAccountEntity
import java.util.Locale
import kotlin.math.roundToLong

data class FinancialOrganizationSection(
    val organizationKey: String,
    val organizationName: String,
    val isDiamondOrganization: Boolean,
    val accounts: List<FinancialAccountEntity>,
    val countedAccountCount: Int,
    val liquidCashSubtotal: Double,
    val houseFundCashSubtotal: Double,
    val debtSubtotal: Double,
    val netSubtotal: Double,
)

data class CheckbookOrganizationSection(
    val organizationKey: String,
    val organizationName: String,
    val categoryLabel: String,
    val entries: List<CheckbookLedgerEntry>,
    val transactionCount: Int,
    val totalMoneyOut: Double,
    val totalMoneyIn: Double,
    val totalHomeSetAside: Double,
)

object OrganizationSectionEngine {

    /**
     * Groups linked financial accounts so each bank / credit union / financial organization
     * renders in its own clean, self-contained section card with institution subtotals.
     * Diamond organizations always appear first.
     */
    fun groupAccountsByOrganization(
        accounts: List<FinancialAccountEntity>,
        diamondOnlyMode: Boolean,
    ): List<FinancialOrganizationSection> {
        if (accounts.isEmpty()) return emptyList()

        val grouped = LinkedHashMap<String, MutableList<FinancialAccountEntity>>()
        for (acct in accounts) {
            val cleanName = acct.institutionName.trim().ifBlank { "Unassigned Institution" }
            val normKey = cleanName.lowercase(Locale.US).replace(Regex("""\s+"""), " ")
            grouped.getOrPut(normKey) { mutableListOf() }.add(acct)
        }

        val sections = grouped.map { (normKey, orgAccounts) ->
            val cleanedNames = orgAccounts
                .map { it.institutionName.trim().replace(Regex("""\s+"""), " ") }
                .filter { it.isNotBlank() }
            val displayName = cleanedNames.firstOrNull { it.any(Char::isUpperCase) }
                ?: cleanedNames.firstOrNull()
                ?: "Unassigned Institution"

            val isDiamondOrg = orgAccounts.any { it.isDiamondAccount() } ||
                displayName.contains("diamond", ignoreCase = true)

            var countedCount = 0
            var liquidCash = 0.0
            var houseCash = 0.0
            var debt = 0.0

            // Sort accounts inside each organization: Checking -> House HYSA -> Savings -> Credit/Loan
            val sortedAccounts = orgAccounts.sortedBy { acctTypeSortRank(it.accountType) }

            for (acct in sortedAccounts) {
                val eligible = HomeBuyerPowerTools.isAccountEligibleForMoney(acct, diamondOnlyMode)
                if (eligible) countedCount++

                val isDebt = acct.accountType == "CREDIT_CARD" || acct.accountType == "LOAN"
                if (isDebt) {
                    debt += acct.currentBalance.coerceAtLeast(0.0)
                } else {
                    liquidCash += acct.currentBalance
                    if (acct.accountType == "HOUSE_HYSA" || acct.includeInHouseFund) {
                        houseCash += acct.currentBalance.coerceAtLeast(0.0)
                    }
                }
            }

            FinancialOrganizationSection(
                organizationKey = normKey,
                organizationName = displayName,
                isDiamondOrganization = isDiamondOrg,
                accounts = sortedAccounts,
                countedAccountCount = countedCount,
                liquidCashSubtotal = roundToCents(liquidCash),
                houseFundCashSubtotal = roundToCents(houseCash),
                debtSubtotal = roundToCents(debt),
                netSubtotal = roundToCents(liquidCash - debt),
            )
        }

        return sections.sortedWith(
            compareByDescending<FinancialOrganizationSection> { it.isDiamondOrganization }
                .thenByDescending { it.countedAccountCount > 0 }
                .thenByDescending { it.liquidCashSubtotal }
                .thenBy { it.organizationName.lowercase(Locale.US) }
        )
    }

    /**
     * Separates monthly checkbook entries so each merchant / biller / organization
     * gets its own dedicated section with subtotals and expandable transactions.
     */
    fun groupCheckbookEntriesByOrganization(
        entries: List<CheckbookLedgerEntry>,
    ): List<CheckbookOrganizationSection> {
        if (entries.isEmpty()) return emptyList()

        val grouped = LinkedHashMap<String, MutableList<CheckbookLedgerEntry>>()
        for (entry in entries) {
            val cleanOrg = normalizeOrganizationDisplayName(entry.displayTitle)
            val key = cleanOrg.lowercase(Locale.US)
            grouped.getOrPut(key) { mutableListOf() }.add(entry)
        }

        return grouped.map { (key, list) ->
            val displayName = normalizeOrganizationDisplayName(list.first().displayTitle)
            val primaryCategory = list
                .groupingBy { it.categoryLabel }
                .eachCount()
                .maxByOrNull { it.value }
                ?.key
                ?: "General"

            val outTotal = list
                .filter { it.transaction.type == "EXPENSE" }
                .sumOf { it.transaction.amount }
            val inTotal = list
                .filter { it.transaction.type == "INCOME" }
                .sumOf { it.transaction.amount }
            val homeTotal = list
                .filter { it.transaction.type == "HOUSE_DEPOSIT" }
                .sumOf { it.transaction.amount }

            CheckbookOrganizationSection(
                organizationKey = key,
                organizationName = displayName,
                categoryLabel = primaryCategory,
                entries = list,
                transactionCount = list.size,
                totalMoneyOut = roundToCents(outTotal),
                totalMoneyIn = roundToCents(inTotal),
                totalHomeSetAside = roundToCents(homeTotal),
            )
        }.sortedWith(
            compareByDescending<CheckbookOrganizationSection> { it.totalMoneyOut }
                .thenByDescending { it.totalHomeSetAside }
                .thenByDescending { it.totalMoneyIn }
                .thenBy { it.organizationName.lowercase(Locale.US) }
        )
    }

    private fun normalizeOrganizationDisplayName(rawTitle: String): String {
        val trimmed = rawTitle.trim()
        if (trimmed.isBlank()) return "Other Activity"
        // Strip trailing store numbers like "#1234" or "- #88" so multiple visits to the same organization group together
        val stripped = trimmed
            .replace(Regex("""\s+(?:#|store\s*#?)\s*\d+.*$""", RegexOption.IGNORE_CASE), "")
            .trim()
        return stripped.ifBlank { trimmed }
    }

    private fun acctTypeSortRank(type: String): Int = when (type) {
        "CHECKING" -> 0
        "HOUSE_HYSA" -> 1
        "EMERGENCY_SAVINGS" -> 2
        "SAVINGS" -> 3
        "CREDIT_CARD" -> 4
        "LOAN" -> 5
        else -> 6
    }

    private fun roundToCents(v: Double): Double = (v * 100.0).roundToLong() / 100.0
}
