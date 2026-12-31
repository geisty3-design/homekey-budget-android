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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.geist.homekey.ui.theme.Brass400
import com.geist.homekey.ui.theme.Brass500
import com.geist.homekey.ui.theme.CoralWarn
import com.geist.homekey.ui.theme.Emerald500
import com.geist.homekey.ui.theme.Emerald800
import com.geist.homekey.ui.theme.MoneyFormat

// ============================================================================
// SEASON 2 · WAVE 1 (v5.4.0) — 3-ACCOUNT AUTOPILOT, PAYDAY CHECKLIST,
// FUN WEEKEND RUNWAY, MID-CYCLE BILLS TIMING, OVERTIME SPLITTER & CLIPBOARD
// ============================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Wave1ThreeAccountAutopilotSuiteCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    val bundle = state.wave1ThreeAccountAutopilot
    val checklist = bundle.paydayChecklist
    val funRunway = bundle.funRunwayAndFreeze
    val billsTiming = bundle.billsTimingGuardrail
    val extraSplit = bundle.extraInflowSplitter
    val clipRows = bundle.clipboardRows

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // 1. Interactive Payday 3-Account Transfer Checklist & Plaid Clear-Verifier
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
                    Text(
                        text = "PAYDAY 3-ACCOUNT EXECUTION CHECKLIST",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Brass400,
                    )
                    if (checklist.hasDetectedPaycheck) {
                        Surface(
                            color = Color.White.copy(alpha = 0.18f),
                            shape = CircleShape,
                        ) {
                            Text(
                                text = "${checklist.completedStepsCount}/3 Done",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (checklist.allStepsComplete) Color(0xFFA7F3D0) else Brass400,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                            )
                        }
                    }
                }

                Text(
                    text = checklist.statusHeadline,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                )

                if (checklist.hasDetectedPaycheck) {
                    checklist.steps.forEach { step ->
                        Surface(
                            color = if (step.isCompleted) {
                                Emerald500.copy(alpha = 0.24f)
                            } else {
                                Color.White.copy(alpha = 0.10f)
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    viewModel.togglePaydayThreeAccountStep(checklist.paydayTxId, step.stepKey)
                                },
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(
                                        imageVector = if (step.isCompleted) {
                                            Icons.Outlined.CheckBox
                                        } else {
                                            Icons.Outlined.CheckBoxOutlineBlank
                                        },
                                        contentDescription = null,
                                        tint = if (step.isCompleted) Color(0xFFA7F3D0) else Brass400,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = step.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color.White,
                                        )
                                        Text(
                                            text = step.instruction,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White.copy(alpha = 0.82f),
                                        )
                                    }
                                }
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = step.verificationBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (step.isCompleted) Color(0xFFA7F3D0) else Brass400,
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Dedicated "Fun / Spending Account" Weekend & Daily Runway + 80% Freeze Guard
        val freezeAccent = when (funRunway.freezeStatusCode) {
            "FREEZE_UNTIL_PAYDAY" -> CoralWarn
            "WATCH_80_PCT" -> AmberWarn
            else -> Brass500
        }
        Card(
            shape = RoundedCornerShape(20.dp),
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
                    Text(
                        text = "Fun Account Weekend & Daily Runway",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Surface(
                        color = freezeAccent.copy(alpha = 0.16f),
                        shape = CircleShape,
                    ) {
                        Text(
                            text = funRunway.freezeBadgeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = freezeAccent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }

                LinearProgressIndicator(
                    progress = { (funRunway.funPercentUsed / 100f).coerceIn(0f, 1f) },
                    color = freezeAccent,
                    trackColor = freezeAccent.copy(alpha = 0.18f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape),
                )

                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    RunwayMetricCol(
                        label = "Fun Left (${funRunway.daysUntilNextPayday}d)",
                        value = MoneyFormat.maskableWhole(funRunway.funRemainingUntilPaydayDollars, privacyBlur),
                        accent = freezeAccent,
                    )
                    RunwayMetricCol(
                        label = "Fri–Sun Weekend Cap",
                        value = MoneyFormat.maskableWhole(funRunway.weekendFriSunSafeBudgetDollars, privacyBlur),
                        accent = Brass500,
                    )
                    RunwayMetricCol(
                        label = "Daily Fun Safe",
                        value = "${MoneyFormat.maskableWhole(funRunway.dailyFunSafeAllowanceDollars, privacyBlur)}/d",
                        accent = Emerald500,
                    )
                }

                Text(
                    text = funRunway.freezeGuidanceMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                if (funRunway.hasVerifiedLiveData && funRunway.redirectAmountIfFrozenDollars >= 20.0) {
                    Surface(
                        color = Emerald500.copy(alpha = 0.10f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "🚀 Wants-Freeze Redirect Bonus: Sweeping ${MoneyFormat.maskableWhole(funRunway.redirectAmountIfFrozenDollars, privacyBlur)} before ${funRunway.nextPaydayIso} accelerates " +
                                (if (funRunway.debtFreeDaysAcceleratedIfFrozen > 0) "Debt-Free by ${funRunway.debtFreeDaysAcceleratedIfFrozen} day(s) & " else "") +
                                "PA House Keys by ${funRunway.houseKeysDaysAcceleratedIfFrozen} day(s)!",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = Emerald500,
                            modifier = Modifier.padding(11.dp),
                        )
                    }
                }

                val funAlertOn = state.settings["guardrailFunFreezeAlertEnabled"] != "false"
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Outlined.NotificationsActive, contentDescription = null, tint = Brass500, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "80% Fun-Card Freeze Lock-Screen Nudge",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Switch(
                        checked = funAlertOn,
                        onCheckedChange = { viewModel.saveSetting("guardrailFunFreezeAlertEnabled", it.toString()) },
                    )
                }
            }
        }

        // 3. Bills Account Calendar-Day Timing & Mid-Cycle Dip Guardrail
        val timingWarn = billsTiming.guardrailStatusCode == "HOLD_EXTRA_IN_BILLS"
        Card(
            shape = RoundedCornerShape(20.dp),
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (timingWarn) Icons.Outlined.CalendarMonth else Icons.Outlined.Shield,
                            contentDescription = null,
                            tint = if (timingWarn) CoralWarn else Emerald500,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Bills Account Mid-Cycle Timing Guardrail",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                    Surface(
                        color = (if (timingWarn) CoralWarn else Emerald500).copy(alpha = 0.15f),
                        shape = CircleShape,
                    ) {
                        Text(
                            text = if (timingWarn) {
                                "Hold +${MoneyFormat.maskableWhole(billsTiming.extraHoldbackRequiredForFloorDollars, privacyBlur)}"
                            } else {
                                "Floor Safe ✓"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (timingWarn) CoralWarn else Emerald500,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }

                Text(
                    text = billsTiming.statusHeadline,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                if (billsTiming.billsDraftingBeforePayday.isNotEmpty()) {
                    billsTiming.billsDraftingBeforePayday.forEach { draft ->
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "• ${draft.draftDateIso} · ${draft.title}",
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "-${MoneyFormat.maskableWhole(draft.amountDollars, privacyBlur)} -> ${MoneyFormat.maskableWhole(draft.projectedBillsBalanceAfterDollars, privacyBlur)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (draft.projectedBillsBalanceAfterDollars < billsTiming.safetyFloorDollars) CoralWarn else Emerald500,
                            )
                        }
                    }
                }
            }
        }

        // 4. Overtime, Side-Cash & Irregular Deposit Instant 3-Account Splitter
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(16.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Bolt, contentDescription = null, tint = Brass500, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Overtime, Side-Cash & Bonus 3-Account Splitter",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }

                Text(
                    text = extraSplit.activeSourceLabel,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                val savedExtraCandidate = state.settings["extraInflowCandidateDollars"]?.toDoubleOrNull() ?: 0.0
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(
                        0.0 to "Auto-Detect (${extraSplit.detectedCandidates.size})",
                        250.0 to "+$250 Extra",
                        500.0 to "+$500 Overtime",
                        1_000.0 to "+$1,000 Bonus",
                    ).forEach { (amt, label) ->
                        FilterChip(
                            selected = kotlin.math.abs(savedExtraCandidate - amt) < 1.0,
                            onClick = { viewModel.setExtraInflowCandidateDollars(amt) },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Guilt-Free Fun Reward %:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(10, 15, 20, 25).forEach { pct ->
                            FilterChip(
                                selected = extraSplit.funRewardSharePercent == pct,
                                onClick = { viewModel.setExtraInflowFunRewardPercent(pct) },
                                label = { Text("$pct%", style = MaterialTheme.typography.labelSmall) },
                            )
                        }
                    }
                }

                if (extraSplit.activeExtraInflowDollars > 0.0) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        RunwayMetricCol(
                            label = "Fun Reward (${extraSplit.funRewardSharePercent}%)",
                            value = MoneyFormat.maskableWhole(extraSplit.guiltFreeFunRewardDollars, privacyBlur),
                            accent = Brass500,
                        )
                        RunwayMetricCol(
                            label = "Debt-Kill Attack",
                            value = MoneyFormat.maskableWhole(extraSplit.extraDebtKillDollars, privacyBlur),
                            accent = AmberWarn,
                        )
                        RunwayMetricCol(
                            label = "Savings Vault",
                            value = MoneyFormat.maskableWhole(extraSplit.extraSavingsVaultDollars, privacyBlur),
                            accent = Emerald500,
                        )
                    }
                }

                Text(
                    text = extraSplit.summaryRecommendation,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // 5. 1-Tap Transfer Amount & Memo Clipboard Helper (for 5-Second Paste in Diamond App)
        TransferClipboardHelperSubCard(
            clipRows = clipRows,
            privacyBlur = privacyBlur,
            viewModel = viewModel,
        )
    }
}

@Composable
fun TransferClipboardHelperSubCard(
    clipRows: List<com.geist.homekey.domain.TransferClipboardHelperRow>,
    privacyBlur: Boolean,
    viewModel: HomeKeyViewModel,
) {
    if (clipRows.isEmpty()) return
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.ContentPaste, contentDescription = null, tint = Emerald500, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "1-Tap Bank Transfer Copy & Memo Helper",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                )
            }
            Text(
                text = "Tap 'Copy $' or 'Copy Memo' to paste exact figures straight into the Diamond Credit Union app in 5 seconds:",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            clipRows.forEachIndexed { idx, row ->
                if (idx > 0) HorizontalDivider()
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = row.bucketTitle,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${MoneyFormat.maskableCents(row.amountDollars, privacyBlur)} · ${row.memoCopyText}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilledTonalButton(
                            onClick = {
                                viewModel.copyTransferToPixelClipboard(
                                    label = "${row.bucketTitle} Amount",
                                    textToCopy = row.rawNumericCopyText,
                                )
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text("Copy $", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = {
                                viewModel.copyTransferToPixelClipboard(
                                    label = "${row.bucketTitle} Memo",
                                    textToCopy = row.memoCopyText,
                                )
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text("Memo", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val fullPlan = clipRows.joinToString("\n") { it.fullSummaryCopyText }
                    viewModel.copyTransferToPixelClipboard("Full 3-Account Transfer Plan", fullPlan)
                },
                colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(6.dp))
                Text("Copy Complete 3-Account Transfer Sheet", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun RunwayMetricCol(
    label: String,
    value: String,
    accent: Color,
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = accent,
        )
    }
}
