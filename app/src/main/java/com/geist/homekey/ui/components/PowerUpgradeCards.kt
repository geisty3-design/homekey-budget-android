package com.geist.homekey.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.HomeWork
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.geist.homekey.data.SavedPropertyEntity
import com.geist.homekey.domain.PropertyAffordabilityEvaluation
import com.geist.homekey.ui.HomeKeyUiState
import com.geist.homekey.ui.HomeKeyViewModel
import com.geist.homekey.ui.theme.AmberWarn
import com.geist.homekey.ui.theme.Brass400
import com.geist.homekey.ui.theme.Brass500
import com.geist.homekey.ui.theme.CoralWarn
import com.geist.homekey.ui.theme.Emerald500
import com.geist.homekey.ui.theme.Emerald950
import com.geist.homekey.ui.theme.MoneyFormat
import java.time.LocalDate
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

// ============================================================================
// 0. DIAMOND-ONLY MONEY GUARDRAIL SHIELD CARD (Standings Screen)
// ============================================================================

@Composable
fun DiamondGuardrailShieldCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val scope = state.diamondScope
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (scope.diamondOnlyMode) {
                Emerald500.copy(alpha = 0.12f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(16.dp),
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
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = if (scope.diamondOnlyMode) {
                                "Diamond-Only Filter"
                            } else {
                                "Diamond-Only Filter Off"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Text(
                            text = "${scope.eligibleAccounts.size} Diamond account(s) active · ${scope.excludedAccounts.size} excluded",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Switch(
                    checked = scope.diamondOnlyMode,
                    onCheckedChange = { viewModel.toggleDiamondOnlyMode(it) },
                )
            }

            Text(
                text = if (scope.diamondOnlyMode) {
                    "Only your enabled Diamond accounts count toward cash, spending, and savings."
                } else {
                    "All enabled accounts are currently included."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (scope.excludedNonDiamondCashTotal > 0.0) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "${MoneyFormat.wholeDollars(scope.excludedNonDiamondCashTotal)} outside Diamond excluded",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    )
                }
            }
        }
    }
}

// ============================================================================
// 1. SAVED HOMES & AFFORDABILITY GRADER (Home Goal Tab)
// ============================================================================

@Composable
fun ZillowRedfinShortlistSection(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val context = LocalContext.current
    var editingProperty by remember { mutableStateOf<SavedPropertyEntity?>(null) }
    var scorecardProperty by remember { mutableStateOf<SavedPropertyEntity?>(null) }
    var offerPlaybookProperty by remember { mutableStateOf<SavedPropertyEntity?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    // Automatically open pre-filled Save Property dialog when user shares from Zillow / Redfin!
    LaunchedEffect(state.sharedListingDraft) {
        if (state.sharedListingDraft != null) {
            editingProperty = null
            showAddDialog = true
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(16.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Outlined.HomeWork, contentDescription = null, tint = Emerald500)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Saved Homes",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Button(onClick = {
                        editingProperty = null
                        showAddDialog = true
                    }) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add Home")
                    }
                }
                Text(
                    text = "Share any Zillow, Redfin, Realtor.com, or Trulia listing, snap tour photos, run the 10-point scorecard, and build a 3-tier Offer Playbook.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        InstantListingPasteAndShareCard(viewModel = viewModel)

        if (state.evaluatedProperties.isEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "No homes saved yet. Share a listing from Zillow or Redfin, or tap Add Home.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp),
                )
            }
        } else {
            state.evaluatedProperties.forEach { eval ->
                EvaluatedPropertyCard(
                    eval = eval,
                    onEdit = {
                        editingProperty = eval.property
                        showAddDialog = true
                    },
                    onOpenTourScorecard = {
                        scorecardProperty = eval.property
                    },
                    onOpenOfferPlaybook = {
                        offerPlaybookProperty = eval.property
                    },
                    onDelete = { viewModel.deleteSavedProperty(eval.property.id) },
                    onSetPrimaryGoal = { viewModel.promotePropertyToPrimaryGoal(eval.property) },
                    onOpenListing = {
                        if (eval.property.listingUrl.startsWith("http")) {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(eval.property.listingUrl))
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        }
                    },
                    onBookOpenHouseCalendar = {
                        val date = eval.property.openHouseDateIso.ifBlank {
                            LocalDate.now().plusDays(5).toString()
                        }
                        viewModel.addCustomEventToGoogleCalendar(
                            title = "🏡 Open House: ${eval.property.address} (${MoneyFormat.wholeDollars(eval.property.askingPrice)})",
                            description = "HomeKey Grade ${eval.letterGrade} · PITI ${MoneyFormat.wholeDollars(eval.monthlyPitiPlusHoaAndPmi)}/mo · Cash-to-Close ${MoneyFormat.wholeDollars(eval.cashToCloseNeeded)}",
                            dateIso = date,
                            startTime24 = "13:00",
                        )
                    },
                )
            }
        }
    }

    scorecardProperty?.let { targetProp ->
        HomeTourScorecardSheet(
            property = targetProp,
            onDismiss = { scorecardProperty = null },
            onSaveScorecard = { photos, checklistMap, repairCost, pros, cons ->
                viewModel.savePropertyTourScorecard(
                    property = targetProp,
                    tourPhotoPaths = photos,
                    checklistMap = checklistMap,
                    estimatedRepairCost = repairCost,
                    prosNote = pros,
                    consNote = cons,
                )
            },
        )
    }

    offerPlaybookProperty?.let { targetProp ->
        MakeAnOfferPlaybookSheet(
            property = targetProp,
            state = state,
            onDismiss = { offerPlaybookProperty = null },
        )
    }

    if (showAddDialog) {
        SavePropertyListingDialog(
            existing = editingProperty,
            sharedDraft = state.sharedListingDraft,
            onDismiss = {
                showAddDialog = false
                editingProperty = null
                viewModel.clearSharedListingDraft()
            },
            onSave = { id, addr, url, price, tax, hoa, beds, baths, sqft, pros, cons, tourDate, rtMiles, daysWk, heatProfile ->
                viewModel.savePropertyToShortlist(
                    existingId = id,
                    address = addr,
                    listingUrl = url,
                    askingPrice = price,
                    annualPropertyTax = tax,
                    monthlyHoa = hoa,
                    bedrooms = beds,
                    bathrooms = baths,
                    sqft = sqft,
                    prosNote = pros,
                    consNote = cons,
                    openHouseDateIso = tourDate,
                    roundTripCommuteMiles = rtMiles,
                    commuteDaysPerWeek = daysWk,
                    heatingUtilityProfile = heatProfile,
                )
                showAddDialog = false
                editingProperty = null
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EvaluatedPropertyCard(
    eval: PropertyAffordabilityEvaluation,
    onEdit: () -> Unit,
    onOpenTourScorecard: () -> Unit,
    onOpenOfferPlaybook: () -> Unit,
    onDelete: () -> Unit,
    onSetPrimaryGoal: () -> Unit,
    onOpenListing: () -> Unit,
    onBookOpenHouseCalendar: () -> Unit,
) {
    val gradeColor = when (eval.letterGrade) {
        "A+", "A" -> Emerald500
        "B" -> Color(0xFF2E7D32)
        "C" -> AmberWarn
        else -> CoralWarn
    }
    val prop = eval.property

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Shows user's real Tour Photo when present; otherwise a clean modern gradient header (zero stock photos!)
            val headerHeight = if (eval.tourPhotoPaths.isNotEmpty()) 176.dp else 112.dp
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(headerHeight)
            ) {
                if (eval.tourPhotoPaths.isNotEmpty()) {
                    LocalStoredPhotoThumbnail(
                        storedPath = eval.tourPhotoPaths.first(),
                        contentDescription = prop.address,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(headerHeight),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(headerHeight)
                            .background(
                                androidx.compose.ui.graphics.Brush.verticalGradient(
                                    listOf(
                                        Color.Black.copy(alpha = 0.10f),
                                        Color.Transparent,
                                        Emerald950.copy(alpha = 0.84f),
                                    )
                                )
                            )
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(headerHeight)
                            .background(
                                androidx.compose.ui.graphics.Brush.linearGradient(
                                    listOf(
                                        Color(0xFF0F172A),
                                        Color(0xFF1E3A8A),
                                    )
                                )
                            )
                    )
                }
                // Floating Grade Pill + Tour Photo Count
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp),
                ) {
                    Surface(
                        color = gradeColor,
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text(
                            text = eval.letterGrade,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        )
                    }
                    if (eval.tourPhotoPaths.isNotEmpty()) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(10.dp),
                            onClick = onOpenTourScorecard,
                        ) {
                            Text(
                                text = "${eval.tourPhotoPaths.size} Tour Photo${if (eval.tourPhotoPaths.size == 1) "" else "s"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
                // Floating Edit / Delete Actions
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp),
                ) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.48f),
                        shape = CircleShape,
                        onClick = onEdit,
                    ) {
                        Icon(
                            Icons.Outlined.Edit,
                            contentDescription = "Edit",
                            tint = Color.White,
                            modifier = Modifier.padding(7.dp).size(16.dp),
                        )
                    }
                    Surface(
                        color = Color.Black.copy(alpha = 0.48f),
                        shape = CircleShape,
                        onClick = onDelete,
                    ) {
                        Icon(
                            Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete",
                            tint = Color(0xFFFFB4AB),
                            modifier = Modifier.padding(7.dp).size(16.dp),
                        )
                    }
                }
                // Price + Address overlaid cleanly on bottom scrim
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Text(
                        text = MoneyFormat.wholeDollars(prop.askingPrice),
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                    )
                    Text(
                        text = "${prop.address}  ·  ${prop.bedrooms} bd · ${prop.bathrooms} ba · ${prop.sqft} sqft",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.90f),
                    )
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(16.dp),
            ) {
                Text(
                    text = eval.verdictHeadline,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = gradeColor,
                )

                if (eval.tourPassCount > 0 || eval.tourFlagCount > 0 || eval.estimatedRepairCost > 0.0) {
                    Surface(
                        color = if (eval.tourFlagCount > 0) AmberWarn.copy(alpha = 0.14f) else Emerald500.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenTourScorecard() },
                    ) {
                        Text(
                            text = "Tour Scorecard: ${eval.tourPassCount} Good · ${eval.tourFlagCount} Flagged" +
                                (if (eval.estimatedRepairCost > 0.0) " · Est. Repairs ${MoneyFormat.wholeDollars(eval.estimatedRepairCost)}" else ""),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(12.dp),
                    ) {
                        PropertyMetricLine(
                            if (eval.estimatedRepairCost > 0.0) "Cash-to-Close + Repairs" else "Cash-to-Close Needed",
                            MoneyFormat.wholeDollars(eval.cashToCloseNeeded)
                        )
                        PropertyMetricLine(
                            "Diamond Cash Gap",
                            if (eval.diamondCashGap <= 0.5) "$0 — Ready Now!"
                            else "${MoneyFormat.wholeDollars(eval.diamondCashGap)} (${eval.projectedReadyDateLabel})"
                        )
                        PropertyMetricLine(
                            "Est. PITI + HOA + PMI",
                            "${MoneyFormat.wholeDollars(eval.monthlyPitiPlusHoaAndPmi)}/mo (${String.format(Locale.US, "%.1f%%", eval.backEndDtiPercent)} DTI)"
                        )
                        PropertyMetricLine(
                            "True Cost (+1% Maint.)",
                            "${MoneyFormat.wholeDollars(eval.trueMonthlyHomeownerCost)}/mo (" +
                                (if (eval.deltaVsCurrentRent >= 0) "+${MoneyFormat.wholeDollars(eval.deltaVsCurrentRent)}"
                                else "-${MoneyFormat.wholeDollars(abs(eval.deltaVsCurrentRent))}") + " vs. rent)"
                        )
                        PropertyMetricLine(
                            "Utilities + Commute (${eval.heatingProfileLabel.substringBefore(" ")})",
                            "+${MoneyFormat.wholeDollars(eval.monthlyUtilitiesEstimate + eval.monthlyCommuteFuelCost)}/mo → ${MoneyFormat.wholeDollars(eval.allInMonthlyWithCommuteAndUtilities)}/mo all-in"
                        )
                    }
                }

                if (prop.prosNote.isNotBlank() || prop.consNote.isNotBlank()) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        if (prop.prosNote.isNotBlank()) {
                            Text("✓ Pros: ${prop.prosNote}", style = MaterialTheme.typography.bodySmall, color = Emerald500)
                        }
                        if (prop.consNote.isNotBlank()) {
                            Text("⚠ Watch-outs: ${prop.consNote}", style = MaterialTheme.typography.bodySmall, color = AmberWarn)
                        }
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Button(
                        onClick = onOpenOfferPlaybook,
                        colors = ButtonDefaults.buttonColors(containerColor = Brass500, contentColor = Emerald950),
                    ) {
                        Text("Make Offer", fontWeight = FontWeight.ExtraBold)
                    }
                    FilledTonalButton(onClick = onOpenTourScorecard) {
                        Text("Tour Scorecard")
                    }
                    OutlinedButton(onClick = onSetPrimaryGoal) {
                        Text("Set Primary Goal")
                    }
                    OutlinedButton(onClick = onBookOpenHouseCalendar) {
                        Icon(Icons.Outlined.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Tour → Calendar")
                    }
                    if (prop.listingUrl.startsWith("http")) {
                        TextButton(onClick = onOpenListing) {
                            Icon(Icons.Outlined.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Listing")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PropertyMetricLine(label: String, value: String) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SavePropertyListingDialog(
    existing: SavedPropertyEntity?,
    sharedDraft: com.geist.homekey.domain.ParsedSharedListingDraft?,
    onDismiss: () -> Unit,
    onSave: (String?, String, String, Double, Double, Double, Int, Double, Int, String, String, String, Double, Int, String) -> Unit,
) {
    var address by remember(existing, sharedDraft) { mutableStateOf(existing?.address ?: sharedDraft?.address ?: "") }
    var url by remember(existing, sharedDraft) { mutableStateOf(existing?.listingUrl ?: sharedDraft?.listingUrl ?: "") }
    var price by remember(existing, sharedDraft) {
        mutableStateOf(
            existing?.askingPrice?.roundToInt()?.toString()
                ?: sharedDraft?.askingPrice?.roundToInt()?.toString()
                ?: "415000"
        )
    }
    var tax by remember(existing, sharedDraft) {
        mutableStateOf(
            existing?.annualPropertyTax?.takeIf { it > 0 }?.roundToInt()?.toString()
                ?: sharedDraft?.annualPropertyTax?.takeIf { it > 0 }?.roundToInt()?.toString()
                ?: "5800"
        )
    }
    var hoa by remember(existing, sharedDraft) {
        mutableStateOf(
            existing?.monthlyHoa?.roundToInt()?.toString()
                ?: sharedDraft?.monthlyHoa?.roundToInt()?.toString()
                ?: "0"
        )
    }
    var beds by remember(existing, sharedDraft) { mutableStateOf((existing?.bedrooms ?: sharedDraft?.bedrooms ?: 4).toString()) }
    var baths by remember(existing, sharedDraft) { mutableStateOf((existing?.bathrooms ?: sharedDraft?.bathrooms ?: 2.5).toString()) }
    var sqft by remember(existing, sharedDraft) { mutableStateOf((existing?.sqft ?: sharedDraft?.sqft ?: 2100).toString()) }
    var pros by remember(existing) { mutableStateOf(existing?.prosNote.orEmpty()) }
    var cons by remember(existing) { mutableStateOf(existing?.consNote.orEmpty()) }
    var tourDate by remember(existing) {
        mutableStateOf(existing?.openHouseDateIso?.ifBlank { LocalDate.now().plusDays(6).toString() }
            ?: LocalDate.now().plusDays(6).toString())
    }
    var rtCommuteMiles by remember(existing) {
        mutableStateOf((existing?.roundTripCommuteMiles ?: 0.0).roundToInt().toString())
    }
    var commuteDays by remember(existing) {
        mutableStateOf((existing?.commuteDaysPerWeek ?: 5).toString())
    }
    var heatingProfile by remember(existing) {
        mutableStateOf(existing?.heatingUtilityProfile?.ifBlank { "NATURAL_GAS" } ?: "NATURAL_GAS")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = when {
                    sharedDraft != null -> "Save ${sharedDraft.sourcePortal} Listing"
                    existing != null -> "Edit Shortlisted Home"
                    else -> "Add Home to Shortlist"
                },
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .height(410.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Street Address & Town") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = price,
                        onValueChange = { price = it },
                        label = { Text("Asking Price ($)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = tax,
                        onValueChange = { tax = it },
                        label = { Text("Annual Tax ($)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = hoa,
                        onValueChange = { hoa = it },
                        label = { Text("HOA ($/mo)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = sqft,
                        onValueChange = { sqft = it },
                        label = { Text("Sq Ft") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = beds,
                        onValueChange = { beds = it },
                        label = { Text("Beds") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = baths,
                        onValueChange = { baths = it },
                        label = { Text("Baths") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = rtCommuteMiles,
                        onValueChange = { rtCommuteMiles = it },
                        label = { Text("Round-Trip Commute Mi") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1.2f),
                    )
                    OutlinedTextField(
                        value = commuteDays,
                        onValueChange = { commuteDays = it },
                        label = { Text("Days / Wk") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.8f),
                    )
                }
                Text("Heating & Utility Profile", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "NATURAL_GAS" to "Gas",
                        "HEAT_PUMP" to "Heat Pump",
                        "ELECTRIC_BASEBOARD" to "Electric",
                        "HEATING_OIL" to "Oil",
                    ).forEach { (k, lbl) ->
                        androidx.compose.material3.FilterChip(
                            selected = heatingProfile == k,
                            onClick = { heatingProfile = k },
                            label = { Text(lbl) },
                        )
                    }
                }
                OutlinedTextField(
                    value = tourDate,
                    onValueChange = { tourDate = it },
                    label = { Text("Open House / Tour Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = pros,
                    onValueChange = { pros = it },
                    label = { Text("Open House Pros (Yard, Roof, Kitchen...)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = cons,
                    onValueChange = { cons = it },
                    label = { Text("Watch-outs / Repair Notes") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("Zillow / Redfin URL (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        existing?.id,
                        address,
                        url,
                        price.toDoubleOrNull() ?: 0.0,
                        tax.toDoubleOrNull() ?: 0.0,
                        hoa.toDoubleOrNull() ?: 0.0,
                        beds.toIntOrNull() ?: 3,
                        baths.toDoubleOrNull() ?: 2.0,
                        sqft.toIntOrNull() ?: 1900,
                        pros,
                        cons,
                        tourDate,
                        rtCommuteMiles.toDoubleOrNull() ?: 0.0,
                        commuteDays.toIntOrNull() ?: 5,
                        heatingProfile,
                    )
                },
                enabled = address.isNotBlank() && (price.toDoubleOrNull() ?: 0.0) > 0.0,
            ) {
                Text("Grade & Save Home")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

// ============================================================================
// 2 & 3. YNAB PAYCHECK SPLITTER, MONTH-END SWEEP & ROCKET VISUAL BILL CALENDAR
// ============================================================================

@Composable
fun PaycheckSplitterAndRolloverSweepCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val plan = state.paycheckSplitPlan
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Savings, contentDescription = null, tint = Emerald500)
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Paycheck Breakdown",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${plan.paycheckSourceLabel} · ${MoneyFormat.wholeDollars(plan.referencePaycheckAmount)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                SplitPill("Bills & Needs", MoneyFormat.wholeDollars(plan.billsAndNeedsAllocation), MaterialTheme.colorScheme.primary)
                SplitPill("Left to Spend", MoneyFormat.wholeDollars(plan.discretionaryWantsAllocation), Brass500)
                SplitPill("Home Savings", MoneyFormat.wholeDollars(plan.diamondHouseSweepAllocation), Emerald500)
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Button(
                    onClick = {
                        viewModel.sweepAmountToDiamondHouseFund(
                            amount = plan.diamondHouseSweepAllocation,
                            title = "Paycheck Home Set-Aside",
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = Color.White),
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Set Aside ${MoneyFormat.wholeDollars(plan.diamondHouseSweepAllocation)}")
                }
            }

            if (plan.unspentMonthDiscretionarySweepable >= 20.0) {
                HorizontalDivider()
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Leftover budget: ${MoneyFormat.wholeDollars(plan.unspentMonthDiscretionarySweepable)}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = plan.unspentCategoryBreakdown.take(3).joinToString(" · ") {
                                "${it.first}: ${MoneyFormat.wholeDollars(it.second)}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    FilledTonalButton(
                        onClick = {
                            viewModel.sweepAmountToDiamondHouseFund(
                                amount = plan.unspentMonthDiscretionarySweepable,
                                title = "Leftover Budget Set-Aside",
                            )
                        }
                    ) {
                        Text("Set Aside")
                    }
                }
            }
        }
    }
}

@Composable
private fun SplitPill(label: String, value: String, accent: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = accent)
    }
}

@Composable
fun VisualBillCalendarAndPriceHikeCard(
    state: HomeKeyUiState,
) {
    val report = state.billCalendarReport
    var expandedGrid by remember { mutableStateOf(true) }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Bill Calendar",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Next 14d: ${MoneyFormat.wholeDollars(report.billsDueNext14Days)} · Checking cushion: ${MoneyFormat.wholeDollars(report.checkingCushionAfterUpcomingBills)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (report.checkingCushionAfterUpcomingBills >= 0) Emerald500 else CoralWarn,
                        )
                    }
                }
                TextButton(onClick = { expandedGrid = !expandedGrid }) {
                    Text(if (expandedGrid) "Hide" else "Show")
                }
            }

            if (expandedGrid) {
                // S M T W T F S header
                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("S", "M", "T", "W", "T", "F", "S").forEach { d ->
                        Text(
                            text = d,
                            style = MaterialTheme.typography.labelSmall,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                val totalSlots = report.firstDayOfWeekOffset + report.daysInMonth
                val rows = (totalSlots + 6) / 7
                for (r in 0 until rows) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        for (c in 0 until 7) {
                            val slot = r * 7 + c
                            val dayNum = slot - report.firstDayOfWeekOffset + 1
                            val cell = if (dayNum in 1..report.daysInMonth) report.dayCells[dayNum - 1] else null
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        when {
                                            cell == null -> Color.Transparent
                                            cell.billsTotal > 0.0 -> CoralWarn.copy(alpha = 0.16f)
                                            cell.hasPayday -> Emerald500.copy(alpha = 0.20f)
                                            cell.hasHouseSweep -> Brass400.copy(alpha = 0.24f)
                                            else -> MaterialTheme.colorScheme.surfaceContainer
                                        }
                                    ),
                            ) {
                                if (cell != null) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = cell.dayOfMonth.toString(),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (cell.billsTotal > 0 || cell.hasPayday) FontWeight.ExtraBold else FontWeight.Normal,
                                        )
                                        if (cell.billsTotal > 0.0) {
                                            Text(
                                                text = "$${cell.billsTotal.roundToInt()}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = CoralWarn,
                                            )
                                        } else if (cell.hasPayday) {
                                            Text("PAY", style = MaterialTheme.typography.labelSmall, color = Emerald500)
                                        } else if (cell.hasHouseSweep) {
                                            Text("SAVE", style = MaterialTheme.typography.labelSmall, color = Emerald950)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (report.priceHikeAlerts.isNotEmpty()) {
                HorizontalDivider()
                Text(
                    text = "Price Increases (${report.priceHikeAlerts.size})",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = AmberWarn,
                )
                report.priceHikeAlerts.forEach { hike ->
                    Surface(
                        color = AmberWarn.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(10.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${hike.merchantTitle} crept up +${MoneyFormat.dollars(hike.monthlyIncrease)}/mo",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "Was ${MoneyFormat.dollars(hike.previousAvgAmount)} → Now ${MoneyFormat.dollars(hike.latestAmount)} (+${MoneyFormat.wholeDollars(hike.annualExtraCost)}/yr)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (hike.daysShavedIfTrimmed > 0) {
                                Text(
                                    text = "-${hike.daysShavedIfTrimmed}d to Keys",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Emerald500,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ============================================================================
// 4. FICO MORTGAGE-TIER OPTIMIZER & LENDER UNDERWRITING CHECKLIST (Mortgage)
// ============================================================================

@Composable
fun FicoTierOptimizerAndUnderwritingCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val report = state.ficoAndUnderwriting
    var sliderFico by remember(report.currentFicoScore) {
        mutableStateOf(report.currentFicoScore.toFloat())
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.TrendingUp, contentDescription = null, tint = Emerald500)
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Credit Score Impact",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Score: ${sliderFico.roundToInt()} · Card use: ${String.format(Locale.US, "%.1f%%", report.currentUtilizationPercent)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Slider(
                value = sliderFico,
                onValueChange = { sliderFico = it },
                onValueChangeFinished = { viewModel.updateFicoScore(sliderFico.roundToInt()) },
                valueRange = 640f..820f,
            )

            Surface(
                color = Emerald500.copy(alpha = 0.12f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = report.targetCardActionNote,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(10.dp),
                )
            }

            report.tierRows.take(5).forEach { row ->
                Surface(
                    color = if (row.isCurrentTier) Brass500.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Column {
                            Text(
                                text = "${row.tierLabel} (${String.format(Locale.US, "%.2f%%", row.estimatedAprPercent)})",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = if (row.isCurrentTier) FontWeight.ExtraBold else FontWeight.SemiBold,
                            )
                            Text(
                                text = "${MoneyFormat.wholeDollars(row.monthlyPiti)}/mo",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = when {
                                row.isCurrentTier -> "Current"
                                row.monthlySavingsVsCurrent > 1.0 ->
                                    "Save ${MoneyFormat.wholeDollars(row.monthlySavingsVsCurrent)}/mo (${MoneyFormat.compact(row.lifetimeInterestSavingsVsCurrent)} total)"
                                row.monthlySavingsVsCurrent < -1.0 ->
                                    "+${MoneyFormat.wholeDollars(abs(row.monthlySavingsVsCurrent))}/mo"
                                else -> "—"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (row.monthlySavingsVsCurrent > 1.0) Emerald500 else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            HorizontalDivider()

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Verified, contentDescription = null, tint = Emerald500, modifier = Modifier.size(19.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Pre-Approval Checklist (${report.completedChecklistCount}/${report.checklist.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
            }

            report.checklist.forEach { item ->
                Row(
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { viewModel.toggleUnderwritingChecklistItem(item.key) }
                        .padding(vertical = 4.dp),
                ) {
                    Icon(
                        imageVector = if (item.checked) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (item.checked) Emerald500 else MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = item.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

// ============================================================================
// 5. MONTHLY CUSHION TEST & CO-BUYER MODE (Mortgage)
// ============================================================================

@Composable
fun NeverHousePoorStressTestAndCoBuyerCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val stress = state.postClosingStressTest
    var showCoBuyerDialog by remember { mutableStateOf(false) }

    Card(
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
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = if (stress.isHousePoorRisk) Icons.Outlined.Warning else Icons.Outlined.Shield,
                        contentDescription = null,
                        tint = if (stress.isHousePoorRisk) CoralWarn else Emerald500,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Monthly Cushion Test",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                OutlinedButton(onClick = { showCoBuyerDialog = true }) {
                    Text(if (stress.coBuyerEnabled) "Co-Buyer ON" else "+ Co-Buyer")
                }
            }

            Text(
                text = stress.stressVerdictLabel,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = if (stress.isHousePoorRisk) CoralWarn else Emerald500,
            )

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(12.dp),
                ) {
                    PropertyMetricLine("PITI + HOA + PMI", "${MoneyFormat.wholeDollars(stress.monthlyPitiHoaPmi)}/mo")
                    PropertyMetricLine("1% Home Maintenance Reserve", "+${MoneyFormat.wholeDollars(stress.monthlyOnePercentMaintenanceReserve)}/mo")
                    PropertyMetricLine("Est. House Utility Jump", "+${MoneyFormat.wholeDollars(stress.estimatedUtilityIncreaseVsRent)}/mo")
                    HorizontalDivider()
                    PropertyMetricLine("True All-In Monthly Housing", "${MoneyFormat.wholeDollars(stress.allInMonthlyHousingCost)}/mo")
                    PropertyMetricLine(
                        "Normal Month Cash Left (After Needs)",
                        "${MoneyFormat.wholeDollars(stress.normalMonthSurplusAfterHousingAndNeeds)}/mo"
                    )
                    PropertyMetricLine(
                        "Tough Month (-20% Income Dip)",
                        "${MoneyFormat.wholeDollars(stress.toughMonthMinus20PctIncomeSurplus)}/mo"
                    )
                    PropertyMetricLine(
                        "Post-Closing Diamond Safety Buffer",
                        "${MoneyFormat.wholeDollars(stress.postClosingDiamondReserveCash)} (${String.format(Locale.US, "%.1f", stress.postClosingEmergencyMonthsCovered)} mo)"
                    )
                }
            }
        }
    }

    if (showCoBuyerDialog) {
        var enabled by remember { mutableStateOf(stress.coBuyerEnabled) }
        var netStr by remember { mutableStateOf((state.settings["coBuyerMonthlyNetIncome"] ?: "0")) }
        var debtStr by remember { mutableStateOf((state.settings["coBuyerMonthlyDebts"] ?: "0")) }
        var contribStr by remember { mutableStateOf((state.settings["coBuyerMonthlyHouseContribution"] ?: "0")) }

        AlertDialog(
            onDismissRequest = { showCoBuyerDialog = false },
            title = { Text("Joint Diamond Co-Buyer Mode", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Keep OFF to model strictly on your solo Diamond income. Turn ON only if modeling a partner's joint Diamond contribution.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Enable Co-Buyer Share", fontWeight = FontWeight.SemiBold)
                        Switch(checked = enabled, onCheckedChange = { enabled = it })
                    }
                    OutlinedTextField(
                        value = netStr,
                        onValueChange = { netStr = it },
                        label = { Text("Co-Buyer Net Take-Home ($/mo)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = debtStr,
                        onValueChange = { debtStr = it },
                        label = { Text("Co-Buyer Monthly Debts ($/mo)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = contribStr,
                        onValueChange = { contribStr = it },
                        label = { Text("Co-Buyer Monthly House Savings ($/mo)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.updateCoBuyerConfig(
                        enabled = enabled,
                        monthlyNetIncome = netStr.toDoubleOrNull() ?: 0.0,
                        monthlyDebts = debtStr.toDoubleOrNull() ?: 0.0,
                        monthlyHouseContribution = contribStr.toDoubleOrNull() ?: 0.0,
                    )
                    showCoBuyerDialog = false
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCoBuyerDialog = false }) { Text("Cancel") }
            }
        )
    }
}
