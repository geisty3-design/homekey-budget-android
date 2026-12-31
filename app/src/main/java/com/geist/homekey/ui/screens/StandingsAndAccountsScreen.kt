package com.geist.homekey.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.TrendingDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.geist.homekey.autopilot.PixelBankAlertListenerService
import com.geist.homekey.data.FinancialAccountEntity
import com.geist.homekey.network.LiveBankConnectorClient
import com.geist.homekey.network.PlaidLinkedItem
import com.geist.homekey.ui.AppTab
import com.geist.homekey.ui.HomeKeyUiState
import com.geist.homekey.ui.HomeKeyViewModel
import com.geist.homekey.ui.components.PlaidLinkWebViewDialog
import com.geist.homekey.ui.theme.AmberWarn
import com.geist.homekey.ui.theme.Brass400
import com.geist.homekey.ui.theme.Brass500
import com.geist.homekey.ui.theme.CoralWarn
import com.geist.homekey.ui.theme.Emerald500
import com.geist.homekey.ui.theme.Emerald800
import com.geist.homekey.ui.theme.Emerald950
import com.geist.homekey.ui.theme.MoneyFormat
import java.util.Locale

@Composable
fun StandingsAndAccountsScreen(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
    onOpenGoogleHub: (String) -> Unit = {},
    onOpenSetAside: () -> Unit = {},
    onOpenCoachWithPrompt: (String?) -> Unit = {},
    onOpenScanner: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val report = state.whereIStand

    var showPlaidConnectDialog by remember { mutableStateOf(false) }
    var showImportStatementDialog by remember { mutableStateOf(false) }
    var editingAccount by remember { mutableStateOf<FinancialAccountEntity?>(null) }
    var showAddAccountDialog by remember { mutableStateOf(false) }
    val pinnedOverview = state.settings["pinnedOverviewSection"]
    var overviewSection by remember {
        mutableStateOf(
            pinnedOverview?.takeIf { it in setOf("SNAPSHOT", "ORGANIZATIONS") } ?: "SNAPSHOT"
        )
    }
    var appliedInitialOverviewPin by remember { mutableStateOf(!pinnedOverview.isNullOrBlank()) }

    androidx.compose.runtime.LaunchedEffect(pinnedOverview) {
        if (!appliedInitialOverviewPin && !pinnedOverview.isNullOrBlank()) {
            overviewSection = if (pinnedOverview == "ORGANIZATIONS") "ORGANIZATIONS" else "SNAPSHOT"
            appliedInitialOverviewPin = true
        }
    }

    androidx.compose.runtime.LaunchedEffect(state.requestedSectionKey) {
        val req = state.requestedSectionKey
        if (!req.isNullOrBlank()) {
            if (req == "ORGANIZATIONS") {
                overviewSection = "ORGANIZATIONS"
                appliedInitialOverviewPin = true
                viewModel.consumeRequestedSection()
            } else if (req in setOf("SNAPSHOT", "DASHBOARD", "GUARDRAILS")) {
                overviewSection = "SNAPSHOT"
                appliedInitialOverviewPin = true
                viewModel.consumeRequestedSection()
            }
        }
    }

    val organizationSections = remember(state.financialAccounts, state.diamondScope.diamondOnlyMode) {
        com.geist.homekey.domain.OrganizationSectionEngine.groupAccountsByOrganization(
            accounts = state.financialAccounts,
            diamondOnlyMode = state.diamondScope.diamondOnlyMode,
        )
    }

    var hasNotifPermission by remember {
        mutableStateOf(PixelBankAlertListenerService.isNotificationAccessGranted(context))
    }

    val linkedPlaidItems = remember(state.settings["plaidLinkedItemsJson"]) {
        LiveBankConnectorClient.parseSavedPlaidItems(state.settings["plaidLinkedItemsJson"])
    }
    val hasPendingChromePlaidSession = !state.settings["plaidPendingLinkToken"].isNullOrBlank()

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasNotifPermission = PixelBankAlertListenerService.isNotificationAccessGranted(context)
                // If user completed an OAuth bank login via Plaid Hosted Link in Chrome, claim it automatically!
                viewModel.tryClaimPendingChromePlaidSession(silent = true)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Statement import configuration staged before opening Android file picker
    var stagedAccountId by remember { mutableStateOf<String?>("NEW") }
    var stagedInstName by remember { mutableStateOf("Chase") }
    var stagedAcctName by remember { mutableStateOf("Primary Checking") }
    var stagedAcctType by remember { mutableStateOf("CHECKING") }
    var stagedClearSample by remember { mutableStateOf(true) }

    val statementPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.importBankStatementFromUri(
                uri = uri,
                targetAccountId = stagedAccountId.takeIf { it != "NEW" },
                newInstitutionName = stagedInstName,
                newAccountName = stagedAcctName,
                newAccountType = stagedAcctType,
                clearSampleDataFirst = stagedClearSample,
            )
        }
    }

    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        // 1. Hero "Where I Stand" Net Worth & Liquid Cash Card
        item {
            com.geist.homekey.ui.components.PhotoHeroCard(
                imageRes = com.geist.homekey.R.drawable.photo_hero_keys,
                contentDescription = "Brass house keys on emerald marble",
                scrimTopAlpha = 0.44f,
                scrimBottomAlpha = 0.90f,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 20.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        com.geist.homekey.ui.components.DataSourcePill(
                            isLiveLinked = linkedPlaidItems.isNotEmpty(),
                        )
                        if (linkedPlaidItems.isNotEmpty()) {
                            Surface(
                                color = Color.White.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(999.dp),
                                onClick = { viewModel.refreshLinkedBankFeeds(silent = false) },
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Refresh,
                                        contentDescription = "Sync Plaid",
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = if (state.cloudState.isBankSyncing) "Syncing…" else "Sync",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    Text(
                        text = "DAILY MONEY SNAPSHOT",
                        style = MaterialTheme.typography.labelMedium,
                        color = Brass400,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "${MoneyFormat.maskableWhole(report.totalLiquidCash, privacyBlur)} Liquid Cash",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                    )

                    Spacer(Modifier.height(14.dp))

                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        StandingsHeroMetric(
                            label = "Safe Today",
                            value = "${MoneyFormat.maskableWhole(state.monthlyBudget.dailySafeAllowance, privacyBlur)}/day",
                            sub = "${state.monthlyBudget.daysRemainingInMonth}d left in mo",
                        )
                        StandingsHeroMetric(
                            label = "Balances Owed",
                            value = MoneyFormat.maskableWhole(report.totalDebt, privacyBlur),
                            sub = if (report.creditUtilizationPercent > 0) "${String.format(Locale.US, "%.0f%%", report.creditUtilizationPercent)} card use" else "Tracked",
                        )
                        StandingsHeroMetric(
                            label = "Net Worth",
                            value = MoneyFormat.maskableWhole(report.netWorth, privacyBlur),
                            sub = "Readiness ${report.readinessScore}/100",
                            highlightBrass = true,
                        )
                    }
                }
            }
        }

        // Active Payday Routine Banner (renders only when a real Diamond paycheck just landed)
        if (state.paydayRoutineReport.isActiveBanner) {
            item {
                com.geist.homekey.ui.components.PaydayRoutineBannerCard(
                    state = state,
                    viewModel = viewModel,
                )
            }
        }

        // Clean 2-Pill Switcher: Dashboard vs. Banks & Accounts
        item {
            val effectivePinnedOverview =
                pinnedOverview?.takeIf { it in setOf("SNAPSHOT", "ORGANIZATIONS") } ?: "SNAPSHOT"
            com.geist.homekey.ui.components.ScreenSectionPillBar(
                options = listOf(
                    com.geist.homekey.ui.components.SectionPillOption("SNAPSHOT", "Dashboard"),
                    com.geist.homekey.ui.components.SectionPillOption(
                        key = "ORGANIZATIONS",
                        label = "Banks & Accounts",
                        badgeText = "${organizationSections.size}",
                    ),
                ),
                selectedKey = overviewSection,
                onSelect = { overviewSection = it },
                pinnedKey = effectivePinnedOverview,
                onPinDefault = { opt ->
                    viewModel.pinDefaultSubSection("pinnedOverviewSection", opt.key, "Today -> ${opt.label}")
                },
            )
        }

        // ====================================================================
        // SECTION 1: DASHBOARD (7-Day Pulse + Quick Spend Check + Clean Shortcuts)
        // ====================================================================
        if (overviewSection == "SNAPSHOT") {
            item {
                com.geist.homekey.ui.components.ThreeAccountQuickLaunchBannerCard(
                    state = state,
                    viewModel = viewModel,
                )
            }

            item {
                com.geist.homekey.ui.components.WeeklyMoneyPulseCard(state = state)
            }

            item {
                com.geist.homekey.ui.components.CanIBuyThisGuardrailAndCoolingOffCard(
                    state = state,
                    viewModel = viewModel,
                )
            }

            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(16.dp),
                    ) {
                        Text(
                            text = "Need a Calculator or Homebuyer Step?",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Specialized checkbook utilities live in Tools, and your 4-step PA house-buying plan lives in Homebuyer mode at the top.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            FilledTonalButton(
                                onClick = { viewModel.selectTab(AppTab.MONEY_TOOLS) },
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("Money Tools", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = {
                                    viewModel.setWorkspaceMode(com.geist.homekey.ui.WorkspaceMode.HOMEBUYER)
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("Homebuyer (${report.readinessScore}/100)", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }

        // ====================================================================
        // SECTION 2: BANKS & ACCOUNTS (Each Financial Organization Separated!)
        // ====================================================================
        if (overviewSection == "ORGANIZATIONS") {
            item {
                com.geist.homekey.ui.components.DiamondGuardrailShieldCard(
                    state = state,
                    viewModel = viewModel,
                )
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(18.dp),
                    ) {
                        Text(
                            text = "Connect & Sync Organizations",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = if (linkedPlaidItems.isNotEmpty()) {
                                "Connected via Plaid: ${linkedPlaidItems.joinToString { it.institutionName }}"
                            } else {
                                "Connect your Diamond account to keep balances and your checkbook updated automatically."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Button(
                                onClick = { showPlaidConnectDialog = true },
                                enabled = !state.cloudState.isBankSyncing,
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Outlined.Link, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (linkedPlaidItems.isNotEmpty()) "Plaid (${linkedPlaidItems.size})" else "Connect Bank",
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            FilledTonalButton(
                                onClick = { showImportStatementDialog = true },
                                enabled = !state.cloudState.isBankSyncing,
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Outlined.FileUpload, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Import File")
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    PixelBankAlertListenerService.openNotificationAccessSettings(context)
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.NotificationsActive,
                                    contentDescription = null,
                                    tint = if (hasNotifPermission) Emerald500 else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(if (hasNotifPermission) "Wallet Capture ON" else "Wallet Capture")
                            }
                            OutlinedButton(
                                onClick = {
                                    if (state.googleAccounts.isEmpty()) {
                                        onOpenGoogleHub("accounts")
                                    } else {
                                        viewModel.scanGmailForBankTransactions()
                                    }
                                },
                                enabled = !state.cloudState.isBankSyncing,
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Outlined.Email, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(if (state.googleAccounts.isEmpty()) "Connect Gmail" else "Scan Gmail (${state.googleAccounts.size})")
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        Text(
                            text = "Financial Organizations (${organizationSections.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "${state.financialAccounts.size} total account(s) separated by institution",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TextButton(onClick = { showAddAccountDialog = true }) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add Account")
                    }
                }
            }

            if (organizationSections.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "No financial organizations added yet. Tap Connect Bank above to link Diamond Credit Union via Plaid, or tap Add Account.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(18.dp),
                        )
                    }
                }
            } else {
                items(organizationSections, key = { it.organizationKey }) { orgSection ->
                    com.geist.homekey.ui.components.FinancialOrganizationSectionCard(
                        section = orgSection,
                        diamondOnlyMode = state.diamondScope.diamondOnlyMode,
                        privacyBlur = privacyBlur,
                        onEditAccount = { editingAccount = it },
                        onToggleAccountInclude = { acctId, include ->
                            viewModel.toggleAccountIncludeInBudget(acctId, include)
                        },
                    )
                }
            }
        }

        item { Spacer(Modifier.height(84.dp)) }
    }

    // Official Plaid Configuration & Multi-Bank Management Dialog
    if (showPlaidConnectDialog) {
        PlaidConnectDialog(
            state = state,
            linkedItems = linkedPlaidItems,
            hasPendingChromeSession = hasPendingChromePlaidSession,
            onDismiss = { showPlaidConnectDialog = false },
            onOpenPlaidDashboard = {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse("https://dashboard.plaid.com/developers/keys"))
                )
            },
            onLaunchPlaidLink = { env, clientId, secret ->
                showPlaidConnectDialog = false
                viewModel.launchInAppPlaidLink(env, clientId, secret)
            },
            onQuickLinkSandboxDemo = { clientId, secret ->
                showPlaidConnectDialog = false
                viewModel.connectPlaidSandboxDemoBank(clientId, secret)
            },
            onSyncAllPlaid = {
                showPlaidConnectDialog = false
                viewModel.refreshLinkedBankFeeds(silent = false)
            },
            onClaimChromeSession = {
                showPlaidConnectDialog = false
                viewModel.tryClaimPendingChromePlaidSession(silent = false)
            },
            onUnlinkItem = { itemId ->
                viewModel.unlinkPlaidInstitution(itemId)
            },
        )
    }

    // In-App Full-Screen Official Plaid Link WebView Modal
    val activePlaidSession = state.cloudState.activePlaidLinkSession
    if (activePlaidSession != null) {
        PlaidLinkWebViewDialog(
            linkToken = activePlaidSession.linkToken,
            hostedLinkUrl = activePlaidSession.hostedLinkUrl,
            onSuccess = { publicToken, institutionName ->
                viewModel.completePlaidPublicTokenExchange(publicToken, institutionName)
            },
            onOpenHostedInChrome = { hostedUrl ->
                viewModel.dismissPlaidLinkModal()
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(hostedUrl)))
            },
            onExit = { errMessage ->
                viewModel.dismissPlaidLinkModal(errMessage)
            },
        )
    }

    if (showImportStatementDialog) {
        ImportStatementConfigDialog(
            existingAccounts = state.financialAccounts,
            onDismiss = { showImportStatementDialog = false },
            onPickFile = { targetId, instName, acctName, acctType, clearSample ->
                stagedAccountId = targetId
                stagedInstName = instName
                stagedAcctName = acctName
                stagedAcctType = acctType
                stagedClearSample = clearSample
                showImportStatementDialog = false
                statementPicker.launch(arrayOf("*/*"))
            },
        )
    }

    if (showAddAccountDialog || editingAccount != null) {
        val existing = editingAccount
        AccountEditorDialog(
            existing = existing,
            onDismiss = {
                showAddAccountDialog = false
                editingAccount = null
            },
            onSave = { inst, name, mask, type, bal, limit, apr, minPay, inHouse ->
                viewModel.saveFinancialAccount(
                    existingId = existing?.id,
                    institutionName = inst,
                    accountName = name,
                    maskLast4 = mask,
                    accountType = type,
                    currentBalance = bal,
                    creditLimitOrOriginal = limit,
                    aprPercent = apr,
                    minimumMonthlyPayment = minPay,
                    includeInHouseFund = inHouse,
                )
                showAddAccountDialog = false
                editingAccount = null
            },
            onDelete = if (existing != null) {
                {
                    viewModel.deleteFinancialAccount(existing.id)
                    editingAccount = null
                }
            } else null,
        )
    }
}

@Composable
private fun StandingsHeroMetric(
    label: String,
    value: String,
    sub: String,
    highlightBrass: Boolean = false,
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.72f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = if (highlightBrass) Brass400 else Color.White,
            fontWeight = FontWeight.ExtraBold,
        )
        Text(
            text = sub,
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.72f),
        )
    }
}

private fun formatAccountTypeLabel(type: String): String = when (type) {
    "HOUSE_HYSA" -> "House HYSA"
    "EMERGENCY_SAVINGS" -> "Emergency Reserve"
    "CREDIT_CARD" -> "Credit Card"
    "LOAN" -> "Loan / Debt"
    "INVESTMENT" -> "Investment"
    else -> "Checking"
}

@Composable
private fun PlaidConnectDialog(
    state: HomeKeyUiState,
    linkedItems: List<PlaidLinkedItem>,
    hasPendingChromeSession: Boolean,
    onDismiss: () -> Unit,
    onOpenPlaidDashboard: () -> Unit,
    onLaunchPlaidLink: (environment: String, clientId: String, secret: String) -> Unit,
    onQuickLinkSandboxDemo: (clientId: String, secret: String) -> Unit,
    onSyncAllPlaid: () -> Unit,
    onClaimChromeSession: () -> Unit,
    onUnlinkItem: (String) -> Unit,
) {
    var env by remember(state.settings["plaidEnvironment"]) {
        mutableStateOf(state.settings["plaidEnvironment"]?.takeIf { it.isNotBlank() } ?: "production")
    }
    var clientId by remember(state.settings["plaidClientId"]) {
        mutableStateOf(
            state.settings["plaidClientId"]?.takeIf { it.isNotBlank() }
                ?: com.geist.homekey.network.PlaidBuildDefaults.defaultClientId()
        )
    }
    var secret by remember(state.settings["plaidSecret"]) {
        mutableStateOf(
            state.settings["plaidSecret"]?.takeIf { it.isNotBlank() }
                ?: com.geist.homekey.network.PlaidBuildDefaults.defaultSecret()
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Link Accounts with Plaid", fontWeight = FontWeight.ExtraBold) },
        text = {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.height(420.dp),
            ) {
                item {
                    Text(
                        text = "Connect Chase, Bank of America, Capital One, Wells Fargo, Amex, Citi, Discover, Ally, SoFi & 12,000+ US institutions via official Plaid Link. Your Plaid keys & access tokens stay 100% local on your Pixel 10 Pro XL.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (clientId.isNotBlank() && secret.isNotBlank()) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "✓ Your Plaid client_id & secret are pre-loaded — just tap Launch Plaid Link below (HomeKey auto-detects Production vs Sandbox).",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                    }
                }

                if (linkedItems.isNotEmpty()) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "Connected Plaid Banks (${linkedItems.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                Spacer(Modifier.height(6.dp))
                                linkedItems.forEach { item ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(
                                            text = "${item.institutionName} (${item.environment})",
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.weight(1f),
                                        )
                                        IconButton(
                                            onClick = { onUnlinkItem(item.itemId) },
                                            modifier = Modifier.size(28.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.DeleteOutline,
                                                contentDescription = "Unlink",
                                                tint = CoralWarn,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                OutlinedButton(
                                    onClick = onSyncAllPlaid,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text("Sync All Plaid Banks Now")
                                }
                            }
                        }
                    }
                }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = env == "production",
                            onClick = { env = "production" },
                            label = { Text("Production (Real Banks)") },
                        )
                        FilterChip(
                            selected = env == "sandbox",
                            onClick = { env = "sandbox" },
                            label = { Text("Sandbox (Test)") },
                        )
                    }
                }

                item {
                    TextButton(onClick = onOpenPlaidDashboard) {
                        Text("Open dashboard.plaid.com → Developers → Keys")
                    }
                }

                item {
                    OutlinedTextField(
                        value = clientId,
                        onValueChange = { clientId = it },
                        label = { Text("Plaid client_id") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                item {
                    OutlinedTextField(
                        value = secret,
                        onValueChange = { secret = it },
                        label = { Text(if (env == "sandbox") "Plaid Sandbox Secret" else "Plaid Production Secret") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                if (env == "sandbox") {
                    item {
                        FilledTonalButton(
                            onClick = { onQuickLinkSandboxDemo(clientId, secret) },
                            enabled = clientId.isNotBlank() && secret.isNotBlank(),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("1-Tap Link Sandbox Demo Bank (First Platypus)")
                        }
                    }
                }

                if (hasPendingChromeSession) {
                    item {
                        OutlinedButton(
                            onClick = onClaimChromeSession,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Finish Claiming Bank Linked in Chrome")
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onLaunchPlaidLink(env, clientId, secret) },
                enabled = clientId.isNotBlank() && secret.isNotBlank(),
            ) {
                Text("Launch Plaid Link")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ImportStatementConfigDialog(
    existingAccounts: List<FinancialAccountEntity>,
    onDismiss: () -> Unit,
    onPickFile: (String?, String, String, String, Boolean) -> Unit,
) {
    val nonSampleAccounts = existingAccounts.filter { !it.id.endsWith("_sample") }
    var selectedTarget by remember { mutableStateOf(nonSampleAccounts.firstOrNull()?.id ?: "NEW") }
    var instName by remember { mutableStateOf("Chase") }
    var acctName by remember { mutableStateOf("Everyday Checking") }
    var acctType by remember { mutableStateOf("CHECKING") }
    var clearSample by remember { mutableStateOf(existingAccounts.any { it.id.endsWith("_sample") }) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Import Bank / Card Statement") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Supports CSV, TSV, OFX, and QFX exports from Chase, Capital One, Bank of America, Wells Fargo, Amex, Citi, Discover, Ally, SoFi, and Credit Unions. Duplicates & credit-card bill transfers are filtered automatically.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                if (nonSampleAccounts.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = selectedTarget == "NEW",
                            onClick = { selectedTarget = "NEW" },
                            label = { Text("+ New Account") },
                        )
                        nonSampleAccounts.forEach { a ->
                            FilterChip(
                                selected = selectedTarget == a.id,
                                onClick = { selectedTarget = a.id },
                                label = { Text("${a.institutionName} ${a.accountName}") },
                            )
                        }
                    }
                }

                if (selectedTarget == "NEW") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = instName,
                            onValueChange = { instName = it },
                            label = { Text("Bank (e.g. Chase)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = acctName,
                            onValueChange = { acctName = it },
                            label = { Text("Account Name") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            "CHECKING" to "Checking",
                            "CREDIT_CARD" to "Credit Card",
                            "HOUSE_HYSA" to "House HYSA",
                            "EMERGENCY_SAVINGS" to "Emergency",
                        ).forEach { (k, lbl) ->
                            FilterChip(
                                selected = acctType == k,
                                onClick = { acctType = k },
                                label = { Text(lbl) },
                            )
                        }
                    }
                }

                if (existingAccounts.any { it.id.endsWith("_sample") }) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Replace starter sample data", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = clearSample, onCheckedChange = { clearSample = it })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onPickFile(selectedTarget, instName, acctName, acctType, clearSample) }
            ) {
                Text("Choose CSV / OFX / QFX File")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AccountEditorDialog(
    existing: FinancialAccountEntity?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, Double, Double, Double, Double, Boolean) -> Unit,
    onDelete: (() -> Unit)?,
) {
    var inst by remember { mutableStateOf(existing?.institutionName ?: "") }
    var name by remember { mutableStateOf(existing?.accountName ?: "") }
    var mask by remember { mutableStateOf(existing?.maskLast4 ?: "") }
    var type by remember { mutableStateOf(existing?.accountType ?: "CHECKING") }
    var bal by remember { mutableStateOf(existing?.currentBalance?.toString() ?: "") }
    var limit by remember { mutableStateOf(existing?.creditLimitOrOriginalPrincipal?.takeIf { it > 0 }?.toInt()?.toString() ?: "") }
    var apr by remember { mutableStateOf(existing?.aprPercent?.takeIf { it > 0 }?.toString() ?: "") }
    var minPay by remember { mutableStateOf(existing?.minimumMonthlyPayment?.takeIf { it > 0 }?.toInt()?.toString() ?: "") }
    var inHouse by remember { mutableStateOf(existing?.includeInHouseFund ?: false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Financial Account" else "Edit ${existing.accountName}") },
        text = {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.height(390.dp),
            ) {
                item {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            "CHECKING" to "Checking",
                            "HOUSE_HYSA" to "House HYSA",
                            "EMERGENCY_SAVINGS" to "Emergency",
                            "CREDIT_CARD" to "Credit Card",
                            "LOAN" to "Loan",
                            "INVESTMENT" to "Investment",
                        ).forEach { (k, lbl) ->
                            FilterChip(
                                selected = type == k,
                                onClick = {
                                    type = k
                                    if (k == "HOUSE_HYSA") inHouse = true
                                },
                                label = { Text(lbl) },
                            )
                        }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = inst,
                            onValueChange = { inst = it },
                            label = { Text("Institution") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = mask,
                            onValueChange = { mask = it.take(4) },
                            label = { Text("Last 4") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.width(92.dp),
                        )
                    }
                }
                item {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Account Nickname") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = bal,
                            onValueChange = { bal = it },
                            label = { Text(if (type == "CREDIT_CARD" || type == "LOAN") "Balance Owed ($)" else "Current Balance ($)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1.2f),
                        )
                        OutlinedTextField(
                            value = apr,
                            onValueChange = { apr = it },
                            label = { Text(if (type == "CREDIT_CARD" || type == "LOAN") "APR %" else "APY %") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(0.8f),
                        )
                    }
                }
                if (type == "CREDIT_CARD" || type == "LOAN") {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = limit,
                                onValueChange = { limit = it },
                                label = { Text(if (type == "CREDIT_CARD") "Credit Limit ($)" else "Original Loan ($)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = minPay,
                                onValueChange = { minPay = it },
                                label = { Text("Monthly Min ($)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                } else if (type != "INVESTMENT") {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Count toward House Down-Payment Fund", style = MaterialTheme.typography.bodySmall)
                            Switch(
                                checked = inHouse || type == "HOUSE_HYSA",
                                onCheckedChange = { inHouse = it },
                            )
                        }
                    }
                }
                if (onDelete != null) {
                    item {
                        TextButton(onClick = onDelete) {
                            Text("Remove Account", color = CoralWarn)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        inst.ifBlank { "Bank" },
                        name.ifBlank { formatAccountTypeLabel(type) },
                        mask,
                        type,
                        bal.toDoubleOrNull() ?: 0.0,
                        limit.toDoubleOrNull() ?: 0.0,
                        apr.toDoubleOrNull() ?: 0.0,
                        minPay.toDoubleOrNull() ?: 0.0,
                        inHouse || type == "HOUSE_HYSA",
                    )
                }
            ) {
                Text("Save Account")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
