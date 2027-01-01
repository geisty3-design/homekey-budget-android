package com.geist.homekey.ui.components

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Celebration
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Handyman
import androidx.compose.material.icons.outlined.HomeWork
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.RequestQuote
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.TrendingDown
import androidx.compose.material.icons.outlined.Verified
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
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.geist.homekey.domain.ClosedHomeProfile
import com.geist.homekey.ui.HomeKeyUiState
import com.geist.homekey.ui.HomeKeyViewModel
import com.geist.homekey.ui.WorkspaceMode
import com.geist.homekey.ui.theme.AmberWarn
import com.geist.homekey.ui.theme.Brass400
import com.geist.homekey.ui.theme.Brass500
import com.geist.homekey.ui.theme.CoralWarn
import com.geist.homekey.ui.theme.Emerald500
import com.geist.homekey.ui.theme.Emerald800
import com.geist.homekey.ui.theme.Emerald950
import com.geist.homekey.ui.theme.MoneyFormat
import java.time.LocalDate
import java.util.Locale

// ============================================================================
// WAVE 7 (v5.0.0 MAJOR MILESTONE) — POST-CLOSING "HOMEOWNER MODE" UI CARDS & TABS
// ============================================================================

// 1. 1-Tap "We Got the Keys!" Homeowner Mode Switch & Closed-Home Setup Card
@Composable
fun HomeownerGraduationSwitchCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val report = state.homeownerGraduationReport
    val profile = report.effectiveProfile
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"

    var showSetupEditor by remember { mutableStateOf(false) }
    var addressInput by remember(profile.propertyAddress) { mutableStateOf(profile.propertyAddress) }
    var closeDateInput by remember(profile.closedDateIso) {
        mutableStateOf(profile.closedDateIso.ifBlank { LocalDate.now().toString() })
    }
    var priceInput by remember(profile.closedPurchasePriceDollars) {
        mutableStateOf(String.format(Locale.US, "%.0f", profile.closedPurchasePriceDollars))
    }
    var valueInput by remember(profile.estimatedCurrentValueDollars) {
        mutableStateOf(String.format(Locale.US, "%.0f", profile.estimatedCurrentValueDollars))
    }
    var loanInput by remember(profile.initialLoanPrincipalDollars) {
        mutableStateOf(String.format(Locale.US, "%.0f", profile.initialLoanPrincipalDollars))
    }
    var rateInput by remember(profile.closedInterestRatePercent) {
        mutableStateOf(String.format(Locale.US, "%.3f", profile.closedInterestRatePercent))
    }
    var termInput by remember(profile.loanTermYears) {
        mutableStateOf(profile.loanTermYears.toString())
    }
    var taxInput by remember(profile.closedAnnualPropertyTaxDollars) {
        mutableStateOf(String.format(Locale.US, "%.0f", profile.closedAnnualPropertyTaxDollars))
    }
    var insInput by remember(profile.closedAnnualHomeInsuranceDollars) {
        mutableStateOf(String.format(Locale.US, "%.0f", profile.closedAnnualHomeInsuranceDollars))
    }
    var hoaInput by remember(profile.closedMonthlyHoaDollars) {
        mutableStateOf(String.format(Locale.US, "%.0f", profile.closedMonthlyHoaDollars))
    }
    var escrowInput by remember(profile.monthlyEscrowCollectedDollars) {
        mutableStateOf(String.format(Locale.US, "%.2f", profile.monthlyEscrowCollectedDollars))
    }

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (report.isHomeownerModeActive) {
                Emerald800
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(18.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = if (report.isHomeownerModeActive) Icons.Outlined.Celebration else Icons.Outlined.Key,
                        contentDescription = null,
                        tint = if (report.isHomeownerModeActive) Brass400 else Emerald500,
                        modifier = Modifier.size(24.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (report.isHomeownerModeActive) {
                                "Homeowner Command Center"
                            } else {
                                "1-Tap \"We Got the Keys!\" Switch"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (report.isHomeownerModeActive) Color.White else MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (report.isHomeownerModeActive) {
                                "${profile.propertyAddress.ifBlank { "My PA Home" }} · ${MoneyFormat.maskableWhole(report.totalMonthlyHousingPaymentDollars, privacyBlur)}/mo PITI"
                            } else {
                                "Graduate cleanly post-closing — keeps 100% of your Diamond checkbook, rules & envelopes"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (report.isHomeownerModeActive) {
                                Color.White.copy(alpha = 0.85f)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (!report.isHomeownerModeActive) {
                    Button(
                        onClick = { viewModel.setHomeownerModeGraduated(active = true, switchWorkspaceNow = true) },
                        colors = ButtonDefaults.buttonColors(containerColor = Brass500, contentColor = Emerald950),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Outlined.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("We Got the Keys! Activate", fontWeight = FontWeight.ExtraBold)
                    }
                } else {
                    if (state.activeWorkspaceMode != WorkspaceMode.HOMEOWNER) {
                        Button(
                            onClick = { viewModel.setWorkspaceMode(WorkspaceMode.HOMEOWNER) },
                            colors = ButtonDefaults.buttonColors(containerColor = Brass500, contentColor = Emerald950),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Open Homeowner Hub", fontWeight = FontWeight.ExtraBold)
                        }
                    } else {
                        FilledTonalButton(
                            onClick = { viewModel.setHomeownerModeGraduated(active = false, switchWorkspaceNow = true) },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Return to Homebuyer Stages", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                OutlinedButton(
                    onClick = { showSetupEditor = !showSetupEditor },
                ) {
                    Text(if (showSetupEditor) "Close Setup" else "Closed Loan Terms")
                }
            }

            if (showSetupEditor) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(14.dp),
                    ) {
                        Text(
                            text = "Actual Closed PA Home & Mortgage Terms",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        OutlinedTextField(
                            value = addressInput,
                            onValueChange = { addressInput = it },
                            label = { Text("Closed Property Address") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = closeDateInput,
                                onValueChange = { closeDateInput = it },
                                label = { Text("Closing Date (YYYY-MM-DD)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = rateInput,
                                onValueChange = { rateInput = it },
                                label = { Text("Closed Rate %") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = priceInput,
                                onValueChange = { priceInput = it },
                                label = { Text("Closed Price ($)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = loanInput,
                                onValueChange = { loanInput = it },
                                label = { Text("Initial Loan ($)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = valueInput,
                                onValueChange = { valueInput = it },
                                label = { Text("Est. Value ($)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = termInput,
                                onValueChange = { termInput = it },
                                label = { Text("Term (Yrs)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = taxInput,
                                onValueChange = { taxInput = it },
                                label = { Text("PA Taxes ($/yr)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = insInput,
                                onValueChange = { insInput = it },
                                label = { Text("HO-3 Ins ($/yr)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = escrowInput,
                                onValueChange = { escrowInput = it },
                                label = { Text("Servicer Escrow ($/mo)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = hoaInput,
                                onValueChange = { hoaInput = it },
                                label = { Text("HOA ($/mo)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Button(
                            onClick = {
                                val price = priceInput.toDoubleOrNull() ?: profile.closedPurchasePriceDollars
                                viewModel.saveClosedHomeProfile(
                                    ClosedHomeProfile(
                                        propertyAddress = addressInput.trim(),
                                        closedDateIso = closeDateInput.trim(),
                                        closedPurchasePriceDollars = price,
                                        estimatedCurrentValueDollars = valueInput.toDoubleOrNull() ?: price,
                                        initialLoanPrincipalDollars = loanInput.toDoubleOrNull() ?: profile.initialLoanPrincipalDollars,
                                        closedInterestRatePercent = rateInput.toDoubleOrNull() ?: profile.closedInterestRatePercent,
                                        loanTermYears = (termInput.toIntOrNull() ?: 30).coerceIn(10, 40),
                                        closedAnnualPropertyTaxDollars = taxInput.toDoubleOrNull() ?: profile.closedAnnualPropertyTaxDollars,
                                        closedAnnualHomeInsuranceDollars = insInput.toDoubleOrNull() ?: profile.closedAnnualHomeInsuranceDollars,
                                        closedMonthlyHoaDollars = hoaInput.toDoubleOrNull() ?: 0.0,
                                        closedPmiAnnualRatePercent = profile.closedPmiAnnualRatePercent,
                                        monthlyEscrowCollectedDollars = escrowInput.toDoubleOrNull() ?: 0.0,
                                        purchaseClosingBasisCostsDollars = price * 0.015,
                                    )
                                )
                                showSetupEditor = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = Color.White),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Save Closed Home & Loan Profile", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

// 2. Live Mortgage Principal, Extra-Payment Ledger & Real PMI Drop Countdown Card
@Composable
fun LiveMortgageEquityAndPmiCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val report = state.liveMortgageEquityReport
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"

    var extraAmountInput by remember { mutableStateOf("") }
    var extraDateInput by remember { mutableStateOf(LocalDate.now().toString()) }
    var extraNoteInput by remember { mutableStateOf("") }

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
                Icon(Icons.Outlined.AccountBalance, contentDescription = null, tint = Emerald500, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Live Principal, Equity & PMI Drop Countdown",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = report.statusHeadline,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            LinearProgressIndicator(
                progress = { (report.currentHomeEquityPercent.toFloat() / 100f).coerceIn(0.02f, 1f) },
                color = Emerald500,
                trackColor = Emerald500.copy(alpha = 0.16f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                HomeownerStatBox(
                    label = "Remaining Loan",
                    value = MoneyFormat.maskableWhole(report.currentRemainingPrincipalDollars, privacyBlur),
                    sub = String.format(Locale.US, "%.1f%% LTV", report.currentLtvPercent),
                    modifier = Modifier.weight(1f),
                )
                HomeownerStatBox(
                    label = "Home Equity",
                    value = MoneyFormat.maskableWhole(report.currentHomeEquityDollars, privacyBlur),
                    sub = String.format(Locale.US, "%.1f%% Owned", report.currentHomeEquityPercent),
                    modifier = Modifier.weight(1f),
                )
            }

            if (report.hasActivePmi) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = AmberWarn.copy(alpha = 0.13f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(12.dp),
                    ) {
                        Text(
                            text = "Real PMI Cancellation Countdown (${MoneyFormat.maskableWhole(report.monthlyPmiDollars, privacyBlur)}/mo)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = AmberWarn,
                        )
                        Text(
                            text = "• 80% LTV Borrower Request Date: ${report.projected80LtvCancelDateIso} (${report.monthsUntil80LtvRequestCancel} mo)\n" +
                                "• 78% LTV Automatic HPA Drop: ${report.projected78LtvAutoCancelDateIso} (${report.monthsUntil78LtvAutoCancel} mo)",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Emerald500.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(12.dp),
                    ) {
                        Icon(Icons.Outlined.Verified, contentDescription = null, tint = Emerald500, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Zero PMI Active · ${report.remainingMonthsToFullPayoff} months remaining (${report.detectedCheckbookMortgagePaymentsCount} synced mortgage payment(s))",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            if (report.lifetimeInterestSavedByExtraPrincipalDollars > 1.0) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Brass500.copy(alpha = 0.15f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Extra Principal Impact: ${MoneyFormat.maskableWhole(report.cumulativeExtraPrincipalPaidDollars, privacyBlur)} curtailed -> saves ${MoneyFormat.maskableWhole(report.lifetimeInterestSavedByExtraPrincipalDollars, privacyBlur)} interest & shaves ${report.monthsShavedByExtraPrincipal} mo!",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            HorizontalDivider()
            Text(
                text = "Log Extra Principal Curtailment",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = extraAmountInput,
                    onValueChange = { extraAmountInput = it },
                    label = { Text("Extra Principal ($)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = extraDateInput,
                    onValueChange = { extraDateInput = it },
                    label = { Text("Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = extraNoteInput,
                    onValueChange = { extraNoteInput = it },
                    label = { Text("Note (e.g. Tax Refund / Bonus)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = {
                        val amt = extraAmountInput.toDoubleOrNull() ?: 0.0
                        if (amt > 0.0) {
                            viewModel.addExtraPrincipalPayment(amt, extraDateInput, extraNoteInput)
                            extraAmountInput = ""
                            extraNoteInput = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = Color.White),
                ) {
                    Text("Log", fontWeight = FontWeight.Bold)
                }
            }

            report.extraPaymentsLedger.takeLast(5).reversed().forEach { item ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "${item.dateIso} · +${MoneyFormat.maskableCents(item.amountDollars, privacyBlur)} ${if (item.note.isNotBlank()) "(${item.note})" else ""}",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = { viewModel.deleteExtraPrincipalPayment(item.id) },
                        modifier = Modifier.size(28.dp),
                    ) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Delete", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

// 3. Annual Escrow Shortage / Surplus Early-Warning Tracker Card
@Composable
fun EscrowShortageSurplusCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val report = state.escrowShortageReport
    val profile = state.homeownerGraduationReport.effectiveProfile
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"

    var taxInput by remember(report.actualAnnualPropertyTaxDollars) {
        mutableStateOf(String.format(Locale.US, "%.0f", report.actualAnnualPropertyTaxDollars))
    }
    var insInput by remember(report.actualAnnualInsuranceDollars) {
        mutableStateOf(String.format(Locale.US, "%.0f", report.actualAnnualInsuranceDollars))
    }
    var escrowInput by remember(report.currentMonthlyEscrowCollectedDollars) {
        mutableStateOf(String.format(Locale.US, "%.2f", report.currentMonthlyEscrowCollectedDollars))
    }

    val badgeColor = when (report.verdictCode) {
        "SHORTAGE_WARNING" -> CoralWarn
        "SURPLUS_REFUND" -> Emerald500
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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.Shield, contentDescription = null, tint = badgeColor, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Annual Escrow Shortage / Surplus Radar",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = badgeColor.copy(alpha = 0.16f),
                ) {
                    Text(
                        text = report.verdictLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Text(
                text = report.statusHeadline,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                HomeownerStatBox(
                    label = "Annual Bills",
                    value = MoneyFormat.maskableWhole(report.totalAnnualEscrowDisbursementDollars, privacyBlur),
                    sub = "Base ${MoneyFormat.maskableCents(report.requiredBaseMonthlyEscrowDollars, privacyBlur)}/mo",
                    modifier = Modifier.weight(1f),
                )
                HomeownerStatBox(
                    label = "Next-Yr Escrow",
                    value = "${MoneyFormat.maskableCents(report.projectedNextYearMonthlyEscrowDollars, privacyBlur)}/mo",
                    sub = String.format(
                        Locale.US,
                        "%s%s/mo delta",
                        if (report.nextYearMonthlyPitiDeltaDollars >= 0) "+" else "",
                        MoneyFormat.exactCents(report.nextYearMonthlyPitiDeltaDollars),
                    ),
                    modifier = Modifier.weight(1f),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = taxInput,
                    onValueChange = { taxInput = it },
                    label = { Text("Actual PA Tax ($/yr)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = insInput,
                    onValueChange = { insInput = it },
                    label = { Text("HO-3 Renewal ($/yr)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = escrowInput,
                    onValueChange = { escrowInput = it },
                    label = { Text("Current Monthly Escrow ($)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = {
                        viewModel.saveClosedHomeProfile(
                            profile.copy(
                                closedAnnualPropertyTaxDollars = taxInput.toDoubleOrNull() ?: profile.closedAnnualPropertyTaxDollars,
                                closedAnnualHomeInsuranceDollars = insInput.toDoubleOrNull() ?: profile.closedAnnualHomeInsuranceDollars,
                                monthlyEscrowCollectedDollars = escrowInput.toDoubleOrNull() ?: profile.monthlyEscrowCollectedDollars,
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = Color.White),
                ) {
                    Text("Check", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// 4. Home Systems Lifespan & 1% Maintenance CapEx Vault Card
@Composable
fun HomeSystemsCapExVaultCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val report = state.homeSystemsCapExReport
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    var editingSystemKey by remember { mutableStateOf<String?>(null) }
    var yearInput by remember { mutableStateOf("") }
    var costInput by remember { mutableStateOf("") }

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
                Icon(Icons.Outlined.Build, contentDescription = null, tint = Emerald500, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Home Systems Lifespan & 1% CapEx Vault",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = report.statusHeadline,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                HomeownerStatBox(
                    label = "1% CapEx Rule",
                    value = "${MoneyFormat.maskableWhole(report.recommendedOnePercentMonthlyCapExDollars, privacyBlur)}/mo",
                    sub = "${MoneyFormat.maskableWhole(report.recommendedOnePercentAnnualCapExDollars, privacyBlur)}/yr target",
                    modifier = Modifier.weight(1f),
                )
                HomeownerStatBox(
                    label = "Diamond Reserve",
                    value = MoneyFormat.maskableWhole(report.availableMaintenanceReserveCashDollars, privacyBlur),
                    sub = "${report.reserveCoveragePercentOfAnnualTarget}% of 1-yr CapEx",
                    modifier = Modifier.weight(1f),
                )
            }

            report.systems.forEach { sys ->
                val tone = when (sys.healthCode) {
                    "DUE_NOW" -> CoralWarn
                    "WATCH_3YR" -> AmberWarn
                    "HEALTHY" -> Emerald500
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(sys.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    text = buildString {
                                        append("${sys.expectedLifespanYears}-yr avg life · Est. ${MoneyFormat.wholeDollars(sys.replacementCostDollars)}")
                                        if (sys.installYear != null) {
                                            append(" · Installed ${sys.installYear} (${MoneyFormat.wholeDollars(sys.recommendedMonthlySinkingDollars)}/mo)")
                                        }
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            FilledTonalButton(
                                onClick = {
                                    if (editingSystemKey == sys.systemKey) {
                                        editingSystemKey = null
                                    } else {
                                        editingSystemKey = sys.systemKey
                                        yearInput = sys.installYear?.toString().orEmpty()
                                        costInput = String.format(Locale.US, "%.0f", sys.replacementCostDollars)
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            ) {
                                Text(sys.healthBadge, color = tone, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                            }
                        }

                        if (editingSystemKey == sys.systemKey) {
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = yearInput,
                                    onValueChange = { yearInput = it },
                                    label = { Text("Install Year") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedTextField(
                                    value = costInput,
                                    onValueChange = { costInput = it },
                                    label = { Text("Est. Cost ($)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                )
                                Button(
                                    onClick = {
                                        viewModel.saveHomeSystemLifecycle(
                                            systemKey = sys.systemKey,
                                            installYear = yearInput.toIntOrNull() ?: 0,
                                            replacementCostDollars = costInput.toDoubleOrNull() ?: sys.replacementCostDollars,
                                        )
                                        editingSystemKey = null
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = Color.White),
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

// 5. Capital-Improvement Cost-Basis & Warranty Receipt Vault Card (IRS Sec 121)
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CapitalImprovementAndWarrantyVaultCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val report = state.capitalImprovementsReport
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"

    var titleInput by remember { mutableStateOf("") }
    var costInput by remember { mutableStateOf("") }
    var categoryKey by remember { mutableStateOf("ROOF_EXTERIOR") }
    var completedDateInput by remember { mutableStateOf(LocalDate.now().toString()) }
    var warrantyDateInput by remember { mutableStateOf("") }
    var contractorInput by remember { mutableStateOf("") }
    var receiptNoteInput by remember { mutableStateOf("") }

    val categories = listOf(
        "ROOF_EXTERIOR" to "Roof/Exterior",
        "HVAC_MECHANICAL" to "HVAC/Plumb",
        "KITCHEN_BATH" to "Kitchen/Bath",
        "ADDITION_DECK" to "Deck/Addition",
        "ENERGY_SOLAR" to "Energy/Windows",
    )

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
                Icon(Icons.Outlined.Handyman, contentDescription = null, tint = Emerald500, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "IRS Sec. 121 Cost-Basis & Warranty Vault",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = report.statusHeadline,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                HomeownerStatBox(
                    label = "Adjusted Basis",
                    value = MoneyFormat.maskableWhole(report.adjustedIrsCostBasisDollars, privacyBlur),
                    sub = "+${MoneyFormat.maskableWhole(report.qualifiedImprovementsTotalDollars, privacyBlur)} upgrades",
                    modifier = Modifier.weight(1f),
                )
                HomeownerStatBox(
                    label = "Tax-Free Ceiling",
                    value = MoneyFormat.maskableWhole(report.taxFreeSalePriceCeilingDollars, privacyBlur),
                    sub = "${report.activeWarrantiesCount} active warranties",
                    modifier = Modifier.weight(1f),
                )
            }

            HorizontalDivider()
            Text(
                text = "Add Capital Improvement & Warranty Receipt",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
            )

            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                categories.forEach { (key, label) ->
                    FilterChip(
                        selected = categoryKey == key,
                        onClick = { categoryKey = key },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = titleInput,
                    onValueChange = { titleInput = it },
                    label = { Text("Upgrade (e.g. New Heat Pump)") },
                    singleLine = true,
                    modifier = Modifier.weight(1.3f),
                )
                OutlinedTextField(
                    value = costInput,
                    onValueChange = { costInput = it },
                    label = { Text("Cost ($)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(0.9f),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = completedDateInput,
                    onValueChange = { completedDateInput = it },
                    label = { Text("Installed (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = warrantyDateInput,
                    onValueChange = { warrantyDateInput = it },
                    label = { Text("Warranty Ends (Opt)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = contractorInput,
                    onValueChange = { contractorInput = it },
                    label = { Text("Contractor / Brand") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = receiptNoteInput,
                    onValueChange = { receiptNoteInput = it },
                    label = { Text("Invoice # / Note") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }

            Button(
                onClick = {
                    val cost = costInput.toDoubleOrNull() ?: 0.0
                    if (titleInput.isNotBlank() && cost > 0.0) {
                        viewModel.addCapitalImprovementRecord(
                            title = titleInput,
                            category = categoryKey,
                            completedDateIso = completedDateInput,
                            costDollars = cost,
                            contractorOrBrand = contractorInput,
                            warrantyExpiresDateIso = warrantyDateInput,
                            receiptUriOrNote = receiptNoteInput,
                        )
                        titleInput = ""
                        costInput = ""
                        warrantyDateInput = ""
                        contractorInput = ""
                        receiptNoteInput = ""
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Log Capital Improvement to IRS Basis Vault", fontWeight = FontWeight.Bold)
            }

            report.records.forEach { rec ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${rec.title} · ${MoneyFormat.maskableWhole(rec.costDollars, privacyBlur)}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = buildString {
                                    append(rec.completedDateIso.ifBlank { "Recorded" })
                                    if (rec.contractorOrBrand.isNotBlank()) append(" · ${rec.contractorOrBrand}")
                                    if (rec.warrantyExpiresDateIso.isNotBlank()) append(" · Warranty -> ${rec.warrantyExpiresDateIso}")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(
                            onClick = { viewModel.deleteCapitalImprovementRecord(rec.id) },
                            modifier = Modifier.size(30.dp),
                        ) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Delete", modifier = Modifier.size(17.dp))
                        }
                    }
                }
            }
        }
    }
}

// 6. Homeowner Itemized Tax-Shield Tracker Card (Form 1098 + SALT vs. Standard Deduction)
@Composable
fun HomeownerItemizedTaxShieldCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val report = state.homeownerTaxShieldReport
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"

    var filingStatus by remember(report.filingStatus) { mutableStateOf(report.filingStatus) }
    var bracketInput by remember(report.marginalFederalBracketPercent) {
        mutableStateOf(String.format(Locale.US, "%.0f", report.marginalFederalBracketPercent))
    }
    var charityInput by remember(report.charitableDeductionsDollars) {
        mutableStateOf(String.format(Locale.US, "%.0f", report.charitableDeductionsDollars))
    }
    var saltCapInput by remember(report.appliedSaltCapDollars) {
        mutableStateOf(String.format(Locale.US, "%.0f", report.appliedSaltCapDollars))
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
                Icon(Icons.Outlined.RequestQuote, contentDescription = null, tint = Emerald500, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Form 1098 Interest + PA SALT Tax-Shield Tracker",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = report.statusHeadline,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                HomeownerStatBox(
                    label = "Itemized Total",
                    value = MoneyFormat.maskableWhole(report.totalItemizedDeductionsDollars, privacyBlur),
                    sub = "1098 ${MoneyFormat.maskableWhole(report.deductibleForm1098InterestDollars, privacyBlur)} + SALT ${MoneyFormat.maskableWhole(report.deductibleSaltDollars, privacyBlur)}",
                    modifier = Modifier.weight(1f),
                )
                HomeownerStatBox(
                    label = "Real Tax Saved",
                    value = "${MoneyFormat.maskableWhole(report.annualFederalTaxSavedByHomeownershipDollars, privacyBlur)}/yr",
                    sub = "${MoneyFormat.maskableWhole(report.monthlyEffectivePitiTaxShieldDollars, privacyBlur)}/mo vs. ${MoneyFormat.wholeDollars(report.standardDeductionDollars)} Std",
                    modifier = Modifier.weight(1f),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = filingStatus == "SINGLE",
                    onClick = {
                        filingStatus = "SINGLE"
                        viewModel.updateHomeownerTaxShieldSettings(
                            filingStatus = "SINGLE",
                            marginalBracketPct = bracketInput.toDoubleOrNull() ?: report.marginalFederalBracketPercent,
                            charitableAnnualDollars = charityInput.toDoubleOrNull() ?: report.charitableDeductionsDollars,
                            saltCapDollars = saltCapInput.toDoubleOrNull() ?: report.appliedSaltCapDollars,
                        )
                    },
                    label = { Text("Single ($15k Std)") },
                )
                FilterChip(
                    selected = filingStatus == "MARRIED_JOINT",
                    onClick = {
                        filingStatus = "MARRIED_JOINT"
                        viewModel.updateHomeownerTaxShieldSettings(
                            filingStatus = "MARRIED_JOINT",
                            marginalBracketPct = bracketInput.toDoubleOrNull() ?: report.marginalFederalBracketPercent,
                            charitableAnnualDollars = charityInput.toDoubleOrNull() ?: report.charitableDeductionsDollars,
                            saltCapDollars = saltCapInput.toDoubleOrNull() ?: report.appliedSaltCapDollars,
                        )
                    },
                    label = { Text("Married Joint ($30k Std)") },
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = bracketInput,
                    onValueChange = { bracketInput = it },
                    label = { Text("Fed Bracket %") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = charityInput,
                    onValueChange = { charityInput = it },
                    label = { Text("Charity ($/yr)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = saltCapInput,
                    onValueChange = { saltCapInput = it },
                    label = { Text("SALT Cap ($)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }

            FilledTonalButton(
                onClick = {
                    viewModel.updateHomeownerTaxShieldSettings(
                        filingStatus = filingStatus,
                        marginalBracketPct = bracketInput.toDoubleOrNull() ?: 22.0,
                        charitableAnnualDollars = charityInput.toDoubleOrNull() ?: 0.0,
                        saltCapDollars = saltCapInput.toDoubleOrNull() ?: 10_000.0,
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Recalculate Form 1098 & PA SALT Tax Shield", fontWeight = FontWeight.Bold)
            }
        }
    }
}

// 7. Closed-Loan Refinance Autopilot Watch Card
@Composable
fun ClosedLoanRefiAutopilotCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val report = state.closedLoanRefiAutopilotReport
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"

    var targetRateInput by remember(report.watchedMarketRatePercent) {
        mutableStateOf(String.format(Locale.US, "%.2f", report.watchedMarketRatePercent))
    }
    var closingCostInput by remember(report.estimatedRefiClosingCostsDollars) {
        mutableStateOf(String.format(Locale.US, "%.0f", report.estimatedRefiClosingCostsDollars))
    }
    var minNet24Input by remember(report.targetMin24MoNetSavingsDollars) {
        mutableStateOf(String.format(Locale.US, "%.0f", report.targetMin24MoNetSavingsDollars))
    }

    val tone = when (report.verdictCode) {
        "REFI_GREEN_LIGHT" -> Emerald500
        "WATCHING_CLOSE" -> AmberWarn
        else -> MaterialTheme.colorScheme.onSurfaceVariant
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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.TrendingDown, contentDescription = null, tint = tone, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Closed-Loan Refinance Autopilot Watch",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Text(
                            text = "${report.rateSourceLabel}: ${String.format(Locale.US, "%.2f%%", report.watchedMarketRatePercent)} vs. Closed ${String.format(Locale.US, "%.2f%%", report.closedInterestRatePercent)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                FilledTonalButton(
                    onClick = { viewModel.fetchLiveMortgageRates(applyImmediately = false, silent = false) },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text("Refresh Live", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
            }

            Text(
                text = report.statusHeadline,
                style = MaterialTheme.typography.bodySmall,
                color = if (report.triggersAutopilotAlert) Emerald500 else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (report.triggersAutopilotAlert) FontWeight.Bold else FontWeight.Normal,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                HomeownerStatBox(
                    label = "Monthly Drop",
                    value = "${MoneyFormat.maskableWhole(report.monthlyPaymentSavingsDollars, privacyBlur)}/mo",
                    sub = if (report.breakEvenMonths < 240) "${report.breakEvenMonths}-mo break-even" else "No drop yet",
                    modifier = Modifier.weight(1f),
                )
                HomeownerStatBox(
                    label = "24-Mo Net Gain",
                    value = MoneyFormat.maskableWhole(report.net24MonthSavingsDollars, privacyBlur),
                    sub = "5-yr net ${MoneyFormat.maskableWhole(report.net60MonthSavingsDollars, privacyBlur)}",
                    modifier = Modifier.weight(1f),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = targetRateInput,
                    onValueChange = { targetRateInput = it },
                    label = { Text("Test Rate %") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = closingCostInput,
                    onValueChange = { closingCostInput = it },
                    label = { Text("Refi Fees ($)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = minNet24Input,
                    onValueChange = { minNet24Input = it },
                    label = { Text("24m Trigger ($)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }

            FilledTonalButton(
                onClick = {
                    viewModel.updateRefiAutopilotSettings(
                        watchedRatePct = targetRateInput.toDoubleOrNull() ?: report.watchedMarketRatePercent,
                        closingCostsDollars = closingCostInput.toDoubleOrNull() ?: report.estimatedRefiClosingCostsDollars,
                        min24MoNetSavingsDollars = minNet24Input.toDoubleOrNull() ?: report.targetMin24MoNetSavingsDollars,
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Save Refinance Autopilot Thresholds", fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ============================================================================
// DEDICATED ZERO-CLUTTER HOMEOWNER MODE STAGE SCREENS (2 Focused Cards Max/Tab)
// ============================================================================

@Composable
fun HomeownerEquityStageScreen(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item { HomeownerGraduationSwitchCard(state = state, viewModel = viewModel) }
        item { LiveMortgageEquityAndPmiCard(state = state, viewModel = viewModel) }
        item { ClosedLoanRefiAutopilotCard(state = state, viewModel = viewModel) }
        item { Spacer(Modifier.height(84.dp)) }
    }
}

@Composable
fun HomeownerEscrowTaxStageScreen(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item { EscrowShortageSurplusCard(state = state, viewModel = viewModel) }
        item { HomeownerItemizedTaxShieldCard(state = state, viewModel = viewModel) }
        item {
            FilledTonalButton(
                onClick = { viewModel.openBuyerTool("PA_ANNUAL_TAX_APPEAL_V62") },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Outlined.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Open Annual PA County CLR Tax-Appeal Checkup", fontWeight = FontWeight.Bold)
            }
        }
        item { Spacer(Modifier.height(84.dp)) }
    }
}

@Composable
fun HomeownerCapExVaultStageScreen(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item { HomeSystemsCapExVaultCard(state = state, viewModel = viewModel) }
        item { CapitalImprovementAndWarrantyVaultCard(state = state, viewModel = viewModel) }
        item {
            FilledTonalButton(
                onClick = { viewModel.openBuyerTool("PA_HOMEOWNER_OPS_SUITE_V62") },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Outlined.Handyman, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("PA 4-Season Checklist, 25C Energy, HICPA Bids & HO-3 Vault", fontWeight = FontWeight.Bold)
            }
        }
        item { Spacer(Modifier.height(84.dp)) }
    }
}

@Composable
private fun HomeownerStatBox(
    label: String,
    value: String,
    sub: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.labelSmall,
                color = Emerald500,
                maxLines = 1,
            )
        }
    }
}
