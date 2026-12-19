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
import com.geist.homekey.data.GoogleSyncAccountEntity
import com.geist.homekey.data.HomeKeyDatabase
import com.geist.homekey.data.HouseDepositEntity
import com.geist.homekey.data.HouseGoalEntity
import com.geist.homekey.data.RecurringBillEntity
import com.geist.homekey.data.SeedData
import com.geist.homekey.domain.CashToCloseBreakdown
import com.geist.homekey.domain.CutbackSimulationResult
import com.geist.homekey.domain.HomeSavingsCalculator
import com.geist.homekey.domain.MonthlyBudgetSummary
import com.geist.homekey.domain.MortgageBreakdown
import com.geist.homekey.domain.SavingsTimelineProjection
import com.geist.homekey.network.AppUpdater
import com.geist.homekey.network.CloudSyncManager
import com.geist.homekey.network.LiveMortgageRates
import com.geist.homekey.network.LiveMortgageRateClient
import com.geist.homekey.network.ReleaseUpdateInfo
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
import java.io.File
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.UUID

enum class AppTab {
    HOME_FUND,
    BUDGET,
    SIMULATOR,
    MORTGAGE,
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
    val statusBanner: String = "",
    val liveRates: LiveMortgageRates? = null,
    val fetchingRates: Boolean = false,
    val updateChecking: Boolean = false,
    val updateDownloadProgress: Int? = null,
    val latestRelease: ReleaseUpdateInfo? = null,
)

data class HomeKeyUiState(
    val activeTab: AppTab = AppTab.HOME_FUND,
    val quickLogRequestedType: String? = null, // EXPENSE | INCOME | HOUSE_DEPOSIT
    val selectedMonthKey: String = YearMonth.now().toString(),
    val isOnline: Boolean = false,
    val pendingOfflineSyncCount: Int = 0,
    val houseGoal: HouseGoalEntity = SeedData.defaultHouseGoal(),
    val categories: List<BudgetCategoryEntity> = emptyList(),
    val monthTransactions: List<BudgetTransactionEntity> = emptyList(),
    val allTransactionsCount: Int = 0,
    val recurringBills: List<RecurringBillEntity> = emptyList(),
    val houseDeposits: List<HouseDepositEntity> = emptyList(),
    val googleAccounts: List<GoogleSyncAccountEntity> = emptyList(),
    val settings: Map<String, String> = emptyMap(),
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
    val cloudState: CloudAndUpdateUiState = CloudAndUpdateUiState(),
)

private data class CoreDbSnapshot(
    val goal: HouseGoalEntity,
    val categories: List<BudgetCategoryEntity>,
    val allTransactions: List<BudgetTransactionEntity>,
    val bills: List<RecurringBillEntity>,
    val deposits: List<HouseDepositEntity>,
)

private data class MetaDbSnapshot(
    val accounts: List<GoogleSyncAccountEntity>,
    val settings: Map<String, String>,
    val pendingSyncCount: Int,
    val isOnline: Boolean,
)

private data class LocalSessionState(
    val activeTab: AppTab = AppTab.HOME_FUND,
    val quickLogRequestedType: String? = null,
    val selectedMonthKey: String = YearMonth.now().toString(),
    val simulator: SimulatorControlsState = SimulatorControlsState(),
    val mortgagePlay: MortgagePlaygroundState = MortgagePlaygroundState(),
    val cloud: CloudAndUpdateUiState = CloudAndUpdateUiState(),
)

class HomeKeyViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = HomeKeyDatabase.getInstance(application).dao()
    private val _session = MutableStateFlow(LocalSessionState())
    private var autoSyncJob: Job? = null
    private var pendingPkceVerifier: String = ""
    private var pendingOAuthState: String = ""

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
        dao.observeGoogleAccounts(),
        dao.observeSettings(),
        dao.observePendingSyncCount(),
        CloudSyncManager.observeOnlineStatus(application),
    ) { accounts, settingsList, pendingCount, online ->
        MetaDbSnapshot(
            accounts = accounts,
            settings = settingsList.associate { it.key to it.value },
            pendingSyncCount = pendingCount,
            isOnline = online,
        )
    }

    val uiState: StateFlow<HomeKeyUiState> = combine(
        coreDbFlow,
        metaDbFlow,
        _session,
    ) { core, meta, session ->
        val monthTxs = core.allTransactions.filter { it.monthKey == session.selectedMonthKey }
        val cash = HomeSavingsCalculator.computeCashToClose(core.goal)
        val timeline = HomeSavingsCalculator.projectSavingsTimeline(
            currentSaved = core.goal.currentSavedAmount,
            totalTarget = cash.totalCashNeeded,
            monthlyContribution = core.goal.plannedMonthlyContribution,
            annualApyPercent = core.goal.hysaApyPercent,
            targetBuyDateIso = core.goal.targetBuyDateIso,
        )
        val budgetSummary = HomeSavingsCalculator.computeMonthlyBudgetSummary(
            monthKey = session.selectedMonthKey,
            goal = core.goal,
            categories = core.categories,
            monthTransactions = monthTxs,
        )
        val simResult = HomeSavingsCalculator.simulateCutbacks(
            goal = core.goal,
            categories = core.categories,
            cutbackPercentByCategoryId = session.simulator.cutbackPercents,
            extraMonthlyIncome = session.simulator.extraMonthlyIncome,
            oneTimeWindfall = session.simulator.oneTimeWindfall,
        )
        val mortgage = HomeSavingsCalculator.computeMortgageAndAffordability(
            goal = core.goal,
            overrideHomePrice = session.mortgagePlay.overrideHomePrice,
            overrideDownPercent = session.mortgagePlay.overrideDownPercent,
            overrideInterestRate = session.mortgagePlay.overrideInterestRate,
            overrideTermYears = session.mortgagePlay.overrideTermYears,
            overrideHoaMonthly = session.mortgagePlay.overrideHoaMonthly,
        )
        val dirtyEdits = meta.settings["dirtyOfflineEdits"]?.toIntOrNull() ?: 0

        HomeKeyUiState(
            activeTab = session.activeTab,
            quickLogRequestedType = session.quickLogRequestedType,
            selectedMonthKey = session.selectedMonthKey,
            isOnline = meta.isOnline,
            pendingOfflineSyncCount = maxOf(meta.pendingSyncCount, dirtyEdits),
            houseGoal = core.goal,
            categories = core.categories,
            monthTransactions = monthTxs,
            allTransactionsCount = core.allTransactions.size,
            recurringBills = core.bills,
            houseDeposits = core.deposits,
            googleAccounts = meta.accounts,
            settings = meta.settings,
            cashToClose = cash,
            baselineTimeline = timeline,
            monthlyBudget = budgetSummary,
            simulatorControls = session.simulator,
            cutbackSimulation = simResult,
            mortgagePlayground = session.mortgagePlay,
            mortgageBreakdown = mortgage,
            cloudState = session.cloud,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeKeyUiState(),
    )

    init {
        // Watch connectivity transitions: when Pixel reconnects online with queued offline edits, auto-flush to cloud!
        viewModelScope.launch(Dispatchers.IO) {
            var wasOnline = false
            CloudSyncManager.observeOnlineStatus(getApplication()).collect { online ->
                if (online && !wasOnline) {
                    val dirty = dao.getSettingValue("dirtyOfflineEdits")?.toIntOrNull() ?: 0
                    if (dirty > 0) {
                        scheduleAutoCloudBackup(immediate = true)
                    }
                    // Refresh live mortgage rates quietly if never fetched
                    if (dao.getSettingValue("cachedLiveRateDate").isNullOrBlank()) {
                        fetchLiveMortgageRates(applyImmediately = false, silent = true)
                    }
                }
                wasOnline = online
            }
        }
    }

    // Navigation & Deep Links
    fun selectTab(tab: AppTab) {
        _session.value = _session.value.copy(activeTab = tab)
    }

    fun requestQuickLog(type: String?) {
        _session.value = _session.value.copy(quickLogRequestedType = type)
    }

    fun handleDeepLink(uri: Uri?) {
        if (uri == null) return
        if (uri.scheme == "com.geist.homekey") {
            when (uri.host) {
                "tab" -> {
                    val name = uri.lastPathSegment.orEmpty().uppercase()
                    runCatching { AppTab.valueOf(name) }.onSuccess { selectTab(it) }
                }
                "quick" -> {
                    val type = uri.lastPathSegment.orEmpty().uppercase()
                    if (type in setOf("EXPENSE", "INCOME", "HOUSE_DEPOSIT")) {
                        if (type == "HOUSE_DEPOSIT") selectTab(AppTab.HOME_FUND) else selectTab(AppTab.BUDGET)
                        requestQuickLog(type)
                    }
                }
                "oauth2redirect" -> handleOAuthCallback(uri)
            }
            return
        }
        if (uri.scheme?.startsWith("com.googleusercontent.apps.") == true) {
            handleOAuthCallback(uri)
        }
    }

    fun shiftSelectedMonth(deltaMonths: Long) {
        val current = runCatching { YearMonth.parse(_session.value.selectedMonthKey) }.getOrElse { YearMonth.now() }
        _session.value = _session.value.copy(
            selectedMonthKey = current.plusMonths(deltaMonths).toString()
        )
    }

    // House Goal Mutations
    fun updateHouseGoal(transform: (HouseGoalEntity) -> HouseGoalEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = dao.getHouseGoal() ?: SeedData.defaultHouseGoal()
            val updated = transform(current).copy(updatedAt = System.currentTimeMillis())
            dao.upsertHouseGoal(updated)
            // Clear temporary mortgage playground overrides when saving to primary goal
            _session.value = _session.value.copy(mortgagePlay = MortgagePlaygroundState())
            markDirtyAndSync()
        }
    }

    // Fast Transaction & House Deposit Logging
    fun logTransaction(
        type: String, // EXPENSE | INCOME | HOUSE_DEPOSIT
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
                val goal = dao.getHouseGoal() ?: SeedData.defaultHouseGoal()
                dao.upsertHouseGoal(
                    goal.copy(
                        currentSavedAmount = (goal.currentSavedAmount + amount).coerceAtLeast(0.0),
                        updatedAt = now,
                    )
                )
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
            // Reset trim sliders to 0% since limits are now committed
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

    // Live Online US Mortgage Rate Fetcher (with offline Room cache)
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
            dao.upsertHouseGoal(SeedData.zeroSlateHouseGoal())
            markDirtyAndSync()
            postBanner("Reset to a fresh $0 savings slate — ready for your exact numbers!")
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
            dao.upsertHouseGoal(SeedData.defaultHouseGoal())
            dao.upsertCategories(SeedData.defaultCategories())
            dao.upsertRecurringBills(SeedData.defaultRecurringBills(ym))
            dao.upsertHouseDeposits(SeedData.defaultHouseDeposits(today))
            dao.upsertTransactions(SeedData.defaultSampleTransactions(today))
            markDirtyAndSync()
            postBanner("Loaded realistic $425k house-buying blueprint!")
        }
    }

    // 1-Tap Pixel Google Drive SAF File Link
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

    // Native Pixel AccountManager Google Drive v3 Authorization
    fun authorizePixelGoogleAccount(activity: Activity, email: String) {
        val cleanEmail = email.trim()
        if (cleanEmail.isBlank()) return
        setSyncing(true, "Authorizing $cleanEmail for Google Drive sync...")
        val account = Account(cleanEmail, "com.google")
        val am = AccountManager.get(activity)
        am.getAuthToken(
            account,
            CloudSyncManager.ANDROID_DRIVE_AUTH_TOKEN_TYPE,
            null,
            activity,
            { future ->
                viewModelScope.launch(Dispatchers.IO) {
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
                                        displayName = cleanEmail.substringBefore("@"),
                                        accessToken = token,
                                        refreshToken = CloudSyncManager.ANDROID_NATIVE_REFRESH_MARKER,
                                        tokenExpiresAt = System.currentTimeMillis() + (ttl ?: 3000L) * 1000L,
                                        autoSyncEnabled = true,
                                    )
                                )
                                syncNowToAllConnectedClouds(manual = true)
                                return@launch
                            }
                        }
                        val err = bundle?.getString(AccountManager.KEY_ERROR_MESSAGE) ?: "Use 'Link Drive File' for zero-config Pixel sync"
                        setSyncing(false, "Google API response: $err")
                    } catch (_: OperationCanceledException) {
                        setSyncing(false, "Google sign-in canceled.")
                    } catch (e: Exception) {
                        setSyncing(false, "Google auth note: ${e.message}. Tip: 'Link Google Drive File' works with zero OAuth setup!")
                    }
                }
            },
            null,
        )
    }

    fun launchBrowserOAuthSignIn(activity: Activity, loginHint: String = "") {
        val verifier = CloudSyncManager.generatePkceVerifier()
        val challenge = CloudSyncManager.computePkceChallenge(verifier)
        val stateNonce = UUID.randomUUID().toString().take(12)
        pendingPkceVerifier = verifier
        pendingOAuthState = stateNonce
        val clientId = uiState.value.settings["googleOAuthClientId"]
        val authUri = CloudSyncManager.buildOAuthUri(clientId, challenge, stateNonce, loginHint)
        activity.startActivity(Intent(Intent.ACTION_VIEW, authUri))
    }

    private fun handleOAuthCallback(uri: Uri) {
        val code = uri.getQueryParameter("code").orEmpty()
        if (code.isBlank() || pendingPkceVerifier.isBlank()) return
        val verifier = pendingPkceVerifier
        pendingPkceVerifier = ""
        viewModelScope.launch(Dispatchers.IO) {
            setSyncing(true, "Completing Google Drive OAuth...")
            val clientId = dao.getSettingValue("googleOAuthClientId")
            CloudSyncManager.exchangeAuthCode(clientId, code, verifier).fold(
                onSuccess = { acct ->
                    dao.upsertGoogleAccount(acct)
                    syncNowToAllConnectedClouds(manual = true)
                },
                onFailure = { err ->
                    setSyncing(false, "OAuth failed: ${err.message}")
                }
            )
        }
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

            var syncedTargets = mutableListOf<String>()
            var lastErr = ""

            // 1. Persisted Pixel Google Drive SAF File works both locally via Drive provider & syncs upstream automatically!
            if (persistedUri.isNotBlank()) {
                CloudSyncManager.writeToPersistedDriveUri(appCtx, persistedUri, payload).fold(
                    onSuccess = {
                        syncedTargets.add(if (online) "Pixel Google Drive" else "Google Drive (queued for Wi-Fi/5G)")
                    },
                    onFailure = { lastErr = it.message.orEmpty() }
                )
            }

            // 2. Online REST targets (Google Drive API v3 + Optional Custom Cloud Server)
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

    // In-App GitHub Release Auto-Updater
    fun checkForAppUpdate() {
        val repo = uiState.value.settings["githubRepoSlug"]
            ?.takeIf { it.isNotBlank() }
            ?: "geisty3-design/homekey-budget-android"
        _session.value = _session.value.copy(
            cloud = _session.value.cloud.copy(updateChecking = true)
        )
        viewModelScope.launch(Dispatchers.IO) {
            AppUpdater.checkLatestRelease(repo, BuildConfig.VERSION_NAME).fold(
                onSuccess = { info ->
                    val msg = if (info.isNewer) {
                        "New release ${info.tagName} is available to install!"
                    } else {
                        "You're on the latest release (v${BuildConfig.VERSION_NAME})."
                    }
                    _session.value = _session.value.copy(
                        cloud = _session.value.cloud.copy(
                            updateChecking = false,
                            latestRelease = info,
                            statusBanner = msg,
                        )
                    )
                },
                onFailure = { err ->
                    _session.value = _session.value.copy(
                        cloud = _session.value.cloud.copy(
                            updateChecking = false,
                            statusBanner = "Update check: ${err.message}",
                        )
                    )
                }
            )
        }
    }

    fun downloadAndInstallUpdate(info: ReleaseUpdateInfo) {
        val appCtx = getApplication<Application>()
        _session.value = _session.value.copy(
            cloud = _session.value.cloud.copy(updateDownloadProgress = 0)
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
                    _session.value = _session.value.copy(
                        cloud = _session.value.cloud.copy(
                            updateDownloadProgress = null,
                            statusBanner = "Launching Pixel package installer for ${info.tagName}...",
                        )
                    )
                    AppUpdater.promptInstallApk(appCtx, file)
                },
                onFailure = { err ->
                    _session.value = _session.value.copy(
                        cloud = _session.value.cloud.copy(
                            updateDownloadProgress = null,
                            statusBanner = "Download failed: ${err.message}",
                        )
                    )
                }
            )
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
}
