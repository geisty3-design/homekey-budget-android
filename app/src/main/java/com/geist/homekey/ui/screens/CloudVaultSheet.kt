package com.geist.homekey.ui.screens

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FolderSpecial
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.geist.homekey.BuildConfig
import com.geist.homekey.ui.HomeKeyUiState
import com.geist.homekey.ui.HomeKeyViewModel
import com.geist.homekey.ui.theme.CoralWarn
import com.geist.homekey.ui.theme.Emerald500

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CloudVaultSheet(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val activity = context as? Activity

    var googleEmail by remember {
        mutableStateOf(state.settings["defaultGoogleEmail"] ?: "geisty3@gmail.com")
    }
    var customEndpoint by remember {
        mutableStateOf(state.settings["customSyncEndpointUrl"].orEmpty())
    }
    var customToken by remember {
        mutableStateOf(state.settings["customSyncBearerToken"].orEmpty())
    }

    val linkDriveFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) viewModel.bindPersistedGoogleDriveFile(uri)
    }

    val openDriveFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.restoreFromPersistedDriveFile(uri)
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) viewModel.exportFileToUri(uri, asCsv = true)
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) viewModel.exportFileToUri(uri, asCsv = false)
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
        ) {
            Text(
                text = "Online & Offline Cloud Vault",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
            )
            Text(
                text = if (state.isOnline) {
                    "Pixel 10 Pro XL is ONLINE · ${state.settings["lastCloudSyncStatus"].orEmpty()}"
                } else {
                    "Pixel 10 Pro XL is OFFLINE · All changes are safely stored in Room SQLite (${state.pendingOfflineSyncCount} queued for auto-sync when Wi-Fi/5G returns)."
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (state.isOnline) Emerald500 else MaterialTheme.colorScheme.onSurfaceVariant,
            )

            // 1. Recommended Zero-Setup Pixel Google Drive Live Sync
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.FolderSpecial, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Pixel Google Drive Auto-Sync (Zero Setup)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    val hasLinkedDrive = !state.settings["persistedDriveUri"].isNullOrBlank()
                    Text(
                        text = if (hasLinkedDrive) {
                            "Active! Every budget edit & house deposit auto-saves to your linked Google Drive vault file and syncs online automatically."
                        } else {
                            "Pick your Google Drive folder in the Pixel file picker once — HomeKey will auto-save offline & sync to Drive whenever online."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Button(
                            onClick = { linkDriveFileLauncher.launch("homekey-budget-vault.json") },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Outlined.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(if (hasLinkedDrive) "Relink File" else "Link Drive File")
                        }
                        FilledTonalButton(
                            onClick = { openDriveFileLauncher.launch(arrayOf("application/json", "*/*")) },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Restore File")
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { viewModel.syncNowToAllConnectedClouds(manual = true) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Outlined.CloudSync, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Sync Now (${state.pendingOfflineSyncCount} pending)")
                    }
                }
            }

            // 2. Direct Google Account Drive API v3 & Custom Cloud Server
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Direct Google Account & Cloud API Sync",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = googleEmail,
                        onValueChange = {
                            googleEmail = it
                            viewModel.saveSetting("defaultGoogleEmail", it)
                        },
                        label = { Text("Pixel Google Account Email") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        FilledTonalButton(
                            onClick = {
                                if (activity != null) {
                                    viewModel.authorizePixelGoogleAccount(activity, googleEmail)
                                }
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Connect Drive API")
                        }
                        OutlinedButton(
                            onClick = { viewModel.pullFromOAuthGoogleDrive() },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Pull from Drive")
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = customEndpoint,
                        onValueChange = {
                            customEndpoint = it
                            viewModel.saveSetting("customSyncEndpointUrl", it)
                        },
                        label = { Text("Optional HTTPS Cloud Vault URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (customEndpoint.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(
                            value = customToken,
                            onValueChange = {
                                customToken = it
                                viewModel.saveSetting("customSyncBearerToken", it)
                            },
                            label = { Text("Optional Bearer Token") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        TextButton(onClick = { viewModel.pullFromCustomEndpoint() }) {
                            Text("Pull from HTTPS Cloud URL")
                        }
                    }
                }
            }

            // 3. Spreadsheet CSV Export, Theme & Data Reset
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Pixel Display, Spreadsheets & Data Slate",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(8.dp))

                    val curTheme = state.settings["theme"] ?: "system"
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("system" to "Auto", "dark" to "OLED Dark", "light" to "Light").forEach { (k, lbl) ->
                            FilterChip(
                                selected = curTheme == k,
                                onClick = { viewModel.saveSetting("theme", k) },
                                label = { Text(lbl) },
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Pixel Material You Wallpaper Colors", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = state.settings["dynamicColor"] == "true",
                            onCheckedChange = { viewModel.saveSetting("dynamicColor", it.toString()) },
                        )
                    }

                    Spacer(Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        FilledTonalButton(
                            onClick = { exportCsvLauncher.launch("homekey-budget-export.csv") },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Export CSV")
                        }
                        FilledTonalButton(
                            onClick = { exportJsonLauncher.launch("homekey-backup.json") },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Export JSON")
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        TextButton(onClick = { viewModel.resetToZeroFreshSlate() }) {
                            Text("Start Fresh ($0 Slate)", color = CoralWarn)
                        }
                        TextButton(onClick = { viewModel.reloadSampleBlueprint() }) {
                            Text("Load $425k Sample")
                        }
                    }
                }
            }

            // 4. In-App GitHub Release Auto-Updater
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column {
                            Text(
                                text = "HomeKey Budget v${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Pixel 10 Pro XL Native Build",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        OutlinedButton(
                            onClick = { viewModel.checkForAppUpdate() },
                            enabled = !state.cloudState.updateChecking,
                        ) {
                            Icon(Icons.Outlined.SystemUpdate, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(if (state.cloudState.updateChecking) "Checking..." else "Check Update")
                        }
                    }

                    val rel = state.cloudState.latestRelease
                    if (rel != null && rel.isNewer && rel.apkDownloadUrl.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = { viewModel.downloadAndInstallUpdate(rel) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Download & Install ${rel.tagName}")
                        }
                    }
                    state.cloudState.updateDownloadProgress?.let { pct ->
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { pct / 100f },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            Spacer(Modifier.height(28.dp))
        }
    }
}
