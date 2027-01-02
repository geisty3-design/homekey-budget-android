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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.CompareArrows
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Stars
import androidx.compose.material.icons.outlined.Timeline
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
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.geist.homekey.domain.LocalAutopilotMoneyRule
import com.geist.homekey.domain.WhatIfLifeDecisionConfig
import com.geist.homekey.ui.AppTab
import com.geist.homekey.ui.HomeKeyUiState
import com.geist.homekey.ui.HomeKeyViewModel
import com.geist.homekey.ui.theme.AmberWarn
import com.geist.homekey.ui.theme.Brass500
import com.geist.homekey.ui.theme.CoralWarn
import com.geist.homekey.ui.theme.Emerald500
import com.geist.homekey.ui.theme.MoneyFormat
import com.geist.homekey.util.HomeKeyPdfExporter
import java.util.Locale
import java.util.UUID

// ============================================================================
// CHAPTER 2 · WAVE 10 (v7.0.0 🌟 MAJOR UPGRADE #2) UI SUITE & CARDS
// AUTONOMOUS OFFLINE FINANCIAL DIGITAL-TWIN & 30-YEAR LIFE SIMULATOR
// ============================================================================

@Composable
fun Wave10DigitalTwinMajorSuiteCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        UniversalNextDollarRoiRouterCard(state = state, viewModel = viewModel)
        PersonalCfoBriefingPdfCard(state = state)
        ThirtyYearDigitalTwinCard(state = state, viewModel = viewModel)
        WhatIfLifeDecisionSandboxCard(state = state, viewModel = viewModel)
        LocalMoneyRuleStudioCard(state = state, viewModel = viewModel)
        DirectPixelP2pHouseholdSyncCard(state = state, viewModel = viewModel)
    }
}

// ----------------------------------------------------------------------------
// 1. 30-YEAR OFFLINE FINANCIAL DIGITAL-TWIN & STRESS-SCENARIO SIMULATOR
// ----------------------------------------------------------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThirtyYearDigitalTwinCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    val rep = state.wave10DigitalTwinMajor.digitalTwinReport
    val activeTrack = when (rep.selectedScenarioKey) {
        "ACCELERATED" -> rep.acceleratedTrack
        "TOUGH_YEAR_STRESS" -> rep.toughYearStressTrack
        else -> rep.baselineTrack
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(18.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Timeline,
                    contentDescription = null,
                    tint = Emerald500,
                    modifier = Modifier.size(24.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "30-Year Financial Digital Twin (v7.0)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = "360-month offline engine simulating 3-Account surplus, HYSA, PA home purchase, CapEx & mortgage freedom",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                listOf(
                    "BASELINE" to "Baseline",
                    "ACCELERATED" to "Accelerated (+10%)",
                    "TOUGH_YEAR_STRESS" to "Tough-Year Stress",
                ).forEach { (key, label) ->
                    FilterChip(
                        selected = rep.selectedScenarioKey == key,
                        onClick = { viewModel.setDigitalTwinScenario(key) },
                        label = { Text(label, fontWeight = FontWeight.Bold) },
                    )
                }
            }

            Surface(
                color = Emerald500.copy(alpha = 0.10f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(12.dp),
                ) {
                    Text(
                        text = activeTrack.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = Emerald500,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = activeTrack.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                    )
                    val mFreeYears = activeTrack.mortgageFreeMonthOffset / 12
                    val mFreeRem = activeTrack.mortgageFreeMonthOffset % 12
                    Text(
                        text = "Year +10: ${MoneyFormat.maskableWhole(activeTrack.year10NetWorthDollars, privacyBlur)}  ·  Year +30: ${MoneyFormat.maskableWhole(activeTrack.year30NetWorthDollars, privacyBlur)}  ·  Mortgage-Free: ${if (activeTrack.mortgageFreeMonthOffset < 360) "${mFreeYears}y ${mFreeRem}m" else "30y"}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            // Tough-Year Survival Banner
            val survived = rep.toughYearStressTrack.survivedStressWithZeroMissedBills
            Surface(
                color = if (survived) Emerald500.copy(alpha = 0.08f) else AmberWarn.copy(alpha = 0.12f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(10.dp),
                ) {
                    Icon(
                        imageVector = if (survived) Icons.Outlined.Shield else Icons.Outlined.WarningAmber,
                        contentDescription = null,
                        tint = if (survived) Emerald500 else AmberWarn,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = if (survived) {
                            "Tough-Year Stress Test (3-mo job gap + +0.75% rate + \$4,500 PA repair): PASS — Zero missed bills (lowest liquid cash ${MoneyFormat.maskableWhole(rep.toughYearStressTrack.lowestLiquidCashDuring30YrDollars, privacyBlur)})."
                        } else {
                            "Tough-Year Stress Test: Liquid cushion dips during a 3-mo job gap + \$4,500 repair — keep building your 3-month runway stage."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            HorizontalDivider()

            activeTrack.checkpoints.forEach { cp ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Year +${cp.yearOffset} (${cp.calendarYear})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        val tag = when {
                            cp.isMortgageFreeAtCheckpoint -> "🏡 Mortgage-Free Homeowner"
                            cp.ownsHomeAtCheckpoint -> "🏠 Homeowner (Equity ${MoneyFormat.maskableWhole(cp.homeEquityDollars, privacyBlur)})"
                            else -> "🔑 Building PA House Vault (${MoneyFormat.maskableWhole(cp.liquidCashAndHysaDollars, privacyBlur)})"
                        }
                        Text(
                            text = tag,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = MoneyFormat.maskableWhole(cp.totalNetWorthDollars, privacyBlur),
                        style = MaterialTheme.typography.titleSmall,
                        color = Emerald500,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
            }
        }
    }
}

// ----------------------------------------------------------------------------
// 2. "WHAT-IF LIFE DECISION" SANDBOX STUDIO
// ----------------------------------------------------------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WhatIfLifeDecisionSandboxCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    val rep = state.wave10DigitalTwinMajor.whatIfSandboxReport
    val cfg = rep.config

    var presetName by remember(cfg) { mutableStateOf(cfg.presetName) }
    var incomeDeltaInput by remember(cfg) { mutableStateOf(cfg.monthlyNetIncomeDeltaDollars.toInt().toString()) }
    var partnerDeltaInput by remember(cfg) { mutableStateOf(cfg.partnerMonthlyNetDeltaDollars.toInt().toString()) }
    var commuteDeltaInput by remember(cfg) { mutableStateOf(cfg.monthlyCommuteOrAutoDeltaDollars.toInt().toString()) }
    var familyDeltaInput by remember(cfg) { mutableStateOf(cfg.monthlyFamilyOrChildcareDeltaDollars.toInt().toString()) }
    var oneTimeOutlayInput by remember(cfg) { mutableStateOf(cfg.oneTimeRenoOrMoveOutlayDollars.toInt().toString()) }
    var extraMtgInput by remember(cfg) { mutableStateOf(cfg.extraMonthlyMortgageOrSavingsDollars.toInt().toString()) }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(18.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.CompareArrows,
                    contentDescription = null,
                    tint = Brass500,
                    modifier = Modifier.size(24.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "\"What-If Life Decision\" Sandbox Studio",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = "Test career shifts, PA commute changes, childcare, or home reno side-by-side without touching your live budget",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FilterChip(
                    selected = presetName == "Career / Commute Upgrade",
                    onClick = {
                        viewModel.updateWhatIfLifeDecisionConfig(
                            WhatIfLifeDecisionConfig(
                                presetName = "Career / Commute Upgrade",
                                monthlyNetIncomeDeltaDollars = 550.0,
                                partnerMonthlyNetDeltaDollars = 0.0,
                                monthlyCommuteOrAutoDeltaDollars = -75.0,
                                monthlyFamilyOrChildcareDeltaDollars = 0.0,
                                oneTimeRenoOrMoveOutlayDollars = 0.0,
                                extraMonthlyMortgageOrSavingsDollars = 300.0,
                            )
                        )
                    },
                    label = { Text("Career Upgrade") },
                )
                FilterChip(
                    selected = presetName == "Growing Family / Childcare",
                    onClick = {
                        viewModel.updateWhatIfLifeDecisionConfig(
                            WhatIfLifeDecisionConfig(
                                presetName = "Growing Family / Childcare",
                                monthlyNetIncomeDeltaDollars = 250.0,
                                partnerMonthlyNetDeltaDollars = 0.0,
                                monthlyCommuteOrAutoDeltaDollars = 40.0,
                                monthlyFamilyOrChildcareDeltaDollars = 850.0,
                                oneTimeRenoOrMoveOutlayDollars = 3_500.0,
                                extraMonthlyMortgageOrSavingsDollars = 0.0,
                            )
                        )
                    },
                    label = { Text("Family / Childcare") },
                )
                FilterChip(
                    selected = presetName == "PA Kitchen / Bath Reno",
                    onClick = {
                        viewModel.updateWhatIfLifeDecisionConfig(
                            WhatIfLifeDecisionConfig(
                                presetName = "PA Kitchen / Bath Reno",
                                monthlyNetIncomeDeltaDollars = 0.0,
                                partnerMonthlyNetDeltaDollars = 0.0,
                                monthlyCommuteOrAutoDeltaDollars = 0.0,
                                monthlyFamilyOrChildcareDeltaDollars = 0.0,
                                oneTimeRenoOrMoveOutlayDollars = 14_000.0,
                                extraMonthlyMortgageOrSavingsDollars = 150.0,
                            )
                        )
                    },
                    label = { Text("Home Reno vs. Move") },
                )
                FilterChip(
                    selected = presetName == "Aggressive Mortgage Kill",
                    onClick = {
                        viewModel.updateWhatIfLifeDecisionConfig(
                            WhatIfLifeDecisionConfig(
                                presetName = "Aggressive Mortgage Kill",
                                monthlyNetIncomeDeltaDollars = 200.0,
                                partnerMonthlyNetDeltaDollars = 200.0,
                                monthlyCommuteOrAutoDeltaDollars = 0.0,
                                monthlyFamilyOrChildcareDeltaDollars = 0.0,
                                oneTimeRenoOrMoveOutlayDollars = 0.0,
                                extraMonthlyMortgageOrSavingsDollars = 500.0,
                            )
                        )
                    },
                    label = { Text("+\$500/mo Principal") },
                )
            }

            Surface(
                color = when (rep.verdictCode) {
                    "GREEN_LIGHT_UPGRADE" -> Emerald500.copy(alpha = 0.10f)
                    "CAUTION_CASHFLOW_SQUEEZE" -> CoralWarn.copy(alpha = 0.12f)
                    else -> Brass500.copy(alpha = 0.12f)
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(12.dp),
                ) {
                    Text(
                        text = rep.statusHeadline,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Monthly Surplus: ${MoneyFormat.maskableWhole(rep.baselineMonthlySurplusDollars, privacyBlur)} → ${MoneyFormat.maskableWhole(rep.whatIfMonthlySurplusDollars, privacyBlur)}  ·  Year-10 NW: ${MoneyFormat.maskableWhole(rep.whatIfYear10NetWorthDollars, privacyBlur)}  ·  Year-30 NW: ${MoneyFormat.maskableWhole(rep.whatIfYear30NetWorthDollars, privacyBlur)}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = incomeDeltaInput,
                    onValueChange = { incomeDeltaInput = it },
                    label = { Text("My Net Δ \$/mo") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = partnerDeltaInput,
                    onValueChange = { partnerDeltaInput = it },
                    label = { Text("Partner Δ \$/mo") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = commuteDeltaInput,
                    onValueChange = { commuteDeltaInput = it },
                    label = { Text("Commute Cost Δ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = familyDeltaInput,
                    onValueChange = { familyDeltaInput = it },
                    label = { Text("Childcare/Fam Δ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = oneTimeOutlayInput,
                    onValueChange = { oneTimeOutlayInput = it },
                    label = { Text("1-Time Reno/Move \$") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = extraMtgInput,
                    onValueChange = { extraMtgInput = it },
                    label = { Text("Extra Principal \$/mo") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }

            Button(
                onClick = {
                    viewModel.updateWhatIfLifeDecisionConfig(
                        WhatIfLifeDecisionConfig(
                            presetName = presetName.ifBlank { "Custom Life Scenario" },
                            monthlyNetIncomeDeltaDollars = incomeDeltaInput.toDoubleOrNull() ?: 0.0,
                            partnerMonthlyNetDeltaDollars = partnerDeltaInput.toDoubleOrNull() ?: 0.0,
                            monthlyCommuteOrAutoDeltaDollars = commuteDeltaInput.toDoubleOrNull() ?: 0.0,
                            monthlyFamilyOrChildcareDeltaDollars = familyDeltaInput.toDoubleOrNull() ?: 0.0,
                            oneTimeRenoOrMoveOutlayDollars = (oneTimeOutlayInput.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                            extraMonthlyMortgageOrSavingsDollars = (extraMtgInput.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = Emerald500),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Outlined.RocketLaunch, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Simulate 30-Year What-If Impact", fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ----------------------------------------------------------------------------
// 3. UNIVERSAL "NEXT BEST $100 / $1,000" MATHEMATICAL ROI ROUTER
// ----------------------------------------------------------------------------

@Composable
fun UniversalNextDollarRoiRouterCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    val rep = state.wave10DigitalTwinMajor.nextDollarRoiReport

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(18.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.TrendingUp,
                    contentDescription = null,
                    tint = Emerald500,
                    modifier = Modifier.size(24.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Universal \"Next Best \$100 / \$1,000\" ROI Router",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = "Ranks every live debt, match, FICO cut, PMI threshold, PA HSA shield & HYSA strictly by effective annualized ROI %",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Surface(
                color = Emerald500.copy(alpha = 0.11f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(12.dp),
                ) {
                    Text(
                        text = "BEST NEXT \$100: ${rep.bestForNext100Title} (${String.format(Locale.US, "%.1f%%", rep.bestForNext100RoiPercent)} ROI)",
                        style = MaterialTheme.typography.labelLarge,
                        color = Emerald500,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = "BEST NEXT \$1,000: ${rep.bestForNext1000Title} (${String.format(Locale.US, "%.1f%%", rep.bestForNext1000RoiPercent)} ROI)",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            rep.rankedDestinations.forEach { dest ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "#${dest.rank}  ${dest.title}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = String.format(Locale.US, "%.1f%% ROI", dest.effectiveAnnualizedRoiPercent),
                                style = MaterialTheme.typography.labelLarge,
                                color = Emerald500,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                        Text(
                            text = "${dest.guaranteedOrRiskAdjustedTag}  ·  1st-Yr Gain on \$1k: +${MoneyFormat.maskableWhole(dest.firstYearDollarGainOn1000, privacyBlur)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Brass500,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = dest.rationale,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FilledTonalButton(
                            onClick = {
                                when (dest.actionDeepLinkToolOrTab) {
                                    "HOME_FUND" -> viewModel.selectTab(AppTab.HOME_FUND)
                                    "PRETAX_401K_HSA_V60" -> viewModel.selectTab(AppTab.WEALTH_TOOLS)
                                    "HOMEOWNER_LIVE_PRINCIPAL_PMI" -> viewModel.selectTab(AppTab.HOMEOWNER_EQUITY)
                                    "AZEO_STATEMENT_FICO" -> viewModel.openBuyerTool("AZEO_STATEMENT_FICO")
                                    else -> viewModel.openMoneyTool(dest.actionDeepLinkToolOrTab)
                                }
                            },
                        ) {
                            Text("Open Action Destination", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------------------------------
// 4. AUTOMATED MONTHLY "PERSONAL CFO BRIEFING" 2-PAGE NATIVE PDF
// ----------------------------------------------------------------------------

@Composable
fun PersonalCfoBriefingPdfCard(
    state: HomeKeyUiState,
) {
    val context = LocalContext.current
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    val wave10 = state.wave10DigitalTwinMajor
    val cfo = wave10.personalCfoSummary
    var exportStatus by remember { mutableStateOf("") }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(18.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.PictureAsPdf,
                    contentDescription = null,
                    tint = Emerald500,
                    modifier = Modifier.size(24.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Monthly \"Personal CFO Briefing\" (2-Page PDF)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = "Executive 2-page US Letter PDF: 3-Account Score, Net Worth, Ranked ROI Router, Checkbook Envelopes & 30-Yr Twin",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Surface(
                color = Emerald500.copy(alpha = 0.09f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(12.dp).fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${cfo.monthKey} Score: ${cfo.threeAccountExecutionScoreOutOf100}/100 (${cfo.executionGradeLabel})",
                            style = MaterialTheme.typography.labelLarge,
                            color = Emerald500,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Text(
                            text = "Month Savings Rate: ${String.format(Locale.US, "%.1f%%", cfo.monthlySavingsRatePercent)}  ·  10-Yr Twin: ${MoneyFormat.maskableWhole(cfo.year10BaselineNetWorthDollars, privacyBlur)}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    Icon(Icons.Outlined.Stars, contentDescription = null, tint = Brass500)
                }
            }

            Button(
                onClick = {
                    HomeKeyPdfExporter.exportAndSharePersonalCfoBriefingPdf(
                        context = context,
                        state = state,
                        wave10 = wave10,
                        hideExactBalances = privacyBlur,
                    ).fold(
                        onSuccess = { file ->
                            exportStatus = "Generated 2-page ${file.name} and opened Android Share sheet."
                        },
                        onFailure = { err ->
                            exportStatus = "PDF export error: ${err.message}"
                        },
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = Emerald500),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Export & Share 2-Page Personal CFO PDF", fontWeight = FontWeight.Bold)
            }

            if (exportStatus.isNotBlank()) {
                Text(
                    text = exportStatus,
                    style = MaterialTheme.typography.bodySmall,
                    color = Emerald500,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

// ----------------------------------------------------------------------------
// 5. DIRECT PIXEL-TO-PIXEL LOCAL WI-FI ENCRYPTED HOUSEHOLD SYNC (AES-256-GCM)
// ----------------------------------------------------------------------------

@Composable
fun DirectPixelP2pHouseholdSyncCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val status = state.wave10DigitalTwinMajor.p2pHouseholdSyncStatus
    val storedPass = state.settings["p2pHouseholdSyncPassphrase"].orEmpty()
    var passphraseInput by remember(storedPass) { mutableStateOf(storedPass) }
    var partnerIpInput by remember(status.partnerPixelIp) { mutableStateOf(status.partnerPixelIp) }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(18.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.CloudSync,
                    contentDescription = null,
                    tint = Emerald500,
                    modifier = Modifier.size(24.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Direct Pixel-to-Pixel Wi-Fi Household Sync",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = "AES-256-GCM + PBKDF2 120k local LAN sync for Saved PA Homes, Dual-Buyer Tour Scores & Split ratios — zero cloud servers, zero bank tokens",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Surface(
                color = Emerald500.copy(alpha = 0.09f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(12.dp),
                ) {
                    Text(
                        text = "This Pixel LAN Endpoint: ${status.localPhoneLanIp.ifBlank { "Connect to Home Wi-Fi" }}:${status.localLanPort}",
                        style = MaterialTheme.typography.labelLarge,
                        color = Emerald500,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = "${status.shareableHomesCount} Saved Home(s) & Tour Scorecards ready  ·  ${status.lastSyncSummaryLabel}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }

            OutlinedTextField(
                value = passphraseInput,
                onValueChange = { passphraseInput = it },
                label = { Text("Shared Household AES-256 Passphrase (4+ chars)") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = partnerIpInput,
                onValueChange = { partnerIpInput = it },
                label = { Text("Partner Pixel Wi-Fi IP (e.g. 192.168.1.42)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                FilledTonalButton(
                    onClick = {
                        viewModel.saveP2pHouseholdSyncConfig(
                            passphrase = passphraseInput,
                            partnerIp = partnerIpInput,
                        )
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Arm Local Host")
                }

                Button(
                    onClick = {
                        viewModel.saveP2pHouseholdSyncConfig(
                            passphrase = passphraseInput,
                            partnerIp = partnerIpInput,
                        )
                        viewModel.pullAndMergeP2pHouseholdFromPartnerPixel()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald500),
                    modifier = Modifier.weight(1.3f),
                ) {
                    Icon(Icons.Outlined.CloudSync, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Pull & Merge Partner", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ----------------------------------------------------------------------------
// 7. CUSTOM LOCAL MONEY-RULE & TRIGGER STUDIO ("NO-CODE AUTOPILOT RULES")
// ----------------------------------------------------------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LocalMoneyRuleStudioCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val rep = state.wave10DigitalTwinMajor.localMoneyRulesReport
    var selectedKind by remember { mutableStateOf("MERCHANT_AMOUNT_CATEGORY") }
    var ruleNameInput by remember { mutableStateOf("") }
    var merchantInput by remember { mutableStateOf("Wawa") }
    var thresholdInput by remember { mutableStateOf("25") }
    var cutoffDayInput by remember { mutableStateOf("15") }
    var targetCatInput by remember { mutableStateOf("cat_transport") }
    var excessPctInput by remember { mutableStateOf("80") }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(18.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.AutoFixHigh,
                    contentDescription = null,
                    tint = Emerald500,
                    modifier = Modifier.size(24.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "No-Code Autopilot Money-Rule Studio",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = rep.statusHeadline,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (rep.triggeredHits.isNotEmpty()) {
                Surface(
                    color = Emerald500.copy(alpha = 0.10f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(12.dp),
                    ) {
                        rep.triggeredHits.forEach { hit ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Bolt,
                                    contentDescription = null,
                                    tint = Emerald500,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = "${hit.ruleName}: ${hit.actionableSummary}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                        if (rep.retroactiveCategoryMatchesCount > 0) {
                            Button(
                                onClick = { viewModel.applyActiveLocalMoneyRulesToCheckbook() },
                                colors = ButtonDefaults.buttonColors(containerColor = Emerald500),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "Apply Rules to ${rep.retroactiveCategoryMatchesCount} Checkbook Entry/Entries",
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FilterChip(
                    selected = selectedKind == "MERCHANT_AMOUNT_CATEGORY",
                    onClick = {
                        selectedKind = "MERCHANT_AMOUNT_CATEGORY"
                        merchantInput = "Wawa"
                        thresholdInput = "25"
                        targetCatInput = "cat_transport"
                    },
                    label = { Text("Merchant > \$X → Category") },
                )
                FilterChip(
                    selected = selectedKind == "PAYCHECK_EXCESS_SPLIT",
                    onClick = {
                        selectedKind = "PAYCHECK_EXCESS_SPLIT"
                        thresholdInput = "3200"
                        excessPctInput = "80"
                    },
                    label = { Text("Paycheck > \$X → Debt/HYSA %") },
                )
                FilterChip(
                    selected = selectedKind == "MID_MONTH_CATEGORY_PACE_ALERT",
                    onClick = {
                        selectedKind = "MID_MONTH_CATEGORY_PACE_ALERT"
                        targetCatInput = "cat_dining"
                        thresholdInput = "150"
                        cutoffDayInput = "15"
                    },
                    label = { Text("Mid-Month Category Alert") },
                )
            }

            OutlinedTextField(
                value = ruleNameInput,
                onValueChange = { ruleNameInput = it },
                label = { Text("Rule Label (optional — auto-named if blank)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            when (selectedKind) {
                "MERCHANT_AMOUNT_CATEGORY" -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = merchantInput,
                            onValueChange = { merchantInput = it },
                            label = { Text("Merchant Keyword") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = thresholdInput,
                            onValueChange = { thresholdInput = it },
                            label = { Text("Over \$ Amount") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        state.categories.take(6).forEach { cat ->
                            FilterChip(
                                selected = targetCatInput == cat.id,
                                onClick = { targetCatInput = cat.id },
                                label = { Text(cat.name) },
                            )
                        }
                    }
                }
                "PAYCHECK_EXCESS_SPLIT" -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = thresholdInput,
                            onValueChange = { thresholdInput = it },
                            label = { Text("Paycheck Base \$") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = excessPctInput,
                            onValueChange = { excessPctInput = it },
                            label = { Text("Excess % to Wealth") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                "MID_MONTH_CATEGORY_PACE_ALERT" -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = thresholdInput,
                            onValueChange = { thresholdInput = it },
                            label = { Text("Alert Over \$") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = cutoffDayInput,
                            onValueChange = { cutoffDayInput = it },
                            label = { Text("Before Day (1-31)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        state.categories.take(6).forEach { cat ->
                            FilterChip(
                                selected = targetCatInput == cat.id,
                                onClick = { targetCatInput = cat.id },
                                label = { Text(cat.name) },
                            )
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val thresh = (thresholdInput.toDoubleOrNull() ?: 25.0).coerceAtLeast(0.0)
                    val autoTitle = ruleNameInput.trim().ifBlank {
                        when (selectedKind) {
                            "PAYCHECK_EXCESS_SPLIT" -> "Paycheck > \$${thresh.toInt()} → ${excessPctInput}% Excess to Wealth"
                            "MID_MONTH_CATEGORY_PACE_ALERT" -> "$targetCatInput > \$${thresh.toInt()} before Day $cutoffDayInput"
                            else -> "${merchantInput.ifBlank { "Merchant" }} > \$${thresh.toInt()} → $targetCatInput"
                        }
                    }
                    viewModel.addLocalAutopilotMoneyRule(
                        LocalAutopilotMoneyRule(
                            id = "rule_${UUID.randomUUID().toString().take(8)}",
                            name = autoTitle,
                            ruleKind = selectedKind,
                            merchantContains = merchantInput.trim(),
                            thresholdDollars = thresh,
                            beforeDayOfMonth = (cutoffDayInput.toIntOrNull() ?: 15).coerceIn(1, 31),
                            targetCategoryId = targetCatInput,
                            excessToWealthPercent = (excessPctInput.toIntOrNull() ?: 80).coerceIn(10, 100),
                            enabled = true,
                        )
                    )
                    ruleNameInput = ""
                },
                colors = ButtonDefaults.buttonColors(containerColor = Emerald500),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Save Local Autopilot Rule", fontWeight = FontWeight.Bold)
            }

            if (rep.rules.isNotEmpty()) {
                HorizontalDivider()
                rep.rules.forEach { rule ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = rule.name,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = rule.ruleKind,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = rule.enabled,
                            onCheckedChange = { viewModel.toggleLocalAutopilotMoneyRule(rule.id) },
                        )
                        IconButton(onClick = { viewModel.deleteLocalAutopilotMoneyRule(rule.id) }) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Delete Rule",
                                tint = CoralWarn,
                            )
                        }
                    }
                }
            }
        }
    }
}
