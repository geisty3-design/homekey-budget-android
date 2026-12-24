package com.geist.homekey.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.CompareArrows
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.geist.homekey.domain.DetectedRecurringBillCandidate
import com.geist.homekey.domain.HomeKeyPowerPlusEngine
import com.geist.homekey.domain.LenderQuoteInput
import com.geist.homekey.domain.MerchantCleanupRule
import com.geist.homekey.ui.HomeKeyUiState
import com.geist.homekey.ui.HomeKeyViewModel
import com.geist.homekey.ui.theme.AmberWarn
import com.geist.homekey.ui.theme.Brass400
import com.geist.homekey.ui.theme.Brass500
import com.geist.homekey.ui.theme.CoralWarn
import com.geist.homekey.ui.theme.Emerald500
import com.geist.homekey.ui.theme.Emerald950
import com.geist.homekey.ui.theme.MoneyFormat
import com.geist.homekey.util.HomeKeyPdfExporter
import java.util.Locale
import kotlin.math.abs

// ============================================================================
// 1. DIAMOND SAFE-TO-MOVE PAYDAY TRANSFER PLANNER (Budget Screen)
// ============================================================================

@Composable
fun DiamondPaydayTransferPlannerCard(
    state: HomeKeyUiState,
    privacyBlur: Boolean,
    onLogHouseTransfer: (Double) -> Unit,
) {
    val plan = remember(state.diamondScope.eligibleAccounts, state.recurringBills) {
        HomeKeyPowerPlusEngine.computeSafeHouseTransfer(
            eligibleDiamondAccounts = state.diamondScope.eligibleAccounts,
            recurringBills = state.recurringBills,
        )
    }
    fun fmt(amount: Double): String = if (privacyBlur) "••••" else MoneyFormat.wholeDollars(amount)

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "READY TO SET ASIDE",
                        style = MaterialTheme.typography.labelMedium,
                        color = Emerald500,
                    )
                    Text(
                        text = fmt(plan.safeToTransferToHouseToday),
                        style = MaterialTheme.typography.headlineMedium,
                        color = if (plan.isTight) CoralWarn else MaterialTheme.colorScheme.onSurface,
                    )
                }
                if (plan.safeToTransferToHouseToday >= 25.0 && !privacyBlur) {
                    Button(
                        onClick = { onLogHouseTransfer(plan.safeToTransferToHouseToday) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Emerald500,
                            contentColor = Color.White,
                        ),
                    ) {
                        Icon(Icons.Outlined.Savings, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Set Aside")
                    }
                }
            }
            Text(
                text = plan.statusLabel,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                MiniStatChip("Checking", fmt(plan.diamondCheckingAvailable), Modifier.weight(1f))
                MiniStatChip("Upcoming Bills (${plan.upcomingBillsCount})", fmt(plan.upcomingBillsBeforeNextPayday), Modifier.weight(1f))
                MiniStatChip("Next Payday", "${plan.daysUntilNextPayday}d", Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun MiniStatChip(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

// ============================================================================
// 2. AUTO-DETECT RECURRING BILLS FROM REAL DIAMOND HISTORY (Budget Screen)
// ============================================================================

@Composable
fun AutoDetectedRecurringBillsCard(
    candidates: List<DetectedRecurringBillCandidate>,
    privacyBlur: Boolean,
    onTrackCandidate: (DetectedRecurringBillCandidate) -> Unit,
) {
    if (candidates.isEmpty()) return
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Emerald500.copy(alpha = 0.09f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.AutoFixHigh, contentDescription = null, tint = Emerald500, modifier = Modifier.size(19.dp))
                Text(
                    text = "Recurring Charges Found (${candidates.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
            candidates.take(5).forEach { cand ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(cand.displayTitle, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = "Day ${cand.estimatedDueDay} · ${cand.monthsSeen} mos · ${cand.confidenceLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (privacyBlur) "••••" else MoneyFormat.exactCents(cand.averageAmount),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.width(8.dp))
                        FilledTonalButton(onClick = { onTrackCandidate(cand) }) {
                            Text("+ Add")
                        }
                    }
                }
            }
        }
    }
}

// ============================================================================
// 3. CUSTOM MERCHANT CLEANUP / AUTO-CATEGORY RULES (Budget Screen)
// ============================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MerchantRulesCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val rules = remember(state.settings["merchantRulesRaw"]) {
        HomeKeyPowerPlusEngine.parseMerchantRules(state.settings["merchantRulesRaw"])
    }
    var showAdd by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "Auto-Rename Places (${rules.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (rules.isNotEmpty()) {
                        TextButton(onClick = { viewModel.applyMerchantRulesToExistingTransactions() }) {
                            Text("Apply All")
                        }
                    }
                    TextButton(onClick = { showAdd = true }) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("Add Rule")
                    }
                }
            }
            if (rules.isEmpty()) {
                Text(
                    text = "Clean messy bank names & auto-assign categories.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                rules.forEachIndexed { idx, r ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("\"${r.matchSubstring}\" → ${r.cleanDisplayName}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            Text(state.categories.find { it.id == r.categoryId }?.name ?: r.categoryId, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(
                            onClick = {
                                val next = rules.toMutableList().apply { removeAt(idx) }
                                viewModel.saveSetting("merchantRulesRaw", HomeKeyPowerPlusEngine.serializeMerchantRules(next))
                            },
                            modifier = Modifier.size(28.dp),
                        ) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete Rule", tint = CoralWarn, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var match by remember { mutableStateOf("") }
        var display by remember { mutableStateOf("") }
        var catId by remember { mutableStateOf(state.categories.firstOrNull()?.id ?: "cat_shopping") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("New Merchant Rule") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = match, onValueChange = { match = it }, label = { Text("Bank text contains") }, placeholder = { Text("e.g. WAWA") }, singleLine = true)
                    OutlinedTextField(value = display, onValueChange = { display = it }, label = { Text("Clean name") }, placeholder = { Text("e.g. Wawa Gas") }, singleLine = true)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        state.categories.take(6).forEach { cat ->
                            FilterChip(
                                selected = catId == cat.id,
                                onClick = { catId = cat.id },
                                label = { Text(cat.name.substringBefore(" &")) },
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = match.isNotBlank(),
                    onClick = {
                        val next = rules + MerchantCleanupRule(match.trim(), display.trim().ifBlank { match.trim() }, catId)
                        viewModel.saveSetting("merchantRulesRaw", HomeKeyPowerPlusEngine.serializeMerchantRules(next))
                        showAdd = false
                    },
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } },
        )
    }
}

// ============================================================================
// 4. SIDE-BY-SIDE HOME COMPARISON CARD (House Fund → Shortlist)
// ============================================================================

@Composable
fun SideBySidePropertyComparisonCard(
    state: HomeKeyUiState,
    privacyBlur: Boolean,
) {
    val homes = state.evaluatedProperties.take(3)
    if (homes.size < 2) return
    fun fmt(amount: Double): String = if (privacyBlur) "••••" else MoneyFormat.wholeDollars(amount)

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.CompareArrows, contentDescription = null, tint = Emerald500, modifier = Modifier.size(19.dp))
                Text("Side-by-Side Comparison", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState()),
            ) {
                // Header Row
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Metric", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(86.dp))
                    homes.forEach { h ->
                        Text(
                            text = h.property.address.substringBefore(",").take(16),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.width(102.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                HorizontalDivider()
                CompareRow("Grade", homes.map { it.letterGrade }, highlightFirst = true)
                CompareRow("Price", homes.map { MoneyFormat.wholeDollars(it.property.askingPrice) })
                CompareRow("$/sqft", homes.map {
                    if (it.property.sqft > 0) "$${(it.property.askingPrice / it.property.sqft).toInt()}" else "—"
                })
                CompareRow("Est. PITI", homes.map { "${MoneyFormat.wholeDollars(it.monthlyPitiPlusHoaAndPmi)}/mo" })
                CompareRow("Util+Fuel", homes.map { "+${MoneyFormat.wholeDollars(it.monthlyUtilitiesEstimate + it.monthlyCommuteFuelCost)}/mo" })
                CompareRow("All-In / mo", homes.map { "${MoneyFormat.wholeDollars(it.allInMonthlyWithCommuteAndUtilities)}/mo" })
                CompareRow("Cash Gap", homes.map { if (it.diamondCashGap <= 0.5) "$0" else fmt(it.diamondCashGap) })
                CompareRow("Tax / yr", homes.map { MoneyFormat.wholeDollars(it.property.annualPropertyTax) })
                CompareRow("HOA / mo", homes.map { MoneyFormat.wholeDollars(it.property.monthlyHoa) })
            }
        }
    }
}

@Composable
private fun CompareRow(label: String, values: List<String>, highlightFirst: Boolean = false) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(86.dp))
        values.forEachIndexed { idx, v ->
            Text(
                text = v,
                style = MaterialTheme.typography.labelLarge,
                color = if (highlightFirst && idx == 0) Emerald500 else MaterialTheme.colorScheme.onSurface,
                fontWeight = if (highlightFirst) FontWeight.ExtraBold else FontWeight.SemiBold,
                modifier = Modifier.width(102.dp),
                maxLines = 1,
            )
        }
    }
}

// ============================================================================
// 5. PA CLOSING COST, 1% TRANSFER TAX & 2-1 BUYDOWN SIMULATOR (Mortgage)
// ============================================================================

@Composable
fun PaClosingAndBuydownCard(
    state: HomeKeyUiState,
) {
    var transferTaxPct by remember { mutableDoubleStateOf(1.0) }
    var sellerAssist by remember { mutableDoubleStateOf(10_000.0) }
    val m = state.mortgageBreakdown
    val report = remember(m.homePrice, m.downPaymentPercent, m.interestRatePercent, m.termYears, transferTaxPct, sellerAssist) {
        HomeKeyPowerPlusEngine.computePaClosingAndBuydown(
            homePrice = m.homePrice,
            downPaymentPercent = m.downPaymentPercent,
            baseInterestRatePercent = m.interestRatePercent,
            termYears = m.termYears,
            buyerTransferTaxPercent = transferTaxPct,
            sellerAssistDollars = sellerAssist,
        )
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
            Text("Closing Costs & Rate Buydown", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                MiniStatChip("Transfer Tax (${String.format(Locale.US, "%.1f%%", transferTaxPct)})", MoneyFormat.wholeDollars(report.buyerTransferTaxDollars), Modifier.weight(1f))
                MiniStatChip("Title & Lender", MoneyFormat.wholeDollars(report.titleAndLenderFeesDollars), Modifier.weight(1f))
                MiniStatChip("Net Close", MoneyFormat.wholeDollars(report.netCashToCloseAfterAssist), Modifier.weight(1f))
            }

            Column {
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Seller Credit vs. Price Cut", style = MaterialTheme.typography.labelSmall)
                    Text(MoneyFormat.wholeDollars(sellerAssist), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }
                Slider(
                    value = sellerAssist.toFloat(),
                    onValueChange = { sellerAssist = ((it / 1000f).toInt() * 1000).toDouble() },
                    valueRange = 0f..25000f,
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Surface(color = Emerald500.copy(alpha = 0.12f), shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("2-1 BUYDOWN", style = MaterialTheme.typography.labelSmall, color = Emerald500)
                        Text("Yr1: ${MoneyFormat.wholeDollars(report.assistBuydownYear1Pi)}/mo", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Text("Yr2: ${MoneyFormat.wholeDollars(report.assistBuydownYear2Pi)}/mo", style = MaterialTheme.typography.labelSmall)
                        Text("Saves ${MoneyFormat.wholeDollars(report.buydownTotal2YrSubsidy)}", style = MaterialTheme.typography.labelSmall, color = Emerald500)
                    }
                }
                Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("PRICE CUT", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${MoneyFormat.wholeDollars(report.priceCutMonthlyPi)}/mo", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Text("Base: ${MoneyFormat.wholeDollars(report.permanentPiAtBaseRate)}/mo", style = MaterialTheme.typography.labelSmall)
                        Text("5Y: ${MoneyFormat.wholeDollars(report.priceCutSavingsOver5Yrs)}", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            Surface(color = Brass500.copy(alpha = 0.16f), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                Text(report.winnerLabel, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp))
            }
        }
    }
}

// ============================================================================
// 6. LOAN-ESTIMATE / LENDER QUOTE COMPARATOR (Mortgage Screen)
// ============================================================================

@Composable
fun LoanEstimateComparatorCard(
    state: HomeKeyUiState,
    onOpenScanner: () -> Unit = {},
) {
    val m = state.mortgageBreakdown
    val scanned = state.scannedLoanEstimate

    var lenderAName by remember(scanned) {
        mutableStateOf(scanned?.lenderName?.takeIf { it.isNotBlank() } ?: "Quote A")
    }
    var rateA by remember(m.interestRatePercent, scanned) {
        mutableStateOf(
            String.format(
                Locale.US,
                "%.3f",
                scanned?.interestRatePercent ?: m.interestRatePercent
            ).trimEnd('0').trimEnd('.')
        )
    }
    var feeA by remember(scanned) {
        val netFee = ((scanned?.originationChargesDollars ?: 2500.0) - (scanned?.lenderCreditsDollars ?: 0.0))
        mutableStateOf(netFee.toInt().toString())
    }
    var rateB by remember(m.interestRatePercent) {
        mutableStateOf(String.format(Locale.US, "%.2f", (m.interestRatePercent - 0.375).coerceAtLeast(1.0)))
    }
    var feeB by remember { mutableStateOf("6000") }

    val effectiveLoan = scanned?.loanAmount?.takeIf { it > 25_000.0 } ?: m.loanPrincipal
    val comp = remember(effectiveLoan, m.termYears, lenderAName, rateA, feeA, rateB, feeB) {
        HomeKeyPowerPlusEngine.compareLenderQuotes(
            loanPrincipal = effectiveLoan,
            termYears = m.termYears,
            quoteA = LenderQuoteInput(lenderAName, rateA.toDoubleOrNull() ?: m.interestRatePercent, feeA.toDoubleOrNull() ?: 0.0, 0.0),
            quoteB = LenderQuoteInput("Quote B", rateB.toDoubleOrNull() ?: m.interestRatePercent, feeB.toDoubleOrNull() ?: 0.0, 0.0),
        )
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
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Compare Lender Quotes", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                TextButton(onClick = onOpenScanner) {
                    Text("Scan Loan Estimate")
                }
            }

            scanned?.junkFeeFlagMessage?.let { flagMsg ->
                val isHigh = (scanned.originationPercentOfLoan ?: 0.0) > 1.25 || (scanned.originationChargesDollars ?: 0.0) > 4_500.0
                Surface(
                    color = if (isHigh) CoralWarn.copy(alpha = 0.14f) else Emerald500.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = flagMsg,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isHigh) CoralWarn else Emerald500,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(value = rateA, onValueChange = { rateA = it }, label = { Text("${lenderAName.take(12)} Rate %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = feeA, onValueChange = { feeA = it }, label = { Text("${lenderAName.take(12)} Fees $") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(value = rateB, onValueChange = { rateB = it }, label = { Text("Quote B Rate %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = feeB, onValueChange = { feeB = it }, label = { Text("Quote B Fees $") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                MiniStatChip(lenderAName.take(11), "${MoneyFormat.wholeDollars(comp.lenderAMonthlyPi)}/mo", Modifier.weight(1f))
                MiniStatChip("Quote B", "${MoneyFormat.wholeDollars(comp.lenderBMonthlyPi)}/mo", Modifier.weight(1f))
                MiniStatChip("Break-Even", comp.breakEvenMonths?.let { "${it} mo" } ?: "Now", Modifier.weight(1f))
            }
            Surface(color = Emerald500.copy(alpha = 0.14f), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                Text(comp.summaryLabel, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Emerald500, modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp))
            }
        }
    }
}

// ============================================================================
// 7. 1-TAP PDF PRE-APPROVAL SUMMARY (Overview Screen)
// ============================================================================

@Composable
fun LenderPacketExportCard(
    state: HomeKeyUiState,
    privacyBlur: Boolean,
    onResultMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(16.dp).fillMaxWidth(),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Pre-Approval Summary", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    text = if (privacyBlur) "Share PDF with balances hidden" else "Share 1-page PDF with lender or agent",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(10.dp))
            Button(
                onClick = {
                    HomeKeyPdfExporter.exportAndShareReadinessPacket(context, state, hideExactBalances = privacyBlur)
                        .onSuccess { onResultMessage("PDF summary ready to share!") }
                        .onFailure { onResultMessage("PDF export failed: ${it.message}") }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Emerald950, contentColor = Brass400),
            ) {
                Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(5.dp))
                Text("Share PDF")
            }
        }
    }
}
