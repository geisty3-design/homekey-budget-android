package com.geist.homekey.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.HomeWork
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.geist.homekey.data.HouseGoalEntity
import com.geist.homekey.ui.AppTab
import com.geist.homekey.ui.HomeKeyUiState
import com.geist.homekey.ui.HomeKeyViewModel
import com.geist.homekey.ui.components.HouseProgressRing
import com.geist.homekey.ui.theme.Brass400
import com.geist.homekey.ui.theme.Brass500
import com.geist.homekey.ui.theme.Emerald400
import com.geist.homekey.ui.theme.Emerald500
import com.geist.homekey.ui.theme.Emerald800
import com.geist.homekey.ui.theme.Emerald950
import com.geist.homekey.ui.theme.MoneyFormat

@Composable
fun HouseFundScreen(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
    onOpenQuickDeposit: () -> Unit,
) {
    var showEditGoalDialog by remember { mutableStateOf(false) }
    val pinnedHome = state.settings["pinnedHomeSection"]
    var homeSection by remember {
        mutableStateOf(pinnedHome?.takeIf { it.isNotBlank() } ?: "vault")
    }
    var appliedInitialHomePin by remember { mutableStateOf(!pinnedHome.isNullOrBlank()) }
    val cash = state.cashToClose
    val timeline = state.baselineTimeline

    androidx.compose.runtime.LaunchedEffect(pinnedHome) {
        if (!appliedInitialHomePin && !pinnedHome.isNullOrBlank()) {
            if (pinnedHome in setOf("vault", "shortlist", "offer", "closing", "faster")) {
                homeSection = pinnedHome
            }
            appliedInitialHomePin = true
        }
    }

    androidx.compose.runtime.LaunchedEffect(state.sharedListingDraft) {
        if (state.sharedListingDraft != null) {
            homeSection = "shortlist"
            appliedInitialHomePin = true
        }
    }

    val sectionOptions = remember(
        state.evaluatedProperties.size,
        state.closingCountdownReport.completedCount,
        state.closingCountdownReport.totalCount,
    ) {
        listOf(
            com.geist.homekey.ui.components.SectionPillOption("vault", "Savings"),
            com.geist.homekey.ui.components.SectionPillOption(
                key = "shortlist",
                label = "Saved Homes",
                badgeText = "${state.evaluatedProperties.size}",
            ),
            com.geist.homekey.ui.components.SectionPillOption("offer", "Offer & Move-In"),
            com.geist.homekey.ui.components.SectionPillOption(
                key = "closing",
                label = "Closing Plan",
                badgeText = "${state.closingCountdownReport.completedCount}/${state.closingCountdownReport.totalCount}",
            ),
            com.geist.homekey.ui.components.SectionPillOption("faster", "Save Faster"),
        )
    }

    val effectivePinnedHome = pinnedHome?.takeIf { it.isNotBlank() } ?: "vault"

    if (homeSection == "faster") {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                com.geist.homekey.ui.components.ScreenSectionPillBar(
                    options = sectionOptions,
                    selectedKey = homeSection,
                    onSelect = { homeSection = it },
                    pinnedKey = effectivePinnedHome,
                    onPinDefault = { opt ->
                        viewModel.pinDefaultSubSection("pinnedHomeSection", opt.key, "Home -> ${opt.label}")
                    },
                )
            }
            SimulatorScreen(state = state, viewModel = viewModel)
        }
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            com.geist.homekey.ui.components.ScreenSectionPillBar(
                options = sectionOptions,
                selectedKey = homeSection,
                onSelect = { homeSection = it },
                pinnedKey = effectivePinnedHome,
                onPinDefault = { opt ->
                    viewModel.pinDefaultSubSection("pinnedHomeSection", opt.key, "Home -> ${opt.label}")
                },
            )
        }

        // ====================================================================
        // SECTION: OFFER & MOVE-IN (Offer, Inspection Credits, Lease Timing & Gear)
        // ====================================================================
        if (homeSection == "offer") {
            item {
                com.geist.homekey.ui.components.PaOfferStrategyAndAppraisalGapCard(
                    state = state,
                    viewModel = viewModel,
                )
            }
            item {
                com.geist.homekey.ui.components.EarnestMoneyAndWireShieldCard(
                    state = state,
                    viewModel = viewModel,
                )
            }
            item {
                com.geist.homekey.ui.components.InspectionNegotiationBuilderCard(
                    state = state,
                    viewModel = viewModel,
                )
            }
            item {
                com.geist.homekey.ui.components.LeaseVsClosingTimingPlannerCard(
                    state = state,
                    viewModel = viewModel,
                )
            }
            item {
                com.geist.homekey.ui.components.DayOneMoveInEquipmentPlannerCard(
                    state = state,
                    viewModel = viewModel,
                )
            }
        }

        // ====================================================================
        // SECTION: CLOSING PLAN (PA County Closing, CLR Appeal, Seasoned & Checklist)
        // ====================================================================
        if (homeSection == "closing") {
            item {
                com.geist.homekey.ui.components.PaCountyAndTitleClosingEngineCard(
                    state = state,
                    viewModel = viewModel,
                )
            }
            item {
                com.geist.homekey.ui.components.PaClrSchoolTaxAppealCard(
                    state = state,
                    viewModel = viewModel,
                )
            }
            item {
                com.geist.homekey.ui.components.UnderwritingSeasonedFundsShieldCard(
                    state = state,
                    viewModel = viewModel,
                )
            }
            item {
                com.geist.homekey.ui.components.PaHomebuyerAssistanceAndTaxCard(
                    state = state,
                    viewModel = viewModel,
                )
            }
            item {
                com.geist.homekey.ui.components.ClosingCountdownCommandCenterSection(
                    state = state,
                    viewModel = viewModel,
                )
            }
        }

        // ====================================================================
        // SECTION: SAVED HOMES (True Address Cost, PA Location Studio & Shortlist)
        // ====================================================================
        if (homeSection == "shortlist") {
            item {
                com.geist.homekey.ui.components.TrueMonthlyCostByAddressCard(
                    state = state,
                )
            }
            item {
                com.geist.homekey.ui.components.PaLocationIntelligenceStudioCard(
                    state = state,
                    viewModel = viewModel,
                )
            }
            item {
                val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
                com.geist.homekey.ui.components.SideBySidePropertyComparisonCard(
                    state = state,
                    privacyBlur = privacyBlur,
                )
            }
            item {
                com.geist.homekey.ui.components.ZillowRedfinShortlistSection(
                    state = state,
                    viewModel = viewModel,
                )
            }
        }

        // ====================================================================
        // SECTION: SAVINGS (Home Savings Progress Ring, Milestones & Deposits)
        // ====================================================================
        if (homeSection == "vault") {
            // 1. Hero Architectural Vault Card (Golden-Hour Home Photo)
            item {
                com.geist.homekey.ui.components.PhotoHeroCard(
                    imageRes = com.geist.homekey.R.drawable.photo_hero_home,
                    contentDescription = "Dream modern craftsman home at golden hour",
                    scrimTopAlpha = 0.40f,
                    scrimBottomAlpha = 0.91f,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 20.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "HOME SAVINGS",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Brass400,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = state.houseGoal.goalName,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                )
                            }
                            Surface(
                                color = Color.White.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(999.dp),
                                onClick = { showEditGoalDialog = true },
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = "Edit Home Goal",
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = "Edit Goal",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(18.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(18.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            HouseProgressRing(
                                progressFraction = cash.progressFraction,
                                savedDollars = cash.currentSaved,
                                goalDollars = cash.totalCashNeeded,
                            )

                            val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
                            Column(
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                VaultHeroStat(
                                    label = "Timeline",
                                    value = timeline.projectedBuyMonthLabel,
                                    sub = if (timeline.monthsToGoal == 0) "100% funded"
                                    else "${timeline.monthsToGoal} mos left",
                                )
                                VaultHeroStat(
                                    label = "Still Needed",
                                    value = MoneyFormat.maskableWhole(cash.remainingNeeded, privacyBlur),
                                    sub = "Home ${MoneyFormat.wholeDollars(cash.targetHomePrice)}",
                                )
                                VaultHeroStat(
                                    label = "Interest Earned",
                                    value = if (privacyBlur) "••••" else "+${MoneyFormat.wholeDollars(timeline.totalHysaInterestEarned)}",
                                    sub = "${state.houseGoal.hysaApyPercent}% APY",
                                    highlightBrass = true,
                                )
                            }
                        }

                        Spacer(Modifier.height(16.dp))

                        // Compact Pace Pill
                        Surface(
                            color = Color.White.copy(alpha = 0.13f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            val paceText = when {
                                timeline.monthsToGoal == 0 ->
                                    "Fully funded — ready when you are"
                                timeline.monthsAheadOfTarget >= 0 ->
                                    "${timeline.monthsAheadOfTarget} mo ahead of ${timeline.targetDateLabel}"
                                else ->
                                    "Set aside ${MoneyFormat.wholeDollars(timeline.requiredMonthlyForTargetDate)}/mo to hit ${timeline.targetDateLabel}"
                            }
                            Text(
                                text = paceText,
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White.copy(alpha = 0.95f),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            )
                        }

                        Spacer(Modifier.height(14.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Button(
                                onClick = onOpenQuickDeposit,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Brass400,
                                    contentColor = Emerald950,
                                ),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Set Aside", fontWeight = FontWeight.Bold)
                            }
                            FilledTonalButton(
                                onClick = { homeSection = "faster" },
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = Color.White.copy(alpha = 0.16f),
                                    contentColor = Color.White,
                                ),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Outlined.AutoGraph, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Save Faster")
                            }
                        }
                    }
                }
            }

            // 1b. Virtual Diamond Cash Buckets
            item {
                com.geist.homekey.ui.components.VirtualBucketsCard(
                    state = state,
                    viewModel = viewModel,
                )
            }

            // 1c. Diamond HYSA Daily Interest Accrual & Passive-Yield Meter
            item {
                com.geist.homekey.ui.components.HysaDailyInterestAccrualCard(
                    state = state,
                )
            }

            // 2. Complete Cash-to-Close Breakdown Card
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "Upfront Cash Breakdown",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Surface(
                                color = if (cash.avoidsPmi) Emerald500.copy(alpha = 0.15f) else Brass500.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(999.dp),
                            ) {
                                Text(
                                    text = if (cash.avoidsPmi) "No PMI (20%+)" else "PMI (<20% Down)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (cash.avoidsPmi) Emerald500 else Brass500,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        BreakdownLine(
                            title = "Down Payment (${cash.downPaymentPercent.toInt()}% of ${MoneyFormat.wholeDollars(cash.targetHomePrice)})",
                            amount = MoneyFormat.wholeDollars(cash.downPaymentDollars),
                        )
                        BreakdownLine(
                            title = "Closing Costs (${cash.closingCostPercent}% · title, escrow, lender)",
                            amount = MoneyFormat.wholeDollars(cash.closingCostsDollars),
                        )
                        BreakdownLine(
                            title = "Move-In, Inspection & 3-Mo Safety Buffer",
                            amount = MoneyFormat.wholeDollars(cash.moveInReserveDollars),
                        )
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                            ) {
                                Text(
                                    text = "Total Keys-in-Hand Target",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = MoneyFormat.wholeDollars(cash.totalCashNeeded),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                            }
                        }
                    }
                }
            }

            // 3. 5 Homebuying Milestones
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(18.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Verified,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Homebuyer Readiness Milestones",
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }

                        for (m in cash.milestones) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.7f))
                                    .padding(12.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(
                                            imageVector = if (m.reached) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                            contentDescription = null,
                                            tint = if (m.reached) Emerald500 else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(19.dp),
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = m.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                    Text(
                                        text = MoneyFormat.wholeDollars(m.targetAmount),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (m.reached) Emerald500 else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = m.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { m.progressFraction },
                                    color = if (m.reached) Emerald500 else Brass500,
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

            // 4. Recent House Fund Deposits Ledger
            item {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                ) {
                    Text(
                        text = "House Savings Ledger",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    TextButton(onClick = onOpenQuickDeposit) {
                        Text("+ Log Deposit")
                    }
                }
            }

            if (state.houseDeposits.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "No deposits logged yet. Tap 'Add Deposit' whenever you transfer money or earn HYSA interest!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(18.dp),
                        )
                    }
                }
            } else {
                items(state.houseDeposits.take(12), key = { it.id }) { dep ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(Emerald500.copy(alpha = 0.16f)),
                                ) {
                                    Icon(
                                        imageVector = if (dep.sourceType == "HYSA_INTEREST") Icons.Outlined.AutoGraph else Icons.Outlined.Savings,
                                        contentDescription = null,
                                        tint = Emerald500,
                                        modifier = Modifier.size(19.dp),
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = dep.title,
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                    Text(
                                        text = buildString {
                                            append(dep.dateIso)
                                            if (dep.note.isNotBlank()) append(" · ${dep.note}")
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Text(
                                text = "+${MoneyFormat.wholeDollars(dep.amount)}",
                                style = MaterialTheme.typography.titleMedium,
                                color = Emerald500,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(80.dp)) }
    }

    if (showEditGoalDialog) {
        EditHouseGoalDialog(
            goal = state.houseGoal,
            onDismiss = { showEditGoalDialog = false },
            onSave = { updated ->
                viewModel.updateHouseGoal { updated }
                showEditGoalDialog = false
            },
        )
    }
}

@Composable
private fun VaultHeroStat(
    label: String,
    value: String,
    sub: String,
    highlightBrass: Boolean = false,
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.72f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = if (highlightBrass) Brass400 else Color.White,
            fontWeight = FontWeight.ExtraBold,
        )
        Text(
            text = sub,
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.74f),
        )
    }
}

@Composable
private fun BreakdownLine(title: String, amount: String) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = amount,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun EditHouseGoalDialog(
    goal: HouseGoalEntity,
    onDismiss: () -> Unit,
    onSave: (HouseGoalEntity) -> Unit,
) {
    var name by remember { mutableStateOf(goal.goalName) }
    var homePrice by remember { mutableStateOf(goal.targetHomePrice.toInt().toString()) }
    var downPct by remember { mutableStateOf(goal.downPaymentPercent.toString()) }
    var closingPct by remember { mutableStateOf(goal.closingCostPercent.toString()) }
    var reserve by remember { mutableStateOf(goal.moveInReserveAmount.toInt().toString()) }
    var currentSaved by remember { mutableStateOf(goal.currentSavedAmount.toInt().toString()) }
    var monthlySave by remember { mutableStateOf(goal.plannedMonthlyContribution.toInt().toString()) }
    var apy by remember { mutableStateOf(goal.hysaApyPercent.toString()) }
    var targetDate by remember { mutableStateOf(goal.targetBuyDateIso) }
    var netTakeHome by remember { mutableStateOf(goal.monthlyNetTakeHome.toInt().toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.HomeWork, contentDescription = null) },
        title = { Text("Customize House Goal") },
        text = {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.height(410.dp),
            ) {
                item {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Goal Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                item {
                    OutlinedTextField(
                        value = homePrice,
                        onValueChange = { homePrice = it },
                        label = { Text("Target Home Price ($)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = downPct,
                            onValueChange = { downPct = it },
                            label = { Text("Down %") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = closingPct,
                            onValueChange = { closingPct = it },
                            label = { Text("Closing %") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                item {
                    OutlinedTextField(
                        value = reserve,
                        onValueChange = { reserve = it },
                        label = { Text("Move-In & Emergency Buffer ($)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = currentSaved,
                            onValueChange = { currentSaved = it },
                            label = { Text("Current Saved ($)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = monthlySave,
                            onValueChange = { monthlySave = it },
                            label = { Text("Monthly Save ($)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = apy,
                            onValueChange = { apy = it },
                            label = { Text("HYSA APY %") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = targetDate,
                            onValueChange = { targetDate = it },
                            label = { Text("Target YYYY-MM-DD") },
                            singleLine = true,
                            modifier = Modifier.weight(1.2f),
                        )
                    }
                }
                item {
                    OutlinedTextField(
                        value = netTakeHome,
                        onValueChange = { netTakeHome = it },
                        label = { Text("Monthly Net Take-Home Pay ($)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        goal.copy(
                            goalName = name.trim().ifBlank { "House Fund" },
                            targetHomePrice = homePrice.toDoubleOrNull() ?: goal.targetHomePrice,
                            downPaymentPercent = downPct.toDoubleOrNull() ?: goal.downPaymentPercent,
                            closingCostPercent = closingPct.toDoubleOrNull() ?: goal.closingCostPercent,
                            moveInReserveAmount = reserve.toDoubleOrNull() ?: goal.moveInReserveAmount,
                            currentSavedAmount = currentSaved.toDoubleOrNull() ?: goal.currentSavedAmount,
                            plannedMonthlyContribution = monthlySave.toDoubleOrNull() ?: goal.plannedMonthlyContribution,
                            hysaApyPercent = apy.toDoubleOrNull() ?: goal.hysaApyPercent,
                            targetBuyDateIso = targetDate.trim().ifBlank { goal.targetBuyDateIso },
                            monthlyNetTakeHome = netTakeHome.toDoubleOrNull() ?: goal.monthlyNetTakeHome,
                        )
                    )
                }
            ) {
                Text("Save Goal")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
