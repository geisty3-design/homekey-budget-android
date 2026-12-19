package com.geist.homekey.ui

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.HomeWork
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.geist.homekey.ui.components.OnlineSyncStatusPill
import com.geist.homekey.ui.screens.BudgetScreen
import com.geist.homekey.ui.screens.CloudVaultSheet
import com.geist.homekey.ui.screens.HouseFundScreen
import com.geist.homekey.ui.screens.MortgageScreen
import com.geist.homekey.ui.screens.SimulatorScreen
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeKeyApp(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    var showCloudVaultSheet by remember { mutableStateOf(false) }
    var activeQuickLogType by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(state.quickLogRequestedType) {
        if (state.quickLogRequestedType != null) {
            activeQuickLogType = state.quickLogRequestedType
            viewModel.requestQuickLog(null)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
                title = {
                    Column {
                        Text(
                            text = "HomeKey",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Text(
                            text = "Pixel Budget & House Planner",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                actions = {
                    OnlineSyncStatusPill(
                        isOnline = state.isOnline,
                        isSyncing = state.cloudState.isSyncing,
                        pendingOfflineCount = state.pendingOfflineSyncCount,
                        onClick = { showCloudVaultSheet = true },
                    )
                    IconButton(onClick = { showCloudVaultSheet = true }) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = "Cloud Sync & Settings",
                        )
                    }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    activeQuickLogType = if (state.activeTab == AppTab.HOME_FUND) {
                        "HOUSE_DEPOSIT"
                    } else {
                        "EXPENSE"
                    }
                },
                icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                text = {
                    Text(
                        text = if (state.activeTab == AppTab.HOME_FUND) "House $" else "Log",
                        fontWeight = FontWeight.Bold,
                    )
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = state.activeTab == AppTab.STANDINGS,
                    onClick = { viewModel.selectTab(AppTab.STANDINGS) },
                    icon = { Icon(androidx.compose.material.icons.Icons.Outlined.Insights, contentDescription = "Standings") },
                    label = { Text("Standings") },
                )
                NavigationBarItem(
                    selected = state.activeTab == AppTab.HOME_FUND,
                    onClick = { viewModel.selectTab(AppTab.HOME_FUND) },
                    icon = { Icon(Icons.Outlined.HomeWork, contentDescription = "Home") },
                    label = { Text("Home") },
                )
                NavigationBarItem(
                    selected = state.activeTab == AppTab.BUDGET,
                    onClick = { viewModel.selectTab(AppTab.BUDGET) },
                    icon = { Icon(androidx.compose.material.icons.Icons.Outlined.AccountBalanceWallet, contentDescription = "Budget") },
                    label = { Text("Budget") },
                )
                NavigationBarItem(
                    selected = state.activeTab == AppTab.SIMULATOR,
                    onClick = { viewModel.selectTab(AppTab.SIMULATOR) },
                    icon = { Icon(Icons.Outlined.AutoGraph, contentDescription = "Faster") },
                    label = { Text("Faster") },
                )
                NavigationBarItem(
                    selected = state.activeTab == AppTab.MORTGAGE,
                    onClick = { viewModel.selectTab(AppTab.MORTGAGE) },
                    icon = { Icon(Icons.Outlined.AccountBalance, contentDescription = "Mortgage") },
                    label = { Text("Mortgage") },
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
                    AppTab.STANDINGS -> com.geist.homekey.ui.screens.StandingsAndAccountsScreen(
                        state = state,
                        viewModel = viewModel,
                    )
                    AppTab.HOME_FUND -> HouseFundScreen(
                        state = state,
                        viewModel = viewModel,
                        onOpenQuickDeposit = { activeQuickLogType = "HOUSE_DEPOSIT" },
                    )
                    AppTab.BUDGET -> BudgetScreen(
                        state = state,
                        viewModel = viewModel,
                        onOpenQuickLog = { activeQuickLogType = it },
                    )
                    AppTab.SIMULATOR -> SimulatorScreen(
                        state = state,
                        viewModel = viewModel,
                    )
                    AppTab.MORTGAGE -> MortgageScreen(
                        state = state,
                        viewModel = viewModel,
                    )
                }
            }
        }
    }

    if (showCloudVaultSheet) {
        CloudVaultSheet(
            state = state,
            viewModel = viewModel,
            onDismiss = { showCloudVaultSheet = false },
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

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
        ) {
            Text(
                text = when (type) {
                    "HOUSE_DEPOSIT" -> "Add to House Savings Fund"
                    "INCOME" -> "Log Paycheck / Income"
                    else -> "Quick Log Expense"
                },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "EXPENSE" to "Expense",
                    "HOUSE_DEPOSIT" to "House Deposit",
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

            // Quick Dollar Tap Chips
            val quickChips = if (type == "EXPENSE") {
                listOf(10, 25, 50, 100, 250)
            } else {
                listOf(100, 250, 500, 1000, 1450)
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
                            "HOUSE_DEPOSIT" -> "Description (e.g. Paycheck Sweep, Tax Refund)"
                            "INCOME" -> "Income Source (e.g. Paycheck, Side Gig)"
                            else -> "Merchant / Item (e.g. Trader Joe's, Coffee)"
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
                Text("Deposit Source", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "MONTHLY_CONTRIBUTION" to "Monthly Transfer",
                        "BUDGET_SWEEP" to "Budget Surplus",
                        "WINDFALL" to "Bonus / Tax Refund",
                        "HYSA_INTEREST" to "HYSA Interest",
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
                    label = { Text("Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Optional Note") },
                    singleLine = true,
                    modifier = Modifier.weight(1.2f),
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
                        "HOUSE_DEPOSIT" -> "Add to House Vault"
                        "INCOME" -> "Save Income"
                        else -> "Save Expense"
                    },
                    fontWeight = FontWeight.ExtraBold,
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
