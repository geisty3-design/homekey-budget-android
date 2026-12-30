package com.geist.homekey

import com.geist.homekey.data.SeedData
import com.geist.homekey.domain.FlagshipV40Engine
import com.geist.homekey.domain.FlagshipV42Engine
import com.geist.homekey.domain.FlagshipV43Engine
import com.geist.homekey.domain.FlagshipV45Engine
import com.geist.homekey.domain.FlagshipV49Engine
import com.geist.homekey.domain.HomeownersInsuranceQuoteInput
import com.geist.homekey.domain.PaTankProrationConfig
import com.geist.homekey.domain.TridAuditInputs
import com.geist.homekey.domain.WalkthroughFlaggedIssue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class Wave5ClosingTableV49Test {

    private val baseGoal = SeedData.defaultHouseGoal()
    private val basePaClosing = FlagshipV40Engine.evaluatePaCountyClosingBreakdown(
        profileKey = "MONTGOMERY_BERKS_STD",
        customBuyerTransferTaxPercent = 1.0,
        homePrice = 400_000.0,
        downPaymentPercent = 20.0,
        annualInterestRatePercent = 6.25,
        goal = baseGoal,
        verifiedDiamondHomeCash = 95_000.0,
    )

    @Test
    fun `TRID auditor starts with zero artificial violations and catches 0-pct and 10-pct fee creep`() {
        val cleanDefault = FlagshipV49Engine.evaluateTridCdVsLeAuditor(
            paClosingReport = basePaClosing,
            scannedLoanEstimate = null,
            rawConfigJson = "{}",
        )
        assertFalse(cleanDefault.hasCustomCdEntered)
        assertEquals("AWAITING_CD", cleanDefault.verdictCode)
        assertEquals(0.0, cleanDefault.mandatoryLenderCureCreditOwedDollars, 0.01)

        // Simulate lender hiking 0%-tolerance fees by $450 and 10%-bucket from $2,000 -> $2,350 (+17.5%, $150 over $2,200 cap)
        val creepJson = FlagshipV49Engine.serializeTridAuditInputs(
            TridAuditInputs(
                hasCustomCdEntered = true,
                leZeroToleranceDollars = 5_500.0,
                cdZeroToleranceDollars = 5_950.0,
                leTenPercentBucketDollars = 2_000.0,
                cdTenPercentBucketDollars = 2_350.0,
                leUnlimitedBucketDollars = 4_000.0,
                cdUnlimitedBucketDollars = 4_100.0,
            )
        )
        val audited = FlagshipV49Engine.evaluateTridCdVsLeAuditor(
            paClosingReport = basePaClosing,
            scannedLoanEstimate = null,
            rawConfigJson = creepJson,
        )
        assertEquals("CURE_REQUIRED", audited.verdictCode)
        assertEquals(450.0, audited.zeroToleranceRow.illegalOverageDollars, 0.01)
        assertEquals(150.0, audited.tenPercentToleranceRow.illegalOverageDollars, 0.01)
        assertEquals(600.0, audited.mandatoryLenderCureCreditOwedDollars, 0.01)
    }

    @Test
    fun `exact closing wire nets down payment, PA closing, tank proration, EMD, seller assist, BRI and TRID cure`() {
        val emd = FlagshipV45Engine.evaluateEarnestMoneyAndWireShield(
            homePrice = 400_000.0,
            emdPercent = 1.5, // $6,000 EMD
            totalCashToCloseNeeded = 95_000.0,
            eligibleAccounts = emptyList(),
            verifiedDiamondHouseCash = 110_000.0,
            checkedWireKeysCsv = "",
        )
        val offer = FlagshipV42Engine.evaluatePaOfferAndAppraisalGap(
            goal = baseGoal.copy(targetHomePrice = 400_000.0, downPaymentPercent = 20.0),
            paClosingReport = basePaClosing,
            verifiedDiamondTotalLiquidCash = 110_000.0,
            requestedSellerAssistPercent = 2.0, // $8,000 assist
            underAskDiscountPercent = 0.0,
            activeInterestRatePercent = 6.25,
        )
        val inspection = FlagshipV43Engine.evaluateInspectionNegotiationBuilder(
            selectedKeysCsv = "PA_RADON_SYSTEM",
            goal = baseGoal.copy(targetHomePrice = 400_000.0, downPaymentPercent = 20.0),
            paClosingReport = basePaClosing,
            existingSellerAssistDollars = offer.effectiveSellerAssistDollars,
            activeInterestRatePercent = 6.25,
        )
        val trid = FlagshipV49Engine.evaluateTridCdVsLeAuditor(
            paClosingReport = basePaClosing,
            scannedLoanEstimate = null,
            rawConfigJson = "{}",
        )
        // 275 gal PA oil tank at 4/8 (half full = 137.5 gal) @ $3.60/gal = $495.00 tank debit
        val tankJson = FlagshipV49Engine.serializePaTankConfig(
            PaTankProrationConfig(
                fuelType = "HEATING_OIL",
                tankCapacityGallons = 275,
                gaugeEighths = 4,
                pricePerGallonDollars = 3.60,
            )
        )
        val tank = FlagshipV49Engine.evaluatePaMovingUtilityAndTank(
            rawTankConfigJson = tankJson,
            defaultHeatingProfile = "HEATING_OIL",
            completedUtilitiesCsv = "",
            rawUtilityNotesJson = "{}",
        )
        assertEquals(495.0, tank.buyerTankReimbursementDollars, 0.01)

        val wire = FlagshipV49Engine.evaluateExactClosingWire(
            paClosingReport = basePaClosing,
            earnestMoneyReport = emd,
            paOfferReport = offer,
            inspectionReport = inspection,
            tridAuditReport = trid,
            tankReport = tank,
            scannedLoanEstimate = null,
            verifiedDiamondLiquidCash = 110_000.0,
            rawOverridesJson = "{}",
        )

        val expectedDebits = basePaClosing.downPaymentDollars + basePaClosing.totalPaClosingCostsAndPrepaids + 495.0
        val expectedCredits = 6_000.0 + offer.effectiveSellerAssistDollars + inspection.effectiveDayOneSellerCreditDollars
        assertEquals(expectedDebits, wire.grossDebitsAtTableDollars, 0.02)
        assertEquals(expectedCredits, wire.totalCreditsAppliedDollars, 0.02)
        assertEquals(expectedDebits - expectedCredits, wire.exactFinalWireDollars, 0.02)
        assertTrue(wire.coveredByVerifiedDiamondCash)
    }

    @Test
    fun `PA contingency shield stays blank when no contract date is set and flags overdue EMD risk when active`() {
        val blank = FlagshipV49Engine.evaluatePaContingencyDeadlines(
            contractExecutionDateIso = "",
            rawOffsetsJson = "{}",
            satisfiedKeysCsv = "",
            today = LocalDate.of(2026, 12, 29),
        )
        assertFalse(blank.hasActiveContract)
        assertEquals("NO_ACTIVE_CONTRACT", blank.emdProtectionStatus)

        // Executed 12 days ago with EMD satisfied (+5d) but 10-day Inspection Completion missed!
        val overdue = FlagshipV49Engine.evaluatePaContingencyDeadlines(
            contractExecutionDateIso = "2026-12-17",
            rawOffsetsJson = "{}",
            satisfiedKeysCsv = "EMD_DELIVERY",
            today = LocalDate.of(2026, 12, 29),
        )
        assertTrue(overdue.hasActiveContract)
        assertEquals("AT_RISK", overdue.emdProtectionStatus)
        assertEquals(1, overdue.overdueAtRiskCount)
    }

    @Test
    fun `HO-3 comparator computes 14-month closing collect, deductible break-even and warns on ACV roof`() {
        val empty = FlagshipV49Engine.evaluateHomeownersInsuranceQuotes(1_500.0, "[]")
        assertTrue(empty.evaluatedQuotes.isEmpty())

        val quotesJson = FlagshipV49Engine.serializeInsuranceQuotes(
            listOf(
                HomeownersInsuranceQuoteInput("q1", "Erie Insurance PA", 1_320.0, 1_000.0, "RCV", true),
                HomeownersInsuranceQuoteInput("q2", "Erie High-Ded", 1_020.0, 2_500.0, "RCV", true),
                HomeownersInsuranceQuoteInput("q3", "Cut-Rate ACV Co", 990.0, 2_500.0, "ACV", false),
            )
        )
        val report = FlagshipV49Engine.evaluateHomeownersInsuranceQuotes(1_500.0, quotesJson)
        assertEquals(3, report.evaluatedQuotes.size)
        // q1: $1,320/yr -> $110/mo -> 14-mo closing collect = $1,540
        val q1 = report.evaluatedQuotes.first { it.input.id == "q1" }
        assertEquals(110.0, q1.monthlyEscrowImpactDollars, 0.01)
        assertEquals(1_540.0, q1.upfront14MoClosingCollectDollars, 0.01)
        // q2 saves $300/yr for $1,500 higher deductible -> 5.0 claim-free break-even years
        val q2 = report.evaluatedQuotes.first { it.input.id == "q2" }
        assertEquals(5.0, q2.breakEvenClaimFreeYearsVsLowDeductible ?: 0.0, 0.01)
        // q3 must NOT win recommended pick due to ACV roof + missing PA water/sewer backup penalties!
        val q3 = report.evaluatedQuotes.first { it.input.id == "q3" }
        assertFalse(q3.isRecommendedPick)
        assertEquals(2, q3.riskWarnings.size)
    }

    @Test
    fun `final walkthrough starts at 0 of 12 verified and totals escrow holdback flags`() {
        val zeroSlate = FlagshipV49Engine.evaluateFinalWalkthroughPunchList("", "[]")
        assertEquals(0, zeroSlate.verifiedCount)
        assertEquals(12, zeroSlate.totalCount)
        assertFalse(zeroSlate.readyToSignAtTable)

        val issuesJson = FlagshipV49Engine.serializeWalkthroughIssues(
            listOf(
                WalkthroughFlaggedIssue("RADON_SYSTEM_ACTIVE", "Manometer flat at 0.0 — fan breaker tripped", 850.0, "content://photo/1")
            )
        )
        val flagged = FlagshipV49Engine.evaluateFinalWalkthroughPunchList("BRI_REPAIRS_DONE,HVAC_HEAT_AC", issuesJson)
        assertEquals(2, flagged.verifiedCount)
        assertEquals(1, flagged.flaggedIssueCount)
        assertEquals(850.0, flagged.totalRequestedEscrowHoldbackDollars, 0.01)
        assertTrue(flagged.shareableWalkthroughSummaryText.contains("[Photo Attached]"))
    }
}
