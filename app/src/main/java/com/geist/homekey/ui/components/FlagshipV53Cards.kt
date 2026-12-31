package com.geist.homekey.ui.components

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.FolderSpecial
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.TrendingDown
import androidx.compose.material.icons.outlined.Watch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.geist.homekey.domain.RollingVaultSnapshotMeta
import com.geist.homekey.domain.ThreeAccountBucketAllocation
import com.geist.homekey.ui.AppTab
import com.geist.homekey.ui.HomeKeyUiState
import com.geist.homekey.ui.HomeKeyViewModel
import com.geist.homekey.ui.theme.AmberWarn
import com.geist.homekey.ui.theme.Brass400
import com.geist.homekey.ui.theme.Brass500
import com.geist.homekey.ui.theme.CoralWarn
import com.geist.homekey.ui.theme.Emerald500
import com.geist.homekey.ui.theme.Emerald800
import com.geist.homekey.ui.theme.MoneyFormat
import java.util.Locale

// ============================================================================
// COMPACT ZERO-CLUTTER BANNER FOR TODAY & BUDGET SCREENS
// ============================================================================

@Composable
fun ThreeAccountQuickLaunchBannerCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    val r = state.threeAccountSmartBudgetReport

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable { viewModel.openMoneyTool("THREE_ACCOUNT_SMART_BUDGET") },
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Surface(
                        color = Emerald500.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AccountBalanceWallet,
                            contentDescription = null,
                            tint = Emerald500,
                            modifier = Modifier
                                .padding(8.dp)
                                .size(20.dp),
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "3-Account Smart Budget & Transfers",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Text(
                            text = if (!r.hasVerifiedLiveAccounts) {
                                "Link or add your Diamond account to see exact Bills, Fun & Savings/Debt transfers"
                            } else if (r.activeDebts.isNotEmpty()) {
                                "Live from ${MoneyFormat.maskableWhole(r.totalLiveLiquidCashDollars, privacyBlur)} cash · Debt-free in ${r.projectedMonthsToDebtFree} mo"
                            } else {
                                "Live from ${MoneyFormat.maskableWhole(r.totalLiveLiquidCashDollars, privacyBlur)} cash · Bills + Fun + Savings split"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Outlined.ChevronRight,
                    contentDescription = "Open 3-Account Plan",
                    tint = Emerald500,
                )
            }

            if (r.hasVerifiedLiveAccounts) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    MiniThreeAcctPill(
                        label = "1. Bills",
                        amount = MoneyFormat.maskableWhole(r.billsBucket.recommendedTodayBalanceDollars, privacyBlur),
                        accent = Emerald500,
                        modifier = Modifier.weight(1f),
                    )
                    MiniThreeAcctPill(
                        label = "2. Fun",
                        amount = MoneyFormat.maskableWhole(r.funBucket.recommendedTodayBalanceDollars, privacyBlur),
                        accent = Brass500,
                        modifier = Modifier.weight(1f),
                    )
                    val wealthLabel = if (r.immediateExtraDebtKillTodayDollars >= 1.0) "3. Save+Debt" else "3. Savings"
                    val wealthTotal = r.savingsBucket.recommendedTodayBalanceDollars + r.immediateExtraDebtKillTodayDollars
                    MiniThreeAcctPill(
                        label = wealthLabel,
                        amount = MoneyFormat.maskableWhole(wealthTotal, privacyBlur),
                        accent = if (r.immediateExtraDebtKillTodayDollars >= 1.0) AmberWarn else Emerald500,
                        modifier = Modifier.weight(1f),
                    )
                }

                val autopilot = state.wave1ThreeAccountAutopilot
                val funRep = autopilot.funRunwayAndFreeze
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = buildString {
                            append("Weekend Fun: ${MoneyFormat.maskableWhole(funRep.weekendFriSunSafeBudgetDollars, privacyBlur)}")
                            if (autopilot.paydayChecklist.hasDetectedPaycheck) {
                                append(" · Payday ${autopilot.paydayChecklist.completedStepsCount}/3")
                            }
                            if (autopilot.billsTimingGuardrail.guardrailStatusCode == "HOLD_EXTRA_IN_BILLS") {
                                append(" · Hold +${MoneyFormat.maskableWhole(autopilot.billsTimingGuardrail.extraHoldbackRequiredForFloorDollars, privacyBlur)}")
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (funRep.freezeStatusCode == "FREEZE_UNTIL_PAYDAY") CoralWarn
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = { viewModel.openMoneyTool("THREE_ACCOUNT_AUTOPILOT_V54") },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    ) {
                        Text(
                            text = "Autopilot & Copy",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Emerald500,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniThreeAcctPill(
    label: String,
    amount: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = accent.copy(alpha = 0.12f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            Text(
                text = amount,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = accent,
                maxLines = 1,
            )
        }
    }
}

// ============================================================================
// FULL FLAGSHIP TOOL #1: LIVE-ACCOUNT 3-ACCOUNT SMART BUDGET & DEBT-KILL ROUTER
// ============================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThreeAccountSmartBudgetCard(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    val r = state.threeAccountSmartBudgetReport
    var showAccountMapper by remember { mutableStateOf(false) }

    val realLiquidAccounts = remember(state.diamondScope.eligibleAccounts) {
        state.diamondScope.eligibleAccounts.filter {
            !it.id.endsWith("_sample") &&
                !it.lastSyncedLabel.contains("sample", ignoreCase = true) &&
                it.accountType in setOf("CHECKING", "HOUSE_HYSA", "EMERGENCY_SAVINGS")
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // 1. Hero Reality Banner: Live Cash vs. Active Debt
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = Emerald800),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(18.dp),
            ) {
                Text(
                    text = "LIVE DIAMOND ACCOUNT REALITY · ZERO ARTIFICIAL DATA",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = Brass400,
                )
                Text(
                    text = if (r.hasVerifiedLiveAccounts) {
                        "${MoneyFormat.maskableWhole(r.totalLiveLiquidCashDollars, privacyBlur)} In Your Accounts Today"
                    } else {
                        "Connect Your Diamond Account To Calculate Exact Transfers"
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                )

                if (r.hasVerifiedLiveAccounts) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        HeroMiniMetric(
                            label = "Checking Cash",
                            value = MoneyFormat.maskableWhole(r.liveCheckingCashDollars, privacyBlur),
                        )
                        HeroMiniMetric(
                            label = "Savings Cash",
                            value = MoneyFormat.maskableWhole(r.liveSavingsCashDollars, privacyBlur),
                        )
                        HeroMiniMetric(
                            label = "Active Debt",
                            value = MoneyFormat.maskableWhole(r.totalActiveDebtDollars, privacyBlur),
                            highlightWarn = r.totalActiveDebtDollars > 0.0,
                        )
                    }
                } else {
                    Text(
                        text = "Your 3-Account Smart Budget only uses real verified balances from accounts you add or link via Plaid — never placeholder numbers.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                    Button(
                        onClick = {
                            viewModel.selectTab(AppTab.STANDINGS)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Brass400,
                            contentColor = Color(0xFF071913),
                        ),
                    ) {
                        Text("Link or Add Diamond Account Now", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }

        // 2. Strategy Mode, Fun Allowance & Starter Emergency Shield Controls
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(16.dp),
            ) {
                Text(
                    text = "Debt-Kill vs. Savings Priority",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(
                        "BALANCED_DEBT_AND_SAVE" to "Balanced (65% Debt / 35% Save)",
                        "AGGRESSIVE_DEBT_KILL" to "Max Debt-Kill (85% Debt)",
                        "MAX_HOUSE_SAVINGS" to "House Vault First (70% Save)",
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = r.strategyModeKey == key,
                            onClick = { viewModel.setThreeAccountStrategyMode(key) },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Fun / Spending Share:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(10, 15, 20, 25).forEach { pct ->
                            FilterChip(
                                selected = r.funAllowancePercent == pct,
                                onClick = { viewModel.setThreeAccountFunAllowancePercent(pct) },
                                label = { Text("$pct%", style = MaterialTheme.typography.labelSmall) },
                            )
                        }
                    }
                }

                if (r.activeDebts.isNotEmpty()) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Starter Emergency Shield:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(1_000.0, 1_500.0, 2_500.0).forEach { amt ->
                                FilterChip(
                                    selected = kotlin.math.abs(r.starterEmergencyShieldTargetDollars - amt) < 1.0,
                                    onClick = { viewModel.setThreeAccountStarterShieldDollars(amt) },
                                    label = {
                                        Text(
                                            MoneyFormat.wholeDollars(amt),
                                            style = MaterialTheme.typography.labelSmall,
                                        )
                                    },
                                )
                            }
                        }
                    }
                }

                if (realLiquidAccounts.isNotEmpty()) {
                    TextButton(
                        onClick = { showAccountMapper = !showAccountMapper },
                        contentPadding = PaddingValues(0.dp),
                    ) {
                        Text(
                            text = if (showAccountMapper) "Hide Account Role Mapping" else "Assign Specific Diamond Accounts to Bills / Fun / Savings",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Emerald500,
                        )
                    }
                }

                if (showAccountMapper && realLiquidAccounts.isNotEmpty()) {
                    val assignedMap = remember(state.settings["threeAccountRoleAssignmentsJson"]) {
                        com.geist.homekey.domain.FlagshipV53Engine.parseRoleAssignments(
                            state.settings["threeAccountRoleAssignmentsJson"]
                        )
                    }
                    listOf(
                        "BILLS" to "1. Bills Account",
                        "FUN" to "2. Fun / Spending Account",
                        "SAVINGS" to "3. Savings Account",
                    ).forEach { (roleKey, roleTitle) ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = roleTitle,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                val curSelected = assignedMap[roleKey].orEmpty()
                                FilterChip(
                                    selected = curSelected.isBlank(),
                                    onClick = { viewModel.assignThreeAccountBucketRole(roleKey, "AUTO") },
                                    label = { Text("Auto", style = MaterialTheme.typography.labelSmall) },
                                )
                                realLiquidAccounts.forEach { acct ->
                                    FilterChip(
                                        selected = curSelected == acct.id,
                                        onClick = { viewModel.assignThreeAccountBucketRole(roleKey, acct.id) },
                                        label = {
                                            Text(
                                                "${acct.accountName} (${MoneyFormat.maskableWhole(acct.currentBalance, privacyBlur)})",
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. SECTION A — RIGHT NOW: Exact Transfers From What Is In Your Account Today
        Text(
            text = "STEP 1 · WHAT TO TRANSFER RIGHT NOW (FROM CURRENT BALANCES)",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.ExtraBold,
            color = Emerald500,
        )

        ThreeAccountBucketCard(
            bucket = r.billsBucket,
            accentColor = Emerald500,
            privacyBlur = privacyBlur,
            extraBreakdownLine = "Covers ${MoneyFormat.maskableWhole(r.unpaidBillsRemainingThisMonthDollars, privacyBlur)} unpaid bills + " +
                "${MoneyFormat.maskableWhole(r.remainingEssentialNeedsThisMonthDollars, privacyBlur)} essentials + " +
                "${MoneyFormat.maskableWhole(r.checkingSafetyFloorDollars, privacyBlur)} floor",
        )

        ThreeAccountBucketCard(
            bucket = r.funBucket,
            accentColor = Brass500,
            privacyBlur = privacyBlur,
            extraBreakdownLine = "Safe guilt-free swipe cap: ${MoneyFormat.maskableWhole(r.funWeeklySafeLimitDollars, privacyBlur)}/week · " +
                "${MoneyFormat.maskableWhole(r.funDailySafeLimitDollars, privacyBlur)}/day",
        )

        ThreeAccountBucketCard(
            bucket = r.savingsBucket,
            accentColor = Emerald500,
            privacyBlur = privacyBlur,
            extraBreakdownLine = if (r.activeDebts.isNotEmpty()) {
                val shieldBadge = if (r.starterShieldFundedAfterToday) "Starter Shield Funded ✓" else "Building Starter Shield"
                "$shieldBadge (${MoneyFormat.maskableWhole(r.starterEmergencyShieldTargetDollars, privacyBlur)} target)"
            } else {
                "100% debt-free surplus working toward your PA Home & Emergency Vault"
            },
            actionButtonLabel = if (r.hasVerifiedLiveAccounts && r.savingsBucket.transferDeltaTodayDollars >= 1.0) {
                "Log ${MoneyFormat.maskableWhole(r.savingsBucket.transferDeltaTodayDollars, privacyBlur)} Savings Transfer Today"
            } else null,
            onActionClick = { viewModel.logTodayThreeAccountSavingsTransfer() },
        )

        // Debt-Kill Attack Card (renders prominently whenever active debts exist, or celebrates Debt-Free!)
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (r.activeDebts.isNotEmpty()) {
                    AmberWarn.copy(alpha = 0.12f)
                } else {
                    Emerald500.copy(alpha = 0.12f)
                },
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (r.activeDebts.isNotEmpty()) Icons.Outlined.TrendingDown else Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = if (r.activeDebts.isNotEmpty()) AmberWarn else Emerald500,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (r.activeDebts.isNotEmpty()) {
                                "Debt-Kill Transfer Plan (${r.activeDebts.size} Active Debt${if (r.activeDebts.size == 1) "" else "s"})"
                            } else {
                                "Debt-Free Advantage Active"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                    if (r.immediateExtraDebtKillTodayDollars >= 1.0) {
                        Surface(
                            color = AmberWarn.copy(alpha = 0.22f),
                            shape = CircleShape,
                        ) {
                            Text(
                                text = "Pay ${MoneyFormat.maskableWhole(r.immediateExtraDebtKillTodayDollars, privacyBlur)} Today",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = AmberWarn,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }

                Text(
                    text = r.immediateDebtKillInstruction,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                )

                if (r.activeDebts.isNotEmpty()) {
                    r.activeDebts.forEachIndexed { idx, d ->
                        Text(
                            text = "${if (idx == 0) "🎯 #1 Target: " else "• Next: "}${d.accountLabel} — " +
                                "${MoneyFormat.maskableWhole(d.balanceDollars, privacyBlur)} at ${String.format(Locale.US, "%.2f%%", d.aprPercent)} APR " +
                                "(${MoneyFormat.maskableWhole(d.minimumMonthlyPaymentDollars, privacyBlur)}/mo min)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = "Debt-Free Countdown: ${r.projectedMonthsToDebtFree} months " +
                            "(vs. ${r.baselineMinOnlyMonthsToDebtFree} mo on minimums · saves ${MoneyFormat.maskableWhole(r.projectedInterestSavedDollars, privacyBlur)} in interest!). " +
                            "Once paid off, your Savings/House power jumps to ${MoneyFormat.maskableWhole(r.postDebtFreeMonthlySavingsPowerDollars, privacyBlur)}/mo!",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = Emerald500,
                    )

                    val burnRep = state.wave2DebtKillMastery.perDiemBurnAndMicroPayReport
                    Text(
                        text = "🔥 Live Interest Burn: ${MoneyFormat.maskableCents(burnRep.totalDailyInterestBurnDollars, privacyBlur)}/day " +
                            "(${MoneyFormat.maskableWhole(burnRep.totalMonthlyInterestBurnDollars, privacyBlur)}/mo) · " +
                            "1 ${MoneyFormat.wholeDollars(burnRep.microPaymentCandidateDollars)} micro-pay erases ${MoneyFormat.maskableCents(burnRep.lifetimePayoffInterestSavedByOneMicroPayDollars, privacyBlur)}!",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = AmberWarn,
                    )

                    if (r.hasVerifiedLiveAccounts && r.immediateExtraDebtKillTodayDollars >= 1.0 && r.primaryTargetDebt != null) {
                        Button(
                            onClick = { viewModel.logTodayThreeAccountDebtKillTransfer() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AmberWarn,
                                contentColor = Color(0xFF1A1200),
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "Log ${MoneyFormat.maskableWhole(r.immediateExtraDebtKillTodayDollars, privacyBlur)} Debt-Kill Payment -> ${r.primaryTargetDebt.accountLabel}",
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                    }

                    FilledTonalButton(
                        onClick = { viewModel.openMoneyTool("DEBT_KILL_MASTERY_V55") },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Open 0% Balance-Transfer, Promo Cliff Shield & Rollover Cascade",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        // 4. SECTION B — GOING FORWARD: Bi-Weekly Paycheck & Monthly 3-Account Auto-Split
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(16.dp),
            ) {
                Text(
                    text = "STEP 2 · AUTOMATIC PAYCHECK & MONTHLY 3-ACCOUNT SPLIT",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Emerald500,
                )
                Text(
                    text = "Based on ${MoneyFormat.maskableWhole(r.verifiedMonthlyTakeHomeDollars, privacyBlur)}/mo verified net take-home (${MoneyFormat.maskableWhole(r.verifiedMonthlyTakeHomeDollars / 2.0, privacyBlur)} per bi-weekly paycheck):",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                PaycheckSplitRow(
                    label = "1. Bills & Essentials Account",
                    perPaycheck = MoneyFormat.maskableWhole(r.perPaycheckBillsDollars, privacyBlur),
                    perMonth = MoneyFormat.maskableWhole(r.monthlyBillsTransferDollars, privacyBlur),
                    accent = Emerald500,
                )
                HorizontalDivider()
                PaycheckSplitRow(
                    label = "2. Fun / Spending Account (${r.funAllowancePercent}%)",
                    perPaycheck = MoneyFormat.maskableWhole(r.perPaycheckFunDollars, privacyBlur),
                    perMonth = MoneyFormat.maskableWhole(r.monthlyFunTransferDollars, privacyBlur),
                    accent = Brass500,
                )
                HorizontalDivider()
                PaycheckSplitRow(
                    label = "3. Savings & House HYSA Account",
                    perPaycheck = MoneyFormat.maskableWhole(r.perPaycheckSavingsDollars, privacyBlur),
                    perMonth = MoneyFormat.maskableWhole(r.monthlySavingsTransferDollars, privacyBlur),
                    accent = Emerald500,
                )
                if (r.activeDebts.isNotEmpty()) {
                    HorizontalDivider()
                    PaycheckSplitRow(
                        label = "+ Extra Debt-Kill Attack (Above Minimums)",
                        perPaycheck = MoneyFormat.maskableWhole(r.perPaycheckExtraDebtKillDollars, privacyBlur),
                        perMonth = MoneyFormat.maskableWhole(r.monthlyExtraDebtKillDollars, privacyBlur),
                        accent = AmberWarn,
                    )
                }

                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = { viewModel.applyThreeAccountSmartBudgetToEnvelopes() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Emerald500,
                        contentColor = Color.White,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Apply 3-Account Smart Budget to My Envelopes", fontWeight = FontWeight.ExtraBold)
                }

                Text(
                    text = r.setupTipNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                FilledTonalButton(
                    onClick = { viewModel.openMoneyTool("THREE_ACCOUNT_AUTOPILOT_V54") },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Open Payday Checklist, Weekend Fun Runway & Mid-Cycle Guardrail",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        // 5. Inline 1-Tap Bank Transfer Amount & Memo Clipboard Helper
        TransferClipboardHelperSubCard(
            clipRows = state.wave1ThreeAccountAutopilot.clipboardRows,
            privacyBlur = privacyBlur,
            viewModel = viewModel,
        )
    }
}

@Composable
private fun HeroMiniMetric(
    label: String,
    value: String,
    highlightWarn: Boolean = false,
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.76f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = if (highlightWarn) Brass400 else Color.White,
        )
    }
}

@Composable
private fun ThreeAccountBucketCard(
    bucket: ThreeAccountBucketAllocation,
    accentColor: Color,
    privacyBlur: Boolean,
    extraBreakdownLine: String,
    actionButtonLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = bucket.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = "${bucket.assignedAccountLabel}${if (bucket.isVirtualSubBucket) " (Open 2nd Checking or Virtual Split)" else ""}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Surface(
                    color = accentColor.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Column(
                        horizontalAlignment = Alignment.End,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    ) {
                        Text(
                            text = "TARGET TODAY",
                            style = MaterialTheme.typography.labelSmall,
                            color = accentColor,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = MoneyFormat.maskableWhole(bucket.recommendedTodayBalanceDollars, privacyBlur),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = accentColor,
                        )
                    }
                }
            }

            Surface(
                color = accentColor.copy(alpha = 0.09f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "➡ ${bucket.actionInstruction}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(11.dp),
                )
            }

            Text(
                text = extraBreakdownLine,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (!actionButtonLabel.isNullOrBlank() && onActionClick != null) {
                FilledTonalButton(
                    onClick = onActionClick,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Outlined.Savings, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(actionButtonLabel, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun PaycheckSplitRow(
    label: String,
    perPaycheck: String,
    perMonth: String,
    accent: Color,
) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f),
        )
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = "$perPaycheck / paycheck",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = accent,
            )
            Text(
                text = "$perMonth / month",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// ============================================================================
// WAVE 10 (v5.3.0) — PIXEL 10 PRO XL & PIXEL WATCH 4 ECOSYSTEM MASTERY HUB
// ============================================================================

@Composable
fun PixelEcosystemMasteryV53Card(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    var confirmRestoreTarget by remember { mutableStateOf<RollingVaultSnapshotMeta?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // 1. 1-Tap Complete Realtor & Loan-Officer .zip Dossier Packet Export
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(16.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.FolderSpecial, contentDescription = null, tint = Emerald500, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "1-Tap Realtor & Loan-Officer .zip Dossier",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
                Text(
                    text = "Bundles 5 lender-ready files into one shareable .zip packet: (1) Pre-Approval & OCR Income Summary, (2) 60-Day Seasoned Funds & Gift LOE, (3) PA Offer & Exact Closing Wire Worksheet, (4) 3-Account Smart Budget & Debt-Kill Plan, and (5) Verified Checkbook CSV.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                    onClick = { viewModel.exportAndShareCompleteDossierZip() },
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Outlined.FolderSpecial, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Build & Share Complete 5-File .zip Dossier", fontWeight = FontWeight.ExtraBold)
                }
            }
        }

        // 2. Automatic 7-Day Rolling Local Vault Snapshots & 1-Tap Undo Restore
        Card(
            shape = RoundedCornerShape(20.dp),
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
                        Icon(Icons.Outlined.Autorenew, contentDescription = null, tint = Brass500, modifier = Modifier.size(21.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "7-Snapshot Rolling Safety Vault & Undo",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                    Surface(
                        color = Brass500.copy(alpha = 0.16f),
                        shape = CircleShape,
                    ) {
                        Text(
                            text = "${state.rollingVaultSnapshots.size}/7 Saved",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Brass500,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
                Text(
                    text = "HomeKey automatically captures a local on-device restore point before Plaid syncs, CSV/OCR statement imports, and bulk envelope tunes so you can undo any batch change in 1 tap (preserving your Plaid & Google logins).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FilledTonalButton(
                    onClick = { viewModel.createManualSafetySnapshot("Manual Safety Checkpoint") },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Capture Safety Restore Point Right Now", fontWeight = FontWeight.Bold)
                }

                if (state.rollingVaultSnapshots.isEmpty()) {
                    Text(
                        text = "No local snapshots captured yet — tap above or run any sync/auto-tune to save your first restore point.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    state.rollingVaultSnapshots.forEach { snap ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = snap.reasonLabel,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${snap.createdAtDisplayLabel} · ${snap.accountsCount} acct(s) · ${snap.transactionsCount} tx",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                OutlinedButton(
                                    onClick = { confirmRestoreTarget = snap },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                ) {
                                    Text("Undo / Restore", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Pixel 10 Pro XL Lock-Screen Actions, Resizable 2x2-4x3 Widgets & Dynamic Launcher Shortcuts
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(16.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Apps, contentDescription = null, tint = Emerald500, modifier = Modifier.size(21.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Pixel 10 Pro XL Launcher, Widgets & Lock Screen",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
                Text(
                    text = "• Resizable Material You Widget: Compact 2x2 shows Daily Safe Spend; expanding to 4x3 reveals your live 3-Account Bills / Fun / Savings split.\n" +
                        "• Context-Smart Long-Press App Icon Shortcuts (${state.dynamicPixelShortcuts.size} active): ${state.dynamicPixelShortcuts.joinToString(" · ") { it.shortLabel }}.\n" +
                        "• Lock-Screen Action Buttons: Log Set-Aside, 3-Acct Plan & Spend Check right from notifications.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    FilledTonalButton(
                        onClick = { viewModel.syncPixelLauncherShortcutsAndWidgetsNow() },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Sync Shortcuts & Widgets", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { viewModel.triggerLockScreenActionableNotificationPreview() },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Outlined.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Test Lock Action", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 4. Pixel Watch 4 Complication #3 & 6-Category Wrist Logger Summary
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(16.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Watch, contentDescription = null, tint = Brass500, modifier = Modifier.size(21.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Pixel Watch 4 · 3 Complications + 6-Category Wrist Log",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
                Text(
                    text = "Watch Sync Bridge: ${state.watchSyncStatusLabel}${if (state.phoneLanIp.isNotBlank()) " · Phone IP ${state.phoneLanIp}" else ""}.\n" +
                        "• Watch Complication #3: Live No-Spend Streak + Next Upcoming Bill countdown (SHORT_TEXT, LONG_TEXT & RANGED_VALUE ring).\n" +
                        "• Expanded Wrist Logger: Tap Dining, Groceries, Gas, Shopping, Fun, or Bills right on your Pixel Watch 4.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    confirmRestoreTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { confirmRestoreTarget = null },
            icon = { Icon(Icons.Outlined.AccountBalance, contentDescription = null, tint = Brass500) },
            title = { Text("Restore Vault Snapshot?") },
            text = {
                Text(
                    "Roll back accounts, envelopes, transactions, bills & settings to '${target.reasonLabel}' (${target.createdAtDisplayLabel})? Your Plaid & Google sign-ins stay intact."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val id = target.snapshotId
                        confirmRestoreTarget = null
                        viewModel.restoreFromRollingSnapshot(id)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = Color.White),
                ) {
                    Text("Restore Now", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmRestoreTarget = null }) {
                    Text("Cancel")
                }
            },
        )
    }
}
