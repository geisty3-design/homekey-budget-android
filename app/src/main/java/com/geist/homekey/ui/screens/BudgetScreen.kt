package com.geist.homekey.ui.screens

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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import com.geist.homekey.ui.components.AiryBankingCard
import com.geist.homekey.ui.components.CleanSegmentedBar
import com.geist.homekey.ui.components.MerchantCategoryBadge
import com.geist.homekey.ui.components.SmartCheckbookBudgetBuilderCard
import com.geist.homekey.ui.components.SmoothPillProgressBar
import com.geist.homekey.ui.theme.AmberWarn
import com.geist.homekey.ui.theme.CoralWarn
import com.geist.homekey.ui.theme.MintPositive
import com.geist.homekey.ui.theme.MoneyFormat
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetScreen(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
    onOpenQuickLog: (String) -> Unit,
) {
    val summary = state.monthlyBudget
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"

    var editingCategory by remember { mutableStateOf<BudgetCategoryEntity?>(null) }
    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var showAddBillDialog by remember { mutableStateOf(false) }
    var showSmartAutoTuneSheet by remember { mutableStateOf(false) }
    var budgetSection by remember { mutableStateOf("CATEGORIES") }
    var coverPickerGoalKeyAndTitle by remember { mutableStateOf<Pair<String, String>?>(null) }
    var lightboxGoalPhoto by remember { mutableStateOf<Pair<String, String>?>(null) }

    val formattedMonth = remember(state.selectedMonthKey) {
        runCatching {
            YearMonth.parse(state.selectedMonthKey).format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US))
        }.getOrDefault(state.selectedMonthKey)
    }

    val activeStatuses = remember(summary.categoryStatuses) {
        val nonZero = summary.categoryStatuses.filter {
            it.category.monthlyLimit > 0.01 || it.spentThisMonth > 0.01
        }
        nonZero.ifEmpty { summary.categoryStatuses }
    }

    val overallBudgetRatio = if (summary.totalCategoryBudgeted > 1.0) {
        (summary.totalSpentThisMonth / summary.totalCategoryBudgeted).toFloat()
    } else 0f
    val paceBarColor = when {
        summary.safeToSpendRemaining < 0.0 -> CoralWarn
        overallBudgetRatio >= 0.82f -> AmberWarn
        else -> MintPositive
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        // ====================================================================
        // 1. CLEAN MONTH SWITCHER + ADD CATEGORY / BILL / GOAL ACTION
        // ====================================================================
        item {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { viewModel.shiftSelectedMonth(-1) },
                        modifier = Modifier.size(34.dp),
                    ) {
                        Icon(Icons.Outlined.ChevronLeft, contentDescription = "Previous month")
                    }
                    Text(
                        text = formattedMonth,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    IconButton(
                        onClick = { viewModel.shiftSelectedMonth(1) },
                        modifier = Modifier.size(34.dp),
                    ) {
                        Icon(Icons.Outlined.ChevronRight, contentDescription = "Next month")
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = CircleShape,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable {
                            when (budgetSection) {
                                "BILLS" -> showAddBillDialog = true
                                "GOALS" -> viewModel.selectTab(com.geist.homekey.ui.AppTab.WEALTH_WATERFALL)
                                else -> showAddCategoryDialog = true
                            }
                        },
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = when (budgetSection) {
                                "BILLS" -> "Bill"
                                "GOALS" -> "Goal"
                                else -> "Category"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }

        // ====================================================================
        // 2. AIRY COPILOT / MONARCH MONTHLY PACE & 120HZ SPARKLINE HERO CARD
        // ====================================================================
        item {
            AiryBankingCard(contentPadding = 22.dp, verticalSpacing = 14.dp) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = if (summary.safeToSpendRemaining >= 0.0) "LEFT TO SPEND" else "OVER BUDGET",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = CircleShape,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { showSmartAutoTuneSheet = true },
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "Auto-Tune",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                Text(
                    text = MoneyFormat.maskableWhole(kotlin.math.abs(summary.safeToSpendRemaining), privacyBlur),
                    style = MaterialTheme.typography.displaySmall,
                    color = if (summary.safeToSpendRemaining < 0.0) CoralWarn else MaterialTheme.colorScheme.onSurface,
                )

                SmoothPillProgressBar(
                    progress = overallBudgetRatio,
                    color = paceBarColor,
                    height = 10.dp,
                )

                com.geist.homekey.ui.components.BudgetSpendPaceSparklineSection(
                    report = state.wave11CleanVisuals.budgetPaceSparkline,
                    privacyBlur = privacyBlur,
                    accentColor = paceBarColor,
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        Text("Spent", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = MoneyFormat.maskableWhole(summary.totalSpentThisMonth, privacyBlur),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Column {
                        Text("Budgeted", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = MoneyFormat.maskableWhole(summary.totalCategoryBudgeted, privacyBlur),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Safe / Day", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "${MoneyFormat.maskableWhole(summary.dailySafeAllowance, privacyBlur)}/d",
                            style = MaterialTheme.typography.titleMedium,
                            color = MintPositive,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        // ====================================================================
        // 3. CLEAN 3-WAY SEGMENTED SWITCHER (Categories · Bills · Goals)
        // ====================================================================
        item {
            CleanSegmentedBar(
                options = listOf(
                    "CATEGORIES" to "Categories",
                    "BILLS" to "Bills (${state.recurringBills.size})",
                    "GOALS" to "Goals",
                ),
                selectedKey = budgetSection,
                onSelect = { budgetSection = it },
            )
        }

        when (budgetSection) {
            // ================================================================
            // 4A. CATEGORIES LIST (Crisp Icon Badges + Smooth Progress Bars)
            // ================================================================
            "CATEGORIES" -> {
                items(activeStatuses, key = { it.category.id }) { status ->
                    AiryCategoryCard(
                        status = status,
                        privacyBlur = privacyBlur,
                        onClick = { editingCategory = status.category },
                    )
                }
            }

            // ================================================================
            // 4B. RECURRING MONTHLY BILLS LIST
            // ================================================================
            "BILLS" -> {
                if (state.recurringBills.isEmpty()) {
                    item {
                        AiryBankingCard {
                            Text(
                                text = "No monthly bills added yet. Tap + Bill above to track due dates.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                } else {
                    item {
                        AiryBankingCard(contentPadding = 16.dp, verticalSpacing = 12.dp) {
                            state.recurringBills.forEachIndexed { idx, bill ->
                                if (idx > 0) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                }
                                val isPaid = bill.lastPaidMonthKey == state.selectedMonthKey
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    MerchantCategoryBadge(
                                        title = bill.title,
                                        categoryId = bill.categoryId,
                                        size = 40.dp,
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = bill.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        Text(
                                            text = "Due day ${bill.dueDayOfMonth}" + if (bill.autoPay) " · Auto-pay" else "",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Text(
                                        text = MoneyFormat.maskableWhole(bill.amount, privacyBlur),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    if (isPaid) {
                                        Icon(
                                            imageVector = Icons.Outlined.CheckCircle,
                                            contentDescription = "Paid",
                                            tint = MintPositive,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    } else {
                                        TextButton(onClick = { viewModel.markBillPaidForSelectedMonth(bill) }) {
                                            Text("Paid")
                                        }
                                    }
                                    IconButton(
                                        onClick = { viewModel.deleteRecurringBill(bill.id) },
                                        modifier = Modifier.size(28.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = "Delete",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ================================================================
            // 4C. CLEAN COVER-PHOTO SAVINGS GOALS (Wave 11 · v7.2.0)
            // ================================================================
            else -> {
                val stages = state.wave5WealthAndFreedom.waterfallReport.stages
                val isPhotoAccented = state.wave11CleanVisuals.isPhotoAccented
                val coverMap = state.wave11CleanVisuals.goalCoverMap

                items(stages, key = { "${it.rank}_${it.stageKey}" }) { stage ->
                    val goalKey = stage.stageKey
                    val coverSpec = coverMap[goalKey] ?: com.geist.homekey.domain.FlagshipV72Engine.COVER_NONE
                    val barColor = when (stage.statusCode) {
                        "COMPLETED" -> MintPositive
                        "ACTIVE_FOCUS" -> com.geist.homekey.ui.theme.RoyalBlue
                        else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                    }

                    com.geist.homekey.ui.components.SplitFramePhotoBankingCard(
                        photoSpec = coverSpec,
                        showPhotoFrame = isPhotoAccented && coverSpec != com.geist.homekey.domain.FlagshipV72Engine.COVER_NONE,
                        photoHeight = 138.dp,
                        onPhotoTap = {
                            if (coverSpec.isNotBlank() && coverSpec != com.geist.homekey.domain.FlagshipV72Engine.COVER_NONE) {
                                lightboxGoalPhoto = coverSpec to stage.title
                            }
                        },
                        topEndPill = {
                            com.geist.homekey.ui.components.FloatingGlassPill(
                                text = "Cover",
                                onClick = { coverPickerGoalKeyAndTitle = goalKey to stage.title },
                            )
                        },
                        contentPadding = 16.dp,
                        verticalSpacing = 10.dp,
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stage.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = stage.projectedCompletionMonthLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (!isPhotoAccented || coverSpec == com.geist.homekey.domain.FlagshipV72Engine.COVER_NONE) {
                                TextButton(onClick = { coverPickerGoalKeyAndTitle = goalKey to stage.title }) {
                                    Text("+ Cover")
                                }
                            }
                        }

                        SmoothPillProgressBar(
                            progress = stage.progressFraction,
                            color = barColor,
                            height = 8.dp,
                        )

                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "${MoneyFormat.maskableWhole(stage.currentFundedDollars, privacyBlur)} of ${MoneyFormat.maskableWhole(stage.targetDollars, privacyBlur)}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                            if (stage.activeMonthlyAllocationDollars > 0.5) {
                                Text(
                                    text = "+${MoneyFormat.maskableWhole(stage.activeMonthlyAllocationDollars, privacyBlur)}/mo",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MintPositive,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(84.dp)) }
    }

    coverPickerGoalKeyAndTitle?.let { (goalKey, goalTitle) ->
        com.geist.homekey.ui.components.CleanCoverPhotoPickerSheet(
            sheetTitle = "Cover Photo · $goalTitle",
            currentPhotoSpec = state.wave11CleanVisuals.goalCoverMap[goalKey].orEmpty(),
            allowHidePhoto = true,
            onSelectPhotoSpec = { chosen ->
                if (chosen != com.geist.homekey.domain.FlagshipV72Engine.COVER_NONE && !state.wave11CleanVisuals.isPhotoAccented) {
                    viewModel.setPhotoDensityMode(com.geist.homekey.domain.CleanPhotoDensityMode.PHOTO_ACCENTED)
                }
                viewModel.setGoalCoverPhotoSpec(goalKey, chosen)
            },
            onDismiss = { coverPickerGoalKeyAndTitle = null },
        )
    }

    lightboxGoalPhoto?.let { (spec, title) ->
        com.geist.homekey.ui.components.PinchToZoomPhotoLightboxDialog(
            photoSpec = spec,
            title = title,
            onDismiss = { lightboxGoalPhoto = null },
        )
    }

    // Smart Checkbook Auto-Budget Bottom Sheet (tucked cleanly behind "Auto-Tune" pill!)
    if (showSmartAutoTuneSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSmartAutoTuneSheet = false },
            containerColor = MaterialTheme.colorScheme.background,
        ) {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                item {
                    SmartCheckbookBudgetBuilderCard(
                        state = state,
                        viewModel = viewModel,
                    )
                }
                item { Spacer(Modifier.height(32.dp)) }
            }
        }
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
private fun AiryCategoryCard(
    status: com.geist.homekey.domain.CategoryBudgetStatus,
    privacyBlur: Boolean,
    onClick: () -> Unit,
) {
    val barColor = when {
        status.isOverBudget -> CoralWarn
        status.usageFraction >= 0.80f -> AmberWarn
        else -> MintPositive
    }

    AiryBankingCard(
        onClick = onClick,
        contentPadding = 16.dp,
        verticalSpacing = 10.dp,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            MerchantCategoryBadge(
                title = status.category.name,
                categoryId = status.category.id,
                size = 40.dp,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = status.category.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "${MoneyFormat.maskableWhole(status.spentThisMonth, privacyBlur)} of ${MoneyFormat.maskableWhole(status.category.monthlyLimit, privacyBlur)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = if (status.remainingThisMonth >= 0.0) {
                        "${MoneyFormat.maskableWhole(status.remainingThisMonth, privacyBlur)} left"
                    } else {
                        "${MoneyFormat.maskableWhole(-status.remainingThisMonth, privacyBlur)} over"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (status.isOverBudget) CoralWarn else MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        SmoothPillProgressBar(
            progress = status.usageFraction,
            color = barColor,
            height = 7.dp,
        )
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
    val catId by remember { mutableStateOf(categories.firstOrNull()?.id ?: "cat_utilities") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Recurring Monthly Bill") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Bill Name (e.g. Internet, Electric)") },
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
