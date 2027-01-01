package com.geist.homekey.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.geist.homekey.R
import com.geist.homekey.domain.CheckbookLedgerEntry
import com.geist.homekey.domain.FlagshipV56Engine
import com.geist.homekey.domain.SpendingDestinationSlice
import com.geist.homekey.ui.HomeKeyUiState
import com.geist.homekey.ui.HomeKeyViewModel
import com.geist.homekey.ui.components.CheckbookTransactionEditorSheet
import com.geist.homekey.ui.components.MultiBranchChainConsolidatorCard
import com.geist.homekey.ui.components.PhotoHeroCard
import com.geist.homekey.ui.components.SpendWatchdogAndPaceCard
import com.geist.homekey.ui.components.StatementReconciliationSheet
import com.geist.homekey.ui.components.ThirtyDayForecastAndRadarCard
import com.geist.homekey.ui.theme.Brass400
import com.geist.homekey.ui.theme.CoralWarn
import com.geist.homekey.ui.theme.Emerald500
import com.geist.homekey.ui.theme.MoneyFormat
import com.geist.homekey.util.HomeKeyCsvAndDossierExporter
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CheckbookScreen(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
    onOpenQuickLog: (String) -> Unit,
    onOpenReceiptScanner: () -> Unit = {},
    onOpenMoneyCoach: () -> Unit = {},
) {
    val context = LocalContext.current
    val report = state.checkbookReport
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    val ocrTextMap = state.wave3SmartCheckbook.receiptOcrVaultReport.ocrTextByTxId

    var breakdownMode by remember { mutableStateOf("CATEGORIES") }
    var filterMode by remember { mutableStateOf("ALL") }
    var searchQuery by remember { mutableStateOf("") }
    var editingEntry by remember { mutableStateOf<CheckbookLedgerEntry?>(null) }
    var showReconciliationSheet by remember { mutableStateOf(false) }
    var showExportSheet by remember { mutableStateOf(false) }
    var batchSelectMode by remember { mutableStateOf(false) }
    var selectedBatchTxIds by remember { mutableStateOf(emptySet<String>()) }
    var showBatchCategoryPicker by remember { mutableStateOf(false) }
    val pinnedCheckbook = state.settings["pinnedCheckbookSection"]
    var checkbookSection by remember {
        mutableStateOf(
            pinnedCheckbook?.takeIf { it in setOf("LEDGER", "ORGANIZATIONS") } ?: "LEDGER"
        )
    }
    var appliedInitialCheckbookPin by remember { mutableStateOf(!pinnedCheckbook.isNullOrBlank()) }

    androidx.compose.runtime.LaunchedEffect(pinnedCheckbook) {
        if (!appliedInitialCheckbookPin && !pinnedCheckbook.isNullOrBlank()) {
            checkbookSection = if (pinnedCheckbook == "ORGANIZATIONS") "ORGANIZATIONS" else "LEDGER"
            appliedInitialCheckbookPin = true
        }
    }

    androidx.compose.runtime.LaunchedEffect(state.requestedSectionKey) {
        val req = state.requestedSectionKey
        if (req in setOf("LEDGER", "ORGANIZATIONS")) {
            checkbookSection = req!!
            appliedInitialCheckbookPin = true
            viewModel.consumeRequestedSection()
        }
    }

    val formattedMonth = remember(state.selectedMonthKey) {
        runCatching {
            YearMonth.parse(state.selectedMonthKey).format(DateTimeFormatter.ofPattern("MMMM yyyy"))
        }.getOrDefault(state.selectedMonthKey)
    }

    val visibleEntries = remember(report.entries, filterMode, searchQuery, ocrTextMap) {
        val q = searchQuery.trim().lowercase(Locale.US)
        report.entries.filter { entry ->
            val typeOk = when (filterMode) {
                "OUT" -> entry.transaction.type == "EXPENSE"
                "IN" -> entry.transaction.type == "INCOME"
                "HOME" -> entry.transaction.type == "HOUSE_DEPOSIT"
                "PENDING" -> !entry.transaction.isCleared
                else -> true
            }
            val searchOk = if (q.isEmpty()) true else {
                entry.displayTitle.lowercase(Locale.US).contains(q) ||
                    entry.categoryLabel.lowercase(Locale.US).contains(q) ||
                    entry.transaction.note.lowercase(Locale.US).contains(q) ||
                    entry.sourceBadge.lowercase(Locale.US).contains(q) ||
                    (ocrTextMap[entry.transaction.id]?.lowercase(Locale.US)?.contains(q) == true)
            }
            typeOk && searchOk
        }
    }

    val checkbookOrgSections = remember(visibleEntries) {
        com.geist.homekey.domain.OrganizationSectionEngine.groupCheckbookEntriesByOrganization(visibleEntries)
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        // 1. Month Switcher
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
                    fontWeight = FontWeight.Bold,
                )
                IconButton(onClick = { viewModel.shiftSelectedMonth(1) }) {
                    Icon(Icons.Outlined.ChevronRight, contentDescription = "Next Month")
                }
            }
        }

        // 2. Checkbook Balance & Monthly Cash-Flow Hero Card
        item {
            PhotoHeroCard(
                imageRes = R.drawable.photo_hero_budget,
                contentDescription = "Checkbook and monthly cash flow",
                scrimTopAlpha = 0.44f,
                scrimBottomAlpha = 0.91f,
            ) {
                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp)) {
                    Text(
                        text = if (report.hasLinkedCheckingBalance) "CHECKING BALANCE" else "REGISTER BALANCE",
                        style = MaterialTheme.typography.labelMedium,
                        color = Brass400,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = MoneyFormat.maskableCents(report.currentCheckingBalance, privacyBlur),
                        style = MaterialTheme.typography.displaySmall,
                        color = Color.White,
                    )

                    Spacer(Modifier.height(16.dp))

                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column {
                            Text("MONEY IN", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.72f))
                            Text(
                                text = "+${MoneyFormat.maskableWhole(report.monthMoneyIn, privacyBlur)}",
                                style = MaterialTheme.typography.titleSmall,
                                color = Color(0xFF86EFAC),
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Column {
                            Text("MONEY OUT", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.72f))
                            Text(
                                text = "-${MoneyFormat.maskableWhole(report.monthMoneyOut, privacyBlur)}",
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("SET ASIDE", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.72f))
                            Text(
                                text = MoneyFormat.maskableWhole(report.monthSetAsideForHome, privacyBlur),
                                style = MaterialTheme.typography.titleSmall,
                                color = Brass400,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }

        // Compact 1-Row Quick Launch: Instant Offline "Ask My Checkbook" & Statement Table OCR
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                FilledTonalButton(
                    onClick = { viewModel.openMoneyTool("ASK_MY_CHECKBOOK_OFFLINE") },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Ask Checkbook", maxLines = 1)
                }
                FilledTonalButton(
                    onClick = { viewModel.openMoneyTool("STATEMENT_TABLE_OCR_IMPORT") },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Statement OCR", maxLines = 1)
                }
            }
        }

        // Clean 2-Pill Switcher: Transactions vs. By Merchant
        item {
            val effectivePinnedCheckbook =
                pinnedCheckbook?.takeIf { it in setOf("LEDGER", "ORGANIZATIONS") } ?: "LEDGER"
            com.geist.homekey.ui.components.ScreenSectionPillBar(
                options = listOf(
                    com.geist.homekey.ui.components.SectionPillOption(
                        key = "LEDGER",
                        label = "Transactions",
                        badgeText = "${visibleEntries.size}",
                    ),
                    com.geist.homekey.ui.components.SectionPillOption(
                        key = "ORGANIZATIONS",
                        label = "By Merchant",
                        badgeText = "${checkbookOrgSections.size}",
                    ),
                ),
                selectedKey = checkbookSection,
                onSelect = { checkbookSection = it },
                pinnedKey = effectivePinnedCheckbook,
                onPinDefault = { opt ->
                    viewModel.pinDefaultSubSection("pinnedCheckbookSection", opt.key, "Checkbook -> ${opt.label}")
                },
            )
        }

        // ====================================================================
        // SECTION 1: TRANSACTIONS (Immediate Running-Balance Register!)
        // ====================================================================
        if (checkbookSection == "LEDGER") {
            if (state.pendingFloatReport.unclearedItems.isNotEmpty()) {
                item {
                    val accent = if (state.pendingFloatReport.breaks250SafetyCushion) CoralWarn else Brass400
                    Surface(
                        color = accent.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.openMoneyTool("FLOAT_SHIELD") },
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        ) {
                            Text(
                                text = "${state.pendingFloatReport.unclearedItems.size} pending check/hold(s) · True Available ${MoneyFormat.maskableWhole(state.pendingFloatReport.trueAvailableCheckingAfterFloat, privacyBlur)}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "Float Shield →",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Emerald500,
                            )
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        FilledTonalButton(
                            onClick = onOpenReceiptScanner,
                            shape = CircleShape,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Scan Receipt", maxLines = 1, softWrap = false, fontWeight = FontWeight.SemiBold)
                        }
                        OutlinedButton(
                            onClick = { showReconciliationSheet = true },
                            shape = CircleShape,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Outlined.FactCheck, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Reconcile", maxLines = 1, softWrap = false, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        OutlinedButton(
                            onClick = { showExportSheet = true },
                            shape = CircleShape,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                Icons.Outlined.FileDownload,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Export CSV / PDF", maxLines = 1, softWrap = false, fontWeight = FontWeight.SemiBold)
                        }
                        OutlinedButton(
                            onClick = { viewModel.selectTab(com.geist.homekey.ui.AppTab.MONEY_TOOLS) },
                            shape = CircleShape,
                            colors = ButtonDefaults.outlinedButtonColors(),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Checkbook Tools", maxLines = 1, softWrap = false, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        OutlinedButton(
                            onClick = { viewModel.openMoneyTool("BALANCE_DISCREPANCY_V56") },
                            shape = CircleShape,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Outlined.FactCheck, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Gap Pinpointer", maxLines = 1, softWrap = false, fontWeight = FontWeight.SemiBold)
                        }
                        OutlinedButton(
                            onClick = { viewModel.openMoneyTool("SHARED_IOU_MATCHER_V56") },
                            shape = CircleShape,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Outlined.Group, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            val iouOpen = state.wave3SmartCheckbook.sharedIouReport.openRecords.size
                            Text(
                                text = if (iouOpen > 0) "Shared IOUs ($iouOpen)" else "Shared IOUs",
                                maxLines = 1,
                                softWrap = false,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }

                    state.reconciledMonthsMap[state.selectedMonthKey]?.takeIf { it.isNotBlank() }?.let { stamp ->
                        Surface(
                            color = Emerald500.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showReconciliationSheet = true },
                        ) {
                            Text(
                                text = "✓ $stamp",
                                style = MaterialTheme.typography.labelSmall,
                                color = Emerald500,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            )
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Checkbook Log (${visibleEntries.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = if (batchSelectMode) {
                                    "Tap rows to multi-select for bulk clear, category, or CSV slice"
                                } else {
                                    "Tap any entry to edit, split, mark pending, or attach a receipt"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(
                                onClick = {
                                    batchSelectMode = !batchSelectMode
                                    if (!batchSelectMode) {
                                        selectedBatchTxIds = emptySet()
                                        showBatchCategoryPicker = false
                                    }
                                }
                            ) {
                                Icon(Icons.Outlined.Checklist, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (batchSelectMode) "Done" else "Select")
                            }
                            TextButton(onClick = { onOpenQuickLog("EXPENSE") }) {
                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Add")
                            }
                        }
                    }

                    if (batchSelectMode) {
                        val selectedEntries = remember(visibleEntries, selectedBatchTxIds) {
                            visibleEntries.filter { it.transaction.id in selectedBatchTxIds }
                        }
                        val batchSummary = remember(selectedEntries, state.selectedMonthKey) {
                            FlagshipV56Engine.evaluateBatchSelectionSummary(selectedEntries, state.selectedMonthKey)
                        }
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(12.dp),
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = "${batchSummary.selectedCount} selected · Out ${MoneyFormat.maskableWhole(batchSummary.grossExpensesDollars, privacyBlur)}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                    )
                                    Row {
                                        TextButton(
                                            onClick = {
                                                selectedBatchTxIds = visibleEntries.map { it.transaction.id }.toSet()
                                            }
                                        ) {
                                            Text("All (${visibleEntries.size})")
                                        }
                                        if (selectedBatchTxIds.isNotEmpty()) {
                                            TextButton(onClick = { selectedBatchTxIds = emptySet() }) {
                                                Text("None")
                                            }
                                        }
                                    }
                                }

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    FilledTonalButton(
                                        onClick = {
                                            viewModel.batchSetTransactionsCleared(selectedBatchTxIds, true)
                                            selectedBatchTxIds = emptySet()
                                            batchSelectMode = false
                                        },
                                        enabled = selectedBatchTxIds.isNotEmpty(),
                                    ) {
                                        Text("Mark Cleared")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            viewModel.batchSetTransactionsCleared(selectedBatchTxIds, false)
                                            selectedBatchTxIds = emptySet()
                                            batchSelectMode = false
                                        },
                                        enabled = selectedBatchTxIds.isNotEmpty(),
                                    ) {
                                        Text("Mark Pending")
                                    }
                                    OutlinedButton(
                                        onClick = { showBatchCategoryPicker = !showBatchCategoryPicker },
                                        enabled = selectedBatchTxIds.isNotEmpty(),
                                    ) {
                                        Text("Bulk Category")
                                    }
                                    FilledTonalButton(
                                        onClick = {
                                            HomeKeyCsvAndDossierExporter.exportAndShareCheckbookCsv(
                                                context = context,
                                                entries = selectedEntries,
                                                scopeLabel = batchSummary.suggestedSliceFilename,
                                                maskAmounts = privacyBlur,
                                            )
                                        },
                                        enabled = selectedEntries.isNotEmpty(),
                                    ) {
                                        Text("Export CSV Slice")
                                    }
                                }

                                if (showBatchCategoryPicker && selectedBatchTxIds.isNotEmpty()) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        state.categories.forEach { cat ->
                                            FilterChip(
                                                selected = false,
                                                onClick = {
                                                    viewModel.batchRecategorizeTransactions(selectedBatchTxIds, cat.id)
                                                    showBatchCategoryPicker = false
                                                    selectedBatchTxIds = emptySet()
                                                    batchSelectMode = false
                                                },
                                                label = { Text(cat.name, style = MaterialTheme.typography.labelSmall) },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search place, category, memo, or receipt OCR text") },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        listOf(
                            "ALL" to "All",
                            "OUT" to "Money Out",
                            "IN" to "Money In",
                            "HOME" to "Set Aside",
                            "PENDING" to "Pending",
                        ).forEach { (k, label) ->
                            FilterChip(
                                selected = filterMode == k,
                                onClick = { filterMode = k },
                                label = { Text(label) },
                            )
                        }
                    }
                }
            }

            if (visibleEntries.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "No entries in $formattedMonth match this filter. Sync your Diamond account or tap Add to start your checkbook log.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(18.dp),
                        )
                    }
                }
            } else {
                val activeQueryLower = searchQuery.trim().lowercase(Locale.US)
                items(visibleEntries, key = { it.transaction.id }) { entry ->
                    val matchedByReceiptOcr = activeQueryLower.isNotEmpty() &&
                        !entry.displayTitle.lowercase(Locale.US).contains(activeQueryLower) &&
                        !entry.categoryLabel.lowercase(Locale.US).contains(activeQueryLower) &&
                        !entry.transaction.note.lowercase(Locale.US).contains(activeQueryLower) &&
                        (ocrTextMap[entry.transaction.id]?.lowercase(Locale.US)?.contains(activeQueryLower) == true)

                    CheckbookLedgerRow(
                        entry = entry,
                        privacyBlur = privacyBlur,
                        batchSelectMode = batchSelectMode,
                        isBatchSelected = entry.transaction.id in selectedBatchTxIds,
                        matchedByReceiptOcr = matchedByReceiptOcr,
                        onClick = {
                            if (batchSelectMode) {
                                val id = entry.transaction.id
                                selectedBatchTxIds = if (id in selectedBatchTxIds) {
                                    selectedBatchTxIds - id
                                } else {
                                    selectedBatchTxIds + id
                                }
                            } else {
                                editingEntry = entry
                            }
                        },
                        onDelete = { viewModel.deleteTransaction(entry.transaction) },
                    )
                }
            }
        }

        // ====================================================================
        // SECTION 2: BY MERCHANT (Each Organization/Merchant in Its Own Card!)
        // ====================================================================
        if (checkbookSection == "ORGANIZATIONS") {
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(18.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "Where Your Money Goes",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilterChip(
                                    selected = breakdownMode == "CATEGORIES",
                                    onClick = { breakdownMode = "CATEGORIES" },
                                    label = { Text("Categories") },
                                )
                                FilterChip(
                                    selected = breakdownMode == "MERCHANTS",
                                    onClick = { breakdownMode = "MERCHANTS" },
                                    label = { Text("Top Places") },
                                )
                            }
                        }

                        val slices: List<SpendingDestinationSlice> =
                            if (breakdownMode == "CATEGORIES") report.topCategories else report.topMerchants

                        if (slices.isEmpty()) {
                            Text(
                                text = "Spending breakdown appears automatically as transactions sync or get logged.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            slices.forEach { slice ->
                                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Text(
                                                text = slice.label,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = "· ${slice.transactionCount}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Text(
                                            text = "${MoneyFormat.maskableWhole(slice.amount, privacyBlur)}  (${slice.sharePercent}%)",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { slice.shareFraction },
                                        color = Emerald500,
                                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(999.dp)),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (state.wave3SmartCheckbook.multiBranchAnalyticsReport.consolidatedBrands.isNotEmpty()) {
                item {
                    MultiBranchChainConsolidatorCard(
                        report = state.wave3SmartCheckbook.multiBranchAnalyticsReport,
                        privacyBlur = privacyBlur,
                    )
                }
            }

            item {
                FilledTonalButton(
                    onClick = { viewModel.openMoneyTool("ORG_CLEANUP_SEASONAL") },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Merchant Cleanup, Spend Caps & Seasonal Curves →",
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Organizations & Merchants (${checkbookOrgSections.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Filter organizations by name or category") },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            if (checkbookOrgSections.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "No organizations or merchants found in $formattedMonth yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(18.dp),
                        )
                    }
                }
            } else {
                items(checkbookOrgSections, key = { it.organizationKey }) { orgSec ->
                    com.geist.homekey.ui.components.CheckbookOrganizationSectionCard(
                        section = orgSec,
                        privacyBlur = privacyBlur,
                        onClickEntry = { editingEntry = it },
                        onDeleteEntry = { viewModel.deleteTransaction(it.transaction) },
                    )
                }
            }
        }

        item { Spacer(Modifier.height(88.dp)) }
    }

    editingEntry?.let { activeEntry ->
        CheckbookTransactionEditorSheet(
            entry = activeEntry,
            categories = state.categories,
            onDismiss = { editingEntry = null },
            onSaveEdit = { newTitle, newCatId, newNote, isCleared, receiptUri, alwaysRule ->
                viewModel.updateCheckbookTransaction(
                    existing = activeEntry.transaction,
                    newTitle = newTitle,
                    newCategoryId = newCatId,
                    newNote = newNote,
                    isCleared = isCleared,
                    receiptUri = receiptUri,
                    alwaysApplyMerchantRule = alwaysRule,
                )
            },
            onSplitTransaction = { firstCatId, firstAmt, firstTitle, secondCatId, secondTitle ->
                viewModel.splitCheckbookTransaction(
                    original = activeEntry.transaction,
                    firstCategoryId = firstCatId,
                    firstAmount = firstAmt,
                    firstTitle = firstTitle,
                    secondCategoryId = secondCatId,
                    secondTitle = secondTitle,
                )
            },
            onDelete = { viewModel.deleteTransaction(activeEntry.transaction) },
        )
    }

    if (showReconciliationSheet) {
        StatementReconciliationSheet(
            state = state,
            viewModel = viewModel,
            onDismiss = { showReconciliationSheet = false },
        )
    }

    if (showExportSheet) {
        com.geist.homekey.ui.components.CheckbookExportAndDossierSheet(
            state = state,
            onDismiss = { showExportSheet = false },
            onStatusMessage = { msg -> viewModel.saveSetting("lastCloudSyncStatus", msg) },
        )
    }
}

@Composable
private fun CheckbookLedgerRow(
    entry: CheckbookLedgerEntry,
    privacyBlur: Boolean,
    batchSelectMode: Boolean = false,
    isBatchSelected: Boolean = false,
    matchedByReceiptOcr: Boolean = false,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    val tx = entry.transaction
    val isCredit = tx.type == "INCOME"
    val isHome = tx.type == "HOUSE_DEPOSIT"

    val amountColor = when {
        isCredit -> Emerald500
        isHome -> Brass400
        else -> MaterialTheme.colorScheme.onSurface
    }
    val signPrefix = when {
        isCredit -> "+"
        else -> "-"
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (batchSelectMode && isBatchSelected) {
                Emerald500.copy(alpha = 0.14f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
        ) {
            if (batchSelectMode) {
                Icon(
                    imageVector = if (isBatchSelected) Icons.Outlined.CheckBox else Icons.Outlined.CheckBoxOutlineBlank,
                    contentDescription = if (isBatchSelected) "Selected" else "Not selected",
                    tint = if (isBatchSelected) Emerald500 else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.width(10.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = entry.displayTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Spacer(Modifier.width(6.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(999.dp),
                    ) {
                        Text(
                            text = entry.sourceBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        )
                    }
                    if (!tx.isCleared) {
                        Spacer(Modifier.width(4.dp))
                        Surface(
                            color = CoralWarn.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(999.dp),
                        ) {
                            Text(
                                text = "Pending",
                                style = MaterialTheme.typography.labelSmall,
                                color = CoralWarn,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                    }
                    if (matchedByReceiptOcr) {
                        Spacer(Modifier.width(4.dp))
                        Surface(
                            color = Brass400.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(999.dp),
                        ) {
                            Text(
                                text = "OCR Match",
                                style = MaterialTheme.typography.labelSmall,
                                color = Emerald500,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                    }
                    if (tx.receiptUri.isNotBlank()) {
                        Spacer(Modifier.width(4.dp))
                        Surface(
                            color = Emerald500.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(999.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ReceiptLong,
                                    contentDescription = "Receipt attached",
                                    tint = Emerald500,
                                    modifier = Modifier.size(11.dp),
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(3.dp))
                val metaParts = buildList {
                    add(tx.dateIso)
                    add(entry.categoryLabel)
                    if (entry.accountBadge.isNotBlank()) add(entry.accountBadge)
                    if (tx.note.isNotBlank()) add(tx.note)
                }
                Text(
                    text = metaParts.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(Modifier.width(10.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "$signPrefix${MoneyFormat.maskableCents(tx.amount, privacyBlur)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = amountColor,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(2.dp))
                HorizontalDivider(modifier = Modifier.width(64.dp), thickness = 0.5.dp)
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Bal ${MoneyFormat.maskableCents(entry.runningBalanceAfter, privacyBlur)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(32.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Delete entry",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                    modifier = Modifier.size(17.dp),
                )
            }
        }
    }
}
