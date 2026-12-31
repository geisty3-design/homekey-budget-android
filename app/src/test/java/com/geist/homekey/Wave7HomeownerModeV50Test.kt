package com.geist.homekey

import com.geist.homekey.data.SeedData
import com.geist.homekey.domain.CapitalImprovementRecord
import com.geist.homekey.domain.ClosedHomeProfile
import com.geist.homekey.domain.ExtraPrincipalEntry
import com.geist.homekey.domain.FlagshipV50Engine
import com.geist.homekey.domain.HomeSystemLifecycleInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class Wave7HomeownerModeV50Test {

    @Test
    fun `homeowner graduation preserves zero artificial data and computes live principal equity and 80-78 PMI drop`() {
        val profile = ClosedHomeProfile(
            propertyAddress = "142 Oakmont Ave, Phoenixville, PA",
            closedDateIso = "2026-01-01",
            closedPurchasePriceDollars = 400_000.0,
            estimatedCurrentValueDollars = 412_000.0,
            initialLoanPrincipalDollars = 360_000.0, // 90% LTV -> active PMI
            closedInterestRatePercent = 6.25,
            loanTermYears = 30,
            closedAnnualPropertyTaxDollars = 5_800.0,
            closedAnnualHomeInsuranceDollars = 1_480.0,
            closedMonthlyHoaDollars = 0.0,
            closedPmiAnnualRatePercent = 0.55,
        )
        val grad = FlagshipV50Engine.evaluateHomeownerGraduation(
            isHomeownerModeActive = true,
            rawClosedProfileJson = FlagshipV50Engine.serializeClosedHomeProfile(profile),
            goal = SeedData.defaultHouseGoal(),
            savedProperties = emptyList(),
        )
        assertTrue(grad.isHomeownerModeActive)
        assertTrue(grad.hasCustomizedClosedLoan)
        assertTrue(grad.effectiveMonthlyPmiDollars > 100.0)

        val extraJson = FlagshipV50Engine.serializeExtraPrincipalLedger(
            listOf(
                ExtraPrincipalEntry(
                    id = "ep1",
                    dateIso = "2026-06-15",
                    amountDollars = 5_000.0,
                    note = "Annual bonus curtailment",
                )
            )
        )
        val equityReport = FlagshipV50Engine.evaluateLiveMortgageEquityAndPmiCountdown(
            profile = profile,
            rawExtraPrincipalJson = extraJson,
            allEligibleTransactions = emptyList(),
            today = LocalDate.of(2026, 12, 30),
        )
        assertEquals(11, equityReport.monthsElapsedSinceClosing)
        assertTrue(equityReport.currentRemainingPrincipalDollars < 355_000.0)
        assertTrue(equityReport.hasActivePmi)
        assertTrue(equityReport.monthsUntil80LtvRequestCancel < equityReport.monthsUntil78LtvAutoCancel)
        assertTrue(equityReport.lifetimeInterestSavedByExtraPrincipalDollars > 10_000.0)
        assertTrue(equityReport.monthsShavedByExtraPrincipal >= 8)
    }

    @Test
    fun `annual escrow shortage and surplus tracker flags PA tax hike shortages and RESPA surpluses`() {
        val shortage = FlagshipV50Engine.evaluateAnnualEscrowShortageSurplusTracker(
            actualAnnualPropertyTaxDollars = 6_600.0,
            actualAnnualInsuranceDollars = 1_800.0, // $8,400/yr = $700/mo required
            currentMonthlyEscrowCollectedDollars = 575.0, // $6,900/yr -> -$1,500 shortage
        )
        assertEquals("SHORTAGE_WARNING", shortage.verdictCode)
        assertEquals(-1_500.0, shortage.annualSurplusOrShortageDollars, 0.01)
        assertEquals(125.0, shortage.projectedShortageSpreadMonthlyDollars, 0.01)
        assertEquals(825.0, shortage.projectedNextYearMonthlyEscrowDollars, 0.01)

        val surplus = FlagshipV50Engine.evaluateAnnualEscrowShortageSurplusTracker(
            actualAnnualPropertyTaxDollars = 5_400.0,
            actualAnnualInsuranceDollars = 1_200.0, // $6,600/yr
            currentMonthlyEscrowCollectedDollars = 620.0, // $7,440/yr -> +$840 surplus
        )
        assertEquals("SURPLUS_REFUND", surplus.verdictCode)
        assertTrue(surplus.annualSurplusOrShortageDollars >= 800.0)
    }

    @Test
    fun `home systems CapEx vault and IRS Section 121 capital improvement vault start empty and compute accurately`() {
        val unsetCapEx = FlagshipV50Engine.evaluateHomeSystemsCapExVault(
            homeValueDollars = 420_000.0,
            availableMaintenanceReserveCashDollars = 2_100.0,
            rawSystemsJson = "{}",
            currentYear = 2026,
        )
        assertEquals(4_200.0, unsetCapEx.recommendedOnePercentAnnualCapExDollars, 0.01)
        assertEquals(0, unsetCapEx.urgentSystemsWithin3YearsCount)
        assertTrue(unsetCapEx.systems.all { it.installYear == null })

        val agingRoofJson = FlagshipV50Engine.serializeHomeSystemsConfig(
            mapOf("ROOF" to HomeSystemLifecycleInput("ROOF", installYear = 2003, customReplacementCostDollars = 14_400.0))
        )
        val urgentCapEx = FlagshipV50Engine.evaluateHomeSystemsCapExVault(
            homeValueDollars = 420_000.0,
            availableMaintenanceReserveCashDollars = 2_100.0,
            rawSystemsJson = agingRoofJson,
            currentYear = 2026,
        )
        assertEquals(1, urgentCapEx.urgentSystemsWithin3YearsCount)

        val profile = ClosedHomeProfile(
            closedPurchasePriceDollars = 400_000.0,
            purchaseClosingBasisCostsDollars = 6_000.0,
        )
        val emptyBasis = FlagshipV50Engine.evaluateCapitalImprovementAndWarrantyVault(
            profile = profile,
            filingStatus = "SINGLE",
            rawImprovementsJson = "[]",
            today = LocalDate.of(2026, 12, 30),
        )
        assertTrue(emptyBasis.records.isEmpty())
        assertEquals(406_000.0, emptyBasis.adjustedIrsCostBasisDollars, 0.01)

        val withUpgrade = FlagshipV50Engine.evaluateCapitalImprovementAndWarrantyVault(
            profile = profile,
            filingStatus = "MARRIED_JOINT",
            rawImprovementsJson = FlagshipV50Engine.serializeCapitalImprovements(
                listOf(
                    CapitalImprovementRecord(
                        id = "u1",
                        title = "High-Efficiency Bosch Heat Pump",
                        category = "HVAC_MECHANICAL",
                        completedDateIso = "2026-10-15",
                        costDollars = 11_500.0,
                        warrantyExpiresDateIso = "2027-01-25",
                    )
                )
            ),
            today = LocalDate.of(2026, 12, 30),
        )
        assertEquals(417_500.0, withUpgrade.adjustedIrsCostBasisDollars, 0.01)
        assertEquals(917_500.0, withUpgrade.taxFreeSalePriceCeilingDollars, 0.01)
        assertEquals(1, withUpgrade.warrantiesExpiringWithin60DaysCount)
    }

    @Test
    fun `itemized Form 1098 + PA SALT tax shield and closed-loan refinance autopilot evaluate real break-even`() {
        val profile = ClosedHomeProfile(
            closedPurchasePriceDollars = 425_000.0,
            initialLoanPrincipalDollars = 360_000.0,
            closedInterestRatePercent = 6.75,
            loanTermYears = 30,
            closedAnnualPropertyTaxDollars = 6_200.0,
        )

        val singleShield = FlagshipV50Engine.evaluateHomeownerItemizedTaxShield(
            profile = profile,
            liveRemainingPrincipalDollars = 356_000.0,
            grossAnnualIncomeDollars = 125_000.0,
            paLocalEitPercent = 1.0,
            filingStatus = "SINGLE",
            marginalFederalBracketPercent = 24.0,
            charitableAnnualDollars = 1_000.0,
            saltCapDollars = 10_000.0,
        )
        assertTrue(singleShield.itemizingWins)
        assertEquals(10_000.0, singleShield.deductibleSaltDollars, 0.01)
        assertTrue(singleShield.annualFederalTaxSavedByHomeownershipDollars > 3_500.0)

        val refiGreen = FlagshipV50Engine.evaluateClosedLoanRefinanceAutopilot(
            profile = profile,
            liveRemainingPrincipalDollars = 355_000.0,
            remainingMonthsOnLoan = 348,
            liveMarket30YrRatePercent = 5.50,
            liveRateDateLabel = "2026-12-30",
            fallbackWatchedRatePercent = 5.50,
            estimatedRefiClosingCostsDollars = 3_600.0,
            targetMin24MoNetSavingsDollars = 1_500.0,
        )
        assertTrue(refiGreen.triggersAutopilotAlert)
        assertEquals("REFI_GREEN_LIGHT", refiGreen.verdictCode)
        assertTrue(refiGreen.breakEvenMonths <= 15)
        assertTrue(refiGreen.net24MonthSavingsDollars > 2_500.0)
    }
}
