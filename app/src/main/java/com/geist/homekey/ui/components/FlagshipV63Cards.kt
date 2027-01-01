package com.geist.homekey.ui.components

import android.content.Intent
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
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FolderSpecial
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.RequestQuote
import androidx.compose.material.icons.outlined.Shield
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
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.geist.homekey.ui.HomeKeyUiState
import com.geist.homekey.ui.HomeKeyViewModel
import com.geist.homekey.ui.theme.AmberWarn
import com.geist.homekey.ui.theme.Brass500
import com.geist.homekey.ui.theme.CoralWarn
import com.geist.homekey.ui.theme.Emerald500
import com.geist.homekey.ui.theme.MoneyFormat
import java.io.File
import java.util.Locale

// ============================================================================
// CHAPTER 2 · WAVE 8 (v6.3.0) UI SUITE & SINGLE-TOOL CARDS
// YEAR-ROUND PA / FEDERAL TAX & PAYCHECK WITHHOLDING PRECISION
// ============================================================================

@Composable
fun Wave8PaTaxPrecisionSuiteCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        MidYearW4AndPaEitAuditorCard(state = state, viewModel = viewModel)
        HsaMedicalExpenseVaultCard(state = state, viewModel = viewModel)
        CharitableDonationScheduleACard(state = state, viewModel = viewModel)
        SideIncome1099SafeHarborCard(state = state, viewModel = viewModel)
        AnnualCpaTaxBundleZipExporterCard(state = state, viewModel = viewModel)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MidYearW4AndPaEitAuditorCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    val bundle = state.wave8PaTaxPrecision
    val cfg = bundle.config
    val w4 = bundle.w4WithholdingReport
    val pa = bundle.paStateAndLocalEitReport

    var grossInput by remember(cfg.grossAnnualW2WagesDollars) { mutableStateOf(cfg.grossAnnualW2WagesDollars.toInt().toString()) }
    var fedCheckInput by remember(cfg.perPaycheckFedWithheldDollars) { mutableStateOf(cfg.perPaycheckFedWithheldDollars.toInt().toString()) }
    var resEitInput by remember(cfg.residentTownshipLocalEitPercent) { mutableStateOf(String.format(Locale.US, "%.2f", cfg.residentTownshipLocalEitPercent)) }
    var empEitInput by remember(cfg.employerWithheldLocalEitPercent) { mutableStateOf(String.format(Locale.US, "%.2f", cfg.employerWithheldLocalEitPercent)) }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(color = Emerald500.copy(alpha = 0.16f), shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Outlined.RequestQuote, contentDescription = null, tint = Emerald500, modifier = Modifier.padding(8.dp).size(20.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Federal W-4, PA 3.07% & Act 32 Local EIT Auditor", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    Text(w4.statusHeadline, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("SINGLE" to "Single", "MARRIED_JOINT" to "Married Joint").forEach { (k, label) ->
                    FilterChip(
                        selected = cfg.filingStatus == k,
                        onClick = { viewModel.updatePaTaxWithholdingConfig(cfg.copy(filingStatus = k)) },
                        label = { Text(label) },
                    )
                }
                listOf(26 to "Bi-Weekly (26)", 24 to "Semi-Mo (24)", 12 to "Monthly (12)").forEach { (cnt, label) ->
                    FilterChip(
                        selected = cfg.paychecksPerYear == cnt,
                        onClick = { viewModel.updatePaTaxWithholdingConfig(cfg.copy(paychecksPerYear = cnt)) },
                        label = { Text(label) },
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = grossInput,
                    onValueChange = { grossInput = it },
                    label = { Text("W-2 Gross $/yr") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = fedCheckInput,
                    onValueChange = { fedCheckInput = it },
                    label = { Text("Fed Withheld/Chk $") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = resEitInput,
                    onValueChange = { resEitInput = it },
                    label = { Text("Home Twp EIT %") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = empEitInput,
                    onValueChange = { empEitInput = it },
                    label = { Text("Work Withheld EIT %") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }

            FilledTonalButton(
                onClick = {
                    val g = grossInput.toDoubleOrNull() ?: cfg.grossAnnualW2WagesDollars
                    viewModel.updatePaTaxWithholdingConfig(
                        cfg.copy(
                            grossAnnualW2WagesDollars = g,
                            perPaycheckFedWithheldDollars = fedCheckInput.toDoubleOrNull() ?: cfg.perPaycheckFedWithheldDollars,
                            perPaycheckPaStateWithheldDollars = (g * 0.0307) / cfg.paychecksPerYear,
                            residentTownshipLocalEitPercent = resEitInput.toDoubleOrNull() ?: cfg.residentTownshipLocalEitPercent,
                            employerWithheldLocalEitPercent = empEitInput.toDoubleOrNull() ?: cfg.employerWithheldLocalEitPercent,
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Audit W-4 & PA Berkheimer/Keystone Local EIT", fontWeight = FontWeight.Bold)
            }

            val paTint = if (pa.hasLocalEitMismatchWarning) CoralWarn else Emerald500
            Surface(color = paTint.copy(alpha = 0.12f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = "Fed Tax: ${MoneyFormat.maskableWhole(w4.projectedAnnualFederalTaxDollars, privacyBlur)} vs. Withheld ${MoneyFormat.maskableWhole(w4.projectedAnnualFederalWithheldDollars, privacyBlur)} (${w4.marginalFederalBracketPercent.toInt()}% bracket)",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = pa.statusHeadline,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = paTint,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HsaMedicalExpenseVaultCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    val rep = state.wave8PaTaxPrecision.hsaMedicalVaultReport

    var providerInput by remember { mutableStateOf("") }
    var amountInput by remember { mutableStateOf("") }
    var categoryKey by remember { mutableStateOf("MEDICAL") }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(color = Emerald500.copy(alpha = 0.16f), shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Outlined.Shield, contentDescription = null, tint = Emerald500, modifier = Modifier.padding(8.dp).size(20.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("HSA / FSA Eligible Medical & Deductible Vault", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    Text(rep.statusHeadline, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("MEDICAL", "PHARMACY", "DENTAL", "VISION").forEach { cat ->
                    FilterChip(selected = categoryKey == cat, onClick = { categoryKey = cat }, label = { Text(cat) })
                }
            }

            rep.records.take(6).forEach { rec ->
                Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${rec.providerName} · ${rec.category}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            Text("${rec.dateIso} · ${if (rec.sourceLabel == "CHECKBOOK_AUTO") "Auto-Spotted in Checkbook" else "HSA Shoebox Receipt"}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(MoneyFormat.maskableWhole(rec.amountDollars, privacyBlur), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.ExtraBold, color = Emerald500)
                        if (rec.sourceLabel == "MANUAL") {
                            IconButton(onClick = { viewModel.deleteHsaMedicalVaultRecord(rec.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = providerInput,
                    onValueChange = { providerInput = it },
                    label = { Text("Provider / Rx") },
                    singleLine = true,
                    modifier = Modifier.weight(1.3f),
                )
                OutlinedTextField(
                    value = amountInput,
                    onValueChange = { amountInput = it },
                    label = { Text("Amount $") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(0.8f),
                )
                FilledTonalButton(
                    onClick = {
                        val amt = amountInput.toDoubleOrNull() ?: return@FilledTonalButton
                        if (providerInput.isNotBlank() && amt > 0.0) {
                            viewModel.addHsaMedicalVaultRecord(providerInput, categoryKey, amt)
                            providerInput = ""
                            amountInput = ""
                        }
                    },
                    modifier = Modifier.align(Alignment.CenterVertically),
                ) {
                    Text("Log")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CharitableDonationScheduleACard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    val rep = state.wave8PaTaxPrecision.charitableTrackerReport

    var charityInput by remember { mutableStateOf("") }
    var amountInput by remember { mutableStateOf("") }
    var typeKey by remember { mutableStateOf("CASH") }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(color = Brass500.copy(alpha = 0.16f), shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Outlined.CardGiftcard, contentDescription = null, tint = Brass500, modifier = Modifier.padding(8.dp).size(20.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("501(c)(3) Charitable Cash & Non-Cash Tracker", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    Text(rep.statusHeadline, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = typeKey == "CASH", onClick = { typeKey = "CASH" }, label = { Text("Cash / Check / Card") })
                FilterChip(selected = typeKey == "NON_CASH_GOODS", onClick = { typeKey = "NON_CASH_GOODS" }, label = { Text("Non-Cash Goods (Form 8283)") })
            }

            rep.records.takeLast(5).forEach { rec ->
                Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${rec.charityName} · ${rec.donationType}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            Text("${rec.dateIso}${if (rec.amountDollars >= 250.0) " · IRS ≥$250 Written Letter Rule" else ""}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(MoneyFormat.maskableWhole(rec.amountDollars, privacyBlur), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.ExtraBold, color = Emerald500)
                        IconButton(onClick = { viewModel.deleteCharitableDonationRecord(rec.id) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = charityInput,
                    onValueChange = { charityInput = it },
                    label = { Text("501(c)(3) Organization") },
                    singleLine = true,
                    modifier = Modifier.weight(1.3f),
                )
                OutlinedTextField(
                    value = amountInput,
                    onValueChange = { amountInput = it },
                    label = { Text("Value $") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(0.8f),
                )
                FilledTonalButton(
                    onClick = {
                        val amt = amountInput.toDoubleOrNull() ?: return@FilledTonalButton
                        if (charityInput.isNotBlank() && amt > 0.0) {
                            viewModel.addCharitableDonationRecord(charityInput, typeKey, amt)
                            charityInput = ""
                            amountInput = ""
                        }
                    },
                    modifier = Modifier.align(Alignment.CenterVertically),
                ) {
                    Text("Add")
                }
            }
        }
    }
}

@Composable
fun SideIncome1099SafeHarborCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    val cfg = state.wave8PaTaxPrecision.config
    val rep = state.wave8PaTaxPrecision.sideIncome1099Report

    var grossInput by remember(rep.gross1099IncomeDollars) { mutableStateOf(rep.gross1099IncomeDollars.toInt().toString()) }
    var expInput by remember(rep.deductibleExpensesDollars) { mutableStateOf(rep.deductibleExpensesDollars.toInt().toString()) }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(color = Brass500.copy(alpha = 0.16f), shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Outlined.Gavel, contentDescription = null, tint = Brass500, modifier = Modifier.padding(8.dp).size(20.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Side-Income / 1099 Safe-Harbor Tax Reserve", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    Text(rep.statusHeadline, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = grossInput,
                    onValueChange = { grossInput = it },
                    label = { Text("1099 Gross $/yr") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = expInput,
                    onValueChange = { expInput = it },
                    label = { Text("Biz Expenses $/yr") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }

            FilledTonalButton(
                onClick = {
                    viewModel.updatePaTaxWithholdingConfig(
                        cfg.copy(
                            sideIncomeGross1099AnnualDollars = grossInput.toDoubleOrNull() ?: 0.0,
                            sideIncomeDeductibleExpensesDollars = expInput.toDoubleOrNull() ?: 0.0,
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Calculate IRS 1040-ES + PA-40ES Quarterly Vouchers", fontWeight = FontWeight.Bold)
            }

            if (rep.netScheduleCProfitDollars > 0.0) {
                Surface(color = Emerald500.copy(alpha = 0.12f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "SE 15.3%: ${MoneyFormat.maskableWhole(rep.selfEmploymentTax153Dollars, privacyBlur)}  ·  Fed (after 20% QBI): ${MoneyFormat.maskableWhole(rep.federalIncomeTaxOn1099Dollars, privacyBlur)}  ·  PA 3.07% + EIT: ${MoneyFormat.maskableWhole(rep.paStateTax307Dollars + rep.paLocalEitTaxDollars, privacyBlur)}  ·  ${rep.nextQuarterlyDueDateLabel}",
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
fun AnnualCpaTaxBundleZipExporterCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val context = LocalContext.current
    val summary = state.wave8PaTaxPrecision.cpaBundleSummary

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(color = Emerald500.copy(alpha = 0.16f), shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Outlined.FolderSpecial, contentDescription = null, tint = Emerald500, modifier = Modifier.padding(8.dp).size(20.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("1-Tap Annual CPA & Tax-Prep .zip Bundle", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    Text(summary.statusHeadline, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            summary.bundledFileNames.forEach { fn ->
                Text("• $fn", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Button(
                onClick = {
                    viewModel.exportAndShareAnnualCpaTaxZip(context)
                },
                colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Outlined.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Export & Share 6-File ${summary.taxYear} CPA .zip Bundle", fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}
