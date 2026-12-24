package com.geist.homekey.ui.components

import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.geist.homekey.data.SavedPropertyEntity
import com.geist.homekey.domain.CashFlowIntelligenceV3Engine
import com.geist.homekey.domain.HomeMasteryV3Engine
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
import kotlin.math.roundToInt

// ============================================================================
// 1. 30-DAY FORWARD CHECKING FORECAST & LOWEST-BALANCE RADAR CARD
// ============================================================================

@Composable
fun ThirtyDayForecastAndRadarCard(
    state: HomeKeyUiState,
) {
    val forecast = state.thirtyDayForecast
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    var showUpcomingEvents by remember { mutableStateOf(false) }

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
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Outlined.Timeline,
                        contentDescription = null,
                        tint = if (forecast.isLowCushionRisk) CoralWarn else Emerald500,
                        modifier = Modifier.size(21.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "30-Day Checking Forecast",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = if (privacyBlur) "Balances hidden in Privacy Mode" else forecast.statusHeadline,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (forecast.isLowCushionRisk) CoralWarn else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                val scheduledDays = forecast.dailyPoints.filter { it.eventsSummary.isNotEmpty() }
                if (scheduledDays.isNotEmpty()) {
                    TextButton(onClick = { showUpcomingEvents = !showUpcomingEvents }) {
                        Text(if (showUpcomingEvents) "Hide" else "Events (${scheduledDays.size})")
                    }
                }
            }

            if (forecast.dailyPoints.size >= 2) {
                val lineColor = if (forecast.isLowCushionRisk) CoralWarn else Emerald500
                val lowDotColor = Brass500
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(84.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .padding(horizontal = 10.dp, vertical = 12.dp),
                ) {
                    val pts = forecast.dailyPoints
                    val minVal = pts.minOf { it.projectedBalance }
                    val maxVal = pts.maxOf { it.projectedBalance }
                    val range = (maxVal - minVal).coerceAtLeast(50.0)
                    val stepX = size.width / (pts.size - 1).coerceAtLeast(1)

                    fun yOf(bal: Double): Float {
                        val norm = ((bal - minVal) / range).toFloat().coerceIn(0f, 1f)
                        return size.height * (1f - norm)
                    }

                    val strokePath = Path()
                    val fillPath = Path()
                    var minIdx = 0
                    var minSeen = Double.MAX_VALUE

                    pts.forEachIndexed { idx, p ->
                        val x = idx * stepX
                        val y = yOf(p.projectedBalance)
                        if (idx == 0) {
                            strokePath.moveTo(x, y)
                            fillPath.moveTo(x, size.height)
                            fillPath.lineTo(x, y)
                        } else {
                            strokePath.lineTo(x, y)
                            fillPath.lineTo(x, y)
                        }
                        if (p.projectedBalance < minSeen) {
                            minSeen = p.projectedBalance
                            minIdx = idx
                        }
                    }
                    fillPath.lineTo((pts.size - 1) * stepX, size.height)
                    fillPath.close()

                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            listOf(lineColor.copy(alpha = 0.28f), Color.Transparent)
                        ),
                    )
                    drawPath(
                        path = strokePath,
                        color = lineColor,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                    )

                    val lowX = minIdx * stepX
                    val lowY = yOf(pts[minIdx].projectedBalance)
                    drawCircle(color = lowDotColor, radius = 4.5.dp.toPx(), center = Offset(lowX, lowY))
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                V3MiniMetric(
                    label = "Lowest (${forecast.lowestBalanceShortLabel})",
                    value = MoneyFormat.maskableWhole(forecast.lowestProjectedBalance, privacyBlur),
                    accent = if (forecast.isLowCushionRisk) CoralWarn else Emerald500,
                    modifier = Modifier.weight(1f),
                )
                V3MiniMetric(
                    label = "Day-30 Est.",
                    value = MoneyFormat.maskableWhole(forecast.endingBalanceDay30, privacyBlur),
                    accent = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                V3MiniMetric(
                    label = "Safe Set-Aside",
                    value = MoneyFormat.maskableWhole(forecast.safestSetAsideAmount, privacyBlur),
                    accent = Brass500,
                    modifier = Modifier.weight(1f),
                )
            }

            if (showUpcomingEvents) {
                HorizontalDivider()
                forecast.dailyPoints
                    .filter { it.eventsSummary.isNotEmpty() }
                    .take(10)
                    .forEach { pt ->
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pt.shortDateLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    text = pt.eventsSummary.joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                text = "Bal ${MoneyFormat.maskableWhole(pt.projectedBalance, privacyBlur)}",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
            }
        }
    }
}

// ============================================================================
// 2. DUPLICATE-CHARGE & SAME-DAY-OF-MONTH PACE WATCHDOG CARD
// ============================================================================

@Composable
fun SpendWatchdogAndPaceCard(
    state: HomeKeyUiState,
) {
    val wd = state.spendWatchdog
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (wd.duplicateAlerts.isNotEmpty()) Icons.Outlined.WarningAmber else Icons.Outlined.VerifiedUser,
                    contentDescription = null,
                    tint = if (wd.duplicateAlerts.isNotEmpty()) AmberWarn else Emerald500,
                    modifier = Modifier.size(21.dp),
                )
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Spend Pace & Duplicate Watchdog",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = if (privacyBlur) "Pace metrics hidden in Privacy Mode" else wd.paceHeadline,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (wd.hasPriorMonthHistory) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    V3MiniMetric(
                        label = "${wd.currentMonthKey} (Day ${wd.sameDayCutoff})",
                        value = MoneyFormat.maskableWhole(wd.currentMonthSpendThroughDay, privacyBlur),
                        accent = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    V3MiniMetric(
                        label = "${wd.priorMonthKey} (Day ${wd.sameDayCutoff})",
                        value = MoneyFormat.maskableWhole(wd.priorMonthSpendThroughDay, privacyBlur),
                        accent = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    val fasterSlowerColor = if (wd.spendDeltaVsPriorMonth <= 0.0) Emerald500 else CoralWarn
                    val prefix = if (wd.spendDeltaVsPriorMonth > 0.0) "+" else ""
                    V3MiniMetric(
                        label = "vs. Last Month",
                        value = if (privacyBlur) "••••" else "$prefix${MoneyFormat.wholeDollars(wd.spendDeltaVsPriorMonth)}",
                        accent = fasterSlowerColor,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            if (wd.duplicateAlerts.isNotEmpty()) {
                HorizontalDivider()
                wd.duplicateAlerts.forEach { dup ->
                    Surface(
                        color = AmberWarn.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Possible Double Charge · ${dup.merchantTitle}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = AmberWarn,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "${dup.firstDateIso} & ${dup.secondDateIso} (${dup.daysApart}d apart)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                text = MoneyFormat.maskableCents(dup.amount, privacyBlur),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                    }
                }
            } else if (state.allTransactionsCount > 0) {
                Surface(
                    color = Emerald500.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "✓ Zero duplicate double-charges detected across ${state.allTransactionsCount} Diamond entries",
                        style = MaterialTheme.typography.labelSmall,
                        color = Emerald500,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    )
                }
            }
        }
    }
}

// ============================================================================
// 3. 60-SECOND MONTHLY STATEMENT RECONCILIATION SHEET (Checkbook)
// ============================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatementReconciliationSheet(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
    onDismiss: () -> Unit,
) {
    val report = state.checkbookReport
    var statementBalText by remember(report.currentCheckingBalance) {
        mutableStateOf(String.format(Locale.US, "%.2f", report.currentCheckingBalance))
    }

    val targetBal = statementBalText.toDoubleOrNull() ?: report.currentCheckingBalance
    val recon = remember(state.selectedMonthKey, targetBal, report, state.settings["reconciledMonthsJson"]) {
        CashFlowIntelligenceV3Engine.evaluateStatementReconciliation(
            monthKey = state.selectedMonthKey,
            statementTargetBalance = targetBal,
            liveCheckingBalance = report.currentCheckingBalance,
            monthEntries = report.entries,
            reconciledMonthsJson = state.settings["reconciledMonthsJson"],
        )
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.FactCheck, contentDescription = null, tint = Emerald500)
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Reconcile Checkbook (${state.selectedMonthKey})",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = recon.previouslyReconciledStamp.ifBlank {
                            "Match your register against your official Diamond monthly statement"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (recon.previouslyReconciledStamp.isNotBlank()) Emerald500 else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            OutlinedTextField(
                value = statementBalText,
                onValueChange = { statementBalText = it },
                label = { Text("Official Statement Ending Balance ($)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (recon.isBalancedToPenny) Emerald500.copy(alpha = 0.14f) else AmberWarn.copy(alpha = 0.14f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(14.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Cleared Register Balance (${recon.clearedEntryCount} items)", style = MaterialTheme.typography.bodySmall)
                        Text(MoneyFormat.dollarsAndCents(recon.registerClearedBalance), fontWeight = FontWeight.Bold)
                    }
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Pending / Uncleared (${recon.pendingEntryCount} items)", style = MaterialTheme.typography.bodySmall)
                        Text(MoneyFormat.dollarsAndCents(recon.pendingNetAdjustment), fontWeight = FontWeight.SemiBold)
                    }
                    HorizontalDivider()
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = if (recon.isBalancedToPenny) "✓ Balanced to the Penny!" else "Difference to Resolve",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (recon.isBalancedToPenny) Emerald500 else AmberWarn,
                        )
                        Text(
                            text = MoneyFormat.dollarsAndCents(recon.discrepancyDollars),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (recon.isBalancedToPenny) Emerald500 else AmberWarn,
                        )
                    }
                }
            }

            if (report.entries.isNotEmpty()) {
                Text(
                    text = "Check Off Cleared Entries",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
                report.entries.take(20).forEach { entry ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.toggleTransactionClearedQuick(entry.transaction) },
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Checkbox(
                                    checked = entry.transaction.isCleared,
                                    onCheckedChange = { viewModel.toggleTransactionClearedQuick(entry.transaction) },
                                )
                                Column {
                                    Text(entry.displayTitle, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                    Text("${entry.transaction.dateIso} · ${entry.categoryLabel}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Text(
                                text = MoneyFormat.dollarsAndCents(entry.transaction.amount),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }

            Button(
                onClick = {
                    viewModel.markMonthStatementReconciled(state.selectedMonthKey, targetBal)
                    onDismiss()
                },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = Brass500, contentColor = Emerald950),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Lock ${state.selectedMonthKey} Reconciliation", fontWeight = FontWeight.ExtraBold)
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

// ============================================================================
// 4. "MAKE AN OFFER" 3-TIER NEGOTIATION & EARNEST-MONEY PLAYBOOK SHEET
// ============================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MakeAnOfferPlaybookSheet(
    property: SavedPropertyEntity,
    state: HomeKeyUiState,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val playbook = remember(property, state.houseGoal, state.diamondScope.eligibleDiamondCashTotal) {
        HomeMasteryV3Engine.buildOfferPlaybook(
            property = property,
            goal = state.houseGoal,
            realDiamondLiquidCash = state.diamondScope.eligibleDiamondCashTotal,
        )
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Gavel, contentDescription = null, tint = Brass500)
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Make an Offer Playbook",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = "${property.address} · List ${MoneyFormat.wholeDollars(property.askingPrice)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            playbook.tiers.forEachIndexed { idx, tier ->
                val isMiddle = idx == 1
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (isMiddle) Emerald500.copy(alpha = 0.11f) else MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(14.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(tier.tierName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                            Surface(
                                color = if (isMiddle) Emerald500 else Brass500.copy(alpha = 0.22f),
                                shape = CircleShape,
                            ) {
                                Text(
                                    text = tier.badgeLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isMiddle) Color.White else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("Offer Price", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(MoneyFormat.wholeDollars(tier.offerPrice), fontWeight = FontWeight.ExtraBold)
                        }
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("Seller Closing / Repair Credit", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(MoneyFormat.wholeDollars(tier.sellerAssistAskedDollars), fontWeight = FontWeight.Bold, color = Emerald500)
                        }
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("Earnest Deposit (Due in 5d)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = "${MoneyFormat.wholeDollars(tier.earnestMoneyDepositDollars)} " +
                                    (if (tier.earnestCoveredByRealDiamondCash) "✓ In Diamond" else "(Build cash)"),
                                fontWeight = FontWeight.SemiBold,
                                color = if (tier.earnestCoveredByRealDiamondCash) Emerald500 else AmberWarn,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("Net Cash Due at Closing", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(MoneyFormat.wholeDollars(tier.netCashDueAtClosingTable), fontWeight = FontWeight.Bold)
                        }
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("Est. Monthly PITI + HOA", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${MoneyFormat.wholeDollars(tier.estimatedMonthlyPitiHoaPmi)}/mo", fontWeight = FontWeight.ExtraBold)
                        }
                        Text(
                            text = tier.strategyNote,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Button(
                onClick = {
                    val share = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "Offer Strategy — ${property.address}")
                        putExtra(Intent.EXTRA_TEXT, playbook.shareableAgentBrief)
                    }
                    runCatching {
                        context.startActivity(Intent.createChooser(share, "Share Offer Brief with Agent"))
                    }
                },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = Brass500, contentColor = Emerald950),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Share Offer Brief with Agent", fontWeight = FontWeight.ExtraBold)
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

// ============================================================================
// 5. PA HOMEBUYER ASSISTANCE (PHFA K-FIT / KEYSTONE) & TAX SHIELD CARD
// ============================================================================

@Composable
fun PaHomebuyerAssistanceAndTaxCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val pa = state.paAssistanceReport
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    var localGrantInput by remember(pa.config.localGrantDollars) {
        mutableStateOf(
            if (pa.config.localGrantDollars > 0.0) pa.config.localGrantDollars.roundToInt().toString() else ""
        )
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.AccountBalance, contentDescription = null, tint = Emerald500, modifier = Modifier.size(21.dp))
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "PA Homebuyer Assistance & Tax Shield",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Optional PHFA / county assistance — kept 100% separate from your real Diamond cash",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("PHFA K-FIT (5% Forgivable)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text("${MoneyFormat.wholeDollars(pa.kfitFivePercentDollars)} · Forgiven 10%/yr over 10 yrs ($0/mo)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = pa.config.includeKfitFivePercentForgivable,
                            onCheckedChange = { on ->
                                viewModel.updatePaAssistanceConfig(
                                    includeKfitFivePercent = on,
                                    includeKeystoneAdvantage = if (on) false else pa.config.includeKeystoneAdvantageLoan,
                                    localGrantDollars = localGrantInput.toDoubleOrNull() ?: 0.0,
                                )
                            },
                        )
                    }

                    HorizontalDivider()

                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("PHFA Keystone Advantage (0% Loan)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text("${MoneyFormat.wholeDollars(pa.keystoneAdvantageDollars)} · 10-yr 0% APR (~$50/mo)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = pa.config.includeKeystoneAdvantageLoan,
                            onCheckedChange = { on ->
                                viewModel.updatePaAssistanceConfig(
                                    includeKfitFivePercent = if (on) false else pa.config.includeKfitFivePercentForgivable,
                                    includeKeystoneAdvantage = on,
                                    localGrantDollars = localGrantInput.toDoubleOrNull() ?: 0.0,
                                )
                            },
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedTextField(
                    value = localGrantInput,
                    onValueChange = { localGrantInput = it },
                    label = { Text("County / First-Time Grant ($)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedButton(
                    onClick = {
                        viewModel.updatePaAssistanceConfig(
                            includeKfitFivePercent = pa.config.includeKfitFivePercentForgivable,
                            includeKeystoneAdvantage = pa.config.includeKeystoneAdvantageLoan,
                            localGrantDollars = localGrantInput.toDoubleOrNull() ?: 0.0,
                        )
                    },
                    shape = CircleShape,
                ) {
                    Text("Apply")
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                V3MiniMetric(
                    label = "Pure Diamond Gap",
                    value = MoneyFormat.maskableWhole(pa.pureDiamondCashGap, privacyBlur),
                    accent = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                V3MiniMetric(
                    label = "PA Assistance",
                    value = "+${MoneyFormat.wholeDollars(pa.totalAssistanceSelected)}",
                    accent = Brass500,
                    modifier = Modifier.weight(1f),
                )
                V3MiniMetric(
                    label = "Assisted Gap",
                    value = MoneyFormat.maskableWhole(pa.assistedRemainingCashGap, privacyBlur),
                    accent = Emerald500,
                    modifier = Modifier.weight(1f),
                )
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = pa.taxShieldNote,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }
    }
}

// ============================================================================
// 6. 90-DAY CLOSING COUNTDOWN & MOVE-IN MASTER COMMAND CENTER (Home Goal)
// ============================================================================

@Composable
fun ClosingCountdownCommandCenterSection(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val report = state.closingCountdownReport

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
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
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "90-Day Contract-to-Keys Plan",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Text(
                            text = "${report.completedCount} of ${report.totalCount} milestones complete",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Surface(
                        color = Emerald500.copy(alpha = 0.14f),
                        shape = CircleShape,
                    ) {
                        Text(
                            text = "${(report.progressFraction * 100f).roundToInt()}%",
                            style = MaterialTheme.typography.labelLarge,
                            color = Emerald500,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        )
                    }
                }

                LinearProgressIndicator(
                    progress = { report.progressFraction },
                    color = Emerald500,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(CircleShape),
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    V3MiniMetric(
                        label = "Inspection + Appraisal + Move-In",
                        value = MoneyFormat.wholeDollars(report.totalPreClosingAndMoveInPocketCosts),
                        accent = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    V3MiniMetric(
                        label = "Remaining Unpaid",
                        value = MoneyFormat.wholeDollars(report.remainingUnpaidMoveInCosts),
                        accent = Brass500,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        report.milestones.forEach { item ->
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { viewModel.toggleClosingCountdownMilestone(item.key) },
            ) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(16.dp),
                ) {
                    Icon(
                        imageVector = if (item.checked) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (item.checked) Emerald500 else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                    Column(
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = item.phaseLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = Brass500,
                                fontWeight = FontWeight.Bold,
                            )
                            if (item.estimatedOutOfPocket > 0.0) {
                                Text(
                                    text = "~${MoneyFormat.wholeDollars(item.estimatedOutOfPocket)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = item.detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

// ============================================================================
// 7. SMART DEBT-TO-DTI BUYING-POWER UNLOCKER CARD (Mortgage)
// ============================================================================

@Composable
fun DebtToDtiBuyingPowerCard(
    state: HomeKeyUiState,
) {
    val dti = state.debtToDtiReport
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.TrendingUp, contentDescription = null, tint = Emerald500, modifier = Modifier.size(21.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "DTI Buying-Power Unlocker",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }

            Text(
                text = if (privacyBlur) "Balances hidden in Privacy Mode" else dti.headlineRecommendation,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                V3MiniMetric(
                    label = "Per $100/mo Debt Cut",
                    value = "+${MoneyFormat.wholeDollars(dti.buyingPowerPer100MonthlyDebtCut)}",
                    accent = Emerald500,
                    modifier = Modifier.weight(1f),
                )
                V3MiniMetric(
                    label = "Current Debts / mo",
                    value = MoneyFormat.maskableWhole(dti.totalMonthlyDebtObligations, privacyBlur),
                    accent = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                V3MiniMetric(
                    label = "Max Unlockable",
                    value = "+${MoneyFormat.maskableWhole(dti.totalBuyingPowerUnlockableIfDebtFree, privacyBlur)}",
                    accent = Brass500,
                    modifier = Modifier.weight(1f),
                )
            }

            if (dti.rankedPayoffRows.isNotEmpty()) {
                HorizontalDivider()
                dti.rankedPayoffRows.take(4).forEach { row ->
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(row.accountName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1)
                            Text(
                                text = "Bal ${MoneyFormat.maskableWhole(row.balanceDollars, privacyBlur)} · ${MoneyFormat.wholeDollars(row.monthlyPaymentDollars)}/mo",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = "+${MoneyFormat.wholeDollars(row.buyingPowerUnlockedDollars)} Home",
                            style = MaterialTheme.typography.labelLarge,
                            color = Emerald500,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                }
            }
        }
    }
}

// ============================================================================
// 8. MULTI-MONTH FINANCIAL WRAPPED / REAL CASH-FLOW TREND CARD (Spending)
// ============================================================================

@Composable
fun MultiMonthFinancialWrappedCard(
    state: HomeKeyUiState,
) {
    val wrapped = state.multiMonthWrapped
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    if (wrapped.monthsAnalyzedCount == 0) return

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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.BarChart, contentDescription = null, tint = Brass500, modifier = Modifier.size(21.dp))
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Multi-Month Diamond Wrapped",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "${wrapped.monthsAnalyzedCount} month(s) of real Diamond history",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                V3MiniMetric(
                    label = "Total In",
                    value = MoneyFormat.maskableWhole(wrapped.allTimeMoneyIn, privacyBlur),
                    accent = Emerald500,
                    modifier = Modifier.weight(1f),
                )
                V3MiniMetric(
                    label = "Total Out",
                    value = MoneyFormat.maskableWhole(wrapped.allTimeMoneyOut, privacyBlur),
                    accent = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                V3MiniMetric(
                    label = "Avg / Mo",
                    value = MoneyFormat.maskableWhole(wrapped.averageMonthlyOutflow, privacyBlur),
                    accent = Brass500,
                    modifier = Modifier.weight(1f),
                )
            }

            if (wrapped.recentSixMonthsBars.isNotEmpty()) {
                val maxBar = wrapped.recentSixMonthsBars.maxOf { maxOf(it.moneyIn, it.moneyOut) }.coerceAtLeast(1.0)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.Bottom,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 12.dp),
                    ) {
                        wrapped.recentSixMonthsBars.forEach { bar ->
                            val inH = ((bar.moneyIn / maxBar) * 56.0).toFloat().coerceIn(4f, 56f)
                            val outH = ((bar.moneyOut / maxBar) * 56.0).toFloat().coerceIn(4f, 56f)
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    modifier = Modifier.height(58.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(9.dp)
                                            .height(inH.dp)
                                            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                            .background(Emerald500)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .width(9.dp)
                                            .height(outH.dp)
                                            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                            .background(Brass500)
                                    )
                                }
                                Text(
                                    text = bar.shortLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            if (wrapped.topAllTimeMerchants.isNotEmpty()) {
                Text(
                    text = "All-Time Top Places: " + wrapped.topAllTimeMerchants.take(3).joinToString(" · ") {
                        "${it.label} (${MoneyFormat.maskableWhole(it.amount, privacyBlur)})"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun V3MiniMetric(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                color = accent,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
            )
        }
    }
}
