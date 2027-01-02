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
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ChevronLeft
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
    val isToolsOrDeepScreen = state.activeTab !in setOf(
        AppTab.STANDINGS,
        AppTab.CHECKBOOK,
        AppTab.BUDGET,
        AppTab.HOME_FUND,
    )
    val isInToolsDrawer = state.activeTab in setOf(
        AppTab.MONEY_TOOLS,
        AppTab.BUYER_TOOLS,
        AppTab.HOMEOWNER_TOOLS,
        AppTab.WEALTH_OVERVIEW,
        AppTab.WEALTH_WATERFALL,
        AppTab.WEALTH_TIMELINE,
        AppTab.WEALTH_TOOLS,
    )
    val topScreenTitle = when (state.activeTab) {
        AppTab.STANDINGS -> "Overview"
        AppTab.CHECKBOOK -> "Checkbook"
        AppTab.BUDGET -> "Budget"
        AppTab.HOME_FUND -> "House"
        AppTab.PRE_APPROVAL -> "Mortgage Readiness"
        AppTab.HOUSE_HUNT -> "Saved Homes"
        AppTab.MORTGAGE -> "Monthly Payment"
        AppTab.SIMULATOR -> "Savings Simulator"
        AppTab.HOMEOWNER_EQUITY, AppTab.HOMEOWNER_ESCROW_TAX, AppTab.HOMEOWNER_CAPEX_VAULT -> "My Home"
        else -> "All Tools"
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.background,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                ) {
                    val isActivelySyncing =
                        state.cloudState.isSyncing || state.cloudState.isBankSyncing || state.googleHubState.isSyncing
                    val statusDotColor = when {
                        isActivelySyncing -> Color(0xFF3B82F6)
                        state.isOnline -> Color(0xFF10B981)
                        else -> MaterialTheme.colorScheme.outline
                    }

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
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    if (isToolsOrDeepScreen) {
                                        viewModel.selectTab(AppTab.STANDINGS)
                                    }
                                },
                        ) {
                            if (isToolsOrDeepScreen) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    modifier = Modifier.size(34.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Outlined.ChevronLeft,
                                            contentDescription = "Back",
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            } else {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.primary),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.HomeWork,
                                        contentDescription = "HomeKey",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                            ) {
                                Text(
                                    text = topScreenTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(statusDotColor)
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val privacyBlurOn = state.settings["privacyBlurEnabled"] == "true"
                            HeaderCircleAction(
                                icon = if (privacyBlurOn) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (privacyBlurOn) "Show Balances" else "Hide Balances",
                                highlightGold = privacyBlurOn,
                                onClick = {
                                    viewModel.saveSetting("privacyBlurEnabled", (!privacyBlurOn).toString())
                                },
                            )
                            HeaderCircleAction(
                                icon = Icons.Outlined.Apps,
                                contentDescription = "All Tools & Calculators",
                                highlightGold = isInToolsDrawer,
                                onClick = {
                                    if (isInToolsDrawer) {
                                        viewModel.selectTab(AppTab.STANDINGS)
                                    } else {
                                        viewModel.selectTab(AppTab.MONEY_TOOLS)
                                    }
                                },
                            )
                            if (updateAvailable) {
                                HeaderCircleAction(
                                    icon = Icons.Outlined.SystemUpdate,
                                    contentDescription = "Install Update",
                                    highlightGold = true,
                                    onClick = { showOtaUpdateDialog = true },
                                )
                            }
                            HeaderCircleAction(
                                icon = Icons.Outlined.Settings,
                                contentDescription = "Settings & Sync",
                                highlightGold = false,
                                onClick = { showCloudVaultSheet = true },
                            )
                        }
                    }

                    // Clean Tools Category Switcher ONLY when user opens the tucked-away All Tools hub
                    if (isInToolsDrawer) {
                        val activeToolsSuite = when (state.activeTab) {
                            AppTab.BUYER_TOOLS, AppTab.HOMEOWNER_TOOLS -> "HOME_TOOLS"
                            AppTab.WEALTH_OVERVIEW, AppTab.WEALTH_WATERFALL, AppTab.WEALTH_TIMELINE, AppTab.WEALTH_TOOLS -> "WEALTH_TOOLS"
                            else -> "MONEY_TOOLS"
                        }
                        com.geist.homekey.ui.components.CleanSegmentedBar(
                            options = listOf(
                                "MONEY_TOOLS" to "Money Tools",
                                "HOME_TOOLS" to "Home & PA",
                                "WEALTH_TOOLS" to "30-Yr & Wealth",
                            ),
                            selectedKey = activeToolsSuite,
                            onSelect = { key ->
                                when (key) {
                                    "HOME_TOOLS" -> viewModel.selectTab(AppTab.BUYER_TOOLS)
                                    "WEALTH_TOOLS" -> viewModel.selectTab(AppTab.WEALTH_OVERVIEW)
                                    else -> viewModel.selectTab(AppTab.MONEY_TOOLS)
                                }
                            },
                        )
                    }

                    // Compact 1-line OTA Update Pill when a newer GitHub Release is available
                    if (latestRelease != null && latestRelease.isNewer) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showOtaUpdateDialog = true },
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            ) {
                                Text(
                                    text = "Update ${latestRelease.tagName} available",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = "Install →",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                            }
                        }
                    }
                }
            }
        },
        floatingActionButton = {
            if (!isInToolsDrawer) {
                val isHouseTab = state.activeTab in setOf(
                    AppTab.HOME_FUND,
                    AppTab.PRE_APPROVAL,
                    AppTab.HOUSE_HUNT,
                    AppTab.MORTGAGE,
                )
                ExtendedFloatingActionButton(
                    onClick = {
                        activeQuickLogType = if (isHouseTab) "HOUSE_DEPOSIT" else "EXPENSE"
                    },
                    icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                    text = {
                        Text(
                            text = if (isHouseTab) "Set Aside" else "Log",
                            fontWeight = FontWeight.Bold,
                        )
                    },
                    shape = CircleShape,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                )
            }
        },
        bottomBar = {
            val houseRelatedTabs = setOf(
                AppTab.HOME_FUND,
                AppTab.PRE_APPROVAL,
                AppTab.HOUSE_HUNT,
                AppTab.MORTGAGE,
                AppTab.SIMULATOR,
                AppTab.HOMEOWNER_EQUITY,
                AppTab.HOMEOWNER_ESCROW_TAX,
                AppTab.HOMEOWNER_CAPEX_VAULT,
            )
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                tonalElevation = 0.dp,
            ) {
                NavigationBarItem(
                    selected = state.activeTab == AppTab.STANDINGS,
                    onClick = { viewModel.selectTab(AppTab.STANDINGS) },
                    icon = { Icon(Icons.Outlined.Insights, contentDescription = "Overview") },
                    label = { Text("Overview", maxLines = 1, softWrap = false) },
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
                    selected = state.activeTab in houseRelatedTabs,
                    onClick = { viewModel.selectTab(AppTab.HOME_FUND) },
                    icon = { Icon(Icons.Outlined.HomeWork, contentDescription = "House") },
                    label = { Text("House", maxLines = 1, softWrap = false) },
                )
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

