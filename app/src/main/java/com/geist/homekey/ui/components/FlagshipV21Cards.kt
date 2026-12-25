package com.geist.homekey.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material.icons.outlined.Watch
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.geist.homekey.data.SavedPropertyEntity
import com.geist.homekey.domain.AiMoneyHomeCoachEngine
import com.geist.homekey.domain.HomeBuyerPowerTools
import com.geist.homekey.domain.TourCheckStatus
import com.geist.homekey.ui.HomeKeyUiState
import com.geist.homekey.ui.HomeKeyViewModel
import com.geist.homekey.ui.theme.AmberWarn
import com.geist.homekey.ui.theme.Brass400
import com.geist.homekey.ui.theme.Brass500
import com.geist.homekey.ui.theme.CoralWarn
import com.geist.homekey.ui.theme.Emerald500
import com.geist.homekey.ui.theme.Emerald950
import com.geist.homekey.ui.theme.MoneyFormat
import com.geist.homekey.util.MlKitDocumentScanner
import com.geist.homekey.wear.PhoneWatchSyncServer
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

// ============================================================================
// 1. VIRTUAL BUCKETS INSIDE REAL DIAMOND CASH (Overview & Home Goal)
// ============================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VirtualBucketsCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val vb = state.virtualBuckets
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    var showEditor by remember { mutableStateOf(false) }

    var homeInput by remember(vb.earmarkedHomeDownPayment) {
        mutableStateOf(vb.earmarkedHomeDownPayment.roundToInt().toString())
    }
    var billsInput by remember(vb.earmarkedBillsHoldback) {
        mutableStateOf(vb.earmarkedBillsHoldback.roundToInt().toString())
    }
    var emergencyInput by remember(vb.earmarkedEmergencyCushion) {
        mutableStateOf(vb.earmarkedEmergencyCushion.roundToInt().toString())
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
                        imageVector = Icons.Outlined.AccountBalanceWallet,
                        contentDescription = null,
                        tint = Emerald500,
                        modifier = Modifier.size(21.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Diamond Cash Buckets",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Divide ${MoneyFormat.maskableWhole(vb.totalRealDiamondCash, privacyBlur)} real Diamond cash without separate bank accounts",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                TextButton(onClick = { showEditor = !showEditor }) {
                    Text(if (showEditor) "Done" else "Allocate")
                }
            }

            // Stacked horizontal bar partitioning 100% real Diamond cash
            val total = vb.totalRealDiamondCash.coerceAtLeast(1.0)
            val homeFrac = (vb.earmarkedHomeDownPayment / total).toFloat().coerceIn(0f, 1f)
            val billsFrac = (vb.earmarkedBillsHoldback / total).toFloat().coerceIn(0f, 1f)
            val emergFrac = (vb.earmarkedEmergencyCushion / total).toFloat().coerceIn(0f, 1f)
            val spendFrac = (vb.spendableUnallocatedCash / total).toFloat().coerceIn(0f, 1f)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            ) {
                if (homeFrac > 0.005f) {
                    Box(
                        modifier = Modifier
                            .weight(homeFrac)
                            .fillMaxHeight()
                            .background(Emerald500)
                    )
                }
                if (billsFrac > 0.005f) {
                    Box(
                        modifier = Modifier
                            .weight(billsFrac)
                            .fillMaxHeight()
                            .background(AmberWarn)
                    )
                }
                if (emergFrac > 0.005f) {
                    Box(
                        modifier = Modifier
                            .weight(emergFrac)
                            .fillMaxHeight()
                            .background(Brass500)
                    )
                }
                if (spendFrac > 0.005f) {
                    Box(
                        modifier = Modifier
                            .weight(spendFrac)
                            .fillMaxHeight()
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                BucketPill(
                    label = "Home Goal",
                    amount = MoneyFormat.maskableWhole(vb.earmarkedHomeDownPayment, privacyBlur),
                    accent = Emerald500,
                    modifier = Modifier.weight(1f),
                )
                BucketPill(
                    label = "Bills Hold",
                    amount = MoneyFormat.maskableWhole(vb.earmarkedBillsHoldback, privacyBlur),
                    accent = AmberWarn,
                    modifier = Modifier.weight(1f),
                )
                BucketPill(
                    label = "Emergency",
                    amount = MoneyFormat.maskableWhole(vb.earmarkedEmergencyCushion, privacyBlur),
                    accent = Brass500,
                    modifier = Modifier.weight(1f),
                )
                BucketPill(
                    label = "Spendable",
                    amount = MoneyFormat.maskableWhole(vb.spendableUnallocatedCash, privacyBlur),
                    accent = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
            }

            if (showEditor) {
                HorizontalDivider()
                if (vb.totalRealDiamondCash <= 0.0) {
                    Text(
                        text = "Link your Diamond account above first — buckets only partition real cash sitting in your Diamond account.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        AssistChip(
                            onClick = {
                                val cur = homeInput.toDoubleOrNull() ?: 0.0
                                homeInput = (cur + 100.0).coerceAtMost(vb.totalRealDiamondCash).roundToInt().toString()
                            },
                            label = { Text("+$100 Home") },
                        )
                        AssistChip(
                            onClick = {
                                val cur = homeInput.toDoubleOrNull() ?: 0.0
                                homeInput = (cur + 250.0).coerceAtMost(vb.totalRealDiamondCash).roundToInt().toString()
                            },
                            label = { Text("+$250 Home") },
                        )
                        if (state.billCalendarReport.billsDueNext14Days > 0.0) {
                            AssistChip(
                                onClick = {
                                    billsInput = state.billCalendarReport.billsDueNext14Days
                                        .coerceAtMost(vb.totalRealDiamondCash)
                                        .roundToInt()
                                        .toString()
                                },
                                label = { Text("Hold 14d Bills (${MoneyFormat.wholeDollars(state.billCalendarReport.billsDueNext14Days)})") },
                            )
                        }
                        AssistChip(
                            onClick = {
                                homeInput = "0"
                                billsInput = "0"
                                emergencyInput = "0"
                            },
                            label = { Text("Clear") },
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        OutlinedTextField(
                            value = homeInput,
                            onValueChange = { homeInput = it },
                            label = { Text("Home ($)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = billsInput,
                            onValueChange = { billsInput = it },
                            label = { Text("Bills ($)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = emergencyInput,
                            onValueChange = { emergencyInput = it },
                            label = { Text("Safety ($)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Button(
                        onClick = {
                            viewModel.saveVirtualBucketsAllocation(
                                homeDownPaymentDollars = homeInput.toDoubleOrNull() ?: 0.0,
                                billsHoldbackDollars = billsInput.toDoubleOrNull() ?: 0.0,
                                emergencyCushionDollars = emergencyInput.toDoubleOrNull() ?: 0.0,
                            )
                            showEditor = false
                        },
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Save Bucket Split (Clamped to Real Cash)", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun BucketPill(
    label: String,
    amount: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = amount,
                style = MaterialTheme.typography.labelLarge,
                color = accent,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
            )
        }
    }
}

// ============================================================================
// 2. AI MONEY & HOME COACH + CAMERA SCANNER LAUNCHER CARD (Overview)
// ============================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiCoachAndScannerHubCard(
    onOpenCoachWithPrompt: (String?) -> Unit,
    onOpenScanner: (String) -> Unit,
) {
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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = Brass500,
                        modifier = Modifier.size(21.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Money & Home Coach · OCR Scanner",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Ask questions about your real Diamond ledger or scan receipts & lender quotes",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                AiMoneyHomeCoachEngine.quickPromptChips.take(3).forEach { chip ->
                    AssistChip(
                        onClick = { onOpenCoachWithPrompt(chip) },
                        label = { Text(chip, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Button(
                    onClick = { onOpenCoachWithPrompt(null) },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Ask Coach", maxLines = 1, softWrap = false, fontWeight = FontWeight.Bold)
                }
                FilledTonalButton(
                    onClick = { onOpenScanner("RECEIPT") },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Scan Receipt / LE", maxLines = 1, softWrap = false, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AiMoneyCoachBottomSheet(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
    onDismiss: () -> Unit,
) {
    var questionInput by remember { mutableStateOf("") }
    var showKeyConfig by remember { mutableStateOf(false) }
    var geminiKeyInput by remember(state.settings["geminiApiKey"]) {
        mutableStateOf(state.settings["geminiApiKey"].orEmpty())
    }
    val hasGeminiKey = !state.settings["geminiApiKey"].isNullOrBlank()

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Diamond Money & Home Coach",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = if (hasGeminiKey) "Gemini + On-Device Diamond Vault Mode"
                        else "100% Private On-Device Diamond Analysis",
                        style = MaterialTheme.typography.bodySmall,
                        color = Emerald500,
                    )
                }
                Row {
                    if (state.coachMessages.isNotEmpty()) {
                        TextButton(onClick = { viewModel.clearMoneyCoachHistory() }) {
                            Text("Clear")
                        }
                    }
                    IconButton(onClick = { showKeyConfig = !showKeyConfig }) {
                        Icon(
                            imageVector = Icons.Outlined.Key,
                            contentDescription = "Optional Gemini API Key",
                            tint = if (hasGeminiKey) Brass500 else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (showKeyConfig) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(12.dp),
                    ) {
                        Text(
                            text = "Optional Gemini API Key (Stored Local-Only)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Leave blank to run 100% offline on-device, or paste a Gemini API key for conversational synthesis grounded in your real Diamond summary.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedTextField(
                            value = geminiKeyInput,
                            onValueChange = { geminiKeyInput = it },
                            label = { Text("Gemini API Key") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    viewModel.saveGeminiApiKey(geminiKeyInput)
                                    showKeyConfig = false
                                },
                                shape = CircleShape,
                            ) {
                                Text("Save Key")
                            }
                            if (geminiKeyInput.isNotBlank()) {
                                TextButton(
                                    onClick = {
                                        geminiKeyInput = ""
                                        viewModel.saveGeminiApiKey("")
                                        showKeyConfig = false
                                    }
                                ) {
                                    Text("Use Offline Mode")
                                }
                            }
                        }
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                AiMoneyHomeCoachEngine.quickPromptChips.forEach { prompt ->
                    AssistChip(
                        onClick = { viewModel.askMoneyCoach(prompt) },
                        label = { Text(prompt) },
                    )
                }
            }

            if (state.coachMessages.isEmpty() && !state.coachBusy) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Tap any prompt above or ask anything like \"Can I afford a $385k house?\" or \"Where did my money go this month?\" — every answer comes strictly from your real Diamond accounts and checkbook.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    state.coachMessages.forEach { msg ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (msg.isUser) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(14.dp),
                            ) {
                                Text(
                                    text = msg.sourceBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (msg.isUser) MaterialTheme.colorScheme.onPrimaryContainer else Emerald500,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = msg.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                    }
                    if (state.coachBusy) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(8.dp),
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text("Analyzing your Diamond ledger…", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedTextField(
                    value = questionInput,
                    onValueChange = { questionInput = it },
                    placeholder = { Text("Ask about spending, bills, or a home price…") },
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = {
                        if (questionInput.isNotBlank()) {
                            viewModel.askMoneyCoach(questionInput)
                            questionInput = ""
                        }
                    },
                    enabled = !state.coachBusy && questionInput.isNotBlank(),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Send,
                        contentDescription = "Send",
                        tint = Emerald500,
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

// ============================================================================
// 3. PIXEL BIOMETRIC VAULT LOCK & PIXEL WATCH 4 COMPANION CARD (Overview)
// ============================================================================

@Composable
fun SecurityAndWatchCompanionCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val biometricOn = state.settings["biometricLockEnabled"] == "true"
    val ipLabel = if (state.phoneLanIp.isNotBlank()) {
        "${state.phoneLanIp}:${PhoneWatchSyncServer.LAN_PORT}"
    } else {
        "Wi-Fi port ${PhoneWatchSyncServer.LAN_PORT}"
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
            // Biometric Lock Row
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
                        imageVector = Icons.Outlined.Fingerprint,
                        contentDescription = null,
                        tint = Emerald500,
                        modifier = Modifier.size(21.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Face & Fingerprint Lock",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Require Pixel biometric unlock on launch & after 45s away",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Switch(
                    checked = biometricOn,
                    onCheckedChange = { viewModel.toggleBiometricLock(it) },
                )
            }

            HorizontalDivider()

            // Pixel Watch 4 Companion Sync & Dual Watch OTA Row
            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            var watchOtaBusy by remember { mutableStateOf(false) }
            var watchOtaStatus by remember { mutableStateOf("") }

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
                        imageVector = Icons.Outlined.Watch,
                        contentDescription = null,
                        tint = Brass500,
                        modifier = Modifier.size(21.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Pixel Watch 4 Companion & OTA Relay",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "${state.watchSyncStatusLabel} · Phone IP $ipLabel",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                FilledTonalButton(
                    onClick = {
                        if (watchOtaBusy) return@FilledTonalButton
                        watchOtaBusy = true
                        watchOtaStatus = "Checking GitHub Releases for latest Pixel Watch 4 APK…"
                        scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                            val repo = state.settings["githubRepoSlug"]
                                ?.ifBlank { com.geist.homekey.network.AppUpdater.DEFAULT_REPO }
                                ?: com.geist.homekey.network.AppUpdater.DEFAULT_REPO
                            com.geist.homekey.network.AppUpdater.checkLatestWatchRelease(repo).fold(
                                onSuccess = { info ->
                                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                                        watchOtaStatus = "Downloading Watch ${info.tagName} APK…"
                                    }
                                    val fileName = "Watch-HomeKeyBudget-PixelWatch4-${info.tagName}.apk"
                                    com.geist.homekey.network.AppUpdater.downloadApkToCache(
                                        context = context,
                                        downloadUrl = info.apkDownloadUrl,
                                        targetFilename = fileName,
                                        onProgress = { pct ->
                                            scope.launch(kotlinx.coroutines.Dispatchers.Main) {
                                                watchOtaStatus = "Downloading Watch ${info.tagName} APK ($pct%)…"
                                            }
                                        },
                                    ).fold(
                                        onSuccess = { apkFile ->
                                            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                                                watchOtaBusy = false
                                                watchOtaStatus = "Ready: ${info.tagName} Watch APK cached for Wi-Fi OTA & shared!"
                                                com.geist.homekey.network.AppUpdater.shareDownloadedWatchApkToWearInstaller(
                                                    context = context,
                                                    apkFile = apkFile,
                                                    tagName = info.tagName,
                                                )
                                            }
                                        },
                                        onFailure = { dlErr ->
                                            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                                                watchOtaBusy = false
                                                watchOtaStatus = "Watch APK download failed: ${dlErr.message}"
                                            }
                                        }
                                    )
                                },
                                onFailure = { err ->
                                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                                        watchOtaBusy = false
                                        watchOtaStatus = "Watch release check error: ${err.message}"
                                    }
                                }
                            )
                        }
                    },
                    enabled = !watchOtaBusy,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (watchOtaBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        text = if (watchOtaBusy) "Fetching Watch Update…" else "Download & Push Watch APK (Wear Installer / Wi-Fi)",
                        maxLines = 1,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            if (watchOtaStatus.isNotBlank()) {
                Text(
                    text = watchOtaStatus,
                    style = MaterialTheme.typography.labelSmall,
                    color = Emerald500,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

// ============================================================================
// 4. IN-PERSON HOME TOUR SCORECARD, PHOTOS & REPAIR ESTIMATOR (Saved Homes)
// ============================================================================

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HomeTourScorecardSheet(
    property: SavedPropertyEntity,
    onDismiss: () -> Unit,
    onSaveScorecard: (
        tourPhotoPaths: List<String>,
        checklistMap: Map<String, TourCheckStatus>,
        estimatedRepairCost: Double,
        prosNote: String,
        consNote: String,
    ) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var photoPaths by remember(property.id) {
        mutableStateOf(HomeBuyerPowerTools.parseTourPhotos(property.tourPhotoUris))
    }
    val checklistState = remember(property.id) {
        mutableStateMapOf<String, TourCheckStatus>().apply {
            putAll(HomeBuyerPowerTools.parseTourChecklist(property.tourChecklistCsv))
        }
    }
    var repairCostText by remember(property.id) {
        mutableStateOf(
            if (property.estimatedRepairCost > 0.0) property.estimatedRepairCost.roundToInt().toString() else "0"
        )
    }
    var prosText by remember(property.id) { mutableStateOf(property.prosNote) }
    var consText by remember(property.id) { mutableStateOf(property.consNote) }
    var pendingCaptureUri by remember { mutableStateOf<Uri?>(null) }

    val takePhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { ok ->
        val uri = pendingCaptureUri
        if (ok && uri != null) {
            scope.launch {
                MlKitDocumentScanner.persistMediaCopy(context, uri, prefix = "tour")?.let { saved ->
                    photoPaths = photoPaths + saved
                }
            }
        }
    }

    val pickPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                MlKitDocumentScanner.persistMediaCopy(context, uri, prefix = "tour")?.let { saved ->
                    photoPaths = photoPaths + saved
                }
            }
        }
    }

    val suggestedFlaggedRepairSum = HomeBuyerPowerTools.tourInspectionCatalog
        .filter { checklistState[it.key] == TourCheckStatus.NEEDS_REPAIR }
        .sumOf { it.typicalRepairCost }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Checklist, contentDescription = null, tint = Emerald500)
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Home Tour Scorecard",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = property.address,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // 1. Real Tour Photos Section
            Text(
                text = "Tour Photos (${photoPaths.size}) — First photo becomes card banner",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
            )

            if (photoPaths.isNotEmpty()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                ) {
                    photoPaths.forEachIndexed { idx, path ->
                        Box {
                            LocalStoredPhotoThumbnail(
                                storedPath = path,
                                contentDescription = "Tour photo ${idx + 1}",
                                modifier = Modifier
                                    .size(width = 112.dp, height = 82.dp)
                                    .clip(RoundedCornerShape(14.dp)),
                            )
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.65f),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(4.dp)
                                    .clickable {
                                        photoPaths = photoPaths.filterIndexed { i, _ -> i != idx }
                                    },
                            ) {
                                Text(
                                    text = "✕",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedButton(
                    onClick = {
                        val (_, uri) = MlKitDocumentScanner.createTempCameraCaptureUri(context, "tour")
                        pendingCaptureUri = uri
                        takePhotoLauncher.launch(uri)
                    },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Snap Room / Yard")
                }
                OutlinedButton(
                    onClick = { pickPhotoLauncher.launch("image/*") },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add Photo")
                }
            }

            HorizontalDivider()

            // 2. 10-Point Physical Inspection Checklist
            Text(
                text = "10-Point Walk-Through Checklist",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
            )

            HomeBuyerPowerTools.tourInspectionCatalog.forEach { item ->
                val cur = checklistState[item.key] ?: TourCheckStatus.UNCHECKED
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(12.dp),
                    ) {
                        Text(item.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(item.hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = cur == TourCheckStatus.PASS,
                                onClick = {
                                    checklistState[item.key] =
                                        if (cur == TourCheckStatus.PASS) TourCheckStatus.UNCHECKED else TourCheckStatus.PASS
                                },
                                label = { Text("✓ Good") },
                            )
                            FilterChip(
                                selected = cur == TourCheckStatus.NEEDS_REPAIR,
                                onClick = {
                                    checklistState[item.key] =
                                        if (cur == TourCheckStatus.NEEDS_REPAIR) TourCheckStatus.UNCHECKED else TourCheckStatus.NEEDS_REPAIR
                                },
                                label = {
                                    Text(
                                        if (item.typicalRepairCost > 0) "⚠ Repair (~${MoneyFormat.wholeDollars(item.typicalRepairCost)})"
                                        else "⚠ Issue"
                                    )
                                },
                            )
                        }
                    }
                }
            }

            HorizontalDivider()

            // 3. Estimated Upfront Repair Cost (factored into Cash-to-Close & A+..F Grade)
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "Upfront Repair Budget",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
                if (suggestedFlaggedRepairSum > 0.0) {
                    AssistChip(
                        onClick = { repairCostText = suggestedFlaggedRepairSum.roundToInt().toString() },
                        label = { Text("Use Flagged Est. (${MoneyFormat.wholeDollars(suggestedFlaggedRepairSum)})") },
                    )
                }
            }

            OutlinedTextField(
                value = repairCostText,
                onValueChange = { repairCostText = it },
                label = { Text("Estimated Immediate Repairs ($) — added to Cash-to-Close") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = prosText,
                onValueChange = { prosText = it },
                label = { Text("Tour Pros / Highlights") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = consText,
                onValueChange = { consText = it },
                label = { Text("Tour Watch-Outs / Seller Credit Ask") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Button(
                onClick = {
                    onSaveScorecard(
                        photoPaths,
                        checklistState.toMap(),
                        repairCostText.toDoubleOrNull() ?: 0.0,
                        prosText,
                        consText,
                    )
                    onDismiss()
                },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Brass500,
                    contentColor = Emerald950,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Save Scorecard & Update Home Grade", fontWeight = FontWeight.ExtraBold)
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}
