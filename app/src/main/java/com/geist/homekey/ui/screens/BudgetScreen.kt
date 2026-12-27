package com.geist.homekey.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.geist.homekey.data.BudgetCategoryEntity
import com.geist.homekey.ui.HomeKeyUiState
import com.geist.homekey.ui.HomeKeyViewModel
import com.geist.homekey.ui.theme.AmberWarn
import com.geist.homekey.ui.theme.Brass500
import com.geist.homekey.ui.theme.CoralWarn
import com.geist.homekey.ui.theme.Emerald500
import com.geist.homekey.ui.theme.MoneyFormat
import java.time.YearMonth
import java.time.format.DateTimeFormatter

@Composable
fun BudgetScreen(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
    onOpenQuickLog: (String) -> Unit,
) {
    val summary = state.monthlyBudget
    var txFilter by remember { mutableStateOf("ALL") }
    var editingCategory by remember { mutableStateOf<BudgetCategoryEntity?>(null) }
    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var showAddBillDialog by remember { mutableStateOf(false) }
    val pinnedBudget = state.settings["pinnedBudgetSection"]
    var budgetSection by remember {
        mutableStateOf(pinnedBudget?.takeIf { it.isNotBlank() } ?: "CATEGORIES")
    }
    var appliedInitialBudgetPin by remember { mutableStateOf(!pinnedBudget.isNullOrBlank()) }

    androidx.compose.runtime.LaunchedEffect(pinnedBudget) {
        if (!appliedInitialBudgetPin && !pinnedBudget.isNullOrBlank()) {
            if (pinnedBudget in setOf("CATEGORIES", "BILLS", "PAYDAY", "ACTIVITY")) {
                budgetSection = pinnedBudget
            }
            appliedInitialBudgetPin = true
        }
    }

    androidx.compose.runtime.LaunchedEffect(state.requestedSectionKey) {
        val req = state.requestedSectionKey
        if (req in setOf("CATEGORIES", "BILLS", "PAYDAY", "ACTIVITY")) {
            budgetSection = req!!
            appliedInitialBudgetPin = true
            viewModel.consumeRequestedSection()
        }
    }

    val formattedMonth = remember(state.selectedMonthKey) {
        runCatching {
            YearMonth.parse(state.selectedMonthKey).format(DateTimeFormatter.ofPattern("MMMM yyyy"))
        }.getOrDefault(state.selectedMonthKey)
    }

    val catMap = remember(state.categories) { state.categories.associateBy { it.id } }
    val filteredTxs = remember(state.monthTransactions, txFilter) {
        when (txFilter) {
            "EXPENSE" -> state.monthTransactions.filter { it.type == "EXPENSE" }
            "INCOME" -> state.monthTransactions.filter { it.type == "INCOME" }
            "HOUSE_DEPOSIT" -> state.monthTransactions.filter { it.type == "HOUSE_DEPOSIT" }
            else -> state.monthTransactions
        }
    }

    val needsCategories = remember(summary.categoryStatuses) {
        summary.categoryStatuses.filter { it.category.groupType == "NEED" }
    }
    val wantsCategories = remember(summary.categoryStatuses) {
        summary.categoryStatuses.filter { it.category.groupType == "WANT" }
    }
    val debtCategories = remember(summary.categoryStatuses) {
        summary.categoryStatuses.filter { it.category.groupType !in setOf("NEED", "WANT") }
    }

    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        // 1. Month Selector Bar
        item {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                IconButton(onClick = { viewModel.shiftSelectedMonth(-1) }) {
                    Icon(Icons.Outlined.ChevronLeft, contentDescription = "Previous Month")
                }
                Text(
                    text = formattedMonth,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                )
                IconButton(onClick = { viewModel.shiftSelectedMonth(1) }) {
                    Icon(Icons.Outlined.ChevronRight, contentDescription = "Next Month")
                }
            }
        }

        // 2. House-First Safe-to-Spend Hero Card (Editorial Morning Planning Photo)
        item {
            com.geist.homekey.ui.components.PhotoHeroCard(
                imageRes = com.geist.homekey.R.drawable.photo_hero_budget,
                contentDescription = "Morning espresso and planning journal",
                scrimTopAlpha = 0.42f,
                scrimBottomAlpha = 0.90f,
            ) {
                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column {
                            Text(
                                text = "LEFT TO SPEND",
                                style = MaterialTheme.typography.labelMedium,
                                color = com.geist.homekey.ui.theme.Brass400,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = MoneyFormat.maskableWhole(summary.safeToSpendRemaining, privacyBlur),
                                style = MaterialTheme.typography.displaySmall,
                                color = if (summary.safeToSpendRemaining >= 0) {
                                    androidx.compose.ui.graphics.Color.White
                                } else {
                                    CoralWarn
                                },
                            )
                        }
                        Surface(
                            color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(16.dp),
                        ) {
                            Column(
                                horizontalAlignment = Alignment.End,
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                            ) {
                                Text(
                                    text = "${MoneyFormat.maskableWhole(summary.dailySafeAllowance, privacyBlur)}/day",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = com.geist.homekey.ui.theme.Brass400,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                                Text(
                                    text = "${summary.daysRemainingInMonth} days left",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.80f),
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column {
                            Text("MONEY IN", style = MaterialTheme.typography.labelSmall, color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.72f))
                            Text(MoneyFormat.maskableWhole(summary.effectiveMonthlyIncome, privacyBlur), style = MaterialTheme.typography.titleSmall, color = androidx.compose.ui.graphics.Color.White, fontWeight = FontWeight.Bold)
                        }
                        Column {
                            Text("SET ASIDE", style = MaterialTheme.typography.labelSmall, color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.72f))
                            Text(MoneyFormat.maskableWhole(maxOf(summary.plannedHouseContribution, summary.houseDepositsThisMonth), privacyBlur), style = MaterialTheme.typography.titleSmall, color = com.geist.homekey.ui.theme.Brass400, fontWeight = FontWeight.Bold)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("SPENT", style = MaterialTheme.typography.labelSmall, color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.72f))
                            Text(MoneyFormat.maskableWhole(summary.totalSpentThisMonth, privacyBlur), style = MaterialTheme.typography.titleSmall, color = androidx.compose.ui.graphics.Color.White, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    // 50 / 30 / 20 Breakdown Chips
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Surface(
                            color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = "Needs ${MoneyFormat.wholeDollars(summary.needsSpent)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = androidx.compose.ui.graphics.Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            )
                        }
                        Surface(
                            color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = "Wants ${MoneyFormat.wholeDollars(summary.wantsSpent)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = androidx.compose.ui.graphics.Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            )
                        }
                        Surface(
                            color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = "Debt ${MoneyFormat.wholeDollars(summary.debtSpent)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = androidx.compose.ui.graphics.Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            )
                        }
                    }

                    if (summary.unspentCategorySurplus >= 50.0) {
                        Spacer(Modifier.height(12.dp))
                        Surface(
                            color = Brass500.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${MoneyFormat.wholeDollars(summary.unspentCategorySurplus)} left in flexible Wants",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = "Sweep a chunk into your House HYSA early!",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                val sweepChunk = (summary.unspentCategorySurplus * 0.25).coerceAtLeast(25.0)
                                TextButton(
                                    onClick = { viewModel.sweepBudgetSurplusToHouseFund(sweepChunk) }
                                ) {
                                    Icon(Icons.Outlined.Savings, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Sweep ${MoneyFormat.wholeDollars(sweepChunk)}")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Clean Sub-Section Pill Switcher
        item {
            val effectivePinnedBudget = pinnedBudget?.takeIf { it.isNotBlank() } ?: "CATEGORIES"
            com.geist.homekey.ui.components.ScreenSectionPillBar(
                options = listOf(
                    com.geist.homekey.ui.components.SectionPillOption(
                        key = "CATEGORIES",
                        label = "Categories",
                        badgeText = "${summary.categoryStatuses.size}",
                    ),
                    com.geist.homekey.ui.components.SectionPillOption(
                        key = "BILLS",
                        label = "Bills & Subs",
                        badgeText = "${state.subscriptionCommandReport.items.size}",
                    ),
                    com.geist.homekey.ui.components.SectionPillOption(
                        key = "PAYDAY",
                        label = "Payday & Funds",
                    ),
                    com.geist.homekey.ui.components.SectionPillOption(
                        key = "ACTIVITY",
                        label = "Trends & Log",
                        badgeText = "${filteredTxs.size}",
                    ),
                ),
                selectedKey = budgetSection,
                onSelect = { budgetSection = it },
                pinnedKey = effectivePinnedBudget,
                onPinDefault = { opt ->
                    viewModel.pinDefaultSubSection("pinnedBudgetSection", opt.key, "Budget -> ${opt.label}")
                },
            )
        }

        // ====================================================================
        // SECTION 1: CATEGORIES (Separated into Needs, Wants & Debt Sections!)
        // ====================================================================
        if (budgetSection == "CATEGORIES") {
            item {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Spending Envelopes",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    TextButton(onClick = { showAddCategoryDialog = true }) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New Category")
                    }
                }
            }

            if (needsCategories.isNotEmpty()) {
                item {
                    com.geist.homekey.ui.components.CategorySectionGroupHeader(
                        title = "Essential Needs",
                        subtitle = "${needsCategories.size} categories · Housing, groceries, utilities & transit",
                        spentDollars = needsCategories.sumOf { it.spentThisMonth },
                        limitDollars = needsCategories.sumOf { it.category.monthlyLimit },
                        privacyBlur = privacyBlur,
                    )
                }
                items(needsCategories, key = { "need_${it.category.id}" }) { status ->
                    BudgetCategoryStatusCard(
                        status = status,
                        onClick = { editingCategory = status.category },
                    )
                }
            }

            if (wantsCategories.isNotEmpty()) {
                item {
                    com.geist.homekey.ui.components.CategorySectionGroupHeader(
                        title = "Flexible Wants",
                        subtitle = "${wantsCategories.size} categories · Dining, shopping, subscriptions & fun",
                        spentDollars = wantsCategories.sumOf { it.spentThisMonth },
                        limitDollars = wantsCategories.sumOf { it.category.monthlyLimit },
                        privacyBlur = privacyBlur,
                    )
                }
                items(wantsCategories, key = { "want_${it.category.id}" }) { status ->
                    BudgetCategoryStatusCard(
                        status = status,
                        onClick = { editingCategory = status.category },
                    )
                }
            }

            if (debtCategories.isNotEmpty()) {
                item {
                    com.geist.homekey.ui.components.CategorySectionGroupHeader(
                        title = "Debt & Minimum Payments",
                        subtitle = "${debtCategories.size} categories · Credit cards & installment loans",
                        spentDollars = debtCategories.sumOf { it.spentThisMonth },
                        limitDollars = debtCategories.sumOf { it.category.monthlyLimit },
                        privacyBlur = privacyBlur,
                    )
                }
                items(debtCategories, key = { "debt_${it.category.id}" }) { status ->
                    BudgetCategoryStatusCard(
                        status = status,
                        onClick = { editingCategory = status.category },
                    )
                }
            }

            item {
                com.geist.homekey.ui.components.MerchantRulesCard(
                    state = state,
                    viewModel = viewModel,
                )
            }
        }

        // ====================================================================
        // SECTION 2: BILLS & SUBSCRIPTIONS
        // ====================================================================
        if (budgetSection == "BILLS") {
            item {
                com.geist.homekey.ui.components.RecurringBillAutoMatcherCard(
                    state = state,
                    viewModel = viewModel,
                )
            }

            item {
                com.geist.homekey.ui.components.SubscriptionCommandCenterCard(
                    state = state,
                    viewModel = viewModel,
                )
            }

            item {
                com.geist.homekey.ui.components.AnnualSubsAndCostPerUseGraderCard(
                    state = state,
                    viewModel = viewModel,
                )
            }

            item {
                com.geist.homekey.ui.components.VisualBillCalendarAndPriceHikeCard(
                    state = state,
                )
            }

            item {
                com.geist.homekey.ui.components.AutoDetectedRecurringBillsCard(
                    candidates = state.detectedRecurringBills,
                    privacyBlur = privacyBlur,
                    onTrackCandidate = { cand ->
                        viewModel.saveRecurringBill(
                            existingId = null,
                            title = cand.displayTitle,
                            categoryId = cand.categoryId,
                            amount = cand.averageAmount,
                            dueDayOfMonth = cand.estimatedDueDay,
                            autoPay = true,
                        )
                    },
                )
            }

            item {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.EventRepeat,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Saved Monthly Bills (${state.recurringBills.size})",
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    TextButton(onClick = { showAddBillDialog = true }) {
                        Text("+ Add Bill")
                    }
                }
            }

            items(state.recurringBills, key = { it.id }) { bill ->
                val isPaid = bill.lastPaidMonthKey == state.selectedMonthKey
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 11.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = bill.title,
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = "Day ${bill.dueDayOfMonth} · ${MoneyFormat.wholeDollars(bill.amount)}" +
                                    if (bill.autoPay) " · Auto-pay" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (isPaid) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = "Paid",
                                    tint = Emerald500,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "Paid",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Emerald500,
                                )
                            }
                        } else {
                            TextButton(onClick = { viewModel.markBillPaidForSelectedMonth(bill) }) {
                                Text("Mark Paid")
                            }
                        }
                        IconButton(onClick = { viewModel.deleteRecurringBill(bill.id) }) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Delete Bill",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }

        // ====================================================================
        // SECTION 3: PAYDAY & SINKING FUNDS
        // ====================================================================
        if (budgetSection == "PAYDAY") {
            item {
                com.geist.homekey.ui.components.PayPeriodEnvelopeSlicerCard(
                    state = state,
                )
            }

            item {
                com.geist.homekey.ui.components.ThreePaycheckAndWindfallPlannerCard(
                    state = state,
                    viewModel = viewModel,
                )
            }

            item {
                com.geist.homekey.ui.components.DiamondPaydayTransferPlannerCard(
                    state = state,
                    privacyBlur = privacyBlur,
                    onLogHouseTransfer = { amt -> viewModel.sweepBudgetSurplusToHouseFund(amt) },
                )
            }

            item {
                com.geist.homekey.ui.components.PaycheckSplitterAndRolloverSweepCard(
                    state = state,
                    viewModel = viewModel,
                )
            }

            item {
                com.geist.homekey.ui.components.AnnualAmbushSinkingFundCard(
                    state = state,
                    viewModel = viewModel,
                )
            }
        }

        // ====================================================================
        // SECTION 4: TRENDS & ACTIVITY LOG
        // ====================================================================
        if (budgetSection == "ACTIVITY") {
            item {
                com.geist.homekey.ui.components.MultiMonthFinancialWrappedCard(state = state)
            }

            item {
                Column(modifier = Modifier.padding(top = 6.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Recent Activity (${filteredTxs.size})",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        TextButton(onClick = { viewModel.selectTab(com.geist.homekey.ui.AppTab.CHECKBOOK) }) {
                            Text("Open Checkbook →")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            "ALL" to "All",
                            "EXPENSE" to "Spent",
                            "HOUSE_DEPOSIT" to "Set Aside",
                            "INCOME" to "Income",
                        ).forEach { (key, label) ->
                            FilterChip(
                                selected = txFilter == key,
                                onClick = { txFilter = key },
                                label = { Text(label) },
                            )
                        }
                    }
                }
            }

            if (filteredTxs.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "No activity in $formattedMonth yet. Sync your bank or tap + Add below.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            } else {
                items(filteredTxs, key = { it.id }) { tx ->
                    val amountColor = when (tx.type) {
                        "INCOME", "HOUSE_DEPOSIT" -> Emerald500
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                    val prefix = when (tx.type) {
                        "INCOME" -> "+"
                        "HOUSE_DEPOSIT" -> "Home +"
                        else -> "-"
                    }
                    val catName = when (tx.type) {
                        "INCOME" -> "Income"
                        "HOUSE_DEPOSIT" -> "House HYSA"
                        else -> catMap[tx.categoryId]?.name ?: "Expense"
                    }

                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tx.title,
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                Text(
                                    text = "${tx.dateIso} · $catName" + if (tx.note.isNotBlank()) " · ${tx.note}" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                text = "$prefix${MoneyFormat.exactCents(tx.amount)}",
                                style = MaterialTheme.typography.titleSmall,
                                color = amountColor,
                                fontWeight = FontWeight.Bold,
                            )
                            IconButton(onClick = { viewModel.deleteTransaction(tx) }) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = "Delete",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(84.dp)) }
    }

    if (showAddCategoryDialog || editingCategory != null) {
        val cat = editingCategory
        CategoryEditorDialog(
            existing = cat,
            onDismiss = {
                showAddCategoryDialog = false
                editingCategory = null
            },
            onSave = { name, group, limit ->
                viewModel.saveCategory(cat?.id, name, group, limit)
                showAddCategoryDialog = false
                editingCategory = null
            },
            onDelete = if (cat != null) {
                {
                    viewModel.deleteCategory(cat.id)
                    editingCategory = null
                }
            } else null,
        )
    }

    if (showAddBillDialog) {
        AddRecurringBillDialog(
            categories = state.categories,
            onDismiss = { showAddBillDialog = false },
            onSave = { title, catId, amount, dueDay, autoPay ->
                viewModel.saveRecurringBill(null, title, catId, amount, dueDay, autoPay)
                showAddBillDialog = false
            },
        )
    }
}

@Composable
private fun BudgetCategoryStatusCard(
    status: com.geist.homekey.domain.CategoryBudgetStatus,
    onClick: () -> Unit,
) {
    val barColor = when {
        status.isOverBudget -> CoralWarn
        status.usageFraction >= 0.78f -> AmberWarn
        else -> Emerald500
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = status.category.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "${MoneyFormat.wholeDollars(status.spentThisMonth)} / ${MoneyFormat.wholeDollars(status.category.monthlyLimit)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (status.isOverBudget) CoralWarn else MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { status.usageFraction.coerceIn(0f, 1f) },
                color = barColor,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(999.dp)),
            )
            Spacer(Modifier.height(5.dp))
            Text(
                text = if (status.remainingThisMonth >= 0) {
                    "${MoneyFormat.wholeDollars(status.remainingThisMonth)} left · Tap to edit"
                } else {
                    "${MoneyFormat.wholeDollars(-status.remainingThisMonth)} over · Tap to edit"
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (status.isOverBudget) CoralWarn else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun MiniBudgetStat(label: String, value: String, highlight: Boolean = false) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = if (highlight) Emerald500 else MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun AllocationPill(label: String, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier,
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(vertical = 7.dp, horizontal = 6.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun CategoryEditorDialog(
    existing: BudgetCategoryEntity?,
    onDismiss: () -> Unit,
    onSave: (String, String, Double) -> Unit,
    onDelete: (() -> Unit)?,
) {
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var group by remember { mutableStateOf(existing?.groupType ?: "WANT") }
    var limit by remember { mutableStateOf(existing?.monthlyLimit?.toInt()?.toString().orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "New Budget Category" else "Edit ${existing.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Category Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = limit,
                    onValueChange = { limit = it },
                    label = { Text("Monthly Limit ($)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("NEED", "WANT", "DEBT").forEach { g ->
                        FilterChip(
                            selected = group == g,
                            onClick = { group = g },
                            label = { Text(g) },
                        )
                    }
                }
                if (onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Text("Delete Category", color = CoralWarn)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsed = limit.toDoubleOrNull() ?: 0.0
                    if (name.isNotBlank()) onSave(name, group, parsed)
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun AddRecurringBillDialog(
    categories: List<BudgetCategoryEntity>,
    onDismiss: () -> Unit,
    onSave: (String, String, Double, Int, Boolean) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var dueDay by remember { mutableStateOf("15") }
    var autoPay by remember { mutableStateOf(true) }
    var catId by remember { mutableStateOf(categories.firstOrNull()?.id ?: "cat_utilities") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Recurring Monthly Bill") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Bill Name (e.g. Internet, Gym)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = amount,
                        onValueChange = { amount = it },
                        label = { Text("Amount ($)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = dueDay,
                        onValueChange = { dueDay = it },
                        label = { Text("Due Day (1-31)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Auto-Pay Enabled", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = autoPay, onCheckedChange = { autoPay = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amount.toDoubleOrNull() ?: 0.0
                    val day = dueDay.toIntOrNull() ?: 1
                    if (title.isNotBlank() && amt > 0.0) {
                        onSave(title, catId, amt, day, autoPay)
                    }
                }
            ) {
                Text("Add Bill")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
