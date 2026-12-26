package com.geist.homekey.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.LockClock
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.geist.homekey.ui.HomeKeyUiState
import com.geist.homekey.ui.HomeKeyViewModel
import com.geist.homekey.ui.theme.AmberWarn
import com.geist.homekey.ui.theme.Brass500
import com.geist.homekey.ui.theme.CoralWarn
import com.geist.homekey.ui.theme.Emerald500
import com.geist.homekey.ui.theme.MoneyFormat
import java.time.LocalDate
import java.util.Locale

// ============================================================================
// 1. 4-WAY LOAN PROGRAM SHOWDOWN (Mortgage -> Calculator)
// ============================================================================

@Composable
fun LoanProgramShowdownCard(
    state: HomeKeyUiState,
) {
    val r = state.loanProgramShowdownReport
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
                        imageVector = Icons.Outlined.AccountBalance,
                        contentDescription = null,
                        tint = Emerald500,
                        modifier = Modifier.size(21.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "4-Way Loan Program Showdown",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Day-1 Cash vs. Monthly PITI vs. 10-Yr Cost",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                val readyCount = r.programs.count { it.diamondCashReadyNow }
                val badgeCol = if (readyCount > 0) Emerald500 else Brass500
                Surface(
                    color = badgeCol.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(999.dp),
                ) {
                    Text(
                        text = "$readyCount/4 Cash Ready",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeCol,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = r.recommendationHeadline,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))

            r.programs.forEach { prog ->
                val isBest10Yr = prog.key == r.lowestTenYearCostProgramKey
                val isBestDay1 = prog.key == r.lowestDayOneCashProgramKey
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(15.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = prog.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = prog.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            val statusCol = if (prog.diamondCashReadyNow) Emerald500 else AmberWarn
                            Surface(
                                color = statusCol.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(999.dp),
                            ) {
                                Text(
                                    text = if (prog.diamondCashReadyNow) "Cash Ready" else "Gap ${MoneyFormat.maskableWhole(prog.diamondCashShortfall, privacyBlur)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = statusCol,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }

                        Spacer(Modifier.height(8.dp))

                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            V45MetricCol(
                                label = if (isBestDay1) "Day-1 Cash ★" else "Day-1 Cash",
                                value = MoneyFormat.maskableWhole(prog.dayOneCashNeeded, privacyBlur),
                                accent = if (isBestDay1) Emerald500 else MaterialTheme.colorScheme.onSurface,
                            )
                            V45MetricCol(
                                label = "Monthly PITI",
                                value = "${MoneyFormat.maskableWhole(prog.monthlyTotalPiti, privacyBlur)}/mo",
                            )
                            V45MetricCol(
                                label = if (isBest10Yr) "10-Yr Total ★" else "10-Yr Total",
                                value = MoneyFormat.maskableWhole(prog.tenYearTotalOutOfPocket, privacyBlur),
                                accent = if (isBest10Yr) Emerald500 else MaterialTheme.colorScheme.onSurface,
                                alignEnd = true,
                            )
                        }
                    }
                }
            }
        }
    }
}

// ============================================================================
// 2. 90-DAY UNDERWRITING CREDIT & BNPL RED-FLAG MONITOR (Overview -> Underwriting)
// ============================================================================

@Composable
fun UnderwritingRedFlagMonitorCard(
    state: HomeKeyUiState,
) {
    val r = state.underwritingRedFlagReport
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"

    val gradeColor = when (r.readinessGrade) {
        "CLEAN" -> Emerald500
        "WATCH" -> AmberWarn
        "ACTION_NEEDED" -> CoralWarn
        else -> Brass500
    }
    val gradeBadge = when (r.readinessGrade) {
        "CLEAN" -> "90d Clean"
        "WATCH" -> "Optimize"
        "ACTION_NEEDED" -> "${r.flags.size} Red Flag(s)"
        else -> "Link Accounts"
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
                        imageVector = if (r.readinessGrade == "ACTION_NEEDED") Icons.Outlined.WarningAmber else Icons.Outlined.VerifiedUser,
                        contentDescription = null,
                        tint = gradeColor,
                        modifier = Modifier.size(21.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "90-Day Underwriting Red-Flag Monitor",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Card utilization, BNPL plans & NSF scan",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Surface(
                    color = gradeColor.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(999.dp),
                ) {
                    Text(
                        text = gradeBadge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = gradeColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                V45MetricCol(
                    label = "Card Utilization",
                    value = String.format(Locale.US, "%.1f%%", r.aggregateCardUtilizationPercent),
                    accent = when {
                        r.aggregateCardUtilizationPercent >= 30.0 -> CoralWarn
                        r.aggregateCardUtilizationPercent >= 10.0 -> AmberWarn
                        else -> Emerald500
                    },
                )
                V45MetricCol(
                    label = "90d BNPL Drafts",
                    value = if (r.bnplChargeCount90d == 0) "0 Clean" else "${r.bnplChargeCount90d} (${MoneyFormat.maskableWhole(r.bnplTotalDollars90d, privacyBlur)})",
                    accent = if (r.bnplChargeCount90d == 0) Emerald500 else AmberWarn,
                )
                V45MetricCol(
                    label = "90d NSF / Fees",
                    value = if (r.nsfOrOverdraftCount90d == 0) "0 Clean" else "${r.nsfOrOverdraftCount90d} Alert",
                    accent = if (r.nsfOrOverdraftCount90d == 0) Emerald500 else CoralWarn,
                    alignEnd = true,
                )
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = r.statusHeadline,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (r.flags.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                r.flags.forEach { flag ->
                    val fCol = if (flag.severity == "HIGH") CoralWarn else AmberWarn
                    Surface(
                        color = fCol.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                            Text(
                                text = flag.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = fCol,
                            )
                            Text(
                                text = flag.detail,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

// ============================================================================
// 3. EARNEST MONEY DEPOSIT (EMD) & WIRE-FRAUD SAFETY TRACKER (Home -> Offer)
// ============================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EarnestMoneyAndWireShieldCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val r = state.earnestMoneyWireReport
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"

    val readyCol = when {
        r.readyInCheckingWith250Buffer -> Emerald500
        r.coveredByTotalDiamondCash -> Brass500
        else -> AmberWarn
    }
    val readyBadge = when {
        r.readyInCheckingWith250Buffer -> "Checking Ready"
        r.coveredByTotalDiamondCash -> "HYSA -> Chk Xfer"
        else -> "Building EMD"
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
                        imageVector = Icons.Outlined.Security,
                        contentDescription = null,
                        tint = readyCol,
                        modifier = Modifier.size(21.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "PA Earnest Money & Wire-Fraud Shield",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Due within ${r.dueWithinDaysOfAcceptance} days of PA contract acceptance",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Surface(
                    color = readyCol.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(999.dp),
                ) {
                    Text(
                        text = readyBadge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = readyCol,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                listOf(1.0, 1.5, 2.0, 3.0).forEach { pct ->
                    FilterChip(
                        selected = kotlin.math.abs(r.emdPercent - pct) < 0.05,
                        onClick = { viewModel.setEmdDepositPercent(pct) },
                        label = { Text("${pct}% EMD") },
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                V45MetricCol(
                    label = "PA Earnest Deposit",
                    value = MoneyFormat.maskableWhole(r.emdDollars, privacyBlur),
                    accent = readyCol,
                )
                V45MetricCol(
                    label = "Liquid Checking",
                    value = MoneyFormat.maskableWhole(r.liquidDiamondCheckingBalance, privacyBlur),
                )
                V45MetricCol(
                    label = "Close Left After EMD",
                    value = MoneyFormat.maskableWhole(r.remainingCashToCloseAfterEmdCredit, privacyBlur),
                    alignEnd = true,
                )
            }

            Spacer(Modifier.height(8.dp))
            Text(
                text = r.statusHeadline,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(Modifier.height(12.dp))
            HorizontalDivider()
            Spacer(Modifier.height(10.dp))

            Text(
                text = "PA Title Wire-Fraud Verification Checklist (${r.wireShieldCompletedCount}/${r.wireShieldSteps.size})",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(6.dp))

            r.wireShieldSteps.forEach { step ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { viewModel.toggleEmdWireShieldStep(step.key) }
                        .padding(vertical = 5.dp),
                ) {
                    Icon(
                        imageVector = if (step.isChecked) Icons.Outlined.CheckBox else Icons.Outlined.CheckBoxOutlineBlank,
                        contentDescription = null,
                        tint = if (step.isChecked) Emerald500 else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = step.title,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (step.isChecked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

// ============================================================================
// 4. POINTS VS. BIGGER DOWN VS. HYSA RESERVE ROI (Mortgage -> PA Closing)
// ============================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PointsVsDownVsHysaRoiCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val r = state.marginalCapitalRoiReport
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
                        imageVector = Icons.Outlined.TrendingUp,
                        contentDescription = null,
                        tint = Emerald500,
                        modifier = Modifier.size(21.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Points vs. Down Payment vs. HYSA ROI",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Where your next extra dollars work hardest",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                listOf(5_000.0, 10_000.0, 15_000.0, 25_000.0).forEach { amt ->
                    FilterChip(
                        selected = kotlin.math.abs(r.extraCapitalDollars - amt) < 1.0,
                        onClick = { viewModel.setMarginalRoiCapitalDollars(amt) },
                        label = { Text("Next ${MoneyFormat.wholeDollars(amt)}") },
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            Text(
                text = r.recommendationHeadline,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))

            r.options.forEach { opt ->
                val isWinner = opt.key == r.winningOptionKey
                Surface(
                    color = if (isWinner) Emerald500.copy(alpha = 0.11f) else MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = (if (isWinner) "★ " else "") + opt.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isWinner) Emerald500 else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "5-Yr: ${if (opt.fiveYearNetWealthBenefit >= 0) "+" else ""}${MoneyFormat.maskableWhole(opt.fiveYearNetWealthBenefit, privacyBlur)}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (opt.fiveYearNetWealthBenefit >= 0) Emerald500 else CoralWarn,
                            )
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = opt.detailSummary,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

// ============================================================================
// 5. RATE-LOCK WINDOW (30d / 45d / 60d), FLOAT-DOWN & EXTENSION PLANNER
// ============================================================================

@Composable
fun RateLockAndFloatDownPlannerCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val r = state.rateLockPlannerReport
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    var closeDateDraft by remember(r.targetCloseDateIso) { mutableStateOf(r.targetCloseDateIso) }

    val selObj = r.windows.firstOrNull { it.windowDays == r.selectedWindowDays } ?: r.windows[1]
    val lockNeedsExtension = selObj.extensionDaysRequired > 0
    val badgeCol = if (lockNeedsExtension) CoralWarn else Emerald500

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
                        imageVector = Icons.Outlined.LockClock,
                        contentDescription = null,
                        tint = badgeCol,
                        modifier = Modifier.size(21.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Rate-Lock Window & Float-Down Planner",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "${r.daysUntilTargetClose}d lock-to-close · Float-down at ${r.floatDownTriggerRatePercent}%",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Surface(
                    color = badgeCol.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(999.dp),
                ) {
                    Text(
                        text = "Best: ${r.recommendedWindowDays}d",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeCol,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                r.windows.forEach { win ->
                    FilterChip(
                        selected = win.windowDays == r.selectedWindowDays,
                        onClick = { viewModel.updateRateLockPlannerParams(windowDays = win.windowDays) },
                        label = { Text("${win.windowDays}-Day (${win.upfrontLockPoints} pts)") },
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedTextField(
                    value = closeDateDraft,
                    onValueChange = { txt ->
                        closeDateDraft = txt
                        if (runCatching { LocalDate.parse(txt.trim()) }.isSuccess) {
                            viewModel.updateRateLockPlannerParams(plannedCloseDateIso = txt.trim())
                        }
                    },
                    label = { Text("Target Closing Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Spacer(Modifier.height(10.dp))

            r.windows.forEach { win ->
                val isRecommended = win.windowDays == r.recommendedWindowDays
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${win.windowDays}-Day Lock (Expires ${win.lockExpirationDateIso})" +
                                if (isRecommended) " ★" else "",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isRecommended) Emerald500 else MaterialTheme.colorScheme.onSurface,
                        )
                        val sub = if (win.extensionDaysRequired > 0) {
                            "Short by ${win.extensionDaysRequired}d · Est. extension fee +${MoneyFormat.maskableWhole(win.estimatedExtensionFeeDollars, privacyBlur)}"
                        } else {
                            "+${win.bufferDaysAfterClose}d closing buffer · Upfront ${MoneyFormat.maskableWhole(win.upfrontLockFeeDollars, privacyBlur)}"
                        }
                        Text(
                            text = sub,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (win.extensionDaysRequired > 0) CoralWarn else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = MoneyFormat.maskableWhole(win.totalEffectiveLockCostDollars, privacyBlur),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (win.extensionDaysRequired > 0) CoralWarn else Emerald500,
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            Text(
                text = r.recommendationHeadline,
                style = MaterialTheme.typography.bodySmall,
                color = if (lockNeedsExtension) CoralWarn else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// ============================================================================
// 6. ON-DEVICE UNDERWRITING DOCUMENT CHECKLIST & STALENESS TRACKER
// ============================================================================

@Composable
fun UnderwritingDocChecklistCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val r = state.underwritingDocTrackerReport
    val progressFrac = (r.readinessPercent / 100f).coerceIn(0f, 1f)

    val badgeCol = when {
        r.staleCount > 0 -> CoralWarn
        r.freshCount == r.totalCount -> Emerald500
        r.freshCount > 0 -> Brass500
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val badgeTxt = when {
        r.staleCount > 0 -> "${r.staleCount} Stale"
        else -> "${r.freshCount}/${r.totalCount} Fresh"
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
                        imageVector = Icons.Outlined.Description,
                        contentDescription = null,
                        tint = Emerald500,
                        modifier = Modifier.size(21.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Underwriting Document & Staleness Vault",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Auto-alerts when 30d paystubs or monthly statements expire",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Surface(
                    color = badgeCol.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(999.dp),
                ) {
                    Text(
                        text = badgeTxt,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeCol,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            LinearProgressIndicator(
                progress = { progressFrac },
                color = if (r.staleCount > 0) AmberWarn else Emerald500,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(999.dp)),
            )

            Spacer(Modifier.height(8.dp))
            Text(
                text = r.nextActionHeadline,
                style = MaterialTheme.typography.bodySmall,
                color = if (r.staleCount > 0) CoralWarn else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))

            r.rows.forEach { row ->
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { viewModel.toggleOrRefreshUnderwritingDoc(row.key) }
                        .padding(vertical = 5.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                    ) {
                        val iconTint = when (row.status) {
                            "FRESH" -> Emerald500
                            "STALE" -> CoralWarn
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        Icon(
                            imageVector = if (row.status == "MISSING") Icons.Outlined.CheckBoxOutlineBlank else Icons.Outlined.CheckBox,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = row.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            val sub = when (row.status) {
                                "FRESH" -> "${row.categoryLabel} · Verified ${row.verifiedDateIso} (${row.daysSinceVerified}d/${row.maxFreshDays}d window)"
                                "STALE" -> "EXPIRED (${row.daysSinceVerified}d old > ${row.maxFreshDays}d limit) · Upload latest month"
                                else -> "${row.categoryLabel} · Freshness window: ${row.maxFreshDays}d"
                            }
                            Text(
                                text = sub,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (row.status == "STALE") CoralWarn else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (row.status == "STALE") {
                        TextButton(
                            onClick = { viewModel.toggleOrRefreshUnderwritingDoc(row.key, forceRefreshToday = true) },
                        ) {
                            Icon(Icons.Outlined.Autorenew, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("Refresh", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun V45MetricCol(
    label: String,
    value: String,
    accent: Color = MaterialTheme.colorScheme.onSurface,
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
