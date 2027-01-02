package com.geist.homekey.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material.icons.outlined.TrendingUp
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.geist.homekey.R
import com.geist.homekey.domain.MasterLifeMilestoneNode
import com.geist.homekey.domain.PreTaxOptimizerConfig
import com.geist.homekey.domain.VehicleSinkingFundConfig
import com.geist.homekey.domain.WaterfallGoalStageRow
import com.geist.homekey.ui.AppTab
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
// SEASON 2 · WAVE 5 (v6.0.0 MAJOR UPGRADE #1)
// WEALTH & FREEDOM WORKSPACE SCREENS + REUSABLE CARDS
// ============================================================================

@Composable
fun WealthOverviewScreen(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    val bundle = state.wave5WealthAndFreedom
    val nw = bundle.unifiedNetWorthReport
    val py = bundle.passiveYieldReport

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        // Editorial Hero Card
        item {
            PhotoHeroCard(
                imageRes = R.drawable.photo_hero_living,
                contentDescription = "Sunlit Pennsylvania living room and long-term financial freedom",
                scrimTopAlpha = 0.44f,
                scrimBottomAlpha = 0.90f,
            ) {
                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "UNIFIED VERIFIED NET WORTH",
                                style = MaterialTheme.typography.labelMedium,
                                color = Brass400,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = MoneyFormat.maskableWhole(nw.unifiedNetWorthDollars, privacyBlur),
                                style = MaterialTheme.typography.displaySmall,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                        Surface(
                            color = Color.White.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(16.dp),
                        ) {
                            Column(
                                horizontalAlignment = Alignment.End,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            ) {
                                Text(
                                    text = "${MoneyFormat.maskableWhole(py.monthlyPassiveYieldDollars, privacyBlur)}/mo",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Brass400,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                                Text(
                                    text = String.format(Locale.US, "%.1f%% Bills Covered", py.billsIndependenceRatioPercent),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.85f),
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column {
                            Text("DIAMOND LIQUID", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.72f))
                            Text(
                                text = MoneyFormat.maskableWhole(nw.totalVerifiedLiquidDiamondDollars, privacyBlur),
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Column {
                            Text("ISOLATED 401K/HSA", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.72f))
                            Text(
                                text = MoneyFormat.maskableWhole(nw.isolatedRetirementAndLongTermDollars + nw.verifiedHomeEquityDollars, privacyBlur),
                                style = MaterialTheme.typography.titleSmall,
                                color = Brass400,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("ACTIVE DEBT", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.72f))
                            Text(
                                text = MoneyFormat.maskableWhole(nw.totalActiveNonMortgageDebtDollars, privacyBlur),
                                style = MaterialTheme.typography.titleSmall,
                                color = if (nw.totalActiveNonMortgageDebtDollars <= 0.5) Color(0xFF6EE7B7) else Color.White,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }

        // Quick-Jump Strip to Waterfall & Master Timeline
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                FilledTonalButton(
                    onClick = { viewModel.selectTab(AppTab.WEALTH_WATERFALL) },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Outlined.Savings, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Goal Waterfall")
                }
                FilledTonalButton(
                    onClick = { viewModel.selectTab(AppTab.WEALTH_TIMELINE) },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Outlined.Timeline, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Life Timeline")
                }
            }
        }

        item {
            UnifiedVerifiedNetWorthCard(state = state, viewModel = viewModel)
        }

        item {
            PassiveYieldIndependenceCard(state = state)
        }

        item {
            UniversalNextDollarRoiRouterCard(state = state, viewModel = viewModel)
        }

        item {
            PersonalCfoBriefingPdfCard(state = state)
        }
    }
}

@Composable
fun WealthWaterfallScreen(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            MultiGoalSavingsWaterfallCard(state = state, viewModel = viewModel)
        }
    }
}

@Composable
fun WealthTimelineScreen(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            MasterLifeMilestoneTimelineCard(state = state, viewModel = viewModel)
        }
        item {
            ThirtyYearDigitalTwinCard(state = state, viewModel = viewModel)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WealthToolsScreen(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    var selectedSection by remember { mutableStateOf("WHAT_IF_SANDBOX") }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                FilterChip(
                    selected = selectedSection == "WHAT_IF_SANDBOX",
                    onClick = { selectedSection = "WHAT_IF_SANDBOX" },
                    label = { Text("What-If Sandbox", fontWeight = FontWeight.Bold) },
                )
                FilterChip(
                    selected = selectedSection == "LOCAL_MONEY_RULES",
                    onClick = { selectedSection = "LOCAL_MONEY_RULES" },
                    label = { Text("No-Code Rules", fontWeight = FontWeight.Bold) },
                )
                FilterChip(
                    selected = selectedSection == "P2P_WIFI_SYNC",
                    onClick = { selectedSection = "P2P_WIFI_SYNC" },
                    label = { Text("P2P Wi-Fi Sync", fontWeight = FontWeight.Bold) },
                )
                FilterChip(
                    selected = selectedSection == "PRETAX_401K_HSA",
                    onClick = { selectedSection = "PRETAX_401K_HSA" },
                    label = { Text("401(k) Match & PA HSA", fontWeight = FontWeight.Bold) },
                )
                FilterChip(
                    selected = selectedSection == "VEHICLE_SINKING",
                    onClick = { selectedSection = "VEHICLE_SINKING" },
                    label = { Text("Debt-Free Next Car", fontWeight = FontWeight.Bold) },
                )
                FilterChip(
                    selected = selectedSection == "MODE_SETTINGS",
                    onClick = { selectedSection = "MODE_SETTINGS" },
                    label = { Text("Wealth Tab Settings", fontWeight = FontWeight.Bold) },
                )
            }
        }

        when (selectedSection) {
            "WHAT_IF_SANDBOX" -> item {
                WhatIfLifeDecisionSandboxCard(state = state, viewModel = viewModel)
            }
            "LOCAL_MONEY_RULES" -> item {
                LocalMoneyRuleStudioCard(state = state, viewModel = viewModel)
            }
            "P2P_WIFI_SYNC" -> item {
                DirectPixelP2pHouseholdSyncCard(state = state, viewModel = viewModel)
            }
            "PRETAX_401K_HSA" -> item {
                PreTax401kAndHsaOptimizerCard(state = state, viewModel = viewModel)
            }
            "VEHICLE_SINKING" -> item {
                VehicleSinkingFundPlannerCard(state = state, viewModel = viewModel)
            }
            "MODE_SETTINGS" -> item {
                WealthModeVisibilityCard(state = state, viewModel = viewModel)
            }
        }
    }
}

// ============================================================================
// COMBINED SUITE CARD FOR DAILY MONEY -> TOOLS HUB
// ============================================================================

@Composable
fun Wave5WealthAndFreedomSuiteCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        WealthModeVisibilityCard(state = state, viewModel = viewModel)
        MultiGoalSavingsWaterfallCard(state = state, viewModel = viewModel)
        MasterLifeMilestoneTimelineCard(state = state, viewModel = viewModel)
        PreTax401kAndHsaOptimizerCard(state = state, viewModel = viewModel)
        VehicleSinkingFundPlannerCard(state = state, viewModel = viewModel)
        UnifiedVerifiedNetWorthCard(state = state, viewModel = viewModel)
        PassiveYieldIndependenceCard(state = state)
    }
}

@Composable
fun WealthModeVisibilityCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val visible = state.wave5WealthAndFreedom.isWealthModeTabVisible
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Show 4th 'Wealth' Workspace Pill in Top Bar",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Optional v6.0 workspace alongside Daily Money & Homebuyer/Homeowner. All Wealth tools stay accessible in Daily Money → Tools anytime.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(10.dp))
            Switch(
                checked = visible,
                onCheckedChange = { viewModel.setWealthModeTabVisible(it) },
            )
        }
    }
}

// ============================================================================
// DELIVERABLE #2: RANKED MULTI-GOAL SAVINGS WATERFALL CARD
// ============================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MultiGoalSavingsWaterfallCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    val rep = state.wave5WealthAndFreedom.waterfallReport
    val visuals = state.wave11CleanVisuals
    var customTitle by remember { mutableStateOf("") }
    var customTarget by remember { mutableStateOf("") }
    var customSaved by remember { mutableStateOf("") }
    var coverPickerTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    var lightboxTarget by remember { mutableStateOf<Pair<String, String>?>(null) }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Surface(color = Emerald500.copy(alpha = 0.15f), shape = RoundedCornerShape(12.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.Savings,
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
                            text = "Multi-Goal Savings Waterfall",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Text(
                            text = "Cascades ${MoneyFormat.maskableWhole(rep.monthlyWealthWaterfallPoolDollars, privacyBlur)}/mo automatically from Goal #1 → #${rep.stages.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Surface(color = Emerald500.copy(alpha = 0.16f), shape = RoundedCornerShape(999.dp)) {
                    Text(
                        text = "${rep.completedStagesCount}/${rep.stages.size} Done",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Emerald500,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                FilterChip(
                    selected = rep.cascadeModeKey == "STRICT_WATERFALL",
                    onClick = { viewModel.setWealthWaterfallMode("STRICT_WATERFALL") },
                    label = { Text("100% Sequential Laser-Focus", style = MaterialTheme.typography.labelSmall) },
                )
                FilterChip(
                    selected = rep.cascadeModeKey == "PARALLEL_HOUSE_AND_RUNWAY",
                    onClick = { viewModel.setWealthWaterfallMode("PARALLEL_HOUSE_AND_RUNWAY") },
                    label = { Text("Parallel House (65%) + Runway (35%)", style = MaterialTheme.typography.labelSmall) },
                )
            }

            if (rep.postDebtRolloverMonthlyPoolDollars > rep.monthlyWealthWaterfallPoolDollars + 1.0) {
                Surface(
                    color = Brass500.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Rollover Boost: Once Stage 2 High-APR Debt hits $0, freed minimums boost your monthly waterfall from ${MoneyFormat.maskableWhole(rep.monthlyWealthWaterfallPoolDollars, privacyBlur)}/mo → ${MoneyFormat.maskableWhole(rep.postDebtRolloverMonthlyPoolDollars, privacyBlur)}/mo!",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }

            rep.stages.forEach { stage ->
                val goalKey = stage.stageKey
                val coverSpec = visuals.goalCoverMap[goalKey]
                    ?: com.geist.homekey.domain.FlagshipV72Engine.COVER_NONE

                WaterfallStageItemCard(
                    stage = stage,
                    privacyBlur = privacyBlur,
                    coverSpec = coverSpec,
                    showCoverPhoto = visuals.isPhotoAccented && coverSpec != com.geist.homekey.domain.FlagshipV72Engine.COVER_NONE,
                    onPickCover = { coverPickerTarget = goalKey to stage.title },
                    onZoomCover = { lightboxTarget = coverSpec to stage.title },
                    onDeleteCustom = if (stage.isCustomGoal) {
                        { viewModel.deleteCustomWaterfallGoal(stage.customGoalId) }
                    } else null,
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            Text(
                text = "Add Custom Waterfall Goal (e.g. Kitchen Reno, Brokerage Seed)",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedTextField(
                    value = customTitle,
                    onValueChange = { customTitle = it },
                    label = { Text("Goal Name") },
                    singleLine = true,
                    modifier = Modifier.weight(1.3f),
                )
                OutlinedTextField(
                    value = customTarget,
                    onValueChange = { customTarget = it },
                    label = { Text("Target $") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(0.9f),
                )
                OutlinedTextField(
                    value = customSaved,
                    onValueChange = { customSaved = it },
                    label = { Text("Saved $") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(0.8f),
                )
            }
            FilledTonalButton(
                onClick = {
                    val t = customTarget.toDoubleOrNull() ?: 0.0
                    val s = customSaved.toDoubleOrNull() ?: 0.0
                    if (customTitle.isNotBlank() && t > 0.0) {
                        viewModel.addCustomWaterfallGoal(customTitle, t, s)
                        customTitle = ""
                        customTarget = ""
                        customSaved = ""
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(6.dp))
                Text("Add Goal to Waterfall Queue", fontWeight = FontWeight.Bold)
            }
        }
    }

    coverPickerTarget?.let { (goalKey, goalTitle) ->
        CleanCoverPhotoPickerSheet(
            sheetTitle = "Cover Photo · $goalTitle",
            currentPhotoSpec = visuals.goalCoverMap[goalKey].orEmpty(),
            allowHidePhoto = true,
            onSelectPhotoSpec = { chosen ->
                if (chosen != com.geist.homekey.domain.FlagshipV72Engine.COVER_NONE && !visuals.isPhotoAccented) {
                    viewModel.setPhotoDensityMode(com.geist.homekey.domain.CleanPhotoDensityMode.PHOTO_ACCENTED)
                }
                viewModel.setGoalCoverPhotoSpec(goalKey, chosen)
            },
            onDismiss = { coverPickerTarget = null },
        )
    }

    lightboxTarget?.let { (spec, title) ->
        PinchToZoomPhotoLightboxDialog(
            photoSpec = spec,
            title = title,
            onDismiss = { lightboxTarget = null },
        )
    }
}

@Composable
private fun WaterfallStageItemCard(
    stage: WaterfallGoalStageRow,
    privacyBlur: Boolean,
    coverSpec: String,
    showCoverPhoto: Boolean,
    onPickCover: () -> Unit,
    onZoomCover: () -> Unit,
    onDeleteCustom: (() -> Unit)?,
) {
    val accent = when (stage.statusCode) {
        "COMPLETED" -> Emerald500
        "ACTIVE_FOCUS" -> Brass500
        else -> MaterialTheme.colorScheme.outline
    }
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (showCoverPhoto) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(122.dp)
                        .clickable(onClick = onZoomCover),
                ) {
                    EditorialPhotoSurface(
                        photoSpec = coverSpec,
                        contentDescription = stage.title,
                        modifier = Modifier.fillMaxWidth().height(122.dp),
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp),
                    ) {
                        FloatingGlassPill(text = "Cover", onClick = onPickCover)
                    }
                }
            }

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
                            text = stage.title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Text(
                            text = stage.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (!showCoverPhoto) {
                            TextButton(onClick = onPickCover) {
                                Text("+ Cover", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        Surface(
                            color = accent.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(999.dp),
                        ) {
                            Text(
                                text = stage.projectedCompletionMonthLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            )
                        }
                        if (onDeleteCustom != null) {
                            IconButton(onClick = onDeleteCustom, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                SmoothPillProgressBar(
                    progress = stage.progressFraction,
                    color = accent,
                    height = 7.dp,
                )

                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    val leftText = if (stage.stageKey == "HIGH_APR_DEBT_ZERO") {
                        if (stage.remainingGapDollars <= 0.5) "$0.00 balance remaining"
                        else "${MoneyFormat.maskableWhole(stage.remainingGapDollars, privacyBlur)} balance to crush"
                    } else {
                        "${MoneyFormat.maskableWhole(stage.currentFundedDollars, privacyBlur)} / ${MoneyFormat.maskableWhole(stage.targetDollars, privacyBlur)}"
                    }
                    Text(
                        text = leftText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (stage.activeMonthlyAllocationDollars > 0.5) {
                        Text(
                            text = "Active: +${MoneyFormat.maskableWhole(stage.activeMonthlyAllocationDollars, privacyBlur)}/mo",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Brass500,
                        )
                    }
                }
            }
        }
    }
}

// ============================================================================
// DELIVERABLE #3: PAYCHECK PRE-TAX 401(k) MATCH & PA HSA OPTIMIZER CARD
// ============================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PreTax401kAndHsaOptimizerCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    val rep = state.wave5WealthAndFreedom.preTax401kHsaReport
    val cfg = rep.config

    var salaryInput by remember(cfg.grossAnnualSalaryOverrideDollars, rep.effectiveGrossAnnualSalaryDollars) {
        mutableStateOf(rep.effectiveGrossAnnualSalaryDollars.toInt().toString())
    }
    var empPctInput by remember(cfg.employee401kContributionPercent) {
        mutableStateOf(String.format(Locale.US, "%.1f", cfg.employee401kContributionPercent))
    }
    var matchRateInput by remember(cfg.employerMatchRatePercent) {
        mutableStateOf(cfg.employerMatchRatePercent.toInt().toString())
    }
    var matchCapInput by remember(cfg.employerMatchCapPercentOfSalary) {
        mutableStateOf(String.format(Locale.US, "%.1f", cfg.employerMatchCapPercentOfSalary))
    }
    var hsaInput by remember(cfg.annualHsaContributionDollars) {
        mutableStateOf(cfg.annualHsaContributionDollars.toInt().toString())
    }
    var selectedFedBracket by remember(cfg.federalMarginalTaxBracketPercent) {
        mutableStateOf(cfg.federalMarginalTaxBracketPercent)
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(color = Emerald500.copy(alpha = 0.15f), shape = RoundedCornerShape(12.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.TrendingUp,
                        contentDescription = null,
                        tint = Emerald500,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(20.dp),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "401(k) Match & PA HSA vs. House Optimizer",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = "Exact Federal + FICA + PA 3.07% tax-shield & employer-match ROI",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            val bannerColor = if (rep.unclaimedFreeEmployerMatchAnnualDollars >= 25.0) CoralWarn else Emerald500
            Surface(
                color = bannerColor.copy(alpha = 0.14f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = rep.recommendationHeadline,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = bannerColor,
                    modifier = Modifier.padding(12.dp),
                )
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(12.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("TRUE NET PAYCHECK COST", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = "${MoneyFormat.maskableWhole(rep.trueNetPaycheckCostMonthlyDollars, privacyBlur)}/mo",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("WEALTH CREATED (+MATCH)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = "${MoneyFormat.maskableWhole(rep.totalMonthlyWealthCreatedDollars, privacyBlur)}/mo",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Emerald500,
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Free Employer Match: +${MoneyFormat.maskableWhole(rep.annualFreeEmployerMatchDollars, privacyBlur)}/yr",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Emerald500,
                        )
                        Text(
                            text = "Tax Saved: ${MoneyFormat.maskableWhole(rep.annualFederalAndPaTaxSavedDollars, privacyBlur)}/yr",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Brass500,
                        )
                    }
                    Text(
                        text = "PA House Keys Timeline Impact: ${if (rep.houseTimelineDeltaMonths == 0) "0 months delay" else "+${rep.houseTimelineDeltaMonths} mo vs. +${String.format(Locale.US, "%.0f%%", rep.instantReturnOnNetPaycheckPercent)} instant return"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = salaryInput,
                    onValueChange = { salaryInput = it },
                    label = { Text("Gross Salary $/yr") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1.2f),
                )
                OutlinedTextField(
                    value = empPctInput,
                    onValueChange = { empPctInput = it },
                    label = { Text("Your 401(k) %") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(0.9f),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = matchRateInput,
                    onValueChange = { matchRateInput = it },
                    label = { Text("Match Rate % (100/50)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = matchCapInput,
                    onValueChange = { matchCapInput = it },
                    label = { Text("Match Cap %") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(0.9f),
                )
                OutlinedTextField(
                    value = hsaInput,
                    onValueChange = { hsaInput = it },
                    label = { Text("HSA $/yr") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                listOf(12.0, 22.0, 24.0, 32.0).forEach { br ->
                    FilterChip(
                        selected = kotlin.math.abs(selectedFedBracket - br) < 0.5,
                        onClick = { selectedFedBracket = br },
                        label = { Text("${br.toInt()}% Fed Bracket", style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }

            Text(
                text = rep.paTaxLawNote,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Button(
                onClick = {
                    viewModel.updatePreTaxOptimizerConfig(
                        PreTaxOptimizerConfig(
                            grossAnnualSalaryOverrideDollars = salaryInput.toDoubleOrNull() ?: rep.effectiveGrossAnnualSalaryDollars,
                            employee401kContributionPercent = empPctInput.toDoubleOrNull() ?: cfg.employee401kContributionPercent,
                            employerMatchRatePercent = matchRateInput.toDoubleOrNull() ?: cfg.employerMatchRatePercent,
                            employerMatchCapPercentOfSalary = matchCapInput.toDoubleOrNull() ?: cfg.employerMatchCapPercentOfSalary,
                            annualHsaContributionDollars = hsaInput.toDoubleOrNull() ?: cfg.annualHsaContributionDollars,
                            federalMarginalTaxBracketPercent = selectedFedBracket,
                            paLocalEitPercent = cfg.paLocalEitPercent,
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = Emerald500),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Outlined.Calculate, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Recalculate 401(k) Match & PA HSA Shield", fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ============================================================================
// DELIVERABLE #4: DEBT-FREE NEXT-VEHICLE SINKING FUND & AUTO-LOAN SHIELD
// ============================================================================

@Composable
fun VehicleSinkingFundPlannerCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    val rep = state.wave5WealthAndFreedom.vehicleSinkingFundReport
    val cfg = rep.config

    var nickname by remember(cfg.vehicleNickname) { mutableStateOf(cfg.vehicleNickname) }
    var curMiles by remember(cfg.currentMileage) { mutableStateOf(cfg.currentMileage.toString()) }
    var annualMiles by remember(cfg.annualMilesDriven) { mutableStateOf(cfg.annualMilesDriven.toString()) }
    var targetMiles by remember(cfg.targetReplacementMileage) { mutableStateOf(cfg.targetReplacementMileage.toString()) }
    var nextPrice by remember(cfg.targetReplacementCashPriceDollars) { mutableStateOf(cfg.targetReplacementCashPriceDollars.toInt().toString()) }
    var tradeIn by remember(cfg.expectedTradeInOrSaleDollars) { mutableStateOf(cfg.expectedTradeInOrSaleDollars.toInt().toString()) }
    var savedSoFar by remember(cfg.earmarkedVehicleSavingsDollars) { mutableStateOf(cfg.earmarkedVehicleSavingsDollars.toInt().toString()) }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(color = Brass500.copy(alpha = 0.16f), shape = RoundedCornerShape(12.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.DirectionsCar,
                        contentDescription = null,
                        tint = Brass500,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(20.dp),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Debt-Free Next-Vehicle Sinking Fund",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = "Est. replacement ${rep.projectedReplacementMonthLabel} (${rep.projectedMonthsUntilReplacement} mo · ${String.format(Locale.US, "%,d", rep.remainingMilesLife)} mi left)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(12.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("CASH SINKING DEPOSIT", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = "${MoneyFormat.maskableWhole(rep.requiredMonthlySinkingDepositDollars, privacyBlur)}/mo",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Emerald500,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("7.25% AUTO LOAN AVOIDED", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = "${MoneyFormat.maskableWhole(rep.avoidedMonthlyAutoLoanPaymentDollars, privacyBlur)}/mo",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = CoralWarn,
                            )
                        }
                    }
                    Text(
                        text = "Saves ${MoneyFormat.maskableWhole(rep.avoidedTotalAutoLoanInterestDollars, privacyBlur)} loan interest & protects ~${MoneyFormat.maskableWhole(rep.paMortgageBuyingPowerProtectedDollars, privacyBlur)} of PA mortgage DTI buying power!",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Emerald500,
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = nickname,
                    onValueChange = { nickname = it },
                    label = { Text("Vehicle") },
                    singleLine = true,
                    modifier = Modifier.weight(1.1f),
                )
                OutlinedTextField(
                    value = curMiles,
                    onValueChange = { curMiles = it },
                    label = { Text("Current Mi") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(0.95f),
                )
                OutlinedTextField(
                    value = targetMiles,
                    onValueChange = { targetMiles = it },
                    label = { Text("Replace Mi") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(0.95f),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = annualMiles,
                    onValueChange = { annualMiles = it },
                    label = { Text("Mi/Yr") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(0.85f),
                )
                OutlinedTextField(
                    value = nextPrice,
                    onValueChange = { nextPrice = it },
                    label = { Text("Next Car $") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = tradeIn,
                    onValueChange = { tradeIn = it },
                    label = { Text("Trade-In $") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(0.95f),
                )
                OutlinedTextField(
                    value = savedSoFar,
                    onValueChange = { savedSoFar = it },
                    label = { Text("Saved $") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(0.9f),
                )
            }

            Button(
                onClick = {
                    viewModel.updateVehicleSinkingConfig(
                        VehicleSinkingFundConfig(
                            vehicleNickname = nickname.ifBlank { "Primary Vehicle" },
                            currentMileage = curMiles.toIntOrNull() ?: cfg.currentMileage,
                            annualMilesDriven = annualMiles.toIntOrNull() ?: cfg.annualMilesDriven,
                            targetReplacementMileage = targetMiles.toIntOrNull() ?: cfg.targetReplacementMileage,
                            targetReplacementCashPriceDollars = nextPrice.toDoubleOrNull() ?: cfg.targetReplacementCashPriceDollars,
                            expectedTradeInOrSaleDollars = tradeIn.toDoubleOrNull() ?: cfg.expectedTradeInOrSaleDollars,
                            earmarkedVehicleSavingsDollars = savedSoFar.toDoubleOrNull() ?: cfg.earmarkedVehicleSavingsDollars,
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = Emerald500),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Save Vehicle Sinking-Fund Plan", fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ============================================================================
// DELIVERABLE #5: UNIFIED VERIFIED NET-WORTH & ISOLATED VAULT DASHBOARD
// ============================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UnifiedVerifiedNetWorthCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    val rep = state.wave5WealthAndFreedom.unifiedNetWorthReport

    var assetName by remember { mutableStateOf("") }
    var assetBalance by remember { mutableStateOf("") }
    var assetYield by remember { mutableStateOf("") }
    var assetCategory by remember { mutableStateOf("RETIREMENT_401K_IRA") }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Surface(color = Emerald500.copy(alpha = 0.16f), shape = RoundedCornerShape(12.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.EmojiEvents,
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
                            text = "Net-Worth Milestones & Isolation Shield",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Text(
                            text = "${rep.unlockedMilestonesCount}/${rep.milestones.size} checkpoints unlocked · Next: ${rep.nextMilestoneLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Strict Diamond Isolation Shield Notice
            Surface(
                color = Emerald800.copy(alpha = 0.14f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(10.dp),
                ) {
                    Icon(Icons.Outlined.Lock, contentDescription = null, tint = Emerald500, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Diamond Spendable Budget Strictly Isolated: Tracked 401(k), IRA, HSA & Home Equity count toward Net Worth ONLY and never mix into spendable Checking or Fun cash.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            // Next Milestone Progress
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Next: ${rep.nextMilestoneLabel}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = if (rep.remainingToNextMilestoneDollars <= 0.5) {
                            "All Milestones Unlocked!"
                        } else {
                            "${MoneyFormat.maskableWhole(rep.remainingToNextMilestoneDollars, privacyBlur)} to go"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = Brass500,
                        fontWeight = FontWeight.Bold,
                    )
                }
                LinearProgressIndicator(
                    progress = { rep.progressToNextMilestoneFraction },
                    color = Brass500,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp)),
                )
            }

            // Milestone Badges Grid
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                rep.milestones.forEach { badge ->
                    val bg = if (badge.isUnlocked) Emerald500.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainer
                    val fg = if (badge.isUnlocked) Emerald500 else MaterialTheme.colorScheme.onSurfaceVariant
                    Surface(color = bg, shape = RoundedCornerShape(999.dp)) {
                        Text(
                            text = if (badge.isUnlocked) "✓ ${badge.label}" else badge.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (badge.isUnlocked) FontWeight.ExtraBold else FontWeight.Normal,
                            color = fg,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }
            }

            if (rep.isolatedAssets.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Text(
                    text = "Tracked Isolated Long-Term Accounts",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                )
                rep.isolatedAssets.forEach { asset ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(asset.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${asset.assetCategory.replace("_", " ")}${if (asset.annualYieldOrDividendPercent > 0.0) " · ${String.format(Locale.US, "%.2f%% yield", asset.annualYieldOrDividendPercent)}" else ""}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = MoneyFormat.maskableWhole(asset.balanceDollars, privacyBlur),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                                IconButton(
                                    onClick = { viewModel.deleteIsolatedWealthAsset(asset.id) },
                                    modifier = Modifier.size(28.dp),
                                ) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Text(
                text = "Log Isolated Retirement / HSA / CD Balance (Never Mixed Into Budget)",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                listOf(
                    "RETIREMENT_401K_IRA" to "401(k) / IRA",
                    "HSA_MEDICAL" to "HSA",
                    "BROKERAGE_INDEX" to "Brokerage",
                    "CASH_CD_TREASURY" to "CD / Treasury",
                ).forEach { (k, lbl) ->
                    FilterChip(
                        selected = assetCategory == k,
                        onClick = { assetCategory = k },
                        label = { Text(lbl, style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = assetName,
                    onValueChange = { assetName = it },
                    label = { Text("Account Name") },
                    singleLine = true,
                    modifier = Modifier.weight(1.3f),
                )
                OutlinedTextField(
                    value = assetBalance,
                    onValueChange = { assetBalance = it },
                    label = { Text("Balance $") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = assetYield,
                    onValueChange = { assetYield = it },
                    label = { Text("APY %") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(0.75f),
                )
            }
            FilledTonalButton(
                onClick = {
                    val bal = assetBalance.toDoubleOrNull() ?: 0.0
                    val yld = assetYield.toDoubleOrNull() ?: 0.0
                    if (assetName.isNotBlank() && bal > 0.0) {
                        viewModel.addIsolatedWealthAsset(assetName, assetCategory, bal, yld)
                        assetName = ""
                        assetBalance = ""
                        assetYield = ""
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(6.dp))
                Text("Add Isolated Wealth Asset", fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ============================================================================
// DELIVERABLE #6: PASSIVE-YIELD COVERAGE & "BILLS INDEPENDENCE RATIO" CARD
// ============================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PassiveYieldIndependenceCard(
    state: HomeKeyUiState,
) {
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    val rep = state.wave5WealthAndFreedom.passiveYieldReport

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Surface(color = Brass500.copy(alpha = 0.16f), shape = RoundedCornerShape(12.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.Bolt,
                            contentDescription = null,
                            tint = Brass500,
                            modifier = Modifier
                                .padding(8.dp)
                                .size(20.dp),
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Passive-Yield & Bills Independence Ratio",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Text(
                            text = "Monthly bills permanently paid by verified HYSA & certificate yield",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Surface(color = Emerald500.copy(alpha = 0.16f), shape = RoundedCornerShape(999.dp)) {
                    Text(
                        text = String.format(Locale.US, "%.1f%%", rep.billsIndependenceRatioPercent),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Emerald500,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }

            LinearProgressIndicator(
                progress = { (rep.billsIndependenceRatioPercent / 100.0).toFloat().coerceIn(0f, 1f) },
                color = Emerald500,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp)),
            )

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                ) {
                    Column {
                        Text("MONTHLY YIELD", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = "${MoneyFormat.maskableWhole(rep.monthlyPassiveYieldDollars, privacyBlur)}/mo",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Emerald500,
                        )
                    }
                    Column {
                        Text("ANNUAL YIELD", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = "${MoneyFormat.maskableWhole(rep.annualPassiveYieldDollars, privacyBlur)}/yr",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("WEIGHTED APY", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = String.format(Locale.US, "%.2f%%", rep.weightedAverageYieldAprPercent),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Brass500,
                        )
                    }
                }
            }

            Text(
                text = rep.summaryHeadline,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (rep.permanentlyCoveredBills.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    rep.permanentlyCoveredBills.forEach { bill ->
                        val bg = if (bill.isFullyCoveredByPassiveYield) Emerald500.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainer
                        val fg = if (bill.isFullyCoveredByPassiveYield) Emerald500 else MaterialTheme.colorScheme.onSurfaceVariant
                        Surface(color = bg, shape = RoundedCornerShape(999.dp)) {
                            Text(
                                text = "${if (bill.isFullyCoveredByPassiveYield) "✓ " else ""}${bill.title} (${MoneyFormat.maskableWhole(bill.monthlyAmountDollars, privacyBlur)}/m)",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (bill.isFullyCoveredByPassiveYield) FontWeight.Bold else FontWeight.Normal,
                                color = fg,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
            }

            if (!rep.nextBillToConquerTitle.isNullOrBlank() && rep.additionalSavingsNeededForNextBillDollars > 0.0) {
                Text(
                    text = "Next Bill to Conquer: +${MoneyFormat.maskableWhole(rep.additionalSavingsNeededForNextBillDollars, privacyBlur)} saved in HYSA permanently pays '${rep.nextBillToConquerTitle}' forever!",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Brass500,
                )
            }
        }
    }
}

// ============================================================================
// DELIVERABLE #7: v6.0 INTERACTIVE MASTER LIFE-MILESTONE TIMELINE CARD
// ============================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MasterLifeMilestoneTimelineCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    val rep = state.wave5WealthAndFreedom.masterTimelineReport

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(color = Emerald500.copy(alpha = 0.16f), shape = RoundedCornerShape(12.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.Timeline,
                        contentDescription = null,
                        tint = Emerald500,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(20.dp),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "v6.0 Master Life-Milestone Timeline",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = "Debt-Free → 3-Mo Runway → PA House Keys → 78% PMI Drop → Mortgage-Free",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Interactive Post-Closing Extra Mortgage Principal Accelerator Chips
            Text(
                text = "Preview Post-Closing Extra Mortgage Principal:",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                listOf(
                    0.0 to "Standard Payment",
                    100.0 to "+$100/mo",
                    250.0 to "+$250/mo",
                    500.0 to "+$500/mo",
                ).forEach { (amt, lbl) ->
                    FilterChip(
                        selected = kotlin.math.abs(rep.extraMonthlyMortgagePrincipalPreviewDollars - amt) < 1.0,
                        onClick = { viewModel.setTimelineExtraMortgagePrincipal(amt) },
                        label = { Text(lbl, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold) },
                    )
                }
            }

            if (rep.monthsShavedOffMortgageByExtraPrincipal > 0) {
                Surface(
                    color = Emerald500.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "+${MoneyFormat.maskableWhole(rep.extraMonthlyMortgagePrincipalPreviewDollars, privacyBlur)}/mo extra principal shaves ${rep.monthsShavedOffMortgageByExtraPrincipal / 12} yrs ${rep.monthsShavedOffMortgageByExtraPrincipal % 12} mos off your mortgage & saves ${MoneyFormat.maskableWhole(rep.mortgageInterestSavedByExtraPrincipalDollars, privacyBlur)}!",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Emerald500,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }

            rep.nodes.forEach { node ->
                TimelineMilestoneNodeRow(node = node)
            }
        }
    }
}

@Composable
private fun TimelineMilestoneNodeRow(
    node: MasterLifeMilestoneNode,
) {
    val accent = if (node.isAchieved) Emerald500 else Brass500
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
        ) {
            Surface(
                color = accent.copy(alpha = 0.18f),
                shape = CircleShape,
                modifier = Modifier.size(30.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (node.isAchieved) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = Emerald500,
                            modifier = Modifier.size(18.dp),
                        )
                    } else {
                        Text(
                            text = "${node.stepNumber}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = accent,
                        )
                    }
                }
            }
            Spacer(Modifier.width(10.dp))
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
                        text = node.title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        color = accent.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(999.dp),
                    ) {
                        Text(
                            text = node.projectedDateLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                        )
                    }
                }
                Text(
                    text = node.dollarHighlightLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Emerald500,
                )
                Text(
                    text = node.detailNote,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
