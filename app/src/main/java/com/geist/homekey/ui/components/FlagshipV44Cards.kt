package com.geist.homekey.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AssignmentReturn
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.geist.homekey.ui.HomeKeyUiState
import com.geist.homekey.ui.HomeKeyViewModel
import com.geist.homekey.ui.theme.AmberWarn
import com.geist.homekey.ui.theme.Brass400
import com.geist.homekey.ui.theme.Brass500
import com.geist.homekey.ui.theme.CoralWarn
import com.geist.homekey.ui.theme.Emerald500
import com.geist.homekey.ui.theme.Emerald950
import com.geist.homekey.ui.theme.MoneyFormat
import java.util.Locale
import kotlin.math.abs

// ============================================================================
// 1. PENDING-CHECK & UNCLEARED-HOLD FLOAT SHIELD (Checkbook -> Ledger)
// ============================================================================

@Composable
fun PendingFloatShieldCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val r = state.pendingFloatReport
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    var expanded by remember(r.unclearedItems.isNotEmpty()) {
        mutableStateOf(r.unclearedItems.isNotEmpty())
    }

    val badgeColor = when {
        !r.hasLinkedChecking -> Brass500
        r.breaks250SafetyCushion -> CoralWarn
        r.unclearedOutflowTotal > 0.0 -> AmberWarn
        else -> Emerald500
    }
    val badgeLabel = when {
        !r.hasLinkedChecking -> "No Checking"
        r.breaks250SafetyCushion -> "Buffer Alert"
        r.unclearedOutflowTotal > 0.0 -> "${r.unclearedItems.size} Uncleared"
        else -> "All Settled"
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = if (r.breaks250SafetyCushion) Icons.Outlined.WarningAmber else Icons.Outlined.Shield,
                        contentDescription = null,
                        tint = badgeColor,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Pending-Check & Float Shield",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = if (r.hasLinkedChecking) {
                                "True Available: ${MoneyFormat.maskableCents(r.trueAvailableCheckingAfterFloat, privacyBlur)}"
                            } else {
                                "Protects Checking from uncashed checks & holds"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = badgeColor.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(999.dp),
                    ) {
                        Text(
                            text = badgeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = badgeColor,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = if (expanded) "Collapse" else "Expand",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    if (r.hasLinkedChecking) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            V44MetricCol(
                                label = "Posted Checking",
                                value = MoneyFormat.maskableWhole(r.postedCheckingBalance, privacyBlur),
                            )
                            V44MetricCol(
                                label = "Uncleared Float",
                                value = "-${MoneyFormat.maskableWhole(r.unclearedOutflowTotal, privacyBlur)}",
                                accent = if (r.unclearedOutflowTotal > 0.0) AmberWarn else Emerald500,
                            )
                            V44MetricCol(
                                label = "True Available",
                                value = MoneyFormat.maskableWhole(r.trueAvailableCheckingAfterFloat, privacyBlur),
                                accent = if (r.breaks250SafetyCushion) CoralWarn else Emerald500,
                                alignEnd = true,
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                    }

                    Text(
                        text = r.statusHeadline,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (r.breaks250SafetyCushion) CoralWarn else MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    if (r.unclearedItems.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        HorizontalDivider()
                        Spacer(Modifier.height(8.dp))

                        r.unclearedItems.take(6).forEach { item ->
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = buildString {
                                            if (!item.checkNumber.isNullOrBlank()) {
                                                append("Check #${item.checkNumber} · ")
                                            }
                                            append(item.title)
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${item.dateIso} · ${item.daysPending}d pending · " +
                                            (if (item.isOutflow) "-" else "+") +
                                            MoneyFormat.maskableCents(item.amount, privacyBlur),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                TextButton(
                                    onClick = { viewModel.markTransactionClearedNow(item.transactionId) },
                                ) {
                                    Text("Clear", fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        if (r.unclearedItems.size > 1) {
                            Spacer(Modifier.height(6.dp))
                            FilledTonalButton(
                                onClick = { viewModel.markAllPendingFloatCleared() },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Mark All ${r.unclearedItems.size} Pending Items Cleared")
                            }
                        }
                    }
                }
            }
        }
    }
}

// ============================================================================
// 2. SMART REFUND, RETURN & WORK-REIMBURSEMENT TRACKER (Checkbook -> Ledger)
// ============================================================================

@Composable
fun SmartRefundAndReimbursementCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val r = state.smartRefundReport
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"

    var showAddForm by remember { mutableStateOf(false) }
    var expanded by remember(r.awaitingCount) { mutableStateOf(r.awaitingCount > 0) }
    var titleInput by remember { mutableStateOf("") }
    var amountInput by remember { mutableStateOf("") }
    var selectedKind by remember { mutableStateOf("STORE_RETURN") }

    val badgeColor = when {
        r.overdue14dCount > 0 -> CoralWarn
        r.awaitingCount > 0 -> Brass500
        else -> Emerald500
    }
    val badgeText = when {
        r.overdue14dCount > 0 -> "${r.overdue14dCount} Overdue 14d+"
        r.awaitingCount > 0 -> "${r.awaitingCount} Awaiting (${MoneyFormat.maskableWhole(r.totalAwaitingRefundDollars, privacyBlur)})"
        else -> "0 Pending"
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AssignmentReturn,
                        contentDescription = null,
                        tint = badgeColor,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Returns & Work Reimbursements",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = if (r.totalAwaitingRefundDollars > 0.0) {
                                "Net Month Spend After Refunds: ${MoneyFormat.maskableWhole(r.adjustedMonthSpendAfterExpectedRefunds, privacyBlur)}"
                            } else {
                                "Track store returns & work expenses until refunded"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = badgeColor.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(999.dp),
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = badgeColor,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = if (expanded) "Collapse" else "Expand",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    if (r.rows.isEmpty() && !showAddForm) {
                        Text(
                            text = "No returns or work reimbursements tagged right now. Tag an item when you mail back a return or cover a reimbursable work charge so it doesn't distort your true monthly spend.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(8.dp))
                    }

                    r.rows.take(6).forEach { row ->
                        val isAwaiting = row.item.status == "AWAITING"
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = row.item.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        val kindLabel = if (row.item.kind == "WORK_REIMBURSEMENT") "Work Reimb." else "Store Return"
                                        val waitLabel = if (isAwaiting) "${row.daysWaiting}d waiting" else "Credited"
                                        Text(
                                            text = "$kindLabel · ${MoneyFormat.maskableCents(row.item.expectedAmount, privacyBlur)} · $waitLabel",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (row.isOverdue14Days) CoralWarn else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    if (isAwaiting) {
                                        TextButton(onClick = { viewModel.markPendingRefundCredited(row.item.id) }) {
                                            Text("Credited", fontWeight = FontWeight.Bold)
                                        }
                                    } else {
                                        Icon(
                                            imageVector = Icons.Outlined.CheckCircle,
                                            contentDescription = "Credited",
                                            tint = Emerald500,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    IconButton(
                                        onClick = { viewModel.deletePendingRefundItem(row.item.id) },
                                        modifier = Modifier.size(32.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = "Remove",
                                            modifier = Modifier.size(17.dp),
                                        )
                                    }
                                }

                                if (!row.detectedMatchingCreditTitle.isNullOrBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "Possible credit spotted: ${row.detectedMatchingCreditTitle}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Emerald500,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                } else if (row.isOverdue14Days) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "Over 14 days without a matching refund credit — follow up with merchant/payroll.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CoralWarn,
                                    )
                                }
                            }
                        }
                    }

                    if (showAddForm) {
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = selectedKind == "STORE_RETURN",
                                onClick = { selectedKind = "STORE_RETURN" },
                                label = { Text("Store Return") },
                            )
                            FilterChip(
                                selected = selectedKind == "WORK_REIMBURSEMENT",
                                onClick = { selectedKind = "WORK_REIMBURSEMENT" },
                                label = { Text("Work Reimb.") },
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            OutlinedTextField(
                                value = titleInput,
                                onValueChange = { titleInput = it },
                                label = { Text("Merchant / Item") },
                                singleLine = true,
                                modifier = Modifier.weight(1.35f),
                            )
                            OutlinedTextField(
                                value = amountInput,
                                onValueChange = { amountInput = it },
                                label = { Text("Expected $") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(0.9f),
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.End,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            TextButton(onClick = { showAddForm = false }) {
                                Text("Cancel")
                            }
                            Spacer(Modifier.width(6.dp))
                            Button(
                                onClick = {
                                    val amt = amountInput.replace(",", "").replace("$", "").trim().toDoubleOrNull() ?: 0.0
                                    if (titleInput.isNotBlank() && amt > 0.0) {
                                        viewModel.addPendingRefundItem(
                                            title = titleInput,
                                            expectedAmount = amt,
                                            kind = selectedKind,
                                        )
                                        titleInput = ""
                                        amountInput = ""
                                        showAddForm = false
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Brass400,
                                    contentColor = Emerald950,
                                ),
                            ) {
                                Text("Save Tracker", fontWeight = FontWeight.Bold)
                            }
                        }
                    } else {
                        Spacer(Modifier.height(6.dp))
                        FilledTonalButton(
                            onClick = { showAddForm = true },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Track Expected Refund or Reimbursement")
                        }
                    }
                }
            }
        }
    }
}

// ============================================================================
// 3. PAYCHECK-TO-PAYCHECK CURRENT PAY-PERIOD ENVELOPE SLICER (Budget -> Payday)
// ============================================================================

@Composable
fun PayPeriodEnvelopeSlicerCard(
    state: HomeKeyUiState,
) {
    val r = state.payPeriodSlicerReport
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AccountBalanceWallet,
                        contentDescription = null,
                        tint = Emerald500,
                        modifier = Modifier.size(21.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Current Pay-Period Envelope Slicer",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "${r.daysUntilNextPayday}d until next payday (${r.nextPaydayDateIso})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Surface(
                    color = Emerald500.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(999.dp),
                ) {
                    Text(
                        text = "${(r.payPeriodFractionOfRemainingMonth * 100).toInt()}% of Mo Left",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Emerald500,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                V44MetricCol(
                    label = "Safe Until Payday",
                    value = MoneyFormat.maskableWhole(r.totalSafeToSpendUntilNextPayday, privacyBlur),
                    accent = Emerald500,
                )
                V44MetricCol(
                    label = "Daily Pace Cap",
                    value = "${MoneyFormat.maskableWhole(r.dailySafeAllowanceUntilPayday, privacyBlur)}/day",
                )
                V44MetricCol(
                    label = "Month Days Left",
                    value = "${r.daysRemainingInMonth} days",
                    alignEnd = true,
                )
            }

            Spacer(Modifier.height(8.dp))
            Text(
                text = r.nextPaydaySourceLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            val topSlices = r.categorySlices.filter { it.monthlyRemainingDollars > 0.0 }.take(6)
            if (topSlices.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                HorizontalDivider()
                Spacer(Modifier.height(10.dp))

                topSlices.forEach { slice ->
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = slice.categoryName,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "${MoneyFormat.maskableWhole(slice.monthlyRemainingDollars, privacyBlur)} left full month · ${MoneyFormat.maskableCents(slice.perDayUntilPaydayDollars, privacyBlur)}/day",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = MoneyFormat.maskableWhole(slice.safeAllowanceUntilNextPayday, privacyBlur),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Emerald500,
                        )
                    }
                }
            }
        }
    }
}

// ============================================================================
// 4. AUTOMATIC RECURRING-BILL MATCHER & VARIANCE WATCHDOG (Budget -> Bills)
// ============================================================================

@Composable
fun RecurringBillAutoMatcherCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val r = state.recurringBillAutoMatchReport
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"

    if (state.recurringBills.isEmpty()) return

    val statusColor = when {
        r.spikeCount > 0 -> CoralWarn
        r.autoMarkableCount > 0 -> Brass500
        else -> Emerald500
    }
    val statusBadge = when {
        r.spikeCount > 0 -> "${r.spikeCount} Spike Alert"
        r.autoMarkableCount > 0 -> "${r.autoMarkableCount} Ready to Mark"
        else -> "${r.matchedBills.size} Matched"
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.EventRepeat,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(21.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Auto-Bill Matcher & Variance Watch",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "${r.matchedBills.size} charges matched · ${r.unmatchedBillsStillDue.size} still due (${MoneyFormat.maskableWhole(r.totalRemainingUnpaidBillsDollars, privacyBlur)})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Surface(
                    color = statusColor.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(999.dp),
                ) {
                    Text(
                        text = statusBadge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            if (r.matchedBills.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                r.matchedBills.take(6).forEach { m ->
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${m.billTitle} → ${m.matchedTransactionTitle}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val diffTxt = when {
                                abs(m.varianceDollars) < 0.50 -> "On target (${MoneyFormat.maskableWhole(m.expectedAmount, privacyBlur)})"
                                m.varianceDollars > 0 -> "+${MoneyFormat.maskableCents(m.varianceDollars, privacyBlur)} vs expected ${MoneyFormat.maskableWhole(m.expectedAmount, privacyBlur)}"
                                else -> "-${MoneyFormat.maskableCents(abs(m.varianceDollars), privacyBlur)} under expected"
                            }
                            Text(
                                text = "${m.matchedDateIso} · $diffTxt",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (m.isVarianceSpike) CoralWarn else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = MoneyFormat.maskableCents(m.actualPaidAmount, privacyBlur),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (m.isVarianceSpike) CoralWarn else Emerald500,
                        )
                    }
                }
            } else {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "No posted expenses for ${r.selectedMonthKey} match your saved recurring bills yet. As Diamond charges clear, HomeKey automatically pairs them here and flags price hikes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (r.autoMarkableCount > 0) {
                Spacer(Modifier.height(12.dp))
                FilledTonalButton(
                    onClick = { viewModel.autoMarkMatchedBillsPaidForSelectedMonth() },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Auto-Mark ${r.autoMarkableCount} Matched Bill(s) Paid")
                }
            }
        }
    }
}

// ============================================================================
// 5. DIAMOND HYSA DAILY INTEREST ACCRUAL & PASSIVE-YIELD METER (Home -> Savings)
// ============================================================================

@Composable
fun HysaDailyInterestAccrualCard(
    state: HomeKeyUiState,
) {
    val r = state.hysaDailyInterestReport
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    val progressFrac = (r.passiveShareOfMonthlyGoalPercent / 100.0).toFloat().coerceIn(0f, 1f)

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoGraph,
                        contentDescription = null,
                        tint = Emerald500,
                        modifier = Modifier.size(21.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "HYSA Daily Interest & Yield Meter",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = r.apySourceLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Surface(
                    color = Emerald500.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(999.dp),
                ) {
                    Text(
                        text = "+${MoneyFormat.maskableCents(r.dailyInterestAccrualDollars, privacyBlur)}/day",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Emerald500,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                V44MetricCol(
                    label = "MTD Accrued",
                    value = "+${MoneyFormat.maskableCents(r.monthToDateAccruedInterest, privacyBlur)}",
                    accent = Emerald500,
                )
                V44MetricCol(
                    label = "Full Month Est.",
                    value = "+${MoneyFormat.maskableWhole(r.projectedFullMonthInterest, privacyBlur)}/mo",
                )
                V44MetricCol(
                    label = "Annual Yield",
                    value = "+${MoneyFormat.maskableWhole(r.projectedAnnualPassiveYield, privacyBlur)}/yr",
                    accent = Brass500,
                    alignEnd = true,
                )
            }

            Spacer(Modifier.height(12.dp))

            LinearProgressIndicator(
                progress = { progressFrac },
                color = Emerald500,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(999.dp)),
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = r.headlineSummary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (r.postedInterestCreditsYtd > 0.0) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Posted Dividends / Interest Credited YTD: +${MoneyFormat.maskableCents(r.postedInterestCreditsYtd, privacyBlur)}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Emerald500,
                )
            }
        }
    }
}

@Composable
private fun V44MetricCol(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
    alignEnd: Boolean = false,
) {
    Column(
        horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.ExtraBold,
            color = accent,
        )
    }
}
