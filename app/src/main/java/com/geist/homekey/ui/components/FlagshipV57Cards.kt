package com.geist.homekey.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CompareArrows
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Handyman
import androidx.compose.material.icons.outlined.HomeWork
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Stars
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.geist.homekey.domain.FlagshipV57Engine
import com.geist.homekey.ui.HomeKeyUiState
import com.geist.homekey.ui.HomeKeyViewModel
import com.geist.homekey.ui.theme.AmberWarn
import com.geist.homekey.ui.theme.Brass400
import com.geist.homekey.ui.theme.Brass500
import com.geist.homekey.ui.theme.CoralWarn
import com.geist.homekey.ui.theme.Emerald500
import com.geist.homekey.ui.theme.Emerald800
import com.geist.homekey.ui.theme.MoneyFormat
import com.geist.homekey.util.MlKitDocumentScanner
import kotlinx.coroutines.launch
import java.util.Locale

// ============================================================================
// SEASON 2 · WAVE 4 (v5.7.0) — HYPER-LOCAL PA HOUSE-HUNT EDGE, MUNICIPAL U&O,
// ESCALATION-CLAUSE VS. SELLER-ASSIST SIMULATOR, HEAD-TO-HEAD FINALIST MATRIX,
// SOLAR ROOF LEASE/OWNED EVALUATOR & ROOM-TAGGED TOUR ORGANIZER CARDS
// ============================================================================

@Composable
fun Wave4PaHouseHuntEdgeSuiteCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        HeadToHeadFinalistMatrixCard(state = state, viewModel = viewModel)
        EscalationVsSellerAssistOfferCard(state = state, viewModel = viewModel)
        PaAgeBasedRiskReserveCard(state = state, viewModel = viewModel)
        PaMunicipalUoResaleChecklistCard(state = state, viewModel = viewModel)
        PaSolarListingEvaluatorCard(state = state, viewModel = viewModel)
        ShowingRoomTaggedPhotoOrganizerCard(state = state, viewModel = viewModel)
    }
}

// ----------------------------------------------------------------------------
// 1. PA SEWER-LATERAL, STUCCO, RADON & WELL/SEPTIC AGE-BASED RISK CALCULATOR
// ----------------------------------------------------------------------------
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PaAgeBasedRiskReserveCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    val rep = state.wave4PaHouseHuntEdge.ageRiskReserveReport
    val cfg = rep.config

    Card(
        shape = RoundedCornerShape(22.dp),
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
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.Shield, contentDescription = null, tint = Brass500, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "PA Sewer, Stucco, Radon & Well/Septic Risk Shield",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
            }

            Text(
                text = rep.eraBadgeLabel,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.ExtraBold,
                color = if (rep.overallRiskGrade == "HIGH_SPECIALIST_INSPECT") CoralWarn else Emerald500,
            )

            Text(text = "Home Era / Year Built:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(1935 to "Pre-1950", 1968 to "1950–1978", 1988 to "1979–1994", 2003 to "1995–2010", 2018 to "2011+").forEach { (yr, lbl) ->
                    val sel = when (yr) {
                        1935 -> cfg.yearBuilt < 1950
                        1968 -> cfg.yearBuilt in 1950..1978
                        1988 -> cfg.yearBuilt in 1979..1994
                        2003 -> cfg.yearBuilt in 1995..2010
                        else -> cfg.yearBuilt >= 2011
                    }
                    FilterChip(
                        selected = sel,
                        onClick = { viewModel.updatePaPropertyRiskConfig(cfg.copy(yearBuilt = yr)) },
                        label = { Text(lbl, style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }

            Text(text = "Exterior & Water/Sewer Setup:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(
                    "VINYL_BRICK_SIDING" to "Brick / Siding",
                    "STUCCO" to "PA Stucco",
                ).forEach { (ext, lbl) ->
                    FilterChip(
                        selected = cfg.exteriorType == ext,
                        onClick = { viewModel.updatePaPropertyRiskConfig(cfg.copy(exteriorType = ext)) },
                        label = { Text(lbl, style = MaterialTheme.typography.labelSmall) },
                    )
                }
                listOf(
                    "PUBLIC_WATER_SEWER" to "Public Water/Sewer",
                    "WELL_AND_SEPTIC" to "Well + Septic",
                    "PUBLIC_WATER_SEPTIC" to "Public W + Septic",
                ).forEach { (ws, lbl) ->
                    FilterChip(
                        selected = cfg.waterSewerType == ws,
                        onClick = { viewModel.updatePaPropertyRiskConfig(cfg.copy(waterSewerType = ws)) },
                        label = { Text(lbl, style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Already Has Active Radon Mitigation?", style = MaterialTheme.typography.bodySmall)
                Switch(
                    checked = cfg.alreadyHasRadonMitigation,
                    onCheckedChange = { viewModel.updatePaPropertyRiskConfig(cfg.copy(alreadyHasRadonMitigation = it)) },
                )
            }

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                W4Stat("Inspect Add-Ons", MoneyFormat.wholeDollars(rep.totalInspectionAddOnFeesDollars), Brass500)
                W4Stat("Risk Reserve", MoneyFormat.maskableWhole(rep.recommendedRiskReserveDollars, privacyBlur), Emerald500)
                W4Stat("Unchecked Risk", MoneyFormat.maskableWhole(rep.worstCaseUninspectedExposureDollars, privacyBlur), CoralWarn)
            }

            rep.hazards.forEach { h ->
                val accent = if (h.severityCode == "HIGH_PRIORITY") CoralWarn else Brass500
                Surface(
                    color = accent.copy(alpha = 0.10f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(12.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = h.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "Test ${MoneyFormat.wholeDollars(h.inspectionAddOnFeeDollars)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = accent,
                            )
                        }
                        Text(
                            text = "Reserve: ${MoneyFormat.wholeDollars(h.realisticRemediationReserveDollars)} (Worst-case ${MoneyFormat.wholeDollars(h.worstCaseExposureDollars)})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = h.parContingencyGuidance,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------------------------------
// 2. PA BOROUGH / TOWNSHIP USE & OCCUPANCY (U&O) RESALE CODE CHECKLIST
// ----------------------------------------------------------------------------
@Composable
fun PaMunicipalUoResaleChecklistCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val rep = state.wave4PaHouseHuntEdge.municipalUoReport

    Card(
        shape = RoundedCornerShape(22.dp),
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
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.Gavel, contentDescription = null, tint = Emerald500, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "PA Borough / Township U&O Resale Code Checklist",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
                Surface(
                    color = (if (rep.flaggedCount == 0) Emerald500 else CoralWarn).copy(alpha = 0.15f),
                    shape = CircleShape,
                ) {
                    Text(
                        text = if (rep.flaggedCount == 0) "Clear U&O" else "${rep.flaggedCount} Flagged (${MoneyFormat.wholeDollars(rep.estimatedTotalCureCostDollars)})",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (rep.flaggedCount == 0) Emerald500 else CoralWarn,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Text(
                text = "Tap any municipal resale item below that looks missing or failed during your tour so you know exact cure costs before signing PAR Paragraph 14:",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            rep.items.forEach { item ->
                Surface(
                    color = if (item.isFlaggedFailedOrMissing) CoralWarn.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.togglePaUoFlaggedItem(item.key) },
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Icon(
                            imageVector = if (item.isFlaggedFailedOrMissing) Icons.Outlined.CheckBox else Icons.Outlined.CheckBoxOutlineBlank,
                            contentDescription = null,
                            tint = if (item.isFlaggedFailedOrMissing) CoralWarn else Emerald500,
                            modifier = Modifier.size(21.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = item.codeRequirement,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = "~${MoneyFormat.wholeDollars(item.typicalCureCostDollars)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (item.isFlaggedFailedOrMissing) CoralWarn else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Surface(
                color = Brass500.copy(alpha = 0.12f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = rep.parAsrNegotiationTip,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(10.dp),
                )
            }
        }
    }
}

// ----------------------------------------------------------------------------
// 3. ESCALATION-CLAUSE CAP VS. SELLER-ASSIST NET-PROCEEDS OFFER SIMULATOR
// ----------------------------------------------------------------------------
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EscalationVsSellerAssistOfferCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    val rep = state.wave4PaHouseHuntEdge.escalationOfferReport
    val cfg = rep.config

    var baseInput by remember(cfg.baseOfferDollars) { mutableStateOf(cfg.baseOfferDollars.toInt().toString()) }
    var ceilInput by remember(cfg.hardCeilingDollars) { mutableStateOf(cfg.hardCeilingDollars.toInt().toString()) }
    var assistInput by remember(cfg.requestedSellerAssistDollars) { mutableStateOf(cfg.requestedSellerAssistDollars.toInt().toString()) }
    var pitiCapInput by remember(cfg.hardMonthlyPitiCapDollars) { mutableStateOf(cfg.hardMonthlyPitiCapDollars.toInt().toString()) }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Emerald800),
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
                    Icon(Icons.Outlined.TrendingUp, contentDescription = null, tint = Brass400, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "ESCALATION CLAUSE vs. SELLER-ASSIST SIMULATOR",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Brass400,
                    )
                }
                Surface(
                    color = Color.White.copy(alpha = 0.16f),
                    shape = CircleShape,
                ) {
                    Text(
                        text = "Max ${rep.maxLtvAllowedAssistPercent.toInt()}% Assist",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Text(
                text = rep.recommendationHeadline,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )

            Surface(
                color = Color.White.copy(alpha = 0.95f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(12.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = baseInput,
                            onValueChange = { baseInput = it },
                            label = { Text("Base Offer $") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = ceilInput,
                            onValueChange = { ceilInput = it },
                            label = { Text("Hard Ceiling $") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = assistInput,
                            onValueChange = { assistInput = it },
                            label = { Text("Seller Assist $") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = pitiCapInput,
                            onValueChange = { pitiCapInput = it },
                            label = { Text("Max PITI $/mo") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(1_000.0, 2_500.0, 5_000.0).forEach { inc ->
                            FilterChip(
                                selected = kotlin.math.abs(cfg.escalationIncrementDollars - inc) < 50.0,
                                onClick = {
                                    viewModel.updateEscalationOfferConfig(
                                        cfg.copy(
                                            baseOfferDollars = baseInput.toDoubleOrNull() ?: cfg.baseOfferDollars,
                                            hardCeilingDollars = ceilInput.toDoubleOrNull() ?: cfg.hardCeilingDollars,
                                            requestedSellerAssistDollars = assistInput.toDoubleOrNull() ?: cfg.requestedSellerAssistDollars,
                                            hardMonthlyPitiCapDollars = pitiCapInput.toDoubleOrNull() ?: cfg.hardMonthlyPitiCapDollars,
                                            escalationIncrementDollars = inc,
                                        )
                                    )
                                },
                                label = { Text("+${MoneyFormat.wholeDollars(inc)} Step", style = MaterialTheme.typography.labelSmall) },
                            )
                        }
                    }
                    Button(
                        onClick = {
                            val b = baseInput.toDoubleOrNull() ?: cfg.baseOfferDollars
                            val c = maxOf(b, ceilInput.toDoubleOrNull() ?: cfg.hardCeilingDollars)
                            val a = assistInput.toDoubleOrNull() ?: cfg.requestedSellerAssistDollars
                            val pCap = pitiCapInput.toDoubleOrNull() ?: cfg.hardMonthlyPitiCapDollars
                            viewModel.updateEscalationOfferConfig(
                                cfg.copy(
                                    baseOfferDollars = b,
                                    hardCeilingDollars = c,
                                    requestedSellerAssistDollars = a,
                                    hardMonthlyPitiCapDollars = pCap,
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald800, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Recalculate Seller Net & PITI Cap", fontWeight = FontWeight.Bold)
                    }
                }
            }

            rep.tiers.forEach { t ->
                Surface(
                    color = Color.White.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(12.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "${t.tierLabel}: ${MoneyFormat.wholeDollars(t.grossContractPriceDollars)}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Brass400,
                            )
                            Text(
                                text = if (t.staysUnderHardPitiCap) "Within PITI Cap ✓" else "Over Cap!",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (t.staysUnderHardPitiCap) Color(0xFF86EFAC) else Color(0xFFFCA5A5),
                            )
                        }
                        Text(
                            text = "Seller Nets: ${MoneyFormat.wholeDollars(t.netProceedsToSellerDollars)} (after ${MoneyFormat.wholeDollars(t.allowedSellerAssistDollars)} assist + PA tax & comm)",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White,
                        )
                        Text(
                            text = "Your Wire: ${MoneyFormat.maskableWhole(t.buyerExactCashToCloseDollars, privacyBlur)} · PITI: ${MoneyFormat.wholeDollars(t.buyerMonthlyPitiPlusHoaPmiDollars)}/mo (${String.format(Locale.US, "%.1f%%", t.buyerBackEndDtiPercent)} DTI)",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.85f),
                        )
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------------------------------
// 4. HEAD-TO-HEAD FINALIST MATRIX (COMPARE TOP 2–3 REAL SAVED PA HOMES)
// ----------------------------------------------------------------------------
@Composable
fun HeadToHeadFinalistMatrixCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    val rep = state.wave4PaHouseHuntEdge.finalistMatrixReport

    Card(
        shape = RoundedCornerShape(22.dp),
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
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.CompareArrows, contentDescription = null, tint = Emerald500, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Head-to-Head PA Finalist Matrix (Top 2–3 Homes)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
            }

            Text(
                text = rep.summaryVerdict,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = if (rep.hasTwoOrMoreRealSavedHomes) Emerald500 else MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (rep.hasTwoOrMoreRealSavedHomes) {
                rep.finalistColumns.forEach { col ->
                    val borderAccent = if (col.isRecommendedWinner) Emerald500 else Brass500
                    Surface(
                        color = borderAccent.copy(alpha = if (col.isRecommendedWinner) 0.14f else 0.08f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(12.dp),
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = (if (col.isRecommendedWinner) "★ WINNER · " else "") + "[${col.letterGrade}] ${col.address}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = borderAccent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = "${MoneyFormat.wholeDollars(col.askingPriceDollars)} (${MoneyFormat.wholeDollars(col.pricePerSqFtDollars)}/sf)",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                W4Stat("Closing Wire", MoneyFormat.maskableWhole(col.exactClosingWireNeededDollars, privacyBlur), MaterialTheme.colorScheme.onSurface)
                                W4Stat("True All-In/Mo", "${MoneyFormat.wholeDollars(col.trueAllInMonthlyCostDollars)}/mo", borderAccent)
                                W4Stat("Post-Close Runway", String.format(Locale.US, "%.1f mo", col.postCloseRunwayMonths), Emerald500)
                            }
                            Text(
                                text = "Down: ${MoneyFormat.wholeDollars(col.downPaymentDollars)} · Back-End DTI: ${String.format(Locale.US, "%.1f%%", col.backEndDtiPercent)}" +
                                    (col.tourConsensusPercent?.let { " · Tour Consensus: $it%" } ?: " · Tour Score: Unrated"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------------------------------
// 5. SOLAR ROOF LEASE / PPA VS. OWNED-SOLAR PA LISTING EVALUATOR
// ----------------------------------------------------------------------------
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PaSolarListingEvaluatorCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val rep = state.wave4PaHouseHuntEdge.solarEvaluationReport
    val cfg = rep.config

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Stars, contentDescription = null, tint = Brass500, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Solar Roof Lease / PPA vs. Owned-Solar PA Evaluator",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                )
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(
                    "OWNED_OUTRIGHT" to "Owned Outright ✓",
                    "SOLAR_LOAN_SELLER_PAYOFF" to "Financed (UCC-1 Loan)",
                    "ASSUMABLE_LEASE_OR_PPA" to "20-Yr Lease / PPA",
                ).forEach { (k, lbl) ->
                    FilterChip(
                        selected = cfg.ownershipType == k,
                        onClick = { viewModel.updatePaSolarConfig(cfg.copy(ownershipType = k)) },
                        label = { Text(lbl, style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(6.0, 8.0, 10.5, 14.0).forEach { kw ->
                    FilterChip(
                        selected = kotlin.math.abs(cfg.systemSizeKw - kw) < 0.4,
                        onClick = { viewModel.updatePaSolarConfig(cfg.copy(systemSizeKw = kw)) },
                        label = { Text("${kw} kW", style = MaterialTheme.typography.labelSmall) },
                    )
                }
                listOf(4 to "New Roof (<5y)", 12 to "Mid Roof (12y)", 18 to "Aging Roof (18y)").forEach { (age, lbl) ->
                    FilterChip(
                        selected = kotlin.math.abs(cfg.currentRoofAgeYears - age) <= 3,
                        onClick = { viewModel.updatePaSolarConfig(cfg.copy(currentRoofAgeYears = age)) },
                        label = { Text(lbl, style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }

            if (cfg.ownershipType == "ASSUMABLE_LEASE_OR_PPA") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(125.0, 165.0, 225.0).forEach { mo ->
                        FilterChip(
                            selected = kotlin.math.abs(cfg.monthlyLeaseOrPpaDollars - mo) < 10.0,
                            onClick = { viewModel.updatePaSolarConfig(cfg.copy(monthlyLeaseOrPpaDollars = mo)) },
                            label = { Text("Lease ${MoneyFormat.wholeDollars(mo)}/mo", style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                }
            }

            val verdictColor = when (rep.verdictCode) {
                "ASSET_BOOSTER" -> Emerald500
                "REQUIRE_SELLER_LOAN_PAYOFF" -> AmberWarn
                else -> CoralWarn
            }
            Surface(
                color = verdictColor.copy(alpha = 0.12f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(12.dp),
                ) {
                    Text(
                        text = rep.verdictHeadline,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = verdictColor,
                    )
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        W4Stat("PA Net-Meter", "+${MoneyFormat.wholeDollars(rep.estMonthlyPecoPplNetMeteringSavingsDollars)}/mo", Emerald500)
                        W4Stat("PA SRECs", "${MoneyFormat.wholeDollars(rep.estAnnualPaSrecValueDollars)}/yr", Brass500)
                        W4Stat("DTI Drag", "-${MoneyFormat.wholeDollars(rep.buyingPowerLostFromLeaseDtiDollars)}", CoralWarn)
                    }
                    rep.titleAndContractChecklist.forEach { bullet ->
                        Text(
                            text = "• $bullet",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------------------------------
// 6. SHOWING QUICK-NOTE & ROOM-TAGGED PHOTO ORGANIZER
// ----------------------------------------------------------------------------
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShowingRoomTaggedPhotoOrganizerCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val rep = state.wave4PaHouseHuntEdge.roomOrganizerReport
    val realHomes = remember(state.savedProperties) {
        state.savedProperties.filterNot { it.id.startsWith("prop_sample_") }
    }

    var selectedRoomTag by remember { mutableStateOf("BASEMENT") }
    var filterRoomTag by remember { mutableStateOf("ALL") }
    var selectedPropertyId by remember(realHomes) { mutableStateOf(realHomes.firstOrNull()?.id.orEmpty()) }
    var customHomeLabel by remember { mutableStateOf("") }
    var noteInput by remember { mutableStateOf("") }
    var isRedFlagInput by remember { mutableStateOf(false) }
    var attachedPhotoPath by remember { mutableStateOf("") }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var previewPhotoPath by remember { mutableStateOf<String?>(null) }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { ok ->
        val uri = pendingCameraUri
        if (ok && uri != null) {
            scope.launch {
                MlKitDocumentScanner.persistMediaCopy(context, uri, prefix = "tour_room")?.let { saved ->
                    attachedPhotoPath = saved
                }
            }
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                MlKitDocumentScanner.persistMediaCopy(context, uri, prefix = "tour_room")?.let { saved ->
                    attachedPhotoPath = saved
                }
            }
        }
    }

    Card(
        shape = RoundedCornerShape(22.dp),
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
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.HomeWork, contentDescription = null, tint = Emerald500, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Showing Quick-Note & Room-Tagged Photo Vault",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
                if (rep.redFlagCount > 0) {
                    Surface(
                        color = CoralWarn.copy(alpha = 0.16f),
                        shape = CircleShape,
                    ) {
                        Text(
                            text = "${rep.redFlagCount} Red Flag(s)",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = CoralWarn,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            if (realHomes.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    realHomes.take(4).forEach { h ->
                        FilterChip(
                            selected = selectedPropertyId == h.id,
                            onClick = { selectedPropertyId = h.id },
                            label = { Text(h.address.take(22), style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                }
            } else {
                OutlinedTextField(
                    value = customHomeLabel,
                    onValueChange = { customHomeLabel = it },
                    label = { Text("Tour Address / Nickname (e.g. 14 Maple St)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                FlagshipV57Engine.canonicalRoomTags.forEach { (tagKey, label) ->
                    FilterChip(
                        selected = selectedRoomTag == tagKey,
                        onClick = { selectedRoomTag = tagKey },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }

            OutlinedTextField(
                value = noteInput,
                onValueChange = { noteInput = it },
                label = { Text("Quick Tour Observation (e.g. 2019 Trane furnace, dry sump pit)") },
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val (_, uri) = MlKitDocumentScanner.createTempCameraCaptureUri(context, "room")
                            pendingCameraUri = uri
                            cameraLauncher.launch(uri)
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Snap")
                    }
                    OutlinedButton(
                        onClick = { galleryLauncher.launch("image/*") },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Photo")
                    }
                }
                FilterChip(
                    selected = isRedFlagInput,
                    onClick = { isRedFlagInput = !isRedFlagInput },
                    leadingIcon = {
                        Icon(
                            imageVector = if (isRedFlagInput) Icons.Outlined.WarningAmber else Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    label = { Text("Red Flag") },
                )
            }

            if (attachedPhotoPath.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LocalStoredPhotoThumbnail(
                        storedPath = attachedPhotoPath,
                        contentDescription = "Attached room photo",
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(10.dp)),
                    )
                    Text("Room photo attached ✓", style = MaterialTheme.typography.labelMedium, color = Emerald500, fontWeight = FontWeight.Bold)
                    TextButton(onClick = { attachedPhotoPath = "" }) { Text("Clear") }
                }
            }

            Button(
                onClick = {
                    val matchedHome = realHomes.firstOrNull { it.id == selectedPropertyId }
                    val homeLbl = matchedHome?.address ?: customHomeLabel.ifBlank { "Open House Tour" }
                    if (noteInput.isNotBlank()) {
                        viewModel.addRoomTaggedTourNote(
                            propertyId = matchedHome?.id.orEmpty(),
                            propertyLabel = homeLbl,
                            roomTag = selectedRoomTag,
                            noteText = noteInput,
                            photoUri = attachedPhotoPath,
                            isRedFlag = isRedFlagInput,
                        )
                        noteInput = ""
                        attachedPhotoPath = ""
                        isRedFlagInput = false
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(6.dp))
                Text("Save Room-Tagged Tour Note Offline", fontWeight = FontWeight.Bold)
            }

            if (rep.allNotes.isNotEmpty()) {
                HorizontalDivider()
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = filterRoomTag == "ALL",
                        onClick = { filterRoomTag = "ALL" },
                        label = { Text("All Rooms (${rep.allNotes.size})", style = MaterialTheme.typography.labelSmall) },
                    )
                    FlagshipV57Engine.canonicalRoomTags.forEach { (k, lbl) ->
                        val cnt = rep.notesByRoomTag[k]?.size ?: 0
                        if (cnt > 0) {
                            FilterChip(
                                selected = filterRoomTag == k,
                                onClick = { filterRoomTag = k },
                                label = { Text("${lbl.substringBefore(" ")} ($cnt)", style = MaterialTheme.typography.labelSmall) },
                            )
                        }
                    }
                }

                val visibleNotes = if (filterRoomTag == "ALL") rep.allNotes else rep.notesByRoomTag[filterRoomTag].orEmpty()
                visibleNotes.take(12).forEach { n ->
                    val roomLabel = FlagshipV57Engine.canonicalRoomTags.firstOrNull { it.first == n.roomTag }?.second ?: n.roomTag
                    Surface(
                        color = if (n.isRedFlag) CoralWarn.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = n.photoUri.isNotBlank()) { previewPhotoPath = n.photoUri },
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(10.dp),
                        ) {
                            if (n.photoUri.isNotBlank()) {
                                LocalStoredPhotoThumbnail(
                                    storedPath = n.photoUri,
                                    contentDescription = "Tour room photo",
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(10.dp)),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "[$roomLabel] ${n.propertyLabel}" + if (n.isRedFlag) " · ⚠ FLAG" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (n.isRedFlag) CoralWarn else Emerald500,
                                )
                                Text(
                                    text = n.noteText,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                            IconButton(onClick = { viewModel.deleteRoomTaggedTourNote(n.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }

    val activePreview = previewPhotoPath
    if (!activePreview.isNullOrBlank()) {
        AlertDialog(
            onDismissRequest = { previewPhotoPath = null },
            title = { Text("Room-Tagged Showing Photo", fontWeight = FontWeight.Bold) },
            text = {
                LocalStoredPhotoThumbnail(
                    storedPath = activePreview,
                    contentDescription = "Full room photo",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(380.dp)
                        .clip(RoundedCornerShape(16.dp)),
                )
            },
            confirmButton = {
                TextButton(onClick = { previewPhotoPath = null }) { Text("Close") }
            },
        )
    }
}

@Composable
private fun W4Stat(label: String, value: String, color: Color) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = color)
    }
}
