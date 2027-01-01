package com.geist.homekey.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.HomeWork
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.LocationCity
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.geist.homekey.BuildConfig
import com.geist.homekey.network.AppUpdater
import com.geist.homekey.ui.components.OnlineSyncStatusPill
import com.geist.homekey.ui.screens.BudgetScreen
import com.geist.homekey.ui.screens.BuyerToolsHubScreen
import com.geist.homekey.ui.screens.CheckbookScreen
import com.geist.homekey.ui.screens.CloudVaultSheet
import com.geist.homekey.ui.screens.GoogleHubSheet
import com.geist.homekey.ui.screens.HouseFundScreen
import com.geist.homekey.ui.screens.HouseHuntStageScreen
import com.geist.homekey.ui.screens.MoneyToolsHubScreen
import com.geist.homekey.ui.screens.MortgageScreen
import com.geist.homekey.ui.screens.PreApprovalStageScreen
import com.geist.homekey.ui.screens.SimulatorScreen
import com.geist.homekey.ui.screens.StandingsAndAccountsScreen
import com.geist.homekey.ui.theme.Brass400
import com.geist.homekey.ui.theme.Brass500
import com.geist.homekey.ui.theme.Emerald500
import com.geist.homekey.ui.theme.Emerald700
import com.geist.homekey.ui.theme.Emerald800
import com.geist.homekey.ui.theme.Emerald950
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeKeyApp(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var showCloudVaultSheet by remember { mutableStateOf(false) }
    var googleHubSubTab by remember { mutableStateOf<String?>(null) }
    var showOtaUpdateDialog by remember { mutableStateOf(false) }
    var activeQuickLogType by remember { mutableStateOf<String?>(null) }
    var activeScannerMode by remember { mutableStateOf<String?>(null) }
    var showCoachSheet by remember { mutableStateOf(false) }

    // Silent background GitHub Releases OTA check on resume, matching Geist Command Center & Sideline Family
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.checkForAppUpdate(silent = true)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(state.quickLogRequestedType) {
        if (state.quickLogRequestedType != null) {
            activeQuickLogType = state.quickLogRequestedType
            viewModel.requestQuickLog(null)
        }
    }

    LaunchedEffect(state.quickScannerRequestedMode) {
        if (state.quickScannerRequestedMode != null) {
            activeScannerMode = state.quickScannerRequestedMode
            viewModel.requestQuickScanner(null)
        }
    }

    val latestRelease = state.cloudState.latestRelease
    val updateAvailable = latestRelease?.isNewer == true

    Scaffold(
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.background.copy(alpha = 0.95f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                ) {
                    val isActivelySyncing =
                        state.cloudState.isSyncing || state.cloudState.isBankSyncing || state.googleHubState.isSyncing
                    val statusDotColor = when {
                        isActivelySyncing -> Brass400
                        state.isOnline -> Color(0xFF52B788)
                        else -> MaterialTheme.colorScheme.outline
                    }
                    val statusShortText = when {
                        isActivelySyncing -> "Syncing…"
                        state.isOnline -> "Online"
                        else -> "Offline"
                    }

                    // Protected Top Brand Header Row
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    when (state.activeWorkspaceMode) {
                                        WorkspaceMode.HOMEBUYER -> viewModel.selectTab(AppTab.HOME_FUND)
                                        WorkspaceMode.HOMEOWNER -> viewModel.selectTab(AppTab.HOMEOWNER_EQUITY)
                                        WorkspaceMode.WEALTH -> viewModel.selectTab(AppTab.WEALTH_OVERVIEW)
                                        WorkspaceMode.DAILY_MONEY -> viewModel.selectTab(AppTab.STANDINGS)
                                    }
                                },
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(Emerald800, Emerald700)
                                        )
                                    ),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.HomeWork,
                                    contentDescription = "HomeKey",
                                    tint = Brass400,
                                    modifier = Modifier.size(21.dp),
                                )
                            }
                            Column {
                                Text(
                                    text = "HomeKey",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(statusDotColor)
                                    )
                                    Text(
                                        text = "v${BuildConfig.VERSION_NAME} · $statusShortText",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val privacyBlurOn = state.settings["privacyBlurEnabled"] == "true"
                            HeaderCircleAction(
                                icon = if (privacyBlurOn) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (privacyBlurOn) "Show Balances" else "Privacy Blur Mode",
                                highlightGold = privacyBlurOn,
                                onClick = {
                                    viewModel.saveSetting("privacyBlurEnabled", (!privacyBlurOn).toString())
                                },
                            )
                            HeaderCircleAction(
                                icon = Icons.Outlined.CalendarMonth,
                                contentDescription = "Gmail & Google Calendar",
                                highlightGold = false,
                                onClick = { googleHubSubTab = "accounts" },
                            )
                            HeaderCircleAction(
                                icon = Icons.Outlined.SystemUpdate,
                                contentDescription = "App Updates",
                                highlightGold = updateAvailable,
                                onClick = {
                                    showOtaUpdateDialog = true
                                    if (state.cloudState.latestRelease == null && !state.cloudState.updateChecking) {
                                        viewModel.checkForAppUpdate(silent = false)
                                    }
                                },
                            )
                            HeaderCircleAction(
                                icon = Icons.Outlined.Settings,
                                contentDescription = "Settings & Backup",
                                highlightGold = false,
                                onClick = { showCloudVaultSheet = true },
                            )
                        }
                    }

                    // Top Mode Switcher: Daily Money · Homebuyer (or Homeowner) · Optional Wealth (v6.0.0)
                    WorkspaceModeSwitcherBar(
                        activeMode = state.activeWorkspaceMode,
                        isHomeownerGraduated = state.homeownerGraduationReport.isHomeownerModeActive,
                        isWealthModeVisible = state.wave5WealthAndFreedom.isWealthModeTabVisible,
                        onSelectMode = { mode -> viewModel.setWorkspaceMode(mode) },
                    )

                    // Floating Gold Capsule OTA Update Banner when GitHub Release is newer (Geist Signature UX)
                    if (latestRelease != null && latestRelease.isNewer) {
                        Surface(
                            shape = CircleShape,
                            color = Brass500,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(CircleShape)
                                .clickable { showOtaUpdateDialog = true },
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.SystemUpdate,
                                        contentDescription = null,
                                        tint = Emerald950,
                                        modifier = Modifier.size(17.dp),
                                    )
                                    Text(
                                        text = "Update ${latestRelease.tagName} ready",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Emerald950,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                Text(
                                    text = "Install →",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Emerald950,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                            }
                        }
                    }
                }
            }
        },
        floatingActionButton = {
            val hideFab = state.activeTab == AppTab.MONEY_TOOLS ||
                state.activeTab == AppTab.BUYER_TOOLS ||
                state.activeTab == AppTab.HOMEOWNER_TOOLS ||
                state.activeTab == AppTab.WEALTH_TOOLS
            if (!hideFab) {
                val isSetAsideFab = state.activeWorkspaceMode == WorkspaceMode.HOMEBUYER ||
                    state.activeWorkspaceMode == WorkspaceMode.WEALTH
                ExtendedFloatingActionButton(
                    onClick = {
                        activeQuickLogType = if (isSetAsideFab) {
                            "HOUSE_DEPOSIT"
                        } else {
                            "EXPENSE"
                        }
                    },
                    icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                    text = {
                        Text(
                            text = if (isSetAsideFab) "Set Aside" else "Add",
                            fontWeight = FontWeight.Bold,
                        )
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                )
            }
        },
        bottomBar = {
            NavigationBar {
                when (state.activeWorkspaceMode) {
                    WorkspaceMode.DAILY_MONEY -> {
                        NavigationBarItem(
                            selected = state.activeTab == AppTab.STANDINGS,
                            onClick = { viewModel.selectTab(AppTab.STANDINGS) },
                            icon = { Icon(Icons.Outlined.Insights, contentDescription = "Today") },
                            label = { Text("Today", maxLines = 1, softWrap = false) },
                        )
                        NavigationBarItem(
                            selected = state.activeTab == AppTab.CHECKBOOK,
                            onClick = { viewModel.selectTab(AppTab.CHECKBOOK) },
                            icon = { Icon(Icons.Outlined.ReceiptLong, contentDescription = "Checkbook") },
                            label = { Text("Checkbook", maxLines = 1, softWrap = false) },
                        )
                        NavigationBarItem(
                            selected = state.activeTab == AppTab.BUDGET,
                            onClick = { viewModel.selectTab(AppTab.BUDGET) },
                            icon = { Icon(Icons.Outlined.AccountBalanceWallet, contentDescription = "Budget") },
                            label = { Text("Budget", maxLines = 1, softWrap = false) },
                        )
                        NavigationBarItem(
                            selected = state.activeTab == AppTab.MONEY_TOOLS,
                            onClick = { viewModel.selectTab(AppTab.MONEY_TOOLS) },
                            icon = { Icon(Icons.Outlined.AutoFixHigh, contentDescription = "Tools") },
                            label = { Text("Tools", maxLines = 1, softWrap = false) },
                        )
                    }
                    WorkspaceMode.HOMEOWNER -> {
                        NavigationBarItem(
                            selected = state.activeTab == AppTab.HOMEOWNER_EQUITY,
                            onClick = { viewModel.selectTab(AppTab.HOMEOWNER_EQUITY) },
                            icon = { Icon(Icons.Outlined.HomeWork, contentDescription = "My Home") },
                            label = { Text("My Home", maxLines = 1, softWrap = false) },
                        )
                        NavigationBarItem(
                            selected = state.activeTab == AppTab.HOMEOWNER_ESCROW_TAX,
                            onClick = { viewModel.selectTab(AppTab.HOMEOWNER_ESCROW_TAX) },
                            icon = { Icon(Icons.Outlined.AccountBalance, contentDescription = "Escrow & Tax") },
                            label = { Text("Escrow & Tax", maxLines = 1, softWrap = false) },
                        )
                        NavigationBarItem(
                            selected = state.activeTab == AppTab.HOMEOWNER_CAPEX_VAULT,
                            onClick = { viewModel.selectTab(AppTab.HOMEOWNER_CAPEX_VAULT) },
                            icon = { Icon(Icons.Outlined.Savings, contentDescription = "Upkeep & Basis") },
                            label = { Text("Upkeep", maxLines = 1, softWrap = false) },
                        )
                        NavigationBarItem(
                            selected = state.activeTab == AppTab.HOMEOWNER_TOOLS,
                            onClick = { viewModel.selectTab(AppTab.HOMEOWNER_TOOLS) },
                            icon = { Icon(Icons.Outlined.Calculate, contentDescription = "Tools") },
                            label = { Text("Tools", maxLines = 1, softWrap = false) },
                        )
                    }
                    WorkspaceMode.HOMEBUYER -> {
                        NavigationBarItem(
                            selected = state.activeTab == AppTab.HOME_FUND,
                            onClick = { viewModel.selectTab(AppTab.HOME_FUND) },
                            icon = { Icon(Icons.Outlined.Savings, contentDescription = "1. Save") },
                            label = { Text("1. Save", maxLines = 1, softWrap = false) },
                        )
                        NavigationBarItem(
                            selected = state.activeTab == AppTab.PRE_APPROVAL,
                            onClick = { viewModel.selectTab(AppTab.PRE_APPROVAL) },
                            icon = { Icon(Icons.Outlined.VerifiedUser, contentDescription = "2. Ready") },
                            label = { Text("2. Ready", maxLines = 1, softWrap = false) },
                        )
                        NavigationBarItem(
                            selected = state.activeTab == AppTab.HOUSE_HUNT,
                            onClick = { viewModel.selectTab(AppTab.HOUSE_HUNT) },
                            icon = { Icon(Icons.Outlined.LocationCity, contentDescription = "3. Hunt") },
                            label = { Text("3. Hunt", maxLines = 1, softWrap = false) },
                        )
                        NavigationBarItem(
                            selected = state.activeTab == AppTab.MORTGAGE,
                            onClick = { viewModel.selectTab(AppTab.MORTGAGE) },
                            icon = { Icon(Icons.Outlined.AccountBalance, contentDescription = "4. Close") },
                            label = { Text("4. Close", maxLines = 1, softWrap = false) },
                        )
                        NavigationBarItem(
                            selected = state.activeTab == AppTab.BUYER_TOOLS || state.activeTab == AppTab.SIMULATOR,
                            onClick = { viewModel.selectTab(AppTab.BUYER_TOOLS) },
                            icon = { Icon(Icons.Outlined.Calculate, contentDescription = "Tools") },
                            label = { Text("Tools", maxLines = 1, softWrap = false) },
                        )
                    }
                    WorkspaceMode.WEALTH -> {
                        NavigationBarItem(
                            selected = state.activeTab == AppTab.WEALTH_OVERVIEW,
                            onClick = { viewModel.selectTab(AppTab.WEALTH_OVERVIEW) },
                            icon = { Icon(Icons.Outlined.AutoGraph, contentDescription = "Overview") },
                            label = { Text("Overview", maxLines = 1, softWrap = false) },
                        )
                        NavigationBarItem(
                            selected = state.activeTab == AppTab.WEALTH_WATERFALL,
                            onClick = { viewModel.selectTab(AppTab.WEALTH_WATERFALL) },
                            icon = { Icon(Icons.Outlined.Savings, contentDescription = "Waterfall") },
                            label = { Text("Waterfall", maxLines = 1, softWrap = false) },
                        )
                        NavigationBarItem(
                            selected = state.activeTab == AppTab.WEALTH_TIMELINE,
                            onClick = { viewModel.selectTab(AppTab.WEALTH_TIMELINE) },
                            icon = { Icon(Icons.Outlined.Timeline, contentDescription = "Timeline") },
                            label = { Text("Timeline", maxLines = 1, softWrap = false) },
                        )
                        NavigationBarItem(
                            selected = state.activeTab == AppTab.WEALTH_TOOLS,
                            onClick = { viewModel.selectTab(AppTab.WEALTH_TOOLS) },
                            icon = { Icon(Icons.Outlined.Calculate, contentDescription = "Optimizers") },
                            label = { Text("Optimizers", maxLines = 1, softWrap = false) },
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            AnimatedVisibility(visible = state.cloudState.statusBanner.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                    ) {
                        Text(
                            text = state.cloudState.statusBanner,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = { viewModel.dismissBanner() },
                            modifier = Modifier.size(30.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Dismiss",
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                when (state.activeTab) {
                    AppTab.STANDINGS -> StandingsAndAccountsScreen(
                        state = state,
                        viewModel = viewModel,
                        onOpenGoogleHub = { tab -> googleHubSubTab = tab },
                        onOpenSetAside = { activeQuickLogType = "HOUSE_DEPOSIT" },
                        onOpenCoachWithPrompt = { prompt ->
                            if (!prompt.isNullOrBlank()) viewModel.askMoneyCoach(prompt)
                            showCoachSheet = true
                        },
                        onOpenScanner = { mode -> activeScannerMode = mode },
                    )
                    AppTab.CHECKBOOK -> CheckbookScreen(
                        state = state,
                        viewModel = viewModel,
                        onOpenQuickLog = { activeQuickLogType = it },
                        onOpenReceiptScanner = { activeScannerMode = "RECEIPT" },
                        onOpenMoneyCoach = { showCoachSheet = true },
                    )
                    AppTab.BUDGET -> BudgetScreen(
                        state = state,
                        viewModel = viewModel,
                        onOpenQuickLog = { activeQuickLogType = it },
                    )
                    AppTab.MONEY_TOOLS -> MoneyToolsHubScreen(
                        state = state,
                        viewModel = viewModel,
                        onOpenGoogleHub = { tab -> googleHubSubTab = tab },
                        onOpenSetAside = { activeQuickLogType = "HOUSE_DEPOSIT" },
                        onOpenCoachWithPrompt = { prompt ->
                            if (!prompt.isNullOrBlank()) viewModel.askMoneyCoach(prompt)
                            showCoachSheet = true
                        },
                        onOpenScanner = { mode -> activeScannerMode = mode },
                    )
                    AppTab.HOME_FUND -> HouseFundScreen(
                        state = state,
                        viewModel = viewModel,
                        onOpenQuickDeposit = { activeQuickLogType = "HOUSE_DEPOSIT" },
                    )
                    AppTab.PRE_APPROVAL -> PreApprovalStageScreen(
                        state = state,
                        viewModel = viewModel,
                    )
                    AppTab.HOUSE_HUNT -> HouseHuntStageScreen(
                        state = state,
                        viewModel = viewModel,
                    )
                    AppTab.MORTGAGE -> MortgageScreen(
                        state = state,
                        viewModel = viewModel,
                        onOpenLoanEstimateScanner = { activeScannerMode = "LOAN_ESTIMATE" },
                    )
                    AppTab.HOMEOWNER_EQUITY -> com.geist.homekey.ui.components.HomeownerEquityStageScreen(
                        state = state,
                        viewModel = viewModel,
                    )
                    AppTab.HOMEOWNER_ESCROW_TAX -> com.geist.homekey.ui.components.HomeownerEscrowTaxStageScreen(
                        state = state,
                        viewModel = viewModel,
                    )
                    AppTab.HOMEOWNER_CAPEX_VAULT -> com.geist.homekey.ui.components.HomeownerCapExVaultStageScreen(
                        state = state,
                        viewModel = viewModel,
                    )
                    AppTab.BUYER_TOOLS, AppTab.HOMEOWNER_TOOLS -> BuyerToolsHubScreen(
                        state = state,
                        viewModel = viewModel,
                        onOpenLoanEstimateScanner = { activeScannerMode = "LOAN_ESTIMATE" },
                    )
                    AppTab.SIMULATOR -> SimulatorScreen(
                        state = state,
                        viewModel = viewModel,
                    )
                    AppTab.WEALTH_OVERVIEW -> com.geist.homekey.ui.components.WealthOverviewScreen(
                        state = state,
                        viewModel = viewModel,
                    )
                    AppTab.WEALTH_WATERFALL -> com.geist.homekey.ui.components.WealthWaterfallScreen(
                        state = state,
                        viewModel = viewModel,
                    )
                    AppTab.WEALTH_TIMELINE -> com.geist.homekey.ui.components.WealthTimelineScreen(
                        state = state,
                        viewModel = viewModel,
                    )
                    AppTab.WEALTH_TOOLS -> com.geist.homekey.ui.components.WealthToolsScreen(
                        state = state,
                        viewModel = viewModel,
                    )
                }
            }
        }
    }

    if (googleHubSubTab != null) {
        GoogleHubSheet(
            state = state,
            viewModel = viewModel,
            initialSubTab = googleHubSubTab ?: "accounts",
            onDismiss = { googleHubSubTab = null },
        )
    }

    if (showCloudVaultSheet) {
        CloudVaultSheet(
            state = state,
            viewModel = viewModel,
            onOpenOtaDialog = {
                showCloudVaultSheet = false
                showOtaUpdateDialog = true
            },
            onOpenGoogleHub = {
                showCloudVaultSheet = false
                googleHubSubTab = "accounts"
            },
            onDismiss = { showCloudVaultSheet = false },
        )
    }

    if (showOtaUpdateDialog) {
        OtaAutoUpdateDialog(
            state = state,
            viewModel = viewModel,
            onDismiss = { showOtaUpdateDialog = false },
        )
    }

    if (activeQuickLogType != null) {
        QuickLogBottomSheet(
            initialType = activeQuickLogType ?: "EXPENSE",
            state = state,
            onDismiss = { activeQuickLogType = null },
            onSubmit = { type, title, amount, catId, dateIso, note, sourceType ->
                viewModel.logTransaction(
                    type = type,
                    title = title,
                    amount = amount,
                    categoryId = catId,
                    dateIso = dateIso,
                    note = note,
                    depositSourceType = sourceType,
                )
                activeQuickLogType = null
            },
        )
    }

    if (activeScannerMode != null) {
        com.geist.homekey.ui.components.CameraOcrScannerSheet(
            initialMode = activeScannerMode ?: "RECEIPT",
            categories = state.categories,
            onDismiss = { activeScannerMode = null },
            onLogScannedReceipt = { merchant, amt, catId, dateIso, receiptPath, note, rawOcrText ->
                viewModel.logScannedReceiptTransaction(
                    merchantTitle = merchant,
                    amount = amt,
                    categoryId = catId,
                    dateIso = dateIso,
                    receiptPath = receiptPath,
                    note = note,
                    rawOcrText = rawOcrText,
                )
            },
            onLoadScannedLoanEstimate = { parsedLe ->
                viewModel.applyScannedLoanEstimateToQuoteChecker(parsedLe)
            },
        )
    }

    if (showCoachSheet) {
        com.geist.homekey.ui.components.AiMoneyCoachBottomSheet(
            state = state,
            viewModel = viewModel,
            onDismiss = { showCoachSheet = false },
        )
    }
}

@Composable
private fun HeaderCircleAction(
    icon: ImageVector,
    contentDescription: String,
    highlightGold: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        shape = CircleShape,
        color = if (highlightGold) Brass500 else MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (highlightGold) Emerald950 else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun OtaAutoUpdateDialog(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var repoInput by remember(state.settings["githubRepoSlug"]) {
        mutableStateOf(
            state.settings["githubRepoSlug"]?.takeIf { it.isNotBlank() }
                ?: AppUpdater.DEFAULT_REPO
        )
    }
    val cloud = state.cloudState
    val latest = cloud.latestRelease
    val isDownloading = cloud.updateDownloadProgress != null

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(30.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        title = {
            Text(
                text = "App Updates",
                fontWeight = FontWeight.ExtraBold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Text(
                        text = "Installed: v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }

                Text(
                    text = "Installs signed updates directly while keeping all your linked accounts and history intact.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                OutlinedTextField(
                    value = repoInput,
                    onValueChange = { repoInput = it },
                    label = { Text("GitHub Repo (owner/repo)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                if (cloud.updateStatusMessage.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                    ) {
                        Text(
                            text = cloud.updateStatusMessage,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }

                if (latest != null && latest.isNewer && latest.releaseNotes.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                    ) {
                        Text(
                            text = "What's new in ${latest.tagName}:\n${latest.releaseNotes}",
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (cloud.updateDownloadProgress != null) {
                    LinearProgressIndicator(
                        progress = { cloud.updateDownloadProgress / 100f },
                        strokeCap = StrokeCap.Round,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp),
                    )
                    Text(
                        text = "${cloud.updateDownloadProgress}% downloaded",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                if (latest != null && latest.isNewer && latest.apkDownloadUrl.isNotBlank()) {
                    Button(
                        onClick = { viewModel.downloadAndInstallUpdate(latest) },
                        enabled = !isDownloading,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Brass500,
                            contentColor = Emerald950,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = if (isDownloading) "Downloading ${latest.tagName}..." else "⬇  Download & Install ${latest.tagName}",
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                } else if (cloud.pendingInstallApkPath.isNotBlank() && AppUpdater.canInstallPackagesDirectly(context)) {
                    Button(
                        onClick = { viewModel.resumePendingApkInstall() },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Brass500,
                            contentColor = Emerald950,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Finish Installing Update",
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                }

                OutlinedButton(
                    onClick = {
                        viewModel.refreshLinkedBankFeeds(silent = false)
                        viewModel.fetchLiveMortgageRates(applyImmediately = true, silent = false)
                    },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Sync Accounts & Mortgage Rates")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    viewModel.saveSetting("githubRepoSlug", repoInput.trim())
                    viewModel.checkForAppUpdate(repoOverride = repoInput.trim(), silent = false)
                },
                enabled = !cloud.updateChecking && !isDownloading,
                shape = CircleShape,
            ) {
                Text(if (cloud.updateChecking) "Checking..." else "Check Updates")
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    viewModel.saveSetting("githubRepoSlug", repoInput.trim())
                    onDismiss()
                }
            ) {
                Text("Close")
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun QuickLogBottomSheet(
    initialType: String,
    state: HomeKeyUiState,
    onDismiss: () -> Unit,
    onSubmit: (String, String, Double, String, String, String, String) -> Unit,
) {
    var type by remember { mutableStateOf(initialType) }
    var amountText by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var dateIso by remember { mutableStateOf(LocalDate.now().toString()) }
    var selectedCatId by remember {
        mutableStateOf(
            state.categories.firstOrNull { it.id == "cat_groceries" }?.id
                ?: state.categories.firstOrNull()?.id
                ?: "cat_groceries"
        )
    }
    var depositSource by remember { mutableStateOf("MONTHLY_CONTRIBUTION") }
    var naturalPhrase by remember { mutableStateOf("") }
    val voiceSpeechLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == android.app.Activity.RESULT_OK) {
            val spoken = res.data
                ?.getStringArrayListExtra(android.speech.RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                .orEmpty()
                .trim()
            if (spoken.isNotBlank()) {
                val cmd = com.geist.homekey.domain.FlagshipV64Engine.parseSpokenVoiceCommand(
                    transcript = spoken,
                    categories = state.categories,
                )
                if (cmd.isReadyToCommitTx) {
                    type = cmd.txType
                    amountText = cmd.amountDollars.toString()
                    title = cmd.cleanMerchantOrTitle
                    if (cmd.txType == "EXPENSE") selectedCatId = cmd.categoryId
                } else {
                    naturalPhrase = spoken
                }
            }
        }
    }
    val parsedPhrase = remember(naturalPhrase, state.categories) {
        com.geist.homekey.domain.CashFlowIntelligenceV3Engine.parseNaturalQuickPhrase(
            phrase = naturalPhrase,
            categories = state.categories,
        )
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = when (type) {
                        "HOUSE_DEPOSIT" -> "Set Money Aside"
                        "INCOME" -> "Add Income"
                        else -> "Add Expense"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                )
                androidx.compose.material3.FilledTonalButton(
                    onClick = {
                        val intent = android.content.Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(
                                android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
                            )
                            putExtra(android.speech.RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                            putExtra(
                                android.speech.RecognizerIntent.EXTRA_PROMPT,
                                "Say e.g. \"38 dollars and 50 cents at Wawa for gas\"",
                            )
                        }
                        runCatching { voiceSpeechLauncher.launch(intent) }
                    },
                ) {
                    Text("🎙 Voice", fontWeight = FontWeight.Bold)
                }
            }

            // v3.0 / v6.4 Instant Voice / Natural-Phrase Quick Fill
            OutlinedTextField(
                value = naturalPhrase,
                onValueChange = { naturalPhrase = it },
                label = { Text("Instant Phrase or Voice (e.g. \"42.50 Wegmans\" or \"check 1045 185 electric\")") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            if (parsedPhrase != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = parsedPhrase.parsedSummary,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(
                                onClick = {
                                    type = parsedPhrase.type
                                    amountText = parsedPhrase.amount.toString()
                                    title = parsedPhrase.cleanTitle
                                    if (parsedPhrase.type == "EXPENSE") selectedCatId = parsedPhrase.categoryId
                                    if (parsedPhrase.checkNumberNote.isNotBlank()) note = parsedPhrase.checkNumberNote
                                    naturalPhrase = ""
                                }
                            ) {
                                Text("Fill")
                            }
                            Button(
                                onClick = {
                                    onSubmit(
                                        parsedPhrase.type,
                                        parsedPhrase.cleanTitle,
                                        parsedPhrase.amount,
                                        parsedPhrase.categoryId,
                                        dateIso,
                                        parsedPhrase.checkNumberNote.ifBlank { note },
                                        depositSource,
                                    )
                                },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Brass500,
                                    contentColor = Emerald950,
                                ),
                            ) {
                                Text("Log Now", fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "EXPENSE" to "Expense",
                    "HOUSE_DEPOSIT" to "Set Aside",
                    "INCOME" to "Income",
                ).forEach { (k, label) ->
                    FilterChip(
                        selected = type == k,
                        onClick = { type = k },
                        label = { Text(label) },
                    )
                }
            }

            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it },
                label = { Text("Amount ($)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            val quickChips = if (type == "EXPENSE") {
                listOf(10, 25, 50, 100, 250)
            } else {
                listOf(100, 250, 500, 1000, 1500)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                quickChips.forEach { addAmt ->
                    AssistChip(
                        onClick = {
                            val cur = amountText.toDoubleOrNull() ?: 0.0
                            val sum = cur + addAmt
                            amountText = if (sum % 1.0 == 0.0) sum.toInt().toString() else sum.toString()
                        },
                        label = { Text("+$${addAmt}") },
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = {
                    Text(
                        when (type) {
                            "HOUSE_DEPOSIT" -> "Label (e.g. Payday set-aside)"
                            "INCOME" -> "Source (e.g. Paycheck)"
                            else -> "Where / What (e.g. Groceries, Electric)"
                        }
                    )
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            if (type == "EXPENSE") {
                Text("Category", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    state.categories.forEach { cat ->
                        FilterChip(
                            selected = selectedCatId == cat.id,
                            onClick = { selectedCatId = cat.id },
                            label = { Text(cat.name) },
                        )
                    }
                }
            } else if (type == "HOUSE_DEPOSIT") {
                Text("Type", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "MONTHLY_CONTRIBUTION" to "Regular Set-Aside",
                        "BUDGET_SWEEP" to "Leftover Budget",
                        "WINDFALL" to "Bonus / Refund",
                        "HYSA_INTEREST" to "Interest",
                    ).forEach { (k, lbl) ->
                        FilterChip(
                            selected = depositSource == k,
                            onClick = { depositSource = k },
                            label = { Text(lbl) },
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = dateIso,
                    onValueChange = { dateIso = it },
                    label = { Text("Date") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Check # or memo") },
                    singleLine = true,
                    modifier = Modifier.weight(1.25f),
                )
            }

            Spacer(Modifier.height(4.dp))
            Button(
                onClick = {
                    val parsed = amountText.toDoubleOrNull() ?: 0.0
                    if (parsed > 0.0) {
                        onSubmit(type, title, parsed, selectedCatId, dateIso, note, depositSource)
                    }
                },
                enabled = (amountText.toDoubleOrNull() ?: 0.0) > 0.0,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = when (type) {
                        "HOUSE_DEPOSIT" -> "Save Set-Aside"
                        "INCOME" -> "Save Income"
                        else -> "Save Entry"
                    },
                    fontWeight = FontWeight.ExtraBold,
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun WorkspaceModeSwitcherBar(
    activeMode: WorkspaceMode,
    isHomeownerGraduated: Boolean,
    isWealthModeVisible: Boolean,
    onSelectMode: (WorkspaceMode) -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = CircleShape,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
        ) {
            WorkspaceModePill(
                label = "Daily Money",
                icon = Icons.Outlined.AccountBalanceWallet,
                selected = activeMode == WorkspaceMode.DAILY_MONEY,
                onClick = { onSelectMode(WorkspaceMode.DAILY_MONEY) },
                modifier = Modifier.weight(1f),
            )
            if (isHomeownerGraduated) {
                WorkspaceModePill(
                    label = "Homeowner",
                    icon = Icons.Outlined.HomeWork,
                    selected = activeMode == WorkspaceMode.HOMEOWNER || activeMode == WorkspaceMode.HOMEBUYER,
                    onClick = { onSelectMode(WorkspaceMode.HOMEOWNER) },
                    modifier = Modifier.weight(1f),
                )
            } else {
                WorkspaceModePill(
                    label = "Homebuyer",
                    icon = Icons.Outlined.HomeWork,
                    selected = activeMode == WorkspaceMode.HOMEBUYER,
                    onClick = { onSelectMode(WorkspaceMode.HOMEBUYER) },
                    modifier = Modifier.weight(1f),
                )
            }
            if (isWealthModeVisible || activeMode == WorkspaceMode.WEALTH) {
                WorkspaceModePill(
                    label = "Wealth",
                    icon = Icons.Outlined.AutoGraph,
                    selected = activeMode == WorkspaceMode.WEALTH,
                    onClick = { onSelectMode(WorkspaceMode.WEALTH) },
                    modifier = Modifier.weight(0.88f),
                )
            }
        }
    }
}

@Composable
private fun WorkspaceModePill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = if (selected) Emerald800 else Color.Transparent,
        shape = CircleShape,
        modifier = modifier
            .clip(CircleShape)
            .clickable(onClick = onClick),
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) Brass400 else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(15.dp),
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

