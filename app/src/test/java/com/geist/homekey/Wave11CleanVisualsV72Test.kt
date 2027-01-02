package com.geist.homekey

import com.geist.homekey.data.BudgetTransactionEntity
import com.geist.homekey.domain.CleanPhotoDensityMode
import com.geist.homekey.domain.FlagshipV72Engine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class Wave11CleanVisualsV72Test {

    @Test
    fun densityModeAndDreamCover_defaultsToCleanPhotoAccentedAndSupportsUltraMinimal() {
        assertEquals(CleanPhotoDensityMode.PHOTO_ACCENTED, FlagshipV72Engine.parseDensityMode(null))
        assertEquals(CleanPhotoDensityMode.PHOTO_ACCENTED, FlagshipV72Engine.parseDensityMode("PHOTO_ACCENTED"))
        assertEquals(CleanPhotoDensityMode.ULTRA_MINIMAL, FlagshipV72Engine.parseDensityMode("ultra_minimal"))

        assertEquals("preset:modern_home", FlagshipV72Engine.normalizeDreamHomeCover(null))
        assertEquals("preset:modern_home", FlagshipV72Engine.normalizeDreamHomeCover("   "))
        assertEquals("/data/user/0/com.geist.homekey/files/media/cover_123.jpg",
            FlagshipV72Engine.normalizeDreamHomeCover("/data/user/0/com.geist.homekey/files/media/cover_123.jpg"))
    }

    @Test
    fun goalCoverPhotosJson_roundTripsCustomAndDefaultGoalCovers() {
        val initial = FlagshipV72Engine.parseGoalCoverPhotosJson(null)
        assertEquals("preset:modern_home", initial["PA_HOUSE_VAULT"])
        assertEquals("preset:living", initial["THREE_MONTH_RUNWAY"])

        val updated = initial.toMutableMap().apply {
            put("CUSTOM_vacation_2027", "/data/media/obx_beach.jpg")
            put("PA_HOUSE_VAULT", "preset:colonial")
        }
        val serialized = FlagshipV72Engine.serializeGoalCoverPhotosJson(updated)
        val reparsed = FlagshipV72Engine.parseGoalCoverPhotosJson(serialized)

        assertEquals("preset:colonial", reparsed["PA_HOUSE_VAULT"])
        assertEquals("/data/media/obx_beach.jpg", reparsed["CUSTOM_vacation_2027"])
    }

    @Test
    fun savedListingPhotoCarousel_parsesAndPromotesNewlyPickedCoverToLeadSlot() {
        val fallbackList = FlagshipV72Engine.parsePropertyPhotoList("", fallbackPresetIndex = 0)
        assertEquals(listOf("preset:colonial"), fallbackList)

        val withFirst = FlagshipV72Engine.appendPropertyPhoto("", "/files/media/front_yard.jpg")
        val withSecond = FlagshipV72Engine.appendPropertyPhoto(withFirst, "/files/media/kitchen.jpg")
        val rePromoted = FlagshipV72Engine.appendPropertyPhoto(withSecond, "/files/media/front_yard.jpg")

        val parsed = FlagshipV72Engine.parsePropertyPhotoList(rePromoted)
        assertEquals(listOf("/files/media/front_yard.jpg", "/files/media/kitchen.jpg"), parsed)
    }

    @Test
    fun thirtyDayVerifiedCashSparkline_reconstructsExactRealBalancesWithZeroArtificialData() {
        val today = LocalDate.of(2027, 1, 2)

        // Empty unlinked state -> zero artificial data
        val emptyReport = FlagshipV72Engine.buildThirtyDayVerifiedCashSparkline(
            currentLiquidCashDollars = 0.0,
            eligibleTransactions = emptyList(),
            today = today,
        )
        assertFalse(emptyReport.hasVerifiedData)
        assertEquals(30, emptyReport.points.size)
        assertTrue(emptyReport.points.all { it.primaryDollars == 0.0 })

        // Verified Diamond cash today = $12,500 after +$3,200 paycheck 5 days ago and -$400 groceries yesterday
        val txs = listOf(
            BudgetTransactionEntity(
                id = "tx_pay",
                dateIso = today.minusDays(5).toString(),
                monthKey = "2026-12",
                type = "INCOME",
                categoryId = "cat_income",
                title = "Paycheck Direct Deposit",
                amount = 3_200.0,
            ),
            BudgetTransactionEntity(
                id = "tx_groc",
                dateIso = today.minusDays(1).toString(),
                monthKey = "2027-01",
                type = "EXPENSE",
                categoryId = "cat_groceries",
                title = "Wegmans",
                amount = 400.0,
            ),
            BudgetTransactionEntity(
                id = "tx_house_xfer",
                dateIso = today.toString(),
                monthKey = "2027-01",
                type = "HOUSE_DEPOSIT",
                categoryId = "house_fund",
                title = "Transfer to House HYSA",
                amount = 1_000.0,
            ),
        )

        val live = FlagshipV72Engine.buildThirtyDayVerifiedCashSparkline(
            currentLiquidCashDollars = 12_500.0,
            eligibleTransactions = txs,
            today = today,
        )
        assertTrue(live.hasVerifiedData)
        assertEquals(12_500.0, live.points.last().primaryDollars, 0.01)
        // Before +$3,200 and -$400 (net +$2,800), starting 30d cash was $9,700
        assertEquals(9_700.0, live.start30dCashDollars, 0.01)
        assertEquals(2_800.0, live.net30dChangeDollars, 0.01)
    }

    @Test
    fun monthlySpendPaceSparkline_tracksRealCumulativeSpendAgainstLinearBudgetPace() {
        val today = LocalDate.of(2027, 1, 15) // Day 15 of 31 in Jan 2027
        val txs = listOf(
            BudgetTransactionEntity(
                id = "tx_1",
                dateIso = "2027-01-03",
                monthKey = "2027-01",
                type = "EXPENSE",
                categoryId = "cat_groceries",
                title = "Wegmans",
                amount = 220.0,
            ),
            BudgetTransactionEntity(
                id = "tx_2",
                dateIso = "2027-01-10",
                monthKey = "2027-01",
                type = "EXPENSE",
                categoryId = "cat_utilities",
                title = "PECO Electric",
                amount = 180.0,
            ),
        )

        val report = FlagshipV72Engine.buildMonthlySpendPaceSparkline(
            selectedMonthKey = "2027-01",
            monthlyBudgetTargetDollars = 3_100.0, // $100/day linear pace
            monthTransactions = txs,
            today = today,
        )

        assertEquals(31, report.daysInMonth)
        assertEquals(15, report.activeDayOfMonth)
        assertEquals(400.0, report.spentThroughActiveDayDollars, 0.01)
        assertEquals(1_500.0, report.targetPaceThroughActiveDayDollars, 0.01)
        assertTrue(report.isUnderOrOnPace)
        assertEquals(-1_100.0, report.paceDeltaDollars, 0.01)
        assertTrue(report.points[15].isFutureProjected) // Day 16+ marked future
    }

    @Test
    fun brandVisualIdentity_recognizesPaAndNationalMerchantsCleanly() {
        val wawa = FlagshipV72Engine.resolveBrandVisualIdentity("WAWA 8042 READING PA", "cat_transport", "EXPENSE")
        assertTrue(wawa.isRecognizedBrand)
        assertEquals("Wawa", wawa.canonicalBrand)
        assertEquals("WA", wawa.monogram)

        val peco = FlagshipV72Engine.resolveBrandVisualIdentity("PECO ENERGY AUTOPAY", "cat_utilities", "EXPENSE")
        assertTrue(peco.isRecognizedBrand)
        assertEquals("PECO", peco.canonicalBrand)
        assertEquals("PE", peco.monogram)

        val wegmans = FlagshipV72Engine.resolveBrandVisualIdentity("Wegmans #045", "cat_groceries", "EXPENSE")
        assertTrue(wegmans.isRecognizedBrand)
        assertEquals("WG", wegmans.monogram)
    }
}
