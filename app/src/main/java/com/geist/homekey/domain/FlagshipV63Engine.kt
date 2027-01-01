package com.geist.homekey.domain

import com.geist.homekey.data.BudgetCategoryEntity
import com.geist.homekey.data.BudgetTransactionEntity
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.time.LocalDate
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

// ============================================================================
// CHAPTER 2 · WAVE 8 (v6.3.0)
// YEAR-ROUND PA / FEDERAL TAX & PAYCHECK WITHHOLDING PRECISION
// 1. Mid-Year Paycheck W-4 Withholding & Refund vs. Owed Projector
// 2. PA State (3.07%) & Township Act 32 Local EIT Withholding Auditor
// 3. HSA / FSA Eligible Medical Expense & Deductible Vault
// 4. Charitable Cash & Non-Cash Donation Receipt Tracker (Form 8283 / Sched A)
// 5. Side-Income / 1099 Safe-Harbor Tax Set-Aside Calculator (Fed+SE+PA+EIT)
// 6. 1-Tap Annual CPA & Tax-Prep 6-File .zip Bundle Exporter
// ============================================================================

data class PaTaxWithholdingConfig(
    val filingStatus: String = "SINGLE", // SINGLE | MARRIED_JOINT
    val paychecksPerYear: Int = 26,
    val grossAnnualW2WagesDollars: Double = 92_000.0,
    val annualPreTax401kDollars: Double = 5_520.0,
    val annualPreTaxHsaSection125Dollars: Double = 2_400.0,
    val perPaycheckFedWithheldDollars: Double = 445.0,
    val perPaycheckPaStateWithheldDollars: Double = 105.0,
    val residentTownshipLocalEitPercent: Double = 1.25, // e.g. Boyertown / Montco / Berks school+township
    val employerWithheldLocalEitPercent: Double = 1.00, // e.g. workplace township withheld 1.0%
    val annualHealthDeductibleTargetDollars: Double = 3_200.0,
    val sideIncomeGross1099AnnualDollars: Double = 0.0,
    val sideIncomeDeductibleExpensesDollars: Double = 0.0,
)

// 1. Mid-Year Paycheck W-4 Withholding & Refund vs. Owed Projector
data class MidYearW4WithholdingReport(
    val filingStatus: String,
    val paychecksPerYear: Int,
    val grossAnnualW2Dollars: Double,
    val federalAdjustedGrossDollars: Double,
    val appliedDeductionDollars: Double,
    val usesItemizedDeduction: Boolean,
    val taxableFederalIncomeDollars: Double,
    val projectedAnnualFederalTaxDollars: Double,
    val projectedAnnualFederalWithheldDollars: Double,
    val projectedRefundOrOwedDollars: Double, // + = refund, - = owed in April
    val effectiveFederalTaxRatePercent: Double,
    val marginalFederalBracketPercent: Double,
    val recommendedPerPaycheckW4AdjustmentDollars: Double,
    val verdictCode: String, // DIALED_IN_SAFE_HARBOR | OVER_WITHHELD_LARGE_REFUND | UNDER_WITHHELD_TAX_BILL
    val statusHeadline: String,
)

// 2. PA State (3.07%) & Township Act 32 Local EIT Withholding Auditor
data class PaStateAndLocalEitAuditReport(
    val paTaxableWagesDollars: Double, // PA taxes 401(k) contributions at 3.07%; Sec. 125 HSA/medical is exempt!
    val exactPaState307TaxDollars: Double,
    val projectedPaStateWithheldDollars: Double,
    val paStateGapDollars: Double, // + = overwithheld, - = shortfall owed on PA-40
    val residentLocalEitPercent: Double,
    val employerWithheldLocalEitPercent: Double,
    val exactResidentLocalEitDollars: Double,
    val projectedEmployerLocalEitWithheldDollars: Double,
    val localEitAct32GapDollars: Double, // - = shortfall owed to Berkheimer / Keystone Collections!
    val perPaycheckLocalEitReserveNeededDollars: Double,
    val hasLocalEitMismatchWarning: Boolean,
    val statusHeadline: String,
)

// 3. HSA / FSA Eligible Medical Expense & Deductible Vault
data class HsaMedicalVaultRecord(
    val id: String,
    val dateIso: String,
    val providerName: String,
    val category: String, // MEDICAL | PHARMACY | DENTAL | VISION
    val amountDollars: Double,
    val reimbursementStatus: String = "UNREIMBURSED_SHOEBOX", // UNREIMBURSED_SHOEBOX | REIMBURSED
    val sourceLabel: String = "MANUAL", // MANUAL | CHECKBOOK_AUTO
)

data class HsaMedicalVaultReport(
    val records: List<HsaMedicalVaultRecord>,
    val totalEligibleMedicalYtdDollars: Double,
    val unreimbursedHsaShoeboxBankDollars: Double,
    val reimbursedYtdDollars: Double,
    val annualDeductibleTargetDollars: Double,
    val deductibleProgressPercent: Double,
    val autoDetectedCheckbookCount: Int,
    val csvExportText: String,
    val statusHeadline: String,
)

// 4. Charitable Cash & Non-Cash Donation Receipt Tracker
data class CharitableDonationRecord(
    val id: String,
    val dateIso: String,
    val charityName: String,
    val donationType: String, // CASH | NON_CASH_GOODS
    val amountDollars: Double,
    val hasWrittenReceiptOnFile: Boolean = true,
    val itemsNote: String = "",
)

data class CharitableDonationTrackerReport(
    val records: List<CharitableDonationRecord>,
    val cashDonationsTotalDollars: Double,
    val nonCashDonationsTotalDollars: Double,
    val totalCharitableDollars: Double,
    val requiresWritten250AcknowledgmentCount: Int,
    val requiresIrsForm8283NonCashOver500: Boolean,
    val combinedScheduleAItemizedDollars: Double,
    val standardDeductionDollars: Double,
    val itemizingUnlocksExtraDeductionDollars: Double,
    val estimatedFederalTaxSavedByItemizingDollars: Double,
    val csvExportText: String,
    val statusHeadline: String,
)

// 5. Side-Income / 1099 Safe-Harbor Tax Set-Aside Calculator
data class SideIncome1099SafeHarborReport(
    val gross1099IncomeDollars: Double,
    val deductibleExpensesDollars: Double,
    val netScheduleCProfitDollars: Double,
    val selfEmploymentTax153Dollars: Double,
    val federalIncomeTaxOn1099Dollars: Double,
    val paStateTax307Dollars: Double,
    val paLocalEitTaxDollars: Double,
    val totalAnnualTaxReserveNeededDollars: Double,
    val quarterlyEstimatedVoucherDollars: Double,
    val recommendedSafeHarborSetAsidePercent: Double,
    val nextQuarterlyDueDateLabel: String,
    val statusHeadline: String,
)

// 6. 1-Tap Annual CPA & Tax-Prep .zip Bundle Summary
data class CpaTaxBundleExportSummary(
    val taxYear: String,
    val bundledFileNames: List<String>,
    val checkbookCategorizedTxCount: Int,
    val statusHeadline: String,
)

data class Wave8PaTaxPrecisionBundle(
    val config: PaTaxWithholdingConfig,
    val w4WithholdingReport: MidYearW4WithholdingReport,
    val paStateAndLocalEitReport: PaStateAndLocalEitAuditReport,
    val hsaMedicalVaultReport: HsaMedicalVaultReport,
    val charitableTrackerReport: CharitableDonationTrackerReport,
    val sideIncome1099Report: SideIncome1099SafeHarborReport,
    val cpaBundleSummary: CpaTaxBundleExportSummary,
)

object FlagshipV63Engine {

    private const val PA_FLAT_INCOME_TAX_RATE = 0.0307

    private val MEDICAL_CHECKBOOK_KEYWORDS = listOf(
        "CVS", "WALGREENS", "RITE AID", "PHARMACY", "QUEST DIAG", "LABCORP",
        "DENTAL", "DENTIST", "ORTHODONT", "VISION", "OPTOMETR", "EYECARE",
        "URGENT CARE", "PATIENT FIRST", "ST LUKE", "LEHIGH VALLEY HEALTH",
        "PENN MED", "UPMC", "JEFFERSON HEALTH", "TOWER HEALTH", "DERMATOL",
        "PEDIATRIC", "HOSPITAL", "CLINIC", "MEDICAL",
    )

    private val SIDE_GIG_CHECKBOOK_KEYWORDS = listOf(
        "1099", "STRIPE", "SQUARE", "UPWORK", "FIVERR", "ETSY", "CONSULTING",
        "FREELANCE", "CONTRACTOR PAY", "SIDE GIG", "UBER DRIVER", "DOORDASH DASHER",
    )

    fun parsePaTaxConfig(
        rawJson: String?,
        fallbackGrossAnnualIncome: Double = 0.0,
        fallbackLocalEitPct: Double = 1.0,
    ): PaTaxWithholdingConfig {
        val defaultGross = fallbackGrossAnnualIncome.takeIf { it > 10_000.0 } ?: 92_000.0
        if (rawJson.isNullOrBlank() || rawJson == "{}") {
            return PaTaxWithholdingConfig(
                grossAnnualW2WagesDollars = defaultGross,
                perPaycheckPaStateWithheldDollars = ((defaultGross * PA_FLAT_INCOME_TAX_RATE) / 26.0),
                residentTownshipLocalEitPercent = fallbackLocalEitPct.takeIf { it > 0.0 } ?: 1.25,
                employerWithheldLocalEitPercent = 1.00,
            )
        }
        return runCatching {
            val o = JSONObject(rawJson)
            PaTaxWithholdingConfig(
                filingStatus = o.optString("filingStatus", "SINGLE"),
                paychecksPerYear = o.optInt("paychecksPerYear", 26).coerceIn(12, 52),
                grossAnnualW2WagesDollars = o.optDouble("grossAnnualW2WagesDollars", defaultGross).coerceAtLeast(0.0),
                annualPreTax401kDollars = o.optDouble("annualPreTax401kDollars", 5_520.0).coerceAtLeast(0.0),
                annualPreTaxHsaSection125Dollars = o.optDouble("annualPreTaxHsaSection125Dollars", 2_400.0).coerceAtLeast(0.0),
                perPaycheckFedWithheldDollars = o.optDouble("perPaycheckFedWithheldDollars", 445.0).coerceAtLeast(0.0),
                perPaycheckPaStateWithheldDollars = o.optDouble("perPaycheckPaStateWithheldDollars", 105.0).coerceAtLeast(0.0),
                residentTownshipLocalEitPercent = o.optDouble("residentTownshipLocalEitPercent", 1.25).coerceIn(0.0, 5.0),
                employerWithheldLocalEitPercent = o.optDouble("employerWithheldLocalEitPercent", 1.00).coerceIn(0.0, 5.0),
                annualHealthDeductibleTargetDollars = o.optDouble("annualHealthDeductibleTargetDollars", 3_200.0).coerceAtLeast(250.0),
                sideIncomeGross1099AnnualDollars = o.optDouble("sideIncomeGross1099AnnualDollars", 0.0).coerceAtLeast(0.0),
                sideIncomeDeductibleExpensesDollars = o.optDouble("sideIncomeDeductibleExpensesDollars", 0.0).coerceAtLeast(0.0),
            )
        }.getOrDefault(PaTaxWithholdingConfig(grossAnnualW2WagesDollars = defaultGross))
    }

    fun serializePaTaxConfig(cfg: PaTaxWithholdingConfig): String = JSONObject().apply {
        put("filingStatus", cfg.filingStatus)
        put("paychecksPerYear", cfg.paychecksPerYear)
        put("grossAnnualW2WagesDollars", cfg.grossAnnualW2WagesDollars)
        put("annualPreTax401kDollars", cfg.annualPreTax401kDollars)
        put("annualPreTaxHsaSection125Dollars", cfg.annualPreTaxHsaSection125Dollars)
        put("perPaycheckFedWithheldDollars", cfg.perPaycheckFedWithheldDollars)
        put("perPaycheckPaStateWithheldDollars", cfg.perPaycheckPaStateWithheldDollars)
        put("residentTownshipLocalEitPercent", cfg.residentTownshipLocalEitPercent)
        put("employerWithheldLocalEitPercent", cfg.employerWithheldLocalEitPercent)
        put("annualHealthDeductibleTargetDollars", cfg.annualHealthDeductibleTargetDollars)
        put("sideIncomeGross1099AnnualDollars", cfg.sideIncomeGross1099AnnualDollars)
        put("sideIncomeDeductibleExpensesDollars", cfg.sideIncomeDeductibleExpensesDollars)
    }.toString()

    fun evaluateWave8PaTaxPrecision(
        allEligibleTransactions: List<BudgetTransactionEntity>,
        categories: List<BudgetCategoryEntity>,
        rawTaxConfigJson: String? = "{}",
        rawHsaVaultJson: String? = "[]",
        rawCharitableJson: String? = "[]",
        fallbackGrossAnnualIncome: Double = 0.0,
        fallbackLocalEitPct: Double = 1.0,
        form1098MortgageInterestDollars: Double = 0.0,
        deductibleSaltDollars: Double = 10_000.0,
        taxYearOverride: String? = null,
        today: LocalDate = LocalDate.now(),
    ): Wave8PaTaxPrecisionBundle {
        val realTxs = allEligibleTransactions.filter { SmartCheckbookBudgetEngine.isRealNonSampleTransaction(it) }
        val cfg = parsePaTaxConfig(rawTaxConfigJson, fallbackGrossAnnualIncome, fallbackLocalEitPct)
        val activeTaxYear = taxYearOverride?.takeIf { it.length == 4 }
            ?: realTxs.mapNotNull { it.dateIso.take(4).takeIf { y -> y.length == 4 } }.maxOrNull()
            ?: today.year.toString()

        val charitableRep = evaluateCharitableDonationTracker(
            rawCharitableJson = rawCharitableJson,
            filingStatus = cfg.filingStatus,
            form1098MortgageInterestDollars = form1098MortgageInterestDollars,
            deductibleSaltDollars = deductibleSaltDollars,
            marginalBracketGuessPct = 22.0,
        )

        val w4Rep = evaluateMidYearW4Withholding(
            cfg = cfg,
            scheduleAItemizedDollars = charitableRep.combinedScheduleAItemizedDollars,
        )

        val paEitRep = evaluatePaStateAndLocalEitAudit(cfg = cfg)

        val hsaRep = evaluateHsaMedicalVault(
            rawHsaJson = rawHsaVaultJson,
            realTransactions = realTxs,
            taxYear = activeTaxYear,
            deductibleTargetDollars = cfg.annualHealthDeductibleTargetDollars,
        )

        val sideRep = evaluateSideIncome1099SafeHarbor(
            cfg = cfg,
            realTransactions = realTxs,
            taxYear = activeTaxYear,
            marginalFederalBracketPct = w4Rep.marginalFederalBracketPercent,
            today = today,
        )

        val yearTxCount = realTxs.count { it.dateIso.startsWith(activeTaxYear) }
        val files = listOf(
            "01_Executive_CPA_Cover_Sheet_$activeTaxYear.md",
            "02_HYSA_1099_INT_Dividend_Summary_$activeTaxYear.txt",
            "03_PA_Homeowner_Form1098_SALT_Energy25C_$activeTaxYear.md",
            "04_HSA_FSA_Medical_Receipts_$activeTaxYear.csv",
            "05_Charitable_Donations_ScheduleA_$activeTaxYear.csv",
            "06_Categorized_Checkbook_Ledger_$activeTaxYear.csv",
        )
        val cpaSummary = CpaTaxBundleExportSummary(
            taxYear = activeTaxYear,
            bundledFileNames = files,
            checkbookCategorizedTxCount = yearTxCount,
            statusHeadline = "Ready: 6-file $activeTaxYear CPA & Tax-Prep .zip ($yearTxCount categorized Checkbook row(s), 1099-INT, Form 1098, HSA & Charity logs).",
        )

        return Wave8PaTaxPrecisionBundle(
            config = cfg,
            w4WithholdingReport = w4Rep,
            paStateAndLocalEitReport = paEitRep,
            hsaMedicalVaultReport = hsaRep,
            charitableTrackerReport = charitableRep,
            sideIncome1099Report = sideRep,
            cpaBundleSummary = cpaSummary,
        )
    }

    // ------------------------------------------------------------------------
    // 1. MID-YEAR PAYCHECK W-4 WITHHOLDING & REFUND VS. OWED PROJECTOR
    // ------------------------------------------------------------------------

    fun computeProgressiveFederalTax(
        taxableIncome: Double,
        filingStatus: String,
    ): Pair<Double, Double> {
        if (taxableIncome <= 0.0) return 0.0 to 10.0
        val brackets = if (filingStatus == "MARRIED_JOINT") {
            listOf(
                23_850.0 to 0.10,
                96_950.0 to 0.12,
                206_700.0 to 0.22,
                394_600.0 to 0.24,
                501_050.0 to 0.32,
                751_600.0 to 0.35,
                Double.MAX_VALUE to 0.37,
            )
        } else {
            listOf(
                11_925.0 to 0.10,
                48_475.0 to 0.12,
                103_350.0 to 0.22,
                197_300.0 to 0.24,
                250_525.0 to 0.32,
                626_350.0 to 0.35,
                Double.MAX_VALUE to 0.37,
            )
        }
        var tax = 0.0
        var prevCap = 0.0
        var marginalRate = 0.10
        for ((cap, rate) in brackets) {
            if (taxableIncome > prevCap) {
                val slice = min(taxableIncome, cap) - prevCap
                tax += slice * rate
                marginalRate = rate
                prevCap = cap
            } else {
                break
            }
        }
        return tax to (marginalRate * 100.0)
    }

    fun evaluateMidYearW4Withholding(
        cfg: PaTaxWithholdingConfig,
        scheduleAItemizedDollars: Double,
    ): MidYearW4WithholdingReport {
        val agi = (cfg.grossAnnualW2WagesDollars - cfg.annualPreTax401kDollars - cfg.annualPreTaxHsaSection125Dollars)
            .coerceAtLeast(0.0)
        val stdDed = if (cfg.filingStatus == "MARRIED_JOINT") 30_000.0 else 15_000.0
        val usesItemized = scheduleAItemizedDollars > stdDed
        val appliedDed = max(stdDed, scheduleAItemizedDollars)
        val taxable = (agi - appliedDed).coerceAtLeast(0.0)

        val (fedTax, marginalPct) = computeProgressiveFederalTax(taxable, cfg.filingStatus)
        val projectedWithheld = cfg.perPaycheckFedWithheldDollars * cfg.paychecksPerYear
        val refundOrOwed = projectedWithheld - fedTax
        val effRate = if (cfg.grossAnnualW2WagesDollars > 0.0) (fedTax / cfg.grossAnnualW2WagesDollars) * 100.0 else 0.0
        val perPaycheckAdj = if (cfg.paychecksPerYear > 0) -refundOrOwed / cfg.paychecksPerYear else 0.0

        val (verdict, headline) = when {
            refundOrOwed < -500.0 ->
                "UNDER_WITHHELD_TAX_BILL" to "Projected -$${abs(refundOrOwed).roundToInt()} April IRS bill: add +$${abs(perPaycheckAdj).roundToInt()}/paycheck on W-4 Step 4(c) to hit Safe Harbor."
            refundOrOwed > 1_500.0 ->
                "OVER_WITHHELD_LARGE_REFUND" to "Projected +$${refundOrOwed.roundToInt()} IRS refund: you can trim W-4 withholding by $${abs(perPaycheckAdj).roundToInt()}/paycheck to boost monthly HYSA/Debt cash flow now!"
            else ->
                "DIALED_IN_SAFE_HARBOR" to "W-4 Dialed In! Projected within $${abs(refundOrOwed).roundToInt()} of exact Federal tax liability (${String.format(Locale.US, "%.1f%%", effRate)} effective rate)."
        }

        return MidYearW4WithholdingReport(
            filingStatus = cfg.filingStatus,
            paychecksPerYear = cfg.paychecksPerYear,
            grossAnnualW2Dollars = cfg.grossAnnualW2WagesDollars,
            federalAdjustedGrossDollars = agi,
            appliedDeductionDollars = appliedDed,
            usesItemizedDeduction = usesItemized,
            taxableFederalIncomeDollars = taxable,
            projectedAnnualFederalTaxDollars = fedTax,
            projectedAnnualFederalWithheldDollars = projectedWithheld,
            projectedRefundOrOwedDollars = refundOrOwed,
            effectiveFederalTaxRatePercent = effRate,
            marginalFederalBracketPercent = marginalPct,
            recommendedPerPaycheckW4AdjustmentDollars = perPaycheckAdj,
            verdictCode = verdict,
            statusHeadline = headline,
        )
    }

    // ------------------------------------------------------------------------
    // 2. PA STATE (3.07%) & TOWNSHIP ACT 32 LOCAL EIT WITHHOLDING AUDITOR
    // ------------------------------------------------------------------------

    fun evaluatePaStateAndLocalEitAudit(
        cfg: PaTaxWithholdingConfig,
    ): PaStateAndLocalEitAuditReport {
        // PA Dept of Revenue rule: 401(k) elective deferrals ARE taxable for PA 3.07% & PA Local EIT; IRC Sec. 125 HSA/cafeteria medical is exempt!
        val paTaxableWages = (cfg.grossAnnualW2WagesDollars - cfg.annualPreTaxHsaSection125Dollars).coerceAtLeast(0.0)
        val exactPa307 = paTaxableWages * PA_FLAT_INCOME_TAX_RATE
        val withheldPa = cfg.perPaycheckPaStateWithheldDollars * cfg.paychecksPerYear
        val paGap = withheldPa - exactPa307

        val exactLocalEit = paTaxableWages * (cfg.residentTownshipLocalEitPercent / 100.0)
        val withheldLocalEit = paTaxableWages * (cfg.employerWithheldLocalEitPercent / 100.0)
        val localGap = withheldLocalEit - exactLocalEit
        val perCheckReserve = if (localGap < -10.0 && cfg.paychecksPerYear > 0) {
            abs(localGap) / cfg.paychecksPerYear
        } else 0.0
        val hasMismatch = localGap < -35.0

        val headline = if (hasMismatch) {
            "PA Act 32 Local EIT Alert: employer withholds ${cfg.employerWithheldLocalEitPercent}% vs. ${cfg.residentTownshipLocalEitPercent}% resident township → -$${abs(localGap).roundToInt()}/yr owed to Berkheimer/Keystone (reserve $${perCheckReserve.roundToInt()}/check)."
        } else {
            "PA 3.07% ($${exactPa307.roundToInt()}/yr) & Local EIT (${cfg.residentTownshipLocalEitPercent}% = $${exactLocalEit.roundToInt()}/yr) verified with 0 township shortfall."
        }

        return PaStateAndLocalEitAuditReport(
            paTaxableWagesDollars = paTaxableWages,
            exactPaState307TaxDollars = exactPa307,
            projectedPaStateWithheldDollars = withheldPa,
            paStateGapDollars = paGap,
            residentLocalEitPercent = cfg.residentTownshipLocalEitPercent,
            employerWithheldLocalEitPercent = cfg.employerWithheldLocalEitPercent,
            exactResidentLocalEitDollars = exactLocalEit,
            projectedEmployerLocalEitWithheldDollars = withheldLocalEit,
            localEitAct32GapDollars = localGap,
            perPaycheckLocalEitReserveNeededDollars = perCheckReserve,
            hasLocalEitMismatchWarning = hasMismatch,
            statusHeadline = headline,
        )
    }

    // ------------------------------------------------------------------------
    // 3. HSA / FSA ELIGIBLE MEDICAL EXPENSE & DEDUCTIBLE VAULT
    // ------------------------------------------------------------------------

    fun parseHsaVaultRecords(rawJson: String?): List<HsaMedicalVaultRecord> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(rawJson)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id", "").trim()
                    val prov = o.optString("providerName", "").trim()
                    val amt = o.optDouble("amountDollars", 0.0)
                    if (id.isNotBlank() && prov.isNotBlank() && amt > 0.0) {
                        add(
                            HsaMedicalVaultRecord(
                                id = id,
                                dateIso = o.optString("dateIso", ""),
                                providerName = prov,
                                category = o.optString("category", "MEDICAL"),
                                amountDollars = amt,
                                reimbursementStatus = o.optString("reimbursementStatus", "UNREIMBURSED_SHOEBOX"),
                                sourceLabel = o.optString("sourceLabel", "MANUAL"),
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun serializeHsaVaultRecords(items: List<HsaMedicalVaultRecord>): String {
        val arr = JSONArray()
        items.forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("dateIso", r.dateIso)
                    put("providerName", r.providerName)
                    put("category", r.category)
                    put("amountDollars", r.amountDollars)
                    put("reimbursementStatus", r.reimbursementStatus)
                    put("sourceLabel", r.sourceLabel)
                }
            )
        }
        return arr.toString()
    }

    fun evaluateHsaMedicalVault(
        rawHsaJson: String?,
        realTransactions: List<BudgetTransactionEntity>,
        taxYear: String,
        deductibleTargetDollars: Double,
    ): HsaMedicalVaultReport {
        val manual = parseHsaVaultRecords(rawHsaJson)
        val autoDetected = realTransactions
            .filter {
                it.type.equals("EXPENSE", ignoreCase = true) &&
                    it.amount > 0.0 &&
                    it.dateIso.startsWith(taxYear)
            }
            .mapNotNull { tx ->
                val upper = "${tx.title} ${tx.organizationName}".uppercase(Locale.US)
                if (MEDICAL_CHECKBOOK_KEYWORDS.none { upper.contains(it) }) return@mapNotNull null
                val cat = when {
                    upper.contains("DENT") || upper.contains("ORTHO") -> "DENTAL"
                    upper.contains("VISION") || upper.contains("OPTOM") || upper.contains("EYE") -> "VISION"
                    upper.contains("CVS") || upper.contains("WALGREENS") || upper.contains("RITE AID") || upper.contains("PHARM") -> "PHARMACY"
                    else -> "MEDICAL"
                }
                HsaMedicalVaultRecord(
                    id = "auto_${tx.id}",
                    dateIso = tx.dateIso,
                    providerName = tx.organizationName.ifBlank { tx.title }.trim(),
                    category = cat,
                    amountDollars = tx.amount,
                    reimbursementStatus = "UNREIMBURSED_SHOEBOX",
                    sourceLabel = "CHECKBOOK_AUTO",
                )
            }

        val combined = (manual + autoDetected).sortedByDescending { it.dateIso }
        val totalEligible = combined.sumOf { it.amountDollars }
        val shoebox = combined.filter { it.reimbursementStatus == "UNREIMBURSED_SHOEBOX" }.sumOf { it.amountDollars }
        val reimbursed = combined.filter { it.reimbursementStatus == "REIMBURSED" }.sumOf { it.amountDollars }
        val progressPct = if (deductibleTargetDollars > 0.0) {
            ((totalEligible / deductibleTargetDollars) * 100.0).coerceIn(0.0, 100.0)
        } else 0.0

        val csv = buildString {
            appendLine("Date,Provider,Category,Amount_USD,HSA_Status,Source")
            combined.forEach { r ->
                appendLine("${r.dateIso},${r.providerName.replace(",", " ")},${r.category},${String.format(Locale.US, "%.2f", r.amountDollars)},${r.reimbursementStatus},${r.sourceLabel}")
            }
        }

        val headline = "${combined.size} IRS Pub 502 medical/Rx item(s) ($${totalEligible.roundToInt()} YTD · $${shoebox.roundToInt()} tax-free HSA Shoebox bank · ${progressPct.roundToInt()}% of deductible)."
        return HsaMedicalVaultReport(
            records = combined,
            totalEligibleMedicalYtdDollars = totalEligible,
            unreimbursedHsaShoeboxBankDollars = shoebox,
            reimbursedYtdDollars = reimbursed,
            annualDeductibleTargetDollars = deductibleTargetDollars,
            deductibleProgressPercent = progressPct,
            autoDetectedCheckbookCount = autoDetected.size,
            csvExportText = csv,
            statusHeadline = headline,
        )
    }

    // ------------------------------------------------------------------------
    // 4. CHARITABLE CASH & NON-CASH DONATION RECEIPT TRACKER
    // ------------------------------------------------------------------------

    fun parseCharitableRecords(rawJson: String?): List<CharitableDonationRecord> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(rawJson)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id", "").trim()
                    val name = o.optString("charityName", "").trim()
                    val amt = o.optDouble("amountDollars", 0.0)
                    if (id.isNotBlank() && name.isNotBlank() && amt > 0.0) {
                        add(
                            CharitableDonationRecord(
                                id = id,
                                dateIso = o.optString("dateIso", ""),
                                charityName = name,
                                donationType = o.optString("donationType", "CASH"),
                                amountDollars = amt,
                                hasWrittenReceiptOnFile = o.optBoolean("hasWrittenReceiptOnFile", true),
                                itemsNote = o.optString("itemsNote", ""),
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun serializeCharitableRecords(items: List<CharitableDonationRecord>): String {
        val arr = JSONArray()
        items.forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("dateIso", r.dateIso)
                    put("charityName", r.charityName)
                    put("donationType", r.donationType)
                    put("amountDollars", r.amountDollars)
                    put("hasWrittenReceiptOnFile", r.hasWrittenReceiptOnFile)
                    put("itemsNote", r.itemsNote)
                }
            )
        }
        return arr.toString()
    }

    fun evaluateCharitableDonationTracker(
        rawCharitableJson: String?,
        filingStatus: String,
        form1098MortgageInterestDollars: Double,
        deductibleSaltDollars: Double,
        marginalBracketGuessPct: Double,
    ): CharitableDonationTrackerReport {
        val records = parseCharitableRecords(rawCharitableJson)
        val cash = records.filter { it.donationType == "CASH" }.sumOf { it.amountDollars }
        val nonCash = records.filter { it.donationType != "CASH" }.sumOf { it.amountDollars }
        val total = cash + nonCash
        val over250Count = records.count { it.amountDollars >= 250.0 }
        val needs8283 = nonCash > 500.0

        val stdDed = if (filingStatus == "MARRIED_JOINT") 30_000.0 else 15_000.0
        val cappedSalt = min(10_000.0, deductibleSaltDollars.coerceAtLeast(0.0))
        val combinedScheduleA = form1098MortgageInterestDollars.coerceAtLeast(0.0) + cappedSalt + total
        val extraAboveStd = (combinedScheduleA - stdDed).coerceAtLeast(0.0)
        val taxSaved = extraAboveStd * (marginalBracketGuessPct / 100.0)

        val csv = buildString {
            appendLine("Date,Charity_501c3,Type,Amount_USD,Written_Receipt_On_File,Notes")
            records.forEach { r ->
                appendLine("${r.dateIso},${r.charityName.replace(",", " ")},${r.donationType},${String.format(Locale.US, "%.2f", r.amountDollars)},${r.hasWrittenReceiptOnFile},${r.itemsNote.replace(",", " ")}")
            }
        }

        val headline = buildString {
            append("$${total.roundToInt()} 501(c)(3) gifts logged (Schedule A total $${combinedScheduleA.roundToInt()} vs. $${stdDed.roundToInt()} Std Ded")
            if (needs8283) append(" · IRS Form 8283 required for >$500 non-cash")
            append(").")
        }

        return CharitableDonationTrackerReport(
            records = records,
            cashDonationsTotalDollars = cash,
            nonCashDonationsTotalDollars = nonCash,
            totalCharitableDollars = total,
            requiresWritten250AcknowledgmentCount = over250Count,
            requiresIrsForm8283NonCashOver500 = needs8283,
            combinedScheduleAItemizedDollars = combinedScheduleA,
            standardDeductionDollars = stdDed,
            itemizingUnlocksExtraDeductionDollars = extraAboveStd,
            estimatedFederalTaxSavedByItemizingDollars = taxSaved,
            csvExportText = csv,
            statusHeadline = headline,
        )
    }

    // ------------------------------------------------------------------------
    // 5. SIDE-INCOME / 1099 SAFE-HARBOR TAX SET-ASIDE CALCULATOR
    // ------------------------------------------------------------------------

    fun evaluateSideIncome1099SafeHarbor(
        cfg: PaTaxWithholdingConfig,
        realTransactions: List<BudgetTransactionEntity>,
        taxYear: String,
        marginalFederalBracketPct: Double,
        today: LocalDate = LocalDate.now(),
    ): SideIncome1099SafeHarborReport {
        val detectedSideGig = realTransactions
            .filter {
                it.type.equals("INCOME", ignoreCase = true) &&
                    it.amount > 0.0 &&
                    it.dateIso.startsWith(taxYear) &&
                    SIDE_GIG_CHECKBOOK_KEYWORDS.any { kw ->
                        "${it.title} ${it.organizationName} ${it.note}".uppercase(Locale.US).contains(kw)
                    }
            }
            .sumOf { it.amount }

        val gross1099 = max(cfg.sideIncomeGross1099AnnualDollars, detectedSideGig)
        val expenses = min(gross1099, cfg.sideIncomeDeductibleExpensesDollars)
        val netProfit = (gross1099 - expenses).coerceAtLeast(0.0)

        // IRS Schedule SE: 92.35% of net profit * 15.3%
        val seTax = netProfit * 0.9235 * 0.153
        val halfSeDed = seTax * 0.50
        // Section 199A 20% QBI deduction on qualified net business profit
        val fedTaxable1099 = ((netProfit - halfSeDed) * 0.80).coerceAtLeast(0.0)
        val fedTax = fedTaxable1099 * (marginalFederalBracketPct / 100.0)
        // PA Schedule C: PA 3.07% + Township Local EIT on net profit
        val pa307 = netProfit * PA_FLAT_INCOME_TAX_RATE
        val localEit = netProfit * (cfg.residentTownshipLocalEitPercent / 100.0)

        val totalTax = seTax + fedTax + pa307 + localEit
        val quarterly = totalTax / 4.0
        val setAsidePct = if (gross1099 > 1.0) (totalTax / gross1099) * 100.0 else 0.0

        val nextDue = when (today.monthValue) {
            1 -> "Q4 Voucher Due Jan 15"
            2, 3, 4 -> if (today.monthValue == 4 && today.dayOfMonth > 15) "Q2 Voucher Due Jun 15" else "Q1 Voucher Due Apr 15"
            5, 6 -> if (today.monthValue == 6 && today.dayOfMonth > 15) "Q3 Voucher Due Sep 15" else "Q2 Voucher Due Jun 15"
            7, 8, 9 -> if (today.monthValue == 9 && today.dayOfMonth > 15) "Q4 Voucher Due Jan 15" else "Q3 Voucher Due Sep 15"
            else -> "Q4 Voucher Due Jan 15"
        }

        val headline = if (netProfit <= 0.0) {
            "Enter 1099 / freelance side income to calculate exact SE (15.3%) + Federal + PA 3.07% + Local EIT safe-harbor set-aside."
        } else {
            "Set aside ${String.format(Locale.US, "%.1f%%", setAsidePct)} ($${totalTax.roundToInt()}/yr · $${quarterly.roundToInt()}/quarter) for IRS 1040-ES + PA-40ES ($nextDue)."
        }

        return SideIncome1099SafeHarborReport(
            gross1099IncomeDollars = gross1099,
            deductibleExpensesDollars = expenses,
            netScheduleCProfitDollars = netProfit,
            selfEmploymentTax153Dollars = seTax,
            federalIncomeTaxOn1099Dollars = fedTax,
            paStateTax307Dollars = pa307,
            paLocalEitTaxDollars = localEit,
            totalAnnualTaxReserveNeededDollars = totalTax,
            quarterlyEstimatedVoucherDollars = quarterly,
            recommendedSafeHarborSetAsidePercent = setAsidePct,
            nextQuarterlyDueDateLabel = nextDue,
            statusHeadline = headline,
        )
    }

    // ------------------------------------------------------------------------
    // 6. 1-TAP ANNUAL CPA & TAX-PREP 6-FILE .ZIP BUNDLE EXPORTER
    // ------------------------------------------------------------------------

    fun buildAnnualCpaTaxBundleZipBytes(
        wave8: Wave8PaTaxPrecisionBundle,
        tax1099IntSummaryText: String,
        form1098MortgageInterestDollars: Double,
        paPropertyTaxPaidDollars: Double,
        federal25cEnergyCreditDollars: Double,
        allEligibleTransactions: List<BudgetTransactionEntity>,
        categories: List<BudgetCategoryEntity>,
    ): ByteArray {
        val taxYear = wave8.cpaBundleSummary.taxYear
        val catNameById = categories.associate { it.id to it.name }
        val yearTxs = allEligibleTransactions
            .filter { SmartCheckbookBudgetEngine.isRealNonSampleTransaction(it) && it.dateIso.startsWith(taxYear) }
            .sortedBy { it.dateIso }

        val coverMd = buildString {
            appendLine("# HomeKey Annual CPA & Tax-Preparation Dossier — Tax Year $taxYear")
            appendLine()
            appendLine("- **Filing Status**: ${wave8.config.filingStatus}")
            appendLine("- **Projected W-2 Gross Wages**: $${wave8.config.grossAnnualW2WagesDollars.roundToInt()}")
            appendLine("- **Pre-Tax 401(k) Deferral**: $${wave8.config.annualPreTax401kDollars.roundToInt()} (Fed exempt; PA 3.07% taxable)")
            appendLine("- **Pre-Tax Sec. 125 HSA / Medical**: $${wave8.config.annualPreTaxHsaSection125Dollars.roundToInt()} (Fed & PA exempt)")
            appendLine("- **Federal W-4 Projection**: ${wave8.w4WithholdingReport.statusHeadline}")
            appendLine("- **PA 3.07% & Act 32 Local EIT Audit**: ${wave8.paStateAndLocalEitReport.statusHeadline}")
            appendLine("- **1099 Side-Income Safe Harbor**: ${wave8.sideIncome1099Report.statusHeadline}")
            appendLine("- **HSA Eligible Medical Vault**: $${wave8.hsaMedicalVaultReport.totalEligibleMedicalYtdDollars.roundToInt()}")
            appendLine("- **501(c)(3) Charitable Gifts**: $${wave8.charitableTrackerReport.totalCharitableDollars.roundToInt()}")
        }

        val form1098Md = buildString {
            appendLine("# PA Homeowner Form 1098, SALT & IRC Sec. 25C Energy Summary ($taxYear)")
            appendLine()
            appendLine("- **Form 1098 Deductible Mortgage Interest**: $${form1098MortgageInterestDollars.roundToInt()}")
            appendLine("- **PA Real Estate Property Taxes Paid**: $${paPropertyTaxPaidDollars.roundToInt()}")
            appendLine("- **PA 3.07% + Local EIT State/Local Income Taxes**: $${(wave8.paStateAndLocalEitReport.exactPaState307TaxDollars + wave8.paStateAndLocalEitReport.exactResidentLocalEitDollars).roundToInt()}")
            appendLine("- **Combined Schedule A Itemized Total (w/ $10k SALT cap + Charity)**: $${wave8.charitableTrackerReport.combinedScheduleAItemizedDollars.roundToInt()}")
            appendLine("- **Federal Form 5695 Sec. 25C Home Energy Tax Credit (30%)**: $${federal25cEnergyCreditDollars.roundToInt()}")
        }

        val checkbookCsv = buildString {
            appendLine("Date,Type,Category,Merchant_Title,Amount_USD,Note")
            yearTxs.forEach { tx ->
                val catName = (catNameById[tx.categoryId] ?: tx.categoryId).replace(",", " ")
                val title = tx.title.replace(",", " ")
                val note = tx.note.replace(",", " ")
                appendLine("${tx.dateIso},${tx.type},$catName,$title,${String.format(Locale.US, "%.2f", tx.amount)},$note")
            }
        }

        val files = linkedMapOf(
            "01_Executive_CPA_Cover_Sheet_$taxYear.md" to coverMd,
            "02_HYSA_1099_INT_Dividend_Summary_$taxYear.txt" to tax1099IntSummaryText.ifBlank { "No HYSA 1099-INT interest posted for $taxYear." },
            "03_PA_Homeowner_Form1098_SALT_Energy25C_$taxYear.md" to form1098Md,
            "04_HSA_FSA_Medical_Receipts_$taxYear.csv" to wave8.hsaMedicalVaultReport.csvExportText,
            "05_Charitable_Donations_ScheduleA_$taxYear.csv" to wave8.charitableTrackerReport.csvExportText,
            "06_Categorized_Checkbook_Ledger_$taxYear.csv" to checkbookCsv,
        )

        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            files.forEach { (filename, text) ->
                zos.putNextEntry(ZipEntry(filename))
                zos.write(text.toByteArray(StandardCharsets.UTF_8))
                zos.closeEntry()
            }
        }
        return baos.toByteArray()
    }
}
