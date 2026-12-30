package com.geist.homekey.domain

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.roundToLong

// ============================================================================
// WAVE 5 (v4.9.0) — CLOSING-TABLE AUDIT, WIRE MATH & CONTINGENCY DEADLINES
// Zero Artificial Data · Pure Deterministic PA Closing & Federal TRID Math
// ============================================================================

// 1. 3-Day Closing Disclosure (CD) vs. Loan Estimate (LE) TRID Fee-Creep Auditor
data class TridAuditInputs(
    val hasCustomCdEntered: Boolean = false,
    val leZeroToleranceDollars: Double = 0.0,
    val cdZeroToleranceDollars: Double = 0.0,
    val leTenPercentBucketDollars: Double = 0.0,
    val cdTenPercentBucketDollars: Double = 0.0,
    val leUnlimitedBucketDollars: Double = 0.0,
    val cdUnlimitedBucketDollars: Double = 0.0,
    val validChangedCircumstanceDollars: Double = 0.0,
)

data class TridBucketAuditRow(
    val bucketKey: String,
    val title: String,
    val legalRuleLabel: String,
    val loanEstimateDollars: Double,
    val closingDisclosureDollars: Double,
    val maxLegalAllowedDollars: Double?,
    val deltaDollars: Double,
    val illegalOverageDollars: Double,
    val isCompliant: Boolean,
)

data class TridCdVsLeAuditReport(
    val hasCustomCdEntered: Boolean,
    val validChangedCircumstanceDollars: Double,
    val zeroToleranceRow: TridBucketAuditRow,
    val tenPercentToleranceRow: TridBucketAuditRow,
    val unlimitedMarketRow: TridBucketAuditRow,
    val tenPercentBucketGrowthPct: Double,
    val totalLeClosingFeesDollars: Double,
    val totalCdClosingFeesDollars: Double,
    val mandatoryLenderCureCreditOwedDollars: Double,
    val verdictCode: String, // "AWAITING_CD", "TRID_COMPLIANT", "MARKET_JUMP_REVIEW", "CURE_REQUIRED"
    val verdictBadgeLabel: String,
    val verdictHeadline: String,
)

// 2. Exact-to-the-Penny Closing Wire Calculator
data class ClosingWireOverrideInputs(
    val includeEmdCredit: Boolean = true,
    val includeTankProrationDebit: Boolean = true,
    val overrideClosingCostsDollars: Double? = null,
    val overrideEmdCreditDollars: Double? = null,
    val overrideSellerAssistDollars: Double? = null,
    val overrideInspectionCreditDollars: Double? = null,
    val overrideLenderCreditDollars: Double? = null,
)

data class ClosingWireLedgerLine(
    val label: String,
    val amountDollars: Double,
    val isCredit: Boolean,
    val sourceNote: String,
)

data class ExactClosingWireReport(
    val downPaymentDollars: Double,
    val paClosingAndPrepaidsDollars: Double,
    val paTankProrationDebitDollars: Double,
    val emdCreditDollars: Double,
    val paSellerAssistCreditDollars: Double,
    val paInspectionBriCreditDollars: Double,
    val lenderAndTridCureCreditsDollars: Double,
    val grossDebitsAtTableDollars: Double,
    val totalCreditsAppliedDollars: Double,
    val exactFinalWireDollars: Double,
    val verifiedDiamondLiquidCashDollars: Double,
    val verifiedDiamondCheckingDollars: Double,
    val coveredByVerifiedDiamondCash: Boolean,
    val internalHysaToCheckingStagingDollars: Double,
    val postWireDiamondCashRemainingDollars: Double,
    val threeMonthEmergencyReserveTargetDollars: Double,
    val preservesThreeMonthEmergencyReserve: Boolean,
    val includeEmdCredit: Boolean,
    val includeTankProrationDebit: Boolean,
    val lines: List<ClosingWireLedgerLine>,
    val statusHeadline: String,
)

// 3. PA Agreement of Sale (PAR Form ASR) Contingency Deadline Shield
data class PaContractDayOffsets(
    val emdDueDays: Int = 5,
    val inspectionWindowDays: Int = 10,
    val briReplyCutoffDays: Int = 15,
    val mortgageCommitmentDays: Int = 30,
    val settlementDays: Int = 45,
)

data class PaContingencyDeadlineItem(
    val key: String,
    val title: String,
    val parClauseNote: String,
    val dayOffsetFromExecution: Int,
    val deadlineDateIso: String,
    val daysRemaining: Long?,
    val isSatisfied: Boolean,
    val statusCode: String, // "TEMPLATE", "SATISFIED", "OVERDUE_EMD_RISK", "DUE_WITHIN_72H", "ON_TRACK"
    val statusBadge: String,
)

data class PaContingencyShieldReport(
    val hasActiveContract: Boolean,
    val contractExecutionDateIso: String,
    val offsets: PaContractDayOffsets,
    val items: List<PaContingencyDeadlineItem>,
    val satisfiedCount: Int,
    val overdueAtRiskCount: Int,
    val dueWithin72hCount: Int,
    val nextUpcomingTitle: String?,
    val nextUpcomingDaysRemaining: Long?,
    val emdProtectionStatus: String, // "NO_ACTIVE_CONTRACT", "AT_RISK", "URGENT_72H", "PROTECTED"
    val statusHeadline: String,
)

// 4. Homeowners Insurance (HO-3) Quote & Deductible vs. Escrow Comparator
data class HomeownersInsuranceQuoteInput(
    val id: String,
    val carrierName: String,
    val annualPremiumDollars: Double,
    val deductibleDollars: Double,
    val roofCoverageType: String = "RCV", // "RCV" or "ACV"
    val includesWaterSewerBackupRider: Boolean = true,
)

data class EvaluatedInsuranceQuoteRow(
    val input: HomeownersInsuranceQuoteInput,
    val monthlyEscrowImpactDollars: Double,
    val upfront14MoClosingCollectDollars: Double,
    val annualDeltaVsGoalBaselineDollars: Double,
    val breakEvenClaimFreeYearsVsLowDeductible: Double?,
    val riskWarnings: List<String>,
    val isRecommendedPick: Boolean,
)

data class HomeownersInsuranceComparatorReport(
    val baselineGoalAnnualPremiumDollars: Double,
    val baselineMonthlyEscrowDollars: Double,
    val baselineUpfront14MoClosingDollars: Double,
    val evaluatedQuotes: List<EvaluatedInsuranceQuoteRow>,
    val recommendedQuoteId: String?,
    val bestAnnualSavingsVsBaselineDollars: Double,
    val statusHeadline: String,
)

// 5. Final Walkthrough (24-Hour Pre-Closing) Room-by-Room Punch-List & Photo Report
data class WalkthroughFlaggedIssue(
    val itemKey: String,
    val defectNote: String,
    val requestedEscrowHoldbackDollars: Double,
    val photoUri: String = "",
)

data class WalkthroughChecklistItemRow(
    val key: String,
    val sectionGroup: String,
    val title: String,
    val verificationHint: String,
    val isVerified: Boolean,
    val flaggedIssue: WalkthroughFlaggedIssue?,
)

data class FinalWalkthroughPunchListReport(
    val rows: List<WalkthroughChecklistItemRow>,
    val verifiedCount: Int,
    val flaggedIssueCount: Int,
    val totalCount: Int,
    val totalRequestedEscrowHoldbackDollars: Double,
    val readyToSignAtTable: Boolean,
    val shareableWalkthroughSummaryText: String,
)

// 6. PA Moving-Week Utility Transfer & Heating-Oil / Propane Tank-Credit Tracker
data class PaTankProrationConfig(
    val fuelType: String = "NONE", // "NONE", "HEATING_OIL", "PROPANE"
    val tankCapacityGallons: Int = 275,
    val gaugeEighths: Int = 0, // 0..8 (0/8 empty -> 8/8 full; starts 0 = zero artificial charge!)
    val pricePerGallonDollars: Double = 3.65,
)

data class PaMovingUtilitySlotRow(
    val key: String,
    val title: String,
    val paProvidersHint: String,
    val timingRecommendation: String,
    val isCompleted: Boolean,
    val confirmationNote: String,
)

data class PaMovingUtilityAndTankReport(
    val tankConfig: PaTankProrationConfig,
    val gaugeFractionLabel: String,
    val estimatedRemainingGallons: Double,
    val buyerTankReimbursementDollars: Double,
    val utilitySlots: List<PaMovingUtilitySlotRow>,
    val completedUtilitiesCount: Int,
    val totalUtilitiesCount: Int,
    val statusHeadline: String,
)

object FlagshipV49Engine {

    private fun roundToCents(value: Double): Double =
        (value * 100.0).roundToLong() / 100.0

    // ------------------------------------------------------------------------
    // JSON & CSV Parsers / Serializers
    // ------------------------------------------------------------------------

    fun parseTridAuditInputs(rawJson: String?): TridAuditInputs {
        if (rawJson.isNullOrBlank()) return TridAuditInputs()
        return runCatching {
            val obj = JSONObject(rawJson)
            TridAuditInputs(
                hasCustomCdEntered = obj.optBoolean("hasCustomCdEntered", false),
                leZeroToleranceDollars = obj.optDouble("leZeroTol", 0.0).coerceAtLeast(0.0),
                cdZeroToleranceDollars = obj.optDouble("cdZeroTol", 0.0).coerceAtLeast(0.0),
                leTenPercentBucketDollars = obj.optDouble("leTenPct", 0.0).coerceAtLeast(0.0),
                cdTenPercentBucketDollars = obj.optDouble("cdTenPct", 0.0).coerceAtLeast(0.0),
                leUnlimitedBucketDollars = obj.optDouble("leUnlimited", 0.0).coerceAtLeast(0.0),
                cdUnlimitedBucketDollars = obj.optDouble("cdUnlimited", 0.0).coerceAtLeast(0.0),
                validChangedCircumstanceDollars = obj.optDouble("changedCirc", 0.0).coerceAtLeast(0.0),
            )
        }.getOrDefault(TridAuditInputs())
    }

    fun serializeTridAuditInputs(inputs: TridAuditInputs): String {
        val obj = JSONObject()
        obj.put("hasCustomCdEntered", inputs.hasCustomCdEntered)
        obj.put("leZeroTol", roundToCents(inputs.leZeroToleranceDollars))
        obj.put("cdZeroTol", roundToCents(inputs.cdZeroToleranceDollars))
        obj.put("leTenPct", roundToCents(inputs.leTenPercentBucketDollars))
        obj.put("cdTenPct", roundToCents(inputs.cdTenPercentBucketDollars))
        obj.put("leUnlimited", roundToCents(inputs.leUnlimitedBucketDollars))
        obj.put("cdUnlimited", roundToCents(inputs.cdUnlimitedBucketDollars))
        obj.put("changedCirc", roundToCents(inputs.validChangedCircumstanceDollars))
        return obj.toString()
    }

    fun parseClosingWireOverrides(rawJson: String?): ClosingWireOverrideInputs {
        if (rawJson.isNullOrBlank()) return ClosingWireOverrideInputs()
        return runCatching {
            val obj = JSONObject(rawJson)
            ClosingWireOverrideInputs(
                includeEmdCredit = obj.optBoolean("includeEmdCredit", true),
                includeTankProrationDebit = obj.optBoolean("includeTankProrationDebit", true),
                overrideClosingCostsDollars = if (obj.has("closingCosts")) obj.getDouble("closingCosts") else null,
                overrideEmdCreditDollars = if (obj.has("emdCredit")) obj.getDouble("emdCredit") else null,
                overrideSellerAssistDollars = if (obj.has("sellerAssist")) obj.getDouble("sellerAssist") else null,
                overrideInspectionCreditDollars = if (obj.has("inspectionCredit")) obj.getDouble("inspectionCredit") else null,
                overrideLenderCreditDollars = if (obj.has("lenderCredit")) obj.getDouble("lenderCredit") else null,
            )
        }.getOrDefault(ClosingWireOverrideInputs())
    }

    fun serializeClosingWireOverrides(inputs: ClosingWireOverrideInputs): String {
        val obj = JSONObject()
        obj.put("includeEmdCredit", inputs.includeEmdCredit)
        obj.put("includeTankProrationDebit", inputs.includeTankProrationDebit)
        inputs.overrideClosingCostsDollars?.let { obj.put("closingCosts", roundToCents(it)) }
        inputs.overrideEmdCreditDollars?.let { obj.put("emdCredit", roundToCents(it)) }
        inputs.overrideSellerAssistDollars?.let { obj.put("sellerAssist", roundToCents(it)) }
        inputs.overrideInspectionCreditDollars?.let { obj.put("inspectionCredit", roundToCents(it)) }
        inputs.overrideLenderCreditDollars?.let { obj.put("lenderCredit", roundToCents(it)) }
        return obj.toString()
    }

    fun parsePaContractOffsets(rawJson: String?): PaContractDayOffsets {
        if (rawJson.isNullOrBlank()) return PaContractDayOffsets()
        return runCatching {
            val obj = JSONObject(rawJson)
            PaContractDayOffsets(
                emdDueDays = obj.optInt("emdDueDays", 5).coerceIn(1, 30),
                inspectionWindowDays = obj.optInt("inspectionWindowDays", 10).coerceIn(1, 60),
                briReplyCutoffDays = obj.optInt("briReplyCutoffDays", 15).coerceIn(1, 60),
                mortgageCommitmentDays = obj.optInt("mortgageCommitmentDays", 30).coerceIn(5, 120),
                settlementDays = obj.optInt("settlementDays", 45).coerceIn(10, 180),
            )
        }.getOrDefault(PaContractDayOffsets())
    }

    fun serializePaContractOffsets(offsets: PaContractDayOffsets): String {
        val obj = JSONObject()
        obj.put("emdDueDays", offsets.emdDueDays)
        obj.put("inspectionWindowDays", offsets.inspectionWindowDays)
        obj.put("briReplyCutoffDays", offsets.briReplyCutoffDays)
        obj.put("mortgageCommitmentDays", offsets.mortgageCommitmentDays)
        obj.put("settlementDays", offsets.settlementDays)
        return obj.toString()
    }

    fun parseInsuranceQuotes(rawJson: String?): List<HomeownersInsuranceQuoteInput> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(rawJson)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val carrier = o.optString("carrierName").trim()
                    val premium = o.optDouble("annualPremium", 0.0)
                    if (carrier.isNotBlank() && premium > 0.0) {
                        add(
                            HomeownersInsuranceQuoteInput(
                                id = o.optString("id").ifBlank { "ho3_$i" },
                                carrierName = carrier,
                                annualPremiumDollars = premium,
                                deductibleDollars = o.optDouble("deductible", 1_000.0).coerceAtLeast(250.0),
                                roofCoverageType = o.optString("roofCoverageType", "RCV").uppercase(Locale.US),
                                includesWaterSewerBackupRider = o.optBoolean("waterSewerBackup", true),
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun serializeInsuranceQuotes(quotes: List<HomeownersInsuranceQuoteInput>): String {
        val arr = JSONArray()
        quotes.forEach { q ->
            val o = JSONObject()
            o.put("id", q.id)
            o.put("carrierName", q.carrierName.trim())
            o.put("annualPremium", roundToCents(q.annualPremiumDollars))
            o.put("deductible", roundToCents(q.deductibleDollars))
            o.put("roofCoverageType", q.roofCoverageType)
            o.put("waterSewerBackup", q.includesWaterSewerBackupRider)
            arr.put(o)
        }
        return arr.toString()
    }

    fun parseWalkthroughIssues(rawJson: String?): List<WalkthroughFlaggedIssue> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(rawJson)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val key = o.optString("itemKey").trim()
                    if (key.isNotBlank()) {
                        add(
                            WalkthroughFlaggedIssue(
                                itemKey = key,
                                defectNote = o.optString("defectNote").trim(),
                                requestedEscrowHoldbackDollars = o.optDouble("holdback", 0.0).coerceAtLeast(0.0),
                                photoUri = o.optString("photoUri").trim(),
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun serializeWalkthroughIssues(issues: List<WalkthroughFlaggedIssue>): String {
        val arr = JSONArray()
        issues.forEach { issue ->
            val o = JSONObject()
            o.put("itemKey", issue.itemKey)
            o.put("defectNote", issue.defectNote)
            o.put("holdback", roundToCents(issue.requestedEscrowHoldbackDollars))
            o.put("photoUri", issue.photoUri)
            arr.put(o)
        }
        return arr.toString()
    }

    fun parsePaTankConfig(rawJson: String?, defaultHeatingProfile: String = "NATURAL_GAS"): PaTankProrationConfig {
        val fallbackFuel = when (defaultHeatingProfile.uppercase(Locale.US)) {
            "HEATING_OIL" -> "HEATING_OIL"
            "PROPANE" -> "PROPANE"
            else -> "NONE"
        }
        if (rawJson.isNullOrBlank() || rawJson == "{}") {
            return PaTankProrationConfig(fuelType = fallbackFuel)
        }
        return runCatching {
            val obj = JSONObject(rawJson)
            PaTankProrationConfig(
                fuelType = obj.optString("fuelType", fallbackFuel).uppercase(Locale.US),
                tankCapacityGallons = obj.optInt("capacityGallons", 275).coerceIn(50, 2_000),
                gaugeEighths = obj.optInt("gaugeEighths", 0).coerceIn(0, 8),
                pricePerGallonDollars = obj.optDouble("pricePerGallon", 3.65).coerceAtLeast(0.0),
            )
        }.getOrDefault(PaTankProrationConfig(fuelType = fallbackFuel))
    }

    fun serializePaTankConfig(cfg: PaTankProrationConfig): String {
        val obj = JSONObject()
        obj.put("fuelType", cfg.fuelType)
        obj.put("capacityGallons", cfg.tankCapacityGallons)
        obj.put("gaugeEighths", cfg.gaugeEighths.coerceIn(0, 8))
        obj.put("pricePerGallon", roundToCents(cfg.pricePerGallonDollars))
        return obj.toString()
    }

    // ------------------------------------------------------------------------
    // 1. 3-Day Closing Disclosure (CD) vs. Loan Estimate (LE) TRID Auditor
    // ------------------------------------------------------------------------

    fun evaluateTridCdVsLeAuditor(
        paClosingReport: PaCountyClosingBreakdownReport,
        scannedLoanEstimate: ParsedLoanEstimateScan?,
        rawConfigJson: String?,
    ): TridCdVsLeAuditReport {
        val inputs = parseTridAuditInputs(rawConfigJson)

        val defaultLeZeroTol = roundToCents(
            (scannedLoanEstimate?.originationChargesDollars
                ?: paClosingReport.lenderOriginationAndUnderwritingDollars) +
                paClosingReport.buyerRealtyTransferTaxDollars
        )
        val defaultLeTenPct = roundToCents(
            scannedLoanEstimate?.servicesAndTitleDollars
                ?: (paClosingReport.countyRecordingAndSettlementDollars +
                    paClosingReport.upfrontInspectionsRadonAppraisalDollars)
        )
        val defaultLeUnlimited = roundToCents(
            paClosingReport.paStatutoryTitleInsuranceDollars +
                paClosingReport.initialTaxInsuranceInterestPrepaidsDollars
        )

        val leZero = if (inputs.leZeroToleranceDollars > 0.0) inputs.leZeroToleranceDollars else defaultLeZeroTol
        val leTen = if (inputs.leTenPercentBucketDollars > 0.0) inputs.leTenPercentBucketDollars else defaultLeTenPct
        val leUnlim = if (inputs.leUnlimitedBucketDollars > 0.0) inputs.leUnlimitedBucketDollars else defaultLeUnlimited

        val cdZero = if (inputs.hasCustomCdEntered) inputs.cdZeroToleranceDollars else leZero
        val cdTen = if (inputs.hasCustomCdEntered) inputs.cdTenPercentBucketDollars else leTen
        val cdUnlim = if (inputs.hasCustomCdEntered) inputs.cdUnlimitedBucketDollars else leUnlim

        val changedCirc = inputs.validChangedCircumstanceDollars.coerceAtLeast(0.0)
        val maxLegalZero = roundToCents(leZero + changedCirc)
        val illegalZeroOverage = if (inputs.hasCustomCdEntered) {
            roundToCents((cdZero - maxLegalZero).coerceAtLeast(0.0))
        } else 0.0

        val maxLegalTen = roundToCents(leTen * 1.10)
        val illegalTenOverage = if (inputs.hasCustomCdEntered) {
            roundToCents((cdTen - maxLegalTen).coerceAtLeast(0.0))
        } else 0.0
        val tenGrowthPct = if (leTen > 0.0 && inputs.hasCustomCdEntered) {
            ((cdTen - leTen) / leTen) * 100.0
        } else 0.0

        val unlimDelta = roundToCents(cdUnlim - leUnlim)
        val cureCreditOwed = roundToCents(illegalZeroOverage + illegalTenOverage)

        val zeroRow = TridBucketAuditRow(
            bucketKey = "ZERO_TOLERANCE",
            title = "0% Tolerance (Lender Fees & PA Transfer Tax)",
            legalRuleLabel = "0% increase allowed under 12 CFR § 1026.19(e)(3)(i)",
            loanEstimateDollars = leZero,
            closingDisclosureDollars = cdZero,
            maxLegalAllowedDollars = maxLegalZero,
            deltaDollars = roundToCents(cdZero - leZero),
            illegalOverageDollars = illegalZeroOverage,
            isCompliant = illegalZeroOverage < 0.01,
        )

        val tenRow = TridBucketAuditRow(
            bucketKey = "TEN_PERCENT_BUCKET",
            title = "10% Cumulative Bucket (Recording & Lender-List Title)",
            legalRuleLabel = "Max +10.0% cumulative increase over Loan Estimate",
            loanEstimateDollars = leTen,
            closingDisclosureDollars = cdTen,
            maxLegalAllowedDollars = maxLegalTen,
            deltaDollars = roundToCents(cdTen - leTen),
            illegalOverageDollars = illegalTenOverage,
            isCompliant = illegalTenOverage < 0.01,
        )

        val unlimRow = TridBucketAuditRow(
            bucketKey = "UNLIMITED_MARKET",
            title = "Prepaids, Escrow, Per-Diem Interest & Shopped Services",
            legalRuleLabel = "Market-priced (no TRID cap, verify policy & tax math)",
            loanEstimateDollars = leUnlim,
            closingDisclosureDollars = cdUnlim,
            maxLegalAllowedDollars = null,
            deltaDollars = unlimDelta,
            illegalOverageDollars = 0.0,
            isCompliant = true,
        )

        val (verdictCode, badge, headline) = when {
            !inputs.hasCustomCdEntered -> Triple(
                "AWAITING_CD",
                "Ready for 3-Day CD",
                "Baseline Loan Estimate buckets loaded from your PA house profile. Enter your 3-day Closing Disclosure figures to audit TRID fee tolerance."
            )
            cureCreditOwed >= 1.0 -> Triple(
                "CURE_REQUIRED",
                "Cure Credit Owed",
                String.format(
                    Locale.US,
                    "TRID violation detected: Lender must issue a mandatory $%,.2f TRID tolerance cure credit at or within 60 days of closing.",
                    cureCreditOwed
                )
            )
            unlimDelta >= 250.0 && leUnlim > 0.0 && (unlimDelta / leUnlim) > 0.15 -> Triple(
                "MARKET_JUMP_REVIEW",
                "Escrow Jump",
                String.format(
                    Locale.US,
                    "0%% and 10%% TRID buckets pass, but prepaids/escrow jumped by +$%,.2f — verify per-diem closing date and homeowners insurance quote.",
                    unlimDelta
                )
            )
            else -> Triple(
                "TRID_COMPLIANT",
                "TRID Compliant",
                "Your 3-day Closing Disclosure passes both federal 0% and 10% TRID fee-tolerance caps with $0 illegal fee creep."
            )
        }

        return TridCdVsLeAuditReport(
            hasCustomCdEntered = inputs.hasCustomCdEntered,
            validChangedCircumstanceDollars = changedCirc,
            zeroToleranceRow = zeroRow,
            tenPercentToleranceRow = tenRow,
            unlimitedMarketRow = unlimRow,
            tenPercentBucketGrowthPct = tenGrowthPct,
            totalLeClosingFeesDollars = roundToCents(leZero + leTen + leUnlim),
            totalCdClosingFeesDollars = roundToCents(cdZero + cdTen + cdUnlim),
            mandatoryLenderCureCreditOwedDollars = cureCreditOwed,
            verdictCode = verdictCode,
            verdictBadgeLabel = badge,
            verdictHeadline = headline,
        )
    }

    // ------------------------------------------------------------------------
    // 2. Exact-to-the-Penny Closing Wire Calculator
    // ------------------------------------------------------------------------

    fun evaluateExactClosingWire(
        paClosingReport: PaCountyClosingBreakdownReport,
        earnestMoneyReport: EarnestMoneyAndWireShieldReport,
        paOfferReport: PaOfferAndAppraisalGapReport,
        inspectionReport: InspectionNegotiationReport,
        tridAuditReport: TridCdVsLeAuditReport,
        tankReport: PaMovingUtilityAndTankReport,
        scannedLoanEstimate: ParsedLoanEstimateScan?,
        verifiedDiamondLiquidCash: Double,
        rawOverridesJson: String?,
    ): ExactClosingWireReport {
        val ov = parseClosingWireOverrides(rawOverridesJson)

        val downPayment = roundToCents(paClosingReport.downPaymentDollars.coerceAtLeast(0.0))
        val closingAndPrepaids = roundToCents(
            (ov.overrideClosingCostsDollars
                ?: if (tridAuditReport.hasCustomCdEntered) tridAuditReport.totalCdClosingFeesDollars
                else paClosingReport.totalPaClosingCostsAndPrepaids).coerceAtLeast(0.0)
        )
        val tankDebit = if (ov.includeTankProrationDebit) {
            roundToCents(tankReport.buyerTankReimbursementDollars.coerceAtLeast(0.0))
        } else 0.0

        val emdCredit = if (ov.includeEmdCredit) {
            roundToCents((ov.overrideEmdCreditDollars ?: earnestMoneyReport.emdDollars).coerceAtLeast(0.0))
        } else 0.0

        val sellerAssistCredit = roundToCents(
            (ov.overrideSellerAssistDollars ?: paOfferReport.effectiveSellerAssistDollars).coerceAtLeast(0.0)
        )
        val inspectionBriCredit = roundToCents(
            (ov.overrideInspectionCreditDollars ?: inspectionReport.effectiveDayOneSellerCreditDollars).coerceAtLeast(0.0)
        )
        val defaultLenderPlusCure = (scannedLoanEstimate?.lenderCreditsDollars ?: 0.0) +
            tridAuditReport.mandatoryLenderCureCreditOwedDollars
        val lenderAndCureCredit = roundToCents(
            (ov.overrideLenderCreditDollars ?: defaultLenderPlusCure).coerceAtLeast(0.0)
        )

        val grossDebits = roundToCents(downPayment + closingAndPrepaids + tankDebit)
        val totalCredits = roundToCents(emdCredit + sellerAssistCredit + inspectionBriCredit + lenderAndCureCredit)
        val exactWire = roundToCents((grossDebits - totalCredits).coerceAtLeast(0.0))

        val checkingBal = earnestMoneyReport.liquidDiamondCheckingBalance.coerceAtLeast(0.0)
        val coveredByDiamond = verifiedDiamondLiquidCash >= exactWire
        val hysaToCheckingStaging = roundToCents((exactWire + 250.0 - checkingBal).coerceAtLeast(0.0))
        val postWireCash = roundToCents(verifiedDiamondLiquidCash - exactWire)
        val reserveTarget = roundToCents(paOfferReport.threeMonthPostClosingEmergencyReserve.coerceAtLeast(0.0))
        val preservesReserve = postWireCash >= reserveTarget

        val lines = buildList {
            add(ClosingWireLedgerLine("Down Payment (${paClosingReport.downPaymentPercent.toInt()}%)", downPayment, false, "ALTA Buyer Debit"))
            add(
                ClosingWireLedgerLine(
                    "PA Closing Costs, Title, Transfer Tax & Prepaids",
                    closingAndPrepaids,
                    false,
                    if (tridAuditReport.hasCustomCdEntered) "From 3-Day Closing Disclosure" else paClosingReport.selectedProfile.displayName,
                )
            )
            if (tankDebit > 0.0) {
                add(
                    ClosingWireLedgerLine(
                        "PA Fuel Tank Proration (${tankReport.gaugeFractionLabel})",
                        tankDebit,
                        false,
                        "${tankReport.estimatedRemainingGallons.toInt()} gal ${tankReport.tankConfig.fuelType.lowercase(Locale.US).replace('_', ' ')}",
                    )
                )
            }
            if (emdCredit > 0.0) {
                add(ClosingWireLedgerLine("Less: Earnest Money Deposit Already Paid", emdCredit, true, "Escrow Deposit Credit"))
            }
            if (sellerAssistCredit > 0.0) {
                add(ClosingWireLedgerLine("Less: PA Seller Assist Credit", sellerAssistCredit, true, "LTV-Capped Seller Concession"))
            }
            if (inspectionBriCredit > 0.0) {
                add(ClosingWireLedgerLine("Less: PA Inspection BRI Repair Credit", inspectionBriCredit, true, "PAR Form BRI Credit"))
            }
            if (lenderAndCureCredit > 0.0) {
                add(ClosingWireLedgerLine("Less: Lender & TRID Cure Credits", lenderAndCureCredit, true, "Closing Disclosure Section J"))
            }
        }

        val statusHeadline = when {
            !coveredByDiamond -> String.format(
                Locale.US,
                "Short by $%,.2f against verified Diamond liquid cash ($%,.2f available vs. $%,.2f wire).",
                exactWire - verifiedDiamondLiquidCash,
                verifiedDiamondLiquidCash,
                exactWire,
            )
            !preservesReserve -> String.format(
                Locale.US,
                "Wire covered! Post-wire Diamond cash ($%,.2f) dips below your 3-month reserve target ($%,.2f).",
                postWireCash,
                reserveTarget,
            )
            hysaToCheckingStaging > 0.0 -> String.format(
                Locale.US,
                "100%% funded + 3-mo reserve intact! Stage $%,.2f from Diamond HYSA -> Checking 2 business days before Fedwire.",
                hysaToCheckingStaging,
            )
            else -> String.format(
                Locale.US,
                "100%% wire-ready in Diamond Checking with $%,.2f remaining after settlement.",
                postWireCash,
            )
        }

        return ExactClosingWireReport(
            downPaymentDollars = downPayment,
            paClosingAndPrepaidsDollars = closingAndPrepaids,
            paTankProrationDebitDollars = tankDebit,
            emdCreditDollars = emdCredit,
            paSellerAssistCreditDollars = sellerAssistCredit,
            paInspectionBriCreditDollars = inspectionBriCredit,
            lenderAndTridCureCreditsDollars = lenderAndCureCredit,
            grossDebitsAtTableDollars = grossDebits,
            totalCreditsAppliedDollars = totalCredits,
            exactFinalWireDollars = exactWire,
            verifiedDiamondLiquidCashDollars = roundToCents(verifiedDiamondLiquidCash),
            verifiedDiamondCheckingDollars = roundToCents(checkingBal),
            coveredByVerifiedDiamondCash = coveredByDiamond,
            internalHysaToCheckingStagingDollars = hysaToCheckingStaging,
            postWireDiamondCashRemainingDollars = postWireCash,
            threeMonthEmergencyReserveTargetDollars = reserveTarget,
            preservesThreeMonthEmergencyReserve = preservesReserve,
            includeEmdCredit = ov.includeEmdCredit,
            includeTankProrationDebit = ov.includeTankProrationDebit,
            lines = lines,
            statusHeadline = statusHeadline,
        )
    }

    // ------------------------------------------------------------------------
    // 3. PA Agreement of Sale Contingency Deadline Shield
    // ------------------------------------------------------------------------

    fun evaluatePaContingencyDeadlines(
        contractExecutionDateIso: String?,
        rawOffsetsJson: String?,
        satisfiedKeysCsv: String?,
        today: LocalDate = LocalDate.now(),
    ): PaContingencyShieldReport {
        val offsets = parsePaContractOffsets(rawOffsetsJson)
        val satisfiedSet = satisfiedKeysCsv.orEmpty()
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()

        val executionDate = contractExecutionDateIso?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

        val tridDayOffset = (offsets.settlementDays - 3).coerceAtLeast(1)

        data class Spec(val key: String, val title: String, val clause: String, val offset: Int)

        val specs = listOf(
            Spec(
                key = "EMD_DELIVERY",
                title = "Earnest Money Deposit (EMD) Delivery",
                clause = "PAR ASR ¶3(B) · Deliver check/wire to escrow holder & save receipt",
                offset = offsets.emdDueDays,
            ),
            Spec(
                key = "INSPECTION_COMPLETION",
                title = "Home, Radon, Termite & Sewer Inspections",
                clause = "PAR ASR ¶12–13 · Complete all physical & 48-hr PA radon canister tests",
                offset = offsets.inspectionWindowDays,
            ),
            Spec(
                key = "BRI_REPLY_CUTOFF",
                title = "Buyer's Reply to Inspections (PAR Form BRI)",
                clause = "PAR ASR ¶13(B) · Hard cutoff to submit written BRI credit/repair request",
                offset = offsets.briReplyCutoffDays,
            ),
            Spec(
                key = "MORTGAGE_COMMITMENT",
                title = "Appraisal & Written Mortgage Commitment",
                clause = "PAR ASR ¶8 · Lender written commitment protects EMD financing contingency",
                offset = offsets.mortgageCommitmentDays,
            ),
            Spec(
                key = "TRID_3DAY_CD",
                title = "3-Day Closing Disclosure (TRID) Receipt",
                clause = "CFPB TRID · Must sign/acknowledge CD ≥3 business days before settlement",
                offset = tridDayOffset,
            ),
            Spec(
                key = "PA_SETTLEMENT",
                title = "Final Walkthrough & PA Settlement Table",
                clause = "PAR ASR ¶4 · Final walkthrough, certified wire before 2 PM ET & keys!",
                offset = offsets.settlementDays,
            ),
        )

        val items = specs.map { spec ->
            val done = spec.key in satisfiedSet
            if (executionDate == null) {
                PaContingencyDeadlineItem(
                    key = spec.key,
                    title = spec.title,
                    parClauseNote = spec.clause,
                    dayOffsetFromExecution = spec.offset,
                    deadlineDateIso = "Day +${spec.offset}",
                    daysRemaining = null,
                    isSatisfied = done,
                    statusCode = if (done) "SATISFIED" else "TEMPLATE",
                    statusBadge = if (done) "Done" else "Day +${spec.offset}",
                )
            } else {
                val due = executionDate.plusDays(spec.offset.toLong())
                val daysLeft = ChronoUnit.DAYS.between(today, due)
                val (code, badge) = when {
                    done -> "SATISFIED" to "Satisfied"
                    daysLeft < 0 -> "OVERDUE_EMD_RISK" to "${-daysLeft}d Overdue!"
                    daysLeft == 0L -> "DUE_WITHIN_72H" to "Due Today!"
                    daysLeft <= 3L -> "DUE_WITHIN_72H" to "Due in ${daysLeft}d"
                    else -> "ON_TRACK" to "In ${daysLeft}d"
                }
                PaContingencyDeadlineItem(
                    key = spec.key,
                    title = spec.title,
                    parClauseNote = spec.clause,
                    dayOffsetFromExecution = spec.offset,
                    deadlineDateIso = due.toString(),
                    daysRemaining = daysLeft,
                    isSatisfied = done,
                    statusCode = code,
                    statusBadge = badge,
                )
            }
        }

        val satisfiedCount = items.count { it.isSatisfied }
        val overdueCount = items.count { it.statusCode == "OVERDUE_EMD_RISK" }
        val urgentCount = items.count { it.statusCode == "DUE_WITHIN_72H" }
        val nextPending = items.firstOrNull { !it.isSatisfied }

        val emdStatus = when {
            executionDate == null -> "NO_ACTIVE_CONTRACT"
            overdueCount > 0 -> "AT_RISK"
            urgentCount > 0 -> "URGENT_72H"
            else -> "PROTECTED"
        }

        val headline = when {
            executionDate == null ->
                "Enter your PA Agreement of Sale execution date once under contract to activate real-time earnest-money deadline protection."
            overdueCount > 0 ->
                "URGENT: $overdueCount contract contingency deadline(s) passed without being marked satisfied — verify written extension to protect your Earnest Money!"
            urgentCount > 0 ->
                "Action within 72 hours: ${nextPending?.title ?: "Contingency"} is due (${nextPending?.deadlineDateIso})."
            nextPending != null ->
                "Earnest Money Protected · Next cutoff: ${nextPending.title} on ${nextPending.deadlineDateIso} (${nextPending.daysRemaining}d)."
            else ->
                "All 6 PA Agreement of Sale contingencies satisfied — clear to close!"
        }

        return PaContingencyShieldReport(
            hasActiveContract = executionDate != null,
            contractExecutionDateIso = executionDate?.toString().orEmpty(),
            offsets = offsets,
            items = items,
            satisfiedCount = satisfiedCount,
            overdueAtRiskCount = overdueCount,
            dueWithin72hCount = urgentCount,
            nextUpcomingTitle = nextPending?.title,
            nextUpcomingDaysRemaining = nextPending?.daysRemaining,
            emdProtectionStatus = emdStatus,
            statusHeadline = headline,
        )
    }

    // ------------------------------------------------------------------------
    // 4. Homeowners Insurance (HO-3) Quote & Deductible vs. Escrow Comparator
    // ------------------------------------------------------------------------

    fun evaluateHomeownersInsuranceQuotes(
        baselineAnnualPremiumDollars: Double,
        rawQuotesJson: String?,
    ): HomeownersInsuranceComparatorReport {
        val baseAnnual = roundToCents(baselineAnnualPremiumDollars.coerceAtLeast(0.0))
        val baseMonthly = roundToCents(baseAnnual / 12.0)
        val baseUpfront14Mo = roundToCents(baseAnnual + baseMonthly * 2.0)

        val quotes = parseInsuranceQuotes(rawQuotesJson)
        if (quotes.isEmpty()) {
            return HomeownersInsuranceComparatorReport(
                baselineGoalAnnualPremiumDollars = baseAnnual,
                baselineMonthlyEscrowDollars = baseMonthly,
                baselineUpfront14MoClosingDollars = baseUpfront14Mo,
                evaluatedQuotes = emptyList(),
                recommendedQuoteId = null,
                bestAnnualSavingsVsBaselineDollars = 0.0,
                statusHeadline = "Add 2–3 real PA HO-3 quotes to compare 14-month closing escrow cash, RCV roof protection & water/sewer backup coverage.",
            )
        }

        val minDeductibleQuote = quotes.minByOrNull { it.deductibleDollars }

        // Rank quotes: heavily penalize ACV roof or missing PA water/sewer backup so unsafe policies aren't blindly crowned winner
        val recommendedId = quotes.minByOrNull { q ->
            val riskPenalty =
                (if (q.roofCoverageType == "ACV") 900.0 else 0.0) +
                    (if (!q.includesWaterSewerBackupRider) 450.0 else 0.0) +
                    (q.deductibleDollars * 0.12)
            q.annualPremiumDollars + riskPenalty
        }?.id

        val evaluated = quotes.map { q ->
            val monthly = roundToCents(q.annualPremiumDollars / 12.0)
            val upfront14Mo = roundToCents(q.annualPremiumDollars + monthly * 2.0)
            val deltaVsBase = roundToCents(q.annualPremiumDollars - baseAnnual)

            val breakEvenYears = if (minDeductibleQuote != null &&
                q.id != minDeductibleQuote.id &&
                q.deductibleDollars > minDeductibleQuote.deductibleDollars &&
                q.annualPremiumDollars < minDeductibleQuote.annualPremiumDollars
            ) {
                val extraRisk = q.deductibleDollars - minDeductibleQuote.deductibleDollars
                val annualSaved = minDeductibleQuote.annualPremiumDollars - q.annualPremiumDollars
                if (annualSaved > 0.0) roundToCents(extraRisk / annualSaved) else null
            } else null

            val warnings = buildList {
                if (q.roofCoverageType == "ACV") {
                    add("ACV Roof Depreciation Trap — request Replacement Cost Value (RCV)")
                }
                if (!q.includesWaterSewerBackupRider) {
                    add("Missing PA Water/Sewer Sump-Backup Rider")
                }
                if (q.deductibleDollars >= 5_000.0) {
                    add("High deductible ($${q.deductibleDollars.toInt()}) — verify lender max-deductible cap")
                }
            }

            EvaluatedInsuranceQuoteRow(
                input = q,
                monthlyEscrowImpactDollars = monthly,
                upfront14MoClosingCollectDollars = upfront14Mo,
                annualDeltaVsGoalBaselineDollars = deltaVsBase,
                breakEvenClaimFreeYearsVsLowDeductible = breakEvenYears,
                riskWarnings = warnings,
                isRecommendedPick = q.id == recommendedId,
            )
        }

        val winner = evaluated.firstOrNull { it.isRecommendedPick } ?: evaluated.first()
        val bestSavings = roundToCents((baseAnnual - winner.input.annualPremiumDollars).coerceAtLeast(0.0))
        val headline = if (bestSavings > 0.0) {
            String.format(
                Locale.US,
                "Best risk-adjusted pick: %s saves $%,.0f/yr ($%,.2f/mo PITI) and collects $%,.0f at closing (12 mo + 2 mo cushion).",
                winner.input.carrierName,
                bestSavings,
                bestSavings / 12.0,
                winner.upfront14MoClosingCollectDollars,
            )
        } else {
            String.format(
                Locale.US,
                "Top pick: %s at $%,.0f/yr ($%,.2f/mo escrow · $%,.0f 14-mo closing collect).",
                winner.input.carrierName,
                winner.input.annualPremiumDollars,
                winner.monthlyEscrowImpactDollars,
                winner.upfront14MoClosingCollectDollars,
            )
        }

        return HomeownersInsuranceComparatorReport(
            baselineGoalAnnualPremiumDollars = baseAnnual,
            baselineMonthlyEscrowDollars = baseMonthly,
            baselineUpfront14MoClosingDollars = baseUpfront14Mo,
            evaluatedQuotes = evaluated,
            recommendedQuoteId = recommendedId,
            bestAnnualSavingsVsBaselineDollars = bestSavings,
            statusHeadline = headline,
        )
    }

    // ------------------------------------------------------------------------
    // 5. Final Walkthrough Room-by-Room Punch-List & Photo Report
    // ------------------------------------------------------------------------

    fun evaluateFinalWalkthroughPunchList(
        verifiedKeysCsv: String?,
        flaggedIssuesJson: String?,
        propertyLabel: String = "Target PA Home",
    ): FinalWalkthroughPunchListReport {
        val verifiedSet = verifiedKeysCsv.orEmpty()
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()
        val issuesByKey = parseWalkthroughIssues(flaggedIssuesJson).associateBy { it.itemKey }

        data class Spec(val key: String, val group: String, val title: String, val hint: String)

        val specs = listOf(
            Spec("BRI_REPAIRS_DONE", "Agreed BRI Repairs", "All Agreed Inspection (BRI) Repairs Completed", "Verify paid contractor invoices & workmanship before signing"),
            Spec("RADON_SYSTEM_ACTIVE", "Agreed BRI Repairs", "PA Radon Mitigation Fan & U-Tube Manometer", "Confirm suction gauge is uneven (active vacuum) if installed"),
            Spec("HVAC_HEAT_AC", "HVAC, Plumbing & Electrical", "Heating & Cooling Full Cycle Test", "Run thermostat in Heat/Cool modes for 10+ minutes"),
            Spec("PLUMBING_WATER_DRAINS", "HVAC, Plumbing & Electrical", "Hot Water, Toilets, Under-Sink Traps & Sump Pump", "Run faucets + flush toilets concurrently; check dry traps"),
            Spec("ELECTRICAL_GFCI_PANEL", "HVAC, Plumbing & Electrical", "Breaker Panel Labels, GFCIs & Exterior Outlets", "Test kitchen/bath GFCI reset buttons & garage opener"),
            Spec("KITCHEN_APPLIANCES", "Included Appliances & Fixtures", "Refrigerator, Range, Dishwasher & Microwave", "Confirm serials/models match PAR ASR included fixtures"),
            Spec("LAUNDRY_HOOKUPS", "Included Appliances & Fixtures", "Washer/Dryer Operation & Shutoff Valves", "Verify no drip at hot/cold supply valves & dryer vent"),
            Spec("WINDOWS_DOORS_LOCKS", "Included Appliances & Fixtures", "Windows, Storm Doors & Exterior Deadbolts", "Open/latch windows and verify no new cracked panes"),
            Spec("BASEMENT_ATTIC_DRY", "Vacancy, Keys & Broom-Clean", "Basement Walls, Attic Decking & Ceilings Dry", "Check for fresh moisture stains after recent PA rain"),
            Spec("SELLER_VACANT_CLEAN", "Vacancy, Keys & Broom-Clean", "Seller Move-Out Complete & Broom-Clean (No Debris)", "Check shed, crawlspace, attic & garage rafters for left junk"),
            Spec("KEYS_REMOTES_CODES", "Vacancy, Keys & Broom-Clean", "All Door Keys, Garage Remotes & Smart Codes Ready", "Confirm mailbox key, keypad PINs & HOA fobs if applicable"),
            Spec("UTILITIES_LIVE", "Vacancy, Keys & Broom-Clean", "Electric, Water & Fuel Live (Not Shut Off Early)", "Utilities must remain live through walkthrough & settlement"),
        )

        val rows = specs.map { s ->
            WalkthroughChecklistItemRow(
                key = s.key,
                sectionGroup = s.group,
                title = s.title,
                verificationHint = s.hint,
                isVerified = s.key in verifiedSet,
                flaggedIssue = issuesByKey[s.key],
            )
        }

        val verifiedCount = rows.count { it.isVerified }
        val flaggedRows = rows.filter { it.flaggedIssue != null }
        val totalHoldback = roundToCents(flaggedRows.sumOf { it.flaggedIssue?.requestedEscrowHoldbackDollars ?: 0.0 })
        val readyToSign = verifiedCount == rows.size && flaggedRows.isEmpty()

        val summaryText = buildString {
            appendLine("PA 24-HOUR FINAL WALKTHROUGH REPORT — $propertyLabel")
            appendLine("Verified: $verifiedCount / ${rows.size} items · Flagged Defects: ${flaggedRows.size}")
            if (flaggedRows.isNotEmpty()) {
                appendLine(String.format(Locale.US, "Requested Title Escrow Holdback / Credit: $%,.2f", totalHoldback))
                appendLine("Flagged Items:")
                flaggedRows.forEach { r ->
                    val iss = r.flaggedIssue!!
                    val photoTag = if (iss.photoUri.isNotBlank()) " [Photo Attached]" else ""
                    appendLine(
                        String.format(
                            Locale.US,
                            " • %s: %s (Holdback $%,.2f)%s",
                            r.title,
                            iss.defectNote.ifBlank { "Needs resolution prior to disbursement" },
                            iss.requestedEscrowHoldbackDollars,
                            photoTag,
                        )
                    )
                }
            } else if (readyToSign) {
                appendLine("Status: ALL 12 ITEMS VERIFIED — Clear to sign at settlement.")
            } else {
                appendLine("Status: Walkthrough in progress (${rows.size - verifiedCount} item(s) remaining).")
            }
        }.trim()

        return FinalWalkthroughPunchListReport(
            rows = rows,
            verifiedCount = verifiedCount,
            flaggedIssueCount = flaggedRows.size,
            totalCount = rows.size,
            totalRequestedEscrowHoldbackDollars = totalHoldback,
            readyToSignAtTable = readyToSign,
            shareableWalkthroughSummaryText = summaryText,
        )
    }

    // ------------------------------------------------------------------------
    // 6. PA Moving-Week Utility Transfer & Tank-Credit Calculator
    // ------------------------------------------------------------------------

    fun evaluatePaMovingUtilityAndTank(
        rawTankConfigJson: String?,
        defaultHeatingProfile: String,
        completedUtilitiesCsv: String?,
        rawUtilityNotesJson: String?,
    ): PaMovingUtilityAndTankReport {
        val cfg = parsePaTankConfig(rawTankConfigJson, defaultHeatingProfile)
        val doneSet = completedUtilitiesCsv.orEmpty()
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()

        val notesMap = runCatching {
            val obj = JSONObject(rawUtilityNotesJson.orEmpty().ifBlank { "{}" })
            obj.keys().asSequence().associateWith { k -> obj.optString(k).trim() }
        }.getOrDefault(emptyMap())

        val gaugeLabels = listOf("0/8 (Empty)", "1/8", "2/8 (1/4)", "3/8", "4/8 (1/2)", "5/8", "6/8 (3/4)", "7/8", "8/8 (Full)")
        val clampedEighths = cfg.gaugeEighths.coerceIn(0, 8)
        val gaugeLabel = gaugeLabels[clampedEighths]

        val remainingGallons = if (cfg.fuelType == "NONE") {
            0.0
        } else {
            roundToCents(cfg.tankCapacityGallons * (clampedEighths / 8.0))
        }
        val reimbursement = roundToCents(remainingGallons * cfg.pricePerGallonDollars)

        data class UtilSpec(val key: String, val title: String, val providers: String, val timing: String)

        val utilSpecs = listOf(
            UtilSpec("PA_ELECTRIC", "Electric Service Transfer", "PPL Electric · PECO · Met-Ed · Duquesne Light", "Schedule 7–10 days pre-closing effective Settlement Morning"),
            UtilSpec("PA_HEATING_FUEL", "Natural Gas or Oil/Propane Delivery", "UGI · Columbia Gas · PECO Gas · Local PA Oil Co.", "Schedule 7 days pre-closing & confirm tank gauge reading"),
            UtilSpec("PA_WATER", "Public Water Account (or Well Lab Test)", "Aqua PA · PA American Water · Borough Water Authority", "Call 5–7 days pre-closing (final seller meter read required)"),
            UtilSpec("PA_SEWER", "Municipal Sewer Authority (or Septic)", "Township Municipal Authority (often billed quarterly)", "Confirm seller sewer certification & zero municipal lien"),
            UtilSpec("PA_TRASH", "Borough / Private Trash & Recycling", "Township Tote Program · Waste Management · Whitetail", "Set up 5 days prior so moving-box pickup isn't missed"),
            UtilSpec("PA_INTERNET", "Fiber / Coax Internet Cutover", "Verizon Fios · Xfinity · Service Electric · Kinetic", "Book 10–14 days prior if ONT/technician install needed"),
        )

        val slots = utilSpecs.map { u ->
            PaMovingUtilitySlotRow(
                key = u.key,
                title = u.title,
                paProvidersHint = u.providers,
                timingRecommendation = u.timing,
                isCompleted = u.key in doneSet,
                confirmationNote = notesMap[u.key].orEmpty(),
            )
        }

        val doneCount = slots.count { it.isCompleted }
        val headline = buildString {
            append("$doneCount/${slots.size} PA utilities scheduled")
            if (cfg.fuelType != "NONE" && reimbursement > 0.0) {
                append(
                    String.format(
                        Locale.US,
                        " · PA %s tank credit: +$%,.2f (%d gal @ $%,.2f/gal)",
                        cfg.fuelType.lowercase(Locale.US).replace('_', ' '),
                        reimbursement,
                        remainingGallons.toInt(),
                        cfg.pricePerGallonDollars,
                    )
                )
            }
        }

        return PaMovingUtilityAndTankReport(
            tankConfig = cfg,
            gaugeFractionLabel = gaugeLabel,
            estimatedRemainingGallons = remainingGallons,
            buyerTankReimbursementDollars = reimbursement,
            utilitySlots = slots,
            completedUtilitiesCount = doneCount,
            totalUtilitiesCount = slots.size,
            statusHeadline = headline,
        )
    }
}
