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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.geist.homekey.domain.CheckbookLedgerEntry
import com.geist.homekey.domain.FlagshipV56Engine
import com.geist.homekey.domain.OrganizationSectionEngine
import com.geist.homekey.ui.HomeKeyUiState
import com.geist.homekey.ui.HomeKeyViewModel
import com.geist.homekey.ui.components.AiryBankingCard
import com.geist.homekey.ui.components.CheckbookExportAndDossierSheet
import com.geist.homekey.ui.components.CheckbookTransactionEditorSheet
import com.geist.homekey.ui.components.CleanSegmentedBar
import com.geist.homekey.ui.components.MerchantCategoryBadge
import com.geist.homekey.ui.components.StatementReconciliationSheet
import com.geist.homekey.ui.theme.AmberWarn
import com.geist.homekey.ui.theme.MintPositive
import com.geist.homekey.ui.theme.MoneyFormat
import com.geist.homekey.ui.theme.RoyalBlue
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun CheckbookScreen(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
    onOpenQuickLog: (String) -> Unit,
    onOpenReceiptScanner: () -> Unit = {},
    onOpenMoneyCoach: () -> Unit = {},
) {
    val report = state.checkbookReport
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    val ocrTextMap = state.wave3SmartCheckbook.receiptOcrVaultReport.ocrTextByTxId

    var activeView by remember { mutableStateOf("ALL") }
    var searchQuery by remember { mutableStateOf("") }
    var editingEntry by remember { mutableStateOf<CheckbookLedgerEntry?>(null) }
    var showReconciliationSheet by remember { mutableStateOf(false) }
    var showExportSheet by remember { mutableStateOf(false) }
    var lightboxTarget by remember { mutableStateOf<Triple<String, String, String>?>(null) }

    val formattedMonth = remember(state.selectedMonthKey) {
        runCatching {
            YearMonth.parse(state.selectedMonthKey).format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US))
        }.getOrDefault(state.selectedMonthKey)
    }

    val filteredEntries = remember(report.entries, activeView, searchQuery, ocrTextMap) {
        val q = searchQuery.trim()
        report.entries.filter { entry ->
            val tx = entry.transaction
            val typeOk = when (activeView) {
                "EXPENSES" -> tx.type == "EXPENSE"
                "INCOME" -> tx.type == "INCOME"
                else -> true
            }
            if (!typeOk) return@filter false
            if (q.isBlank()) return@filter true
            val ocrMatch = ocrTextMap[tx.id]?.contains(q, ignoreCase = true) == true
            ocrMatch ||
                entry.displayTitle.contains(q, ignoreCase = true) ||
                entry.categoryLabel.contains(q, ignoreCase = true) ||
                tx.note.contains(q, ignoreCase = true)
        }
    }

    val dateGroupedEntries = remember(filteredEntries) {
        filteredEntries.groupBy { it.transaction.dateIso }
            .entries
            .sortedByDescending { it.key }
    }

    val merchantSections = remember(filteredEntries) {
        OrganizationSectionEngine.groupCheckbookEntriesByOrganization(filteredEntries)
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        // ====================================================================
        // 1. MONTH SWITCHER + QUICK ACTIONS (Scan Receipt · Reconcile · Export)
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

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SmallCheckbookActionIcon(
                        icon = Icons.Outlined.DocumentScanner,
                        contentDescription = "Scan Receipt",
                        onClick = onOpenReceiptScanner,
                    )
                    SmallCheckbookActionIcon(
                        icon = Icons.Outlined.FactCheck,
                        contentDescription = "Reconcile",
                        onClick = { showReconciliationSheet = true },
                    )
                    SmallCheckbookActionIcon(
                        icon = Icons.Outlined.FileDownload,
                        contentDescription = "Export CSV/PDF",
                        onClick = { showExportSheet = true },
                    )
                }
            }
        }

        // ====================================================================
        // 2. AIRY CHECKING & MONTHLY FLOW SUMMARY CARD (Zero Stock Photo!)
        // ====================================================================
        item {
            AiryBankingCard(contentPadding = 20.dp, verticalSpacing = 14.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "CHECKING BALANCE",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = MoneyFormat.maskableCents(report.currentCheckingBalance, privacyBlur),
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        Text("Money In", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "+${MoneyFormat.maskableWhole(report.monthMoneyIn, privacyBlur)}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MintPositive,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Column {
                        Text("Spent", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = MoneyFormat.maskableWhole(report.monthMoneyOut, privacyBlur),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("House Saved", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = MoneyFormat.maskableWhole(report.monthSetAsideForHome, privacyBlur),
                            style = MaterialTheme.typography.titleMedium,
                            color = RoyalBlue,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        // ====================================================================
        // 3. SEARCH BAR + CLEAN SEGMENTED FILTER (All · Expenses · Income · Merchants)
        // ====================================================================
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search merchants, notes, or receipts…") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        item {
            CleanSegmentedBar(
                options = listOf(
                    "ALL" to "All",
                    "EXPENSES" to "Expenses",
                    "INCOME" to "Income",
                    "MERCHANTS" to "Merchants",
                ),
                selectedKey = activeView,
                onSelect = { activeView = it },
            )
        }

        // ====================================================================
        // 4A. MERCHANTS / ORGANIZATIONS VIEW (Each Organization Cleanly Separated)
        // ====================================================================
        if (activeView == "MERCHANTS") {
            if (merchantSections.isEmpty()) {
                item {
                    AiryBankingCard {
                        Text(
                            text = "No transactions in $formattedMonth yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                items(merchantSections, key = { it.organizationKey }) { orgSec ->
                    val leadEntry = orgSec.entries.firstOrNull()
                    AiryBankingCard(contentPadding = 16.dp, verticalSpacing = 10.dp) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            MerchantCategoryBadge(
                                title = orgSec.organizationName,
                                categoryId = leadEntry?.transaction?.categoryId ?: "cat_shopping",
                                type = leadEntry?.transaction?.type ?: "EXPENSE",
                                size = 40.dp,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = orgSec.organizationName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "${orgSec.transactionCount} transaction${if (orgSec.transactionCount == 1) "" else "s"} · ${orgSec.categoryLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            val displayTotal = when {
                                orgSec.totalMoneyOut > 0.0 -> MoneyFormat.maskableCents(orgSec.totalMoneyOut, privacyBlur)
                                orgSec.totalMoneyIn > 0.0 -> "+${MoneyFormat.maskableCents(orgSec.totalMoneyIn, privacyBlur)}"
                                else -> MoneyFormat.maskableCents(orgSec.totalHomeSetAside, privacyBlur)
                            }
                            Text(
                                text = displayTotal,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (orgSec.totalMoneyIn > orgSec.totalMoneyOut) MintPositive else MaterialTheme.colorScheme.onSurface,
                            )
                        }

                        orgSec.entries.take(4).forEach { entry ->
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { editingEntry = entry }
                                    .padding(vertical = 2.dp),
                            ) {
                                Text(
                                    text = buildString {
                                        append(formatFriendlyDate(entry.transaction.dateIso))
                                        if (entry.transaction.note.isNotBlank()) append(" · ${entry.transaction.note}")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                if (entry.transaction.receiptUri.isNotBlank()) {
                                    com.geist.homekey.ui.components.InlineCheckbookPhotoThumbnail(
                                        photoSpec = entry.transaction.receiptUri,
                                        contentDescription = "Receipt photo",
                                        size = 34.dp,
                                        onClick = {
                                            lightboxTarget = Triple(
                                                entry.transaction.receiptUri,
                                                entry.displayTitle,
                                                "${formatFriendlyDate(entry.transaction.dateIso)} · ${MoneyFormat.maskableCents(entry.transaction.amount, privacyBlur)}",
                                            )
                                        },
                                    )
                                }
                                Text(
                                    text = MoneyFormat.maskableCents(entry.transaction.amount, privacyBlur),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // ================================================================
            // 4B. DATE-GROUPED COPILOT / MONARCH TRANSACTION LEDGER
            // ================================================================
            if (dateGroupedEntries.isEmpty()) {
                item {
                    AiryBankingCard {
                        Text(
                            text = if (searchQuery.isNotBlank()) {
                                "No matching entries for \"$searchQuery\"."
                            } else {
                                "No entries logged for $formattedMonth yet. Tap + Log below or link your Diamond account."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                dateGroupedEntries.forEach { (dateIso, entriesForDay) ->
                    item(key = "hdr_$dateIso") {
                        Text(
                            text = formatFriendlyDate(dateIso).uppercase(Locale.US),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 4.dp, top = 4.dp),
                        )
                    }
                    item(key = "grp_$dateIso") {
                        AiryBankingCard(contentPadding = 14.dp, verticalSpacing = 10.dp) {
                            entriesForDay.forEachIndexed { idx, entry ->
                                if (idx > 0) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                }
                                AiryTransactionRow(
                                    entry = entry,
                                    privacyBlur = privacyBlur,
                                    onClick = { editingEntry = entry },
                                    onPhotoClick = {
                                        if (entry.transaction.receiptUri.isNotBlank()) {
                                            lightboxTarget = Triple(
                                                entry.transaction.receiptUri,
                                                entry.displayTitle,
                                                "${formatFriendlyDate(entry.transaction.dateIso)} · ${MoneyFormat.maskableCents(entry.transaction.amount, privacyBlur)}",
                                            )
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(88.dp)) }
    }

    lightboxTarget?.let { (photoPath, title, sub) ->
        com.geist.homekey.ui.components.PinchToZoomPhotoLightboxDialog(
            photoSpec = photoPath,
            title = title,
            subtitle = sub,
            onDismiss = { lightboxTarget = null },
        )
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
        CheckbookExportAndDossierSheet(
            state = state,
            onDismiss = { showExportSheet = false },
            onStatusMessage = { msg -> viewModel.saveSetting("lastCloudSyncStatus", msg) },
        )
    }
}

@Composable
private fun AiryTransactionRow(
    entry: CheckbookLedgerEntry,
    privacyBlur: Boolean,
    onClick: () -> Unit,
    onPhotoClick: () -> Unit,
) {
    val tx = entry.transaction
    val isIncome = tx.type == "INCOME"
    val isHome = tx.type == "HOUSE_DEPOSIT"

    val amountColor = when {
        isIncome -> MintPositive
        isHome -> RoyalBlue
        else -> MaterialTheme.colorScheme.onSurface
    }
    val prefix = if (isIncome) "+" else ""

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 3.dp),
    ) {
        MerchantCategoryBadge(
            title = entry.displayTitle,
            categoryId = tx.categoryId,
            type = tx.type,
            size = 42.dp,
        )

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = entry.displayTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (!tx.isCleared) {
                    Surface(
                        color = AmberWarn.copy(alpha = 0.14f),
                        shape = CircleShape,
                    ) {
                        Text(
                            text = "Pending",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberWarn,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                        )
                    }
                }
            }
            val subText = buildString {
                append(entry.categoryLabel)
                if (entry.accountBadge.isNotBlank()) append(" · ${entry.accountBadge}")
                if (tx.note.isNotBlank()) append(" · ${tx.note}")
            }
            Text(
                text = subText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (tx.receiptUri.isNotBlank()) {
            com.geist.homekey.ui.components.InlineCheckbookPhotoThumbnail(
                photoSpec = tx.receiptUri,
                contentDescription = "View receipt or check photo",
                size = 44.dp,
                onClick = onPhotoClick,
            )
        }

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = "$prefix${MoneyFormat.maskableCents(tx.amount, privacyBlur)}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = amountColor,
            )
            Text(
                text = MoneyFormat.maskableWhole(entry.runningBalanceAfter, privacyBlur),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SmallCheckbookActionIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(17.dp),
            )
        }
    }
}

private fun formatFriendlyDate(dateIso: String): String {
    return runCatching {
        val date = LocalDate.parse(dateIso)
        val today = LocalDate.now()
        when (date) {
            today -> "Today"
            today.minusDays(1) -> "Yesterday"
            else -> date.format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.US))
        }
    }.getOrDefault(dateIso)
}
