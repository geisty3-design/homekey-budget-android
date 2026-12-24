package com.geist.homekey.domain

import com.geist.homekey.data.BudgetCategoryEntity
import com.geist.homekey.data.BudgetTransactionEntity
import com.geist.homekey.data.FinancialAccountEntity
import com.geist.homekey.data.HouseGoalEntity
import com.geist.homekey.data.SavedPropertyEntity
import org.json.JSONObject
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

// ============================================================================
// 1. "MAKE AN OFFER" 3-TIER NEGOTIATION & EARNEST-MONEY PLAYBOOK
// ============================================================================

data class OfferStrategyTier(
    val tierName: String,
    val badgeLabel: String,
    val offerPrice: Double,
    val discountFromAskingDollars: Double,
    val sellerAssistAskedDollars: Double,
    val earnestMoneyDepositDollars: Double,
    val earnestCoveredByRealDiamondCash: Boolean,
    val netCashDueAtClosingTable: Double,
    val estimatedMonthlyPitiHoaPmi: Double,
    val strategyNote: String,
)

data class OfferNegotiationPlaybook(
    val property: SavedPropertyEntity,
    val realDiamondLiquidCash: Double,
    val tourRepairEstimate: Double,
    val tiers: List<OfferStrategyTier>,
    val shareableAgentBrief: String,
)

// ============================================================================
// 2. PA HOMEBUYER ASSISTANCE (PHFA K-FIT / KEYSTONE) & TAX SHIELD ESTIMATOR
// ============================================================================

data class PaAssistanceConfig(
    val includeKfitFivePercentForgivable: Boolean = false,
    val includeKeystoneAdvantageLoan: Boolean = false,
    val localGrantDollars: Double = 0.0,
)

data class PaHomebuyerAssistanceReport(
    val config: PaAssistanceConfig,
    val targetHomePrice: Double,
    val pureDiamondCashSaved: Double,
    val baseTotalCashNeeded: Double,
    val pureDiamondCashGap: Double,
    val kfitFivePercentDollars: Double,
    val keystoneAdvantageDollars: Double,
    val localGrantDollars: Double,
    val totalAssistanceSelected: Double,
    val assistedOutOfPocketCashNeeded: Double,
    val assistedRemainingCashGap: Double,
    val keystoneMonthlyPaymentAdd: Double,
    val yearOneMortgageInterestPaid: Double,
    val estimatedMonthlyTaxShieldSavings: Double,
    val taxShieldNote: String,
)

// ============================================================================
// 3. REAL COMMUTE + HEATING / UTILITY FOOTPRINT PER SAVED HOME
// ============================================================================

data class PropertyCommuteAndUtilityFootprint(
    val heatingProfileKey: String,
    val heatingProfileLabel: String,
    val monthlyHeatingAndElectricEstimate: Double,
    val monthlyWaterSewerTrashEstimate: Double,
    val totalMonthlyUtilitiesEstimate: Double,
    val monthlyCommuteMiles: Double,
    val monthlyCommuteFuelCost: Double,
    val combinedMonthlyCommuteAndUtilities: Double,
)

// ============================================================================
// 4. 90-DAY CLOSING COUNTDOWN & MOVE-IN MASTER COMMAND CENTER
// ============================================================================

data class ClosingPhaseMilestone(
    val key: String,
    val phaseLabel: String,
    val title: String,
    val detail: String,
    val estimatedOutOfPocket: Double,
    val checked: Boolean,
)

data class ClosingCountdownAndMoveInReport(
    val milestones: List<ClosingPhaseMilestone>,
    val completedCount: Int,
    val totalCount: Int,
    val progressFraction: Float,
    val totalPreClosingAndMoveInPocketCosts: Double,
    val remainingUnpaidMoveInCosts: Double,
)

// ============================================================================
// 5. SMART DEBT-TO-DTI ACCELERATOR & MORTGAGE BUYING-POWER UNLOCKER
// ============================================================================

data class DebtPayoffUnlockRow(
    val accountName: String,
    val balanceDollars: Double,
    val monthlyPaymentDollars: Double,
    val aprPercent: Double,
    val buyingPowerUnlockedDollars: Double,
    val buyingPowerPerThousandPayoff: Double,
)

data class DebtToDtiBuyingPowerReport(
    val totalMonthlyDebtObligations: Double,
    val buyingPowerPer100MonthlyDebtCut: Double,
    val totalBuyingPowerUnlockableIfDebtFree: Double,
    val rankedPayoffRows: List<DebtPayoffUnlockRow>,
    val headlineRecommendation: String,
)

// ============================================================================
// 6. MULTI-MONTH FINANCIAL WRAPPED / CASH-FLOW TREND ANALYTICS
// ============================================================================

data class MonthCashFlowBar(
    val monthKey: String,
    val shortLabel: String,
    val moneyIn: Double,
    val moneyOut: Double,
    val setAside: Double,
    val netFlow: Double,
)

data class MultiMonthWrappedReport(
    val monthsAnalyzedCount: Int,
    val allTimeMoneyIn: Double,
    val allTimeMoneyOut: Double,
    val allTimeSetAside: Double,
    val allTimeNetSavedAndKept: Double,
    val savingsAndPositiveFlowRatePct: Double,
    val averageMonthlyOutflow: Double,
    val bestMonthLabel: String,
    val recentSixMonthsBars: List<MonthCashFlowBar>,
    val topAllTimeCategories: List<SpendingDestinationSlice>,
    val topAllTimeMerchants: List<SpendingDestinationSlice>,
)

object HomeMasteryV3Engine {

    // ========================================================================
    // 1. "MAKE AN OFFER" 3-TIER NEGOTIATION PLAYBOOK
    // ========================================================================

    fun buildOfferPlaybook(
        property: SavedPropertyEntity,
        goal: HouseGoalEntity,
        realDiamondLiquidCash: Double,
    ): OfferNegotiationPlaybook {
        val asking = property.askingPrice.coerceAtLeast(50_000.0)
        val repairs = property.estimatedRepairCost.coerceAtLeast(0.0)
        val downPct = goal.downPaymentPercent.coerceIn(3.0, 50.0)
        val closePct = max(goal.closingCostPercent, 3.0) // includes PA ~1% buyer transfer tax + title/escrow
        val rate = if (goal.loanTermYears == 15) goal.mortgageRate15Yr else goal.mortgageRate30Yr

        fun buildTier(
            name: String,
            badge: String,
            priceMultiplier: Double,
            sellerAssistAsk: Double,
            earnestPct: Double,
            note: String,
        ): OfferStrategyTier {
            val offerPrice = ((asking * priceMultiplier) / 500.0).roundToInt() * 500.0
            val downDollars = offerPrice * (downPct / 100.0)
            val closingCosts = offerPrice * (closePct / 100.0)
            val maxAllowedAssist = closingCosts // Seller assist can cover closing costs/prepaids up to lender cap
            val effectiveAssist = min(sellerAssistAsk, maxAllowedAssist)
            val earnestDeposit = ((offerPrice * (earnestPct / 100.0)) / 100.0).roundToInt() * 100.0
            // Earnest money is credited toward cash due at closing
            val netDueAtClosingTable = (downDollars + closingCosts - effectiveAssist - earnestDeposit).coerceAtLeast(0.0)

            val loanAmt = (offerPrice - downDollars).coerceAtLeast(0.0)
            val pi = monthlyPi(loanAmt, rate, goal.loanTermYears)
            val taxMo = if (property.annualPropertyTax > 0.0) {
                property.annualPropertyTax / 12.0
            } else {
                (offerPrice * (goal.propertyTaxRatePercent / 100.0)) / 12.0
            }
            val insMo = goal.homeInsuranceAnnual / 12.0
            val pmiMo = if (downPct < 20.0) (loanAmt * (goal.pmiRatePercent / 100.0)) / 12.0 else 0.0
            val piti = pi + taxMo + insMo + pmiMo + property.monthlyHoa

            return OfferStrategyTier(
                tierName = name,
                badgeLabel = badge,
                offerPrice = offerPrice,
                discountFromAskingDollars = (asking - offerPrice).coerceAtLeast(0.0),
                sellerAssistAskedDollars = effectiveAssist,
                earnestMoneyDepositDollars = earnestDeposit,
                earnestCoveredByRealDiamondCash = realDiamondLiquidCash >= earnestDeposit,
                netCashDueAtClosingTable = netDueAtClosingTable,
                estimatedMonthlyPitiHoaPmi = piti,
                strategyNote = note,
            )
        }

        val valueAssist = max(repairs, min(asking * 0.025, 9_000.0))
        val balancedAssist = if (repairs > 0.0) min(repairs, asking * 0.03) else min(asking * 0.015, 5_500.0)

        val tiers = listOf(
            buildTier(
                name = "Value & Seller-Credit Ask",
                badge = "-4.0% + Credit",
                priceMultiplier = 0.96,
                sellerAssistAsk = valueAssist,
                earnestPct = 1.0,
                note = "Best for listings sitting 21+ days on market or needing visible tour repairs.",
            ),
            buildTier(
                name = "Balanced Win-Win",
                badge = "-1.5% + Repair Ask",
                priceMultiplier = 0.985,
                sellerAssistAsk = balancedAssist,
                earnestPct = 1.5,
                note = if (repairs > 0.0) "Pairs a clean offer near list with seller credit covering tour repair items."
                else "Strong everyday offer keeping closing cash in your Diamond account.",
            ),
            buildTier(
                name = "Competitive List Offer",
                badge = "100% List · Clean",
                priceMultiplier = 1.00,
                sellerAssistAsk = 0.0,
                earnestPct = 2.0,
                note = "Clean terms with 2% earnest deposit; pair with inspection contingency & +2% escalation cap only if multiple bids.",
            ),
        )

        val balanced = tiers[1]
        val brief = buildString {
            appendLine("HomeKey Offer Strategy — ${property.address}")
            appendLine("Asking Price: ${fmt(asking)} (${property.bedrooms} bd / ${property.bathrooms} ba · ${property.sqft} sqft)")
            if (repairs > 0.0) {
                appendLine("Walk-Through Repair Estimate: ${fmt(repairs)}")
            }
            appendLine()
            tiers.forEach { t ->
                appendLine(
                    "• ${t.tierName}: Offer ${fmt(t.offerPrice)} | Seller Credit ${fmt(t.sellerAssistAskedDollars)} | " +
                        "Earnest ${fmt(t.earnestMoneyDepositDollars)} | Est. PITI ${fmt(t.estimatedMonthlyPitiHoaPmi)}/mo"
                )
            }
            append("Target Close Structure: ${downPct.roundToInt()}% down · Net table cash on Balanced offer: ${fmt(balanced.netCashDueAtClosingTable)}.")
        }

        return OfferNegotiationPlaybook(
            property = property,
            realDiamondLiquidCash = realDiamondLiquidCash,
            tourRepairEstimate = repairs,
            tiers = tiers,
            shareableAgentBrief = brief,
        )
    }

    // ========================================================================
    // 2. PA HOMEBUYER ASSISTANCE & TAX-SHIELD ESTIMATOR
    // ========================================================================

    fun parsePaAssistanceConfig(rawJson: String?): PaAssistanceConfig {
        if (rawJson.isNullOrBlank()) return PaAssistanceConfig()
        return runCatching {
            val obj = JSONObject(rawJson)
            PaAssistanceConfig(
                includeKfitFivePercentForgivable = obj.optBoolean("includeKfitFivePercentForgivable", false),
                includeKeystoneAdvantageLoan = obj.optBoolean("includeKeystoneAdvantageLoan", false),
                localGrantDollars = obj.optDouble("localGrantDollars", 0.0).coerceAtLeast(0.0),
            )
        }.getOrDefault(PaAssistanceConfig())
    }

    fun serializePaAssistanceConfig(config: PaAssistanceConfig): String {
        return JSONObject()
            .put("includeKfitFivePercentForgivable", config.includeKfitFivePercentForgivable)
            .put("includeKeystoneAdvantageLoan", config.includeKeystoneAdvantageLoan)
            .put("localGrantDollars", config.localGrantDollars.coerceAtLeast(0.0))
            .toString()
    }

    fun evaluatePaAssistance(
        goal: HouseGoalEntity,
        cashToClose: CashToCloseBreakdown,
        pureDiamondCashSaved: Double,
        coBuyerEnabled: Boolean,
        config: PaAssistanceConfig,
    ): PaHomebuyerAssistanceReport {
        val price = goal.targetHomePrice.coerceAtLeast(50_000.0)
        // PHFA K-FIT: 5% of purchase price, forgiven 10%/yr over 10 years, $0/mo
        val kfitPotential = price * 0.05
        // PHFA Keystone Advantage: lesser of 4% of price or $6,000, 0% interest over 10 yrs (120 mos)
        val keystonePotential = min(price * 0.04, 6_000.0)

        // Note: PHFA borrowers typically choose either K-FIT OR Keystone Advantage (not both stacked),
        // though local county/municipal grants can stack. If user toggles both, cap PHFA portion cleanly or sum as selected:
        val kfitSelected = if (config.includeKfitFivePercentForgivable) kfitPotential else 0.0
        val keystoneSelected = if (config.includeKeystoneAdvantageLoan && !config.includeKfitFivePercentForgivable) {
            keystonePotential
        } else if (config.includeKeystoneAdvantageLoan) {
            keystonePotential
        } else 0.0
        val localSelected = config.localGrantDollars.coerceAtLeast(0.0)

        val totalAssistance = kfitSelected + keystoneSelected + localSelected
        val baseNeeded = cashToClose.totalCashNeeded
        val pureGap = (baseNeeded - pureDiamondCashSaved).coerceAtLeast(0.0)

        // PHFA minimum borrower contribution is typically $1,000 of buyer's own funds
        val minOwnCash = min(1_000.0, baseNeeded)
        val assistedOutOfPocket = (baseNeeded - totalAssistance).coerceAtLeast(minOwnCash)
        val assistedGap = (assistedOutOfPocket - pureDiamondCashSaved).coerceAtLeast(0.0)
        val keystoneMoAdd = if (keystoneSelected > 0.0) keystoneSelected / 120.0 else 0.0

        // Year-1 Federal Mortgage Interest + SALT Deduction Shield vs Standard Deduction
        val loanPrincipal = (price * (1.0 - goal.downPaymentPercent / 100.0)).coerceAtLeast(0.0)
        val rate = if (goal.loanTermYears == 15) goal.mortgageRate15Yr else goal.mortgageRate30Yr
        val year1Interest = loanPrincipal * (rate / 100.0) * 0.992
        val propTaxAnnual = price * (goal.propertyTaxRatePercent / 100.0)
        val estPaIncomeTax = goal.grossAnnualIncome * 0.0307
        val saltCapped = min(10_000.0, propTaxAnnual + estPaIncomeTax)
        val totalItemized = year1Interest + saltCapped
        val standardDeduction = if (coBuyerEnabled) 30_000.0 else 15_000.0
        val incrementalDeduction = (totalItemized - standardDeduction).coerceAtLeast(0.0)
        val marginalTaxRate = when {
            goal.grossAnnualIncome >= 195_000.0 -> 0.24
            goal.grossAnnualIncome >= 48_500.0 -> 0.22
            goal.grossAnnualIncome > 0.0 -> 0.12
            else -> 0.22
        }
        val monthlyTaxSavings = (incrementalDeduction * marginalTaxRate) / 12.0
        val taxNote = if (monthlyTaxSavings >= 15.0) {
            String.format(
                Locale.US,
                "Itemizing ($%,.0f yr-1 interest + $%,.0f SALT) beats the $%,.0f standard deduction by ~$%,.0f/mo.",
                year1Interest,
                saltCapped,
                standardDeduction,
                monthlyTaxSavings
            )
        } else {
            String.format(
                Locale.US,
                "Standard deduction ($%,.0f) already covers most of yr-1 interest ($%,.0f) — no artificial tax-credit inflation counted.",
                standardDeduction,
                year1Interest
            )
        }

        return PaHomebuyerAssistanceReport(
            config = config,
            targetHomePrice = price,
            pureDiamondCashSaved = pureDiamondCashSaved,
            baseTotalCashNeeded = baseNeeded,
            pureDiamondCashGap = pureGap,
            kfitFivePercentDollars = kfitPotential,
            keystoneAdvantageDollars = keystonePotential,
            localGrantDollars = localSelected,
            totalAssistanceSelected = totalAssistance,
            assistedOutOfPocketCashNeeded = assistedOutOfPocket,
            assistedRemainingCashGap = assistedGap,
            keystoneMonthlyPaymentAdd = keystoneMoAdd,
            yearOneMortgageInterestPaid = year1Interest,
            estimatedMonthlyTaxShieldSavings = monthlyTaxSavings,
            taxShieldNote = taxNote,
        )
    }

    // ========================================================================
    // 3. REAL COMMUTE + HEATING / UTILITY FOOTPRINT PER SAVED HOME
    // ========================================================================

    fun computePropertyCommuteAndUtilities(
        property: SavedPropertyEntity,
        gasPricePerGallon: Double = 3.45,
        vehicleMpg: Double = 28.0,
    ): PropertyCommuteAndUtilityFootprint {
        val sqftFactor = (property.sqft.coerceIn(700, 6_000) / 1_950.0)
        val (profileLabel, baseHeatElectric) = when (property.heatingUtilityProfile.uppercase(Locale.US)) {
            "HEAT_PUMP" -> "Heat Pump + Central A/C" to 195.0
            "ELECTRIC_BASEBOARD" -> "Electric Baseboard" to 285.0
            "HEATING_OIL" -> "Heating Oil + Electric" to 315.0
            else -> "Natural Gas + Electric" to 210.0
        }
        val heatElectricMo = baseHeatElectric * (0.45 + 0.55 * sqftFactor)
        val waterSewerTrashMo = 92.0
        val totalUtilities = heatElectricMo + waterSewerTrashMo

        val rtMiles = property.roundTripCommuteMiles.coerceAtLeast(0.0)
        val daysWk = property.commuteDaysPerWeek.coerceIn(0, 7)
        val monthlyMiles = rtMiles * daysWk * 4.333
        val monthlyFuel = if (vehicleMpg > 1.0) (monthlyMiles / vehicleMpg) * gasPricePerGallon else 0.0

        return PropertyCommuteAndUtilityFootprint(
            heatingProfileKey = property.heatingUtilityProfile.ifBlank { "NATURAL_GAS" },
            heatingProfileLabel = profileLabel,
            monthlyHeatingAndElectricEstimate = heatElectricMo,
            monthlyWaterSewerTrashEstimate = waterSewerTrashMo,
            totalMonthlyUtilitiesEstimate = totalUtilities,
            monthlyCommuteMiles = monthlyMiles,
            monthlyCommuteFuelCost = monthlyFuel,
            combinedMonthlyCommuteAndUtilities = totalUtilities + monthlyFuel,
        )
    }

    // ========================================================================
    // 4. 90-DAY CLOSING COUNTDOWN & MOVE-IN MASTER COMMAND CENTER
    // ========================================================================

    fun evaluateClosingCountdown(
        checkedKeysCsv: String?,
    ): ClosingCountdownAndMoveInReport {
        val checkedSet = checkedKeysCsv.orEmpty()
            .split(",")
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .toSet()

        val catalog = listOf(
            ClosingPhaseMilestone(
                key = "p1_diamond_seasoning",
                phaseLabel = "Days 90–60 · Pre-Approval",
                title = "Keep Down-Payment Cash Seasoned in Diamond",
                detail = "Avoid large undocumented cash deposits for 60 days prior to underwriting.",
                estimatedOutOfPocket = 0.0,
                checked = "p1_diamond_seasoning" in checkedSet,
            ),
            ClosingPhaseMilestone(
                key = "p1_three_lender_les",
                phaseLabel = "Days 90–60 · Pre-Approval",
                title = "Pull 3 Loan Estimates Within 14-Day FICO Window",
                detail = "Scan each 3-page LE with HomeKey OCR to compare Section A origination fees.",
                estimatedOutOfPocket = 0.0,
                checked = "p1_three_lender_les" in checkedSet,
            ),
            ClosingPhaseMilestone(
                key = "p2_offer_earnest",
                phaseLabel = "Days 60–45 · Under Contract",
                title = "Submit Offer & Deliver Earnest-Money Check / Wire",
                detail = "1%–2% good-faith escrow deposit (credited directly toward your closing cash).",
                estimatedOutOfPocket = 0.0, // Credited into closing cash
                checked = "p2_offer_earnest" in checkedSet,
            ),
            ClosingPhaseMilestone(
                key = "p3_home_radon_inspection",
                phaseLabel = "Days 45–30 · Inspections",
                title = "Full Home, Radon & Sewer-Scope Inspection",
                detail = "Paid upfront during 10-day inspection contingency window (PA radon check essential).",
                estimatedOutOfPocket = 650.0,
                checked = "p3_home_radon_inspection" in checkedSet,
            ),
            ClosingPhaseMilestone(
                key = "p3_lender_appraisal",
                phaseLabel = "Days 45–30 · Inspections",
                title = "Lender Property Appraisal Ordered",
                detail = "Independent valuation confirming contract price for your mortgage lender.",
                estimatedOutOfPocket = 600.0,
                checked = "p3_lender_appraisal" in checkedSet,
            ),
            ClosingPhaseMilestone(
                key = "p3_rate_lock",
                phaseLabel = "Days 30–15 · Underwriting",
                title = "Lock Mortgage Rate & Bind Homeowners Insurance",
                detail = "Get 45-day rate lock confirmation & shop bundled home + auto insurance quote.",
                estimatedOutOfPocket = 0.0,
                checked = "p3_rate_lock" in checkedSet,
            ),
            ClosingPhaseMilestone(
                key = "p4_closing_disclosure_wire_verify",
                phaseLabel = "Days 14–3 · Clear to Close",
                title = "Review 3-Day Closing Disclosure & Call Title Co. to Verify Wire",
                detail = "WIRE-FRAUD SHIELD: Never trust emailed wire changes — call your title officer on a verified phone number.",
                estimatedOutOfPocket = 0.0,
                checked = "p4_closing_disclosure_wire_verify" in checkedSet,
            ),
            ClosingPhaseMilestone(
                key = "p5_utilities_moving_locks",
                phaseLabel = "Closing Week · Keys & Move-In",
                title = "Final Walk-Through, Re-Key Locks, Truck & Utility Switch",
                detail = "Schedule electric/gas/water/fiber start date, re-key exterior deadbolts & moving truck.",
                estimatedOutOfPocket = 1_150.0,
                checked = "p5_utilities_moving_locks" in checkedSet,
            ),
        )

        val completed = catalog.count { it.checked }
        val totalPocket = catalog.sumOf { it.estimatedOutOfPocket }
        val remainingPocket = catalog.filterNot { it.checked }.sumOf { it.estimatedOutOfPocket }

        return ClosingCountdownAndMoveInReport(
            milestones = catalog,
            completedCount = completed,
            totalCount = catalog.size,
            progressFraction = (completed.toFloat() / catalog.size.toFloat()).coerceIn(0f, 1f),
            totalPreClosingAndMoveInPocketCosts = totalPocket,
            remainingUnpaidMoveInCosts = remainingPocket,
        )
    }

    // ========================================================================
    // 5. SMART DEBT-TO-DTI ACCELERATOR & MORTGAGE BUYING-POWER UNLOCKER
    // ========================================================================

    fun evaluateDebtToDtiAccelerator(
        goal: HouseGoalEntity,
        eligibleAccounts: List<FinancialAccountEntity>,
    ): DebtToDtiBuyingPowerReport {
        val rate = if (goal.loanTermYears == 15) goal.mortgageRate15Yr else goal.mortgageRate30Yr
        val downPct = goal.downPaymentPercent.coerceIn(0.0, 80.0)
        val loanFraction = (1.0 - downPct / 100.0).coerceAtLeast(0.10)

        // How much loan principal does $100/mo of P&I support at the user's current rate & term?
        // Plus account for property tax + PMI fraction per dollar of home price so home-price buying power is realistic!
        val piPerDollarLoan = monthlyPi(1.0, rate, goal.loanTermYears).coerceAtLeast(0.003)
        val taxAndPmiPerDollarHome = ((goal.propertyTaxRatePercent / 100.0) / 12.0) +
            (if (downPct < 20.0) (loanFraction * (goal.pmiRatePercent / 100.0)) / 12.0 else 0.0)
        val monthlyHousingCostPerDollarHome = (loanFraction * piPerDollarLoan) + taxAndPmiPerDollarHome
        val homeBuyingPowerPerDollarDebtCut = (1.0 / monthlyHousingCostPerDollarHome.coerceAtLeast(0.004))
        val buyingPowerPer100 = homeBuyingPowerPerDollarDebtCut * 100.0

        val debtAccounts = eligibleAccounts.filter {
            (it.accountType == "CREDIT_CARD" || it.accountType == "LOAN") &&
                (it.currentBalance > 0.0 || it.minimumMonthlyPayment > 0.0)
        }

        val rows = debtAccounts.map { acct ->
            val estMoPayment = if (acct.minimumMonthlyPayment > 0.0) {
                acct.minimumMonthlyPayment
            } else {
                max(25.0, acct.currentBalance * 0.03)
            }
            val unlocked = estMoPayment * homeBuyingPowerPerDollarDebtCut
            val efficiency = if (acct.currentBalance > 0.0) {
                unlocked / (acct.currentBalance / 1_000.0)
            } else 0.0
            DebtPayoffUnlockRow(
                accountName = "${acct.institutionName} ${acct.accountName}".trim(),
                balanceDollars = acct.currentBalance,
                monthlyPaymentDollars = estMoPayment,
                aprPercent = acct.aprPercent,
                buyingPowerUnlockedDollars = unlocked,
                buyingPowerPerThousandPayoff = efficiency,
            )
        }.sortedByDescending { it.buyingPowerPerThousandPayoff }

        val totalMonthlyDebt = max(goal.existingMonthlyDebts, rows.sumOf { it.monthlyPaymentDollars })
        val totalUnlockable = totalMonthlyDebt * homeBuyingPowerPerDollarDebtCut

        val headline = when {
            totalMonthlyDebt <= 0.5 ->
                String.format(
                    Locale.US,
                    "$0 monthly debt obligations — 100%% of your 36%% DTI ceiling goes toward your future home! (Every $100/mo debt avoided preserves +$%,.0f of buying power.)",
                    buyingPowerPer100
                )
            rows.isNotEmpty() -> {
                val top = rows.first()
                String.format(
                    Locale.US,
                    "Best DTI Lever: Paying off %s ($%,.0f bal · $%,.0f/mo) unlocks +$%,.0f in mortgage qualification.",
                    top.accountName,
                    top.balanceDollars,
                    top.monthlyPaymentDollars,
                    top.buyingPowerUnlockedDollars
                )
            }
            else ->
                String.format(
                    Locale.US,
                    "Eliminating $%,.0f/mo of debt unlocks +$%,.0f in home buying power (+$%,.0f per $100/mo cut).",
                    totalMonthlyDebt,
                    totalUnlockable,
                    buyingPowerPer100
                )
        }

        return DebtToDtiBuyingPowerReport(
            totalMonthlyDebtObligations = totalMonthlyDebt,
            buyingPowerPer100MonthlyDebtCut = buyingPowerPer100,
            totalBuyingPowerUnlockableIfDebtFree = totalUnlockable,
            rankedPayoffRows = rows,
            headlineRecommendation = headline,
        )
    }

    // ========================================================================
    // 6. MULTI-MONTH FINANCIAL WRAPPED / REAL CASH-FLOW TREND ANALYTICS
    // ========================================================================

    fun buildMultiMonthWrapped(
        allEligibleTransactions: List<BudgetTransactionEntity>,
        categories: List<BudgetCategoryEntity>,
        merchantRules: List<MerchantCleanupRule> = emptyList(),
    ): MultiMonthWrappedReport {
        if (allEligibleTransactions.isEmpty()) {
            return MultiMonthWrappedReport(
                monthsAnalyzedCount = 0,
                allTimeMoneyIn = 0.0,
                allTimeMoneyOut = 0.0,
                allTimeSetAside = 0.0,
                allTimeNetSavedAndKept = 0.0,
                savingsAndPositiveFlowRatePct = 0.0,
                averageMonthlyOutflow = 0.0,
                bestMonthLabel = "—",
                recentSixMonthsBars = emptyList(),
                topAllTimeCategories = emptyList(),
                topAllTimeMerchants = emptyList(),
            )
        }

        val catMap = categories.associateBy { it.id }
        val byMonth = allEligibleTransactions.groupBy { it.monthKey }.toSortedMap()

        var totalIn = 0.0
        var totalOut = 0.0
        var totalSetAside = 0.0

        val allBars = byMonth.map { (mKey, txs) ->
            var mIn = 0.0
            var mOut = 0.0
            var mHome = 0.0
            txs.forEach { tx ->
                when (tx.type) {
                    "INCOME" -> mIn += tx.amount
                    "HOUSE_DEPOSIT" -> mHome += tx.amount
                    else -> mOut += tx.amount
                }
            }
            totalIn += mIn
            totalOut += mOut
            totalSetAside += mHome

            val shortLbl = mKey.takeLast(2) + "/" + mKey.substring(2, 4).ifBlank { mKey }
            MonthCashFlowBar(
                monthKey = mKey,
                shortLabel = shortLbl,
                moneyIn = mIn,
                moneyOut = mOut,
                setAside = mHome,
                netFlow = mIn - mOut,
            )
        }

        val monthsCount = allBars.size.coerceAtLeast(1)
        val netKept = totalIn - totalOut
        val saveRate = if (totalIn > 0.0) {
            ((max(totalSetAside, netKept).coerceAtLeast(0.0) / totalIn) * 100.0).coerceIn(0.0, 100.0)
        } else 0.0
        val avgOut = totalOut / monthsCount
        val bestMonth = allBars.maxByOrNull { it.netFlow }?.monthKey ?: "—"

        val expenses = allEligibleTransactions.filter { it.type == "EXPENSE" && it.amount > 0.0 }
        val expenseSum = expenses.sumOf { it.amount }.coerceAtLeast(0.01)

        val cleanedExpenses = expenses.map { tx ->
            val (cleanTitle, cleanCat) = HomeKeyPowerPlusEngine.applyMerchantRules(
                rawTitle = tx.title.ifBlank { tx.merchantRaw },
                fallbackCategoryId = tx.categoryId,
                rules = merchantRules,
            )
            Triple(tx, cleanTitle, catMap[cleanCat]?.name ?: "Spending")
        }

        val topCats = cleanedExpenses
            .groupBy { it.third }
            .map { (catName, list) ->
                val sum = list.sumOf { it.first.amount }
                SpendingDestinationSlice(
                    key = catName,
                    label = catName,
                    amount = sum,
                    shareFraction = (sum / expenseSum).toFloat().coerceIn(0f, 1f),
                    sharePercent = ((sum / expenseSum) * 100.0).toInt().coerceIn(0, 100),
                    transactionCount = list.size,
                )
            }
            .sortedByDescending { it.amount }
            .take(5)

        val topPlaces = cleanedExpenses
            .groupBy { HomeKeyPowerPlusEngine.normalizeMerchantKey(it.second).ifBlank { it.second.lowercase(Locale.US) } }
            .map { (key, list) ->
                val sum = list.sumOf { it.first.amount }
                SpendingDestinationSlice(
                    key = key,
                    label = list.first().second,
                    amount = sum,
                    shareFraction = (sum / expenseSum).toFloat().coerceIn(0f, 1f),
                    sharePercent = ((sum / expenseSum) * 100.0).toInt().coerceIn(0, 100),
                    transactionCount = list.size,
                )
            }
            .sortedByDescending { it.amount }
            .take(5)

        return MultiMonthWrappedReport(
            monthsAnalyzedCount = allBars.size,
            allTimeMoneyIn = totalIn,
            allTimeMoneyOut = totalOut,
            allTimeSetAside = totalSetAside,
            allTimeNetSavedAndKept = netKept,
            savingsAndPositiveFlowRatePct = saveRate,
            averageMonthlyOutflow = avgOut,
            bestMonthLabel = bestMonth,
            recentSixMonthsBars = allBars.takeLast(6),
            topAllTimeCategories = topCats,
            topAllTimeMerchants = topPlaces,
        )
    }

    private fun monthlyPi(principal: Double, annualRatePct: Double, termYears: Int): Double {
        if (principal <= 0.0) return 0.0
        val n = (termYears.coerceAtLeast(5) * 12).toDouble()
        val r = (annualRatePct.coerceAtLeast(0.0) / 100.0) / 12.0
        if (r <= 1e-9) return principal / n
        val factor = (1.0 + r).pow(n)
        return principal * (r * factor) / (factor - 1.0)
    }

    private fun fmt(v: Double): String = String.format(Locale.US, "$%,.0f", v)
}
