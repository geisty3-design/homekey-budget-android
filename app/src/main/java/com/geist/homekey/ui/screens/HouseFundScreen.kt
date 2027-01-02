package com.geist.homekey.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.HomeWork
import androidx.compose.material.icons.outlined.LocationCity
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.geist.homekey.data.HouseGoalEntity
import com.geist.homekey.ui.AppTab
import com.geist.homekey.ui.HomeKeyUiState
import com.geist.homekey.ui.HomeKeyViewModel
import com.geist.homekey.ui.components.AiryBankingCard
import com.geist.homekey.ui.components.CleanSegmentedBar
import com.geist.homekey.ui.components.SmoothPillProgressBar
import com.geist.homekey.ui.theme.MintPositive
import com.geist.homekey.ui.theme.MoneyFormat
import com.geist.homekey.ui.theme.RoyalBlue
import java.util.Locale

@Composable
fun HouseFundScreen(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
    onOpenQuickDeposit: () -> Unit,
) {
    var showEditGoalDialog by remember { mutableStateOf(false) }
    var houseSection by remember { mutableStateOf("SAVINGS") }

    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    val cash = state.cashToClose
    val timeline = state.baselineTimeline
    val mtg = state.mortgageBreakdown
    val realSavedHomes = remember(state.savedProperties) {
        state.savedProperties.filterNot { it.id.startsWith("prop_sample_") }
    }
    val pctInt = (cash.progressFraction * 100f).toInt().coerceIn(0, 100)

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        // ====================================================================
        // 1. AIRY HOUSE GOAL HERO CARD (Zero Stock Photo, Crisp Numbers!)
        // ====================================================================
        item {
            AiryBankingCard(contentPadding = 22.dp, verticalSpacing = 14.dp) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = state.houseGoal.goalName.uppercase(Locale.US),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = CircleShape,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { showEditGoalDialog = true },
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = "Edit Goal",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = "Edit Goal",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = MoneyFormat.maskableWhole(cash.currentSaved, privacyBlur),
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "of ${MoneyFormat.wholeDollars(cash.totalCashNeeded)} cash-to-close ($pctInt%)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                SmoothPillProgressBar(
                    progress = cash.progressFraction,
                    color = MintPositive,
                    height = 10.dp,
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        Text("Target Home", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = MoneyFormat.wholeDollars(cash.targetHomePrice),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Column {
                        Text("Est. Monthly", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "${MoneyFormat.wholeDollars(mtg.totalMonthlyPayment)}/mo",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Projected Keys", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = timeline.projectedBuyMonthLabel,
                            style = MaterialTheme.typography.titleMedium,
                            color = RoyalBlue,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        // ====================================================================
        // 2. CLEAN 3-WAY SEGMENTED BAR (Savings · Payment · Homes & Tools)
        // ====================================================================
        item {
            CleanSegmentedBar(
                options = listOf(
                    "SAVINGS" to "Savings",
                    "PAYMENT" to "Payment",
                    "HOMES_TOOLS" to "Homes & More",
                ),
                selectedKey = houseSection,
                onSelect = { houseSection = it },
            )
        }

        when (houseSection) {
            // ================================================================
            // 3A. SAVINGS & CASH-TO-CLOSE BREAKDOWN
            // ================================================================
            "SAVINGS" -> {
                item {
                    AiryBankingCard(contentPadding = 18.dp, verticalSpacing = 10.dp) {
                        Text(
                            text = "Cash-to-Close Breakdown",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        BreakdownLine(
                            title = "Down Payment (${cash.downPaymentPercent.toInt()}%)",
                            amount = MoneyFormat.wholeDollars(cash.downPaymentDollars),
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        BreakdownLine(
                            title = "PA Closing Costs (${cash.closingCostPercent}%)",
                            amount = MoneyFormat.wholeDollars(cash.closingCostsDollars),
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        BreakdownLine(
                            title = "Move-In & Safety Buffer",
                            amount = MoneyFormat.wholeDollars(cash.moveInReserveDollars),
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "Remaining to Save",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = MoneyFormat.maskableWhole(cash.remainingNeeded, privacyBlur),
                                style = MaterialTheme.typography.titleMedium,
                                color = RoyalBlue,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                    }
                }

                // Milestones
                item {
                    AiryBankingCard(contentPadding = 18.dp, verticalSpacing = 12.dp) {
                        Text(
                            text = "Milestones",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        cash.milestones.forEachIndexed { idx, m ->
                            if (idx > 0) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (m.reached) MintPositive.copy(alpha = 0.16f)
                                            else MaterialTheme.colorScheme.surfaceContainer
                                        ),
                                ) {
                                    Icon(
                                        imageVector = if (m.reached) Icons.Outlined.CheckCircle else Icons.Outlined.Savings,
                                        contentDescription = null,
                                        tint = if (m.reached) MintPositive else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = m.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    SmoothPillProgressBar(
                                        progress = m.progressFraction,
                                        color = if (m.reached) MintPositive else RoyalBlue,
                                        height = 5.dp,
                                        modifier = Modifier.padding(top = 4.dp),
                                    )
                                }
                                Text(
                                    text = MoneyFormat.wholeDollars(m.targetAmount),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (m.reached) MintPositive else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }

                // Recent House Set-Asides
                if (state.houseDeposits.isNotEmpty()) {
                    item {
                        AiryBankingCard(contentPadding = 18.dp, verticalSpacing = 10.dp) {
                            Text(
                                text = "Recent House Deposits",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            state.houseDeposits.take(6).forEachIndexed { idx, dep ->
                                if (idx > 0) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(dep.title, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = dep.dateIso,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Text(
                                        text = "+${MoneyFormat.maskableWhole(dep.amount, privacyBlur)}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MintPositive,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // ================================================================
            // 3B. MONTHLY MORTGAGE PAYMENT (PITI) SNAPSHOT
            // ================================================================
            "PAYMENT" -> {
                item {
                    AiryBankingCard(contentPadding = 18.dp, verticalSpacing = 12.dp) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column {
                                Text(
                                    text = "ESTIMATED MONTHLY PITI",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = "${MoneyFormat.wholeDollars(mtg.totalMonthlyPayment)}/mo",
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = CircleShape,
                            ) {
                                Text(
                                    text = String.format(Locale.US, "%.2f%% · %dy", mtg.interestRatePercent, mtg.termYears),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        BreakdownLine("Principal & Interest", MoneyFormat.wholeDollars(mtg.monthlyPrincipalAndInterest))
                        BreakdownLine("Property Taxes", MoneyFormat.wholeDollars(mtg.monthlyPropertyTax))
                        BreakdownLine("Home Insurance", MoneyFormat.wholeDollars(mtg.monthlyHomeInsurance))
                        if (mtg.monthlyPmi > 0.5) {
                            BreakdownLine("Monthly PMI", MoneyFormat.wholeDollars(mtg.monthlyPmi))
                        }
                        if (mtg.monthlyHoa > 0.5) {
                            BreakdownLine("HOA Dues", MoneyFormat.wholeDollars(mtg.monthlyHoa))
                        }

                        FilledTonalButton(
                            onClick = { viewModel.selectTab(AppTab.MORTGAGE) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Customize Rate, Taxes & Loan Quote →", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                item {
                    HouseHubActionRow(
                        icon = Icons.Outlined.Verified,
                        accent = MintPositive,
                        title = "Credit & Pre-Approval Readiness",
                        subtitle = "FICO tiers, DTI ratio & underwriting checklist",
                        onClick = { viewModel.selectTab(AppTab.PRE_APPROVAL) },
                    )
                }

                item {
                    HouseHubActionRow(
                        icon = Icons.Outlined.AutoGraph,
                        accent = RoyalBlue,
                        title = "What-If Savings Speed Simulator",
                        subtitle = "See how extra monthly savings moves your buy date up",
                        onClick = { viewModel.selectTab(AppTab.SIMULATOR) },
                    )
                }
            }

            // ================================================================
            // 3C. SAVED HOMES, MY HOME & PA BUYER TOOLS
            // ================================================================
            else -> {
                item {
                    AiryBankingCard(contentPadding = 18.dp, verticalSpacing = 12.dp) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "Saved PA Homes (${realSavedHomes.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Open List →",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { viewModel.selectTab(AppTab.HOUSE_HUNT) }
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }

                        if (realSavedHomes.isEmpty()) {
                            Text(
                                text = "Save Zillow/Redfin PA listings to compare monthly PITI, taxes, and tour notes side by side.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            realSavedHomes.take(4).forEachIndexed { idx, home ->
                                if (idx > 0) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { viewModel.selectTab(AppTab.HOUSE_HUNT) }
                                        .padding(vertical = 3.dp),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = home.address,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${home.bedrooms} bd · ${home.bathrooms} ba · ${home.sqft} sqft",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Text(
                                        text = MoneyFormat.wholeDollars(home.askingPrice),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }

                        FilledTonalButton(
                            onClick = { viewModel.selectTab(AppTab.HOUSE_HUNT) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Outlined.LocationCity, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Add or Compare PA Homes", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                item {
                    HouseHubActionRow(
                        icon = Icons.Outlined.AccountBalance,
                        accent = RoyalBlue,
                        title = "PA Closing Costs, Grants & Buyer Tools",
                        subtitle = "PHFA grants, county transfer tax, Closing Disclosure & tour tools",
                        onClick = { viewModel.selectTab(AppTab.BUYER_TOOLS) },
                    )
                }

                item {
                    HouseHubActionRow(
                        icon = Icons.Outlined.HomeWork,
                        accent = MintPositive,
                        title = "Post-Closing Homeowner Command",
                        subtitle = "Live mortgage equity, PMI drop countdown, escrow & upkeep",
                        onClick = { viewModel.selectTab(AppTab.HOMEOWNER_EQUITY) },
                    )
                }

                item {
                    HouseHubActionRow(
                        icon = Icons.Outlined.Apps,
                        accent = Color(0xFF7C3AED),
                        title = "30-Year Digital Twin & Wealth Waterfall",
                        subtitle = "Long-term net worth, multi-goal waterfall & What-If sandbox",
                        onClick = { viewModel.selectTab(AppTab.WEALTH_OVERVIEW) },
                    )
                }
            }
        }

        item { Spacer(Modifier.height(84.dp)) }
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
private fun HouseHubActionRow(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    AiryBankingCard(onClick = onClick, contentPadding = 16.dp) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f)),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = Icons.Outlined.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun BreakdownLine(title: String, amount: String) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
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
