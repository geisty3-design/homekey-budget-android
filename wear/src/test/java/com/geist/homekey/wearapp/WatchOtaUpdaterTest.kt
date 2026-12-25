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
}
