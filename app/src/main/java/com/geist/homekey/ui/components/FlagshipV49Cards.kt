package com.geist.homekey.ui.components

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shield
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.geist.homekey.domain.TridBucketAuditRow
import com.geist.homekey.ui.HomeKeyUiState
import com.geist.homekey.ui.HomeKeyViewModel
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
// WAVE 5 (v4.9.0) — CLOSING-TABLE AUDIT, WIRE MATH & CONTINGENCY DEADLINES
// ============================================================================

// 1. 3-DAY CLOSING DISCLOSURE (CD) VS. LOAN ESTIMATE (LE) TRID FEE-CREEP AUDITOR
@Composable
fun TridCdVsLeAuditorCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val r = state.tridCdAuditReport
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    var showEditor by remember { mutableStateOf(!r.hasCustomCdEntered) }

    var leZeroInput by remember(r.zeroToleranceRow.loanEstimateDollars) {
        mutableStateOf(String.format(Locale.US, "%.2f", r.zeroToleranceRow.loanEstimateDollars))
    }
    var cdZeroInput by remember(r.zeroToleranceRow.closingDisclosureDollars) {
        mutableStateOf(String.format(Locale.US, "%.2f", r.zeroToleranceRow.closingDisclosureDollars))
    }
    var leTenInput by remember(r.tenPercentToleranceRow.loanEstimateDollars) {
        mutableStateOf(String.format(Locale.US, "%.2f", r.tenPercentToleranceRow.loanEstimateDollars))
    }
    var cdTenInput by remember(r.tenPercentToleranceRow.closingDisclosureDollars) {
        mutableStateOf(String.format(Locale.US, "%.2f", r.tenPercentToleranceRow.closingDisclosureDollars))
    }
    var leUnlimInput by remember(r.unlimitedMarketRow.loanEstimateDollars) {
        mutableStateOf(String.format(Locale.US, "%.2f", r.unlimitedMarketRow.loanEstimateDollars))
    }
    var cdUnlimInput by remember(r.unlimitedMarketRow.closingDisclosureDollars) {
        mutableStateOf(String.format(Locale.US, "%.2f", r.unlimitedMarketRow.closingDisclosureDollars))
    }
    var changedCircInput by remember(r.validChangedCircumstanceDollars) {
        mutableStateOf(
            if (r.validChangedCircumstanceDollars > 0.0) {
                String.format(Locale.US, "%.2f", r.validChangedCircumstanceDollars)
            } else ""
        )
    }

    val badgeColor = when (r.verdictCode) {
        "CURE_REQUIRED" -> CoralWarn
        "MARKET_JUMP_REVIEW" -> AmberWarn
        "TRID_COMPLIANT" -> Emerald500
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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Gavel,
                        contentDescription = null,
                        tint = badgeColor,
                        modifier = Modifier.size(21.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "3-Day CD vs. LE TRID Fee Auditor",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Federal 0% & 10% closing-fee tolerance check",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Surface(
                    color = badgeColor.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(999.dp),
                ) {
                    Text(
                        text = r.verdictBadgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                V49MetricCol(
                    label = "Loan Estimate (LE)",
                    value = MoneyFormat.maskableCents(r.totalLeClosingFeesDollars, privacyBlur),
                )
                V49MetricCol(
                    label = "3-Day CD Total",
                    value = if (r.hasCustomCdEntered) {
                        MoneyFormat.maskableCents(r.totalCdClosingFeesDollars, privacyBlur)
                    } else "Not Entered",
                )
                V49MetricCol(
                    label = "Lender Cure Owed",
                    value = MoneyFormat.maskableCents(r.mandatoryLenderCureCreditOwedDollars, privacyBlur),
                    accent = if (r.mandatoryLenderCureCreditOwedDollars >= 1.0) CoralWarn else Emerald500,
                    alignEnd = true,
                )
            }

            Surface(
                color = badgeColor.copy(alpha = 0.12f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = r.verdictHeadline,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(12.dp),
                )
            }

            TridBucketRowCard(row = r.zeroToleranceRow, hasCd = r.hasCustomCdEntered, privacyBlur = privacyBlur)
            TridBucketRowCard(
                row = r.tenPercentToleranceRow,
                hasCd = r.hasCustomCdEntered,
                privacyBlur = privacyBlur,
                extraTag = if (r.hasCustomCdEntered) String.format(Locale.US, "%+.1f%%", r.tenPercentBucketGrowthPct) else null,
            )
            TridBucketRowCard(row = r.unlimitedMarketRow, hasCd = r.hasCustomCdEntered, privacyBlur = privacyBlur)

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                FilledTonalButton(
                    onClick = { showEditor = !showEditor },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = if (showEditor) "Hide Fee Inputs" else "Enter 3-Day CD Figures",
                        fontWeight = FontWeight.Bold,
                    )
                }
                if (r.hasCustomCdEntered) {
                    OutlinedButton(
                        onClick = { viewModel.resetTridAuditToLoanEstimate() },
                    ) {
                        Text("Reset")
                    }
                }
            }

            AnimatedVisibility(visible = showEditor) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HorizontalDivider()
                    Text(
                        text = "Compare Loan Estimate (Page 2) vs. Closing Disclosure (Page 2)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = leZeroInput,
                            onValueChange = { leZeroInput = it },
                            label = { Text("LE 0% Bucket ($)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = cdZeroInput,
                            onValueChange = { cdZeroInput = it },
                            label = { Text("CD 0% Bucket ($)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = leTenInput,
                            onValueChange = { leTenInput = it },
                            label = { Text("LE 10% Bucket ($)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = cdTenInput,
                            onValueChange = { cdTenInput = it },
                            label = { Text("CD 10% Bucket ($)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = leUnlimInput,
                            onValueChange = { leUnlimInput = it },
                            label = { Text("LE Prepaids/Escrow") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = cdUnlimInput,
                            onValueChange = { cdUnlimInput = it },
                            label = { Text("CD Prepaids/Escrow") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    OutlinedTextField(
                        value = changedCircInput,
                        onValueChange = { changedCircInput = it },
                        label = { Text("Signed Changed-Circumstance Allowance (optional $)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(
                        onClick = {
                            viewModel.saveTridAuditFigures(
                                leZero = parseDollarText(leZeroInput, r.zeroToleranceRow.loanEstimateDollars),
                                cdZero = parseDollarText(cdZeroInput, r.zeroToleranceRow.closingDisclosureDollars),
                                leTen = parseDollarText(leTenInput, r.tenPercentToleranceRow.loanEstimateDollars),
                                cdTen = parseDollarText(cdTenInput, r.tenPercentToleranceRow.closingDisclosureDollars),
                                leUnlim = parseDollarText(leUnlimInput, r.unlimitedMarketRow.loanEstimateDollars),
                                cdUnlim = parseDollarText(cdUnlimInput, r.unlimitedMarketRow.closingDisclosureDollars),
                                changedCircumstance = parseDollarText(changedCircInput, 0.0),
                            )
                            showEditor = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Run Federal TRID Fee-Tolerance Audit", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun TridBucketRowCard(
    row: TridBucketAuditRow,
    hasCd: Boolean,
    privacyBlur: Boolean,
    extraTag: String? = null,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = row.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                if (extraTag != null) {
                    Text(
                        text = extraTag,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (row.isCompliant) Emerald500 else CoralWarn,
                    )
                }
            }
            Text(
                text = row.legalRuleLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "LE: ${MoneyFormat.maskableCents(row.loanEstimateDollars, privacyBlur)}" +
                        (row.maxLegalAllowedDollars?.let { " · Cap: ${MoneyFormat.maskableCents(it, privacyBlur)}" } ?: ""),
                    style = MaterialTheme.typography.labelSmall,
                )
                Text(
                    text = if (!hasCd) "CD pending"
                    else if (row.illegalOverageDollars >= 0.01) {
                        "Cure +${MoneyFormat.maskableCents(row.illegalOverageDollars, privacyBlur)}"
                    } else {
                        "CD: ${MoneyFormat.maskableCents(row.closingDisclosureDollars, privacyBlur)} ✓"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (!hasCd) MaterialTheme.colorScheme.onSurfaceVariant
                    else if (row.illegalOverageDollars >= 0.01) CoralWarn else Emerald500,
                )
            }
        }
    }
}

// ============================================================================
// 2. EXACT-TO-THE-PENNY CLOSING WIRE CALCULATOR
// ============================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExactClosingWireCalculatorCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val r = state.exactClosingWireReport
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    var showExactOverrideSheet by remember { mutableStateOf(false) }

    var closingOverrideText by remember(r.paClosingAndPrepaidsDollars) {
        mutableStateOf(String.format(Locale.US, "%.2f", r.paClosingAndPrepaidsDollars))
    }
    var emdOverrideText by remember(r.emdCreditDollars) {
        mutableStateOf(String.format(Locale.US, "%.2f", r.emdCreditDollars))
    }
    var assistOverrideText by remember(r.paSellerAssistCreditDollars) {
        mutableStateOf(String.format(Locale.US, "%.2f", r.paSellerAssistCreditDollars))
    }
    var briOverrideText by remember(r.paInspectionBriCreditDollars) {
        mutableStateOf(String.format(Locale.US, "%.2f", r.paInspectionBriCreditDollars))
    }
    var lenderOverrideText by remember(r.lenderAndTridCureCreditsDollars) {
        mutableStateOf(String.format(Locale.US, "%.2f", r.lenderAndTridCureCreditsDollars))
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
            Surface(
                color = Emerald800,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "EXACT SETTLEMENT WIRE DUE",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Brass400,
                        )
                        Surface(
                            color = if (r.coveredByVerifiedDiamondCash) Emerald500.copy(alpha = 0.25f) else CoralWarn.copy(alpha = 0.28f),
                            shape = RoundedCornerShape(999.dp),
                        ) {
                            Text(
                                text = if (r.coveredByVerifiedDiamondCash) "Diamond Covered" else "Cash Gap",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = MoneyFormat.maskableCents(r.exactFinalWireDollars, privacyBlur),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Debits ${MoneyFormat.maskableCents(r.grossDebitsAtTableDollars, privacyBlur)} − Credits ${MoneyFormat.maskableCents(r.totalCreditsAppliedDollars, privacyBlur)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                FilterChip(
                    selected = r.includeEmdCredit,
                    onClick = {
                        viewModel.updateClosingWireOverrides(
                            includeEmdCredit = !r.includeEmdCredit,
                            includeTankProrationDebit = r.includeTankProrationDebit,
                        )
                    },
                    label = { Text("Credit EMD Paid") },
                )
                FilterChip(
                    selected = r.includeTankProrationDebit,
                    onClick = {
                        viewModel.updateClosingWireOverrides(
                            includeEmdCredit = r.includeEmdCredit,
                            includeTankProrationDebit = !r.includeTankProrationDebit,
                        )
                    },
                    label = { Text("Include PA Tank Proration") },
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                r.lines.forEach { line ->
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = line.label,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = line.sourceNote,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = (if (line.isCredit) "−" else "+") + MoneyFormat.maskableCents(line.amountDollars, privacyBlur),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (line.isCredit) Emerald500 else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            HorizontalDivider()

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                V49MetricCol(
                    label = "Verified Diamond Cash",
                    value = MoneyFormat.maskableWhole(r.verifiedDiamondLiquidCashDollars, privacyBlur),
                )
                V49MetricCol(
                    label = "Stage HYSA → Checking",
                    value = MoneyFormat.maskableWhole(r.internalHysaToCheckingStagingDollars, privacyBlur),
                    accent = if (r.internalHysaToCheckingStagingDollars > 0.0) Brass500 else Emerald500,
                )
                V49MetricCol(
                    label = "Post-Wire Cash Left",
                    value = MoneyFormat.maskableWhole(r.postWireDiamondCashRemainingDollars, privacyBlur),
                    accent = if (r.preservesThreeMonthEmergencyReserve) Emerald500 else AmberWarn,
                    alignEnd = true,
                )
            }

            Text(
                text = r.statusHeadline,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Surface(
                color = AmberWarn.copy(alpha = 0.12f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "Wire Safety: Initiate Fedwire before 2:00 PM ET only after calling your PA title agency on a known phone number to verify routing & account digits.",
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(10.dp),
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                FilledTonalButton(
                    onClick = { showExactOverrideSheet = !showExactOverrideSheet },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = if (showExactOverrideSheet) "Hide Exact Cents Editor" else "Fine-Tune Exact ALTA Cents",
                        fontWeight = FontWeight.Bold,
                    )
                }
                OutlinedButton(onClick = { viewModel.resetClosingWireOverrides() }) {
                    Text("Auto")
                }
            }

            AnimatedVisibility(visible = showExactOverrideSheet) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = closingOverrideText,
                        onValueChange = { closingOverrideText = it },
                        label = { Text("Exact CD Closing & Prepaids ($)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = emdOverrideText,
                            onValueChange = { emdOverrideText = it },
                            label = { Text("EMD Credit ($)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = assistOverrideText,
                            onValueChange = { assistOverrideText = it },
                            label = { Text("Seller Assist ($)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = briOverrideText,
                            onValueChange = { briOverrideText = it },
                            label = { Text("BRI Repair Credit ($)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = lenderOverrideText,
                            onValueChange = { lenderOverrideText = it },
                            label = { Text("Lender + Cure ($)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Button(
                        onClick = {
                            viewModel.updateClosingWireOverrides(
                                includeEmdCredit = r.includeEmdCredit,
                                includeTankProrationDebit = r.includeTankProrationDebit,
                                closingCosts = parseDollarText(closingOverrideText, r.paClosingAndPrepaidsDollars),
                                emdCredit = parseDollarText(emdOverrideText, r.emdCreditDollars),
                                sellerAssist = parseDollarText(assistOverrideText, r.paSellerAssistCreditDollars),
                                inspectionCredit = parseDollarText(briOverrideText, r.paInspectionBriCreditDollars),
                                lenderCredit = parseDollarText(lenderOverrideText, r.lenderAndTridCureCreditsDollars),
                            )
                            showExactOverrideSheet = false
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Save Exact Wire Figures", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// ============================================================================
// 3. PA AGREEMENT OF SALE (PAR FORM ASR) CONTINGENCY DEADLINE SHIELD
// ============================================================================

@Composable
fun PaContingencyDeadlineShieldCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val r = state.paContingencyShieldReport
    var showDateConfig by remember { mutableStateOf(!r.hasActiveContract) }
    var execDateInput by remember(r.contractExecutionDateIso) { mutableStateOf(r.contractExecutionDateIso) }
    var emdDaysInput by remember(r.offsets.emdDueDays) { mutableStateOf(r.offsets.emdDueDays.toString()) }
    var inspDaysInput by remember(r.offsets.inspectionWindowDays) { mutableStateOf(r.offsets.inspectionWindowDays.toString()) }
    var briDaysInput by remember(r.offsets.briReplyCutoffDays) { mutableStateOf(r.offsets.briReplyCutoffDays.toString()) }
    var mtgDaysInput by remember(r.offsets.mortgageCommitmentDays) { mutableStateOf(r.offsets.mortgageCommitmentDays.toString()) }
    var closeDaysInput by remember(r.offsets.settlementDays) { mutableStateOf(r.offsets.settlementDays.toString()) }

    val badgeColor = when (r.emdProtectionStatus) {
        "AT_RISK" -> CoralWarn
        "URGENT_72H" -> AmberWarn
        "PROTECTED" -> Emerald500
        else -> Brass500
    }
    val badgeLabel = when (r.emdProtectionStatus) {
        "AT_RISK" -> "EMD At Risk!"
        "URGENT_72H" -> "Due ≤ 72h"
        "PROTECTED" -> "EMD Protected"
        else -> "${r.satisfiedCount}/${r.items.size} Done"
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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.EventAvailable,
                        contentDescription = null,
                        tint = badgeColor,
                        modifier = Modifier.size(21.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "PA Agreement of Sale Deadline Shield",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = if (r.hasActiveContract) "Executed ${r.contractExecutionDateIso}"
                            else "PAR Form ASR hard contingency cutoffs",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Surface(
                    color = badgeColor.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(999.dp),
                ) {
                    Text(
                        text = badgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            LinearProgressIndicator(
                progress = { (r.satisfiedCount.toFloat() / r.items.size.coerceAtLeast(1)).coerceIn(0f, 1f) },
                color = Emerald500,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp)),
            )

            Text(
                text = r.statusHeadline,
                style = MaterialTheme.typography.bodySmall,
                color = if (r.overdueAtRiskCount > 0) CoralWarn else MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                r.items.forEach { item ->
                    val rowAccent = when (item.statusCode) {
                        "SATISFIED" -> Emerald500
                        "OVERDUE_EMD_RISK" -> CoralWarn
                        "DUE_WITHIN_72H" -> AmberWarn
                        else -> MaterialTheme.colorScheme.primary
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.togglePaContingencySatisfied(item.key) },
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(12.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    imageVector = if (item.isSatisfied) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                    contentDescription = null,
                                    tint = if (item.isSatisfied) Emerald500 else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = "${item.deadlineDateIso} · ${item.parClauseNote}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Spacer(Modifier.width(6.dp))
                            Surface(
                                color = rowAccent.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(999.dp),
                            ) {
                                Text(
                                    text = item.statusBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = rowAccent,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }
                    }
                }
            }

            FilledTonalButton(
                onClick = { showDateConfig = !showDateConfig },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = if (showDateConfig) "Hide Contract Date & Day Offsets" else "Configure Contract Acceptance Date & Days",
                    fontWeight = FontWeight.Bold,
                )
            }

            AnimatedVisibility(visible = showDateConfig) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = execDateInput,
                            onValueChange = { execDateInput = it },
                            label = { Text("Execution Date (YYYY-MM-DD)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { execDateInput = LocalDate.now().toString() }) {
                            Text("Today")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = emdDaysInput,
                            onValueChange = { emdDaysInput = it },
                            label = { Text("EMD d") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = inspDaysInput,
                            onValueChange = { inspDaysInput = it },
                            label = { Text("Insp d") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = briDaysInput,
                            onValueChange = { briDaysInput = it },
                            label = { Text("BRI d") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = mtgDaysInput,
                            onValueChange = { mtgDaysInput = it },
                            label = { Text("Mortgage Commitment d") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = closeDaysInput,
                            onValueChange = { closeDaysInput = it },
                            label = { Text("Closing d") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                viewModel.savePaContractExecutionAndOffsets(
                                    executionDateIso = execDateInput.trim(),
                                    emdDueDays = emdDaysInput.toIntOrNull() ?: 5,
                                    inspectionDays = inspDaysInput.toIntOrNull() ?: 10,
                                    briCutoffDays = briDaysInput.toIntOrNull() ?: 15,
                                    mortgageCommitmentDays = mtgDaysInput.toIntOrNull() ?: 30,
                                    settlementDays = closeDaysInput.toIntOrNull() ?: 45,
                                )
                                showDateConfig = false
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Save Contract Deadlines", fontWeight = FontWeight.Bold)
                        }
                        if (r.hasActiveContract) {
                            OutlinedButton(
                                onClick = {
                                    execDateInput = ""
                                    viewModel.savePaContractExecutionAndOffsets("", 5, 10, 15, 30, 45)
                                },
                            ) {
                                Text("Clear")
                            }
                        }
                    }
                }
            }
        }
    }
}

// ============================================================================
// 4. HOMEOWNERS INSURANCE (HO-3) QUOTE & DEDUCTIBLE VS. ESCROW COMPARATOR
// ============================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeownersInsuranceComparatorCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val r = state.ho3InsuranceComparatorReport
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    var showAddQuoteForm by remember { mutableStateOf(r.evaluatedQuotes.isEmpty()) }

    var carrierInput by remember { mutableStateOf("") }
    var annualInput by remember { mutableStateOf("") }
    var selectedDeductible by remember { mutableStateOf(1_000.0) }
    var selectedRoofType by remember { mutableStateOf("RCV") }
    var includesWaterSewerBackup by remember { mutableStateOf(true) }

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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Shield,
                        contentDescription = null,
                        tint = Emerald500,
                        modifier = Modifier.size(21.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "PA Homeowners Insurance Comparator",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Goal baseline: ${MoneyFormat.wholeDollars(r.baselineGoalAnnualPremiumDollars)}/yr (${MoneyFormat.wholeDollars(r.baselineUpfront14MoClosingDollars)} 14-mo closing)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Text(
                text = r.statusHeadline,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            r.evaluatedQuotes.forEach { qRow ->
                val q = qRow.input
                Surface(
                    color = if (qRow.isRecommendedPick) Emerald500.copy(alpha = 0.10f) else MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(14.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(
                                    text = q.carrierName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (qRow.isRecommendedPick) {
                                    Spacer(Modifier.width(6.dp))
                                    Surface(
                                        color = Emerald500,
                                        shape = RoundedCornerShape(999.dp),
                                    ) {
                                        Text(
                                            text = "Best Pick",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                            IconButton(
                                onClick = { viewModel.deleteInsuranceQuote(q.id) },
                                modifier = Modifier.size(28.dp),
                            ) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete Quote", modifier = Modifier.size(17.dp))
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            V49MetricCol(
                                label = "Annual / Deductible",
                                value = "${MoneyFormat.maskableWhole(q.annualPremiumDollars, privacyBlur)} · ${MoneyFormat.wholeDollars(q.deductibleDollars)} ded",
                            )
                            V49MetricCol(
                                label = "Monthly PITI",
                                value = "${MoneyFormat.maskableCents(qRow.monthlyEscrowImpactDollars, privacyBlur)}/mo",
                            )
                            V49MetricCol(
                                label = "14-Mo Closing Cash",
                                value = MoneyFormat.maskableWhole(qRow.upfront14MoClosingCollectDollars, privacyBlur),
                                alignEnd = true,
                            )
                        }

                        Text(
                            text = buildString {
                                append("Roof: ${q.roofCoverageType}")
                                append(if (q.includesWaterSewerBackupRider) " · PA Water/Sewer Backup Included" else " · No Water/Sewer Rider")
                                qRow.breakEvenClaimFreeYearsVsLowDeductible?.let { yrs ->
                                    append(String.format(Locale.US, " · Higher deductible pays off after %.1f claim-free yrs", yrs))
                                }
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        qRow.riskWarnings.forEach { warn ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = CoralWarn, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(warn, style = MaterialTheme.typography.labelSmall, color = CoralWarn, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        TextButton(
                            onClick = { viewModel.applyInsuranceQuoteToHouseGoal(q.annualPremiumDollars, q.carrierName) },
                        ) {
                            Text("Apply ${MoneyFormat.wholeDollars(q.annualPremiumDollars)}/yr to My House Goal →", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            FilledTonalButton(
                onClick = { showAddQuoteForm = !showAddQuoteForm },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (showAddQuoteForm) "Hide Quote Form" else "Add PA HO-3 Insurance Quote", fontWeight = FontWeight.Bold)
            }

            AnimatedVisibility(visible = showAddQuoteForm) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HorizontalDivider()
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = carrierInput,
                            onValueChange = { carrierInput = it },
                            label = { Text("Carrier (e.g. Erie, State Farm)") },
                            singleLine = true,
                            modifier = Modifier.weight(1.2f),
                        )
                        OutlinedTextField(
                            value = annualInput,
                            onValueChange = { annualInput = it },
                            label = { Text("Annual ($)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(0.8f),
                        )
                    }

                    Text("Deductible & Roof Valuation", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        listOf(1_000.0 to "$1,000 Ded", 2_500.0 to "$2,500 Ded", 5_000.0 to "$5,000 Ded").forEach { (ded, lbl) ->
                            FilterChip(
                                selected = selectedDeductible == ded,
                                onClick = { selectedDeductible = ded },
                                label = { Text(lbl) },
                            )
                        }
                        FilterChip(
                            selected = selectedRoofType == "RCV",
                            onClick = { selectedRoofType = "RCV" },
                            label = { Text("RCV Roof (Full)") },
                        )
                        FilterChip(
                            selected = selectedRoofType == "ACV",
                            onClick = { selectedRoofType = "ACV" },
                            label = { Text("ACV Roof") },
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Includes PA Water & Sewer Sump-Backup Rider",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f),
                        )
                        Switch(
                            checked = includesWaterSewerBackup,
                            onCheckedChange = { includesWaterSewerBackup = it },
                        )
                    }

                    Button(
                        onClick = {
                            val prem = parseDollarText(annualInput, 0.0)
                            if (carrierInput.isNotBlank() && prem > 0.0) {
                                viewModel.addOrUpdateInsuranceQuote(
                                    carrierName = carrierInput.trim(),
                                    annualPremiumDollars = prem,
                                    deductibleDollars = selectedDeductible,
                                    roofCoverageType = selectedRoofType,
                                    includesWaterSewerBackup = includesWaterSewerBackup,
                                )
                                carrierInput = ""
                                annualInput = ""
                                showAddQuoteForm = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Save Quote Comparison", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// ============================================================================
// 5. FINAL WALKTHROUGH (24-HOUR PRE-CLOSING) ROOM-BY-ROOM PUNCH-LIST & REPORT
// ============================================================================

@Composable
fun FinalWalkthroughPunchListCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val context = LocalContext.current
    val r = state.finalWalkthroughReport
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"

    var flaggingItemKey by remember { mutableStateOf<String?>(null) }
    var defectNoteInput by remember { mutableStateOf("") }
    var holdbackInput by remember { mutableStateOf("") }
    var attachedPhotoUri by remember { mutableStateOf("") }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
    ) { uri: Uri? ->
        if (uri != null) {
            attachedPhotoUri = uri.toString()
        }
    }

    val grouped = remember(r.rows) { r.rows.groupBy { it.sectionGroup } }
    val badgeColor = when {
        r.flaggedIssueCount > 0 -> CoralWarn
        r.readyToSignAtTable -> Emerald500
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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FactCheck,
                        contentDescription = null,
                        tint = badgeColor,
                        modifier = Modifier.size(21.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "24-Hour Final Walkthrough Punch-List",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "${r.verifiedCount}/${r.totalCount} verified · ${r.flaggedIssueCount} holdback issue(s)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Surface(
                    color = badgeColor.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(999.dp),
                ) {
                    Text(
                        text = if (r.flaggedIssueCount > 0) {
                            "Holdback ${MoneyFormat.maskableWhole(r.totalRequestedEscrowHoldbackDollars, privacyBlur)}"
                        } else if (r.readyToSignAtTable) {
                            "Clear to Sign"
                        } else {
                            "${r.verifiedCount}/${r.totalCount}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            LinearProgressIndicator(
                progress = { (r.verifiedCount.toFloat() / r.totalCount.coerceAtLeast(1)).coerceIn(0f, 1f) },
                color = if (r.flaggedIssueCount > 0) AmberWarn else Emerald500,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp)),
            )

            grouped.forEach { (groupTitle, items) ->
                Text(
                    text = groupTitle.uppercase(Locale.US),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = Brass500,
                    modifier = Modifier.padding(top = 4.dp),
                )
                items.forEach { item ->
                    Surface(
                        color = if (item.flaggedIssue != null) CoralWarn.copy(alpha = 0.10f)
                        else MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { viewModel.toggleWalkthroughItemVerified(item.key) },
                                ) {
                                    Icon(
                                        imageVector = if (item.isVerified) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                        contentDescription = null,
                                        tint = if (item.isVerified) Emerald500 else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        Text(
                                            text = item.verificationHint,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                TextButton(
                                    onClick = {
                                        if (flaggingItemKey == item.key) {
                                            flaggingItemKey = null
                                        } else {
                                            flaggingItemKey = item.key
                                            defectNoteInput = item.flaggedIssue?.defectNote.orEmpty()
                                            holdbackInput = item.flaggedIssue?.requestedEscrowHoldbackDollars
                                                ?.takeIf { it > 0.0 }
                                                ?.let { String.format(Locale.US, "%.0f", it) }
                                                .orEmpty()
                                            attachedPhotoUri = item.flaggedIssue?.photoUri.orEmpty()
                                        }
                                    },
                                ) {
                                    Text(
                                        text = if (item.flaggedIssue != null) "Edit Flag" else "Flag",
                                        color = if (item.flaggedIssue != null) CoralWarn else MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }

                            item.flaggedIssue?.let { iss ->
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Defect: ${iss.defectNote.ifBlank { "Flagged at walkthrough" }} · Escrow Holdback: ${MoneyFormat.wholeDollars(iss.requestedEscrowHoldbackDollars)}" +
                                        if (iss.photoUri.isNotBlank()) " · Photo attached" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CoralWarn,
                                    fontWeight = FontWeight.Bold,
                                )
                            }

                            if (flaggingItemKey == item.key) {
                                Spacer(Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = defectNoteInput,
                                    onValueChange = { defectNoteInput = it },
                                    label = { Text("Defect / incomplete repair note") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    OutlinedTextField(
                                        value = holdbackInput,
                                        onValueChange = { holdbackInput = it },
                                        label = { Text("Escrow Holdback ($)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                    )
                                    OutlinedButton(onClick = { photoPicker.launch("image/*") }) {
                                        Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (attachedPhotoUri.isNotBlank()) "Photo ✓" else "Photo")
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            viewModel.flagWalkthroughDefect(
                                                itemKey = item.key,
                                                defectNote = defectNoteInput.trim(),
                                                requestedHoldbackDollars = parseDollarText(holdbackInput, 0.0),
                                                photoUri = attachedPhotoUri,
                                            )
                                            flaggingItemKey = null
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = CoralWarn, contentColor = Color.White),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Text("Save Holdback Flag", fontWeight = FontWeight.Bold)
                                    }
                                    if (item.flaggedIssue != null) {
                                        OutlinedButton(
                                            onClick = {
                                                viewModel.clearWalkthroughDefect(item.key)
                                                flaggingItemKey = null
                                            },
                                        ) {
                                            Text("Clear Flag")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            FilledTonalButton(
                onClick = {
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "PA 24-Hour Final Walkthrough Report")
                        putExtra(Intent.EXTRA_TEXT, r.shareableWalkthroughSummaryText)
                    }
                    context.startActivity(Intent.createChooser(sendIntent, "Share Walkthrough Report"))
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(6.dp))
                Text("Share Walkthrough & Holdback Report", fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ============================================================================
// 6. PA MOVING-WEEK UTILITY TRANSFER & HEATING-OIL / PROPANE TANK-CREDIT TRACKER
// ============================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PaMovingUtilityAndTankCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val r = state.paMovingUtilityAndTankReport
    val cfg = r.tankConfig
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    var pricePerGalInput by remember(cfg.pricePerGallonDollars) {
        mutableStateOf(String.format(Locale.US, "%.2f", cfg.pricePerGallonDollars))
    }
    var editingUtilityKey by remember { mutableStateOf<String?>(null) }
    var utilityMemoInput by remember { mutableStateOf("") }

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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LocalFireDepartment,
                        contentDescription = null,
                        tint = Brass500,
                        modifier = Modifier.size(21.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "PA Utility Cutover & Oil/Propane Tank Math",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = r.statusHeadline,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Part A: PA Heating-Oil / Propane Tank Proration at Settlement
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(14.dp),
                ) {
                    Text(
                        text = "PA Settlement Fuel-Tank Proration Credit",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "In PA, remaining oil or propane in the tank on walkthrough day is reimbursed to the seller on your ALTA settlement sheet.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        listOf(
                            "NONE" to "No Tank / Natural Gas",
                            "HEATING_OIL" to "PA Heating Oil",
                            "PROPANE" to "Propane Tank",
                        ).forEach { (key, lbl) ->
                            FilterChip(
                                selected = cfg.fuelType == key,
                                onClick = {
                                    viewModel.updatePaTankProrationConfig(
                                        fuelType = key,
                                        capacityGallons = if (key == "PROPANE" && cfg.tankCapacityGallons == 275) 500 else cfg.tankCapacityGallons,
                                        gaugeEighths = cfg.gaugeEighths,
                                        pricePerGallon = cfg.pricePerGallonDollars,
                                    )
                                },
                                label = { Text(lbl) },
                            )
                        }
                    }

                    if (cfg.fuelType != "NONE") {
                        Text("Tank Size & Walkthrough Float Gauge", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            listOf(275, 330, 500, 1000).forEach { cap ->
                                FilterChip(
                                    selected = cfg.tankCapacityGallons == cap,
                                    onClick = {
                                        viewModel.updatePaTankProrationConfig(
                                            fuelType = cfg.fuelType,
                                            capacityGallons = cap,
                                            gaugeEighths = cfg.gaugeEighths,
                                            pricePerGallon = cfg.pricePerGallonDollars,
                                        )
                                    },
                                    label = { Text("$cap gal") },
                                )
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            listOf(
                                0 to "0",
                                1 to "1/8",
                                2 to "1/4",
                                3 to "3/8",
                                4 to "1/2",
                                5 to "5/8",
                                6 to "3/4",
                                7 to "7/8",
                                8 to "Full",
                            ).forEach { (eighths, lbl) ->
                                FilterChip(
                                    selected = cfg.gaugeEighths == eighths,
                                    onClick = {
                                        viewModel.updatePaTankProrationConfig(
                                            fuelType = cfg.fuelType,
                                            capacityGallons = cfg.tankCapacityGallons,
                                            gaugeEighths = eighths,
                                            pricePerGallon = parseDollarText(pricePerGalInput, cfg.pricePerGallonDollars),
                                        )
                                    },
                                    label = { Text(lbl) },
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedTextField(
                                value = pricePerGalInput,
                                onValueChange = { pricePerGalInput = it },
                                label = { Text("Local PA Market $/gal") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            FilledTonalButton(
                                onClick = {
                                    viewModel.updatePaTankProrationConfig(
                                        fuelType = cfg.fuelType,
                                        capacityGallons = cfg.tankCapacityGallons,
                                        gaugeEighths = cfg.gaugeEighths,
                                        pricePerGallon = parseDollarText(pricePerGalInput, cfg.pricePerGallonDollars),
                                    )
                                },
                            ) {
                                Text("Update $/gal", fontWeight = FontWeight.Bold)
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "Estimated Fuel: ${r.estimatedRemainingGallons.toInt()} gal (${r.gaugeFractionLabel})",
                                style = MaterialTheme.typography.bodySmall,
                            )
                            Text(
                                text = "+${MoneyFormat.maskableCents(r.buyerTankReimbursementDollars, privacyBlur)} at Closing",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Brass500,
                            )
                        }
                    }
                }
            }

            // Part B: 6 PA Moving-Week Utility Transfer Slots
            Text(
                text = "PA Moving-Week Utility Cutover Checklist (${r.completedUtilitiesCount}/${r.totalUtilitiesCount})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )

            r.utilitySlots.forEach { slot ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { viewModel.togglePaMovingUtilityCompleted(slot.key) },
                            ) {
                                Icon(
                                    imageVector = if (slot.isCompleted) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                    contentDescription = null,
                                    tint = if (slot.isCompleted) Emerald500 else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = slot.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = slot.paProvidersHint,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = slot.timingRecommendation,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Emerald500,
                                    )
                                }
                            }
                            TextButton(
                                onClick = {
                                    if (editingUtilityKey == slot.key) {
                                        editingUtilityKey = null
                                    } else {
                                        editingUtilityKey = slot.key
                                        utilityMemoInput = slot.confirmationNote
                                    }
                                },
                            ) {
                                Text(if (slot.confirmationNote.isNotBlank()) "Edit Note" else "+ Note")
                            }
                        }

                        if (slot.confirmationNote.isNotBlank() && editingUtilityKey != slot.key) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Confirmation: ${slot.confirmationNote}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Brass500,
                            )
                        }

                        if (editingUtilityKey == slot.key) {
                            Spacer(Modifier.height(6.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                OutlinedTextField(
                                    value = utilityMemoInput,
                                    onValueChange = { utilityMemoInput = it },
                                    label = { Text("Start date / confirmation #") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                )
                                Button(
                                    onClick = {
                                        viewModel.savePaMovingUtilityNote(slot.key, utilityMemoInput)
                                        editingUtilityKey = null
                                    },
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

@Composable
private fun V49MetricCol(
    label: String,
    value: String,
    accent: Color? = null,
    alignEnd: Boolean = false,
) {
    Column(horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.ExtraBold,
            color = accent ?: MaterialTheme.colorScheme.onSurface,
        )
    }
}

private fun parseDollarText(raw: String, fallback: Double): Double =
    raw.replace(",", "").replace("$", "").trim().toDoubleOrNull()?.coerceAtLeast(0.0) ?: fallback
