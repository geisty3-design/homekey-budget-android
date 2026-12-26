package com.geist.homekey.ui.components

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.HomeRepairService
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.geist.homekey.domain.FlagshipV42Engine
import com.geist.homekey.domain.OrganizationTrendAndCapRow
import com.geist.homekey.ui.HomeKeyUiState
import com.geist.homekey.ui.HomeKeyViewModel
import com.geist.homekey.ui.theme.AmberWarn
import com.geist.homekey.ui.theme.Brass500
import com.geist.homekey.ui.theme.CoralWarn
import com.geist.homekey.ui.theme.Emerald500
import com.geist.homekey.ui.theme.MoneyFormat
import java.util.Locale
import kotlin.math.roundToInt

// ============================================================================
// 1. 60-DAY UNDERWRITING "SEASONED FUNDS & LARGE-DEPOSIT PAPER TRAIL" SHIELD
// ============================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UnderwritingSeasonedFundsShieldCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val context = LocalContext.current
    val r = state.underwritingSeasonedReport
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"

    val statusColor = when (r.readinessStatus) {
        "CLEAN_SEASONED" -> Emerald500
        "DOCUMENTED_READY" -> Brass500
        else -> AmberWarn
    }
    val statusBadge = when (r.readinessStatus) {
        "CLEAN_SEASONED" -> "60-Day Statements Clean"
        "DOCUMENTED_READY" -> "Paper Trail Tagged"
        else -> "${r.active60DayUnexplainedCount} Need Paper Trail"
    }

    fun shareTextDoc(subject: String, body: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        context.startActivity(Intent.createChooser(intent, subject))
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
                        imageVector = Icons.Outlined.VerifiedUser,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "60-Day Seasoned Funds Shield",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Text(
                            text = "Underwriting Large-Deposit & Gift Paper Trail",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Surface(
                    color = statusColor.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(999.dp),
                ) {
                    Text(
                        text = statusBadge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = statusColor,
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
                V42MetricBox(
                    label = "50% Lender Rule",
                    value = MoneyFormat.maskableWhole(r.fannie50PctThresholdDollars, privacyBlur),
                    sub = "Fannie/Freddie trigger",
                    modifier = Modifier.weight(1f),
                )
                V42MetricBox(
                    label = "Payroll Verified",
                    value = "${r.payrollDepositsLast90dCount}",
                    sub = "Last 90d direct dep",
                    accent = Emerald500,
                    modifier = Modifier.weight(1f),
                )
                V42MetricBox(
                    label = "All-Seasoned Date",
                    value = r.nextAllCleanSeasonedDateIso.takeLast(5),
                    sub = r.nextAllCleanSeasonedDateIso.take(4),
                    modifier = Modifier.weight(1f),
                )
            }

            if (r.flaggedDeposits.isNotEmpty()) {
                HorizontalDivider(thickness = 0.5.dp)
                Text(
                    text = "Non-Payroll Deposits in Last 90 Days (${r.flaggedDeposits.size})",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )

                r.flaggedDeposits.take(6).forEach { dep ->
                    val depColor = when {
                        !dep.isInsideActive60DayWindow -> Emerald500
                        dep.explanationTagKey != "UNEXPLAINED" -> Brass500
                        else -> AmberWarn
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(15.dp),
                        modifier = Modifier.fillMaxWidth(),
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
                                    Text(
                                        text = dep.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${dep.dateIso} · " + if (dep.isInsideActive60DayWindow) {
                                            "Seasons clean ${dep.seasonedCleanDateIso} (${dep.daysUntilSeasonedClean}d)"
                                        } else {
                                            "Seasoned 60+ days ✓"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = depColor,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                                Text(
                                    text = "+${MoneyFormat.maskableWhole(dep.amount, privacyBlur)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                FlagshipV42Engine.depositTagLabels.forEach { (tagKey, label) ->
                                    if (tagKey != "UNEXPLAINED" || dep.explanationTagKey == "UNEXPLAINED") {
                                        FilterChip(
                                            selected = dep.explanationTagKey == tagKey,
                                            onClick = { viewModel.setUnderwritingDepositTag(dep.transactionId, tagKey) },
                                            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                FilledTonalButton(
                    onClick = {
                        shareTextDoc(
                            "Mortgage Letter of Explanation — Large Deposits",
                            r.letterOfExplanationDraft,
                        )
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Explanation Letter", maxLines = 1, softWrap = false)
                }
                OutlinedButton(
                    onClick = {
                        shareTextDoc(
                            "PA Mortgage Gift Letter Template",
                            r.paGiftLetterTemplate,
                        )
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("PA Gift Letter", maxLines = 1, softWrap = false)
                }
            }
        }
    }
}

// ============================================================================
// 2. PA OFFER STRATEGY, SELLER-ASSIST & APPRAISAL-GAP CALCULATOR
// ============================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PaOfferStrategyAndAppraisalGapCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val r = state.paOfferAndGapReport
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"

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
                    imageVector = Icons.Outlined.Gavel,
                    contentDescription = null,
                    tint = Emerald500,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "PA Offer Strategy & Appraisal-Gap Cap",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = "Seller Assist vs. Price Cut + Safe Diamond Appraisal Buffer",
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
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Safe Max Appraisal-Gap Guarantee",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = MoneyFormat.maskableWhole(r.safeMaxAppraisalGapDollars, privacyBlur),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Emerald500,
                        )
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = r.recommendationHeadline,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = String.format(
                        Locale.US,
                        "PA Seller-Assist Credit (LTV Max %.0f%% at %.0f%% down)",
                        r.maxAllowedLtvSellerAssistPercent,
                        r.downPaymentPercent,
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(2.0, 3.0, 4.0, 6.0).forEach { pct ->
                        FilterChip(
                            selected = kotlin.math.abs(r.requestedSellerAssistPercent - pct) < 0.1,
                            onClick = { viewModel.updateOfferStrategyParams(sellerAssistPct = pct) },
                            label = { Text("${pct.toInt()}% Assist") },
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Under-Ask Negotiation Scenario",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(1.5, 2.0, 3.5, 5.0).forEach { pct ->
                        FilterChip(
                            selected = kotlin.math.abs(r.underAskDiscountPercent - pct) < 0.1,
                            onClick = { viewModel.updateOfferStrategyParams(underAskDiscountPct = pct) },
                            label = { Text("-${pct}% Ask") },
                        )
                    }
                }
            }

            r.options.forEach { opt ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(13.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = opt.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Text(
                                text = "${MoneyFormat.maskableWhole(opt.monthlyPitiHoaPmi, privacyBlur)}/mo",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Emerald500,
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "Offer ${MoneyFormat.wholeDollars(opt.offerPrice)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "Day-1 Cash: ${MoneyFormat.maskableWhole(opt.dayOneCashToClose, privacyBlur)}" +
                                    if (opt.cashSavedDayOneVsBaseline > 0.0) {
                                        " (-${MoneyFormat.wholeDollars(opt.cashSavedDayOneVsBaseline)})"
                                    } else "",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Text(
                            text = opt.summaryNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

// ============================================================================
// 3. "3-PAYCHECK MAGIC MONTH" FINDER & WINDFALL / TAX-REFUND SPLITTER
// ============================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThreePaycheckAndWindfallPlannerCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val r = state.threePaycheckAndWindfallReport
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    var customAmountText by remember(r.windfallAmount) {
        mutableStateOf(r.windfallAmount.roundToInt().toString())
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
                    imageVector = Icons.Outlined.CalendarMonth,
                    contentDescription = null,
                    tint = Brass500,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "3-Paycheck Months & Windfall Splitter",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = "Extra Bi-Weekly Paychecks, Tax Refunds & Bonuses",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // 3-Paycheck Magic Months Radar (strictly from real Diamond paycheck history)
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(15.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(13.dp),
                ) {
                    if (r.hasDetectedBiWeeklyPaydays && r.upcomingThreePaycheckMonths.isNotEmpty()) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "Upcoming 3-Paycheck Magic Months",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "+${MoneyFormat.maskableWhole(r.annualExtraPaycheckBoostDollars, privacyBlur)}/yr",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = Emerald500,
                            )
                        }
                        r.upcomingThreePaycheckMonths.forEach { hit ->
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "✨ ${hit.monthDisplayLabel}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = "Paydays: ${hit.paydayDatesIso.joinToString(" · ") { it.takeLast(5) }}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                TextButton(
                                    onClick = {
                                        customAmountText = hit.estimatedExtraPaycheckAmount.roundToInt().toString()
                                        viewModel.updateWindfallSplitter(windfallAmount = hit.estimatedExtraPaycheckAmount)
                                    }
                                ) {
                                    Text("Plan ${MoneyFormat.wholeDollars(hit.estimatedExtraPaycheckAmount)}")
                                }
                            }
                        }
                    } else {
                        Text(
                            text = "3-Paycheck Radar: Sync or log at least 2 bi-weekly Diamond direct deposits so HomeKey can pinpoint your exact 3-paycheck months automatically.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            HorizontalDivider(thickness = 0.5.dp)

            Text(
                text = "Tax Refund, Bonus or Extra-Paycheck Splitter",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )

            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(750.0, 1500.0, 2500.0, 4000.0).forEach { preset ->
                    FilterChip(
                        selected = kotlin.math.abs(r.windfallAmount - preset) < 1.0,
                        onClick = {
                            customAmountText = preset.roundToInt().toString()
                            viewModel.updateWindfallSplitter(windfallAmount = preset)
                        },
                        label = { Text(MoneyFormat.wholeDollars(preset)) },
                    )
                }
            }

            OutlinedTextField(
                value = customAmountText,
                onValueChange = { txt ->
                    customAmountText = txt
                    txt.toDoubleOrNull()?.let { viewModel.updateWindfallSplitter(windfallAmount = it) }
                },
                label = { Text("Windfall / Refund / Extra Check ($)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            Column {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Sweep to Home HYSA (${r.homeSweepPercent}%)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Guilt-Free Keep (${100 - r.homeSweepPercent}%)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Slider(
                    value = r.homeSweepPercent.toFloat(),
                    onValueChange = { viewModel.updateWindfallSplitter(homeSweepPct = it.roundToInt()) },
                    valueRange = 25f..100f,
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                V42MetricBox(
                    label = "Home Sweep",
                    value = MoneyFormat.maskableWhole(r.homeSweepDollars, privacyBlur),
                    sub = "-${r.daysShavedByWindfall} days to keys",
                    accent = Emerald500,
                    modifier = Modifier.weight(1f),
                )
                V42MetricBox(
                    label = "Flex Keep",
                    value = MoneyFormat.maskableWhole(r.flexKeepDollars, privacyBlur),
                    sub = "Enjoy or buffer",
                    modifier = Modifier.weight(1f),
                )
                V42MetricBox(
                    label = "5-Yr HYSA Value",
                    value = MoneyFormat.maskableWhole(r.fiveYearCompoundedWindfallValue, privacyBlur),
                    sub = "${state.houseGoal.hysaApyPercent}% APY",
                    accent = Brass500,
                    modifier = Modifier.weight(1f),
                )
            }

            if (r.homeSweepDollars >= 25.0) {
                Button(
                    onClick = { viewModel.sweepBudgetSurplusToHouseFund(r.homeSweepDollars) },
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Outlined.Savings, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Log ${MoneyFormat.wholeDollars(r.homeSweepDollars)} Windfall Sweep to Home HYSA",
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

// ============================================================================
// 4. ORGANIZATION MULTI-MONTH TRENDS & MONTHLY SPEND-CAP WATCHLIST
// ============================================================================

@Composable
fun OrganizationTrendsAndSpendCapsCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val r = state.organizationTrendsAndCapsReport
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    var editingCapOrg by remember { mutableStateOf<OrganizationTrendAndCapRow?>(null) }

    if (r.rows.isEmpty()) return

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
                        imageVector = Icons.Outlined.Storefront,
                        contentDescription = null,
                        tint = Emerald500,
                        modifier = Modifier.size(21.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Organization Trends & Monthly Caps",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Text(
                            text = "This month vs. multi-month avg · YTD · optional spend alerts",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (r.overCapCount > 0) {
                    Surface(
                        color = CoralWarn.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(999.dp),
                    ) {
                        Text(
                            text = "${r.overCapCount} Over Cap",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = CoralWarn,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            r.rows.take(8).forEach { row ->
                val cap = row.monthlyCapDollars
                val barColor = when {
                    row.isOverCap -> CoralWarn
                    row.capUsageFraction >= 0.80f -> AmberWarn
                    else -> Emerald500
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(15.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(15.dp))
                        .clickable { editingCapOrg = row },
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = row.organizationName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "Avg ${MoneyFormat.maskableWhole(row.multiMonthAverageSpend, privacyBlur)}/mo · YTD ${MoneyFormat.maskableWhole(row.yearToDateSpend, privacyBlur)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = if (cap != null) {
                                        "${MoneyFormat.maskableWhole(row.thisMonthSpend, privacyBlur)} / ${MoneyFormat.maskableWhole(cap, privacyBlur)}"
                                    } else {
                                        MoneyFormat.maskableWhole(row.thisMonthSpend, privacyBlur)
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (row.isOverCap) CoralWarn else MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = if (cap != null) "Edit Cap" else "+ Set Cap",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Emerald500,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }

                        if (cap != null) {
                            LinearProgressIndicator(
                                progress = { row.capUsageFraction.coerceIn(0f, 1f) },
                                color = barColor,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(999.dp)),
                            )
                        }
                    }
                }
            }
        }
    }

    editingCapOrg?.let { activeOrg ->
        var capInput by remember(activeOrg) {
            mutableStateOf(
                activeOrg.monthlyCapDollars?.roundToInt()?.toString()
                    ?: activeOrg.multiMonthAverageSpend.coerceAtLeast(50.0).roundToInt().toString()
            )
        }
        AlertDialog(
            onDismissRequest = { editingCapOrg = null },
            title = { Text("Monthly Cap · ${activeOrg.organizationName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Multi-month average: ${MoneyFormat.wholeDollars(activeOrg.multiMonthAverageSpend)}/mo · YTD: ${MoneyFormat.wholeDollars(activeOrg.yearToDateSpend)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = capInput,
                        onValueChange = { capInput = it },
                        label = { Text("Monthly Spend Cap ($)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (activeOrg.monthlyCapDollars != null) {
                        TextButton(
                            onClick = {
                                viewModel.setOrganizationMonthlyCap(activeOrg.organizationName, null)
                                editingCapOrg = null
                            }
                        ) {
                            Text("Remove Monthly Cap", color = CoralWarn)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = capInput.toDoubleOrNull()
                        if (parsed != null && parsed > 0.0) {
                            viewModel.setOrganizationMonthlyCap(activeOrg.organizationName, parsed)
                        }
                        editingCapOrg = null
                    }
                ) {
                    Text("Save Cap")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingCapOrg = null }) { Text("Cancel") }
            },
        )
    }
}

// ============================================================================
// 5. DAY-1 MOVE-IN & PA HOMEOWNER EQUIPMENT PLANNER
// ============================================================================

@Composable
fun DayOneMoveInEquipmentPlannerCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val r = state.dayOneMoveInReport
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
                    imageVector = Icons.Outlined.HomeRepairService,
                    contentDescription = null,
                    tint = Emerald500,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Day-1 Move-In & PA Equipment Planner",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = "Toggle only what your target home needs after closing",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                V42MetricBox(
                    label = "Selected Gear",
                    value = MoneyFormat.maskableWhole(r.selectedMoveInTotal, privacyBlur),
                    sub = "${r.selectedCount} item(s)",
                    modifier = Modifier.weight(1f),
                )
                V42MetricBox(
                    label = "Post-Closing Cash",
                    value = MoneyFormat.maskableWhole(r.realDiamondCashLeftAfterPaClosing, privacyBlur),
                    sub = "Verified Diamond left",
                    accent = Emerald500,
                    modifier = Modifier.weight(1f),
                )
                V42MetricBox(
                    label = "Buffer After Gear",
                    value = MoneyFormat.maskableWhole(r.remainingBufferAfterMoveInItems, privacyBlur),
                    sub = if (r.isCoveredByRealDiamondCash) "Covered ✓" else "Phase later",
                    accent = if (r.isCoveredByRealDiamondCash) Emerald500 else CoralWarn,
                    modifier = Modifier.weight(1f),
                )
            }

            Text(
                text = r.statusSummary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            r.catalogItems.forEach { item ->
                Surface(
                    color = if (item.selected) Emerald500.copy(alpha = 0.11f)
                    else MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { viewModel.toggleMoveInEquipmentItem(item.key) },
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
                                tint = if (item.selected) Emerald500 else MaterialTheme.colorScheme.onSurfaceVariant,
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
                            text = MoneyFormat.wholeDollars(item.typicalPaCost),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

// ============================================================================
// 6A. 7-DAY WEEKLY MONEY PULSE DIGEST CARD (Overview -> Snapshot)
// ============================================================================

@Composable
fun WeeklyMoneyPulseCard(
    state: HomeKeyUiState,
) {
    val r = state.weeklyPulseAndRateWatchReport
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"

    val badgeColor = when (r.pulseStatus) {
        "AHEAD" -> Emerald500
        "ON_PACE" -> Brass500
        "OVER_PACE" -> CoralWarn
        else -> MaterialTheme.colorScheme.outline
    }
    val badgeText = when (r.pulseStatus) {
        "AHEAD" -> "Ahead of Pace"
        "ON_PACE" -> "On Pace"
        "OVER_PACE" -> "Watch Pace"
        else -> "7-Day Pulse"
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Insights,
                        contentDescription = null,
                        tint = badgeColor,
                        modifier = Modifier.size(21.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "7-Day Weekly Money Pulse",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
                Surface(
                    color = badgeColor.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(999.dp),
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Text(
                text = r.pulseHeadline,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                V42MetricBox(
                    label = "7d Spent",
                    value = MoneyFormat.maskableWhole(r.last7DaysSpent, privacyBlur),
                    sub = "Safe ${MoneyFormat.wholeDollars(r.weeklySafeSpendAllowance)}",
                    modifier = Modifier.weight(1f),
                )
                V42MetricBox(
                    label = "7d Set Aside",
                    value = MoneyFormat.maskableWhole(r.last7DaysHomeSetAside, privacyBlur),
                    sub = "In +${MoneyFormat.wholeDollars(r.last7DaysIncome)}",
                    accent = Emerald500,
                    modifier = Modifier.weight(1f),
                )
                V42MetricBox(
                    label = "Next 7d Bills",
                    value = MoneyFormat.maskableWhole(r.upcoming7DayBillsTotal, privacyBlur),
                    sub = "${r.upcoming7DayBillsCount} due soon",
                    accent = if (r.upcoming7DayBillsCount > 0) Brass500 else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

// ============================================================================
// 6B. TARGET MORTGAGE-RATE WATCH & BUYING-POWER UNLOCKER (Mortgage -> Calculator)
// ============================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TargetMortgageRateWatchCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val r = state.weeklyPulseAndRateWatchReport
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (r.isTargetRateReached) {
                    Modifier.border(1.5.dp, Emerald500.copy(alpha = 0.55f), RoundedCornerShape(22.dp))
                } else Modifier
            ),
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
                        imageVector = if (r.isTargetRateReached) Icons.Outlined.CheckCircle else Icons.Outlined.NotificationsActive,
                        contentDescription = null,
                        tint = if (r.isTargetRateReached) Emerald500 else Brass500,
                        modifier = Modifier.size(21.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Target Mortgage-Rate Watch",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Text(
                            text = String.format(
                                Locale.US,
                                "Current %.2f%% vs. Your %.2f%% Strike Target",
                                r.currentRate30Yr,
                                r.targetWatchRate30Yr,
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Surface(
                    color = if (r.isTargetRateReached) Emerald500.copy(alpha = 0.16f) else Brass500.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(999.dp),
                ) {
                    Text(
                        text = if (r.isTargetRateReached) "Target Hit ✓"
                        else String.format(Locale.US, "-%.2f%% away", r.rateDropNeededPercent),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (r.isTargetRateReached) Emerald500 else Brass500,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(5.25, 5.50, 5.75, 5.99, 6.25).forEach { ratePreset ->
                    FilterChip(
                        selected = kotlin.math.abs(r.targetWatchRate30Yr - ratePreset) < 0.03,
                        onClick = { viewModel.setTargetWatchMortgageRate(ratePreset) },
                        label = { Text(String.format(Locale.US, "%.2f%%", ratePreset)) },
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                V42MetricBox(
                    label = "Target PITI",
                    value = "${MoneyFormat.maskableWhole(r.monthlyPitiAtTargetRate, privacyBlur)}/mo",
                    sub = "Save ${MoneyFormat.wholeDollars(r.monthlySavingsAtTargetRate)}/mo",
                    accent = Emerald500,
                    modifier = Modifier.weight(1f),
                )
                V42MetricBox(
                    label = "30-Yr Saved",
                    value = MoneyFormat.maskableWhole(r.thirtyYearSavingsAtTargetRate, privacyBlur),
                    sub = "Lifetime P&I drop",
                    modifier = Modifier.weight(1f),
                )
                V42MetricBox(
                    label = "Buying Power",
                    value = "+${MoneyFormat.compact(r.extraBuyingPowerUnlockedAtTarget)}",
                    sub = "28% DTI unlock",
                    accent = Brass500,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun V42MetricBox(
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
