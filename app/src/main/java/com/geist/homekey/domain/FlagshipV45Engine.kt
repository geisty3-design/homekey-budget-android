package com.geist.homekey.domain

import com.geist.homekey.data.BudgetTransactionEntity
import com.geist.homekey.data.FinancialAccountEntity
import com.geist.homekey.data.HouseGoalEntity
import org.json.JSONObject
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.roundToLong

// ============================================================================
// 1. 4-WAY LOAN PROGRAM SHOWDOWN (Conventional vs HomeReady 3% vs FHA vs PHFA)
// ============================================================================

data class LoanProgramOptionRow(
    val key: String, // CONVENTIONAL_STD | HOMEREADY_3 | FHA_3_5 | PHFA_KFIT
    val title: String,
    val subtitle: String,
    val downPaymentPercent: Double,
    val downPaymentDollars: Double,
    val closingCostsDollars: Double,
    val assistanceOrForgivableCreditDollars: Double,
    val dayOneCashNeeded: Double,
    val diamondCashReadyNow: Boolean,
    val diamondCashShortfall: Double,
    val financedLoanPrincipal: Double,
    val noteRatePercent: Double,
    val monthlyPrincipalAndInterest: Double,
    val monthlyMortgageInsurance: Double,
    val monthlyTotalPiti: Double,
    val pmiDropsAt78LtvMonth: Int?, // null if life-of-loan (FHA <10% down) or 0 if >=20% down
    val fiveYearTotalOutOfPocket: Double,
    val tenYearTotalOutOfPocket: Double,
)

data class LoanProgramShowdownReport(
    val homePrice: Double,
    val verifiedDiamondHouseCash: Double,
    val programs: List<LoanProgramOptionRow>,
    val lowestDayOneCashProgramKey: String,
    val lowestTenYearCostProgramKey: String,
    val recommendationHeadline: String,
)

// ============================================================================
// 2. 90-DAY UNDERWRITING "DO-NOT-TOUCH" CREDIT & BNPL RED-FLAG MONITOR
// ============================================================================

data class UnderwritingRedFlagItem(
    val severity: String, // HIGH | WATCH
    val category: String, // CREDIT_UTILIZATION | BNPL | NSF_OVERDRAFT | RESERVES
    val title: String,
    val detail: String,
)

data class UnderwritingRedFlagMonitorReport(
    val hasLinkedAccounts: Boolean,
    val aggregateCardUtilizationPercent: Double,
    val highestSingleCardUtilizationPercent: Double,
    val bnplChargeCount90d: Int,
    val bnplTotalDollars90d: Double,
    val nsfOrOverdraftCount90d: Int,
    val readinessGrade: String, // UNLINKED | CLEAN | WATCH | ACTION_NEEDED
    val flags: List<UnderwritingRedFlagItem>,
    val statusHeadline: String,
)

// ============================================================================
// 3. EARNEST MONEY DEPOSIT (EMD) & WIRE-FRAUD SAFETY TRACKER
// ============================================================================

data class WireShieldCheckStep(
    val key: String,
    val title: String,
    val isChecked: Boolean,
)

data class EarnestMoneyAndWireShieldReport(
    val homePrice: Double,
    val emdPercent: Double,
    val emdDollars: Double,
    val dueWithinDaysOfAcceptance: Int,
    val liquidDiamondCheckingBalance: Double,
    val verifiedDiamondHouseCash: Double,
    val readyInCheckingWith250Buffer: Boolean,
    val internalHysaToCheckingTransferNeeded: Double,
    val coveredByTotalDiamondCash: Boolean,
    val remainingCashToCloseAfterEmdCredit: Double,
    val wireShieldSteps: List<WireShieldCheckStep>,
    val wireShieldCompletedCount: Int,
    val statusHeadline: String,
)

// ============================================================================
// 4. DISCOUNT POINTS VS. BIGGER DOWN PAYMENT VS. HYSA RESERVE ROI CALCULATOR
// ============================================================================

data class MarginalCapitalOptionResult(
    val key: String, // BUY_POINTS | BIGGER_DOWN | KEEP_HYSA_RESERVE
    val title: String,
    val monthlyBenefitDollars: Double,
    val breakEvenMonths: Int, // 0 for instant liquid HYSA
    val fiveYearNetWealthBenefit: Double,
    val eliminatesPmiImmediately: Boolean,
    val detailSummary: String,
)

data class MarginalCapitalRoiReport(
    val extraCapitalDollars: Double,
    val options: List<MarginalCapitalOptionResult>,
    val winningOptionKey: String,
    val recommendationHeadline: String,
)

// ============================================================================
// 5. RATE-LOCK WINDOW (30d / 45d / 60d), FLOAT-DOWN & EXTENSION FEE PLANNER
// ============================================================================

data class RateLockWindowOption(
    val windowDays: Int, // 30 | 45 | 60
    val upfrontLockPoints: Double,
    val upfrontLockFeeDollars: Double,
    val lockExpirationDateIso: String,
    val bufferDaysAfterClose: Int,
    val extensionDaysRequired: Int,
    val estimatedExtensionFeeDollars: Double,
    val totalEffectiveLockCostDollars: Double,
)

data class RateLockPlannerReport(
    val lockStartDateIso: String,
    val targetCloseDateIso: String,
    val daysUntilTargetClose: Int,
    val selectedWindowDays: Int,
    val recommendedWindowDays: Int,
    val activeRatePercent: Double,
    val floatDownTriggerRatePercent: Double, // -0.25% market drop threshold
    val monthlySavingsIfFloatDownTriggered: Double,
    val windows: List<RateLockWindowOption>,
    val recommendationHeadline: String,
)

// ============================================================================
// 6. ON-DEVICE UNDERWRITING DOCUMENT CHECKLIST & STALENESS TRACKER
// ============================================================================

data class UnderwritingDocStatusRow(
    val key: String,
    val title: String,
    val categoryLabel: String,
    val maxFreshDays: Int,
    val verifiedDateIso: String?, // null if not yet checked
    val daysSinceVerified: Int?,
    val status: String, // MISSING | FRESH | STALE
)

data class UnderwritingDocTrackerReport(
    val rows: List<UnderwritingDocStatusRow>,
    val freshCount: Int,
    val staleCount: Int,
    val missingCount: Int,
    val totalCount: Int,
    val readinessPercent: Int,
    val nextActionHeadline: String,
)

object FlagshipV45Engine {

    private val bnplKeywords = listOf(
        "affirm",
        "klarna",
        "afterpay",
        "sezzle",
        "quadpay",
        "pay in 4",
        "paypal payin4",
        "zip co",
    )

    private val nsfKeywords = listOf(
        "overdraft",
        "nsf fee",
        "insufficient fund",
        "returned item fee",
        "returned check fee",
        "uncollected funds fee",
    )

    private data class DocSpec(
        val key: String,
        val title: String,
        val categoryLabel: String,
        val maxFreshDays: Int,
    )

    private val underwritingDocSpecs = listOf(
        DocSpec("gov_photo_id", "Driver's License / Gov Photo ID", "Identity", 365),
        DocSpec("paystubs_30d", "Most Recent 30-Day Paystubs", "Income · Monthly Refresh", 30),
        DocSpec("diamond_stmts_60d", "Last 2 Months Diamond Statements (All Pages)", "Assets · Monthly Refresh", 35),
        DocSpec("w2_2yrs", "Last 2 Years W-2 Wage Statements", "Income · Annual", 365),
        DocSpec("tax_1040_2yrs", "Last 2 Years Federal 1040 Tax Returns", "Tax · Annual", 365),
        DocSpec("emd_gift_trail", "Earnest Money & Seasoned/Gift Source Trail", "Closing Assets", 60),
        DocSpec("rent_12mo_history", "12-Month On-Time Rent Ledger / Verification", "Housing History", 180),
    )

    private val wireShieldSpecs = listOf(
        "call_title_verified_number" to "Call PA title company on an independently verified phone number (never from the wire email)",
        "confirm_routing_acct_verbally" to "Verbally verify ABA routing #, escrow beneficiary & last 4 account digits with closer",
        "freeze_email_change_orders" to "Reject any email/text claiming 'last-minute updated wiring instructions'",
        "save_fed_reference_receipt" to "Save Diamond wire Federal Reference # or cashier's check copy for underwriter sourcing",
    )

    // ========================================================================
    // 1. 4-WAY LOAN PROGRAM SHOWDOWN
    // ========================================================================

    fun evaluateLoanProgramShowdown(
        goal: HouseGoalEntity,
        activeHomePrice: Double,
        activeDownPercent: Double,
        activeRatePercent: Double,
        activeTermYears: Int,
        paClosingCostsDollars: Double,
        verifiedDiamondHouseCash: Double,
    ): LoanProgramShowdownReport {
        val price = activeHomePrice.coerceAtLeast(50_000.0)
        val baseRate = activeRatePercent.coerceIn(2.0, 12.0)
        val termYears = activeTermYears.coerceIn(10, 30)
        val closingBase = if (paClosingCostsDollars > 0.0) {
            paClosingCostsDollars
        } else {
            price * (goal.closingCostPercent / 100.0)
        }
        val monthlyTaxInsHoa = (price * (goal.propertyTaxRatePercent / 100.0) / 12.0) +
            (goal.homeInsuranceAnnual / 12.0) +
            goal.hoaMonthly
        val safeDiamondCash = verifiedDiamondHouseCash.coerceAtLeast(0.0)

        fun buildConventionalLike(
            key: String,
            title: String,
            subtitle: String,
            downPct: Double,
            annualPmiPct: Double,
            noteRate: Double,
            assistanceCredit: Double = 0.0,
        ): LoanProgramOptionRow {
            val downDollars = roundToCents(price * (downPct / 100.0))
            val loanAmt = roundToCents((price - downDollars).coerceAtLeast(0.0))
            val dayOne = roundToCents((downDollars + closingBase - assistanceCredit).coerceAtLeast(0.0))
            val pi = computeMonthlyPi(loanAmt, noteRate, termYears)
            val needsPmi = downPct < 20.0 && annualPmiPct > 0.0
            val monthlyMi = if (needsPmi) roundToCents((loanAmt * (annualPmiPct / 100.0)) / 12.0) else 0.0
            val dropMonth = if (!needsPmi) 0 else estimateMonthReaching78Ltv(loanAmt, price, noteRate, termYears)
            val totalPiti = roundToCents(pi + monthlyTaxInsHoa + monthlyMi)

            val miMonthsIn60 = if (!needsPmi) 0 else min(60, dropMonth)
            val miMonthsIn120 = if (!needsPmi) 0 else min(120, dropMonth)
            val fiveYr = roundToCents(dayOne + ((pi + monthlyTaxInsHoa) * 60.0) + (monthlyMi * miMonthsIn60))
            val tenYr = roundToCents(dayOne + ((pi + monthlyTaxInsHoa) * 120.0) + (monthlyMi * miMonthsIn120))

            return LoanProgramOptionRow(
                key = key,
                title = title,
                subtitle = subtitle,
                downPaymentPercent = roundToCents(downPct),
                downPaymentDollars = downDollars,
                closingCostsDollars = roundToCents(closingBase),
                assistanceOrForgivableCreditDollars = roundToCents(assistanceCredit),
                dayOneCashNeeded = dayOne,
                diamondCashReadyNow = safeDiamondCash >= dayOne,
                diamondCashShortfall = roundToCents((dayOne - safeDiamondCash).coerceAtLeast(0.0)),
                financedLoanPrincipal = loanAmt,
                noteRatePercent = roundToCents(noteRate),
                monthlyPrincipalAndInterest = roundToCents(pi),
                monthlyMortgageInsurance = monthlyMi,
                monthlyTotalPiti = totalPiti,
                pmiDropsAt78LtvMonth = dropMonth,
                fiveYearTotalOutOfPocket = fiveYr,
                tenYearTotalOutOfPocket = tenYr,
            )
        }

        val convDown = activeDownPercent.coerceIn(3.0, 60.0)
        val convRow = buildConventionalLike(
            key = "CONVENTIONAL_STD",
            title = "Conventional (${convDown.toInt()}% Down)",
            subtitle = if (convDown >= 20.0) "Zero PMI · Lowest monthly payment" else "Standard PMI auto-drops at 78% LTV",
            downPct = convDown,
            annualPmiPct = goal.pmiRatePercent.coerceAtLeast(0.35),
            noteRate = baseRate,
        )

        val homeReadyRow = buildConventionalLike(
            key = "HOMEREADY_3",
            title = "HomeReady / HomePossible (3%)",
            subtitle = "3% down · Reduced 0.40% charter PMI (<=80% AMI)",
            downPct = 3.0,
            annualPmiPct = 0.40,
            noteRate = (baseRate - 0.125).coerceAtLeast(2.0),
        )

        // FHA 3.5% Down + 1.75% UFMIP financed + 0.55% annual MIP (life of loan when <10% down)
        val fhaDownDollars = roundToCents(price * 0.035)
        val fhaBaseLoan = (price - fhaDownDollars).coerceAtLeast(0.0)
        val fhaFinancedWithUfmip = roundToCents(fhaBaseLoan * 1.0175)
        val fhaRate = (baseRate - 0.25).coerceAtLeast(2.0)
        val fhaDayOne = roundToCents(fhaDownDollars + closingBase)
        val fhaPi = computeMonthlyPi(fhaFinancedWithUfmip, fhaRate, termYears)
        val fhaMip = roundToCents((fhaBaseLoan * 0.0055) / 12.0)
        val fhaPiti = roundToCents(fhaPi + monthlyTaxInsHoa + fhaMip)
        val fhaRow = LoanProgramOptionRow(
            key = "FHA_3_5",
            title = "FHA 3.5% Down (+1.75% UFMIP)",
            subtitle = "Flexible DTI/FICO · 0.55% MIP stays until refi",
            downPaymentPercent = 3.5,
            downPaymentDollars = fhaDownDollars,
            closingCostsDollars = roundToCents(closingBase),
            assistanceOrForgivableCreditDollars = 0.0,
            dayOneCashNeeded = fhaDayOne,
            diamondCashReadyNow = safeDiamondCash >= fhaDayOne,
            diamondCashShortfall = roundToCents((fhaDayOne - safeDiamondCash).coerceAtLeast(0.0)),
            financedLoanPrincipal = fhaFinancedWithUfmip,
            noteRatePercent = roundToCents(fhaRate),
            monthlyPrincipalAndInterest = roundToCents(fhaPi),
            monthlyMortgageInsurance = fhaMip,
            monthlyTotalPiti = fhaPiti,
            pmiDropsAt78LtvMonth = null,
            fiveYearTotalOutOfPocket = roundToCents(fhaDayOne + (fhaPiti * 60.0)),
            tenYearTotalOutOfPocket = roundToCents(fhaDayOne + (fhaPiti * 120.0)),
        )

        // PA PHFA Keystone Home Loan + K-FIT 5% Forgivable Second (10%/yr forgiven over 10 yrs, 0% interest)
        val kfitAssistance = roundToCents(price * 0.05)
        val phfaRow = buildConventionalLike(
            key = "PHFA_KFIT",
            title = "PA PHFA + K-FIT 5% Forgivable",
            subtitle = "5% PA K-FIT credit forgiven 10%/yr over 10 yrs",
            downPct = 5.0,
            annualPmiPct = 0.45,
            noteRate = baseRate,
            assistanceCredit = kfitAssistance,
        )

        val programs = listOf(convRow, homeReadyRow, fhaRow, phfaRow)
        val lowestDayOne = programs.minByOrNull { it.dayOneCashNeeded } ?: phfaRow
        val lowestTenYr = programs.minByOrNull { it.tenYearTotalOutOfPocket } ?: convRow

        val readyPrograms = programs.filter { it.diamondCashReadyNow }
        val headline = if (readyPrograms.isNotEmpty()) {
            val bestReady = readyPrograms.minByOrNull { it.tenYearTotalOutOfPocket }!!
            String.format(
                Locale.US,
                "Diamond Cash Ready for %d/4 programs! Lowest 10-yr cost you qualify for today: %s ($%,.0f Day-1 · $%,.0f/mo).",
                readyPrograms.size,
                bestReady.title,
                bestReady.dayOneCashNeeded,
                bestReady.monthlyTotalPiti,
            )
        } else {
            String.format(
                Locale.US,
                "Fastest path to keys: %s needs $%,.0f Day-1 cash ($%,.0f gap from your verified Diamond House Cash).",
                lowestDayOne.title,
                lowestDayOne.dayOneCashNeeded,
                lowestDayOne.diamondCashShortfall,
            )
        }

        return LoanProgramShowdownReport(
            homePrice = roundToCents(price),
            verifiedDiamondHouseCash = roundToCents(safeDiamondCash),
            programs = programs,
            lowestDayOneCashProgramKey = lowestDayOne.key,
            lowestTenYearCostProgramKey = lowestTenYr.key,
            recommendationHeadline = headline,
        )
    }

    // ========================================================================
    // 2. 90-DAY UNDERWRITING "DO-NOT-TOUCH" CREDIT & BNPL RED-FLAG MONITOR
    // ========================================================================

    fun evaluateUnderwriting90DayRedFlagMonitor(
        allAccounts: List<FinancialAccountEntity>,
        allEligibleTransactions: List<BudgetTransactionEntity>,
        today: LocalDate = LocalDate.now(),
    ): UnderwritingRedFlagMonitorReport {
        val activeAccounts = allAccounts.filter { it.includeInBudgetAndCash || it.accountType == "CREDIT_CARD" || it.accountType == "LOAN" }
        val hasLinked = activeAccounts.isNotEmpty()
        val flags = mutableListOf<UnderwritingRedFlagItem>()

        // 1. Credit card utilization scan
        val creditCards = allAccounts.filter { it.accountType == "CREDIT_CARD" && it.creditLimitOrOriginalPrincipal > 0.0 }
        val totalCardBal = creditCards.sumOf { it.currentBalance.coerceAtLeast(0.0) }
        val totalCardLimit = creditCards.sumOf { it.creditLimitOrOriginalPrincipal.coerceAtLeast(0.0) }
        val aggUtil = if (totalCardLimit > 0.0) roundToCents((totalCardBal / totalCardLimit) * 100.0) else 0.0

        var highestSingleUtil = 0.0
        var highestSingleName = ""
        creditCards.forEach { card ->
            val u = (card.currentBalance.coerceAtLeast(0.0) / card.creditLimitOrOriginalPrincipal) * 100.0
            if (u > highestSingleUtil) {
                highestSingleUtil = u
                highestSingleName = card.accountName
            }
        }
        highestSingleUtil = roundToCents(highestSingleUtil)

        if (highestSingleUtil >= 30.0 || aggUtil >= 30.0) {
            flags.add(
                UnderwritingRedFlagItem(
                    severity = "HIGH",
                    category = "CREDIT_UTILIZATION",
                    title = "Card Utilization Over 30% FICO Threshold",
                    detail = String.format(
                        Locale.US,
                        "%s is at %.1f%% utilization (overall %.1f%%). Pay down below 9%% before statement cut to unlock top-tier mortgage FICO pricing.",
                        highestSingleName.ifBlank { "Credit card" },
                        highestSingleUtil,
                        aggUtil,
                    ),
                )
            )
        } else if (highestSingleUtil >= 10.0 || aggUtil >= 10.0) {
            flags.add(
                UnderwritingRedFlagItem(
                    severity = "WATCH",
                    category = "CREDIT_UTILIZATION",
                    title = "Card Utilization Above 10% Optimal Mortgage Tier",
                    detail = String.format(
                        Locale.US,
                        "%s is at %.1f%% utilization. Paying below 9%% before pre-approval credit pull can add +10 to +25 FICO points.",
                        highestSingleName.ifBlank { "Credit card" },
                        highestSingleUtil,
                    ),
                )
            )
        }

        // 2. Trailing 90-day BNPL & NSF/Overdraft scan
        val cutoffIso = today.minusDays(90).toString()
        val recentExpenses = allEligibleTransactions.filter {
            it.type == "EXPENSE" && it.amount > 0.0 && it.dateIso >= cutoffIso
        }

        val bnplHits = recentExpenses.filter { tx ->
            val hay = "${tx.title} ${tx.merchantRaw} ${tx.note}".lowercase(Locale.US)
            bnplKeywords.any { kw -> hay.contains(kw) }
        }
        val bnplTotal = roundToCents(bnplHits.sumOf { it.amount })
        if (bnplHits.isNotEmpty()) {
            flags.add(
                UnderwritingRedFlagItem(
                    severity = if (bnplHits.size >= 3 || bnplTotal >= 300.0) "HIGH" else "WATCH",
                    category = "BNPL",
                    title = "${bnplHits.size} Buy-Now-Pay-Later Charge(s) in Last 90 Days",
                    detail = String.format(
                        Locale.US,
                        "Spotted $%,.2f across BNPL drafts (%s). Underwriters inspect 60-90d bank statements for recurring Affirm/Klarna/Afterpay obligations — clear plans before applying.",
                        bnplTotal,
                        bnplHits.first().title,
                    ),
                )
            )
        }

        val nsfHits = recentExpenses.filter { tx ->
            val hay = "${tx.title} ${tx.merchantRaw} ${tx.note}".lowercase(Locale.US)
            nsfKeywords.any { kw -> hay.contains(kw) }
        }
        if (nsfHits.isNotEmpty()) {
            flags.add(
                UnderwritingRedFlagItem(
                    severity = "HIGH",
                    category = "NSF_OVERDRAFT",
                    title = "${nsfHits.size} Overdraft / NSF Fee(s) in Last 90 Days",
                    detail = "Mortgage underwriters flag any NSF/overdraft fee on 60-day asset statements and require a signed Letter of Explanation.",
                )
            )
        }

        val grade = when {
            !hasLinked -> "UNLINKED"
            flags.any { it.severity == "HIGH" } -> "ACTION_NEEDED"
            flags.isNotEmpty() -> "WATCH"
            else -> "CLEAN"
        }

        val headline = when (grade) {
            "UNLINKED" -> "Link your Diamond & credit accounts to watch 90-day card utilization, BNPL drafts, and NSF flags."
            "CLEAN" -> "90-Day Underwriting Shield Clean: <10% card utilization, 0 BNPL plans, and 0 NSF/overdraft flags."
            "WATCH" -> "${flags.size} pre-approval optimization item(s) spotted in your 90-day window."
            else -> "${flags.count { it.severity == "HIGH" }} high-priority underwriting red flag(s) to clear before lender credit/statement review."
        }

        return UnderwritingRedFlagMonitorReport(
            hasLinkedAccounts = hasLinked,
            aggregateCardUtilizationPercent = aggUtil,
            highestSingleCardUtilizationPercent = highestSingleUtil,
            bnplChargeCount90d = bnplHits.size,
            bnplTotalDollars90d = bnplTotal,
            nsfOrOverdraftCount90d = nsfHits.size,
            readinessGrade = grade,
            flags = flags,
            statusHeadline = headline,
        )
    }

    // ========================================================================
    // 3. EARNEST MONEY DEPOSIT (EMD) & WIRE-FRAUD SAFETY TRACKER
    // ========================================================================

    fun evaluateEarnestMoneyAndWireShield(
        homePrice: Double,
        emdPercent: Double,
        totalCashToCloseNeeded: Double,
        eligibleAccounts: List<FinancialAccountEntity>,
        verifiedDiamondHouseCash: Double,
        checkedWireKeysCsv: String?,
    ): EarnestMoneyAndWireShieldReport {
        val safePrice = homePrice.coerceAtLeast(50_000.0)
        val pct = emdPercent.coerceIn(0.5, 10.0)
        val emdDollars = roundToCents(safePrice * (pct / 100.0))

        val checkingBal = roundToCents(
            eligibleAccounts
                .filter { it.accountType == "CHECKING" }
                .sumOf { it.currentBalance.coerceAtLeast(0.0) }
        )
        val houseCash = roundToCents(verifiedDiamondHouseCash.coerceAtLeast(0.0))
        val totalDiamondCash = max(houseCash, roundToCents(eligibleAccounts.sumOf { it.currentBalance.coerceAtLeast(0.0) }))

        val neededInCheckingWithBuffer = emdDollars + 250.0
        val readyInChecking = checkingBal >= neededInCheckingWithBuffer
        val transferNeeded = roundToCents((neededInCheckingWithBuffer - checkingBal).coerceAtLeast(0.0))
        val coveredByTotalDiamond = totalDiamondCash >= neededInCheckingWithBuffer
        val remainingCloseCash = roundToCents((totalCashToCloseNeeded - emdDollars).coerceAtLeast(0.0))

        val checkedSet = checkedWireKeysCsv
            .orEmpty()
            .split(",")
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .toSet()

        val steps = wireShieldSpecs.map { (key, label) ->
            WireShieldCheckStep(
                key = key,
                title = label,
                isChecked = key in checkedSet,
            )
        }

        val headline = when {
            readyInChecking ->
                String.format(
                    Locale.US,
                    "EMD Ready Today: Diamond Checking ($%,.0f) covers your %.1f%% PA Earnest Deposit ($%,.0f) with >$250 buffer.",
                    checkingBal,
                    pct,
                    emdDollars,
                )
            coveredByTotalDiamond ->
                String.format(
                    Locale.US,
                    "Move $%,.0f internally from Diamond HYSA -> Checking 2 business days before offer acceptance to fund $%,.0f EMD.",
                    transferNeeded,
                    emdDollars,
                )
            else ->
                String.format(
                    Locale.US,
                    "%.1f%% PA Earnest Deposit is $%,.0f (due within 5 days of PA contract acceptance); build $%,.0f more liquid cash.",
                    pct,
                    emdDollars,
                    (neededInCheckingWithBuffer - totalDiamondCash).coerceAtLeast(0.0),
                )
        }

        return EarnestMoneyAndWireShieldReport(
            homePrice = roundToCents(safePrice),
            emdPercent = roundToCents(pct),
            emdDollars = emdDollars,
            dueWithinDaysOfAcceptance = 5,
            liquidDiamondCheckingBalance = checkingBal,
            verifiedDiamondHouseCash = houseCash,
            readyInCheckingWith250Buffer = readyInChecking,
            internalHysaToCheckingTransferNeeded = transferNeeded,
            coveredByTotalDiamondCash = coveredByTotalDiamond,
            remainingCashToCloseAfterEmdCredit = remainingCloseCash,
            wireShieldSteps = steps,
            wireShieldCompletedCount = steps.count { it.isChecked },
            statusHeadline = headline,
        )
    }

    // ========================================================================
    // 4. DISCOUNT POINTS VS. BIGGER DOWN PAYMENT VS. HYSA RESERVE ROI
    // ========================================================================

    fun evaluatePointsVsDownVsHysaRoi(
        extraCapitalDollars: Double,
        homePrice: Double,
        currentDownPercent: Double,
        baseInterestRatePercent: Double,
        termYears: Int,
        hysaApyPercent: Double,
        pmiRatePercent: Double,
    ): MarginalCapitalRoiReport {
        val capital = extraCapitalDollars.coerceIn(1_000.0, 100_000.0)
        val price = homePrice.coerceAtLeast(50_000.0)
        val downPct = currentDownPercent.coerceIn(3.0, 60.0)
        val baseDownDollars = price * (downPct / 100.0)
        val baseLoan = (price - baseDownDollars).coerceAtLeast(10_000.0)
        val rate = baseInterestRatePercent.coerceIn(2.0, 12.0)
        val years = termYears.coerceIn(10, 30)
        val apy = hysaApyPercent.coerceAtLeast(0.0)
        val pmiPct = pmiRatePercent.coerceAtLeast(0.0)

        val basePi = computeMonthlyPi(baseLoan, rate, years)
        val basePmi = if (downPct < 20.0) (baseLoan * (pmiPct / 100.0)) / 12.0 else 0.0

        // Option A: Buy Mortgage Discount Points (1 point = 1% of baseLoan = -0.25% rate reduction)
        val pointsPurchased = capital / (baseLoan * 0.01)
        val rateDrop = min(1.0, pointsPurchased * 0.25)
        val boughtDownRate = (rate - rateDrop).coerceAtLeast(2.0)
        val pointsPi = computeMonthlyPi(baseLoan, boughtDownRate, years)
        val pointsMoSavings = roundToCents((basePi - pointsPi).coerceAtLeast(0.0))
        val pointsBreakEven = if (pointsMoSavings > 0.5) ceil(capital / pointsMoSavings).toInt() else 999
        // Note: discount points are a sunk fee, so 5-yr net wealth benefit = 60 * moSavings - capital
        val pointsFiveYrNet = roundToCents((pointsMoSavings * 60.0) - capital)

        val optPoints = MarginalCapitalOptionResult(
            key = "BUY_POINTS",
            title = String.format(Locale.US, "Buy %.2f Discount Points (-%.2f%% rate)", pointsPurchased, rateDrop),
            monthlyBenefitDollars = pointsMoSavings,
            breakEvenMonths = pointsBreakEven,
            fiveYearNetWealthBenefit = pointsFiveYrNet,
            eliminatesPmiImmediately = false,
            detailSummary = String.format(
                Locale.US,
                "Lowers rate %.2f%% -> %.2f%% (-$%,.0f/mo) · Breaks even in %d mos (sunk upfront fee).",
                rate,
                boughtDownRate,
                pointsMoSavings,
                pointsBreakEven,
            ),
        )

        // Option B: Add to Down Payment (principal stays your equity! 5-yr net wealth gain = 60 * monthly savings)
        val newDownDollars = baseDownDollars + capital
        val newLoan = (price - newDownDollars).coerceAtLeast(0.0)
        val newDownPct = (newDownDollars / price) * 100.0
        val killsPmi = downPct < 20.0 && newDownPct >= 20.0 && basePmi > 0.0
        val newPi = computeMonthlyPi(newLoan, rate, years)
        val newPmi = if (newDownPct < 20.0) (newLoan * (pmiPct / 100.0)) / 12.0 else 0.0
        val downMoSavings = roundToCents(((basePi + basePmi) - (newPi + newPmi)).coerceAtLeast(0.0))
        val downCashFlowPayback = if (downMoSavings > 0.5) ceil(capital / downMoSavings).toInt() else 999
        // Capital becomes instant home equity (not a sunk fee), plus interest/PMI avoided over 60 mos
        val approxFiveYrInterestAndPmiSaved = roundToCents(
            ((capital * (rate / 100.0)) * 5.0) + (if (killsPmi) basePmi * 60.0 else (basePmi - newPmi) * 60.0)
        )

        val optDown = MarginalCapitalOptionResult(
            key = "BIGGER_DOWN",
            title = if (killsPmi) "Add to Down Payment (Kills PMI at 20%!)" else "Add to Down Payment (+Equity)",
            monthlyBenefitDollars = downMoSavings,
            breakEvenMonths = downCashFlowPayback,
            fiveYearNetWealthBenefit = approxFiveYrInterestAndPmiSaved,
            eliminatesPmiImmediately = killsPmi,
            detailSummary = if (killsPmi) {
                String.format(
                    Locale.US,
                    "Crosses 20%% down to eliminate PMI immediately (-$%,.0f/mo) + keeps $%,.0f as home equity!",
                    downMoSavings,
                    capital,
                )
            } else {
                String.format(
                    Locale.US,
                    "Lowers payment -$%,.0f/mo and avoids ~$%,.0f in 5-yr interest while keeping $%,.0f in equity.",
                    downMoSavings,
                    approxFiveYrInterestAndPmiSaved,
                    capital,
                )
            },
        )

        // Option C: Keep Liquid in Diamond HYSA Reserve
        val monthlyHysaYield = roundToCents((capital * (apy / 100.0)) / 12.0)
        val fiveYrCompoundedInterest = roundToCents(capital * ((1.0 + apy / 100.0).pow(5.0) - 1.0))
        val optHysa = MarginalCapitalOptionResult(
            key = "KEEP_HYSA_RESERVE",
            title = String.format(Locale.US, "Keep Liquid in Diamond HYSA (%.2f%% APY)", apy),
            monthlyBenefitDollars = monthlyHysaYield,
            breakEvenMonths = 0,
            fiveYearNetWealthBenefit = fiveYrCompoundedInterest,
            eliminatesPmiImmediately = false,
            detailSummary = String.format(
                Locale.US,
                "100%% liquid Day-1 emergency reserve earning +$%,.0f/mo (+$%,.0f over 5 yrs) with zero refi risk.",
                monthlyHysaYield,
                fiveYrCompoundedInterest,
            ),
        )

        val options = listOf(optPoints, optDown, optHysa)
        val winner = options.maxByOrNull { it.fiveYearNetWealthBenefit } ?: optDown

        val headline = when (winner.key) {
            "BIGGER_DOWN" -> if (killsPmi) {
                String.format(
                    Locale.US,
                    "Slam-Dunk Winner: Adding $%,.0f to your down payment crosses 20%% LTV, eliminating PMI and saving $%,.0f over 5 yrs!",
                    capital,
                    winner.fiveYearNetWealthBenefit,
                )
            } else {
                String.format(
                    Locale.US,
                    "Best 5-Yr Wealth Move: Bigger Down Payment saves ~$%,.0f in 5-yr interest (and unlike points, you keep the equity if you refinance).",
                    winner.fiveYearNetWealthBenefit,
                )
            }
            "BUY_POINTS" -> String.format(
                Locale.US,
                "Best 5-Yr Math: Buying discount points breaks even in %d mos and nets +$%,.0f over 5 yrs (only if you keep the loan >%d mos).",
                optPoints.breakEvenMonths,
                optPoints.fiveYearNetWealthBenefit,
                optPoints.breakEvenMonths,
            )
            else -> String.format(
                Locale.US,
                "Best Move: Keep $%,.0f liquid in your %.2f%% HYSA (+$%,.0f 5-yr yield with instant post-closing safety cushion).",
                capital,
                apy,
                optHysa.fiveYearNetWealthBenefit,
            )
        }

        return MarginalCapitalRoiReport(
            extraCapitalDollars = roundToCents(capital),
            options = options,
            winningOptionKey = winner.key,
            recommendationHeadline = headline,
        )
    }

    // ========================================================================
    // 5. RATE-LOCK WINDOW (30d / 45d / 60d), FLOAT-DOWN & EXTENSION FEE PLANNER
    // ========================================================================

    fun evaluateRateLockAndFloatDownPlanner(
        loanPrincipal: Double,
        activeRatePercent: Double,
        termYears: Int,
        selectedWindowDays: Int,
        lockStartDateIso: String?,
        plannedCloseDateIso: String?,
        today: LocalDate = LocalDate.now(),
    ): RateLockPlannerReport {
        val safeLoan = loanPrincipal.coerceAtLeast(50_000.0)
        val rate = activeRatePercent.coerceIn(2.0, 12.0)
        val years = termYears.coerceIn(10, 30)
        val chosenWin = if (selectedWindowDays in listOf(30, 45, 60)) selectedWindowDays else 45

        val startDate = lockStartDateIso
            ?.takeIf { it.isNotBlank() }
            ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            ?: today

        val closeDate = plannedCloseDateIso
            ?.takeIf { it.isNotBlank() }
            ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            ?.takeIf { !it.isBefore(startDate) }
            ?: startDate.plusDays(40)

        val daysToClose = ChronoUnit.DAYS.between(startDate, closeDate).toInt().coerceAtLeast(1)

        // Typical PA lender lock pricing: 30d = 0.000 pts, 45d = 0.125 pts, 60d = 0.250 pts; extension = 0.02% of loan/day
        val lockSpecs = listOf(
            30 to 0.000,
            45 to 0.125,
            60 to 0.250,
        )

        val windows = lockSpecs.map { (winDays, pts) ->
            val expDate = startDate.plusDays(winDays.toLong())
            val buffer = (winDays - daysToClose)
            val extDays = max(0, daysToClose - winDays)
            val upfrontFee = roundToCents(safeLoan * (pts / 100.0))
            val extFee = roundToCents(extDays * safeLoan * 0.0002) // 2 bps per day extension
            RateLockWindowOption(
                windowDays = winDays,
                upfrontLockPoints = pts,
                upfrontLockFeeDollars = upfrontFee,
                lockExpirationDateIso = expDate.toString(),
                bufferDaysAfterClose = buffer,
                extensionDaysRequired = extDays,
                estimatedExtensionFeeDollars = extFee,
                totalEffectiveLockCostDollars = roundToCents(upfrontFee + extFee),
            )
        }

        // Recommend lowest effective-cost window that leaves >= 5 buffer days (or 60d if >55 days out)
        val safeCandidates = windows.filter { it.bufferDaysAfterClose >= 5 }
        val recommended = safeCandidates.minByOrNull { it.totalEffectiveLockCostDollars }
            ?: windows.minByOrNull { it.totalEffectiveLockCostDollars }
            ?: windows[1]

        val floatDownRate = roundToCents((rate - 0.25).coerceAtLeast(2.0))
        val activePi = computeMonthlyPi(safeLoan, rate, years)
        val floatPi = computeMonthlyPi(safeLoan, floatDownRate, years)
        val floatMonthlySavings = roundToCents((activePi - floatPi).coerceAtLeast(0.0))

        val selectedObj = windows.first { it.windowDays == chosenWin }
        val headline = if (selectedObj.extensionDaysRequired > 0) {
            String.format(
                Locale.US,
                "Warning: %d-day lock expires %d days BEFORE closing (%s), risking ~$%,.0f in extension fees. Switch to %d-day lock.",
                chosenWin,
                selectedObj.extensionDaysRequired,
                selectedObj.lockExpirationDateIso,
                selectedObj.estimatedExtensionFeeDollars,
                recommended.windowDays,
            )
        } else {
            String.format(
                Locale.US,
                "%d-day lock covers closing with +%dd buffer (expires %s). Ask lender for a 1-time Float-Down trigger at %.2f%% (-$%,.0f/mo).",
                chosenWin,
                selectedObj.bufferDaysAfterClose,
                selectedObj.lockExpirationDateIso,
                floatDownRate,
                floatMonthlySavings,
            )
        }

        return RateLockPlannerReport(
            lockStartDateIso = startDate.toString(),
            targetCloseDateIso = closeDate.toString(),
            daysUntilTargetClose = daysToClose,
            selectedWindowDays = chosenWin,
            recommendedWindowDays = recommended.windowDays,
            activeRatePercent = roundToCents(rate),
            floatDownTriggerRatePercent = floatDownRate,
            monthlySavingsIfFloatDownTriggered = floatMonthlySavings,
            windows = windows,
            recommendationHeadline = headline,
        )
    }

    // ========================================================================
    // 6. ON-DEVICE UNDERWRITING DOCUMENT CHECKLIST & STALENESS TRACKER
    // ========================================================================

    fun parseUnderwritingDocStamps(rawJson: String?): Map<String, String> {
        if (rawJson.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(rawJson)
            val out = LinkedHashMap<String, String>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = obj.optString(k).trim()
                if (k.isNotBlank() && v.isNotBlank()) {
                    out[k] = v
                }
            }
            out
        }.getOrDefault(emptyMap())
    }

    fun serializeUnderwritingDocStamps(stamps: Map<String, String>): String {
        val obj = JSONObject()
        stamps.forEach { (k, v) ->
            if (k.isNotBlank() && v.isNotBlank()) {
                obj.put(k, v)
            }
        }
        return obj.toString()
    }

    fun evaluateUnderwritingDocStalenessTracker(
        docStampsJson: String?,
        today: LocalDate = LocalDate.now(),
    ): UnderwritingDocTrackerReport {
        val stamps = parseUnderwritingDocStamps(docStampsJson)

        val rows = underwritingDocSpecs.map { spec ->
            val rawDate = stamps[spec.key]
            val parsedDate = rawDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            if (parsedDate == null) {
                UnderwritingDocStatusRow(
                    key = spec.key,
                    title = spec.title,
                    categoryLabel = spec.categoryLabel,
                    maxFreshDays = spec.maxFreshDays,
                    verifiedDateIso = null,
                    daysSinceVerified = null,
                    status = "MISSING",
                )
            } else {
                val ageDays = ChronoUnit.DAYS.between(parsedDate, today).toInt().coerceAtLeast(0)
                val st = if (ageDays > spec.maxFreshDays) "STALE" else "FRESH"
                UnderwritingDocStatusRow(
                    key = spec.key,
                    title = spec.title,
                    categoryLabel = spec.categoryLabel,
                    maxFreshDays = spec.maxFreshDays,
                    verifiedDateIso = parsedDate.toString(),
                    daysSinceVerified = ageDays,
                    status = st,
                )
            }
        }

        val fresh = rows.count { it.status == "FRESH" }
        val stale = rows.count { it.status == "STALE" }
        val missing = rows.count { it.status == "MISSING" }
        val total = rows.size
        val pct = ((fresh.toDouble() / total.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)

        val headline = when {
            fresh == 0 && stale == 0 ->
                "Check off underwriting documents as you stage them locally — HomeKey stamps the date and alerts you when 30-day paystubs or monthly Diamond statements go stale."
            stale > 0 -> {
                val firstStale = rows.first { it.status == "STALE" }
                "$stale document(s) expired past lender freshness window — refresh '${firstStale.title}' (${firstStale.daysSinceVerified}d old)."
            }
            missing > 0 -> {
                val nextMissing = rows.first { it.status == "MISSING" }
                "$fresh/$total documents fresh ($pct% packet ready) · Next: ${nextMissing.title}."
            }
            else ->
                "100% Pre-Approval Packet Fresh: All $total underwriting documents are verified and within lender date windows!"
        }

        return UnderwritingDocTrackerReport(
            rows = rows,
            freshCount = fresh,
            staleCount = stale,
            missingCount = missing,
            totalCount = total,
            readinessPercent = pct,
            nextActionHeadline = headline,
        )
    }

    // ========================================================================
    // SHARED MORTGAGE HELPERS
    // ========================================================================

    private fun computeMonthlyPi(principal: Double, annualRatePct: Double, termYears: Int): Double {
        if (principal <= 0.0) return 0.0
        val n = (termYears * 12).coerceAtLeast(1)
        val r = (annualRatePct / 100.0) / 12.0
        if (r <= 0.000001) return principal / n
        val factor = (1.0 + r).pow(n)
        return principal * (r * factor) / (factor - 1.0)
    }

    private fun estimateMonthReaching78Ltv(
        principal: Double,
        homePrice: Double,
        annualRatePct: Double,
        termYears: Int,
    ): Int {
        val targetBal = homePrice * 0.78
        if (principal <= targetBal) return 0
        val monthlyPi = computeMonthlyPi(principal, annualRatePct, termYears)
        val r = (annualRatePct / 100.0) / 12.0
        var bal = principal
        val maxMonths = termYears * 12
        for (m in 1..maxMonths) {
            val interest = bal * r
            val prinPaid = (monthlyPi - interest).coerceAtLeast(0.0)
            bal -= prinPaid
            if (bal <= targetBal) return m
        }
        return maxMonths
    }

    private fun roundToCents(v: Double): Double = (v * 100.0).roundToLong() / 100.0
}
