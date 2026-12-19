package com.geist.homekey.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.geist.homekey.ui.HomeKeyUiState
import com.geist.homekey.ui.HomeKeyViewModel
import com.geist.homekey.ui.components.DualSavingsCurveChart
import com.geist.homekey.ui.theme.Brass400
import com.geist.homekey.ui.theme.Emerald400
import com.geist.homekey.ui.theme.Emerald500
import com.geist.homekey.ui.theme.Emerald800
import com.geist.homekey.ui.theme.Emerald950
import com.geist.homekey.ui.theme.MoneyFormat
import kotlin.math.roundToInt

@Composable
fun SimulatorScreen(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val sim = state.cutbackSimulation
    val controls = state.simulatorControls
    val flexibleCategories = state.categories.filter { it.groupType == "WANT" }
    val essentialCategories = state.categories.filter { it.groupType != "WANT" }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        // 1. Hero Timeline Acceleration Banner
        item {
            Card(
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(Emerald950, Emerald800)
                            )
                        )
                        .padding(20.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.RocketLaunch,
                            contentDescription = null,
                            tint = Brass400,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "WHAT-IF HOUSE SAVINGS ACCELERATOR",
                            style = MaterialTheme.typography.labelMedium,
                            color = Brass400,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    val headline = if (sim.monthsShavedOff > 0) {
                        "Buy Your House ${sim.monthsShavedOff} Month${if (sim.monthsShavedOff == 1) "" else "s"} Sooner!"
                    } else {
                        "Slide Categories Below to Unlock Earlier Keys"
                    }
                    Text(
                        text = headline,
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                    )

                    Spacer(Modifier.height(8.dp))

                    Text(
                        text = "Keys move from ${sim.baselineTimeline.projectedBuyMonthLabel} → ${sim.acceleratedTimeline.projectedBuyMonthLabel}",
                        style = MaterialTheme.typography.titleMedium,
                        color = Emerald400,
                        fontWeight = FontWeight.Bold,
                    )

                    Spacer(Modifier.height(14.dp))

                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        SimHeroCol(
                            label = "New Monthly Deposit",
                            value = "${MoneyFormat.wholeDollars(sim.newMonthlyContribution)}/mo",
                            sub = "Was ${MoneyFormat.wholeDollars(state.houseGoal.plannedMonthlyContribution)}/mo",
                        )
                        SimHeroCol(
                            label = "Freed From Budget",
                            value = "+${MoneyFormat.wholeDollars(sim.monthlyTrimmedFromCategories)}/mo",
                            sub = "+${MoneyFormat.wholeDollars(sim.annualSavingsBoost)}/yr total",
                        )
                    }

                    if (sim.monthlyTrimmedFromCategories > 0.0 || sim.extraMonthlyIncome > 0.0) {
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = { viewModel.commitSimulatedPlanToLiveBudget() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Brass400,
                                contentColor = Emerald950,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Commit This Plan to My Live Budget",
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                    }
                }
            }
        }

        // 2. Dual Curve Projection Chart
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "HYSA Compounding Trajectory",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = "Compares your current savings curve against your trimmed + boosted curve at ${state.houseGoal.hysaApyPercent}% APY.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(14.dp))
                    DualSavingsCurveChart(
                        baselineCurve = sim.baselineTimeline.curvePoints,
                        acceleratedCurve = sim.acceleratedTimeline.curvePoints,
                        targetAmount = state.cashToClose.totalCashNeeded,
                    )
                }
            }
        }

        // 3. One-Tap Strategy Presets
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Bolt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(19.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "1-Tap Savings Playbooks",
                            style = MaterialTheme.typography.titleSmall,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        AssistChip(
                            onClick = { viewModel.applySimulatorPreset("GENTLE") },
                            label = { Text("-20% Wants") },
                        )
                        AssistChip(
                            onClick = { viewModel.applySimulatorPreset("SPRINT") },
                            label = { Text("-40% Sprint") },
                        )
                        AssistChip(
                            onClick = { viewModel.applySimulatorPreset("MAX_KEYS") },
                            label = { Text("Max Keys") },
                        )
                        AssistChip(
                            onClick = { viewModel.applySimulatorPreset("CLEAR") },
                            label = { Text("Reset") },
                        )
                    }
                }
            }
        }

        // 4. Extra Monthly Side-Income & Tax-Refund / Windfall Boosters
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Income & Windfall Accelerators",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(Modifier.height(12.dp))

                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Extra Side Income / Overtime", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = "+${MoneyFormat.wholeDollars(controls.extraMonthlyIncome)}/mo",
                            style = MaterialTheme.typography.titleSmall,
                            color = Emerald500,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Slider(
                        value = controls.extraMonthlyIncome.toFloat(),
                        onValueChange = { raw ->
                            val snapped = ((raw / 25f).roundToInt() * 25).toDouble()
                            viewModel.setSimulatorExtraIncomeAndWindfall(extraMonthly = snapped)
                        },
                        valueRange = 0f..1500f,
                    )

                    Spacer(Modifier.height(6.dp))

                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("One-Time Bonus / Tax Refund", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = "+${MoneyFormat.wholeDollars(controls.oneTimeWindfall)}",
                            style = MaterialTheme.typography.titleSmall,
                            color = Emerald500,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Slider(
                        value = controls.oneTimeWindfall.toFloat(),
                        onValueChange = { raw ->
                            val snapped = ((raw / 250f).roundToInt() * 250).toDouble()
                            viewModel.setSimulatorExtraIncomeAndWindfall(windfall = snapped)
                        },
                        valueRange = 0f..20000f,
                    )
                }
            }
        }

        // 5. Per-Category Flexible Spending Trim Sliders
        item {
            Text(
                text = "Flexible 'Want' Categories (Easiest Wins)",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 4.dp),
            )
        }

        items(flexibleCategories, key = { it.id }) { cat ->
            val pct = controls.cutbackPercents[cat.id] ?: 0
            val savedPerMonth = cat.monthlyLimit * (pct / 100.0)
            val newLimit = (cat.monthlyLimit - savedPerMonth).coerceAtLeast(0.0)

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = cat.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "${MoneyFormat.wholeDollars(cat.monthlyLimit)}/mo → ${MoneyFormat.wholeDollars(newLimit)}/mo",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Surface(
                            color = if (pct > 0) Emerald500.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(999.dp),
                        ) {
                            Text(
                                text = if (pct > 0) "Trim $pct% (+${MoneyFormat.wholeDollars(savedPerMonth)}/mo)" else "Keep 100%",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (pct > 0) Emerald500 else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }
                    Slider(
                        value = pct.toFloat(),
                        onValueChange = { viewModel.setCategoryCutbackPercent(cat.id, ((it / 5f).roundToInt() * 5)) },
                        valueRange = 0f..85f,
                    )
                }
            }
        }

        if (essentialCategories.isNotEmpty()) {
            item {
                Text(
                    text = "Essential 'Need' Categories (Optional Negotiation / Downsizing)",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            items(essentialCategories, key = { it.id }) { cat ->
                val pct = controls.cutbackPercents[cat.id] ?: 0
                val savedPerMonth = cat.monthlyLimit * (pct / 100.0)
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(cat.name, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = if (pct > 0) "-$pct% (+${MoneyFormat.wholeDollars(savedPerMonth)}/mo)" else "${MoneyFormat.wholeDollars(cat.monthlyLimit)}/mo",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (pct > 0) Emerald500 else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Slider(
                            value = pct.toFloat(),
                            onValueChange = { viewModel.setCategoryCutbackPercent(cat.id, ((it / 5f).roundToInt() * 5)) },
                            valueRange = 0f..40f,
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(84.dp)) }
    }
}

@Composable
private fun SimHeroCol(label: String, value: String, sub: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.72f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = Color.White,
            fontWeight = FontWeight.ExtraBold,
        )
        Text(
            text = sub,
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.72f),
        )
    }
}
