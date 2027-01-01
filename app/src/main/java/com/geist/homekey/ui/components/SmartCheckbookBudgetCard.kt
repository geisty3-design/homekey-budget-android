package com.geist.homekey.ui.components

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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.geist.homekey.domain.SmartCheckbookCategoryRow
import com.geist.homekey.ui.AppTab
import com.geist.homekey.ui.HomeKeyUiState
import com.geist.homekey.ui.HomeKeyViewModel
import com.geist.homekey.ui.theme.AmberWarn
import com.geist.homekey.ui.theme.Brass500
import com.geist.homekey.ui.theme.CoralWarn
import com.geist.homekey.ui.theme.Emerald500
import com.geist.homekey.ui.theme.MoneyFormat

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SmartCheckbookBudgetBuilderCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
    defaultExpandedDetails: Boolean = false,
) {
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    val rep = state.smartCheckbookBudgetReport
    var showCategoryBreakdown by remember { mutableStateOf(defaultExpandedDetails) }
    val autoSyncMonthly = state.settings["autoSyncCheckbookBudgetMonthly"] != "false"

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            // Header Row
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Surface(
                        color = Emerald500.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = Emerald500,
                            modifier = Modifier
                                .padding(8.dp)
                                .size(20.dp),
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Smart Checkbook Budget",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Text(
                            text = rep.historyWindowLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                val badgeColor = when {
                    !rep.hasRealCheckbookHistory -> AmberWarn
                    rep.isAlreadyAppliedToEnvelopes -> Emerald500
                    else -> Brass500
                }
                val badgeLabel = when {
                    !rep.hasRealCheckbookHistory -> "Sync Bank"
                    rep.isAlreadyAppliedToEnvelopes -> "Active ✓"
                    else -> "Ready"
                }
                Surface(
                    color = badgeColor.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(999.dp),
                ) {
                    Text(
                        text = badgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }

            if (!rep.hasRealCheckbookHistory) {
                Text(
                    text = rep.coachSummaryHeadline,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FilledTonalButton(
                    onClick = { viewModel.selectTab(AppTab.CHECKBOOK) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Outlined.ReceiptLong, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Open Checkbook to Sync or Import Transactions")
                }
                return@Column
            }

            // 3 Smart Strategy Mode Chips
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                val modes = listOf(
                    "SMART_BALANCED" to "Smart Balanced (-15% Wants)",
                    "AGGRESSIVE_SAVE_AND_DEBT" to "Max Save & Debt (-28%)",
                    "EXACT_CHECKBOOK_BASELINE" to "Exact Checkbook Avg",
                )
                modes.forEach { (key, label) ->
                    FilterChip(
                        selected = rep.modeKey == key,
                        onClick = { viewModel.setSmartCheckbookBudgetMode(key, applyImmediately = true) },
                        label = {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (rep.modeKey == key) FontWeight.Bold else FontWeight.Normal,
                            )
                        },
                    )
                }
            }

            // 4-Metric Checkbook Reality vs. Smart Plan Strip
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(12.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "CHECKBOOK INCOME",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "${MoneyFormat.maskableWhole(rep.verifiedCheckbookMonthlyIncomeDollars, privacyBlur)}/mo",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "PREVIOUS SPEND",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "${MoneyFormat.maskableWhole(rep.previousMonthlyTotalSpendDollars, privacyBlur)}/mo",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "NEW SMART BUDGET",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "${MoneyFormat.maskableWhole(rep.smartMonthlyNeedsDollars + rep.smartMonthlyWantsDollars, privacyBlur)}/mo",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Emerald500,
                            )
                            Text(
                                text = "Needs ${MoneyFormat.maskableWhole(rep.smartMonthlyNeedsDollars, privacyBlur)} · Fun ${MoneyFormat.maskableWhole(rep.smartMonthlyWantsDollars, privacyBlur)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "SAVE + DEBT-KILL",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "${MoneyFormat.maskableWhole(rep.totalMonthlyWealthBuildDollars, privacyBlur)}/mo",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Brass500,
                            )
                            Text(
                                text = if (rep.freedMonthlyCashVsPreviousSpendDollars >= 5.0) {
                                    "+${MoneyFormat.maskableWhole(rep.freedMonthlyCashVsPreviousSpendDollars, privacyBlur)}/mo freed vs. prev"
                                } else {
                                    "House ${MoneyFormat.maskableWhole(rep.recommendedMonthlyHouseAndSavingsDollars, privacyBlur)}/mo"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Emerald500,
                            )
                        }
                    }
                }
            }

            // Bi-Weekly Paycheck 3-Account Split + Weekly Fun Guardrail
            Surface(
                color = Emerald500.copy(alpha = 0.10f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = "Every 2-Week Paycheck Split (From Your Checkbook)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Emerald500,
                    )
                    Text(
                        text = "1. Bills: ${MoneyFormat.maskableWhole(rep.perPaycheckBillsAndNeedsDollars, privacyBlur)}  ·  " +
                            "2. Fun: ${MoneyFormat.maskableWhole(rep.perPaycheckFunWantsDollars, privacyBlur)} (${MoneyFormat.maskableWhole(rep.weeklySafeFunSpendingDollars, privacyBlur)}/wk)  ·  " +
                            "3. Save/Debt: ${MoneyFormat.maskableWhole(rep.perPaycheckSavingsAndDebtDollars, privacyBlur)}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            // Expandable Category-by-Category Checkbook Avg -> Smart Limit Table
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                TextButton(
                    onClick = { showCategoryBreakdown = !showCategoryBreakdown },
                ) {
                    Text(
                        text = if (showCategoryBreakdown) {
                            "Hide Checkbook Category Numbers (${rep.activeCategoryCount} active)"
                        } else {
                            "See Checkbook Avg → New Limit (${rep.activeCategoryCount} categories)"
                        },
                        fontWeight = FontWeight.Bold,
                    )
                }

                if (rep.zeroedUnusedCategoryCount > 0) {
                    Text(
                        text = "${rep.zeroedUnusedCategoryCount} unused set to $0",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (showCategoryBreakdown) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    val activeRows = rep.categoryRows.filter {
                        it.previousCheckbookMonthlyAvgDollars > 0.0 || it.smartRecommendedLimitDollars > 0.0
                    }
                    activeRows.forEach { row ->
                        CheckbookCategoryPlanRowItem(row = row, privacyBlur = privacyBlur)
                    }
                }
            }

            // Detected untracked recurring bills prompt if Checkbook spotted bills not yet in Monthly Bills
            if (rep.detectedUntrackedRecurringBillsCount > 0) {
                Surface(
                    color = Brass500.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.EventRepeat,
                                contentDescription = null,
                                tint = Brass500,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "${rep.detectedUntrackedRecurringBillsCount} recurring bill(s) spotted in Checkbook",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        TextButton(
                            onClick = { viewModel.applySmartCheckbookBudget(importDetectedBills = true) },
                        ) {
                            Text("Sync Bills Too", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Auto-Keep Synced Toggle + Primary Apply Button
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Auto-tune monthly from Checkbook",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "Keeps envelopes calibrated as new transactions clear",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = autoSyncMonthly,
                    onCheckedChange = { viewModel.setAutoSyncCheckbookBudgetMonthly(it) },
                )
            }

            Button(
                onClick = { viewModel.applySmartCheckbookBudget(importDetectedBills = true) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (rep.isAlreadyAppliedToEnvelopes) Emerald500.copy(alpha = 0.88f) else Emerald500,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    imageVector = if (rep.isAlreadyAppliedToEnvelopes) Icons.Outlined.CheckCircle else Icons.Outlined.Autorenew,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (rep.isAlreadyAppliedToEnvelopes) {
                        "Applied to All Envelopes · Tap to Refresh From Checkbook"
                    } else {
                        "Apply Smart Checkbook Budget (${MoneyFormat.maskableWhole(rep.recommendedMonthlyHouseAndSavingsDollars, privacyBlur)}/mo Save)"
                    },
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun CheckbookCategoryPlanRowItem(
    row: SmartCheckbookCategoryRow,
    privacyBlur: Boolean,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = row.categoryName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    if (row.topCheckbookMerchants.isNotBlank()) {
                        Text(
                            text = "${row.transactionCount} entries · ${row.topCheckbookMerchants}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${MoneyFormat.maskableWhole(row.previousCheckbookMonthlyAvgDollars, privacyBlur)} → ${MoneyFormat.maskableWhole(row.smartRecommendedLimitDollars, privacyBlur)}/mo",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (row.monthlySavingsVsPreviousSpendDollars >= 5.0) Emerald500 else MaterialTheme.colorScheme.onSurface,
                    )
                    if (row.monthlySavingsVsPreviousSpendDollars >= 5.0) {
                        Text(
                            text = "Saves ${MoneyFormat.maskableWhole(row.monthlySavingsVsPreviousSpendDollars, privacyBlur)}/mo",
                            style = MaterialTheme.typography.labelSmall,
                            color = Emerald500,
                            fontWeight = FontWeight.SemiBold,
                        )
                    } else if (row.groupType == "DEBT" && row.smartRecommendedLimitDollars > row.previousCheckbookMonthlyAvgDollars + 5.0) {
                        Text(
                            text = "+Extra Principal Attack",
                            style = MaterialTheme.typography.labelSmall,
                            color = Brass500,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
            Text(
                text = row.rationaleNote,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
