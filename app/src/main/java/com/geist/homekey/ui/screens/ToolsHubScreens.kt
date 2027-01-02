package com.geist.homekey.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AssignmentReturn
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.CompareArrows
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Handyman
import androidx.compose.material.icons.outlined.HomeWork
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.LocationCity
import androidx.compose.material.icons.outlined.LockClock
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.RequestQuote
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Splitscreen
import androidx.compose.material.icons.outlined.Stars
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material.icons.outlined.TrendingUp
import java.util.Locale
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.geist.homekey.ui.AppTab
import com.geist.homekey.ui.HomeKeyUiState
import com.geist.homekey.ui.HomeKeyViewModel
import com.geist.homekey.ui.components.AfterKeysHomeownerBudgetCard
import com.geist.homekey.ui.components.AiCoachAndScannerHubCard
import com.geist.homekey.ui.components.AnnualAmbushSinkingFundCard
import com.geist.homekey.ui.components.AnnualSubsAndCostPerUseGraderCard
import com.geist.homekey.ui.components.AzeoStatementTimingCard
import com.geist.homekey.ui.components.BiWeeklyAndAmortizationCurveCard
import com.geist.homekey.ui.components.DayOneMoveInEquipmentPlannerCard
import com.geist.homekey.ui.components.DiamondPaydayTransferPlannerCard
import com.geist.homekey.ui.components.DualEmergencyRunwayCard
import com.geist.homekey.ui.components.ExactClosingWireCalculatorCard
import com.geist.homekey.ui.components.FinalWalkthroughPunchListCard
import com.geist.homekey.ui.components.HomeFundLiquidityTierCard
import com.geist.homekey.ui.components.HomeownersInsuranceComparatorCard
import com.geist.homekey.ui.components.HysaDailyInterestAccrualCard
import com.geist.homekey.ui.components.InspectionNegotiationBuilderCard
import com.geist.homekey.ui.components.InstallmentScheduleRadarCard
import com.geist.homekey.ui.components.LeaseVsClosingTimingPlannerCard
import com.geist.homekey.ui.components.LoanEstimateComparatorCard
import com.geist.homekey.ui.components.MerchantRulesCard
import com.geist.homekey.ui.components.MultiCategoryReceiptSplitterCard
import com.geist.homekey.ui.components.MultiMonthFinancialWrappedCard
import com.geist.homekey.ui.components.NeverHousePoorStressTestAndCoBuyerCard
import com.geist.homekey.ui.components.NoSpendStreakChallengeCard
import com.geist.homekey.ui.components.OrganizationTrendsAndSpendCapsCard
import com.geist.homekey.ui.components.PaClosingAndBuydownCard
import com.geist.homekey.ui.components.PaClrSchoolTaxAppealCard
import com.geist.homekey.ui.components.PaContingencyDeadlineShieldCard
import com.geist.homekey.ui.components.PaHomebuyerAssistanceAndTaxCard
import com.geist.homekey.ui.components.PaHomesteadAndEscrowGuardCard
import com.geist.homekey.ui.components.PaLocationIntelligenceStudioCard
import com.geist.homekey.ui.components.PaMovingUtilityAndTankCard
import com.geist.homekey.ui.components.PayPeriodEnvelopeSlicerCard
import com.geist.homekey.ui.components.PaycheckSplitterAndRolloverSweepCard
import com.geist.homekey.ui.components.PendingFloatShieldCard
import com.geist.homekey.ui.components.PmiDropOffAndCreditOptimizerCard
import com.geist.homekey.ui.components.PointsVsDownVsHysaRoiCard
import com.geist.homekey.ui.components.RateLockAndFloatDownPlannerCard
import com.geist.homekey.ui.components.RefinanceBreakEvenCard
import com.geist.homekey.ui.components.RoundUpAndPulseSkimCard
import com.geist.homekey.ui.components.SeasonalCurveAndBulkMergeStudioCard
import com.geist.homekey.ui.components.SecurityAndWatchCompanionCard
import com.geist.homekey.ui.components.SetAsideReminderCard
import com.geist.homekey.ui.components.SmartRefundAndReimbursementCard
import com.geist.homekey.ui.components.SpendWatchdogAndPaceCard
import com.geist.homekey.ui.components.SubscriptionCommandCenterCard
import com.geist.homekey.ui.components.TargetMortgageRateWatchCard
import com.geist.homekey.ui.components.TaxYearAnd1099IntExporterCard
import com.geist.homekey.ui.components.ThirtyDayForecastAndRadarCard
import com.geist.homekey.ui.components.ThirtyDayHeatMapAndBillBalancerCard
import com.geist.homekey.ui.components.ThreePaycheckAndWindfallPlannerCard
import com.geist.homekey.ui.components.ThreeStrategyDebtShowdownCard
import com.geist.homekey.ui.components.TridCdVsLeAuditorCard
import com.geist.homekey.ui.components.VerifiedNetWorthCurveCard
import com.geist.homekey.ui.components.VisualBillCalendarAndPriceHikeCard
import com.geist.homekey.ui.theme.AmberWarn
import com.geist.homekey.ui.theme.Brass500
import com.geist.homekey.ui.theme.CoralWarn
import com.geist.homekey.ui.theme.Emerald500
import com.geist.homekey.ui.theme.MoneyFormat
import java.util.Locale

private data class ToolDirectoryEntry(
    val key: String,
    val category: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val badgeText: String? = null,
    val badgeColor: Color = Emerald500,
)

// ============================================================================
// 1. DAILY MONEY TOOLS HUB (Categorized Directory -> Single-Tool Focus View)
// ============================================================================

@Composable
fun MoneyToolsHubScreen(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
    onOpenGoogleHub: (String) -> Unit,
    onOpenSetAside: () -> Unit,
    onOpenCoachWithPrompt: (String?) -> Unit,
    onOpenScanner: (String) -> Unit,
) {
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    var activeToolKey by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }

    LaunchedEffect(state.requestedToolKey) {
        if (!state.requestedToolKey.isNullOrBlank()) {
            activeToolKey = state.requestedToolKey
            viewModel.consumeRequestedToolKey()
        }
    }

    val entries = remember(
        state.pendingFloatReport,
        state.smartRefundReport,
        state.thirtyDayForecast,
        state.installmentRadarReport,
        state.spendWatchdog,
        state.payPeriodSlicerReport,
        state.subscriptionCommandReport,
        state.annualSubGraderReport,
        state.noSpendStreakReport,
        state.taxYear1099Report,
        state.organizationMergeReport,
        state.dualEmergencyRunwayReport,
        state.roundUpAndPulseSkimReport,
        state.verifiedNetWorthCurveReport,
        state.monthlyGuidedCheckInReport,
        state.trailing3MonthAutoTunerReport,
        state.threeAccountSmartBudgetReport,
        state.wave1ThreeAccountAutopilot,
        state.wave2DebtKillMastery,
        state.wave3SmartCheckbook,
        state.smartCheckbookBudgetReport,
        state.wave5WealthAndFreedom,
        state.wave6InflationDefense,
        state.wave8PaTaxPrecision,
        state.wave9PixelVoiceWidgetWatch,
        state.wave10DigitalTwinMajor,
        state.rollingVaultSnapshots,
        privacyBlur,
    ) {
        listOf(
            // WAVE 10 (v7.0.0 🌟 MAJOR UPGRADE #2): Autonomous Offline Financial Digital-Twin & 30-Year Life Simulator
            ToolDirectoryEntry(
                key = "DIGITAL_TWIN_MAJOR_SUITE_V70",
                category = "v7.0 Autonomous 30-Year Financial Digital Twin & CFO Suite",
                title = "v7.0 Financial Digital-Twin & Personal CFO Major Suite",
                subtitle = "30-Year Digital Twin, What-If Sandbox, Next-Dollar ROI Router, 2-Page Personal CFO PDF, AES-256 Wi-Fi Sync & No-Code Rules",
                icon = Icons.Outlined.RocketLaunch,
                badgeText = "v7.0 Major",
                badgeColor = Emerald500,
            ),
            ToolDirectoryEntry(
                key = "NEXT_DOLLAR_ROI_ROUTER_V70",
                category = "v7.0 Autonomous 30-Year Financial Digital Twin & CFO Suite",
                title = "Universal \"Next Best \$100 / \$1,000\" ROI Router",
                subtitle = "Ranks 401(k) Match, Starter Shield, High-APR Debt, AZEO FICO Cut, 80% LTV PMI Drop, PA Sec. 125 HSA & HYSA by effective ROI %",
                icon = Icons.Outlined.TrendingUp,
                badgeText = String.format(Locale.US, "%.1f%% Top ROI", state.wave10DigitalTwinMajor.nextDollarRoiReport.bestForNext100RoiPercent),
                badgeColor = Emerald500,
            ),
            ToolDirectoryEntry(
                key = "PERSONAL_CFO_PDF_V70",
                category = "v7.0 Autonomous 30-Year Financial Digital Twin & CFO Suite",
                title = "Monthly \"Personal CFO Briefing\" 2-Page Native PDF",
                subtitle = "1-tap executive US Letter 2-page PDF covering 3-Account Score, Net Worth, Ranked ROI, Envelopes & 30-Year Twin",
                icon = Icons.Outlined.PictureAsPdf,
                badgeText = "${state.wave10DigitalTwinMajor.personalCfoSummary.threeAccountExecutionScoreOutOf100}/100",
                badgeColor = Emerald500,
            ),
            ToolDirectoryEntry(
                key = "THIRTY_YEAR_DIGITAL_TWIN_V70",
                category = "v7.0 Autonomous 30-Year Financial Digital Twin & CFO Suite",
                title = "30-Year Offline Financial Digital-Twin & Stress Simulator",
                subtitle = "Baseline vs. Accelerated (+10%) vs. Tough-Year Stress Test (3-mo job gap + +0.75% rate + \$4,500 PA repair)",
                icon = Icons.Outlined.Timeline,
                badgeText = if (state.wave10DigitalTwinMajor.digitalTwinReport.toughYearStressTrack.survivedStressWithZeroMissedBills) "Stress PASS" else "30-Yr Twin",
                badgeColor = Emerald500,
            ),
            ToolDirectoryEntry(
                key = "WHAT_IF_LIFE_SANDBOX_V70",
                category = "v7.0 Autonomous 30-Year Financial Digital Twin & CFO Suite",
                title = "\"What-If Life Decision\" Sandbox Studio",
                subtitle = "Test career shifts, PA commute deltas, childcare, or home renovation side-by-side without modifying live envelopes",
                icon = Icons.Outlined.CompareArrows,
                badgeText = "Sandbox",
                badgeColor = Brass500,
            ),
            ToolDirectoryEntry(
                key = "LOCAL_MONEY_RULES_STUDIO_V70",
                category = "v7.0 Autonomous 30-Year Financial Digital Twin & CFO Suite",
                title = "No-Code Autopilot Money-Rule & Trigger Studio",
                subtitle = "Deterministic offline rules (e.g. \"Wawa > \$25 → Gas\", \"Paycheck > \$3,200 → 80% excess to Debt-Kill\", mid-month pace alerts)",
                icon = Icons.Outlined.AutoFixHigh,
                badgeText = "${state.wave10DigitalTwinMajor.localMoneyRulesReport.activeRulesCount} Armed",
                badgeColor = Emerald500,
            ),
            ToolDirectoryEntry(
                key = "P2P_WIFI_HOUSEHOLD_SYNC_V70",
                category = "v7.0 Autonomous 30-Year Financial Digital Twin & CFO Suite",
                title = "Direct Pixel-to-Pixel Wi-Fi Encrypted Household Sync",
                subtitle = "Zero-server AES-256-GCM + PBKDF2 120k LAN sync for Saved PA Homes, Dual-Buyer Tour Scores & Split ratios",
                icon = Icons.Outlined.CloudSync,
                badgeText = "AES-256 LAN",
                badgeColor = Emerald500,
            ),
            // WAVE 9 (v6.4.0): Pixel 10 Pro XL Voice Quick-Log, 4x1 3-Account Ribbon Widget & Watch Haptics
            ToolDirectoryEntry(
                key = "PIXEL_VOICE_WIDGET_WATCH_SUITE_V64",
                category = "Pixel 10 Pro XL Voice, 4×1 Ribbon Widget & Watch 4 (v6.4)",
                title = "v6.4 Pixel Voice, 4×1 Ribbon Widget & Watch 4 Suite",
                subtitle = "On-Device Voice Quick-Log, 4×1 3-Account Ribbon Widget, Opt-In Clipboard Tester, Watch Haptics, Sunlight & SQLite Audit",
                icon = Icons.Outlined.AutoAwesome,
                badgeText = "Wave 9",
                badgeColor = Emerald500,
            ),
            ToolDirectoryEntry(
                key = "ON_DEVICE_VOICE_LOG_ASK_V64",
                category = "Pixel 10 Pro XL Voice, 4×1 Ribbon Widget & Watch 4 (v6.4)",
                title = "On-Device Voice Quick-Log & Voice \"Ask Checkbook\"",
                subtitle = "Speak expenses (\"Log 38 dollars at Wawa\") or ask Fun/Bills questions 100% offline",
                icon = Icons.Outlined.AutoAwesome,
                badgeText = "🎙 Offline",
                badgeColor = Emerald500,
            ),
            ToolDirectoryEntry(
                key = "THREE_ACCT_RIBBON_WIDGET_V64",
                category = "Pixel 10 Pro XL Voice, 4×1 Ribbon Widget & Watch 4 (v6.4)",
                title = "4×1 \"3-Account Live Ribbon\" Home-Screen Widget",
                subtitle = "Preview & force-refresh your compact 4×1 1. Bills · 2. Fun · 3. Save/Debt Pixel launcher ribbon",
                icon = Icons.Outlined.AccountBalanceWallet,
                badgeText = state.wave9PixelVoiceWidgetWatch.ribbonWidgetModel.statusPillLabel,
                badgeColor = if (state.wave9PixelVoiceWidgetWatch.ribbonWidgetModel.funIsWarningOrFrozen) AmberWarn else Emerald500,
            ),
            ToolDirectoryEntry(
                key = "CLIPBOARD_QUICK_TEST_V64",
                category = "Pixel 10 Pro XL Voice, 4×1 Ribbon Widget & Watch 4 (v6.4)",
                title = "Opt-In Clipboard PA Listing Price & Rate Quick-Tester",
                subtitle = "Strictly opt-in 1-tap PITI & DTI test for copied Zillow/Redfin PA prices or lender rates",
                icon = Icons.Outlined.FactCheck,
                badgeText = if (state.wave9PixelVoiceWidgetWatch.clipboardQuickTestReport.isOptInEnabled) "Opted In" else "Privacy Off",
                badgeColor = Brass500,
            ),
            ToolDirectoryEntry(
                key = "WATCH_HAPTICS_AND_SUNLIGHT_V64",
                category = "Pixel 10 Pro XL Voice, 4×1 Ribbon Widget & Watch 4 (v6.4)",
                title = "Pixel Watch 4 Gentle Haptics & Sunlight High-Contrast",
                subtitle = "Bill-Eve & 85% Fun-Cap wrist ticks + stark Outdoor Sunlight open-house theme w/ tabular numerals",
                icon = Icons.Outlined.NotificationsActive,
                badgeText = if (state.wave9PixelVoiceWidgetWatch.isSunlightHighContrastActive) "☀ Sunlight" else "Watch 4",
                badgeColor = Emerald500,
            ),
            ToolDirectoryEntry(
                key = "SQLITE_VAULT_INTEGRITY_V64",
                category = "Pixel 10 Pro XL Voice, 4×1 Ribbon Widget & Watch 4 (v6.4)",
                title = "Offline SQLite Vault Integrity & Sync-Health Auditor",
                subtitle = "Verifies zero duplicate bank IDs, referential links, Diamond isolation & 7-day Undo snapshots",
                icon = Icons.Outlined.Shield,
                badgeText = "${state.wave9PixelVoiceWidgetWatch.vaultIntegrityReport.healthScoreOutOf100}/100",
                badgeColor = Emerald500,
            ),
            // WAVE 8 (v6.3.0): Year-Round PA / Federal Tax & Paycheck Withholding Precision
            ToolDirectoryEntry(
                key = "PA_TAX_PRECISION_SUITE_V63",
                category = "PA / Federal Tax & CPA Precision (v6.3)",
                title = "v6.3 PA / Federal Tax & CPA Bundle Suite (All 6 Tools)",
                subtitle = "Mid-Year W-4 Projector, PA 3.07% & Berkheimer/Keystone Act 32 EIT, HSA Vault, Charity 8283, 1099 Reserve & CPA .zip",
                icon = Icons.Outlined.RequestQuote,
                badgeText = "Wave 8",
                badgeColor = Emerald500,
            ),
            ToolDirectoryEntry(
                key = "W4_AND_PA_LOCAL_EIT_V63",
                category = "PA / Federal Tax & CPA Precision (v6.3)",
                title = "Federal W-4, PA 3.07% & Act 32 Local EIT Auditor",
                subtitle = "Projects April IRS refund/owed & catches employer vs. residential PA Township Local EIT shortfalls",
                icon = Icons.Outlined.RequestQuote,
                badgeText = if (state.wave8PaTaxPrecision.paStateAndLocalEitReport.hasLocalEitMismatchWarning) {
                    "EIT Gap!"
                } else "Safe ✓",
                badgeColor = if (state.wave8PaTaxPrecision.paStateAndLocalEitReport.hasLocalEitMismatchWarning) CoralWarn else Emerald500,
            ),
            ToolDirectoryEntry(
                key = "HSA_MEDICAL_VAULT_V63",
                category = "PA / Federal Tax & CPA Precision (v6.3)",
                title = "HSA / FSA Eligible Medical & Deductible Vault",
                subtitle = "Auto-detects Checkbook pharmacy/dental/vision spend & banks tax-free HSA Shoebox receipts",
                icon = Icons.Outlined.Shield,
                badgeText = MoneyFormat.maskableWhole(state.wave8PaTaxPrecision.hsaMedicalVaultReport.totalEligibleMedicalYtdDollars, privacyBlur),
                badgeColor = Emerald500,
            ),
            ToolDirectoryEntry(
                key = "CHARITABLE_SCHEDULE_A_V63",
                category = "PA / Federal Tax & CPA Precision (v6.3)",
                title = "501(c)(3) Charitable Cash & Non-Cash Receipt Tracker",
                subtitle = "Tracks IRS ≥\$250 letters & Form 8283 non-cash gifts + Schedule A vs. Standard Deduction math",
                icon = Icons.Outlined.ReceiptLong,
                badgeText = MoneyFormat.maskableWhole(state.wave8PaTaxPrecision.charitableTrackerReport.totalCharitableDollars, privacyBlur),
                badgeColor = Brass500,
            ),
            ToolDirectoryEntry(
                key = "SIDE_INCOME_1099_RESERVE_V63",
                category = "PA / Federal Tax & CPA Precision (v6.3)",
                title = "Side-Income / 1099 Safe-Harbor Tax Set-Aside Calc",
                subtitle = "Calculates exact 15.3% SE + Federal (20% QBI) + PA 3.07% + Local EIT quarterly vouchers",
                icon = Icons.Outlined.Gavel,
                badgeText = if (state.wave8PaTaxPrecision.sideIncome1099Report.netScheduleCProfitDollars > 0.0) {
                    String.format(Locale.US, "%.0f%% Set-Aside", state.wave8PaTaxPrecision.sideIncome1099Report.recommendedSafeHarborSetAsidePercent)
                } else "1040-ES",
                badgeColor = Brass500,
            ),
            ToolDirectoryEntry(
                key = "ANNUAL_CPA_TAX_ZIP_V63",
                category = "PA / Federal Tax & CPA Precision (v6.3)",
                title = "1-Tap Annual CPA & Tax-Prep 6-File .zip Exporter",
                subtitle = "Bundles 1099-INT, Form 1098/SALT/25C, HSA log, Charitable CSV & categorized annual Checkbook CSV",
                icon = Icons.Outlined.RequestQuote,
                badgeText = "${state.wave8PaTaxPrecision.cpaBundleSummary.taxYear} .zip",
                badgeColor = Emerald500,
            ),
            // WAVE 6 (v6.1.0): Everyday Inflation Defense — Groceries, Fuel & Lifestyle-Creep Lock
            ToolDirectoryEntry(
                key = "INFLATION_DEFENSE_SUITE_V61",
                category = "Everyday Inflation & Grocery Defense (v6.1)",
                title = "v6.1 Everyday Inflation Defense Suite (All 6 Tools)",
                subtitle = "PA Grocery Store Comparator, Cook 2 More Nights, Convenience Fee Tax, Fuel $/Mile, Raise Creep-Lock & Lean Records",
                icon = Icons.Outlined.Storefront,
                badgeText = "Wave 6",
                badgeColor = Emerald500,
            ),
            ToolDirectoryEntry(
                key = "PA_GROCERY_STAPLE_COMPARATOR_V61",
                category = "Everyday Inflation & Grocery Defense (v6.1)",
                title = "PA Grocery Staple & Store Price Comparator",
                subtitle = "Compares Wegmans, Giant, Aldi, Costco & Walmart baskets + staple unit-price drift from receipt OCR",
                icon = Icons.Outlined.Storefront,
                badgeText = state.wave6InflationDefense.groceryComparatorReport.lowestAvgBasketStore ?: "PA Stores",
                badgeColor = Emerald500,
            ),
            ToolDirectoryEntry(
                key = "COOK_MORE_NIGHTS_V61",
                category = "Everyday Inflation & Grocery Defense (v6.1)",
                title = "\"Cook 2 More Nights\" Dining-to-Grocery Optimizer",
                subtitle = "Calculates exact net savings after home-cooked ingredient cost when shifting 1–3 takeout nights/wk",
                icon = Icons.Outlined.LocalFireDepartment,
                badgeText = if (state.wave6InflationDefense.cookMoreNightsReport.selectedTierNetMonthlySavingsDollars >= 10.0) {
                    "+${MoneyFormat.maskableWhole(state.wave6InflationDefense.cookMoreNightsReport.selectedTierNetMonthlySavingsDollars, privacyBlur)}/m"
                } else "Optimizer",
                badgeColor = Emerald500,
            ),
            ToolDirectoryEntry(
                key = "CONVENIENCE_FEE_TAX_V61",
                category = "Everyday Inflation & Grocery Defense (v6.1)",
                title = "Hidden \"Convenience & Delivery Fee Tax\" Meter",
                subtitle = "Tallies DoorDash/UberEats markups, under-\$20 Wawa/Sheetz impulse stops & ATM fees",
                icon = Icons.Outlined.ReceiptLong,
                badgeText = "${MoneyFormat.maskableWhole(state.wave6InflationDefense.convenienceLeakageReport.monthlyFrictionTaxDollars, privacyBlur)}/m",
                badgeColor = if (state.wave6InflationDefense.convenienceLeakageReport.monthlyFrictionTaxDollars >= 45.0) AmberWarn else Emerald500,
            ),
            ToolDirectoryEntry(
                key = "FUEL_COST_PER_MILE_V61",
                category = "Everyday Inflation & Grocery Defense (v6.1)",
                title = "Vehicle Fuel Spend, Seasonal Gas Curve & Cost/Mile",
                subtitle = "Tracks Wawa/Sheetz/Sunoco/Costco Gas fill-ups, 6-month seasonal gas curve & verified fuel \$/mile",
                icon = Icons.Outlined.TrendingUp,
                badgeText = String.format(Locale.US, "\$%.2f/mi", state.wave6InflationDefense.fuelCostPerMileReport.verifiedFuelCostPerMileDollars),
                badgeColor = Brass500,
            ),
            ToolDirectoryEntry(
                key = "PAY_RAISE_CREEP_LOCK_V61",
                category = "Everyday Inflation & Grocery Defense (v6.1)",
                title = "Pay-Bump & Raise \"Zero Lifestyle Creep\" Splitter",
                subtitle = "Auto-detects paycheck raises and locks 70%–90% to Wealth/Debt before lifestyle creep absorbs it",
                icon = Icons.Outlined.Savings,
                badgeText = "${state.wave6InflationDefense.payRaiseSplitterReport.lockToWealthPercent}% Lock",
                badgeColor = Emerald500,
            ),
            ToolDirectoryEntry(
                key = "LEAN_MONTH_BENCHMARKS_V61",
                category = "Everyday Inflation & Grocery Defense (v6.1)",
                title = "Personal-Best \"Lean Month\" Category Records",
                subtitle = "Celebrates your lowest real historical spend month in each category vs. trailing average",
                icon = Icons.Outlined.Stars,
                badgeText = "${state.wave6InflationDefense.leanMonthBenchmarksReport.rows.size} Records",
                badgeColor = Emerald500,
            ),
            // WAVE 5 (v6.0.0 MAJOR UPGRADE #1): Wealth & Freedom Suite + Multi-Goal Waterfall
            ToolDirectoryEntry(
                key = "WEALTH_FREEDOM_SUITE_V60",
                category = "Wealth & Multi-Goal Waterfall (v6.0)",
                title = "v6.0 Wealth & Freedom Suite (All 7 Engines)",
                subtitle = "Multi-Goal Waterfall, Master Life Timeline, PA 401(k)/HSA Shield, Next-Car Fund, Isolated Net Worth & Passive Yield",
                icon = Icons.Outlined.AutoGraph,
                badgeText = "v6.0 Major",
                badgeColor = Emerald500,
            ),
            ToolDirectoryEntry(
                key = "MULTI_GOAL_WATERFALL_V60",
                category = "Wealth & Multi-Goal Waterfall (v6.0)",
                title = "Ranked Multi-Goal Savings Waterfall",
                subtitle = "Cascades monthly surplus across Starter Shield → High-APR Debt → 3-Mo Runway → PA House → Next Car",
                icon = Icons.Outlined.Savings,
                badgeText = "${state.wave5WealthAndFreedom.waterfallReport.completedStagesCount}/${state.wave5WealthAndFreedom.waterfallReport.stages.size} Done",
                badgeColor = Emerald500,
            ),
            ToolDirectoryEntry(
                key = "MASTER_LIFE_TIMELINE_V60",
                category = "Wealth & Multi-Goal Waterfall (v6.0)",
                title = "v6.0 Master Life-Milestone Timeline",
                subtitle = "Chronological Debt-Free, Emergency Runway, PA House Keys, 78% PMI Drop & Mortgage-Free dates",
                icon = Icons.Outlined.CalendarMonth,
                badgeText = "6 Milestones",
                badgeColor = Brass500,
            ),
            ToolDirectoryEntry(
                key = "PRETAX_401K_HSA_V60",
                category = "Wealth & Multi-Goal Waterfall (v6.0)",
                title = "401(k) Match & PA HSA vs. House-Timeline Optimizer",
                subtitle = "Exact Federal + 7.65% FICA + PA 3.07% tax shielding & free employer-match ROI",
                icon = Icons.Outlined.TrendingUp,
                badgeText = if (state.wave5WealthAndFreedom.preTax401kHsaReport.unclaimedFreeEmployerMatchAnnualDollars >= 25.0) {
                    "Claim Match!"
                } else {
                    "Match ✓"
                },
                badgeColor = if (state.wave5WealthAndFreedom.preTax401kHsaReport.unclaimedFreeEmployerMatchAnnualDollars >= 25.0) CoralWarn else Emerald500,
            ),
            ToolDirectoryEntry(
                key = "VEHICLE_SINKING_V60",
                category = "Wealth & Multi-Goal Waterfall (v6.0)",
                title = "Debt-Free Next-Vehicle Sinking Fund & Auto-Loan Shield",
                subtitle = "Plans cash vehicle replacement so a 7%+ auto loan never hurts mortgage underwriting",
                icon = Icons.Outlined.Savings,
                badgeText = "${MoneyFormat.maskableWhole(state.wave5WealthAndFreedom.vehicleSinkingFundReport.requiredMonthlySinkingDepositDollars, privacyBlur)}/m",
                badgeColor = Brass500,
            ),
            ToolDirectoryEntry(
                key = "PASSIVE_YIELD_INDEPENDENCE_V60",
                category = "Wealth & Multi-Goal Waterfall (v6.0)",
                title = "Passive-Yield Coverage & Bills Independence Ratio",
                subtitle = "Tracks which monthly bills are permanently paid forever by verified HYSA & CD dividends",
                icon = Icons.Outlined.AutoGraph,
                badgeText = String.format(Locale.US, "%.1f%% Bills", state.wave5WealthAndFreedom.passiveYieldReport.billsIndependenceRatioPercent),
                badgeColor = Emerald500,
            ),
            // FEATURED #0: Smart Checkbook-Driven Budget Builder (v5.7.1)
            ToolDirectoryEntry(
                key = "SMART_CHECKBOOK_BUDGET_V571",
                category = "Smart 3-Account Budget & Debt-Kill",
                title = "Smart Checkbook Budget Builder (From Previous Spending)",
                subtitle = "Builds your entire monthly & bi-weekly budget strictly from real Checkbook deposits & category averages",
                icon = Icons.Outlined.AutoAwesome,
                badgeText = if (!state.smartCheckbookBudgetReport.hasRealCheckbookHistory) {
                    "Sync Bank"
                } else if (state.smartCheckbookBudgetReport.isAlreadyAppliedToEnvelopes) {
                    "Active ✓"
                } else {
                    "+${MoneyFormat.maskableWhole(state.smartCheckbookBudgetReport.recommendedMonthlyHouseAndSavingsDollars, privacyBlur)}/m"
                },
                badgeColor = Emerald500,
            ),
            // FEATURED #1: Live-Account 3-Account Smart Budget & Debt-Kill Router (Wave 10 v5.3.0)
            ToolDirectoryEntry(
                key = "THREE_ACCOUNT_SMART_BUDGET",
                category = "Smart 3-Account Budget & Debt-Kill",
                title = "3-Account Smart Budget & Transfer Router",
                subtitle = "Exact live transfers for 1. Bills Account, 2. Fun/Spending Account & 3. Savings + Debt-Kill",
                icon = Icons.Outlined.AccountBalanceWallet,
                badgeText = if (!state.threeAccountSmartBudgetReport.hasVerifiedLiveAccounts) {
                    "Link Acct"
                } else if (state.threeAccountSmartBudgetReport.activeDebts.isNotEmpty()) {
                    "${state.threeAccountSmartBudgetReport.projectedMonthsToDebtFree}m Debt-Free"
                } else {
                    "Debt-Free"
                },
                badgeColor = if (state.threeAccountSmartBudgetReport.activeDebts.isNotEmpty()) AmberWarn else Emerald500,
            ),
            // FEATURED #2: Season 2 Wave 1 (v5.4.0) 3-Account Payday Autopilot, Fun Weekend Runway & Bank Copy
            ToolDirectoryEntry(
                key = "THREE_ACCOUNT_AUTOPILOT_V54",
                category = "Smart 3-Account Budget & Debt-Kill",
                title = "3-Account Payday Autopilot, Weekend Fun & Bank Copy",
                subtitle = "3-step payday verifier, Fri–Sun Fun cap, mid-cycle bill timing, overtime splitter & 1-tap bank copy",
                icon = Icons.Outlined.FactCheck,
                badgeText = if (state.wave1ThreeAccountAutopilot.paydayChecklist.hasDetectedPaycheck) {
                    "${state.wave1ThreeAccountAutopilot.paydayChecklist.completedStepsCount}/3 Payday"
                } else {
                    state.wave1ThreeAccountAutopilot.funRunwayAndFreeze.freezeBadgeLabel.take(12)
                },
                badgeColor = when (state.wave1ThreeAccountAutopilot.funRunwayAndFreeze.freezeStatusCode) {
                    "FREEZE_UNTIL_PAYDAY" -> CoralWarn
                    "WATCH_80_PCT" -> AmberWarn
                    else -> Emerald500
                },
            ),
            // FEATURED #3: Season 2 Wave 2 (v5.5.0) Aggressive Debt-Kill Mastery, Promo Shields & Card ROI
            ToolDirectoryEntry(
                key = "DEBT_KILL_MASTERY_V55",
                category = "Smart 3-Account Budget & Debt-Kill",
                title = "Debt-Kill Mastery, 0% Promo Shield & Annual-Fee ROI",
                subtitle = "Per-diem interest burn, micro-pays, rollover cascade -> PA House, 0% transfer break-even & store promo shield",
                icon = Icons.Outlined.LocalFireDepartment,
                badgeText = if (state.wave2DebtKillMastery.perDiemBurnAndMicroPayReport.hasActiveDebts) {
                    "${MoneyFormat.maskableCents(state.wave2DebtKillMastery.perDiemBurnAndMicroPayReport.totalDailyInterestBurnDollars, privacyBlur)}/d"
                } else {
                    "$0/d Burn"
                },
                badgeColor = if (state.wave2DebtKillMastery.perDiemBurnAndMicroPayReport.hasActiveDebts) AmberWarn else Emerald500,
            ),

            // GROUP A: Checkbook & Receipts
            ToolDirectoryEntry(
                key = "SMART_CHECKBOOK_V56",
                category = "Checkbook & Receipts",
                title = "Smart Checkbook Suite: Gap Pinpointer, OCR Vault & IOUs",
                subtitle = "All Wave 3 tools in one view: 1-click bank discrepancy pinpointer, full-text receipt OCR, shared IOUs & chains",
                icon = Icons.Outlined.FactCheck,
                badgeText = if (state.wave3SmartCheckbook.balanceDiscrepancyReport.statusCode == "ALIGNED_EXACT") "Aligned ✓"
                else if (!state.wave3SmartCheckbook.balanceDiscrepancyReport.hasLiveCheckingAccount) "Wave 3"
                else "${state.wave3SmartCheckbook.balanceDiscrepancyReport.suspectItems.size} Suspect",
                badgeColor = if (state.wave3SmartCheckbook.balanceDiscrepancyReport.statusCode == "ALIGNED_EXACT") Emerald500 else Brass500,
            ),
            ToolDirectoryEntry(
                key = "BALANCE_DISCREPANCY_V56",
                category = "Checkbook & Receipts",
                title = "1-Click Checkbook-vs-Bank Discrepancy Pinpointer",
                subtitle = "Compares your Checkbook register vs. live Diamond Checking & isolates exact float or duplicate entries",
                icon = Icons.Outlined.FactCheck,
                badgeText = if (state.wave3SmartCheckbook.balanceDiscrepancyReport.statusCode == "ALIGNED_EXACT") "$0.00 Gap"
                else MoneyFormat.maskableCents(state.wave3SmartCheckbook.balanceDiscrepancyReport.rawDiscrepancyDollars, privacyBlur),
                badgeColor = if (state.wave3SmartCheckbook.balanceDiscrepancyReport.statusCode == "ALIGNED_EXACT") Emerald500 else AmberWarn,
            ),
            ToolDirectoryEntry(
                key = "RECEIPT_OCR_VAULT_V56",
                category = "Checkbook & Receipts",
                title = "Offline Full-Text Receipt OCR Vault & Search",
                subtitle = "Indexes ML Kit receipt text offline so searching 'brake pads', 'router', or 'pharmacy' finds the exact receipt",
                icon = Icons.Outlined.DocumentScanner,
                badgeText = "${state.wave3SmartCheckbook.receiptOcrVaultReport.indexedOcrReceiptsCount} Indexed",
                badgeColor = Emerald500,
            ),
            ToolDirectoryEntry(
                key = "SHARED_IOU_MATCHER_V56",
                category = "Checkbook & Receipts",
                title = "Split-With-Friends IOUs & Venmo/Zelle Payback Matcher",
                subtitle = "Protects your Fun Account from someone else's half of shared tabs & matches incoming reimbursements in 1 tap",
                icon = Icons.Outlined.Group,
                badgeText = if (state.wave3SmartCheckbook.sharedIouReport.openUnsettledTotalDollars > 0.0) {
                    MoneyFormat.maskableWhole(state.wave3SmartCheckbook.sharedIouReport.openUnsettledTotalDollars, privacyBlur)
                } else "0 Open",
                badgeColor = if (state.wave3SmartCheckbook.sharedIouReport.suggestedPaybackMatches.isNotEmpty()) Emerald500 else Brass500,
            ),
            ToolDirectoryEntry(
                key = "MULTI_BRANCH_BRANDS_V56",
                category = "Checkbook & Receipts",
                title = "Multi-Branch Chain Consolidator & 90d Visit Analytics",
                subtitle = "Groups numbered branches (WAWA 8042 + WAWA 0193, GIANT #6421) into unified parent brands with avg ticket & drift",
                icon = Icons.Outlined.Storefront,
                badgeText = if (state.wave3SmartCheckbook.multiBranchAnalyticsReport.multiLocationBrandsCount > 0) {
                    "${state.wave3SmartCheckbook.multiBranchAnalyticsReport.multiLocationBrandsCount} Chains"
                } else null,
                badgeColor = Brass500,
            ),
            ToolDirectoryEntry(
                key = "FLOAT_SHIELD",
                category = "Checkbook & Receipts",
                title = "Pending-Check & Float Shield",
                subtitle = "True Checking balance after uncashed checks & card holds",
                icon = Icons.Outlined.Shield,
                badgeText = if (state.pendingFloatReport.unclearedItems.isEmpty()) "All Settled"
                else "${state.pendingFloatReport.unclearedItems.size} Pending",
                badgeColor = if (state.pendingFloatReport.breaks250SafetyCushion) CoralWarn
                else if (state.pendingFloatReport.unclearedItems.isNotEmpty()) AmberWarn else Emerald500,
            ),
            ToolDirectoryEntry(
                key = "FEE_LEAKAGE_AUDITOR_V55",
                category = "Checkbook & Receipts",
                title = "12-Mo Interest, Bank-Fee & Late-Fee Waiver Auditor",
                subtitle = "Totals posted finance charges, ATM, maintenance & late fees with a 1-tap courtesy refund script",
                icon = Icons.Outlined.RequestQuote,
                badgeText = if (state.wave2DebtKillMastery.feeLeakageReport.totalTrailing12MonthLeakageDollars > 0.0) {
                    MoneyFormat.maskableWhole(state.wave2DebtKillMastery.feeLeakageReport.totalTrailing12MonthLeakageDollars, privacyBlur)
                } else "$0 Fees",
                badgeColor = if (state.wave2DebtKillMastery.feeLeakageReport.totalTrailing12MonthLeakageDollars > 0.0) CoralWarn else Emerald500,
            ),
            ToolDirectoryEntry(
                key = "REFUND_TRACKER",
                category = "Checkbook & Receipts",
                title = "Returns & Work Reimbursements",
                subtitle = "Track expected refunds & 14-day overdue credits",
                icon = Icons.Outlined.AssignmentReturn,
                badgeText = if (state.smartRefundReport.awaitingCount > 0) "${state.smartRefundReport.awaitingCount} Awaiting" else "0 Pending",
                badgeColor = if (state.smartRefundReport.overdue14dCount > 0) CoralWarn else Brass500,
            ),
            ToolDirectoryEntry(
                key = "RECEIPT_SPLITTER",
                category = "Checkbook & Receipts",
                title = "Big-Box Multi-Category Receipt Splitter",
                subtitle = "Split Costco, Target & Walmart runs across envelopes",
                icon = Icons.Outlined.Splitscreen,
            ),
            ToolDirectoryEntry(
                key = "ORG_CLEANUP_SEASONAL",
                category = "Checkbook & Receipts",
                title = "Merchant Cleanup, Caps & Seasonal Curves",
                subtitle = "Merge bank merchant names, set monthly caps & view seasonal swings",
                icon = Icons.Outlined.AutoFixHigh,
                badgeText = if (state.organizationMergeReport.clusters.isNotEmpty()) "${state.organizationMergeReport.clusters.size} to Clean" else null,
                badgeColor = Brass500,
            ),

            // GROUP B: 30-Day Cash Flow & Payday
            ToolDirectoryEntry(
                key = "FORECAST_30D",
                category = "30-Day Cash Flow & Payday",
                title = "30-Day Balance Heat-Map & Forecast",
                subtitle = "Day-by-day projected Checking balance & half-month bill balancer",
                icon = Icons.Outlined.CalendarMonth,
                badgeText = "Low ${MoneyFormat.maskableWhole(state.thirtyDayForecast.lowestProjectedBalance, privacyBlur)}",
                badgeColor = if (state.thirtyDayForecast.lowestProjectedBalance < 250.0) CoralWarn else Emerald500,
            ),
            ToolDirectoryEntry(
                key = "DUAL_EMERGENCY_RUNWAY",
                category = "30-Day Cash Flow & Payday",
                title = "Normal vs. Lean Needs-Only Survival Runway",
                subtitle = "Months of Diamond cash cushion under full lifestyle vs. bare-bones Needs",
                icon = Icons.Outlined.Shield,
                badgeText = String.format(Locale.US, "%.1fm Lean", state.dualEmergencyRunwayReport.currentLeanNeedsRunwayMonths),
            ),
            ToolDirectoryEntry(
                key = "INSTALLMENT_RADAR",
                category = "30-Day Cash Flow & Payday",
                title = "4-Pay & 0%-Promo Installment Radar",
                subtitle = "Project split-payment schedules onto your 30-day Checking floor",
                icon = Icons.Outlined.ReceiptLong,
                badgeText = if (state.installmentRadarReport.activeRows.isNotEmpty()) "${state.installmentRadarReport.activeRows.size} Active" else null,
                badgeColor = AmberWarn,
            ),
            ToolDirectoryEntry(
                key = "PAY_PERIOD_SLICER",
                category = "30-Day Cash Flow & Payday",
                title = "Current Pay-Period Envelope Slicer",
                subtitle = "Safe allowance in every category until your next real payday",
                icon = Icons.Outlined.AccountBalanceWallet,
                badgeText = "${state.payPeriodSlicerReport.daysUntilNextPayday}d to Payday",
            ),
            ToolDirectoryEntry(
                key = "PAYDAY_SPLITTER",
                category = "30-Day Cash Flow & Payday",
                title = "Payday Splitter, 3-Paycheck Months & Windfalls",
                subtitle = "Plan payday transfers, bonus 3-paycheck months & tax refunds",
                icon = Icons.Outlined.Savings,
            ),
            ToolDirectoryEntry(
                key = "ROUNDUP_PULSE_SKIM",
                category = "30-Day Cash Flow & Payday",
                title = "Purchase Round-Ups & Sunday Pulse Skim",
                subtitle = "Round checkbook purchases to next $1/$5/$10 & skim weekly unspent budget",
                icon = Icons.Outlined.Savings,
                badgeText = "+${MoneyFormat.maskableWhole(state.roundUpAndPulseSkimReport.projectedMonthlyCombinedBoostDollars, privacyBlur)}/mo",
            ),
            ToolDirectoryEntry(
                key = "WATCHDOG_DUPLICATES",
                category = "30-Day Cash Flow & Payday",
                title = "Duplicate-Charge & Spend-Pace Watchdog",
                subtitle = "Flags double-billed merchants and mid-month pace spikes",
                icon = Icons.Outlined.Shield,
                badgeText = if (state.spendWatchdog.duplicateAlerts.isNotEmpty()) "${state.spendWatchdog.duplicateAlerts.size} Alert" else "Clean",
                badgeColor = if (state.spendWatchdog.duplicateAlerts.isNotEmpty()) CoralWarn else Emerald500,
            ),

            // GROUP C: Subscriptions, Challenges & Taxes
            ToolDirectoryEntry(
                key = "FREE_TRIAL_ALARM_V56",
                category = "Subscriptions, Challenges & Taxes",
                title = "Free-Trial & Promo 'Cancel 48h Before Charge' Alarm",
                subtitle = "Fires a Pixel 10 Pro XL lock-screen alert 48 hours before any 7-day or 30-day trial bills your card",
                icon = Icons.Outlined.NotificationsActive,
                badgeText = when {
                    state.wave3SmartCheckbook.freeTrialAlarmReport.urgent48hAlertRows.isNotEmpty() ->
                        "${state.wave3SmartCheckbook.freeTrialAlarmReport.urgent48hAlertRows.size} 48H!"
                    state.wave3SmartCheckbook.freeTrialAlarmReport.activeTrialsCount > 0 ->
                        "${state.wave3SmartCheckbook.freeTrialAlarmReport.activeTrialsCount} Armed"
                    else -> "48h Shield"
                },
                badgeColor = if (state.wave3SmartCheckbook.freeTrialAlarmReport.urgent48hAlertRows.isNotEmpty()) CoralWarn else Emerald500,
            ),
            ToolDirectoryEntry(
                key = "VERIFIED_NET_WORTH_CURVE",
                category = "Subscriptions, Challenges & Taxes",
                title = "Verified Diamond Net-Worth & Cash Curve",
                subtitle = "Track real local net-worth & home-cash checkpoints across every bank sync",
                icon = Icons.Outlined.AutoGraph,
                badgeText = if (state.verifiedNetWorthCurveReport.checkpoints.isNotEmpty()) {
                    "${state.verifiedNetWorthCurveReport.checkpoints.size} Pts"
                } else "Live",
            ),
            ToolDirectoryEntry(
                key = "SUBS_COMMAND",
                category = "Subscriptions, Challenges & Taxes",
                title = "Subscription Command Center & Bill Calendar",
                subtitle = "Spot recurring subscriptions, price hikes & monthly bill dates",
                icon = Icons.Outlined.EventRepeat,
                badgeText = "${state.subscriptionCommandReport.items.size} Tracked",
                badgeColor = Brass500,
            ),
            ToolDirectoryEntry(
                key = "ANNUAL_COST_PER_USE",
                category = "Subscriptions, Challenges & Taxes",
                title = "Annual Renewals, Cost-Per-Use & Sinking Funds",
                subtitle = "Grade yearly memberships by cost-per-use & plan annual bills",
                icon = Icons.Outlined.Stars,
            ),
            ToolDirectoryEntry(
                key = "NO_SPEND_STREAK",
                category = "Subscriptions, Challenges & Taxes",
                title = "Zero-Wants No-Spend Streak",
                subtitle = "Track consecutive $0-Want days and sweep streak savings",
                icon = Icons.Outlined.LocalFireDepartment,
                badgeText = "${state.noSpendStreakReport.currentNoWantStreakDays}d Streak",
            ),
            ToolDirectoryEntry(
                key = "WRAPPED_TRENDS",
                category = "Subscriptions, Challenges & Taxes",
                title = "Multi-Month Financial Wrapped & Auto-Budget",
                subtitle = "Multi-month cash-flow recap & 1-tap baseline budget builder",
                icon = Icons.Outlined.AutoGraph,
            ),
            ToolDirectoryEntry(
                key = "TAX_1099_INT",
                category = "Subscriptions, Challenges & Taxes",
                title = "Tax-Year & 1099-INT HYSA Dividend Exporter",
                subtitle = "Full-year income/expense recap + Fed & PA 3.07% HYSA tax math",
                icon = Icons.Outlined.RequestQuote,
                badgeText = state.taxYear1099Report.taxYear,
            ),

            // GROUP D: Assistant, Sync & Devices
            ToolDirectoryEntry(
                key = "ASK_MY_CHECKBOOK_OFFLINE",
                category = "Assistant, Sync & Devices",
                title = "Instant Offline \"Ask My Checkbook\" Analyst",
                subtitle = "Ask natural questions (\"Total at Wawa in 2026\", \"Top 5 merchants\") 100% offline",
                icon = Icons.Outlined.Search,
                badgeText = "Offline",
            ),
            ToolDirectoryEntry(
                key = "STATEMENT_TABLE_OCR_IMPORT",
                category = "Assistant, Sync & Devices",
                title = "Printed / PDF Bank Statement Table OCR Importer",
                subtitle = "Photograph or paste bank statement pages to import checkbook rows with dedup",
                icon = Icons.Outlined.ReceiptLong,
                badgeText = "ML Kit",
            ),
            ToolDirectoryEntry(
                key = "WEEKLY_THREE_SMART_MOVES",
                category = "Assistant, Sync & Devices",
                title = "Weekly \"3 Smart Moves\" Deterministic Briefing",
                subtitle = "Top 3 data-backed moves from 14-day bills, MTD envelope pace & 7-day pulse",
                icon = Icons.Outlined.AutoAwesome,
                badgeText = "3 Moves",
            ),
            ToolDirectoryEntry(
                key = "ENVELOPE_AUTO_TUNER",
                category = "Assistant, Sync & Devices",
                title = "Trailing-3-Month Envelope Auto-Tuner",
                subtitle = "Right-size category caps from 90-day spending while locking Home HYSA first",
                icon = Icons.Outlined.AutoFixHigh,
                badgeText = if (state.trailing3MonthAutoTunerReport.monthsAnalyzedCount > 0) {
                    "${state.trailing3MonthAutoTunerReport.monthsAnalyzedCount}m Data"
                } else null,
            ),
            ToolDirectoryEntry(
                key = "MONTHLY_GUIDED_CHECKIN",
                category = "Assistant, Sync & Devices",
                title = "3-Minute Monthly Money & House Check-In",
                subtitle = "Guided 3-step monthly review: cash-flow win, category drift & 1 smart move",
                icon = Icons.Outlined.FactCheck,
                badgeText = if (state.monthlyGuidedCheckInReport.isCompletedForMonth) "Done" else state.selectedMonthKey,
                badgeColor = if (state.monthlyGuidedCheckInReport.isCompletedForMonth) Emerald500 else Brass500,
            ),
            ToolDirectoryEntry(
                key = "ENCRYPTED_HOMEKEY_SHARE",
                category = "Assistant, Sync & Devices",
                title = "AES-256 Encrypted .homekey Snapshot & Share",
                subtitle = "Export/import password-encrypted local snapshots or Saved Homes via Quick Share",
                icon = Icons.Outlined.Shield,
                badgeText = "AES-256",
            ),
            ToolDirectoryEntry(
                key = "AI_COACH_SCANNERS",
                category = "Assistant, Sync & Devices",
                title = "AI Money Coach & Camera OCR Scanners",
                subtitle = "Ask questions about your checkbook or scan receipts",
                icon = Icons.Outlined.AutoAwesome,
            ),
            ToolDirectoryEntry(
                key = "PIXEL_ECOSYSTEM_V53",
                category = "Assistant, Sync & Devices",
                title = "7-Day Undo Vault, .zip Dossier & Resizable Widgets",
                subtitle = "1-tap Undo Restore snapshots, 5-file Realtor/LO .zip packet, lock-screen actions & Watch 4",
                icon = Icons.Outlined.Shield,
                badgeText = "${state.rollingVaultSnapshots.size}/7 Undo",
            ),
            ToolDirectoryEntry(
                key = "WATCH_SECURITY_REMINDERS",
                category = "Assistant, Sync & Devices",
                title = "Pixel Watch 4, Biometric Lock & Reminders",
                subtitle = "Pair Pixel Watch 4 over Wi-Fi, push watch updates & set alerts",
                icon = Icons.Outlined.NotificationsActive,
            ),
        )
    }

    val selectedEntry = entries.firstOrNull { it.key == activeToolKey }
    if (selectedEntry != null) {
        BackHandler { activeToolKey = null }
        SingleToolDetailScaffold(
            hubLabel = "Money Tools",
            toolTitle = selectedEntry.title,
            toolSubtitle = selectedEntry.subtitle,
            onBack = { activeToolKey = null },
        ) {
            when (selectedEntry.key) {
                "DIGITAL_TWIN_MAJOR_SUITE_V70" -> com.geist.homekey.ui.components.Wave10DigitalTwinMajorSuiteCard(
                    state = state,
                    viewModel = viewModel,
                )
                "NEXT_DOLLAR_ROI_ROUTER_V70" -> com.geist.homekey.ui.components.UniversalNextDollarRoiRouterCard(
                    state = state,
                    viewModel = viewModel,
                )
                "PERSONAL_CFO_PDF_V70" -> com.geist.homekey.ui.components.PersonalCfoBriefingPdfCard(
                    state = state,
                )
                "THIRTY_YEAR_DIGITAL_TWIN_V70" -> com.geist.homekey.ui.components.ThirtyYearDigitalTwinCard(
                    state = state,
                    viewModel = viewModel,
                )
                "WHAT_IF_LIFE_SANDBOX_V70" -> com.geist.homekey.ui.components.WhatIfLifeDecisionSandboxCard(
                    state = state,
                    viewModel = viewModel,
                )
                "LOCAL_MONEY_RULES_STUDIO_V70" -> com.geist.homekey.ui.components.LocalMoneyRuleStudioCard(
                    state = state,
                    viewModel = viewModel,
                )
                "P2P_WIFI_HOUSEHOLD_SYNC_V70" -> com.geist.homekey.ui.components.DirectPixelP2pHouseholdSyncCard(
                    state = state,
                    viewModel = viewModel,
                )
                "PIXEL_VOICE_WIDGET_WATCH_SUITE_V64" -> com.geist.homekey.ui.components.Wave9PixelVoiceWidgetWatchSuiteCard(
                    state = state,
                    viewModel = viewModel,
                )
                "ON_DEVICE_VOICE_LOG_ASK_V64" -> com.geist.homekey.ui.components.OnDeviceVoiceQuickLogAndAskCard(
                    state = state,
                    viewModel = viewModel,
                )
                "THREE_ACCT_RIBBON_WIDGET_V64" -> com.geist.homekey.ui.components.ThreeAccountLiveRibbonWidgetCard(
                    state = state,
                )
                "CLIPBOARD_QUICK_TEST_V64" -> com.geist.homekey.ui.components.OptInClipboardQuickTestCard(
                    state = state,
                    viewModel = viewModel,
                )
                "WATCH_HAPTICS_AND_SUNLIGHT_V64" -> com.geist.homekey.ui.components.WatchGentleHapticAndSunlightCard(
                    state = state,
                    viewModel = viewModel,
                )
                "SQLITE_VAULT_INTEGRITY_V64" -> com.geist.homekey.ui.components.OfflineVaultIntegrityAuditorCard(
                    state = state,
                    viewModel = viewModel,
                )
                "PA_TAX_PRECISION_SUITE_V63" -> com.geist.homekey.ui.components.Wave8PaTaxPrecisionSuiteCard(
                    state = state,
                    viewModel = viewModel,
                )
                "W4_AND_PA_LOCAL_EIT_V63" -> com.geist.homekey.ui.components.MidYearW4AndPaEitAuditorCard(
                    state = state,
                    viewModel = viewModel,
                )
                "HSA_MEDICAL_VAULT_V63" -> com.geist.homekey.ui.components.HsaMedicalExpenseVaultCard(
                    state = state,
                    viewModel = viewModel,
                )
                "CHARITABLE_SCHEDULE_A_V63" -> com.geist.homekey.ui.components.CharitableDonationScheduleACard(
                    state = state,
                    viewModel = viewModel,
                )
                "SIDE_INCOME_1099_RESERVE_V63" -> com.geist.homekey.ui.components.SideIncome1099SafeHarborCard(
                    state = state,
                    viewModel = viewModel,
                )
                "ANNUAL_CPA_TAX_ZIP_V63" -> com.geist.homekey.ui.components.AnnualCpaTaxBundleZipExporterCard(
                    state = state,
                    viewModel = viewModel,
                )
                "INFLATION_DEFENSE_SUITE_V61" -> com.geist.homekey.ui.components.Wave6InflationDefenseSuiteCard(
                    state = state,
                    viewModel = viewModel,
                )
                "PA_GROCERY_STAPLE_COMPARATOR_V61" -> com.geist.homekey.ui.components.GroceryStapleAndPaStoreComparatorCard(
                    state = state,
                    viewModel = viewModel,
                )
                "COOK_MORE_NIGHTS_V61" -> com.geist.homekey.ui.components.CookMoreNightsOptimizerCard(
                    state = state,
                    viewModel = viewModel,
                )
                "CONVENIENCE_FEE_TAX_V61" -> com.geist.homekey.ui.components.ConvenienceAndDeliveryLeakageCard(
                    state = state,
                )
                "FUEL_COST_PER_MILE_V61" -> com.geist.homekey.ui.components.FuelSpendAndCostPerMileCard(
                    state = state,
                )
                "PAY_RAISE_CREEP_LOCK_V61" -> com.geist.homekey.ui.components.PayRaiseLifestyleCreepSplitterCard(
                    state = state,
                    viewModel = viewModel,
                )
                "LEAN_MONTH_BENCHMARKS_V61" -> com.geist.homekey.ui.components.PersonalBestLeanMonthBenchmarksCard(
                    state = state,
                )
                "WEALTH_FREEDOM_SUITE_V60" -> com.geist.homekey.ui.components.Wave5WealthAndFreedomSuiteCard(
                    state = state,
                    viewModel = viewModel,
                )
                "MULTI_GOAL_WATERFALL_V60" -> com.geist.homekey.ui.components.MultiGoalSavingsWaterfallCard(
                    state = state,
                    viewModel = viewModel,
                )
                "MASTER_LIFE_TIMELINE_V60" -> com.geist.homekey.ui.components.MasterLifeMilestoneTimelineCard(
                    state = state,
                    viewModel = viewModel,
                )
                "PRETAX_401K_HSA_V60" -> com.geist.homekey.ui.components.PreTax401kAndHsaOptimizerCard(
                    state = state,
                    viewModel = viewModel,
                )
                "VEHICLE_SINKING_V60" -> com.geist.homekey.ui.components.VehicleSinkingFundPlannerCard(
                    state = state,
                    viewModel = viewModel,
                )
                "PASSIVE_YIELD_INDEPENDENCE_V60" -> com.geist.homekey.ui.components.PassiveYieldIndependenceCard(
                    state = state,
                )
                "SMART_CHECKBOOK_BUDGET_V571" -> com.geist.homekey.ui.components.SmartCheckbookBudgetBuilderCard(
                    state = state,
                    viewModel = viewModel,
                    defaultExpandedDetails = true,
                )
                "THREE_ACCOUNT_SMART_BUDGET" -> com.geist.homekey.ui.components.ThreeAccountSmartBudgetCard(
                    state = state,
                    viewModel = viewModel,
                )
                "THREE_ACCOUNT_AUTOPILOT_V54" -> com.geist.homekey.ui.components.Wave1ThreeAccountAutopilotSuiteCard(
                    state = state,
                    viewModel = viewModel,
                )
                "DEBT_KILL_MASTERY_V55" -> com.geist.homekey.ui.components.Wave2DebtKillMasterySuiteCard(
                    state = state,
                    viewModel = viewModel,
                )
                "FEE_LEAKAGE_AUDITOR_V55" -> com.geist.homekey.ui.components.FeeAndInterestLeakageAuditorCard(
                    state = state,
                    viewModel = viewModel,
                )
                "SMART_CHECKBOOK_V56" -> com.geist.homekey.ui.components.Wave3SmartCheckbookSuiteCard(
                    state = state,
                    viewModel = viewModel,
                )
                "BALANCE_DISCREPANCY_V56" -> com.geist.homekey.ui.components.BalanceDiscrepancyPinpointerCard(
                    state = state,
                    viewModel = viewModel,
                )
                "RECEIPT_OCR_VAULT_V56" -> com.geist.homekey.ui.components.ReceiptOcrVaultSearchCard(
                    state = state,
                    viewModel = viewModel,
                )
                "SHARED_IOU_MATCHER_V56" -> com.geist.homekey.ui.components.SharedIouAndPaybackMatcherCard(
                    state = state,
                    viewModel = viewModel,
                )
                "MULTI_BRANCH_BRANDS_V56" -> com.geist.homekey.ui.components.MultiBranchChainConsolidatorCard(
                    report = state.wave3SmartCheckbook.multiBranchAnalyticsReport,
                    privacyBlur = privacyBlur,
                )
                "FREE_TRIAL_ALARM_V56" -> com.geist.homekey.ui.components.FreeTrialCancel48hAlarmCard(
                    state = state,
                    viewModel = viewModel,
                )
                "PIXEL_ECOSYSTEM_V53" -> com.geist.homekey.ui.components.PixelEcosystemMasteryV53Card(
                    state = state,
                    viewModel = viewModel,
                )
                "FLOAT_SHIELD" -> PendingFloatShieldCard(state = state, viewModel = viewModel)
                "REFUND_TRACKER" -> SmartRefundAndReimbursementCard(state = state, viewModel = viewModel)
                "RECEIPT_SPLITTER" -> MultiCategoryReceiptSplitterCard(state = state, viewModel = viewModel)
                "ORG_CLEANUP_SEASONAL" -> {
                    SeasonalCurveAndBulkMergeStudioCard(state = state, viewModel = viewModel)
                    OrganizationTrendsAndSpendCapsCard(state = state, viewModel = viewModel)
                    MerchantRulesCard(state = state, viewModel = viewModel)
                }
                "FORECAST_30D" -> {
                    ThirtyDayHeatMapAndBillBalancerCard(state = state)
                    ThirtyDayForecastAndRadarCard(state = state)
                }
                "DUAL_EMERGENCY_RUNWAY" -> DualEmergencyRunwayCard(state = state)
                "INSTALLMENT_RADAR" -> InstallmentScheduleRadarCard(state = state, viewModel = viewModel)
                "PAY_PERIOD_SLICER" -> PayPeriodEnvelopeSlicerCard(state = state)
                "PAYDAY_SPLITTER" -> {
                    DiamondPaydayTransferPlannerCard(
                        state = state,
                        privacyBlur = privacyBlur,
                        onLogHouseTransfer = { amt -> viewModel.sweepBudgetSurplusToHouseFund(amt) },
                    )
                    ThreePaycheckAndWindfallPlannerCard(state = state, viewModel = viewModel)
                    PaycheckSplitterAndRolloverSweepCard(state = state, viewModel = viewModel)
                }
                "ROUNDUP_PULSE_SKIM" -> RoundUpAndPulseSkimCard(state = state, viewModel = viewModel)
                "WATCHDOG_DUPLICATES" -> SpendWatchdogAndPaceCard(state = state)
                "VERIFIED_NET_WORTH_CURVE" -> VerifiedNetWorthCurveCard(state = state, viewModel = viewModel)
                "SUBS_COMMAND" -> {
                    SubscriptionCommandCenterCard(state = state, viewModel = viewModel)
                    VisualBillCalendarAndPriceHikeCard(state = state)
                }
                "ANNUAL_COST_PER_USE" -> {
                    AnnualSubsAndCostPerUseGraderCard(state = state, viewModel = viewModel)
                    AnnualAmbushSinkingFundCard(state = state, viewModel = viewModel)
                }
                "NO_SPEND_STREAK" -> NoSpendStreakChallengeCard(state = state, viewModel = viewModel)
                "WRAPPED_TRENDS" -> {
                    AutoBuildBudgetQuickCard(state = state, viewModel = viewModel)
                    MultiMonthFinancialWrappedCard(state = state)
                }
                "TAX_1099_INT" -> TaxYearAnd1099IntExporterCard(state = state, viewModel = viewModel)
                "ASK_MY_CHECKBOOK_OFFLINE" -> com.geist.homekey.ui.components.AskMyCheckbookOfflineAnalystCard(
                    state = state,
                    viewModel = viewModel,
                )
                "STATEMENT_TABLE_OCR_IMPORT" -> com.geist.homekey.ui.components.StatementTableOcrImporterCard(
                    state = state,
                    viewModel = viewModel,
                )
                "WEEKLY_THREE_SMART_MOVES" -> com.geist.homekey.ui.components.WeeklyThreeSmartMovesBriefingCard(
                    state = state,
                    viewModel = viewModel,
                )
                "ENVELOPE_AUTO_TUNER" -> com.geist.homekey.ui.components.Trailing3MonthEnvelopeAutoTunerCard(
                    state = state,
                    viewModel = viewModel,
                )
                "MONTHLY_GUIDED_CHECKIN" -> com.geist.homekey.ui.components.MonthlyGuidedCheckInCard(
                    state = state,
                    viewModel = viewModel,
                )
                "ENCRYPTED_HOMEKEY_SHARE" -> com.geist.homekey.ui.components.EncryptedVaultAndShortlistShareCard(
                    state = state,
                    viewModel = viewModel,
                )
                "AI_COACH_SCANNERS" -> AiCoachAndScannerHubCard(
                    onOpenCoachWithPrompt = onOpenCoachWithPrompt,
                    onOpenScanner = onOpenScanner,
                )
                "WATCH_SECURITY_REMINDERS" -> {
                    SetAsideReminderCard(state = state, viewModel = viewModel, onSetAsideNow = onOpenSetAside)
                    GoogleQuickBridgeCard(state = state, onOpenGoogleHub = onOpenGoogleHub)
                    SecurityAndWatchCompanionCard(state = state, viewModel = viewModel)
                }
            }
        }
        return
    }

    CategorizedToolDirectoryList(
        headerTitle = "Daily Money Tools",
        headerSubtitle = "All specialized checkbook, OCR, offline analyst, forecast, payday, round-up & tax tools — tap any tool to open it.",
        searchPlaceholder = "Search money tools (e.g. ask checkbook, statement OCR, smart moves, auto-tuner)…",
        searchQuery = searchQuery,
        onSearchChange = { searchQuery = it },
        entries = entries,
        onSelectTool = { activeToolKey = it },
    )
}

// ============================================================================
// 2. HOMEBUYER CALCULATORS HUB (Stage-Ordered Directory -> Single-Tool View)
// ============================================================================

@Composable
fun BuyerToolsHubScreen(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
    onOpenLoanEstimateScanner: () -> Unit,
) {
    var activeToolKey by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }

    LaunchedEffect(state.requestedToolKey) {
        if (!state.requestedToolKey.isNullOrBlank()) {
            activeToolKey = state.requestedToolKey
            viewModel.consumeRequestedToolKey()
        }
    }

    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    val hubShortLabel = if (state.activeWorkspaceMode == com.geist.homekey.ui.WorkspaceMode.HOMEOWNER) {
        "Homeowner Tools"
    } else {
        "Buyer Tools"
    }
    val entries = remember(
        state.paClrAppealReport,
        state.weeklyPulseAndRateWatchReport,
        state.rateLockPlannerReport,
        state.inspectionNegotiationReport,
        state.leaseVsClosingReport,
        state.refinanceBreakEvenReport,
        state.hysaDailyInterestReport,
        state.tridCdAuditReport,
        state.exactClosingWireReport,
        state.paContingencyShieldReport,
        state.ho3InsuranceComparatorReport,
        state.finalWalkthroughReport,
        state.paMovingUtilityAndTankReport,
        state.debtEliminationShowdownReport,
        state.azeoStatementTimingReport,
        state.homeFundLiquidityTierReport,
        state.homeownerGraduationReport,
        state.liveMortgageEquityReport,
        state.escrowShortageReport,
        state.homeSystemsCapExReport,
        state.capitalImprovementsReport,
        state.homeownerTaxShieldReport,
        state.closedLoanRefiAutopilotReport,
        state.equitableHouseholdSplitReport,
        state.dualBuyerTourScorecardReport,
        state.familyGiftReport,
        state.privacySafeMilestoneReport,
        state.paystubW2IncomeReport,
        state.paSellerDisclosureOcrReport,
        state.wave2DebtKillMastery,
        state.wave4PaHouseHuntEdge,
        state.wave7PaHomeownerOps,
        privacyBlur,
    ) {
        listOf(
            // GROUP 0 / WAVE 7 (v6.2.0): PA Homeowner Seasonal Ops, Energy 25C & Contractor Shield
            ToolDirectoryEntry(
                key = "PA_HOMEOWNER_OPS_SUITE_V62",
                category = "0. PA Homeowner Seasonal Ops, 25C Energy & Contractor Shield (v6.2)",
                title = "v6.2 PA Homeowner Operations Suite (All 6 Tools)",
                subtitle = "PA 4-Season Checklist, Water/HVAC Leak Detector, 3-Bid HICPA Shield, Fed 25C + Act 129 ROI, HO-3 Vault & Tax Appeal",
                icon = Icons.Outlined.Handyman,
                badgeText = "Wave 7",
                badgeColor = Emerald500,
            ),
            ToolDirectoryEntry(
                key = "PA_SEASONAL_MAINT_V62",
                category = "0. PA Homeowner Seasonal Ops, 25C Energy & Contractor Shield (v6.2)",
                title = "PA 4-Season Preventative Maintenance Checklist",
                subtitle = "Sump battery backup, hose-bib freeze shutoff, radon U-tube, stucco caulk & PA ice-dam checks",
                icon = Icons.Outlined.Handyman,
                badgeText = "${state.wave7PaHomeownerOps.seasonalMaintReport.currentSeasonCompletedCount}/${state.wave7PaHomeownerOps.seasonalMaintReport.currentSeasonTotalCount} ${state.wave7PaHomeownerOps.seasonalMaintReport.currentSeason}",
                badgeColor = Emerald500,
            ),
            ToolDirectoryEntry(
                key = "PA_UTILITY_LEAK_DETECTOR_V62",
                category = "0. PA Homeowner Seasonal Ops, 25C Energy & Contractor Shield (v6.2)",
                title = "PA Utility Weather-Anomaly & Water/HVAC Leak Detector",
                subtitle = "Monitors real Checkbook PECO/PPL/UGI & Aqua PA bills for silent toilet/pipe leaks or aux-heat spikes",
                icon = Icons.Outlined.NotificationsActive,
                badgeText = if (state.wave7PaHomeownerOps.utilityLeakReport.activeAlertCount > 0) {
                    "${state.wave7PaHomeownerOps.utilityLeakReport.activeAlertCount} Alert!"
                } else "Clear ✓",
                badgeColor = if (state.wave7PaHomeownerOps.utilityLeakReport.activeAlertCount > 0) CoralWarn else Emerald500,
            ),
            ToolDirectoryEntry(
                key = "PA_CONTRACTOR_HICPA_V62",
                category = "0. PA Homeowner Seasonal Ops, 25C Energy & Contractor Shield (v6.2)",
                title = "3-Bid Contractor Comparator & PA HICPA Deposit Shield",
                subtitle = "Flags >33% upfront deposits under PA HICPA 1/3 rule + checks PA HIC#, COI insurance & lien waivers",
                icon = Icons.Outlined.Shield,
                badgeText = if (state.wave7PaHomeownerOps.contractorBidsReport.flaggedHicpaViolationCount > 0) {
                    "${state.wave7PaHomeownerOps.contractorBidsReport.flaggedHicpaViolationCount} >33% Flag"
                } else "${state.wave7PaHomeownerOps.contractorBidsReport.evaluatedBids.size} Bids",
                badgeColor = if (state.wave7PaHomeownerOps.contractorBidsReport.flaggedHicpaViolationCount > 0) CoralWarn else Brass500,
            ),
            ToolDirectoryEntry(
                key = "PA_ENERGY_25C_ROI_V62",
                category = "0. PA Homeowner Seasonal Ops, 25C Energy & Contractor Shield (v6.2)",
                title = "Federal 25C (30%) & PA Act 129 Utility Rebate ROI",
                subtitle = "Stacks \$2,000/\$1,200 IRS 25C credits with PECO, PPL, Met-Ed & Duquesne Light rebates",
                icon = Icons.Outlined.AutoGraph,
                badgeText = "-${MoneyFormat.maskableWhole(state.wave7PaHomeownerOps.energy25cReport.totalIncentivesStackedDollars, privacyBlur)}",
                badgeColor = Emerald500,
            ),
            ToolDirectoryEntry(
                key = "HO3_INVENTORY_VAULT_V62",
                category = "0. PA Homeowner Seasonal Ops, 25C Energy & Contractor Shield (v6.2)",
                title = "Offline Room-by-Room Home Inventory & HO-3 Claim Vault",
                subtitle = "Store serial numbers, replacement values, offline photos & 1-tap HO-3 insurance claim CSV",
                icon = Icons.Outlined.Shield,
                badgeText = "${state.wave7PaHomeownerOps.homeInventoryVaultReport.items.size} Items",
                badgeColor = Emerald500,
            ),
            ToolDirectoryEntry(
                key = "PA_ANNUAL_TAX_APPEAL_V62",
                category = "0. PA Homeowner Seasonal Ops, 25C Energy & Contractor Shield (v6.2)",
                title = "Annual PA County Property-Tax Appeal Checkup",
                subtitle = "Tests Assessed Value ÷ County STEB CLR vs. comps ahead of PA Aug 1 / Sep 1 appeal deadline",
                icon = Icons.Outlined.Gavel,
                badgeText = when (state.wave7PaHomeownerOps.annualTaxAppealReport.verdictCode) {
                    "APPEAL_STRONG_WIN" -> "Save ${MoneyFormat.maskableWhole(state.wave7PaHomeownerOps.annualTaxAppealReport.projectedAnnualTaxSavingsDollars, privacyBlur)}/y"
                    "BORDERLINE_WATCH" -> "Watch CLR"
                    else -> "Don't Appeal"
                },
                badgeColor = if (state.wave7PaHomeownerOps.annualTaxAppealReport.verdictCode == "APPEAL_STRONG_WIN") Emerald500 else Brass500,
            ),
            // GROUP 1: PA Township, School-Tax & Location Calculators
            ToolDirectoryEntry(
                key = "PA_HOUSE_HUNT_EDGE_V57",
                category = "1. PA Township, School-Tax & Location",
                title = "PA House-Hunt Edge Suite: Risks, U&O, Escalation & Solar",
                subtitle = "All Wave 4 tools: Finalist Matrix, Escalation vs. Assist, Sewer/Stucco/Radon, Municipal U&O, Solar & Room Photos",
                icon = Icons.Outlined.Shield,
                badgeText = "Wave 4",
                badgeColor = Emerald500,
            ),
            ToolDirectoryEntry(
                key = "PA_AGE_RISK_RESERVE_V57",
                category = "1. PA Township, School-Tax & Location",
                title = "PA Sewer-Lateral, Stucco, Radon & Well/Septic Risk Calc",
                subtitle = "Estimates specialist inspection add-ons & realistic repair reserves by PA home era & exterior",
                icon = Icons.Outlined.Shield,
                badgeText = "Reserve ${MoneyFormat.maskableWhole(state.wave4PaHouseHuntEdge.ageRiskReserveReport.recommendedRiskReserveDollars, privacyBlur)}",
                badgeColor = if (state.wave4PaHouseHuntEdge.ageRiskReserveReport.overallRiskGrade == "HIGH_SPECIALIST_INSPECT") CoralWarn else Brass500,
            ),
            ToolDirectoryEntry(
                key = "PA_MUNICIPAL_UO_V57",
                category = "1. PA Township, School-Tax & Location",
                title = "PA Borough / Township Use & Occupancy (U&O) Checklist",
                subtitle = "Checks sidewalk slabs, GFCIs, 10-yr smoke/CO, sump sewer disconnect, handrails & open permits",
                icon = Icons.Outlined.Gavel,
                badgeText = if (state.wave4PaHouseHuntEdge.municipalUoReport.flaggedCount == 0) "Clear U&O"
                else "${state.wave4PaHouseHuntEdge.municipalUoReport.flaggedCount} Flagged",
                badgeColor = if (state.wave4PaHouseHuntEdge.municipalUoReport.flaggedCount == 0) Emerald500 else CoralWarn,
            ),
            ToolDirectoryEntry(
                key = "PA_SOLAR_EVALUATOR_V57",
                category = "1. PA Township, School-Tax & Location",
                title = "Solar Roof Lease / PPA vs. Owned-Solar PA Evaluator",
                subtitle = "Compare owned PA SREC/net-metering value vs. 20-yr solar leases that hurt DTI & re-roofing",
                icon = Icons.Outlined.Stars,
                badgeText = when (state.wave4PaHouseHuntEdge.solarEvaluationReport.verdictCode) {
                    "ASSET_BOOSTER" -> "Owned ✓"
                    "REQUIRE_SELLER_LOAN_PAYOFF" -> "UCC-1 Loan"
                    else -> "Lease DTI!"
                },
                badgeColor = when (state.wave4PaHouseHuntEdge.solarEvaluationReport.verdictCode) {
                    "ASSET_BOOSTER" -> Emerald500
                    "REQUIRE_SELLER_LOAN_PAYOFF" -> AmberWarn
                    else -> CoralWarn
                },
            ),
            ToolDirectoryEntry(
                key = "PA_CLR_SCHOOL_TAX",
                category = "1. PA Township, School-Tax & Location",
                title = "PA School-Tax CLR Appeal Risk Checker",
                subtitle = "Checks if sale price × county CLR triggers a school-district tax jump",
                icon = Icons.Outlined.Gavel,
                badgeText = state.paClrAppealReport.riskBadgeLabel,
                badgeColor = if (state.paClrAppealReport.appealRiskLevel == "HIGH_APPEAL_RISK") CoralWarn else Emerald500,
            ),
            ToolDirectoryEntry(
                key = "PA_LOCATION_STUDIO",
                category = "1. PA Township, School-Tax & Location",
                title = "PA Local EIT, Heating/Well, Turnpike & DOM Studio",
                subtitle = "Compare municipal wage tax, oil/gas/septic, E-ZPass commute & listing DOM",
                icon = Icons.Outlined.LocationCity,
            ),
            ToolDirectoryEntry(
                key = "PA_PHFA_HOMESTEAD",
                category = "1. PA Township, School-Tax & Location",
                title = "PA PHFA Grants, K-FIT & Act 1 Homestead Exclusion",
                subtitle = "PHFA K-FIT 5% forgivable aid, Act 1 property-tax relief & Year-2 escrow guard",
                icon = Icons.Outlined.HomeWork,
            ),
            ToolDirectoryEntry(
                key = "PA_SELLER_DISCLOSURE_OCR",
                category = "1. PA Township, School-Tax & Location",
                title = "PA Seller's Property Disclosure OCR Red-Flag Scanner",
                subtitle = "Scan PA Seller Disclosure pages on-device for oil tanks, seepage, knob-and-tube & stucco",
                icon = Icons.Outlined.Gavel,
                badgeText = state.paSellerDisclosureOcrReport.riskBadgeLabel,
                badgeColor = when (state.paSellerDisclosureOcrReport.riskGrade) {
                    "HIGH_RISK_INSPECT" -> CoralWarn
                    "MODERATE_FOLLOWUP" -> AmberWarn
                    else -> Emerald500
                },
            ),

            // GROUP 2: Credit, Debt-to-DTI, Rates, Points & Lender Quotes
            ToolDirectoryEntry(
                key = "PAYSTUB_W2_OCR_VERIFIER",
                category = "2. Credit, Debt-to-DTI, Rates & Lender Quotes",
                title = "Paystub & W-2 Camera OCR Qualifying-Income Verifier",
                subtitle = "Separate base salary/hourly pay from 24-mo overtime/bonus per Fannie/Freddie rules",
                icon = Icons.Outlined.ReceiptLong,
                badgeText = if (state.paystubW2IncomeReport.hasScannedText) "Verified" else "ML Kit",
            ),
            ToolDirectoryEntry(
                key = "THREE_WAY_DEBT_DTI",
                category = "2. Credit, Debt-to-DTI, Rates & Lender Quotes",
                title = "3-Way Debt & Max-DTI Buying-Power Engine",
                subtitle = "Avalanche vs. Snowball vs. highest monthly-payment-per-dollar mortgage booster",
                icon = Icons.Outlined.TrendingUp,
                badgeText = if (state.debtEliminationShowdownReport.hasActiveDebts) {
                    "+${MoneyFormat.maskableWhole(state.debtEliminationShowdownReport.fullDebtFreeBuyingPowerBoostDollars, privacyBlur)}"
                } else "Debt-Free",
            ),
            ToolDirectoryEntry(
                key = "BALANCE_TRANSFER_BREAK_EVEN_V55",
                category = "2. Credit, Debt-to-DTI, Rates & Lender Quotes",
                title = "0%-APR Balance-Transfer vs. Keep-Card Break-Even",
                subtitle = "Compare 3%–5% transfer fees & 12–21m 0% promos against current APRs + mortgage inquiry guardrail",
                icon = Icons.Outlined.CreditCard,
                badgeText = if (state.wave2DebtKillMastery.balanceTransferReport.totalPotentialNetSavingsDollars > 0.0) {
                    "Save ${MoneyFormat.maskableWhole(state.wave2DebtKillMastery.balanceTransferReport.totalPotentialNetSavingsDollars, privacyBlur)}"
                } else "0% Calc",
            ),
            ToolDirectoryEntry(
                key = "AZEO_STATEMENT_FICO",
                category = "2. Credit, Debt-to-DTI, Rates & Lender Quotes",
                title = "Credit-Card Statement-Cut (\"AZEO\") FICO Optimizer",
                subtitle = "Pay 3 days before statement closing dates to report <1% bureau utilization",
                icon = Icons.Outlined.CreditCard,
                badgeText = if (state.azeoStatementTimingReport.hasCreditCards) {
                    String.format(Locale.US, "%.1f%% Util", state.azeoStatementTimingReport.currentAggregateUtilizationPercent)
                } else null,
                badgeColor = if (state.azeoStatementTimingReport.urgentCardsWithin5DaysCount > 0) AmberWarn else Emerald500,
            ),
            ToolDirectoryEntry(
                key = "LIVE_RATE_WATCH",
                category = "2. Credit, Debt-to-DTI, Rates & Lender Quotes",
                title = "Live Mortgage Rate Watch & Target Alert",
                subtitle = "Track live Freddie Mac 30-yr/15-yr rates against your target rate",
                icon = Icons.Outlined.TrendingUp,
                badgeText = "${state.mortgageBreakdown.interestRatePercent}%",
            ),
            ToolDirectoryEntry(
                key = "POINTS_VS_DOWN_ROI",
                category = "2. Credit, Debt-to-DTI, Rates & Lender Quotes",
                title = "Discount Points vs. Down Payment vs. HYSA ROI",
                subtitle = "Compare buying points, 2-1 temporary buydowns, extra down payment & HYSA",
                icon = Icons.Outlined.AutoGraph,
            ),
            ToolDirectoryEntry(
                key = "RATE_LOCK_PLANNER",
                category = "2. Credit, Debt-to-DTI, Rates & Lender Quotes",
                title = "Rate-Lock Window (30d/45d/60d) & Float-Down",
                subtitle = "Match lock expiration to closing date and model extension fees",
                icon = Icons.Outlined.LockClock,
                badgeText = "Best ${state.rateLockPlannerReport.recommendedWindowDays}d",
            ),
            ToolDirectoryEntry(
                key = "LOAN_ESTIMATE",
                category = "2. Credit, Debt-to-DTI, Rates & Lender Quotes",
                title = "Loan Estimate OCR Scanner & Quote Comparator",
                subtitle = "Scan a lender Loan Estimate with camera OCR and grade lender fees",
                icon = Icons.Outlined.RequestQuote,
                badgeText = if (state.scannedLoanEstimate != null) "Scanned" else null,
            ),

            // GROUP 3: Offer Negotiation, Lease Timing & Move-In
            ToolDirectoryEntry(
                key = "ESCALATION_VS_ASSIST_V57",
                category = "3. Offer Negotiation, Lease Timing & Move-In",
                title = "Escalation-Clause Cap vs. Seller-Assist Net Simulator",
                subtitle = "Model +$2,500 escalations up to your hard ceiling alongside seller assist, seller net & PITI cap",
                icon = Icons.Outlined.TrendingUp,
                badgeText = "Max ${state.wave4PaHouseHuntEdge.escalationOfferReport.maxLtvAllowedAssistPercent.toInt()}% Assist",
                badgeColor = Emerald500,
            ),
            ToolDirectoryEntry(
                key = "FINALIST_HOME_MATRIX_V57",
                category = "3. Offer Negotiation, Lease Timing & Move-In",
                title = "Head-to-Head PA Finalist Matrix (Top 2–3 Homes)",
                subtitle = "Side-by-side Down Payment, Exact Wire, True Monthly Cost, Tour Consensus & Post-Close Runway",
                icon = Icons.Outlined.HomeWork,
                badgeText = if (state.wave4PaHouseHuntEdge.finalistMatrixReport.hasTwoOrMoreRealSavedHomes) {
                    "${state.wave4PaHouseHuntEdge.finalistMatrixReport.finalistColumns.size} Homes"
                } else "Shortlist",
                badgeColor = Emerald500,
            ),
            ToolDirectoryEntry(
                key = "ROOM_TOUR_ORGANIZER_V57",
                category = "3. Offer Negotiation, Lease Timing & Move-In",
                title = "Showing Quick-Note & Room-Tagged Photo Organizer",
                subtitle = "Tag open-house photos & notes by room (Basement, HVAC, Roof/Yard, Kitchen) offline",
                icon = Icons.Outlined.HomeWork,
                badgeText = if (state.wave4PaHouseHuntEdge.roomOrganizerReport.allNotes.isNotEmpty()) {
                    "${state.wave4PaHouseHuntEdge.roomOrganizerReport.allNotes.size} Notes"
                } else "Offline",
            ),
            ToolDirectoryEntry(
                key = "INSPECTION_BRI",
                category = "3. Offer Negotiation, Lease Timing & Move-In",
                title = "PA Inspection Repair-Credit (BRI) Builder",
                subtitle = "Price PA radon/roof/sewer findings into Day-1 seller credits within LTV caps",
                icon = Icons.Outlined.Handyman,
                badgeText = if (state.inspectionNegotiationReport.selectedCount > 0) "${state.inspectionNegotiationReport.selectedCount} Selected" else null,
                badgeColor = Brass500,
            ),
            ToolDirectoryEntry(
                key = "LEASE_VS_CLOSING",
                category = "3. Offer Negotiation, Lease Timing & Move-In",
                title = "Rent-Lease vs. Closing Skip-Month Planner",
                subtitle = "Time your closing date to capture a $0-mortgage skip month & avoid double-pay",
                icon = Icons.Outlined.EventAvailable,
                badgeText = state.leaseVsClosingReport.paymentFreeSkipMonthLabel,
            ),
            ToolDirectoryEntry(
                key = "MOVE_IN_EQUIPMENT",
                category = "3. Offer Negotiation, Lease Timing & Move-In",
                title = "Day-1 PA Move-In Gear & Utility Deposit Planner",
                subtitle = "Plan locks, lawn/snow gear & appliances only as you select items",
                icon = Icons.Outlined.HomeWork,
            ),

            // GROUP 4: Closing Table, Wire, Deadlines & Walkthrough (Wave 5)
            ToolDirectoryEntry(
                key = "TRID_CD_AUDITOR",
                category = "4. Closing Table, Wire, Deadlines & Walkthrough",
                title = "3-Day CD vs. Loan Estimate TRID Fee-Creep Auditor",
                subtitle = "Audit federal 0% & 10% closing-fee tolerance caps & mandatory lender cure credits",
                icon = Icons.Outlined.Gavel,
                badgeText = state.tridCdAuditReport.verdictBadgeLabel,
                badgeColor = when (state.tridCdAuditReport.verdictCode) {
                    "CURE_REQUIRED" -> CoralWarn
                    "MARKET_JUMP_REVIEW" -> AmberWarn
                    "TRID_COMPLIANT" -> Emerald500
                    else -> Brass500
                },
            ),
            ToolDirectoryEntry(
                key = "EXACT_CLOSING_WIRE",
                category = "4. Closing Table, Wire, Deadlines & Walkthrough",
                title = "Exact-to-the-Penny Closing Wire Calculator",
                subtitle = "Final settlement wire after EMD, PA seller assist, BRI inspection & lender credits",
                icon = Icons.Outlined.AccountBalance,
                badgeText = MoneyFormat.maskableWhole(state.exactClosingWireReport.exactFinalWireDollars, privacyBlur),
                badgeColor = if (state.exactClosingWireReport.coveredByVerifiedDiamondCash) Emerald500 else CoralWarn,
            ),
            ToolDirectoryEntry(
                key = "PA_CONTINGENCY_SHIELD",
                category = "4. Closing Table, Wire, Deadlines & Walkthrough",
                title = "PA Agreement of Sale Contingency Deadline Shield",
                subtitle = "Track hard PAR Form ASR cutoffs (EMD, Inspections, BRI, Mortgage Commitment)",
                icon = Icons.Outlined.EventAvailable,
                badgeText = when (state.paContingencyShieldReport.emdProtectionStatus) {
                    "AT_RISK" -> "At Risk!"
                    "URGENT_72H" -> "Due ≤ 72h"
                    "PROTECTED" -> "Protected"
                    else -> "${state.paContingencyShieldReport.satisfiedCount}/6"
                },
                badgeColor = when (state.paContingencyShieldReport.emdProtectionStatus) {
                    "AT_RISK" -> CoralWarn
                    "URGENT_72H" -> AmberWarn
                    "PROTECTED" -> Emerald500
                    else -> Brass500
                },
            ),
            ToolDirectoryEntry(
                key = "HO3_INSURANCE_COMPARATOR",
                category = "4. Closing Table, Wire, Deadlines & Walkthrough",
                title = "PA Homeowners Insurance & Deductible Comparator",
                subtitle = "Compare HO-3 quotes, 14-mo closing escrow cash, RCV roof & sump-backup riders",
                icon = Icons.Outlined.Shield,
                badgeText = if (state.ho3InsuranceComparatorReport.evaluatedQuotes.isNotEmpty()) {
                    "${state.ho3InsuranceComparatorReport.evaluatedQuotes.size} Quotes"
                } else null,
            ),
            ToolDirectoryEntry(
                key = "FINAL_WALKTHROUGH_PUNCHLIST",
                category = "4. Closing Table, Wire, Deadlines & Walkthrough",
                title = "24-Hour Final Walkthrough Punch-List & Holdback Report",
                subtitle = "Verify BRI repairs, HVAC/plumbing, appliances & flag escrow holdback items",
                icon = Icons.Outlined.FactCheck,
                badgeText = if (state.finalWalkthroughReport.flaggedIssueCount > 0) {
                    "${state.finalWalkthroughReport.flaggedIssueCount} Flagged"
                } else {
                    "${state.finalWalkthroughReport.verifiedCount}/${state.finalWalkthroughReport.totalCount}"
                },
                badgeColor = if (state.finalWalkthroughReport.flaggedIssueCount > 0) CoralWarn else Emerald500,
            ),
            ToolDirectoryEntry(
                key = "PA_UTILITY_AND_TANK",
                category = "4. Closing Table, Wire, Deadlines & Walkthrough",
                title = "PA Utility Cutover & Oil/Propane Tank Proration",
                subtitle = "Calculate PA settlement fuel-tank reimbursement & track 6 utility transfers",
                icon = Icons.Outlined.LocalFireDepartment,
                badgeText = "${state.paMovingUtilityAndTankReport.completedUtilitiesCount}/${state.paMovingUtilityAndTankReport.totalUtilitiesCount} Set",
            ),

            // GROUP 5: Savings Speed, Liquidity Tiers, Life After Keys & Refi
            ToolDirectoryEntry(
                key = "HOME_LIQUIDITY_TIERING",
                category = "5. Savings Speed, Liquidity, Life After Keys & Refi",
                title = "Home-Fund Liquidity & Share-Certificate Tiering",
                subtitle = "Split Diamond house cash between instant EMD liquidity & promo certificates",
                icon = Icons.Outlined.AccountBalance,
                badgeText = String.format(Locale.US, "%.2f%% APY", state.homeFundLiquidityTierReport.blendedVaultApyPercent),
            ),
            ToolDirectoryEntry(
                key = "SAVE_FASTER_SIMULATOR",
                category = "5. Savings Speed, Liquidity, Life After Keys & Refi",
                title = "Save-Faster Spending Cutback Simulator",
                subtitle = "Test flexible category trims & HYSA yield to move your keys date earlier",
                icon = Icons.Outlined.Savings,
            ),
            ToolDirectoryEntry(
                key = "AFTER_KEYS_BUDGET",
                category = "5. Savings Speed, Liquidity, Life After Keys & Refi",
                title = "Life After Keys Homeowner Budget & Stress Test",
                subtitle = "See post-closing monthly cushion from your real verified spending",
                icon = Icons.Outlined.AccountBalanceWallet,
            ),
            ToolDirectoryEntry(
                key = "PMI_BIWEEKLY_REFI",
                category = "5. Savings Speed, Liquidity, Life After Keys & Refi",
                title = "PMI Drop-Off, Bi-Weekly Payoff & Future Refi",
                subtitle = "Exact 78% LTV PMI cancellation date, bi-weekly interest saved & refi break-even",
                icon = Icons.Outlined.AccountBalance,
                badgeText = "${state.refinanceBreakEvenReport.breakEvenMonths}m Refi",
            ),

            // GROUP 6: Post-Closing Homeowner Command Center (Wave 7 v5.0.0 Major Milestone)
            ToolDirectoryEntry(
                key = "HOMEOWNER_GRADUATION_SWITCH",
                category = "6. Post-Closing Homeowner Command Center (v5.0)",
                title = "1-Tap \"We Got the Keys!\" Homeowner Mode Switch",
                subtitle = "Graduate into Homeowner Mode & configure your actual closed PA loan terms",
                icon = Icons.Outlined.HomeWork,
                badgeText = if (state.homeownerGraduationReport.isHomeownerModeActive) "Active" else "Ready",
                badgeColor = if (state.homeownerGraduationReport.isHomeownerModeActive) Emerald500 else Brass500,
            ),
            ToolDirectoryEntry(
                key = "HOMEOWNER_LIVE_PRINCIPAL_PMI",
                category = "6. Post-Closing Homeowner Command Center (v5.0)",
                title = "Live Mortgage Principal, Extra-Pay Ledger & PMI Countdown",
                subtitle = "Track live remaining principal, extra curtailments & exact 80%/78% PMI drop dates",
                icon = Icons.Outlined.AccountBalance,
                badgeText = String.format(Locale.US, "%.1f%% Equity", state.liveMortgageEquityReport.currentHomeEquityPercent),
            ),
            ToolDirectoryEntry(
                key = "HOMEOWNER_ESCROW_RADAR",
                category = "6. Post-Closing Homeowner Command Center (v5.0)",
                title = "Annual Escrow Shortage / Surplus Early-Warning Tracker",
                subtitle = "Compare actual PA tax & HO-3 renewals against RESPA escrow collections early",
                icon = Icons.Outlined.Shield,
                badgeText = state.escrowShortageReport.verdictLabel,
                badgeColor = when (state.escrowShortageReport.verdictCode) {
                    "SHORTAGE_WARNING" -> CoralWarn
                    "SURPLUS_REFUND" -> Emerald500
                    else -> Brass500
                },
            ),
            ToolDirectoryEntry(
                key = "HOMEOWNER_SYSTEMS_CAPEX",
                category = "6. Post-Closing Homeowner Command Center (v5.0)",
                title = "Home Systems Lifespan & 1% Maintenance CapEx Vault",
                subtitle = "Track Roof, HVAC, Water Heater & Appliance lifespans against 1% CapEx reserves",
                icon = Icons.Outlined.Handyman,
                badgeText = if (state.homeSystemsCapExReport.urgentSystemsWithin3YearsCount > 0) {
                    "${state.homeSystemsCapExReport.urgentSystemsWithin3YearsCount} Due ≤3y"
                } else "1% Rule",
                badgeColor = if (state.homeSystemsCapExReport.urgentSystemsWithin3YearsCount > 0) AmberWarn else Emerald500,
            ),
            ToolDirectoryEntry(
                key = "HOMEOWNER_BASIS_WARRANTY",
                category = "6. Post-Closing Homeowner Command Center (v5.0)",
                title = "IRS Sec. 121 Cost-Basis & Warranty Receipt Vault",
                subtitle = "Log upgrades for warranty alerts & IRS Section 121 capital-gains cost basis",
                icon = Icons.Outlined.ReceiptLong,
                badgeText = if (state.capitalImprovementsReport.records.isNotEmpty()) {
                    "${state.capitalImprovementsReport.records.size} Logged"
                } else null,
            ),
            ToolDirectoryEntry(
                key = "HOMEOWNER_TAX_SHIELD_1098",
                category = "6. Post-Closing Homeowner Command Center (v5.0)",
                title = "Form 1098 Interest + PA SALT vs. Standard Deduction",
                subtitle = "Calculate real itemized homeowner tax savings vs. Standard Deduction",
                icon = Icons.Outlined.RequestQuote,
                badgeText = if (state.homeownerTaxShieldReport.itemizingWins) "Itemize Wins" else "Std Wins",
            ),
            ToolDirectoryEntry(
                key = "HOMEOWNER_REFI_AUTOPILOT",
                category = "6. Post-Closing Homeowner Command Center (v5.0)",
                title = "Closed-Loan Refinance Autopilot Watch",
                subtitle = "Monitor live Freddie Mac rates vs. your closed loan for 24-mo net savings",
                icon = Icons.Outlined.TrendingUp,
                badgeText = if (state.closedLoanRefiAutopilotReport.triggersAutopilotAlert) "Green Light!" else "Watching",
                badgeColor = if (state.closedLoanRefiAutopilotReport.triggersAutopilotAlert) Emerald500 else Brass500,
            ),

            // GROUP 7: Partner Alignment, Tour Scorecards, Gifts & Victory Cards (Wave 8 v5.1.0)
            ToolDirectoryEntry(
                key = "EQUITABLE_HOUSEHOLD_SPLIT",
                category = "7. Partner Alignment, Tour Scorecards & Sharing (v5.1)",
                title = "Equitable Household Split (50/50 vs. Net-Income Proportional)",
                subtitle = "Model fair PITI & utility splits while keeping Diamond-Only vault totals isolated",
                icon = Icons.Outlined.AccountBalanceWallet,
                badgeText = state.equitableHouseholdSplitReport.selectedModeKey.replace("_", "/"),
            ),
            ToolDirectoryEntry(
                key = "DUAL_BUYER_TOUR_SCORECARD",
                category = "7. Partner Alignment, Tour Scorecards & Sharing (v5.1)",
                title = "Dual-Buyer House-Tour Scorecard & Deal-Breaker Radar",
                subtitle = "Rate each PA home 1–5★ independently across 5 categories to find mutual winners",
                icon = Icons.Outlined.Stars,
                badgeText = if (state.dualBuyerTourScorecardReport.ratedCount > 0) {
                    "${state.dualBuyerTourScorecardReport.ratedCount} Rated"
                } else null,
            ),
            ToolDirectoryEntry(
                key = "FAMILY_GIFT_TRACKER",
                category = "7. Partner Alignment, Tour Scorecards & Sharing (v5.1)",
                title = "Family Gift & Underwriter Paper-Trail Tracker",
                subtitle = "Track gift letters, wire receipts & Conventional vs. FHA donor statement rules",
                icon = Icons.Outlined.FactCheck,
                badgeText = if (state.familyGiftReport.rows.isNotEmpty()) {
                    "${state.familyGiftReport.rows.size} Gift(s)"
                } else null,
            ),
            ToolDirectoryEntry(
                key = "ENCRYPTED_SHORTLIST_SHARE",
                category = "7. Partner Alignment, Tour Scorecards & Sharing (v5.1)",
                title = "AES-256 Encrypted .homekey Shortlist & Snapshot Share",
                subtitle = "Share password-encrypted Saved Homes & Tour Scorecards via Quick Share or Drive",
                icon = Icons.Outlined.Shield,
                badgeText = "AES-256",
            ),
            ToolDirectoryEntry(
                key = "PRIVACY_SAFE_MILESTONES",
                category = "7. Partner Alignment, Tour Scorecards & Sharing (v5.1)",
                title = "Privacy-Safe Milestone Victory Cards (% Only)",
                subtitle = "Share 25%, 50%, 75% & EMD milestones with $0 dollar balances exposed",
                icon = Icons.Outlined.Stars,
                badgeText = "${state.privacySafeMilestoneReport.overallProgressPercent}%",
            ),
            // GROUP 8: Realtor/LO .zip Packet, 7-Day Undo Vault & Pixel Ecosystem (Wave 10 v5.3.0)
            ToolDirectoryEntry(
                key = "PIXEL_ECOSYSTEM_V53",
                category = "8. Realtor/LO .zip Dossier, Undo Vault & Pixel Ecosystem (v5.3)",
                title = "1-Tap Realtor & Loan-Officer 5-File .zip Dossier + Undo Vault",
                subtitle = "Share complete Pre-Approval, 60-Day LOE, PA Closing Wire & 3-Account Plan .zip + 7-day Undo Restore",
                icon = Icons.Outlined.Shield,
                badgeText = "5-File .zip",
            ),
        )
    }

    val selectedEntry = entries.firstOrNull { it.key == activeToolKey }
    if (selectedEntry != null) {
        BackHandler { activeToolKey = null }
        if (selectedEntry.key == "SAVE_FASTER_SIMULATOR") {
            Column(modifier = Modifier.fillMaxSize()) {
                SingleToolTopHeader(
                    hubLabel = hubShortLabel,
                    toolTitle = selectedEntry.title,
                    onBack = { activeToolKey = null },
                )
                SimulatorScreen(state = state, viewModel = viewModel)
            }
            return
        }

        SingleToolDetailScaffold(
            hubLabel = hubShortLabel,
            toolTitle = selectedEntry.title,
            toolSubtitle = selectedEntry.subtitle,
            onBack = { activeToolKey = null },
        ) {
            when (selectedEntry.key) {
                "PA_HOMEOWNER_OPS_SUITE_V62" -> com.geist.homekey.ui.components.Wave7PaHomeownerOpsSuiteCard(
                    state = state,
                    viewModel = viewModel,
                )
                "PA_SEASONAL_MAINT_V62" -> com.geist.homekey.ui.components.PaSeasonalMaintenanceChecklistCard(
                    state = state,
                    viewModel = viewModel,
                )
                "PA_UTILITY_LEAK_DETECTOR_V62" -> com.geist.homekey.ui.components.UtilityWeatherAndLeakDetectorCard(
                    state = state,
                )
                "PA_CONTRACTOR_HICPA_V62" -> com.geist.homekey.ui.components.PaContractorBidComparatorCard(
                    state = state,
                    viewModel = viewModel,
                )
                "PA_ENERGY_25C_ROI_V62" -> com.geist.homekey.ui.components.PaEnergy25cAndAct129RoiCard(
                    state = state,
                    viewModel = viewModel,
                )
                "HO3_INVENTORY_VAULT_V62" -> com.geist.homekey.ui.components.HomeInventoryHo3VaultCard(
                    state = state,
                    viewModel = viewModel,
                )
                "PA_ANNUAL_TAX_APPEAL_V62" -> com.geist.homekey.ui.components.PaAnnualTaxAppealCheckupCard(
                    state = state,
                    viewModel = viewModel,
                )
                "PIXEL_ECOSYSTEM_V53" -> com.geist.homekey.ui.components.PixelEcosystemMasteryV53Card(
                    state = state,
                    viewModel = viewModel,
                )
                "PA_HOUSE_HUNT_EDGE_V57" -> com.geist.homekey.ui.components.Wave4PaHouseHuntEdgeSuiteCard(
                    state = state,
                    viewModel = viewModel,
                )
                "PA_AGE_RISK_RESERVE_V57" -> com.geist.homekey.ui.components.PaAgeBasedRiskReserveCard(
                    state = state,
                    viewModel = viewModel,
                )
                "PA_MUNICIPAL_UO_V57" -> com.geist.homekey.ui.components.PaMunicipalUoResaleChecklistCard(
                    state = state,
                    viewModel = viewModel,
                )
                "ESCALATION_VS_ASSIST_V57" -> com.geist.homekey.ui.components.EscalationVsSellerAssistOfferCard(
                    state = state,
                    viewModel = viewModel,
                )
                "FINALIST_HOME_MATRIX_V57" -> com.geist.homekey.ui.components.HeadToHeadFinalistMatrixCard(
                    state = state,
                    viewModel = viewModel,
                )
                "PA_SOLAR_EVALUATOR_V57" -> com.geist.homekey.ui.components.PaSolarListingEvaluatorCard(
                    state = state,
                    viewModel = viewModel,
                )
                "ROOM_TOUR_ORGANIZER_V57" -> com.geist.homekey.ui.components.ShowingRoomTaggedPhotoOrganizerCard(
                    state = state,
                    viewModel = viewModel,
                )
                "PA_CLR_SCHOOL_TAX" -> PaClrSchoolTaxAppealCard(state = state, viewModel = viewModel)
                "PA_LOCATION_STUDIO" -> PaLocationIntelligenceStudioCard(state = state, viewModel = viewModel)
                "PA_PHFA_HOMESTEAD" -> {
                    PaHomebuyerAssistanceAndTaxCard(state = state, viewModel = viewModel)
                    PaHomesteadAndEscrowGuardCard(state = state, viewModel = viewModel)
                }
                "PA_SELLER_DISCLOSURE_OCR" -> com.geist.homekey.ui.components.PaSellerDisclosureOcrRedFlagCard(
                    state = state,
                    viewModel = viewModel,
                )
                "PAYSTUB_W2_OCR_VERIFIER" -> com.geist.homekey.ui.components.PaystubW2OcrIncomeVerifierCard(
                    state = state,
                    viewModel = viewModel,
                )
                "THREE_WAY_DEBT_DTI" -> ThreeStrategyDebtShowdownCard(state = state, viewModel = viewModel)
                "BALANCE_TRANSFER_BREAK_EVEN_V55" -> {
                    com.geist.homekey.ui.components.BalanceTransferBreakEvenCard(state = state, viewModel = viewModel)
                    com.geist.homekey.ui.components.PerDiemInterestBurnAndMicroPayCard(state = state, viewModel = viewModel)
                }
                "AZEO_STATEMENT_FICO" -> AzeoStatementTimingCard(state = state, viewModel = viewModel)
                "LIVE_RATE_WATCH" -> TargetMortgageRateWatchCard(state = state, viewModel = viewModel)
                "POINTS_VS_DOWN_ROI" -> {
                    PointsVsDownVsHysaRoiCard(state = state, viewModel = viewModel)
                    PaClosingAndBuydownCard(state = state)
                }
                "RATE_LOCK_PLANNER" -> RateLockAndFloatDownPlannerCard(state = state, viewModel = viewModel)
                "LOAN_ESTIMATE" -> LoanEstimateComparatorCard(
                    state = state,
                    onOpenScanner = onOpenLoanEstimateScanner,
                )
                "INSPECTION_BRI" -> InspectionNegotiationBuilderCard(state = state, viewModel = viewModel)
                "LEASE_VS_CLOSING" -> LeaseVsClosingTimingPlannerCard(state = state, viewModel = viewModel)
                "MOVE_IN_EQUIPMENT" -> DayOneMoveInEquipmentPlannerCard(state = state, viewModel = viewModel)
                "TRID_CD_AUDITOR" -> TridCdVsLeAuditorCard(state = state, viewModel = viewModel)
                "EXACT_CLOSING_WIRE" -> ExactClosingWireCalculatorCard(state = state, viewModel = viewModel)
                "PA_CONTINGENCY_SHIELD" -> PaContingencyDeadlineShieldCard(state = state, viewModel = viewModel)
                "HO3_INSURANCE_COMPARATOR" -> HomeownersInsuranceComparatorCard(state = state, viewModel = viewModel)
                "FINAL_WALKTHROUGH_PUNCHLIST" -> FinalWalkthroughPunchListCard(state = state, viewModel = viewModel)
                "PA_UTILITY_AND_TANK" -> PaMovingUtilityAndTankCard(state = state, viewModel = viewModel)
                "HOME_LIQUIDITY_TIERING" -> HomeFundLiquidityTierCard(state = state, viewModel = viewModel)
                "AFTER_KEYS_BUDGET" -> {
                    AfterKeysHomeownerBudgetCard(state = state)
                    NeverHousePoorStressTestAndCoBuyerCard(state = state, viewModel = viewModel)
                }
                "PMI_BIWEEKLY_REFI" -> {
                    RefinanceBreakEvenCard(state = state, viewModel = viewModel)
                    PmiDropOffAndCreditOptimizerCard(state = state, viewModel = viewModel)
                    BiWeeklyAndAmortizationCurveCard(state = state)
                }
                "HOMEOWNER_GRADUATION_SWITCH" -> com.geist.homekey.ui.components.HomeownerGraduationSwitchCard(
                    state = state,
                    viewModel = viewModel,
                )
                "HOMEOWNER_LIVE_PRINCIPAL_PMI" -> com.geist.homekey.ui.components.LiveMortgageEquityAndPmiCard(
                    state = state,
                    viewModel = viewModel,
                )
                "HOMEOWNER_ESCROW_RADAR" -> com.geist.homekey.ui.components.EscrowShortageSurplusCard(
                    state = state,
                    viewModel = viewModel,
                )
                "HOMEOWNER_SYSTEMS_CAPEX" -> com.geist.homekey.ui.components.HomeSystemsCapExVaultCard(
                    state = state,
                    viewModel = viewModel,
                )
                "HOMEOWNER_BASIS_WARRANTY" -> com.geist.homekey.ui.components.CapitalImprovementAndWarrantyVaultCard(
                    state = state,
                    viewModel = viewModel,
                )
                "HOMEOWNER_TAX_SHIELD_1098" -> com.geist.homekey.ui.components.HomeownerItemizedTaxShieldCard(
                    state = state,
                    viewModel = viewModel,
                )
                "HOMEOWNER_REFI_AUTOPILOT" -> com.geist.homekey.ui.components.ClosedLoanRefiAutopilotCard(
                    state = state,
                    viewModel = viewModel,
                )
                "EQUITABLE_HOUSEHOLD_SPLIT" -> com.geist.homekey.ui.components.EquitableHouseholdSplitCard(
                    state = state,
                    viewModel = viewModel,
                )
                "DUAL_BUYER_TOUR_SCORECARD" -> com.geist.homekey.ui.components.DualBuyerHouseTourScorecardCard(
                    state = state,
                    viewModel = viewModel,
                )
                "FAMILY_GIFT_TRACKER" -> com.geist.homekey.ui.components.FamilyGiftDocumentationCard(
                    state = state,
                    viewModel = viewModel,
                )
                "ENCRYPTED_SHORTLIST_SHARE" -> com.geist.homekey.ui.components.EncryptedVaultAndShortlistShareCard(
                    state = state,
                    viewModel = viewModel,
                )
                "PRIVACY_SAFE_MILESTONES" -> com.geist.homekey.ui.components.PrivacySafeMilestoneVictoryCard(
                    state = state,
                )
            }
        }
        return
    }

    CategorizedToolDirectoryList(
        headerTitle = if (state.activeWorkspaceMode == com.geist.homekey.ui.WorkspaceMode.HOMEOWNER) {
            "PA Homeowner & Mortgage Calculators"
        } else {
            "PA Homebuyer & Homeowner Calculators"
        },
        headerSubtitle = "Organized by stage — tap any calculator to open a focused view with zero clutter.",
        searchPlaceholder = "Search calculators (e.g. paystub OCR, seller disclosure, tour score, homeowner)…",
        searchQuery = searchQuery,
        onSearchChange = { searchQuery = it },
        entries = entries,
        onSelectTool = { activeToolKey = it },
    )
}

// ============================================================================
// SHARED DIRECTORY & SINGLE-TOOL FOCUS SCAFFOLD
// ============================================================================

@Composable
private fun CategorizedToolDirectoryList(
    headerTitle: String,
    headerSubtitle: String,
    searchPlaceholder: String,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    entries: List<ToolDirectoryEntry>,
    onSelectTool: (String) -> Unit,
) {
    val q = searchQuery.trim().lowercase(Locale.US)
    val filtered = remember(entries, q) {
        if (q.isBlank()) entries
        else entries.filter {
            it.title.lowercase(Locale.US).contains(q) ||
                it.subtitle.lowercase(Locale.US).contains(q) ||
                it.category.lowercase(Locale.US).contains(q)
        }
    }
    val grouped = remember(filtered) {
        filtered.groupBy { it.category }
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = headerTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                )
                Text(
                    text = headerSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(2.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text(searchPlaceholder) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        grouped.forEach { (categoryName, list) ->
            item(key = "hdr_$categoryName") {
                Text(
                    text = categoryName.uppercase(Locale.US),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Emerald500,
                    modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
                )
            }

            list.forEach { tool ->
                item(key = "tool_${tool.key}") {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { onSelectTool(tool.key) },
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 13.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f),
                            ) {
                                Surface(
                                    color = Emerald500.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Icon(
                                        imageVector = tool.icon,
                                        contentDescription = null,
                                        tint = Emerald500,
                                        modifier = Modifier
                                            .padding(9.dp)
                                            .size(20.dp),
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tool.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = tool.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (!tool.badgeText.isNullOrBlank()) {
                                    Surface(
                                        color = tool.badgeColor.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(999.dp),
                                    ) {
                                        Text(
                                            text = tool.badgeText,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = tool.badgeColor,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        )
                                    }
                                    Spacer(Modifier.width(4.dp))
                                }
                                Icon(
                                    imageVector = Icons.Outlined.ChevronRight,
                                    contentDescription = "Open",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(84.dp)) }
    }
}

@Composable
private fun SingleToolTopHeader(
    hubLabel: String,
    toolTitle: String,
    onBack: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        FilledTonalButton(
            onClick = onBack,
            shape = CircleShape,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.ChevronLeft,
                contentDescription = "Back",
                modifier = Modifier.size(17.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text("All $hubLabel", fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = toolTitle,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SingleToolDetailScaffold(
    hubLabel: String,
    toolTitle: String,
    toolSubtitle: String,
    onBack: () -> Unit,
    content: @Composable () -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FilledTonalButton(
                    onClick = onBack,
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ChevronLeft,
                        contentDescription = "Back",
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Back to $hubLabel", fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = toolTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                )
                Text(
                    text = toolSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                content()
            }
        }
        item { Spacer(Modifier.height(84.dp)) }
    }
}

@Composable
private fun AutoBuildBudgetQuickCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val report = state.whereIStand
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.AutoFixHigh, contentDescription = null, tint = Emerald500, modifier = Modifier.size(21.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Auto-Build Budget From Real History",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Based on ${state.allTransactionsCount} verified transactions: ${MoneyFormat.wholeDollars(report.avgMonthlyIncome)}/mo in vs. ${MoneyFormat.wholeDollars(report.avgMonthlySpending)}/mo spent.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = {
                    viewModel.applyAutoGeneratedBudgetPlan()
                    viewModel.selectTab(AppTab.BUDGET)
                },
                colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Auto-Build & Apply My Budget Now", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun GoogleQuickBridgeCard(
    state: HomeKeyUiState,
    onOpenGoogleHub: (String) -> Unit,
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = "Gmail Receipt Sync & Read-Only Calendar",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "${state.googleAccounts.size} Google account(s) linked · ${state.googleHubState.calendarEvents.size} upcoming calendar item(s)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                FilledTonalButton(onClick = { onOpenGoogleHub("accounts") }, modifier = Modifier.weight(1f)) {
                    Text("Gmail Accounts")
                }
                FilledTonalButton(onClick = { onOpenGoogleHub("calendar") }, modifier = Modifier.weight(1f)) {
                    Text("View Calendar")
                }
            }
        }
    }
}
