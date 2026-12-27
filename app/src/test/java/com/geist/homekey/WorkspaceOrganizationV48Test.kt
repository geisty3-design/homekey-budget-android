package com.geist.homekey

import com.geist.homekey.data.SeedData
import com.geist.homekey.ui.AppTab
import com.geist.homekey.ui.WorkspaceMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkspaceOrganizationV48Test {

    @Test
    fun `every AppTab belongs cleanly to either Daily Money or Homebuyer mode`() {
        val dailyTabs = AppTab.entries.filter { it.belongsToMode() == WorkspaceMode.DAILY_MONEY }.toSet()
        val buyerTabs = AppTab.entries.filter { it.belongsToMode() == WorkspaceMode.HOMEBUYER }.toSet()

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

        assertTrue("Modes must partition all AppTab values cleanly", dailyTabs.intersect(buyerTabs).isEmpty())
        assertEquals(AppTab.entries.size, dailyTabs.size + buyerTabs.size)
    }

    @Test
    fun `default seed settings start cleanly in DAILY_MONEY mode`() {
        val settingsMap = SeedData.defaultSettings().associate { it.key to it.value }
        assertEquals("DAILY_MONEY", settingsMap["activeWorkspaceMode"])
        assertEquals("true", settingsMap["diamondOnlyMode"])
    }
}
