package com.geist.homekey

import com.geist.homekey.data.BudgetTransactionEntity
import com.geist.homekey.data.SavedPropertyEntity
import com.geist.homekey.data.SeedData
import com.geist.homekey.domain.DualBuyerPropertyScorePair
import com.geist.homekey.domain.FamilyGiftRecord
import com.geist.homekey.domain.FlagshipV51Engine
import com.geist.homekey.domain.SingleBuyerPropertyRating
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Wave8PartnerToursVaultV51Test {

    @Test
    fun `equitable household split compares 50-50 vs net-income proportional while confirming Diamond-Only isolation`() {
        val report = FlagshipV51Engine.evaluateEquitableHouseholdSplit(
            buyerANickname = "Alex",
            buyerBNickname = "Sam",
            buyerAMonthlyNetIncomeDollars = 6_000.0,
            buyerBMonthlyNetIncomeDollars = 4_000.0, // 60% / 40%
            monthlyHousingPitiHoaDollars = 2_550.0,
            monthlySharedUtilitiesAndBillsDollars = 450.0, // $3,000 total shared
            selectedModeKey = "PROPORTIONAL",
            customBuyerAPercent = 55.0,
            diamondOnlyModeEnabled = true,
        )
        assertTrue(report.diamondVaultIsolationConfirmed)
        val prop = report.options.first { it.modeKey == "PROPORTIONAL" }
        val equal = report.options.first { it.modeKey == "FIFTY_FIFTY" }
        assertEquals(60.0, prop.buyerASharePercent, 0.01)
        assertEquals(1_800.0, prop.buyerAMonthlyDollars, 0.01)
        assertEquals(1_200.0, prop.buyerBMonthlyDollars, 0.01)
        assertEquals(1_500.0, equal.buyerAMonthlyDollars, 0.01)
        assertEquals(300.0, report.proportionalSavingsForLowerEarnerMonthlyDollars, 0.01)
    }

    @Test
    fun `dual-buyer house-tour scorecard highlights unanimous top picks and vetoes deal-breakers`() {
        val homes = listOf(
            SavedPropertyEntity(id = "h1", address = "101 Maple Dr, Royersford, PA", askingPrice = 415_000.0),
            SavedPropertyEntity(id = "h2", address = "202 Floodplain Rd, Pottstown, PA", askingPrice = 385_000.0),
        )
        val ratingsJson = FlagshipV51Engine.serializeDualBuyerRatings(
            mapOf(
                "h1" to DualBuyerPropertyScorePair(
                    propertyId = "h1",
                    buyerA = SingleBuyerPropertyRating(5, 4, 5, 4, 5),
                    buyerB = SingleBuyerPropertyRating(5, 5, 4, 4, 5),
                ),
                "h2" to DualBuyerPropertyScorePair(
                    propertyId = "h2",
                    buyerA = SingleBuyerPropertyRating(4, 4, 4, 4, 4),
                    buyerB = SingleBuyerPropertyRating(3, 2, 3, 3, 2, hasDealBreaker = true, note = "Active creek flood zone"),
                ),
            )
        )
        val report = FlagshipV51Engine.evaluateDualBuyerTourScorecards(
            savedProperties = homes,
            rawRatingsJson = ratingsJson,
            buyerANickname = "Alex",
            buyerBNickname = "Sam",
        )
        assertEquals(2, report.ratedCount)
        assertEquals("101 Maple Dr, Royersford, PA", report.topMutualPickAddress)
        assertEquals("UNANIMOUS_FAVORITE", report.rows.first().alignmentCode)
        assertEquals("DEAL_BREAKER_VETO", report.rows.last().alignmentCode)
    }

    @Test
    fun `AES-256-GCM PBKDF2 homekey snapshot encrypts round-trip and rejects wrong password`() {
        val plaintext = """{"schema":"homekey-shortlist-v1","buyerANickname":"Alex","savedProperties":[{"id":"p1","address":"101 Maple Dr"}]}"""
        val encrypted = FlagshipV51Engine.encryptHomeKeyPayload(plaintext, "DiamondKey2026!")
        assertTrue(encrypted.startsWith("HOMEKEY_AES256GCM_V1:"))
        assertFalse(encrypted.contains("101 Maple Dr"))

        val decrypted = FlagshipV51Engine.decryptHomeKeyPayload(encrypted, "DiamondKey2026!")
        assertTrue(decrypted.isSuccess)
        assertEquals(plaintext, decrypted.getOrThrow())

        val wrongPw = FlagshipV51Engine.decryptHomeKeyPayload(encrypted, "WrongPassword99")
        assertTrue(wrongPw.isFailure)
    }

    @Test
    fun `family gift tracker enforces FHA donor statement rule and privacy milestone cards expose zero dollar balances`() {
        val emptyGift = FlagshipV51Engine.evaluateFamilyGiftTracker("[]")
        assertTrue(emptyGift.rows.isEmpty())
        assertEquals(0.0, emptyGift.totalPledgedDollars, 0.01)

        val giftsJson = FlagshipV51Engine.serializeFamilyGifts(
            listOf(
                FamilyGiftRecord(
                    id = "g1",
                    donorName = "Mom & Dad",
                    relationship = "Parent",
                    pledgedDollars = 10_000.0,
                    transferredDollars = 10_000.0,
                    loanRuleType = "FHA_PHFA",
                    giftLetterSigned = true,
                    donorBankStatementVerified = false, // Missing FHA donor bank statement!
                    wireOrCheckReceiptSaved = true,
                ),
                FamilyGiftRecord(
                    id = "g2",
                    donorName = "Grandma",
                    relationship = "Grandparent",
                    pledgedDollars = 5_000.0,
                    transferredDollars = 5_000.0,
                    loanRuleType = "CONVENTIONAL",
                    giftLetterSigned = true,
                    donorBankStatementVerified = false, // Not required on Conventional
                    wireOrCheckReceiptSaved = true,
                ),
            )
        )
        val giftReport = FlagshipV51Engine.evaluateFamilyGiftTracker(giftsJson)
        assertEquals(15_000.0, giftReport.totalPledgedDollars, 0.01)
        assertEquals(5_000.0, giftReport.underwritingReadyDollars, 0.01)
        assertEquals(1, giftReport.pendingPaperworkCount)

        // Monthly guided check-in + privacy-safe milestone cards
        val txs = listOf(
            BudgetTransactionEntity(id = "i1", dateIso = "2026-12-05", monthKey = "2026-12", type = "INCOME", categoryId = "income", title = "Paycheck", amount = 5_000.0),
            BudgetTransactionEntity(id = "e1", dateIso = "2026-12-10", monthKey = "2026-12", type = "EXPENSE", categoryId = "cat_dining", title = "Dinner", amount = 620.0),
        )
        val checkIn = FlagshipV51Engine.evaluateMonthlyGuidedCheckIn(
            selectedMonthKey = "2026-12",
            monthTransactions = txs,
            allEligibleTransactions = txs,
            categories = SeedData.defaultCategories(),
            houseDeposits = emptyList(),
            completedCheckInsCsv = "2026-12",
        )
        assertTrue(checkIn.isCompletedForMonth)
        assertTrue(checkIn.topDriftDeltaDollars > 100.0)

        val milestones = FlagshipV51Engine.evaluatePrivacySafeMilestones(
            verifiedHouseSavedDollars = 54_321.0,
            totalCashToCloseTargetDollars = 100_000.0,
            earnestMoneyTargetDollars = 6_000.0,
            currentNoSpendStreakDays = 7,
            goalName = "Phoenixville Home",
        )
        assertEquals(54, milestones.overallProgressPercent)
        assertTrue(milestones.earnestMoneyUnlocked)
        // Must NEVER expose actual dollar figure "54,321" or "100,000" in shareable text!
        assertFalse(milestones.latestUnlockedShareText.contains("54,321"))
        assertFalse(milestones.latestUnlockedShareText.contains("100,000"))
        assertTrue(milestones.latestUnlockedShareText.contains("54%"))
    }
}
