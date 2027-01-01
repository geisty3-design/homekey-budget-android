package com.geist.homekey.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.geist.homekey.ui.HomeKeyUiState
import com.geist.homekey.ui.HomeKeyViewModel
import com.geist.homekey.ui.theme.AmberWarn
import com.geist.homekey.ui.theme.Brass500
import com.geist.homekey.ui.theme.CoralWarn
import com.geist.homekey.ui.theme.Emerald500
import com.geist.homekey.ui.theme.MoneyFormat
import java.util.Locale

// ============================================================================
// CHAPTER 2 · WAVE 6 (v6.1.0) UI SUITE & SINGLE-TOOL CARDS
// EVERYDAY INFLATION DEFENSE: GROCERIES, FUEL & LIFESTYLE-CREEP LOCK
// ============================================================================

@Composable
fun Wave6InflationDefenseSuiteCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        GroceryStapleAndPaStoreComparatorCard(state = state, viewModel = viewModel)
        CookMoreNightsOptimizerCard(state = state, viewModel = viewModel)
        ConvenienceAndDeliveryLeakageCard(state = state)
        FuelSpendAndCostPerMileCard(state = state)
        PayRaiseLifestyleCreepSplitterCard(state = state, viewModel = viewModel)
        PersonalBestLeanMonthBenchmarksCard(state = state)
    }
}

@Composable
fun GroceryStapleAndPaStoreComparatorCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    val rep = state.wave6InflationDefense.groceryComparatorReport
    var stapleName by remember { mutableStateOf("") }
    var storeName by remember { mutableStateOf("Aldi") }
    var priceInput by remember { mutableStateOf("") }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(color = Emerald500.copy(alpha = 0.16f), shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Outlined.Storefront, contentDescription = null, tint = Emerald500, modifier = Modifier.padding(8.dp).size(20.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("PA Grocery Staple & Store Price Comparator", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    Text(rep.statusHeadline, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            if (rep.storeRows.isNotEmpty()) {
                rep.storeRows.forEach { row ->
                    Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Column {
                                Text(row.storeName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                Text("${row.visitCount} trip(s) · ${row.trackedStaplesCount} OCR staple(s)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Avg ${MoneyFormat.maskableWhole(row.averageBasketDollars, privacyBlur)}/trip", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.ExtraBold, color = Emerald500)
                                Text("90d: ${MoneyFormat.maskableWhole(row.totalSpendDollars, privacyBlur)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            if (rep.stapleDriftRows.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Text("Tracked Staple Unit Prices & Drift", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                rep.stapleDriftRows.forEach { st ->
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("${st.stapleName} (Best: ${st.lowestPriceStore} ${MoneyFormat.maskableCents(st.lowestPriceDollars, privacyBlur)})", style = MaterialTheme.typography.labelSmall)
                        Text(
                            text = "${MoneyFormat.maskableCents(st.latestPriceDollars, privacyBlur)} (${String.format(Locale.US, "%+.1f%%", st.driftPercent)})",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (st.driftPercent > 5.0) CoralWarn else Emerald500,
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(value = stapleName, onValueChange = { stapleName = it }, label = { Text("Staple (Eggs)") }, singleLine = true, modifier = Modifier.weight(1.1f))
                OutlinedTextField(value = storeName, onValueChange = { storeName = it }, label = { Text("PA Store") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(
                    value = priceInput,
                    onValueChange = { priceInput = it },
                    label = { Text("Price $") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(0.8f),
                )
            }
            FilledTonalButton(
                onClick = {
                    val p = priceInput.toDoubleOrNull() ?: 0.0
                    if (stapleName.isNotBlank() && storeName.isNotBlank() && p > 0.0) {
                        viewModel.logManualGroceryStaplePrice(stapleName, storeName, p)
                        stapleName = ""
                        priceInput = ""
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(6.dp))
                Text("Log Staple Price Check", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CookMoreNightsOptimizerCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    val rep = state.wave6InflationDefense.cookMoreNightsReport

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(color = Brass500.copy(alpha = 0.16f), shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Outlined.LocalFireDepartment, contentDescription = null, tint = Brass500, modifier = Modifier.padding(8.dp).size(20.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("\"Cook 2 More Nights\" Dining → Wealth Optimizer", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    Text(rep.statusHeadline, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                rep.tiers.forEach { tier ->
                    FilterChip(
                        selected = rep.activeMealsShiftedPerWeek == tier.mealsShiftedPerWeek,
                        onClick = { viewModel.setCookMoreNightsPerWeek(tier.mealsShiftedPerWeek) },
                        label = {
                            Text(
                                text = "Cook +${tier.mealsShiftedPerWeek}/wk (+${MoneyFormat.maskableWhole(tier.netMonthlySavingsUnlockedDollars, privacyBlur)}/m)",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                            )
                        },
                    )
                }
            }

            Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                    Column {
                        Text("GROCERIES AVG", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${MoneyFormat.maskableWhole(rep.trailingMonthlyGroceriesDollars, privacyBlur)}/mo", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Column {
                        Text("DINING / TAKEOUT", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${MoneyFormat.maskableWhole(rep.trailingMonthlyDiningAndDeliveryDollars, privacyBlur)}/mo", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = AmberWarn)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("NET UNLOCKED", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("+${MoneyFormat.maskableWhole(rep.selectedTierNetMonthlySavingsDollars, privacyBlur)}/mo", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = Emerald500)
                    }
                }
            }
        }
    }
}

@Composable
fun ConvenienceAndDeliveryLeakageCard(
    state: HomeKeyUiState,
) {
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    val rep = state.wave6InflationDefense.convenienceLeakageReport

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(color = CoralWarn.copy(alpha = 0.15f), shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Outlined.ShoppingBag, contentDescription = null, tint = CoralWarn, modifier = Modifier.padding(8.dp).size(20.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Convenience & Delivery Fee Leakage Meter", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    Text(rep.statusHeadline, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            rep.buckets.forEach { b ->
                Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(b.label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            Text("${b.hitCount} hit(s) in 90d${if (b.topMerchantsPreview.isNotBlank()) " · ${b.topMerchantsPreview}" else ""}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("${MoneyFormat.maskableWhole(b.monthlyAverageDollars, privacyBlur)}/mo", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.ExtraBold, color = if (b.monthlyAverageDollars > 20.0) CoralWarn else Emerald500)
                    }
                }
            }
        }
    }
}

@Composable
fun FuelSpendAndCostPerMileCard(
    state: HomeKeyUiState,
) {
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    val rep = state.wave6InflationDefense.fuelCostPerMileReport

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(color = Brass500.copy(alpha = 0.16f), shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Outlined.DirectionsCar, contentDescription = null, tint = Brass500, modifier = Modifier.padding(8.dp).size(20.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Fuel Spend, Seasonal Gas Curve & Cost-Per-Mile", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    Text(rep.statusHeadline, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                    Column {
                        Text("AVG FUEL/MO", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(MoneyFormat.maskableWhole(rep.averageMonthlyFuelSpendDollars, privacyBlur), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                    }
                    Column {
                        Text("FUEL COST / MI", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(if (privacyBlur) "••••" else String.format(Locale.US, "$%.2f/mi", rep.verifiedFuelCostPerMileDollars), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = Emerald500)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("SEASONAL SWING", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(MoneyFormat.maskableWhole(rep.seasonalPeakToLowSwingDollars, privacyBlur), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Brass500)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PayRaiseLifestyleCreepSplitterCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    val rep = state.wave6InflationDefense.payRaiseSplitterReport
    var previewInput by remember { mutableStateOf("") }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(color = Emerald500.copy(alpha = 0.16f), shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Outlined.TrendingUp, contentDescription = null, tint = Emerald500, modifier = Modifier.padding(8.dp).size(20.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Raise & Pay-Bump \"Zero Lifestyle Creep\" Lock", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    Text(rep.statusHeadline, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                listOf(70, 80, 85).forEach { pct ->
                    FilterChip(
                        selected = rep.lockToWealthPercent == pct,
                        onClick = { viewModel.updatePayRaiseLockConfig(lockPercent = pct, previewPerPaycheckDollars = null) },
                        label = { Text("Lock $pct% to Wealth", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold) },
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = previewInput,
                    onValueChange = { previewInput = it },
                    label = { Text("Preview Raise $/paycheck") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = {
                        viewModel.updatePayRaiseLockConfig(
                            lockPercent = rep.lockToWealthPercent,
                            previewPerPaycheckDollars = previewInput.toDoubleOrNull() ?: 0.0,
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald500),
                ) {
                    Text("Preview", fontWeight = FontWeight.Bold)
                }
            }

            if (rep.monthlyRaiseDeltaDollars > 0.0) {
                Surface(color = Emerald500.copy(alpha = 0.12f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Monthly Split: +${MoneyFormat.maskableWhole(rep.monthlyLockedToSavingsAndDebtDollars, privacyBlur)}/mo → Savings/Debt-Kill  ·  +${MoneyFormat.maskableWhole(rep.monthlyGuiltFreeFunUpgradeDollars, privacyBlur)}/mo → Fun Account!",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Emerald500,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun PersonalBestLeanMonthBenchmarksCard(
    state: HomeKeyUiState,
) {
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    val rep = state.wave6InflationDefense.leanMonthBenchmarksReport

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(color = Emerald500.copy(alpha = 0.16f), shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Outlined.EmojiEvents, contentDescription = null, tint = Emerald500, modifier = Modifier.padding(8.dp).size(20.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Personal-Best \"Lean Month\" Category Records", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    Text(rep.statusHeadline, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            rep.rows.forEach { row ->
                Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(row.categoryName, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            Text("Record: ${MoneyFormat.maskableWhole(row.personalBestSpendDollars, privacyBlur)} (${row.personalBestMonthLabel}) vs. Avg ${MoneyFormat.maskableWhole(row.trailingAverageSpendDollars, privacyBlur)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (row.potentialMonthlySavingsIfMatchedDollars >= 5.0) {
                            Text("+${MoneyFormat.maskableWhole(row.potentialMonthlySavingsIfMatchedDollars, privacyBlur)}/m", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, color = Emerald500)
                        }
                    }
                }
            }
        }
    }
}
