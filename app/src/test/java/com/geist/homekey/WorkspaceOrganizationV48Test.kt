package com.geist.homekey

import com.geist.homekey.data.SeedData
import com.geist.homekey.ui.AppTab
import com.geist.homekey.ui.WorkspaceMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkspaceOrganizationV48Test {

    @Test
    fun `every AppTab belongs cleanly to Daily Money, Homebuyer, or Homeowner mode`() {
        val dailyTabs = AppTab.entries.filter { it.belongsToMode() == WorkspaceMode.DAILY_MONEY }.toSet()
        val buyerTabs = AppTab.entries.filter { it.belongsToMode() == WorkspaceMode.HOMEBUYER }.toSet()
        val ownerTabs = AppTab.entries.filter { it.belongsToMode() == WorkspaceMode.HOMEOWNER }.toSet()

        assertEquals(
            setOf(
                AppTab.STANDINGS,
                AppTab.CHECKBOOK,
                AppTab.BUDGET,
                AppTab.MONEY_TOOLS,
            ),
            dailyTabs,
        )

        assertEquals(
            setOf(
                AppTab.HOME_FUND,
                AppTab.PRE_APPROVAL,
                AppTab.HOUSE_HUNT,
                AppTab.MORTGAGE,
                AppTab.BUYER_TOOLS,
                AppTab.SIMULATOR,
            ),
            buyerTabs,
        )

        assertEquals(
            setOf(
                AppTab.HOMEOWNER_EQUITY,
                AppTab.HOMEOWNER_ESCROW_TAX,
                AppTab.HOMEOWNER_CAPEX_VAULT,
                AppTab.HOMEOWNER_TOOLS,
            ),
            ownerTabs,
        )

        assertTrue("Modes must partition all AppTab values cleanly", dailyTabs.intersect(buyerTabs).isEmpty())
        assertTrue("Modes must partition all AppTab values cleanly", dailyTabs.intersect(ownerTabs).isEmpty())
        assertTrue("Modes must partition all AppTab values cleanly", buyerTabs.intersect(ownerTabs).isEmpty())
        assertEquals(AppTab.entries.size, dailyTabs.size + buyerTabs.size + ownerTabs.size)
    }

    @Test
    fun `default seed settings start cleanly in DAILY_MONEY mode`() {
        val settingsMap = SeedData.defaultSettings().associate { it.key to it.value }
        assertEquals("DAILY_MONEY", settingsMap["activeWorkspaceMode"])
        assertEquals("true", settingsMap["diamondOnlyMode"])
    }
}
