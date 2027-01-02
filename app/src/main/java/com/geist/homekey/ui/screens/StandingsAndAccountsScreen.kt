package com.geist.homekey.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Stars
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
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
import com.geist.homekey.ui.components.AccountTypeBadge
import com.geist.homekey.ui.components.AiryBankingCard
import com.geist.homekey.ui.components.MerchantCategoryBadge
import com.geist.homekey.ui.components.PlaidLinkWebViewDialog
import com.geist.homekey.ui.components.SmoothPillProgressBar
import com.geist.homekey.ui.theme.CoralWarn
import com.geist.homekey.ui.theme.MintPositive
import com.geist.homekey.ui.theme.MoneyFormat
import com.geist.homekey.ui.theme.RoyalBlue
import com.geist.homekey.ui.theme.VioletFun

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
    val three = state.threeAccountSmartBudgetReport
    val funRunway = state.wave1ThreeAccountAutopilot.funRunwayAndFreeze
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"

    var showPlaidConnectDialog by remember { mutableStateOf(false) }
    var showImportStatementDialog by remember { mutableStateOf(false) }
    var editingAccount by remember { mutableStateOf<FinancialAccountEntity?>(null) }
    var showAddAccountDialog by remember { mutableStateOf(false) }
    var showConnectOptions by remember { mutableStateOf(false) }
    var lightboxPhoto by remember { mutableStateOf<Triple<String, String, String>?>(null) }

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
                viewModel.tryClaimPendingChromePlaidSession(silent = true)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var stagedAccountId by remember { mutableStateOf<String?>("NEW") }
    var stagedInstName by remember { mutableStateOf("Diamond Credit Union") }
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

    val recentEntries = remember(state.checkbookReport.entries) {
        state.checkbookReport.entries.take(5)
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        // ====================================================================
        // 1. AIRY TOTAL CASH & 120HZ 30-DAY SPARKLINE HERO CARD
        // ====================================================================
        item {
            AiryBankingCard(contentPadding = 22.dp, verticalSpacing = 14.dp) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = if (state.diamondScope.diamondOnlyMode) "DIAMOND CASH" else "TOTAL CASH",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (linkedPlaidItems.isNotEmpty()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = CircleShape,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { viewModel.refreshLinkedBankFeeds(silent = false) },
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = "Sync",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = if (state.cloudState.isBankSyncing) "Syncing…" else "Sync",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    } else {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = CircleShape,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { showPlaidConnectDialog = true },
                        ) {
                            Text(
                                text = "+ Link Bank",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                }

                Text(
                    text = MoneyFormat.maskableWhole(report.totalLiquidCash, privacyBlur),
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                com.geist.homekey.ui.components.OverviewCashTrendSparklineSection(
                    report = state.wave11CleanVisuals.overviewCashSparkline,
                    privacyBlur = privacyBlur,
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    CompactOverviewMetric(
                        label = "Safe Today",
                        value = "${MoneyFormat.maskableWhole(state.monthlyBudget.dailySafeAllowance, privacyBlur)}/d",
                    )
                    CompactOverviewMetric(
                        label = "House Saved",
                        value = MoneyFormat.maskableWhole(state.cashToClose.currentSaved, privacyBlur),
                        valueColor = MintPositive,
                    )
                    CompactOverviewMetric(
                        label = "Debt / Cards",
                        value = MoneyFormat.maskableWhole(report.totalDebt, privacyBlur),
                        valueColor = if (report.totalDebt > 0.5) CoralWarn else MintPositive,
                        alignEnd = true,
                    )
                }
            }
        }

        // Active Payday Banner ONLY when a real paycheck just landed
        if (state.paydayRoutineReport.isActiveBanner) {
            item {
                com.geist.homekey.ui.components.PaydayRoutineBannerCard(
                    state = state,
                    viewModel = viewModel,
                )
            }
        }

        // ====================================================================
        // 2. FRONT-AND-CENTER 3-ACCOUNT PLAN (Bills · Fun · Savings)
        // ====================================================================
        item {
            AiryBankingCard(contentPadding = 18.dp, verticalSpacing = 14.dp) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "3-Account Plan",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Tune →",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { viewModel.openMoneyTool("THREE_ACCOUNT_SMART_BUDGET") }
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }

                // 1. Bills Account
                val billsTarget = three.billsBucket.recommendedTodayBalanceDollars
                val billsCur = three.billsBucket.currentBalanceDollars
                val billsProg = if (billsTarget > 1.0) (billsCur / billsTarget).toFloat() else 1f
                ThreeAccountCleanRow(
                    icon = Icons.Outlined.AccountBalanceWallet,
                    accent = RoyalBlue,
                    title = "1. Bills Account",
                    subtitle = "${MoneyFormat.maskableWhole(three.monthlyBillsTransferDollars, privacyBlur)}/mo target",
                    amount = MoneyFormat.maskableWhole(billsTarget, privacyBlur),
                    progress = billsProg,
                    onClick = { viewModel.selectTab(AppTab.BUDGET) },
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // 2. Fun / Spending Account
                val funLeft = funRunway.funRemainingUntilPaydayDollars
                val funRemFrac = (1f - (funRunway.funPercentUsed / 100f)).coerceIn(0.04f, 1f)
                ThreeAccountCleanRow(
                    icon = Icons.Outlined.Stars,
                    accent = VioletFun,
                    title = "2. Fun Left",
                    subtitle = "${MoneyFormat.maskableWhole(funRunway.dailyFunSafeAllowanceDollars, privacyBlur)}/day until payday",
                    amount = MoneyFormat.maskableWhole(funLeft, privacyBlur),
                    progress = funRemFrac,
                    onClick = { viewModel.selectTab(AppTab.BUDGET) },
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // 3. Savings & Debt-Kill Account
                val saveSub = if (three.totalActiveDebtDollars > 1.0) {
                    "Debt-free in ${three.projectedMonthsToDebtFree} mo"
                } else {
                    "Building House Fund"
                }
                val houseProg = state.cashToClose.progressFraction.coerceIn(0.05f, 1f)
                ThreeAccountCleanRow(
                    icon = Icons.Outlined.Savings,
                    accent = MintPositive,
                    title = "3. Savings & Debt",
                    subtitle = saveSub,
                    amount = "${MoneyFormat.maskableWhole(three.monthlySavingsTransferDollars, privacyBlur)}/mo",
                    progress = houseProg,
                    onClick = { viewModel.selectTab(AppTab.HOME_FUND) },
                )
            }
        }

        // ====================================================================
        // 3. YOUR ACCOUNTS (Separated cleanly by Organization, zero clutter)
        // ====================================================================
        item {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Accounts",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    if (state.diamondScope.diamondOnlyMode) {
                        Surface(
                            color = MintPositive.copy(alpha = 0.14f),
                            shape = CircleShape,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable {
                                    viewModel.saveSetting("diamondOnlyMode", "false")
                                },
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Shield,
                                    contentDescription = null,
                                    tint = MintPositive,
                                    modifier = Modifier.size(12.dp),
                                )
                                Text(
                                    text = "Diamond Only",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MintPositive,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
                Text(
                    text = if (showConnectOptions) "Done" else "+ Link / Add",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { showConnectOptions = !showConnectOptions }
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                )
            }
        }

        item {
            AnimatedVisibility(visible = showConnectOptions || organizationSections.isEmpty()) {
                AiryBankingCard(contentPadding = 16.dp, verticalSpacing = 10.dp) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Button(
                            onClick = { showPlaidConnectDialog = true },
                            enabled = !state.cloudState.isBankSyncing,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Outlined.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Plaid", fontWeight = FontWeight.Bold)
                        }
                        FilledTonalButton(
                            onClick = { showAddAccountDialog = true },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Manual")
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        OutlinedButton(
                            onClick = { showImportStatementDialog = true },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Outlined.FileUpload, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Import CSV")
                        }
                        OutlinedButton(
                            onClick = {
                                if (state.googleAccounts.isEmpty()) {
                                    onOpenGoogleHub("accounts")
                                } else {
                                    viewModel.scanGmailForBankTransactions()
                                }
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Outlined.Email, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (state.googleAccounts.isEmpty()) "Gmail" else "Scan Gmail")
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Diamond-Only Budget Filter",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Switch(
                            checked = state.diamondScope.diamondOnlyMode,
                            onCheckedChange = { enabled ->
                                viewModel.saveSetting("diamondOnlyMode", enabled.toString())
                            },
                        )
                    }
                }
            }
        }

        if (organizationSections.isNotEmpty()) {
            items(organizationSections, key = { it.organizationKey }) { org ->
                AiryBankingCard(contentPadding = 16.dp, verticalSpacing = 10.dp) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = org.organizationName,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        val orgTotal = if (org.liquidCashSubtotal > 0.0) org.liquidCashSubtotal else -org.debtSubtotal
                        Text(
                            text = MoneyFormat.maskableWhole(orgTotal, privacyBlur),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    org.accounts.forEachIndexed { idx, acct ->
                        if (idx > 0) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                        val isDebt = acct.accountType == "CREDIT_CARD" || acct.accountType == "LOAN"
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { editingAccount = acct }
                                .padding(vertical = 4.dp),
                        ) {
                            AccountTypeBadge(accountType = acct.accountType, size = 40.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = acct.accountName,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val subParts = buildList {
                                    add(formatAccountTypeLabel(acct.accountType))
                                    if (acct.maskLast4.isNotBlank()) add("••••${acct.maskLast4}")
                                    if (acct.aprPercent > 0.0) add("${acct.aprPercent}% ${if (isDebt) "APR" else "APY"}")
                                }
                                Text(
                                    text = subParts.joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = MoneyFormat.maskableCents(acct.currentBalance, privacyBlur),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isDebt && acct.currentBalance > 0.01) CoralWarn else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }

        // ====================================================================
        // 4. RECENT CHECKBOOK ACTIVITY (Crisp Copilot Merchant Badges)
        // ====================================================================
        if (recentEntries.isNotEmpty()) {
            item {
                AiryBankingCard(contentPadding = 18.dp, verticalSpacing = 12.dp) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Recent Activity",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "See all →",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { viewModel.selectTab(AppTab.CHECKBOOK) }
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }

                    recentEntries.forEachIndexed { idx, entry ->
                        if (idx > 0) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                        val tx = entry.transaction
                        val isIncome = tx.type == "INCOME"
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { viewModel.selectTab(AppTab.CHECKBOOK) }
                                .padding(vertical = 2.dp),
                        ) {
                            MerchantCategoryBadge(
                                title = entry.displayTitle,
                                categoryId = tx.categoryId,
                                type = tx.type,
                                size = 40.dp,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.displayTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${entry.categoryLabel} · ${tx.dateIso}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                            if (tx.receiptUri.isNotBlank()) {
                                com.geist.homekey.ui.components.InlineCheckbookPhotoThumbnail(
                                    photoSpec = tx.receiptUri,
                                    contentDescription = "Receipt photo",
                                    size = 40.dp,
                                    onClick = {
                                        lightboxPhoto = Triple(
                                            tx.receiptUri,
                                            entry.displayTitle,
                                            "${tx.dateIso} · ${MoneyFormat.maskableCents(tx.amount, privacyBlur)}",
                                        )
                                    },
                                )
                            }
                            Text(
                                text = (if (isIncome) "+" else "") + MoneyFormat.maskableCents(tx.amount, privacyBlur),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isIncome) MintPositive else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }

        // ====================================================================
        // 5. QUIET SINGLE-ROW ENTRY TO ALL TOOLS & SIMULATORS
        // ====================================================================
        item {
            AiryBankingCard(
                onClick = { viewModel.selectTab(AppTab.MONEY_TOOLS) },
                contentPadding = 16.dp,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Apps,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "All Calculators & Simulators",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = "30-Yr Digital Twin · Debt-Kill · Tax & PA Home Tools",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(
                        imageVector = Icons.Outlined.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        item { Spacer(Modifier.height(84.dp)) }
    }

    lightboxPhoto?.let { (photoPath, title, sub) ->
        com.geist.homekey.ui.components.PinchToZoomPhotoLightboxDialog(
            photoSpec = photoPath,
            title = title,
            subtitle = sub,
            onDismiss = { lightboxPhoto = null },
        )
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
private fun CompactOverviewMetric(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    alignEnd: Boolean = false,
) {
    Column(horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = valueColor,
        )
    }
}

@Composable
private fun ThreeAccountCleanRow(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    amount: String,
    progress: Float,
    onClick: () -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f)),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = amount,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
            )
        }
        SmoothPillProgressBar(
            progress = progress,
            color = accent,
            height = 6.dp,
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
