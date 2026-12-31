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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.WarningAmber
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
import com.geist.homekey.ui.theme.Emerald800
import com.geist.homekey.ui.theme.MoneyFormat
import java.util.Locale

// ============================================================================
// WAVE 6 (v4.10.0) — DEBT ELIMINATION, FICO STATEMENT TIMING & RESERVE OPTIMIZATION
// ============================================================================

// 1. AVALANCHE VS. SNOWBALL VS. "MAX-DTI-BUYING-POWER" DEBT PAYOFF ENGINE
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThreeStrategyDebtShowdownCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val r = state.debtEliminationShowdownReport
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    var extraInput by remember(r.extraMonthlyAttackDollars) {
        mutableStateOf(String.format(Locale.US, "%.0f", r.extraMonthlyAttackDollars))
    }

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
                            text = "3-Way Debt & Max-DTI Buying-Power Engine",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Avalanche vs. Snowball vs. Mortgage DTI Booster",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Text(
                text = r.statusHeadline,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (r.hasActiveDebts) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    V410MetricCol(
                        label = "Active Debt Total",
                        value = MoneyFormat.maskableWhole(r.totalDebtBalanceDollars, privacyBlur),
                    )
                    V410MetricCol(
                        label = "Required Minimums",
                        value = "${MoneyFormat.maskableWhole(r.totalMinimumMonthlyPaymentsDollars, privacyBlur)}/mo",
                    )
                    V410MetricCol(
                        label = "Full DTI Power",
                        value = "+${MoneyFormat.maskableWhole(r.fullDebtFreeBuyingPowerBoostDollars, privacyBlur)}",
                        accent = Emerald500,
                        alignEnd = true,
                    )
                }

                Text(
                    text = "Extra Monthly Attack Cash",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    listOf(100.0, 200.0, 400.0, 750.0).forEach { preset ->
                        FilterChip(
                            selected = kotlin.math.abs(r.extraMonthlyAttackDollars - preset) < 1.0,
                            onClick = {
                                extraInput = preset.toInt().toString()
                                viewModel.updateDebtExtraMonthlyAttack(preset)
                            },
                            label = { Text("+${MoneyFormat.wholeDollars(preset)}/mo") },
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = extraInput,
                        onValueChange = { extraInput = it },
                        label = { Text("Custom Extra Monthly Attack ($)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    FilledTonalButton(
                        onClick = {
                            val parsed = extraInput.replace(",", "").replace("$", "").trim().toDoubleOrNull() ?: 200.0
                            viewModel.updateDebtExtraMonthlyAttack(parsed)
                        },
                    ) {
                        Text("Apply", fontWeight = FontWeight.Bold)
                    }
                }

                r.strategies.forEach { strat ->
                    Surface(
                        color = if (strat.isRecommendedForHomebuyer) Emerald500.copy(alpha = 0.11f)
                        else MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(16.dp),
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
                                Text(
                                    text = strat.strategyTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.weight(1f),
                                )
                                if (strat.isRecommendedForHomebuyer) {
                                    Surface(
                                        color = Emerald500,
                                        shape = RoundedCornerShape(999.dp),
                                    ) {
                                        Text(
                                            text = "Best for Buying",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                            Text(
                                text = strat.strategySubtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "First Attack: ${strat.firstTargetAccountName} (${MoneyFormat.maskableWhole(strat.firstTargetBalanceDollars, privacyBlur)} @ ${String.format(Locale.US, "%.1f%%", strat.firstTargetAprPercent)})",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                V410MetricCol(
                                    label = "1st Payoff",
                                    value = "${strat.monthsToClearFirstDebt} mo (−${MoneyFormat.wholeDollars(strat.monthlyDtiFreedOnFirstPayoffDollars)}/mo)",
                                )
                                V410MetricCol(
                                    label = "1st Home Boost",
                                    value = "+${MoneyFormat.maskableWhole(strat.immediateHomeBuyingPowerBoostDollars, privacyBlur)}",
                                    accent = Emerald500,
                                )
                                V410MetricCol(
                                    label = "All Free / Int.",
                                    value = "${strat.totalMonthsToDebtFree}m · ${MoneyFormat.wholeDollars(strat.totalInterestPaidDollars)}",
                                    alignEnd = true,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ============================================================================
// 2. CREDIT-CARD STATEMENT-CLOSING-DATE ("AZEO") FICO OPTIMIZER
// ============================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AzeoStatementTimingCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val r = state.azeoStatementTimingReport
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    var editingCardId by remember { mutableStateOf<String?>(null) }
    var cutDayInput by remember { mutableStateOf("") }

    val badgeColor = when {
        r.urgentCardsWithin5DaysCount > 0 -> AmberWarn
        r.currentAggregateUtilizationPercent <= 3.5 -> Emerald500
        else -> Brass500
    }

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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CreditCard,
                        contentDescription = null,
                        tint = badgeColor,
                        modifier = Modifier.size(21.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Statement-Cut (\"AZEO\") FICO Optimizer",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Pay 3 days before statement cut — not due date",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (r.hasCreditCards) {
                    Surface(
                        color = badgeColor.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(999.dp),
                    ) {
                        Text(
                            text = if (r.estimatedFicoScoreGainMax >= 5) "+${r.estimatedFicoScoreGainMin}–${r.estimatedFicoScoreGainMax} pts"
                            else "Peak <3%",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = badgeColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            Text(
                text = r.statusHeadline,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (r.hasCreditCards) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    V410MetricCol(
                        label = "Current Util",
                        value = String.format(Locale.US, "%.1f%%", r.currentAggregateUtilizationPercent),
                        accent = if (r.currentAggregateUtilizationPercent > 10.0) AmberWarn else Emerald500,
                    )
                    V410MetricCol(
                        label = "Post-AZEO Util",
                        value = String.format(Locale.US, "%.1f%%", r.postAzeoAggregateUtilizationPercent),
                        accent = Emerald500,
                    )
                    V410MetricCol(
                        label = "Pre-Cut Paydown",
                        value = MoneyFormat.maskableCents(r.totalPreCutPaydownNeededDollars, privacyBlur),
                        alignEnd = true,
                    )
                }

                r.cardRows.forEach { card ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(12.dp),
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = card.displayTitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = if (card.isAzeoOnePercentAnchorCard) {
                                            "AZEO 1% Anchor · Leave ${MoneyFormat.wholeDollars(card.targetStatementReportBalanceDollars)} at cut"
                                        } else {
                                            "Zero-Report Card · Pay to $0.00 before statement cut"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (card.isAzeoOnePercentAnchorCard) Emerald500 else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                TextButton(
                                    onClick = {
                                        if (editingCardId == card.accountId) {
                                            editingCardId = null
                                        } else {
                                            editingCardId = card.accountId
                                            cutDayInput = card.configuredStatementCutDay?.toString().orEmpty()
                                        }
                                    },
                                ) {
                                    Text(
                                        text = card.configuredStatementCutDay?.let { "Cut Day $it" } ?: "Set Cut Day",
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "Bal ${MoneyFormat.maskableCents(card.currentBalanceDollars, privacyBlur)} / ${MoneyFormat.maskableWhole(card.creditLimitDollars, privacyBlur)} (${String.format(Locale.US, "%.1f%%", card.currentUtilizationPercent)})",
                                    style = MaterialTheme.typography.labelSmall,
                                )
                                Text(
                                    text = if (card.preCutPaydownNeededDollars > 0.5) {
                                        "Pay ${MoneyFormat.maskableCents(card.preCutPaydownNeededDollars, privacyBlur)}" +
                                            (card.payThreeDaysPriorDateIso?.let { " by $it" } ?: "")
                                    } else "AZEO Ready ✓",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (card.preCutPaydownNeededDollars > 0.5) Brass500 else Emerald500,
                                )
                            }

                            if (editingCardId == card.accountId) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    listOf(5, 10, 15, 20, 25, 28).forEach { day ->
                                        FilterChip(
                                            selected = card.configuredStatementCutDay == day,
                                            onClick = {
                                                viewModel.saveCardStatementCutDay(card.accountId, day)
                                                editingCardId = null
                                            },
                                            label = { Text("Day $day") },
                                        )
                                    }
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    OutlinedTextField(
                                        value = cutDayInput,
                                        onValueChange = { cutDayInput = it },
                                        label = { Text("Statement Closing Day (1–28)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Button(
                                        onClick = {
                                            val d = cutDayInput.trim().toIntOrNull()
                                            if (d != null && d in 1..28) {
                                                viewModel.saveCardStatementCutDay(card.accountId, d)
                                                editingCardId = null
                                            }
                                        },
                                    ) {
                                        Text("Save")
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

// ============================================================================
// 3. HOME-FUND LIQUIDITY TIERING (LIQUID HYSA VS. SHARE-CERTIFICATE LADDER)
// ============================================================================

@Composable
fun HomeFundLiquidityTierCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val r = state.homeFundLiquidityTierReport
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    var certApyInput by remember(r.certificatePromoApyPercent) {
        mutableStateOf(String.format(Locale.US, "%.2f", r.certificatePromoApyPercent))
    }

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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AccountBalance,
                        contentDescription = null,
                        tint = if (r.within90DayLockFreezeWindow) AmberWarn else Emerald500,
                        modifier = Modifier.size(21.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Home-Fund Liquidity & Certificate Tiering",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Instant EMD cash vs. higher-yield Diamond Share Certificates",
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
                        text = String.format(Locale.US, "%.2f%% Blended", r.blendedVaultApyPercent),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Emerald500,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                V410MetricCol(
                    label = "Verified Home Cash",
                    value = MoneyFormat.maskableWhole(r.verifiedDiamondHouseCashDollars, privacyBlur),
                )
                V410MetricCol(
                    label = "Annual Yield",
                    value = "+${MoneyFormat.maskableWhole(r.annualPassiveYieldDollars, privacyBlur)}/yr",
                    accent = Emerald500,
                )
                V410MetricCol(
                    label = "Cert Bonus vs HYSA",
                    value = "+${MoneyFormat.maskableWhole(r.extraInterestBeforeClosingVsFlatHysaDollars, privacyBlur)}",
                    accent = Brass500,
                    alignEnd = true,
                )
            }

            if (r.within90DayLockFreezeWindow) {
                Surface(
                    color = AmberWarn.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(10.dp),
                    ) {
                        Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = AmberWarn, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = r.statusHeadline,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            } else {
                Text(
                    text = r.statusHeadline,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            r.sleeves.forEach { sleeve ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(12.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = sleeve.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "${MoneyFormat.maskableWhole(sleeve.allocatedDollars, privacyBlur)} (${sleeve.shareOfVaultPercent}%)",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Emerald500,
                            )
                        }
                        Text(
                            text = "${sleeve.horizonLabel} · ${String.format(Locale.US, "%.2f%% APY", sleeve.effectiveApyPercent)} (+${MoneyFormat.wholeDollars(sleeve.annualYieldDollars)}/yr) · ${sleeve.purposeNote}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = certApyInput,
                    onValueChange = { certApyInput = it },
                    label = { Text("Diamond Share-Certificate Promo APY (%)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                FilledTonalButton(
                    onClick = {
                        val apy = certApyInput.trim().toDoubleOrNull() ?: 0.0
                        viewModel.updateShareCertificatePromoApy(apy)
                    },
                ) {
                    Text("Update APY", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ============================================================================
// 4. "NORMAL LIFESTYLE" VS. "LEAN NEEDS-ONLY" DUAL EMERGENCY SURVIVAL RUNWAY
// ============================================================================

@Composable
fun DualEmergencyRunwayCard(
    state: HomeKeyUiState,
) {
    val r = state.dualEmergencyRunwayReport
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    val badgeColor = when {
        r.passesPostClosing6MoLeanBenchmark -> Emerald500
        r.passesPostClosing3MoLeanBenchmark -> Brass500
        else -> AmberWarn
    }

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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Shield,
                        contentDescription = null,
                        tint = badgeColor,
                        modifier = Modifier.size(21.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Normal vs. Lean Needs-Only Survival Runway",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Backed strictly by verified Diamond liquid cash",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Surface(
                    color = badgeColor.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(999.dp),
                ) {
                    Text(
                        text = String.format(Locale.US, "%.1f mo Lean", r.currentLeanNeedsRunwayMonths),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Text(
                text = r.statusHeadline,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            // Pre-Purchase Today Card
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(14.dp),
                ) {
                    Text(
                        text = "Today · Total Diamond Cash (${MoneyFormat.maskableWhole(r.verifiedDiamondLiquidCashDollars, privacyBlur)})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        V410MetricCol(
                            label = "Normal Lifestyle (${MoneyFormat.wholeDollars(r.normalLifestyleMonthlyBurnDollars)}/mo)",
                            value = String.format(Locale.US, "%.1f months", r.currentNormalRunwayMonths),
                        )
                        V410MetricCol(
                            label = "Lean Essential Needs (${MoneyFormat.wholeDollars(r.leanEssentialNeedsMonthlyBurnDollars)}/mo)",
                            value = String.format(Locale.US, "%.1f months", r.currentLeanNeedsRunwayMonths),
                            accent = Emerald500,
                            alignEnd = true,
                        )
                    }
                }
            }

            // Post-Closing Homeowner Runway Card
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(14.dp),
                ) {
                    Text(
                        text = "After Closing Wire · Remaining Cash (${MoneyFormat.maskableWhole(r.postClosingRemainingDiamondCashDollars, privacyBlur)})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        V410MetricCol(
                            label = "Normal + New PITI (${MoneyFormat.wholeDollars(r.postClosingNormalMonthlyBurnDollars)}/mo)",
                            value = String.format(Locale.US, "%.1f months", r.postClosingNormalRunwayMonths),
                        )
                        V410MetricCol(
                            label = "Lean Needs + PITI (${MoneyFormat.wholeDollars(r.postClosingLeanNeedsMonthlyBurnDollars)}/mo)",
                            value = String.format(Locale.US, "%.1f months", r.postClosingLeanNeedsRunwayMonths),
                            accent = if (r.passesPostClosing3MoLeanBenchmark) Emerald500 else AmberWarn,
                            alignEnd = true,
                        )
                    }
                    LinearProgressIndicator(
                        progress = { (r.postClosingLeanNeedsRunwayMonths.toFloat() / 6f).coerceIn(0f, 1f) },
                        color = if (r.passesPostClosing3MoLeanBenchmark) Emerald500 else AmberWarn,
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

// ============================================================================
// 5. PURCHASE ROUND-UP ($1/$5/$10) & SUNDAY UNSPENT-PULSE SKIM SIMULATOR
// ============================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoundUpAndPulseSkimCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val r = state.roundUpAndPulseSkimReport
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"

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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Savings,
                        contentDescription = null,
                        tint = Emerald500,
                        modifier = Modifier.size(21.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Purchase Round-Ups & Sunday Pulse Skim",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Calculated from ${r.monthPurchaseCount} real checkbook purchase(s)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (r.monthsShavedOffHouseGoal > 0) {
                    Surface(
                        color = Emerald500.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(999.dp),
                    ) {
                        Text(
                            text = "−${r.monthsShavedOffHouseGoal} mo Keys",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Emerald500,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            Text(
                text = r.statusHeadline,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Text("Round Every Purchase To Next:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                listOf(
                    1 to "Next $1 (+${MoneyFormat.exactCents(r.thisMonthRoundUp1DollarTotal)})",
                    5 to "Next $5 (+${MoneyFormat.exactCents(r.thisMonthRoundUp5DollarTotal)})",
                    10 to "Next $10 (+${MoneyFormat.exactCents(r.thisMonthRoundUp10DollarTotal)})",
                ).forEach { (step, lbl) ->
                    FilterChip(
                        selected = r.selectedRoundUpStepDollars == step,
                        onClick = { viewModel.updateRoundUpAndSundaySkimConfig(step, r.sundaySkimPercent) },
                        label = { Text(lbl) },
                    )
                }
            }

            Text("Sunday Unspent 7-Day Pulse Skim:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                listOf(0, 25, 50, 75, 100).forEach { pct ->
                    FilterChip(
                        selected = r.sundaySkimPercent == pct,
                        onClick = { viewModel.updateRoundUpAndSundaySkimConfig(r.selectedRoundUpStepDollars, pct) },
                        label = { Text("$pct%") },
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                V410MetricCol(
                    label = "This Mo Round-Ups",
                    value = MoneyFormat.maskableCents(r.activeThisMonthRoundUpDollars, privacyBlur),
                )
                V410MetricCol(
                    label = "Sunday Pulse Skim",
                    value = "${MoneyFormat.maskableCents(r.sundayPulseSkimSweepDollars, privacyBlur)}/wk",
                )
                V410MetricCol(
                    label = "Combined Boost",
                    value = "+${MoneyFormat.maskableWhole(r.projectedMonthlyCombinedBoostDollars, privacyBlur)}/mo",
                    accent = Emerald500,
                    alignEnd = true,
                )
            }

            if (r.activeThisMonthRoundUpDollars >= 1.0) {
                Button(
                    onClick = { viewModel.sweepRoundUpToHouseFund(r.activeThisMonthRoundUpDollars, "Round-Up") },
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald800, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = Brass400, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Sweep ${MoneyFormat.exactCents(r.activeThisMonthRoundUpDollars)} Month Round-Ups to House HYSA",
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            if (r.sundayPulseSkimSweepDollars >= 5.0) {
                FilledTonalButton(
                    onClick = { viewModel.sweepRoundUpToHouseFund(r.sundayPulseSkimSweepDollars, "Sunday Pulse Skim") },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Sweep ${MoneyFormat.exactCents(r.sundayPulseSkimSweepDollars)} Sunday Unspent Pulse Surplus",
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

// ============================================================================
// 6. HISTORICAL VERIFIED DIAMOND NET-WORTH & HOME-CASH CURVE TRACKER
// ============================================================================

@Composable
fun VerifiedNetWorthCurveCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val r = state.verifiedNetWorthCurveReport
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"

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
                            text = "Verified Diamond Net-Worth & Cash Curve",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Auto-recorded local balance checkpoints on every sync",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                V410MetricCol(
                    label = "Verified Net Worth",
                    value = MoneyFormat.maskableWhole(r.latestNetWorthDollars, privacyBlur),
                )
                V410MetricCol(
                    label = "Net-Worth Change",
                    value = (if (r.netWorthDeltaSinceFirstDollars >= 0) "+" else "−") +
                        MoneyFormat.maskableWhole(kotlin.math.abs(r.netWorthDeltaSinceFirstDollars), privacyBlur),
                    accent = if (r.netWorthDeltaSinceFirstDollars >= 0) Emerald500 else CoralWarn,
                )
                V410MetricCol(
                    label = "Home Cash Delta",
                    value = (if (r.houseCashDeltaSinceFirstDollars >= 0) "+" else "−") +
                        MoneyFormat.maskableWhole(kotlin.math.abs(r.houseCashDeltaSinceFirstDollars), privacyBlur),
                    accent = Brass500,
                    alignEnd = true,
                )
            }

            Text(
                text = r.statusHeadline,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (r.checkpoints.isNotEmpty()) {
                HorizontalDivider()
                val maxPositiveNw = r.checkpoints.maxOf { it.netWorthDollars }.coerceAtLeast(1.0)
                r.checkpoints.takeLast(8).reversed().forEach { cp ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(10.dp),
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "${cp.dateIso} · ${cp.sourceLabel}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = MoneyFormat.maskableWhole(cp.netWorthDollars, privacyBlur),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Emerald500,
                                )
                            }
                            Text(
                                text = "Cash ${MoneyFormat.maskableWhole(cp.liquidCashDollars, privacyBlur)} · Home HYSA ${MoneyFormat.maskableWhole(cp.houseCashDollars, privacyBlur)} · Debt ${MoneyFormat.maskableWhole(cp.totalDebtDollars, privacyBlur)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            LinearProgressIndicator(
                                progress = { (cp.netWorthDollars / maxPositiveNw).toFloat().coerceIn(0.05f, 1f) },
                                color = Emerald500,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(999.dp)),
                            )
                        }
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                FilledTonalButton(
                    onClick = { viewModel.captureVerifiedNetWorthCheckpointNow() },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Record Verified Checkpoint Now", fontWeight = FontWeight.Bold)
                }
                if (r.checkpoints.size > 1) {
                    OutlinedButton(onClick = { viewModel.clearNetWorthCheckpointHistory() }) {
                        Text("Reset")
                    }
                }
            }
        }
    }
}

@Composable
private fun V410MetricCol(
    label: String,
    value: String,
    accent: Color? = null,
    alignEnd: Boolean = false,
) {
    Column(horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.ExtraBold,
            color = accent ?: MaterialTheme.colorScheme.onSurface,
        )
    }
}
