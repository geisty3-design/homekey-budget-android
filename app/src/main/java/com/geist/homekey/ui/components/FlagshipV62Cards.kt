package com.geist.homekey.ui.components

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Handyman
import androidx.compose.material.icons.outlined.HomeRepairService
import androidx.compose.material.icons.outlined.PhotoLibrary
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
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.geist.homekey.domain.FlagshipV62Engine
import com.geist.homekey.domain.PaAnnualTaxAppealConfig
import com.geist.homekey.domain.PaEnergy25cConfig
import com.geist.homekey.ui.HomeKeyUiState
import com.geist.homekey.ui.HomeKeyViewModel
import com.geist.homekey.ui.theme.AmberWarn
import com.geist.homekey.ui.theme.Brass500
import com.geist.homekey.ui.theme.CoralWarn
import com.geist.homekey.ui.theme.Emerald500
import com.geist.homekey.ui.theme.MoneyFormat
import com.geist.homekey.util.MlKitDocumentScanner
import kotlinx.coroutines.launch
import java.util.Locale

// ============================================================================
// CHAPTER 2 · WAVE 7 (v6.2.0) UI SUITE & SINGLE-TOOL CARDS
// PA HOMEOWNER SEASONAL OPERATIONS, ENERGY EFFICIENCY & CONTRACTOR SHIELD
// ============================================================================

@Composable
fun Wave7PaHomeownerOpsSuiteCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        PaSeasonalMaintenanceChecklistCard(state = state, viewModel = viewModel)
        UtilityWeatherAndLeakDetectorCard(state = state)
        PaContractorBidComparatorCard(state = state, viewModel = viewModel)
        PaEnergy25cAndAct129RoiCard(state = state, viewModel = viewModel)
        HomeInventoryHo3VaultCard(state = state, viewModel = viewModel)
        PaAnnualTaxAppealCheckupCard(state = state, viewModel = viewModel)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PaSeasonalMaintenanceChecklistCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val rep = state.wave7PaHomeownerOps.seasonalMaintReport
    var selectedSeason by remember(rep.currentSeason) { mutableStateOf(rep.currentSeason) }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(color = Emerald500.copy(alpha = 0.16f), shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Outlined.HomeRepairService, contentDescription = null, tint = Emerald500, modifier = Modifier.padding(8.dp).size(20.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("PA 4-Season Preventative Maintenance", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    Text(rep.statusHeadline, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("SPRING", "SUMMER", "FALL", "WINTER").forEach { season ->
                    FilterChip(
                        selected = selectedSeason == season,
                        onClick = { selectedSeason = season },
                        label = { Text(if (season == rep.currentSeason) "$season (Now)" else season) },
                    )
                }
            }

            rep.tasks.filter { it.season == selectedSeason }.forEach { task ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(12.dp),
                    onClick = { viewModel.togglePaSeasonalMaintTask(task.key) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Icon(
                            imageVector = if (task.isCompletedThisYear) Icons.Outlined.CheckBox else Icons.Outlined.CheckBoxOutlineBlank,
                            contentDescription = null,
                            tint = if (task.isCompletedThisYear) Emerald500 else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(task.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            Text("${task.paRiskPreventedNote} · Shields ~${MoneyFormat.wholeDollars(task.estimatedEmergencyAvoidedDollars)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun UtilityWeatherAndLeakDetectorCard(
    state: HomeKeyUiState,
) {
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    val rep = state.wave7PaHomeownerOps.utilityLeakReport

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(color = (if (rep.activeAlertCount > 0) CoralWarn else Emerald500).copy(alpha = 0.16f), shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = if (rep.activeAlertCount > 0) CoralWarn else Emerald500, modifier = Modifier.padding(8.dp).size(20.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("PA Utility Weather-Anomaly & Leak Detector", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    Text(rep.statusHeadline, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            rep.rows.forEach { row ->
                val tint = when (row.anomalyCode) {
                    "WATER_LEAK_ALERT", "HVAC_EFFICIENCY_SPIKE" -> CoralWarn
                    "WATCH" -> AmberWarn
                    else -> Emerald500
                }
                Surface(color = tint.copy(alpha = 0.10f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(12.dp)) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("${row.label} (${row.latestMonthKey})", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            Text("${MoneyFormat.maskableWhole(row.latestSpendDollars, privacyBlur)} vs. ${MoneyFormat.maskableWhole(row.baselineMedianDollars, privacyBlur)} norm", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.ExtraBold, color = tint)
                        }
                        Text(row.diagnosisTip, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PaContractorBidComparatorCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    val rep = state.wave7PaHomeownerOps.contractorBidsReport

    var nameInput by remember { mutableStateOf("") }
    var scopeInput by remember { mutableStateOf("Roof / HVAC / Exterior") }
    var totalBidInput by remember { mutableStateOf("") }
    var depositInput by remember { mutableStateOf("") }
    var hicInput by remember { mutableStateOf("") }
    var hasCoi by remember { mutableStateOf(true) }
    var hasLienWaiver by remember { mutableStateOf(true) }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(color = Brass500.copy(alpha = 0.16f), shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Outlined.Handyman, contentDescription = null, tint = Brass500, modifier = Modifier.padding(8.dp).size(20.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("3-Bid Contractor Comparator & PA HICPA Guardrail", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    Text(rep.statusHeadline, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            rep.evaluatedBids.forEach { b ->
                val accent = if (b.exceedsPaHicpaOneThirdDepositRule) CoralWarn else if (b.isRecommendedSafestValue) Emerald500 else Brass500
                Surface(color = accent.copy(alpha = 0.10f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${b.quote.contractorName} · ${MoneyFormat.maskableWhole(b.quote.totalBidDollars, privacyBlur)}" +
                                        if (b.isRecommendedSafestValue) " ★ SAFEST VALUE" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = accent,
                                )
                                Text(
                                    text = "${b.quote.projectScope} · Deposit ${String.format(Locale.US, "%.0f%%", b.upfrontDepositPercent)} (${MoneyFormat.maskableWhole(b.quote.upfrontDepositDollars, privacyBlur)}) · HIC ${b.quote.paHicRegistrationNumber.ifBlank { "None" }} · Score ${b.safetyScoreOutOf100}/100",
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            }
                            IconButton(onClick = { viewModel.deletePaContractorBid(b.quote.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete bid", modifier = Modifier.size(18.dp))
                            }
                        }
                        b.redFlags.forEach { flag ->
                            Text("⚠ $flag", style = MaterialTheme.typography.labelSmall, color = CoralWarn, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            HorizontalDivider()
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text("Contractor") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = hicInput,
                    onValueChange = { hicInput = it },
                    label = { Text("PA HIC# (PA123456)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = scopeInput,
                    onValueChange = { scopeInput = it },
                    label = { Text("Scope") },
                    singleLine = true,
                    modifier = Modifier.weight(1.1f),
                )
                OutlinedTextField(
                    value = totalBidInput,
                    onValueChange = { totalBidInput = it },
                    label = { Text("Total Bid $") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(0.9f),
                )
                OutlinedTextField(
                    value = depositInput,
                    onValueChange = { depositInput = it },
                    label = { Text("Deposit $") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(0.9f),
                )
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = hasCoi, onClick = { hasCoi = !hasCoi }, label = { Text("COI Insurance Verified") })
                FilterChip(selected = hasLienWaiver, onClick = { hasLienWaiver = !hasLienWaiver }, label = { Text("Final Lien Waiver") })
            }
            FilledTonalButton(
                onClick = {
                    val total = totalBidInput.toDoubleOrNull() ?: return@FilledTonalButton
                    val dep = depositInput.toDoubleOrNull() ?: 0.0
                    if (nameInput.isNotBlank() && total > 0.0) {
                        viewModel.addPaContractorBid(
                            contractorName = nameInput,
                            projectScope = scopeInput,
                            totalBidDollars = total,
                            upfrontDepositDollars = dep,
                            paHicNumber = hicInput,
                            hasCoi = hasCoi,
                            hasLienWaiver = hasLienWaiver,
                        )
                        nameInput = ""
                        totalBidInput = ""
                        depositInput = ""
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Add Contractor Quote & Check PA HICPA Rules", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PaEnergy25cAndAct129RoiCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    val rep = state.wave7PaHomeownerOps.energy25cReport
    val cfg = rep.config

    var costInput by remember(cfg.projectGrossCostDollars) { mutableStateOf(cfg.projectGrossCostDollars.toInt().toString()) }
    var savingsInput by remember(cfg.estimatedMonthlyBillDropDollars) { mutableStateOf(cfg.estimatedMonthlyBillDropDollars.toInt().toString()) }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(color = Emerald500.copy(alpha = 0.16f), shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Outlined.Bolt, contentDescription = null, tint = Emerald500, modifier = Modifier.padding(8.dp).size(20.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Federal 25C (30%) & PA Act 129 Utility Rebate ROI", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    Text(rep.statusHeadline, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    "HEAT_PUMP_HVAC" to "Heat Pump ($2k)",
                    "HEAT_PUMP_WATER_HEATER" to "HP Water Heater ($2k)",
                    "ATTIC_INSULATION_AIR_SEAL" to "Insulation ($1.2k)",
                    "PANEL_200A_UPGRADE" to "200A Panel ($600)",
                    "ENERGY_STAR_WINDOWS" to "Windows ($600)",
                ).forEach { (k, label) ->
                    FilterChip(
                        selected = cfg.upgradeTypeKey == k,
                        onClick = { viewModel.updatePaEnergy25cConfig(cfg.copy(upgradeTypeKey = k)) },
                        label = { Text(label) },
                    )
                }
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("PECO", "PPL", "MET_ED", "DUQUESNE").forEach { util ->
                    FilterChip(
                        selected = cfg.paUtilityProviderKey == util,
                        onClick = { viewModel.updatePaEnergy25cConfig(cfg.copy(paUtilityProviderKey = util)) },
                        label = { Text(util) },
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = costInput,
                    onValueChange = { costInput = it },
                    label = { Text("Project Cost ($)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = savingsInput,
                    onValueChange = { savingsInput = it },
                    label = { Text("Bill Drop ($/mo)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }

            FilledTonalButton(
                onClick = {
                    viewModel.updatePaEnergy25cConfig(
                        cfg.copy(
                            projectGrossCostDollars = costInput.toDoubleOrNull() ?: cfg.projectGrossCostDollars,
                            estimatedMonthlyBillDropDollars = savingsInput.toDoubleOrNull() ?: cfg.estimatedMonthlyBillDropDollars,
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Recalculate 25C + PA Act 129 Payback", fontWeight = FontWeight.Bold)
            }

            Surface(color = Emerald500.copy(alpha = 0.12f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Fed 25C Credit: -${MoneyFormat.maskableWhole(rep.federal25cCredit30PctDollars, privacyBlur)}  ·  ${cfg.paUtilityProviderKey} Rebate: -${MoneyFormat.maskableWhole(rep.paAct129UtilityRebateDollars, privacyBlur)}  ·  Net Cost: ${MoneyFormat.maskableWhole(rep.netOutOfPocketCostDollars, privacyBlur)}  ·  Tax-Free ROI: ${String.format(Locale.US, "%.1f%%", rep.taxFreeAnnualRoiPercent)}/yr",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Emerald500,
                    modifier = Modifier.padding(10.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeInventoryHo3VaultCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    val rep = state.wave7PaHomeownerOps.homeInventoryVaultReport

    var selectedRoom by remember { mutableStateOf(FlagshipV62Engine.INVENTORY_ROOMS.first()) }
    var itemInput by remember { mutableStateOf("") }
    var brandInput by remember { mutableStateOf("") }
    var serialInput by remember { mutableStateOf("") }
    var valueInput by remember { mutableStateOf("") }
    var photoPath by remember { mutableStateOf("") }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                MlKitDocumentScanner.persistMediaCopy(context, uri, prefix = "ho3_inv")?.let { saved ->
                    photoPath = saved
                }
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
                    Icon(Icons.Outlined.Shield, contentDescription = null, tint = Emerald500, modifier = Modifier.padding(8.dp).size(20.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Offline Room-by-Room HO-3 Claim Vault", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    Text(rep.statusHeadline, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FlagshipV62Engine.INVENTORY_ROOMS.forEach { room ->
                    FilterChip(
                        selected = selectedRoom == room,
                        onClick = { selectedRoom = room },
                        label = { Text(room) },
                    )
                }
            }

            rep.items.takeLast(6).forEach { item ->
                Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${item.roomTag} · ${item.itemName}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            Text(
                                text = listOfNotNull(
                                    item.brandModel.takeIf { it.isNotBlank() },
                                    item.serialNumber.takeIf { it.isNotBlank() }?.let { "SN: $it" },
                                    if (item.localPhotoPath.isNotBlank()) "📷 Photo Saved" else null,
                                ).joinToString(" · ").ifBlank { "Purchase Yr ${item.purchaseYear}" },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(MoneyFormat.maskableWhole(item.replacementValueDollars, privacyBlur), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.ExtraBold, color = Emerald500)
                        IconButton(onClick = { viewModel.deleteHomeInventoryVaultItem(item.id) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = itemInput,
                    onValueChange = { itemInput = it },
                    label = { Text("Item (e.g. OLED TV / Sub-Zero)") },
                    singleLine = true,
                    modifier = Modifier.weight(1.2f),
                )
                OutlinedTextField(
                    value = valueInput,
                    onValueChange = { valueInput = it },
                    label = { Text("Value $") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(0.8f),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = brandInput,
                    onValueChange = { brandInput = it },
                    label = { Text("Brand/Model") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = serialInput,
                    onValueChange = { serialInput = it },
                    label = { Text("Serial #") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                FilledTonalButton(
                    onClick = { galleryLauncher.launch("image/*") },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (photoPath.isBlank()) "Attach Photo" else "Photo Ready ✓")
                }
                Button(
                    onClick = {
                        val v = valueInput.toDoubleOrNull() ?: return@Button
                        if (itemInput.isNotBlank() && v > 0.0) {
                            viewModel.addHomeInventoryVaultItem(
                                roomTag = selectedRoom,
                                itemName = itemInput,
                                brandModel = brandInput,
                                serialNumber = serialInput,
                                replacementValueDollars = v,
                                localPhotoPath = photoPath,
                            )
                            itemInput = ""
                            brandInput = ""
                            serialInput = ""
                            valueInput = ""
                            photoPath = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = Color.White),
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Vault Item", fontWeight = FontWeight.Bold)
                }
            }

            if (rep.items.isNotEmpty()) {
                FilledTonalButton(
                    onClick = {
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/csv"
                            putExtra(Intent.EXTRA_SUBJECT, "HomeKey HO-3 Personal Property Claim Ledger")
                            putExtra(Intent.EXTRA_TEXT, rep.claimExportCsvText)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Export HO-3 Inventory CSV"))
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share HO-3 Insurance Claim CSV Ledger", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PaAnnualTaxAppealCheckupCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    val rep = state.wave7PaHomeownerOps.annualTaxAppealReport
    val cfg = rep.config

    var assessedInput by remember(cfg.countyAssessedValueDollars) { mutableStateOf(cfg.countyAssessedValueDollars.toInt().toString()) }
    var compsInput by remember(cfg.estimatedCurrentMarketCompsDollars) { mutableStateOf(cfg.estimatedCurrentMarketCompsDollars.toInt().toString()) }
    var taxInput by remember(cfg.currentAnnualTotalPropertyTaxDollars) { mutableStateOf(cfg.currentAnnualTotalPropertyTaxDollars.toInt().toString()) }

    val verdictTint = when (rep.verdictCode) {
        "APPEAL_STRONG_WIN" -> Emerald500
        "BORDERLINE_WATCH" -> AmberWarn
        else -> Brass500
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(color = verdictTint.copy(alpha = 0.16f), shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Outlined.Gavel, contentDescription = null, tint = verdictTint, modifier = Modifier.padding(8.dp).size(20.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Annual PA County Property-Tax Appeal Checkup", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    Text(rep.statusHeadline, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("MONTGOMERY", "BUCKS", "CHESTER", "DELAWARE", "BERKS", "LEHIGH", "LANCASTER", "ALLEGHENY").forEach { county ->
                    FilterChip(
                        selected = cfg.countyKey == county,
                        onClick = {
                            viewModel.updatePaAnnualTaxAppealConfig(cfg.copy(countyKey = county))
                        },
                        label = { Text(county.lowercase().replaceFirstChar { it.uppercase() }) },
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = assessedInput,
                    onValueChange = { assessedInput = it },
                    label = { Text("County Assessed $") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = compsInput,
                    onValueChange = { compsInput = it },
                    label = { Text("Market Comps $") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = taxInput,
                    onValueChange = { taxInput = it },
                    label = { Text("Annual Tax $") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(0.9f),
                )
            }

            FilledTonalButton(
                onClick = {
                    viewModel.updatePaAnnualTaxAppealConfig(
                        cfg.copy(
                            countyAssessedValueDollars = assessedInput.toDoubleOrNull() ?: cfg.countyAssessedValueDollars,
                            estimatedCurrentMarketCompsDollars = compsInput.toDoubleOrNull() ?: cfg.estimatedCurrentMarketCompsDollars,
                            currentAnnualTotalPropertyTaxDollars = taxInput.toDoubleOrNull() ?: cfg.currentAnnualTotalPropertyTaxDollars,
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Run PA STEB CLR Appeal Check (${String.format(Locale.US, "%.1f%%", rep.effectiveCountyClrPercent)} CLR)", fontWeight = FontWeight.Bold)
            }

            Surface(color = verdictTint.copy(alpha = 0.12f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Implied Market: ${MoneyFormat.maskableWhole(rep.impliedAssessedMarketValueDollars, privacyBlur)}  ·  Est. Savings: ${MoneyFormat.maskableWhole(rep.projectedAnnualTaxSavingsDollars, privacyBlur)}/yr  ·  PA Deadline: ${rep.nextPaAppealDeadlineIso} (${rep.daysUntilAppealDeadline}d)",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = verdictTint,
                    modifier = Modifier.padding(10.dp),
                )
            }
        }
    }
}
