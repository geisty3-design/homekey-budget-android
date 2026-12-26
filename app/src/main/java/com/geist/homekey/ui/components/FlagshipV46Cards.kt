package com.geist.homekey.ui.components

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.HomeWork
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.LocationCity
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.geist.homekey.ui.HomeKeyUiState
import com.geist.homekey.ui.HomeKeyViewModel
import com.geist.homekey.ui.theme.AmberWarn
import com.geist.homekey.ui.theme.Brass400
import com.geist.homekey.ui.theme.Brass500
import com.geist.homekey.ui.theme.CoralWarn
import com.geist.homekey.ui.theme.Emerald500
import com.geist.homekey.ui.theme.Emerald950
import com.geist.homekey.ui.theme.MoneyFormat
import java.util.Locale
import kotlin.math.abs

// ============================================================================
// 1. UNIFIED "TRUE MONTHLY COST BY ADDRESS" SCORECARD (Home -> Saved Homes)
// ============================================================================

@Composable
fun TrueMonthlyCostByAddressCard(
    state: HomeKeyUiState,
) {
    val r = state.unifiedTrueLocationCostReport
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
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
                        imageVector = Icons.Outlined.HomeWork,
                        contentDescription = null,
                        tint = Emerald500,
                        modifier = Modifier.size(21.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "True Monthly Cost by Address",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "PITI + PA CLR Tax + EIT + Heat/Water + Commute",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (r.rows.size >= 2) {
                    Surface(
                        color = Emerald500.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(999.dp),
                    ) {
                        Text(
                            text = "Spread ${MoneyFormat.maskableWhole(r.monthlySpreadBetweenBestAndHighest, privacyBlur)}/mo",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Emerald500,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = r.summaryHeadline,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))

            r.rows.take(6).forEachIndexed { idx, row ->
                val isWinner = idx == 0 && r.rows.size >= 2
                Surface(
                    color = if (isWinner) Emerald500.copy(alpha = 0.11f) else MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(15.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = (if (isWinner) "★ #1 " else "") + row.addressLabel,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isWinner) Emerald500 else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "${MoneyFormat.maskableWhole(row.trueAllInMonthlyLocationCost, privacyBlur)}/mo",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Emerald500,
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        val eitStr = when {
                            abs(row.monthlyLocalEitTaxEffect) < 2.0 -> "EIT $0"
                            row.monthlyLocalEitTaxEffect > 0 -> "EIT +${MoneyFormat.maskableWhole(row.monthlyLocalEitTaxEffect, privacyBlur)}"
                            else -> "EIT -${MoneyFormat.maskableWhole(abs(row.monthlyLocalEitTaxEffect), privacyBlur)}"
                        }
                        Text(
                            text = "PITI ${MoneyFormat.maskableWhole(row.monthlyPitiWithTaxGuard, privacyBlur)} · " +
                                "Heat/Water ${MoneyFormat.maskableWhole(row.monthlyHeatingAndWaterReserve, privacyBlur)} · " +
                                "Commute ${MoneyFormat.maskableWhole(row.monthlyCommuteAndEzPass, privacyBlur)} · $eitStr",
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
// 2. PA COMMON LEVEL RATIO (CLR) SCHOOL-TAX APPEAL CARD (Closing Plan & Studio)
// ============================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PaClrSchoolTaxAppealCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val r = state.paClrAppealReport
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"

    var sellerTaxInput by remember(r.sellerCurrentAnnualTax) {
        mutableStateOf(
            if ((state.settings["paSellerCurrentAnnualTax"]?.toDoubleOrNull() ?: 0.0) > 0.0) {
                r.sellerCurrentAnnualTax.toInt().toString()
            } else ""
        )
    }

    val riskCol = when (r.appealRiskLevel) {
        "HIGH_APPEAL_RISK" -> CoralWarn
        "MODERATE_WATCH" -> AmberWarn
        else -> Emerald500
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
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
                        imageVector = Icons.Outlined.Gavel,
                        contentDescription = null,
                        tint = riskCol,
                        modifier = Modifier.size(21.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "PA School-Tax CLR Appeal Checker",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "${r.selectedCounty.countyLabel} · ${r.effectiveClrPercent}% CLR · ${r.effectiveCombinedMillage} mills",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Surface(
                    color = riskCol.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(999.dp),
                ) {
                    Text(
                        text = r.riskBadgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = riskCol,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                r.presets.filter { it.key != "CUSTOM" }.take(6).forEach { p ->
                    FilterChip(
                        selected = p.key == r.selectedCounty.key,
                        onClick = { viewModel.updatePaClrSchoolTaxParams(countyKey = p.key) },
                        label = { Text(p.countyLabel.replace(" County", "")) },
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = sellerTaxInput,
                onValueChange = { txt ->
                    sellerTaxInput = txt
                    val parsed = txt.replace(",", "").replace("$", "").trim().toDoubleOrNull()
                    if (parsed != null) {
                        viewModel.updatePaClrSchoolTaxParams(sellerCurrentAnnualTax = parsed)
                    } else if (txt.isBlank()) {
                        viewModel.updatePaClrSchoolTaxParams(sellerCurrentAnnualTax = 0.0)
                    }
                },
                label = { Text("Seller's Current Listed Annual Tax $ (MLS)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(12.dp))

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                V46MetricCol(
                    label = "Current Tax",
                    value = "${MoneyFormat.maskableWhole(r.sellerCurrentAnnualTax, privacyBlur)}/yr",
                )
                V46MetricCol(
                    label = "Post-CLR Tax",
                    value = "${MoneyFormat.maskableWhole(r.reassessedPostAppealAnnualTax, privacyBlur)}/yr",
                    accent = riskCol,
                )
                V46MetricCol(
                    label = "Escrow Jump",
                    value = "+${MoneyFormat.maskableWhole(r.monthlyEscrowJumpIfAppealed, privacyBlur)}/mo",
                    accent = riskCol,
                    alignEnd = true,
                )
            }

            Spacer(Modifier.height(8.dp))
            Text(
                text = r.statusHeadline,
                style = MaterialTheme.typography.bodySmall,
                color = if (r.appealRiskLevel == "HIGH_APPEAL_RISK") CoralWarn else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// ============================================================================
// 3. FOCUSED 4-TAB PA LOCATION & SELLER-LEVERAGE STUDIO (Home -> Saved Homes)
// ============================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PaLocationIntelligenceStudioCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    var studioTab by remember { mutableStateOf("CLR") }
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = "PA Township, Utility, Commute & DOM Studio",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "Switch tools below to tune PA taxes, paycheck EIT, utilities, commute & seller leverage",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))

            ScreenSectionPillBar(
                options = listOf(
                    SectionPillOption("CLR", "School-Tax CLR"),
                    SectionPillOption("EIT", "PA Local EIT"),
                    SectionPillOption("UTIL_COMMUTE", "Heat, Well & Drive"),
                    SectionPillOption("DOM", "DOM & Price Cuts"),
                ),
                selectedKey = studioTab,
                onSelect = { studioTab = it },
            )

            Spacer(Modifier.height(14.dp))

            when (studioTab) {
                "CLR" -> {
                    PaClrStudioPane(state = state, viewModel = viewModel, privacyBlur = privacyBlur)
                }
                "EIT" -> {
                    PaLocalEitStudioPane(state = state, viewModel = viewModel, privacyBlur = privacyBlur)
                }
                "UTIL_COMMUTE" -> {
                    PaHeatingWellAndCommutePane(state = state, viewModel = viewModel, privacyBlur = privacyBlur)
                }
                "DOM" -> {
                    ListingDomLeveragePane(state = state, viewModel = viewModel, privacyBlur = privacyBlur)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PaClrStudioPane(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
    privacyBlur: Boolean,
) {
    val r = state.paClrAppealReport
    var sellerTaxInput by remember(r.sellerCurrentAnnualTax) {
        mutableStateOf(
            if ((state.settings["paSellerCurrentAnnualTax"]?.toDoubleOrNull() ?: 0.0) > 0.0) {
                r.sellerCurrentAnnualTax.toInt().toString()
            } else ""
        )
    }
    val riskCol = when (r.appealRiskLevel) {
        "HIGH_APPEAL_RISK" -> CoralWarn
        "MODERATE_WATCH" -> AmberWarn
        else -> Emerald500
    }

    Column {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            r.presets.filter { it.key != "CUSTOM" }.forEach { p ->
                FilterChip(
                    selected = p.key == r.selectedCounty.key,
                    onClick = { viewModel.updatePaClrSchoolTaxParams(countyKey = p.key) },
                    label = { Text("${p.countyLabel.replace(" County", "")} (${p.clrPercent}%)") },
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = sellerTaxInput,
            onValueChange = { txt ->
                sellerTaxInput = txt
                val parsed = txt.replace(",", "").replace("$", "").trim().toDoubleOrNull()
                if (parsed != null) {
                    viewModel.updatePaClrSchoolTaxParams(sellerCurrentAnnualTax = parsed)
                } else if (txt.isBlank()) {
                    viewModel.updatePaClrSchoolTaxParams(sellerCurrentAnnualTax = 0.0)
                }
            },
            label = { Text("Seller's MLS Annual Property Tax $") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(10.dp))
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            V46MetricCol(
                label = "Implied Assessed",
                value = MoneyFormat.maskableWhole(r.impliedPostSaleAssessedValue, privacyBlur),
            )
            V46MetricCol(
                label = "Post-Appeal Tax",
                value = "${MoneyFormat.maskableWhole(r.reassessedPostAppealAnnualTax, privacyBlur)}/yr",
                accent = riskCol,
            )
            V46MetricCol(
                label = "Escrow Risk",
                value = "+${MoneyFormat.maskableWhole(r.monthlyEscrowJumpIfAppealed, privacyBlur)}/mo",
                accent = riskCol,
                alignEnd = true,
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = r.statusHeadline,
            style = MaterialTheme.typography.bodySmall,
            color = if (r.appealRiskLevel == "HIGH_APPEAL_RISK") CoralWarn else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PaLocalEitStudioPane(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
    privacyBlur: Boolean,
) {
    val r = state.paLocalEitReport
    val deltaCol = when {
        r.monthlyTakeHomeDeltaDollars > 2.0 -> Emerald500
        r.monthlyTakeHomeDeltaDollars < -2.0 -> CoralWarn
        else -> MaterialTheme.colorScheme.onSurface
    }

    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.LocationCity, contentDescription = null, tint = Emerald500, modifier = Modifier.size(19.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = "Current Municipality PA Local EIT %",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            listOf(1.0, 1.5, 2.05, 2.5, 3.6, 3.75).forEach { pct ->
                FilterChip(
                    selected = abs(r.currentLocalEitPercent - pct) < 0.03,
                    onClick = { viewModel.updatePaLocalEitParams(currentEitPct = pct) },
                    label = { Text("${pct}%") },
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Text(
            text = "Target Home Township / Borough PA Local EIT %",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            r.presets.forEach { p ->
                FilterChip(
                    selected = abs(r.targetLocalEitPercent - p.eitPercent) < 0.03,
                    onClick = { viewModel.updatePaLocalEitParams(targetEitPct = p.eitPercent) },
                    label = { Text(p.label) },
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            V46MetricCol(
                label = "Current EIT",
                value = "${MoneyFormat.maskableWhole(r.currentAnnualEitDollars, privacyBlur)}/yr",
            )
            V46MetricCol(
                label = "Target EIT",
                value = "${MoneyFormat.maskableWhole(r.targetAnnualEitDollars, privacyBlur)}/yr",
            )
            V46MetricCol(
                label = "Paycheck Delta",
                value = "${if (r.monthlyTakeHomeDeltaDollars >= 0) "+" else "-"}${MoneyFormat.maskableWhole(abs(r.monthlyTakeHomeDeltaDollars), privacyBlur)}/mo",
                accent = deltaCol,
                alignEnd = true,
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = r.statusHeadline,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PaHeatingWellAndCommutePane(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
    privacyBlur: Boolean,
) {
    val h = state.paHeatingWaterReport
    val c = state.paCommuteReport

    var targetMilesInput by remember(c.targetRoundTripMiles) {
        mutableStateOf(c.targetRoundTripMiles.toInt().toString())
    }
    var ezPassInput by remember(c.dailyEzPassDollars) {
        mutableStateOf(if (c.dailyEzPassDollars > 0.0) c.dailyEzPassDollars.toString() else "")
    }

    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.LocalFireDepartment, contentDescription = null, tint = Brass500, modifier = Modifier.size(19.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = "PA Heating Fuel & Water/Sewer System",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            listOf(
                "NATURAL_GAS" to "Natural Gas",
                "HEAT_PUMP" to "Heat Pump",
                "PROPANE" to "Propane",
                "HEATING_OIL" to "Heating Oil",
                "ELECTRIC_BASEBOARD" to "Baseboard",
            ).forEach { (key, label) ->
                FilterChip(
                    selected = h.heatingProfileKey == key,
                    onClick = { viewModel.updatePaHeatingAndWaterProfile(heatingKey = key) },
                    label = { Text(label) },
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = h.waterSewerProfileKey == "PUBLIC_WATER_SEWER",
                onClick = { viewModel.updatePaHeatingAndWaterProfile(waterSewerKey = "PUBLIC_WATER_SEWER") },
                label = { Text("Public Water/Sewer") },
            )
            FilterChip(
                selected = h.waterSewerProfileKey == "PRIVATE_WELL_SEPTIC",
                onClick = { viewModel.updatePaHeatingAndWaterProfile(waterSewerKey = "PRIVATE_WELL_SEPTIC") },
                label = { Text("Private Well & Septic") },
            )
        }

        Spacer(Modifier.height(10.dp))
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            V46MetricCol(
                label = "Avg Heat + Elec",
                value = "${MoneyFormat.maskableWhole(h.avgMonthlyHeatingAndElectricDollars, privacyBlur)}/mo",
            )
            V46MetricCol(
                label = "Jan Cold Peak",
                value = MoneyFormat.maskableWhole(h.peakJanuaryHeatingMonthDollars, privacyBlur),
                accent = AmberWarn,
            )
            V46MetricCol(
                label = "Water / Septic",
                value = "${MoneyFormat.maskableWhole(h.monthlyWaterSewerOrSepticReserveDollars, privacyBlur)}/mo",
                alignEnd = true,
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = h.upfrontPaInspectionNote,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(Modifier.height(12.dp))
        HorizontalDivider()
        Spacer(Modifier.height(10.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.DirectionsCar, contentDescription = null, tint = Emerald500, modifier = Modifier.size(19.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = "PA Commute & Turnpike E-ZPass Calculator",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            OutlinedTextField(
                value = targetMilesInput,
                onValueChange = { txt ->
                    targetMilesInput = txt
                    txt.trim().toDoubleOrNull()?.let { viewModel.updatePaCommuteParams(targetRtMiles = it) }
                },
                label = { Text("Round-Trip Miles") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = ezPassInput,
                onValueChange = { txt ->
                    ezPassInput = txt
                    val tolls = txt.replace("$", "").trim().toDoubleOrNull() ?: 0.0
                    viewModel.updatePaCommuteParams(dailyEzPass = tolls)
                },
                label = { Text("Daily E-ZPass $") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            V46MetricCol(
                label = "Fuel + Wear",
                value = "${MoneyFormat.maskableWhole(c.targetMonthlyFuelDollars + c.targetMonthlyWearAndTearDollars, privacyBlur)}/mo",
            )
            V46MetricCol(
                label = "E-ZPass Tolls",
                value = "${MoneyFormat.maskableWhole(c.targetMonthlyEzPassDollars, privacyBlur)}/mo",
            )
            V46MetricCol(
                label = "Total Commute",
                value = "${MoneyFormat.maskableWhole(c.targetTotalMonthlyCommuteDollars, privacyBlur)}/mo",
                accent = if (c.monthlyCommuteDeltaDollars > 15.0) AmberWarn else Emerald500,
                alignEnd = true,
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = c.statusHeadline +
                if (c.realObservedMonthlyFuelSpend > 0.0) {
                    " (Real 90d checkbook fuel avg: ${MoneyFormat.maskableWhole(c.realObservedMonthlyFuelSpend, privacyBlur)}/mo)"
                } else "",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ListingDomLeveragePane(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
    privacyBlur: Boolean,
) {
    val r = state.listingDomLeverageReport
    val firstRow = r.rows.first()

    var selectedPropId by remember(firstRow.propertyId) { mutableStateOf(firstRow.propertyId) }
    val activeRow = r.rows.firstOrNull { it.propertyId == selectedPropId } ?: firstRow
    var domInput by remember(activeRow.propertyId, activeRow.daysOnMarket) {
        mutableStateOf(if (activeRow.daysOnMarket > 0) activeRow.daysOnMarket.toString() else "")
    }
    var origPriceInput by remember(activeRow.propertyId, activeRow.originalListPrice) {
        mutableStateOf(if (activeRow.priceCutDollars > 0.0) activeRow.originalListPrice.toInt().toString() else "")
    }

    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Sell, contentDescription = null, tint = Brass500, modifier = Modifier.size(19.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = "Days on Market (DOM) & Price-Cut Leverage",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
            )
        }

        if (r.rows.size > 1) {
            Spacer(Modifier.height(6.dp))
            r.rows.forEach { row ->
                FilterChip(
                    selected = row.propertyId == activeRow.propertyId,
                    onClick = { selectedPropId = row.propertyId },
                    label = {
                        Text(
                            text = "${row.addressLabel.take(22)} (${row.leverageScore}/100)",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            OutlinedTextField(
                value = domInput,
                onValueChange = { txt -> domInput = txt },
                label = { Text("Days on Market") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = origPriceInput,
                onValueChange = { txt -> origPriceInput = txt },
                label = { Text("Orig. List Price $") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1.25f),
            )
        }
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = {
                viewModel.updatePropertyDomAndLocationMeta(
                    propertyId = activeRow.propertyId,
                    daysOnMarket = domInput.trim().toIntOrNull() ?: 0,
                    originalListPrice = origPriceInput.replace(",", "").replace("$", "").trim().toDoubleOrNull()
                        ?: activeRow.askingPrice,
                )
            },
            colors = ButtonDefaults.buttonColors(
                containerColor = Brass400,
                contentColor = Emerald950,
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Calculate Seller Leverage", fontWeight = FontWeight.Bold)
        }

        Spacer(Modifier.height(10.dp))
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            V46MetricCol(
                label = "Leverage Score",
                value = "${activeRow.leverageScore}/100",
                accent = if (activeRow.leverageScore >= 45) Emerald500 else Brass500,
            )
            V46MetricCol(
                label = "Target Offer",
                value = MoneyFormat.maskableWhole(activeRow.suggestedNegotiatedOfferPrice, privacyBlur),
                accent = Emerald500,
            )
            V46MetricCol(
                label = "Seller Assist Ask",
                value = "${activeRow.suggestedSellerAssistPercent}%",
                alignEnd = true,
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = "${activeRow.leverageTierLabel} · ${r.summaryHeadline}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun V46MetricCol(
    label: String,
    value: String,
    accent: Color = MaterialTheme.colorScheme.onSurface,
    alignEnd: Boolean = false,
) {
    Column(
        horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.ExtraBold,
            color = accent,
        )
    }
}
