package com.geist.homekey.ui.components

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.Celebration
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.geist.homekey.domain.AnnualSinkingFundItem
import com.geist.homekey.ui.HomeKeyUiState
import com.geist.homekey.ui.HomeKeyViewModel
import com.geist.homekey.ui.theme.AmberWarn
import com.geist.homekey.ui.theme.Brass400
import com.geist.homekey.ui.theme.Brass500
import com.geist.homekey.ui.theme.CoralWarn
import com.geist.homekey.ui.theme.Emerald500
import com.geist.homekey.ui.theme.Emerald950
import com.geist.homekey.ui.theme.MoneyFormat
import com.geist.homekey.util.HomeKeyCsvAndDossierExporter
import com.geist.homekey.util.HomeKeyPdfExporter
import java.util.Locale
import kotlin.math.roundToInt

// ============================================================================
// 1. AUTOMATIC PAYDAY DETECTOR & 15-SECOND PAYDAY ROUTINE CARD (Overview)
// ============================================================================

@Composable
fun PaydayRoutineBannerCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val r = state.paydayRoutineReport
    if (!r.isActiveBanner) return
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = Emerald500.copy(alpha = 0.14f),
        ),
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
                        imageVector = Icons.Outlined.Celebration,
                        contentDescription = null,
                        tint = Emerald500,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Payday Landed · 15-Sec Routine",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Text(
                            text = "${r.paydayTitle} · +${MoneyFormat.maskableCents(r.paydayAmount, privacyBlur)} on ${r.paydayDateShortLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                TextButton(onClick = { viewModel.acknowledgePaydayRoutine(r.latestPaydayTxId) }) {
                    Text("Done")
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(12.dp),
                ) {
                    PaydayStepLine(
                        stepNum = "1",
                        title = "Next 14-Day Bills (${r.upcomingBills14dCount})",
                        value = if (r.billsCoveredComfortably) {
                            "✓ Covered (${MoneyFormat.maskableWhole(r.checkingAfterBills14d, privacyBlur)} left)"
                        } else {
                            "Tight (${MoneyFormat.maskableWhole(r.upcomingBills14dTotal, privacyBlur)} due)"
                        },
                        accent = if (r.billsCoveredComfortably) Emerald500 else AmberWarn,
                    )
                    PaydayStepLine(
                        stepNum = "2",
                        title = "Safe Home Set-Aside",
                        value = if (r.alreadySetAsideSincePayday > 0.0) {
                            "✓ ${MoneyFormat.maskableWhole(r.alreadySetAsideSincePayday, privacyBlur)} set aside"
                        } else {
                            MoneyFormat.maskableWhole(r.recommendedSafeSetAside, privacyBlur)
                        },
                        accent = Brass500,
                    )
                    PaydayStepLine(
                        stepNum = "3",
                        title = "Fresh Safe-to-Spend",
                        value = "${MoneyFormat.maskableWhole(r.freshDailySafeSpend14d, privacyBlur)}/day",
                        accent = Emerald500,
                    )
                }
            }

            if (r.recommendedSafeSetAside >= 10.0 && r.alreadySetAsideSincePayday <= 0.0) {
                Button(
                    onClick = {
                        viewModel.completePaydaySetAsideAndAcknowledge(
                            paydayTxId = r.latestPaydayTxId,
                            setAsideAmount = r.recommendedSafeSetAside,
                        )
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Emerald500,
                        contentColor = Color.White,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Outlined.Savings, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "1-Tap Set Aside ${MoneyFormat.maskableWhole(r.recommendedSafeSetAside, privacyBlur)} for Home",
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun PaydayStepLine(
    stepNum: String,
    title: String,
    value: String,
    accent: Color,
) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.18f)),
            ) {
                Text(stepNum, style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.ExtraBold)
            }
            Spacer(Modifier.width(8.dp))
            Text(title, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(value, style = MaterialTheme.typography.labelMedium, color = accent, fontWeight = FontWeight.ExtraBold)
    }
}

// ============================================================================
// 2. ANNUAL & IRREGULAR "AMBUSH EXPENSE" SINKING-FUND SHIELD (Overview & Spending)
// ============================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnnualAmbushSinkingFundCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val report = state.annualSinkingFundReport
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    var showAddOrEditDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<AnnualSinkingFundItem?>(null) }
    var presetTitle by remember { mutableStateOf("") }
    var presetCategory by remember { mutableStateOf("Auto & PA") }
    var presetTarget by remember { mutableStateOf("400") }
    var presetMonths by remember { mutableStateOf("6") }

    val quickTemplates = listOf(
        Triple("PA Inspection & Reg", "Auto & PA", 180 to 6),
        Triple("Tires / Auto Service", "Auto & PA", 750 to 9),
        Triple("Holiday Gifts", "Family", 600 to 8),
        Triple("6-Mo Car Insurance", "Insurance", 540 to 6),
        Triple("Annual Trip / Getaway", "Travel", 900 to 10),
    )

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
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Outlined.EventRepeat,
                        contentDescription = null,
                        tint = Brass500,
                        modifier = Modifier.size(21.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Annual Expense Shield",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Hold back irregular yearly bills so they never raid your Home Goal",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                FilledTonalButton(
                    onClick = {
                        editingItem = null
                        presetTitle = ""
                        presetCategory = "Annual"
                        presetTarget = "400"
                        presetMonths = "6"
                        showAddOrEditDialog = true
                    },
                    shape = CircleShape,
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add")
                }
            }

            if (report.items.isEmpty()) {
                Text(
                    text = "Quick-add a real upcoming non-monthly expense (0 artificial items seeded):",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    quickTemplates.forEach { (title, cat, pair) ->
                        FilterChip(
                            selected = false,
                            onClick = {
                                editingItem = null
                                presetTitle = title
                                presetCategory = cat
                                presetTarget = pair.first.toString()
                                presetMonths = pair.second.toString()
                                showAddOrEditDialog = true
                            },
                            label = { Text("+ $title") },
                        )
                    }
                }
            } else {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(12.dp),
                    ) {
                        Column {
                            Text("MONTHLY HOLDBACK", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = "${MoneyFormat.maskableWhole(report.totalMonthlyHoldbackNeeded, privacyBlur)}/mo",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Text(
                                text = "${MoneyFormat.maskableWhole(report.totalPerPaycheckHoldbackNeeded, privacyBlur)} / paycheck",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("DIAMOND-BACKED", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = "${MoneyFormat.maskableWhole(report.effectiveDiamondBackedSavedTotal, privacyBlur)} / ${MoneyFormat.maskableWhole(report.totalTargetDollars, privacyBlur)}",
                                style = MaterialTheme.typography.titleMedium,
                                color = Emerald500,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Text(
                                text = "Free cash left: ${MoneyFormat.maskableWhole(report.spendableCashAfterSinkingFunds, privacyBlur)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                if (report.isCappedByRealDiamondCash) {
                    Text(
                        text = "Strict Real-Cash Cap: Reserved sinking funds are capped at your real unallocated Diamond balance (${MoneyFormat.maskableWhole(report.availableUnallocatedDiamondCash, privacyBlur)}).",
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberWarn,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                report.items.forEach { item ->
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                editingItem = item
                                showAddOrEditDialog = true
                            },
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(12.dp),
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "Due in ${item.dueMonthsAway} mo · ${MoneyFormat.maskableWhole(item.monthlyHoldbackNeeded, privacyBlur)}/mo needed",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    text = "${MoneyFormat.maskableWhole(item.savedSoFar, privacyBlur)} / ${MoneyFormat.wholeDollars(item.targetAmount)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                            }
                            LinearProgressIndicator(
                                progress = { item.progressFraction },
                                color = Emerald500,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(CircleShape),
                            )
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(
                                        onClick = { viewModel.adjustAnnualSinkingFundSaved(item.id, 25.0) },
                                        shape = CircleShape,
                                    ) {
                                        Text("+$25", style = MaterialTheme.typography.labelSmall)
                                    }
                                    OutlinedButton(
                                        onClick = { viewModel.adjustAnnualSinkingFundSaved(item.id, 50.0) },
                                        shape = CircleShape,
                                    ) {
                                        Text("+$50", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                IconButton(onClick = { viewModel.deleteAnnualSinkingFundItem(item.id) }) {
                                    Icon(
                                        Icons.Outlined.DeleteOutline,
                                        contentDescription = "Remove",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddOrEditDialog) {
        val current = editingItem
        var title by remember(current, presetTitle) { mutableStateOf(current?.title ?: presetTitle) }
        var cat by remember(current, presetCategory) { mutableStateOf(current?.categoryLabel ?: presetCategory) }
        var target by remember(current, presetTarget) {
            mutableStateOf(current?.targetAmount?.roundToInt()?.toString() ?: presetTarget)
        }
        var months by remember(current, presetMonths) {
            mutableStateOf((current?.dueMonthsAway ?: presetMonths.toIntOrNull() ?: 6).toString())
        }
        var saved by remember(current) {
            mutableStateOf(current?.savedSoFar?.roundToInt()?.toString() ?: "0")
        }

        AlertDialog(
            onDismissRequest = { showAddOrEditDialog = false },
            title = { Text(if (current == null) "Add Annual / Irregular Expense" else "Edit Annual Expense") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Expense Name (e.g., PA Car Inspection)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = target,
                            onValueChange = { target = it },
                            label = { Text("Target ($)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = months,
                            onValueChange = { months = it },
                            label = { Text("Months Away") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    OutlinedTextField(
                        value = saved,
                        onValueChange = { saved = it },
                        label = { Text("Already Reserved in Diamond ($)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val tgt = target.toDoubleOrNull() ?: 0.0
                        if (title.isNotBlank() && tgt > 0.0) {
                            viewModel.upsertAnnualSinkingFundItem(
                                existingId = current?.id,
                                title = title,
                                categoryLabel = cat,
                                targetAmount = tgt,
                                dueMonthsAway = months.toIntOrNull() ?: 6,
                                savedSoFar = saved.toDoubleOrNull() ?: 0.0,
                            )
                            showAddOrEditDialog = false
                        }
                    }
                ) {
                    Text("Save Shield")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddOrEditDialog = false }) { Text("Cancel") }
            },
        )
    }
}

// ============================================================================
// 3. 1-TAP PASTE OR SHARE ZILLOW / REDFIN / REALTOR.COM LISTING BAR (Saved Homes)
// ============================================================================

@Composable
fun InstantListingPasteAndShareCard(
    viewModel: HomeKeyViewModel,
) {
    val context = LocalContext.current
    var showPasteModal by remember { mutableStateOf(false) }
    var pastedText by remember { mutableStateOf("") }

    Surface(
        color = Emerald500.copy(alpha = 0.11f),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(
                    imageVector = Icons.Outlined.Share,
                    contentDescription = null,
                    tint = Emerald500,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Zillow · Redfin · Realtor.com · Trulia",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = "Use Android Share → HomeKey in any home app, or paste a link right here",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            FilledTonalButton(
                onClick = {
                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    val clipTxt = cb?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty().trim()
                    if (clipTxt.contains("http", ignoreCase = true) || clipTxt.contains("$")) {
                        viewModel.handleSharedListingText(clipTxt)
                    } else {
                        pastedText = clipTxt
                        showPasteModal = true
                    }
                },
                shape = CircleShape,
            ) {
                Icon(Icons.Outlined.ContentPaste, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("Paste Link", maxLines = 1, softWrap = false)
            }
        }
    }

    if (showPasteModal) {
        AlertDialog(
            onDismissRequest = { showPasteModal = false },
            title = { Text("Paste Listing URL or Text") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Paste a Zillow, Redfin, Realtor.com, or Trulia link (or copied listing details) to auto-extract address, price, beds/baths, sqft, HOA, and taxes:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = pastedText,
                        onValueChange = { pastedText = it },
                        label = { Text("Listing URL or snippet") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (pastedText.isNotBlank()) {
                            viewModel.handleSharedListingText(pastedText)
                            showPasteModal = false
                        }
                    }
                ) {
                    Text("Auto-Fill & Grade")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPasteModal = false }) { Text("Cancel") }
            },
        )
    }
}

// ============================================================================
// 4. EXACT PMI DROP-OFF & FICO CREDIT-TIER OPTIMIZER CARD (Mortgage Tab)
// ============================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PmiDropOffAndCreditOptimizerCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val pmi = state.pmiDropOffReport
    val fico = state.ficoAndUnderwriting
    val scorePresets = listOf(680, 700, 720, 740, 765)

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
                Icon(
                    imageVector = Icons.Outlined.Verified,
                    contentDescription = null,
                    tint = Emerald500,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "FICO Tier Pricing & Exact PMI Drop-Off",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "20-point lender FICO buckets + exact 80% / 78% LTV PMI termination calendar",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // PMI Drop-Off Box
            Surface(
                color = if (!pmi.hasPmi) Emerald500.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(14.dp),
                ) {
                    Text(
                        text = if (!pmi.hasPmi) "✓ ZERO PMI ON DAY 1" else "PMI DROP-OFF CALENDAR (${MoneyFormat.wholeDollars(pmi.monthlyPmiDollars)}/MO)",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (!pmi.hasPmi) Emerald500 else Brass500,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = pmi.headlineSummary,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (pmi.hasPmi) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        PmiKvLine("80% LTV Borrower-Request Drop", "${pmi.requestDropDateLabel} (${pmi.monthsTo80LtvRequest} mos)")
                        PmiKvLine("78% LTV Federal Auto-Termination", "${pmi.autoDropDateLabel} (${pmi.monthsTo78LtvAutoDrop} mos)")
                        PmiKvLine("Total PMI Paid Until 80% LTV", MoneyFormat.wholeDollars(pmi.totalPmiPaidUntil80Ltv))
                        PmiKvLine(
                            "With +$100/mo Extra Principal",
                            "${pmi.acceleratedDropDateWith100ExtraLabel} (saves ${MoneyFormat.wholeDollars(pmi.pmiDollarsSavedWith100Extra)} PMI)",
                        )
                    }
                }
            }

            // Interactive FICO Bucket Selector
            Text(
                text = "Your Current Estimated FICO Tier: ${fico.currentFicoScore}",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                scorePresets.forEach { sc ->
                    val lbl = if (sc >= 760) "760+" else sc.toString()
                    val selected = when {
                        sc >= 760 -> fico.currentFicoScore >= 760
                        else -> fico.currentFicoScore in sc..(sc + 19)
                    }
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.updateFicoScore(sc) },
                        label = { Text(lbl) },
                    )
                }
            }

            if (pmi.hasNextFicoUpgrade && pmi.nextFicoMonthlySavings > 1.0) {
                Surface(
                    color = Emerald500.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Moving up 1 tier to ${pmi.nextFicoTierLabel} saves ~${MoneyFormat.wholeDollars(pmi.nextFicoMonthlySavings)}/mo (${MoneyFormat.wholeDollars(pmi.nextFicoLifetimeSavings)} over the loan)!",
                        style = MaterialTheme.typography.bodySmall,
                        color = Emerald500,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                fico.tierRows.take(5).forEach { row ->
                    Surface(
                        color = if (row.isCurrentTier) Emerald500.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (row.isCurrentTier) "★ ${row.tierLabel} (Current)" else row.tierLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (row.isCurrentTier) FontWeight.ExtraBold else FontWeight.SemiBold,
                                )
                                Text(
                                    text = String.format(Locale.US, "Est. %.2f%% APR", row.estimatedAprPercent),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${MoneyFormat.wholeDollars(row.monthlyPiti)}/mo",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                if (!row.isCurrentTier && kotlin.math.abs(row.monthlySavingsVsCurrent) >= 1.0) {
                                    val positive = row.monthlySavingsVsCurrent > 0
                                    Text(
                                        text = if (positive) "Save ${MoneyFormat.wholeDollars(row.monthlySavingsVsCurrent)}/mo"
                                        else "+${MoneyFormat.wholeDollars(-row.monthlySavingsVsCurrent)}/mo cost",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (positive) Emerald500 else CoralWarn,
                                        fontWeight = FontWeight.SemiBold,
                                    )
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
private fun PmiKvLine(k: String, v: String) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(k, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(v, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
    }
}

// ============================================================================
// 5. BI-WEEKLY MORTGAGE HACK & INTERACTIVE AMORTIZATION / EQUITY CURVE (Mortgage Tab)
// ============================================================================

@Composable
fun BiWeeklyAndAmortizationCurveCard(
    state: HomeKeyUiState,
) {
    val report = state.biWeeklyAmortizationReport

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
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.TrendingUp,
                    contentDescription = null,
                    tint = Brass500,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Bi-Weekly Payoff Hack & Equity Curve",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = report.biWeeklyHeadline,
                        style = MaterialTheme.typography.bodySmall,
                        color = Emerald500,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            // Dual-Curve Canvas: Home Equity (Emerald) vs Remaining Loan Balance (Brass)
            if (report.yearlyPoints.size >= 2) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "● Home Equity Built",
                                style = MaterialTheme.typography.labelSmall,
                                color = Emerald500,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "● Bi-Weekly Balance   ○ Standard Balance",
                                style = MaterialTheme.typography.labelSmall,
                                color = Brass500,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        val maxVal = report.homePrice.coerceAtLeast(1.0)
                        val pts = report.yearlyPoints
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(126.dp),
                        ) {
                            val w = size.width
                            val h = size.height
                            val n = (pts.size - 1).coerceAtLeast(1)

                            fun xAt(i: Int): Float = (i.toFloat() / n.toFloat()) * w
                            fun yAt(dollars: Double): Float =
                                (h - ((dollars / maxVal).toFloat().coerceIn(0f, 1f) * (h - 10f)) - 5f)

                            val eqPath = Path()
                            val stdBalPath = Path()
                            val bwBalPath = Path()

                            pts.forEachIndexed { idx, p ->
                                val x = xAt(idx)
                                val yEq = yAt(p.homeEquityDollars)
                                val yStd = yAt(p.remainingLoanBalance)
                                val yBw = yAt(p.biWeeklyRemainingBalance)
                                if (idx == 0) {
                                    eqPath.moveTo(x, yEq)
                                    stdBalPath.moveTo(x, yStd)
                                    bwBalPath.moveTo(x, yBw)
                                } else {
                                    eqPath.lineTo(x, yEq)
                                    stdBalPath.lineTo(x, yStd)
                                    bwBalPath.lineTo(x, yBw)
                                }
                            }

                            drawLine(
                                color = Color.Gray.copy(alpha = 0.22f),
                                start = Offset(0f, h - 5f),
                                end = Offset(w, h - 5f),
                                strokeWidth = 2f,
                            )
                            drawPath(
                                path = stdBalPath,
                                color = Brass400.copy(alpha = 0.45f),
                                style = Stroke(width = 4f, cap = StrokeCap.Round),
                            )
                            drawPath(
                                path = bwBalPath,
                                color = Brass500,
                                style = Stroke(width = 5.5f, cap = StrokeCap.Round),
                            )
                            drawPath(
                                path = eqPath,
                                color = Emerald500,
                                style = Stroke(width = 6f, cap = StrokeCap.Round),
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Yr 0", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Yr 5 Eq: ${MoneyFormat.compact(report.equityYear5)}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            Text("Yr 10 Eq: ${MoneyFormat.compact(report.equityYear10)}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            Text("Yr ${report.termYears}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            // 4 Payoff Strategies Comparison Table
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                report.strategies.forEach { row ->
                    val isBiWeekly = row.key == "BIWEEKLY"
                    Surface(
                        color = if (isBiWeekly) Emerald500.copy(alpha = 0.13f) else MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = row.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Surface(
                                        color = if (isBiWeekly) Emerald500 else MaterialTheme.colorScheme.surfaceContainerHigh,
                                        shape = CircleShape,
                                    ) {
                                        Text(
                                            text = row.badge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isBiWeekly) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = "${row.paymentDisplay} · Paid off in ${row.payoffDurationLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                if (row.interestSavedVsStandard >= 100.0) {
                                    Text(
                                        text = "Save ${MoneyFormat.wholeDollars(row.interestSavedVsStandard)}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Emerald500,
                                        fontWeight = FontWeight.ExtraBold,
                                    )
                                    Text(
                                        text = "-${row.monthsShavedVsStandard} mos",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                } else {
                                    Text(
                                        text = "${MoneyFormat.compact(row.totalInterestPaid)} int.",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ============================================================================
// 6. CHECKBOOK CSV EXPORT & PRINTABLE HTML / PDF SNAPSHOT SHEET (Checkbook Tab)
// ============================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckbookExportAndDossierSheet(
    state: HomeKeyUiState,
    onDismiss: () -> Unit,
    onStatusMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val defaultPrivacy = state.settings["privacyBlurEnabled"] == "true"
    var maskBalancesInExport by remember { mutableStateOf(defaultPrivacy) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.FileDownload, contentDescription = null, tint = Emerald500, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Export Checkbook & Readiness Dossier",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = "100% real Diamond data · Share to Google Sheets, Drive, Gmail, or Print",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Mask Exact Dollar Balances", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            text = "Hide raw dollar figures when sharing outside your household",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = maskBalancesInExport,
                        onCheckedChange = { maskBalancesInExport = it },
                    )
                }
            }

            Button(
                onClick = {
                    HomeKeyCsvAndDossierExporter.exportAndShareCheckbookCsv(
                        context = context,
                        entries = state.checkbookReport.entries,
                        scopeLabel = state.selectedMonthKey,
                        maskAmounts = maskBalancesInExport,
                    ).onSuccess {
                        onStatusMessage("Exported ${state.selectedMonthKey} Checkbook CSV (${state.checkbookReport.entries.size} entries).")
                        onDismiss()
                    }.onFailure { err ->
                        onStatusMessage("CSV export error: ${err.message}")
                    }
                },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Outlined.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Export ${state.selectedMonthKey} Checkbook (.CSV)", fontWeight = FontWeight.ExtraBold)
            }

            FilledTonalButton(
                onClick = {
                    HomeKeyCsvAndDossierExporter.exportAndShareCheckbookCsv(
                        context = context,
                        entries = state.allTimeCheckbookEntries,
                        scopeLabel = "All-Months",
                        maskAmounts = maskBalancesInExport,
                    ).onSuccess {
                        onStatusMessage("Exported full all-time Diamond Checkbook CSV (${state.allTimeCheckbookEntries.size} entries).")
                        onDismiss()
                    }.onFailure { err ->
                        onStatusMessage("CSV export error: ${err.message}")
                    }
                },
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Outlined.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Export All-Time Register (${state.allTimeCheckbookEntries.size} Rows .CSV)", fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
                onClick = {
                    HomeKeyCsvAndDossierExporter.exportAndShareReadinessHtml(
                        context = context,
                        state = state,
                        hideExactBalances = maskBalancesInExport,
                    ).onSuccess {
                        onStatusMessage("Generated printable HTML Financial & Homebuyer Snapshot.")
                        onDismiss()
                    }.onFailure { err ->
                        onStatusMessage("HTML export error: ${err.message}")
                    }
                },
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Share Printable HTML Financial Snapshot", fontWeight = FontWeight.SemiBold)
            }

            OutlinedButton(
                onClick = {
                    HomeKeyPdfExporter.exportAndShareReadinessPacket(
                        context = context,
                        state = state,
                        hideExactBalances = maskBalancesInExport,
                    ).onSuccess {
                        onStatusMessage("Generated 1-page Lender & Realtor Readiness PDF.")
                        onDismiss()
                    }.onFailure { err ->
                        onStatusMessage("PDF export error: ${err.message}")
                    }
                },
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Share 1-Page Lender & Realtor PDF Packet", fontWeight = FontWeight.SemiBold)
            }

            Spacer(Modifier.height(18.dp))
        }
    }
}
