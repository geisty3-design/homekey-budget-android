package com.geist.homekey.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.geist.homekey.domain.FlagshipV52Engine
import com.geist.homekey.ui.HomeKeyUiState
import com.geist.homekey.ui.HomeKeyViewModel
import com.geist.homekey.ui.theme.AmberWarn
import com.geist.homekey.ui.theme.Brass500
import com.geist.homekey.ui.theme.CoralWarn
import com.geist.homekey.ui.theme.Emerald500
import com.geist.homekey.ui.theme.Emerald950
import com.geist.homekey.ui.theme.MoneyFormat
import com.geist.homekey.util.MlKitDocumentScanner
import kotlinx.coroutines.launch
import java.util.Locale

// ============================================================================
// WAVE 9 (v5.2.0) — ON-DEVICE ML KIT DOCUMENT OCR & OFFLINE CHECKBOOK ANALYST
// ============================================================================

@Composable
private fun MlKitCameraAndGalleryRow(
    busy: Boolean,
    onSetBusy: (Boolean) -> Unit,
    onTextRecognized: (String) -> Unit,
    onError: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            onSetBusy(true)
            scope.launch {
                val res = MlKitDocumentScanner.recognizeTextFromUri(context, uri)
                onSetBusy(false)
                res.onSuccess { text -> onTextRecognized(text) }
                    .onFailure { e -> onError(e.message ?: "OCR scan failed") }
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { ok: Boolean ->
        val uri = pendingCameraUri
        if (ok && uri != null) {
            onSetBusy(true)
            scope.launch {
                val res = MlKitDocumentScanner.recognizeTextFromUri(context, uri)
                onSetBusy(false)
                res.onSuccess { text -> onTextRecognized(text) }
                    .onFailure { e -> onError(e.message ?: "Camera OCR failed") }
            }
        }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Button(
            onClick = {
                runCatching {
                    val (_, uri) = MlKitDocumentScanner.createTempCameraCaptureUri(context, "ocr_v52")
                    pendingCameraUri = uri
                    cameraLauncher.launch(uri)
                }.onFailure { e -> onError(e.message ?: "Camera unavailable") }
            },
            enabled = !busy,
            colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = Color.White),
            modifier = Modifier.weight(1f),
        ) {
            Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (busy) "Scanning…" else "Camera OCR", fontWeight = FontWeight.Bold)
        }
        FilledTonalButton(
            onClick = { galleryLauncher.launch("image/*") },
            enabled = !busy,
            modifier = Modifier.weight(1f),
        ) {
            Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(6.dp))
            Text("Pick Photo", fontWeight = FontWeight.Bold)
        }
    }
}

// 1. Paystub & W-2 Camera OCR Qualifying-Income Verifier Card
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PaystubW2OcrIncomeVerifierCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    var ocrText by remember(state.settings["lastPaystubOcrText"]) {
        mutableStateOf(state.settings["lastPaystubOcrText"].orEmpty())
    }
    var freqOverride by remember { mutableStateOf("AUTO") }
    var has24MoHistory by remember { mutableStateOf(false) }
    var scanning by remember { mutableStateOf(false) }
    var scanErr by remember { mutableStateOf("") }

    val report = remember(
        ocrText,
        freqOverride,
        has24MoHistory,
        state.houseGoal.existingMonthlyDebts,
        state.mortgageBreakdown.interestRatePercent,
        state.houseGoal.downPaymentPercent,
    ) {
        FlagshipV52Engine.parseAndVerifyPaystubOrW2Income(
            rawOcrText = ocrText,
            overrideFrequency = freqOverride,
            has24MonthVariableHistory = has24MoHistory,
            existingMonthlyDebtsDollars = state.houseGoal.existingMonthlyDebts,
            activeMortgageRatePercent = state.mortgageBreakdown.interestRatePercent,
            downPaymentPercent = state.houseGoal.downPaymentPercent,
        )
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
                Icon(Icons.Outlined.DocumentScanner, contentDescription = null, tint = Emerald500, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Paystub & W-2 OCR Qualifying-Income Verifier",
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

            MlKitCameraAndGalleryRow(
                busy = scanning,
                onSetBusy = { scanning = it },
                onTextRecognized = { recognized ->
                    ocrText = recognized
                    scanErr = ""
                    viewModel.saveSetting("lastPaystubOcrText", recognized)
                },
                onError = { scanErr = it },
            )
            if (scanErr.isNotBlank()) {
                Text(scanErr, style = MaterialTheme.typography.labelSmall, color = CoralWarn)
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("AUTO" to "Auto", "BIWEEKLY" to "Bi-Weekly (26)", "SEMIMONTHLY" to "Semi-Mo (24)", "WEEKLY" to "Weekly (52)", "ANNUAL_W2" to "W-2 Annual").forEach { (k, lbl) ->
                    FilterChip(
                        selected = freqOverride == k,
                        onClick = { freqOverride = k },
                        label = { Text(lbl, style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = has24MoHistory, onCheckedChange = { has24MoHistory = it })
                Text(
                    text = "I have 24-month W-2 history for Overtime / Bonus (Fannie/Freddie rule)",
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            OutlinedTextField(
                value = ocrText,
                onValueChange = {
                    ocrText = it
                    viewModel.saveSetting("lastPaystubOcrText", it)
                },
                label = { Text("On-Device OCR Paystub / W-2 Text (Editable)") },
                placeholder = { Text("e.g. Bi-Weekly Paystub · Regular Pay $3,850.00 · Overtime $420.00 · Net Pay $2,910.00") },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth(),
            )

            if (report.annualizedBaseOnlyGrossDollars > 0.0) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.weight(1f)) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Base-Only Qualifying", style = MaterialTheme.typography.labelSmall)
                            Text(
                                text = "${MoneyFormat.maskableWhole(report.baseOnlyQualifyingMonthlyGrossDollars, privacyBlur)}/mo",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Text(
                                text = "Max Home ~${MoneyFormat.maskableWhole(report.maxHomeBuyingPowerBaseOnlyDollars, privacyBlur)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Emerald500,
                            )
                        }
                    }
                    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.weight(1f)) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("With 24-Mo OT/Bonus", style = MaterialTheme.typography.labelSmall)
                            Text(
                                text = "${MoneyFormat.maskableWhole(report.fullWith24MoVariableMonthlyGrossDollars, privacyBlur)}/mo",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Text(
                                text = "Max Home ~${MoneyFormat.maskableWhole(report.maxHomeBuyingPowerWithVariableDollars, privacyBlur)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Brass500,
                            )
                        }
                    }
                }

                val qualifyingAnnual = if (has24MoHistory) {
                    report.annualizedFullQualifyingGrossDollars
                } else {
                    report.annualizedBaseOnlyGrossDollars
                }
                val monthlyNet = if (report.extractedNetPayDollars > 0.0) {
                    (report.extractedNetPayDollars * report.payPeriodsPerYear) / 12.0
                } else 0.0

                Button(
                    onClick = {
                        viewModel.applyVerifiedPaystubIncomeToGoal(
                            qualifyingAnnualGross = qualifyingAnnual,
                            verifiedMonthlyNetTakeHome = monthlyNet,
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Brass500, contentColor = Emerald950),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Outlined.Verified, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Apply Verified Qualifying Income to House Goal", fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

// 2. Printed / PDF Bank Statement Table OCR Importer Card
@Composable
fun StatementTableOcrImporterCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    var statementText by remember { mutableStateOf("") }
    var deselectedIds by remember { mutableStateOf(setOf<String>()) }
    var scanning by remember { mutableStateOf(false) }
    var scanErr by remember { mutableStateOf("") }

    val parseReport = remember(statementText, state.monthTransactions, state.categories) {
        FlagshipV52Engine.parseBankStatementOcrRows(
            rawStatementText = statementText,
            existingTransactions = state.monthTransactions,
            categories = state.categories,
        )
    }

    val selectedNewRows = parseReport.parsedRows.filter { !it.alreadyExistsInCheckbook && it.rowId !in deselectedIds }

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
                Icon(Icons.Outlined.ReceiptLong, contentDescription = null, tint = Emerald500, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Printed / PDF Bank Statement Table OCR Importer",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = parseReport.statusHeadline,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            MlKitCameraAndGalleryRow(
                busy = scanning,
                onSetBusy = { scanning = it },
                onTextRecognized = { recognized ->
                    statementText = if (statementText.isBlank()) recognized else "$statementText\n$recognized"
                    scanErr = ""
                },
                onError = { scanErr = it },
            )
            if (scanErr.isNotBlank()) {
                Text(scanErr, style = MaterialTheme.typography.labelSmall, color = CoralWarn)
            }

            OutlinedTextField(
                value = statementText,
                onValueChange = { statementText = it },
                label = { Text("Statement Lines (MM/DD/YYYY Merchant Amount)") },
                placeholder = { Text("12/18/2026 GIANT FOOD #6421 94.32\n12/20/2026 WAWA 8042 38.50\n12/24/2026 PAYROLL DIRECT DEP 2,950.00 CR") },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth(),
            )

            parseReport.parsedRows.take(15).forEach { row ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Checkbox(
                                checked = !row.alreadyExistsInCheckbook && row.rowId !in deselectedIds,
                                enabled = !row.alreadyExistsInCheckbook,
                                onCheckedChange = { checked ->
                                    deselectedIds = if (checked) deselectedIds - row.rowId else deselectedIds + row.rowId
                                },
                            )
                            Column {
                                Text(
                                    text = "${row.merchantTitle} · ${MoneyFormat.exactCents(row.amountDollars)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "${row.dateIso} · ${row.txType}${if (row.alreadyExistsInCheckbook) " (Already in Checkbook)" else ""}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (row.alreadyExistsInCheckbook) AmberWarn else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            if (selectedNewRows.isNotEmpty()) {
                Button(
                    onClick = {
                        viewModel.importParsedStatementOcrRows(selectedNewRows)
                        statementText = ""
                        deselectedIds = emptySet()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Import ${selectedNewRows.size} Statement Transaction(s) to Checkbook", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// 3. Instant Offline "Ask My Checkbook" Natural Search Analyst Card
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AskMyCheckbookOfflineAnalystCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val answer = state.offlineCheckbookQueryAnswer
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    var queryInput by remember(state.settings["lastAskCheckbookQuery"]) {
        mutableStateOf(state.settings["lastAskCheckbookQuery"].orEmpty())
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
                Icon(Icons.Outlined.Search, contentDescription = null, tint = Emerald500, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Instant Offline \"Ask My Checkbook\" Analyst",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = "100% local deterministic search — zero cloud servers, zero AI hallucinations.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            OutlinedTextField(
                value = queryInput,
                onValueChange = {
                    queryInput = it
                    viewModel.updateOfflineCheckbookQuery(it)
                },
                label = { Text("Ask your checkbook anything…") },
                placeholder = { Text("e.g. Total at Wawa in 2026, Average PPL Electric, Top 5 merchants") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                answer.suggestedQueries.forEach { sample ->
                    FilterChip(
                        selected = queryInput.equals(sample, ignoreCase = true),
                        onClick = {
                            queryInput = sample
                            viewModel.updateOfflineCheckbookQuery(sample)
                        },
                        label = { Text(sample, style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Emerald500.copy(alpha = 0.13f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(14.dp),
                ) {
                    Text(
                        text = answer.intentLabel.uppercase(Locale.US),
                        style = MaterialTheme.typography.labelSmall,
                        color = Emerald500,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = if (privacyBlur) "•••••• (${answer.matchedTransactionCount} entries)" else answer.headlineAnswer,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = answer.detailExplanation,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            answer.topMatchedRows.forEach { row ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(row.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            Text("${row.dateIso} · ${row.categoryName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(
                            text = MoneyFormat.maskableCents(row.amountDollars, privacyBlur),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                }
            }
        }
    }
}

// 4. PA Seller's Property Disclosure OCR Red-Flag Highlighter Card
@Composable
fun PaSellerDisclosureOcrRedFlagCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val report = state.paSellerDisclosureOcrReport
    var disclosureText by remember(state.settings["lastPaDisclosureOcrText"]) {
        mutableStateOf(state.settings["lastPaDisclosureOcrText"].orEmpty())
    }
    var scanning by remember { mutableStateOf(false) }
    var scanErr by remember { mutableStateOf("") }

    val badgeTone = when (report.riskGrade) {
        "HIGH_RISK_INSPECT" -> CoralWarn
        "MODERATE_FOLLOWUP" -> AmberWarn
        "CLEAN_SCAN" -> Emerald500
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
                    Icon(Icons.Outlined.Gavel, contentDescription = null, tint = badgeTone, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "PA Seller Disclosure OCR Red-Flag Scanner",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
                Surface(shape = RoundedCornerShape(999.dp), color = badgeTone.copy(alpha = 0.16f)) {
                    Text(
                        text = report.riskBadgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeTone,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Text(
                text = report.statusHeadline,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            MlKitCameraAndGalleryRow(
                busy = scanning,
                onSetBusy = { scanning = it },
                onTextRecognized = { recognized ->
                    val merged = if (disclosureText.isBlank()) recognized else "$disclosureText\n$recognized"
                    disclosureText = merged
                    scanErr = ""
                    viewModel.saveSetting("lastPaDisclosureOcrText", merged)
                },
                onError = { scanErr = it },
            )
            if (scanErr.isNotBlank()) {
                Text(scanErr, style = MaterialTheme.typography.labelSmall, color = CoralWarn)
            }

            OutlinedTextField(
                value = disclosureText,
                onValueChange = {
                    disclosureText = it
                    viewModel.saveSetting("lastPaDisclosureOcrText", it)
                },
                label = { Text("PA Seller Disclosure OCR Text (Scan Multiple Pages)") },
                placeholder = { Text("Scan disclosure pages to check for basement seepage, knob-and-tube, buried oil tanks, stucco, septic, radon…") },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth(),
            )

            if (disclosureText.isNotBlank()) {
                OutlinedButton(
                    onClick = {
                        disclosureText = ""
                        viewModel.saveSetting("lastPaDisclosureOcrText", "")
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Clear Scanned Disclosure Pages")
                }
            }

            report.hits.forEach { hit ->
                val hitColor = if (hit.severity == "HIGH") CoralWarn else AmberWarn
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = hitColor.copy(alpha = 0.11f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(12.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = hitColor, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "[${hit.severity}] ${hit.categoryTitle} (\"${hit.matchedKeyword}\")",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = hitColor,
                            )
                        }
                        Text(hit.contextSnippet, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = "PA Action: ${hit.recommendedPaInspectionAction}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

// 5. Weekly Deterministic "3 Smart Moves" Briefing Card
@Composable
fun WeeklyThreeSmartMovesBriefingCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val report = state.weeklyThreeSmartMovesReport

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
                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = Brass500, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Weekly \"3 Smart Moves\" Deterministic Briefing",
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

            report.moves.forEach { move ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "#${move.rank} · ${move.title}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                            )
                            Surface(shape = RoundedCornerShape(999.dp), color = Emerald500.copy(alpha = 0.14f)) {
                                Text(
                                    text = move.impactLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Emerald500,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }
                        Text(
                            text = move.detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FilledTonalButton(
                            onClick = {
                                if (move.isBuyerTool) {
                                    viewModel.openBuyerTool(move.targetToolKey)
                                } else {
                                    viewModel.openMoneyTool(move.targetToolKey)
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        ) {
                            Text("Open Action Tool →", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

// 6. Trailing-3-Month Category Envelope Auto-Tuner Card
@Composable
fun Trailing3MonthEnvelopeAutoTunerCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val report = state.trailing3MonthAutoTunerReport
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
                Icon(Icons.Outlined.AutoFixHigh, contentDescription = null, tint = Emerald500, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Trailing-3-Month Envelope Auto-Tuner",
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
                Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Locked Home HYSA First", style = MaterialTheme.typography.labelSmall)
                        Text(
                            text = "${MoneyFormat.maskableWhole(report.lockedMonthlyHomeGoalDollars, privacyBlur)}/mo",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Emerald500,
                        )
                    }
                }
                Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Tuned Envelopes Total", style = MaterialTheme.typography.labelSmall)
                        Text(
                            text = "${MoneyFormat.maskableWhole(report.recommendedTotalEnvelopeLimitsDollars, privacyBlur)}/mo",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                }
            }

            HorizontalDivider()
            report.rows.forEach { row ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${row.categoryName} (${row.groupType})",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Current ${MoneyFormat.wholeDollars(row.currentMonthlyLimitDollars)} · 90d Avg ${MoneyFormat.wholeDollars(row.trailing3MoAverageDollars)} -> Tuned ${MoneyFormat.wholeDollars(row.recommendedLimitDollars)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (row.actionTag != "KEEP") {
                            FilledTonalButton(
                                onClick = { viewModel.applySingleAutoTunedCategoryLimit(row.categoryId, row.recommendedLimitDollars) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            ) {
                                Text("Apply", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = Emerald500, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            Button(
                onClick = { viewModel.applyAllAutoTunedCategoryLimits() },
                enabled = report.rows.any { it.actionTag != "KEEP" },
                colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Apply All Auto-Tuned Envelope Limits", fontWeight = FontWeight.Bold)
            }
        }
    }
}
