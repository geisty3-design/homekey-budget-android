package com.geist.homekey.ui

import android.accounts.Account
import android.accounts.AccountManager
import android.accounts.OperationCanceledException
import android.app.Activity
import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.geist.homekey.BuildConfig
import com.geist.homekey.data.AppSettingEntity
import com.geist.homekey.data.BudgetCategoryEntity
import com.geist.homekey.data.BudgetTransactionEntity
import com.geist.homekey.data.FinancialAccountEntity
import com.geist.homekey.data.GoogleSyncAccountEntity
import com.geist.homekey.data.HomeKeyDatabase
import com.geist.homekey.data.HouseDepositEntity
import com.geist.homekey.data.HouseGoalEntity
import com.geist.homekey.data.RecurringBillEntity
import com.geist.homekey.data.SavedPropertyEntity
import com.geist.homekey.data.SeedData
import com.geist.homekey.domain.BankStatementParser
import com.geist.homekey.domain.BillCalendarAndPriceHikeReport
import com.geist.homekey.domain.CashToCloseBreakdown
import com.geist.homekey.domain.CutbackSimulationResult
import com.geist.homekey.domain.DiamondVaultScopeSummary
import com.geist.homekey.domain.FicoAndUnderwritingReport
import com.geist.homekey.domain.HomeBuyerPowerTools
import com.geist.homekey.domain.HomeSavingsCalculator
import com.geist.homekey.domain.MonthlyBudgetSummary
import com.geist.homekey.domain.MortgageBreakdown
import com.geist.homekey.domain.ParsedSharedListingDraft
import com.geist.homekey.domain.PaycheckSplitAndRolloverPlan
import com.geist.homekey.domain.PostClosingStressTestReport
import com.geist.homekey.domain.PropertyAffordabilityEvaluation
import com.geist.homekey.domain.SavingsTimelineProjection
import com.geist.homekey.domain.WhereIStandAnalyzer
import com.geist.homekey.domain.WhereIStandReport
import com.geist.homekey.network.AppUpdater
import com.geist.homekey.network.CloudSyncManager
import com.geist.homekey.network.FinancialGmailItem
import com.geist.homekey.network.GoogleWorkspaceBridge
import com.geist.homekey.network.HomeKeyCalendarEvent
import com.geist.homekey.network.LiveBankConnectorClient
import com.geist.homekey.network.LiveMortgageRateClient
import com.geist.homekey.network.LiveMortgageRates
import com.geist.homekey.network.PixelCalendarInfo
import com.geist.homekey.network.PlaidLinkTokenSession
import com.geist.homekey.network.PlaidLinkedItem
import com.geist.homekey.network.PlaidSyncBatchResult
import com.geist.homekey.network.ReleaseUpdateInfo
import com.geist.homekey.network.ScheduledCalendarPayload
import com.geist.homekey.network.VaultSerializer
import com.geist.homekey.widget.HomeKeyWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

enum class WorkspaceMode {
    DAILY_MONEY,
    HOMEBUYER,
    HOMEOWNER,
    WEALTH,
}

enum class AppTab {
    // Daily Money Mode
    STANDINGS,
    CHECKBOOK,
    BUDGET,
    MONEY_TOOLS,

    // Homebuyer Mode (Chronological Stages 1 -> 4 + Buyer Tools)
    HOME_FUND,
    PRE_APPROVAL,
    HOUSE_HUNT,
    MORTGAGE,
    BUYER_TOOLS,

    // Post-Closing Homeowner Mode (Wave 7 v5.0.0 Major Milestone)
    HOMEOWNER_EQUITY,
    HOMEOWNER_ESCROW_TAX,
    HOMEOWNER_CAPEX_VAULT,
    HOMEOWNER_TOOLS,

    // Wealth & Freedom Mode (Wave 5 v6.0.0 Major Upgrade #1)
    WEALTH_OVERVIEW,
    WEALTH_WATERFALL,
    WEALTH_TIMELINE,
    WEALTH_TOOLS,

    // Direct Simulator Route
    SIMULATOR;

    fun belongsToMode(): WorkspaceMode = when (this) {
        STANDINGS, CHECKBOOK, BUDGET, MONEY_TOOLS -> WorkspaceMode.DAILY_MONEY
        HOME_FUND, PRE_APPROVAL, HOUSE_HUNT, MORTGAGE, BUYER_TOOLS, SIMULATOR -> WorkspaceMode.HOMEBUYER
        HOMEOWNER_EQUITY, HOMEOWNER_ESCROW_TAX, HOMEOWNER_CAPEX_VAULT, HOMEOWNER_TOOLS -> WorkspaceMode.HOMEOWNER
        WEALTH_OVERVIEW, WEALTH_WATERFALL, WEALTH_TIMELINE, WEALTH_TOOLS -> WorkspaceMode.WEALTH
    }
}

data class SimulatorControlsState(
    val cutbackPercents: Map<String, Int> = mapOf(
        "cat_dining" to 30,
        "cat_shopping" to 25,
        "cat_subscriptions" to 35,
        "cat_fun" to 20,
    ),
    val extraMonthlyIncome: Double = 0.0,
    val oneTimeWindfall: Double = 0.0,
)

data class MortgagePlaygroundState(
    val overrideHomePrice: Double? = null,
    val overrideDownPercent: Double? = null,
    val overrideInterestRate: Double? = null,
    val overrideTermYears: Int? = null,
    val overrideHoaMonthly: Double? = null,
)

data class CloudAndUpdateUiState(
    val isSyncing: Boolean = false,
    val isBankSyncing: Boolean = false,
    val statusBanner: String = "",
    val activePlaidLinkSession: PlaidLinkTokenSession? = null,
    val liveRates: LiveMortgageRates? = null,
    val fetchingRates: Boolean = false,
    val updateChecking: Boolean = false,
    val updateStatusMessage: String = "",
    val updateDownloadProgress: Int? = null,
    val pendingInstallApkPath: String = "",
    val latestRelease: ReleaseUpdateInfo? = null,
)

data class GoogleWorkspaceUiState(
    val isSyncing: Boolean = false,
    val statusMessage: String = "",
    val hasCalendarReadPerm: Boolean = false,
    val hasCalendarWritePerm: Boolean = false,
    val deviceGoogleEmails: List<String> = emptyList(),
    val pixelCalendars: List<PixelCalendarInfo> = emptyList(),
    val calendarEvents: List<HomeKeyCalendarEvent> = emptyList(),
    val gmailFeed: List<FinancialGmailItem> = emptyList(),
)

data class HomeKeyUiState(
    val activeTab: AppTab = AppTab.STANDINGS,
    val quickLogRequestedType: String? = null, // EXPENSE | INCOME | HOUSE_DEPOSIT
    val selectedMonthKey: String = YearMonth.now().toString(),
    val isOnline: Boolean = false,
    val pendingOfflineSyncCount: Int = 0,
    val houseGoal: HouseGoalEntity = SeedData.defaultHouseGoal(),
    val financialAccounts: List<FinancialAccountEntity> = emptyList(),
    val savedProperties: List<SavedPropertyEntity> = emptyList(),
    val categories: List<BudgetCategoryEntity> = emptyList(),
    val monthTransactions: List<BudgetTransactionEntity> = emptyList(),
    val allTransactionsCount: Int = 0,
    val checkbookReport: com.geist.homekey.domain.CheckbookRegisterReport =
        com.geist.homekey.domain.CheckbookAndCashFlowEngine.buildRegisterReport(
            monthTransactions = emptyList(),
            allEligibleTransactions = emptyList(),
            eligibleAccounts = emptyList(),
            categories = emptyList(),
        ),
    val detectedRecurringBills: List<com.geist.homekey.domain.DetectedRecurringBillCandidate> = emptyList(),
    val recurringBills: List<RecurringBillEntity> = emptyList(),
    val houseDeposits: List<HouseDepositEntity> = emptyList(),
    val googleAccounts: List<GoogleSyncAccountEntity> = emptyList(),
    val settings: Map<String, String> = emptyMap(),
    val diamondScope: DiamondVaultScopeSummary = HomeBuyerPowerTools.evaluateDiamondScope(emptyList(), true),
    val evaluatedProperties: List<PropertyAffordabilityEvaluation> = emptyList(),
    val sharedListingDraft: ParsedSharedListingDraft? = null,
    val billCalendarReport: BillCalendarAndPriceHikeReport = HomeBuyerPowerTools.buildBillCalendarAndPriceHikes(
        selectedMonthKey = YearMonth.now().toString(),
        recurringBills = emptyList(),
        eligibleTransactions = emptyList(),
        diamondCheckingBalance = 0.0,
        plannedMonthlyHouseContribution = 1_450.0,
        remainingCashToCloseGap = 85_375.0,
    ),
    val paycheckSplitPlan: PaycheckSplitAndRolloverPlan = HomeBuyerPowerTools.computePaycheckSplitAndRollover(
        goal = SeedData.defaultHouseGoal(),
        categories = emptyList(),
        monthTransactions = emptyList(),
    ),
    val ficoAndUnderwriting: FicoAndUnderwritingReport = HomeBuyerPowerTools.computeFicoAndUnderwritingReport(
        currentFicoScore = 725,
        goal = SeedData.defaultHouseGoal(),
        eligibleAccounts = emptyList(),
        checkedKeysCsv = "",
    ),
    val postClosingStressTest: PostClosingStressTestReport = HomeBuyerPowerTools.computePostClosingStressTest(
        goal = SeedData.defaultHouseGoal(),
        mortgageBreakdown = HomeSavingsCalculator.computeMortgageAndAffordability(SeedData.defaultHouseGoal()),
        cashToClose = HomeSavingsCalculator.computeCashToClose(SeedData.defaultHouseGoal()),
        eligibleDiamondAccounts = emptyList(),
        categories = emptyList(),
        coBuyerEnabled = false,
        coBuyerMonthlyNetIncome = 0.0,
        coBuyerMonthlyDebts = 0.0,
        coBuyerMonthlyHouseContribution = 0.0,
    ),
    val whereIStand: WhereIStandReport = WhereIStandAnalyzer.analyze(
        goal = SeedData.defaultHouseGoal(),
        accounts = emptyList(),
        categories = emptyList(),
        allTransactions = emptyList(),
        existingBills = emptyList(),
    ),
    val cashToClose: CashToCloseBreakdown = HomeSavingsCalculator.computeCashToClose(SeedData.defaultHouseGoal()),
    val baselineTimeline: SavingsTimelineProjection = HomeSavingsCalculator.projectSavingsTimeline(
        currentSaved = 24_500.0,
        totalTarget = 109_875.0,
        monthlyContribution = 1_450.0,
        annualApyPercent = 4.35,
    ),
    val monthlyBudget: MonthlyBudgetSummary = HomeSavingsCalculator.computeMonthlyBudgetSummary(
        monthKey = YearMonth.now().toString(),
        goal = SeedData.defaultHouseGoal(),
        categories = emptyList(),
        monthTransactions = emptyList(),
    ),
    val simulatorControls: SimulatorControlsState = SimulatorControlsState(),
    val cutbackSimulation: CutbackSimulationResult = HomeSavingsCalculator.simulateCutbacks(
        goal = SeedData.defaultHouseGoal(),
        categories = emptyList(),
        cutbackPercentByCategoryId = emptyMap(),
    ),
    val mortgagePlayground: MortgagePlaygroundState = MortgagePlaygroundState(),
    val mortgageBreakdown: MortgageBreakdown = HomeSavingsCalculator.computeMortgageAndAffordability(SeedData.defaultHouseGoal()),
    val virtualBuckets: com.geist.homekey.domain.VirtualBucketsSummary =
        com.geist.homekey.domain.VirtualBucketsEngine.evaluateBuckets(
            totalRealDiamondCash = 0.0,
            dedicatedHouseAccountCash = 0.0,
            allocation = com.geist.homekey.domain.VirtualBucketsAllocation(),
        ),
    val coachMessages: List<com.geist.homekey.domain.CoachChatMessage> = emptyList(),
    val coachBusy: Boolean = false,
    val scannedLoanEstimate: com.geist.homekey.domain.ParsedLoanEstimateScan? = null,
    val quickScannerRequestedMode: String? = null,
    val thirtyDayForecast: com.geist.homekey.domain.ThirtyDayCashForecastReport =
        com.geist.homekey.domain.CashFlowIntelligenceV3Engine.buildThirtyDayCheckingForecast(
            eligibleAccounts = emptyList(),
            recurringBills = emptyList(),
            detectedRecurringBills = emptyList(),
            eligibleTransactions = emptyList(),
            goal = SeedData.zeroSlateHouseGoal(),
        ),
    val spendWatchdog: com.geist.homekey.domain.SpendWatchdogAndVelocityReport =
        com.geist.homekey.domain.CashFlowIntelligenceV3Engine.analyzeWatchdogAndVelocity(
            selectedMonthKey = YearMonth.now().toString(),
            allEligibleTransactions = emptyList(),
            monthlyBudgetLimitTotal = 0.0,
        ),
    val paAssistanceReport: com.geist.homekey.domain.PaHomebuyerAssistanceReport =
        com.geist.homekey.domain.HomeMasteryV3Engine.evaluatePaAssistance(
            goal = SeedData.zeroSlateHouseGoal(),
            cashToClose = HomeSavingsCalculator.computeCashToClose(SeedData.zeroSlateHouseGoal()),
            pureDiamondCashSaved = 0.0,
            coBuyerEnabled = false,
            config = com.geist.homekey.domain.PaAssistanceConfig(),
        ),
    val closingCountdownReport: com.geist.homekey.domain.ClosingCountdownAndMoveInReport =
        com.geist.homekey.domain.HomeMasteryV3Engine.evaluateClosingCountdown(""),
    val debtToDtiReport: com.geist.homekey.domain.DebtToDtiBuyingPowerReport =
        com.geist.homekey.domain.HomeMasteryV3Engine.evaluateDebtToDtiAccelerator(
            goal = SeedData.zeroSlateHouseGoal(),
            eligibleAccounts = emptyList(),
        ),
    val multiMonthWrapped: com.geist.homekey.domain.MultiMonthWrappedReport =
        com.geist.homekey.domain.HomeMasteryV3Engine.buildMultiMonthWrapped(
            allEligibleTransactions = emptyList(),
            categories = emptyList(),
        ),
    val reconciledMonthsMap: Map<String, String> = emptyMap(),
    val paydayRoutineReport: com.geist.homekey.domain.PaydayRoutineReport =
        com.geist.homekey.domain.FlagshipV31Engine.detectPaydayRoutine(
            eligibleAccounts = emptyList(),
            eligibleTransactions = emptyList(),
            recurringBills = emptyList(),
            goal = SeedData.zeroSlateHouseGoal(),
            dailySafeSpendAllowance = 0.0,
            acknowledgedPaydayTxId = "",
        ),
    val annualSinkingFundReport: com.geist.homekey.domain.AnnualSinkingFundShieldReport =
        com.geist.homekey.domain.FlagshipV31Engine.evaluateAnnualSinkingFunds(
            items = emptyList(),
            availableUnallocatedDiamondCash = 0.0,
        ),
    val pmiDropOffReport: com.geist.homekey.domain.PmiDropOffAndCreditReport =
        com.geist.homekey.domain.FlagshipV31Engine.evaluatePmiDropOffAndCreditOptimizer(
            homePrice = 425_000.0,
            downPaymentPercent = 20.0,
            annualInterestRatePercent = 6.38,
            termYears = 30,
            pmiRatePercent = 0.55,
            ficoReport = HomeBuyerPowerTools.computeFicoAndUnderwritingReport(
                currentFicoScore = 725,
                goal = SeedData.defaultHouseGoal(),
                eligibleAccounts = emptyList(),
                checkedKeysCsv = "",
            ),
        ),
    val biWeeklyAmortizationReport: com.geist.homekey.domain.BiWeeklyAndAmortizationReport =
        com.geist.homekey.domain.FlagshipV31Engine.evaluateBiWeeklyAndAmortization(
            homePrice = 425_000.0,
            downPaymentPercent = 20.0,
            annualInterestRatePercent = 6.38,
            termYears = 30,
            rate15YrBenchmarkPercent = 5.72,
        ),
    val allTimeCheckbookEntries: List<com.geist.homekey.domain.CheckbookLedgerEntry> = emptyList(),
    val coolingOffVaultSummary: com.geist.homekey.domain.CoolingOffVaultSummary =
        com.geist.homekey.domain.FlagshipV40Engine.summarizeCoolingOffVault(
            items = emptyList(),
            plannedMonthlyHouseContribution = 1_000.0,
        ),
    val afterKeysHomeownerReport: com.geist.homekey.domain.AfterKeysHomeownerBudgetReport =
        com.geist.homekey.domain.FlagshipV40Engine.evaluateRealLifeAfterKeysBudget(
            goal = SeedData.zeroSlateHouseGoal(),
            mortgageBreakdown = HomeSavingsCalculator.computeMortgageAndAffordability(SeedData.zeroSlateHouseGoal()),
            allEligibleTransactions = emptyList(),
            categories = emptyList(),
        ),
    val paCountyClosingReport: com.geist.homekey.domain.PaCountyClosingBreakdownReport =
        com.geist.homekey.domain.FlagshipV40Engine.evaluatePaCountyClosingBreakdown(
            profileKey = "MONTGOMERY_BERKS_STD",
            customBuyerTransferTaxPercent = 1.0,
            homePrice = 425_000.0,
            downPaymentPercent = 20.0,
            annualInterestRatePercent = 6.38,
            goal = SeedData.zeroSlateHouseGoal(),
            verifiedDiamondHomeCash = 0.0,
        ),
    val subscriptionCommandReport: com.geist.homekey.domain.SubscriptionCommandCenterReport =
        com.geist.homekey.domain.FlagshipV40Engine.evaluateSubscriptionCommandCenter(
            recurringBills = emptyList(),
            detectedRecurringBills = emptyList(),
            priceHikeAlerts = emptyList(),
            trimmedKeysCsv = "",
            goal = SeedData.zeroSlateHouseGoal(),
            remainingCashToCloseGap = 0.0,
        ),
    val heatMapAndBalancerReport: com.geist.homekey.domain.HeatMapAndBillBalancerReport =
        com.geist.homekey.domain.FlagshipV40Engine.evaluateHeatMapAndBillBalancer(
            thirtyDayForecast = com.geist.homekey.domain.CashFlowIntelligenceV3Engine.buildThirtyDayCheckingForecast(
                eligibleAccounts = emptyList(),
                recurringBills = emptyList(),
                detectedRecurringBills = emptyList(),
                eligibleTransactions = emptyList(),
                goal = SeedData.zeroSlateHouseGoal(),
            ),
            recurringBills = emptyList(),
            detectedRecurringBills = emptyList(),
        ),
    val underwritingSeasonedReport: com.geist.homekey.domain.UnderwritingSeasonedFundsReport =
        com.geist.homekey.domain.FlagshipV42Engine.evaluateUnderwritingSeasonedFunds(
            allEligibleTransactions = emptyList(),
            goal = SeedData.zeroSlateHouseGoal(),
            depositTagsJson = "{}",
        ),
    val paOfferAndGapReport: com.geist.homekey.domain.PaOfferAndAppraisalGapReport =
        com.geist.homekey.domain.FlagshipV42Engine.evaluatePaOfferAndAppraisalGap(
            goal = SeedData.zeroSlateHouseGoal(),
            paClosingReport = com.geist.homekey.domain.FlagshipV40Engine.evaluatePaCountyClosingBreakdown(
                profileKey = "MONTGOMERY_BERKS_STD",
                customBuyerTransferTaxPercent = 1.0,
                homePrice = 425_000.0,
                downPaymentPercent = 20.0,
                annualInterestRatePercent = 6.38,
                goal = SeedData.zeroSlateHouseGoal(),
                verifiedDiamondHomeCash = 0.0,
            ),
            verifiedDiamondTotalLiquidCash = 0.0,
            requestedSellerAssistPercent = 3.0,
            underAskDiscountPercent = 2.0,
            activeInterestRatePercent = 6.38,
        ),
    val threePaycheckAndWindfallReport: com.geist.homekey.domain.ThreePaycheckAndWindfallReport =
        com.geist.homekey.domain.FlagshipV42Engine.evaluateThreePaycheckAndWindfall(
            allEligibleTransactions = emptyList(),
            goal = SeedData.zeroSlateHouseGoal(),
            remainingCashToCloseGap = 0.0,
            windfallCandidateAmount = 1_500.0,
            homeSweepPercent = 80,
        ),
    val organizationTrendsAndCapsReport: com.geist.homekey.domain.OrganizationTrendsAndCapsReport =
        com.geist.homekey.domain.FlagshipV42Engine.evaluateOrganizationTrendsAndCaps(
            allTimeEntries = emptyList(),
            selectedMonthKey = "",
            organizationCapsJson = "{}",
        ),
    val dayOneMoveInReport: com.geist.homekey.domain.DayOneMoveInPlannerReport =
        com.geist.homekey.domain.FlagshipV42Engine.evaluateDayOneMoveInPlanner(
            selectedKeysCsv = "",
            goal = SeedData.zeroSlateHouseGoal(),
            paClosingReport = com.geist.homekey.domain.FlagshipV40Engine.evaluatePaCountyClosingBreakdown(
                profileKey = "MONTGOMERY_BERKS_STD",
                customBuyerTransferTaxPercent = 1.0,
                homePrice = 425_000.0,
                downPaymentPercent = 20.0,
                annualInterestRatePercent = 6.38,
                goal = SeedData.zeroSlateHouseGoal(),
                verifiedDiamondHomeCash = 0.0,
            ),
            verifiedDiamondTotalLiquidCash = 0.0,
        ),
    val weeklyPulseAndRateWatchReport: com.geist.homekey.domain.WeeklyPulseAndRateWatchReport =
        com.geist.homekey.domain.FlagshipV42Engine.evaluateWeeklyPulseAndTargetRateWatch(
            allEligibleTransactions = emptyList(),
            recurringBills = emptyList(),
            dailySafeSpendAllowance = 0.0,
            goal = SeedData.zeroSlateHouseGoal(),
            activeMortgage = HomeSavingsCalculator.computeMortgageAndAffordability(SeedData.zeroSlateHouseGoal()),
            targetWatchRate30Yr = 5.85,
        ),
    val requestedSectionKey: String? = null,
    val leaseVsClosingReport: com.geist.homekey.domain.LeaseVsClosingTimingReport =
        com.geist.homekey.domain.FlagshipV43Engine.evaluateLeaseVsClosingTiming(
            goal = SeedData.zeroSlateHouseGoal(),
            activeMortgage = HomeSavingsCalculator.computeMortgageAndAffordability(SeedData.zeroSlateHouseGoal()),
            leaseEndDateIso = "",
            noticeDaysRequired = 60,
            earlyBreakFeeMonths = 2.0,
            plannedCloseDateIso = "",
        ),
    val refinanceBreakEvenReport: com.geist.homekey.domain.RefinanceBreakEvenReport =
        com.geist.homekey.domain.FlagshipV43Engine.evaluateRefinanceBreakEven(
            goal = SeedData.zeroSlateHouseGoal(),
            activeMortgage = HomeSavingsCalculator.computeMortgageAndAffordability(SeedData.zeroSlateHouseGoal()),
            futureRefiRatePercent = 5.25,
            estimatedPaRefiClosingCosts = 3_800.0,
        ),
    val inspectionNegotiationReport: com.geist.homekey.domain.InspectionNegotiationReport =
        com.geist.homekey.domain.FlagshipV43Engine.evaluateInspectionNegotiationBuilder(
            selectedKeysCsv = "",
            goal = SeedData.zeroSlateHouseGoal(),
            paClosingReport = com.geist.homekey.domain.FlagshipV40Engine.evaluatePaCountyClosingBreakdown(
                profileKey = "MONTGOMERY_BERKS_STD",
                customBuyerTransferTaxPercent = 1.0,
                homePrice = 425_000.0,
                downPaymentPercent = 20.0,
                annualInterestRatePercent = 6.38,
                goal = SeedData.zeroSlateHouseGoal(),
                verifiedDiamondHomeCash = 0.0,
            ),
            existingSellerAssistDollars = 0.0,
            activeInterestRatePercent = 6.38,
        ),
    val noSpendStreakReport: com.geist.homekey.domain.NoSpendStreakReport =
        com.geist.homekey.domain.FlagshipV43Engine.evaluateNoSpendStreakAndChallenge(
            allEligibleTransactions = emptyList(),
            categories = emptyList(),
        ),
    val paHomesteadAndEscrowReport: com.geist.homekey.domain.PaHomesteadAndEscrowGuardReport =
        com.geist.homekey.domain.FlagshipV43Engine.evaluatePaHomesteadAndEscrowGuard(
            goal = SeedData.zeroSlateHouseGoal(),
            activeMortgage = HomeSavingsCalculator.computeMortgageAndAffordability(SeedData.zeroSlateHouseGoal()),
            annualHomesteadReductionDollars = 340.0,
        ),
    val pendingFloatReport: com.geist.homekey.domain.PendingFloatShieldReport =
        com.geist.homekey.domain.FlagshipV44Engine.evaluatePendingFloatShield(
            eligibleAccounts = emptyList(),
            allEligibleTransactions = emptyList(),
        ),
    val payPeriodSlicerReport: com.geist.homekey.domain.PayPeriodEnvelopeSlicerReport =
        com.geist.homekey.domain.FlagshipV44Engine.evaluatePayPeriodEnvelopeSlicer(
            monthlyBudget = HomeSavingsCalculator.computeMonthlyBudgetSummary(
                monthKey = YearMonth.now().toString(),
                goal = SeedData.zeroSlateHouseGoal(),
                categories = emptyList(),
                monthTransactions = emptyList(),
            ),
            allEligibleTransactions = emptyList(),
        ),
    val recurringBillAutoMatchReport: com.geist.homekey.domain.RecurringBillAutoMatchReport =
        com.geist.homekey.domain.FlagshipV44Engine.evaluateRecurringBillAutoMatcher(
            selectedMonthKey = YearMonth.now().toString(),
            recurringBills = emptyList(),
            monthTransactions = emptyList(),
        ),
    val smartRefundReport: com.geist.homekey.domain.SmartRefundTrackerReport =
        com.geist.homekey.domain.FlagshipV44Engine.evaluateSmartRefundTracker(
            items = emptyList(),
            allEligibleTransactions = emptyList(),
            rawMonthSpentDollars = 0.0,
        ),
    val hysaDailyInterestReport: com.geist.homekey.domain.HysaDailyInterestReport =
        com.geist.homekey.domain.FlagshipV44Engine.evaluateHysaDailyInterestMeter(
            verifiedDiamondHouseCash = 0.0,
            eligibleAccounts = emptyList(),
            houseDeposits = emptyList(),
            allEligibleTransactions = emptyList(),
            goal = SeedData.zeroSlateHouseGoal(),
        ),
    val loanProgramShowdownReport: com.geist.homekey.domain.LoanProgramShowdownReport =
        com.geist.homekey.domain.FlagshipV45Engine.evaluateLoanProgramShowdown(
            goal = SeedData.zeroSlateHouseGoal(),
            activeHomePrice = 425_000.0,
            activeDownPercent = 20.0,
            activeRatePercent = 6.38,
            activeTermYears = 30,
            paClosingCostsDollars = 14_875.0,
            verifiedDiamondHouseCash = 0.0,
        ),
    val underwritingRedFlagReport: com.geist.homekey.domain.UnderwritingRedFlagMonitorReport =
        com.geist.homekey.domain.FlagshipV45Engine.evaluateUnderwriting90DayRedFlagMonitor(
            allAccounts = emptyList(),
            allEligibleTransactions = emptyList(),
        ),
    val earnestMoneyWireReport: com.geist.homekey.domain.EarnestMoneyAndWireShieldReport =
        com.geist.homekey.domain.FlagshipV45Engine.evaluateEarnestMoneyAndWireShield(
            homePrice = 425_000.0,
            emdPercent = 1.5,
            totalCashToCloseNeeded = 109_875.0,
            eligibleAccounts = emptyList(),
            verifiedDiamondHouseCash = 0.0,
            checkedWireKeysCsv = "",
        ),
    val marginalCapitalRoiReport: com.geist.homekey.domain.MarginalCapitalRoiReport =
        com.geist.homekey.domain.FlagshipV45Engine.evaluatePointsVsDownVsHysaRoi(
            extraCapitalDollars = 5_000.0,
            homePrice = 425_000.0,
            currentDownPercent = 20.0,
            baseInterestRatePercent = 6.38,
            termYears = 30,
            hysaApyPercent = 4.35,
            pmiRatePercent = 0.55,
        ),
    val rateLockPlannerReport: com.geist.homekey.domain.RateLockPlannerReport =
        com.geist.homekey.domain.FlagshipV45Engine.evaluateRateLockAndFloatDownPlanner(
            loanPrincipal = 340_000.0,
            activeRatePercent = 6.38,
            termYears = 30,
            selectedWindowDays = 45,
            lockStartDateIso = "",
            plannedCloseDateIso = "",
        ),
    val underwritingDocTrackerReport: com.geist.homekey.domain.UnderwritingDocTrackerReport =
        com.geist.homekey.domain.FlagshipV45Engine.evaluateUnderwritingDocStalenessTracker(
            docStampsJson = "{}",
        ),
    val paClrAppealReport: com.geist.homekey.domain.PaClrSchoolTaxAppealReport =
        com.geist.homekey.domain.FlagshipV46Engine.evaluatePaClrSchoolTaxAppealRisk(
            countyKey = "MONTGOMERY",
            customClrPercent = 35.5,
            combinedMillageOverride = 44.5,
            purchasePrice = 425_000.0,
            sellerListedAnnualTax = 0.0,
            fallbackTaxRatePercent = 1.35,
        ),
    val paLocalEitReport: com.geist.homekey.domain.PaLocalEitDeltaReport =
        com.geist.homekey.domain.FlagshipV46Engine.evaluatePaLocalEitTakeHomeDelta(
            grossAnnualIncome = 0.0,
            currentLocalEitPercent = 1.0,
            targetLocalEitPercent = 1.0,
            activeMortgageRatePercent = 6.38,
        ),
    val paHeatingWaterReport: com.geist.homekey.domain.PaHeatingAndWaterCostReport =
        com.geist.homekey.domain.FlagshipV46Engine.evaluatePaHeatingAndWellSepticProfile(
            sqft = 1_950,
            heatingProfileKey = "NATURAL_GAS",
            waterSewerProfileKey = "PUBLIC_WATER_SEWER",
        ),
    val paCommuteReport: com.geist.homekey.domain.PaCommuteCostReport =
        com.geist.homekey.domain.FlagshipV46Engine.evaluatePaCommuteAndTurnpikeCalculator(
            currentRoundTripMiles = 20.0,
            targetRoundTripMiles = 24.0,
            commuteDaysPerWeek = 5,
            dailyEzPassDollars = 0.0,
            vehicleMpg = 28.0,
            allEligibleTransactions = emptyList(),
        ),
    val listingDomLeverageReport: com.geist.homekey.domain.ListingDomLeverageReport =
        com.geist.homekey.domain.FlagshipV46Engine.evaluateListingDomAndPriceCutLeverage(
            savedProperties = emptyList(),
            domMetaJson = "{}",
            fallbackHomePrice = 425_000.0,
        ),
    val unifiedTrueLocationCostReport: com.geist.homekey.domain.UnifiedTrueLocationCostReport =
        com.geist.homekey.domain.FlagshipV46Engine.evaluateUnifiedTrueMonthlyCostByAddress(
            savedProperties = emptyList(),
            goal = SeedData.zeroSlateHouseGoal(),
            activeDownPercent = 20.0,
            activeRatePercent = 6.38,
            activeTermYears = 30,
            paClrReport = com.geist.homekey.domain.FlagshipV46Engine.evaluatePaClrSchoolTaxAppealRisk(
                countyKey = "MONTGOMERY",
                customClrPercent = 35.5,
                combinedMillageOverride = 44.5,
                purchasePrice = 425_000.0,
                sellerListedAnnualTax = 0.0,
                fallbackTaxRatePercent = 1.35,
            ),
            currentLocalEitPercent = 1.0,
            defaultTargetLocalEitPercent = 1.0,
            defaultHeatingProfileKey = "NATURAL_GAS",
            defaultWaterSewerProfileKey = "PUBLIC_WATER_SEWER",
            currentRoundTripMiles = 20.0,
            defaultTargetRoundTripMiles = 24.0,
            defaultCommuteDaysPerWeek = 5,
            dailyEzPassDollars = 0.0,
            vehicleMpg = 28.0,
            domMetaJson = "{}",
        ),
    val seasonalCurveReport: com.geist.homekey.domain.SeasonalCategoryCurveReport =
        com.geist.homekey.domain.FlagshipV47Engine.evaluateSeasonalCategoryCurvePredictor(
            allEligibleTransactions = emptyList(),
            categories = emptyList(),
        ),
    val organizationMergeReport: com.geist.homekey.domain.OrganizationMergeStudioReport =
        com.geist.homekey.domain.FlagshipV47Engine.evaluateOrganizationMergeCandidates(
            allEligibleTransactions = emptyList(),
            existingRules = emptyList(),
        ),
    val annualSubGraderReport: com.geist.homekey.domain.AnnualSubAndValueGraderReport =
        com.geist.homekey.domain.FlagshipV47Engine.evaluateAnnualSubsAndCostPerUseGrader(
            allEligibleTransactions = emptyList(),
            recurringBills = emptyList(),
            usageFrequencyJson = "{}",
        ),
    val installmentRadarReport: com.geist.homekey.domain.InstallmentScheduleRadarReport =
        com.geist.homekey.domain.FlagshipV47Engine.evaluateInstallmentScheduleRadar(
            savedPlansJson = "[]",
            allEligibleTransactions = emptyList(),
            baseline30dLowestChecking = 0.0,
        ),
    val taxYear1099Report: com.geist.homekey.domain.TaxYearAnd1099IntReport =
        com.geist.homekey.domain.FlagshipV47Engine.evaluateTaxYearAnd1099IntExporter(
            selectedTaxYear = null,
            federalMarginalBracketPercent = 22.0,
            allEligibleTransactions = emptyList(),
            houseDeposits = emptyList(),
            categories = emptyList(),
        ),
    val tridCdAuditReport: com.geist.homekey.domain.TridCdVsLeAuditReport =
        com.geist.homekey.domain.FlagshipV49Engine.evaluateTridCdVsLeAuditor(
            paClosingReport = com.geist.homekey.domain.FlagshipV40Engine.evaluatePaCountyClosingBreakdown(
                profileKey = "MONTGOMERY_BERKS_STD",
                customBuyerTransferTaxPercent = 1.0,
                homePrice = 425_000.0,
                downPaymentPercent = 20.0,
                annualInterestRatePercent = 6.38,
                goal = SeedData.zeroSlateHouseGoal(),
                verifiedDiamondHomeCash = 0.0,
            ),
            scannedLoanEstimate = null,
            rawConfigJson = "{}",
        ),
    val paMovingUtilityAndTankReport: com.geist.homekey.domain.PaMovingUtilityAndTankReport =
        com.geist.homekey.domain.FlagshipV49Engine.evaluatePaMovingUtilityAndTank(
            rawTankConfigJson = "{}",
            defaultHeatingProfile = "NATURAL_GAS",
            completedUtilitiesCsv = "",
            rawUtilityNotesJson = "{}",
        ),
    val exactClosingWireReport: com.geist.homekey.domain.ExactClosingWireReport =
        com.geist.homekey.domain.FlagshipV49Engine.evaluateExactClosingWire(
            paClosingReport = com.geist.homekey.domain.FlagshipV40Engine.evaluatePaCountyClosingBreakdown(
                profileKey = "MONTGOMERY_BERKS_STD",
                customBuyerTransferTaxPercent = 1.0,
                homePrice = 425_000.0,
                downPaymentPercent = 20.0,
                annualInterestRatePercent = 6.38,
                goal = SeedData.zeroSlateHouseGoal(),
                verifiedDiamondHomeCash = 0.0,
            ),
            earnestMoneyReport = com.geist.homekey.domain.FlagshipV45Engine.evaluateEarnestMoneyAndWireShield(
                homePrice = 425_000.0,
                emdPercent = 1.5,
                totalCashToCloseNeeded = 109_875.0,
                eligibleAccounts = emptyList(),
                verifiedDiamondHouseCash = 0.0,
                checkedWireKeysCsv = "",
            ),
            paOfferReport = com.geist.homekey.domain.FlagshipV42Engine.evaluatePaOfferAndAppraisalGap(
                goal = SeedData.zeroSlateHouseGoal(),
                paClosingReport = com.geist.homekey.domain.FlagshipV40Engine.evaluatePaCountyClosingBreakdown(
                    profileKey = "MONTGOMERY_BERKS_STD",
                    customBuyerTransferTaxPercent = 1.0,
                    homePrice = 425_000.0,
                    downPaymentPercent = 20.0,
                    annualInterestRatePercent = 6.38,
                    goal = SeedData.zeroSlateHouseGoal(),
                    verifiedDiamondHomeCash = 0.0,
                ),
                verifiedDiamondTotalLiquidCash = 0.0,
                requestedSellerAssistPercent = 3.0,
                underAskDiscountPercent = 2.0,
                activeInterestRatePercent = 6.38,
            ),
            inspectionReport = com.geist.homekey.domain.FlagshipV43Engine.evaluateInspectionNegotiationBuilder(
                selectedKeysCsv = "",
                goal = SeedData.zeroSlateHouseGoal(),
                paClosingReport = com.geist.homekey.domain.FlagshipV40Engine.evaluatePaCountyClosingBreakdown(
                    profileKey = "MONTGOMERY_BERKS_STD",
                    customBuyerTransferTaxPercent = 1.0,
                    homePrice = 425_000.0,
                    downPaymentPercent = 20.0,
                    annualInterestRatePercent = 6.38,
                    goal = SeedData.zeroSlateHouseGoal(),
                    verifiedDiamondHomeCash = 0.0,
                ),
                existingSellerAssistDollars = 0.0,
                activeInterestRatePercent = 6.38,
            ),
            tridAuditReport = com.geist.homekey.domain.FlagshipV49Engine.evaluateTridCdVsLeAuditor(
                paClosingReport = com.geist.homekey.domain.FlagshipV40Engine.evaluatePaCountyClosingBreakdown(
                    profileKey = "MONTGOMERY_BERKS_STD",
                    customBuyerTransferTaxPercent = 1.0,
                    homePrice = 425_000.0,
                    downPaymentPercent = 20.0,
                    annualInterestRatePercent = 6.38,
                    goal = SeedData.zeroSlateHouseGoal(),
                    verifiedDiamondHomeCash = 0.0,
                ),
                scannedLoanEstimate = null,
                rawConfigJson = "{}",
            ),
            tankReport = com.geist.homekey.domain.FlagshipV49Engine.evaluatePaMovingUtilityAndTank(
                rawTankConfigJson = "{}",
                defaultHeatingProfile = "NATURAL_GAS",
                completedUtilitiesCsv = "",
                rawUtilityNotesJson = "{}",
            ),
            scannedLoanEstimate = null,
            verifiedDiamondLiquidCash = 0.0,
            rawOverridesJson = "{}",
        ),
    val paContingencyShieldReport: com.geist.homekey.domain.PaContingencyShieldReport =
        com.geist.homekey.domain.FlagshipV49Engine.evaluatePaContingencyDeadlines(
            contractExecutionDateIso = "",
            rawOffsetsJson = "{}",
            satisfiedKeysCsv = "",
        ),
    val ho3InsuranceComparatorReport: com.geist.homekey.domain.HomeownersInsuranceComparatorReport =
        com.geist.homekey.domain.FlagshipV49Engine.evaluateHomeownersInsuranceQuotes(
            baselineAnnualPremiumDollars = 1_480.0,
            rawQuotesJson = "[]",
        ),
    val finalWalkthroughReport: com.geist.homekey.domain.FinalWalkthroughPunchListReport =
        com.geist.homekey.domain.FlagshipV49Engine.evaluateFinalWalkthroughPunchList(
            verifiedKeysCsv = "",
            flaggedIssuesJson = "[]",
        ),
    val debtEliminationShowdownReport: com.geist.homekey.domain.DebtEliminationShowdownReport =
        com.geist.homekey.domain.FlagshipV410Engine.evaluateThreeStrategyDebtShowdown(
            eligibleAccounts = emptyList(),
            extraMonthlyAttackDollars = 200.0,
            activeMortgageRatePercent = 6.38,
            termYears = 30,
        ),
    val azeoStatementTimingReport: com.geist.homekey.domain.AzeoStatementTimingReport =
        com.geist.homekey.domain.FlagshipV410Engine.evaluateAzeoStatementTiming(
            eligibleAccounts = emptyList(),
            rawCutDaysJson = "{}",
        ),
    val homeFundLiquidityTierReport: com.geist.homekey.domain.HomeFundLiquidityTierReport =
        com.geist.homekey.domain.FlagshipV410Engine.evaluateHomeFundLiquidityTiers(
            verifiedDiamondHouseCashDollars = 0.0,
            emdRequiredDollars = 0.0,
            monthsToBuyingHorizon = 12,
            baseHysaApyPercent = 4.35,
            configuredCertificateApyPercent = 0.0,
        ),
    val dualEmergencyRunwayReport: com.geist.homekey.domain.DualEmergencyRunwayReport =
        com.geist.homekey.domain.FlagshipV410Engine.evaluateDualEmergencySurvivalRunway(
            verifiedDiamondLiquidCashDollars = 0.0,
            postClosingRemainingDiamondCashDollars = 0.0,
            allEligibleTransactions = emptyList(),
            categories = emptyList(),
            goal = SeedData.zeroSlateHouseGoal(),
            newMonthlyPitiDollars = 0.0,
        ),
    val roundUpAndPulseSkimReport: com.geist.homekey.domain.RoundUpAndPulseSkimReport =
        com.geist.homekey.domain.FlagshipV410Engine.evaluateRoundUpAndSundayPulseSkim(
            monthTransactions = emptyList(),
            allEligibleTransactions = emptyList(),
            categories = emptyList(),
            dailySafeAllowanceDollars = 0.0,
            selectedStepDollars = 5,
            sundaySkimPercent = 50,
            goal = SeedData.zeroSlateHouseGoal(),
            totalCashToCloseTargetDollars = 0.0,
        ),
    val verifiedNetWorthCurveReport: com.geist.homekey.domain.VerifiedNetWorthCurveReport =
        com.geist.homekey.domain.FlagshipV410Engine.evaluateVerifiedNetWorthCurve(
            rawHistoryJson = "[]",
            eligibleAccounts = emptyList(),
            currentLiquidCashDollars = 0.0,
            currentHouseCashDollars = 0.0,
            currentTotalDebtDollars = 0.0,
        ),
    val homeownerGraduationReport: com.geist.homekey.domain.HomeownerGraduationReport =
        com.geist.homekey.domain.FlagshipV50Engine.evaluateHomeownerGraduation(
            isHomeownerModeActive = false,
            rawClosedProfileJson = "{}",
            goal = SeedData.zeroSlateHouseGoal(),
            savedProperties = emptyList(),
        ),
    val liveMortgageEquityReport: com.geist.homekey.domain.LiveMortgageEquityAndPmiReport =
        com.geist.homekey.domain.FlagshipV50Engine.evaluateLiveMortgageEquityAndPmiCountdown(
            profile = com.geist.homekey.domain.ClosedHomeProfile(),
            rawExtraPrincipalJson = "[]",
            allEligibleTransactions = emptyList(),
        ),
    val escrowShortageReport: com.geist.homekey.domain.EscrowShortageSurplusReport =
        com.geist.homekey.domain.FlagshipV50Engine.evaluateAnnualEscrowShortageSurplusTracker(
            actualAnnualPropertyTaxDollars = 0.0,
            actualAnnualInsuranceDollars = 0.0,
            currentMonthlyEscrowCollectedDollars = 0.0,
        ),
    val homeSystemsCapExReport: com.geist.homekey.domain.HomeSystemsCapExReport =
        com.geist.homekey.domain.FlagshipV50Engine.evaluateHomeSystemsCapExVault(
            homeValueDollars = 425_000.0,
            availableMaintenanceReserveCashDollars = 0.0,
            rawSystemsJson = "{}",
        ),
    val capitalImprovementsReport: com.geist.homekey.domain.CapitalImprovementAndWarrantyReport =
        com.geist.homekey.domain.FlagshipV50Engine.evaluateCapitalImprovementAndWarrantyVault(
            profile = com.geist.homekey.domain.ClosedHomeProfile(),
            filingStatus = "SINGLE",
            rawImprovementsJson = "[]",
        ),
    val homeownerTaxShieldReport: com.geist.homekey.domain.HomeownerTaxShieldReport =
        com.geist.homekey.domain.FlagshipV50Engine.evaluateHomeownerItemizedTaxShield(
            profile = com.geist.homekey.domain.ClosedHomeProfile(),
            liveRemainingPrincipalDollars = 0.0,
            grossAnnualIncomeDollars = 0.0,
            paLocalEitPercent = 1.0,
            filingStatus = "SINGLE",
            marginalFederalBracketPercent = 22.0,
            charitableAnnualDollars = 0.0,
        ),
    val closedLoanRefiAutopilotReport: com.geist.homekey.domain.ClosedLoanRefiAutopilotReport =
        com.geist.homekey.domain.FlagshipV50Engine.evaluateClosedLoanRefinanceAutopilot(
            profile = com.geist.homekey.domain.ClosedHomeProfile(),
            liveRemainingPrincipalDollars = 0.0,
            remainingMonthsOnLoan = 360,
            liveMarket30YrRatePercent = null,
            liveRateDateLabel = null,
            fallbackWatchedRatePercent = 5.25,
            estimatedRefiClosingCostsDollars = 3_800.0,
        ),
    val equitableHouseholdSplitReport: com.geist.homekey.domain.EquitableHouseholdSplitReport =
        com.geist.homekey.domain.FlagshipV51Engine.evaluateEquitableHouseholdSplit(
            buyerANickname = "Buyer A (Me)",
            buyerBNickname = "Partner / Co-Buyer",
            buyerAMonthlyNetIncomeDollars = 0.0,
            buyerBMonthlyNetIncomeDollars = 0.0,
            monthlyHousingPitiHoaDollars = 0.0,
            monthlySharedUtilitiesAndBillsDollars = 450.0,
            selectedModeKey = "PROPORTIONAL",
            customBuyerAPercent = 50.0,
            diamondOnlyModeEnabled = true,
        ),
    val dualBuyerTourScorecardReport: com.geist.homekey.domain.DualBuyerTourScorecardReport =
        com.geist.homekey.domain.FlagshipV51Engine.evaluateDualBuyerTourScorecards(
            savedProperties = emptyList(),
            rawRatingsJson = "{}",
            buyerANickname = "Buyer A (Me)",
            buyerBNickname = "Partner / Co-Buyer",
        ),
    val familyGiftReport: com.geist.homekey.domain.FamilyGiftDocumentationReport =
        com.geist.homekey.domain.FlagshipV51Engine.evaluateFamilyGiftTracker("[]"),
    val monthlyGuidedCheckInReport: com.geist.homekey.domain.MonthlyGuidedCheckInReport =
        com.geist.homekey.domain.FlagshipV51Engine.evaluateMonthlyGuidedCheckIn(
            selectedMonthKey = YearMonth.now().toString(),
            monthTransactions = emptyList(),
            allEligibleTransactions = emptyList(),
            categories = emptyList(),
            houseDeposits = emptyList(),
            completedCheckInsCsv = "",
        ),
    val privacySafeMilestoneReport: com.geist.homekey.domain.PrivacySafeMilestoneReport =
        com.geist.homekey.domain.FlagshipV51Engine.evaluatePrivacySafeMilestones(
            verifiedHouseSavedDollars = 0.0,
            totalCashToCloseTargetDollars = 100_000.0,
            earnestMoneyTargetDollars = 5_000.0,
            currentNoSpendStreakDays = 0,
            goalName = "PA Home Goal",
        ),
    val paystubW2IncomeReport: com.geist.homekey.domain.PaystubW2QualifyingIncomeReport =
        com.geist.homekey.domain.FlagshipV52Engine.parseAndVerifyPaystubOrW2Income(""),
    val offlineCheckbookQueryAnswer: com.geist.homekey.domain.OfflineCheckbookQueryAnswer =
        com.geist.homekey.domain.FlagshipV52Engine.answerOfflineCheckbookQuery(
            rawQuery = "",
            allEligibleTransactions = emptyList(),
            categories = emptyList(),
        ),
    val paSellerDisclosureOcrReport: com.geist.homekey.domain.PaSellerDisclosureOcrReport =
        com.geist.homekey.domain.FlagshipV52Engine.scanPaSellerDisclosureRedFlags(""),
    val weeklyThreeSmartMovesReport: com.geist.homekey.domain.WeeklyThreeSmartMovesReport =
        com.geist.homekey.domain.FlagshipV52Engine.evaluateWeeklyThreeSmartMoves(
            selectedMonthKey = YearMonth.now().toString(),
            verifiedCheckingCashDollars = 0.0,
            recurringBills = emptyList(),
            monthTransactions = emptyList(),
            categories = emptyList(),
            unspent7DayPulseSurplusDollars = 0.0,
            currentNoWantStreakDays = 0,
        ),
    val trailing3MonthAutoTunerReport: com.geist.homekey.domain.Trailing3MonthAutoTunerReport =
        com.geist.homekey.domain.FlagshipV52Engine.evaluateTrailing3MonthEnvelopeAutoTuner(
            allEligibleTransactions = emptyList(),
            categories = emptyList(),
            goal = SeedData.zeroSlateHouseGoal(),
            verifiedAvgMonthlyIncomeDollars = 0.0,
        ),
    val threeAccountSmartBudgetReport: com.geist.homekey.domain.ThreeAccountSmartBudgetReport =
        com.geist.homekey.domain.FlagshipV53Engine.evaluateThreeAccountSmartBudgetAndTransfers(
            eligibleAccounts = emptyList(),
            recurringBills = emptyList(),
            detectedRecurringBills = emptyList(),
            monthTransactions = emptyList(),
            allEligibleTransactions = emptyList(),
            categories = emptyList(),
            goal = SeedData.zeroSlateHouseGoal(),
            selectedMonthKey = YearMonth.now().toString(),
        ),
    val wave1ThreeAccountAutopilot: com.geist.homekey.domain.Wave1ThreeAccountAutopilotBundle =
        com.geist.homekey.domain.FlagshipV54Engine.evaluateWave1ThreeAccountAutopilot(
            threeAcctReport = com.geist.homekey.domain.FlagshipV53Engine.evaluateThreeAccountSmartBudgetAndTransfers(
                eligibleAccounts = emptyList(),
                recurringBills = emptyList(),
                detectedRecurringBills = emptyList(),
                monthTransactions = emptyList(),
                allEligibleTransactions = emptyList(),
                categories = emptyList(),
                goal = SeedData.zeroSlateHouseGoal(),
                selectedMonthKey = YearMonth.now().toString(),
            ),
            allEligibleTransactions = emptyList(),
            recurringBills = emptyList(),
            detectedRecurringBills = emptyList(),
            houseDeposits = emptyList(),
            categories = emptyList(),
            goal = SeedData.zeroSlateHouseGoal(),
        ),
    val wave2DebtKillMastery: com.geist.homekey.domain.Wave2DebtKillMasteryBundle =
        com.geist.homekey.domain.FlagshipV55Engine.evaluateWave2DebtKillMastery(
            threeAcctReport = com.geist.homekey.domain.FlagshipV53Engine.evaluateThreeAccountSmartBudgetAndTransfers(
                eligibleAccounts = emptyList(),
                recurringBills = emptyList(),
                detectedRecurringBills = emptyList(),
                monthTransactions = emptyList(),
                allEligibleTransactions = emptyList(),
                categories = emptyList(),
                goal = SeedData.zeroSlateHouseGoal(),
                selectedMonthKey = YearMonth.now().toString(),
            ),
            eligibleAccounts = emptyList(),
            allEligibleTransactions = emptyList(),
            categories = emptyList(),
        ),
    val wave3SmartCheckbook: com.geist.homekey.domain.Wave3SmartCheckbookBundle =
        com.geist.homekey.domain.FlagshipV56Engine.evaluateWave3SmartCheckbook(
            eligibleAccounts = emptyList(),
            allEligibleTransactions = emptyList(),
            categories = emptyList(),
            selectedMonthKey = YearMonth.now().toString(),
        ),
    val wave4PaHouseHuntEdge: com.geist.homekey.domain.Wave4PaHouseHuntEdgeBundle =
        com.geist.homekey.domain.FlagshipV57Engine.evaluateWave4PaHouseHuntEdge(
            goal = SeedData.zeroSlateHouseGoal(),
            eligibleAccounts = emptyList(),
            evaluatedProperties = emptyList(),
            dualBuyerTourReport = com.geist.homekey.domain.FlagshipV51Engine.evaluateDualBuyerTourScorecards(
                savedProperties = emptyList(),
                rawRatingsJson = "{}",
                buyerANickname = "Buyer A",
                buyerBNickname = "Partner",
            ),
            monthlyEssentialNeedsFloorDollars = 2_400.0,
        ),
    val smartCheckbookBudgetReport: com.geist.homekey.domain.SmartCheckbookBudgetPlanReport =
        com.geist.homekey.domain.SmartCheckbookBudgetEngine.evaluateSmartCheckbookBudget(
            allEligibleTransactions = emptyList(),
            categories = emptyList(),
            eligibleAccounts = emptyList(),
            recurringBills = emptyList(),
            goal = SeedData.zeroSlateHouseGoal(),
            selectedMonthKey = YearMonth.now().toString(),
        ),
    val wave5WealthAndFreedom: com.geist.homekey.domain.Wave5WealthAndFreedomBundle =
        com.geist.homekey.domain.FlagshipV60Engine.evaluateWave5WealthAndFreedom(
            goal = SeedData.zeroSlateHouseGoal(),
            cashToClose = HomeSavingsCalculator.computeCashToClose(SeedData.zeroSlateHouseGoal()),
            eligibleAccounts = emptyList(),
            recurringBills = emptyList(),
            threeAcctReport = com.geist.homekey.domain.FlagshipV53Engine.evaluateThreeAccountSmartBudgetAndTransfers(
                eligibleAccounts = emptyList(),
                recurringBills = emptyList(),
                detectedRecurringBills = emptyList(),
                monthTransactions = emptyList(),
                allEligibleTransactions = emptyList(),
                categories = emptyList(),
                goal = SeedData.zeroSlateHouseGoal(),
                selectedMonthKey = YearMonth.now().toString(),
            ),
            smartCheckbookReport = com.geist.homekey.domain.SmartCheckbookBudgetEngine.evaluateSmartCheckbookBudget(
                allEligibleTransactions = emptyList(),
                categories = emptyList(),
                eligibleAccounts = emptyList(),
                recurringBills = emptyList(),
                goal = SeedData.zeroSlateHouseGoal(),
                selectedMonthKey = YearMonth.now().toString(),
            ),
            homeownerGraduationReport = com.geist.homekey.domain.FlagshipV50Engine.evaluateHomeownerGraduation(
                isHomeownerModeActive = false,
                rawClosedProfileJson = "{}",
                goal = SeedData.zeroSlateHouseGoal(),
                savedProperties = emptyList(),
            ),
            liveMortgageEquityReport = com.geist.homekey.domain.FlagshipV50Engine.evaluateLiveMortgageEquityAndPmiCountdown(
                profile = com.geist.homekey.domain.ClosedHomeProfile(),
                rawExtraPrincipalJson = "[]",
                allEligibleTransactions = emptyList(),
            ),
        ),
    val wave6InflationDefense: com.geist.homekey.domain.Wave6InflationDefenseBundle =
        com.geist.homekey.domain.FlagshipV61Engine.evaluateWave6InflationDefense(
            allEligibleTransactions = emptyList(),
            categories = emptyList(),
            goal = SeedData.zeroSlateHouseGoal(),
            cashToClose = HomeSavingsCalculator.computeCashToClose(SeedData.zeroSlateHouseGoal()),
        ),
    val wave7PaHomeownerOps: com.geist.homekey.domain.Wave7PaHomeownerOpsBundle =
        com.geist.homekey.domain.FlagshipV62Engine.evaluateWave7PaHomeownerOps(
            allEligibleTransactions = emptyList(),
            closedProfile = com.geist.homekey.domain.ClosedHomeProfile(),
        ),
    val wave8PaTaxPrecision: com.geist.homekey.domain.Wave8PaTaxPrecisionBundle =
        com.geist.homekey.domain.FlagshipV63Engine.evaluateWave8PaTaxPrecision(
            allEligibleTransactions = emptyList(),
            categories = emptyList(),
        ),
    val wave9PixelVoiceWidgetWatch: com.geist.homekey.domain.Wave9PixelVoiceWidgetWatchBundle =
        com.geist.homekey.domain.FlagshipV64Engine.evaluateWave9PixelVoiceWidgetWatch(
            lastVoiceTranscript = "",
            clipboardOptInEnabled = false,
            lastInspectedClipboardText = "",
            watchHapticsEnabled = true,
            themeMode = "system",
            goal = SeedData.zeroSlateHouseGoal(),
            activeMortgageRatePercent = 6.25,
            eligibleAccounts = emptyList(),
            allEligibleTransactions = emptyList(),
            categories = emptyList(),
            recurringBills = emptyList(),
            houseDeposits = emptyList(),
            threeAcctReport = com.geist.homekey.domain.FlagshipV53Engine.evaluateThreeAccountSmartBudgetAndTransfers(
                eligibleAccounts = emptyList(),
                recurringBills = emptyList(),
                detectedRecurringBills = emptyList(),
                monthTransactions = emptyList(),
                allEligibleTransactions = emptyList(),
                categories = emptyList(),
                goal = SeedData.zeroSlateHouseGoal(),
                selectedMonthKey = YearMonth.now().toString(),
            ),
            wave1Autopilot = com.geist.homekey.domain.FlagshipV54Engine.evaluateWave1ThreeAccountAutopilot(
                threeAcctReport = com.geist.homekey.domain.FlagshipV53Engine.evaluateThreeAccountSmartBudgetAndTransfers(
                    eligibleAccounts = emptyList(),
                    recurringBills = emptyList(),
                    detectedRecurringBills = emptyList(),
                    monthTransactions = emptyList(),
                    allEligibleTransactions = emptyList(),
                    categories = emptyList(),
                    goal = SeedData.zeroSlateHouseGoal(),
                    selectedMonthKey = YearMonth.now().toString(),
                ),
                allEligibleTransactions = emptyList(),
                recurringBills = emptyList(),
                detectedRecurringBills = emptyList(),
                houseDeposits = emptyList(),
                categories = emptyList(),
                goal = SeedData.zeroSlateHouseGoal(),
            ),
            rollingSnapshotCount = 0,
            pendingOfflineSyncCount = 0,
            diamondOnlyModeEnabled = true,
        ),
    val wave10DigitalTwinMajor: com.geist.homekey.domain.Wave10DigitalTwinMajorBundle =
        com.geist.homekey.domain.FlagshipV70Engine.evaluateWave10DigitalTwinMajor(
            goal = houseGoal,
            cashToClose = cashToClose,
            eligibleAccounts = emptyList(),
            allEligibleTransactions = emptyList(),
            monthTransactions = emptyList(),
            categories = emptyList(),
            savedProperties = emptyList(),
            threeAcctReport = threeAccountSmartBudgetReport,
            smartCheckbookReport = smartCheckbookBudgetReport,
            homeownerGraduationReport = homeownerGraduationReport,
            liveMortgageEquityReport = liveMortgageEquityReport,
            azeoReport = azeoStatementTimingReport,
            wave5Wealth = wave5WealthAndFreedom,
        ),
    val wave11CleanVisuals: com.geist.homekey.domain.Wave11CleanVisualsBundle =
        com.geist.homekey.domain.FlagshipV72Engine.evaluateWave11CleanVisuals(
            settings = emptyMap(),
            currentLiquidCashDollars = 0.0,
            selectedMonthKey = selectedMonthKey,
            monthlyBudgetTargetDollars = 0.0,
            allEligibleTransactions = emptyList(),
            monthTransactions = emptyList(),
        ),
    val rollingVaultSnapshots: List<com.geist.homekey.domain.RollingVaultSnapshotMeta> = emptyList(),
    val dynamicPixelShortcuts: List<com.geist.homekey.domain.DynamicPixelShortcutSpec> = emptyList(),
    val activeWorkspaceMode: WorkspaceMode = WorkspaceMode.DAILY_MONEY,
    val requestedToolKey: String? = null,
    val phoneLanIp: String = "",
    val watchSyncStatusLabel: String = "Ready on Wi-Fi port 19519",
    val cloudState: CloudAndUpdateUiState = CloudAndUpdateUiState(),
    val googleHubState: GoogleWorkspaceUiState = GoogleWorkspaceUiState(),
)

private data class CoreDbSnapshot(
    val goal: HouseGoalEntity,
    val categories: List<BudgetCategoryEntity>,
    val allTransactions: List<BudgetTransactionEntity>,
    val bills: List<RecurringBillEntity>,
    val deposits: List<HouseDepositEntity>,
)

private data class MetaDbSnapshot(
    val financialAccounts: List<FinancialAccountEntity>,
    val googleAccounts: List<GoogleSyncAccountEntity>,
    val settings: Map<String, String>,
    val pendingSyncCount: Int,
    val isOnline: Boolean,
)

private data class LocalSessionState(
    val activeTab: AppTab = AppTab.STANDINGS,
    val workspaceModeOverride: WorkspaceMode? = null,
    val hasUserChosenTab: Boolean = false,
    val requestedSectionKey: String? = null,
    val requestedToolKey: String? = null,
    val quickLogRequestedType: String? = null,
    val quickScannerRequestedMode: String? = null,
    val selectedMonthKey: String = YearMonth.now().toString(),
    val sharedListingDraft: ParsedSharedListingDraft? = null,
    val simulator: SimulatorControlsState = SimulatorControlsState(),
    val mortgagePlay: MortgagePlaygroundState = MortgagePlaygroundState(),
    val coachMessages: List<com.geist.homekey.domain.CoachChatMessage> = emptyList(),
    val coachBusy: Boolean = false,
    val scannedLoanEstimate: com.geist.homekey.domain.ParsedLoanEstimateScan? = null,
    val rollingSnapshotsVersion: Int = 0,
    val cloud: CloudAndUpdateUiState = CloudAndUpdateUiState(),
    val googleHub: GoogleWorkspaceUiState = GoogleWorkspaceUiState(),
)

class HomeKeyViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = HomeKeyDatabase.getInstance(application).dao()
    private val _session = MutableStateFlow(LocalSessionState())
    private var autoSyncJob: Job? = null
    private var pendingPkceVerifier: String = ""

    private val coreDbFlow = combine(
        dao.observeHouseGoal(),
        dao.observeCategories(),
        dao.observeAllTransactions(),
        dao.observeRecurringBills(),
        dao.observeHouseDeposits(),
    ) { goal, cats, txs, bills, deps ->
        CoreDbSnapshot(
            goal = goal ?: SeedData.defaultHouseGoal(),
            categories = cats,
            allTransactions = txs,
            bills = bills,
            deposits = deps,
        )
    }

    private val metaDbFlow = combine(
        dao.observeFinancialAccounts(),
        dao.observeGoogleAccounts(),
        dao.observeSettings(),
        dao.observePendingSyncCount(),
        CloudSyncManager.observeOnlineStatus(application),
    ) { finAccounts, googleAccounts, settingsList, pendingCount, online ->
        MetaDbSnapshot(
            financialAccounts = finAccounts,
            googleAccounts = googleAccounts,
            settings = settingsList.associate { it.key to it.value },
            pendingSyncCount = pendingCount,
            isOnline = online,
        )
    }

    val uiState: StateFlow<HomeKeyUiState> = combine(
        coreDbFlow,
        metaDbFlow,
        dao.observeSavedProperties(),
        _session,
    ) { core, meta, savedProps, session ->
        val diamondOnlyMode = meta.settings["diamondOnlyMode"] != "false"
        val diamondScope = HomeBuyerPowerTools.evaluateDiamondScope(
            allAccounts = meta.financialAccounts,
            diamondOnlyMode = diamondOnlyMode,
        )
        val eligibleTxs = HomeBuyerPowerTools.filterEligibleTransactions(
            transactions = core.allTransactions,
            allAccounts = meta.financialAccounts,
            diamondOnlyMode = diamondOnlyMode,
        )
        val monthTxs = eligibleTxs.filter { it.monthKey == session.selectedMonthKey }

        val virtualBuckets = com.geist.homekey.domain.VirtualBucketsEngine.evaluateBuckets(
            totalRealDiamondCash = diamondScope.eligibleDiamondCashTotal,
            dedicatedHouseAccountCash = diamondScope.eligibleDiamondHouseCash,
            allocation = com.geist.homekey.domain.VirtualBucketsEngine.parseAllocation(
                meta.settings["virtualBucketsJson"]
            ),
        )
        val hasEligibleHouseAcct = diamondScope.eligibleAccounts.any {
            it.accountType == "HOUSE_HYSA" || it.includeInHouseFund
        }
        val effectiveHouseSaved = when {
            hasEligibleHouseAcct || virtualBuckets.earmarkedHomeDownPayment > 0.0 -> virtualBuckets.effectiveHouseSavedCash
            meta.financialAccounts.isNotEmpty() -> 0.0
            else -> core.goal.currentSavedAmount
        }

        val coBuyerEnabled = meta.settings["coBuyerEnabled"] == "true"
        val coBuyerNet = meta.settings["coBuyerMonthlyNetIncome"]?.toDoubleOrNull() ?: 0.0
        val coBuyerDebts = meta.settings["coBuyerMonthlyDebts"]?.toDoubleOrNull() ?: 0.0
        val coBuyerContrib = meta.settings["coBuyerMonthlyHouseContribution"]?.toDoubleOrNull() ?: 0.0

        val effectiveGoal = core.goal.copy(
            currentSavedAmount = effectiveHouseSaved,
            monthlyNetTakeHome = core.goal.monthlyNetTakeHome + (if (coBuyerEnabled) coBuyerNet else 0.0),
            grossAnnualIncome = core.goal.grossAnnualIncome + (if (coBuyerEnabled) coBuyerNet * 12.0 * 1.28 else 0.0),
            existingMonthlyDebts = core.goal.existingMonthlyDebts + (if (coBuyerEnabled) coBuyerDebts else 0.0),
            plannedMonthlyContribution = core.goal.plannedMonthlyContribution + (if (coBuyerEnabled) coBuyerContrib else 0.0),
        )

        val standings = WhereIStandAnalyzer.analyze(
            goal = effectiveGoal,
            accounts = meta.financialAccounts,
            categories = core.categories,
            allTransactions = core.allTransactions,
            existingBills = core.bills,
            diamondOnlyMode = diamondOnlyMode,
        )
        val detectedBills = com.geist.homekey.domain.HomeKeyPowerPlusEngine.detectRecurringBillsFromTransactions(
            transactions = eligibleTxs,
            existingBills = core.bills,
        )
        val smartCheckbookBudgetReport = com.geist.homekey.domain.SmartCheckbookBudgetEngine.evaluateSmartCheckbookBudget(
            allEligibleTransactions = eligibleTxs,
            categories = core.categories,
            eligibleAccounts = diamondScope.eligibleAccounts,
            recurringBills = core.bills,
            detectedRecurringBills = detectedBills,
            goal = effectiveGoal,
            selectedMonthKey = session.selectedMonthKey,
            modeKeyRaw = meta.settings["smartCheckbookBudgetMode"] ?: "SMART_BALANCED",
            rawSharedIousJson = meta.settings["sharedIouRecordsJson"],
        )
        val effectiveGoalWithCheckbookIncome = if (
            effectiveGoal.monthlyNetTakeHome <= 0.0 &&
            smartCheckbookBudgetReport.verifiedCheckbookMonthlyIncomeDollars > 0.0
        ) {
            effectiveGoal.copy(
                monthlyNetTakeHome = smartCheckbookBudgetReport.verifiedCheckbookMonthlyIncomeDollars
            )
        } else {
            effectiveGoal
        }

        val cash = HomeSavingsCalculator.computeCashToClose(effectiveGoal)
        val timeline = HomeSavingsCalculator.projectSavingsTimeline(
            currentSaved = effectiveGoal.currentSavedAmount,
            totalTarget = cash.totalCashNeeded,
            monthlyContribution = effectiveGoal.plannedMonthlyContribution,
            annualApyPercent = effectiveGoal.hysaApyPercent,
            targetBuyDateIso = effectiveGoal.targetBuyDateIso,
        )
        val budgetSummary = HomeSavingsCalculator.computeMonthlyBudgetSummary(
            monthKey = session.selectedMonthKey,
            goal = effectiveGoalWithCheckbookIncome,
            categories = core.categories,
            monthTransactions = monthTxs,
        )
        val simResult = HomeSavingsCalculator.simulateCutbacks(
            goal = effectiveGoal,
            categories = core.categories,
            cutbackPercentByCategoryId = session.simulator.cutbackPercents,
            extraMonthlyIncome = session.simulator.extraMonthlyIncome,
            oneTimeWindfall = session.simulator.oneTimeWindfall,
        )
        val mortgage = HomeSavingsCalculator.computeMortgageAndAffordability(
            goal = effectiveGoal,
            overrideHomePrice = session.mortgagePlay.overrideHomePrice,
            overrideDownPercent = session.mortgagePlay.overrideDownPercent,
            overrideInterestRate = session.mortgagePlay.overrideInterestRate,
            overrideTermYears = session.mortgagePlay.overrideTermYears,
            overrideHoaMonthly = session.mortgagePlay.overrideHoaMonthly,
        )

        val evaluatedProps = HomeBuyerPowerTools.evaluateSavedProperties(
            properties = savedProps,
            goal = effectiveGoal,
            diamondHouseCash = effectiveGoal.currentSavedAmount,
            effectiveGrossMonthlyIncome = effectiveGoal.grossAnnualIncome / 12.0,
            effectiveMonthlyDebts = effectiveGoal.existingMonthlyDebts,
            effectiveMonthlyHouseSavings = effectiveGoal.plannedMonthlyContribution,
        )

        val diamondCheckingCash = diamondScope.eligibleAccounts
            .filter { it.accountType == "CHECKING" }
            .sumOf { it.currentBalance.coerceAtLeast(0.0) }
        val billCalReport = HomeBuyerPowerTools.buildBillCalendarAndPriceHikes(
            selectedMonthKey = session.selectedMonthKey,
            recurringBills = core.bills,
            eligibleTransactions = eligibleTxs,
            diamondCheckingBalance = diamondCheckingCash,
            plannedMonthlyHouseContribution = effectiveGoal.plannedMonthlyContribution,
            remainingCashToCloseGap = cash.remainingNeeded,
        )
        val paycheckPlan = HomeBuyerPowerTools.computePaycheckSplitAndRollover(
            goal = effectiveGoalWithCheckbookIncome,
            categories = core.categories,
            monthTransactions = monthTxs,
        )
        val ficoScore = meta.settings["currentFicoScore"]?.toIntOrNull() ?: 725
        val checkedCsv = meta.settings["underwritingCheckedKeys"].orEmpty()
        val ficoReport = HomeBuyerPowerTools.computeFicoAndUnderwritingReport(
            currentFicoScore = ficoScore,
            goal = effectiveGoal,
            eligibleAccounts = diamondScope.eligibleAccounts,
            checkedKeysCsv = checkedCsv,
        )
        val stressReport = HomeBuyerPowerTools.computePostClosingStressTest(
            goal = core.goal.copy(currentSavedAmount = effectiveHouseSaved),
            mortgageBreakdown = mortgage,
            cashToClose = cash,
            eligibleDiamondAccounts = diamondScope.eligibleAccounts,
            categories = core.categories,
            coBuyerEnabled = coBuyerEnabled,
            coBuyerMonthlyNetIncome = coBuyerNet,
            coBuyerMonthlyDebts = coBuyerDebts,
            coBuyerMonthlyHouseContribution = coBuyerContrib,
        )

        val merchantRules = com.geist.homekey.domain.HomeKeyPowerPlusEngine.parseMerchantRules(
            meta.settings["merchantRulesRaw"]
        )
        val checkbookReport = com.geist.homekey.domain.CheckbookAndCashFlowEngine.buildRegisterReport(
            monthTransactions = monthTxs,
            allEligibleTransactions = eligibleTxs,
            eligibleAccounts = diamondScope.eligibleAccounts,
            categories = core.categories,
            merchantRules = merchantRules,
        )

        val thirtyDayForecast = com.geist.homekey.domain.CashFlowIntelligenceV3Engine.buildThirtyDayCheckingForecast(
            eligibleAccounts = diamondScope.eligibleAccounts,
            recurringBills = core.bills,
            detectedRecurringBills = detectedBills,
            eligibleTransactions = eligibleTxs,
            goal = effectiveGoal,
        )
        val spendWatchdog = com.geist.homekey.domain.CashFlowIntelligenceV3Engine.analyzeWatchdogAndVelocity(
            selectedMonthKey = session.selectedMonthKey,
            allEligibleTransactions = eligibleTxs,
            monthlyBudgetLimitTotal = core.categories.sumOf { it.monthlyLimit },
        )
        val paConfig = com.geist.homekey.domain.HomeMasteryV3Engine.parsePaAssistanceConfig(
            meta.settings["paAssistanceConfigJson"]
        )
        val paAssistanceReport = com.geist.homekey.domain.HomeMasteryV3Engine.evaluatePaAssistance(
            goal = effectiveGoal,
            cashToClose = cash,
            pureDiamondCashSaved = effectiveHouseSaved,
            coBuyerEnabled = coBuyerEnabled,
            config = paConfig,
        )
        val closingCountdownReport = com.geist.homekey.domain.HomeMasteryV3Engine.evaluateClosingCountdown(
            meta.settings["closingCommandCheckedCsv"]
        )
        val debtToDtiReport = com.geist.homekey.domain.HomeMasteryV3Engine.evaluateDebtToDtiAccelerator(
            goal = effectiveGoal,
            eligibleAccounts = diamondScope.eligibleAccounts,
        )
        val multiMonthWrapped = com.geist.homekey.domain.HomeMasteryV3Engine.buildMultiMonthWrapped(
            allEligibleTransactions = eligibleTxs,
            categories = core.categories,
            merchantRules = merchantRules,
        )
        val reconciledMonthsMap = com.geist.homekey.domain.CashFlowIntelligenceV3Engine.parseReconciledMonths(
            meta.settings["reconciledMonthsJson"]
        )

        val paydayRoutineReport = com.geist.homekey.domain.FlagshipV31Engine.detectPaydayRoutine(
            eligibleAccounts = diamondScope.eligibleAccounts,
            eligibleTransactions = eligibleTxs,
            recurringBills = core.bills,
            goal = effectiveGoal,
            dailySafeSpendAllowance = budgetSummary.dailySafeAllowance,
            acknowledgedPaydayTxId = meta.settings["acknowledgedPaydayTxId"],
        )
        val sinkingFundItems = com.geist.homekey.domain.FlagshipV31Engine.parseSinkingFunds(
            meta.settings["annualSinkingFundsJson"]
        )
        val annualSinkingFundReport = com.geist.homekey.domain.FlagshipV31Engine.evaluateAnnualSinkingFunds(
            items = sinkingFundItems,
            availableUnallocatedDiamondCash = virtualBuckets.spendableUnallocatedCash,
        )
        val activeMortgagePrice = session.mortgagePlay.overrideHomePrice ?: effectiveGoal.targetHomePrice
        val activeDownPct = session.mortgagePlay.overrideDownPercent ?: effectiveGoal.downPaymentPercent
        val pmiDropOffReport = com.geist.homekey.domain.FlagshipV31Engine.evaluatePmiDropOffAndCreditOptimizer(
            homePrice = activeMortgagePrice,
            downPaymentPercent = activeDownPct,
            annualInterestRatePercent = mortgage.interestRatePercent,
            termYears = mortgage.termYears,
            pmiRatePercent = effectiveGoal.pmiRatePercent,
            ficoReport = ficoReport,
        )
        val biWeeklyAmortizationReport = com.geist.homekey.domain.FlagshipV31Engine.evaluateBiWeeklyAndAmortization(
            homePrice = activeMortgagePrice,
            downPaymentPercent = activeDownPct,
            annualInterestRatePercent = mortgage.interestRatePercent,
            termYears = mortgage.termYears,
            rate15YrBenchmarkPercent = effectiveGoal.mortgageRate15Yr,
        )
        val allTimeCheckbookReport = com.geist.homekey.domain.CheckbookAndCashFlowEngine.buildRegisterReport(
            monthTransactions = eligibleTxs,
            allEligibleTransactions = eligibleTxs,
            eligibleAccounts = diamondScope.eligibleAccounts,
            categories = core.categories,
            merchantRules = merchantRules,
        )

        val coolingOffItems = com.geist.homekey.domain.FlagshipV40Engine.parseCoolingOffItems(
            meta.settings["coolingOffVaultJson"]
        )
        val coolingOffSummary = com.geist.homekey.domain.FlagshipV40Engine.summarizeCoolingOffVault(
            items = coolingOffItems,
            plannedMonthlyHouseContribution = effectiveGoal.plannedMonthlyContribution,
        )
        val afterKeysReport = com.geist.homekey.domain.FlagshipV40Engine.evaluateRealLifeAfterKeysBudget(
            goal = effectiveGoal,
            mortgageBreakdown = mortgage,
            allEligibleTransactions = eligibleTxs,
            categories = core.categories,
        )
        val paCountyClosingReport = com.geist.homekey.domain.FlagshipV40Engine.evaluatePaCountyClosingBreakdown(
            profileKey = meta.settings["paLocalityProfileKey"],
            customBuyerTransferTaxPercent = meta.settings["paCustomBuyerTransferTaxPct"]?.toDoubleOrNull() ?: 1.0,
            homePrice = activeMortgagePrice,
            downPaymentPercent = activeDownPct,
            annualInterestRatePercent = mortgage.interestRatePercent,
            goal = effectiveGoal,
            verifiedDiamondHomeCash = effectiveHouseSaved,
        )
        val subscriptionCommandReport = com.geist.homekey.domain.FlagshipV40Engine.evaluateSubscriptionCommandCenter(
            recurringBills = core.bills,
            detectedRecurringBills = detectedBills,
            priceHikeAlerts = billCalReport.priceHikeAlerts,
            trimmedKeysCsv = meta.settings["trimmedRecurringKeysCsv"],
            goal = effectiveGoal,
            remainingCashToCloseGap = cash.remainingNeeded,
        )
        val heatMapAndBalancerReport = com.geist.homekey.domain.FlagshipV40Engine.evaluateHeatMapAndBillBalancer(
            thirtyDayForecast = thirtyDayForecast,
            recurringBills = core.bills,
            detectedRecurringBills = detectedBills,
        )

        val underwritingSeasonedReport = com.geist.homekey.domain.FlagshipV42Engine.evaluateUnderwritingSeasonedFunds(
            allEligibleTransactions = eligibleTxs,
            goal = effectiveGoal,
            depositTagsJson = meta.settings["underwritingDepositTagsJson"],
        )
        val paOfferAndGapReport = com.geist.homekey.domain.FlagshipV42Engine.evaluatePaOfferAndAppraisalGap(
            goal = effectiveGoal,
            paClosingReport = paCountyClosingReport,
            verifiedDiamondTotalLiquidCash = diamondScope.eligibleDiamondCashTotal,
            requestedSellerAssistPercent = meta.settings["offerSellerAssistPct"]?.toDoubleOrNull() ?: 3.0,
            underAskDiscountPercent = meta.settings["offerUnderAskDiscountPct"]?.toDoubleOrNull() ?: 2.0,
            activeInterestRatePercent = mortgage.interestRatePercent,
        )
        val threePaycheckAndWindfallReport = com.geist.homekey.domain.FlagshipV42Engine.evaluateThreePaycheckAndWindfall(
            allEligibleTransactions = eligibleTxs,
            goal = effectiveGoal,
            remainingCashToCloseGap = cash.remainingNeeded,
            windfallCandidateAmount = meta.settings["windfallCandidateAmount"]?.toDoubleOrNull() ?: 1_500.0,
            homeSweepPercent = meta.settings["windfallHomeSweepPct"]?.toIntOrNull() ?: 80,
        )
        val organizationTrendsAndCapsReport = com.geist.homekey.domain.FlagshipV42Engine.evaluateOrganizationTrendsAndCaps(
            allTimeEntries = allTimeCheckbookReport.entries,
            selectedMonthKey = session.selectedMonthKey,
            organizationCapsJson = meta.settings["organizationMonthlyCapsJson"],
        )
        val dayOneMoveInReport = com.geist.homekey.domain.FlagshipV42Engine.evaluateDayOneMoveInPlanner(
            selectedKeysCsv = meta.settings["moveInSelectedItemKeysCsv"],
            goal = effectiveGoal,
            paClosingReport = paCountyClosingReport,
            verifiedDiamondTotalLiquidCash = diamondScope.eligibleDiamondCashTotal,
        )
        val weeklyPulseAndRateWatchReport = com.geist.homekey.domain.FlagshipV42Engine.evaluateWeeklyPulseAndTargetRateWatch(
            allEligibleTransactions = eligibleTxs,
            recurringBills = core.bills,
            dailySafeSpendAllowance = budgetSummary.dailySafeAllowance,
            goal = effectiveGoal,
            activeMortgage = mortgage,
            targetWatchRate30Yr = meta.settings["targetWatchRate30Yr"]?.toDoubleOrNull() ?: 5.85,
        )

        val leaseVsClosingReport = com.geist.homekey.domain.FlagshipV43Engine.evaluateLeaseVsClosingTiming(
            goal = effectiveGoal,
            activeMortgage = mortgage,
            leaseEndDateIso = meta.settings["leaseEndDateIso"],
            noticeDaysRequired = meta.settings["leaseNoticeDaysRequired"]?.toIntOrNull() ?: 60,
            earlyBreakFeeMonths = meta.settings["leaseEarlyBreakFeeMonths"]?.toDoubleOrNull() ?: 2.0,
            plannedCloseDateIso = meta.settings["plannedHomeCloseDateIso"],
        )
        val refinanceBreakEvenReport = com.geist.homekey.domain.FlagshipV43Engine.evaluateRefinanceBreakEven(
            goal = effectiveGoal,
            activeMortgage = mortgage,
            futureRefiRatePercent = meta.settings["refiFutureTargetRatePct"]?.toDoubleOrNull() ?: 5.25,
            estimatedPaRefiClosingCosts = meta.settings["refiEstimatedClosingCosts"]?.toDoubleOrNull() ?: 3_800.0,
        )
        val inspectionNegotiationReport = com.geist.homekey.domain.FlagshipV43Engine.evaluateInspectionNegotiationBuilder(
            selectedKeysCsv = meta.settings["inspectionSelectedKeysCsv"],
            goal = effectiveGoal,
            paClosingReport = paCountyClosingReport,
            existingSellerAssistDollars = paOfferAndGapReport.effectiveSellerAssistDollars,
            activeInterestRatePercent = mortgage.interestRatePercent,
        )
        val noSpendStreakReport = com.geist.homekey.domain.FlagshipV43Engine.evaluateNoSpendStreakAndChallenge(
            allEligibleTransactions = eligibleTxs,
            categories = core.categories,
        )
        val paHomesteadAndEscrowReport = com.geist.homekey.domain.FlagshipV43Engine.evaluatePaHomesteadAndEscrowGuard(
            goal = effectiveGoal,
            activeMortgage = mortgage,
            annualHomesteadReductionDollars = meta.settings["paHomesteadExclusionTaxDollars"]?.toDoubleOrNull() ?: 340.0,
        )

        val pendingFloatReport = com.geist.homekey.domain.FlagshipV44Engine.evaluatePendingFloatShield(
            eligibleAccounts = diamondScope.eligibleAccounts,
            allEligibleTransactions = eligibleTxs,
        )
        val payPeriodSlicerReport = com.geist.homekey.domain.FlagshipV44Engine.evaluatePayPeriodEnvelopeSlicer(
            monthlyBudget = budgetSummary,
            allEligibleTransactions = eligibleTxs,
        )
        val recurringBillAutoMatchReport = com.geist.homekey.domain.FlagshipV44Engine.evaluateRecurringBillAutoMatcher(
            selectedMonthKey = session.selectedMonthKey,
            recurringBills = core.bills,
            monthTransactions = monthTxs,
        )
        val pendingRefundItems = com.geist.homekey.domain.FlagshipV44Engine.parsePendingRefunds(
            meta.settings["pendingRefundsJson"]
        )
        val smartRefundReport = com.geist.homekey.domain.FlagshipV44Engine.evaluateSmartRefundTracker(
            items = pendingRefundItems,
            allEligibleTransactions = eligibleTxs,
            rawMonthSpentDollars = budgetSummary.totalSpentThisMonth,
        )
        val hysaDailyInterestReport = com.geist.homekey.domain.FlagshipV44Engine.evaluateHysaDailyInterestMeter(
            verifiedDiamondHouseCash = effectiveGoal.currentSavedAmount,
            eligibleAccounts = diamondScope.eligibleAccounts,
            houseDeposits = core.deposits,
            allEligibleTransactions = eligibleTxs,
            goal = effectiveGoal,
        )

        val loanProgramShowdownReport = com.geist.homekey.domain.FlagshipV45Engine.evaluateLoanProgramShowdown(
            goal = effectiveGoal,
            activeHomePrice = mortgage.homePrice,
            activeDownPercent = mortgage.downPaymentPercent,
            activeRatePercent = mortgage.interestRatePercent,
            activeTermYears = mortgage.termYears,
            paClosingCostsDollars = paCountyClosingReport.totalPaClosingCostsAndPrepaids,
            verifiedDiamondHouseCash = effectiveGoal.currentSavedAmount,
        )
        val accountsForRedFlags = if (diamondOnlyMode) {
            meta.financialAccounts.filter { it.isDiamondAccount() || it.accountType == "CREDIT_CARD" || it.accountType == "LOAN" }
        } else {
            meta.financialAccounts
        }
        val underwritingRedFlagReport = com.geist.homekey.domain.FlagshipV45Engine.evaluateUnderwriting90DayRedFlagMonitor(
            allAccounts = accountsForRedFlags,
            allEligibleTransactions = eligibleTxs,
        )
        val earnestMoneyWireReport = com.geist.homekey.domain.FlagshipV45Engine.evaluateEarnestMoneyAndWireShield(
            homePrice = mortgage.homePrice,
            emdPercent = meta.settings["emdDepositPercent"]?.toDoubleOrNull() ?: 1.5,
            totalCashToCloseNeeded = paCountyClosingReport.totalAllInPaCashToClose,
            eligibleAccounts = diamondScope.eligibleAccounts,
            verifiedDiamondHouseCash = effectiveGoal.currentSavedAmount,
            checkedWireKeysCsv = meta.settings["emdWireShieldCheckedCsv"],
        )
        val marginalCapitalRoiReport = com.geist.homekey.domain.FlagshipV45Engine.evaluatePointsVsDownVsHysaRoi(
            extraCapitalDollars = meta.settings["marginalRoiCapitalDollars"]?.toDoubleOrNull() ?: 5_000.0,
            homePrice = mortgage.homePrice,
            currentDownPercent = mortgage.downPaymentPercent,
            baseInterestRatePercent = mortgage.interestRatePercent,
            termYears = mortgage.termYears,
            hysaApyPercent = hysaDailyInterestReport.effectiveApyPercent,
            pmiRatePercent = effectiveGoal.pmiRatePercent,
        )
        val rateLockPlannerReport = com.geist.homekey.domain.FlagshipV45Engine.evaluateRateLockAndFloatDownPlanner(
            loanPrincipal = mortgage.loanPrincipal,
            activeRatePercent = mortgage.interestRatePercent,
            termYears = mortgage.termYears,
            selectedWindowDays = meta.settings["rateLockWindowDays"]?.toIntOrNull() ?: 45,
            lockStartDateIso = meta.settings["rateLockStartDateIso"],
            plannedCloseDateIso = meta.settings["plannedHomeCloseDateIso"],
        )
        val underwritingDocTrackerReport = com.geist.homekey.domain.FlagshipV45Engine.evaluateUnderwritingDocStalenessTracker(
            docStampsJson = meta.settings["underwritingDocStampsJson"],
        )

        val paClrAppealReport = com.geist.homekey.domain.FlagshipV46Engine.evaluatePaClrSchoolTaxAppealRisk(
            countyKey = meta.settings["paClrCountyKey"],
            customClrPercent = meta.settings["paCustomClrPercent"]?.toDoubleOrNull() ?: 35.5,
            combinedMillageOverride = meta.settings["paCombinedMillage"]?.toDoubleOrNull() ?: 44.5,
            purchasePrice = mortgage.homePrice,
            sellerListedAnnualTax = meta.settings["paSellerCurrentAnnualTax"]?.toDoubleOrNull() ?: 0.0,
            fallbackTaxRatePercent = effectiveGoal.propertyTaxRatePercent,
        )
        val curLocalEit = meta.settings["paCurrentLocalEitPct"]?.toDoubleOrNull() ?: 1.0
        val tgtLocalEit = meta.settings["paTargetLocalEitPct"]?.toDoubleOrNull() ?: 1.0
        val paLocalEitReport = com.geist.homekey.domain.FlagshipV46Engine.evaluatePaLocalEitTakeHomeDelta(
            grossAnnualIncome = effectiveGoal.grossAnnualIncome,
            currentLocalEitPercent = curLocalEit,
            targetLocalEitPercent = tgtLocalEit,
            activeMortgageRatePercent = mortgage.interestRatePercent,
        )
        val heatProfileKey = meta.settings["paHeatingFuelProfile"] ?: "NATURAL_GAS"
        val waterProfileKey = meta.settings["paWaterSewerProfile"] ?: "PUBLIC_WATER_SEWER"
        val paHeatingWaterReport = com.geist.homekey.domain.FlagshipV46Engine.evaluatePaHeatingAndWellSepticProfile(
            sqft = savedProps.firstOrNull()?.sqft ?: 1_950,
            heatingProfileKey = heatProfileKey,
            waterSewerProfileKey = waterProfileKey,
        )
        val curRtMiles = meta.settings["commuteCurrentRoundTripMiles"]?.toDoubleOrNull() ?: 20.0
        val tgtRtMiles = meta.settings["commuteTargetRoundTripMiles"]?.toDoubleOrNull() ?: 24.0
        val commuteDaysWk = meta.settings["commuteDaysPerWeek"]?.toIntOrNull() ?: 5
        val dailyEzPass = meta.settings["commuteDailyEzPassDollars"]?.toDoubleOrNull() ?: 0.0
        val vehicleMpg = meta.settings["commuteVehicleMpg"]?.toDoubleOrNull() ?: 28.0
        val paCommuteReport = com.geist.homekey.domain.FlagshipV46Engine.evaluatePaCommuteAndTurnpikeCalculator(
            currentRoundTripMiles = curRtMiles,
            targetRoundTripMiles = tgtRtMiles,
            commuteDaysPerWeek = commuteDaysWk,
            dailyEzPassDollars = dailyEzPass,
            vehicleMpg = vehicleMpg,
            allEligibleTransactions = eligibleTxs,
        )
        val domMetaJson = meta.settings["propertyListingDomMetaJson"]
        val listingDomLeverageReport = com.geist.homekey.domain.FlagshipV46Engine.evaluateListingDomAndPriceCutLeverage(
            savedProperties = savedProps,
            domMetaJson = domMetaJson,
            fallbackHomePrice = mortgage.homePrice,
        )
        val unifiedTrueLocationCostReport = com.geist.homekey.domain.FlagshipV46Engine.evaluateUnifiedTrueMonthlyCostByAddress(
            savedProperties = savedProps,
            goal = effectiveGoal,
            activeDownPercent = mortgage.downPaymentPercent,
            activeRatePercent = mortgage.interestRatePercent,
            activeTermYears = mortgage.termYears,
            paClrReport = paClrAppealReport,
            currentLocalEitPercent = curLocalEit,
            defaultTargetLocalEitPercent = tgtLocalEit,
            defaultHeatingProfileKey = heatProfileKey,
            defaultWaterSewerProfileKey = waterProfileKey,
            currentRoundTripMiles = curRtMiles,
            defaultTargetRoundTripMiles = tgtRtMiles,
            defaultCommuteDaysPerWeek = commuteDaysWk,
            dailyEzPassDollars = dailyEzPass,
            vehicleMpg = vehicleMpg,
            domMetaJson = domMetaJson,
        )

        val seasonalCurveReport = com.geist.homekey.domain.FlagshipV47Engine.evaluateSeasonalCategoryCurvePredictor(
            allEligibleTransactions = eligibleTxs,
            categories = core.categories,
        )
        val organizationMergeReport = com.geist.homekey.domain.FlagshipV47Engine.evaluateOrganizationMergeCandidates(
            allEligibleTransactions = eligibleTxs,
            existingRules = merchantRules,
        )
        val annualSubGraderReport = com.geist.homekey.domain.FlagshipV47Engine.evaluateAnnualSubsAndCostPerUseGrader(
            allEligibleTransactions = eligibleTxs,
            recurringBills = core.bills,
            usageFrequencyJson = meta.settings["subscriptionUsageFrequencyJson"],
        )
        val installmentRadarReport = com.geist.homekey.domain.FlagshipV47Engine.evaluateInstallmentScheduleRadar(
            savedPlansJson = meta.settings["installmentSchedulesJson"],
            allEligibleTransactions = eligibleTxs,
            baseline30dLowestChecking = thirtyDayForecast.lowestProjectedBalance,
        )
        val taxYear1099Report = com.geist.homekey.domain.FlagshipV47Engine.evaluateTaxYearAnd1099IntExporter(
            selectedTaxYear = meta.settings["taxSummarySelectedYear"],
            federalMarginalBracketPercent = meta.settings["taxMarginalBracketPct"]?.toDoubleOrNull() ?: 22.0,
            allEligibleTransactions = eligibleTxs,
            houseDeposits = core.deposits,
            categories = core.categories,
        )

        val tridCdAuditReport = com.geist.homekey.domain.FlagshipV49Engine.evaluateTridCdVsLeAuditor(
            paClosingReport = paCountyClosingReport,
            scannedLoanEstimate = session.scannedLoanEstimate,
            rawConfigJson = meta.settings["tridAuditConfigJson"],
        )
        val paMovingUtilityAndTankReport = com.geist.homekey.domain.FlagshipV49Engine.evaluatePaMovingUtilityAndTank(
            rawTankConfigJson = meta.settings["paTankProrationConfigJson"],
            defaultHeatingProfile = heatProfileKey,
            completedUtilitiesCsv = meta.settings["paMovingUtilitiesDoneCsv"],
            rawUtilityNotesJson = meta.settings["paMovingUtilityNotesJson"],
        )
        val exactClosingWireReport = com.geist.homekey.domain.FlagshipV49Engine.evaluateExactClosingWire(
            paClosingReport = paCountyClosingReport,
            earnestMoneyReport = earnestMoneyWireReport,
            paOfferReport = paOfferAndGapReport,
            inspectionReport = inspectionNegotiationReport,
            tridAuditReport = tridCdAuditReport,
            tankReport = paMovingUtilityAndTankReport,
            scannedLoanEstimate = session.scannedLoanEstimate,
            verifiedDiamondLiquidCash = standings.totalLiquidCash,
            rawOverridesJson = meta.settings["closingWireOverridesJson"],
        )
        val paContingencyShieldReport = com.geist.homekey.domain.FlagshipV49Engine.evaluatePaContingencyDeadlines(
            contractExecutionDateIso = meta.settings["paContractExecutionDateIso"],
            rawOffsetsJson = meta.settings["paContractOffsetsJson"],
            satisfiedKeysCsv = meta.settings["paContingencySatisfiedCsv"],
        )
        val ho3InsuranceComparatorReport = com.geist.homekey.domain.FlagshipV49Engine.evaluateHomeownersInsuranceQuotes(
            baselineAnnualPremiumDollars = effectiveGoal.homeInsuranceAnnual,
            rawQuotesJson = meta.settings["ho3InsuranceQuotesJson"],
        )
        val finalWalkthroughReport = com.geist.homekey.domain.FlagshipV49Engine.evaluateFinalWalkthroughPunchList(
            verifiedKeysCsv = meta.settings["walkthroughVerifiedKeysCsv"],
            flaggedIssuesJson = meta.settings["walkthroughFlaggedIssuesJson"],
            propertyLabel = savedProps.firstOrNull()?.address ?: effectiveGoal.goalName,
        )

        val debtEliminationShowdownReport = com.geist.homekey.domain.FlagshipV410Engine.evaluateThreeStrategyDebtShowdown(
            eligibleAccounts = diamondScope.eligibleAccounts,
            extraMonthlyAttackDollars = meta.settings["debtExtraMonthlyAttackDollars"]?.toDoubleOrNull() ?: 200.0,
            activeMortgageRatePercent = mortgage.interestRatePercent,
            termYears = mortgage.termYears,
        )
        val azeoStatementTimingReport = com.geist.homekey.domain.FlagshipV410Engine.evaluateAzeoStatementTiming(
            eligibleAccounts = diamondScope.eligibleAccounts,
            rawCutDaysJson = meta.settings["cardStatementCutDaysJson"],
        )
        val homeFundLiquidityTierReport = com.geist.homekey.domain.FlagshipV410Engine.evaluateHomeFundLiquidityTiers(
            verifiedDiamondHouseCashDollars = cash.currentSaved,
            emdRequiredDollars = earnestMoneyWireReport.emdDollars,
            monthsToBuyingHorizon = timeline.monthsToGoal,
            baseHysaApyPercent = effectiveGoal.hysaApyPercent,
            configuredCertificateApyPercent = meta.settings["shareCertPromoApyPct"]?.toDoubleOrNull() ?: 0.0,
        )
        val dualEmergencyRunwayReport = com.geist.homekey.domain.FlagshipV410Engine.evaluateDualEmergencySurvivalRunway(
            verifiedDiamondLiquidCashDollars = standings.totalLiquidCash,
            postClosingRemainingDiamondCashDollars = exactClosingWireReport.postWireDiamondCashRemainingDollars,
            allEligibleTransactions = eligibleTxs,
            categories = core.categories,
            goal = effectiveGoal,
            newMonthlyPitiDollars = mortgage.totalMonthlyPayment,
        )
        val roundUpAndPulseSkimReport = com.geist.homekey.domain.FlagshipV410Engine.evaluateRoundUpAndSundayPulseSkim(
            monthTransactions = monthTxs,
            allEligibleTransactions = eligibleTxs,
            categories = core.categories,
            dailySafeAllowanceDollars = budgetSummary.dailySafeAllowance,
            selectedStepDollars = meta.settings["roundUpStepDollars"]?.toIntOrNull() ?: 5,
            sundaySkimPercent = meta.settings["sundayPulseSkimPct"]?.toIntOrNull() ?: 50,
            goal = effectiveGoal,
            totalCashToCloseTargetDollars = cash.totalCashNeeded,
        )
        val verifiedNetWorthCurveReport = com.geist.homekey.domain.FlagshipV410Engine.evaluateVerifiedNetWorthCurve(
            rawHistoryJson = meta.settings["verifiedNetWorthHistoryJson"],
            eligibleAccounts = diamondScope.eligibleAccounts,
            currentLiquidCashDollars = standings.totalLiquidCash,
            currentHouseCashDollars = standings.totalHouseFundCash,
            currentTotalDebtDollars = standings.totalDebt,
        )

        val isHomeownerGraduated = meta.settings["homeownerModeActive"] == "true"
        val homeownerGraduationReport = com.geist.homekey.domain.FlagshipV50Engine.evaluateHomeownerGraduation(
            isHomeownerModeActive = isHomeownerGraduated,
            rawClosedProfileJson = meta.settings["closedHomeProfileJson"],
            goal = effectiveGoal,
            savedProperties = savedProps,
        )
        val closedProfile = homeownerGraduationReport.effectiveProfile
        val liveMortgageEquityReport = com.geist.homekey.domain.FlagshipV50Engine.evaluateLiveMortgageEquityAndPmiCountdown(
            profile = closedProfile,
            rawExtraPrincipalJson = meta.settings["extraPrincipalLedgerJson"],
            allEligibleTransactions = eligibleTxs,
        )
        val escrowShortageReport = com.geist.homekey.domain.FlagshipV50Engine.evaluateAnnualEscrowShortageSurplusTracker(
            actualAnnualPropertyTaxDollars = closedProfile.closedAnnualPropertyTaxDollars,
            actualAnnualInsuranceDollars = closedProfile.closedAnnualHomeInsuranceDollars,
            currentMonthlyEscrowCollectedDollars = closedProfile.monthlyEscrowCollectedDollars,
        )
        val maintenanceReserveCash = if (isHomeownerGraduated) {
            standings.totalHouseFundCash + virtualBuckets.earmarkedEmergencyCushion
        } else {
            virtualBuckets.earmarkedEmergencyCushion + virtualBuckets.spendableUnallocatedCash
        }
        val homeSystemsCapExReport = com.geist.homekey.domain.FlagshipV50Engine.evaluateHomeSystemsCapExVault(
            homeValueDollars = closedProfile.estimatedCurrentValueDollars.takeIf { it > 1_000.0 }
                ?: closedProfile.closedPurchasePriceDollars,
            availableMaintenanceReserveCashDollars = maintenanceReserveCash,
            rawSystemsJson = meta.settings["homeSystemsCapExJson"],
        )
        val homeownerFilingStatus = meta.settings["homeownerTaxFilingStatus"] ?: "SINGLE"
        val capitalImprovementsReport = com.geist.homekey.domain.FlagshipV50Engine.evaluateCapitalImprovementAndWarrantyVault(
            profile = closedProfile,
            filingStatus = homeownerFilingStatus,
            rawImprovementsJson = meta.settings["capitalImprovementsVaultJson"],
        )
        val homeownerTaxShieldReport = com.geist.homekey.domain.FlagshipV50Engine.evaluateHomeownerItemizedTaxShield(
            profile = closedProfile,
            liveRemainingPrincipalDollars = liveMortgageEquityReport.currentRemainingPrincipalDollars,
            grossAnnualIncomeDollars = effectiveGoal.grossAnnualIncome.takeIf { it > 0.0 }
                ?: (standings.avgMonthlyIncome * 12.0),
            paLocalEitPercent = meta.settings["paTargetLocalEitPct"]?.toDoubleOrNull() ?: 1.0,
            filingStatus = homeownerFilingStatus,
            marginalFederalBracketPercent = meta.settings["taxMarginalBracketPct"]?.toDoubleOrNull() ?: 22.0,
            charitableAnnualDollars = meta.settings["homeownerCharitableAnnualDollars"]?.toDoubleOrNull() ?: 0.0,
            saltCapDollars = meta.settings["homeownerSaltCapDollars"]?.toDoubleOrNull() ?: 10_000.0,
        )
        val closedLoanRefiAutopilotReport = com.geist.homekey.domain.FlagshipV50Engine.evaluateClosedLoanRefinanceAutopilot(
            profile = closedProfile,
            liveRemainingPrincipalDollars = liveMortgageEquityReport.currentRemainingPrincipalDollars,
            remainingMonthsOnLoan = liveMortgageEquityReport.remainingMonthsToFullPayoff,
            liveMarket30YrRatePercent = session.cloud.liveRates?.rate30Yr,
            liveRateDateLabel = session.cloud.liveRates?.asOfDate,
            fallbackWatchedRatePercent = meta.settings["refiFutureTargetRatePct"]?.toDoubleOrNull() ?: 5.25,
            estimatedRefiClosingCostsDollars = meta.settings["refiEstimatedClosingCosts"]?.toDoubleOrNull() ?: 3_800.0,
            targetMin24MoNetSavingsDollars = meta.settings["refiAutopilotMin24MoNetSavingsDollars"]?.toDoubleOrNull() ?: 1_500.0,
        )

        val buyerANickname = meta.settings["buyerANickname"] ?: "Buyer A (Me)"
        val buyerBNickname = meta.settings["buyerBNickname"] ?: "Partner / Co-Buyer"
        val buyerANetMonthly = standings.avgMonthlyIncome.takeIf { it > 0.0 } ?: effectiveGoal.monthlyNetTakeHome
        val buyerBNetMonthly = meta.settings["coBuyerMonthlyNetIncome"]?.toDoubleOrNull() ?: 0.0
        val activeHousingMonthly = if (isHomeownerGraduated) {
            homeownerGraduationReport.totalMonthlyHousingPaymentDollars
        } else {
            mortgage.totalMonthlyPayment
        }
        val equitableHouseholdSplitReport = com.geist.homekey.domain.FlagshipV51Engine.evaluateEquitableHouseholdSplit(
            buyerANickname = buyerANickname,
            buyerBNickname = buyerBNickname,
            buyerAMonthlyNetIncomeDollars = buyerANetMonthly,
            buyerBMonthlyNetIncomeDollars = buyerBNetMonthly,
            monthlyHousingPitiHoaDollars = activeHousingMonthly,
            monthlySharedUtilitiesAndBillsDollars = meta.settings["householdSharedUtilitiesMonthlyDollars"]?.toDoubleOrNull() ?: 450.0,
            selectedModeKey = meta.settings["householdSplitMode"] ?: "PROPORTIONAL",
            customBuyerAPercent = meta.settings["householdSplitCustomBuyerAPct"]?.toDoubleOrNull() ?: 50.0,
            diamondOnlyModeEnabled = meta.settings["diamondOnlyMode"] != "false",
        )
        val dualBuyerTourScorecardReport = com.geist.homekey.domain.FlagshipV51Engine.evaluateDualBuyerTourScorecards(
            savedProperties = savedProps,
            rawRatingsJson = meta.settings["dualBuyerTourRatingsJson"],
            buyerANickname = buyerANickname,
            buyerBNickname = buyerBNickname,
        )
        val familyGiftReport = com.geist.homekey.domain.FlagshipV51Engine.evaluateFamilyGiftTracker(
            rawGiftsJson = meta.settings["familyGiftRecordsJson"],
        )
        val monthlyGuidedCheckInReport = com.geist.homekey.domain.FlagshipV51Engine.evaluateMonthlyGuidedCheckIn(
            selectedMonthKey = session.selectedMonthKey,
            monthTransactions = monthTxs,
            allEligibleTransactions = eligibleTxs,
            categories = core.categories,
            houseDeposits = core.deposits,
            completedCheckInsCsv = meta.settings["completedMonthlyCheckInsCsv"],
        )
        val privacySafeMilestoneReport = com.geist.homekey.domain.FlagshipV51Engine.evaluatePrivacySafeMilestones(
            verifiedHouseSavedDollars = cash.currentSaved,
            totalCashToCloseTargetDollars = cash.totalCashNeeded,
            earnestMoneyTargetDollars = earnestMoneyWireReport.emdDollars,
            currentNoSpendStreakDays = noSpendStreakReport.currentNoWantStreakDays,
            goalName = effectiveGoal.goalName,
        )

        val paystubW2IncomeReport = com.geist.homekey.domain.FlagshipV52Engine.parseAndVerifyPaystubOrW2Income(
            rawOcrText = meta.settings["lastPaystubOcrText"],
            existingMonthlyDebtsDollars = effectiveGoal.existingMonthlyDebts,
            activeMortgageRatePercent = mortgage.interestRatePercent,
            downPaymentPercent = effectiveGoal.downPaymentPercent,
        )
        val offlineCheckbookQueryAnswer = com.geist.homekey.domain.FlagshipV52Engine.answerOfflineCheckbookQuery(
            rawQuery = meta.settings["lastAskCheckbookQuery"],
            allEligibleTransactions = eligibleTxs,
            categories = core.categories,
        )
        val paSellerDisclosureOcrReport = com.geist.homekey.domain.FlagshipV52Engine.scanPaSellerDisclosureRedFlags(
            rawDisclosureText = meta.settings["lastPaDisclosureOcrText"],
        )
        val weeklyThreeSmartMovesReport = com.geist.homekey.domain.FlagshipV52Engine.evaluateWeeklyThreeSmartMoves(
            selectedMonthKey = session.selectedMonthKey,
            verifiedCheckingCashDollars = checkbookReport.currentCheckingBalance,
            recurringBills = core.bills,
            monthTransactions = monthTxs,
            categories = core.categories,
            unspent7DayPulseSurplusDollars = roundUpAndPulseSkimReport.weeklyUnspentPulseSurplusDollars,
            currentNoWantStreakDays = noSpendStreakReport.currentNoWantStreakDays,
        )
        val activeSelectedYm = runCatching { YearMonth.parse(session.selectedMonthKey) }.getOrElse { YearMonth.now() }
        val trailing3MonthAutoTunerReport = com.geist.homekey.domain.FlagshipV52Engine.evaluateTrailing3MonthEnvelopeAutoTuner(
            allEligibleTransactions = eligibleTxs,
            categories = core.categories,
            goal = effectiveGoal,
            verifiedAvgMonthlyIncomeDollars = standings.avgMonthlyIncome,
            referenceMonth = activeSelectedYm,
        )

        val threeAccountSmartBudgetReport = com.geist.homekey.domain.FlagshipV53Engine.evaluateThreeAccountSmartBudgetAndTransfers(
            eligibleAccounts = diamondScope.eligibleAccounts,
            recurringBills = core.bills,
            detectedRecurringBills = detectedBills,
            monthTransactions = monthTxs,
            allEligibleTransactions = eligibleTxs,
            categories = core.categories,
            goal = effectiveGoal,
            selectedMonthKey = session.selectedMonthKey,
            strategyModeRaw = meta.settings["threeAccountStrategyMode"] ?: "BALANCED_DEBT_AND_SAVE",
            funAllowancePercentRaw = meta.settings["threeAccountFunAllowancePct"]?.toIntOrNull() ?: 15,
            starterEmergencyShieldRaw = meta.settings["threeAccountStarterShieldDollars"]?.toDoubleOrNull() ?: 1_000.0,
            rawRoleAssignmentsJson = meta.settings["threeAccountRoleAssignmentsJson"],
        )
        val wave1ThreeAccountAutopilot = com.geist.homekey.domain.FlagshipV54Engine.evaluateWave1ThreeAccountAutopilot(
            threeAcctReport = threeAccountSmartBudgetReport,
            allEligibleTransactions = eligibleTxs,
            recurringBills = core.bills,
            detectedRecurringBills = detectedBills,
            houseDeposits = core.deposits,
            categories = core.categories,
            goal = effectiveGoal,
            rawCheckedPaydayJson = meta.settings["payday3AcctCheckedJson"],
            customExtraInflowDollars = meta.settings["extraInflowCandidateDollars"]?.toDoubleOrNull() ?: 0.0,
            extraInflowFunRewardPercentRaw = meta.settings["extraInflowFunRewardPct"]?.toIntOrNull() ?: 15,
            rawSharedIousJson = meta.settings["sharedIouRecordsJson"],
        )
        val wave2DebtKillMastery = com.geist.homekey.domain.FlagshipV55Engine.evaluateWave2DebtKillMastery(
            threeAcctReport = threeAccountSmartBudgetReport,
            eligibleAccounts = diamondScope.eligibleAccounts,
            allEligibleTransactions = eligibleTxs,
            categories = core.categories,
            balanceTransferFeePercentRaw = meta.settings["balanceTransferFeePct"]?.toDoubleOrNull() ?: 3.0,
            balanceTransferPromoMonthsRaw = meta.settings["balanceTransferPromoMonths"]?.toIntOrNull() ?: 18,
            rawPromoCliffJson = meta.settings["promoAprCliffRecordsJson"],
            microPaymentCandidateRaw = meta.settings["debtMicroPayCandidateDollars"]?.toDoubleOrNull() ?: 50.0,
            rawAnnualFeeAuditsJson = meta.settings["annualFeeCardAuditsJson"],
        )
        val wave3SmartCheckbook = com.geist.homekey.domain.FlagshipV56Engine.evaluateWave3SmartCheckbook(
            eligibleAccounts = diamondScope.eligibleAccounts,
            allEligibleTransactions = eligibleTxs,
            categories = core.categories,
            selectedMonthKey = session.selectedMonthKey,
            rawReceiptOcrIndexJson = meta.settings["receiptOcrIndexJson"],
            receiptSearchQuery = meta.settings["receiptOcrSearchQuery"].orEmpty(),
            rawSharedIousJson = meta.settings["sharedIouRecordsJson"],
            rawFreeTrialAlarmsJson = meta.settings["freeTrialAlarmsJson"],
            rawBankBalanceOverride = meta.settings["discrepancyBankBalanceOverride"],
        )
        val wave4PaHouseHuntEdge = com.geist.homekey.domain.FlagshipV57Engine.evaluateWave4PaHouseHuntEdge(
            goal = effectiveGoal,
            eligibleAccounts = diamondScope.eligibleAccounts,
            evaluatedProperties = evaluatedProps,
            dualBuyerTourReport = dualBuyerTourScorecardReport,
            monthlyEssentialNeedsFloorDollars = threeAccountSmartBudgetReport.monthlyBillsTransferDollars,
            paTransferTaxBuyerPercent = paCountyClosingReport.effectiveBuyerTransferTaxPercent,
            rawRiskConfigJson = meta.settings["paPropertyRiskConfigJson"],
            rawUoFlaggedCsv = meta.settings["paUoFlaggedItemsCsv"],
            rawEscalationConfigJson = meta.settings["escalationOfferConfigJson"],
            rawFinalistIdsCsv = meta.settings["finalistHomeIdsCsv"],
            rawSolarConfigJson = meta.settings["paSolarEvaluatorConfigJson"],
            rawRoomNotesJson = meta.settings["roomTaggedTourNotesJson"],
        )
        val wave5WealthAndFreedom = com.geist.homekey.domain.FlagshipV60Engine.evaluateWave5WealthAndFreedom(
            goal = effectiveGoal,
            cashToClose = cash,
            eligibleAccounts = diamondScope.eligibleAccounts,
            recurringBills = core.bills,
            threeAcctReport = threeAccountSmartBudgetReport,
            smartCheckbookReport = smartCheckbookBudgetReport,
            homeownerGraduationReport = homeownerGraduationReport,
            liveMortgageEquityReport = liveMortgageEquityReport,
            wealthModeTabVisibleRaw = meta.settings["wealthModeTabVisible"] ?: "true",
            waterfallModeRaw = meta.settings["wealthWaterfallMode"] ?: "STRICT_WATERFALL",
            rawCustomWaterfallGoalsJson = meta.settings["customWaterfallGoalsJson"],
            rawPreTaxConfigJson = meta.settings["preTaxOptimizerConfigJson"],
            rawVehicleConfigJson = meta.settings["vehicleSinkingFundConfigJson"],
            rawIsolatedAssetsJson = meta.settings["isolatedWealthAssetsJson"],
            extraMortgagePrincipalPreviewDollars = meta.settings["timelineExtraMortgagePrincipalDollars"]?.toDoubleOrNull() ?: 0.0,
            referenceMonth = activeSelectedYm,
        )
        val wave6InflationDefense = com.geist.homekey.domain.FlagshipV61Engine.evaluateWave6InflationDefense(
            allEligibleTransactions = eligibleTxs,
            categories = core.categories,
            goal = effectiveGoal,
            cashToClose = cash,
            rawReceiptOcrIndexJson = meta.settings["receiptOcrIndexJson"],
            rawGroceryStapleLogJson = meta.settings["groceryStapleLogJson"],
            cookMealsShiftedPerWeekRaw = meta.settings["cookMealsShiftedPerWeek"]?.toIntOrNull() ?: 2,
            annualMilesDriven = meta.settings["vehicleAnnualMilesDriven"]?.toIntOrNull() ?: 12_500,
            raisePreviewPerPaycheckDollars = meta.settings["raisePreviewPerPaycheckDollars"]?.toDoubleOrNull() ?: 0.0,
            raiseLockPercentRaw = meta.settings["raiseLockToWealthPct"]?.toIntOrNull() ?: 80,
            selectedMonthKey = session.selectedMonthKey,
        )
        val wave7PaHomeownerOps = com.geist.homekey.domain.FlagshipV62Engine.evaluateWave7PaHomeownerOps(
            allEligibleTransactions = eligibleTxs,
            closedProfile = closedProfile,
            rawSeasonalMaintDoneCsv = meta.settings["paSeasonalMaintDoneCsv"],
            rawContractorBidsJson = meta.settings["paContractorBidsJson"],
            rawEnergy25cConfigJson = meta.settings["paEnergy25cConfigJson"],
            rawHomeInventoryJson = meta.settings["homeInventoryVaultJson"],
            rawAnnualTaxAppealJson = meta.settings["paAnnualTaxAppealConfigJson"],
        )
        val wave8PaTaxPrecision = com.geist.homekey.domain.FlagshipV63Engine.evaluateWave8PaTaxPrecision(
            allEligibleTransactions = eligibleTxs,
            categories = core.categories,
            rawTaxConfigJson = meta.settings["paTaxWithholdingConfigJson"],
            rawHsaVaultJson = meta.settings["hsaMedicalVaultJson"],
            rawCharitableJson = meta.settings["charitableDonationsJson"],
            fallbackGrossAnnualIncome = effectiveGoal.grossAnnualIncome.takeIf { it > 0.0 }
                ?: (standings.avgMonthlyIncome * 12.0),
            fallbackLocalEitPct = meta.settings["paTargetLocalEitPct"]?.toDoubleOrNull() ?: 1.0,
            form1098MortgageInterestDollars = homeownerTaxShieldReport.deductibleForm1098InterestDollars,
            deductibleSaltDollars = homeownerTaxShieldReport.deductibleSaltDollars,
            taxYearOverride = taxYear1099Report.taxYear,
        )
        val dynamicPixelShortcuts = com.geist.homekey.domain.FlagshipV53Engine.evaluateContextSmartShortcuts(
            hasActivePaydayBanner = paydayRoutineReport.isActiveBanner,
            isHomeownerModeActive = isHomeownerGraduated,
            hasActiveDebts = threeAccountSmartBudgetReport.activeDebts.isNotEmpty(),
            hasSavedProperties = savedProps.any { !it.id.startsWith("prop_sample_") },
        )
        com.geist.homekey.util.DynamicLauncherShortcutHelper.syncContextSmartShortcuts(
            application,
            dynamicPixelShortcuts,
        )
        val rollingVaultSnapshots = if (session.rollingSnapshotsVersion >= 0) {
            com.geist.homekey.util.RollingVaultSnapshotManager.listSnapshots(application)
        } else {
            emptyList()
        }

        val dirtyEdits = meta.settings["dirtyOfflineEdits"]?.toIntOrNull() ?: 0
        val wave9PixelVoiceWidgetWatch = com.geist.homekey.domain.FlagshipV64Engine.evaluateWave9PixelVoiceWidgetWatch(
            lastVoiceTranscript = meta.settings["lastVoiceTranscript"],
            clipboardOptInEnabled = meta.settings["clipboardQuickTestEnabled"] == "true",
            lastInspectedClipboardText = meta.settings["lastInspectedClipboardText"],
            watchHapticsEnabled = meta.settings["watchGentleHapticsEnabled"] != "false",
            themeMode = meta.settings["theme"] ?: "system",
            goal = effectiveGoal,
            activeMortgageRatePercent = mortgage.interestRatePercent,
            eligibleAccounts = diamondScope.eligibleAccounts,
            allEligibleTransactions = eligibleTxs,
            categories = core.categories,
            recurringBills = core.bills,
            houseDeposits = core.deposits,
            threeAcctReport = threeAccountSmartBudgetReport,
            wave1Autopilot = wave1ThreeAccountAutopilot,
            rollingSnapshotCount = rollingVaultSnapshots.size,
            pendingOfflineSyncCount = maxOf(meta.pendingSyncCount, dirtyEdits),
            diamondOnlyModeEnabled = meta.settings["diamondOnlyMode"] != "false",
            privacyBlur = meta.settings["privacyBlurEnabled"] == "true",
        )
        val localPhoneLanIp = com.geist.homekey.wear.PhoneWatchSyncServer.discoverLocalLanIp()
        val wave10DigitalTwinMajor = com.geist.homekey.domain.FlagshipV70Engine.evaluateWave10DigitalTwinMajor(
            goal = effectiveGoal,
            cashToClose = cash,
            eligibleAccounts = diamondScope.eligibleAccounts,
            allEligibleTransactions = eligibleTxs,
            monthTransactions = monthTxs,
            categories = core.categories,
            savedProperties = savedProps,
            threeAcctReport = threeAccountSmartBudgetReport,
            smartCheckbookReport = smartCheckbookBudgetReport,
            homeownerGraduationReport = homeownerGraduationReport,
            liveMortgageEquityReport = liveMortgageEquityReport,
            azeoReport = azeoStatementTimingReport,
            wave5Wealth = wave5WealthAndFreedom,
            selectedScenarioKey = meta.settings["digitalTwinScenarioKey"] ?: "BASELINE",
            rawWhatIfConfigJson = meta.settings["whatIfLifeDecisionConfigJson"],
            rawLocalMoneyRulesJson = meta.settings["localAutopilotMoneyRulesJson"],
            localPhoneLanIp = localPhoneLanIp,
            partnerPixelIp = meta.settings["p2pPartnerPixelIp"].orEmpty(),
            hasP2pPassphraseConfigured = meta.settings["p2pHouseholdSyncPassphrase"].orEmpty().trim().length >= 4,
            lastP2pSyncSummary = meta.settings["p2pLastSyncSummary"].orEmpty(),
            selectedMonthKey = session.selectedMonthKey,
        )
        val wave11CleanVisuals = com.geist.homekey.domain.FlagshipV72Engine.evaluateWave11CleanVisuals(
            settings = meta.settings,
            currentLiquidCashDollars = standings.totalLiquidCash,
            selectedMonthKey = session.selectedMonthKey,
            monthlyBudgetTargetDollars = budgetSummary.totalCategoryBudgeted,
            allEligibleTransactions = eligibleTxs,
            monthTransactions = monthTxs,
        )
        val savedWorkspaceMode = when (meta.settings["activeWorkspaceMode"]) {
            "HOMEOWNER" -> if (isHomeownerGraduated) WorkspaceMode.HOMEOWNER else WorkspaceMode.HOMEBUYER
            "HOMEBUYER" -> WorkspaceMode.HOMEBUYER
            "WEALTH" -> WorkspaceMode.WEALTH
            else -> WorkspaceMode.DAILY_MONEY
        }
        val effectiveWorkspaceMode = session.workspaceModeOverride ?: savedWorkspaceMode
        val effectiveTab = session.activeTab

        HomeKeyUiState(
            activeTab = effectiveTab,
            quickLogRequestedType = session.quickLogRequestedType,
            selectedMonthKey = session.selectedMonthKey,
            isOnline = meta.isOnline,
            pendingOfflineSyncCount = maxOf(meta.pendingSyncCount, dirtyEdits),
            houseGoal = effectiveGoal,
            financialAccounts = meta.financialAccounts,
            savedProperties = savedProps,
            categories = core.categories,
            monthTransactions = monthTxs,
            allTransactionsCount = eligibleTxs.size,
            checkbookReport = checkbookReport,
            detectedRecurringBills = detectedBills,
            recurringBills = core.bills,
            houseDeposits = core.deposits,
            googleAccounts = meta.accountsOrEmpty(),
            settings = meta.settings,
            diamondScope = diamondScope,
            evaluatedProperties = evaluatedProps,
            sharedListingDraft = session.sharedListingDraft,
            billCalendarReport = billCalReport,
            paycheckSplitPlan = paycheckPlan,
            ficoAndUnderwriting = ficoReport,
            postClosingStressTest = stressReport,
            whereIStand = standings,
            cashToClose = cash,
            baselineTimeline = timeline,
            monthlyBudget = budgetSummary,
            simulatorControls = session.simulator,
            cutbackSimulation = simResult,
            mortgagePlayground = session.mortgagePlay,
            mortgageBreakdown = mortgage,
            virtualBuckets = virtualBuckets,
            coachMessages = session.coachMessages,
            coachBusy = session.coachBusy,
            scannedLoanEstimate = session.scannedLoanEstimate,
            quickScannerRequestedMode = session.quickScannerRequestedMode,
            thirtyDayForecast = thirtyDayForecast,
            spendWatchdog = spendWatchdog,
            paAssistanceReport = paAssistanceReport,
            closingCountdownReport = closingCountdownReport,
            debtToDtiReport = debtToDtiReport,
            multiMonthWrapped = multiMonthWrapped,
            reconciledMonthsMap = reconciledMonthsMap,
            paydayRoutineReport = paydayRoutineReport,
            annualSinkingFundReport = annualSinkingFundReport,
            pmiDropOffReport = pmiDropOffReport,
            biWeeklyAmortizationReport = biWeeklyAmortizationReport,
            allTimeCheckbookEntries = allTimeCheckbookReport.entries,
            coolingOffVaultSummary = coolingOffSummary,
            afterKeysHomeownerReport = afterKeysReport,
            paCountyClosingReport = paCountyClosingReport,
            subscriptionCommandReport = subscriptionCommandReport,
            heatMapAndBalancerReport = heatMapAndBalancerReport,
            underwritingSeasonedReport = underwritingSeasonedReport,
            paOfferAndGapReport = paOfferAndGapReport,
            threePaycheckAndWindfallReport = threePaycheckAndWindfallReport,
            organizationTrendsAndCapsReport = organizationTrendsAndCapsReport,
            dayOneMoveInReport = dayOneMoveInReport,
            weeklyPulseAndRateWatchReport = weeklyPulseAndRateWatchReport,
            requestedSectionKey = session.requestedSectionKey,
            leaseVsClosingReport = leaseVsClosingReport,
            refinanceBreakEvenReport = refinanceBreakEvenReport,
            inspectionNegotiationReport = inspectionNegotiationReport,
            noSpendStreakReport = noSpendStreakReport,
            paHomesteadAndEscrowReport = paHomesteadAndEscrowReport,
            pendingFloatReport = pendingFloatReport,
            payPeriodSlicerReport = payPeriodSlicerReport,
            recurringBillAutoMatchReport = recurringBillAutoMatchReport,
            smartRefundReport = smartRefundReport,
            hysaDailyInterestReport = hysaDailyInterestReport,
            loanProgramShowdownReport = loanProgramShowdownReport,
            underwritingRedFlagReport = underwritingRedFlagReport,
            earnestMoneyWireReport = earnestMoneyWireReport,
            marginalCapitalRoiReport = marginalCapitalRoiReport,
            rateLockPlannerReport = rateLockPlannerReport,
            underwritingDocTrackerReport = underwritingDocTrackerReport,
            paClrAppealReport = paClrAppealReport,
            paLocalEitReport = paLocalEitReport,
            paHeatingWaterReport = paHeatingWaterReport,
            paCommuteReport = paCommuteReport,
            listingDomLeverageReport = listingDomLeverageReport,
            unifiedTrueLocationCostReport = unifiedTrueLocationCostReport,
            seasonalCurveReport = seasonalCurveReport,
            organizationMergeReport = organizationMergeReport,
            annualSubGraderReport = annualSubGraderReport,
            installmentRadarReport = installmentRadarReport,
            taxYear1099Report = taxYear1099Report,
            tridCdAuditReport = tridCdAuditReport,
            paMovingUtilityAndTankReport = paMovingUtilityAndTankReport,
            exactClosingWireReport = exactClosingWireReport,
            paContingencyShieldReport = paContingencyShieldReport,
            ho3InsuranceComparatorReport = ho3InsuranceComparatorReport,
            finalWalkthroughReport = finalWalkthroughReport,
            debtEliminationShowdownReport = debtEliminationShowdownReport,
            azeoStatementTimingReport = azeoStatementTimingReport,
            homeFundLiquidityTierReport = homeFundLiquidityTierReport,
            dualEmergencyRunwayReport = dualEmergencyRunwayReport,
            roundUpAndPulseSkimReport = roundUpAndPulseSkimReport,
            verifiedNetWorthCurveReport = verifiedNetWorthCurveReport,
            homeownerGraduationReport = homeownerGraduationReport,
            liveMortgageEquityReport = liveMortgageEquityReport,
            escrowShortageReport = escrowShortageReport,
            homeSystemsCapExReport = homeSystemsCapExReport,
            capitalImprovementsReport = capitalImprovementsReport,
            homeownerTaxShieldReport = homeownerTaxShieldReport,
            closedLoanRefiAutopilotReport = closedLoanRefiAutopilotReport,
            equitableHouseholdSplitReport = equitableHouseholdSplitReport,
            dualBuyerTourScorecardReport = dualBuyerTourScorecardReport,
            familyGiftReport = familyGiftReport,
            monthlyGuidedCheckInReport = monthlyGuidedCheckInReport,
            privacySafeMilestoneReport = privacySafeMilestoneReport,
            paystubW2IncomeReport = paystubW2IncomeReport,
            offlineCheckbookQueryAnswer = offlineCheckbookQueryAnswer,
            paSellerDisclosureOcrReport = paSellerDisclosureOcrReport,
            weeklyThreeSmartMovesReport = weeklyThreeSmartMovesReport,
            trailing3MonthAutoTunerReport = trailing3MonthAutoTunerReport,
            threeAccountSmartBudgetReport = threeAccountSmartBudgetReport,
            wave1ThreeAccountAutopilot = wave1ThreeAccountAutopilot,
            wave2DebtKillMastery = wave2DebtKillMastery,
            wave3SmartCheckbook = wave3SmartCheckbook,
            wave4PaHouseHuntEdge = wave4PaHouseHuntEdge,
            smartCheckbookBudgetReport = smartCheckbookBudgetReport,
            wave5WealthAndFreedom = wave5WealthAndFreedom,
            wave6InflationDefense = wave6InflationDefense,
            wave7PaHomeownerOps = wave7PaHomeownerOps,
            wave8PaTaxPrecision = wave8PaTaxPrecision,
            wave9PixelVoiceWidgetWatch = wave9PixelVoiceWidgetWatch,
            wave10DigitalTwinMajor = wave10DigitalTwinMajor,
            wave11CleanVisuals = wave11CleanVisuals,
            rollingVaultSnapshots = rollingVaultSnapshots,
            dynamicPixelShortcuts = dynamicPixelShortcuts,
            activeWorkspaceMode = effectiveWorkspaceMode,
            requestedToolKey = session.requestedToolKey,
            phoneLanIp = localPhoneLanIp,
            watchSyncStatusLabel = com.geist.homekey.wear.PhoneWatchSyncServer.getLastWatchSyncLabel(),
            cloudState = session.cloud,
            googleHubState = session.googleHub,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeKeyUiState(),
    )

    private fun MetaDbSnapshot.accountsOrEmpty() = googleAccounts

    init {
        // Start local LAN HTTP bridge on port 19519 for Pixel Watch 4 companion app, tile & complication
        com.geist.homekey.wear.PhoneWatchSyncServer.ensureStarted(application)
        // Load offline Pixel Google Calendar immediately on launch
        refreshGoogleCalendarAndGmail(silent = true, includeRemoteApis = false)
        // Auto-calibrate budget envelopes from real Checkbook history if still on initial seed/zero defaults
        viewModelScope.launch(Dispatchers.IO) {
            maybeAutoBuildSmartCheckbookBudgetInternal()
        }
        // One-time v1.6.1 cleanup: remove any events HomeKey previously auto-inserted into Google Calendar
        viewModelScope.launch(Dispatchers.IO) {
            if (dao.getSettingValue("homeKeyCalendarCleanupV161Done") != "true") {
                val hasPerms = GoogleWorkspaceBridge.hasCalendarReadPermission(getApplication()) &&
                    GoogleWorkspaceBridge.hasCalendarWritePermission(getApplication())
                if (hasPerms || dao.getAllGoogleAccounts().any { it.accessToken.isNotBlank() }) {
                    removeAllHomeKeyCalendarEvents(silent = true)
                    dao.upsertSetting(AppSettingEntity("homeKeyCalendarCleanupV161Done", "true"))
                }
            }
        }

        viewModelScope.launch(Dispatchers.IO) {
            var wasOnline = false
            CloudSyncManager.observeOnlineStatus(getApplication()).collect { online ->
                if (online && !wasOnline) {
                    val dirty = dao.getSettingValue("dirtyOfflineEdits")?.toIntOrNull() ?: 0
                    if (dirty > 0) {
                        scheduleAutoCloudBackup(immediate = true)
                    }
                    if (dao.getSettingValue("cachedLiveRateDate").isNullOrBlank()) {
                        fetchLiveMortgageRates(applyImmediately = false, silent = true)
                    }
                    // Auto-refresh Plaid linked banks quietly on launch when online
                    val plaidItems = LiveBankConnectorClient.parseSavedPlaidItems(
                        dao.getSettingValue("plaidLinkedItemsJson")
                    )
                    if (plaidItems.isNotEmpty()) {
                        refreshLinkedBankFeeds(silent = true)
                    }
                    // Auto-refresh linked Gmail inboxes & Google Calendars when online
                    if (dao.getAllGoogleAccounts().isNotEmpty()) {
                        refreshGoogleCalendarAndGmail(silent = true, includeRemoteApis = true)
                    }
                    // Auto-check GitHub Releases on launch like Geist Command Center & Sideline Family
                    checkForAppUpdate(silent = true)
                }
                wasOnline = online
            }
        }
    }

    // Navigation, Mode Switcher & Deep Links
    fun setWorkspaceMode(mode: WorkspaceMode) {
        val currentTab = uiState.value.activeTab
        val nextTab = if (currentTab.belongsToMode() == mode) {
            currentTab
        } else {
            when (mode) {
                WorkspaceMode.DAILY_MONEY -> AppTab.STANDINGS
                WorkspaceMode.HOMEBUYER -> AppTab.HOME_FUND
                WorkspaceMode.HOMEOWNER -> AppTab.HOMEOWNER_EQUITY
                WorkspaceMode.WEALTH -> AppTab.WEALTH_OVERVIEW
            }
        }
        _session.value = _session.value.copy(
            activeTab = nextTab,
            workspaceModeOverride = mode,
            hasUserChosenTab = true,
        )
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertSetting(AppSettingEntity("activeWorkspaceMode", mode.name))
        }
    }

    fun selectTab(tab: AppTab) {
        val targetMode = tab.belongsToMode()
        _session.value = _session.value.copy(
            activeTab = tab,
            workspaceModeOverride = targetMode,
            hasUserChosenTab = true,
        )
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertSetting(AppSettingEntity("activeWorkspaceMode", targetMode.name))
        }
    }

    fun openMoneyTool(toolKey: String) {
        _session.value = _session.value.copy(
            activeTab = AppTab.MONEY_TOOLS,
            workspaceModeOverride = WorkspaceMode.DAILY_MONEY,
            hasUserChosenTab = true,
            requestedToolKey = toolKey,
        )
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertSetting(AppSettingEntity("activeWorkspaceMode", WorkspaceMode.DAILY_MONEY.name))
        }
    }

    fun openBuyerTool(toolKey: String) {
        val inHomeowner = uiState.value.activeWorkspaceMode == WorkspaceMode.HOMEOWNER
        val targetTab = if (inHomeowner) AppTab.HOMEOWNER_TOOLS else AppTab.BUYER_TOOLS
        val targetMode = if (inHomeowner) WorkspaceMode.HOMEOWNER else WorkspaceMode.HOMEBUYER
        _session.value = _session.value.copy(
            activeTab = targetTab,
            workspaceModeOverride = targetMode,
            hasUserChosenTab = true,
            requestedToolKey = toolKey,
        )
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertSetting(AppSettingEntity("activeWorkspaceMode", targetMode.name))
        }
    }

    fun consumeRequestedToolKey() {
        if (_session.value.requestedToolKey != null) {
            _session.value = _session.value.copy(requestedToolKey = null)
        }
    }

    fun requestQuickLog(type: String?) {
        _session.value = _session.value.copy(quickLogRequestedType = type)
    }

    fun requestQuickScanner(mode: String?) {
        _session.value = _session.value.copy(quickScannerRequestedMode = mode)
    }

    fun handleDeepLink(uri: Uri?) {
        if (uri == null) return
        if (uri.scheme == "com.geist.homekey") {
            if (uri.host == "oauth2redirect" || uri.path == "/oauth2redirect") {
                handleOAuthCallback(uri)
                return
            }
            when (uri.host) {
                "tab" -> {
                    val name = uri.lastPathSegment.orEmpty().uppercase()
                    runCatching { AppTab.valueOf(name) }.onSuccess { selectTab(it) }
                }
                "quick" -> {
                    val type = uri.lastPathSegment.orEmpty().uppercase()
                    if (type in setOf("EXPENSE", "INCOME", "HOUSE_DEPOSIT")) {
                        if (type == "HOUSE_DEPOSIT") selectTab(AppTab.HOME_FUND) else selectTab(AppTab.CHECKBOOK)
                        requestQuickLog(type)
                    }
                }
                "scan" -> {
                    val mode = uri.lastPathSegment.orEmpty().uppercase()
                    if (mode in setOf("RECEIPT", "LOAN_ESTIMATE")) {
                        if (mode == "LOAN_ESTIMATE") openBuyerTool("LOAN_ESTIMATE") else selectTab(AppTab.CHECKBOOK)
                        requestQuickScanner(mode)
                    }
                }
                "tool" -> {
                    val toolKey = uri.lastPathSegment.orEmpty().uppercase()
                    if (toolKey.isNotBlank()) {
                        val buyerKeys = setOf(
                            "PA_CLR_SCHOOL_TAX", "PA_LOCATION_STUDIO", "PA_PHFA_HOMESTEAD",
                            "PA_SELLER_DISCLOSURE_OCR", "PAYSTUB_W2_OCR_VERIFIER", "THREE_WAY_DEBT_DTI",
                            "AZEO_STATEMENT_FICO", "LIVE_RATE_WATCH", "POINTS_VS_DOWN_ROI",
                            "RATE_LOCK_PLANNER", "LOAN_ESTIMATE", "INSPECTION_BRI",
                            "LEASE_VS_CLOSING", "MOVE_IN_EQUIPMENT", "TRID_CD_AUDITOR",
                            "EXACT_CLOSING_WIRE", "PA_CONTINGENCY_SHIELD", "HO3_INSURANCE_COMPARATOR",
                            "FINAL_WALKTHROUGH_PUNCHLIST", "PA_UTILITY_AND_TANK", "HOME_LIQUIDITY_TIERING",
                            "SAVE_FASTER_SIMULATOR", "AFTER_KEYS_BUDGET", "PMI_BIWEEKLY_REFI",
                            "HOMEOWNER_GRADUATION_SWITCH", "HOMEOWNER_LIVE_PRINCIPAL_PMI",
                            "HOMEOWNER_ESCROW_RADAR", "HOMEOWNER_SYSTEMS_CAPEX",
                            "HOMEOWNER_BASIS_WARRANTY", "HOMEOWNER_TAX_SHIELD_1098",
                            "HOMEOWNER_REFI_AUTOPILOT", "EQUITABLE_HOUSEHOLD_SPLIT",
                            "DUAL_BUYER_TOUR_SCORECARD", "FAMILY_GIFT_TRACKER",
                            "ENCRYPTED_SHORTLIST_SHARE", "PRIVACY_SAFE_MILESTONES",
                            "BALANCE_TRANSFER_BREAK_EVEN_V55",
                            "PA_HOUSE_HUNT_EDGE_V57", "PA_AGE_RISK_RESERVE_V57",
                            "PA_MUNICIPAL_UO_V57", "ESCALATION_VS_ASSIST_V57",
                            "FINALIST_HOME_MATRIX_V57", "PA_SOLAR_EVALUATOR_V57",
                            "ROOM_TOUR_ORGANIZER_V57",
                            "PA_HOMEOWNER_OPS_SUITE_V62", "PA_SEASONAL_MAINT_V62",
                            "PA_UTILITY_LEAK_DETECTOR_V62", "PA_CONTRACTOR_HICPA_V62",
                            "PA_ENERGY_25C_ROI_V62", "HO3_INVENTORY_VAULT_V62",
                            "PA_ANNUAL_TAX_APPEAL_V62",
                        )
                        if (toolKey in buyerKeys) {
                            openBuyerTool(toolKey)
                        } else {
                            openMoneyTool(toolKey)
                        }
                    }
                }
                "section" -> {
                    when (uri.lastPathSegment.orEmpty().uppercase()) {
                        "GUARDRAILS" -> {
                            selectTab(AppTab.STANDINGS)
                            _session.value = _session.value.copy(requestedSectionKey = "DASHBOARD")
                        }
                        "CHECKBOOK_ORGS" -> {
                            selectTab(AppTab.CHECKBOOK)
                            _session.value = _session.value.copy(requestedSectionKey = "ORGANIZATIONS")
                        }
                        "BILLS" -> {
                            selectTab(AppTab.BUDGET)
                            _session.value = _session.value.copy(requestedSectionKey = "BILLS")
                        }
                    }
                }
            }
            return
        }
        if (uri.scheme?.startsWith("com.googleusercontent.apps.") == true) {
            handleOAuthCallback(uri)
        }
    }

    fun consumeRequestedSection() {
        if (_session.value.requestedSectionKey != null) {
            _session.value = _session.value.copy(requestedSectionKey = null)
        }
    }

    fun shiftSelectedMonth(deltaMonths: Long) {
        val current = runCatching { YearMonth.parse(_session.value.selectedMonthKey) }.getOrElse { YearMonth.now() }
        _session.value = _session.value.copy(
            selectedMonthKey = current.plusMonths(deltaMonths).toString()
        )
    }

    // Linked Financial Accounts Management
    fun saveFinancialAccount(
        existingId: String?,
        institutionName: String,
        accountName: String,
        maskLast4: String,
        accountType: String,
        currentBalance: Double,
        creditLimitOrOriginal: Double,
        aprPercent: Double,
        minimumMonthlyPayment: Double,
        includeInHouseFund: Boolean,
        includeInBudgetOverride: Boolean? = null,
    ) {
        if (accountName.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val id = existingId ?: "acct_${UUID.randomUUID().toString().take(10)}"
            val existing = dao.getAllFinancialAccounts().firstOrNull { it.id == id }
            val cleanInst = institutionName.trim().ifBlank { "Diamond Credit Union" }
            val cleanName = accountName.trim()
            val diamondOnly = dao.getSettingValue("diamondOnlyMode") != "false"
            val isDiamond = cleanInst.contains("diamond", ignoreCase = true) ||
                cleanName.contains("diamond", ignoreCase = true)
            val resolvedIncludeInBudget = includeInBudgetOverride
                ?: existing?.includeInBudgetAndCash
                ?: (if (diamondOnly) isDiamond else true)
            val stamp = LocalTime.now().format(DateTimeFormatter.ofPattern("h:mm a"))
            dao.upsertFinancialAccount(
                FinancialAccountEntity(
                    id = id,
                    institutionName = cleanInst,
                    accountName = cleanName,
                    maskLast4 = maskLast4.trim().takeLast(4),
                    accountType = accountType,
                    currentBalance = currentBalance.coerceAtLeast(0.0),
                    creditLimitOrOriginalPrincipal = creditLimitOrOriginal.coerceAtLeast(0.0),
                    aprPercent = aprPercent.coerceAtLeast(0.0),
                    minimumMonthlyPayment = minimumMonthlyPayment.coerceAtLeast(0.0),
                    connectionSource = existing?.connectionSource ?: "MANUAL",
                    externalAccountId = existing?.externalAccountId.orEmpty(),
                    includeInHouseFund = resolvedIncludeInBudget && (includeInHouseFund || accountType == "HOUSE_HYSA"),
                    includeInBudgetAndCash = resolvedIncludeInBudget,
                    lastSyncedLabel = if (!resolvedIncludeInBudget) "Excluded from Diamond Vault" else "Updated at $stamp",
                    updatedAt = now,
                )
            )
            syncHouseGoalFromLinkedAccountsInternal()
            markDirtyAndSync()
        }
    }

    fun deleteFinancialAccount(accountId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.deleteFinancialAccount(accountId)
            syncHouseGoalFromLinkedAccountsInternal()
            markDirtyAndSync()
        }
    }

    private suspend fun syncHouseGoalFromLinkedAccountsInternal() {
        val allAccounts = dao.getAllFinancialAccounts()
        val diamondOnly = dao.getSettingValue("diamondOnlyMode") != "false"
        val accounts = allAccounts.filter { HomeBuyerPowerTools.isAccountEligibleForMoney(it, diamondOnly) }
        val houseAccts = accounts.filter { it.accountType == "HOUSE_HYSA" || it.includeInHouseFund }
        val debtAccts = accounts.filter { it.accountType == "CREDIT_CARD" || it.accountType == "LOAN" }
        val totalDebtMinimums = debtAccts.sumOf { it.minimumMonthlyPayment.coerceAtLeast(0.0) }
        val bestHysaApy = houseAccts.maxOfOrNull { it.aprPercent } ?: 0.0

        val goal = dao.getHouseGoal() ?: return
        var changed = false
        var updated = goal
        if (houseAccts.isNotEmpty()) {
            val sumHouse = houseAccts.sumOf { it.currentBalance }
            if (kotlin.math.abs(sumHouse - updated.currentSavedAmount) >= 0.5) {
                updated = updated.copy(currentSavedAmount = sumHouse)
                changed = true
            }
            if (bestHysaApy > 0.5 && kotlin.math.abs(bestHysaApy - updated.hysaApyPercent) >= 0.05) {
                updated = updated.copy(hysaApyPercent = bestHysaApy)
                changed = true
            }
        }
        if (totalDebtMinimums > 0.0 && kotlin.math.abs(totalDebtMinimums - updated.existingMonthlyDebts) >= 0.5) {
            updated = updated.copy(existingMonthlyDebts = totalDebtMinimums)
            changed = true
        }
        if (changed) {
            dao.upsertHouseGoal(updated.copy(updatedAt = System.currentTimeMillis()))
        }
        recordVerifiedNetWorthCheckpointFromAccountsInternal(accounts, "Verified Sync")
        maybeAutoBuildSmartCheckbookBudgetInternal()
    }

    private suspend fun recordVerifiedNetWorthCheckpointFromAccountsInternal(
        eligibleAccounts: List<FinancialAccountEntity>,
        sourceLabel: String,
    ) {
        if (eligibleAccounts.none { !it.id.endsWith("_sample") }) return
        val liquidTypes = setOf("CHECKING", "HOUSE_HYSA", "EMERGENCY_SAVINGS")
        val debtTypes = setOf("CREDIT_CARD", "LOAN")
        val liquidCash = eligibleAccounts.filter { it.accountType in liquidTypes }
            .sumOf { it.currentBalance.coerceAtLeast(0.0) }
        val houseCash = eligibleAccounts.filter { it.accountType == "HOUSE_HYSA" || it.includeInHouseFund }
            .sumOf { it.currentBalance.coerceAtLeast(0.0) }
        val totalDebt = eligibleAccounts.filter { it.accountType in debtTypes }
            .sumOf { it.currentBalance.coerceAtLeast(0.0) }
        val updatedJson = com.geist.homekey.domain.FlagshipV410Engine.upsertNetWorthCheckpointJson(
            existingRawJson = dao.getSettingValue("verifiedNetWorthHistoryJson"),
            dateIso = LocalDate.now().toString(),
            liquidCashDollars = liquidCash,
            houseCashDollars = houseCash,
            totalDebtDollars = totalDebt,
            sourceLabel = sourceLabel,
        )
        dao.upsertSetting(AppSettingEntity("verifiedNetWorthHistoryJson", updatedJson))
    }

    // 1. Official Plaid Bank Linking (In-App Plaid Link Modal, Chrome Hosted OAuth, & Sandbox Instant Demo)
    fun launchInAppPlaidLink(environment: String, clientId: String, secret: String) {
        val cleanEnv = environment.trim().ifBlank { "production" }
        val cleanId = clientId.trim().ifBlank { com.geist.homekey.network.PlaidBuildDefaults.defaultClientId() }
        val cleanSec = secret.trim().ifBlank { com.geist.homekey.network.PlaidBuildDefaults.defaultSecret() }
        if (cleanId.isBlank() || cleanSec.isBlank()) {
            postBanner("Enter your Plaid client_id and secret first.")
            return
        }
        setBankSyncing(true, "Creating secure Plaid Link token...")
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertSettings(
                listOf(
                    AppSettingEntity("plaidEnvironment", cleanEnv),
                    AppSettingEntity("plaidClientId", cleanId),
                    AppSettingEntity("plaidSecret", cleanSec),
                )
            )
            var resolvedEnv = cleanEnv
            var autoSwitchedNote = ""
            var tokenResult = LiveBankConnectorClient.createPlaidLinkToken(
                clientId = cleanId,
                secret = cleanSec,
                environment = cleanEnv,
            )
            val firstErr = tokenResult.exceptionOrNull()?.message.orEmpty()
            if (tokenResult.isFailure && firstErr.contains("INVALID_API_KEYS", ignoreCase = true)) {
                val altEnv = if (cleanEnv == "production") "sandbox" else "production"
                val retryResult = LiveBankConnectorClient.createPlaidLinkToken(
                    clientId = cleanId,
                    secret = cleanSec,
                    environment = altEnv,
                )
                if (retryResult.isSuccess) {
                    resolvedEnv = altEnv
                    tokenResult = retryResult
                    dao.upsertSetting(AppSettingEntity("plaidEnvironment", altEnv))
                    autoSwitchedNote = "Auto-detected Plaid ${altEnv.replaceFirstChar { it.uppercase() }} key."
                }
            }

            tokenResult.fold(
                onSuccess = { session ->
                    dao.upsertSetting(AppSettingEntity("plaidPendingLinkToken", session.linkToken))
                    _session.value = _session.value.copy(
                        cloud = _session.value.cloud.copy(
                            isBankSyncing = false,
                            activePlaidLinkSession = session.copy(environment = resolvedEnv),
                            statusBanner = autoSwitchedNote,
                        )
                    )
                },
                onFailure = { err ->
                    setBankSyncing(false, "Plaid Link token error: ${err.message}")
                }
            )
        }
    }

    fun dismissPlaidLinkModal(errorMessage: String? = null) {
        _session.value = _session.value.copy(
            cloud = _session.value.cloud.copy(
                activePlaidLinkSession = null,
                statusBanner = errorMessage?.takeIf { it.isNotBlank() }?.let { "Plaid Link: $it" }
                    ?: _session.value.cloud.statusBanner,
            )
        )
    }

    fun completePlaidPublicTokenExchange(publicToken: String, institutionName: String) {
        _session.value = _session.value.copy(
            cloud = _session.value.cloud.copy(
                activePlaidLinkSession = null,
                isBankSyncing = true,
                statusBanner = "Exchanging Plaid public token & syncing $institutionName...",
            )
        )
        viewModelScope.launch(Dispatchers.IO) {
            val env = dao.getSettingValue("plaidEnvironment")?.ifBlank { "production" } ?: "production"
            val clientId = dao.getSettingValue("plaidClientId").orEmpty()
                .ifBlank { com.geist.homekey.network.PlaidBuildDefaults.defaultClientId() }
            val secret = dao.getSettingValue("plaidSecret").orEmpty()
                .ifBlank { com.geist.homekey.network.PlaidBuildDefaults.defaultSecret() }
            dao.upsertSetting(AppSettingEntity("plaidPendingLinkToken", ""))

            LiveBankConnectorClient.exchangePlaidPublicToken(
                clientId = clientId,
                secret = secret,
                environment = env,
                publicToken = publicToken,
                institutionName = institutionName,
            ).fold(
                onSuccess = { newItem ->
                    val existingItems = LiveBankConnectorClient.parseSavedPlaidItems(
                        dao.getSettingValue("plaidLinkedItemsJson")
                    )
                    val isFirstRealBank = existingItems.isEmpty()
                    val mergedItems = existingItems.filterNot {
                        it.itemId == newItem.itemId || it.institutionName.equals(newItem.institutionName, ignoreCase = true)
                    } + newItem
                    dao.upsertSetting(
                        AppSettingEntity("plaidLinkedItemsJson", LiveBankConnectorClient.serializePlaidItems(mergedItems))
                    )

                    syncSinglePlaidItemWithInitialRetry(
                        clientId = clientId,
                        secret = secret,
                        item = newItem,
                        removeSampleDataFirst = isFirstRealBank,
                    )
                },
                onFailure = { err ->
                    setBankSyncing(false, "Plaid token exchange failed: ${err.message}")
                }
            )
        }
    }

    fun connectPlaidSandboxDemoBank(clientId: String, secret: String) {
        val cleanId = clientId.trim().ifBlank { com.geist.homekey.network.PlaidBuildDefaults.defaultClientId() }
        val cleanSec = secret.trim().ifBlank { com.geist.homekey.network.PlaidBuildDefaults.defaultSecret() }
        if (cleanId.isBlank() || cleanSec.isBlank()) return
        setBankSyncing(true, "Creating Plaid Sandbox demo bank connection...")
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertSettings(
                listOf(
                    AppSettingEntity("plaidEnvironment", "sandbox"),
                    AppSettingEntity("plaidClientId", cleanId),
                    AppSettingEntity("plaidSecret", cleanSec),
                )
            )
            LiveBankConnectorClient.createPlaidSandboxPublicToken(cleanId, cleanSec).fold(
                onSuccess = { publicToken ->
                    completePlaidPublicTokenExchange(publicToken, "First Platypus Bank (Plaid Sandbox)")
                },
                onFailure = { err ->
                    setBankSyncing(false, "Plaid Sandbox error: ${err.message}")
                }
            )
        }
    }

    fun tryClaimPendingChromePlaidSession(silent: Boolean = true) {
        viewModelScope.launch(Dispatchers.IO) {
            val pendingLinkToken = dao.getSettingValue("plaidPendingLinkToken").orEmpty()
            if (pendingLinkToken.isBlank()) return@launch
            val env = dao.getSettingValue("plaidEnvironment")?.ifBlank { "production" } ?: "production"
            val clientId = dao.getSettingValue("plaidClientId").orEmpty()
                .ifBlank { com.geist.homekey.network.PlaidBuildDefaults.defaultClientId() }
            val secret = dao.getSettingValue("plaidSecret").orEmpty()
                .ifBlank { com.geist.homekey.network.PlaidBuildDefaults.defaultSecret() }
            if (clientId.isBlank() || secret.isBlank()) return@launch

            if (!silent) setBankSyncing(true, "Checking Plaid session completed in Chrome...")
            LiveBankConnectorClient.pollHostedLinkPublicTokens(clientId, secret, env, pendingLinkToken).fold(
                onSuccess = { pairs ->
                    if (pairs.isNotEmpty()) {
                        dao.upsertSetting(AppSettingEntity("plaidPendingLinkToken", ""))
                        val (pubToken, instName) = pairs.first()
                        completePlaidPublicTokenExchange(pubToken, instName)
                    } else if (!silent) {
                        setBankSyncing(false, "No finished bank sign-in found yet — complete Plaid Link in Chrome first.")
                    }
                },
                onFailure = { err ->
                    if (!silent) setBankSyncing(false, "Plaid session check: ${err.message}")
                }
            )
        }
    }

    fun unlinkPlaidInstitution(itemId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = LiveBankConnectorClient.parseSavedPlaidItems(dao.getSettingValue("plaidLinkedItemsJson"))
            val removed = current.firstOrNull { it.itemId == itemId }
            val remaining = current.filterNot { it.itemId == itemId }
            dao.upsertSetting(
                AppSettingEntity("plaidLinkedItemsJson", LiveBankConnectorClient.serializePlaidItems(remaining))
            )
            postBanner("Unlinked ${removed?.institutionName ?: "Plaid bank"} from future auto-syncs.")
        }
    }

    private suspend fun syncSinglePlaidItemWithInitialRetry(
        clientId: String,
        secret: String,
        item: PlaidLinkedItem,
        removeSampleDataFirst: Boolean,
    ) {
        val diamondOnly = dao.getSettingValue("diamondOnlyMode") != "false"
        val existingByExt = dao.getAllFinancialAccounts()
            .filter { it.externalAccountId.isNotBlank() }
            .associateBy { it.externalAccountId }

        var batchResult = LiveBankConnectorClient.syncPlaidItem(clientId, secret, item, existingByExt, diamondOnly)
        // Plaid prepares transactions asynchronously right after /item/public_token/exchange; retry once after 3.5s if initial array is empty
        val firstBatch = batchResult.getOrNull()
        if (firstBatch != null && firstBatch.upsertedTransactions.isEmpty()) {
            delay(3_500L)
            val updatedExtMap = firstBatch.accounts.associateBy { it.externalAccountId }
            val secondTry = LiveBankConnectorClient.syncPlaidItem(clientId, secret, firstBatch.updatedItem, updatedExtMap, diamondOnly)
            if (secondTry.isSuccess) {
                batchResult = secondTry
            }
        }

        batchResult.fold(
            onSuccess = { batch ->
                persistPlaidSyncBatch(batch, removeSampleDataFirst = removeSampleDataFirst)
            },
            onFailure = { err ->
                setBankSyncing(false, "Plaid sync error: ${err.message}")
            }
        )
    }

    private suspend fun captureAutoSnapshotInternal(reasonLabel: String) {
        com.geist.homekey.util.RollingVaultSnapshotManager.captureSnapshot(
            context = getApplication(),
            dao = dao,
            reasonLabel = reasonLabel,
        )
        _session.value = _session.value.copy(
            rollingSnapshotsVersion = _session.value.rollingSnapshotsVersion + 1,
        )
    }

    private suspend fun persistPlaidSyncBatch(batch: PlaidSyncBatchResult, removeSampleDataFirst: Boolean) {
        captureAutoSnapshotInternal("Before Plaid Bank Sync (${batch.updatedItem.institutionName})")
        if (removeSampleDataFirst && batch.accounts.isNotEmpty()) {
            dao.getAllFinancialAccounts().filter { it.id.endsWith("_sample") }
                .forEach { dao.deleteFinancialAccount(it.id) }
            setOf(
                "tx_paycheck_1", "tx_rent_1", "tx_groc_1", "tx_dining_1",
                "tx_sub_1", "tx_gas_1", "tx_util_1", "tx_paycheck_2", "tx_house_1"
            ).forEach { dao.deleteTransaction(it) }
        }

        if (batch.accounts.isNotEmpty()) {
            dao.upsertFinancialAccounts(batch.accounts)
        }
        if (batch.upsertedTransactions.isNotEmpty()) {
            dao.upsertTransactions(batch.upsertedTransactions)
            val latestMonth = batch.upsertedTransactions.maxOf { it.monthKey }
            _session.value = _session.value.copy(selectedMonthKey = latestMonth)
        }
        for (removedSyncId in batch.removedExternalSyncIds) {
            dao.deleteTransactionByExternalSyncId(removedSyncId)
        }

        // Persist updated cursor back into plaidLinkedItemsJson
        val items = LiveBankConnectorClient.parseSavedPlaidItems(dao.getSettingValue("plaidLinkedItemsJson"))
        val updatedItems = items.map { if (it.itemId == batch.updatedItem.itemId) batch.updatedItem else it }
        dao.upsertSetting(
            AppSettingEntity("plaidLinkedItemsJson", LiveBankConnectorClient.serializePlaidItems(updatedItems))
        )

        syncHouseGoalFromLinkedAccountsInternal()
        markDirtyAndSync()
        val txNote = if (batch.upsertedTransactions.isEmpty()) {
            "Plaid is indexing 90-day history — tap 'Sync Plaid' in ~30 seconds if transactions are still loading."
        } else {
            "Synced ${batch.upsertedTransactions.size} transactions! Tap 'Auto-Build & Apply My Budget' below."
        }
        setBankSyncing(
            false,
            "Plaid (${batch.updatedItem.institutionName}): Linked ${batch.accounts.size} account(s). $txNote"
        )
    }

    fun refreshLinkedBankFeeds(silent: Boolean = false) {
        viewModelScope.launch(Dispatchers.IO) {
            val clientId = dao.getSettingValue("plaidClientId").orEmpty()
                .ifBlank { com.geist.homekey.network.PlaidBuildDefaults.defaultClientId() }
            val secret = dao.getSettingValue("plaidSecret").orEmpty()
                .ifBlank { com.geist.homekey.network.PlaidBuildDefaults.defaultSecret() }
            val savedItems = LiveBankConnectorClient.parseSavedPlaidItems(dao.getSettingValue("plaidLinkedItemsJson"))
            if (savedItems.isEmpty() || clientId.isBlank() || secret.isBlank()) {
                if (!silent) postBanner("Tap 'Link with Plaid' or 'Import CSV/OFX' to connect your accounts.")
                return@launch
            }
            if (!silent) setBankSyncing(true, "Syncing ${savedItems.size} Plaid bank connection(s)...")

            val diamondOnly = dao.getSettingValue("diamondOnlyMode") != "false"
            var existingByExt = dao.getAllFinancialAccounts()
                .filter { it.externalAccountId.isNotBlank() }
                .associateBy { it.externalAccountId }
            val updatedItems = mutableListOf<PlaidLinkedItem>()
            var totalAccts = 0
            var totalUpsertedTxs = 0
            var lastError = ""

            for (item in savedItems) {
                LiveBankConnectorClient.syncPlaidItem(clientId, secret, item, existingByExt, diamondOnly).fold(
                    onSuccess = { batch ->
                        if (batch.accounts.isNotEmpty()) {
                            dao.upsertFinancialAccounts(batch.accounts)
                            existingByExt = existingByExt + batch.accounts.associateBy { it.externalAccountId }
                        }
                        if (batch.upsertedTransactions.isNotEmpty()) {
                            dao.upsertTransactions(batch.upsertedTransactions)
                        }
                        for (remId in batch.removedExternalSyncIds) {
                            dao.deleteTransactionByExternalSyncId(remId)
                        }
                        updatedItems.add(batch.updatedItem)
                        totalAccts += batch.accounts.size
                        totalUpsertedTxs += batch.upsertedTransactions.size
                    },
                    onFailure = { err ->
                        updatedItems.add(item)
                        lastError = err.message.orEmpty()
                    }
                )
            }

            dao.upsertSetting(
                AppSettingEntity("plaidLinkedItemsJson", LiveBankConnectorClient.serializePlaidItems(updatedItems))
            )
            syncHouseGoalFromLinkedAccountsInternal()
            markDirtyAndSync()
            setBankSyncing(
                false,
                if (silent) _session.value.cloud.statusBanner
                else if (lastError.isNotBlank() && totalAccts == 0) "Plaid sync error: $lastError"
                else "Plaid synced $totalAccts account(s) & $totalUpsertedTxs new/updated transaction(s)!"
            )
        }
    }

    // 3. Universal CSV / OFX / QFX Bank & Credit Card Statement Importer
    fun importBankStatementFromUri(
        uri: Uri,
        targetAccountId: String?, // null or "NEW" creates an account automatically
        newInstitutionName: String = "Linked Bank",
        newAccountName: String = "Imported Account",
        newAccountType: String = "CHECKING",
        clearSampleDataFirst: Boolean = true,
    ) {
        val appCtx = getApplication<Application>()
        setBankSyncing(true, "Analyzing bank statement & categorizing merchants...")
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val rawText = appCtx.contentResolver.openInputStream(uri)?.use { stream ->
                    BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).readText()
                } ?: throw IllegalStateException("Could not open selected statement file.")

                captureAutoSnapshotInternal("Before Statement CSV/OFX Import")

                if (clearSampleDataFirst) {
                    dao.getAllFinancialAccounts().filter { it.id.endsWith("_sample") }
                        .forEach { dao.deleteFinancialAccount(it.id) }
                    listOf(
                        "tx_paycheck_1", "tx_rent_1", "tx_groc_1", "tx_dining_1",
                        "tx_sub_1", "tx_gas_1", "tx_util_1", "tx_paycheck_2", "tx_house_1"
                    ).forEach { dao.deleteTransaction(it) }
                }

                val existingAccounts = dao.getAllFinancialAccounts()
                val existingTarget = existingAccounts.firstOrNull { it.id == targetAccountId }
                val resolvedAcctId = existingTarget?.id ?: "acct_${UUID.randomUUID().toString().take(10)}"
                val resolvedAcctType = existingTarget?.accountType ?: newAccountType

                val existingSyncIds = dao.getAllExternalTransactionSyncIds().toSet()
                val parsed = BankStatementParser.parseStatementContent(
                    rawContent = rawText,
                    targetAccountId = resolvedAcctId,
                    targetAccountType = resolvedAcctType,
                    existingSyncIds = existingSyncIds,
                )

                val stamp = LocalTime.now().format(DateTimeFormatter.ofPattern("h:mm a"))
                val acctToSave = if (existingTarget != null) {
                    existingTarget.copy(
                        maskLast4 = existingTarget.maskLast4.ifBlank { parsed.detectedAccountMask },
                        currentBalance = parsed.detectedLedgerBalance ?: existingTarget.currentBalance,
                        connectionSource = "CSV_OFX",
                        lastSyncedLabel = "Imported ${parsed.detectedFormat} · $stamp",
                        updatedAt = System.currentTimeMillis(),
                    )
                } else {
                    val cleanInst = newInstitutionName.trim().ifBlank { "Diamond Credit Union" }
                    val cleanName = newAccountName.trim().ifBlank { "Statement Account" }
                    val diamondOnly = dao.getSettingValue("diamondOnlyMode") != "false"
                    val isDiamond = cleanInst.contains("diamond", ignoreCase = true) ||
                        cleanName.contains("diamond", ignoreCase = true)
                    val countInBudget = if (diamondOnly) isDiamond else true
                    FinancialAccountEntity(
                        id = resolvedAcctId,
                        institutionName = cleanInst,
                        accountName = cleanName,
                        maskLast4 = parsed.detectedAccountMask,
                        accountType = resolvedAcctType,
                        currentBalance = parsed.detectedLedgerBalance ?: 0.0,
                        includeInHouseFund = countInBudget && resolvedAcctType == "HOUSE_HYSA",
                        includeInBudgetAndCash = countInBudget,
                        connectionSource = "CSV_OFX",
                        lastSyncedLabel = if (!countInBudget) "Excluded (Non-Diamond)" else "Imported ${parsed.detectedFormat} · $stamp",
                    )
                }
                dao.upsertFinancialAccount(acctToSave)

                if (parsed.parsedTransactions.isNotEmpty()) {
                    dao.upsertTransactions(parsed.parsedTransactions)
                    val latestMonth = parsed.parsedTransactions.maxOf { it.monthKey }
                    _session.value = _session.value.copy(selectedMonthKey = latestMonth)
                }
                syncHouseGoalFromLinkedAccountsInternal()
                markDirtyAndSync()
                parsed
            }.fold(
                onSuccess = { res ->
                    setBankSyncing(
                        false,
                        "Imported ${res.parsedTransactions.size} ${res.detectedFormat} transactions" +
                            (if (res.skippedTransfersCount > 0) " (filtered ${res.skippedTransfersCount} card-payment transfers)" else "") +
                            "! Tap 'Auto-Build My Budget' to lock your baseline."
                    )
                },
                onFailure = { err ->
                    setBankSyncing(false, "Statement import failed: ${err.message}")
                }
            )
        }
    }

    // 4. Scan Gmail Bank & Card Alerts Across ALL Connected Gmail Accounts
    fun scanGmailForBankTransactions() {
        refreshGoogleCalendarAndGmail(silent = false, includeRemoteApis = true)
    }

    // 5. One-Tap Auto-Build Baseline Budget From Linked Accounts & Real Spending
    fun applyAutoGeneratedBudgetPlan() {
        val plan = uiState.value.whereIStand.autoBudgetPlan
        viewModelScope.launch(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val cats = dao.getAllCategories()
            val updatedCats = cats.map { cat ->
                val recommended = plan.updatedCategoryLimits[cat.id]
                if (recommended != null && recommended > 0.0) {
                    cat.copy(monthlyLimit = recommended, updatedAt = now)
                } else {
                    cat
                }
            }
            dao.upsertCategories(updatedCats)

            if (plan.detectedRecurringBills.isNotEmpty()) {
                dao.upsertRecurringBills(plan.detectedRecurringBills)
            }

            val goal = dao.getHouseGoal() ?: SeedData.defaultHouseGoal()
            dao.upsertHouseGoal(
                goal.copy(
                    monthlyNetTakeHome = plan.detectedMonthlyNetIncome,
                    plannedMonthlyContribution = plan.recommendedMonthlyHouseSavings,
                    currentSavedAmount = plan.syncedHouseFundBalance ?: goal.currentSavedAmount,
                    existingMonthlyDebts = plan.syncedMonthlyDebtMinimums ?: goal.existingMonthlyDebts,
                    updatedAt = now,
                )
            )

            markDirtyAndSync()
            postBanner(
                "Auto-built your budget! Net income $${plan.detectedMonthlyNetIncome.toInt()}/mo · House savings $${plan.recommendedMonthlyHouseSavings.toInt()}/mo → Keys ${plan.projectedNewKeysLabel}."
            )
        }
    }

    // House Goal Mutations
    fun updateHouseGoal(transform: (HouseGoalEntity) -> HouseGoalEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = dao.getHouseGoal() ?: SeedData.defaultHouseGoal()
            val updated = transform(current).copy(updatedAt = System.currentTimeMillis())
            dao.upsertHouseGoal(updated)
            _session.value = _session.value.copy(mortgagePlay = MortgagePlaygroundState())
            markDirtyAndSync()
        }
    }

    // Fast Transaction & House Deposit Logging
    fun logTransaction(
        type: String,
        title: String,
        amount: Double,
        categoryId: String,
        dateIso: String = LocalDate.now().toString(),
        note: String = "",
        depositSourceType: String = "MONTHLY_CONTRIBUTION",
    ) {
        if (amount <= 0.0) return
        viewModelScope.launch(Dispatchers.IO) {
            val cleanDate = dateIso.ifBlank { LocalDate.now().toString() }
            val monthKey = cleanDate.take(7)
            val now = System.currentTimeMillis()
            val txId = "tx_${UUID.randomUUID()}"

            dao.upsertTransaction(
                BudgetTransactionEntity(
                    id = txId,
                    dateIso = cleanDate,
                    monthKey = monthKey,
                    type = type,
                    categoryId = when (type) {
                        "INCOME" -> "income"
                        "HOUSE_DEPOSIT" -> "house_fund"
                        else -> categoryId
                    },
                    title = title.trim().ifBlank {
                        when (type) {
                            "INCOME" -> "Paycheck / Income"
                            "HOUSE_DEPOSIT" -> "House Fund Transfer"
                            else -> "Expense"
                        }
                    },
                    amount = amount,
                    note = note.trim(),
                    pendingCloudSync = true,
                    updatedAt = now,
                )
            )

            if (type == "HOUSE_DEPOSIT") {
                dao.upsertHouseDeposit(
                    HouseDepositEntity(
                        id = "dep_${UUID.randomUUID()}",
                        dateIso = cleanDate,
                        sourceType = depositSourceType,
                        title = title.trim().ifBlank { "House Fund Deposit" },
                        amount = amount,
                        note = note.trim(),
                        updatedAt = now,
                    )
                )
                // Also increment linked HOUSE_HYSA account if present, else goal.currentSavedAmount directly
                val houseAccts = dao.getAllFinancialAccounts().filter { it.accountType == "HOUSE_HYSA" || it.includeInHouseFund }
                if (houseAccts.isNotEmpty()) {
                    val primaryHouseAcct = houseAccts.first()
                    dao.upsertFinancialAccount(
                        primaryHouseAcct.copy(
                            currentBalance = (primaryHouseAcct.currentBalance + amount).coerceAtLeast(0.0),
                            updatedAt = now,
                        )
                    )
                    syncHouseGoalFromLinkedAccountsInternal()
                } else {
                    val goal = dao.getHouseGoal() ?: SeedData.defaultHouseGoal()
                    dao.upsertHouseGoal(
                        goal.copy(
                            currentSavedAmount = (goal.currentSavedAmount + amount).coerceAtLeast(0.0),
                            updatedAt = now,
                        )
                    )
                }
            }

            markDirtyAndSync()
        }
    }

    fun deleteTransaction(tx: BudgetTransactionEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.deleteTransaction(tx.id)
            if (tx.type == "HOUSE_DEPOSIT") {
                val goal = dao.getHouseGoal()
                if (goal != null) {
                    dao.upsertHouseGoal(
                        goal.copy(
                            currentSavedAmount = (goal.currentSavedAmount - tx.amount).coerceAtLeast(0.0),
                            updatedAt = System.currentTimeMillis(),
                        )
                    )
                }
            }
            markDirtyAndSync()
        }
    }

    fun sweepBudgetSurplusToHouseFund(amount: Double) {
        if (amount <= 0.0) return
        logTransaction(
            type = "HOUSE_DEPOSIT",
            title = "Budget Surplus Sweep to House HYSA",
            amount = amount,
            categoryId = "house_fund",
            note = "Swept unspent flexible budget dollars into house down-payment fund",
            depositSourceType = "BUDGET_SWEEP",
        )
        postBanner("Swept $${amount.toInt()} into your House Fund!")
    }

    // Categories & Recurring Bills
    fun saveCategory(
        existingId: String?,
        name: String,
        groupType: String,
        monthlyLimit: Double,
        iconKey: String = "shopping",
        colorHex: String = "#2E7D5B",
    ) {
        if (name.isBlank() || monthlyLimit < 0.0) return
        viewModelScope.launch(Dispatchers.IO) {
            val all = dao.getAllCategories()
            val id = existingId ?: "cat_${UUID.randomUUID().toString().take(8)}"
            val existing = all.firstOrNull { it.id == id }
            dao.upsertCategory(
                BudgetCategoryEntity(
                    id = id,
                    name = name.trim(),
                    groupType = groupType,
                    monthlyLimit = monthlyLimit,
                    iconKey = existing?.iconKey ?: iconKey,
                    colorHex = existing?.colorHex ?: colorHex,
                    sortOrder = existing?.sortOrder ?: (all.size + 1),
                    updatedAt = System.currentTimeMillis(),
                )
            )
            markDirtyAndSync()
        }
    }

    fun deleteCategory(categoryId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.deleteCategory(categoryId)
            markDirtyAndSync()
        }
    }

    fun saveRecurringBill(
        existingId: String?,
        title: String,
        categoryId: String,
        amount: Double,
        dueDayOfMonth: Int,
        autoPay: Boolean,
    ) {
        if (title.isBlank() || amount <= 0.0) return
        viewModelScope.launch(Dispatchers.IO) {
            val id = existingId ?: "bill_${UUID.randomUUID().toString().take(8)}"
            val existing = dao.getAllRecurringBills().firstOrNull { it.id == id }
            dao.upsertRecurringBill(
                RecurringBillEntity(
                    id = id,
                    title = title.trim(),
                    categoryId = categoryId,
                    amount = amount,
                    dueDayOfMonth = dueDayOfMonth.coerceIn(1, 31),
                    autoPay = autoPay,
                    lastPaidMonthKey = existing?.lastPaidMonthKey.orEmpty(),
                    updatedAt = System.currentTimeMillis(),
                )
            )
            markDirtyAndSync()
        }
    }

    fun markBillPaidForSelectedMonth(bill: RecurringBillEntity) {
        val monthKey = _session.value.selectedMonthKey
        if (bill.lastPaidMonthKey == monthKey) return
        viewModelScope.launch(Dispatchers.IO) {
            val dayPadded = bill.dueDayOfMonth.coerceIn(1, 28).toString().padStart(2, '0')
            val dateIso = "$monthKey-$dayPadded"
            val now = System.currentTimeMillis()
            dao.upsertRecurringBill(
                bill.copy(
                    lastPaidMonthKey = monthKey,
                    updatedAt = now,
                )
            )
            dao.upsertTransaction(
                BudgetTransactionEntity(
                    id = "tx_bill_${bill.id}_$monthKey",
                    dateIso = dateIso,
                    monthKey = monthKey,
                    type = "EXPENSE",
                    categoryId = bill.categoryId,
                    title = bill.title,
                    amount = bill.amount,
                    note = "Recurring monthly bill",
                    isRecurringGenerated = true,
                    pendingCloudSync = true,
                    updatedAt = now,
                )
            )
            markDirtyAndSync()
        }
    }

    fun deleteRecurringBill(billId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.deleteRecurringBill(billId)
            markDirtyAndSync()
        }
    }

    // "What-If" Cutback Simulator Controls
    fun setCategoryCutbackPercent(categoryId: String, percent: Int) {
        val cur = _session.value.simulator
        val updatedMap = cur.cutbackPercents.toMutableMap().apply {
            put(categoryId, percent.coerceIn(0, 100))
        }
        _session.value = _session.value.copy(
            simulator = cur.copy(cutbackPercents = updatedMap)
        )
    }

    fun applySimulatorPreset(preset: String) {
        val cats = uiState.value.categories
        val wants = cats.filter { it.groupType == "WANT" }
        val map = when (preset) {
            "GENTLE" -> wants.associate { it.id to 20 }
            "SPRINT" -> wants.associate { it.id to 40 }
            "MAX_KEYS" -> wants.associate { it.id to 65 }
            "CLEAR" -> emptyMap()
            else -> emptyMap()
        }
        _session.value = _session.value.copy(
            simulator = _session.value.simulator.copy(
                cutbackPercents = map,
                extraMonthlyIncome = if (preset == "MAX_KEYS") 250.0 else 0.0,
            )
        )
    }

    fun setSimulatorExtraIncomeAndWindfall(extraMonthly: Double? = null, windfall: Double? = null) {
        val cur = _session.value.simulator
        _session.value = _session.value.copy(
            simulator = cur.copy(
                extraMonthlyIncome = extraMonthly ?: cur.extraMonthlyIncome,
                oneTimeWindfall = windfall ?: cur.oneTimeWindfall,
            )
        )
    }

    fun commitSimulatedPlanToLiveBudget() {
        val simState = _session.value.simulator
        val simResult = uiState.value.cutbackSimulation
        viewModelScope.launch(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val cats = dao.getAllCategories()
            val updatedCats = cats.map { cat ->
                val trimPct = (simState.cutbackPercents[cat.id] ?: 0).coerceIn(0, 95)
                if (trimPct > 0) {
                    cat.copy(
                        monthlyLimit = (cat.monthlyLimit * (1.0 - trimPct / 100.0)).coerceAtLeast(0.0),
                        updatedAt = now,
                    )
                } else {
                    cat
                }
            }
            dao.upsertCategories(updatedCats)

            val goal = dao.getHouseGoal() ?: SeedData.defaultHouseGoal()
            dao.upsertHouseGoal(
                goal.copy(
                    plannedMonthlyContribution = simResult.newMonthlyContribution,
                    updatedAt = now,
                )
            )
            _session.value = _session.value.copy(
                simulator = SimulatorControlsState(cutbackPercents = emptyMap())
            )
            markDirtyAndSync()
            postBanner("Committed new budget! House contribution raised to $${simResult.newMonthlyContribution.toInt()}/mo.")
        }
    }

    // Mortgage Playground Sliders
    fun updateMortgagePlayground(transform: (MortgagePlaygroundState) -> MortgagePlaygroundState) {
        _session.value = _session.value.copy(
            mortgagePlay = transform(_session.value.mortgagePlay)
        )
    }

    fun commitPlaygroundToHouseGoal() {
        val play = _session.value.mortgagePlay
        val currentBreakdown = uiState.value.mortgageBreakdown
        updateHouseGoal { g ->
            g.copy(
                targetHomePrice = play.overrideHomePrice ?: g.targetHomePrice,
                downPaymentPercent = play.overrideDownPercent ?: g.downPaymentPercent,
                loanTermYears = currentBreakdown.termYears,
                mortgageRate30Yr = if (currentBreakdown.termYears == 30) currentBreakdown.interestRatePercent else g.mortgageRate30Yr,
                mortgageRate15Yr = if (currentBreakdown.termYears == 15) currentBreakdown.interestRatePercent else g.mortgageRate15Yr,
                hoaMonthly = play.overrideHoaMonthly ?: g.hoaMonthly,
            )
        }
        postBanner("Saved target home price & mortgage settings to your House Goal!")
    }

    // Live Online US Mortgage Rate Fetcher
    fun fetchLiveMortgageRates(applyImmediately: Boolean, silent: Boolean = false) {
        _session.value = _session.value.copy(
            cloud = _session.value.cloud.copy(fetchingRates = true)
        )
        viewModelScope.launch(Dispatchers.IO) {
            LiveMortgageRateClient.fetchLatestUsMortgageRates().fold(
                onSuccess = { rates ->
                    dao.upsertSettings(
                        listOf(
                            AppSettingEntity("cachedLiveRate30", rates.rate30Yr.toString()),
                            AppSettingEntity("cachedLiveRate15", rates.rate15Yr.toString()),
                            AppSettingEntity("cachedLiveRateDate", rates.asOfDate),
                        )
                    )
                    if (applyImmediately) {
                        val goal = dao.getHouseGoal() ?: SeedData.defaultHouseGoal()
                        dao.upsertHouseGoal(
                            goal.copy(
                                mortgageRate30Yr = rates.rate30Yr,
                                mortgageRate15Yr = rates.rate15Yr,
                                updatedAt = System.currentTimeMillis(),
                            )
                        )
                        _session.value = _session.value.copy(
                            mortgagePlay = _session.value.mortgagePlay.copy(overrideInterestRate = null)
                        )
                    }
                    _session.value = _session.value.copy(
                        cloud = _session.value.cloud.copy(
                            fetchingRates = false,
                            liveRates = rates,
                            statusBanner = if (silent) _session.value.cloud.statusBanner
                            else "Live Freddie Mac US averages: 30Y ${rates.rate30Yr}% · 15Y ${rates.rate15Yr}% (${rates.asOfDate})",
                        )
                    )
                },
                onFailure = { err ->
                    val cached30 = dao.getSettingValue("cachedLiveRate30")?.toDoubleOrNull()
                    val cached15 = dao.getSettingValue("cachedLiveRate15")?.toDoubleOrNull()
                    val cachedDate = dao.getSettingValue("cachedLiveRateDate").orEmpty()
                    val fallback = if (cached30 != null && cached15 != null) {
                        LiveMortgageRates(cached30, cached15, cachedDate, "Cached offline ($cachedDate)")
                    } else null
                    _session.value = _session.value.copy(
                        cloud = _session.value.cloud.copy(
                            fetchingRates = false,
                            liveRates = fallback,
                            statusBanner = if (silent) _session.value.cloud.statusBanner
                            else if (fallback != null) "Offline: using cached US rates (${fallback.asOfDate})"
                            else "Offline — connect to Wi-Fi/5G to pull live Freddie Mac US rates (${err.message})",
                        )
                    )
                }
            )
        }
    }

    // Settings, Slate Reset & Cloud Sync
    fun saveSetting(key: String, value: String) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertSetting(AppSettingEntity(key, value))
        }
    }

    fun resetToZeroFreshSlate() {
        viewModelScope.launch(Dispatchers.IO) {
            dao.clearAllTransactions()
            dao.clearAllHouseDeposits()
            dao.clearAllFinancialAccounts()
            dao.clearAllRecurringBills()
            val zeroedCats = dao.getAllCategories().map { it.copy(monthlyLimit = 0.0) }
            if (zeroedCats.isNotEmpty()) {
                dao.upsertCategories(zeroedCats)
            }
            dao.upsertSetting(AppSettingEntity("autoBuiltSmartCheckbookBudgetV571", "false"))
            dao.upsertHouseGoal(SeedData.zeroSlateHouseGoal())
            markDirtyAndSync()
            postBanner("Reset to a clean $0 slate — ready to link or import your real bank accounts!")
        }
    }

    fun reloadSampleBlueprint() {
        viewModelScope.launch(Dispatchers.IO) {
            val today = LocalDate.now()
            val ym = YearMonth.from(today).toString()
            dao.clearAllTransactions()
            dao.clearAllHouseDeposits()
            dao.clearAllCategories()
            dao.clearAllRecurringBills()
            dao.clearAllFinancialAccounts()
            dao.upsertHouseGoal(SeedData.defaultHouseGoal())
            dao.upsertFinancialAccounts(SeedData.defaultFinancialAccounts())
            dao.upsertCategories(SeedData.defaultCategories())
            dao.upsertRecurringBills(SeedData.defaultRecurringBills(ym))
            dao.upsertHouseDeposits(SeedData.defaultHouseDeposits(today))
            dao.upsertTransactions(SeedData.defaultSampleTransactions(today))
            markDirtyAndSync()
            postBanner("Loaded $425k house-buying blueprint with sample accounts!")
        }
    }

    fun bindPersistedGoogleDriveFile(uri: Uri) {
        val appCtx = getApplication<Application>()
        runCatching {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            appCtx.contentResolver.takePersistableUriPermission(uri, flags)
        }
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertSetting(AppSettingEntity("persistedDriveUri", uri.toString()))
            syncNowToAllConnectedClouds(manual = true)
        }
    }

    fun restoreFromPersistedDriveFile(uri: Uri? = null) {
        val appCtx = getApplication<Application>()
        viewModelScope.launch(Dispatchers.IO) {
            setSyncing(true, "Pulling vault from Google Drive...")
            val targetUri = uri?.toString() ?: dao.getSettingValue("persistedDriveUri").orEmpty()
            CloudSyncManager.readFromPersistedDriveUri(appCtx, targetUri).fold(
                onSuccess = { json ->
                    val count = VaultSerializer.importAndMergeVaultJson(dao, json, overwriteGoalAlways = true)
                    dao.markAllTransactionsSynced()
                    dao.upsertSetting(AppSettingEntity("dirtyOfflineEdits", "0"))
                    val stamp = LocalTime.now().format(DateTimeFormatter.ofPattern("h:mm a"))
                    val msg = "Restored & merged $count records from Google Drive ($stamp)"
                    dao.upsertSetting(AppSettingEntity("lastCloudSyncStatus", msg))
                    HomeKeyWidgetProvider.refreshAllWidgets(appCtx)
                    setSyncing(false, msg)
                },
                onFailure = { err ->
                    setSyncing(false, "Could not read Drive file: ${err.message}")
                }
            )
        }
    }

    fun authorizePixelGoogleAccount(
        activity: Activity,
        email: String,
        defaultRole: String = "Personal",
    ) {
        val cleanEmail = email.trim()
        if (cleanEmail.isBlank()) return
        setGoogleHubSyncing(true, "Authorizing $cleanEmail for Gmail, Google Calendar & Drive...")
        val account = Account(cleanEmail, "com.google")
        val am = AccountManager.get(activity)
        am.getAuthToken(
            account,
            CloudSyncManager.ANDROID_DRIVE_AUTH_TOKEN_TYPE,
            null,
            activity,
            { future ->
                viewModelScope.launch(Dispatchers.IO) {
                    val existing = dao.getGoogleAccount(cleanEmail)
                    try {
                        val bundle = future.result
                        var token = bundle?.getString(AccountManager.KEY_AUTHTOKEN).orEmpty()
                        if (token.isNotBlank()) {
                            var ttl = CloudSyncManager.inspectTokenRemainingSeconds(token)
                            if (ttl == null || ttl < 120L) {
                                am.invalidateAuthToken("com.google", token)
                                token = am.blockingGetAuthToken(
                                    account,
                                    CloudSyncManager.ANDROID_DRIVE_AUTH_TOKEN_TYPE,
                                    false
                                ).orEmpty()
                                ttl = if (token.isNotBlank()) CloudSyncManager.inspectTokenRemainingSeconds(token) ?: 3000L else 0L
                            }
                            if (token.isNotBlank()) {
                                dao.upsertGoogleAccount(
                                    GoogleSyncAccountEntity(
                                        email = cleanEmail,
                                        displayName = existing?.displayName?.ifBlank { cleanEmail.substringBefore("@") }
                                            ?: cleanEmail.substringBefore("@"),
                                        roleLabel = existing?.roleLabel ?: defaultRole,
                                        authSource = "native",
                                        accessToken = token,
                                        refreshToken = CloudSyncManager.ANDROID_NATIVE_REFRESH_MARKER,
                                        tokenExpiresAt = System.currentTimeMillis() + (ttl ?: 3000L) * 1000L,
                                        syncGmail = existing?.syncGmail ?: true,
                                        syncCalendar = existing?.syncCalendar ?: true,
                                        autoSyncEnabled = existing?.autoSyncEnabled ?: true,
                                        addedAt = existing?.addedAt ?: System.currentTimeMillis(),
                                    )
                                )
                                refreshGoogleCalendarAndGmail(silent = false, includeRemoteApis = true)
                                syncNowToAllConnectedClouds(manual = false)
                                return@launch
                            }
                        }
                        val err = bundle?.getString(AccountManager.KEY_ERROR_MESSAGE) ?: "Token unavailable"
                        registerPixelCalendarOnlyAccountInternal(cleanEmail, defaultRole)
                        refreshGoogleCalendarAndGmail(silent = true, includeRemoteApis = false)
                        setGoogleHubSyncing(
                            false,
                            "Linked $cleanEmail for Pixel Calendar! (Gmail REST auth note: $err — or tap Browser OAuth)."
                        )
                    } catch (_: OperationCanceledException) {
                        registerPixelCalendarOnlyAccountInternal(cleanEmail, defaultRole)
                        refreshGoogleCalendarAndGmail(silent = true, includeRemoteApis = false)
                        setGoogleHubSyncing(false, "Linked $cleanEmail for local Pixel Google Calendar (OAuth prompt canceled).")
                    } catch (e: Exception) {
                        registerPixelCalendarOnlyAccountInternal(cleanEmail, defaultRole)
                        refreshGoogleCalendarAndGmail(silent = true, includeRemoteApis = false)
                        setGoogleHubSyncing(
                            false,
                            "Linked $cleanEmail for Pixel Google Calendar! For Gmail API: ${e.message ?: "use Browser OAuth"}."
                        )
                    }
                }
            },
            null,
        )
    }

    private suspend fun registerPixelCalendarOnlyAccountInternal(email: String, role: String = "Personal") {
        val existing = dao.getGoogleAccount(email)
        if (existing != null) return
        dao.upsertGoogleAccount(
            GoogleSyncAccountEntity(
                email = email,
                displayName = email.substringBefore("@"),
                roleLabel = role,
                authSource = "pixel_calendar",
                accessToken = "",
                refreshToken = "",
                tokenExpiresAt = 0L,
                syncGmail = false,
                syncCalendar = true,
                autoSyncEnabled = false,
            )
        )
    }

    fun startBrowserGoogleOAuth(context: android.content.Context, loginHintEmail: String? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            val clientId = dao.getSettingValue("googleOAuthClientId")
            val verifier = CloudSyncManager.generatePkceVerifier()
            val challenge = CloudSyncManager.computePkceChallenge(verifier)
            val stateNonce = UUID.randomUUID().toString().take(12)
            pendingPkceVerifier = verifier
            dao.upsertSetting(AppSettingEntity("oauthPkceVerifier", verifier))
            val authUri = CloudSyncManager.buildOAuthUri(
                clientId = clientId,
                codeChallenge = challenge,
                stateNonce = stateNonce,
                loginHintEmail = loginHintEmail,
            )
            val intent = Intent(Intent.ACTION_VIEW, authUri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(intent) }
        }
    }

    private fun handleOAuthCallback(uri: Uri) {
        val code = uri.getQueryParameter("code").orEmpty()
        if (code.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val verifier = pendingPkceVerifier.ifBlank { dao.getSettingValue("oauthPkceVerifier").orEmpty() }
            if (verifier.isBlank()) return@launch
            pendingPkceVerifier = ""
            dao.upsertSetting(AppSettingEntity("oauthPkceVerifier", ""))
            setGoogleHubSyncing(true, "Completing Google Gmail & Calendar OAuth...")
            val clientId = dao.getSettingValue("googleOAuthClientId")
            CloudSyncManager.exchangeAuthCode(clientId, code, verifier).fold(
                onSuccess = { acct ->
                    val existing = dao.getGoogleAccount(acct.email)
                    val merged = acct.copy(
                        roleLabel = existing?.roleLabel ?: acct.roleLabel,
                        refreshToken = acct.refreshToken.ifBlank { existing?.refreshToken.orEmpty() },
                    )
                    dao.upsertGoogleAccount(merged)
                    refreshGoogleCalendarAndGmail(silent = false, includeRemoteApis = true)
                    syncNowToAllConnectedClouds(manual = false)
                },
                onFailure = { err ->
                    setGoogleHubSyncing(false, "Google OAuth failed: ${err.message}")
                }
            )
        }
    }

    fun toggleGoogleAccountService(email: String, service: String, enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = dao.getGoogleAccount(email) ?: return@launch
            val updated = when (service) {
                "gmail" -> existing.copy(syncGmail = enabled)
                "calendar" -> existing.copy(syncCalendar = enabled)
                "drive" -> existing.copy(autoSyncEnabled = enabled)
                else -> existing
            }
            dao.upsertGoogleAccount(updated)
            refreshGoogleCalendarAndGmail(silent = true, includeRemoteApis = true)
        }
    }

    fun cycleGoogleAccountRole(email: String) {
        val roles = listOf("Personal", "Bills", "Family", "Work")
        viewModelScope.launch(Dispatchers.IO) {
            val existing = dao.getGoogleAccount(email) ?: return@launch
            val idx = roles.indexOfFirst { it.equals(existing.roleLabel, ignoreCase = true) }
            val nextRole = roles[(idx + 1).coerceAtLeast(0) % roles.size]
            dao.upsertGoogleAccount(existing.copy(roleLabel = nextRole))
        }
    }

    fun removeGoogleAccount(email: String) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.deleteGoogleAccount(email)
            refreshGoogleCalendarAndGmail(silent = true, includeRemoteApis = true)
            postBanner("Unlinked $email.")
        }
    }

    fun refreshGoogleCalendarAndGmail(
        silent: Boolean = false,
        includeRemoteApis: Boolean = true,
    ) {
        val appCtx = getApplication<Application>()
        viewModelScope.launch(Dispatchers.IO) {
            val hasReadCal = GoogleWorkspaceBridge.hasCalendarReadPermission(appCtx)
            val hasWriteCal = GoogleWorkspaceBridge.hasCalendarWritePermission(appCtx)
            val deviceEmails = GoogleWorkspaceBridge.discoverSignedInDeviceGoogleEmails(appCtx)

            if (!silent) {
                setGoogleHubSyncing(true, "Syncing linked Gmail accounts & Google Calendars...")
            }

            val allAccounts = dao.getAllGoogleAccounts()
            val enabledCalEmails = allAccounts.filter { it.syncCalendar }.map { it.email }.toSet()

            // 1. Read local Pixel Google Calendars via CalendarContract (works offline & online!)
            val pixelCalendars = GoogleWorkspaceBridge.readPixelGoogleCalendars(
                context = appCtx,
                enabledAccountEmails = enabledCalEmails,
            )
            val mergedEvents = mutableListOf<HomeKeyCalendarEvent>()
            mergedEvents.addAll(
                GoogleWorkspaceBridge.readUpcomingPixelEvents(
                    context = appCtx,
                    enabledAccountEmails = enabledCalEmails,
                )
            )

            // 2. Scan ALL linked Gmail accounts & OAuth Google Calendars when online
            val mergedGmail = mutableListOf<FinancialGmailItem>()
            var newlyImportedTxs = 0
            var gmailAccountsScanned = 0
            var lastApiNote = ""

            if (includeRemoteApis && CloudSyncManager.isCurrentlyOnline(appCtx)) {
                val clientId = dao.getSettingValue("googleOAuthClientId")
                val existingSyncIds = dao.getAllExternalTransactionSyncIds().toMutableSet()

                for (acc in allAccounts) {
                    if (acc.accessToken.isBlank()) continue
                    val fresh = CloudSyncManager.ensureFreshAccessToken(clientId, acc, appCtx)
                    if (fresh == null) {
                        lastApiNote = "Tap Re-Auth on ${acc.email} to refresh Gmail access."
                        continue
                    }
                    if (fresh.accessToken != acc.accessToken) {
                        dao.upsertGoogleAccount(fresh)
                    }

                    if (fresh.syncCalendar) {
                        mergedEvents.addAll(
                            GoogleWorkspaceBridge.fetchOAuthCalendarEvents(
                                account = fresh,
                                accessToken = fresh.accessToken,
                            )
                        )
                    }

                    if (fresh.syncGmail) {
                        val diamondOnly = dao.getSettingValue("diamondOnlyMode") != "false"
                        val diamondMasks = dao.getAllFinancialAccounts()
                            .filter { HomeBuyerPowerTools.isAccountEligibleForMoney(it, diamondOnly) && it.maskLast4.length >= 3 }
                            .map { it.maskLast4 }
                            .toSet()
                        GoogleWorkspaceBridge.scanFinancialGmailForAccount(
                            accountEmail = fresh.email,
                            accessToken = fresh.accessToken,
                            existingSyncIds = existingSyncIds,
                            diamondOnlyMode = diamondOnly,
                            diamondAccountMasks = diamondMasks,
                        ).fold(
                            onSuccess = { scanRes ->
                                gmailAccountsScanned++
                                mergedGmail.addAll(scanRes.inboxItems)
                                if (scanRes.autoTransactions.isNotEmpty()) {
                                    dao.upsertTransactions(scanRes.autoTransactions)
                                    for (t in scanRes.autoTransactions) {
                                        existingSyncIds.add(t.externalSyncId)
                                    }
                                    newlyImportedTxs += scanRes.autoTransactions.size
                                }
                            },
                            onFailure = { err ->
                                lastApiNote = "${fresh.email}: ${err.message?.take(70)}"
                            }
                        )
                    }
                }
            }

            if (newlyImportedTxs > 0) {
                markDirtyAndSync()
            }

            val dedupedEvents = mergedEvents
                .sortedBy { it.startMillis }
                .distinctBy { "${it.title.lowercase().trim()}|${it.dateIso}|${it.timeLabel}" }

            val sortedGmail = mergedGmail
                .sortedByDescending { it.dateIso }
                .distinctBy { it.id }

            val stamp = LocalTime.now().format(DateTimeFormatter.ofPattern("h:mm a"))
            val summaryMsg = when {
                !hasReadCal && allAccounts.isEmpty() ->
                    "Link your Gmail accounts & grant Calendar permission to unify bills, receipts & house dates."
                newlyImportedTxs > 0 ->
                    "Auto-captured $newlyImportedTxs bank/paycheck alert(s) across $gmailAccountsScanned Gmail inbox(es) + ${dedupedEvents.size} Calendar events ($stamp)!"
                lastApiNote.isNotBlank() && gmailAccountsScanned == 0 && dedupedEvents.isEmpty() ->
                    lastApiNote
                else ->
                    "Synced ${dedupedEvents.size} Calendar event(s) (${pixelCalendars.size} calendars) & ${sortedGmail.size} financial Gmail thread(s) across ${allAccounts.size} linked account(s) at $stamp."
            }

            _session.value = _session.value.copy(
                googleHub = GoogleWorkspaceUiState(
                    isSyncing = false,
                    statusMessage = if (silent && _session.value.googleHub.statusMessage.isNotBlank()) {
                        _session.value.googleHub.statusMessage
                    } else summaryMsg,
                    hasCalendarReadPerm = hasReadCal,
                    hasCalendarWritePerm = hasWriteCal,
                    deviceGoogleEmails = deviceEmails,
                    pixelCalendars = pixelCalendars,
                    calendarEvents = dedupedEvents,
                    gmailFeed = sortedGmail,
                ),
                cloud = if (!silent) {
                    _session.value.cloud.copy(isBankSyncing = false, statusBanner = summaryMsg)
                } else _session.value.cloud,
            )
        }
    }

    fun pushBudgetAndMilestonesToGoogleCalendar(targetCalendarIdOverride: Long? = null) {
        val appCtx = getApplication<Application>()
        viewModelScope.launch(Dispatchers.IO) {
            val stateSnap = uiState.value
            val payloads = GoogleWorkspaceBridge.buildBudgetScheduleCalendarPayloads(
                goal = stateSnap.houseGoal,
                cashToClose = stateSnap.cashToClose,
                timeline = stateSnap.baselineTimeline,
                recurringBills = stateSnap.recurringBills,
            )
            if (payloads.isEmpty()) {
                setGoogleHubSyncing(false, "Add a recurring bill or monthly house contribution first to push reminders.")
                return@launch
            }

            setGoogleHubSyncing(true, "Pushing ${payloads.size} bill, HYSA transfer & house milestone events to Google Calendar...")

            // Prefer direct Pixel CalendarContract write when WRITE_CALENDAR is granted
            if (GoogleWorkspaceBridge.hasCalendarWritePermission(appCtx)) {
                val writable = GoogleWorkspaceBridge.readPixelGoogleCalendars(appCtx).filter { it.canWrite }
                val savedPrefId = dao.getSettingValue("preferredGoogleCalendarId")?.toLongOrNull()
                val chosenCal = writable.firstOrNull { it.id == targetCalendarIdOverride }
                    ?: writable.firstOrNull { it.id == savedPrefId }
                    ?: writable.firstOrNull { it.isPrimary }
                    ?: writable.firstOrNull()

                if (chosenCal != null) {
                    dao.upsertSetting(AppSettingEntity("preferredGoogleCalendarId", chosenCal.id.toString()))
                    var written = 0
                    for (p in payloads) {
                        if (GoogleWorkspaceBridge.upsertEventInPixelCalendar(appCtx, chosenCal.id, p).isSuccess) {
                            written++
                        }
                    }
                    refreshGoogleCalendarAndGmail(silent = true, includeRemoteApis = false)
                    val msg = "Synced $written budget, bill & house milestone reminders to ${chosenCal.displayName} (${chosenCal.accountEmail})!"
                    setGoogleHubSyncing(false, msg)
                    postBanner(msg)
                    return@launch
                }
            }

            // Fallback: push via Google Calendar REST API v3 on the primary OAuth-linked Google account
            val accounts = dao.getAllGoogleAccounts().filter { it.syncCalendar && it.accessToken.isNotBlank() }
            val clientId = dao.getSettingValue("googleOAuthClientId")
            val primaryAcc = accounts.firstOrNull()?.let { CloudSyncManager.ensureFreshAccessToken(clientId, it, appCtx) }
            if (primaryAcc != null) {
                var pushed = 0
                for (p in payloads) {
                    if (GoogleWorkspaceBridge.pushEventViaGoogleCalendarRest(primaryAcc.accessToken, p).isSuccess) {
                        pushed++
                    }
                }
                refreshGoogleCalendarAndGmail(silent = true, includeRemoteApis = true)
                val msg = "Pushed $pushed budget & house milestone events to ${primaryAcc.email} Google Calendar!"
                setGoogleHubSyncing(false, msg)
                postBanner(msg)
                return@launch
            }

            setGoogleHubSyncing(false, "Grant Calendar permission (or link a Google Account) first to push budget reminders.")
        }
    }

    /**
     * Deletes every event previously created by HomeKey Budget ([HOMEKEY_ID:...]) from both
     * the Pixel's local Google Calendar provider and any OAuth-linked Google Calendar API accounts,
     * leaving all personal/manual events untouched.
     */
    fun removeAllHomeKeyCalendarEvents(silent: Boolean = false) {
        val appCtx = getApplication<Application>()
        viewModelScope.launch(Dispatchers.IO) {
            if (!silent) {
                setGoogleHubSyncing(true, "Removing all HomeKey-created events from Google Calendar…")
            }
            var totalRemoved = 0

            if (GoogleWorkspaceBridge.hasCalendarReadPermission(appCtx) &&
                GoogleWorkspaceBridge.hasCalendarWritePermission(appCtx)
            ) {
                GoogleWorkspaceBridge.removeAllHomeKeyEventsFromPixelCalendar(appCtx)
                    .onSuccess { totalRemoved += it }
            }

            val accounts = dao.getAllGoogleAccounts().filter { it.accessToken.isNotBlank() }
            val clientId = dao.getSettingValue("googleOAuthClientId")
            for (acc in accounts) {
                val fresh = CloudSyncManager.ensureFreshAccessToken(clientId, acc, appCtx)
                if (fresh != null && fresh.accessToken.isNotBlank()) {
                    GoogleWorkspaceBridge.removeAllHomeKeyEventsViaGoogleCalendarRest(fresh.accessToken)
                        .onSuccess { totalRemoved += it }
                }
            }

            dao.upsertSetting(AppSettingEntity("homeKeyCalendarCleanupV161Done", "true"))
            refreshGoogleCalendarAndGmail(silent = true, includeRemoteApis = false)
            val msg = if (totalRemoved > 0) {
                "Removed $totalRemoved HomeKey event(s) from Google Calendar. Your personal events are untouched."
            } else {
                "No HomeKey-created events remain in Google Calendar."
            }
            if (!silent) {
                setGoogleHubSyncing(false, msg)
                postBanner(msg)
            } else if (totalRemoved > 0) {
                postBanner(msg)
            }
        }
    }

    fun addCustomEventToGoogleCalendar(
        title: String,
        description: String,
        dateIso: String,
        startTime24: String = "10:00",
        targetCalendarIdOverride: Long? = null,
    ) {
        if (title.isBlank()) return
        val appCtx = getApplication<Application>()
        viewModelScope.launch(Dispatchers.IO) {
            val payload = ScheduledCalendarPayload(
                syncKey = "custom_${UUID.randomUUID().toString().take(10)}",
                title = title.trim(),
                description = description.trim().ifBlank { "Created from HomeKey Budget" },
                dateIso = dateIso,
                startTime24 = startTime24,
                endTime24 = runCatching {
                    LocalTime.parse(startTime24).plusMinutes(45).toString()
                }.getOrDefault("10:45"),
                reminderMinutesBefore = 30,
            )

            if (GoogleWorkspaceBridge.hasCalendarWritePermission(appCtx)) {
                val writable = GoogleWorkspaceBridge.readPixelGoogleCalendars(appCtx).filter { it.canWrite }
                val savedPrefId = dao.getSettingValue("preferredGoogleCalendarId")?.toLongOrNull()
                val chosenCal = writable.firstOrNull { it.id == targetCalendarIdOverride }
                    ?: writable.firstOrNull { it.id == savedPrefId }
                    ?: writable.firstOrNull { it.isPrimary }
                    ?: writable.firstOrNull()
                if (chosenCal != null) {
                    GoogleWorkspaceBridge.upsertEventInPixelCalendar(appCtx, chosenCal.id, payload).fold(
                        onSuccess = {
                            refreshGoogleCalendarAndGmail(silent = true, includeRemoteApis = false)
                            val msg = "Added '${payload.title}' to ${chosenCal.displayName}!"
                            setGoogleHubSyncing(false, msg)
                            postBanner(msg)
                        },
                        onFailure = {
                            GoogleWorkspaceBridge.openPreFilledCalendarInsertIntent(
                                appCtx, payload.title, payload.description, payload.dateIso, payload.startTime24
                            )
                        }
                    )
                    return@launch
                }
            }

            // Fallback: open native Pixel Google Calendar app pre-filled!
            GoogleWorkspaceBridge.openPreFilledCalendarInsertIntent(
                appCtx, payload.title, payload.description, payload.dateIso, payload.startTime24
            )
        }
    }

    fun logGmailItemToBudget(item: FinancialGmailItem, saveAsRecurringBill: Boolean = false) {
        val amount = item.detectedAmount ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val classified = com.geist.homekey.domain.TransactionClassifier.classify(
                rawDescription = "${item.subject} ${item.from}",
                signedAmount = if (item.categoryType == "INCOME") amount else -amount,
                accountType = "CHECKING",
            )
            if (saveAsRecurringBill) {
                val dueDay = runCatching { LocalDate.parse(item.dateIso).dayOfMonth }.getOrDefault(15)
                dao.upsertRecurringBill(
                    RecurringBillEntity(
                        id = "bill_gm_${UUID.randomUUID().toString().take(8)}",
                        title = item.from.ifBlank { classified.cleanTitle }.take(36),
                        categoryId = classified.categoryId.ifBlank { "cat_utilities" },
                        amount = amount,
                        dueDayOfMonth = dueDay,
                        autoPay = true,
                    )
                )
                markDirtyAndSync()
                val msg = "Saved ${item.from.ifBlank { item.subject }} (${com.geist.homekey.ui.theme.MoneyFormat.dollars(amount)}/mo) to Recurring Bills!"
                setGoogleHubSyncing(false, msg)
                postBanner(msg)
            } else {
                val txType = if (item.categoryType == "INCOME") "INCOME" else "EXPENSE"
                dao.upsertTransaction(
                    BudgetTransactionEntity(
                        id = "tx_gm_manual_${UUID.randomUUID().toString().take(8)}",
                        dateIso = item.dateIso,
                        monthKey = item.dateIso.take(7),
                        type = txType,
                        categoryId = if (txType == "INCOME") "income" else classified.categoryId,
                        title = classified.cleanTitle.ifBlank { item.from }.take(42),
                        amount = amount,
                        note = "Logged from Gmail (${item.accountEmail})",
                        merchantRaw = item.subject.take(80),
                        sourceChannel = "GMAIL_RECEIPT",
                        externalSyncId = item.id,
                    )
                )
                markDirtyAndSync()
                val msg = "Logged ${com.geist.homekey.ui.theme.MoneyFormat.dollars(amount)} from ${item.accountEmail} to Budget!"
                setGoogleHubSyncing(false, msg)
                postBanner(msg)
            }
        }
    }

    private fun setGoogleHubSyncing(syncing: Boolean, message: String) {
        _session.value = _session.value.copy(
            googleHub = _session.value.googleHub.copy(
                isSyncing = syncing,
                statusMessage = message,
            )
        )
    }

    fun pullFromOAuthGoogleDrive() {
        val appCtx = getApplication<Application>()
        viewModelScope.launch(Dispatchers.IO) {
            val accounts = dao.getAllGoogleAccounts()
            if (accounts.isEmpty()) {
                setSyncing(false, "Connect a Google Account or use 'Restore from Drive File' first.")
                return@launch
            }
            setSyncing(true, "Downloading ${CloudSyncManager.DRIVE_SYNC_FILENAME} from Google Drive...")
            val clientId = dao.getSettingValue("googleOAuthClientId")
            val fresh = CloudSyncManager.ensureFreshAccessToken(clientId, accounts.first(), appCtx)
            if (fresh == null) {
                setSyncing(false, "Google token expired — tap Re-Authorize.")
                return@launch
            }
            dao.upsertGoogleAccount(fresh)
            CloudSyncManager.downloadVaultFromGoogleDrive(fresh.accessToken).fold(
                onSuccess = { json ->
                    val count = VaultSerializer.importAndMergeVaultJson(dao, json, overwriteGoalAlways = true)
                    dao.markAllTransactionsSynced()
                    dao.upsertSetting(AppSettingEntity("dirtyOfflineEdits", "0"))
                    val stamp = LocalTime.now().format(DateTimeFormatter.ofPattern("h:mm a"))
                    val msg = "Pulled & merged $count records from ${fresh.email} Drive ($stamp)"
                    dao.upsertSetting(AppSettingEntity("lastCloudSyncStatus", msg))
                    HomeKeyWidgetProvider.refreshAllWidgets(appCtx)
                    setSyncing(false, msg)
                },
                onFailure = { err ->
                    setSyncing(false, "Drive download note: ${err.message}")
                }
            )
        }
    }

    fun pullFromCustomEndpoint() {
        val appCtx = getApplication<Application>()
        viewModelScope.launch(Dispatchers.IO) {
            val url = dao.getSettingValue("customSyncEndpointUrl").orEmpty()
            val token = dao.getSettingValue("customSyncBearerToken").orEmpty()
            if (url.isBlank()) {
                postBanner("Set a custom HTTPS endpoint URL first.")
                return@launch
            }
            setSyncing(true, "Pulling vault from custom cloud endpoint...")
            CloudSyncManager.pullFromCustomCloudEndpoint(url, token).fold(
                onSuccess = { json ->
                    val count = VaultSerializer.importAndMergeVaultJson(dao, json, overwriteGoalAlways = true)
                    dao.markAllTransactionsSynced()
                    dao.upsertSetting(AppSettingEntity("dirtyOfflineEdits", "0"))
                    HomeKeyWidgetProvider.refreshAllWidgets(appCtx)
                    setSyncing(false, "Pulled & merged $count records from cloud server!")
                },
                onFailure = { err ->
                    setSyncing(false, "Cloud pull failed: ${err.message}")
                }
            )
        }
    }

    fun exportFileToUri(uri: Uri, asCsv: Boolean) {
        val appCtx = getApplication<Application>()
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val payload = if (asCsv) VaultSerializer.exportCsvReport(dao) else VaultSerializer.exportVaultJson(dao)
                appCtx.contentResolver.openOutputStream(uri, "wt")?.use {
                    it.write(payload.toByteArray(Charsets.UTF_8))
                }
            }.fold(
                onSuccess = {
                    postBanner(if (asCsv) "Exported CSV spreadsheet!" else "Exported full JSON vault backup!")
                },
                onFailure = { err ->
                    postBanner("Export failed: ${err.message}")
                }
            )
        }
    }

    private suspend fun markDirtyAndSync() {
        val appCtx = getApplication<Application>()
        HomeKeyWidgetProvider.refreshAllWidgets(appCtx)
        val curDirty = (dao.getSettingValue("dirtyOfflineEdits")?.toIntOrNull() ?: 0) + 1
        dao.upsertSetting(AppSettingEntity("dirtyOfflineEdits", curDirty.toString()))
        if (dao.getSettingValue("autoCloudSync") != "false") {
            scheduleAutoCloudBackup(immediate = false)
        }
    }

    private fun scheduleAutoCloudBackup(immediate: Boolean) {
        autoSyncJob?.cancel()
        autoSyncJob = viewModelScope.launch(Dispatchers.IO) {
            if (!immediate) delay(1_200L)
            syncNowToAllConnectedClouds(manual = false)
        }
    }

    fun syncNowToAllConnectedClouds(manual: Boolean = true) {
        val appCtx = getApplication<Application>()
        viewModelScope.launch(Dispatchers.IO) {
            if (manual) setSyncing(true, "Syncing local vault to cloud...")
            val payload = VaultSerializer.exportVaultJson(dao)
            val persistedUri = dao.getSettingValue("persistedDriveUri").orEmpty()
            val customUrl = dao.getSettingValue("customSyncEndpointUrl").orEmpty()
            val customToken = dao.getSettingValue("customSyncBearerToken").orEmpty()
            val accounts = dao.getAllGoogleAccounts().filter { it.autoSyncEnabled }
            val online = CloudSyncManager.isCurrentlyOnline(appCtx)

            val syncedTargets = mutableListOf<String>()
            var lastErr = ""

            if (persistedUri.isNotBlank()) {
                CloudSyncManager.writeToPersistedDriveUri(appCtx, persistedUri, payload).fold(
                    onSuccess = {
                        syncedTargets.add(if (online) "Pixel Google Drive" else "Google Drive (queued for Wi-Fi/5G)")
                    },
                    onFailure = { lastErr = it.message.orEmpty() }
                )
            }

            if (online) {
                if (accounts.isNotEmpty()) {
                    val clientId = dao.getSettingValue("googleOAuthClientId")
                    val fresh = CloudSyncManager.ensureFreshAccessToken(clientId, accounts.first(), appCtx)
                    if (fresh != null) {
                        dao.upsertGoogleAccount(fresh)
                        CloudSyncManager.uploadVaultToGoogleDrive(fresh.accessToken, payload).fold(
                            onSuccess = { syncedTargets.add("Drive Cloud (${fresh.email})") },
                            onFailure = { lastErr = it.message.orEmpty() }
                        )
                    }
                }
                if (customUrl.isNotBlank()) {
                    CloudSyncManager.pushToCustomCloudEndpoint(customUrl, customToken, payload).fold(
                        onSuccess = { syncedTargets.add("Cloud Server") },
                        onFailure = { lastErr = it.message.orEmpty() }
                    )
                }
            }

            val stamp = LocalTime.now().format(DateTimeFormatter.ofPattern("h:mm a"))
            if (syncedTargets.isNotEmpty() && online) {
                dao.markAllTransactionsSynced()
                dao.upsertSetting(AppSettingEntity("dirtyOfflineEdits", "0"))
                val msg = "Synced to ${syncedTargets.joinToString(" + ")} at $stamp"
                dao.upsertSetting(AppSettingEntity("lastCloudSyncStatus", msg))
                setSyncing(false, if (manual) msg else _session.value.cloud.statusBanner)
            } else if (!online) {
                val dirty = dao.getSettingValue("dirtyOfflineEdits")?.toIntOrNull() ?: 0
                val msg = "Offline Mode · $dirty change(s) saved in Room SQLite & queued for auto-sync"
                dao.upsertSetting(AppSettingEntity("lastCloudSyncStatus", msg))
                setSyncing(false, if (manual) msg else _session.value.cloud.statusBanner)
            } else {
                val msg = if (lastErr.isNotBlank()) {
                    "Sync error: $lastErr"
                } else {
                    "Saved locally on Pixel ($stamp) · Tap 'Link Google Drive File' to enable cloud sync"
                }
                if (manual) dao.upsertSetting(AppSettingEntity("lastCloudSyncStatus", msg))
                setSyncing(false, if (manual) msg else _session.value.cloud.statusBanner)
            }
        }
    }

    fun checkForAppUpdate(repoOverride: String? = null, silent: Boolean = false) {
        viewModelScope.launch(Dispatchers.IO) {
            val repo = repoOverride?.trim()?.takeIf { it.isNotBlank() }
                ?: dao.getSettingValue("githubRepoSlug")?.takeIf { it.isNotBlank() }
                ?: AppUpdater.DEFAULT_REPO
            if (!silent) {
                _session.value = _session.value.copy(
                    cloud = _session.value.cloud.copy(
                        updateChecking = true,
                        updateStatusMessage = "Checking GitHub Releases for $repo...",
                    )
                )
            }
            AppUpdater.checkLatestRelease(repo, BuildConfig.VERSION_NAME).fold(
                onSuccess = { info ->
                    val msg = if (info.isNewer) {
                        "New release ${info.tagName} is ready to install!"
                    } else {
                        "Up to date — installed v${BuildConfig.VERSION_NAME} matches latest release (${info.tagName})."
                    }
                    _session.value = _session.value.copy(
                        cloud = _session.value.cloud.copy(
                            updateChecking = false,
                            latestRelease = info,
                            updateStatusMessage = msg,
                            statusBanner = if (!silent) msg else _session.value.cloud.statusBanner,
                        )
                    )
                },
                onFailure = { err ->
                    _session.value = _session.value.copy(
                        cloud = _session.value.cloud.copy(
                            updateChecking = false,
                            updateStatusMessage = "Update check: ${err.message}",
                            statusBanner = if (!silent) "Update check: ${err.message}" else _session.value.cloud.statusBanner,
                        )
                    )
                }
            )
        }
    }

    fun downloadAndInstallUpdate(info: ReleaseUpdateInfo) {
        val appCtx = getApplication<Application>()
        _session.value = _session.value.copy(
            cloud = _session.value.cloud.copy(
                updateDownloadProgress = 1,
                updateStatusMessage = "Downloading ${info.tagName} signed Pixel APK...",
            )
        )
        viewModelScope.launch(Dispatchers.IO) {
            AppUpdater.downloadApkToCache(
                context = appCtx,
                downloadUrl = info.apkDownloadUrl,
                targetFilename = "HomeKeyBudget-${info.tagName}.apk",
                onProgress = { pct ->
                    _session.value = _session.value.copy(
                        cloud = _session.value.cloud.copy(updateDownloadProgress = pct)
                    )
                }
            ).fold(
                onSuccess = { file: File ->
                    val launchedDirectly = kotlinx.coroutines.withContext(Dispatchers.Main) {
                        AppUpdater.promptInstallApk(appCtx, file)
                    }
                    _session.value = _session.value.copy(
                        cloud = _session.value.cloud.copy(
                            updateDownloadProgress = null,
                            pendingInstallApkPath = if (launchedDirectly) "" else file.absolutePath,
                            updateStatusMessage = if (launchedDirectly) {
                                "Launching Pixel package installer for ${info.tagName}..."
                            } else {
                                "Enable 'Allow from this source' in Pixel Settings, then tap 'Finish Installing Downloaded Update' below."
                            },
                        )
                    )
                },
                onFailure = { err ->
                    _session.value = _session.value.copy(
                        cloud = _session.value.cloud.copy(
                            updateDownloadProgress = null,
                            updateStatusMessage = "Download failed: ${err.message}",
                            statusBanner = "Download failed: ${err.message}",
                        )
                    )
                }
            )
        }
    }

    fun resumePendingApkInstall() {
        val path = _session.value.cloud.pendingInstallApkPath
        if (path.isBlank()) return
        val file = File(path)
        if (!file.isFile) return
        val appCtx = getApplication<Application>()
        val launched = AppUpdater.promptInstallApk(appCtx, file)
        if (launched) {
            _session.value = _session.value.copy(
                cloud = _session.value.cloud.copy(
                    pendingInstallApkPath = "",
                    updateStatusMessage = "Launching Pixel package installer...",
                )
            )
        }
    }

    // ========================================================================
    // v1.5.0 POWER TOOLS: DIAMOND GUARDRAIL, ZILLOW SHORTLIST, SWEEPS & FICO
    // ========================================================================

    fun toggleDiamondOnlyMode(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertSetting(AppSettingEntity("diamondOnlyMode", enabled.toString()))
            syncHouseGoalFromLinkedAccountsInternal()
            markDirtyAndSync()
            postBanner(
                if (enabled) "💎 Diamond-Only Money Guardrail ON — excluding all non-Diamond accounts & alerts."
                else "Diamond-Only Guardrail OFF — counting all enabled accounts."
            )
        }
    }

    fun toggleAccountIncludeInBudget(accountId: String, include: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = dao.getAllFinancialAccounts().firstOrNull { it.id == accountId } ?: return@launch
            val diamondOnly = dao.getSettingValue("diamondOnlyMode") != "false"
            if (include && diamondOnly && !existing.isDiamondAccount()) {
                postBanner("${existing.institutionName} is non-Diamond — kept excluded while Diamond-Only Guardrail is ON.")
                return@launch
            }
            val updated = existing.copy(
                includeInBudgetAndCash = include,
                includeInHouseFund = if (!include) false else existing.includeInHouseFund,
                lastSyncedLabel = if (include) "Counted in Diamond Vault" else "Sub-account excluded",
                updatedAt = System.currentTimeMillis(),
            )
            dao.upsertFinancialAccount(updated)
            syncHouseGoalFromLinkedAccountsInternal()
            markDirtyAndSync()
            postBanner(
                if (include) "Included ${existing.accountName} in your Diamond Vault."
                else "Excluded ${existing.accountName} from cash, income & house savings."
            )
        }
    }

    fun handleSharedListingText(sharedText: String?) {
        if (sharedText.isNullOrBlank()) return
        val draft = HomeBuyerPowerTools.parseSharedListingText(sharedText)
        _session.value = _session.value.copy(
            activeTab = AppTab.HOUSE_HUNT,
            workspaceModeOverride = WorkspaceMode.HOMEBUYER,
            hasUserChosenTab = true,
            sharedListingDraft = draft,
        )
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertSetting(AppSettingEntity("activeWorkspaceMode", WorkspaceMode.HOMEBUYER.name))
        }
    }

    fun clearSharedListingDraft() {
        _session.value = _session.value.copy(sharedListingDraft = null)
    }

    fun savePropertyToShortlist(
        existingId: String?,
        address: String,
        listingUrl: String,
        askingPrice: Double,
        annualPropertyTax: Double,
        monthlyHoa: Double,
        bedrooms: Int,
        bathrooms: Double,
        sqft: Int,
        prosNote: String,
        consNote: String,
        openHouseDateIso: String,
        roundTripCommuteMiles: Double? = null,
        commuteDaysPerWeek: Int? = null,
        heatingUtilityProfile: String? = null,
    ) {
        if (address.isBlank() || askingPrice <= 0.0) return
        viewModelScope.launch(Dispatchers.IO) {
            val id = existingId ?: "prop_${UUID.randomUUID().toString().take(10)}"
            val existing = dao.getAllSavedProperties().firstOrNull { it.id == id }
            dao.upsertSavedProperty(
                SavedPropertyEntity(
                    id = id,
                    address = address.trim(),
                    listingUrl = listingUrl.trim(),
                    askingPrice = askingPrice,
                    annualPropertyTax = annualPropertyTax.coerceAtLeast(0.0),
                    monthlyHoa = monthlyHoa.coerceAtLeast(0.0),
                    bedrooms = bedrooms.coerceIn(1, 12),
                    bathrooms = bathrooms.coerceIn(1.0, 10.0),
                    sqft = sqft.coerceAtLeast(200),
                    prosNote = prosNote.trim(),
                    consNote = consNote.trim(),
                    openHouseDateIso = openHouseDateIso.trim(),
                    tourPhotoUris = existing?.tourPhotoUris.orEmpty(),
                    tourChecklistCsv = existing?.tourChecklistCsv.orEmpty(),
                    estimatedRepairCost = existing?.estimatedRepairCost ?: 0.0,
                    roundTripCommuteMiles = (roundTripCommuteMiles ?: existing?.roundTripCommuteMiles ?: 0.0).coerceAtLeast(0.0),
                    commuteDaysPerWeek = (commuteDaysPerWeek ?: existing?.commuteDaysPerWeek ?: 5).coerceIn(0, 7),
                    heatingUtilityProfile = heatingUtilityProfile ?: existing?.heatingUtilityProfile ?: "NATURAL_GAS",
                    updatedAt = System.currentTimeMillis(),
                )
            )
            _session.value = _session.value.copy(sharedListingDraft = null)
            markDirtyAndSync()
            postBanner("Saved '${address.trim()}' to your House Shortlist & graded against your Diamond Vault!")
        }
    }

    fun deleteSavedProperty(propertyId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.deleteSavedProperty(propertyId)
            markDirtyAndSync()
        }
    }

    fun promotePropertyToPrimaryGoal(property: SavedPropertyEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            val goal = dao.getHouseGoal() ?: SeedData.defaultHouseGoal()
            val derivedTaxPct = if (property.annualPropertyTax > 0.0 && property.askingPrice > 0.0) {
                (property.annualPropertyTax / property.askingPrice) * 100.0
            } else {
                goal.propertyTaxRatePercent
            }
            dao.upsertHouseGoal(
                goal.copy(
                    goalName = property.address.take(42),
                    targetHomePrice = property.askingPrice,
                    propertyTaxRatePercent = derivedTaxPct,
                    hoaMonthly = property.monthlyHoa,
                    updatedAt = System.currentTimeMillis(),
                )
            )
            markDirtyAndSync()
            postBanner("Set '${property.address}' (${com.geist.homekey.ui.theme.MoneyFormat.wholeDollars(property.askingPrice)}) as your Primary House Goal!")
        }
    }

    fun sweepAmountToDiamondHouseFund(amount: Double, title: String) {
        val cleanAmt = amount.coerceAtLeast(0.0)
        if (cleanAmt < 1.0) return
        viewModelScope.launch(Dispatchers.IO) {
            val todayIso = LocalDate.now().toString()
            val diamondOnly = dao.getSettingValue("diamondOnlyMode") != "false"
            val eligibleAccounts = dao.getAllFinancialAccounts()
                .filter { HomeBuyerPowerTools.isAccountEligibleForMoney(it, diamondOnly) }
            val diamondHouseAcct = eligibleAccounts.firstOrNull {
                it.accountType == "HOUSE_HYSA" || it.includeInHouseFund
            }

            if (diamondHouseAcct != null) {
                dao.upsertFinancialAccount(
                    diamondHouseAcct.copy(
                        currentBalance = diamondHouseAcct.currentBalance + cleanAmt,
                        updatedAt = System.currentTimeMillis(),
                    )
                )
            } else if (eligibleAccounts.isNotEmpty()) {
                // Single Diamond account (e.g. Checking only): earmark into Virtual Home Down Payment bucket (clamped to real Diamond cash)
                val totalCash = eligibleAccounts
                    .filter { it.accountType in setOf("CHECKING", "HOUSE_HYSA", "EMERGENCY_SAVINGS") }
                    .sumOf { it.currentBalance.coerceAtLeast(0.0) }
                val curAlloc = com.geist.homekey.domain.VirtualBucketsEngine.parseAllocation(
                    dao.getSettingValue("virtualBucketsJson")
                )
                val updatedHome = (curAlloc.homeDownPaymentDollars + cleanAmt).coerceAtMost(totalCash)
                dao.upsertSetting(
                    AppSettingEntity(
                        "virtualBucketsJson",
                        com.geist.homekey.domain.VirtualBucketsEngine.serializeAllocation(
                            curAlloc.copy(homeDownPaymentDollars = updatedHome)
                        )
                    )
                )
            } else if (dao.getAllFinancialAccounts().isEmpty()) {
                val goal = dao.getHouseGoal() ?: SeedData.defaultHouseGoal()
                dao.upsertHouseGoal(
                    goal.copy(
                        currentSavedAmount = goal.currentSavedAmount + cleanAmt,
                        updatedAt = System.currentTimeMillis(),
                    )
                )
            }

            dao.upsertHouseDeposit(
                HouseDepositEntity(
                    id = "dep_${UUID.randomUUID().toString().take(10)}",
                    dateIso = todayIso,
                    sourceType = "BUDGET_SWEEP",
                    title = title,
                    amount = cleanAmt,
                    note = "Swept from Diamond budget cash",
                )
            )
            dao.upsertTransaction(
                BudgetTransactionEntity(
                    id = "tx_sweep_${UUID.randomUUID().toString().take(10)}",
                    dateIso = todayIso,
                    monthKey = todayIso.take(7),
                    type = "HOUSE_DEPOSIT",
                    categoryId = "house_fund",
                    title = title,
                    amount = cleanAmt,
                    note = "Diamond House Fund Sweep",
                    accountId = diamondHouseAcct?.id.orEmpty(),
                )
            )
            syncHouseGoalFromLinkedAccountsInternal()
            markDirtyAndSync()
            postBanner("Set aside ${com.geist.homekey.ui.theme.MoneyFormat.wholeDollars(cleanAmt)} toward your Home Down Payment!")
        }
    }

    fun updateFicoScore(newScore: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertSetting(AppSettingEntity("currentFicoScore", newScore.coerceIn(580, 850).toString()))
        }
    }

    fun toggleUnderwritingChecklistItem(key: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = dao.getSettingValue("underwritingCheckedKeys")
                .orEmpty()
                .split(",")
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .toMutableSet()
            if (key in current) current.remove(key) else current.add(key)
            dao.upsertSetting(AppSettingEntity("underwritingCheckedKeys", current.joinToString(",")))
            markDirtyAndSync()
        }
    }

    fun updateCoBuyerConfig(
        enabled: Boolean,
        monthlyNetIncome: Double,
        monthlyDebts: Double,
        monthlyHouseContribution: Double,
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertSettings(
                listOf(
                    AppSettingEntity("coBuyerEnabled", enabled.toString()),
                    AppSettingEntity("coBuyerMonthlyNetIncome", monthlyNetIncome.coerceAtLeast(0.0).toString()),
                    AppSettingEntity("coBuyerMonthlyDebts", monthlyDebts.coerceAtLeast(0.0).toString()),
                    AppSettingEntity("coBuyerMonthlyHouseContribution", monthlyHouseContribution.coerceAtLeast(0.0).toString()),
                )
            )
            markDirtyAndSync()
        }
    }

    fun dismissBanner() {
        _session.value = _session.value.copy(
            cloud = _session.value.cloud.copy(statusBanner = "")
        )
    }

    private fun postBanner(message: String) {
        _session.value = _session.value.copy(
            cloud = _session.value.cloud.copy(statusBanner = message)
        )
    }

    private fun setSyncing(syncing: Boolean, banner: String) {
        _session.value = _session.value.copy(
            cloud = _session.value.cloud.copy(
                isSyncing = syncing,
                statusBanner = banner,
            )
        )
    }

    private fun setBankSyncing(syncing: Boolean, banner: String) {
        _session.value = _session.value.copy(
            cloud = _session.value.cloud.copy(
                isBankSyncing = syncing,
                statusBanner = banner,
            )
        )
    }

    /**
     * Retroactively cleans merchant titles and categories across all stored transactions
     * using the user's saved Merchant Cleanup Rules.
     */
    fun applyMerchantRulesToExistingTransactions() {
        viewModelScope.launch(Dispatchers.IO) {
            val rules = com.geist.homekey.domain.HomeKeyPowerPlusEngine.parseMerchantRules(
                dao.getSettingValue("merchantRulesRaw")
            )
            if (rules.isEmpty()) {
                postBanner("Add a Merchant Rule first.")
                return@launch
            }
            val allTxs = dao.getAllTransactions()
            var updated = 0
            val toSave = mutableListOf<BudgetTransactionEntity>()
            for (tx in allTxs) {
                val rawText = "${tx.title} ${tx.merchantRaw}".trim()
                val (cleanTitle, cleanCat) = com.geist.homekey.domain.HomeKeyPowerPlusEngine.applyMerchantRules(
                    rawTitle = rawText,
                    fallbackCategoryId = tx.categoryId,
                    rules = rules,
                )
                if (cleanTitle != rawText && (cleanTitle != tx.title || cleanCat != tx.categoryId)) {
                    toSave.add(tx.copy(title = cleanTitle, categoryId = cleanCat, updatedAt = System.currentTimeMillis()))
                    updated++
                }
            }
            if (toSave.isNotEmpty()) {
                dao.upsertTransactions(toSave)
                markDirtyAndSync()
            }
            postBanner(
                if (updated > 0) "Cleaned $updated transaction(s) with your Merchant Rules."
                else "No matching transactions needed cleanup."
            )
        }
    }

    fun configureSetAsideReminder(
        enabled: Boolean,
        frequency: String,
        hourOfDay: Int,
        amountMode: String,
        customAmount: Double,
    ) {
        val appCtx = getApplication<Application>()
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertSettings(
                listOf(
                    AppSettingEntity("setAsideAlertEnabled", enabled.toString()),
                    AppSettingEntity("setAsideFrequency", frequency),
                    AppSettingEntity("setAsideHour", hourOfDay.toString()),
                    AppSettingEntity("setAsideAmountMode", amountMode),
                    AppSettingEntity("setAsideCustomAmount", customAmount.toInt().toString()),
                )
            )
            com.geist.homekey.autopilot.SetAsideReminderScheduler.scheduleOrCancel(
                context = appCtx,
                enabled = enabled,
                frequency = frequency,
                hourOfDay = hourOfDay,
            )
            postBanner(
                if (enabled) "Set-aside reminder scheduled."
                else "Set-aside reminder paused."
            )
        }
    }

    fun sendTestSetAsideReminder() {
        val appCtx = getApplication<Application>()
        viewModelScope.launch(Dispatchers.IO) {
            val sent = com.geist.homekey.autopilot.SetAsideReminderScheduler.postSetAsideNotification(
                context = appCtx,
                isTest = true,
            )
            postBanner(
                if (sent) "Sent a test set-aside notification to your Pixel."
                else "Allow notifications first to receive set-aside alerts."
            )
        }
    }

    // ========================================================================
    // v2.1.0 FLAGSHIP UPGRADES: VIRTUAL BUCKETS, CHECKBOOK EDITOR/SPLITS,
    // AI COACH, RECEIPT & LOAN-ESTIMATE OCR, TOUR SCORECARD & BIOMETRIC LOCK
    // ========================================================================

    fun saveVirtualBucketsAllocation(
        homeDownPaymentDollars: Double,
        billsHoldbackDollars: Double,
        emergencyCushionDollars: Double,
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val diamondOnly = dao.getSettingValue("diamondOnlyMode") != "false"
            val scope = HomeBuyerPowerTools.evaluateDiamondScope(dao.getAllFinancialAccounts(), diamondOnly)
            val evaluated = com.geist.homekey.domain.VirtualBucketsEngine.evaluateBuckets(
                totalRealDiamondCash = scope.eligibleDiamondCashTotal,
                dedicatedHouseAccountCash = scope.eligibleDiamondHouseCash,
                allocation = com.geist.homekey.domain.VirtualBucketsAllocation(
                    homeDownPaymentDollars = homeDownPaymentDollars,
                    billsHoldbackDollars = billsHoldbackDollars,
                    emergencyCushionDollars = emergencyCushionDollars,
                ),
            )
            val serialized = com.geist.homekey.domain.VirtualBucketsEngine.serializeAllocation(
                com.geist.homekey.domain.VirtualBucketsAllocation(
                    homeDownPaymentDollars = evaluated.earmarkedHomeDownPayment,
                    billsHoldbackDollars = evaluated.earmarkedBillsHoldback,
                    emergencyCushionDollars = evaluated.earmarkedEmergencyCushion,
                )
            )
            dao.upsertSetting(AppSettingEntity("virtualBucketsJson", serialized))
            HomeKeyWidgetProvider.refreshAllWidgets(getApplication())
            markDirtyAndSync()
            postBanner(
                "Updated Virtual Buckets: ${com.geist.homekey.ui.theme.MoneyFormat.wholeDollars(evaluated.earmarkedHomeDownPayment)} Home · " +
                    "${com.geist.homekey.ui.theme.MoneyFormat.wholeDollars(evaluated.spendableUnallocatedCash)} Spendable."
            )
        }
    }

    fun updateCheckbookTransaction(
        existing: BudgetTransactionEntity,
        newTitle: String,
        newCategoryId: String,
        newNote: String,
        isCleared: Boolean,
        receiptUri: String,
        alwaysApplyMerchantRule: Boolean,
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val cleanTitle = newTitle.trim().ifBlank { existing.title }
            val resolvedCat = when (existing.type) {
                "INCOME" -> "income"
                "HOUSE_DEPOSIT" -> "house_fund"
                else -> newCategoryId.ifBlank { existing.categoryId }
            }
            val cleanReceipt = receiptUri.trim()
            dao.upsertTransaction(
                existing.copy(
                    title = cleanTitle,
                    categoryId = resolvedCat,
                    note = newNote.trim(),
                    isCleared = isCleared,
                    receiptUri = cleanReceipt,
                    pendingCloudSync = true,
                    updatedAt = System.currentTimeMillis(),
                )
            )
            if (cleanReceipt.isNotBlank() && cleanReceipt != existing.receiptUri) {
                indexReceiptPhotoPathOfflineInternal(existing.id, cleanReceipt)
            }
            if (alwaysApplyMerchantRule && existing.type == "EXPENSE") {
                val matchKey = com.geist.homekey.domain.HomeKeyPowerPlusEngine.normalizeMerchantKey(
                    existing.merchantRaw.ifBlank { existing.title }
                ).takeIf { it.length >= 3 } ?: cleanTitle.lowercase()
                val curRules = com.geist.homekey.domain.HomeKeyPowerPlusEngine.parseMerchantRules(
                    dao.getSettingValue("merchantRulesRaw")
                )
                val merged = curRules.filterNot { it.matchSubstring.equals(matchKey, ignoreCase = true) } +
                    com.geist.homekey.domain.MerchantCleanupRule(
                        matchSubstring = matchKey,
                        cleanDisplayName = cleanTitle,
                        categoryId = resolvedCat,
                    )
                dao.upsertSetting(
                    AppSettingEntity(
                        "merchantRulesRaw",
                        com.geist.homekey.domain.HomeKeyPowerPlusEngine.serializeMerchantRules(merged)
                    )
                )
            }
            HomeKeyWidgetProvider.refreshAllWidgets(getApplication())
            markDirtyAndSync()
            postBanner(
                if (alwaysApplyMerchantRule) "Updated entry & saved merchant rule for '$cleanTitle'."
                else "Updated '$cleanTitle' in your Checkbook."
            )
        }
    }

    fun splitCheckbookTransaction(
        original: BudgetTransactionEntity,
        firstCategoryId: String,
        firstAmount: Double,
        firstTitle: String,
        secondCategoryId: String,
        secondTitle: String,
    ) {
        val pair = com.geist.homekey.domain.VirtualBucketsEngine.splitTransactionExact(
            original = original,
            firstCategoryId = firstCategoryId,
            firstAmount = firstAmount,
            firstTitle = firstTitle,
            secondCategoryId = secondCategoryId,
            secondTitle = secondTitle,
        )
        if (pair == null) {
            postBanner("Enter a split amount between $0.01 and ${com.geist.homekey.ui.theme.MoneyFormat.dollarsAndCents(original.amount - 0.01)}.")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertTransactions(listOf(pair.first, pair.second))
            HomeKeyWidgetProvider.refreshAllWidgets(getApplication())
            markDirtyAndSync()
            postBanner(
                "Split into ${com.geist.homekey.ui.theme.MoneyFormat.dollarsAndCents(pair.first.amount)} + " +
                    "${com.geist.homekey.ui.theme.MoneyFormat.dollarsAndCents(pair.second.amount)}."
            )
        }
    }

    fun logScannedReceiptTransaction(
        merchantTitle: String,
        amount: Double,
        categoryId: String,
        dateIso: String,
        receiptPath: String,
        note: String,
        rawOcrText: String = "",
    ) {
        if (amount <= 0.0) {
            postBanner("Enter a receipt total greater than $0.00.")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val cleanDate = dateIso.trim().ifBlank { LocalDate.now().toString() }
            val diamondOnly = dao.getSettingValue("diamondOnlyMode") != "false"
            val checkingAcct = dao.getAllFinancialAccounts()
                .filter { HomeBuyerPowerTools.isAccountEligibleForMoney(it, diamondOnly) }
                .firstOrNull { it.accountType == "CHECKING" }
            val newTxId = "tx_rcpt_${UUID.randomUUID().toString().take(10)}"
            dao.upsertTransaction(
                BudgetTransactionEntity(
                    id = newTxId,
                    dateIso = cleanDate,
                    monthKey = cleanDate.take(7),
                    type = "EXPENSE",
                    categoryId = categoryId.ifBlank { "cat_shopping" },
                    title = merchantTitle.trim().ifBlank { "Scanned Receipt" },
                    amount = amount,
                    note = note.trim().ifBlank { "Scanned via Pixel Camera OCR" },
                    accountId = checkingAcct?.id.orEmpty(),
                    sourceChannel = "MANUAL",
                    pendingCloudSync = true,
                    isCleared = true,
                    receiptUri = receiptPath,
                    updatedAt = System.currentTimeMillis(),
                )
            )
            if (rawOcrText.isNotBlank()) {
                var updatedIndex = com.geist.homekey.domain.FlagshipV56Engine.upsertReceiptOcrIndexJson(
                    dao.getSettingValue("receiptOcrIndexJson"),
                    newTxId,
                    rawOcrText,
                )
                if (receiptPath.isNotBlank()) {
                    updatedIndex = com.geist.homekey.domain.FlagshipV56Engine.upsertReceiptOcrIndexJson(
                        updatedIndex,
                        receiptPath,
                        rawOcrText,
                    )
                }
                dao.upsertSetting(AppSettingEntity("receiptOcrIndexJson", updatedIndex))
            } else if (receiptPath.isNotBlank()) {
                indexReceiptPhotoPathOfflineInternal(newTxId, receiptPath)
            }
            HomeKeyWidgetProvider.refreshAllWidgets(getApplication())
            markDirtyAndSync()
            postBanner("Logged & OCR-indexed receipt '${merchantTitle.ifBlank { "Receipt" }}' (${com.geist.homekey.ui.theme.MoneyFormat.dollarsAndCents(amount)})!")
        }
    }

    fun applyScannedLoanEstimateToQuoteChecker(scan: com.geist.homekey.domain.ParsedLoanEstimateScan) {
        _session.value = _session.value.copy(
            activeTab = AppTab.BUYER_TOOLS,
            workspaceModeOverride = WorkspaceMode.HOMEBUYER,
            hasUserChosenTab = true,
            requestedToolKey = "LOAN_ESTIMATE",
            scannedLoanEstimate = scan,
        )
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertSetting(AppSettingEntity("activeWorkspaceMode", WorkspaceMode.HOMEBUYER.name))
        }
        postBanner("Loaded scanned Loan Estimate (${scan.lenderName}) into Quote Comparator!")
    }

    fun clearScannedLoanEstimate() {
        _session.value = _session.value.copy(scannedLoanEstimate = null)
    }

    fun askMoneyCoach(question: String) {
        val cleanQ = question.trim()
        if (cleanQ.isBlank()) return
        val snapshot = uiState.value
        val userMsg = com.geist.homekey.domain.CoachChatMessage(
            id = "usr_${System.currentTimeMillis()}",
            isUser = true,
            text = cleanQ,
            sourceBadge = "You",
        )
        _session.value = _session.value.copy(
            coachMessages = _session.value.coachMessages + userMsg,
            coachBusy = true,
        )
        viewModelScope.launch(Dispatchers.IO) {
            val safeTransfer = com.geist.homekey.domain.HomeKeyPowerPlusEngine.computeSafeHouseTransfer(
                eligibleDiamondAccounts = snapshot.diamondScope.eligibleAccounts,
                recurringBills = snapshot.recurringBills,
            )
            val ctx = com.geist.homekey.domain.CoachFinancialContext(
                selectedMonthKey = snapshot.selectedMonthKey,
                houseGoal = snapshot.houseGoal,
                diamondScope = snapshot.diamondScope,
                virtualBuckets = snapshot.virtualBuckets,
                checkbookReport = snapshot.checkbookReport,
                safeTransferPlan = safeTransfer,
                categories = snapshot.categories,
                monthTransactions = snapshot.monthTransactions,
                allTransactionsCount = snapshot.allTransactionsCount,
                recurringBills = snapshot.recurringBills,
                detectedRecurringBills = snapshot.detectedRecurringBills,
                priceHikes = snapshot.billCalendarReport.priceHikeAlerts,
                cashToClose = snapshot.cashToClose,
                timeline = snapshot.baselineTimeline,
                mortgageBreakdown = snapshot.mortgageBreakdown,
            )
            val geminiKey = dao.getSettingValue("geminiApiKey").orEmpty()
            val reply = com.geist.homekey.domain.AiMoneyHomeCoachEngine.askCoachWithOptionalGemini(
                question = cleanQ,
                ctx = ctx,
                geminiApiKey = geminiKey,
                isOnline = snapshot.isOnline,
            )
            _session.value = _session.value.copy(
                coachMessages = _session.value.coachMessages + reply,
                coachBusy = false,
            )
        }
    }

    fun clearMoneyCoachHistory() {
        _session.value = _session.value.copy(coachMessages = emptyList(), coachBusy = false)
    }

    fun saveGeminiApiKey(apiKey: String) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertSetting(AppSettingEntity("geminiApiKey", apiKey.trim()))
            postBanner(
                if (apiKey.isNotBlank()) "Saved Gemini API key on-device for enhanced Coach answers."
                else "Switched Coach to 100% offline on-device mode."
            )
        }
    }

    fun savePropertyTourScorecard(
        property: SavedPropertyEntity,
        tourPhotoPaths: List<String>,
        checklistMap: Map<String, com.geist.homekey.domain.TourCheckStatus>,
        estimatedRepairCost: Double,
        prosNote: String,
        consNote: String,
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertSavedProperty(
                property.copy(
                    tourPhotoUris = tourPhotoPaths.filter { it.isNotBlank() }.joinToString("\n"),
                    tourChecklistCsv = HomeBuyerPowerTools.serializeTourChecklist(checklistMap),
                    estimatedRepairCost = estimatedRepairCost.coerceAtLeast(0.0),
                    prosNote = prosNote.trim(),
                    consNote = consNote.trim(),
                    updatedAt = System.currentTimeMillis(),
                )
            )
            markDirtyAndSync()
            postBanner("Saved Home Tour Scorecard & repair-adjusted grade for '${property.address}'!")
        }
    }

    fun toggleBiometricLock(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertSetting(AppSettingEntity("biometricLockEnabled", enabled.toString()))
            postBanner(
                if (enabled) "Pixel Face / Fingerprint Lock enabled for HomeKey."
                else "Biometric Vault Lock turned off."
            )
        }
    }

    // ========================================================================
    // v3.0.0 MAJOR UPGRADE ACTIONS: PA ASSISTANCE, STATEMENT RECONCILIATION,
    // 90-DAY CLOSING COUNTDOWN, & COMMUTE / HEATING FOOTPRINT
    // ========================================================================

    fun updatePaAssistanceConfig(
        includeKfitFivePercent: Boolean,
        includeKeystoneAdvantage: Boolean,
        localGrantDollars: Double,
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val raw = com.geist.homekey.domain.HomeMasteryV3Engine.serializePaAssistanceConfig(
                com.geist.homekey.domain.PaAssistanceConfig(
                    includeKfitFivePercentForgivable = includeKfitFivePercent,
                    includeKeystoneAdvantageLoan = includeKeystoneAdvantage,
                    localGrantDollars = localGrantDollars.coerceAtLeast(0.0),
                )
            )
            dao.upsertSetting(AppSettingEntity("paAssistanceConfigJson", raw))
            markDirtyAndSync()
        }
    }

    fun toggleClosingCountdownMilestone(key: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = dao.getSettingValue("closingCommandCheckedCsv")
                .orEmpty()
                .split(",")
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .toMutableSet()
            if (key in current) current.remove(key) else current.add(key)
            dao.upsertSetting(AppSettingEntity("closingCommandCheckedCsv", current.joinToString(",")))
            markDirtyAndSync()
        }
    }

    fun toggleTransactionClearedQuick(tx: BudgetTransactionEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertTransaction(
                tx.copy(
                    isCleared = !tx.isCleared,
                    pendingCloudSync = true,
                    updatedAt = System.currentTimeMillis(),
                )
            )
            markDirtyAndSync()
        }
    }

    fun markMonthStatementReconciled(monthKey: String, statementBalance: Double) {
        viewModelScope.launch(Dispatchers.IO) {
            val existingJson = dao.getSettingValue("reconciledMonthsJson")
            val updatedJson = com.geist.homekey.domain.CashFlowIntelligenceV3Engine.recordReconciledMonth(
                existingJson = existingJson,
                monthKey = monthKey,
                statementBalance = statementBalance,
            )
            dao.upsertSetting(AppSettingEntity("reconciledMonthsJson", updatedJson))
            markDirtyAndSync()
            postBanner(
                "Reconciled $monthKey checkbook statement at ${com.geist.homekey.ui.theme.MoneyFormat.dollarsAndCents(statementBalance)}!"
            )
        }
    }

    // ========================================================================
    // v3.1.0 ACTIONS: PAYDAY ROUTINE, ANNUAL SINKING FUNDS, & SMART GUARDRAILS
    // ========================================================================

    fun acknowledgePaydayRoutine(paydayTxId: String) {
        if (paydayTxId.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertSetting(AppSettingEntity("acknowledgedPaydayTxId", paydayTxId))
            markDirtyAndSync()
            postBanner("Payday routine completed — fresh 14-day Safe-to-Spend active!")
        }
    }

    fun completePaydaySetAsideAndAcknowledge(paydayTxId: String, setAsideAmount: Double) {
        if (setAsideAmount > 0.0) {
            sweepAmountToDiamondHouseFund(setAsideAmount, "Payday Home Set-Aside")
        }
        if (paydayTxId.isNotBlank()) {
            viewModelScope.launch(Dispatchers.IO) {
                dao.upsertSetting(AppSettingEntity("acknowledgedPaydayTxId", paydayTxId))
            }
        }
    }

    fun upsertAnnualSinkingFundItem(
        existingId: String?,
        title: String,
        categoryLabel: String,
        targetAmount: Double,
        dueMonthsAway: Int,
        savedSoFar: Double = 0.0,
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isBlank() || targetAmount <= 0.0) return
        viewModelScope.launch(Dispatchers.IO) {
            val current = com.geist.homekey.domain.FlagshipV31Engine.parseSinkingFunds(
                dao.getSettingValue("annualSinkingFundsJson")
            ).toMutableList()
            val id = existingId?.takeIf { it.isNotBlank() } ?: "sink_${UUID.randomUUID().toString().take(8)}"
            val newItem = com.geist.homekey.domain.AnnualSinkingFundItem(
                id = id,
                title = cleanTitle,
                categoryLabel = categoryLabel.trim().ifBlank { "Annual" },
                targetAmount = targetAmount.coerceAtLeast(1.0),
                dueMonthsAway = dueMonthsAway.coerceIn(1, 36),
                savedSoFar = savedSoFar.coerceIn(0.0, targetAmount.coerceAtLeast(1.0)),
            )
            val idx = current.indexOfFirst { it.id == id }
            if (idx >= 0) current[idx] = newItem else current.add(newItem)
            dao.upsertSetting(
                AppSettingEntity(
                    "annualSinkingFundsJson",
                    com.geist.homekey.domain.FlagshipV31Engine.serializeSinkingFunds(current),
                )
            )
            markDirtyAndSync()
            postBanner("Saved '${newItem.title}' to your Annual Expense Shield!")
        }
    }

    fun adjustAnnualSinkingFundSaved(itemId: String, deltaDollars: Double) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = com.geist.homekey.domain.FlagshipV31Engine.parseSinkingFunds(
                dao.getSettingValue("annualSinkingFundsJson")
            )
            val updated = current.map { item ->
                if (item.id == itemId) {
                    item.copy(savedSoFar = (item.savedSoFar + deltaDollars).coerceIn(0.0, item.targetAmount))
                } else item
            }
            dao.upsertSetting(
                AppSettingEntity(
                    "annualSinkingFundsJson",
                    com.geist.homekey.domain.FlagshipV31Engine.serializeSinkingFunds(updated),
                )
            )
            markDirtyAndSync()
        }
    }

    fun deleteAnnualSinkingFundItem(itemId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = com.geist.homekey.domain.FlagshipV31Engine.parseSinkingFunds(
                dao.getSettingValue("annualSinkingFundsJson")
            ).filterNot { it.id == itemId }
            dao.upsertSetting(
                AppSettingEntity(
                    "annualSinkingFundsJson",
                    com.geist.homekey.domain.FlagshipV31Engine.serializeSinkingFunds(current),
                )
            )
            markDirtyAndSync()
        }
    }

    fun updateSmartGuardrailToggles(
        duplicateAlertsEnabled: Boolean,
        lowCushionAlertsEnabled: Boolean,
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertSettings(
                listOf(
                    AppSettingEntity("guardrailDuplicateAlertEnabled", duplicateAlertsEnabled.toString()),
                    AppSettingEntity("guardrailLowCushionAlertEnabled", lowCushionAlertsEnabled.toString()),
                )
            )
            com.geist.homekey.autopilot.SetAsideReminderScheduler.evaluateAndNotifySmartGuardrails(getApplication())
            markDirtyAndSync()
        }
    }

    fun runSmartGuardrailCheckNow() {
        viewModelScope.launch(Dispatchers.IO) {
            val count = com.geist.homekey.autopilot.SetAsideReminderScheduler.evaluateAndNotifySmartGuardrails(
                context = getApplication(),
                forceTestPreview = true,
            )
            if (count > 0) {
                postBanner("Sent $count active Guardrail alert(s) to your Pixel notification shade!")
            } else {
                postBanner("Guardrail scan clean: 0 duplicate charges & 5-day Checking cushion is healthy!")
            }
        }
    }

    // ========================================================================
    // v4.0.0 ACTIONS: 72-HR COOLING-OFF VAULT, PA LOCALITY CLOSING, & SUB TRIM
    // ========================================================================

    fun parkImpulseInCoolingOffVault(title: String, amount: Double) {
        val cleanTitle = title.trim().ifBlank { "Planned Purchase" }
        if (amount <= 0.0) return
        viewModelScope.launch(Dispatchers.IO) {
            val current = com.geist.homekey.domain.FlagshipV40Engine.parseCoolingOffItems(
                dao.getSettingValue("coolingOffVaultJson")
            ).toMutableList()
            current.add(
                0,
                com.geist.homekey.domain.CoolingOffImpulseItem(
                    id = "cool_${UUID.randomUUID().toString().take(8)}",
                    title = cleanTitle,
                    amount = amount,
                    createdAtEpochMs = System.currentTimeMillis(),
                    status = "COOLING",
                )
            )
            dao.upsertSetting(
                AppSettingEntity(
                    "coolingOffVaultJson",
                    com.geist.homekey.domain.FlagshipV40Engine.serializeCoolingOffItems(current),
                )
            )
            markDirtyAndSync()
            postBanner("Parked '$cleanTitle' (${com.geist.homekey.ui.theme.MoneyFormat.wholeDollars(amount)}) in your 72-Hour Cooling-Off Vault!")
        }
    }

    fun markCoolingOffItemSkippedForHome(itemId: String, alsoSetAsideToHouseNow: Boolean = false) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = com.geist.homekey.domain.FlagshipV40Engine.parseCoolingOffItems(
                dao.getSettingValue("coolingOffVaultJson")
            )
            val target = current.firstOrNull { it.id == itemId } ?: return@launch
            val updated = current.map {
                if (it.id == itemId) it.copy(status = "SKIPPED_FOR_HOME") else it
            }
            dao.upsertSetting(
                AppSettingEntity(
                    "coolingOffVaultJson",
                    com.geist.homekey.domain.FlagshipV40Engine.serializeCoolingOffItems(updated),
                )
            )
            markDirtyAndSync()
            if (alsoSetAsideToHouseNow && target.amount > 0.0) {
                sweepAmountToDiamondHouseFund(target.amount, "Skipped Impulse: ${target.title}")
            } else {
                postBanner("Skipped '${target.title}' — ${com.geist.homekey.ui.theme.MoneyFormat.wholeDollars(target.amount)} kept toward your future home!")
            }
        }
    }

    fun deleteCoolingOffItem(itemId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val updated = com.geist.homekey.domain.FlagshipV40Engine.parseCoolingOffItems(
                dao.getSettingValue("coolingOffVaultJson")
            ).filterNot { it.id == itemId }
            dao.upsertSetting(
                AppSettingEntity(
                    "coolingOffVaultJson",
                    com.geist.homekey.domain.FlagshipV40Engine.serializeCoolingOffItems(updated),
                )
            )
            markDirtyAndSync()
        }
    }

    fun selectPaLocalityProfile(profileKey: String, customBuyerTransferTaxPct: Double? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            val updates = mutableListOf(AppSettingEntity("paLocalityProfileKey", profileKey))
            if (customBuyerTransferTaxPct != null) {
                updates.add(
                    AppSettingEntity(
                        "paCustomBuyerTransferTaxPct",
                        customBuyerTransferTaxPct.coerceIn(0.0, 6.0).toString(),
                    )
                )
            }
            dao.upsertSettings(updates)
            markDirtyAndSync()
        }
    }

    fun toggleRecurringTrimSelection(recurringKey: String) {
        if (recurringKey.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val current = dao.getSettingValue("trimmedRecurringKeysCsv")
                .orEmpty()
                .split(",")
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .toMutableSet()
            if (recurringKey in current) current.remove(recurringKey) else current.add(recurringKey)
            dao.upsertSetting(AppSettingEntity("trimmedRecurringKeysCsv", current.joinToString(",")))
            markDirtyAndSync()
        }
    }

    // ========================================================================
    // WAVE v4.2.0 ACTIONS
    // ========================================================================

    fun setUnderwritingDepositTag(transactionId: String, tagKey: String) {
        if (transactionId.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val current = com.geist.homekey.domain.FlagshipV42Engine
                .parseDepositTagsMap(dao.getSettingValue("underwritingDepositTagsJson"))
                .toMutableMap()
            current[transactionId] = tagKey
            dao.upsertSetting(
                AppSettingEntity(
                    "underwritingDepositTagsJson",
                    com.geist.homekey.domain.FlagshipV42Engine.serializeDepositTagsMap(current),
                )
            )
            markDirtyAndSync()
        }
    }

    fun updateOfferStrategyParams(
        sellerAssistPct: Double? = null,
        underAskDiscountPct: Double? = null,
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val updates = mutableListOf<AppSettingEntity>()
            if (sellerAssistPct != null) {
                updates.add(AppSettingEntity("offerSellerAssistPct", sellerAssistPct.coerceIn(0.0, 9.0).toString()))
            }
            if (underAskDiscountPct != null) {
                updates.add(AppSettingEntity("offerUnderAskDiscountPct", underAskDiscountPct.coerceIn(0.5, 15.0).toString()))
            }
            if (updates.isNotEmpty()) {
                dao.upsertSettings(updates)
                markDirtyAndSync()
            }
        }
    }

    fun toggleMoveInEquipmentItem(itemKey: String) {
        if (itemKey.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val current = dao.getSettingValue("moveInSelectedItemKeysCsv")
                .orEmpty()
                .split(",")
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .toMutableSet()
            if (itemKey in current) current.remove(itemKey) else current.add(itemKey)
            dao.upsertSetting(AppSettingEntity("moveInSelectedItemKeysCsv", current.joinToString(",")))
            markDirtyAndSync()
        }
    }

    fun setOrganizationMonthlyCap(organizationKey: String, capDollars: Double?) {
        val cleanKey = organizationKey.trim().lowercase(java.util.Locale.US)
        if (cleanKey.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val current = com.geist.homekey.domain.FlagshipV42Engine
                .parseOrganizationCaps(dao.getSettingValue("organizationMonthlyCapsJson"))
                .toMutableMap()
            if (capDollars == null || capDollars <= 0.0) {
                current.remove(cleanKey)
                postBanner("Cleared monthly cap for ${organizationKey.trim()}.")
            } else {
                current[cleanKey] = capDollars
                postBanner("Set ${com.geist.homekey.ui.theme.MoneyFormat.wholeDollars(capDollars)}/mo cap for ${organizationKey.trim()}.")
            }
            dao.upsertSetting(
                AppSettingEntity(
                    "organizationMonthlyCapsJson",
                    com.geist.homekey.domain.FlagshipV42Engine.serializeOrganizationCaps(current),
                )
            )
            markDirtyAndSync()
        }
    }

    fun updateWindfallSplitter(
        windfallAmount: Double? = null,
        homeSweepPct: Int? = null,
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val updates = mutableListOf<AppSettingEntity>()
            if (windfallAmount != null) {
                updates.add(AppSettingEntity("windfallCandidateAmount", windfallAmount.coerceAtLeast(0.0).toString()))
            }
            if (homeSweepPct != null) {
                updates.add(AppSettingEntity("windfallHomeSweepPct", homeSweepPct.coerceIn(0, 100).toString()))
            }
            if (updates.isNotEmpty()) {
                dao.upsertSettings(updates)
                markDirtyAndSync()
            }
        }
    }

    fun setTargetWatchMortgageRate(targetRate30Yr: Double) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertSetting(
                AppSettingEntity("targetWatchRate30Yr", targetRate30Yr.coerceIn(2.5, 10.5).toString())
            )
            markDirtyAndSync()
        }
    }

    // ========================================================================
    // WAVE v4.3.0 ACTIONS
    // ========================================================================

    fun updateLeaseTimingParams(
        leaseEndDateIso: String? = null,
        noticeDays: Int? = null,
        breakFeeMonths: Double? = null,
        plannedCloseDateIso: String? = null,
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val updates = mutableListOf<AppSettingEntity>()
            if (leaseEndDateIso != null) {
                updates.add(AppSettingEntity("leaseEndDateIso", leaseEndDateIso.trim()))
            }
            if (noticeDays != null) {
                updates.add(AppSettingEntity("leaseNoticeDaysRequired", noticeDays.coerceIn(15, 120).toString()))
            }
            if (breakFeeMonths != null) {
                updates.add(AppSettingEntity("leaseEarlyBreakFeeMonths", breakFeeMonths.coerceIn(0.0, 6.0).toString()))
            }
            if (plannedCloseDateIso != null) {
                updates.add(AppSettingEntity("plannedHomeCloseDateIso", plannedCloseDateIso.trim()))
            }
            if (updates.isNotEmpty()) {
                dao.upsertSettings(updates)
                markDirtyAndSync()
            }
        }
    }

    fun updateRefinanceBreakEvenParams(
        futureRatePct: Double? = null,
        refiCostsDollars: Double? = null,
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val updates = mutableListOf<AppSettingEntity>()
            if (futureRatePct != null) {
                updates.add(AppSettingEntity("refiFutureTargetRatePct", futureRatePct.coerceIn(2.0, 10.5).toString()))
            }
            if (refiCostsDollars != null) {
                updates.add(AppSettingEntity("refiEstimatedClosingCosts", refiCostsDollars.coerceIn(500.0, 25_000.0).toString()))
            }
            if (updates.isNotEmpty()) {
                dao.upsertSettings(updates)
                markDirtyAndSync()
            }
        }
    }

    fun toggleInspectionRepairItem(itemKey: String) {
        if (itemKey.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val current = dao.getSettingValue("inspectionSelectedKeysCsv")
                .orEmpty()
                .split(",")
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .toMutableSet()
            if (itemKey in current) current.remove(itemKey) else current.add(itemKey)
            dao.upsertSetting(AppSettingEntity("inspectionSelectedKeysCsv", current.joinToString(",")))
            markDirtyAndSync()
        }
    }

    fun setPaHomesteadExclusionDollars(annualDollars: Double) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertSetting(
                AppSettingEntity("paHomesteadExclusionTaxDollars", annualDollars.coerceIn(0.0, 1_500.0).toString())
            )
            markDirtyAndSync()
        }
    }

    // ========================================================================
    // WAVE v4.4.0 ACTIONS
    // ========================================================================

    fun pinDefaultSubSection(settingKey: String, sectionKey: String, displayLabel: String) {
        if (settingKey.isBlank() || sectionKey.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertSetting(AppSettingEntity(settingKey, sectionKey))
            markDirtyAndSync()
            postBanner("Pinned '$displayLabel' as default opening view.")
        }
    }

    fun markTransactionClearedNow(transactionId: String) {
        if (transactionId.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val existing = dao.getAllTransactions().firstOrNull { it.id == transactionId } ?: return@launch
            dao.upsertTransaction(
                existing.copy(
                    isCleared = true,
                    pendingCloudSync = true,
                    updatedAt = System.currentTimeMillis(),
                )
            )
            markDirtyAndSync()
            postBanner("Marked '${existing.title}' as cleared.")
        }
    }

    fun markAllPendingFloatCleared() {
        val ids = uiState.value.pendingFloatReport.unclearedItems.map { it.transactionId }.toSet()
        if (ids.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val toUpdate = dao.getAllTransactions()
                .filter { it.id in ids && !it.isCleared }
                .map { it.copy(isCleared = true, pendingCloudSync = true, updatedAt = now) }
            if (toUpdate.isNotEmpty()) {
                dao.upsertTransactions(toUpdate)
                markDirtyAndSync()
                postBanner("Marked ${toUpdate.size} pending item(s) as cleared.")
            }
        }
    }

    fun autoMarkMatchedBillsPaidForSelectedMonth() {
        val report = uiState.value.recurringBillAutoMatchReport
        val monthKey = report.selectedMonthKey
        val billIds = report.matchedBills
            .filter { !it.alreadyMarkedPaid }
            .map { it.billId }
            .toSet()
        if (billIds.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val toUpdate = dao.getAllRecurringBills()
                .filter { it.id in billIds }
                .map { it.copy(lastPaidMonthKey = monthKey, updatedAt = now) }
            if (toUpdate.isNotEmpty()) {
                dao.upsertRecurringBills(toUpdate)
                markDirtyAndSync()
                postBanner("Auto-marked ${toUpdate.size} matched bill(s) paid for $monthKey.")
            }
        }
    }

    fun addPendingRefundItem(
        title: String,
        expectedAmount: Double,
        kind: String,
        linkedTransactionId: String = "",
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isBlank() || expectedAmount <= 0.0) return
        viewModelScope.launch(Dispatchers.IO) {
            val current = com.geist.homekey.domain.FlagshipV44Engine.parsePendingRefunds(
                dao.getSettingValue("pendingRefundsJson")
            ).toMutableList()
            current.add(
                0,
                com.geist.homekey.domain.PendingRefundItem(
                    id = "ref_${UUID.randomUUID().toString().take(8)}",
                    linkedTransactionId = linkedTransactionId,
                    title = cleanTitle,
                    expectedAmount = expectedAmount,
                    taggedDateIso = LocalDate.now().toString(),
                    kind = kind.ifBlank { "STORE_RETURN" },
                    status = "AWAITING",
                )
            )
            dao.upsertSetting(
                AppSettingEntity(
                    "pendingRefundsJson",
                    com.geist.homekey.domain.FlagshipV44Engine.serializePendingRefunds(current),
                )
            )
            markDirtyAndSync()
            postBanner("Tracking expected $${expectedAmount.toInt()} refund/reimbursement for '$cleanTitle'.")
        }
    }

    fun markPendingRefundCredited(refundId: String) {
        if (refundId.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val current = com.geist.homekey.domain.FlagshipV44Engine.parsePendingRefunds(
                dao.getSettingValue("pendingRefundsJson")
            ).map { item ->
                if (item.id == refundId) item.copy(status = "CREDITED") else item
            }
            dao.upsertSetting(
                AppSettingEntity(
                    "pendingRefundsJson",
                    com.geist.homekey.domain.FlagshipV44Engine.serializePendingRefunds(current),
                )
            )
            markDirtyAndSync()
            postBanner("Marked refund/reimbursement as credited!")
        }
    }

    fun deletePendingRefundItem(refundId: String) {
        if (refundId.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val current = com.geist.homekey.domain.FlagshipV44Engine.parsePendingRefunds(
                dao.getSettingValue("pendingRefundsJson")
            ).filterNot { it.id == refundId }
            dao.upsertSetting(
                AppSettingEntity(
                    "pendingRefundsJson",
                    com.geist.homekey.domain.FlagshipV44Engine.serializePendingRefunds(current),
                )
            )
            markDirtyAndSync()
        }
    }

    // ========================================================================
    // WAVE v4.5.0 ACTIONS
    // ========================================================================

    fun setEmdDepositPercent(percent: Double) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertSetting(
                AppSettingEntity("emdDepositPercent", percent.coerceIn(0.5, 10.0).toString())
            )
            markDirtyAndSync()
        }
    }

    fun toggleEmdWireShieldStep(stepKey: String) {
        if (stepKey.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val current = dao.getSettingValue("emdWireShieldCheckedCsv")
                .orEmpty()
                .split(",")
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .toMutableSet()
            if (stepKey in current) current.remove(stepKey) else current.add(stepKey)
            dao.upsertSetting(AppSettingEntity("emdWireShieldCheckedCsv", current.joinToString(",")))
            markDirtyAndSync()
        }
    }

    fun setMarginalRoiCapitalDollars(dollars: Double) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertSetting(
                AppSettingEntity("marginalRoiCapitalDollars", dollars.coerceIn(1_000.0, 100_000.0).toString())
            )
            markDirtyAndSync()
        }
    }

    fun updateRateLockPlannerParams(
        windowDays: Int? = null,
        lockStartDateIso: String? = null,
        plannedCloseDateIso: String? = null,
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val updates = mutableListOf<AppSettingEntity>()
            if (windowDays != null && windowDays in listOf(30, 45, 60)) {
                updates.add(AppSettingEntity("rateLockWindowDays", windowDays.toString()))
            }
            if (lockStartDateIso != null) {
                updates.add(AppSettingEntity("rateLockStartDateIso", lockStartDateIso.trim()))
            }
            if (plannedCloseDateIso != null) {
                updates.add(AppSettingEntity("plannedHomeCloseDateIso", plannedCloseDateIso.trim()))
            }
            if (updates.isNotEmpty()) {
                dao.upsertSettings(updates)
                markDirtyAndSync()
            }
        }
    }

    fun toggleOrRefreshUnderwritingDoc(docKey: String, forceRefreshToday: Boolean = false) {
        if (docKey.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val current = com.geist.homekey.domain.FlagshipV45Engine.parseUnderwritingDocStamps(
                dao.getSettingValue("underwritingDocStampsJson")
            ).toMutableMap()
            val todayIso = LocalDate.now().toString()
            if (forceRefreshToday || docKey !in current) {
                current[docKey] = todayIso
            } else {
                current.remove(docKey)
            }
            dao.upsertSetting(
                AppSettingEntity(
                    "underwritingDocStampsJson",
                    com.geist.homekey.domain.FlagshipV45Engine.serializeUnderwritingDocStamps(current),
                )
            )
            markDirtyAndSync()
        }
    }

    // ========================================================================
    // WAVE v4.6.0 ACTIONS
    // ========================================================================

    fun updatePaClrSchoolTaxParams(
        countyKey: String? = null,
        customClrPct: Double? = null,
        combinedMillage: Double? = null,
        sellerCurrentAnnualTax: Double? = null,
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val updates = mutableListOf<AppSettingEntity>()
            if (!countyKey.isNullOrBlank()) {
                updates.add(AppSettingEntity("paClrCountyKey", countyKey))
            }
            if (customClrPct != null) {
                updates.add(AppSettingEntity("paCustomClrPercent", customClrPct.coerceIn(3.0, 120.0).toString()))
            }
            if (combinedMillage != null) {
                updates.add(AppSettingEntity("paCombinedMillage", combinedMillage.coerceIn(5.0, 350.0).toString()))
            }
            if (sellerCurrentAnnualTax != null) {
                updates.add(AppSettingEntity("paSellerCurrentAnnualTax", sellerCurrentAnnualTax.coerceAtLeast(0.0).toString()))
            }
            if (updates.isNotEmpty()) {
                dao.upsertSettings(updates)
                markDirtyAndSync()
            }
        }
    }

    fun updatePaLocalEitParams(
        currentEitPct: Double? = null,
        targetEitPct: Double? = null,
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val updates = mutableListOf<AppSettingEntity>()
            if (currentEitPct != null) {
                updates.add(AppSettingEntity("paCurrentLocalEitPct", currentEitPct.coerceIn(0.0, 5.0).toString()))
            }
            if (targetEitPct != null) {
                updates.add(AppSettingEntity("paTargetLocalEitPct", targetEitPct.coerceIn(0.0, 5.0).toString()))
            }
            if (updates.isNotEmpty()) {
                dao.upsertSettings(updates)
                markDirtyAndSync()
            }
        }
    }

    fun updatePaHeatingAndWaterProfile(
        heatingKey: String? = null,
        waterSewerKey: String? = null,
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val updates = mutableListOf<AppSettingEntity>()
            if (!heatingKey.isNullOrBlank()) {
                updates.add(AppSettingEntity("paHeatingFuelProfile", heatingKey))
            }
            if (!waterSewerKey.isNullOrBlank()) {
                updates.add(AppSettingEntity("paWaterSewerProfile", waterSewerKey))
            }
            if (updates.isNotEmpty()) {
                dao.upsertSettings(updates)
                markDirtyAndSync()
            }
        }
    }

    fun updatePaCommuteParams(
        currentRtMiles: Double? = null,
        targetRtMiles: Double? = null,
        daysPerWeek: Int? = null,
        dailyEzPass: Double? = null,
        mpg: Double? = null,
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val updates = mutableListOf<AppSettingEntity>()
            if (currentRtMiles != null) {
                updates.add(AppSettingEntity("commuteCurrentRoundTripMiles", currentRtMiles.coerceIn(0.0, 250.0).toString()))
            }
            if (targetRtMiles != null) {
                updates.add(AppSettingEntity("commuteTargetRoundTripMiles", targetRtMiles.coerceIn(0.0, 250.0).toString()))
            }
            if (daysPerWeek != null) {
                updates.add(AppSettingEntity("commuteDaysPerWeek", daysPerWeek.coerceIn(0, 7).toString()))
            }
            if (dailyEzPass != null) {
                updates.add(AppSettingEntity("commuteDailyEzPassDollars", dailyEzPass.coerceIn(0.0, 60.0).toString()))
            }
            if (mpg != null) {
                updates.add(AppSettingEntity("commuteVehicleMpg", mpg.coerceIn(10.0, 120.0).toString()))
            }
            if (updates.isNotEmpty()) {
                dao.upsertSettings(updates)
                markDirtyAndSync()
            }
        }
    }

    fun updatePropertyDomAndLocationMeta(
        propertyId: String,
        daysOnMarket: Int? = null,
        originalListPrice: Double? = null,
        targetEitPct: Double? = null,
        waterSewerProfile: String? = null,
    ) {
        if (propertyId.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val current = com.geist.homekey.domain.FlagshipV46Engine.parsePropertyDomMetaMap(
                dao.getSettingValue("propertyListingDomMetaJson")
            ).toMutableMap()
            val prev = current[propertyId] ?: com.geist.homekey.domain.ListingDomMeta()
            current[propertyId] = prev.copy(
                daysOnMarket = daysOnMarket?.coerceAtLeast(0) ?: prev.daysOnMarket,
                originalListPrice = originalListPrice?.coerceAtLeast(0.0) ?: prev.originalListPrice,
                targetEitPercent = targetEitPct?.coerceIn(0.0, 5.0) ?: prev.targetEitPercent,
                waterSewerProfile = waterSewerProfile ?: prev.waterSewerProfile,
            )
            dao.upsertSetting(
                AppSettingEntity(
                    "propertyListingDomMetaJson",
                    com.geist.homekey.domain.FlagshipV46Engine.serializePropertyDomMetaMap(current),
                )
            )
            markDirtyAndSync()
        }
    }

    // ========================================================================
    // WAVE v4.7.0 ACTIONS
    // ========================================================================

    fun splitAndLogMultiCategoryReceipt(
        merchantName: String,
        splits: List<com.geist.homekey.domain.ReceiptCategorySplitTotal>,
        dateIso: String = LocalDate.now().toString(),
    ) {
        val validSplits = splits.filter { it.allocatedTotalWithTaxDollars > 0.0 }
        if (validSplits.isEmpty()) return
        val cleanMerchant = merchantName.trim().ifBlank { "Big-Box Store" }
        val cleanDate = dateIso.ifBlank { LocalDate.now().toString() }
        val monthKey = cleanDate.take(7)

        viewModelScope.launch(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val diamondOnly = dao.getSettingValue("diamondOnlyMode") != "false"
            val checkingAcct = dao.getAllFinancialAccounts().firstOrNull {
                it.accountType == "CHECKING" && HomeBuyerPowerTools.isAccountEligibleForMoney(it, diamondOnly)
            }
            val newTxs = validSplits.mapIndexed { idx, slice ->
                BudgetTransactionEntity(
                    id = "tx_split_${UUID.randomUUID().toString().take(8)}_$idx",
                    dateIso = cleanDate,
                    monthKey = monthKey,
                    type = "EXPENSE",
                    categoryId = slice.categoryId,
                    title = "$cleanMerchant (${slice.categoryLabel})",
                    amount = slice.allocatedTotalWithTaxDollars,
                    note = "Multi-category receipt split (${slice.itemCount} item(s))",
                    accountId = checkingAcct?.id.orEmpty(),
                    sourceChannel = "MANUAL",
                    pendingCloudSync = true,
                    updatedAt = now + idx,
                )
            }
            dao.upsertTransactions(newTxs)
            markDirtyAndSync()
            val grand = validSplits.sumOf { it.allocatedTotalWithTaxDollars }
            postBanner(
                String.format(
                    Locale.US,
                    "Logged %d category splits for %s ($%,.2f total)!",
                    newTxs.size,
                    cleanMerchant,
                    grand,
                )
            )
        }
    }

    fun applyRetroactiveOrganizationMergeRule(
        matchSubstring: String,
        cleanOrganizationName: String,
        categoryId: String,
    ) {
        val cleanMatch = matchSubstring.trim()
        val cleanName = cleanOrganizationName.trim()
        if (cleanMatch.length < 2 || cleanName.isBlank()) return

        viewModelScope.launch(Dispatchers.IO) {
            val rules = com.geist.homekey.domain.HomeKeyPowerPlusEngine.parseMerchantRules(
                dao.getSettingValue("merchantRulesRaw")
            ).filterNot { it.matchSubstring.equals(cleanMatch, ignoreCase = true) }
                .toMutableList()
            rules.add(
                0,
                com.geist.homekey.domain.MerchantCleanupRule(
                    matchSubstring = cleanMatch,
                    cleanDisplayName = cleanName,
                    categoryId = categoryId.ifBlank { "cat_shopping" },
                )
            )
            dao.upsertSetting(
                AppSettingEntity(
                    "merchantRulesRaw",
                    com.geist.homekey.domain.HomeKeyPowerPlusEngine.serializeMerchantRules(rules),
                )
            )

            val allTxs = dao.getAllTransactions()
            val updated = com.geist.homekey.domain.FlagshipV47Engine.applyRetroactiveMergeToTransactions(
                allTransactions = allTxs,
                matchSubstring = cleanMatch,
                cleanOrganizationName = cleanName,
                targetCategoryId = categoryId.ifBlank { null },
            )
            if (updated.isNotEmpty()) {
                dao.upsertTransactions(updated)
            }
            markDirtyAndSync()
            postBanner("Saved '$cleanName' rule and cleaned ${updated.size} historical transaction(s)!")
        }
    }

    fun setSubscriptionUsageFrequency(subKey: String, frequency: String) {
        if (subKey.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val map = com.geist.homekey.domain.FlagshipV47Engine.parseUsageFrequencyMap(
                dao.getSettingValue("subscriptionUsageFrequencyJson")
            ).toMutableMap()
            map[subKey] = frequency.uppercase(Locale.US)
            dao.upsertSetting(
                AppSettingEntity(
                    "subscriptionUsageFrequencyJson",
                    com.geist.homekey.domain.FlagshipV47Engine.serializeUsageFrequencyMap(map),
                )
            )
            markDirtyAndSync()
        }
    }

    fun addInstallmentSchedulePlan(
        title: String,
        installmentAmount: Double,
        totalInstallments: Int = 4,
        paidInstallments: Int = 1,
        cadenceDays: Int = 14,
        nextDraftDateIso: String = LocalDate.now().plusDays(14).toString(),
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isBlank() || installmentAmount <= 0.0) return
        viewModelScope.launch(Dispatchers.IO) {
            val list = com.geist.homekey.domain.FlagshipV47Engine.parseInstallmentPlans(
                dao.getSettingValue("installmentSchedulesJson")
            ).toMutableList()
            list.add(
                0,
                com.geist.homekey.domain.InstallmentPlanItem(
                    id = "inst_${UUID.randomUUID().toString().take(8)}",
                    title = cleanTitle,
                    installmentAmount = installmentAmount,
                    totalInstallments = totalInstallments.coerceIn(2, 48),
                    paidInstallments = paidInstallments.coerceAtLeast(0),
                    cadenceDays = cadenceDays.coerceIn(7, 31),
                    nextDraftDateIso = nextDraftDateIso.ifBlank { LocalDate.now().plusDays(cadenceDays.toLong()).toString() },
                )
            )
            dao.upsertSetting(
                AppSettingEntity(
                    "installmentSchedulesJson",
                    com.geist.homekey.domain.FlagshipV47Engine.serializeInstallmentPlans(list),
                )
            )
            markDirtyAndSync()
            postBanner("Added '$cleanTitle' to 30-Day Installment Radar.")
        }
    }

    fun advanceInstallmentPaidCount(planId: String) {
        if (planId.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val list = com.geist.homekey.domain.FlagshipV47Engine.parseInstallmentPlans(
                dao.getSettingValue("installmentSchedulesJson")
            ).mapNotNull { p ->
                if (p.id != planId) p else {
                    val nextPaid = p.paidInstallments + 1
                    if (nextPaid >= p.totalInstallments) {
                        null // paid off completely!
                    } else {
                        val nextDate = runCatching {
                            LocalDate.parse(p.nextDraftDateIso).plusDays(p.cadenceDays.toLong()).toString()
                        }.getOrDefault(p.nextDraftDateIso)
                        p.copy(paidInstallments = nextPaid, nextDraftDateIso = nextDate)
                    }
                }
            }
            dao.upsertSetting(
                AppSettingEntity(
                    "installmentSchedulesJson",
                    com.geist.homekey.domain.FlagshipV47Engine.serializeInstallmentPlans(list),
                )
            )
            markDirtyAndSync()
            postBanner("Recorded installment draft payment!")
        }
    }

    fun deleteInstallmentSchedulePlan(planId: String) {
        if (planId.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val list = com.geist.homekey.domain.FlagshipV47Engine.parseInstallmentPlans(
                dao.getSettingValue("installmentSchedulesJson")
            ).filterNot { it.id == planId }
            dao.upsertSetting(
                AppSettingEntity(
                    "installmentSchedulesJson",
                    com.geist.homekey.domain.FlagshipV47Engine.serializeInstallmentPlans(list),
                )
            )
            markDirtyAndSync()
        }
    }

    fun updateTaxSummarySettings(
        selectedYear: String? = null,
        federalBracketPct: Double? = null,
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val updates = mutableListOf<AppSettingEntity>()
            if (!selectedYear.isNullOrBlank()) {
                updates.add(AppSettingEntity("taxSummarySelectedYear", selectedYear.trim()))
            }
            if (federalBracketPct != null) {
                updates.add(AppSettingEntity("taxMarginalBracketPct", federalBracketPct.coerceIn(10.0, 37.0).toString()))
            }
            if (updates.isNotEmpty()) {
                dao.upsertSettings(updates)
                markDirtyAndSync()
            }
        }
    }

    // ========================================================================
    // WAVE 5 (v4.9.0) — CLOSING-TABLE AUDIT, WIRE MATH & CONTINGENCY DEADLINES
    // ========================================================================

    fun saveTridAuditFigures(
        leZero: Double,
        cdZero: Double,
        leTen: Double,
        cdTen: Double,
        leUnlim: Double,
        cdUnlim: Double,
        changedCircumstance: Double = 0.0,
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val json = com.geist.homekey.domain.FlagshipV49Engine.serializeTridAuditInputs(
                com.geist.homekey.domain.TridAuditInputs(
                    hasCustomCdEntered = true,
                    leZeroToleranceDollars = leZero,
                    cdZeroToleranceDollars = cdZero,
                    leTenPercentBucketDollars = leTen,
                    cdTenPercentBucketDollars = cdTen,
                    leUnlimitedBucketDollars = leUnlim,
                    cdUnlimitedBucketDollars = cdUnlim,
                    validChangedCircumstanceDollars = changedCircumstance,
                )
            )
            dao.upsertSetting(AppSettingEntity("tridAuditConfigJson", json))
            markDirtyAndSync()
            postBanner("Updated 3-Day Closing Disclosure TRID tolerance audit.")
        }
    }

    fun resetTridAuditToLoanEstimate() {
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertSetting(AppSettingEntity("tridAuditConfigJson", "{}"))
            markDirtyAndSync()
            postBanner("Reset TRID audit to baseline Loan Estimate buckets.")
        }
    }

    fun updateClosingWireOverrides(
        includeEmdCredit: Boolean,
        includeTankProrationDebit: Boolean,
        closingCosts: Double? = null,
        emdCredit: Double? = null,
        sellerAssist: Double? = null,
        inspectionCredit: Double? = null,
        lenderCredit: Double? = null,
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = com.geist.homekey.domain.FlagshipV49Engine.parseClosingWireOverrides(
                dao.getSettingValue("closingWireOverridesJson")
            )
            val updated = current.copy(
                includeEmdCredit = includeEmdCredit,
                includeTankProrationDebit = includeTankProrationDebit,
                overrideClosingCostsDollars = closingCosts ?: current.overrideClosingCostsDollars,
                overrideEmdCreditDollars = emdCredit ?: current.overrideEmdCreditDollars,
                overrideSellerAssistDollars = sellerAssist ?: current.overrideSellerAssistDollars,
                overrideInspectionCreditDollars = inspectionCredit ?: current.overrideInspectionCreditDollars,
                overrideLenderCreditDollars = lenderCredit ?: current.overrideLenderCreditDollars,
            )
            dao.upsertSetting(
                AppSettingEntity(
                    "closingWireOverridesJson",
                    com.geist.homekey.domain.FlagshipV49Engine.serializeClosingWireOverrides(updated),
                )
            )
            markDirtyAndSync()
        }
    }

    fun resetClosingWireOverrides() {
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertSetting(AppSettingEntity("closingWireOverridesJson", "{}"))
            markDirtyAndSync()
            postBanner("Closing wire synced automatically to live PA credits & EMD.")
        }
    }

    fun savePaContractExecutionAndOffsets(
        executionDateIso: String,
        emdDueDays: Int,
        inspectionDays: Int,
        briCutoffDays: Int,
        mortgageCommitmentDays: Int,
        settlementDays: Int,
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val cleanDate = executionDateIso.trim()
                .takeIf { it.isNotEmpty() && runCatching { LocalDate.parse(it) }.isSuccess }
                .orEmpty()
            val offsetsJson = com.geist.homekey.domain.FlagshipV49Engine.serializePaContractOffsets(
                com.geist.homekey.domain.PaContractDayOffsets(
                    emdDueDays = emdDueDays.coerceIn(1, 30),
                    inspectionWindowDays = inspectionDays.coerceIn(1, 60),
                    briReplyCutoffDays = briCutoffDays.coerceIn(1, 60),
                    mortgageCommitmentDays = mortgageCommitmentDays.coerceIn(5, 120),
                    settlementDays = settlementDays.coerceIn(10, 180),
                )
            )
            dao.upsertSettings(
                listOf(
                    AppSettingEntity("paContractExecutionDateIso", cleanDate),
                    AppSettingEntity("paContractOffsetsJson", offsetsJson),
                )
            )
            markDirtyAndSync()
            postBanner(
                if (cleanDate.isNotEmpty()) "PA Agreement of Sale deadlines armed from $cleanDate."
                else "Cleared active contract date."
            )
        }
    }

    fun togglePaContingencySatisfied(itemKey: String) {
        if (itemKey.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val cur = dao.getSettingValue("paContingencySatisfiedCsv").orEmpty()
                .split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toMutableSet()
            if (!cur.add(itemKey)) cur.remove(itemKey)
            dao.upsertSetting(AppSettingEntity("paContingencySatisfiedCsv", cur.joinToString(",")))
            markDirtyAndSync()
        }
    }

    fun addOrUpdateInsuranceQuote(
        carrierName: String,
        annualPremiumDollars: Double,
        deductibleDollars: Double,
        roofCoverageType: String,
        includesWaterSewerBackup: Boolean,
    ) {
        if (carrierName.isBlank() || annualPremiumDollars <= 0.0) return
        viewModelScope.launch(Dispatchers.IO) {
            val existing = com.geist.homekey.domain.FlagshipV49Engine.parseInsuranceQuotes(
                dao.getSettingValue("ho3InsuranceQuotesJson")
            ).toMutableList()
            val newQuote = com.geist.homekey.domain.HomeownersInsuranceQuoteInput(
                id = "ho3_${System.currentTimeMillis()}",
                carrierName = carrierName.trim(),
                annualPremiumDollars = annualPremiumDollars,
                deductibleDollars = deductibleDollars,
                roofCoverageType = roofCoverageType,
                includesWaterSewerBackupRider = includesWaterSewerBackup,
            )
            val idx = existing.indexOfFirst { it.carrierName.equals(carrierName.trim(), ignoreCase = true) }
            if (idx >= 0) {
                existing[idx] = newQuote.copy(id = existing[idx].id)
            } else {
                existing.add(newQuote)
            }
            dao.upsertSetting(
                AppSettingEntity(
                    "ho3InsuranceQuotesJson",
                    com.geist.homekey.domain.FlagshipV49Engine.serializeInsuranceQuotes(existing),
                )
            )
            markDirtyAndSync()
            postBanner("Saved HO-3 quote from ${carrierName.trim()}.")
        }
    }

    fun deleteInsuranceQuote(quoteId: String) {
        if (quoteId.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val updated = com.geist.homekey.domain.FlagshipV49Engine.parseInsuranceQuotes(
                dao.getSettingValue("ho3InsuranceQuotesJson")
            ).filterNot { it.id == quoteId }
            dao.upsertSetting(
                AppSettingEntity(
                    "ho3InsuranceQuotesJson",
                    com.geist.homekey.domain.FlagshipV49Engine.serializeInsuranceQuotes(updated),
                )
            )
            markDirtyAndSync()
        }
    }

    fun applyInsuranceQuoteToHouseGoal(annualPremiumDollars: Double, carrierName: String) {
        if (annualPremiumDollars <= 0.0) return
        updateHouseGoal { g -> g.copy(homeInsuranceAnnual = annualPremiumDollars) }
        postBanner("Applied $carrierName (${com.geist.homekey.ui.theme.MoneyFormat.wholeDollars(annualPremiumDollars)}/yr) to your House Goal PITI!")
    }

    fun toggleWalkthroughItemVerified(itemKey: String) {
        if (itemKey.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val cur = dao.getSettingValue("walkthroughVerifiedKeysCsv").orEmpty()
                .split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toMutableSet()
            if (!cur.add(itemKey)) cur.remove(itemKey)
            dao.upsertSetting(AppSettingEntity("walkthroughVerifiedKeysCsv", cur.joinToString(",")))
            markDirtyAndSync()
        }
    }

    fun flagWalkthroughDefect(
        itemKey: String,
        defectNote: String,
        requestedHoldbackDollars: Double,
        photoUri: String,
    ) {
        if (itemKey.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val list = com.geist.homekey.domain.FlagshipV49Engine.parseWalkthroughIssues(
                dao.getSettingValue("walkthroughFlaggedIssuesJson")
            ).filterNot { it.itemKey == itemKey }.toMutableList()
            list.add(
                com.geist.homekey.domain.WalkthroughFlaggedIssue(
                    itemKey = itemKey,
                    defectNote = defectNote,
                    requestedEscrowHoldbackDollars = requestedHoldbackDollars.coerceAtLeast(0.0),
                    photoUri = photoUri,
                )
            )
            dao.upsertSetting(
                AppSettingEntity(
                    "walkthroughFlaggedIssuesJson",
                    com.geist.homekey.domain.FlagshipV49Engine.serializeWalkthroughIssues(list),
                )
            )
            markDirtyAndSync()
            postBanner("Flagged walkthrough defect for settlement escrow holdback.")
        }
    }

    fun clearWalkthroughDefect(itemKey: String) {
        if (itemKey.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val list = com.geist.homekey.domain.FlagshipV49Engine.parseWalkthroughIssues(
                dao.getSettingValue("walkthroughFlaggedIssuesJson")
            ).filterNot { it.itemKey == itemKey }
            dao.upsertSetting(
                AppSettingEntity(
                    "walkthroughFlaggedIssuesJson",
                    com.geist.homekey.domain.FlagshipV49Engine.serializeWalkthroughIssues(list),
                )
            )
            markDirtyAndSync()
        }
    }

    fun updatePaTankProrationConfig(
        fuelType: String,
        capacityGallons: Int,
        gaugeEighths: Int,
        pricePerGallon: Double,
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val json = com.geist.homekey.domain.FlagshipV49Engine.serializePaTankConfig(
                com.geist.homekey.domain.PaTankProrationConfig(
                    fuelType = fuelType,
                    tankCapacityGallons = capacityGallons.coerceIn(50, 2_000),
                    gaugeEighths = gaugeEighths.coerceIn(0, 8),
                    pricePerGallonDollars = pricePerGallon.coerceAtLeast(0.0),
                )
            )
            dao.upsertSetting(AppSettingEntity("paTankProrationConfigJson", json))
            markDirtyAndSync()
        }
    }

    fun togglePaMovingUtilityCompleted(slotKey: String) {
        if (slotKey.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val cur = dao.getSettingValue("paMovingUtilitiesDoneCsv").orEmpty()
                .split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toMutableSet()
            if (!cur.add(slotKey)) cur.remove(slotKey)
            dao.upsertSetting(AppSettingEntity("paMovingUtilitiesDoneCsv", cur.joinToString(",")))
            markDirtyAndSync()
        }
    }

    fun savePaMovingUtilityNote(slotKey: String, note: String) {
        if (slotKey.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val raw = dao.getSettingValue("paMovingUtilityNotesJson").orEmpty().ifBlank { "{}" }
            val obj = runCatching { org.json.JSONObject(raw) }.getOrDefault(org.json.JSONObject())
            if (note.isBlank()) obj.remove(slotKey) else obj.put(slotKey, note.trim())
            dao.upsertSetting(AppSettingEntity("paMovingUtilityNotesJson", obj.toString()))
            markDirtyAndSync()
        }
    }

    // ========================================================================
    // WAVE 6 (v4.10.0) — DEBT ELIMINATION, AZEO FICO & RESERVE OPTIMIZATION
    // ========================================================================

    fun updateDebtExtraMonthlyAttack(extraMonthlyDollars: Double) {
        viewModelScope.launch(Dispatchers.IO) {
            val clean = extraMonthlyDollars.coerceIn(0.0, 25_000.0)
            dao.upsertSetting(AppSettingEntity("debtExtraMonthlyAttackDollars", clean.toString()))
            markDirtyAndSync()
        }
    }

    fun saveCardStatementCutDay(accountId: String, cutDayOfMonth: Int) {
        if (accountId.isBlank() || cutDayOfMonth !in 1..28) return
        viewModelScope.launch(Dispatchers.IO) {
            val map = com.geist.homekey.domain.FlagshipV410Engine.parseCardStatementCutDays(
                dao.getSettingValue("cardStatementCutDaysJson")
            ).toMutableMap()
            map[accountId] = cutDayOfMonth
            dao.upsertSetting(
                AppSettingEntity(
                    "cardStatementCutDaysJson",
                    com.geist.homekey.domain.FlagshipV410Engine.serializeCardStatementCutDays(map),
                )
            )
            markDirtyAndSync()
            postBanner("Saved statement cut Day $cutDayOfMonth — AZEO pre-cut paydown date armed (3 days prior).")
        }
    }

    fun updateShareCertificatePromoApy(apyPercent: Double) {
        viewModelScope.launch(Dispatchers.IO) {
            val clean = apyPercent.coerceIn(0.0, 15.0)
            dao.upsertSetting(AppSettingEntity("shareCertPromoApyPct", clean.toString()))
            markDirtyAndSync()
        }
    }

    fun updateRoundUpAndSundaySkimConfig(stepDollars: Int, sundaySkimPct: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            val cleanStep = if (stepDollars in setOf(1, 5, 10)) stepDollars else 5
            val cleanPct = sundaySkimPct.coerceIn(0, 100)
            dao.upsertSettings(
                listOf(
                    AppSettingEntity("roundUpStepDollars", cleanStep.toString()),
                    AppSettingEntity("sundayPulseSkimPct", cleanPct.toString()),
                )
            )
            markDirtyAndSync()
        }
    }

    fun sweepRoundUpToHouseFund(amount: Double, labelPrefix: String) {
        if (amount <= 0.0) return
        logTransaction(
            type = "HOUSE_DEPOSIT",
            title = "$labelPrefix Sweep to House HYSA",
            amount = amount,
            categoryId = "house_fund",
            note = "Automated $labelPrefix transfer from verified checkbook activity",
            depositSourceType = "BUDGET_SWEEP",
        )
        postBanner("Swept ${com.geist.homekey.ui.theme.MoneyFormat.exactCents(amount)} ($labelPrefix) into your House HYSA!")
    }

    fun captureVerifiedNetWorthCheckpointNow() {
        viewModelScope.launch(Dispatchers.IO) {
            val allAccounts = dao.getAllFinancialAccounts()
            val diamondOnly = dao.getSettingValue("diamondOnlyMode") != "false"
            val eligible = allAccounts.filter { HomeBuyerPowerTools.isAccountEligibleForMoney(it, diamondOnly) }
            val liquidTypes = setOf("CHECKING", "HOUSE_HYSA", "EMERGENCY_SAVINGS")
            val debtTypes = setOf("CREDIT_CARD", "LOAN")
            val liquidCash = eligible.filter { it.accountType in liquidTypes }
                .sumOf { it.currentBalance.coerceAtLeast(0.0) }
            val houseCash = eligible.filter { it.accountType == "HOUSE_HYSA" || it.includeInHouseFund }
                .sumOf { it.currentBalance.coerceAtLeast(0.0) }
            val totalDebt = eligible.filter { it.accountType in debtTypes }
                .sumOf { it.currentBalance.coerceAtLeast(0.0) }
            val updatedJson = com.geist.homekey.domain.FlagshipV410Engine.upsertNetWorthCheckpointJson(
                existingRawJson = dao.getSettingValue("verifiedNetWorthHistoryJson"),
                dateIso = LocalDate.now().toString(),
                liquidCashDollars = liquidCash,
                houseCashDollars = houseCash,
                totalDebtDollars = totalDebt,
                sourceLabel = "Manual Snapshot",
            )
            dao.upsertSetting(AppSettingEntity("verifiedNetWorthHistoryJson", updatedJson))
            markDirtyAndSync()
            postBanner("Recorded verified Diamond Net-Worth checkpoint for ${LocalDate.now()}.")
        }
    }

    fun clearNetWorthCheckpointHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertSetting(AppSettingEntity("verifiedNetWorthHistoryJson", "[]"))
            markDirtyAndSync()
            postBanner("Cleared recorded Net-Worth checkpoint history.")
        }
    }

    // ========================================================================
    // WAVE 7 (v5.0.0 MAJOR MILESTONE) — POST-CLOSING "HOMEOWNER MODE" ACTIONS
    // ========================================================================

    fun setHomeownerModeGraduated(active: Boolean, switchWorkspaceNow: Boolean = true) {
        val targetMode = if (active) WorkspaceMode.HOMEOWNER else WorkspaceMode.HOMEBUYER
        val targetTab = if (active) AppTab.HOMEOWNER_EQUITY else AppTab.HOME_FUND
        if (switchWorkspaceNow) {
            _session.value = _session.value.copy(
                activeTab = targetTab,
                workspaceModeOverride = targetMode,
                hasUserChosenTab = true,
                requestedToolKey = null,
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            val updates = mutableListOf(
                AppSettingEntity("homeownerModeActive", active.toString()),
            )
            if (switchWorkspaceNow) {
                updates.add(AppSettingEntity("activeWorkspaceMode", targetMode.name))
            }
            dao.upsertSettings(updates)
            markDirtyAndSync()
            postBanner(
                if (active) {
                    "Congratulations — Welcome to Homeowner Mode! All Diamond checkbook history & rules preserved."
                } else {
                    "Returned to PA Homebuyer 4-stage workspace."
                }
            )
        }
    }

    fun saveClosedHomeProfile(profile: com.geist.homekey.domain.ClosedHomeProfile) {
        viewModelScope.launch(Dispatchers.IO) {
            val json = com.geist.homekey.domain.FlagshipV50Engine.serializeClosedHomeProfile(profile)
            dao.upsertSetting(AppSettingEntity("closedHomeProfileJson", json))
            markDirtyAndSync()
            postBanner("Saved closed PA home & mortgage terms.")
        }
    }

    fun addExtraPrincipalPayment(amountDollars: Double, dateIso: String, note: String) {
        if (amountDollars <= 0.0) return
        viewModelScope.launch(Dispatchers.IO) {
            val cleanDate = dateIso.trim()
                .takeIf { it.isNotEmpty() && runCatching { LocalDate.parse(it) }.isSuccess }
                ?: LocalDate.now().toString()
            val list = com.geist.homekey.domain.FlagshipV50Engine.parseExtraPrincipalLedger(
                dao.getSettingValue("extraPrincipalLedgerJson")
            ).toMutableList()
            list.add(
                com.geist.homekey.domain.ExtraPrincipalEntry(
                    id = "ep_${System.currentTimeMillis()}",
                    dateIso = cleanDate,
                    amountDollars = amountDollars,
                    note = note.trim(),
                )
            )
            dao.upsertSetting(
                AppSettingEntity(
                    "extraPrincipalLedgerJson",
                    com.geist.homekey.domain.FlagshipV50Engine.serializeExtraPrincipalLedger(list),
                )
            )
            markDirtyAndSync()
            postBanner(
                "Logged +${com.geist.homekey.ui.theme.MoneyFormat.exactCents(amountDollars)} extra principal curtailment!"
            )
        }
    }

    fun deleteExtraPrincipalPayment(entryId: String) {
        if (entryId.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val list = com.geist.homekey.domain.FlagshipV50Engine.parseExtraPrincipalLedger(
                dao.getSettingValue("extraPrincipalLedgerJson")
            ).filterNot { it.id == entryId }
            dao.upsertSetting(
                AppSettingEntity(
                    "extraPrincipalLedgerJson",
                    com.geist.homekey.domain.FlagshipV50Engine.serializeExtraPrincipalLedger(list),
                )
            )
            markDirtyAndSync()
        }
    }

    fun saveHomeSystemLifecycle(systemKey: String, installYear: Int, replacementCostDollars: Double) {
        if (systemKey.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val map = com.geist.homekey.domain.FlagshipV50Engine.parseHomeSystemsConfig(
                dao.getSettingValue("homeSystemsCapExJson")
            ).toMutableMap()
            map[systemKey] = com.geist.homekey.domain.HomeSystemLifecycleInput(
                systemKey = systemKey,
                installYear = installYear.coerceIn(0, LocalDate.now().year),
                customReplacementCostDollars = replacementCostDollars.coerceAtLeast(0.0),
            )
            dao.upsertSetting(
                AppSettingEntity(
                    "homeSystemsCapExJson",
                    com.geist.homekey.domain.FlagshipV50Engine.serializeHomeSystemsConfig(map),
                )
            )
            markDirtyAndSync()
            postBanner("Updated $systemKey lifespan & CapEx reserve target.")
        }
    }

    fun addCapitalImprovementRecord(
        title: String,
        category: String,
        completedDateIso: String,
        costDollars: Double,
        contractorOrBrand: String,
        warrantyExpiresDateIso: String,
        receiptUriOrNote: String,
    ) {
        if (title.isBlank() || costDollars <= 0.0) return
        viewModelScope.launch(Dispatchers.IO) {
            val cleanCompleted = completedDateIso.trim()
                .takeIf { it.isNotEmpty() && runCatching { LocalDate.parse(it) }.isSuccess }
                ?: LocalDate.now().toString()
            val cleanWarranty = warrantyExpiresDateIso.trim()
                .takeIf { it.isNotEmpty() && runCatching { LocalDate.parse(it) }.isSuccess }
                .orEmpty()
            val list = com.geist.homekey.domain.FlagshipV50Engine.parseCapitalImprovements(
                dao.getSettingValue("capitalImprovementsVaultJson")
            ).toMutableList()
            list.add(
                com.geist.homekey.domain.CapitalImprovementRecord(
                    id = "cap_${System.currentTimeMillis()}",
                    title = title.trim(),
                    category = category,
                    completedDateIso = cleanCompleted,
                    costDollars = costDollars,
                    contractorOrBrand = contractorOrBrand.trim(),
                    warrantyExpiresDateIso = cleanWarranty,
                    receiptUriOrNote = receiptUriOrNote.trim(),
                    qualifiesIrsSection121Basis = true,
                )
            )
            dao.upsertSetting(
                AppSettingEntity(
                    "capitalImprovementsVaultJson",
                    com.geist.homekey.domain.FlagshipV50Engine.serializeCapitalImprovements(list),
                )
            )
            markDirtyAndSync()
            postBanner(
                "Added ${title.trim()} (+${com.geist.homekey.ui.theme.MoneyFormat.wholeDollars(costDollars)}) to IRS Sec. 121 Cost-Basis Vault."
            )
        }
    }

    fun deleteCapitalImprovementRecord(recordId: String) {
        if (recordId.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val list = com.geist.homekey.domain.FlagshipV50Engine.parseCapitalImprovements(
                dao.getSettingValue("capitalImprovementsVaultJson")
            ).filterNot { it.id == recordId }
            dao.upsertSetting(
                AppSettingEntity(
                    "capitalImprovementsVaultJson",
                    com.geist.homekey.domain.FlagshipV50Engine.serializeCapitalImprovements(list),
                )
            )
            markDirtyAndSync()
        }
    }

    fun updateHomeownerTaxShieldSettings(
        filingStatus: String,
        marginalBracketPct: Double,
        charitableAnnualDollars: Double,
        saltCapDollars: Double,
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val cleanStatus = if (filingStatus.equals("MARRIED_JOINT", ignoreCase = true)) "MARRIED_JOINT" else "SINGLE"
            dao.upsertSettings(
                listOf(
                    AppSettingEntity("homeownerTaxFilingStatus", cleanStatus),
                    AppSettingEntity("taxMarginalBracketPct", marginalBracketPct.coerceIn(10.0, 37.0).toString()),
                    AppSettingEntity("homeownerCharitableAnnualDollars", charitableAnnualDollars.coerceAtLeast(0.0).toString()),
                    AppSettingEntity("homeownerSaltCapDollars", saltCapDollars.coerceIn(5_000.0, 100_000.0).toString()),
                )
            )
            markDirtyAndSync()
        }
    }

    fun updateRefiAutopilotSettings(
        watchedRatePct: Double,
        closingCostsDollars: Double,
        min24MoNetSavingsDollars: Double,
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertSettings(
                listOf(
                    AppSettingEntity("refiFutureTargetRatePct", watchedRatePct.coerceIn(1.0, 15.0).toString()),
                    AppSettingEntity("refiEstimatedClosingCosts", closingCostsDollars.coerceAtLeast(0.0).toString()),
                    AppSettingEntity("refiAutopilotMin24MoNetSavingsDollars", min24MoNetSavingsDollars.coerceAtLeast(0.0).toString()),
                )
            )
            markDirtyAndSync()
            postBanner("Updated Closed-Loan Refinance Autopilot thresholds.")
        }
    }

    // ========================================================================
    // WAVE 8 (v5.1.0) — PARTNER SPLIT, DUAL-BUYER TOURS, AES SHARE & GIFTS
    // ========================================================================

    fun updateEquitableHouseholdSplitSettings(
        modeKey: String,
        buyerANickname: String,
        buyerBNickname: String,
        partnerMonthlyNetIncome: Double,
        sharedUtilitiesMonthly: Double,
        customBuyerAPct: Double,
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val cleanMode = if (modeKey in setOf("FIFTY_FIFTY", "PROPORTIONAL", "CUSTOM")) modeKey else "PROPORTIONAL"
            dao.upsertSettings(
                listOf(
                    AppSettingEntity("householdSplitMode", cleanMode),
                    AppSettingEntity("buyerANickname", buyerANickname.trim().ifBlank { "Buyer A (Me)" }),
                    AppSettingEntity("buyerBNickname", buyerBNickname.trim().ifBlank { "Partner / Co-Buyer" }),
                    AppSettingEntity("coBuyerMonthlyNetIncome", partnerMonthlyNetIncome.coerceAtLeast(0.0).toString()),
                    AppSettingEntity("householdSharedUtilitiesMonthlyDollars", sharedUtilitiesMonthly.coerceAtLeast(0.0).toString()),
                    AppSettingEntity("householdSplitCustomBuyerAPct", customBuyerAPct.coerceIn(0.0, 100.0).toString()),
                )
            )
            markDirtyAndSync()
            postBanner("Saved equitable household split settings (Diamond-Only vault remains isolated).")
        }
    }

    fun saveDualBuyerPropertyTourRating(
        propertyId: String,
        isBuyerA: Boolean,
        rating: com.geist.homekey.domain.SingleBuyerPropertyRating,
    ) {
        if (propertyId.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val map = com.geist.homekey.domain.FlagshipV51Engine.parseDualBuyerRatings(
                dao.getSettingValue("dualBuyerTourRatingsJson")
            ).toMutableMap()
            val existing = map[propertyId] ?: com.geist.homekey.domain.DualBuyerPropertyScorePair(propertyId = propertyId)
            map[propertyId] = if (isBuyerA) existing.copy(buyerA = rating) else existing.copy(buyerB = rating)
            dao.upsertSetting(
                AppSettingEntity(
                    "dualBuyerTourRatingsJson",
                    com.geist.homekey.domain.FlagshipV51Engine.serializeDualBuyerRatings(map),
                )
            )
            markDirtyAndSync()
            postBanner("Saved house-tour scorecard rating (${rating.totalStarsOutOf25()}/25★).")
        }
    }

    fun exportEncryptedHomeKeyBundle(
        includeFullVault: Boolean,
        password: String,
        onReadyToShare: (String, String) -> Unit,
    ) {
        if (password.length < 4) {
            postBanner("Enter an encryption password of at least 4 characters.")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val plaintext = if (includeFullVault) {
                    VaultSerializer.exportVaultJson(dao)
                } else {
                    com.geist.homekey.domain.FlagshipV51Engine.buildShortlistSharePlaintextJson(
                        savedProperties = dao.getAllSavedProperties(),
                        rawRatingsJson = dao.getSettingValue("dualBuyerTourRatingsJson"),
                        buyerANickname = dao.getSettingValue("buyerANickname") ?: "Buyer A",
                        buyerBNickname = dao.getSettingValue("buyerBNickname") ?: "Partner",
                    )
                }
                val armored = com.geist.homekey.domain.FlagshipV51Engine.encryptHomeKeyPayload(plaintext, password)
                val subject = if (includeFullVault) {
                    "HomeKey Encrypted Vault Snapshot (.homekey)"
                } else {
                    "HomeKey Encrypted PA House Shortlist & Tour Scores (.homekey)"
                }
                kotlinx.coroutines.withContext(Dispatchers.Main) {
                    onReadyToShare(armored, subject)
                }
            }.onFailure { e ->
                postBanner("Encryption failed: ${e.message}")
            }
        }
    }

    fun importEncryptedHomeKeyBundle(armoredBundle: String, password: String) {
        if (armoredBundle.isBlank() || password.length < 4) return
        viewModelScope.launch(Dispatchers.IO) {
            val decryptedRes = com.geist.homekey.domain.FlagshipV51Engine.decryptHomeKeyPayload(armoredBundle, password)
            decryptedRes.onFailure { e ->
                postBanner("Decryption failed (check password): ${e.message}")
                return@launch
            }
            val plaintext = decryptedRes.getOrNull().orEmpty()
            runCatching {
                val obj = org.json.JSONObject(plaintext)
                if (obj.optString("schema") == "homekey-shortlist-v1") {
                    var count = 0
                    obj.optJSONArray("savedProperties")?.let { arr ->
                        val props = mutableListOf<SavedPropertyEntity>()
                        for (i in 0 until arr.length()) {
                            val p = arr.optJSONObject(i) ?: continue
                            val id = p.optString("id")
                            if (id.isBlank()) continue
                            props.add(
                                SavedPropertyEntity(
                                    id = id,
                                    address = p.optString("address", "Shared PA Home"),
                                    listingUrl = p.optString("listingUrl", ""),
                                    askingPrice = p.optDouble("askingPrice", 400_000.0),
                                    annualPropertyTax = p.optDouble("annualPropertyTax", 0.0),
                                    monthlyHoa = p.optDouble("monthlyHoa", 0.0),
                                    bedrooms = p.optInt("bedrooms", 3),
                                    bathrooms = p.optDouble("bathrooms", 2.0),
                                    sqft = p.optInt("sqft", 1_900),
                                    prosNote = p.optString("prosNote", ""),
                                    consNote = p.optString("consNote", ""),
                                    openHouseDateIso = p.optString("openHouseDateIso", ""),
                                    updatedAt = p.optLong("updatedAt", System.currentTimeMillis()),
                                )
                            )
                            count++
                        }
                        if (props.isNotEmpty()) dao.upsertSavedProperties(props)
                    }
                    val incomingRatings = com.geist.homekey.domain.FlagshipV51Engine.parseDualBuyerRatings(
                        obj.optString("dualBuyerTourRatingsJson", "{}")
                    )
                    if (incomingRatings.isNotEmpty()) {
                        val merged = com.geist.homekey.domain.FlagshipV51Engine.parseDualBuyerRatings(
                            dao.getSettingValue("dualBuyerTourRatingsJson")
                        ).toMutableMap()
                        incomingRatings.forEach { (propId, incomingPair) ->
                            val cur = merged[propId]
                            merged[propId] = if (cur == null) {
                                incomingPair
                            } else {
                                com.geist.homekey.domain.DualBuyerPropertyScorePair(
                                    propertyId = propId,
                                    buyerA = if (incomingPair.buyerA.isRated()) incomingPair.buyerA else cur.buyerA,
                                    buyerB = if (incomingPair.buyerB.isRated()) incomingPair.buyerB else cur.buyerB,
                                )
                            }
                        }
                        dao.upsertSetting(
                            AppSettingEntity(
                                "dualBuyerTourRatingsJson",
                                com.geist.homekey.domain.FlagshipV51Engine.serializeDualBuyerRatings(merged),
                            )
                        )
                    }
                    markDirtyAndSync()
                    postBanner("Decrypted & merged $count shared PA home(s) + Dual-Buyer tour scores!")
                } else {
                    val mergedCount = VaultSerializer.importAndMergeVaultJson(dao, plaintext)
                    markDirtyAndSync()
                    postBanner("Decrypted & merged full .homekey Vault Snapshot ($mergedCount records)!")
                }
            }.onFailure { e ->
                postBanner("Bundle import failed: ${e.message}")
            }
        }
    }

    fun addFamilyGiftRecord(
        donorName: String,
        relationship: String,
        pledgedDollars: Double,
        transferredDollars: Double,
        loanRuleType: String,
    ) {
        if (donorName.isBlank() || pledgedDollars <= 0.0) return
        viewModelScope.launch(Dispatchers.IO) {
            val list = com.geist.homekey.domain.FlagshipV51Engine.parseFamilyGifts(
                dao.getSettingValue("familyGiftRecordsJson")
            ).toMutableList()
            list.add(
                com.geist.homekey.domain.FamilyGiftRecord(
                    id = "gift_${System.currentTimeMillis()}",
                    donorName = donorName.trim(),
                    relationship = relationship.trim().ifBlank { "Relative" },
                    pledgedDollars = pledgedDollars,
                    transferredDollars = transferredDollars.coerceAtLeast(0.0),
                    loanRuleType = if (loanRuleType == "FHA_PHFA") "FHA_PHFA" else "CONVENTIONAL",
                )
            )
            dao.upsertSetting(
                AppSettingEntity(
                    "familyGiftRecordsJson",
                    com.geist.homekey.domain.FlagshipV51Engine.serializeFamilyGifts(list),
                )
            )
            markDirtyAndSync()
            postBanner("Added family gift record from ${donorName.trim()}.")
        }
    }

    fun toggleFamilyGiftChecklistStep(giftId: String, stepKey: String) {
        if (giftId.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val list = com.geist.homekey.domain.FlagshipV51Engine.parseFamilyGifts(
                dao.getSettingValue("familyGiftRecordsJson")
            ).map { rec ->
                if (rec.id != giftId) rec else when (stepKey) {
                    "LETTER" -> rec.copy(giftLetterSigned = !rec.giftLetterSigned)
                    "RECEIPT" -> rec.copy(
                        wireOrCheckReceiptSaved = !rec.wireOrCheckReceiptSaved,
                        transferredDollars = if (!rec.wireOrCheckReceiptSaved && rec.transferredDollars <= 0.0) rec.pledgedDollars else rec.transferredDollars,
                    )
                    "DONOR_STMT" -> rec.copy(donorBankStatementVerified = !rec.donorBankStatementVerified)
                    else -> rec
                }
            }
            dao.upsertSetting(
                AppSettingEntity(
                    "familyGiftRecordsJson",
                    com.geist.homekey.domain.FlagshipV51Engine.serializeFamilyGifts(list),
                )
            )
            markDirtyAndSync()
        }
    }

    fun deleteFamilyGiftRecord(giftId: String) {
        if (giftId.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val list = com.geist.homekey.domain.FlagshipV51Engine.parseFamilyGifts(
                dao.getSettingValue("familyGiftRecordsJson")
            ).filterNot { it.id == giftId }
            dao.upsertSetting(
                AppSettingEntity(
                    "familyGiftRecordsJson",
                    com.geist.homekey.domain.FlagshipV51Engine.serializeFamilyGifts(list),
                )
            )
            markDirtyAndSync()
        }
    }

    fun toggleMonthlyGuidedCheckInComplete(monthKey: String) {
        if (monthKey.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val set = dao.getSettingValue("completedMonthlyCheckInsCsv").orEmpty()
                .split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toMutableSet()
            val nowDone = set.add(monthKey)
            if (!nowDone) set.remove(monthKey)
            dao.upsertSetting(AppSettingEntity("completedMonthlyCheckInsCsv", set.joinToString(",")))
            markDirtyAndSync()
            if (nowDone) {
                postBanner("Locked in $monthKey 3-Minute Money & House Check-In!")
            }
        }
    }

    // ========================================================================
    // WAVE 9 (v5.2.0) — ON-DEVICE DOCUMENT OCR & OFFLINE CHECKBOOK ANALYST
    // ========================================================================

    fun applyVerifiedPaystubIncomeToGoal(
        qualifyingAnnualGross: Double,
        verifiedMonthlyNetTakeHome: Double,
    ) {
        if (qualifyingAnnualGross <= 0.0) return
        updateHouseGoal { g ->
            g.copy(
                grossAnnualIncome = qualifyingAnnualGross,
                monthlyNetTakeHome = if (verifiedMonthlyNetTakeHome > 0.0) {
                    verifiedMonthlyNetTakeHome
                } else {
                    g.monthlyNetTakeHome
                },
            )
        }
        postBanner(
            "Applied OCR-verified qualifying gross (${com.geist.homekey.ui.theme.MoneyFormat.wholeDollars(qualifyingAnnualGross)}/yr) to your House Goal DTI!"
        )
    }

    fun importParsedStatementOcrRows(rows: List<com.geist.homekey.domain.ParsedStatementOcrRow>) {
        if (rows.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            captureAutoSnapshotInternal("Before Statement Table OCR Import (${rows.size} rows)")
            val diamondChecking = dao.getAllFinancialAccounts()
                .firstOrNull { it.isDiamondAccount() && it.accountType == "CHECKING" }
                ?.id
                .orEmpty()
            val now = System.currentTimeMillis()
            val entities = rows.mapIndexed { idx, r ->
                val monthKey = r.dateIso.take(7)
                BudgetTransactionEntity(
                    id = "ocr_stmt_${now}_$idx",
                    dateIso = r.dateIso,
                    monthKey = monthKey,
                    type = r.txType,
                    categoryId = r.suggestedCategoryId,
                    title = r.merchantTitle,
                    amount = r.amountDollars,
                    note = "Imported via on-device Statement Table OCR",
                    accountId = diamondChecking,
                    merchantRaw = r.merchantTitle,
                    sourceChannel = "CSV_OFX",
                    externalSyncId = "stmt_ocr_${r.dateIso}_${r.amountDollars}_${r.merchantTitle.take(12)}",
                    isCleared = true,
                    updatedAt = now + idx,
                )
            }
            dao.upsertTransactions(entities)
            markDirtyAndSync()
            postBanner("Imported ${entities.size} statement OCR transaction(s) into your Diamond checkbook!")
        }
    }

    fun updateOfflineCheckbookQuery(query: String) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertSetting(AppSettingEntity("lastAskCheckbookQuery", query))
        }
    }

    fun applySingleAutoTunedCategoryLimit(categoryId: String, recommendedLimitDollars: Double) {
        if (categoryId.isBlank() || recommendedLimitDollars <= 0.0) return
        viewModelScope.launch(Dispatchers.IO) {
            val cat = dao.getAllCategories().firstOrNull { it.id == categoryId } ?: return@launch
            dao.upsertCategory(
                cat.copy(
                    monthlyLimit = recommendedLimitDollars,
                    updatedAt = System.currentTimeMillis(),
                )
            )
            markDirtyAndSync()
            postBanner(
                "Tuned ${cat.name} to ${com.geist.homekey.ui.theme.MoneyFormat.wholeDollars(recommendedLimitDollars)}/mo."
            )
        }
    }

    fun applyAllAutoTunedCategoryLimits() {
        val rows = uiState.value.trailing3MonthAutoTunerReport.rows
        if (rows.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            captureAutoSnapshotInternal("Before Trailing 3-Mo Envelope Auto-Tune")
            val recById = rows.associate { it.categoryId to it.recommendedLimitDollars }
            val now = System.currentTimeMillis()
            val updated = dao.getAllCategories().map { cat ->
                val newLimit = recById[cat.id]
                if (newLimit != null && newLimit > 0.0) {
                    cat.copy(monthlyLimit = newLimit, updatedAt = now)
                } else cat
            }
            dao.upsertCategories(updated)
            markDirtyAndSync()
            postBanner("Applied trailing-3-month auto-tuned limits across ${updated.size} envelopes (Home HYSA locked first)!")
        }
    }

    // ========================================================================
    // WAVE 10 (v5.3.0) — 3-ACCOUNT SMART BUDGET & PIXEL ECOSYSTEM MASTERY
    // ========================================================================

    fun setThreeAccountStrategyMode(mode: String) {
        val clean = when (mode.uppercase(Locale.US)) {
            "AGGRESSIVE_DEBT_KILL" -> "AGGRESSIVE_DEBT_KILL"
            "MAX_HOUSE_SAVINGS" -> "MAX_HOUSE_SAVINGS"
            else -> "BALANCED_DEBT_AND_SAVE"
        }
        saveSetting("threeAccountStrategyMode", clean)
    }

    fun setThreeAccountFunAllowancePercent(percent: Int) {
        saveSetting("threeAccountFunAllowancePct", percent.coerceIn(5, 35).toString())
    }

    fun setThreeAccountStarterShieldDollars(dollars: Double) {
        saveSetting("threeAccountStarterShieldDollars", dollars.coerceIn(0.0, 25_000.0).toInt().toString())
    }

    fun assignThreeAccountBucketRole(roleKey: String, accountId: String) {
        if (roleKey !in setOf("BILLS", "FUN", "SAVINGS")) return
        viewModelScope.launch(Dispatchers.IO) {
            val map = com.geist.homekey.domain.FlagshipV53Engine.parseRoleAssignments(
                dao.getSettingValue("threeAccountRoleAssignmentsJson")
            ).toMutableMap()
            if (accountId.isBlank() || accountId == "AUTO") {
                map.remove(roleKey)
            } else {
                // Ensure an account isn't assigned to two roles simultaneously
                map.entries.removeAll { it.value == accountId && it.key != roleKey }
                map[roleKey] = accountId
            }
            dao.upsertSetting(
                AppSettingEntity(
                    "threeAccountRoleAssignmentsJson",
                    com.geist.homekey.domain.FlagshipV53Engine.serializeRoleAssignments(map),
                )
            )
            markDirtyAndSync()
        }
    }

    fun applyThreeAccountSmartBudgetToEnvelopes() {
        val report = uiState.value.threeAccountSmartBudgetReport
        val recMap = report.recommendedCategoryLimits
        if (recMap.isEmpty()) {
            postBanner("Link or add your Diamond account balances first so envelopes can be sized from live cash.")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            captureAutoSnapshotInternal("Before Applying 3-Account Smart Budget")
            val now = System.currentTimeMillis()
            val updatedCats = dao.getAllCategories().map { cat ->
                val newLim = recMap[cat.id]
                if (newLim != null && newLim > 0.0) {
                    cat.copy(monthlyLimit = newLim, updatedAt = now)
                } else cat
            }
            dao.upsertCategories(updatedCats)

            if (report.monthlySavingsTransferDollars > 0.0) {
                val g = dao.getHouseGoal() ?: SeedData.defaultHouseGoal()
                dao.upsertHouseGoal(
                    g.copy(
                        plannedMonthlyContribution = report.monthlySavingsTransferDollars,
                        updatedAt = now,
                    )
                )
            }
            markDirtyAndSync()
            postBanner(
                "Applied 3-Account Smart Budget! Bills ${com.geist.homekey.ui.theme.MoneyFormat.wholeDollars(report.monthlyBillsTransferDollars)}/mo · " +
                    "Fun ${com.geist.homekey.ui.theme.MoneyFormat.wholeDollars(report.monthlyFunTransferDollars)}/mo · " +
                    "Save ${com.geist.homekey.ui.theme.MoneyFormat.wholeDollars(report.monthlySavingsTransferDollars)}/mo."
            )
        }
    }

    fun logTodayThreeAccountDebtKillTransfer() {
        val report = uiState.value.threeAccountSmartBudgetReport
        val targetDebt = report.primaryTargetDebt ?: return
        val amount = report.immediateExtraDebtKillTodayDollars
        if (amount < 1.0) return

        viewModelScope.launch(Dispatchers.IO) {
            captureAutoSnapshotInternal("Before Logging Debt-Kill Extra Payment")
            val now = System.currentTimeMillis()
            val todayIso = LocalDate.now().toString()
            val checkingId = report.billsBucket.assignedAccountId

            // Log expense in Checkbook under Debt Payments category
            val debtCatId = dao.getAllCategories()
                .firstOrNull { it.groupType !in setOf("NEED", "WANT") || it.id.contains("debt", ignoreCase = true) }
                ?.id ?: "cat_debt"

            dao.upsertTransaction(
                BudgetTransactionEntity(
                    id = "tx_debtkill_$now",
                    dateIso = todayIso,
                    monthKey = todayIso.take(7),
                    type = "EXPENSE",
                    categoryId = debtCatId,
                    title = "Extra Debt-Kill -> ${targetDebt.accountLabel}",
                    amount = amount,
                    note = "3-Account Smart Budget extra principal transfer",
                    accountId = checkingId,
                    merchantRaw = targetDebt.accountLabel,
                    sourceChannel = "MANUAL",
                    isCleared = true,
                    updatedAt = now,
                )
            )

            // Update manual / cached balances immediately so the user sees the new balances right away
            val accts = dao.getAllFinancialAccounts()
            accts.firstOrNull { it.id == targetDebt.accountId }?.let { debtEntity ->
                dao.upsertFinancialAccount(
                    debtEntity.copy(
                        currentBalance = (debtEntity.currentBalance - amount).coerceAtLeast(0.0),
                        updatedAt = now,
                    )
                )
            }
            if (checkingId.isNotBlank()) {
                accts.firstOrNull { it.id == checkingId }?.let { chkEntity ->
                    dao.upsertFinancialAccount(
                        chkEntity.copy(
                            currentBalance = (chkEntity.currentBalance - amount).coerceAtLeast(0.0),
                            updatedAt = now,
                        )
                    )
                }
            }
            syncHouseGoalFromLinkedAccountsInternal()
            markDirtyAndSync()
            postBanner(
                "Logged ${com.geist.homekey.ui.theme.MoneyFormat.wholeDollars(amount)} Debt-Kill payment toward ${targetDebt.accountLabel}!"
            )
        }
    }

    fun logTodayThreeAccountSavingsTransfer() {
        val report = uiState.value.threeAccountSmartBudgetReport
        val delta = report.savingsBucket.transferDeltaTodayDollars
        if (delta < 1.0) return

        viewModelScope.launch(Dispatchers.IO) {
            captureAutoSnapshotInternal("Before Logging 3-Account Savings Transfer")
            val now = System.currentTimeMillis()
            val todayIso = LocalDate.now().toString()
            val checkingId = report.billsBucket.assignedAccountId
            val savingsId = report.savingsBucket.assignedAccountId

            dao.upsertHouseDeposit(
                HouseDepositEntity(
                    id = "dep_3acct_$now",
                    dateIso = todayIso,
                    sourceType = "MONTHLY_CONTRIBUTION",
                    title = "3-Account Smart Savings Transfer",
                    amount = delta,
                    note = "Transferred from Bills Checking -> Savings Account",
                    updatedAt = now,
                )
            )

            val accts = dao.getAllFinancialAccounts()
            if (checkingId.isNotBlank()) {
                accts.firstOrNull { it.id == checkingId }?.let { chk ->
                    dao.upsertFinancialAccount(
                        chk.copy(
                            currentBalance = (chk.currentBalance - delta).coerceAtLeast(0.0),
                            updatedAt = now,
                        )
                    )
                }
            }
            if (savingsId.isNotBlank()) {
                accts.firstOrNull { it.id == savingsId }?.let { sav ->
                    dao.upsertFinancialAccount(
                        sav.copy(
                            currentBalance = sav.currentBalance + delta,
                            updatedAt = now,
                        )
                    )
                }
            }
            syncHouseGoalFromLinkedAccountsInternal()
            markDirtyAndSync()
            postBanner(
                "Logged ${com.geist.homekey.ui.theme.MoneyFormat.wholeDollars(delta)} transfer into ${report.savingsBucket.assignedAccountLabel}!"
            )
        }
    }

    fun createManualSafetySnapshot(reasonLabel: String = "Manual Safety Restore Point") {
        viewModelScope.launch(Dispatchers.IO) {
            val meta = com.geist.homekey.util.RollingVaultSnapshotManager.captureSnapshot(
                context = getApplication(),
                dao = dao,
                reasonLabel = reasonLabel,
            )
            _session.value = _session.value.copy(
                rollingSnapshotsVersion = _session.value.rollingSnapshotsVersion + 1,
            )
            if (meta != null) {
                postBanner("Saved local restore point: ${meta.reasonLabel} (${meta.createdAtDisplayLabel}).")
            } else {
                postBanner("Could not write local restore point.")
            }
        }
    }

    fun restoreFromRollingSnapshot(snapshotId: String) {
        if (snapshotId.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val res = com.geist.homekey.util.RollingVaultSnapshotManager.restoreSnapshot(
                context = getApplication(),
                dao = dao,
                snapshotId = snapshotId,
            )
            _session.value = _session.value.copy(
                rollingSnapshotsVersion = _session.value.rollingSnapshotsVersion + 1,
            )
            res.fold(
                onSuccess = { summary ->
                    HomeKeyWidgetProvider.refreshAllWidgets(getApplication())
                    markDirtyAndSync()
                    postBanner("Undo Restore complete: $summary")
                },
                onFailure = { err ->
                    postBanner("Restore failed: ${err.message}")
                }
            )
        }
    }

    fun exportAndShareCompleteDossierZip() {
        val st = uiState.value
        viewModelScope.launch(Dispatchers.IO) {
            val csv = VaultSerializer.exportCsvReport(dao)
            val seasonedLines = buildList {
                add("Seasoned Status: ${st.underwritingSeasonedReport.readinessStatus} — ${st.underwritingSeasonedReport.headlineSummary}")
                st.underwritingSeasonedReport.flaggedDeposits.forEach { d ->
                    add("• ${d.dateIso} | ${d.title} | ${com.geist.homekey.ui.theme.MoneyFormat.wholeDollars(d.amount)} | Tag: ${d.explanationLabel}")
                }
                if (st.underwritingSeasonedReport.letterOfExplanationDraft.isNotBlank()) {
                    add("")
                    add(st.underwritingSeasonedReport.letterOfExplanationDraft)
                }
                if (st.familyGiftReport.rows.isNotEmpty()) {
                    add("")
                    add("Tracked Family Gifts (${st.familyGiftReport.rows.size}):")
                    st.familyGiftReport.rows.forEach { g ->
                        val docBadge = if (g.isFullyDocumentedForUnderwriting) "Ready ✓" else g.missingStepsSummary
                        add("• ${g.record.donorName} (${g.record.relationship}): ${com.geist.homekey.ui.theme.MoneyFormat.wholeDollars(g.record.pledgedDollars)} — $docBadge")
                    }
                }
            }
            val paWireLines = buildList {
                add("County Transfer-Tax Profile: ${st.paCountyClosingReport.selectedProfile.displayName}")
                add("Estimated Total Cash-to-Close: ${com.geist.homekey.ui.theme.MoneyFormat.wholeDollars(st.cashToClose.totalCashNeeded)}")
                add("Exact Final Settlement Wire:   ${com.geist.homekey.ui.theme.MoneyFormat.wholeDollars(st.exactClosingWireReport.exactFinalWireDollars)}")
                add("Covered By Verified Diamond Cash: ${if (st.exactClosingWireReport.coveredByVerifiedDiamondCash) "YES" else "NO (Gap Remaining)"}")
                add("Target Home / Asking Price:    ${com.geist.homekey.ui.theme.MoneyFormat.wholeDollars(st.paOfferAndGapReport.askingPrice)}")
                add("Effective PA Seller Assist:    ${com.geist.homekey.ui.theme.MoneyFormat.wholeDollars(st.paOfferAndGapReport.effectiveSellerAssistDollars)}")
                add("Offer Strategy Note:           ${st.paOfferAndGapReport.recommendationHeadline}")
            }
            val verifiedOcrAnnualGross = if (st.paystubW2IncomeReport.has24MonthVariableHistoryConfirmed) {
                st.paystubW2IncomeReport.annualizedFullQualifyingGrossDollars
            } else {
                st.paystubW2IncomeReport.annualizedBaseOnlyGrossDollars
            }
            val packet = com.geist.homekey.domain.CompleteDossierPacketInput(
                generatedDateIso = LocalDate.now().toString(),
                goalName = st.houseGoal.goalName,
                targetHomePriceDollars = st.houseGoal.targetHomePrice,
                downPaymentPercent = st.houseGoal.downPaymentPercent,
                verifiedLiquidCashDollars = st.whereIStand.totalLiquidCash,
                verifiedHouseSavedDollars = st.cashToClose.currentSaved,
                cashToCloseNeededDollars = st.cashToClose.totalCashNeeded,
                ficoScore = st.ficoAndUnderwriting.currentFicoScore,
                frontEndDtiPercent = st.mortgageBreakdown.frontEndDtiPercent,
                backEndDtiPercent = st.mortgageBreakdown.backEndDtiPercent,
                qualifyingAnnualGrossDollars = if (st.paystubW2IncomeReport.hasScannedText && verifiedOcrAnnualGross > 0.0) {
                    verifiedOcrAnnualGross
                } else {
                    st.houseGoal.grossAnnualIncome
                },
                verifiedMonthlyNetDollars = st.threeAccountSmartBudgetReport.verifiedMonthlyTakeHomeDollars,
                seasonedFundsSummaryLines = seasonedLines,
                paClosingAndWireLines = paWireLines,
                threeAccountBudgetReport = st.threeAccountSmartBudgetReport,
                checkbookCsvContent = csv,
            )
            com.geist.homekey.util.CompleteDossierZipExporter.writeAndShareDossierZip(
                context = getApplication(),
                input = packet,
            ).fold(
                onSuccess = { f ->
                    postBanner("Exported 5-file Realtor & Loan-Officer Dossier (${f.name})!")
                },
                onFailure = { err ->
                    postBanner("Dossier .zip export failed: ${err.message}")
                }
            )
        }
    }

    fun triggerLockScreenActionableNotificationPreview() {
        viewModelScope.launch(Dispatchers.IO) {
            val posted = com.geist.homekey.autopilot.SetAsideReminderScheduler.postSetAsideNotification(
                context = getApplication(),
                isTest = true,
            )
            if (posted) {
                postBanner("Sent actionable Lock-Screen notification (Log Set-Aside · 3-Acct Plan · Spend Check)!")
            } else {
                postBanner("Enable Android Notification permission for HomeKey to preview lock-screen actions.")
            }
        }
    }

    fun syncPixelLauncherShortcutsAndWidgetsNow() {
        val count = com.geist.homekey.util.DynamicLauncherShortcutHelper.syncContextSmartShortcuts(
            context = getApplication(),
            specs = uiState.value.dynamicPixelShortcuts,
        )
        HomeKeyWidgetProvider.refreshAllWidgets(getApplication())
        postBanner("Synced $count dynamic Pixel Launcher long-press shortcuts & refreshed resizable widgets!")
    }

    // ========================================================================
    // SEASON 2 · WAVE 1 (v5.4.0) — 3-ACCOUNT AUTOPILOT, FUN RUNWAY & CLIPBOARD
    // ========================================================================

    fun togglePaydayThreeAccountStep(paydayTxId: String, stepKey: String) {
        if (paydayTxId.isBlank() || stepKey.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val updated = com.geist.homekey.domain.FlagshipV54Engine.toggleCheckedPaydayStepJson(
                existingRawJson = dao.getSettingValue("payday3AcctCheckedJson"),
                paydayTxId = paydayTxId,
                stepKey = stepKey,
            )
            dao.upsertSetting(AppSettingEntity("payday3AcctCheckedJson", updated))
            markDirtyAndSync()
        }
    }

    fun setExtraInflowCandidateDollars(dollars: Double) {
        saveSetting("extraInflowCandidateDollars", dollars.coerceIn(0.0, 250_000.0).toInt().toString())
    }

    fun setExtraInflowFunRewardPercent(percent: Int) {
        saveSetting("extraInflowFunRewardPct", percent.coerceIn(5, 35).toString())
    }

    fun copyTransferToPixelClipboard(label: String, textToCopy: String) {
        if (textToCopy.isBlank()) return
        runCatching {
            val cm = getApplication<Application>().getSystemService(android.content.ClipboardManager::class.java)
            cm?.setPrimaryClip(android.content.ClipData.newPlainText(label, textToCopy))
            postBanner("Copied $label to clipboard: $textToCopy")
        }
    }

    // ========================================================================
    // SEASON 2 · WAVE 2 (v5.5.0) — DEBT-KILL MASTERY, PROMO CLIFFS & FEE AUDIT
    // ========================================================================

    fun setBalanceTransferFeePercent(feePct: Double) {
        saveSetting("balanceTransferFeePct", String.format(Locale.US, "%.1f", feePct.coerceIn(0.0, 10.0)))
    }

    fun setBalanceTransferPromoMonths(months: Int) {
        saveSetting("balanceTransferPromoMonths", months.coerceIn(6, 30).toString())
    }

    fun setDebtMicroPayCandidateDollars(dollars: Double) {
        saveSetting("debtMicroPayCandidateDollars", dollars.coerceIn(10.0, 10_000.0).toInt().toString())
    }

    fun logDebtMicroPaymentToday() {
        val threeAcct = uiState.value.threeAccountSmartBudgetReport
        val targetDebt = threeAcct.primaryTargetDebt ?: return
        val microCandidate = uiState.value.wave2DebtKillMastery.perDiemBurnAndMicroPayReport.microPaymentCandidateDollars
        val amount = minOf(microCandidate, targetDebt.balanceDollars)
        if (amount < 1.0) return

        viewModelScope.launch(Dispatchers.IO) {
            captureAutoSnapshotInternal("Before Micro-Payment -> ${targetDebt.accountLabel}")
            val now = System.currentTimeMillis()
            val todayIso = LocalDate.now().toString()
            val checkingId = threeAcct.billsBucket.assignedAccountId
            val debtCatId = dao.getAllCategories()
                .firstOrNull { it.groupType !in setOf("NEED", "WANT") || it.id.contains("debt", ignoreCase = true) }
                ?.id ?: "cat_debt"

            dao.upsertTransaction(
                BudgetTransactionEntity(
                    id = "tx_micropay_$now",
                    dateIso = todayIso,
                    monthKey = todayIso.take(7),
                    type = "EXPENSE",
                    categoryId = debtCatId,
                    title = "Micro Debt-Kill -> ${targetDebt.accountLabel}",
                    amount = amount,
                    note = "Wave 2 Per-Diem Interest Burn Killer micro-payment",
                    accountId = checkingId,
                    merchantRaw = targetDebt.accountLabel,
                    sourceChannel = "MANUAL",
                    isCleared = true,
                    updatedAt = now,
                )
            )

            val accts = dao.getAllFinancialAccounts()
            accts.firstOrNull { it.id == targetDebt.accountId }?.let { d ->
                dao.upsertFinancialAccount(
                    d.copy(
                        currentBalance = (d.currentBalance - amount).coerceAtLeast(0.0),
                        updatedAt = now,
                    )
                )
            }
            if (checkingId.isNotBlank()) {
                accts.firstOrNull { it.id == checkingId }?.let { chk ->
                    dao.upsertFinancialAccount(
                        chk.copy(
                            currentBalance = (chk.currentBalance - amount).coerceAtLeast(0.0),
                            updatedAt = now,
                        )
                    )
                }
            }
            syncHouseGoalFromLinkedAccountsInternal()
            markDirtyAndSync()
            postBanner(
                "Fired ${com.geist.homekey.ui.theme.MoneyFormat.wholeDollars(amount)} micro-payment at ${targetDebt.accountLabel}!"
            )
        }
    }

    fun addPromoAprCliffRecord(
        title: String,
        currentBalanceDollars: Double,
        originalPromoDollars: Double,
        expirationDateIso: String,
        deferredAprPercent: Double,
        isDeferredRetroactive: Boolean,
    ) {
        if (title.isBlank() || currentBalanceDollars <= 0.0) return
        viewModelScope.launch(Dispatchers.IO) {
            val list = com.geist.homekey.domain.FlagshipV55Engine.parsePromoCliffRecords(
                dao.getSettingValue("promoAprCliffRecordsJson")
            ).toMutableList()
            val cleanExp = runCatching { LocalDate.parse(expirationDateIso.trim()).toString() }
                .getOrElse { LocalDate.now().plusMonths(6).toString() }
            list.add(
                com.geist.homekey.domain.PromoAprCliffRecord(
                    id = "promo_${System.currentTimeMillis()}",
                    title = title.trim(),
                    currentBalanceDollars = currentBalanceDollars,
                    originalPromoPurchaseDollars = maxOf(originalPromoDollars, currentBalanceDollars),
                    expirationDateIso = cleanExp,
                    deferredRetroactiveAprPercent = deferredAprPercent.coerceIn(0.0, 45.0),
                    isDeferredRetroactiveInterest = isDeferredRetroactive,
                )
            )
            dao.upsertSetting(
                AppSettingEntity(
                    "promoAprCliffRecordsJson",
                    com.geist.homekey.domain.FlagshipV55Engine.serializePromoCliffRecords(list),
                )
            )
            markDirtyAndSync()
            postBanner("Added 0%-promo cliff shield for ${title.trim()} (expires $cleanExp).")
        }
    }

    fun deletePromoAprCliffRecord(recordId: String) {
        if (recordId.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val list = com.geist.homekey.domain.FlagshipV55Engine.parsePromoCliffRecords(
                dao.getSettingValue("promoAprCliffRecordsJson")
            ).filterNot { it.id == recordId }
            dao.upsertSetting(
                AppSettingEntity(
                    "promoAprCliffRecordsJson",
                    com.geist.homekey.domain.FlagshipV55Engine.serializePromoCliffRecords(list),
                )
            )
            markDirtyAndSync()
        }
    }

    fun addAnnualFeeCardAudit(
        cardName: String,
        linkedAccountId: String,
        annualFeeDollars: Double,
        rewardsRatePercent: Double,
        creditsUsedDollars: Double,
    ) {
        if (cardName.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val list = com.geist.homekey.domain.FlagshipV55Engine.parseAnnualFeeAudits(
                dao.getSettingValue("annualFeeCardAuditsJson")
            ).toMutableList()
            list.add(
                com.geist.homekey.domain.AnnualFeeCardAuditInput(
                    id = "af_${System.currentTimeMillis()}",
                    cardName = cardName.trim(),
                    linkedAccountId = linkedAccountId.trim(),
                    annualFeeDollars = annualFeeDollars.coerceAtLeast(0.0),
                    avgRewardsRatePercent = rewardsRatePercent.coerceIn(0.1, 15.0),
                    annualCreditsActuallyUsedDollars = creditsUsedDollars.coerceAtLeast(0.0),
                )
            )
            dao.upsertSetting(
                AppSettingEntity(
                    "annualFeeCardAuditsJson",
                    com.geist.homekey.domain.FlagshipV55Engine.serializeAnnualFeeAudits(list),
                )
            )
            markDirtyAndSync()
            postBanner("Graded annual-fee card ROI for ${cardName.trim()}.")
        }
    }

    fun deleteAnnualFeeCardAudit(auditId: String) {
        if (auditId.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val list = com.geist.homekey.domain.FlagshipV55Engine.parseAnnualFeeAudits(
                dao.getSettingValue("annualFeeCardAuditsJson")
            ).filterNot { it.id == auditId }
            dao.upsertSetting(
                AppSettingEntity(
                    "annualFeeCardAuditsJson",
                    com.geist.homekey.domain.FlagshipV55Engine.serializeAnnualFeeAudits(list),
                )
            )
            markDirtyAndSync()
        }
    }

    // ========================================================================
    // SEASON 2 · WAVE 3 (v5.6.0) — RECEIPT OCR VAULT, SHARED IOUs, BALANCE
    // DISCREPANCY PINPOINTER, 48H FREE-TRIAL ALARM & BATCH CHECKBOOK EDITOR
    // ========================================================================

    private suspend fun indexReceiptPhotoPathOfflineInternal(
        txId: String,
        storedPathOrUri: String,
    ): Boolean {
        val viewableUri = com.geist.homekey.util.MlKitDocumentScanner.resolveViewableUri(
            getApplication(),
            storedPathOrUri,
        ) ?: return false
        val text = com.geist.homekey.util.MlKitDocumentScanner.recognizeTextFromUri(
            getApplication(),
            viewableUri,
        ).getOrNull()?.trim().orEmpty()
        if (text.isBlank()) return false
        var updated = com.geist.homekey.domain.FlagshipV56Engine.upsertReceiptOcrIndexJson(
            dao.getSettingValue("receiptOcrIndexJson"),
            txId,
            text,
        )
        updated = com.geist.homekey.domain.FlagshipV56Engine.upsertReceiptOcrIndexJson(
            updated,
            storedPathOrUri,
            text,
        )
        dao.upsertSetting(AppSettingEntity("receiptOcrIndexJson", updated))
        return true
    }

    fun indexAllUnindexedReceiptsOffline() {
        viewModelScope.launch(Dispatchers.IO) {
            val existingIndex = com.geist.homekey.domain.FlagshipV56Engine.parseReceiptOcrIndex(
                dao.getSettingValue("receiptOcrIndexJson")
            )
            val candidates = dao.getAllTransactions().filter { tx ->
                tx.receiptUri.isNotBlank() &&
                    !tx.accountId.endsWith("_sample") &&
                    existingIndex[tx.id].isNullOrBlank() &&
                    existingIndex[tx.receiptUri].isNullOrBlank()
            }
            if (candidates.isEmpty()) {
                postBanner("All attached Checkbook receipt photos are already OCR-indexed offline!")
                return@launch
            }
            var indexedCount = 0
            candidates.forEach { tx ->
                if (indexReceiptPhotoPathOfflineInternal(tx.id, tx.receiptUri)) {
                    indexedCount++
                }
            }
            markDirtyAndSync()
            postBanner("Indexed $indexedCount/${candidates.size} attached receipt photo(s) into your offline OCR search vault!")
        }
    }

    fun setReceiptOcrSearchQuery(query: String) {
        saveSetting("receiptOcrSearchQuery", query)
    }

    fun saveManualReceiptOcrTags(transactionId: String, lineItemTags: String) {
        if (transactionId.isBlank() || lineItemTags.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val updated = com.geist.homekey.domain.FlagshipV56Engine.upsertReceiptOcrIndexJson(
                dao.getSettingValue("receiptOcrIndexJson"),
                transactionId,
                lineItemTags,
            )
            dao.upsertSetting(AppSettingEntity("receiptOcrIndexJson", updated))
            markDirtyAndSync()
            postBanner("Saved offline searchable receipt tags for Checkbook search!")
        }
    }

    fun addSharedIouRecord(
        friendName: String,
        title: String,
        totalBillDollars: Double,
        friendOwesDollars: Double,
        dateIso: String = LocalDate.now().toString(),
        categoryId: String = "cat_dining",
        expenseTxId: String = "",
    ) {
        if (friendName.isBlank() || friendOwesDollars <= 0.0) return
        viewModelScope.launch(Dispatchers.IO) {
            val list = com.geist.homekey.domain.FlagshipV56Engine.parseSharedIouRecords(
                dao.getSettingValue("sharedIouRecordsJson")
            ).toMutableList()
            val cleanDate = runCatching { LocalDate.parse(dateIso.trim()).toString() }
                .getOrElse { LocalDate.now().toString() }
            list.add(
                com.geist.homekey.domain.SharedIouRecord(
                    id = "iou_${System.currentTimeMillis()}",
                    expenseTxId = expenseTxId,
                    friendName = friendName.trim(),
                    title = title.trim().ifBlank { "Shared Tab" },
                    dateIso = cleanDate,
                    totalBillDollars = maxOf(totalBillDollars, friendOwesDollars),
                    friendOwesDollars = friendOwesDollars,
                    categoryId = categoryId.ifBlank { "cat_dining" },
                    isSettled = false,
                )
            )
            dao.upsertSetting(
                AppSettingEntity(
                    "sharedIouRecordsJson",
                    com.geist.homekey.domain.FlagshipV56Engine.serializeSharedIouRecords(list),
                )
            )
            markDirtyAndSync()
            postBanner(
                "Logged IOU: ${friendName.trim()} owes ${com.geist.homekey.ui.theme.MoneyFormat.dollarsAndCents(friendOwesDollars)} (excluded from personal Fun spend!)."
            )
        }
    }

    fun settleSharedIouRecord(iouId: String, matchedIncomeTxId: String = "") {
        if (iouId.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val todayIso = LocalDate.now().toString()
            val list = com.geist.homekey.domain.FlagshipV56Engine.parseSharedIouRecords(
                dao.getSettingValue("sharedIouRecordsJson")
            ).map { rec ->
                if (rec.id == iouId) {
                    rec.copy(
                        isSettled = true,
                        settledByIncomeTxId = matchedIncomeTxId,
                        settledDateIso = todayIso,
                    )
                } else rec
            }
            dao.upsertSetting(
                AppSettingEntity(
                    "sharedIouRecordsJson",
                    com.geist.homekey.domain.FlagshipV56Engine.serializeSharedIouRecords(list),
                )
            )
            markDirtyAndSync()
            postBanner("Marked shared IOU reimbursed & settled!")
        }
    }

    fun deleteSharedIouRecord(iouId: String) {
        if (iouId.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val list = com.geist.homekey.domain.FlagshipV56Engine.parseSharedIouRecords(
                dao.getSettingValue("sharedIouRecordsJson")
            ).filterNot { it.id == iouId }
            dao.upsertSetting(
                AppSettingEntity(
                    "sharedIouRecordsJson",
                    com.geist.homekey.domain.FlagshipV56Engine.serializeSharedIouRecords(list),
                )
            )
            markDirtyAndSync()
        }
    }

    fun setDiscrepancyBankBalanceOverride(rawInput: String) {
        val clean = rawInput.trim()
        if (clean.isEmpty()) {
            saveSetting("discrepancyBankBalanceOverride", "")
            return
        }
        val parsed = clean.replace("$", "").replace(",", "").toDoubleOrNull()
        if (parsed != null) {
            saveSetting("discrepancyBankBalanceOverride", String.format(Locale.US, "%.2f", parsed))
        }
    }

    fun markDiscrepancyTransactionCleared(transactionId: String) {
        if (transactionId.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val target = dao.getAllTransactions().firstOrNull { it.id == transactionId } ?: return@launch
            dao.upsertTransaction(
                target.copy(
                    isCleared = true,
                    pendingCloudSync = true,
                    updatedAt = System.currentTimeMillis(),
                )
            )
            HomeKeyWidgetProvider.refreshAllWidgets(getApplication())
            markDirtyAndSync()
            postBanner("Marked '${target.title}' cleared in Checkbook!")
        }
    }

    fun removeDuplicateManualDiscrepancyEntry(manualTxId: String) {
        if (manualTxId.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val target = dao.getAllTransactions().firstOrNull { it.id == manualTxId } ?: return@launch
            captureAutoSnapshotInternal("Before Removing Duplicate Manual Entry (${target.title})")
            dao.deleteTransaction(manualTxId)
            HomeKeyWidgetProvider.refreshAllWidgets(getApplication())
            markDirtyAndSync()
            postBanner("Removed duplicate manual entry '${target.title}' (${com.geist.homekey.ui.theme.MoneyFormat.dollarsAndCents(target.amount)}).")
        }
    }

    fun addFreeTrialCancelAlarm(
        serviceName: String,
        firstChargeDateIso: String,
        postTrialAmountDollars: Double,
        billingCadence: String = "MONTHLY",
        cancelNote: String = "",
    ) {
        if (serviceName.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val list = com.geist.homekey.domain.FlagshipV56Engine.parseFreeTrialAlarms(
                dao.getSettingValue("freeTrialAlarmsJson")
            ).toMutableList()
            val cleanDate = runCatching { LocalDate.parse(firstChargeDateIso.trim()).toString() }
                .getOrElse { LocalDate.now().plusDays(7).toString() }
            list.add(
                com.geist.homekey.domain.FreeTrialCancelAlarmRecord(
                    id = "trial_${System.currentTimeMillis()}",
                    serviceName = serviceName.trim(),
                    firstChargeDateIso = cleanDate,
                    postTrialAmountDollars = postTrialAmountDollars.coerceAtLeast(0.0),
                    billingCadence = if (billingCadence.equals("ANNUAL", ignoreCase = true)) "ANNUAL" else "MONTHLY",
                    cancelNote = cancelNote.trim(),
                    isCanceled = false,
                )
            )
            dao.upsertSetting(
                AppSettingEntity(
                    "freeTrialAlarmsJson",
                    com.geist.homekey.domain.FlagshipV56Engine.serializeFreeTrialAlarms(list),
                )
            )
            markDirtyAndSync()
            com.geist.homekey.autopilot.SetAsideReminderScheduler.evaluateAndNotifySmartGuardrails(getApplication())
            postBanner("Armed 48h cancel lock-screen alarm for ${serviceName.trim()} (first draft $cleanDate)!")
        }
    }

    fun toggleFreeTrialCanceled(alarmId: String) {
        if (alarmId.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val list = com.geist.homekey.domain.FlagshipV56Engine.parseFreeTrialAlarms(
                dao.getSettingValue("freeTrialAlarmsJson")
            ).map { rec ->
                if (rec.id == alarmId) rec.copy(isCanceled = !rec.isCanceled) else rec
            }
            dao.upsertSetting(
                AppSettingEntity(
                    "freeTrialAlarmsJson",
                    com.geist.homekey.domain.FlagshipV56Engine.serializeFreeTrialAlarms(list),
                )
            )
            markDirtyAndSync()
        }
    }

    fun deleteFreeTrialCancelAlarm(alarmId: String) {
        if (alarmId.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val list = com.geist.homekey.domain.FlagshipV56Engine.parseFreeTrialAlarms(
                dao.getSettingValue("freeTrialAlarmsJson")
            ).filterNot { it.id == alarmId }
            dao.upsertSetting(
                AppSettingEntity(
                    "freeTrialAlarmsJson",
                    com.geist.homekey.domain.FlagshipV56Engine.serializeFreeTrialAlarms(list),
                )
            )
            markDirtyAndSync()
        }
    }

    fun batchSetTransactionsCleared(transactionIds: Set<String>, isCleared: Boolean) {
        if (transactionIds.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            captureAutoSnapshotInternal("Before Batch Checkbook Clear (${transactionIds.size} rows)")
            val now = System.currentTimeMillis()
            val updated = dao.getAllTransactions()
                .filter { it.id in transactionIds }
                .map { tx ->
                    tx.copy(
                        isCleared = isCleared,
                        pendingCloudSync = true,
                        updatedAt = now,
                    )
                }
            if (updated.isNotEmpty()) {
                dao.upsertTransactions(updated)
                HomeKeyWidgetProvider.refreshAllWidgets(getApplication())
                markDirtyAndSync()
                postBanner(
                    "Batch marked ${updated.size} Checkbook row(s) ${if (isCleared) "Cleared ✓" else "Pending"}!"
                )
            }
        }
    }

    fun batchRecategorizeTransactions(transactionIds: Set<String>, newCategoryId: String) {
        if (transactionIds.isEmpty() || newCategoryId.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            captureAutoSnapshotInternal("Before Batch Recategorize (${transactionIds.size} rows)")
            val now = System.currentTimeMillis()
            val catName = dao.getAllCategories().firstOrNull { it.id == newCategoryId }?.name ?: newCategoryId
            val updated = dao.getAllTransactions()
                .filter { it.id in transactionIds && it.type == "EXPENSE" }
                .map { tx ->
                    tx.copy(
                        categoryId = newCategoryId,
                        pendingCloudSync = true,
                        updatedAt = now,
                    )
                }
            if (updated.isNotEmpty()) {
                dao.upsertTransactions(updated)
                HomeKeyWidgetProvider.refreshAllWidgets(getApplication())
                markDirtyAndSync()
                postBanner("Batch recategorized ${updated.size} expense row(s) to '$catName'!")
            } else {
                postBanner("Select at least 1 Expense row to recategorize.")
            }
        }
    }

    // ========================================================================
    // SEASON 2 · WAVE 4 (v5.7.0) — PA HOUSE-HUNT EDGE, MUNICIPAL U&O,
    // ESCALATION OFFER SIMULATOR, SOLAR EVALUATOR & ROOM-TAGGED TOUR ORGANIZER
    // ========================================================================

    fun updatePaPropertyRiskConfig(cfg: com.geist.homekey.domain.PaPropertyRiskConfig) {
        saveSetting(
            "paPropertyRiskConfigJson",
            com.geist.homekey.domain.FlagshipV57Engine.serializePaPropertyRiskConfig(cfg),
        )
    }

    fun togglePaUoFlaggedItem(itemKey: String) {
        if (itemKey.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val current = (dao.getSettingValue("paUoFlaggedItemsCsv") ?: "")
                .split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toMutableSet()
            if (!current.add(itemKey)) {
                current.remove(itemKey)
            }
            dao.upsertSetting(AppSettingEntity("paUoFlaggedItemsCsv", current.joinToString(",")))
            markDirtyAndSync()
        }
    }

    fun updateEscalationOfferConfig(cfg: com.geist.homekey.domain.EscalationOfferConfig) {
        saveSetting(
            "escalationOfferConfigJson",
            com.geist.homekey.domain.FlagshipV57Engine.serializeEscalationOfferConfig(cfg),
        )
        postBanner("Updated PA Escalation-Clause & Seller-Assist net-proceeds simulation!")
    }

    fun updatePaSolarConfig(cfg: com.geist.homekey.domain.PaSolarListingConfig) {
        saveSetting(
            "paSolarEvaluatorConfigJson",
            com.geist.homekey.domain.FlagshipV57Engine.serializePaSolarConfig(cfg),
        )
    }

    fun addRoomTaggedTourNote(
        propertyId: String,
        propertyLabel: String,
        roomTag: String,
        noteText: String,
        photoUri: String = "",
        isRedFlag: Boolean = false,
    ) {
        if (noteText.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val list = com.geist.homekey.domain.FlagshipV57Engine.parseRoomTaggedTourNotes(
                dao.getSettingValue("roomTaggedTourNotesJson")
            ).toMutableList()
            list.add(
                com.geist.homekey.domain.RoomTaggedTourNote(
                    id = "room_${System.currentTimeMillis()}",
                    propertyId = propertyId.trim(),
                    propertyLabel = propertyLabel.trim().ifBlank { "Open House Tour" },
                    roomTag = roomTag.trim().ifBlank { "LIVING_LAYOUT" },
                    noteText = noteText.trim(),
                    photoUri = photoUri.trim(),
                    isRedFlag = isRedFlag,
                    createdDateIso = LocalDate.now().toString(),
                )
            )
            dao.upsertSetting(
                AppSettingEntity(
                    "roomTaggedTourNotesJson",
                    com.geist.homekey.domain.FlagshipV57Engine.serializeRoomTaggedTourNotes(list),
                )
            )
            markDirtyAndSync()
            postBanner("Saved room-tagged open-house note for '${propertyLabel.trim().ifBlank { "Tour" }}'!")
        }
    }

    fun deleteRoomTaggedTourNote(noteId: String) {
        if (noteId.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val list = com.geist.homekey.domain.FlagshipV57Engine.parseRoomTaggedTourNotes(
                dao.getSettingValue("roomTaggedTourNotesJson")
            ).filterNot { it.id == noteId }
            dao.upsertSetting(
                AppSettingEntity(
                    "roomTaggedTourNotesJson",
                    com.geist.homekey.domain.FlagshipV57Engine.serializeRoomTaggedTourNotes(list),
                )
            )
            markDirtyAndSync()
        }
    }

    // ========================================================================
    // SMART CHECKBOOK-DRIVEN BUDGET BUILDER (v5.7.1)
    // Builds and applies personalized envelope limits, house/savings target,
    // and detected recurring bills strictly from real previous Checkbook history.
    // ========================================================================

    fun setSmartCheckbookBudgetMode(modeKey: String, applyImmediately: Boolean = true) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertSetting(AppSettingEntity("smartCheckbookBudgetMode", modeKey))
            if (applyImmediately) {
                applySmartCheckbookBudgetInternal(
                    overrideModeKey = modeKey,
                    importDetectedBills = false,
                    silentBanner = false,
                )
            } else {
                markDirtyAndSync()
            }
        }
    }

    fun setAutoSyncCheckbookBudgetMonthly(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertSetting(AppSettingEntity("autoSyncCheckbookBudgetMonthly", enabled.toString()))
            markDirtyAndSync()
        }
    }

    fun applySmartCheckbookBudget(importDetectedBills: Boolean = true) {
        viewModelScope.launch(Dispatchers.IO) {
            applySmartCheckbookBudgetInternal(
                overrideModeKey = null,
                importDetectedBills = importDetectedBills,
                silentBanner = false,
            )
        }
    }

    private suspend fun maybeAutoBuildSmartCheckbookBudgetInternal() {
        val currentYm = YearMonth.now().toString()
        val autoBuiltOnce = dao.getSettingValue("autoBuiltSmartCheckbookBudgetV571") == "true"
        val autoSyncMonthly = dao.getSettingValue("autoSyncCheckbookBudgetMonthly") != "false"
        val lastSyncedYm = dao.getSettingValue("lastAutoSyncedCheckbookBudgetMonth").orEmpty()

        val categories = dao.getAllCategories()
        val diamondOnly = dao.getSettingValue("diamondOnlyMode") != "false"
        val allAccounts = dao.getAllFinancialAccounts()
        val eligibleAccounts = HomeBuyerPowerTools.evaluateDiamondScope(allAccounts, diamondOnly).eligibleAccounts
        val eligibleTxs = HomeBuyerPowerTools.filterEligibleTransactions(
            transactions = dao.getAllTransactions(),
            allAccounts = allAccounts,
            diamondOnlyMode = diamondOnly,
        )
        val bills = dao.getAllRecurringBills()
        val goal = dao.getHouseGoal() ?: SeedData.zeroSlateHouseGoal()
        val detectedBills = com.geist.homekey.domain.HomeKeyPowerPlusEngine.detectRecurringBillsFromTransactions(
            transactions = eligibleTxs,
            existingBills = bills,
        )
        val mode = dao.getSettingValue("smartCheckbookBudgetMode") ?: "SMART_BALANCED"
        val iousJson = dao.getSettingValue("sharedIouRecordsJson")

        val rep = com.geist.homekey.domain.SmartCheckbookBudgetEngine.evaluateSmartCheckbookBudget(
            allEligibleTransactions = eligibleTxs,
            categories = categories,
            eligibleAccounts = eligibleAccounts,
            recurringBills = bills,
            detectedRecurringBills = detectedBills,
            goal = goal,
            selectedMonthKey = currentYm,
            modeKeyRaw = mode,
            rawSharedIousJson = iousJson,
        )

        if (!rep.hasRealCheckbookHistory) return

        val shouldAutoApplyFirstTime = !autoBuiltOnce && rep.looksLikeUntouchedSeedDefaults
        val shouldMonthlyAutoRefresh = autoBuiltOnce && autoSyncMonthly && lastSyncedYm != currentYm && !rep.isAlreadyAppliedToEnvelopes

        if (shouldAutoApplyFirstTime || shouldMonthlyAutoRefresh) {
            applySmartCheckbookBudgetInternal(
                overrideModeKey = mode,
                importDetectedBills = shouldAutoApplyFirstTime,
                silentBanner = false,
            )
            dao.upsertSetting(AppSettingEntity("autoBuiltSmartCheckbookBudgetV571", "true"))
            dao.upsertSetting(AppSettingEntity("lastAutoSyncedCheckbookBudgetMonth", currentYm))
        }
    }

    private suspend fun applySmartCheckbookBudgetInternal(
        overrideModeKey: String?,
        importDetectedBills: Boolean,
        silentBanner: Boolean,
    ) {
        val currentYm = _session.value.selectedMonthKey.ifBlank { YearMonth.now().toString() }
        val categories = dao.getAllCategories()
        val diamondOnly = dao.getSettingValue("diamondOnlyMode") != "false"
        val allAccounts = dao.getAllFinancialAccounts()
        val eligibleAccounts = HomeBuyerPowerTools.evaluateDiamondScope(allAccounts, diamondOnly).eligibleAccounts
        val eligibleTxs = HomeBuyerPowerTools.filterEligibleTransactions(
            transactions = dao.getAllTransactions(),
            allAccounts = allAccounts,
            diamondOnlyMode = diamondOnly,
        )
        val bills = dao.getAllRecurringBills()
        val goal = dao.getHouseGoal() ?: SeedData.zeroSlateHouseGoal()
        val detectedBills = com.geist.homekey.domain.HomeKeyPowerPlusEngine.detectRecurringBillsFromTransactions(
            transactions = eligibleTxs,
            existingBills = bills,
        )
        val mode = overrideModeKey ?: dao.getSettingValue("smartCheckbookBudgetMode") ?: "SMART_BALANCED"
        val iousJson = dao.getSettingValue("sharedIouRecordsJson")

        val rep = com.geist.homekey.domain.SmartCheckbookBudgetEngine.evaluateSmartCheckbookBudget(
            allEligibleTransactions = eligibleTxs,
            categories = categories,
            eligibleAccounts = eligibleAccounts,
            recurringBills = bills,
            detectedRecurringBills = detectedBills,
            goal = goal,
            selectedMonthKey = currentYm,
            modeKeyRaw = mode,
            rawSharedIousJson = iousJson,
        )

        if (!rep.hasRealCheckbookHistory) {
            if (!silentBanner) {
                postBanner("Sync or import your Checkbook transactions first so HomeKey can build your budget from real spending!")
            }
            return
        }

        captureAutoSnapshotInternal("Before Applying Smart Checkbook Budget")
        val now = System.currentTimeMillis()
        val recById = rep.categoryRows.associate { it.categoryId to it.smartRecommendedLimitDollars }
        val updatedCats = categories.map { cat ->
            val newLimit = recById[cat.id]
            if (newLimit != null) {
                cat.copy(monthlyLimit = newLimit.coerceAtLeast(0.0), updatedAt = now)
            } else {
                cat
            }
        }
        dao.upsertCategories(updatedCats)

        // Purge any leftover sample recurring bills & optionally import high-confidence Checkbook recurring bills
        dao.deleteSampleRecurringBills()
        if (importDetectedBills && detectedBills.isNotEmpty()) {
            val existingTitlesLower = dao.getAllRecurringBills().map { it.title.trim().lowercase() }.toSet()
            val newBills = detectedBills
                .filter { it.monthsSeen >= 2 || it.occurrences >= 2 }
                .filter { it.displayTitle.trim().lowercase() !in existingTitlesLower }
                .map { cand ->
                    RecurringBillEntity(
                        id = "bill_chk_${cand.merchantKey.lowercase().replace(Regex("[^a-z0-9]"), "_").take(18)}",
                        title = cand.displayTitle,
                        categoryId = cand.categoryId,
                        amount = cand.averageAmount,
                        dueDayOfMonth = cand.estimatedDueDay.coerceIn(1, 28),
                        autoPay = true,
                        lastPaidMonthKey = "",
                        updatedAt = now,
                    )
                }
            if (newBills.isNotEmpty()) {
                dao.upsertRecurringBills(newBills)
            }
        }

        // Update HouseGoalEntity monthlyNetTakeHome (if unset/0) & plannedMonthlyContribution to match real Checkbook plan
        var updatedGoal = goal
        var goalChanged = false
        if (rep.verifiedCheckbookMonthlyIncomeDollars > 0.0 && updatedGoal.monthlyNetTakeHome <= 0.0) {
            updatedGoal = updatedGoal.copy(monthlyNetTakeHome = rep.verifiedCheckbookMonthlyIncomeDollars)
            goalChanged = true
        }
        if (rep.recommendedMonthlyHouseAndSavingsDollars > 0.0) {
            updatedGoal = updatedGoal.copy(plannedMonthlyContribution = rep.recommendedMonthlyHouseAndSavingsDollars)
            goalChanged = true
        }
        if (goalChanged) {
            dao.upsertHouseGoal(updatedGoal.copy(updatedAt = now))
        }

        dao.upsertSetting(AppSettingEntity("autoBuiltSmartCheckbookBudgetV571", "true"))
        dao.upsertSetting(AppSettingEntity("lastAutoSyncedCheckbookBudgetMonth", YearMonth.now().toString()))
        markDirtyAndSync()

        if (!silentBanner) {
            postBanner(
                "Smart Checkbook Budget Active! Needs ${com.geist.homekey.ui.theme.MoneyFormat.wholeDollars(rep.smartMonthlyNeedsDollars)}/mo · " +
                    "Fun ${com.geist.homekey.ui.theme.MoneyFormat.wholeDollars(rep.smartMonthlyWantsDollars)}/mo · " +
                    "Save/Debt ${com.geist.homekey.ui.theme.MoneyFormat.wholeDollars(rep.totalMonthlyWealthBuildDollars)}/mo."
            )
        }
    }

    // ========================================================================
    // SEASON 2 · WAVE 5 (v6.0.0 MAJOR UPGRADE #1)
    // WEALTH & FREEDOM MODE + MULTI-GOAL WATERFALL ENGINE ACTIONS
    // ========================================================================

    fun setWealthModeTabVisible(visible: Boolean) {
        if (!visible && uiState.value.activeWorkspaceMode == WorkspaceMode.WEALTH) {
            setWorkspaceMode(WorkspaceMode.DAILY_MONEY)
        }
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertSetting(AppSettingEntity("wealthModeTabVisible", visible.toString()))
            markDirtyAndSync()
        }
    }

    fun setWealthWaterfallMode(modeKey: String) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertSetting(AppSettingEntity("wealthWaterfallMode", modeKey))
            markDirtyAndSync()
        }
    }

    fun addCustomWaterfallGoal(title: String, targetDollars: Double, savedDollars: Double = 0.0) {
        if (title.isBlank() || targetDollars <= 0.0) return
        viewModelScope.launch(Dispatchers.IO) {
            val list = com.geist.homekey.domain.FlagshipV60Engine.parseCustomWaterfallGoals(
                dao.getSettingValue("customWaterfallGoalsJson")
            ).toMutableList()
            list.add(
                com.geist.homekey.domain.CustomWaterfallGoal(
                    id = "wf_${System.currentTimeMillis()}",
                    title = title.trim(),
                    targetDollars = targetDollars,
                    savedDollars = savedDollars.coerceAtLeast(0.0),
                )
            )
            dao.upsertSetting(
                AppSettingEntity(
                    "customWaterfallGoalsJson",
                    com.geist.homekey.domain.FlagshipV60Engine.serializeCustomWaterfallGoals(list),
                )
            )
            markDirtyAndSync()
            postBanner("Added '${title.trim()}' to your Multi-Goal Savings Waterfall!")
        }
    }

    fun deleteCustomWaterfallGoal(goalId: String) {
        if (goalId.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val list = com.geist.homekey.domain.FlagshipV60Engine.parseCustomWaterfallGoals(
                dao.getSettingValue("customWaterfallGoalsJson")
            ).filterNot { it.id == goalId }
            dao.upsertSetting(
                AppSettingEntity(
                    "customWaterfallGoalsJson",
                    com.geist.homekey.domain.FlagshipV60Engine.serializeCustomWaterfallGoals(list),
                )
            )
            markDirtyAndSync()
        }
    }

    fun updatePreTaxOptimizerConfig(cfg: com.geist.homekey.domain.PreTaxOptimizerConfig) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertSetting(
                AppSettingEntity(
                    "preTaxOptimizerConfigJson",
                    com.geist.homekey.domain.FlagshipV60Engine.serializePreTaxOptimizerConfig(cfg),
                )
            )
            markDirtyAndSync()
            postBanner("Updated 401(k) Match & PA Sec. 125 HSA Tax-Shield analysis!")
        }
    }

    fun updateVehicleSinkingConfig(cfg: com.geist.homekey.domain.VehicleSinkingFundConfig) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertSetting(
                AppSettingEntity(
                    "vehicleSinkingFundConfigJson",
                    com.geist.homekey.domain.FlagshipV60Engine.serializeVehicleSinkingConfig(cfg),
                )
            )
            markDirtyAndSync()
            postBanner("Updated Debt-Free Next-Vehicle Sinking-Fund plan!")
        }
    }

    fun addIsolatedWealthAsset(
        name: String,
        assetCategory: String,
        balanceDollars: Double,
        annualYieldPercent: Double = 0.0,
    ) {
        if (name.isBlank() || balanceDollars <= 0.0) return
        viewModelScope.launch(Dispatchers.IO) {
            val list = com.geist.homekey.domain.FlagshipV60Engine.parseIsolatedWealthAssets(
                dao.getSettingValue("isolatedWealthAssetsJson")
            ).toMutableList()
            list.add(
                com.geist.homekey.domain.IsolatedWealthAsset(
                    id = "iso_${System.currentTimeMillis()}",
                    name = name.trim(),
                    assetCategory = assetCategory.trim().ifBlank { "RETIREMENT_401K_IRA" },
                    balanceDollars = balanceDollars,
                    annualYieldOrDividendPercent = annualYieldPercent.coerceIn(0.0, 25.0),
                )
            )
            dao.upsertSetting(
                AppSettingEntity(
                    "isolatedWealthAssetsJson",
                    com.geist.homekey.domain.FlagshipV60Engine.serializeIsolatedWealthAssets(list),
                )
            )
            markDirtyAndSync()
            postBanner("Logged '${name.trim()}' in Isolated Net Worth (kept strictly out of spendable budget)!")
        }
    }

    fun deleteIsolatedWealthAsset(assetId: String) {
        if (assetId.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val list = com.geist.homekey.domain.FlagshipV60Engine.parseIsolatedWealthAssets(
                dao.getSettingValue("isolatedWealthAssetsJson")
            ).filterNot { it.id == assetId }
            dao.upsertSetting(
                AppSettingEntity(
                    "isolatedWealthAssetsJson",
                    com.geist.homekey.domain.FlagshipV60Engine.serializeIsolatedWealthAssets(list),
                )
            )
            markDirtyAndSync()
        }
    }

    fun setTimelineExtraMortgagePrincipal(extraMonthlyDollars: Double) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertSetting(
                AppSettingEntity(
                    "timelineExtraMortgagePrincipalDollars",
                    extraMonthlyDollars.coerceAtLeast(0.0).toString(),
                )
            )
            markDirtyAndSync()
        }
    }

    // ========================================================================
    // WAVE 6 (v6.1.0): EVERYDAY INFLATION DEFENSE ACTIONS
    // ========================================================================

    fun logManualGroceryStaplePrice(
        stapleName: String,
        storeName: String,
        unitPriceDollars: Double,
    ) {
        if (stapleName.isBlank() || storeName.isBlank() || unitPriceDollars <= 0.0) return
        viewModelScope.launch(Dispatchers.IO) {
            val list = com.geist.homekey.domain.FlagshipV61Engine.parseManualStapleLogs(
                dao.getSettingValue("groceryStapleLogJson")
            ).toMutableList()
            list.add(
                com.geist.homekey.domain.GroceryStapleObservation(
                    id = "staple_${System.currentTimeMillis()}",
                    stapleName = stapleName.trim(),
                    storeName = storeName.trim(),
                    unitPriceDollars = unitPriceDollars,
                    dateIso = LocalDate.now().toString(),
                    sourceLabel = "MANUAL",
                )
            )
            dao.upsertSetting(
                AppSettingEntity(
                    "groceryStapleLogJson",
                    com.geist.homekey.domain.FlagshipV61Engine.serializeManualStapleLogs(list),
                )
            )
            markDirtyAndSync()
            postBanner("Logged ${stapleName.trim()} @ ${storeName.trim()} (${com.geist.homekey.ui.theme.MoneyFormat.dollarsAndCents(unitPriceDollars)})!")
        }
    }

    fun setCookMoreNightsPerWeek(mealsPerWeek: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertSetting(
                AppSettingEntity(
                    "cookMealsShiftedPerWeek",
                    mealsPerWeek.coerceIn(1, 3).toString(),
                )
            )
            markDirtyAndSync()
        }
    }

    fun updatePayRaiseLockConfig(
        lockPercent: Int,
        previewPerPaycheckDollars: Double? = null,
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertSetting(
                AppSettingEntity(
                    "raiseLockToWealthPct",
                    lockPercent.coerceIn(50, 100).toString(),
                )
            )
            if (previewPerPaycheckDollars != null) {
                dao.upsertSetting(
                    AppSettingEntity(
                        "raisePreviewPerPaycheckDollars",
                        previewPerPaycheckDollars.coerceAtLeast(0.0).toString(),
                    )
                )
            }
            markDirtyAndSync()
            postBanner("Updated Zero Lifestyle Creep raise lock (${lockPercent.coerceIn(50, 100)}% → Savings/Debt-Kill)!")
        }
    }

    // ========================================================================
    // WAVE 7 (v6.2.0): PA HOMEOWNER SEASONAL OPS, 25C ENERGY & CONTRACTOR SHIELD
    // ========================================================================

    fun togglePaSeasonalMaintTask(taskKey: String) {
        if (taskKey.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val updated = com.geist.homekey.domain.FlagshipV62Engine.toggleSeasonalMaintCsv(
                existingCsv = dao.getSettingValue("paSeasonalMaintDoneCsv"),
                taskKey = taskKey,
            )
            dao.upsertSetting(AppSettingEntity("paSeasonalMaintDoneCsv", updated))
            markDirtyAndSync()
        }
    }

    fun addPaContractorBid(
        contractorName: String,
        projectScope: String,
        totalBidDollars: Double,
        upfrontDepositDollars: Double,
        paHicNumber: String,
        hasCoi: Boolean,
        hasLienWaiver: Boolean,
    ) {
        if (contractorName.isBlank() || totalBidDollars <= 0.0) return
        viewModelScope.launch(Dispatchers.IO) {
            val list = com.geist.homekey.domain.FlagshipV62Engine.parseContractorBids(
                dao.getSettingValue("paContractorBidsJson")
            ).toMutableList()
            list.add(
                com.geist.homekey.domain.ContractorBidQuote(
                    id = "bid_${System.currentTimeMillis()}",
                    contractorName = contractorName.trim(),
                    projectScope = projectScope.trim().ifBlank { "Home Improvement" },
                    totalBidDollars = totalBidDollars,
                    upfrontDepositDollars = upfrontDepositDollars.coerceAtLeast(0.0),
                    paHicRegistrationNumber = paHicNumber.trim(),
                    hasVerifiedCoiInsurance = hasCoi,
                    includesFinalLienWaiver = hasLienWaiver,
                )
            )
            dao.upsertSetting(
                AppSettingEntity(
                    "paContractorBidsJson",
                    com.geist.homekey.domain.FlagshipV62Engine.serializeContractorBids(list),
                )
            )
            markDirtyAndSync()
            val depPct = (upfrontDepositDollars / totalBidDollars) * 100.0
            if (depPct > 33.4) {
                postBanner("⚠ PA HICPA Guardrail: ${contractorName.trim()} asks ${depPct.toInt()}% upfront (>33.3% PA 1/3 cap)!")
            } else {
                postBanner("Added ${contractorName.trim()} quote (${com.geist.homekey.ui.theme.MoneyFormat.wholeDollars(totalBidDollars)}) to 3-Bid Comparator!")
            }
        }
    }

    fun deletePaContractorBid(bidId: String) {
        if (bidId.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val list = com.geist.homekey.domain.FlagshipV62Engine.parseContractorBids(
                dao.getSettingValue("paContractorBidsJson")
            ).filterNot { it.id == bidId }
            dao.upsertSetting(
                AppSettingEntity(
                    "paContractorBidsJson",
                    com.geist.homekey.domain.FlagshipV62Engine.serializeContractorBids(list),
                )
            )
            markDirtyAndSync()
        }
    }

    fun updatePaEnergy25cConfig(cfg: com.geist.homekey.domain.PaEnergy25cConfig) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertSetting(
                AppSettingEntity(
                    "paEnergy25cConfigJson",
                    com.geist.homekey.domain.FlagshipV62Engine.serializeEnergy25cConfig(cfg),
                )
            )
            markDirtyAndSync()
            postBanner("Updated Federal 25C (30%) + ${cfg.paUtilityProviderKey} Act 129 rebate calculation!")
        }
    }

    fun addHomeInventoryVaultItem(
        roomTag: String,
        itemName: String,
        brandModel: String,
        serialNumber: String,
        replacementValueDollars: Double,
        localPhotoPath: String,
    ) {
        if (itemName.isBlank() || replacementValueDollars <= 0.0) return
        viewModelScope.launch(Dispatchers.IO) {
            val list = com.geist.homekey.domain.FlagshipV62Engine.parseHomeInventoryItems(
                dao.getSettingValue("homeInventoryVaultJson")
            ).toMutableList()
            list.add(
                com.geist.homekey.domain.HomeInventoryVaultItem(
                    id = "inv_${System.currentTimeMillis()}",
                    roomTag = roomTag.trim(),
                    itemName = itemName.trim(),
                    brandModel = brandModel.trim(),
                    serialNumber = serialNumber.trim(),
                    replacementValueDollars = replacementValueDollars,
                    purchaseYear = LocalDate.now().year,
                    localPhotoPath = localPhotoPath.trim(),
                )
            )
            dao.upsertSetting(
                AppSettingEntity(
                    "homeInventoryVaultJson",
                    com.geist.homekey.domain.FlagshipV62Engine.serializeHomeInventoryItems(list),
                )
            )
            markDirtyAndSync()
            postBanner("Vaulted '${itemName.trim()}' (${com.geist.homekey.ui.theme.MoneyFormat.wholeDollars(replacementValueDollars)}) in offline HO-3 Claim Vault!")
        }
    }

    fun deleteHomeInventoryVaultItem(itemId: String) {
        if (itemId.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val list = com.geist.homekey.domain.FlagshipV62Engine.parseHomeInventoryItems(
                dao.getSettingValue("homeInventoryVaultJson")
            ).filterNot { it.id == itemId }
            dao.upsertSetting(
                AppSettingEntity(
                    "homeInventoryVaultJson",
                    com.geist.homekey.domain.FlagshipV62Engine.serializeHomeInventoryItems(list),
                )
            )
            markDirtyAndSync()
        }
    }

    fun updatePaAnnualTaxAppealConfig(cfg: com.geist.homekey.domain.PaAnnualTaxAppealConfig) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertSetting(
                AppSettingEntity(
                    "paAnnualTaxAppealConfigJson",
                    com.geist.homekey.domain.FlagshipV62Engine.serializeAnnualTaxAppealConfig(cfg),
                )
            )
            markDirtyAndSync()
            postBanner("Updated ${cfg.countyKey} County PA STEB CLR property-tax appeal worksheet!")
        }
    }

    // ========================================================================
    // WAVE 8 (v6.3.0): YEAR-ROUND PA / FEDERAL TAX & CPA .ZIP BUNDLE EXPORTER
    // ========================================================================

    fun updatePaTaxWithholdingConfig(cfg: com.geist.homekey.domain.PaTaxWithholdingConfig) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertSetting(
                AppSettingEntity(
                    "paTaxWithholdingConfigJson",
                    com.geist.homekey.domain.FlagshipV63Engine.serializePaTaxConfig(cfg),
                )
            )
            markDirtyAndSync()
            postBanner("Updated Federal W-4, PA 3.07% & Township Act 32 Local EIT tax audit!")
        }
    }

    fun addHsaMedicalVaultRecord(
        providerName: String,
        category: String,
        amountDollars: Double,
    ) {
        if (providerName.isBlank() || amountDollars <= 0.0) return
        viewModelScope.launch(Dispatchers.IO) {
            val list = com.geist.homekey.domain.FlagshipV63Engine.parseHsaVaultRecords(
                dao.getSettingValue("hsaMedicalVaultJson")
            ).toMutableList()
            list.add(
                com.geist.homekey.domain.HsaMedicalVaultRecord(
                    id = "hsa_${System.currentTimeMillis()}",
                    dateIso = LocalDate.now().toString(),
                    providerName = providerName.trim(),
                    category = category.trim().ifBlank { "MEDICAL" },
                    amountDollars = amountDollars,
                    reimbursementStatus = "UNREIMBURSED_SHOEBOX",
                    sourceLabel = "MANUAL",
                )
            )
            dao.upsertSetting(
                AppSettingEntity(
                    "hsaMedicalVaultJson",
                    com.geist.homekey.domain.FlagshipV63Engine.serializeHsaVaultRecords(list),
                )
            )
            markDirtyAndSync()
            postBanner("Logged ${providerName.trim()} (${com.geist.homekey.ui.theme.MoneyFormat.dollarsAndCents(amountDollars)}) in HSA Medical Vault!")
        }
    }

    fun deleteHsaMedicalVaultRecord(recordId: String) {
        if (recordId.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val list = com.geist.homekey.domain.FlagshipV63Engine.parseHsaVaultRecords(
                dao.getSettingValue("hsaMedicalVaultJson")
            ).filterNot { it.id == recordId }
            dao.upsertSetting(
                AppSettingEntity(
                    "hsaMedicalVaultJson",
                    com.geist.homekey.domain.FlagshipV63Engine.serializeHsaVaultRecords(list),
                )
            )
            markDirtyAndSync()
        }
    }

    fun addCharitableDonationRecord(
        charityName: String,
        donationType: String,
        amountDollars: Double,
    ) {
        if (charityName.isBlank() || amountDollars <= 0.0) return
        viewModelScope.launch(Dispatchers.IO) {
            val list = com.geist.homekey.domain.FlagshipV63Engine.parseCharitableRecords(
                dao.getSettingValue("charitableDonationsJson")
            ).toMutableList()
            list.add(
                com.geist.homekey.domain.CharitableDonationRecord(
                    id = "char_${System.currentTimeMillis()}",
                    dateIso = LocalDate.now().toString(),
                    charityName = charityName.trim(),
                    donationType = donationType.trim().ifBlank { "CASH" },
                    amountDollars = amountDollars,
                    hasWrittenReceiptOnFile = true,
                )
            )
            dao.upsertSetting(
                AppSettingEntity(
                    "charitableDonationsJson",
                    com.geist.homekey.domain.FlagshipV63Engine.serializeCharitableRecords(list),
                )
            )
            val totalAnnual = list.sumOf { it.amountDollars }
            dao.upsertSetting(AppSettingEntity("homeownerCharitableAnnualDollars", totalAnnual.toString()))
            markDirtyAndSync()
            postBanner("Logged ${charityName.trim()} 501(c)(3) gift (${com.geist.homekey.ui.theme.MoneyFormat.wholeDollars(amountDollars)})!")
        }
    }

    fun deleteCharitableDonationRecord(recordId: String) {
        if (recordId.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val list = com.geist.homekey.domain.FlagshipV63Engine.parseCharitableRecords(
                dao.getSettingValue("charitableDonationsJson")
            ).filterNot { it.id == recordId }
            dao.upsertSetting(
                AppSettingEntity(
                    "charitableDonationsJson",
                    com.geist.homekey.domain.FlagshipV63Engine.serializeCharitableRecords(list),
                )
            )
            dao.upsertSetting(AppSettingEntity("homeownerCharitableAnnualDollars", list.sumOf { it.amountDollars }.toString()))
            markDirtyAndSync()
        }
    }

    fun exportAndShareAnnualCpaTaxZip(context: android.content.Context) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching<Unit> {
                val snap = uiState.value
                val eligibleTxs = com.geist.homekey.domain.HomeBuyerPowerTools.filterEligibleTransactions(
                    transactions = dao.getAllTransactions(),
                    allAccounts = snap.financialAccounts,
                    diamondOnlyMode = snap.settings["diamondOnlyMode"] != "false",
                )
                val zipBytes = com.geist.homekey.domain.FlagshipV63Engine.buildAnnualCpaTaxBundleZipBytes(
                    wave8 = snap.wave8PaTaxPrecision,
                    tax1099IntSummaryText = snap.taxYear1099Report.shareableTaxSummaryText,
                    form1098MortgageInterestDollars = snap.homeownerTaxShieldReport.deductibleForm1098InterestDollars,
                    paPropertyTaxPaidDollars = snap.homeownerGraduationReport.effectiveProfile.closedAnnualPropertyTaxDollars,
                    federal25cEnergyCreditDollars = snap.wave7PaHomeownerOps.energy25cReport.federal25cCredit30PctDollars,
                    allEligibleTransactions = eligibleTxs,
                    categories = snap.categories,
                )
                val exportsDir = File(context.cacheDir, "exports")
                if (!exportsDir.exists()) exportsDir.mkdirs()
                val taxYr = snap.wave8PaTaxPrecision.cpaBundleSummary.taxYear
                val zipFile = File(exportsDir, "HomeKey_CPA_Tax_Bundle_$taxYr.zip")
                zipFile.writeBytes(zipBytes)

                val uri = androidx.core.content.FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    zipFile,
                )
                val shareIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                    type = "application/zip"
                    putExtra(android.content.Intent.EXTRA_SUBJECT, "HomeKey $taxYr Annual CPA & Tax-Prep Bundle (.zip)")
                    putExtra(
                        android.content.Intent.EXTRA_TEXT,
                        "Attached: 6-file $taxYr CPA Tax Bundle (W-4/PA-40/Local EIT summary, 1099-INT, Form 1098/SALT/25C, HSA Medical CSV, Charitable CSV & Categorized Checkbook CSV).",
                    )
                    putExtra(android.content.Intent.EXTRA_STREAM, uri)
                    addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                val chooser = android.content.Intent.createChooser(shareIntent, "Share Annual CPA Tax .zip").apply {
                    addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                kotlinx.coroutines.withContext(Dispatchers.Main) {
                    context.startActivity(chooser)
                }
            }.onFailure { err: Throwable ->
                postBanner("CPA .zip export error: ${err.message}")
            }
        }
    }

    // ========================================================================
    // WAVE 9 (v6.4.0): PIXEL VOICE QUICK-LOG, CLIPBOARD TEST & VAULT INTEGRITY
    // ========================================================================

    fun setLastVoiceTranscript(transcript: String) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertSetting(AppSettingEntity("lastVoiceTranscript", transcript.trim()))
        }
    }

    fun commitParsedVoiceCommand(cmd: com.geist.homekey.domain.SpokenVoiceCommandResult) {
        if (!cmd.isReadyToCommitTx || cmd.amountDollars <= 0.0) return
        val todayIso = LocalDate.now().toString()
        when (cmd.txType) {
            "HOUSE_DEPOSIT" -> {
                logTransaction(
                    type = "HOUSE_DEPOSIT",
                    title = cmd.cleanMerchantOrTitle.ifBlank { "Voice Set-Aside" },
                    amount = cmd.amountDollars,
                    categoryId = "house_fund",
                    dateIso = todayIso,
                    note = "Logged via On-Device Voice",
                )
            }
            "INCOME" -> {
                logTransaction(
                    type = "INCOME",
                    title = cmd.cleanMerchantOrTitle.ifBlank { "Voice Income" },
                    amount = cmd.amountDollars,
                    categoryId = "income",
                    dateIso = todayIso,
                    note = "Logged via On-Device Voice",
                )
            }
            else -> {
                logTransaction(
                    type = "EXPENSE",
                    title = cmd.cleanMerchantOrTitle.ifBlank { "Voice Expense" },
                    amount = cmd.amountDollars,
                    categoryId = cmd.categoryId.ifBlank { "cat_shopping" },
                    dateIso = todayIso,
                    note = "Logged via On-Device Voice",
                )
            }
        }
        setLastVoiceTranscript("")
    }

    fun setClipboardQuickTestOptIn(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertSetting(AppSettingEntity("clipboardQuickTestEnabled", enabled.toString()))
            if (!enabled) {
                dao.upsertSetting(AppSettingEntity("lastInspectedClipboardText", ""))
            }
            markDirtyAndSync()
        }
    }

    fun inspectOptInClipboardText(rawText: String) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertSetting(AppSettingEntity("lastInspectedClipboardText", rawText.take(400)))
        }
    }

    fun applyClipboardQuickTestToGoal(rep: com.geist.homekey.domain.ClipboardQuickTestReport) {
        if (rep.detectedKind == "NONE") return
        viewModelScope.launch(Dispatchers.IO) {
            val goal = dao.getHouseGoal() ?: SeedData.defaultHouseGoal()
            val updated = goal.copy(
                targetHomePrice = if (rep.detectedKind == "PA_HOME_PRICE") rep.detectedHomePriceDollars else goal.targetHomePrice,
                mortgageRate30Yr = if (rep.detectedRatePercent > 2.5) rep.detectedRatePercent else goal.mortgageRate30Yr,
                updatedAt = System.currentTimeMillis(),
            )
            dao.upsertHouseGoal(updated)
            markDirtyAndSync()
            selectTab(AppTab.MORTGAGE)
            postBanner(
                "Applied copied ${if (rep.detectedKind == "PA_HOME_PRICE") com.geist.homekey.ui.theme.MoneyFormat.wholeDollars(rep.detectedHomePriceDollars) else "${rep.detectedRatePercent}%"} to Mortgage & PITI Calculator!"
            )
        }
    }

    fun runOneTapVaultIntegritySnapshotRefresh() {
        viewModelScope.launch(Dispatchers.IO) {
            com.geist.homekey.util.RollingVaultSnapshotManager.captureSnapshot(
                context = getApplication(),
                dao = dao,
                reasonLabel = "Manual Integrity Check",
            )
            _session.value = _session.value.copy(
                rollingSnapshotsVersion = _session.value.rollingSnapshotsVersion + 1,
            )
            val score = uiState.value.wave9PixelVoiceWidgetWatch.vaultIntegrityReport.healthScoreOutOf100
            postBanner("SQLite Vault Integrity Verified ($score/100) + fresh local Undo snapshot saved!")
        }
    }

    // ========================================================================
    // CHAPTER 2 · WAVE 10 (v7.0.0 🌟 MAJOR UPGRADE #2) ACTIONS
    // ========================================================================

    fun setDigitalTwinScenario(key: String) {
        val clean = when (key) {
            "ACCELERATED", "TOUGH_YEAR_STRESS" -> key
            else -> "BASELINE"
        }
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertSetting(AppSettingEntity("digitalTwinScenarioKey", clean))
        }
    }

    fun updateWhatIfLifeDecisionConfig(cfg: com.geist.homekey.domain.WhatIfLifeDecisionConfig) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertSetting(
                AppSettingEntity(
                    "whatIfLifeDecisionConfigJson",
                    com.geist.homekey.domain.FlagshipV70Engine.serializeWhatIfConfig(cfg),
                )
            )
            postBanner("Updated 30-Year What-If Sandbox: ${cfg.presetName}")
        }
    }

    fun addLocalAutopilotMoneyRule(rule: com.geist.homekey.domain.LocalAutopilotMoneyRule) {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = com.geist.homekey.domain.FlagshipV70Engine.parseLocalMoneyRules(
                dao.getSettingValue("localAutopilotMoneyRulesJson")
            )
            val updated = existing + rule
            dao.upsertSetting(
                AppSettingEntity(
                    "localAutopilotMoneyRulesJson",
                    com.geist.homekey.domain.FlagshipV70Engine.serializeLocalMoneyRules(updated),
                )
            )
            markDirtyAndSync()
            postBanner("Armed No-Code Autopilot Rule: ${rule.name}")
        }
    }

    fun toggleLocalAutopilotMoneyRule(ruleId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = com.geist.homekey.domain.FlagshipV70Engine.parseLocalMoneyRules(
                dao.getSettingValue("localAutopilotMoneyRulesJson")
            )
            val updated = existing.map { if (it.id == ruleId) it.copy(enabled = !it.enabled) else it }
            dao.upsertSetting(
                AppSettingEntity(
                    "localAutopilotMoneyRulesJson",
                    com.geist.homekey.domain.FlagshipV70Engine.serializeLocalMoneyRules(updated),
                )
            )
            markDirtyAndSync()
        }
    }

    fun deleteLocalAutopilotMoneyRule(ruleId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = com.geist.homekey.domain.FlagshipV70Engine.parseLocalMoneyRules(
                dao.getSettingValue("localAutopilotMoneyRulesJson")
            )
            val updated = existing.filterNot { it.id == ruleId }
            dao.upsertSetting(
                AppSettingEntity(
                    "localAutopilotMoneyRulesJson",
                    com.geist.homekey.domain.FlagshipV70Engine.serializeLocalMoneyRules(updated),
                )
            )
            markDirtyAndSync()
        }
    }

    fun applyActiveLocalMoneyRulesToCheckbook() {
        viewModelScope.launch(Dispatchers.IO) {
            val rules = com.geist.homekey.domain.FlagshipV70Engine.parseLocalMoneyRules(
                dao.getSettingValue("localAutopilotMoneyRulesJson")
            )
            val allTxs = dao.getAllTransactions()
            val updatesMap = com.geist.homekey.domain.FlagshipV70Engine.findRuleCategoryUpdates(
                rules = rules,
                transactions = allTxs,
            )
            if (updatesMap.isEmpty()) {
                postBanner("All Checkbook entries already match your active Autopilot rules!")
                return@launch
            }
            val now = System.currentTimeMillis()
            val updatedRows = allTxs.mapNotNull { tx ->
                val newCat = updatesMap[tx.id] ?: return@mapNotNull null
                tx.copy(
                    categoryId = newCat,
                    pendingCloudSync = true,
                    updatedAt = now,
                )
            }
            dao.upsertTransactions(updatedRows)
            markDirtyAndSync()
            HomeKeyWidgetProvider.refreshAllWidgets(getApplication())
            postBanner("Auto-categorized ${updatedRows.size} Checkbook entry/entries via Local Money Rules!")
        }
    }

    fun saveP2pHouseholdSyncConfig(passphrase: String, partnerIp: String) {
        val cleanPass = passphrase.trim()
        val cleanIp = partnerIp.trim().substringBefore(":")
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertSettings(
                listOf(
                    AppSettingEntity("p2pHouseholdSyncPassphrase", cleanPass),
                    AppSettingEntity("p2pPartnerPixelIp", cleanIp),
                )
            )
            if (cleanPass.length >= 4) {
                postBanner("Armed local AES-256-GCM Wi-Fi Household Sync on port 19519!")
            } else {
                postBanner("Enter at least 4 characters for your shared Household Wi-Fi passphrase.")
            }
        }
    }

    fun pullAndMergeP2pHouseholdFromPartnerPixel() {
        viewModelScope.launch(Dispatchers.IO) {
            val pass = dao.getSettingValue("p2pHouseholdSyncPassphrase").orEmpty().trim()
            val partnerIp = dao.getSettingValue("p2pPartnerPixelIp").orEmpty().trim().substringBefore(":")
            if (pass.length < 4) {
                postBanner("Set a 4+ character shared AES-256 passphrase on both Pixels first.")
                return@launch
            }
            if (partnerIp.isBlank()) {
                postBanner("Enter your partner Pixel's Wi-Fi IP address first.")
                return@launch
            }

            runCatching {
                val url = java.net.URL("http://$partnerIp:19519/homekey/p2p-household-bundle")
                val conn = (url.openConnection() as java.net.HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 4_000
                    readTimeout = 6_000
                }
                val rawResp = try {
                    conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                } finally {
                    conn.disconnect()
                }
                val respObj = org.json.JSONObject(rawResp)
                if (!respObj.optBoolean("ok", false)) {
                    throw IllegalStateException(respObj.optString("error", "Partner Pixel rejected P2P request."))
                }
                val armored = respObj.optString("armoredPacket", "")
                com.geist.homekey.domain.FlagshipV70Engine.decryptAndParseP2pHouseholdPacket(
                    armoredPacket = armored,
                    passphrase = pass,
                ).getOrThrow()
            }.fold(
                onSuccess = { packet ->
                    val localPropsById = dao.getAllSavedProperties().associateBy { it.id }
                    val mergedProps = packet.savedProperties.map { incoming ->
                        val local = localPropsById[incoming.id]
                        if (local != null && local.updatedAt > incoming.updatedAt) local else incoming
                    }
                    if (mergedProps.isNotEmpty()) {
                        dao.upsertSavedProperties(mergedProps)
                    }

                    // Merge Dual-Buyer Tour Scorecard JSON keys cleanly
                    val localTourRaw = dao.getSettingValue("dualBuyerTourRatingsJson").orEmpty().ifBlank { "{}" }
                    val mergedTourJson = runCatching {
                        val merged = org.json.JSONObject(localTourRaw)
                        val incomingTour = org.json.JSONObject(packet.dualBuyerTourRatingsJson.ifBlank { "{}" })
                        val keys = incomingTour.keys()
                        while (keys.hasNext()) {
                            val k = keys.next()
                            merged.put(k, incomingTour.get(k))
                        }
                        merged.toString()
                    }.getOrDefault(localTourRaw)

                    val stamp = java.text.SimpleDateFormat("MMM d, h:mm a", Locale.US).format(java.util.Date())
                    val summary = "Synced ${packet.savedProperties.size} home(s) from ${packet.senderDeviceLabel} ($stamp)"
                    dao.upsertSettings(
                        listOf(
                            AppSettingEntity("dualBuyerTourRatingsJson", mergedTourJson),
                            AppSettingEntity("householdSplitMode", packet.householdSplitMode),
                            AppSettingEntity("householdSplitCustomBuyerAPct", packet.householdSplitCustomBuyerAPct),
                            AppSettingEntity("householdSharedUtilitiesMonthlyDollars", packet.householdSharedUtilitiesMonthlyDollars),
                            AppSettingEntity("p2pLastSyncSummary", summary),
                        )
                    )
                    markDirtyAndSync()
                    postBanner("AES-256 Wi-Fi Sync Complete: $summary")
                },
                onFailure = { err ->
                    val msg = err.message ?: "Unable to reach partner Pixel on port 19519"
                    dao.upsertSetting(AppSettingEntity("p2pLastSyncSummary", "Sync failed: $msg"))
                    postBanner("P2P Household Sync Error: $msg")
                },
            )
        }
    }

    // ========================================================================
    // WAVE 11 (v7.2.0): CLEAN SPLIT-FRAME PHOTOGRAPHY, GOAL COVERS & DENSITY
    // ========================================================================

    fun setPhotoDensityMode(mode: com.geist.homekey.domain.CleanPhotoDensityMode) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertSetting(AppSettingEntity("photoDensityMode", mode.storageKey))
            markDirtyAndSync()
        }
    }

    fun setDreamHomeCoverSpec(photoSpec: String) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertSetting(
                AppSettingEntity(
                    "dreamHomeCoverSpec",
                    photoSpec.trim().ifBlank { com.geist.homekey.domain.FlagshipV72Engine.DEFAULT_DREAM_HOME_COVER },
                )
            )
            markDirtyAndSync()
        }
    }

    fun setGoalCoverPhotoSpec(goalKey: String, photoSpec: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val raw = dao.getSettingValue("goalCoverPhotosJson")
            val map = com.geist.homekey.domain.FlagshipV72Engine.parseGoalCoverPhotosJson(raw).toMutableMap()
            map[goalKey.trim()] = photoSpec.trim()
            dao.upsertSetting(
                AppSettingEntity(
                    "goalCoverPhotosJson",
                    com.geist.homekey.domain.FlagshipV72Engine.serializeGoalCoverPhotosJson(map),
                )
            )
            markDirtyAndSync()
        }
    }

    fun addPhotoToSavedProperty(property: SavedPropertyEntity, newPhotoSpec: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val updatedUris = com.geist.homekey.domain.FlagshipV72Engine.appendPropertyPhoto(
                existingRawUris = property.tourPhotoUris,
                newPathOrPreset = newPhotoSpec,
            )
            dao.upsertSavedProperty(
                property.copy(
                    tourPhotoUris = updatedUris,
                    updatedAt = System.currentTimeMillis(),
                )
            )
            markDirtyAndSync()
        }
    }
}


