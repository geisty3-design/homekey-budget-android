package com.geist.homekey.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.geist.homekey.domain.AffordabilityVerdict
import com.geist.homekey.ui.HomeKeyUiState
import com.geist.homekey.ui.HomeKeyViewModel
import com.geist.homekey.ui.components.StackedPaymentBar
import com.geist.homekey.ui.theme.AmberWarn
import com.geist.homekey.ui.theme.Brass500
import com.geist.homekey.ui.theme.CoralWarn
import com.geist.homekey.ui.theme.Emerald500
import com.geist.homekey.ui.theme.MoneyFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun MortgageScreen(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
    onOpenLoanEstimateScanner: () -> Unit = {},
) {
    val m = state.mortgageBreakdown
    val play = state.mortgagePlayground
    var showFinancialProfileDialog by remember { mutableStateOf(false) }
    val pinnedMortgage = state.settings["pinnedMortgageSection"]
    var mortgageSection by remember {
        mutableStateOf(pinnedMortgage?.takeIf { it.isNotBlank() } ?: "CALCULATOR")
    }
    var appliedInitialMortgagePin by remember { mutableStateOf(!pinnedMortgage.isNullOrBlank()) }

    androidx.compose.runtime.LaunchedEffect(pinnedMortgage) {
        if (!appliedInitialMortgagePin && !pinnedMortgage.isNullOrBlank()) {
            if (pinnedMortgage in setOf("CALCULATOR", "AFTER_KEYS", "PA_CLOSING", "CREDIT_PAYOFF")) {
                mortgageSection = pinnedMortgage
            }
            appliedInitialMortgagePin = true
        }
    }

    val verdictColor = when (m.verdict) {
        AffordabilityVerdict.COMFORTABLE -> Emerald500
        AffordabilityVerdict.STRETCH -> AmberWarn
        AffordabilityVerdict.OVEREXTENDED -> CoralWarn
    }
    val verdictTitle = when (m.verdict) {
        AffordabilityVerdict.COMFORTABLE -> "Comfortable Fit"
        AffordabilityVerdict.STRETCH -> "Moderate Stretch"
        AffordabilityVerdict.OVEREXTENDED -> "Above Comfort Range"
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        // 1. Monthly Payment Hero Card (Editorial Sunlit Living Room Photo)
        item {
            com.geist.homekey.ui.components.PhotoHeroCard(
                imageRes = com.geist.homekey.R.drawable.photo_hero_living,
                contentDescription = "Sunlit modern living room interior",
                scrimTopAlpha = 0.40f,
                scrimBottomAlpha = 0.90f,
            ) {
                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
                        Column {
                            Text(
                                text = "ESTIMATED MONTHLY PAYMENT",
                                style = MaterialTheme.typography.labelMedium,
                                color = com.geist.homekey.ui.theme.Brass400,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = if (privacyBlur) "••••••/mo" else "${MoneyFormat.wholeDollars(m.totalMonthlyPayment)}/mo",
                                style = MaterialTheme.typography.displaySmall,
                                color = androidx.compose.ui.graphics.Color.White,
                            )
                        }
                        FilledTonalButton(
                            onClick = { viewModel.fetchLiveMortgageRates(applyImmediately = true) },
                            enabled = !state.cloudState.fetchingRates,
                            colors = androidx.compose.material3.ButtonDefaults.filledTonalButtonColors(
                                containerColor = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.18f),
                                contentColor = androidx.compose.ui.graphics.Color.White,
                            ),
                        ) {
                            Icon(Icons.Outlined.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (state.cloudState.fetchingRates) "Updating…" else "Current Rates")
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "${MoneyFormat.wholeDollars(m.loanPrincipal)} · ${String.format(Locale.US, "%.2f%%", m.interestRatePercent)} (${m.termYears}Y) · ${m.downPaymentPercent.toInt()}% down",
                        style = MaterialTheme.typography.bodySmall,
                        color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.85f),
                    )

                    val cachedRateDate = state.settings["cachedLiveRateDate"].orEmpty()
                    if (cachedRateDate.isNotBlank()) {
                        Text(
                            text = "Freddie Mac benchmark · $cachedRateDate",
                            style = MaterialTheme.typography.labelSmall,
                            color = com.geist.homekey.ui.theme.Brass400,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }

                    Spacer(Modifier.height(14.dp))
                    Surface(
                        color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        androidx.compose.foundation.layout.Box(modifier = Modifier.padding(12.dp)) {
                            StackedPaymentBar(
                                principalInterest = m.monthlyPrincipalAndInterest,
                                propertyTax = m.monthlyPropertyTax,
                                insurance = m.monthlyHomeInsurance,
                                pmi = m.monthlyPmi,
                                hoa = m.monthlyHoa,
                            )
                        }
                    }

                    if (m.monthlyPmi > 0.5) {
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            color = CoralWarn.copy(alpha = 0.24f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "PMI: +${MoneyFormat.wholeDollars(m.monthlyPmi)}/mo · Drops at 20% down (${MoneyFormat.wholeDollars(m.homePrice * 0.20)})",
                                style = MaterialTheme.typography.labelSmall,
                                color = androidx.compose.ui.graphics.Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }
        }

        // Clean Sub-Section Pill Switcher
        item {
            val effectivePinnedMortgage = pinnedMortgage?.takeIf { it.isNotBlank() } ?: "CALCULATOR"
            com.geist.homekey.ui.components.ScreenSectionPillBar(
                options = listOf(
                    com.geist.homekey.ui.components.SectionPillOption("CALCULATOR", "Calculator"),
                    com.geist.homekey.ui.components.SectionPillOption("AFTER_KEYS", "Life After Keys"),
                    com.geist.homekey.ui.components.SectionPillOption("PA_CLOSING", "PA Closing & Quotes"),
                    com.geist.homekey.ui.components.SectionPillOption("CREDIT_PAYOFF", "Credit, PMI & Payoff"),
                ),
                selectedKey = mortgageSection,
                onSelect = { mortgageSection = it },
                pinnedKey = effectivePinnedMortgage,
                onPinDefault = { opt ->
                    viewModel.pinDefaultSubSection("pinnedMortgageSection", opt.key, "Mortgage -> ${opt.label}")
                },
            )
        }

        // ====================================================================
        // SECTION 1: CALCULATOR (Rate Watch, 28/36 DTI, Sliders & Loan Summary)
        // ====================================================================
        if (mortgageSection == "CALCULATOR") {
            item {
                com.geist.homekey.ui.components.TargetMortgageRateWatchCard(
                    state = state,
                    viewModel = viewModel,
                )
            }

            item {
                com.geist.homekey.ui.components.LoanProgramShowdownCard(
                    state = state,
                )
            }

            item {
                Card(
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
                                    imageVector = Icons.Outlined.Shield,
                                    contentDescription = null,
                                    tint = verdictColor,
                                    modifier = Modifier.size(21.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = verdictTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = verdictColor,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                            }
                            TextButton(onClick = { showFinancialProfileDialog = true }) {
                                Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Income/Taxes")
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        DtiBarRow(
                            title = "Front-End Housing Ratio (Target ≤ 28%)",
                            percent = m.frontEndDtiPercent,
                            safeThreshold = 28.0,
                            warnThreshold = 33.0,
                        )
                        Spacer(Modifier.height(10.dp))
                        DtiBarRow(
                            title = "Back-End Total Debt Ratio (Target ≤ 36%)",
                            percent = m.backEndDtiPercent,
                            safeThreshold = 36.0,
                            warnThreshold = 43.0,
                        )

                        Spacer(Modifier.height(14.dp))

                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(13.dp)) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = "Recommended Max Home Price",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = MoneyFormat.wholeDollars(m.recommendedMaxHomePrice),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Emerald500,
                                        fontWeight = FontWeight.ExtraBold,
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                val rentMsg = if (m.vsCurrentRentDelta >= 0) {
                                    "Costs +${MoneyFormat.wholeDollars(m.vsCurrentRentDelta)}/mo more than your ${MoneyFormat.wholeDollars(state.houseGoal.currentMonthlyRent)} rent. Saving at least ${MoneyFormat.wholeDollars(m.vsCurrentRentDelta)}/mo right now proves you can comfortably carry this payment!"
                                } else {
                                    "Costs ${MoneyFormat.wholeDollars(abs(m.vsCurrentRentDelta))}/mo LESS than your current ${MoneyFormat.wholeDollars(state.houseGoal.currentMonthlyRent)} rent!"
                                }
                                Text(
                                    text = rentMsg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "Interactive Scenario Sliders",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilterChip(
                                    selected = m.termYears == 30,
                                    onClick = {
                                        viewModel.updateMortgagePlayground {
                                            it.copy(overrideTermYears = 30, overrideInterestRate = null)
                                        }
                                    },
                                    label = { Text("30-Yr") },
                                )
                                FilterChip(
                                    selected = m.termYears == 15,
                                    onClick = {
                                        viewModel.updateMortgagePlayground {
                                            it.copy(overrideTermYears = 15, overrideInterestRate = null)
                                        }
                                    },
                                    label = { Text("15-Yr") },
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        SliderHeader("Home Price", MoneyFormat.wholeDollars(m.homePrice))
                        Slider(
                            value = m.homePrice.toFloat().coerceIn(120_000f, 1_250_000f),
                            onValueChange = { raw ->
                                val snapped = ((raw / 5000f).roundToInt() * 5000).toDouble()
                                viewModel.updateMortgagePlayground { it.copy(overrideHomePrice = snapped) }
                            },
                            valueRange = 120_000f..1_250_000f,
                        )

                        SliderHeader(
                            "Down Payment",
                            "${m.downPaymentPercent.toInt()}% (${MoneyFormat.wholeDollars(m.downPaymentDollars)})"
                        )
                        Slider(
                            value = m.downPaymentPercent.toFloat().coerceIn(3f, 40f),
                            onValueChange = { raw ->
                                val snapped = raw.roundToInt().toDouble()
                                viewModel.updateMortgagePlayground { it.copy(overrideDownPercent = snapped) }
                            },
                            valueRange = 3f..40f,
                        )

                        SliderHeader(
                            "Mortgage Interest Rate",
                            String.format(Locale.US, "%.2f%%", m.interestRatePercent)
                        )
                        Slider(
                            value = m.interestRatePercent.toFloat().coerceIn(2.5f, 10.5f),
                            onValueChange = { raw ->
                                val snapped = ((raw * 20f).roundToInt() / 20.0)
                                viewModel.updateMortgagePlayground { it.copy(overrideInterestRate = snapped) }
                            },
                            valueRange = 2.5f..10.5f,
                        )

                        SliderHeader("Monthly HOA", "${MoneyFormat.wholeDollars(m.monthlyHoa)}/mo")
                        Slider(
                            value = m.monthlyHoa.toFloat().coerceIn(0f, 800f),
                            onValueChange = { raw ->
                                val snapped = ((raw / 10f).roundToInt() * 10).toDouble()
                                viewModel.updateMortgagePlayground { it.copy(overrideHoaMonthly = snapped) }
                            },
                            valueRange = 0f..800f,
                        )

                        val hasOverrides = play.overrideHomePrice != null ||
                            play.overrideDownPercent != null ||
                            play.overrideInterestRate != null ||
                            play.overrideTermYears != null ||
                            play.overrideHoaMonthly != null

                        if (hasOverrides) {
                            Spacer(Modifier.height(10.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Button(
                                    onClick = { viewModel.commitPlaygroundToHouseGoal() },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(17.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Save to My House Goal")
                                }
                                TextButton(
                                    onClick = { viewModel.updateMortgagePlayground { com.geist.homekey.ui.MortgagePlaygroundState() } }
                                ) {
                                    Text("Reset")
                                }
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "Loan Structure & Lifetime Interest",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Spacer(Modifier.height(10.dp))
                        SummaryKv("Loan Principal Financed", MoneyFormat.wholeDollars(m.loanPrincipal))
                        SummaryKv("Principal & Interest (Monthly)", MoneyFormat.exactCents(m.monthlyPrincipalAndInterest))
                        SummaryKv("Property Taxes (${state.houseGoal.propertyTaxRatePercent}%/yr)", MoneyFormat.exactCents(m.monthlyPropertyTax))
                        SummaryKv("Homeowners Insurance", MoneyFormat.exactCents(m.monthlyHomeInsurance))
                        if (m.monthlyPmi > 0.5) {
                            SummaryKv("Private Mortgage Insurance (PMI)", MoneyFormat.exactCents(m.monthlyPmi))
                        }
                        SummaryKv("Total Interest Over ${m.termYears} Years", MoneyFormat.wholeDollars(m.totalInterestOverLife))
                    }
                }
            }
        }

        // ====================================================================
        // SECTION 2: LIFE AFTER KEYS (Real-Spending Homeowner Budget & Stress Test)
        // ====================================================================
        if (mortgageSection == "AFTER_KEYS") {
            item {
                com.geist.homekey.ui.components.AfterKeysHomeownerBudgetCard(state = state)
            }
            item {
                com.geist.homekey.ui.components.NeverHousePoorStressTestAndCoBuyerCard(
                    state = state,
                    viewModel = viewModel,
                )
            }
        }

        // ====================================================================
        // SECTION 3: PA CLOSING & QUOTES (PA County, ROI, Rate-Lock & Quotes)
        // ====================================================================
        if (mortgageSection == "PA_CLOSING") {
            item {
                com.geist.homekey.ui.components.PaCountyAndTitleClosingEngineCard(
                    state = state,
                    viewModel = viewModel,
                )
            }
            item {
                com.geist.homekey.ui.components.PointsVsDownVsHysaRoiCard(
                    state = state,
                    viewModel = viewModel,
                )
            }
            item {
                com.geist.homekey.ui.components.RateLockAndFloatDownPlannerCard(
                    state = state,
                    viewModel = viewModel,
                )
            }
            item {
                com.geist.homekey.ui.components.PaHomesteadAndEscrowGuardCard(
                    state = state,
                    viewModel = viewModel,
                )
            }
            item {
                com.geist.homekey.ui.components.PaClosingAndBuydownCard(state = state)
            }
            item {
                com.geist.homekey.ui.components.PaHomebuyerAssistanceAndTaxCard(
                    state = state,
                    viewModel = viewModel,
                )
            }
            item {
                com.geist.homekey.ui.components.LoanEstimateComparatorCard(
                    state = state,
                    onOpenScanner = onOpenLoanEstimateScanner,
                )
            }
        }

        // ====================================================================
        // SECTION 4: CREDIT, PMI & PAYOFF (Refi Break-Even, PMI Drop & Bi-Weekly)
        // ====================================================================
        if (mortgageSection == "CREDIT_PAYOFF") {
            item {
                com.geist.homekey.ui.components.RefinanceBreakEvenCard(
                    state = state,
                    viewModel = viewModel,
                )
            }
            item {
                com.geist.homekey.ui.components.PmiDropOffAndCreditOptimizerCard(
                    state = state,
                    viewModel = viewModel,
                )
            }
            item {
                com.geist.homekey.ui.components.BiWeeklyAndAmortizationCurveCard(
                    state = state,
                )
            }
            item {
                com.geist.homekey.ui.components.FicoTierOptimizerAndUnderwritingCard(
                    state = state,
                    viewModel = viewModel,
                )
            }
            item {
                com.geist.homekey.ui.components.DebtToDtiBuyingPowerCard(state = state)
            }
        }

        item { Spacer(Modifier.height(84.dp)) }
    }

    if (showFinancialProfileDialog) {
        EditAffordabilityInputsDialog(
            state = state,
            onDismiss = { showFinancialProfileDialog = false },
            onSave = { grossAnnual, debts, rent, taxPct, insAnnual, pmiPct ->
                viewModel.updateHouseGoal { g ->
                    g.copy(
                        grossAnnualIncome = grossAnnual,
                        existingMonthlyDebts = debts,
                        currentMonthlyRent = rent,
                        propertyTaxRatePercent = taxPct,
                        homeInsuranceAnnual = insAnnual,
                        pmiRatePercent = pmiPct,
                    )
                }
                showFinancialProfileDialog = false
            },
        )
    }
}

@Composable
private fun DtiBarRow(
    title: String,
    percent: Double,
    safeThreshold: Double,
    warnThreshold: Double,
) {
    val barColor = when {
        percent <= safeThreshold + 0.5 -> Emerald500
        percent <= warnThreshold -> Brass500
        else -> CoralWarn
    }
    Column {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = String.format(Locale.US, "%.1f%%", percent),
                style = MaterialTheme.typography.labelLarge,
                color = barColor,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(Modifier.height(5.dp))
        LinearProgressIndicator(
            progress = { (percent / 55.0).toFloat().coerceIn(0f, 1f) },
            color = barColor,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(999.dp)),
        )
    }
}

@Composable
private fun SliderHeader(label: String, value: String) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun SummaryKv(k: String, v: String) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
    ) {
        Text(k, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(v, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun EditAffordabilityInputsDialog(
    state: HomeKeyUiState,
    onDismiss: () -> Unit,
    onSave: (Double, Double, Double, Double, Double, Double) -> Unit,
) {
    val g = state.houseGoal
    var gross by remember { mutableStateOf(g.grossAnnualIncome.toInt().toString()) }
    var debts by remember { mutableStateOf(g.existingMonthlyDebts.toInt().toString()) }
    var rent by remember { mutableStateOf(g.currentMonthlyRent.toInt().toString()) }
    var tax by remember { mutableStateOf(g.propertyTaxRatePercent.toString()) }
    var ins by remember { mutableStateOf(g.homeInsuranceAnnual.toInt().toString()) }
    var pmi by remember { mutableStateOf(g.pmiRatePercent.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Income, Debts & Local Taxes") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = gross,
                    onValueChange = { gross = it },
                    label = { Text("Gross Annual Household Income ($)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = debts,
                        onValueChange = { debts = it },
                        label = { Text("Monthly Debts ($)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = rent,
                        onValueChange = { rent = it },
                        label = { Text("Current Rent ($)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = tax,
                        onValueChange = { tax = it },
                        label = { Text("Prop Tax %/yr") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = ins,
                        onValueChange = { ins = it },
                        label = { Text("Insurance $/yr") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(
                    value = pmi,
                    onValueChange = { pmi = it },
                    label = { Text("PMI Rate %/yr (when <20% down)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        gross.toDoubleOrNull() ?: g.grossAnnualIncome,
                        debts.toDoubleOrNull() ?: g.existingMonthlyDebts,
                        rent.toDoubleOrNull() ?: g.currentMonthlyRent,
                        tax.toDoubleOrNull() ?: g.propertyTaxRatePercent,
                        ins.toDoubleOrNull() ?: g.homeInsuranceAnnual,
                        pmi.toDoubleOrNull() ?: g.pmiRatePercent,
                    )
                }
            ) {
                Text("Update")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
