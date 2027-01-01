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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.LocationCity
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.geist.homekey.ui.HomeKeyUiState
import com.geist.homekey.ui.HomeKeyViewModel
import com.geist.homekey.ui.components.DebtToDtiBuyingPowerCard
import com.geist.homekey.ui.components.FicoTierOptimizerAndUnderwritingCard
import com.geist.homekey.ui.components.LenderPacketExportCard
import com.geist.homekey.ui.components.ScreenSectionPillBar
import com.geist.homekey.ui.components.SectionPillOption
import com.geist.homekey.ui.components.SideBySidePropertyComparisonCard
import com.geist.homekey.ui.components.TrueMonthlyCostByAddressCard
import com.geist.homekey.ui.components.UnderwritingDocChecklistCard
import com.geist.homekey.ui.components.UnderwritingRedFlagMonitorCard
import com.geist.homekey.ui.components.UnderwritingSeasonedFundsShieldCard
import com.geist.homekey.ui.components.ZillowRedfinShortlistSection
import com.geist.homekey.ui.theme.Brass400
import com.geist.homekey.ui.theme.Brass500
import com.geist.homekey.ui.theme.CoralWarn
import com.geist.homekey.ui.theme.Emerald500

// ============================================================================
// STEP 2 OF 4: PRE-APPROVAL & UNDERWRITING STAGE SCREEN
// ============================================================================

@Composable
fun PreApprovalStageScreen(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val report = state.whereIStand
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"
    var subView by remember { mutableStateOf("READINESS") }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            StageProgressHeaderCard(
                stageNumber = 2,
                stageTitle = "Pre-Approval & Underwriting",
                stageSubtitle = "Keep your credit, 60-90d bank statements & lender documents 100% underwriter-ready.",
                badgeText = "${report.readinessScore}/100 Ready",
            )
        }

        item {
            ScreenSectionPillBar(
                options = listOf(
                    SectionPillOption("READINESS", "Credit & Readiness"),
                    SectionPillOption(
                        key = "DOCS_FUNDS",
                        label = "Docs & 60d Funds",
                        badgeText = "${state.underwritingDocTrackerReport.freshCount}/${state.underwritingDocTrackerReport.totalCount}",
                    ),
                ),
                selectedKey = subView,
                onSelect = { subView = it },
            )
        }

        if (subView == "READINESS") {
            item {
                UnderwritingRedFlagMonitorCard(state = state)
            }

            item {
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
                            Icon(Icons.Outlined.VerifiedUser, contentDescription = null, tint = Emerald500, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "5-Pillar Homebuyer Readiness",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        for (p in report.pillars) {
                            val frac = (p.score.toFloat() / p.maxScore.toFloat()).coerceIn(0f, 1f)
                            val color = when {
                                frac >= 0.75f -> Emerald500
                                frac >= 0.45f -> Brass500
                                else -> CoralWarn
                            }
                            Column {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(p.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = "${p.score}/${p.maxScore}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = color,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                Text(
                                    text = p.statusText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { frac },
                                    color = color,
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

            item {
                FicoTierOptimizerAndUnderwritingCard(state = state, viewModel = viewModel)
            }

            item {
                DebtToDtiBuyingPowerCard(state = state)
            }

            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    FilledTonalButton(
                        onClick = { viewModel.openBuyerTool("AZEO_STATEMENT_FICO") },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Statement-Cut AZEO", fontWeight = FontWeight.Bold)
                    }
                    FilledTonalButton(
                        onClick = { viewModel.openBuyerTool("THREE_WAY_DEBT_DTI") },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("3-Way Debt & DTI", fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            item {
                UnderwritingDocChecklistCard(state = state, viewModel = viewModel)
            }

            item {
                UnderwritingSeasonedFundsShieldCard(state = state, viewModel = viewModel)
            }

            item {
                LenderPacketExportCard(
                    state = state,
                    privacyBlur = privacyBlur,
                    onResultMessage = { msg -> viewModel.saveSetting("lastCloudSyncStatus", msg) },
                )
            }
        }

        item { Spacer(Modifier.height(84.dp)) }
    }
}

// ============================================================================
// STEP 3 OF 4: HOUSE HUNT & SAVED HOMES STAGE SCREEN
// ============================================================================

@Composable
fun HouseHuntStageScreen(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
) {
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            StageProgressHeaderCard(
                stageNumber = 3,
                stageTitle = "House Hunt & PA True Cost",
                stageSubtitle = "Save Zillow/Redfin listings and compare true monthly cost after PA taxes, local EIT, utilities & commute.",
                badgeText = "${state.evaluatedProperties.size} Saved",
            )
        }

        item {
            TrueMonthlyCostByAddressCard(state = state)
        }

        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                FilledTonalButton(
                    onClick = { viewModel.openBuyerTool("PA_LOCATION_STUDIO") },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Outlined.LocationCity, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("PA EIT, Heat & Commute")
                }
                FilledTonalButton(
                    onClick = { viewModel.openBuyerTool("PA_CLR_SCHOOL_TAX") },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Outlined.Calculate, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("PA School-Tax CLR")
                }
            }
        }

        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                FilledTonalButton(
                    onClick = { viewModel.openBuyerTool("DUAL_BUYER_TOUR_SCORECARD") },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Outlined.LocationCity, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Dual-Buyer Tour Score")
                }
                FilledTonalButton(
                    onClick = { viewModel.openBuyerTool("ENCRYPTED_SHORTLIST_SHARE") },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Outlined.Calculate, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("AES Shortlist Share")
                }
            }
        }

        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                FilledTonalButton(
                    onClick = { viewModel.openBuyerTool("ESCALATION_VS_ASSIST_V57") },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Outlined.Calculate, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Escalation & Assist")
                }
                FilledTonalButton(
                    onClick = { viewModel.openBuyerTool("PA_HOUSE_HUNT_EDGE_V57") },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Outlined.VerifiedUser, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("PA Risks, U&O & Rooms")
                }
            }
        }

        if (state.wave4PaHouseHuntEdge.finalistMatrixReport.hasTwoOrMoreRealSavedHomes) {
            item {
                com.geist.homekey.ui.components.HeadToHeadFinalistMatrixCard(
                    state = state,
                    viewModel = viewModel,
                )
            }
        } else if (state.evaluatedProperties.size >= 2) {
            item {
                SideBySidePropertyComparisonCard(
                    state = state,
                    privacyBlur = privacyBlur,
                )
            }
        }

        item {
            ZillowRedfinShortlistSection(
                state = state,
                viewModel = viewModel,
            )
        }

        item { Spacer(Modifier.height(84.dp)) }
    }
}

@Composable
fun StageProgressHeaderCard(
    stageNumber: Int,
    stageTitle: String,
    stageSubtitle: String,
    badgeText: String,
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "STEP $stageNumber OF 4 · HOMEBUYER JOURNEY",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = Brass500,
                )
                Surface(
                    color = Emerald500.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(999.dp),
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Emerald500,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = stageTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
            )
            Text(
                text = stageSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
