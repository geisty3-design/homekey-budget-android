package com.geist.homekey.ui.components

import android.content.Intent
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.HomeWork
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Star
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
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.geist.homekey.domain.SingleBuyerPropertyRating
import com.geist.homekey.ui.HomeKeyUiState
import com.geist.homekey.ui.HomeKeyViewModel
import com.geist.homekey.ui.theme.AmberWarn
import com.geist.homekey.ui.theme.Brass500
import com.geist.homekey.ui.theme.CoralWarn
import com.geist.homekey.ui.theme.Emerald500
import com.geist.homekey.ui.theme.Emerald950
import com.geist.homekey.ui.theme.MoneyFormat
import java.util.Locale

// ============================================================================
// WAVE 8 (v5.1.0) — PARTNER / CO-BUYER ALIGNMENT, TOUR SCORECARD & AES VAULT UI
// ============================================================================

// 1. Equitable Household Split Calculator Card (50/50 vs. Net-Income Proportional)
@Composable
fun EquitableHouseholdSplitCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val report = state.equitableHouseholdSplitReport
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"

    var nameAInput by remember(report.buyerANickname) { mutableStateOf(report.buyerANickname) }
    var nameBInput by remember(report.buyerBNickname) { mutableStateOf(report.buyerBNickname) }
    var partnerNetInput by remember(report.buyerBMonthlyNetIncomeDollars) {
        mutableStateOf(String.format(Locale.US, "%.0f", report.buyerBMonthlyNetIncomeDollars))
    }
    var sharedUtilsInput by remember(report.monthlySharedUtilitiesAndBillsDollars) {
        mutableStateOf(String.format(Locale.US, "%.0f", report.monthlySharedUtilitiesAndBillsDollars))
    }
    var customPctAInput by remember(state.settings["householdSplitCustomBuyerAPct"]) {
        mutableStateOf(state.settings["householdSplitCustomBuyerAPct"] ?: "50")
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
                Icon(Icons.Outlined.Group, contentDescription = null, tint = Emerald500, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Equitable Household Split (50/50 vs. Proportional)",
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

            if (report.diamondVaultIsolationConfirmed) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Emerald500.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Diamond-Only Vault Isolation Active: Partner income models shared PITI splits without ever mixing external cash into your Diamond account totals.",
                        style = MaterialTheme.typography.labelSmall,
                        color = Emerald500,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }

            report.options.forEach { opt ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (opt.isSelected) Emerald500.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(opt.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            FilterChip(
                                selected = opt.isSelected,
                                onClick = {
                                    viewModel.updateEquitableHouseholdSplitSettings(
                                        modeKey = opt.modeKey,
                                        buyerANickname = nameAInput,
                                        buyerBNickname = nameBInput,
                                        partnerMonthlyNetIncome = partnerNetInput.toDoubleOrNull() ?: report.buyerBMonthlyNetIncomeDollars,
                                        sharedUtilitiesMonthly = sharedUtilsInput.toDoubleOrNull() ?: report.monthlySharedUtilitiesAndBillsDollars,
                                        customBuyerAPct = customPctAInput.toDoubleOrNull() ?: 50.0,
                                    )
                                },
                                label = { Text(if (opt.isSelected) "Active" else "Select") },
                            )
                        }
                        Text(
                            text = "${report.buyerANickname}: ${MoneyFormat.maskableWhole(opt.buyerAMonthlyDollars, privacyBlur)}/mo (${opt.buyerASharePercent.toInt()}% · ${MoneyFormat.maskableWhole(opt.buyerAPersonalLeftoverDollars, privacyBlur)} personal left)\n" +
                                "${report.buyerBNickname}: ${MoneyFormat.maskableWhole(opt.buyerBMonthlyDollars, privacyBlur)}/mo (${opt.buyerBSharePercent.toInt()}% · ${MoneyFormat.maskableWhole(opt.buyerBPersonalLeftoverDollars, privacyBlur)} personal left)",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }

            HorizontalDivider()
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = nameAInput,
                    onValueChange = { nameAInput = it },
                    label = { Text("Buyer A Name") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = nameBInput,
                    onValueChange = { nameBInput = it },
                    label = { Text("Partner Name") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = partnerNetInput,
                    onValueChange = { partnerNetInput = it },
                    label = { Text("Partner Net ($/mo)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = sharedUtilsInput,
                    onValueChange = { sharedUtilsInput = it },
                    label = { Text("Shared Bills ($/mo)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = customPctAInput,
                    onValueChange = { customPctAInput = it },
                    label = { Text("Custom A %") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(0.8f),
                )
            }
            FilledTonalButton(
                onClick = {
                    viewModel.updateEquitableHouseholdSplitSettings(
                        modeKey = report.selectedModeKey,
                        buyerANickname = nameAInput,
                        buyerBNickname = nameBInput,
                        partnerMonthlyNetIncome = partnerNetInput.toDoubleOrNull() ?: 0.0,
                        sharedUtilitiesMonthly = sharedUtilsInput.toDoubleOrNull() ?: 450.0,
                        customBuyerAPct = customPctAInput.toDoubleOrNull() ?: 50.0,
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Save Partner Split Inputs", fontWeight = FontWeight.Bold)
            }
        }
    }
}

// 2. Dual-Buyer House-Tour Scorecard & Deal-Breaker Alignment Card
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DualBuyerHouseTourScorecardCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val report = state.dualBuyerTourScorecardReport
    var editingPropertyId by remember { mutableStateOf<String?>(null) }
    var editingBuyerSlot by remember { mutableStateOf("A") } // "A" or "B"

    var mustHaves by remember { mutableIntStateOf(4) }
    var yardLot by remember { mutableIntStateOf(4) }
    var layoutSpace by remember { mutableIntStateOf(4) }
    var kitchenBath by remember { mutableIntStateOf(4) }
    var locationSchool by remember { mutableIntStateOf(4) }
    var dealBreaker by remember { mutableStateOf(false) }
    var noteInput by remember { mutableStateOf("") }

    fun loadExistingRating(r: SingleBuyerPropertyRating) {
        mustHaves = if (r.mustHavesStars > 0) r.mustHavesStars else 4
        yardLot = if (r.yardLotStars > 0) r.yardLotStars else 4
        layoutSpace = if (r.layoutSpaceStars > 0) r.layoutSpaceStars else 4
        kitchenBath = if (r.kitchenBathStars > 0) r.kitchenBathStars else 4
        locationSchool = if (r.locationSchoolStars > 0) r.locationSchoolStars else 4
        dealBreaker = r.hasDealBreaker
        noteInput = r.note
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
                Icon(Icons.Outlined.HomeWork, contentDescription = null, tint = Emerald500, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Dual-Buyer House-Tour Scorecard",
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

            report.rows.forEach { row ->
                val badgeColor = when (row.alignmentCode) {
                    "UNANIMOUS_FAVORITE" -> Emerald500
                    "DEAL_BREAKER_VETO" -> CoralWarn
                    "SPLIT_DECISION" -> AmberWarn
                    else -> Brass500
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(row.address, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${MoneyFormat.wholeDollars(row.askingPriceDollars)} · ${report.buyerANickname}: ${row.buyerAScoreOutOf25}/25 · ${report.buyerBNickname}: ${row.buyerBScoreOutOf25}/25",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = badgeColor.copy(alpha = 0.16f),
                            ) {
                                Text(
                                    text = row.alignmentBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = badgeColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(
                                onClick = {
                                    editingPropertyId = row.propertyId
                                    editingBuyerSlot = "A"
                                    loadExistingRating(row.buyerARating)
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Outlined.Star, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Rate as ${report.buyerANickname}", style = MaterialTheme.typography.labelSmall)
                            }
                            FilledTonalButton(
                                onClick = {
                                    editingPropertyId = row.propertyId
                                    editingBuyerSlot = "B"
                                    loadExistingRating(row.buyerBRating)
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Outlined.Star, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Rate as ${report.buyerBNickname}", style = MaterialTheme.typography.labelSmall)
                            }
                        }

                        if (editingPropertyId == row.propertyId) {
                            HorizontalDivider()
                            Text(
                                text = "Scoring for ${if (editingBuyerSlot == "A") report.buyerANickname else report.buyerBNickname}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Emerald500,
                            )
                            TourStarSelectorRow("Must-Haves", mustHaves) { mustHaves = it }
                            TourStarSelectorRow("Yard & Lot", yardLot) { yardLot = it }
                            TourStarSelectorRow("Layout & Space", layoutSpace) { layoutSpace = it }
                            TourStarSelectorRow("Kitchen & Baths", kitchenBath) { kitchenBath = it }
                            TourStarSelectorRow("Location & Schools", locationSchool) { locationSchool = it }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = dealBreaker, onCheckedChange = { dealBreaker = it })
                                Text("Flag Hard Deal-Breaker Veto", style = MaterialTheme.typography.bodySmall, color = CoralWarn, fontWeight = FontWeight.Bold)
                            }
                            OutlinedTextField(
                                value = noteInput,
                                onValueChange = { noteInput = it },
                                label = { Text("Tour Impression / Deal-Breaker Note") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        viewModel.saveDualBuyerPropertyTourRating(
                                            propertyId = row.propertyId,
                                            isBuyerA = editingBuyerSlot == "A",
                                            rating = SingleBuyerPropertyRating(
                                                mustHavesStars = mustHaves,
                                                yardLotStars = yardLot,
                                                layoutSpaceStars = layoutSpace,
                                                kitchenBathStars = kitchenBath,
                                                locationSchoolStars = locationSchool,
                                                hasDealBreaker = dealBreaker,
                                                note = noteInput,
                                            ),
                                        )
                                        editingPropertyId = null
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = Color.White),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text("Save Tour Scorecard", fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(onClick = { editingPropertyId = null }) {
                                    Text("Cancel")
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
private fun TourStarSelectorRow(
    axisLabel: String,
    currentStars: Int,
    onSelect: (Int) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(axisLabel, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            for (s in 1..5) {
                FilterChip(
                    selected = currentStars == s,
                    onClick = { onSelect(s) },
                    label = { Text("$s★", style = MaterialTheme.typography.labelSmall) },
                )
            }
        }
    }
}

// 3. Password-Encrypted .homekey Snapshot & Shortlist Share Card (AES-256-GCM)
@Composable
fun EncryptedVaultAndShortlistShareCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val context = LocalContext.current
    var passwordInput by remember { mutableStateOf("") }
    var bundleMode by remember { mutableStateOf("SHORTLIST") } // "SHORTLIST" | "FULL_VAULT"
    var pasteEncryptedInput by remember { mutableStateOf("") }
    var showImportSection by remember { mutableStateOf(false) }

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
                Icon(Icons.Outlined.Lock, contentDescription = null, tint = Emerald500, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "AES-256 Encrypted .homekey Snapshot & Share",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = "PBKDF2 (120k iter) + AES-256-GCM local encryption for Quick Share or Google Drive — zero cloud servers.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = bundleMode == "SHORTLIST",
                    onClick = { bundleMode = "SHORTLIST" },
                    label = { Text("Saved Homes & Tour Scores") },
                )
                FilterChip(
                    selected = bundleMode == "FULL_VAULT",
                    onClick = { bundleMode = "FULL_VAULT" },
                    label = { Text("Full Vault Snapshot") },
                )
            }

            OutlinedTextField(
                value = passwordInput,
                onValueChange = { passwordInput = it },
                label = { Text("Encryption Password (4+ chars)") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        viewModel.exportEncryptedHomeKeyBundle(
                            includeFullVault = bundleMode == "FULL_VAULT",
                            password = passwordInput,
                        ) { armoredText, subjectTitle ->
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, subjectTitle)
                                putExtra(Intent.EXTRA_TEXT, armoredText)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Share Encrypted .homekey Bundle"))
                        }
                    },
                    enabled = passwordInput.length >= 4,
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = Color.White),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Encrypt & Share", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(onClick = { showImportSection = !showImportSection }) {
                    Text(if (showImportSection) "Hide Import" else "Import Bundle")
                }
            }

            if (showImportSection) {
                HorizontalDivider()
                OutlinedTextField(
                    value = pasteEncryptedInput,
                    onValueChange = { pasteEncryptedInput = it },
                    label = { Text("Paste HOMEKEY_AES256GCM_V1:... bundle") },
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                )
                FilledTonalButton(
                    onClick = {
                        viewModel.importEncryptedHomeKeyBundle(
                            armoredBundle = pasteEncryptedInput,
                            password = passwordInput,
                        )
                        pasteEncryptedInput = ""
                    },
                    enabled = passwordInput.length >= 4 && pasteEncryptedInput.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Decrypt & Merge Into Local Vault", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// 4. Family Gift & Donor Documentation Tracker Card
@Composable
fun FamilyGiftDocumentationCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val report = state.familyGiftReport
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"

    var donorNameInput by remember { mutableStateOf("") }
    var relationshipInput by remember { mutableStateOf("Parent") }
    var pledgedInput by remember { mutableStateOf("") }
    var transferredInput by remember { mutableStateOf("") }
    var loanRuleType by remember { mutableStateOf("CONVENTIONAL") }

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
                Icon(Icons.Outlined.CardGiftcard, contentDescription = null, tint = Emerald500, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Family Gift & Underwriter Paper-Trail Tracker",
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

            if (report.rows.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.weight(1f)) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Pledged Total", style = MaterialTheme.typography.labelSmall)
                            Text(MoneyFormat.maskableWhole(report.totalPledgedDollars, privacyBlur), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.weight(1f)) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Underwriter-Cleared", style = MaterialTheme.typography.labelSmall)
                            Text(MoneyFormat.maskableWhole(report.underwritingReadyDollars, privacyBlur), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = Emerald500)
                        }
                    }
                }
            }

            report.rows.forEach { item ->
                val rec = item.record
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${rec.donorName} (${rec.relationship}) · ${rec.loanRuleType}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "Pledged ${MoneyFormat.maskableWhole(rec.pledgedDollars, privacyBlur)} · Transferred ${MoneyFormat.maskableWhole(rec.transferredDollars, privacyBlur)}",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                            IconButton(
                                onClick = { viewModel.deleteFamilyGiftRecord(rec.id) },
                                modifier = Modifier.size(28.dp),
                            ) {
                                Icon(Icons.Outlined.Delete, contentDescription = "Delete", modifier = Modifier.size(16.dp))
                            }
                        }

                        Text(
                            text = item.missingStepsSummary,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (item.isFullyDocumentedForUnderwriting) Emerald500 else AmberWarn,
                            fontWeight = FontWeight.Bold,
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = rec.giftLetterSigned,
                                onClick = { viewModel.toggleFamilyGiftChecklistStep(rec.id, "LETTER") },
                                label = { Text("Gift Letter", style = MaterialTheme.typography.labelSmall) },
                            )
                            FilterChip(
                                selected = rec.wireOrCheckReceiptSaved,
                                onClick = { viewModel.toggleFamilyGiftChecklistStep(rec.id, "RECEIPT") },
                                label = { Text("Wire Receipt", style = MaterialTheme.typography.labelSmall) },
                            )
                            if (rec.loanRuleType == "FHA_PHFA") {
                                FilterChip(
                                    selected = rec.donorBankStatementVerified,
                                    onClick = { viewModel.toggleFamilyGiftChecklistStep(rec.id, "DONOR_STMT") },
                                    label = { Text("Donor Stmt", style = MaterialTheme.typography.labelSmall) },
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider()
            Text("Log Family Gift Pledge / Transfer", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = loanRuleType == "CONVENTIONAL",
                    onClick = { loanRuleType = "CONVENTIONAL" },
                    label = { Text("Conventional Rules") },
                )
                FilterChip(
                    selected = loanRuleType == "FHA_PHFA",
                    onClick = { loanRuleType = "FHA_PHFA" },
                    label = { Text("FHA / PHFA Rules") },
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = donorNameInput,
                    onValueChange = { donorNameInput = it },
                    label = { Text("Donor Name") },
                    singleLine = true,
                    modifier = Modifier.weight(1.2f),
                )
                OutlinedTextField(
                    value = relationshipInput,
                    onValueChange = { relationshipInput = it },
                    label = { Text("Relation") },
                    singleLine = true,
                    modifier = Modifier.weight(0.9f),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = pledgedInput,
                    onValueChange = { pledgedInput = it },
                    label = { Text("Pledged ($)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = transferredInput,
                    onValueChange = { transferredInput = it },
                    label = { Text("Transferred ($)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
            Button(
                onClick = {
                    val pledged = pledgedInput.toDoubleOrNull() ?: 0.0
                    if (donorNameInput.isNotBlank() && pledged > 0.0) {
                        viewModel.addFamilyGiftRecord(
                            donorName = donorNameInput,
                            relationship = relationshipInput,
                            pledgedDollars = pledged,
                            transferredDollars = transferredInput.toDoubleOrNull() ?: 0.0,
                            loanRuleType = loanRuleType,
                        )
                        donorNameInput = ""
                        pledgedInput = ""
                        transferredInput = ""
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Add Gift Record", fontWeight = FontWeight.Bold)
            }
        }
    }
}

// 5. 3-Minute Monthly "Money & House Check-In" Guided Review Card
@Composable
fun MonthlyGuidedCheckInCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val report = state.monthlyGuidedCheckInReport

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
                Icon(Icons.Outlined.FactCheck, contentDescription = null, tint = Emerald500, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "3-Minute Monthly Money & House Check-In (${report.selectedMonthKey})",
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

            listOf(
                report.cashFlowWinStepSummary to Emerald500,
                report.categoryDriftStepSummary to if (report.topDriftDeltaDollars > 1.0) AmberWarn else Emerald500,
                report.nextMonthSingleActionPrompt to Brass500,
            ).forEach { (stepText, accent) ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = accent.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stepText,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            Button(
                onClick = { viewModel.toggleMonthlyGuidedCheckInComplete(report.selectedMonthKey) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (report.isCompletedForMonth) Brass500 else Emerald500,
                    contentColor = if (report.isCompletedForMonth) Emerald950 else Color.White,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (report.isCompletedForMonth) {
                        "Completed for ${report.selectedMonthKey} (Tap to Reopen)"
                    } else {
                        "Complete 3-Minute ${report.selectedMonthKey} Check-In"
                    },
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

// 6. Privacy-Safe Milestone Victory Cards (% Only — Zero Dollar Amounts)
@Composable
fun PrivacySafeMilestoneVictoryCard(
    state: HomeKeyUiState,
) {
    val context = LocalContext.current
    val report = state.privacySafeMilestoneReport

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
                Icon(Icons.Outlined.EmojiEvents, contentDescription = null, tint = Brass500, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Privacy-Safe Milestone Victory Cards",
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
                progress = { (report.overallProgressPercent / 100f).coerceIn(0.02f, 1f) },
                color = Emerald500,
                trackColor = Emerald500.copy(alpha = 0.16f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp),
            )

            report.milestones.forEach { badge ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (badge.isUnlocked) Emerald500.copy(alpha = 0.13f) else MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = if (badge.isUnlocked) Icons.Outlined.CheckCircle else Icons.Outlined.WarningAmber,
                                contentDescription = null,
                                tint = if (badge.isUnlocked) Emerald500 else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(badge.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    text = if (badge.isUnlocked) "Unlocked · $0 balances shown" else "Target ${badge.thresholdPercent}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        if (badge.isUnlocked) {
                            FilledTonalButton(
                                onClick = {
                                    val send = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, badge.shareablePrivacySafeText)
                                    }
                                    context.startActivity(Intent.createChooser(send, "Share Privacy-Safe Victory Card"))
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            ) {
                                Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Share %", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
