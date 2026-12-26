package com.geist.homekey.ui.components

import android.content.Intent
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
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Handyman
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Share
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.geist.homekey.ui.HomeKeyUiState
import com.geist.homekey.ui.HomeKeyViewModel
import com.geist.homekey.ui.theme.AmberWarn
import com.geist.homekey.ui.theme.Brass500
import com.geist.homekey.ui.theme.CoralWarn
import com.geist.homekey.ui.theme.Emerald500
import com.geist.homekey.ui.theme.MoneyFormat
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

// ============================================================================
// 1. RENT-LEASE VS. HOME-CLOSING OVERLAP & FIRST-PAYMENT SKIP PLANNER
// ============================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LeaseVsClosingTimingPlannerCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val r = state.leaseVsClosingReport
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"

    var leaseEndText by remember(r.effectiveLeaseEndDateIso) {
        mutableStateOf(r.effectiveLeaseEndDateIso)
    }
    var closeDateText by remember(r.effectiveCloseDateIso) {
        mutableStateOf(r.effectiveCloseDateIso)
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
                Icon(
                    imageVector = Icons.Outlined.EventAvailable,
                    contentDescription = null,
                    tint = Emerald500,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Lease vs. Closing Skip-Month Planner",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = "Time closing day to avoid double rent + mortgage bills",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Surface(
                color = Emerald500.copy(alpha = 0.12f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "✨ $0 Mortgage Bill in ${r.paymentFreeSkipMonthLabel}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Emerald500,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = r.idealCloseWindowRecommendation,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                V43MetricBox(
                    label = "1st Mortgage Bill",
                    value = r.firstMortgagePaymentDisplayLabel,
                    sub = "${r.doublePaymentMonthsCount} double-pay mo",
                    accent = if (r.doublePaymentMonthsCount == 0) Emerald500 else AmberWarn,
                    modifier = Modifier.weight(1f),
                )
                V43MetricBox(
                    label = "${r.noticeRequiredDays}d Notice Due",
                    value = r.noticeDeadlineDateIso.takeLast(5),
                    sub = r.noticeDeadlineDateIso.take(4),
                    modifier = Modifier.weight(1f),
                )
                V43MetricBox(
                    label = "Prepaid Int (${r.prepaidInterestDaysAtClosing}d)",
                    value = MoneyFormat.maskableWhole(r.prepaidInterestDollarsAtClosing, privacyBlur),
                    sub = "At closing table",
                    modifier = Modifier.weight(1f),
                )
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val today = LocalDate.now()
                listOf(3L to "Lease +3m", 6L to "Lease +6m", 9L to "Lease +9m").forEach { (mos, label) ->
                    val targetLease = today.plusMonths(mos).let { YearMonth.from(it).atEndOfMonth() }
                    val sweetClose = YearMonth.from(targetLease).minusMonths(1).atDay(5)
                    FilterChip(
                        selected = r.effectiveLeaseEndDateIso == targetLease.toString(),
                        onClick = {
                            leaseEndText = targetLease.toString()
                            closeDateText = sweetClose.toString()
                            viewModel.updateLeaseTimingParams(
                                leaseEndDateIso = targetLease.toString(),
                                plannedCloseDateIso = sweetClose.toString(),
                            )
                        },
                        label = { Text(label) },
                    )
                }
                listOf(1.0 to "1-Mo Break", 2.0 to "2-Mo Break").forEach { (feeMos, label) ->
                    val curFee = state.settings["leaseEarlyBreakFeeMonths"]?.toDoubleOrNull() ?: 2.0
                    FilterChip(
                        selected = abs(curFee - feeMos) < 0.1,
                        onClick = { viewModel.updateLeaseTimingParams(breakFeeMonths = feeMos) },
                        label = { Text(label) },
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedTextField(
                    value = closeDateText,
                    onValueChange = { txt ->
                        closeDateText = txt
                        runCatching { LocalDate.parse(txt.trim()) }.onSuccess {
                            viewModel.updateLeaseTimingParams(plannedCloseDateIso = it.toString())
                        }
                    },
                    label = { Text("Target Close (YYYY-MM-DD)") },
                    singleLine = true,
                    shape = RoundedCornerShape(13.dp),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = leaseEndText,
                    onValueChange = { txt ->
                        leaseEndText = txt
                        runCatching { LocalDate.parse(txt.trim()) }.onSuccess {
                            viewModel.updateLeaseTimingParams(leaseEndDateIso = it.toString())
                        }
                    },
                    label = { Text("Lease Ends (YYYY-MM-DD)") },
                    singleLine = true,
                    shape = RoundedCornerShape(13.dp),
                    modifier = Modifier.weight(1f),
                )
            }

            Text(
                text = "Cheaper Exit: ${r.cheaperLeaseStrategyLabel}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

// ============================================================================
// 2. FUTURE REFINANCE BREAK-EVEN & "DATE THE RATE" PAYBACK CALCULATOR
// ============================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RefinanceBreakEvenCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val r = state.refinanceBreakEvenReport
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    var costsInput by remember(r.estimatedPaRefiClosingCosts) {
        mutableStateOf(r.estimatedPaRefiClosingCosts.roundToInt().toString())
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
                        imageVector = Icons.Outlined.Autorenew,
                        contentDescription = null,
                        tint = Emerald500,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Future Refinance Break-Even",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Text(
                            text = "PA Refi Reissue Title + 0% PA Transfer Tax on Refis",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (r.breakEvenMonths < 999) {
                    Surface(
                        color = (if (r.isWorthRefinancing) Emerald500 else Brass500).copy(alpha = 0.16f),
                        shape = RoundedCornerShape(999.dp),
                    ) {
                        Text(
                            text = "${r.breakEvenMonths} mo payback",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (r.isWorthRefinancing) Emerald500 else Brass500,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            Text(
                text = r.verdictHeadline,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(4.75, 5.00, 5.25, 5.50, 5.75).forEach { rate ->
                    FilterChip(
                        selected = abs(r.futureRefiRatePercent - rate) < 0.03,
                        onClick = { viewModel.updateRefinanceBreakEvenParams(futureRatePct = rate) },
                        label = { Text(String.format(Locale.US, "Refi %.2f%%", rate)) },
                    )
                }
            }

            OutlinedTextField(
                value = costsInput,
                onValueChange = { txt ->
                    costsInput = txt
                    txt.toDoubleOrNull()?.let { viewModel.updateRefinanceBreakEvenParams(refiCostsDollars = it) }
                },
                label = { Text("Estimated PA Refinance Closing Costs ($)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                V43MetricBox(
                    label = "Monthly Drop",
                    value = "-${MoneyFormat.maskableWhole(r.monthlyRefiSavings, privacyBlur)}/mo",
                    sub = "${MoneyFormat.wholeDollars(r.monthlyPaymentAfterRefi)}/mo new",
                    accent = Emerald500,
                    modifier = Modifier.weight(1f),
                )
                V43MetricBox(
                    label = "Net 3-Yr Gain",
                    value = MoneyFormat.maskableWhole(r.netThreeYearSavingsAfterFees, privacyBlur),
                    sub = "After refi fees",
                    accent = if (r.netThreeYearSavingsAfterFees >= 0) Emerald500 else AmberWarn,
                    modifier = Modifier.weight(1f),
                )
                V43MetricBox(
                    label = "Net 5-Yr Gain",
                    value = MoneyFormat.maskableWhole(r.netFiveYearSavingsAfterFees, privacyBlur),
                    sub = "After refi fees",
                    accent = Brass500,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

// ============================================================================
// 3. PA INSPECTION NEGOTIATION & REPAIR-CREDIT BUILDER
// ============================================================================

@Composable
fun InspectionNegotiationBuilderCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val context = LocalContext.current
    val r = state.inspectionNegotiationReport
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(11.dp),
            modifier = Modifier.padding(18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Handyman,
                    contentDescription = null,
                    tint = Brass500,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "PA Inspection Repair-Credit Builder",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = "Seller Closing Credit vs. Price Cut (PA BRI Addendum)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                V43MetricBox(
                    label = "Flagged Repairs",
                    value = MoneyFormat.maskableWhole(r.totalEstimatedRepairDollars, privacyBlur),
                    sub = "${r.selectedCount} item(s)",
                    modifier = Modifier.weight(1f),
                )
                V43MetricBox(
                    label = "Day-1 Credit",
                    value = "+${MoneyFormat.maskableWhole(r.effectiveDayOneSellerCreditDollars, privacyBlur)}",
                    sub = "Cash kept at close",
                    accent = Emerald500,
                    modifier = Modifier.weight(1f),
                )
                V43MetricBox(
                    label = "Or Price Cut",
                    value = "-${MoneyFormat.wholeDollars(r.monthlyPitiSavedViaPriceReduction)}/mo",
                    sub = "${MoneyFormat.compact(r.thirtyYearSavedViaPriceReduction)} / 30y",
                    modifier = Modifier.weight(1f),
                )
            }

            Text(
                text = r.recommendedNegotiationRoute,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            r.items.forEach { item ->
                Surface(
                    color = if (item.selected) Brass500.copy(alpha = 0.13f)
                    else MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { viewModel.toggleInspectionRepairItem(item.key) },
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = if (item.selected) Icons.Outlined.CheckBox else Icons.Outlined.CheckBoxOutlineBlank,
                                contentDescription = null,
                                tint = if (item.selected) Brass500 else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = item.categoryBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Text(
                            text = MoneyFormat.wholeDollars(item.typicalPaRepairCost),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            if (r.selectedCount > 0) {
                FilledTonalButton(
                    onClick = {
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "PA Buyer's Reply to Inspections (BRI) Credit Worksheet")
                            putExtra(Intent.EXTRA_TEXT, r.shareableInspectionAddendumText)
                        }
                        context.startActivity(Intent.createChooser(intent, "Share PA Inspection Credit Worksheet"))
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share PA Inspection Credit Worksheet with Agent")
                }
            }
        }
    }
}

// ============================================================================
// 4. REAL NO-SPEND STREAK & WEEKEND DISCRETIONARY CHALLENGE TRACKER
// ============================================================================

@Composable
fun NoSpendStreakChallengeCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val r = state.noSpendStreakReport
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"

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
                        imageVector = Icons.Outlined.LocalFireDepartment,
                        contentDescription = null,
                        tint = if (r.currentNoWantStreakDays >= 2) Emerald500 else Brass500,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Zero-Wants No-Spend Streak",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Text(
                            text = "Real consecutive days with $0 discretionary Wants",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Surface(
                    color = Emerald500.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(999.dp),
                ) {
                    Text(
                        text = r.streakBadgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Emerald500,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Text(
                text = r.headlineSummary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                V43MetricBox(
                    label = "Current Streak",
                    value = "${r.currentNoWantStreakDays} day(s)",
                    sub = "Best ${r.bestNoWantStreakLast30d}d",
                    accent = Emerald500,
                    modifier = Modifier.weight(1f),
                )
                V43MetricBox(
                    label = "Clean Days (30d)",
                    value = "${r.zeroWantDaysInLast30d}",
                    sub = "Avg ${MoneyFormat.wholeDollars(r.realAvgDailyWantSpend)}/d",
                    modifier = Modifier.weight(1f),
                )
                V43MetricBox(
                    label = "Streak Saved",
                    value = MoneyFormat.maskableWhole(r.estimatedSavedDuringCurrentStreak, privacyBlur),
                    sub = "Unspent Wants",
                    accent = Brass500,
                    modifier = Modifier.weight(1f),
                )
            }

            if (r.suggestedStreakSweepToHouseDollars >= 20.0) {
                Button(
                    onClick = { viewModel.sweepBudgetSurplusToHouseFund(r.suggestedStreakSweepToHouseDollars) },
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Outlined.Savings, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Bank ${MoneyFormat.wholeDollars(r.suggestedStreakSweepToHouseDollars)} Streak Win to Home HYSA",
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

// ============================================================================
// 5. PA ACT 1 HOMESTEAD PROPERTY-TAX EXCLUSION & ESCROW SHOCK GUARD
// ============================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PaHomesteadAndEscrowGuardCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val r = state.paHomesteadAndEscrowReport
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.AccountBalance,
                    contentDescription = null,
                    tint = Emerald500,
                    modifier = Modifier.size(21.dp),
                )
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "PA Homestead Exclusion & Escrow Guard",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = "Act 1 March 1 Filing + Year-2 School-Tax Drift Buffer",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Text(
                text = r.guidanceSummary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(225.0 to "$225/yr", 340.0 to "$340/yr PA Avg", 475.0 to "$475/yr", 625.0 to "$625/yr").forEach { (amt, label) ->
                    FilterChip(
                        selected = abs(r.annualHomesteadTaxReductionDollars - amt) < 5.0,
                        onClick = { viewModel.setPaHomesteadExclusionDollars(amt) },
                        label = { Text(label) },
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                V43MetricBox(
                    label = "PITI Tax Cut",
                    value = "-${MoneyFormat.wholeDollars(r.monthlyPitiReductionFromHomestead)}/mo",
                    sub = "-${MoneyFormat.wholeDollars(r.annualHomesteadTaxReductionDollars)}/yr",
                    accent = Emerald500,
                    modifier = Modifier.weight(1f),
                )
                V43MetricBox(
                    label = "10-Yr Tax Saved",
                    value = MoneyFormat.maskableWhole(r.tenYearHomesteadTaxSavings, privacyBlur),
                    sub = "File by ${r.marchFirstFilingDeadlineLabel.take(5)}",
                    accent = Brass500,
                    modifier = Modifier.weight(1f),
                )
                V43MetricBox(
                    label = "Escrow Buffer",
                    value = "+${MoneyFormat.wholeDollars(r.recommendedMonthlyEscrowShockBuffer)}/mo",
                    sub = "Yr-2 drift shield",
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun V43MetricBox(
    label: String,
    value: String,
    sub: String,
    accent: Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(13.dp),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
