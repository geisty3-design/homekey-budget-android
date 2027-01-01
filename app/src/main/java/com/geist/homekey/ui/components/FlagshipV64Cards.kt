package com.geist.homekey.ui.components

import android.app.Activity
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.Watch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.unit.dp
import com.geist.homekey.ui.HomeKeyUiState
import com.geist.homekey.ui.HomeKeyViewModel
import com.geist.homekey.ui.theme.AmberWarn
import com.geist.homekey.ui.theme.Brass500
import com.geist.homekey.ui.theme.CoralWarn
import com.geist.homekey.ui.theme.Emerald500
import com.geist.homekey.widget.HomeKeyWidgetProvider
import java.util.Locale

// ============================================================================
// CHAPTER 2 · WAVE 9 (v6.4.0) UI SUITE & SINGLE-TOOL CARDS
// PIXEL 10 PRO XL VOICE QUICK-LOG, 4x1 RIBBON WIDGET, SUNLIGHT & WATCH HAPTICS
// ============================================================================

@Composable
fun Wave9PixelVoiceWidgetWatchSuiteCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        OnDeviceVoiceQuickLogAndAskCard(state = state, viewModel = viewModel)
        ThreeAccountLiveRibbonWidgetCard(state = state)
        OptInClipboardQuickTestCard(state = state, viewModel = viewModel)
        WatchGentleHapticAndSunlightCard(state = state, viewModel = viewModel)
        OfflineVaultIntegrityAuditorCard(state = state, viewModel = viewModel)
    }
}

@Composable
fun OnDeviceVoiceQuickLogAndAskCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val res = state.wave9PixelVoiceWidgetWatch.lastVoiceResult
    var manualTranscript by remember(res.rawTranscript) { mutableStateOf(res.rawTranscript) }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val top = matches?.firstOrNull().orEmpty().trim()
            if (top.isNotBlank()) {
                manualTranscript = top
                viewModel.setLastVoiceTranscript(top)
            }
        }
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(color = Emerald500.copy(alpha = 0.16f), shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = Emerald500, modifier = Modifier.padding(8.dp).size(20.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("On-Device Voice Quick-Log & \"Ask My Checkbook\"", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    Text("Uses Pixel offline speech engine — zero cloud audio upload", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Button(
                onClick = {
                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.US.toLanguageTag())
                        putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                        putExtra(RecognizerIntent.EXTRA_PROMPT, "Say e.g. \"Log 38 dollars at Wawa for gas\" or \"How much is left in Fun?\"")
                    }
                    runCatching { speechLauncher.launch(intent) }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Outlined.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("🎙 Speak Expense or Ask Checkbook (Offline)", fontWeight = FontWeight.ExtraBold)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = manualTranscript,
                    onValueChange = {
                        manualTranscript = it
                        viewModel.setLastVoiceTranscript(it)
                    },
                    label = { Text("Spoken or typed command") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }

            Surface(
                color = (if (res.isReadyToCommitTx) Emerald500 else Brass500).copy(alpha = 0.12f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = res.spokenAnswerText,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                    )
                    if (res.isReadyToCommitTx) {
                        Button(
                            onClick = {
                                viewModel.commitParsedVoiceCommand(res)
                                manualTranscript = ""
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = Color.White),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Confirm & Log to Checkbook Now", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ThreeAccountLiveRibbonWidgetCard(
    state: HomeKeyUiState,
) {
    val context = LocalContext.current
    val ribbon = state.wave9PixelVoiceWidgetWatch.ribbonWidgetModel

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(color = Brass500.copy(alpha = 0.16f), shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Outlined.Apps, contentDescription = null, tint = Brass500, modifier = Modifier.padding(8.dp).size(20.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("4×1 \"3-Account Live Ribbon\" Home-Screen Widget", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    Text("Pin \"HomeKey 3-Account Live Ribbon\" from Pixel Launcher Widgets", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Surface(
                color = Color(0xFF0D291F),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                        Text("1. BILLS", style = MaterialTheme.typography.labelSmall, color = Color(0xFFA7F3D0))
                        Text(ribbon.billsDisplayValue, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = Color.White)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                        Text("2. FUN LEFT", style = MaterialTheme.typography.labelSmall, color = Color(0xFFE9BC62))
                        Text(ribbon.funDisplayValue, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = if (ribbon.funIsWarningOrFrozen) CoralWarn else Color(0xFFE9BC62))
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                        Text("3. SAVE/DEBT", style = MaterialTheme.typography.labelSmall, color = Color(0xFFA7F3D0))
                        Text(ribbon.saveDebtDisplayValue, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = Color(0xFF52B788))
                    }
                }
            }

            FilledTonalButton(
                onClick = { HomeKeyWidgetProvider.refreshAllWidgets(context) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Force-Refresh All 4 Pixel Home-Screen Widgets Now", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun OptInClipboardQuickTestCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val context = LocalContext.current
    val rep = state.wave9PixelVoiceWidgetWatch.clipboardQuickTestReport

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Surface(color = Emerald500.copy(alpha = 0.16f), shape = RoundedCornerShape(12.dp)) {
                        Icon(Icons.Outlined.ContentPaste, contentDescription = null, tint = Emerald500, modifier = Modifier.padding(8.dp).size(20.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("Opt-In Clipboard PA Listing & Rate Tester", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                        Text("Strictly opt-in — reads clipboard only when you tap Test", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Switch(
                    checked = rep.isOptInEnabled,
                    onCheckedChange = { viewModel.setClipboardQuickTestOptIn(it) },
                )
            }

            Text(rep.chipHeadline, style = MaterialTheme.typography.bodySmall)

            if (rep.isOptInEnabled) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    FilledTonalButton(
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            val text = cm?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                            viewModel.inspectOptInClipboardText(text)
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Test Copied Listing / Rate", fontWeight = FontWeight.Bold)
                    }
                    if (rep.detectedKind != "NONE") {
                        Button(
                            onClick = { viewModel.applyClipboardQuickTestToGoal(rep) },
                            colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = Color.White),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Apply to Mortgage Calc", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WatchGentleHapticAndSunlightCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val wave9 = state.wave9PixelVoiceWidgetWatch
    val haptic = wave9.watchHapticEvaluation
    val curTheme = state.settings["theme"] ?: "system"

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(color = Emerald500.copy(alpha = 0.16f), shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Outlined.Watch, contentDescription = null, tint = Emerald500, modifier = Modifier.padding(8.dp).size(20.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Pixel Watch 4 Gentle Haptics & Sunlight Tour Mode", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    Text(haptic.wristBannerMessage, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Pixel Watch 4 Bill-Eve & 85% Fun-Cap Wrist Tick", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                Switch(
                    checked = haptic.watchHapticsEnabled,
                    onCheckedChange = { viewModel.saveSetting("watchGentleHapticsEnabled", it.toString()) },
                )
            }

            Text("Outdoor PA Open-House & Checkout Display Theme (Tabular Numerals):", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "system" to "Auto",
                    "dark" to "OLED Dark",
                    "light" to "Light",
                    "sunlight" to "☀ Sunlight High-Contrast",
                ).forEach { (k, label) ->
                    FilterChip(
                        selected = curTheme == k,
                        onClick = { viewModel.saveSetting("theme", k) },
                        label = { Text(label) },
                    )
                }
            }
        }
    }
}

@Composable
fun OfflineVaultIntegrityAuditorCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val rep = state.wave9PixelVoiceWidgetWatch.vaultIntegrityReport

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(color = Emerald500.copy(alpha = 0.16f), shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Outlined.Verified, contentDescription = null, tint = Emerald500, modifier = Modifier.padding(8.dp).size(20.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Offline SQLite Vault Integrity & Sync-Health Auditor", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    Text(rep.statusHeadline, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            rep.checks.forEach { chk ->
                Surface(
                    color = (if (chk.passed) Emerald500 else AmberWarn).copy(alpha = 0.10f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Icon(
                            imageVector = if (chk.passed) Icons.Outlined.CheckCircle else Icons.Outlined.WarningAmber,
                            contentDescription = null,
                            tint = if (chk.passed) Emerald500 else AmberWarn,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(chk.label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            Text(chk.detail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            FilledTonalButton(
                onClick = { viewModel.runOneTapVaultIntegritySnapshotRefresh() },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Outlined.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Capture Fresh Undo Snapshot & Verify SQLite Vault", fontWeight = FontWeight.Bold)
            }
        }
    }
}
