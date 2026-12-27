package com.geist.homekey.ui.components

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.RequestQuote
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Splitscreen
import androidx.compose.material.icons.outlined.Stars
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
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.geist.homekey.domain.FlagshipV47Engine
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
import kotlin.math.abs

// ============================================================================
// 1. ITEMIZED MULTI-CATEGORY RECEIPT OCR SPLITTER (Checkbook -> Ledger)
// ============================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MultiCategoryReceiptSplitterCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    var expanded by remember { mutableStateOf(false) }
    var merchantInput by remember { mutableStateOf("Costco") }
    var receiptLinesInput by remember { mutableStateOf("") }
    var grandTotalInput by remember { mutableStateOf("") }

    val plan = remember(merchantInput, receiptLinesInput, grandTotalInput) {
        FlagshipV47Engine.parseAndSplitReceiptItems(
            merchantName = merchantInput,
            rawReceiptText = receiptLinesInput,
            overrideGrandTotal = grandTotalInput.replace(",", "").replace("$", "").trim().toDoubleOrNull(),
        )
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Splitscreen,
                        contentDescription = null,
                        tint = Emerald500,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Big-Box Multi-Category Receipt Splitter",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Split Costco / Target / Walmart runs across categories",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        listOf("Costco", "Target", "Walmart", "Sam's Club", "Giant").forEach { store ->
                            FilterChip(
                                selected = merchantInput.equals(store, ignoreCase = true),
                                onClick = { merchantInput = store },
                                label = { Text(store) },
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        OutlinedTextField(
                            value = merchantInput,
                            onValueChange = { merchantInput = it },
                            label = { Text("Store Name") },
                            singleLine = true,
                            modifier = Modifier.weight(1.2f),
                        )
                        OutlinedTextField(
                            value = grandTotalInput,
                            onValueChange = { grandTotalInput = it },
                            label = { Text("Receipt Total $ (Opt)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = receiptLinesInput,
                        onValueChange = { receiptLinesInput = it },
                        label = { Text("Paste OCR / Item Lines (e.g. ORGANIC MILK 7.49)") },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    if (plan.categorySplits.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        HorizontalDivider()
                        Spacer(Modifier.height(8.dp))

                        plan.categorySplits.forEach { sp ->
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp),
                            ) {
                                Text(
                                    text = "${sp.categoryLabel} (${sp.itemCount} item${if (sp.itemCount == 1) "" else "s"})",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = MoneyFormat.maskableCents(sp.allocatedTotalWithTaxDollars, privacyBlur),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Emerald500,
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = {
                                viewModel.splitAndLogMultiCategoryReceipt(
                                    merchantName = plan.merchantName,
                                    splits = plan.categorySplits,
                                )
                                receiptLinesInput = ""
                                grandTotalInput = ""
                                expanded = false
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Brass400,
                                contentColor = Emerald950,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Outlined.ReceiptLong, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Log ${plan.categorySplits.size} Category Splits (${MoneyFormat.exactCents(plan.finalGrandTotalDollars)})",
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
    }
}

// ============================================================================
// 2 & 3. SEASONAL CURVES + BULK ORGANIZATION MERGE STUDIO (Checkbook -> Orgs)
// ============================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SeasonalCurveAndBulkMergeStudioCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    var mode by remember { mutableStateOf("MERGE") }
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    val seasonal = state.seasonalCurveReport
    val merge = state.organizationMergeReport

    var customMatch by remember { mutableStateOf("") }
    var customClean by remember { mutableStateOf("") }
    var selectedCatId by remember { mutableStateOf("cat_shopping") }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = "Organization Cleanup & Seasonal Forecast Studio",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(8.dp))

            ScreenSectionPillBar(
                options = listOf(
                    SectionPillOption(
                        key = "MERGE",
                        label = "Bulk Merge & Rules",
                        badgeText = if (merge.clusters.isNotEmpty()) "${merge.clusters.size}" else null,
                    ),
                    SectionPillOption(
                        key = "SEASONAL",
                        label = "Seasonal Curves",
                        badgeText = if (seasonal.hasMultiMonthHistory) "${seasonal.distinctMonthsAnalyzed}m" else null,
                    ),
                ),
                selectedKey = mode,
                onSelect = { mode = it },
            )

            Spacer(Modifier.height(12.dp))

            if (mode == "MERGE") {
                Text(
                    text = merge.headlineSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))

                merge.clusters.take(4).forEach { cl ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${cl.suggestedCleanName} (${cl.matchingTransactionCount} tx · ${MoneyFormat.maskableWhole(cl.totalHistoricalDollars, privacyBlur)})",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = cl.rawVariantTitles.joinToString(" · "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            TextButton(
                                onClick = {
                                    viewModel.applyRetroactiveOrganizationMergeRule(
                                        matchSubstring = cl.normalizedRootKey,
                                        cleanOrganizationName = cl.suggestedCleanName,
                                        categoryId = cl.dominantCategoryId,
                                    )
                                }
                            ) {
                                Icon(Icons.Outlined.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Clean All", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    OutlinedTextField(
                        value = customMatch,
                        onValueChange = { customMatch = it },
                        label = { Text("Raw Bank Text (e.g. WAWA)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = customClean,
                        onValueChange = { customClean = it },
                        label = { Text("Clean Org Name") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (state.categories.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        state.categories.take(5).forEach { cat ->
                            FilterChip(
                                selected = selectedCatId == cat.id,
                                onClick = { selectedCatId = cat.id },
                                label = { Text(cat.name.take(14)) },
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                FilledTonalButton(
                    onClick = {
                        if (customMatch.trim().length >= 2 && customClean.isNotBlank()) {
                            viewModel.applyRetroactiveOrganizationMergeRule(
                                matchSubstring = customMatch,
                                cleanOrganizationName = customClean,
                                categoryId = selectedCatId,
                            )
                            customMatch = ""
                            customClean = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Save Rule & Retroactively Update History")
                }
            } else {
                Text(
                    text = seasonal.headlineSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (seasonal.rows.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    seasonal.rows.take(5).forEach { row ->
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = row.categoryName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = "Win ${MoneyFormat.maskableWhole(row.winterMonthlyAvg, privacyBlur)} · " +
                                        "Spr/Fall ${MoneyFormat.maskableWhole(row.springFallMonthlyAvg, privacyBlur)} · " +
                                        "Sum ${MoneyFormat.maskableWhole(row.summerMonthlyAvg, privacyBlur)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            val swingCol = when {
                                row.predictedSwingVsTrailingDollars > 15.0 -> AmberWarn
                                row.predictedSwingVsTrailingDollars < -15.0 -> Emerald500
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                            Text(
                                text = MoneyFormat.maskableWhole(row.predictedNextMonthDollars, privacyBlur),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = swingCol,
                            )
                        }
                    }
                }
            }
        }
    }
}

// ============================================================================
// 4. ANNUAL-BILLED SUBSCRIPTION RADAR & COST-PER-USE GRADER (Budget -> Bills)
// ============================================================================

@Composable
fun AnnualSubsAndCostPerUseGraderCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val r = state.annualSubGraderReport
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
                        imageVector = Icons.Outlined.Stars,
                        contentDescription = null,
                        tint = Brass500,
                        modifier = Modifier.size(21.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Annual Renewals & Cost-Per-Use Grader",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "${r.annualBilledCount} annual · ${MoneyFormat.maskableWhole(r.totalAnnualSinkingMonthlyNeeded, privacyBlur)}/mo annual sinking eq.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (r.cutCandidateCount > 0) {
                    Surface(
                        color = CoralWarn.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(999.dp),
                    ) {
                        Text(
                            text = "+${MoneyFormat.maskableWhole(r.monthlyHouseBoostIfCutCandidatesTrimmed, privacyBlur)}/mo Cut",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = CoralWarn,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Text(
                text = r.headlineSummary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (r.rows.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                r.rows.take(6).forEach { row ->
                    val gradeCol = when (row.valueGrade) {
                        "A" -> Emerald500
                        "B" -> Brass500
                        "C" -> AmberWarn
                        else -> CoralWarn
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${row.title} (${row.billingCycleLabel})",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${MoneyFormat.maskableCents(row.costPerUseDollars, privacyBlur)}/use · ${row.nextRenewalOrDueLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Surface(
                                    color = gradeCol.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(999.dp),
                                ) {
                                    Text(
                                        text = row.gradeBadgeLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = gradeCol,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(
                                    "DAILY" to "Daily",
                                    "WEEKLY" to "Weekly",
                                    "MONTHLY" to "1x/Mo",
                                    "RARELY" to "Rarely",
                                ).forEach { (k, lbl) ->
                                    FilterChip(
                                        selected = row.usageFrequency == k,
                                        onClick = { viewModel.setSubscriptionUsageFrequency(row.key, k) },
                                        label = { Text(lbl, style = MaterialTheme.typography.labelSmall) },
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
// 5. 4-PAY / 0%-PROMO INSTALLMENT SCHEDULE RADAR (Checkbook -> 30-Day Radar)
// ============================================================================

@Composable
fun InstallmentScheduleRadarCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val r = state.installmentRadarReport
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"

    var showAddForm by remember { mutableStateOf(false) }
    var titleInput by remember { mutableStateOf("") }
    var amountInput by remember { mutableStateOf("") }
    var cadenceDays by remember { mutableStateOf(14) }
    var totalCountInput by remember { mutableStateOf("4") }

    val badgeCol = when {
        r.breaks250CushionAfterInstallments -> CoralWarn
        r.next30DaysInstallmentDraftTotal > 0.0 -> AmberWarn
        else -> Emerald500
    }
    val badgeTxt = when {
        r.breaks250CushionAfterInstallments -> "Buffer Risk"
        r.activeRows.isNotEmpty() -> "${MoneyFormat.maskableWhole(r.next30DaysInstallmentDraftTotal, privacyBlur)} / 30d"
        else -> "0 Active"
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
                        imageVector = Icons.Outlined.CalendarMonth,
                        contentDescription = null,
                        tint = badgeCol,
                        modifier = Modifier.size(21.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "4-Pay & 0%-Promo Installment Radar",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Projects split-payment drafts onto your 30-day floor",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Surface(
                    color = badgeCol.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(999.dp),
                ) {
                    Text(
                        text = badgeTxt,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeCol,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = r.headlineSummary,
                style = MaterialTheme.typography.bodySmall,
                color = if (r.breaks250CushionAfterInstallments) CoralWarn else MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (r.detectedUntrackedCandidates.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                r.detectedUntrackedCandidates.forEach { cand ->
                    Surface(
                        color = AmberWarn.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(13.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = cand.title,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${cand.dateIso} · ${MoneyFormat.maskableCents(cand.amount, privacyBlur)}/draft",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            TextButton(
                                onClick = {
                                    val nextIso = runCatching { LocalDate.parse(cand.dateIso).plusDays(14).toString() }
                                        .getOrDefault(LocalDate.now().plusDays(14).toString())
                                    viewModel.addInstallmentSchedulePlan(
                                        title = cand.title,
                                        installmentAmount = cand.amount,
                                        totalInstallments = 4,
                                        paidInstallments = 1,
                                        cadenceDays = 14,
                                        nextDraftDateIso = nextIso,
                                    )
                                }
                            ) {
                                Text("Track 4-Pay", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            if (r.activeRows.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                r.activeRows.forEach { row ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${row.plan.title} (${row.plan.paidInstallments}/${row.plan.totalInstallments} paid)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "Next ${row.plan.nextDraftDateIso} · ${MoneyFormat.maskableCents(row.plan.installmentAmount, privacyBlur)} · Left ${MoneyFormat.maskableWhole(row.remainingBalanceDollars, privacyBlur)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            TextButton(onClick = { viewModel.advanceInstallmentPaidCount(row.plan.id) }) {
                                Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(3.dp))
                                Text("Paid +1")
                            }
                            IconButton(
                                onClick = { viewModel.deleteInstallmentSchedulePlan(row.plan.id) },
                                modifier = Modifier.size(30.dp),
                            ) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove", modifier = Modifier.size(17.dp))
                            }
                        }
                    }
                }
            }

            if (showAddForm) {
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = cadenceDays == 14,
                        onClick = {
                            cadenceDays = 14
                            totalCountInput = "4"
                        },
                        label = { Text("Bi-Weekly 4-Pay") },
                    )
                    FilterChip(
                        selected = cadenceDays == 30,
                        onClick = {
                            cadenceDays = 30
                            totalCountInput = "6"
                        },
                        label = { Text("Monthly 0% Promo") },
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    OutlinedTextField(
                        value = titleInput,
                        onValueChange = { titleInput = it },
                        label = { Text("Merchant / Plan") },
                        singleLine = true,
                        modifier = Modifier.weight(1.3f),
                    )
                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = { amountInput = it },
                        label = { Text("Draft $") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(0.8f),
                    )
                    OutlinedTextField(
                        value = totalCountInput,
                        onValueChange = { totalCountInput = it },
                        label = { Text("# Drafts") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(0.7f),
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    TextButton(onClick = { showAddForm = false }) { Text("Cancel") }
                    Spacer(Modifier.width(6.dp))
                    Button(
                        onClick = {
                            val amt = amountInput.replace(",", "").replace("$", "").trim().toDoubleOrNull() ?: 0.0
                            val tot = totalCountInput.trim().toIntOrNull() ?: 4
                            if (titleInput.isNotBlank() && amt > 0.0) {
                                viewModel.addInstallmentSchedulePlan(
                                    title = titleInput,
                                    installmentAmount = amt,
                                    totalInstallments = tot,
                                    paidInstallments = 1,
                                    cadenceDays = cadenceDays,
                                    nextDraftDateIso = LocalDate.now().plusDays(cadenceDays.toLong()).toString(),
                                )
                                titleInput = ""
                                amountInput = ""
                                showAddForm = false
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Brass400,
                            contentColor = Emerald950,
                        ),
                    ) {
                        Text("Save Schedule", fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                Spacer(Modifier.height(8.dp))
                FilledTonalButton(
                    onClick = { showAddForm = true },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add 4-Pay or 0%-Promo Schedule")
                }
            }
        }
    }
}

// ============================================================================
// 6. TAX-YEAR FINANCIAL & 1099-INT HYSA DIVIDEND SUMMARY EXPORTER (Ledger)
// ============================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TaxYearAnd1099IntExporterCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val context = LocalContext.current
    val r = state.taxYear1099Report
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    var expanded by remember { mutableStateOf(false) }

    val badgeCol = if (r.triggers1099IntThreshold) Brass500 else Emerald500
    val badgeTxt = if (r.triggers1099IntThreshold) "1099-INT ~${MoneyFormat.maskableWhole(r.estimatedFederalPlusPaTaxOnInterest, privacyBlur)} tax" else "${r.taxYear} Summary"

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.RequestQuote,
                        contentDescription = null,
                        tint = badgeCol,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Tax-Year & 1099-INT HYSA Exporter",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Posted HYSA Dividends: ${MoneyFormat.maskableCents(r.postedHysaInterestYtd, privacyBlur)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = badgeCol.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(999.dp),
                    ) {
                        Text(
                            text = badgeTxt,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = badgeCol,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = if (expanded) "Collapse" else "Expand",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    if (r.availableTaxYears.size > 1) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            r.availableTaxYears.take(4).forEach { yr ->
                                FilterChip(
                                    selected = yr == r.taxYear,
                                    onClick = { viewModel.updateTaxSummarySettings(selectedYear = yr) },
                                    label = { Text(yr) },
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                    }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        listOf(12.0, 22.0, 24.0, 32.0).forEach { bkt ->
                            FilterChip(
                                selected = abs(r.federalMarginalBracketPercent - bkt) < 0.5,
                                onClick = { viewModel.updateTaxSummarySettings(federalBracketPct = bkt) },
                                label = { Text("${bkt.toInt()}% Fed + 3.07% PA") },
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        V47MetricCol(
                            label = "${r.taxYear} Income",
                            value = MoneyFormat.maskableWhole(r.verifiedIncomeTotal, privacyBlur),
                            accent = Emerald500,
                        )
                        V47MetricCol(
                            label = "${r.taxYear} Expenses",
                            value = MoneyFormat.maskableWhole(r.verifiedExpensesTotal, privacyBlur),
                        )
                        V47MetricCol(
                            label = "1099-INT Tax Est.",
                            value = MoneyFormat.maskableCents(r.estimatedFederalPlusPaTaxOnInterest, privacyBlur),
                            accent = Brass500,
                            alignEnd = true,
                        )
                    }

                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = r.headlineSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Spacer(Modifier.height(10.dp))
                    FilledTonalButton(
                        onClick = {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "HomeKey ${r.taxYear} Tax-Year & 1099-INT Summary")
                                putExtra(Intent.EXTRA_TEXT, r.shareableTaxSummaryText)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Export ${r.taxYear} Tax Summary"))
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Share / Export ${r.taxYear} Tax & 1099-INT Summary")
                    }
                }
            }
        }
    }
}

@Composable
private fun V47MetricCol(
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
