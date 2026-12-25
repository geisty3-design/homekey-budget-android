package com.geist.homekey.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.CalendarViewMonth
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.ShoppingBag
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.geist.homekey.domain.DayCushionHeatTier
import com.geist.homekey.domain.FlagshipV40Engine
import com.geist.homekey.domain.PurchaseSafetyLevel
import com.geist.homekey.ui.HomeKeyUiState
import com.geist.homekey.ui.HomeKeyViewModel
import com.geist.homekey.ui.theme.AmberWarn
import com.geist.homekey.ui.theme.Brass500
import com.geist.homekey.ui.theme.CoralWarn
import com.geist.homekey.ui.theme.Emerald500
import com.geist.homekey.ui.theme.MoneyFormat
import java.util.Locale

// ============================================================================
// 1. "CAN I BUY THIS?" REAL-TIME PURCHASE GUARDRAIL & 72-HR COOLING-OFF VAULT
// ============================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CanIBuyThisGuardrailAndCoolingOffCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    val vault = state.coolingOffVaultSummary

    var itemTitle by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("150") }
    val parsedAmt = amountText.toDoubleOrNull() ?: 0.0

    val evaluation = remember(
        parsedAmt,
        state.thirtyDayForecast,
        state.monthlyBudget.safeToSpendRemaining,
        state.virtualBuckets.spendableUnallocatedCash,
        state.houseGoal,
    ) {
        FlagshipV40Engine.evaluatePurchaseGuardrail(
            candidateAmount = parsedAmt,
            thirtyDayForecast = state.thirtyDayForecast,
            monthlySafeToSpendRemaining = state.monthlyBudget.safeToSpendRemaining,
            spendableUnallocatedDiamondCash = state.virtualBuckets.spendableUnallocatedCash,
            goal = state.houseGoal,
        )
    }

    val verdictAccent = when (evaluation.level) {
        PurchaseSafetyLevel.SAFE_GREEN -> Emerald500
        PurchaseSafetyLevel.CAUTION_AMBER -> AmberWarn
        PurchaseSafetyLevel.HOLD_RED -> CoralWarn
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.ShoppingBag,
                    contentDescription = null,
                    tint = Emerald500,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "\"Can I Buy This?\" Purchase Guardrail",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Test any purchase against your 30-day Checking low & Home Goal timeline",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                listOf(50, 150, 350, 800).forEach { preset ->
                    FilterChip(
                        selected = amountText == preset.toString(),
                        onClick = { amountText = preset.toString() },
                        label = { Text("$$preset") },
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Price ($)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(0.95f),
                )
                OutlinedTextField(
                    value = itemTitle,
                    onValueChange = { itemTitle = it },
                    label = { Text("What is it? (optional)") },
                    singleLine = true,
                    modifier = Modifier.weight(1.45f),
                )
            }

            Surface(
                color = verdictAccent.copy(alpha = 0.13f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(14.dp),
                ) {
                    Text(
                        text = evaluation.badgeTitle.uppercase(Locale.US),
                        style = MaterialTheme.typography.labelMedium,
                        color = verdictAccent,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = evaluation.reasonSummary,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (parsedAmt > 0.0) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "30d Low After: ${MoneyFormat.maskableWhole(evaluation.new30DayLowestBalanceAfterPurchase, privacyBlur)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "+${evaluation.houseTimelineDaysAdded}d to Home · ${MoneyFormat.wholeDollars(evaluation.fiveYearCompoundedHomeCost)} 5y value",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            if (parsedAmt > 0.0) {
                FilledTonalButton(
                    onClick = {
                        viewModel.parkImpulseInCoolingOffVault(
                            title = itemTitle.ifBlank { "Planned $${parsedAmt.toInt()} Purchase" },
                            amount = parsedAmt,
                        )
                        itemTitle = ""
                    },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Outlined.HourglassTop, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Park in 72-Hour Cooling-Off Vault (${MoneyFormat.wholeDollars(parsedAmt)})", fontWeight = FontWeight.Bold)
                }
            }

            if (vault.skippedForHomeCount > 0) {
                Surface(
                    color = Emerald500.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "★ ${MoneyFormat.maskableWhole(vault.totalDollarsSavedBySkipping, privacyBlur)} kept for your house across ${vault.skippedForHomeCount} skipped impulse buy(s) (-${vault.daysShavedBySkippedPurchases} days shaved)!",
                        style = MaterialTheme.typography.labelMedium,
                        color = Emerald500,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    )
                }
            }

            vault.activeCoolingItems.forEach { item ->
                val hrsLeft = item.hoursRemaining72h()
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(12.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    text = if (hrsLeft > 0) "${hrsLeft}h left in 72-hr cooling-off window" else "72-hr window complete — still want it, or keep for Home?",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                text = MoneyFormat.wholeDollars(item.amount),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Button(
                                onClick = {
                                    viewModel.markCoolingOffItemSkippedForHome(
                                        itemId = item.id,
                                        alsoSetAsideToHouseNow = true,
                                    )
                                },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = Color.White),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Outlined.Savings, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Skip → Set Aside", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = {
                                    viewModel.markCoolingOffItemSkippedForHome(
                                        itemId = item.id,
                                        alsoSetAsideToHouseNow = false,
                                    )
                                },
                                shape = CircleShape,
                                modifier = Modifier.weight(0.85f),
                            ) {
                                Text("Skip It", style = MaterialTheme.typography.labelSmall)
                            }
                            IconButton(
                                onClick = { viewModel.deleteCoolingOffItem(item.id) },
                                modifier = Modifier.size(30.dp),
                            ) {
                                Icon(
                                    Icons.Outlined.DeleteOutline,
                                    contentDescription = "Remove",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(17.dp),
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
// 2. REAL-LIFE "AFTER YOU GET THE KEYS" HOMEOWNER BUDGET PREVIEW (Home Goal & Mortgage)
// ============================================================================

@Composable
fun AfterKeysHomeownerBudgetCard(
    state: HomeKeyUiState,
) {
    val r = state.afterKeysHomeownerReport
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"

    val accent = when (r.statusTier) {
        "COMFORTABLE" -> Emerald500
        "TIGHT" -> AmberWarn
        "DEFICIT" -> CoralWarn
        else -> Brass500
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Key,
                    contentDescription = null,
                    tint = Brass500,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "\"After You Get the Keys\" Real Budget",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = if (r.hasRealSpendingHistory) {
                            "Built from ${r.monthsOfRealHistoryAnalyzed} mo of your real non-rent Diamond spending"
                        } else {
                            "100% real Diamond history mode (0 artificial spending guessed)"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Surface(
                color = accent.copy(alpha = 0.13f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = r.verdictSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = accent,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(12.dp),
                )
            }

            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.padding(14.dp),
                ) {
                    V40KvRow("Monthly Net Income (${r.takeHomeSourceLabel})", MoneyFormat.maskableWhole(r.effectiveMonthlyTakeHome, privacyBlur))
                    HorizontalDivider()
                    V40KvRow("Future PITI + HOA + PMI", "-${MoneyFormat.wholeDollars(r.targetMonthlyPitiHoaPmi)}/mo")
                    V40KvRow("1% Annual Home Repair Reserve", "-${MoneyFormat.wholeDollars(r.monthlyOnePercentMaintenanceReserve)}/mo")
                    V40KvRow("Est. Home Utilities Jump vs. Rent", "-${MoneyFormat.wholeDollars(r.estimatedHomeUtilityJumpVsRent)}/mo")
                    V40KvRow(
                        label = if (r.hasRealSpendingHistory) "Your Real Avg Non-Rent Lifestyle" else "Real Diamond Non-Rent Lifestyle",
                        value = if (r.hasRealSpendingHistory) "-${MoneyFormat.maskableWhole(r.realAvgMonthlyNonRentLifestyleSpend, privacyBlur)}/mo" else "Sync expenses",
                    )

                    if (r.topRealLifestyleCategories.isNotEmpty()) {
                        Text(
                            text = "Top real averages: " + r.topRealLifestyleCategories.take(3).joinToString(" · ") {
                                "${it.categoryName} ${MoneyFormat.maskableWhole(it.realMonthlyAverage, privacyBlur)}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    HorizontalDivider()
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Projected Homeowner Monthly Leftover", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        val sign = if (r.projectedMonthlyHomeownerSurplus >= 0.0) "+" else "-"
                        Text(
                            text = "$sign${MoneyFormat.maskableWhole(kotlin.math.abs(r.projectedMonthlyHomeownerSurplus), privacyBlur)}/mo",
                            style = MaterialTheme.typography.titleSmall,
                            color = accent,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                }
            }
        }
    }
}

// ============================================================================
// 3. PA COUNTY & SCHOOL-DISTRICT TRANSFER-TAX, STATUTORY TITLE & ESCROW CARD
// ============================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PaCountyAndTitleClosingEngineCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val r = state.paCountyClosingReport
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    var customPctText by remember(state.settings["paCustomBuyerTransferTaxPct"]) {
        mutableStateOf(state.settings["paCustomBuyerTransferTaxPct"]?.ifBlank { "1.0" } ?: "1.0")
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.AccountBalance,
                    contentDescription = null,
                    tint = Emerald500,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "PA County Transfer-Tax, Title & Escrow Engine",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = r.selectedProfile.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                FlagshipV40Engine.paLocalityCatalog.forEach { prof ->
                    FilterChip(
                        selected = r.selectedProfile.key == prof.key,
                        onClick = { viewModel.selectPaLocalityProfile(prof.key) },
                        label = { Text(prof.displayName) },
                    )
                }
            }

            if (r.selectedProfile.key == "CUSTOM") {
                OutlinedTextField(
                    value = customPctText,
                    onValueChange = {
                        customPctText = it
                        it.toDoubleOrNull()?.let { pct ->
                            viewModel.selectPaLocalityProfile("CUSTOM", pct)
                        }
                    },
                    label = { Text("Custom PA Buyer Transfer Tax % (e.g. 1.0 or 1.5)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(14.dp),
                ) {
                    r.lineItems.forEach { line ->
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(line.label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                Text(line.note, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(MoneyFormat.wholeDollars(line.amount), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                        }
                    }

                    HorizontalDivider()
                    V40KvRow("Exact PA Closing Costs + Escrow Prepaids", MoneyFormat.wholeDollars(r.totalPaClosingCostsAndPrepaids))
                    V40KvRow("Down Payment (${r.downPaymentPercent.toInt()}% on ${MoneyFormat.wholeDollars(r.homePrice)})", MoneyFormat.wholeDollars(r.downPaymentDollars))
                    V40KvRow("Move-In Emergency Reserve Kept", MoneyFormat.wholeDollars(r.moveInReserveDollars))
                    HorizontalDivider()
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("All-In PA Cash Needed", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                        Text(MoneyFormat.wholeDollars(r.totalAllInPaCashToClose), style = MaterialTheme.typography.titleSmall, color = Emerald500, fontWeight = FontWeight.ExtraBold)
                    }
                    V40KvRow(
                        "Verified Diamond Home Cash vs. Remaining Gap",
                        "${MoneyFormat.maskableWhole(r.verifiedDiamondHomeCash, privacyBlur)} saved · ${MoneyFormat.maskableWhole(r.remainingPaCashGap, privacyBlur)} to go",
                    )
                }
            }
        }
    }
}

// ============================================================================
// 4. SUBSCRIPTION & RECURRING-BURN COMMAND CENTER ("SWAP FOR HOUSE KEYS")
// ============================================================================

@Composable
fun SubscriptionCommandCenterCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val r = state.subscriptionCommandReport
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Autorenew,
                    contentDescription = null,
                    tint = Brass500,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Recurring Burn & \"Swap for House Keys\"",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Tap any recurring bill/subscription below to preview trimming it into your House Goal",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (r.items.isEmpty()) {
                Text(
                    text = "0 recurring charges tracked yet (no fake subscriptions added). Sync Diamond history or add recurring bills below.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(12.dp),
                    ) {
                        Column {
                            Text("MONTHLY RECURRING", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = "${MoneyFormat.maskableWhole(r.totalMonthlyRecurringBurn, privacyBlur)}/mo",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("ANNUAL BURN", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = "${MoneyFormat.maskableWhole(r.totalAnnualRecurringBurn, privacyBlur)}/yr",
                                style = MaterialTheme.typography.titleMedium,
                                color = Brass500,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                    }
                }

                if (r.upcoming7DayRenewals.isNotEmpty()) {
                    Text(
                        text = "Due in next 7 days: " + r.upcoming7DayRenewals.joinToString(" · ") {
                            val whenLbl = if (it.daysUntilNextRenewal == 0) "Today" else "in ${it.daysUntilNextRenewal}d"
                            "${it.title} (${MoneyFormat.wholeDollars(it.monthlyAmount)} $whenLbl)"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberWarn,
                        fontWeight = FontWeight.Bold,
                    )
                }

                if (r.selectedTrimCount > 0) {
                    Surface(
                        color = Emerald500.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.padding(12.dp),
                        ) {
                            Text(
                                text = "HOUSE-SWAP PREVIEW (${r.selectedTrimCount} SELECTED)",
                                style = MaterialTheme.typography.labelSmall,
                                color = Emerald500,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Text(
                                text = "Frees +${MoneyFormat.wholeDollars(r.selectedMonthlyTrimSavings)}/mo (+${MoneyFormat.wholeDollars(r.selectedAnnualTrimSavings)}/yr) → Shaves ~${r.daysShavedOffHouseTimeline} days off Cash-to-Close (${MoneyFormat.wholeDollars(r.fiveYearCompoundedHomeGain)} 5-yr HYSA value)!",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    r.items.take(10).forEach { item ->
                        Surface(
                            color = if (item.isTrimSelected) Emerald500.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { viewModel.toggleRecurringTrimSelection(item.key) },
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(
                                        imageVector = if (item.isTrimSelected) Icons.Outlined.CheckBox else Icons.Outlined.CheckBoxOutlineBlank,
                                        contentDescription = null,
                                        tint = if (item.isTrimSelected) Emerald500 else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(19.dp),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        val creepSuffix = if (item.hasPriceCreepAlert) {
                                            " · ⚠ +${MoneyFormat.wholeDollars(item.priceCreepMonthlyDelta)}/mo hike"
                                        } else ""
                                        Text(
                                            text = "Day ${item.dueDayOfMonth} (${item.sourceBadge})$creepSuffix",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (item.hasPriceCreepAlert) CoralWarn else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "${MoneyFormat.maskableWhole(item.monthlyAmount, privacyBlur)}/mo",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                    )
                                    Text(
                                        text = "${MoneyFormat.maskableWhole(item.annualAmount, privacyBlur)}/yr",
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
    }
}

// ============================================================================
// 5. 30-DAY DAILY BALANCE HEAT-MAP CALENDAR & BILL DUE-DATE BALANCER
// ============================================================================

@Composable
fun ThirtyDayHeatMapAndBillBalancerCard(
    state: HomeKeyUiState,
) {
    val r = state.heatMapAndBalancerReport
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    var selectedCellIndex by remember { mutableIntStateOf(0) }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.CalendarViewMonth,
                    contentDescription = null,
                    tint = Emerald500,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "30-Day Balance Heat-Map & Bill Balancer",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${r.greenDayCount} Healthy · ${r.amberDayCount} Watch · ${r.redDayCount} Low-Cushion days (tap any day)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (r.cells.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    r.cells.chunked(6).forEach { weekRow ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            weekRow.forEach { cell ->
                                val isSelected = cell.dayOffset == selectedCellIndex
                                val tierColor = when (cell.heatTier) {
                                    DayCushionHeatTier.HEALTHY_GREEN -> Emerald500
                                    DayCushionHeatTier.WATCH_AMBER -> AmberWarn
                                    DayCushionHeatTier.DANGER_RED -> CoralWarn
                                }
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(42.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(tierColor.copy(alpha = if (isSelected) 0.30f else 0.14f))
                                        .border(
                                            width = if (isSelected) 2.dp else 0.5.dp,
                                            color = if (isSelected) tierColor else tierColor.copy(alpha = 0.35f),
                                            shape = RoundedCornerShape(10.dp),
                                        )
                                        .clickable { selectedCellIndex = cell.dayOffset },
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = cell.dayOfMonthNumber.toString(),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                        )
                                        val dotText = when {
                                            cell.inflowDollars > 0.0 && cell.outflowDollars > 0.0 -> "±"
                                            cell.inflowDollars > 0.0 -> "+"
                                            cell.outflowDollars > 0.0 -> "•"
                                            else -> ""
                                        }
                                        if (dotText.isNotEmpty()) {
                                            Text(
                                                text = dotText,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = tierColor,
                                                fontWeight = FontWeight.ExtraBold,
                                            )
                                        }
                                    }
                                }
                            }
                            repeat((6 - weekRow.size).coerceAtLeast(0)) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }

                r.cells.getOrNull(selectedCellIndex)?.let { sel ->
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(12.dp),
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = if (sel.dayOffset == 0) "Today (${sel.shortDateLabel})" else "${sel.shortDateLabel} (Day +${sel.dayOffset})",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                                Text(
                                    text = "Proj: ${MoneyFormat.maskableWhole(sel.projectedBalance, privacyBlur)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Emerald500,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                            }
                            Text(
                                text = if (sel.eventsSummary.isEmpty()) {
                                    "No scheduled bills or paychecks on ${sel.shortDateLabel}."
                                } else {
                                    sel.eventsSummary.joinToString(" · ")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // Paycheck Half-Month Bill Balancer Box
            Surface(
                color = if (r.isClusteredImbalance) AmberWarn.copy(alpha = 0.13f) else Emerald500.copy(alpha = 0.11f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(12.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "PAYCHECK HALF-MONTH BALANCER",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (r.isClusteredImbalance) AmberWarn else Emerald500,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Text(
                            text = "1st–15th ${MoneyFormat.wholeDollars(r.firstHalfBillsDollars)} · 16th–31st ${MoneyFormat.wholeDollars(r.secondHalfBillsDollars)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Text(
                        text = r.balancerRecommendation,
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Start,
                    )
                }
            }
        }
    }
}

@Composable
private fun V40KvRow(label: String, value: String) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(8.dp))
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
    }
}
