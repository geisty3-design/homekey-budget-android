package com.geist.homekey.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CompareArrows
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.TrendingDown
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import java.time.LocalDate
import java.util.Locale

// ============================================================================
// SEASON 2 · WAVE 2 (v5.5.0) — AGGRESSIVE DEBT-KILL MASTERY, PROMO-APR SHIELDS,
// PER-DIEM BURN & MICRO-PAYMENTS, ROLLOVER CASCADE, ANNUAL-FEE ROI & FEE WAIVER
// ============================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Wave2DebtKillMasterySuiteCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    val bundle = state.wave2DebtKillMastery

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // 1. Daily Per-Diem Interest Burn Ticker & Micro-Payment Impact Meter
        PerDiemInterestBurnAndMicroPayCard(
            state = state,
            viewModel = viewModel,
        )

        // 2. Debt Rollover Cascade Visualizer (Debt #1 -> Debt #2 -> PA House HYSA)
        DebtRolloverCascadeCard(
            cascade = bundle.rolloverCascadeReport,
            privacyBlur = privacyBlur,
        )

        // 3. 0%-APR Balance-Transfer vs. Keep-Current-Card Break-Even Calculator
        BalanceTransferBreakEvenCard(
            state = state,
            viewModel = viewModel,
        )

        // 4. Promo-APR & Store-Card Deferred-Interest Cliff Shield
        PromoAprCliffShieldCard(
            state = state,
            viewModel = viewModel,
        )

        // 5. Credit-Card Annual-Fee vs. Real Checkbook Rewards ROI Grader
        AnnualFeeCardRoiGraderCard(
            state = state,
            viewModel = viewModel,
        )

        // 6. Posted Interest, Bank-Fee & Late-Fee Leakage Detector + Waiver Script
        FeeAndInterestLeakageAuditorCard(
            state = state,
            viewModel = viewModel,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PerDiemInterestBurnAndMicroPayCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    val rep = state.wave2DebtKillMastery.perDiemBurnAndMicroPayReport

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Emerald800),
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (rep.hasActiveDebts) Icons.Outlined.LocalFireDepartment else Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = Brass400,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "DAILY INTEREST BURN & MICRO-PAY KILLER",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Brass400,
                    )
                }
                Surface(
                    color = Color.White.copy(alpha = 0.16f),
                    shape = CircleShape,
                ) {
                    Text(
                        text = "${MoneyFormat.maskableCents(rep.totalDailyInterestBurnDollars, privacyBlur)}/day",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Text(
                text = rep.headlineTickerSummary,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )

            if (rep.hasActiveDebts) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    DarkHeroStat("Daily Burn", MoneyFormat.maskableCents(rep.totalDailyInterestBurnDollars, privacyBlur))
                    DarkHeroStat("Monthly Burn", MoneyFormat.maskableWhole(rep.totalMonthlyInterestBurnDollars, privacyBlur))
                    DarkHeroStat("Annual Run-Rate", MoneyFormat.maskableWhole(rep.totalAnnualInterestRunRateDollars, privacyBlur))
                }

                rep.perDebtRows.forEach { d ->
                    Text(
                        text = "• ${d.accountLabel} (${String.format(Locale.US, "%.2f%%", d.aprPercent)}): " +
                            "${MoneyFormat.maskableCents(d.dailyInterestBurnDollars, privacyBlur)}/day · ${MoneyFormat.maskableWhole(d.monthlyInterestBurnDollars, privacyBlur)}/mo",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(25.0, 50.0, 100.0, 200.0).forEach { amt ->
                        val sel = kotlin.math.abs(rep.microPaymentCandidateDollars - amt) < 1.0
                        Surface(
                            color = if (sel) Brass400 else Color.White.copy(alpha = 0.14f),
                            shape = CircleShape,
                            onClick = { viewModel.setDebtMicroPayCandidateDollars(amt) },
                        ) {
                            Text(
                                text = "Micro ${MoneyFormat.wholeDollars(amt)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (sel) Color(0xFF071913) else Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                }

                Button(
                    onClick = { viewModel.logDebtMicroPaymentToday() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Brass400,
                        contentColor = Color(0xFF071913),
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Outlined.Bolt, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Log ${MoneyFormat.maskableWhole(rep.microPaymentCandidateDollars, privacyBlur)} Micro-Payment Today (Saves ${MoneyFormat.maskableCents(rep.lifetimePayoffInterestSavedByOneMicroPayDollars, privacyBlur)})",
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun DebtRolloverCascadeCard(
    cascade: com.geist.homekey.domain.DebtRolloverCascadeReport,
    privacyBlur: Boolean,
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.TrendingDown, contentDescription = null, tint = Emerald500, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Debt Rollover Cascade -> PA House HYSA",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
                Surface(
                    color = Emerald500.copy(alpha = 0.16f),
                    shape = CircleShape,
                ) {
                    Text(
                        text = cascade.finalDebtFreeMonthLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Emerald500,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            if (!cascade.hasActiveDebts) {
                Text(
                    text = "0 active debts — 100% of your monthly surplus (${MoneyFormat.maskableWhole(cascade.postDebtFreeTotalMonthlyHouseAndSavingsDollars, privacyBlur)}/mo) already flows directly into Savings & House Vault!",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Text(
                    text = "Locked Debt-Attack Budget: ${MoneyFormat.maskableWhole(cascade.lockedMonthlyDebtAttackBudgetDollars, privacyBlur)}/mo. Every freed minimum payment cascades 100% onto the next debt — and then into your PA House Vault:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                cascade.stages.forEach { stg ->
                    val isFinalWealth = stg.stageType == "HOUSE_VAULT_ROLLOVER"
                    val accent = if (isFinalWealth) Emerald500 else Brass500
                    Surface(
                        color = accent.copy(alpha = 0.10f),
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
                                    text = stg.targetTitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = accent,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = stg.projectedCompletionMonthLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = accent,
                                )
                            }
                            Text(
                                text = stg.summaryDescription,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BalanceTransferBreakEvenCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    val bt = state.wave2DebtKillMastery.balanceTransferReport

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.CompareArrows, contentDescription = null, tint = Brass500, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "0%-APR Balance-Transfer vs. Keep-Card Break-Even",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                )
            }

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Transfer Fee:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(3.0, 4.0, 5.0).forEach { fee ->
                        FilterChip(
                            selected = kotlin.math.abs(bt.configuredFeePercent - fee) < 0.2,
                            onClick = { viewModel.setBalanceTransferFeePercent(fee) },
                            label = { Text("${fee.toInt()}%", style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("0% Promo Window:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(12, 15, 18, 21).forEach { mo ->
                        FilterChip(
                            selected = bt.configuredPromoMonths == mo,
                            onClick = { viewModel.setBalanceTransferPromoMonths(mo) },
                            label = { Text("${mo}m", style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                }
            }

            if (!bt.hasActiveDebts) {
                Text(
                    text = "No active debt balances in your eligible accounts — no balance transfer needed!",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                bt.rows.forEachIndexed { idx, row ->
                    if (idx > 0) HorizontalDivider()
                    val wins = row.verdictCode == "TRANSFER_WINS"
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "${row.accountLabel} (${String.format(Locale.US, "%.2f%%", row.currentAprPercent)})",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = if (wins) {
                                    "Saves ${MoneyFormat.maskableWhole(row.netSavingsWithBalanceTransferDollars, privacyBlur)}"
                                } else {
                                    "Keep Card"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (wins) Emerald500 else Brass500,
                            )
                        }
                        Text(
                            text = "Keep Interest: ${MoneyFormat.maskableWhole(row.keepCurrentCardTotalInterestDollars, privacyBlur)} (${row.keepCurrentCardMonthsToPayoff}m) vs. " +
                                "Transfer Fee+Cost: ${MoneyFormat.maskableWhole(row.transferTotalCostFeesPlusResidualInterestDollars, privacyBlur)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = row.verdictSummary,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            Surface(
                color = AmberWarn.copy(alpha = 0.12f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "⚠ ${bt.mortgageUnderwritingGuardNote}",
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(10.dp),
                )
            }
        }
    }
}

@Composable
private fun PromoAprCliffShieldCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    val shield = state.wave2DebtKillMastery.promoCliffShieldReport
    var showAddForm by remember { mutableStateOf(false) }
    var titleInput by remember { mutableStateOf("") }
    var balInput by remember { mutableStateOf("") }
    var origInput by remember { mutableStateOf("") }
    var expInput by remember { mutableStateOf(LocalDate.now().plusMonths(9).toString()) }
    var deferredAprInput by remember { mutableStateOf("29.99") }
    var isDeferredRetro by remember { mutableStateOf(true) }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.Shield, contentDescription = null, tint = CoralWarn, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "0%-Promo & Store-Card Deferred-Interest Shield",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
                TextButton(onClick = { showAddForm = !showAddForm }) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (showAddForm) "Close" else "Track Promo")
                }
            }

            Text(
                text = "Store promos (furniture, appliances, medical, electronics) charge 25%–30% retroactive interest from Day 1 if even $1 remains at expiration. HomeKey targets $0 a full 30 days early!",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (showAddForm) {
                OutlinedTextField(
                    value = titleInput,
                    onValueChange = { titleInput = it },
                    label = { Text("Promo / Store Card Name (e.g. Best Buy 12m 0%)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = balInput,
                        onValueChange = { balInput = it },
                        label = { Text("Remaining $") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = origInput,
                        onValueChange = { origInput = it },
                        label = { Text("Original Purchase $") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = expInput,
                        onValueChange = { expInput = it },
                        label = { Text("Expires (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.weight(1.2f),
                    )
                    OutlinedTextField(
                        value = deferredAprInput,
                        onValueChange = { deferredAprInput = it },
                        label = { Text("Retro APR %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(0.8f),
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Retroactive Day-1 Deferred Interest?", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = isDeferredRetro, onCheckedChange = { isDeferredRetro = it })
                }
                Button(
                    onClick = {
                        val bal = balInput.toDoubleOrNull() ?: 0.0
                        val orig = origInput.toDoubleOrNull() ?: bal
                        val apr = deferredAprInput.toDoubleOrNull() ?: 29.99
                        if (titleInput.isNotBlank() && bal > 0.0) {
                            viewModel.addPromoAprCliffRecord(titleInput, bal, orig, expInput, apr, isDeferredRetro)
                            titleInput = ""
                            balInput = ""
                            origInput = ""
                            showAddForm = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Save Promo Cliff Shield", fontWeight = FontWeight.Bold)
                }
            }

            if (shield.rows.isEmpty()) {
                Text(
                    text = "0 active deferred-interest promos tracked. Tap 'Track Promo' above if you have any 0% store financing.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                shield.rows.forEach { r ->
                    val badgeColor = when (r.urgencyCode) {
                        "CRITICAL_30D" -> CoralWarn
                        "URGENT_90D" -> AmberWarn
                        else -> Emerald500
                    }
                    Surface(
                        color = badgeColor.copy(alpha = 0.10f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${r.record.title} · ${MoneyFormat.maskableWhole(r.record.currentBalanceDollars, privacyBlur)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                                Text(
                                    text = "Pay ${MoneyFormat.maskableWhole(r.requiredMonthlyPaymentForSafeZeroDollars, privacyBlur)}/mo -> $0 by ${r.safeZeroTargetDateIso} " +
                                        "(blocks ${MoneyFormat.maskableWhole(r.estimatedRetroactiveInterestPenaltyDollars, privacyBlur)} penalty!)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = badgeColor,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            IconButton(onClick = { viewModel.deletePromoAprCliffRecord(r.record.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnnualFeeCardRoiGraderCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    val roi = state.wave2DebtKillMastery.annualFeeRoiReport
    var showAddForm by remember { mutableStateOf(false) }
    var nameInput by remember { mutableStateOf("") }
    var feeInput by remember { mutableStateOf("95") }
    var rateInput by remember { mutableStateOf("2.0") }
    var creditsInput by remember { mutableStateOf("0") }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.CreditCard, contentDescription = null, tint = Brass500, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Annual-Fee Card vs. Real Spend ROI Grader",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
                TextButton(onClick = { showAddForm = !showAddForm }) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (showAddForm) "Close" else "Audit Card")
                }
            }

            if (showAddForm) {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text("Card Name (e.g. Travel Rewards Visa)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = feeInput,
                        onValueChange = { feeInput = it },
                        label = { Text("Annual Fee $") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = rateInput,
                        onValueChange = { rateInput = it },
                        label = { Text("Avg % Back") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = creditsInput,
                        onValueChange = { creditsInput = it },
                        label = { Text("Credits $") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                Button(
                    onClick = {
                        val fee = feeInput.toDoubleOrNull() ?: 95.0
                        val rate = rateInput.toDoubleOrNull() ?: 2.0
                        val cred = creditsInput.toDoubleOrNull() ?: 0.0
                        if (nameInput.isNotBlank()) {
                            viewModel.addAnnualFeeCardAudit(nameInput, "", fee, rate, cred)
                            nameInput = ""
                            showAddForm = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Grade Against My Real Checkbook Spend", fontWeight = FontWeight.Bold)
                }
            }

            if (roi.rows.isEmpty()) {
                Text(
                    text = "Tap 'Audit Card' to check whether any $95–$550 annual-fee card actually earns its fee back from your real verified Checkbook spend.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                roi.rows.forEach { r ->
                    val gradeColor = when (r.grade) {
                        "A+" -> Emerald500
                        "B" -> Brass500
                        "C" -> AmberWarn
                        else -> CoralWarn
                    }
                    Surface(
                        color = gradeColor.copy(alpha = 0.10f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "[${r.grade}] ${r.input.cardName} (${MoneyFormat.wholeDollars(r.input.annualFeeDollars)}/yr fee)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = gradeColor,
                                )
                                Text(
                                    text = "Verified Spend: ${MoneyFormat.maskableWhole(r.verifiedAnnualizedCardSpendDollars, privacyBlur)}/yr -> " +
                                        "Rewards+Credits ${MoneyFormat.maskableWhole(r.totalAnnualValueDollars, privacyBlur)}/yr",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = r.ficoSafeRecommendation,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                            IconButton(onClick = { viewModel.deleteAnnualFeeCardAudit(r.input.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FeeAndInterestLeakageAuditorCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    val leak = state.wave2DebtKillMastery.feeLeakageReport

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = if (leak.totalTrailing12MonthLeakageDollars > 0.0) Icons.Outlined.WarningAmber else Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = if (leak.totalTrailing12MonthLeakageDollars > 0.0) AmberWarn else Emerald500,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "12-Mo Interest, Bank-Fee & Late-Fee Leakage",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
                Surface(
                    color = (if (leak.totalTrailing12MonthLeakageDollars > 0.0) AmberWarn else Emerald500).copy(alpha = 0.16f),
                    shape = CircleShape,
                ) {
                    Text(
                        text = MoneyFormat.maskableWhole(leak.totalTrailing12MonthLeakageDollars, privacyBlur),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (leak.totalTrailing12MonthLeakageDollars > 0.0) AmberWarn else Emerald500,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                LightStatCol("Interest", MoneyFormat.maskableWhole(leak.postedInterestChargesDollars, privacyBlur), AmberWarn)
                LightStatCol("Late / NSF", MoneyFormat.maskableWhole(leak.lateAndOverdraftFeesDollars, privacyBlur), CoralWarn)
                LightStatCol("ATM / Maint", MoneyFormat.maskableWhole(leak.atmAndServiceFeesDollars, privacyBlur), Brass500)
            }

            if (leak.trailing12MonthsItems.isEmpty()) {
                Text(
                    text = "Clean Ledger ✓: $0 in posted finance charges, overdraft fees, late fees, or ATM maintenance fees detected across your trailing 12 months!",
                    style = MaterialTheme.typography.bodySmall,
                    color = Emerald500,
                    fontWeight = FontWeight.SemiBold,
                )
            } else {
                leak.trailing12MonthsItems.take(6).forEach { item ->
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "• ${item.dateIso} · ${item.title} (${item.bucketLabel})",
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = MoneyFormat.maskableCents(item.amountDollars, privacyBlur),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = CoralWarn,
                        )
                    }
                }

                if (leak.refundableWaiverCandidatesDollars > 0.0) {
                    Surface(
                        color = Emerald500.copy(alpha = 0.10f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(10.dp),
                        ) {
                            Text(
                                text = "Courtesy Refund Script (${MoneyFormat.maskableWhole(leak.refundableWaiverCandidatesDollars, privacyBlur)} eligible):",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Emerald500,
                            )
                            Text(
                                text = leak.courtesyWaiverCallScript,
                                style = MaterialTheme.typography.bodySmall,
                            )
                            FilledTonalButton(
                                onClick = {
                                    viewModel.copyTransferToPixelClipboard(
                                        label = "Courtesy Fee-Waiver Script",
                                        textToCopy = leak.courtesyWaiverCallScript,
                                    )
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(Icons.Outlined.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Copy Fee-Waiver Call / Chat Script", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DarkHeroStat(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.75f))
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = Color.White)
    }
}

@Composable
private fun LightStatCol(label: String, value: String, accent: Color) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = accent)
    }
}
