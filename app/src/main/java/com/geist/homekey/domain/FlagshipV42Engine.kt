package com.geist.homekey.domain

import com.geist.homekey.data.BudgetTransactionEntity
import com.geist.homekey.data.HouseGoalEntity
import com.geist.homekey.data.RecurringBillEntity
import org.json.JSONObject
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.roundToLong

// ============================================================================
// 1. 60-DAY UNDERWRITING "SEASONED FUNDS & LARGE-DEPOSIT PAPER TRAIL" SHIELD
// ============================================================================

data class FlaggedUnderwritingDeposit(
    val transactionId: String,
    val dateIso: String,
    val title: String,
    val amount: Double,
    val daysSinceDeposit: Int,
    val isInsideActive60DayWindow: Boolean,
    val exceeds50PctQualifyingIncomeRule: Boolean,
    val seasonedCleanDateIso: String,
    val daysUntilSeasonedClean: Int,
    val explanationTagKey: String, // UNEXPLAINED | INTERNAL_TRANSFER | TAX_REFUND | GIFT_FROM_FAMILY | SALE_OF_ASSET | BONUS_PAY
    val explanationLabel: String,
)

data class UnderwritingSeasonedFundsReport(
    val qualifyingMonthlyIncome: Double,
    val fannie50PctThresholdDollars: Double,
    val advisoryFlagThresholdDollars: Double,
    val payrollDepositsLast90dCount: Int,
    val flaggedDeposits: List<FlaggedUnderwritingDeposit>,
    val active60DayUnexplainedCount: Int,
    val nextAllCleanSeasonedDateIso: String,
    val readinessStatus: String, // CLEAN_SEASONED | DOCUMENTED_READY | NEEDS_PAPER_TRAIL
    val headlineSummary: String,
    val letterOfExplanationDraft: String,
    val paGiftLetterTemplate: String,
)

// ============================================================================
// 2. PA OFFER STRATEGY, SELLER-ASSIST & APPRAISAL-GAP CALCULATOR
// ============================================================================

data class OfferOptionComparison(
    val key: String, // SELLER_ASSIST | UNDER_ASK | FULL_ASK
    val title: String,
    val offerPrice: Double,
    val sellerAssistDollars: Double,
    val dayOneCashToClose: Double,
    val cashSavedDayOneVsBaseline: Double,
    val monthlyPitiHoaPmi: Double,
    val monthlyDeltaVsBaseline: Double,
    val summaryNote: String,
)

data class PaOfferAndAppraisalGapReport(
    val askingPrice: Double,
    val downPaymentPercent: Double,
    val requestedSellerAssistPercent: Double,
    val maxAllowedLtvSellerAssistPercent: Double,
    val effectiveSellerAssistDollars: Double,
    val isSellerAssistCapped: Boolean,
    val underAskDiscountPercent: Double,
    val verifiedDiamondTotalLiquidCash: Double,
    val baselineCashNeededWithoutReserve: Double,
    val threeMonthPostClosingEmergencyReserve: Double,
    val safeMaxAppraisalGapDollars: Double,
    val options: List<OfferOptionComparison>,
    val recommendationHeadline: String,
)

// ============================================================================
// 3. "3-PAYCHECK MAGIC MONTH" FINDER & WINDFALL / TAX-REFUND SPLITTER
// ============================================================================

data class ThreePaycheckMonthHit(
    val monthKey: String,
    val monthDisplayLabel: String,
    val paydayDatesIso: List<String>,
    val estimatedExtraPaycheckAmount: Double,
)

data class ThreePaycheckAndWindfallReport(
    val hasDetectedBiWeeklyPaydays: Boolean,
    val averageBiWeeklyPaycheck: Double,
    val latestPaydayDateIso: String,
    val upcomingThreePaycheckMonths: List<ThreePaycheckMonthHit>,
    val annualExtraPaycheckBoostDollars: Double,
    val windfallAmount: Double,
    val homeSweepPercent: Int,
    val homeSweepDollars: Double,
    val flexKeepDollars: Double,
    val monthsShavedByWindfall: Int,
    val daysShavedByWindfall: Int,
    val fiveYearCompoundedWindfallValue: Double,
)

// ============================================================================
// 4. ORGANIZATION MULTI-MONTH TREND & MONTHLY SPEND-CAP WATCHLIST
// ============================================================================

data class OrganizationTrendAndCapRow(
    val organizationKey: String,
    val organizationName: String,
    val categoryLabel: String,
    val thisMonthSpend: Double,
    val multiMonthAverageSpend: Double,
    val distinctMonthsActive: Int,
    val yearToDateSpend: Double,
    val deltaVsAverage: Double,
    val monthlyCapDollars: Double?,
    val capUsageFraction: Float,
    val isOverCap: Boolean,
)

data class OrganizationTrendsAndCapsReport(
    val selectedMonthKey: String,
    val rows: List<OrganizationTrendAndCapRow>,
    val cappedCount: Int,
    val overCapCount: Int,
)

// ============================================================================
// 5. DAY-1 MOVE-IN & PA HOMEOWNER EQUIPMENT PLANNER
// ============================================================================

data class MoveInCatalogItem(
    val key: String,
    val title: String,
    val categoryBadge: String,
    val typicalPaCost: Double,
    val selected: Boolean,
)

data class DayOneMoveInPlannerReport(
    val catalogItems: List<MoveInCatalogItem>,
    val selectedCount: Int,
    val selectedMoveInTotal: Double,
    val targetMoveInReserveSetting: Double,
    val realDiamondCashLeftAfterPaClosing: Double,
    val remainingBufferAfterMoveInItems: Double,
    val isCoveredByRealDiamondCash: Boolean,
    val statusSummary: String,
)

// ============================================================================
// 6. 7-DAY WEEKLY MONEY PULSE & TARGET MORTGAGE-RATE WATCH
// ============================================================================

data class WeeklyPulseAndRateWatchReport(
    val windowStartIso: String,
    val windowEndIso: String,
    val last7DaysSpent: Double,
    val last7DaysIncome: Double,
    val last7DaysHomeSetAside: Double,
    val weeklySafeSpendAllowance: Double,
    val weeklyPaceDelta: Double, // positive = under weekly allowance (good!)
    val upcoming7DayBillsTotal: Double,
    val upcoming7DayBillsCount: Int,
    val pulseStatus: String, // AHEAD | ON_PACE | OVER_PACE | QUIET
    val pulseHeadline: String,
    val currentRate30Yr: Double,
    val targetWatchRate30Yr: Double,
    val isTargetRateReached: Boolean,
    val rateDropNeededPercent: Double,
    val currentMonthlyPiti: Double,
    val monthlyPitiAtTargetRate: Double,
    val monthlySavingsAtTargetRate: Double,
    val thirtyYearSavingsAtTargetRate: Double,
    val extraBuyingPowerUnlockedAtTarget: Double,
)

object FlagshipV42Engine {

    private val monthFmt = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US)

    val depositTagLabels: Map<String, String> = linkedMapOf(
        "UNEXPLAINED" to "Needs Paper Trail",
        "INTERNAL_TRANSFER" to "Own-Account Transfer",
        "TAX_REFUND" to "IRS / PA Tax Refund",
        "GIFT_FROM_FAMILY" to "Documented Family Gift",
        "SALE_OF_ASSET" to "Sale of Vehicle / Item",
        "BONUS_PAY" to "Employer Bonus / Commission",
    )

    private data class MoveInTemplate(
        val key: String,
        val title: String,
        val badge: String,
        val cost: Double,
    )

    private val moveInTemplates: List<MoveInTemplate> = listOf(
        MoveInTemplate("rekey_locks", "Rekey Exterior Locks & Smart Deadbolt", "Day 1 Security", 185.0),
        MoveInTemplate("moving_truck", "Moving Truck, Boxes & Supplies", "Moving Day", 450.0),
        MoveInTemplate("utility_setup", "PA Electric/Water/Trash Turn-On & Deposits", "Utilities", 220.0),
        MoveInTemplate("paint_supplies", "Interior Paint & Primer (Before Furniture)", "Prep", 340.0),
        MoveInTemplate("window_blinds", "Bedroom & Living Room Window Blinds", "Privacy", 520.0),
        MoveInTemplate("pa_lawn_gear", "Lawn Mower & String Trimmer", "PA Yard", 420.0),
        MoveInTemplate("pa_winter_snow", "PA Winter Shovel, Ice Melt & Hose Shutoff", "PA Winter", 140.0),
        MoveInTemplate("radon_sump_backup", "Sump Pump Battery Backup / Detectors", "Basement", 480.0),
        MoveInTemplate("washer_dryer", "Washer & Dryer Set (if excluded)", "Appliances", 1_250.0),
    )

    // ========================================================================
    // 1. 60-DAY UNDERWRITING SEASONED FUNDS & LARGE-DEPOSIT SHIELD
    // ========================================================================

    fun parseDepositTagsMap(rawJson: String?): Map<String, String> {
        if (rawJson.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(rawJson)
            val map = LinkedHashMap<String, String>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = obj.optString(k).trim()
                if (k.isNotBlank() && v.isNotBlank()) map[k] = v
            }
            map
        }.getOrDefault(emptyMap())
    }

    fun serializeDepositTagsMap(map: Map<String, String>): String {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        return obj.toString()
    }

    fun evaluateUnderwritingSeasonedFunds(
        allEligibleTransactions: List<BudgetTransactionEntity>,
        goal: HouseGoalEntity,
        depositTagsJson: String?,
        today: LocalDate = LocalDate.now(),
    ): UnderwritingSeasonedFundsReport {
        val tagsMap = parseDepositTagsMap(depositTagsJson)
        val qualifyingMoIncome = (goal.grossAnnualIncome / 12.0).coerceAtLeast(goal.monthlyNetTakeHome).coerceAtLeast(2_000.0)
        val fannie50Threshold = roundToCents(qualifyingMoIncome * 0.50)
        val advisoryThreshold = roundToCents(min(1_000.0, max(500.0, qualifyingMoIncome * 0.25)))

        val payrollKeywords = listOf(
            "payroll", "direct dep", "paycheck", "salary", "employer",
            "adp", "gusto", "paychex", "workday", "wages",
        )
        fun isRegularPayroll(tx: BudgetTransactionEntity): Boolean {
            val combined = "${tx.title} ${tx.note}".lowercase(Locale.US)
            return tx.type == "INCOME" && payrollKeywords.any { combined.contains(it) }
        }

        val cutoff90 = today.minusDays(90)
        var payrollCount = 0
        val flagged = mutableListOf<FlaggedUnderwritingDeposit>()

        allEligibleTransactions
            .filter { it.type in setOf("INCOME", "HOUSE_DEPOSIT") && it.amount >= advisoryThreshold }
            .forEach { tx ->
                val date = runCatching { LocalDate.parse(tx.dateIso) }.getOrNull() ?: return@forEach
                if (date.isBefore(cutoff90) || date.isAfter(today.plusDays(1))) return@forEach

                if (isRegularPayroll(tx)) {
                    payrollCount++
                    return@forEach
                }

                // Internal House HYSA sweeps explicitly titled "House Fund Transfer" or "Sweep" default to INTERNAL_TRANSFER unless overridden
                val defaultTag = if (tx.type == "HOUSE_DEPOSIT") "INTERNAL_TRANSFER" else "UNEXPLAINED"
                val tagKey = tagsMap[tx.id]?.takeIf { it in depositTagLabels } ?: defaultTag
                val daysAgo = ChronoUnit.DAYS.between(date, today).toInt().coerceAtLeast(0)
                val cleanDate = date.plusDays(61)
                val daysLeft = ChronoUnit.DAYS.between(today, cleanDate).toInt().coerceAtLeast(0)

                flagged.add(
                    FlaggedUnderwritingDeposit(
                        transactionId = tx.id,
                        dateIso = tx.dateIso,
                        title = tx.title,
                        amount = roundToCents(tx.amount),
                        daysSinceDeposit = daysAgo,
                        isInsideActive60DayWindow = daysAgo <= 60,
                        exceeds50PctQualifyingIncomeRule = tx.amount >= fannie50Threshold,
                        seasonedCleanDateIso = cleanDate.toString(),
                        daysUntilSeasonedClean = daysLeft,
                        explanationTagKey = tagKey,
                        explanationLabel = depositTagLabels[tagKey] ?: "Needs Paper Trail",
                    )
                )
            }

        val sortedFlagged = flagged.sortedBy { it.daysSinceDeposit }
        val active60d = sortedFlagged.filter { it.isInsideActive60DayWindow }
        val unexplained60d = active60d.count { it.explanationTagKey == "UNEXPLAINED" }

        val nextAllCleanIso = active60d
            .filter { it.explanationTagKey == "UNEXPLAINED" }
            .maxByOrNull { it.seasonedCleanDateIso }
            ?.seasonedCleanDateIso
            ?: today.toString()

        val (status, headline) = when {
            active60d.isEmpty() ->
                "CLEAN_SEASONED" to "60-Day Statements Clean: Zero non-payroll large deposits in your active 2-statement lender window."
            unexplained60d == 0 ->
                "DOCUMENTED_READY" to "${active60d.size} deposit(s) in your 60-day window — all tagged with underwriting paper-trail notes."
            else ->
                "NEEDS_PAPER_TRAIL" to "$unexplained60d large non-payroll deposit(s) in your last 60 days need a source tag or seasons clean by $nextAllCleanIso."
        }

        val loeLines = buildString {
            appendLine("MORTGAGE UNDERWRITING — LETTER OF EXPLANATION (LARGE DEPOSITS)")
            appendLine("Date: $today")
            appendLine("Institution: Diamond Credit Union (Primary Verified Vault)")
            appendLine()
            appendLine("To Whom It May Concern,")
            appendLine("Please accept this explanation and source documentation summary for the following non-payroll deposit(s):")
            appendLine()
            if (sortedFlagged.isEmpty()) {
                appendLine("• No non-payroll large deposits occurred within the 60-day bank statement review period.")
            } else {
                sortedFlagged.forEach { d ->
                    appendLine(
                        String.format(
                            Locale.US,
                            "• %s — %s ($%,.2f): Source = %s (Seasoned 60+ days on %s)",
                            d.dateIso,
                            d.title,
                            d.amount,
                            d.explanationLabel,
                            d.seasonedCleanDateIso,
                        )
                    )
                }
            }
            appendLine()
            appendLine("None of the funds above represent undisclosed borrowed funds, loans, or new debt obligations.")
            appendLine("Supporting statements/receipts attached.")
        }

        val giftTemplate = buildString {
            appendLine("PENNSYLVANIA MORTGAGE GIFT LETTER TEMPLATE")
            appendLine("Date: $today")
            appendLine("Target Property: Pennsylvania Primary Residence")
            appendLine()
            appendLine("I/We hereby certify that I/we have made (or will make) a bona fide gift of \$__________ to the Borrower(s) toward the purchase of their primary residence.")
            appendLine("1. Relationship to Borrower: ______________________")
            appendLine("2. Source Institution & Account: __________________")
            appendLine("3. No repayment of this gift is expected or implied, either in the form of cash or future services, and no lien will be filed against the property.")
            appendLine()
            appendLine("Donor Signature: _______________________   Date: __________")
            appendLine("Borrower Signature: ____________________   Date: __________")
        }

        return UnderwritingSeasonedFundsReport(
            qualifyingMonthlyIncome = roundToCents(qualifyingMoIncome),
            fannie50PctThresholdDollars = fannie50Threshold,
            advisoryFlagThresholdDollars = advisoryThreshold,
            payrollDepositsLast90dCount = payrollCount,
            flaggedDeposits = sortedFlagged,
            active60DayUnexplainedCount = unexplained60d,
            nextAllCleanSeasonedDateIso = nextAllCleanIso,
            readinessStatus = status,
            headlineSummary = headline,
            letterOfExplanationDraft = loeLines.trim(),
            paGiftLetterTemplate = giftTemplate.trim(),
        )
    }

    // ========================================================================
    // 2. PA OFFER STRATEGY, SELLER-ASSIST & APPRAISAL-GAP CALCULATOR
    // ========================================================================

    fun evaluatePaOfferAndAppraisalGap(
        goal: HouseGoalEntity,
        paClosingReport: PaCountyClosingBreakdownReport,
        verifiedDiamondTotalLiquidCash: Double,
        requestedSellerAssistPercent: Double,
        underAskDiscountPercent: Double,
        activeInterestRatePercent: Double,
    ): PaOfferAndAppraisalGapReport {
        val askPrice = paClosingReport.homePrice.coerceAtLeast(50_000.0)
        val downPct = paClosingReport.downPaymentPercent.coerceIn(3.0, 95.0)

        // Fannie Mae / Freddie Mac Conventional IPC (Interested Party Contribution) Max Caps on Primary Residence
        val maxLtvAssistPct = when {
            downPct < 10.0 -> 3.0
            downPct < 25.0 -> 6.0
            else -> 9.0
        }
        val safeReqAssistPct = requestedSellerAssistPercent.coerceIn(0.0, 9.0)
        val cappedAssistPct = min(safeReqAssistPct, maxLtvAssistPct)
        val rawAssistDollars = askPrice * (cappedAssistPct / 100.0)
        // Seller assist cannot exceed actual closing costs + prepaids
        val effectiveAssistDollars = roundToCents(min(rawAssistDollars, paClosingReport.totalPaClosingCostsAndPrepaids))
        val wasCapped = safeReqAssistPct > maxLtvAssistPct + 0.01 || rawAssistDollars > paClosingReport.totalPaClosingCostsAndPrepaids + 1.0

        val baseMort = HomeSavingsCalculator.computeMortgageAndAffordability(
            goal = goal,
            overrideHomePrice = askPrice,
            overrideDownPercent = downPct,
            overrideInterestRate = activeInterestRatePercent,
        )
        val baseDayOneCash = roundToCents(paClosingReport.downPaymentDollars + paClosingReport.totalPaClosingCostsAndPrepaids)

        // Option A: Full Ask + PA Seller Assist
        val assistDayOneCash = roundToCents((baseDayOneCash - effectiveAssistDollars).coerceAtLeast(paClosingReport.downPaymentDollars))
        val optSellerAssist = OfferOptionComparison(
            key = "SELLER_ASSIST",
            title = String.format(Locale.US, "Ask + %.1f%% PA Seller Assist", cappedAssistPct),
            offerPrice = askPrice,
            sellerAssistDollars = effectiveAssistDollars,
            dayOneCashToClose = assistDayOneCash,
            cashSavedDayOneVsBaseline = roundToCents(baseDayOneCash - assistDayOneCash),
            monthlyPitiHoaPmi = roundToCents(baseMort.totalMonthlyPayment),
            monthlyDeltaVsBaseline = 0.0,
            summaryNote = String.format(
                Locale.US,
                "Keeps +$%,.0f extra cash inside your Diamond account on closing day (capped at %.0f%% LTV / actual PA closing costs).",
                baseDayOneCash - assistDayOneCash,
                maxLtvAssistPct,
            ),
        )

        // Option B: Clean Under-Ask Price Reduction
        val discPct = underAskDiscountPercent.coerceIn(0.5, 15.0)
        val discountedPrice = roundToCents(askPrice * (1.0 - discPct / 100.0))
        val discClosing = FlagshipV40Engine.evaluatePaCountyClosingBreakdown(
            profileKey = paClosingReport.selectedProfile.key,
            customBuyerTransferTaxPercent = paClosingReport.effectiveBuyerTransferTaxPercent,
            homePrice = discountedPrice,
            downPaymentPercent = downPct,
            annualInterestRatePercent = activeInterestRatePercent,
            goal = goal,
            verifiedDiamondHomeCash = paClosingReport.verifiedDiamondHomeCash,
        )
        val discMort = HomeSavingsCalculator.computeMortgageAndAffordability(
            goal = goal,
            overrideHomePrice = discountedPrice,
            overrideDownPercent = downPct,
            overrideInterestRate = activeInterestRatePercent,
        )
        val discDayOneCash = roundToCents(discClosing.downPaymentDollars + discClosing.totalPaClosingCostsAndPrepaids)
        val optUnderAsk = OfferOptionComparison(
            key = "UNDER_ASK",
            title = String.format(Locale.US, "Clean -%.1f%% Under-Ask Offer", discPct),
            offerPrice = discountedPrice,
            sellerAssistDollars = 0.0,
            dayOneCashToClose = discDayOneCash,
            cashSavedDayOneVsBaseline = roundToCents(baseDayOneCash - discDayOneCash),
            monthlyPitiHoaPmi = roundToCents(discMort.totalMonthlyPayment),
            monthlyDeltaVsBaseline = roundToCents(discMort.totalMonthlyPayment - baseMort.totalMonthlyPayment),
            summaryNote = String.format(
                Locale.US,
                "Lowers monthly PITI by $%,.0f/mo ($%,.0f over 30 yrs) and trims PA transfer tax + down payment by $%,.0f.",
                abs(discMort.totalMonthlyPayment - baseMort.totalMonthlyPayment),
                abs(discMort.totalMonthlyPayment - baseMort.totalMonthlyPayment) * 360.0,
                baseDayOneCash - discDayOneCash,
            ),
        )

        // Option C: Baseline Clean Full-Ask
        val optFullAsk = OfferOptionComparison(
            key = "FULL_ASK",
            title = "Clean Full-Ask Offer (No Credits)",
            offerPrice = askPrice,
            sellerAssistDollars = 0.0,
            dayOneCashToClose = baseDayOneCash,
            cashSavedDayOneVsBaseline = 0.0,
            monthlyPitiHoaPmi = roundToCents(baseMort.totalMonthlyPayment),
            monthlyDeltaVsBaseline = 0.0,
            summaryNote = "Strongest clean terms in multiple-offer PA bidding when sellers prioritize net proceeds without credits.",
        )

        // Safe Appraisal-Gap Cap: protects 3 months of PITI (or goal.moveInReserveAmount, whichever is greater)
        val threeMoReserve = roundToCents(max(goal.moveInReserveAmount, baseMort.totalMonthlyPayment * 3.0))
        val safeGap = roundToCents((verifiedDiamondTotalLiquidCash - baseDayOneCash - threeMoReserve).coerceAtLeast(0.0))

        val recHeadline = when {
            safeGap >= 5_000.0 ->
                String.format(
                    Locale.US,
                    "Strong Cash Position: You can cover closing + keep a $%,.0f 3-mo reserve + back up to a $%,.0f appraisal-gap cap.",
                    threeMoReserve,
                    safeGap,
                )
            verifiedDiamondTotalLiquidCash >= assistDayOneCash + threeMoReserve ->
                String.format(
                    Locale.US,
                    "Seller-Assist Sweet Spot: Requesting $%,.0f in PA seller assist protects your full $%,.0f post-closing safety cushion!",
                    effectiveAssistDollars,
                    threeMoReserve,
                )
            else ->
                String.format(
                    Locale.US,
                    "Cash-Building Phase: Keep Appraisal Contingency intact ($0 gap waiver) and target %.1f%% PA Seller Assist to reduce upfront cash by $%,.0f.",
                    cappedAssistPct,
                    effectiveAssistDollars,
                )
        }

        return PaOfferAndAppraisalGapReport(
            askingPrice = askPrice,
            downPaymentPercent = downPct,
            requestedSellerAssistPercent = safeReqAssistPct,
            maxAllowedLtvSellerAssistPercent = maxLtvAssistPct,
            effectiveSellerAssistDollars = effectiveAssistDollars,
            isSellerAssistCapped = wasCapped,
            underAskDiscountPercent = discPct,
            verifiedDiamondTotalLiquidCash = roundToCents(verifiedDiamondTotalLiquidCash),
            baselineCashNeededWithoutReserve = baseDayOneCash,
            threeMonthPostClosingEmergencyReserve = threeMoReserve,
            safeMaxAppraisalGapDollars = safeGap,
            options = listOf(optSellerAssist, optUnderAsk, optFullAsk),
            recommendationHeadline = recHeadline,
        )
    }

    // ========================================================================
    // 3. "3-PAYCHECK MAGIC MONTH" FINDER & WINDFALL / TAX-REFUND SPLITTER
    // ========================================================================

    fun evaluateThreePaycheckAndWindfall(
        allEligibleTransactions: List<BudgetTransactionEntity>,
        goal: HouseGoalEntity,
        remainingCashToCloseGap: Double,
        windfallCandidateAmount: Double,
        homeSweepPercent: Int,
        today: LocalDate = LocalDate.now(),
    ): ThreePaycheckAndWindfallReport {
        // Detect real bi-weekly paycheck cadence strictly from real INCOME transactions (>= $350)
        val paydayTxs = allEligibleTransactions
            .filter { it.type == "INCOME" && it.amount >= 350.0 }
            .mapNotNull { tx ->
                runCatching { LocalDate.parse(tx.dateIso) to tx.amount }.getOrNull()
            }
            .sortedBy { it.first }

        // Deduplicate same-day split payroll deposits by summing amounts on the same date
        val byDate = LinkedHashMap<LocalDate, Double>()
        for ((d, amt) in paydayTxs) {
            byDate[d] = (byDate[d] ?: 0.0) + amt
        }
        val distinctPaydays: List<Pair<LocalDate, Double>> = byDate.map { it.key to it.value }

        var isBiWeekly = false
        var avgPaycheck = 0.0
        var latestDateIso = ""
        val magicMonths = mutableListOf<ThreePaycheckMonthHit>()

        if (distinctPaydays.size >= 2) {
            val recent = distinctPaydays.takeLast(6)
            val gaps = recent.zipWithNext { a, b -> ChronoUnit.DAYS.between(a.first, b.first) }
                .filter { it in 7..35 }
                .sorted()
            val medianGap = if (gaps.isNotEmpty()) gaps[gaps.size / 2] else 0L
            if (medianGap in 12L..16L) {
                isBiWeekly = true
                avgPaycheck = roundToCents(recent.map { it.second }.average())
                val anchor = recent.last().first
                latestDateIso = anchor.toString()

                // Project bi-weekly paydays (+14 days) across the next 12 calendar months
                val startYm = YearMonth.from(today)
                val endDate = startYm.plusMonths(12).atEndOfMonth()
                var cursor = anchor
                while (cursor.isBefore(startYm.atDay(1))) {
                    cursor = cursor.plusDays(14)
                }
                // Also step back by 14d while still >= startYm.atDay(1) if anchor was ahead
                while (!cursor.minusDays(14).isBefore(startYm.atDay(1))) {
                    cursor = cursor.minusDays(14)
                }

                val datesByYm = LinkedHashMap<YearMonth, MutableList<LocalDate>>()
                var walk = cursor
                while (!walk.isAfter(endDate)) {
                    datesByYm.getOrPut(YearMonth.from(walk)) { mutableListOf() }.add(walk)
                    walk = walk.plusDays(14)
                }

                datesByYm.forEach { (ym, dates) ->
                    if (dates.size >= 3) {
                        magicMonths.add(
                            ThreePaycheckMonthHit(
                                monthKey = ym.toString(),
                                monthDisplayLabel = ym.format(monthFmt),
                                paydayDatesIso = dates.map { it.toString() },
                                estimatedExtraPaycheckAmount = avgPaycheck,
                            )
                        )
                    }
                }
            }
        }

        val annualExtraBoost = roundToCents(magicMonths.sumOf { it.estimatedExtraPaycheckAmount })

        // Windfall / Tax Refund / Bonus Splitter
        val safeWindfall = windfallCandidateAmount.coerceAtLeast(0.0)
        val safeSweepPct = homeSweepPercent.coerceIn(0, 100)
        val sweepDollars = roundToCents(safeWindfall * (safeSweepPct / 100.0))
        val keepDollars = roundToCents(safeWindfall - sweepDollars)

        val baseContrib = goal.plannedMonthlyContribution.coerceAtLeast(100.0)
        val dailySaveRate = baseContrib / 30.4375
        val baseProj = HomeSavingsCalculator.projectSavingsTimeline(
            currentSaved = 0.0,
            totalTarget = remainingCashToCloseGap.coerceAtLeast(0.0),
            monthlyContribution = baseContrib,
            annualApyPercent = goal.hysaApyPercent,
        )
        val afterWindfallProj = HomeSavingsCalculator.projectSavingsTimeline(
            currentSaved = sweepDollars,
            totalTarget = remainingCashToCloseGap.coerceAtLeast(0.0),
            monthlyContribution = baseContrib,
            annualApyPercent = goal.hysaApyPercent,
        )
        val monthsShaved = if (sweepDollars > 0.0) (baseProj.monthsToGoal - afterWindfallProj.monthsToGoal).coerceAtLeast(0) else 0
        val daysShaved = if (sweepDollars > 0.0) max(monthsShaved * 30, (sweepDollars / dailySaveRate).roundToInt()) else 0
        val fiveYrVal = roundToCents(sweepDollars * (1.0 + (goal.hysaApyPercent.coerceAtLeast(0.0) / 100.0)).pow(5.0))

        return ThreePaycheckAndWindfallReport(
            hasDetectedBiWeeklyPaydays = isBiWeekly,
            averageBiWeeklyPaycheck = avgPaycheck,
            latestPaydayDateIso = latestDateIso,
            upcomingThreePaycheckMonths = magicMonths,
            annualExtraPaycheckBoostDollars = annualExtraBoost,
            windfallAmount = roundToCents(safeWindfall),
            homeSweepPercent = safeSweepPct,
            homeSweepDollars = sweepDollars,
            flexKeepDollars = keepDollars,
            monthsShavedByWindfall = monthsShaved,
            daysShavedByWindfall = daysShaved,
            fiveYearCompoundedWindfallValue = fiveYrVal,
        )
    }

    // ========================================================================
    // 4. ORGANIZATION MULTI-MONTH TREND & MONTHLY SPEND-CAP WATCHLIST
    // ========================================================================

    fun parseOrganizationCaps(rawJson: String?): Map<String, Double> {
        if (rawJson.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(rawJson)
            val out = LinkedHashMap<String, Double>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next().trim().lowercase(Locale.US)
                val v = obj.optDouble(k, 0.0)
                if (k.isNotBlank() && v > 0.0) out[k] = roundToCents(v)
            }
            out
        }.getOrDefault(emptyMap())
    }

    fun serializeOrganizationCaps(map: Map<String, Double>): String {
        val obj = JSONObject()
        map.forEach { (k, v) ->
            if (k.isNotBlank() && v > 0.0) obj.put(k.trim().lowercase(Locale.US), roundToCents(v))
        }
        return obj.toString()
    }

    fun normalizeOrgName(rawTitle: String): String {
        val trimmed = rawTitle.trim()
        if (trimmed.isBlank()) return "Other Activity"
        val stripped = trimmed
            .replace(Regex("""\s+(?:#|store\s*#?)\s*\d+.*$""", RegexOption.IGNORE_CASE), "")
            .trim()
        return stripped.ifBlank { trimmed }
    }

    fun evaluateOrganizationTrendsAndCaps(
        allTimeEntries: List<CheckbookLedgerEntry>,
        selectedMonthKey: String,
        organizationCapsJson: String?,
    ): OrganizationTrendsAndCapsReport {
        val capsMap = parseOrganizationCaps(organizationCapsJson)
        val expenseEntries = allTimeEntries.filter { it.transaction.type == "EXPENSE" && it.transaction.amount > 0.0 }
        val totalDistinctExpenseMonths = expenseEntries.map { it.transaction.monthKey }.distinct().size.coerceAtLeast(1)
        val selectedYearPrefix = selectedMonthKey.take(4)

        val grouped = expenseEntries.groupBy { normalizeOrgName(it.displayTitle).lowercase(Locale.US) }
        val candidateKeys = (grouped.keys + capsMap.keys).distinct()

        val rows = candidateKeys.mapNotNull { key ->
            val list = grouped[key].orEmpty()
            val cap = capsMap[key]
            val thisMonth = roundToCents(
                list.filter { it.transaction.monthKey == selectedMonthKey }.sumOf { it.transaction.amount }
            )
            if (thisMonth <= 0.0 && cap == null) return@mapNotNull null

            val displayName = if (list.isNotEmpty()) {
                normalizeOrgName(list.first().displayTitle)
            } else {
                key.split(" ").joinToString(" ") { w -> w.replaceFirstChar { it.titlecase(Locale.US) } }
            }
            val catLabel = list.firstOrNull()?.categoryLabel ?: "Spending Cap"
            val orgMonthsActive = list.map { it.transaction.monthKey }.distinct().size
            val allTimeSum = list.sumOf { it.transaction.amount }
            // Average across total active budget history months so occasional places aren't overstated
            val multiMoAvg = roundToCents(allTimeSum / totalDistinctExpenseMonths.toDouble())
            val ytd = roundToCents(
                list.filter { it.transaction.monthKey.startsWith(selectedYearPrefix) }.sumOf { it.transaction.amount }
            )
            val usageFrac = if (cap != null && cap > 0.0) (thisMonth / cap).toFloat() else 0f
            val overCap = cap != null && thisMonth > cap + 0.01

            OrganizationTrendAndCapRow(
                organizationKey = key,
                organizationName = displayName,
                categoryLabel = catLabel,
                thisMonthSpend = thisMonth,
                multiMonthAverageSpend = multiMoAvg,
                distinctMonthsActive = orgMonthsActive,
                yearToDateSpend = ytd,
                deltaVsAverage = roundToCents(thisMonth - multiMoAvg),
                monthlyCapDollars = cap,
                capUsageFraction = usageFrac,
                isOverCap = overCap,
            )
        }.sortedWith(
            compareByDescending<OrganizationTrendAndCapRow> { it.isOverCap }
                .thenByDescending { it.monthlyCapDollars != null }
                .thenByDescending { it.thisMonthSpend }
        )

        return OrganizationTrendsAndCapsReport(
            selectedMonthKey = selectedMonthKey,
            rows = rows,
            cappedCount = rows.count { it.monthlyCapDollars != null },
            overCapCount = rows.count { it.isOverCap },
        )
    }

    // ========================================================================
    // 5. DAY-1 MOVE-IN & PA HOMEOWNER EQUIPMENT PLANNER
    // ========================================================================

    fun evaluateDayOneMoveInPlanner(
        selectedKeysCsv: String?,
        goal: HouseGoalEntity,
        paClosingReport: PaCountyClosingBreakdownReport,
        verifiedDiamondTotalLiquidCash: Double,
    ): DayOneMoveInPlannerReport {
        val selectedSet = selectedKeysCsv.orEmpty()
            .split(",")
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .toSet()

        val items = moveInTemplates.map { t ->
            MoveInCatalogItem(
                key = t.key,
                title = t.title,
                categoryBadge = t.badge,
                typicalPaCost = t.cost,
                selected = t.key in selectedSet,
            )
        }
        val selectedItems = items.filter { it.selected }
        val moveInTotal = roundToCents(selectedItems.sumOf { it.typicalPaCost })
        val upfrontDownAndPaClosing = paClosingReport.downPaymentDollars + paClosingReport.totalPaClosingCostsAndPrepaids
        val realLeftAfterClosing = roundToCents((verifiedDiamondTotalLiquidCash - upfrontDownAndPaClosing).coerceAtLeast(0.0))
        val bufferAfterMoveIn = roundToCents(realLeftAfterClosing - moveInTotal)
        val covered = realLeftAfterClosing >= moveInTotal

        val summary = when {
            selectedItems.isEmpty() ->
                "Tap only the Day-1 items your target home actually needs — zero artificial move-in costs pre-checked."
            covered && bufferAfterMoveIn >= 3_000.0 ->
                String.format(
                    Locale.US,
                    "Day-1 Ready: Your verified Diamond cash covers PA closing + $%,.0f of move-in gear with $%,.0f emergency reserve still untouched!",
                    moveInTotal,
                    bufferAfterMoveIn,
                )
            covered ->
                String.format(
                    Locale.US,
                    "Covered ($%,.0f left after closing & Day-1 items) — keep building your post-closing emergency cushion.",
                    bufferAfterMoveIn,
                )
            else ->
                String.format(
                    Locale.US,
                    "Short by $%,.0f after upfront PA closing costs — phase non-urgent gear into Month 2–3 after move-in.",
                    abs(bufferAfterMoveIn),
                )
        }

        return DayOneMoveInPlannerReport(
            catalogItems = items,
            selectedCount = selectedItems.size,
            selectedMoveInTotal = moveInTotal,
            targetMoveInReserveSetting = roundToCents(goal.moveInReserveAmount),
            realDiamondCashLeftAfterPaClosing = realLeftAfterClosing,
            remainingBufferAfterMoveInItems = bufferAfterMoveIn,
            isCoveredByRealDiamondCash = covered,
            statusSummary = summary,
        )
    }

    // ========================================================================
    // 6. 7-DAY WEEKLY MONEY PULSE & TARGET MORTGAGE-RATE WATCH
    // ========================================================================

    fun evaluateWeeklyPulseAndTargetRateWatch(
        allEligibleTransactions: List<BudgetTransactionEntity>,
        recurringBills: List<RecurringBillEntity>,
        dailySafeSpendAllowance: Double,
        goal: HouseGoalEntity,
        activeMortgage: MortgageBreakdown,
        targetWatchRate30Yr: Double,
        today: LocalDate = LocalDate.now(),
    ): WeeklyPulseAndRateWatchReport {
        val start7d = today.minusDays(6)

        var spent7d = 0.0
        var income7d = 0.0
        var home7d = 0.0

        allEligibleTransactions.forEach { tx ->
            val d = runCatching { LocalDate.parse(tx.dateIso) }.getOrNull() ?: return@forEach
            if (!d.isBefore(start7d) && !d.isAfter(today)) {
                when (tx.type) {
                    "EXPENSE" -> spent7d += tx.amount
                    "INCOME" -> income7d += tx.amount
                    "HOUSE_DEPOSIT" -> home7d += tx.amount
                }
            }
        }

        val weeklySafe = roundToCents((dailySafeSpendAllowance.coerceAtLeast(0.0)) * 7.0)
        val delta = roundToCents(weeklySafe - spent7d)

        var bills7dTotal = 0.0
        var bills7dCount = 0
        val ym = YearMonth.from(today)
        recurringBills.forEach { b ->
            val thisMo = ym.atDay(b.dueDayOfMonth.coerceIn(1, ym.lengthOfMonth()))
            val nextDue = if (thisMo.isBefore(today)) {
                val nYm = ym.plusMonths(1)
                nYm.atDay(b.dueDayOfMonth.coerceIn(1, nYm.lengthOfMonth()))
            } else {
                thisMo
            }
            val daysAway = ChronoUnit.DAYS.between(today, nextDue).toInt()
            if (daysAway in 0..7) {
                bills7dTotal += b.amount
                bills7dCount++
            }
        }

        val (pulseStatus, pulseHeadline) = when {
            spent7d == 0.0 && income7d == 0.0 && home7d == 0.0 ->
                "QUIET" to "No transactions logged in the past 7 days — sync Plaid or log activity to track your weekly pulse."
            weeklySafe > 0.0 && delta >= 50.0 ->
                "AHEAD" to String.format(
                    Locale.US,
                    "Under Weekly Pace by +$%,.0f! Spent $%,.0f vs. $%,.0f 7-day safe allowance.",
                    delta,
                    spent7d,
                    weeklySafe,
                )
            weeklySafe > 0.0 && delta >= -25.0 ->
                "ON_PACE" to String.format(
                    Locale.US,
                    "Right on Weekly Pace: $%,.0f spent over the last 7 days.",
                    spent7d,
                )
            else ->
                "OVER_PACE" to String.format(
                    Locale.US,
                    "Heads-Up: Last 7 days spending ($%,.0f) ran $%,.0f above your 7-day safe pace.",
                    spent7d,
                    abs(delta),
                )
        }

        // Target Mortgage-Rate Watch
        val currentRate = activeMortgage.interestRatePercent
        val safeTargetRate = targetWatchRate30Yr.coerceIn(2.5, 10.5)
        val targetHit = currentRate <= safeTargetRate + 0.005
        val dropNeeded = roundToCents((currentRate - safeTargetRate).coerceAtLeast(0.0))

        val targetMort = HomeSavingsCalculator.computeMortgageAndAffordability(
            goal = goal,
            overrideHomePrice = activeMortgage.homePrice,
            overrideDownPercent = activeMortgage.downPaymentPercent,
            overrideInterestRate = safeTargetRate,
            overrideTermYears = activeMortgage.termYears,
            overrideHoaMonthly = activeMortgage.monthlyHoa,
        )
        val moSavings = roundToCents((activeMortgage.totalMonthlyPayment - targetMort.totalMonthlyPayment).coerceAtLeast(0.0))
        val lifeSavings = roundToCents(moSavings * (activeMortgage.termYears * 12).toDouble())
        val extraPower = roundToCents((targetMort.recommendedMaxHomePrice - activeMortgage.recommendedMaxHomePrice).coerceAtLeast(0.0))

        return WeeklyPulseAndRateWatchReport(
            windowStartIso = start7d.toString(),
            windowEndIso = today.toString(),
            last7DaysSpent = roundToCents(spent7d),
            last7DaysIncome = roundToCents(income7d),
            last7DaysHomeSetAside = roundToCents(home7d),
            weeklySafeSpendAllowance = weeklySafe,
            weeklyPaceDelta = delta,
            upcoming7DayBillsTotal = roundToCents(bills7dTotal),
            upcoming7DayBillsCount = bills7dCount,
            pulseStatus = pulseStatus,
            pulseHeadline = pulseHeadline,
            currentRate30Yr = roundToCents(currentRate),
            targetWatchRate30Yr = roundToCents(safeTargetRate),
            isTargetRateReached = targetHit,
            rateDropNeededPercent = dropNeeded,
            currentMonthlyPiti = roundToCents(activeMortgage.totalMonthlyPayment),
            monthlyPitiAtTargetRate = roundToCents(targetMort.totalMonthlyPayment),
            monthlySavingsAtTargetRate = moSavings,
            thirtyYearSavingsAtTargetRate = lifeSavings,
            extraBuyingPowerUnlockedAtTarget = extraPower,
        )
    }

    private fun roundToCents(v: Double): Double = (v * 100.0).roundToLong() / 100.0
}
