package com.geist.homekey.ui.components

import android.Manifest
import android.os.Build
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.geist.homekey.autopilot.SetAsideReminderScheduler
import com.geist.homekey.ui.HomeKeyUiState
import com.geist.homekey.ui.HomeKeyViewModel
import com.geist.homekey.ui.theme.Emerald500

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SetAsideReminderCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
    onSetAsideNow: () -> Unit,
) {
    val context = LocalContext.current
    val enabled = state.settings["setAsideAlertEnabled"] == "true"
    val frequency = state.settings["setAsideFrequency"] ?: "PAYDAY"
    val hour = state.settings["setAsideHour"]?.toIntOrNull() ?: 9
    val amountMode = state.settings["setAsideAmountMode"] ?: "AUTO"
    var customAmountText by remember(state.settings["setAsideCustomAmount"]) {
        mutableStateOf(state.settings["setAsideCustomAmount"]?.takeIf { it.isNotBlank() } ?: "500")
    }

    var pendingTestAfterPerm by remember { mutableStateOf(false) }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.configureSetAsideReminder(
                enabled = true,
                frequency = frequency,
                hourOfDay = hour,
                amountMode = amountMode,
                customAmount = customAmountText.toDoubleOrNull() ?: 500.0,
            )
            if (pendingTestAfterPerm) {
                pendingTestAfterPerm = false
                viewModel.sendTestSetAsideReminder()
            }
        } else {
            pendingTestAfterPerm = false
        }
    }

    fun applyConfig(
        newEnabled: Boolean = enabled,
        newFreq: String = frequency,
        newHour: Int = hour,
        newMode: String = amountMode,
        newCustom: Double = customAmountText.toDoubleOrNull() ?: 500.0,
    ) {
        if (newEnabled &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !SetAsideReminderScheduler.hasNotificationPermission(context)
        ) {
            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            return
        }
        viewModel.configureSetAsideReminder(
            enabled = newEnabled,
            frequency = newFreq,
            hourOfDay = newHour,
            amountMode = newMode,
            customAmount = newCustom,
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.NotificationsActive,
                        contentDescription = null,
                        tint = Emerald500,
                        modifier = Modifier.size(21.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Set-Aside Reminders",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = if (enabled) "Automatic alerts active on this Pixel" else "Get nudged to put money toward your home",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Switch(
                    checked = enabled,
                    onCheckedChange = { applyConfig(newEnabled = it) },
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                listOf(
                    "PAYDAY" to "1st & 15th",
                    "WEEKLY" to "Fridays",
                    "MONTHLY" to "1st of Month",
                ).forEach { (key, label) ->
                    FilterChip(
                        selected = frequency == key,
                        onClick = { applyConfig(newEnabled = true, newFreq = key) },
                        label = { Text(label) },
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                listOf(
                    9 to "9:00 AM",
                    12 to "12:00 PM",
                    18 to "6:00 PM",
                ).forEach { (h, label) ->
                    FilterChip(
                        selected = hour == h,
                        onClick = { applyConfig(newEnabled = true, newHour = h) },
                        label = { Text(label) },
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                FilterChip(
                    selected = amountMode == "AUTO",
                    onClick = { applyConfig(newMode = "AUTO") },
                    label = { Text("Smart amount (after bills)") },
                )
                FilterChip(
                    selected = amountMode == "CUSTOM",
                    onClick = { applyConfig(newMode = "CUSTOM") },
                    label = { Text("Fixed $") },
                )
            }

            if (amountMode == "CUSTOM") {
                OutlinedTextField(
                    value = customAmountText,
                    onValueChange = {
                        customAmountText = it
                        val parsed = it.toDoubleOrNull()
                        if (parsed != null && parsed > 0.0) {
                            applyConfig(newMode = "CUSTOM", newCustom = parsed)
                        }
                    },
                    label = { Text("Reminder amount ($)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                FilledTonalButton(
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            !SetAsideReminderScheduler.hasNotificationPermission(context)
                        ) {
                            pendingTestAfterPerm = true
                            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            viewModel.sendTestSetAsideReminder()
                        }
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Test Alert")
                }
                Button(
                    onClick = onSetAsideNow,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Emerald500,
                        contentColor = Color.White,
                    ),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Outlined.Savings, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Set Aside Now")
                }
            }

            val dupGuardEnabled = state.settings["guardrailDuplicateAlertEnabled"] != "false"
            val cushionGuardEnabled = state.settings["guardrailLowCushionAlertEnabled"] != "false"

            androidx.compose.material3.HorizontalDivider(modifier = Modifier.padding(top = 4.dp))

            Text(
                text = "Smart Background Guardrails (Opt-In Only When Needed)",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
            )

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("48-Hour Duplicate-Charge Alert", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = "Ping only if an identical merchant + amount posts twice within 48 hrs",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = dupGuardEnabled,
                    onCheckedChange = { checked ->
                        if (checked &&
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            !SetAsideReminderScheduler.hasNotificationPermission(context)
                        ) {
                            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        viewModel.updateSmartGuardrailToggles(
                            duplicateAlertsEnabled = checked,
                            lowCushionAlertsEnabled = cushionGuardEnabled,
                        )
                    },
                )
            }

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("5-Day Low-Cushion Bill Warning", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = "Ping only if a bill due within 5 days dips Checking under $250",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = cushionGuardEnabled,
                    onCheckedChange = { checked ->
                        if (checked &&
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            !SetAsideReminderScheduler.hasNotificationPermission(context)
                        ) {
                            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        viewModel.updateSmartGuardrailToggles(
                            duplicateAlertsEnabled = dupGuardEnabled,
                            lowCushionAlertsEnabled = checked,
                        )
                    },
                )
            }

            androidx.compose.material3.OutlinedButton(
                onClick = { viewModel.runSmartGuardrailCheckNow() },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Run Guardrail Scan Now")
            }
        }
    }
}
