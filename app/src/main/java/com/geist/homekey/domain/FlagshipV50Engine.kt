package com.geist.homekey.domain

import com.geist.homekey.data.BudgetTransactionEntity
import com.geist.homekey.data.HouseGoalEntity
import com.geist.homekey.data.SavedPropertyEntity
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.pow
import kotlin.math.roundToLong

// ============================================================================
// WAVE 7 (v5.0.0 MAJOR MILESTONE) — POST-CLOSING "HOMEOWNER MODE" COMMAND CENTER
// Zero Artificial Data · Preserves All Checkbook & Budget History · Pure Math
// ============================================================================

// 1. 1-Tap "We Got the Keys!" Closed-Home Profile & Homeowner Mode Graduation
data class ClosedHomeProfile(
    val propertyAddress: String = "",
    val closedDateIso: String = "",
    val closedPurchasePriceDollars: Double = 0.0,
    val estimatedCurrentValueDollars: Double = 0.0,
    val initialLoanPrincipalDollars: Double = 0.0,
    val closedInterestRatePercent: Double = 0.0,
    val loanTermYears: Int = 30,
    val closedAnnualPropertyTaxDollars: Double = 0.0,
    val closedAnnualHomeInsuranceDollars: Double = 0.0,
    val closedMonthlyHoaDollars: Double = 0.0,
    val closedPmiAnnualRatePercent: Double = 0.55,
    val monthlyEscrowCollectedDollars: Double = 0.0, // 0 = auto (tax + ins) / 12
    val purchaseClosingBasisCostsDollars: Double = 0.0, // Title/transfer/survey eligible for IRS Pub 523 basis
)

data class HomeownerGraduationReport(
    val isHomeownerModeActive: Boolean,
    val hasCustomizedClosedLoan: Boolean,
    val effectiveProfile: ClosedHomeProfile,
    val scheduledMonthlyPrincipalAndInterestDollars: Double,
    val effectiveMonthlyPmiDollars: Double,
    val effectiveMonthlyEscrowDollars: Double,
    val totalMonthlyHousingPaymentDollars: Double,
    val statusHeadline: String,
)

// 2. Live Mortgage Principal, Extra-Payment Ledger & Real PMI Drop Countdown
data class ExtraPrincipalEntry(
    val id: String,
    val dateIso: String,
    val amountDollars: Double,
    val note: String = "",
    val sourceType: String = "MANUAL_CURTAILMENT", // MANUAL_CURTAILMENT | CHECKBOOK_SYNC
)

data class LiveMortgageEquityAndPmiReport(
    val initialLoanPrincipalDollars: Double,
    val currentRemainingPrincipalDollars: Double,
    val homeValueForEquityDollars: Double,
    val currentHomeEquityDollars: Double,
    val currentHomeEquityPercent: Double,
    val currentLtvPercent: Double,
    val monthsElapsedSinceClosing: Int,
    val cumulativeScheduledPrincipalPaidDollars: Double,
    val cumulativeExtraPrincipalPaidDollars: Double,
    val extraPaymentsLedger: List<ExtraPrincipalEntry>,
    val detectedCheckbookMortgagePaymentsCount: Int,
    val hasActivePmi: Boolean,
    val monthlyPmiDollars: Double,
    val monthsUntil80LtvRequestCancel: Int,
    val projected80LtvCancelDateIso: String,
    val monthsUntil78LtvAutoCancel: Int,
    val projected78LtvAutoCancelDateIso: String,
    val remainingMonthsToFullPayoff: Int,
    val monthsShavedByExtraPrincipal: Int,
    val lifetimeInterestSavedByExtraPrincipalDollars: Double,
    val statusHeadline: String,
)

// 3. Annual Escrow Shortage / Surplus Early-Warning Tracker
data class EscrowShortageSurplusReport(
    val actualAnnualPropertyTaxDollars: Double,
    val actualAnnualInsuranceDollars: Double,
    val totalAnnualEscrowDisbursementDollars: Double,
    val requiredBaseMonthlyEscrowDollars: Double,
    val respaTwoMonthCushionDollars: Double,
    val currentMonthlyEscrowCollectedDollars: Double,
    val annualEscrowCollectedDollars: Double,
    val annualSurplusOrShortageDollars: Double, // positive = surplus, negative = shortage
    val projectedShortageSpreadMonthlyDollars: Double, // RESPA 12-month shortage recovery
    val projectedNextYearMonthlyEscrowDollars: Double,
    val nextYearMonthlyPitiDeltaDollars: Double,
    val verdictCode: String, // "SURPLUS_REFUND", "ON_TRACK", "SHORTAGE_WARNING"
    val verdictLabel: String,
    val statusHeadline: String,
)

// 4. Home Systems Lifespan & 1% Maintenance CapEx Vault
data class HomeSystemLifecycleInput(
    val systemKey: String,
    val installYear: Int = 0, // 0 = not yet configured by user
    val customReplacementCostDollars: Double = 0.0,
)

data class HomeSystemCapExRow(
    val systemKey: String,
    val title: String,
    val expectedLifespanYears: Int,
    val installYear: Int?, // null when user hasn't entered install year
    val ageYears: Int?,
    val remainingYearsEstimate: Int?,
    val replacementCostDollars: Double,
    val recommendedMonthlySinkingDollars: Double,
    val healthCode: String, // "UNSET", "HEALTHY", "WATCH_3YR", "DUE_NOW"
    val healthBadge: String,
)

data class HomeSystemsCapExReport(
    val homeValueDollars: Double,
    val recommendedOnePercentAnnualCapExDollars: Double,
    val recommendedOnePercentMonthlyCapExDollars: Double,
    val availableMaintenanceReserveCashDollars: Double,
    val reserveCoveragePercentOfAnnualTarget: Int,
    val systems: List<HomeSystemCapExRow>,
    val urgentSystemsWithin3YearsCount: Int,
    val totalConfiguredMonthlySinkingDollars: Double,
    val statusHeadline: String,
)

// 5. Capital-Improvement Cost-Basis & Warranty Receipt Vault (IRS Section 121)
data class CapitalImprovementRecord(
    val id: String,
    val title: String,
    val category: String, // ROOF_EXTERIOR, HVAC_MECHANICAL, KITCHEN_BATH, ADDITION_DECK, ENERGY_SOLAR, OTHER
    val completedDateIso: String,
    val costDollars: Double,
    val contractorOrBrand: String = "",
    val warrantyExpiresDateIso: String = "",
    val receiptUriOrNote: String = "",
    val qualifiesIrsSection121Basis: Boolean = true,
)

data class CapitalImprovementAndWarrantyReport(
    val records: List<CapitalImprovementRecord>,
    val originalPurchasePriceDollars: Double,
    val eligiblePurchaseClosingBasisDollars: Double,
    val qualifiedImprovementsTotalDollars: Double,
    val adjustedIrsCostBasisDollars: Double,
    val section121ExclusionLimitDollars: Double, // $250k Single / $500k Married Joint
    val taxFreeSalePriceCeilingDollars: Double,
    val activeWarrantiesCount: Int,
    val warrantiesExpiringWithin60DaysCount: Int,
    val statusHeadline: String,
)

// 6. Homeowner Itemized Tax-Shield Tracker (Form 1098 Interest + SALT vs. Standard Deduction)
data class HomeownerTaxShieldReport(
    val filingStatus: String, // "SINGLE" | "MARRIED_JOINT"
    val marginalFederalBracketPercent: Double,
    val deductibleForm1098InterestDollars: Double,
    val rawPaPropertyAndIncomeSaltDollars: Double,
    val appliedSaltCapDollars: Double,
    val deductibleSaltDollars: Double,
    val charitableDeductionsDollars: Double,
    val totalItemizedDeductionsDollars: Double,
    val standardDeductionDollars: Double,
    val itemizingWins: Boolean,
    val incrementalDeductionAboveStandardDollars: Double,
    val annualFederalTaxSavedByHomeownershipDollars: Double,
    val monthlyEffectivePitiTaxShieldDollars: Double,
    val statusHeadline: String,
)

// 7. Closed-Loan Refinance Autopilot Watch
data class ClosedLoanRefiAutopilotReport(
    val closedInterestRatePercent: Double,
    val watchedMarketRatePercent: Double,
    val rateSourceLabel: String,
    val liveRemainingPrincipalDollars: Double,
    val remainingTermYearsUsed: Int,
    val currentMonthlyPiDollars: Double,
    val refinancedMonthlyPiDollars: Double,
    val monthlyPaymentSavingsDollars: Double,
    val estimatedRefiClosingCostsDollars: Double,
    val breakEvenMonths: Int,
    val net24MonthSavingsDollars: Double,
    val net60MonthSavingsDollars: Double,
    val targetMin24MoNetSavingsDollars: Double,
    val triggersAutopilotAlert: Boolean,
    val verdictCode: String, // "REFI_GREEN_LIGHT", "WATCHING_CLOSE", "HOLD_CURRENT_RATE"
    val statusHeadline: String,
)

object FlagshipV50Engine {

    private fun roundToCents(value: Double): Double =
        (value * 100.0).roundToLong() / 100.0

    fun computeMonthlyPi(principal: Double, annualRatePercent: Double, termYears: Int): Double {
        if (principal <= 0.0 || termYears <= 0) return 0.0
        val n = termYears * 12
        val r = (annualRatePercent.coerceAtLeast(0.0) / 100.0) / 12.0
        if (r <= 1e-7) return roundToCents(principal / n)
        val factor = (1.0 + r).pow(n)
        return roundToCents(principal * (r * factor) / (factor - 1.0))
    }

    // ------------------------------------------------------------------------
    // JSON Serializers & Parsers (Zero Artificial Data)
    // ------------------------------------------------------------------------

    fun parseClosedHomeProfile(rawJson: String?): ClosedHomeProfile? {
        if (rawJson.isNullOrBlank() || rawJson.trim() == "{}") return null
        return runCatching {
            val obj = JSONObject(rawJson)
            if (!obj.has("closedPurchasePriceDollars") && !obj.has("initialLoanPrincipalDollars")) {
                return null
            }
            ClosedHomeProfile(
                propertyAddress = obj.optString("propertyAddress", ""),
                closedDateIso = obj.optString("closedDateIso", ""),
                closedPurchasePriceDollars = obj.optDouble("closedPurchasePriceDollars", 0.0),
                estimatedCurrentValueDollars = obj.optDouble("estimatedCurrentValueDollars", 0.0),
                initialLoanPrincipalDollars = obj.optDouble("initialLoanPrincipalDollars", 0.0),
                closedInterestRatePercent = obj.optDouble("closedInterestRatePercent", 0.0),
                loanTermYears = obj.optInt("loanTermYears", 30).coerceIn(10, 40),
                closedAnnualPropertyTaxDollars = obj.optDouble("closedAnnualPropertyTaxDollars", 0.0),
                closedAnnualHomeInsuranceDollars = obj.optDouble("closedAnnualHomeInsuranceDollars", 0.0),
                closedMonthlyHoaDollars = obj.optDouble("closedMonthlyHoaDollars", 0.0),
                closedPmiAnnualRatePercent = obj.optDouble("closedPmiAnnualRatePercent", 0.55),
                monthlyEscrowCollectedDollars = obj.optDouble("monthlyEscrowCollectedDollars", 0.0),
                purchaseClosingBasisCostsDollars = obj.optDouble("purchaseClosingBasisCostsDollars", 0.0),
            )
        }.getOrNull()
    }

    fun serializeClosedHomeProfile(profile: ClosedHomeProfile): String {
        val obj = JSONObject()
        obj.put("propertyAddress", profile.propertyAddress.trim())
        obj.put("closedDateIso", profile.closedDateIso.trim())
        obj.put("closedPurchasePriceDollars", roundToCents(profile.closedPurchasePriceDollars))
        obj.put("estimatedCurrentValueDollars", roundToCents(profile.estimatedCurrentValueDollars))
        obj.put("initialLoanPrincipalDollars", roundToCents(profile.initialLoanPrincipalDollars))
        obj.put("closedInterestRatePercent", profile.closedInterestRatePercent)
        obj.put("loanTermYears", profile.loanTermYears.coerceIn(10, 40))
        obj.put("closedAnnualPropertyTaxDollars", roundToCents(profile.closedAnnualPropertyTaxDollars))
        obj.put("closedAnnualHomeInsuranceDollars", roundToCents(profile.closedAnnualHomeInsuranceDollars))
        obj.put("closedMonthlyHoaDollars", roundToCents(profile.closedMonthlyHoaDollars))
        obj.put("closedPmiAnnualRatePercent", profile.closedPmiAnnualRatePercent)
        obj.put("monthlyEscrowCollectedDollars", roundToCents(profile.monthlyEscrowCollectedDollars))
        obj.put("purchaseClosingBasisCostsDollars", roundToCents(profile.purchaseClosingBasisCostsDollars))
        return obj.toString()
    }

    fun parseExtraPrincipalLedger(rawJson: String?): List<ExtraPrincipalEntry> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(rawJson)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val amt = o.optDouble("amountDollars", 0.0)
                    val date = o.optString("dateIso", "").trim()
                    if (amt > 0.01 && date.isNotEmpty()) {
                        add(
                            ExtraPrincipalEntry(
                                id = o.optString("id", "ep_$i"),
                                dateIso = date,
                                amountDollars = roundToCents(amt),
                                note = o.optString("note", ""),
                                sourceType = o.optString("sourceType", "MANUAL_CURTAILMENT"),
                            )
                        )
                    }
                }
            }.sortedBy { it.dateIso }
        }.getOrDefault(emptyList())
    }

    fun serializeExtraPrincipalLedger(entries: List<ExtraPrincipalEntry>): String {
        val arr = JSONArray()
        entries.sortedBy { it.dateIso }.forEach { e ->
            val o = JSONObject()
            o.put("id", e.id)
            o.put("dateIso", e.dateIso)
            o.put("amountDollars", roundToCents(e.amountDollars))
            o.put("note", e.note.trim())
            o.put("sourceType", e.sourceType)
            arr.put(o)
        }
        return arr.toString()
    }

    fun parseHomeSystemsConfig(rawJson: String?): Map<String, HomeSystemLifecycleInput> {
        if (rawJson.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(rawJson)
            val out = mutableMapOf<String, HomeSystemLifecycleInput>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val sub = obj.optJSONObject(k) ?: continue
                out[k] = HomeSystemLifecycleInput(
                    systemKey = k,
                    installYear = sub.optInt("installYear", 0),
                    customReplacementCostDollars = sub.optDouble("customReplacementCostDollars", 0.0),
                )
            }
            out
        }.getOrDefault(emptyMap())
    }

    fun serializeHomeSystemsConfig(map: Map<String, HomeSystemLifecycleInput>): String {
        val obj = JSONObject()
        map.forEach { (k, v) ->
            val sub = JSONObject()
            sub.put("installYear", v.installYear)
            sub.put("customReplacementCostDollars", roundToCents(v.customReplacementCostDollars))
            obj.put(k, sub)
        }
        return obj.toString()
    }

    fun parseCapitalImprovements(rawJson: String?): List<CapitalImprovementRecord> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(rawJson)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val title = o.optString("title", "").trim()
                    val cost = o.optDouble("costDollars", 0.0)
                    if (title.isNotEmpty() && cost > 0.0) {
                        add(
                            CapitalImprovementRecord(
                                id = o.optString("id", "cap_$i"),
                                title = title,
                                category = o.optString("category", "OTHER"),
                                completedDateIso = o.optString("completedDateIso", ""),
                                costDollars = roundToCents(cost),
                                contractorOrBrand = o.optString("contractorOrBrand", ""),
                                warrantyExpiresDateIso = o.optString("warrantyExpiresDateIso", ""),
                                receiptUriOrNote = o.optString("receiptUriOrNote", ""),
                                qualifiesIrsSection121Basis = o.optBoolean("qualifiesIrsSection121Basis", true),
                            )
                        )
                    }
                }
            }.sortedByDescending { it.completedDateIso }
        }.getOrDefault(emptyList())
    }

    fun serializeCapitalImprovements(records: List<CapitalImprovementRecord>): String {
        val arr = JSONArray()
        records.forEach { r ->
            val o = JSONObject()
            o.put("id", r.id)
            o.put("title", r.title.trim())
            o.put("category", r.category)
            o.put("completedDateIso", r.completedDateIso.trim())
            o.put("costDollars", roundToCents(r.costDollars))
            o.put("contractorOrBrand", r.contractorOrBrand.trim())
            o.put("warrantyExpiresDateIso", r.warrantyExpiresDateIso.trim())
            o.put("receiptUriOrNote", r.receiptUriOrNote.trim())
            o.put("qualifiesIrsSection121Basis", r.qualifiesIrsSection121Basis)
            arr.put(o)
        }
        return arr.toString()
    }

    // ------------------------------------------------------------------------
    // 1. Homeowner Mode Graduation & Closed-Home Profile Engine
    // ------------------------------------------------------------------------

    fun evaluateHomeownerGraduation(
        isHomeownerModeActive: Boolean,
        rawClosedProfileJson: String?,
        goal: HouseGoalEntity,
        savedProperties: List<SavedPropertyEntity>,
    ): HomeownerGraduationReport {
        val parsed = parseClosedHomeProfile(rawClosedProfileJson)
        val hasCustom = parsed != null && parsed.closedPurchasePriceDollars > 1_000.0
        val defaultPrice = goal.targetHomePrice.coerceAtLeast(50_000.0)
        val defaultLoan = roundToCents(defaultPrice * (1.0 - (goal.downPaymentPercent.coerceIn(0.0, 95.0) / 100.0)))
        val defaultTax = roundToCents(defaultPrice * (goal.propertyTaxRatePercent / 100.0))

        val effective = if (hasCustom && parsed != null) {
            parsed.copy(
                estimatedCurrentValueDollars = if (parsed.estimatedCurrentValueDollars > 1_000.0) {
                    parsed.estimatedCurrentValueDollars
                } else {
                    parsed.closedPurchasePriceDollars
                },
            )
        } else {
            ClosedHomeProfile(
                propertyAddress = savedProperties.firstOrNull()?.address?.takeIf { !it.contains("Sample", ignoreCase = true) }
                    ?: goal.goalName,
                closedDateIso = "",
                closedPurchasePriceDollars = defaultPrice,
                estimatedCurrentValueDollars = defaultPrice,
                initialLoanPrincipalDollars = defaultLoan,
                closedInterestRatePercent = goal.estimatedMortgageRatePercent,
                loanTermYears = goal.loanTermYears.coerceIn(10, 40),
                closedAnnualPropertyTaxDollars = defaultTax,
                closedAnnualHomeInsuranceDollars = goal.homeInsuranceAnnual,
                closedMonthlyHoaDollars = goal.hoaMonthly,
                closedPmiAnnualRatePercent = goal.pmiRatePercent,
                monthlyEscrowCollectedDollars = roundToCents((defaultTax + goal.homeInsuranceAnnual) / 12.0),
                purchaseClosingBasisCostsDollars = roundToCents(defaultPrice * 0.015), // PA 1% transfer + title recording basis estimate
            )
        }

        val pi = computeMonthlyPi(
            principal = effective.initialLoanPrincipalDollars,
            annualRatePercent = effective.closedInterestRatePercent,
            termYears = effective.loanTermYears,
        )
        val initialLtv = if (effective.closedPurchasePriceDollars > 0.0) {
            (effective.initialLoanPrincipalDollars / effective.closedPurchasePriceDollars) * 100.0
        } else 0.0
        val pmiMonthly = if (initialLtv > 80.0 && effective.closedPmiAnnualRatePercent > 0.0) {
            roundToCents((effective.initialLoanPrincipalDollars * (effective.closedPmiAnnualRatePercent / 100.0)) / 12.0)
        } else 0.0
        val escrowMonthly = if (effective.monthlyEscrowCollectedDollars > 1.0) {
            roundToCents(effective.monthlyEscrowCollectedDollars)
        } else {
            roundToCents((effective.closedAnnualPropertyTaxDollars + effective.closedAnnualHomeInsuranceDollars) / 12.0)
        }
        val totalMonthly = roundToCents(pi + pmiMonthly + escrowMonthly + effective.closedMonthlyHoaDollars)

        val headline = if (isHomeownerModeActive) {
            String.format(
                Locale.US,
                "Homeowner Mode Active · %s · $%,.0f/mo PITI+HOA ($%,.2f P&I at %.2f%%).",
                effective.propertyAddress.ifBlank { "My PA Home" },
                totalMonthly,
                pi,
                effective.closedInterestRatePercent,
            )
        } else {
            "Ready for Closing Day: tap \"We Got the Keys!\" anytime to graduate into Homeowner Mode with zero lost checkbook data."
        }

        return HomeownerGraduationReport(
            isHomeownerModeActive = isHomeownerModeActive,
            hasCustomizedClosedLoan = hasCustom,
            effectiveProfile = effective,
            scheduledMonthlyPrincipalAndInterestDollars = pi,
            effectiveMonthlyPmiDollars = pmiMonthly,
            effectiveMonthlyEscrowDollars = escrowMonthly,
            totalMonthlyHousingPaymentDollars = totalMonthly,
            statusHeadline = headline,
        )
    }

    // ------------------------------------------------------------------------
    // 2. Live Mortgage Principal, Extra-Payment Ledger & Real PMI Drop Countdown
    // ------------------------------------------------------------------------

    fun evaluateLiveMortgageEquityAndPmiCountdown(
        profile: ClosedHomeProfile,
        rawExtraPrincipalJson: String?,
        allEligibleTransactions: List<BudgetTransactionEntity>,
        today: LocalDate = LocalDate.now(),
    ): LiveMortgageEquityAndPmiReport {
        val origPrice = profile.closedPurchasePriceDollars.coerceAtLeast(1.0)
        val homeVal = profile.estimatedCurrentValueDollars.takeIf { it > 1_000.0 } ?: origPrice
        val origLoan = profile.initialLoanPrincipalDollars.coerceAtLeast(0.0)
        val termYears = profile.loanTermYears.coerceIn(10, 40)
        val ratePct = profile.closedInterestRatePercent.coerceAtLeast(0.0)
        val monthlyRate = (ratePct / 100.0) / 12.0
        val scheduledPi = computeMonthlyPi(origLoan, ratePct, termYears)

        val closedDate = profile.closedDateIso.takeIf { it.isNotBlank() }?.let {
            runCatching { LocalDate.parse(it) }.getOrNull()
        }
        val monthsElapsed = if (closedDate != null && !closedDate.isAfter(today)) {
            ChronoUnit.MONTHS.between(YearMonth.from(closedDate), YearMonth.from(today)).toInt().coerceIn(0, termYears * 12)
        } else {
            0
        }

        val manualExtras = parseExtraPrincipalLedger(rawExtraPrincipalJson)

        // Detect real mortgage payment transactions from checkbook strictly after closedDate (never sample)
        val mortgageKeywords = listOf("mortgage", "rocket mortgage", "mr cooper", "pennymac", "phfa", "loan payment", "escrow", "diamond mortgage")
        val checkbookMortgageTxs = if (closedDate != null) {
            allEligibleTransactions.filter { tx ->
                tx.type == "EXPENSE" &&
                    !tx.id.contains("sample", ignoreCase = true) &&
                    tx.dateIso >= closedDate.toString() &&
                    (mortgageKeywords.any { kw -> tx.title.contains(kw, ignoreCase = true) } ||
                        tx.note.contains("extra principal", ignoreCase = true))
            }
        } else {
            emptyList()
        }

        // Group manual extra payments by month index from closing (1-based; pre-closing/month 0 applies in Month 1)
        val extrasByMonthIndex = mutableMapOf<Int, Double>()
        manualExtras.forEach { ep ->
            val epDate = runCatching { LocalDate.parse(ep.dateIso) }.getOrNull()
            val idx = if (closedDate != null && epDate != null) {
                (ChronoUnit.MONTHS.between(YearMonth.from(closedDate), YearMonth.from(epDate)).toInt() + 1).coerceAtLeast(1)
            } else {
                1
            }
            extrasByMonthIndex[idx] = (extrasByMonthIndex[idx] ?: 0.0) + ep.amountDollars
        }

        // Baseline simulation WITHOUT extra payments (for interest saved & months shaved comparison)
        var baseBal = origLoan
        var baseMonth = 0
        var baseTotalInterest = 0.0
        while (baseBal > 0.01 && baseMonth < termYears * 12 + 12) {
            baseMonth++
            val interest = baseBal * monthlyRate
            baseTotalInterest += interest
            val prin = (scheduledPi - interest).coerceAtLeast(0.01).coerceAtMost(baseBal)
            baseBal -= prin
        }

        // Live simulation WITH extra principal payments
        val threshold80 = origPrice * 0.80
        val threshold78 = origPrice * 0.78
        var bal = origLoan
        var month = 0
        var totalInterestWithExtra = 0.0
        var elapsedScheduledPrin = 0.0
        var elapsedExtraPrin = 0.0
        var balanceAtCurrentElapsed = origLoan
        var monthReached80: Int? = if (origLoan <= threshold80) 0 else null
        var monthReached78: Int? = if (origLoan <= threshold78) 0 else null

        while (bal > 0.01 && month < termYears * 12 + 12) {
            month++
            val interest = bal * monthlyRate
            totalInterestWithExtra += interest
            val schedPrin = (scheduledPi - interest).coerceAtLeast(0.01).coerceAtMost(bal)
            bal -= schedPrin
            val extraThisMonth = (extrasByMonthIndex[month] ?: 0.0).coerceAtMost(bal)
            bal -= extraThisMonth

            if (month <= monthsElapsed) {
                elapsedScheduledPrin += schedPrin
                elapsedExtraPrin += extraThisMonth
                balanceAtCurrentElapsed = bal
            }
            if (monthReached80 == null && bal <= threshold80) {
                monthReached80 = month
            }
            if (monthReached78 == null && bal <= threshold78) {
                monthReached78 = month
            }
        }
        if (monthsElapsed == 0) {
            // If user logged upfront curtailment in preview mode, reflect it cleanly
            val immediateExtra = manualExtras.sumOf { it.amountDollars }.coerceAtMost(origLoan)
            elapsedExtraPrin = immediateExtra
            balanceAtCurrentElapsed = (origLoan - immediateExtra).coerceAtLeast(0.0)
        }

        val currentBal = roundToCents(balanceAtCurrentElapsed.coerceAtLeast(0.0))
        val currentLtvOrig = if (origPrice > 0.0) roundToCents((currentBal / origPrice) * 100.0) else 0.0
        val currentEquityDollars = roundToCents(homeVal - currentBal)
        val currentEquityPct = if (homeVal > 0.0) roundToCents((currentEquityDollars / homeVal) * 100.0) else 0.0

        val m80 = ((monthReached80 ?: month) - monthsElapsed).coerceAtLeast(0)
        val m78 = ((monthReached78 ?: month) - monthsElapsed).coerceAtLeast(0)
        val anchorDate = closedDate?.plusMonths(monthsElapsed.toLong()) ?: today
        val cancel80Iso = YearMonth.from(anchorDate).plusMonths(m80.toLong()).atDay(1).toString()
        val cancel78Iso = YearMonth.from(anchorDate).plusMonths(m78.toLong()).atDay(1).toString()

        val hasActivePmi = currentBal > threshold78 && profile.closedPmiAnnualRatePercent > 0.0 && origLoan > threshold80
        val monthlyPmi = if (hasActivePmi) {
            roundToCents((origLoan * (profile.closedPmiAnnualRatePercent / 100.0)) / 12.0)
        } else 0.0

        val remainingMonths = (month - monthsElapsed).coerceAtLeast(0)
        val monthsShaved = (baseMonth - month).coerceAtLeast(0)
        val interestSaved = roundToCents((baseTotalInterest - totalInterestWithExtra).coerceAtLeast(0.0))

        val headline = when {
            origLoan <= 0.01 -> "Mortgage Paid in Full — 100% debt-free home equity!"
            hasActivePmi -> String.format(
                Locale.US,
                "LTV %.1f%% · Request PMI drop at 80%% LTV in %d mo (%s) to save $%,.0f/mo (78%% auto-drop %s).",
                currentLtvOrig,
                m80,
                cancel80Iso,
                monthlyPmi,
                cancel78Iso,
            )
            interestSaved > 1.0 -> String.format(
                Locale.US,
                "No PMI · Extra principal saved $%,.0f lifetime interest and shaved %d months off your mortgage!",
                interestSaved,
                monthsShaved,
            )
            else -> String.format(
                Locale.US,
                "No PMI (%.1f%% LTV) · $%,.0f equity (%.1f%%) · %d months remaining.",
                currentLtvOrig,
                currentEquityDollars,
                currentEquityPct,
                remainingMonths,
            )
        }

        return LiveMortgageEquityAndPmiReport(
            initialLoanPrincipalDollars = roundToCents(origLoan),
            currentRemainingPrincipalDollars = currentBal,
            homeValueForEquityDollars = roundToCents(homeVal),
            currentHomeEquityDollars = currentEquityDollars,
            currentHomeEquityPercent = currentEquityPct,
            currentLtvPercent = currentLtvOrig,
            monthsElapsedSinceClosing = monthsElapsed,
            cumulativeScheduledPrincipalPaidDollars = roundToCents(elapsedScheduledPrin),
            cumulativeExtraPrincipalPaidDollars = roundToCents(elapsedExtraPrin),
            extraPaymentsLedger = manualExtras,
            detectedCheckbookMortgagePaymentsCount = checkbookMortgageTxs.size,
            hasActivePmi = hasActivePmi,
            monthlyPmiDollars = monthlyPmi,
            monthsUntil80LtvRequestCancel = m80,
            projected80LtvCancelDateIso = cancel80Iso,
            monthsUntil78LtvAutoCancel = m78,
            projected78LtvAutoCancelDateIso = cancel78Iso,
            remainingMonthsToFullPayoff = remainingMonths,
            monthsShavedByExtraPrincipal = monthsShaved,
            lifetimeInterestSavedByExtraPrincipalDollars = interestSaved,
            statusHeadline = headline,
        )
    }

    // ------------------------------------------------------------------------
    // 3. Annual Escrow Shortage / Surplus Early-Warning Tracker (RESPA)
    // ------------------------------------------------------------------------

    fun evaluateAnnualEscrowShortageSurplusTracker(
        actualAnnualPropertyTaxDollars: Double,
        actualAnnualInsuranceDollars: Double,
        currentMonthlyEscrowCollectedDollars: Double,
    ): EscrowShortageSurplusReport {
        val tax = roundToCents(actualAnnualPropertyTaxDollars.coerceAtLeast(0.0))
        val ins = roundToCents(actualAnnualInsuranceDollars.coerceAtLeast(0.0))
        val totalDisbursement = roundToCents(tax + ins)
        val requiredBaseMonthly = roundToCents(totalDisbursement / 12.0)
        val respaCushion = roundToCents(requiredBaseMonthly * 2.0) // Federal RESPA max 1/6th (2-month) cushion

        val collectedMonthly = if (currentMonthlyEscrowCollectedDollars > 1.0) {
            roundToCents(currentMonthlyEscrowCollectedDollars)
        } else {
            requiredBaseMonthly
        }
        val annualCollected = roundToCents(collectedMonthly * 12.0)
        val surplusOrShortage = roundToCents(annualCollected - totalDisbursement)

        val shortageSpreadMonthly = if (surplusOrShortage < -12.0) {
            roundToCents((-surplusOrShortage) / 12.0)
        } else {
            0.0
        }
        val nextYearMonthlyEscrow = roundToCents(requiredBaseMonthly + shortageSpreadMonthly)
        val monthlyPitiDelta = roundToCents(nextYearMonthlyEscrow - collectedMonthly)

        val (code, label, headline) = when {
            surplusOrShortage < -50.0 -> Triple(
                "SHORTAGE_WARNING",
                "Escrow Shortage Warning",
                String.format(
                    Locale.US,
                    "Early Warning: PA tax + HO-3 bills exceed annual escrow by $%,.0f. Expect PITI to rise +$%,.2f/mo next escrow analysis (or pay $%,.0f lump sum).",
                    -surplusOrShortage,
                    monthlyPitiDelta.coerceAtLeast(0.0),
                    -surplusOrShortage,
                )
            )
            surplusOrShortage >= 50.0 -> Triple(
                "SURPLUS_REFUND",
                "RESPA Surplus Refund Due",
                String.format(
                    Locale.US,
                    "Escrow Surplus: +$%,.0f above PA tax + insurance bills (RESPA requires servicers to refund surpluses >= $50)!",
                    surplusOrShortage,
                )
            )
            else -> Triple(
                "ON_TRACK",
                "Escrow Balanced",
                String.format(
                    Locale.US,
                    "Escrow On Track: $%,.2f/mo collected matches $%,.0f/yr PA taxes + HO-3 insurance (RESPA 2-mo cushion $%,.0f).",
                    collectedMonthly,
                    totalDisbursement,
                    respaCushion,
                )
            )
        }

        return EscrowShortageSurplusReport(
            actualAnnualPropertyTaxDollars = tax,
            actualAnnualInsuranceDollars = ins,
            totalAnnualEscrowDisbursementDollars = totalDisbursement,
            requiredBaseMonthlyEscrowDollars = requiredBaseMonthly,
            respaTwoMonthCushionDollars = respaCushion,
            currentMonthlyEscrowCollectedDollars = collectedMonthly,
            annualEscrowCollectedDollars = annualCollected,
            annualSurplusOrShortageDollars = surplusOrShortage,
            projectedShortageSpreadMonthlyDollars = shortageSpreadMonthly,
            projectedNextYearMonthlyEscrowDollars = nextYearMonthlyEscrow,
            nextYearMonthlyPitiDeltaDollars = monthlyPitiDelta,
            verdictCode = code,
            verdictLabel = label,
            statusHeadline = headline,
        )
    }

    // ------------------------------------------------------------------------
    // 4. Home Systems Lifespan & 1% Maintenance CapEx Vault
    // ------------------------------------------------------------------------

    private data class SystemCatalogSpec(
        val key: String,
        val title: String,
        val lifespanYears: Int,
        val defaultPaCostDollars: Double,
    )

    private val SYSTEM_CATALOG = listOf(
        SystemCatalogSpec("ROOF", "Architectural Shingle Roof & Flashing", 25, 13_500.0),
        SystemCatalogSpec("HVAC", "Central Furnace / Heat Pump & AC", 16, 9_200.0),
        SystemCatalogSpec("WATER_HEATER", "Hot Water Heater", 11, 2_100.0),
        SystemCatalogSpec("WINDOWS_EXTERIOR", "Windows, Siding & Gutters", 25, 11_000.0),
        SystemCatalogSpec("APPLIANCES", "Kitchen & Laundry Appliances", 12, 4_200.0),
        SystemCatalogSpec("PLUMBING_SEPTIC_WELL", "Main Sewer/Septic, Sump & Plumbing", 20, 5_500.0),
    )

    fun evaluateHomeSystemsCapExVault(
        homeValueDollars: Double,
        availableMaintenanceReserveCashDollars: Double,
        rawSystemsJson: String?,
        currentYear: Int = LocalDate.now().year,
    ): HomeSystemsCapExReport {
        val homeVal = homeValueDollars.coerceAtLeast(100_000.0)
        val onePctAnnual = roundToCents(homeVal * 0.01)
        val onePctMonthly = roundToCents(onePctAnnual / 12.0)
        val reserve = roundToCents(availableMaintenanceReserveCashDollars.coerceAtLeast(0.0))
        val coveragePct = if (onePctAnnual > 0.0) ((reserve / onePctAnnual) * 100.0).toInt().coerceIn(0, 999) else 0

        val configured = parseHomeSystemsConfig(rawSystemsJson)
        val rows = SYSTEM_CATALOG.map { spec ->
            val cfg = configured[spec.key]
            val cost = if (cfg != null && cfg.customReplacementCostDollars > 100.0) {
                roundToCents(cfg.customReplacementCostDollars)
            } else {
                spec.defaultPaCostDollars
            }
            val yr = cfg?.installYear?.takeIf { it in 1950..currentYear }
            if (yr == null) {
                HomeSystemCapExRow(
                    systemKey = spec.key,
                    title = spec.title,
                    expectedLifespanYears = spec.lifespanYears,
                    installYear = null,
                    ageYears = null,
                    remainingYearsEstimate = null,
                    replacementCostDollars = cost,
                    recommendedMonthlySinkingDollars = roundToCents(cost / (spec.lifespanYears * 12.0)),
                    healthCode = "UNSET",
                    healthBadge = "Set Install Year",
                )
            } else {
                val age = (currentYear - yr).coerceAtLeast(0)
                val rem = (spec.lifespanYears - age).coerceAtLeast(0)
                val monthsLeft = (rem * 12).coerceAtLeast(12)
                val monthlySink = roundToCents(cost / monthsLeft.toDouble())
                val (hCode, hBadge) = when {
                    rem == 0 -> "DUE_NOW" to "End-of-Life (${age}y)"
                    rem <= 3 -> "WATCH_3YR" to "$rem yr left"
                    else -> "HEALTHY" to "$rem yr left"
                }
                HomeSystemCapExRow(
                    systemKey = spec.key,
                    title = spec.title,
                    expectedLifespanYears = spec.lifespanYears,
                    installYear = yr,
                    ageYears = age,
                    remainingYearsEstimate = rem,
                    replacementCostDollars = cost,
                    recommendedMonthlySinkingDollars = monthlySink,
                    healthCode = hCode,
                    healthBadge = hBadge,
                )
            }
        }

        val urgentCount = rows.count { it.healthCode == "DUE_NOW" || it.healthCode == "WATCH_3YR" }
        val configuredSinkMonthly = roundToCents(
            rows.filter { it.installYear != null }.sumOf { it.recommendedMonthlySinkingDollars }
        )

        val headline = when {
            urgentCount > 0 ->
                "CapEx Alert: $urgentCount home system(s) within 3 years of replacement. Target $onePctMonthly/mo (1% rule) in Diamond Home Maintenance."
            rows.any { it.installYear != null } ->
                String.format(
                    Locale.US,
                    "All configured systems healthy · 1%% CapEx guideline = $%,.0f/mo ($%,.0f/yr) · Reserve covers %d%% of 1-yr target.",
                    onePctMonthly,
                    onePctAnnual,
                    coveragePct,
                )
            else ->
                String.format(
                    Locale.US,
                    "1%% PA Home Maintenance Rule: set aside $%,.0f/mo ($%,.0f/yr). Enter install years from your inspection report to track exact system lifespans.",
                    onePctMonthly,
                    onePctAnnual,
                )
        }

        return HomeSystemsCapExReport(
            homeValueDollars = roundToCents(homeVal),
            recommendedOnePercentAnnualCapExDollars = onePctAnnual,
            recommendedOnePercentMonthlyCapExDollars = onePctMonthly,
            availableMaintenanceReserveCashDollars = reserve,
            reserveCoveragePercentOfAnnualTarget = coveragePct,
            systems = rows,
            urgentSystemsWithin3YearsCount = urgentCount,
            totalConfiguredMonthlySinkingDollars = configuredSinkMonthly,
            statusHeadline = headline,
        )
    }

    // ------------------------------------------------------------------------
    // 5. Capital-Improvement Cost-Basis & Warranty Receipt Vault (IRS Sec 121)
    // ------------------------------------------------------------------------

    fun evaluateCapitalImprovementAndWarrantyVault(
        profile: ClosedHomeProfile,
        filingStatus: String,
        rawImprovementsJson: String?,
        today: LocalDate = LocalDate.now(),
    ): CapitalImprovementAndWarrantyReport {
        val records = parseCapitalImprovements(rawImprovementsJson)
        val origPrice = roundToCents(profile.closedPurchasePriceDollars.coerceAtLeast(0.0))
        val closingBasis = roundToCents(profile.purchaseClosingBasisCostsDollars.coerceAtLeast(0.0))
        val qualifiedTotal = roundToCents(
            records.filter { it.qualifiesIrsSection121Basis }.sumOf { it.costDollars }
        )
        val adjustedBasis = roundToCents(origPrice + closingBasis + qualifiedTotal)
        val sec121Exclusion = if (filingStatus.equals("MARRIED_JOINT", ignoreCase = true)) 500_000.0 else 250_000.0
        val taxFreeSaleCeiling = roundToCents(adjustedBasis + sec121Exclusion)

        var activeWarranties = 0
        var expiring60d = 0
        records.forEach { r ->
            val expDate = r.warrantyExpiresDateIso.takeIf { it.isNotBlank() }?.let {
                runCatching { LocalDate.parse(it) }.getOrNull()
            }
            if (expDate != null && !expDate.isBefore(today)) {
                activeWarranties++
                val days = ChronoUnit.DAYS.between(today, expDate)
                if (days in 0..60) expiring60d++
            }
        }

        val headline = when {
            expiring60d > 0 ->
                "Warranty Alert: $expiring60d home improvement warranty expires within 60 days! Inspect work before coverage ends."
            records.isNotEmpty() ->
                String.format(
                    Locale.US,
                    "%d logged upgrade(s) (+$%,.0f IRS basis) -> Adjusted Cost Basis $%,.0f (tax-free sale ceiling $%,.0f under Sec. 121).",
                    records.size,
                    qualifiedTotal,
                    adjustedBasis,
                    taxFreeSaleCeiling,
                )
            else ->
                String.format(
                    Locale.US,
                    "Baseline IRS Cost Basis: $%,.0f. Log real roof, HVAC, kitchen, or deck upgrades here to track warranties and step up your tax-free basis.",
                    adjustedBasis,
                )
        }

        return CapitalImprovementAndWarrantyReport(
            records = records,
            originalPurchasePriceDollars = origPrice,
            eligiblePurchaseClosingBasisDollars = closingBasis,
            qualifiedImprovementsTotalDollars = qualifiedTotal,
            adjustedIrsCostBasisDollars = adjustedBasis,
            section121ExclusionLimitDollars = sec121Exclusion,
            taxFreeSalePriceCeilingDollars = taxFreeSaleCeiling,
            activeWarrantiesCount = activeWarranties,
            warrantiesExpiringWithin60DaysCount = expiring60d,
            statusHeadline = headline,
        )
    }

    // ------------------------------------------------------------------------
    // 6. Homeowner Itemized Tax-Shield Tracker (Form 1098 + SALT vs. Standard)
    // ------------------------------------------------------------------------

    fun evaluateHomeownerItemizedTaxShield(
        profile: ClosedHomeProfile,
        liveRemainingPrincipalDollars: Double,
        grossAnnualIncomeDollars: Double,
        paLocalEitPercent: Double,
        filingStatus: String,
        marginalFederalBracketPercent: Double,
        charitableAnnualDollars: Double,
        saltCapDollars: Double = 10_000.0,
    ): HomeownerTaxShieldReport {
        val isMarried = filingStatus.equals("MARRIED_JOINT", ignoreCase = true)
        val cleanStatus = if (isMarried) "MARRIED_JOINT" else "SINGLE"
        val standardDeduction = if (isMarried) 30_000.0 else 15_000.0
        val bracket = marginalFederalBracketPercent.coerceIn(10.0, 37.0)

        // IRS Form 1098 acquisition debt interest limit ($750,000 cap)
        val balanceForInterest = liveRemainingPrincipalDollars.takeIf { it > 0.0 }
            ?: profile.initialLoanPrincipalDollars.coerceAtLeast(0.0)
        val deductibleDebtRatio = if (balanceForInterest > 750_000.0) {
            750_000.0 / balanceForInterest
        } else 1.0
        val rawAnnualInterest = balanceForInterest * (profile.closedInterestRatePercent.coerceAtLeast(0.0) / 100.0)
        val deductible1098Interest = roundToCents(rawAnnualInterest * deductibleDebtRatio)

        // PA State (3.07%) + PA Municipal EIT + PA Property Taxes -> SALT
        val paStateAndLocalIncomeTax = grossAnnualIncomeDollars.coerceAtLeast(0.0) *
            ((3.07 + paLocalEitPercent.coerceAtLeast(0.0)) / 100.0)
        val rawSalt = roundToCents(profile.closedAnnualPropertyTaxDollars.coerceAtLeast(0.0) + paStateAndLocalIncomeTax)
        val cleanSaltCap = saltCapDollars.coerceIn(5_000.0, 100_000.0)
        val deductibleSalt = roundToCents(rawSalt.coerceAtMost(cleanSaltCap))

        val charity = roundToCents(charitableAnnualDollars.coerceAtLeast(0.0))
        val totalItemized = roundToCents(deductible1098Interest + deductibleSalt + charity)
        val itemizingWins = totalItemized > standardDeduction
        val incrementalAboveStd = roundToCents((totalItemized - standardDeduction).coerceAtLeast(0.0))
        val annualTaxSaved = roundToCents(incrementalAboveStd * (bracket / 100.0))
        val monthlyTaxShield = roundToCents(annualTaxSaved / 12.0)

        val headline = if (itemizingWins) {
            String.format(
                Locale.US,
                "Itemizing Wins by +$%,.0f over Standard Deduction -> saves $%,.0f/yr ($%,.0f/mo effective PITI tax shield at %.0f%% bracket)!",
                incrementalAboveStd,
                annualTaxSaved,
                monthlyTaxShield,
                bracket,
            )
        } else {
            String.format(
                Locale.US,
                "%s Standard Deduction ($%,.0f) beats Itemized ($%,.0f) by $%,.0f — don't let sales pitches overpromise a mortgage tax write-off!",
                if (isMarried) "Married" else "Single",
                standardDeduction,
                totalItemized,
                standardDeduction - totalItemized,
            )
        }

        return HomeownerTaxShieldReport(
            filingStatus = cleanStatus,
            marginalFederalBracketPercent = bracket,
            deductibleForm1098InterestDollars = deductible1098Interest,
            rawPaPropertyAndIncomeSaltDollars = rawSalt,
            appliedSaltCapDollars = cleanSaltCap,
            deductibleSaltDollars = deductibleSalt,
            charitableDeductionsDollars = charity,
            totalItemizedDeductionsDollars = totalItemized,
            standardDeductionDollars = standardDeduction,
            itemizingWins = itemizingWins,
            incrementalDeductionAboveStandardDollars = incrementalAboveStd,
            annualFederalTaxSavedByHomeownershipDollars = annualTaxSaved,
            monthlyEffectivePitiTaxShieldDollars = monthlyTaxShield,
            statusHeadline = headline,
        )
    }

    // ------------------------------------------------------------------------
    // 7. Closed-Loan Refinance Autopilot Watch
    // ------------------------------------------------------------------------

    fun evaluateClosedLoanRefinanceAutopilot(
        profile: ClosedHomeProfile,
        liveRemainingPrincipalDollars: Double,
        remainingMonthsOnLoan: Int,
        liveMarket30YrRatePercent: Double?,
        liveRateDateLabel: String?,
        fallbackWatchedRatePercent: Double,
        estimatedRefiClosingCostsDollars: Double,
        targetMin24MoNetSavingsDollars: Double = 1_500.0,
    ): ClosedLoanRefiAutopilotReport {
        val closedRate = profile.closedInterestRatePercent.coerceAtLeast(0.0)
        val watchedRate = (liveMarket30YrRatePercent?.takeIf { it > 1.0 } ?: fallbackWatchedRatePercent).coerceIn(1.0, 15.0)
        val sourceLabel = if (liveMarket30YrRatePercent != null && liveMarket30YrRatePercent > 1.0) {
            "Freddie Mac Live (${liveRateDateLabel?.ifBlank { "Latest" } ?: "Latest"})"
        } else {
            "Watched Refi Target Rate"
        }

        val principal = (liveRemainingPrincipalDollars.takeIf { it > 1_000.0 } ?: profile.initialLoanPrincipalDollars)
            .coerceAtLeast(0.0)
        val remYears = if (remainingMonthsOnLoan > 12) {
            ((remainingMonthsOnLoan + 6) / 12).coerceIn(10, 30)
        } else {
            profile.loanTermYears.coerceIn(10, 30)
        }

        val currentPi = computeMonthlyPi(principal, closedRate, remYears)
        val refiPi = computeMonthlyPi(principal, watchedRate, remYears)
        val monthlySavings = roundToCents((currentPi - refiPi).coerceAtLeast(0.0))
        val closingCosts = roundToCents(estimatedRefiClosingCostsDollars.coerceAtLeast(0.0))

        val breakEvenMonths = if (monthlySavings > 1.0) {
            kotlin.math.ceil(closingCosts / monthlySavings).toInt().coerceAtLeast(1)
        } else {
            999
        }
        val net24 = roundToCents((monthlySavings * 24.0) - closingCosts)
        val net60 = roundToCents((monthlySavings * 60.0) - closingCosts)
        val threshold = roundToCents(targetMin24MoNetSavingsDollars.coerceAtLeast(0.0))

        val triggers = monthlySavings > 10.0 && breakEvenMonths <= 24 && net24 >= threshold
        val verdict = when {
            triggers -> "REFI_GREEN_LIGHT"
            monthlySavings > 25.0 && breakEvenMonths <= 36 -> "WATCHING_CLOSE"
            else -> "HOLD_CURRENT_RATE"
        }

        val headline = when (verdict) {
            "REFI_GREEN_LIGHT" -> String.format(
                Locale.US,
                "Refi Autopilot GREEN LIGHT: %.2f%% -> %.2f%% saves $%,.0f/mo, breaks even in %d mo, and nets +$%,.0f in 24 months!",
                closedRate,
                watchedRate,
                monthlySavings,
                breakEvenMonths,
                net24,
            )
            "WATCHING_CLOSE" -> String.format(
                Locale.US,
                "Getting Close: %.2f%% saves $%,.0f/mo (%d-mo break-even, 24-mo net %s$%,.0f vs. $%,.0f trigger).",
                watchedRate,
                monthlySavings,
                breakEvenMonths,
                if (net24 >= 0) "+" else "-",
                kotlin.math.abs(net24),
                threshold,
            )
            else -> String.format(
                Locale.US,
                "Hold Current %.2f%% Loan: market/target rate %.2f%% does not yet beat closing costs ($%,.0f) within 24 months.",
                closedRate,
                watchedRate,
                closingCosts,
            )
        }

        return ClosedLoanRefiAutopilotReport(
            closedInterestRatePercent = closedRate,
            watchedMarketRatePercent = watchedRate,
            rateSourceLabel = sourceLabel,
            liveRemainingPrincipalDollars = roundToCents(principal),
            remainingTermYearsUsed = remYears,
            currentMonthlyPiDollars = currentPi,
            refinancedMonthlyPiDollars = refiPi,
            monthlyPaymentSavingsDollars = monthlySavings,
            estimatedRefiClosingCostsDollars = closingCosts,
            breakEvenMonths = breakEvenMonths,
            net24MonthSavingsDollars = net24,
            net60MonthSavingsDollars = net60,
            targetMin24MoNetSavingsDollars = threshold,
            triggersAutopilotAlert = triggers,
            verdictCode = verdict,
            statusHeadline = headline,
        )
    }
}
