package com.geist.homekey.wearapp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WatchOtaUpdaterTest {

    @Test
    fun watchOtaUpdater_selectsOnlyWatchApk_andNeverSelectsPhoneApk() {
        val sampleReleaseJson = """
            {
              "tag_name": "v3.1.2",
              "body": "Pixel Watch 4 built-in OTA auto-updater",
              "assets": [
                {
                  "name": "HomeKeyBudget.apk",
                  "browser_download_url": "https://github.com/geisty3-design/homekey-budget-android/releases/download/v3.1.2/HomeKeyBudget.apk"
                },
                {
                  "name": "HomeKeyBudget-v3.1.2.apk",
                  "browser_download_url": "https://github.com/geisty3-design/homekey-budget-android/releases/download/v3.1.2/HomeKeyBudget-v3.1.2.apk"
                },
                {
                  "name": "Watch-HomeKeyBudget-PixelWatch4-v3.1.2.apk",
                  "browser_download_url": "https://github.com/geisty3-design/homekey-budget-android/releases/download/v3.1.2/Watch-HomeKeyBudget-PixelWatch4-v3.1.2.apk"
                },
                {
                  "name": "Watch-HomeKeyBudget-PixelWatch4.apk",
                  "browser_download_url": "https://github.com/geisty3-design/homekey-budget-android/releases/download/v3.1.2/Watch-HomeKeyBudget-PixelWatch4.apk"
                }
              ]
            }
        """.trimIndent()

        val parsed = WatchOtaUpdater.parseGitHubWatchReleaseJson(
            rawBody = sampleReleaseJson,
            currentVersion = "3.1.1",
        )

        assertEquals("v3.1.2", parsed.tagName)
        assertEquals("3.1.2", parsed.versionClean)
        assertTrue(parsed.isNewer)
        assertTrue(parsed.primaryDownloadUrl.endsWith("Watch-HomeKeyBudget-PixelWatch4.apk"))
        assertFalse(parsed.primaryDownloadUrl.endsWith("/HomeKeyBudget.apk"))

        val upToDate = WatchOtaUpdater.parseGitHubWatchReleaseJson(
            rawBody = sampleReleaseJson,
            currentVersion = "3.1.2",
        )
        assertFalse(upToDate.isNewer)
    }

    @Test
    fun wristPurchaseCheck_flagsHoldBelow250_cautionOverSafeRoom_andSafeWhenHealthy() {
        val unsynced = WatchDiamondSnapshot()
        assertEquals("CAUTION", unsynced.evaluateWristPurchaseCheck(50.0).level)

        val synced = WatchDiamondSnapshot(
            checkingBalance = 1_450.0,
            spendableCash = 400.0,
            monthSafeToSpendLeft = 180.0,
            lowestBalance30d = 460.0,
            lowestBalanceDateLabel = "Jan 4",
            upcomingBillsLines = listOf("PPL Electric · $148 (in 3d)", "Fios · $89 (in 6d)"),
            updatedAtEpochMs = 1_798_000_000_000L,
        )

        // $50 purchase -> 30d low stays $410 (>= $250) and $130 month room left -> SAFE
        val check50 = synced.evaluateWristPurchaseCheck(50.0)
        assertEquals("SAFE", check50.level)

        // $200 purchase -> 30d low stays $260 (>= $250), but exceeds $180 month safe room -> CAUTION
        val check200 = synced.evaluateWristPurchaseCheck(200.0)
        assertEquals("CAUTION", check200.level)

        // $250 purchase -> 30d low drops to $210 (< $250 safety buffer) -> HOLD
        val check250 = synced.evaluateWristPurchaseCheck(250.0)
        assertEquals("HOLD", check250.level)
    }
}

