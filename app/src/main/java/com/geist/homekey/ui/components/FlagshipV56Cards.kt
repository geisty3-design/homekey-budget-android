package com.geist.homekey.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.geist.homekey.domain.MultiBranchChainAnalyticsReport
import com.geist.homekey.ui.HomeKeyUiState
import com.geist.homekey.ui.HomeKeyViewModel
import com.geist.homekey.ui.theme.AmberWarn
import com.geist.homekey.ui.theme.Brass400
import com.geist.homekey.ui.theme.Brass500
import com.geist.homekey.ui.theme.CoralWarn
import com.geist.homekey.ui.theme.Emerald500
import com.geist.homekey.ui.theme.Emerald800
import com.geist.homekey.ui.theme.MoneyFormat
import java.time.LocalDate
import java.util.Locale

// ============================================================================
// SEASON 2 · WAVE 3 (v5.6.0) — OFFLINE RECEIPT OCR VAULT, SHARED IOUs &
// VENMO/ZELLE PAYBACK MATCHER, MULTI-BRANCH CHAIN CONSOLIDATOR, 1-CLICK
// BALANCE DISCREPANCY PINPOINTER & 48H FREE-TRIAL CANCEL LOCK-SCREEN ALARM
// ============================================================================

@Composable
fun Wave3SmartCheckbookSuiteCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        BalanceDiscrepancyPinpointerCard(state = state, viewModel = viewModel)
        ReceiptOcrVaultSearchCard(state = state, viewModel = viewModel)
        SharedIouAndPaybackMatcherCard(state = state, viewModel = viewModel)
        MultiBranchChainConsolidatorCard(
            report = state.wave3SmartCheckbook.multiBranchAnalyticsReport,
            privacyBlur = privacyBlur,
        )
        FreeTrialCancel48hAlarmCard(state = state, viewModel = viewModel)
    }
}

// ----------------------------------------------------------------------------
// 1. OFFLINE FULL-TEXT RECEIPT OCR VAULT & LINE-ITEM SEARCH
// ----------------------------------------------------------------------------
@Composable
fun ReceiptOcrVaultSearchCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    val rep = state.wave3SmartCheckbook.receiptOcrVaultReport
    var previewPhotoPath by remember { mutableStateOf<String?>(null) }
    var previewTitle by remember { mutableStateOf("") }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.DocumentScanner, contentDescription = null, tint = Emerald500, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Offline Full-Text Receipt OCR Vault",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
                Surface(
                    color = Emerald500.copy(alpha = 0.15f),
                    shape = CircleShape,
                ) {
                    Text(
                        text = "${rep.indexedOcrReceiptsCount}/${rep.totalReceiptsAttachedCount} Indexed",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Emerald500,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Text(
                text = "100% on-device ML Kit text index. Search line items like 'brake pads', 'router', or 'pharmacy' here or directly inside your main Checkbook search bar!",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            OutlinedTextField(
                value = rep.activeSearchQuery,
                onValueChange = { viewModel.setReceiptOcrSearchQuery(it) },
                placeholder = { Text("Search inside receipt text (e.g. brake pads, pharmacy)") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            if (rep.unindexedReceiptsCount > 0) {
                FilledTonalButton(
                    onClick = { viewModel.indexAllUnindexedReceiptsOffline() },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Outlined.DocumentScanner, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Index ${rep.unindexedReceiptsCount} Attached Receipt Photo(s) On-Device",
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            if (rep.searchHits.isEmpty()) {
                Text(
                    text = if (rep.activeSearchQuery.isNotBlank()) {
                        "No indexed receipt photos contain '${rep.activeSearchQuery}'."
                    } else {
                        "No OCR-indexed receipts yet — scan any paper receipt in Checkbook to index every line item offline."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                rep.searchHits.take(10).forEach { hit ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = hit.receiptUri.isNotBlank()) {
                                previewTitle = "${hit.merchantTitle} (${hit.dateIso})"
                                previewPhotoPath = hit.receiptUri
                            },
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(10.dp),
                        ) {
                            if (hit.receiptUri.isNotBlank()) {
                                LocalStoredPhotoThumbnail(
                                    storedPath = hit.receiptUri,
                                    contentDescription = "Receipt thumbnail",
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(10.dp)),
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.ReceiptLong,
                                    contentDescription = null,
                                    tint = Emerald500,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = "${hit.merchantTitle} · ${hit.dateIso}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = MoneyFormat.maskableCents(hit.amountDollars, privacyBlur),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Emerald500,
                                    )
                                }
                                Text(
                                    text = hit.matchedSnippet,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val activePreview = previewPhotoPath
    if (!activePreview.isNullOrBlank()) {
        AlertDialog(
            onDismissRequest = { previewPhotoPath = null },
            title = { Text(previewTitle.ifBlank { "Receipt Photo" }, fontWeight = FontWeight.Bold) },
            text = {
                LocalStoredPhotoThumbnail(
                    storedPath = activePreview,
                    contentDescription = "Full receipt preview",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(380.dp)
                        .clip(RoundedCornerShape(16.dp)),
                )
            },
            confirmButton = {
                TextButton(onClick = { previewPhotoPath = null }) {
                    Text("Close")
                }
            },
        )
    }
}

// ----------------------------------------------------------------------------
// 2. SPLIT-WITH-FRIENDS / FAMILY IOU & VENMO/ZELLE PAYBACK MATCHER
// ----------------------------------------------------------------------------
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SharedIouAndPaybackMatcherCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    val iou = state.wave3SmartCheckbook.sharedIouReport

    var showAddForm by remember { mutableStateOf(false) }
    var friendInput by remember { mutableStateOf("") }
    var titleInput by remember { mutableStateOf("") }
    var totalBillInput by remember { mutableStateOf("") }
    var friendOwesInput by remember { mutableStateOf("") }
    var selectedCatId by remember { mutableStateOf("cat_dining") }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.Group, contentDescription = null, tint = Brass500, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Shared Tabs, IOUs & Venmo/Zelle Matcher",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
                TextButton(onClick = { showAddForm = !showAddForm }) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (showAddForm) "Close" else "Split Tab")
                }
            }

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                StatCell("Owed To You", MoneyFormat.maskableCents(iou.openUnsettledTotalDollars, privacyBlur), Brass500)
                StatCell("Fun Protected", MoneyFormat.maskableWhole(iou.openUnsettledFunBudgetProtectedDollars, privacyBlur), Emerald500)
                StatCell("True Net Wants", MoneyFormat.maskableWhole(iou.truePersonalNetWantSpendDollars, privacyBlur), MaterialTheme.colorScheme.onSurface)
            }

            Text(
                text = "Someone else's half of a group dinner or gift is automatically shielded from blowing up your personal Fun Account weekend runway!",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (showAddForm) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = friendInput,
                        onValueChange = { friendInput = it },
                        label = { Text("Who Owes You? (e.g. Sam)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = titleInput,
                        onValueChange = { titleInput = it },
                        label = { Text("For What? (e.g. Dinner)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = totalBillInput,
                        onValueChange = {
                            totalBillInput = it
                            val tot = it.toDoubleOrNull()
                            if (tot != null && friendOwesInput.isBlank()) {
                                friendOwesInput = String.format(Locale.US, "%.2f", tot / 2.0)
                            }
                        },
                        label = { Text("Full Bill $") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = friendOwesInput,
                        onValueChange = { friendOwesInput = it },
                        label = { Text("Their Share $") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("cat_dining" to "Dining", "cat_fun" to "Entertainment", "cat_shopping" to "Gift / Shopping", "cat_groceries" to "Groceries").forEach { (cid, lbl) ->
                        FilterChip(
                            selected = selectedCatId == cid,
                            onClick = { selectedCatId = cid },
                            label = { Text(lbl, style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                }
                Button(
                    onClick = {
                        val owes = friendOwesInput.toDoubleOrNull() ?: 0.0
                        val tot = totalBillInput.toDoubleOrNull() ?: owes
                        if (friendInput.isNotBlank() && owes > 0.0) {
                            viewModel.addSharedIouRecord(
                                friendName = friendInput,
                                title = titleInput.ifBlank { "Shared Tab" },
                                totalBillDollars = tot,
                                friendOwesDollars = owes,
                                categoryId = selectedCatId,
                            )
                            friendInput = ""
                            titleInput = ""
                            totalBillInput = ""
                            friendOwesInput = ""
                            showAddForm = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Save Shared IOU & Protect Fun Budget", fontWeight = FontWeight.Bold)
                }
            }

            if (iou.suggestedPaybackMatches.isNotEmpty()) {
                iou.suggestedPaybackMatches.forEach { m ->
                    Surface(
                        color = Emerald500.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(12.dp),
                        ) {
                            Text(
                                text = "✓ Auto-Detected Reimbursement (${m.confidenceBadge})",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Emerald500,
                            )
                            Text(
                                text = "'${m.incomeTitle}' (+${MoneyFormat.maskableCents(m.incomeAmountDollars, privacyBlur)} on ${m.incomeDateIso}) matches ${m.friendName}'s ${MoneyFormat.maskableCents(m.friendOwesDollars, privacyBlur)} share for ${m.iouTitle}!",
                                style = MaterialTheme.typography.bodySmall,
                            )
                            FilledTonalButton(
                                onClick = { viewModel.settleSharedIouRecord(m.iouId, m.incomeTxId) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Match & Settle ${m.friendName}'s IOU in 1 Tap", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            if (iou.openRecords.isEmpty()) {
                Text(
                    text = "0 open shared IOUs right now. Tap 'Split Tab' whenever you cover a shared meal, trip, or family gift.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                iou.openRecords.forEach { rec ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${rec.friendName} owes ${MoneyFormat.maskableCents(rec.friendOwesDollars, privacyBlur)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                                Text(
                                    text = "${rec.title} · ${rec.dateIso} (Full bill ${MoneyFormat.maskableCents(rec.totalBillDollars, privacyBlur)})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            TextButton(onClick = { viewModel.settleSharedIouRecord(rec.id) }) {
                                Text("Paid Back")
                            }
                            IconButton(onClick = { viewModel.deleteSharedIouRecord(rec.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------------------------------
// 3. MULTI-BRANCH CHAIN CONSOLIDATOR & VISIT-FREQUENCY ANALYTICS
// ----------------------------------------------------------------------------
@Composable
fun MultiBranchChainConsolidatorCard(
    report: MultiBranchChainAnalyticsReport,
    privacyBlur: Boolean,
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.Storefront, contentDescription = null, tint = Emerald500, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Multi-Branch Chain & 90-Day Visit Analytics",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
                if (report.multiLocationBrandsCount > 0) {
                    Surface(
                        color = Brass500.copy(alpha = 0.16f),
                        shape = CircleShape,
                    ) {
                        Text(
                            text = "${report.multiLocationBrandsCount} Multi-Store Chains",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Brass500,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            Text(
                text = "Consolidates numbered store branches (e.g. WAWA 8042 + WAWA 0193, GIANT #6421 + GIANT #6012) into unified parent brands with visits/mo, avg ticket & 90d drift.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (report.consolidatedBrands.isEmpty()) {
                Text(
                    text = "No trailing 90-day merchant visits yet — sync your Diamond account or log purchases to inspect parent-chain visit frequency.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                report.consolidatedBrands.take(10).forEachIndexed { idx, row ->
                    if (idx > 0) HorizontalDivider()
                    val driftAccent = when (row.driftStatusCode) {
                        "CREEPING_UP" -> AmberWarn
                        "COOLING" -> Emerald500
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = if (row.distinctBranchCount > 1) {
                                    "${row.brandDisplayName} (${row.distinctBranchCount} branches)"
                                } else {
                                    row.brandDisplayName
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "${MoneyFormat.maskableWhole(row.totalSpend90dDollars, privacyBlur)} / 90d",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "${String.format(Locale.US, "%.1f", row.visitsPerMonth)} visits/mo · Avg ${MoneyFormat.maskableCents(row.averageTicketDollars, privacyBlur)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = row.driftBadge,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = driftAccent,
                            )
                        }
                        if (row.distinctBranchCount > 1) {
                            Text(
                                text = "Branches merged: ${row.branchExamples.joinToString(" · ")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Brass500,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------------------------------
// 4. 1-CLICK CHECKBOOK-VS-BANK BALANCE DISCREPANCY PINPOINTER
// ----------------------------------------------------------------------------
@Composable
fun BalanceDiscrepancyPinpointerCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    val rep = state.wave3SmartCheckbook.balanceDiscrepancyReport
    var statementOverrideInput by remember(state.settings["discrepancyBankBalanceOverride"]) {
        mutableStateOf(state.settings["discrepancyBankBalanceOverride"].orEmpty())
    }
    var showOverrideField by remember { mutableStateOf(rep.isUsingManualBankStatementOverride) }

    val aligned = rep.statusCode == "ALIGNED_EXACT"

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Emerald800),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(18.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = if (aligned) Icons.Outlined.CheckCircle else Icons.Outlined.FactCheck,
                        contentDescription = null,
                        tint = Brass400,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "1-CLICK BANK vs. CHECKBOOK PINPOINTER",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Brass400,
                    )
                }
                Surface(
                    color = Color.White.copy(alpha = 0.16f),
                    shape = CircleShape,
                    modifier = Modifier.clickable { showOverrideField = !showOverrideField },
                ) {
                    Text(
                        text = if (rep.isUsingManualBankStatementOverride) "Custom Bank $" else "Compare Bank $",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Text(
                text = rep.statusHeadline,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )

            if (rep.hasLiveCheckingAccount) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    DarkKpi("Bank Balance", MoneyFormat.maskableCents(rep.comparisonTargetBankDollars, privacyBlur))
                    DarkKpi("Register True", MoneyFormat.maskableCents(rep.checkbookClearedImpliedDollars, privacyBlur))
                    DarkKpi("Gap Isolated", MoneyFormat.maskableCents(rep.rawDiscrepancyDollars, privacyBlur))
                }

                if (showOverrideField) {
                    Surface(
                        color = Color.White.copy(alpha = 0.94f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(10.dp),
                        ) {
                            OutlinedTextField(
                                value = statementOverrideInput,
                                onValueChange = { statementOverrideInput = it },
                                label = { Text("Exact Diamond App Balance $") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            Button(
                                onClick = { viewModel.setDiscrepancyBankBalanceOverride(statementOverrideInput) },
                                colors = ButtonDefaults.buttonColors(containerColor = Emerald800, contentColor = Color.White),
                            ) {
                                Text("Pinpoint")
                            }
                            if (rep.isUsingManualBankStatementOverride) {
                                TextButton(
                                    onClick = {
                                        statementOverrideInput = ""
                                        viewModel.setDiscrepancyBankBalanceOverride("")
                                    }
                                ) {
                                    Text("Reset")
                                }
                            }
                        }
                    }
                }

                if (rep.suspectItems.isNotEmpty()) {
                    Text(
                        text = "Isolated Window (${rep.divergedDateRangeLabel}):",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Brass400,
                    )
                    rep.suspectItems.take(6).forEach { s ->
                        Surface(
                            color = Color.White.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${s.title} · ${MoneyFormat.maskableCents(s.amountDollars, privacyBlur)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White,
                                    )
                                    Text(
                                        text = "${s.dateIso} · ${s.reasonBadge}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.80f),
                                    )
                                }
                                when (s.reasonType) {
                                    "UNCLEARED_CHECK_OR_HOLD" -> TextButton(
                                        onClick = { viewModel.markDiscrepancyTransactionCleared(s.transactionId) }
                                    ) {
                                        Text("Mark Cleared", color = Brass400, fontWeight = FontWeight.ExtraBold)
                                    }
                                    "DUPLICATE_MANUAL_ENTRY" -> TextButton(
                                        onClick = { viewModel.removeDuplicateManualDiscrepancyEntry(s.transactionId) }
                                    ) {
                                        Text("Remove Dup", color = Color(0xFFFCA5A5), fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------------------------------
// 5. FREE-TRIAL & PROMO-RATE "CANCEL 48H BEFORE CHARGE" LOCK-SCREEN ALARM
// ----------------------------------------------------------------------------
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FreeTrialCancel48hAlarmCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    val rep = state.wave3SmartCheckbook.freeTrialAlarmReport
    val lockScreenEnabled = state.settings["guardrailFreeTrial48hAlertEnabled"] != "false"

    var showAddForm by remember { mutableStateOf(false) }
    var serviceInput by remember { mutableStateOf("") }
    var chargeDateInput by remember { mutableStateOf(LocalDate.now().plusDays(7).toString()) }
    var amountInput by remember { mutableStateOf("14.99") }
    var cadenceInput by remember { mutableStateOf("MONTHLY") }
    var noteInput by remember { mutableStateOf("") }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = if (rep.urgent48hAlertRows.isNotEmpty()) Icons.Outlined.WarningAmber else Icons.Outlined.NotificationsActive,
                        contentDescription = null,
                        tint = if (rep.urgent48hAlertRows.isNotEmpty()) CoralWarn else Brass500,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Free-Trial 'Cancel 48h Before Charge' Alarm",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
                TextButton(onClick = { showAddForm = !showAddForm }) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (showAddForm) "Close" else "Add Trial")
                }
            }

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Pixel 10 Pro XL 48-Hour Lock-Screen Alert",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Saved so far by canceling trials: ${MoneyFormat.maskableWhole(rep.annualizedDollarsProtectedByCanceledTrials, privacyBlur)}/yr",
                        style = MaterialTheme.typography.labelSmall,
                        color = Emerald500,
                    )
                }
                Switch(
                    checked = lockScreenEnabled,
                    onCheckedChange = { enabled ->
                        viewModel.saveSetting("guardrailFreeTrial48hAlertEnabled", if (enabled) "true" else "false")
                    },
                )
            }

            if (showAddForm) {
                OutlinedTextField(
                    value = serviceInput,
                    onValueChange = { serviceInput = it },
                    label = { Text("Trial / Promo Service (e.g. Apple TV+ 7-Day Trial)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(7L to "+7 Days", 14L to "+14 Days", 30L to "+30 Days", 90L to "+90 Days").forEach { (days, lbl) ->
                        AssistChip(
                            onClick = { chargeDateInput = LocalDate.now().plusDays(days).toString() },
                            label = { Text(lbl) },
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = chargeDateInput,
                        onValueChange = { chargeDateInput = it },
                        label = { Text("1st Charge (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.weight(1.2f),
                    )
                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = { amountInput = it },
                        label = { Text("Draft $") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(0.8f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = cadenceInput == "MONTHLY",
                        onClick = { cadenceInput = "MONTHLY" },
                        label = { Text("Monthly Renewal") },
                    )
                    FilterChip(
                        selected = cadenceInput == "ANNUAL",
                        onClick = { cadenceInput = "ANNUAL" },
                        label = { Text("Annual Renewal") },
                    )
                }
                OutlinedTextField(
                    value = noteInput,
                    onValueChange = { noteInput = it },
                    label = { Text("Where to Cancel (optional, e.g. Play Store -> Subscriptions)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = {
                        val amt = amountInput.toDoubleOrNull() ?: 0.0
                        if (serviceInput.isNotBlank()) {
                            viewModel.addFreeTrialCancelAlarm(
                                serviceName = serviceInput,
                                firstChargeDateIso = chargeDateInput,
                                postTrialAmountDollars = amt,
                                billingCadence = cadenceInput,
                                cancelNote = noteInput,
                            )
                            serviceInput = ""
                            noteInput = ""
                            showAddForm = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Arm 48-Hour Cancel Lock-Screen Alarm", fontWeight = FontWeight.Bold)
                }
            }

            if (rep.rows.isEmpty()) {
                Text(
                    text = "0 active free trials tracked. Log any 7-day or 30-day trial above so it never silently drafts your card!",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                rep.rows.forEach { row ->
                    val accent = when (row.statusCode) {
                        "FIRE_48H_ALERT", "PAST_DRAFT_CHECK" -> CoralWarn
                        "DUE_WITHIN_7D" -> AmberWarn
                        "CANCELED_SAFE" -> Emerald500
                        else -> Brass500
                    }
                    Surface(
                        color = accent.copy(alpha = 0.10f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${row.record.serviceName} · ${MoneyFormat.maskableCents(row.record.postTrialAmountDollars, privacyBlur)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                                Text(
                                    text = row.urgencyBadge + if (row.record.cancelNote.isNotBlank()) " · ${row.record.cancelNote}" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = accent,
                                )
                            }
                            OutlinedButton(
                                onClick = { viewModel.toggleFreeTrialCanceled(row.record.id) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            ) {
                                Text(
                                    text = if (row.record.isCanceled) "Re-Arm" else "Canceled ✓",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            IconButton(onClick = { viewModel.deleteFreeTrialCancelAlarm(row.record.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DarkKpi(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.75f))
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = Color.White)
    }
}

@Composable
private fun StatCell(label: String, value: String, color: Color) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = color)
    }
}
