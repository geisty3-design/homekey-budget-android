package com.geist.homekey

import com.geist.homekey.data.BudgetTransactionEntity
import com.geist.homekey.data.FinancialAccountEntity
import com.geist.homekey.domain.CheckbookLedgerEntry
import com.geist.homekey.domain.OrganizationSectionEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OrganizationSectionEngineTest {

    @Test
    fun groupAccountsByOrganization_separatesEachInstitution_ordersDiamondFirst_andComputesSubtotals() {
        val accounts = listOf(
            FinancialAccountEntity(
                id = "chase_chk",
                institutionName = "Chase Bank",
                accountName = "Total Checking",
                maskLast4 = "1122",
                accountType = "CHECKING",
                currentBalance = 1_200.0,
                includeInBudgetAndCash = true,
            ),
            FinancialAccountEntity(
                id = "dcu_hysa",
                institutionName = "Diamond Credit Union",
                accountName = "Home Down-Payment HYSA",
                maskLast4 = "8810",
                accountType = "HOUSE_HYSA",
                currentBalance = 18_500.0,
                includeInHouseFund = true,
                includeInBudgetAndCash = true,
            ),
            FinancialAccountEntity(
                id = "dcu_chk",
                institutionName = "  diamond   credit union ",
                accountName = "Free Checking",
                maskLast4 = "4412",
                accountType = "CHECKING",
                currentBalance = 2_350.0,
                includeInBudgetAndCash = true,
            ),
            FinancialAccountEntity(
                id = "cap1_cc",
                institutionName = "Capital One",
                accountName = "Venture Rewards",
                maskLast4 = "9901",
                accountType = "CREDIT_CARD",
                currentBalance = 640.0,
                includeInBudgetAndCash = true,
            ),
        )

        val sections = OrganizationSectionEngine.groupAccountsByOrganization(
            accounts = accounts,
            diamondOnlyMode = true,
        )

        // 3 distinct organizations (Diamond whitespace/case variants merged cleanly)
        assertEquals(3, sections.size)

        // 1. Diamond Credit Union always appears first with Checking sorted ahead of HYSA
        val diamond = sections[0]
        assertTrue(diamond.isDiamondOrganization)
        assertEquals("Diamond Credit Union", diamond.organizationName)
        assertEquals(2, diamond.accounts.size)
        assertEquals("CHECKING", diamond.accounts[0].accountType)
        assertEquals("HOUSE_HYSA", diamond.accounts[1].accountType)
        assertEquals(2, diamond.countedAccountCount)
        assertEquals(20_850.0, diamond.liquidCashSubtotal, 0.01)
        assertEquals(18_500.0, diamond.houseFundCashSubtotal, 0.01)
        assertEquals(0.0, diamond.debtSubtotal, 0.01)

        // 2. Non-Diamond organizations remain in their own separated cards with countedAccountCount = 0 under diamondOnlyMode
        val chase = sections.first { it.organizationName == "Chase Bank" }
        assertFalse(chase.isDiamondOrganization)
        assertEquals(0, chase.countedAccountCount)
        assertEquals(1_200.0, chase.liquidCashSubtotal, 0.01)

        val capOne = sections.first { it.organizationName == "Capital One" }
        assertFalse(capOne.isDiamondOrganization)
        assertEquals(0, capOne.countedAccountCount)
        assertEquals(640.0, capOne.debtSubtotal, 0.01)
        assertEquals(-640.0, capOne.netSubtotal, 0.01)
    }

    @Test
    fun groupCheckbookEntriesByOrganization_mergesStoreNumbers_andSortsBySpendingOutflow() {
        fun entry(id: String, title: String, type: String, cat: String, amt: Double): CheckbookLedgerEntry {
            val tx = BudgetTransactionEntity(
                id = id,
                dateIso = "2026-12-20",
                monthKey = "2026-12",
                type = type,
                categoryId = "cat_any",
                title = title,
                amount = amt,
            )
            return CheckbookLedgerEntry(
                transaction = tx,
                displayTitle = title,
                categoryLabel = cat,
                accountBadge = "Diamond ••4412",
                sourceBadge = "Plaid",
                checkNumber = null,
                signedCheckingDelta = if (type == "INCOME") amt else -amt,
                runningBalanceAfter = 2_000.0,
            )
        }

        val entries = listOf(
            entry("1", "Wawa #814", "EXPENSE", "Auto & Fuel", 42.50),
            entry("2", "PPL Electric", "EXPENSE", "Utilities", 148.00),
            entry("3", "Wawa Store #102", "EXPENSE", "Auto & Fuel", 37.50),
            entry("4", "Employer Direct Deposit", "INCOME", "Income", 2_600.00),
        )

        val orgSections = OrganizationSectionEngine.groupCheckbookEntriesByOrganization(entries)
        assertEquals(3, orgSections.size)

        // Highest money-out organization first: PPL Electric ($148), then Wawa ($80 merged from 2 visits), then Employer Direct Deposit ($0 out, $2,600 in)
        assertEquals("PPL Electric", orgSections[0].organizationName)
        assertEquals(148.00, orgSections[0].totalMoneyOut, 0.01)

        assertEquals("Wawa", orgSections[1].organizationName)
        assertEquals(2, orgSections[1].transactionCount)
        assertEquals(80.00, orgSections[1].totalMoneyOut, 0.01)

        assertEquals("Employer Direct Deposit", orgSections[2].organizationName)
        assertEquals(2_600.00, orgSections[2].totalMoneyIn, 0.01)
    }
}
