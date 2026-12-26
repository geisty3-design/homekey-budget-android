package com.geist.homekey.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.geist.homekey.data.FinancialAccountEntity
import com.geist.homekey.domain.CheckbookLedgerEntry
import com.geist.homekey.domain.CheckbookOrganizationSection
import com.geist.homekey.domain.FinancialOrganizationSection
import com.geist.homekey.domain.HomeBuyerPowerTools
import com.geist.homekey.ui.theme.Brass400
import com.geist.homekey.ui.theme.Brass500
import com.geist.homekey.ui.theme.CoralWarn
import com.geist.homekey.ui.theme.Emerald500
import com.geist.homekey.ui.theme.Emerald700
import com.geist.homekey.ui.theme.Emerald800
import com.geist.homekey.ui.theme.MoneyFormat

data class SectionPillOption(
    val key: String,
    val label: String,
    val badgeText: String? = null,
)

/**
 * Clean, modern capsule sub-section switcher used across all 5 tabs so each screen
 * shows only 2-4 focused cards per view instead of a cluttered long vertical wall.
 * Supports long-pressing any sub-section pill to pin it as that tab's default opening view.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ScreenSectionPillBar(
    options: List<SectionPillOption>,
    selectedKey: String,
    onSelect: (String) -> Unit,
    pinnedKey: String? = null,
    onPinDefault: ((SectionPillOption) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(18.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 7.dp),
        ) {
            options.forEach { opt ->
                val isSelected = opt.key == selectedKey
                val isPinned = pinnedKey != null && opt.key == pinnedKey
                val shape = RoundedCornerShape(13.dp)
                Box(
                    modifier = Modifier
                        .clip(shape)
                        .then(
                            if (isSelected) {
                                Modifier.background(
                                    Brush.horizontalGradient(listOf(Emerald800, Emerald700))
                                )
                            } else {
                                Modifier.background(MaterialTheme.colorScheme.surfaceContainer)
                            }
                        )
                        .combinedClickable(
                            onClick = { onSelect(opt.key) },
                            onLongClick = if (onPinDefault != null) {
                                {
                                    onSelect(opt.key)
                                    onPinDefault(opt)
                                }
                            } else null,
                        )
                        .padding(horizontal = 13.dp, vertical = 8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        if (isPinned) {
                            Icon(
                                imageVector = Icons.Outlined.PushPin,
                                contentDescription = "Pinned default view",
                                tint = if (isSelected) Brass400 else Emerald500,
                                modifier = Modifier.size(12.dp),
                            )
                        }
                        Text(
                            text = opt.label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                        )
                        if (!opt.badgeText.isNullOrBlank()) {
                            Surface(
                                color = if (isSelected) Brass400.copy(alpha = 0.24f)
                                else MaterialTheme.colorScheme.surfaceContainerHighest,
                                shape = RoundedCornerShape(999.dp),
                            ) {
                                Text(
                                    text = opt.badgeText,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) Brass400 else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Dedicated section card for a single bank / credit union / financial organization
 * (e.g. Diamond Credit Union vs. other linked institutions), with organization subtotals
 * and collapsible individual accounts inside.
 */
@Composable
fun FinancialOrganizationSectionCard(
    section: FinancialOrganizationSection,
    diamondOnlyMode: Boolean,
    privacyBlur: Boolean,
    onEditAccount: (FinancialAccountEntity) -> Unit,
    onToggleAccountInclude: (String, Boolean) -> Unit,
) {
    var expanded by remember(section.organizationKey) {
        mutableStateOf(section.isDiamondOrganization || section.countedAccountCount > 0)
    }

    val isOrgExcludedByDiamondGuardrail = diamondOnlyMode && !section.isDiamondOrganization
    val borderColor = when {
        section.isDiamondOrganization -> Emerald500.copy(alpha = 0.40f)
        isOrgExcludedByDiamondGuardrail -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isOrgExcludedByDiamondGuardrail) {
                MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.58f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, borderColor, RoundedCornerShape(22.dp)),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Organization Header Bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(
                                if (section.isDiamondOrganization) Emerald500.copy(alpha = 0.16f)
                                else MaterialTheme.colorScheme.surfaceContainerHigh
                            ),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AccountBalance,
                            contentDescription = null,
                            tint = if (section.isDiamondOrganization) Emerald500
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = section.organizationName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        val statusSub = when {
                            section.isDiamondOrganization ->
                                "💎 Primary Vault · ${section.countedAccountCount} of ${section.accounts.size} account(s) counted"
                            isOrgExcludedByDiamondGuardrail ->
                                "🚫 Excluded by Diamond-Only Filter · ${section.accounts.size} account(s)"
                            else ->
                                "${section.countedAccountCount} of ${section.accounts.size} account(s) included"
                        }
                        Text(
                            text = statusSub,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (section.isDiamondOrganization) Emerald500
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                Spacer(Modifier.width(8.dp))

                Column(horizontalAlignment = Alignment.End) {
                    val primaryDisplay = if (section.liquidCashSubtotal > 0.0 || section.debtSubtotal == 0.0) {
                        MoneyFormat.maskableWhole(section.liquidCashSubtotal, privacyBlur)
                    } else {
                        "-${MoneyFormat.maskableWhole(section.debtSubtotal, privacyBlur)}"
                    }
                    Text(
                        text = primaryDisplay,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = when {
                            isOrgExcludedByDiamondGuardrail -> MaterialTheme.colorScheme.outline
                            section.liquidCashSubtotal > 0.0 -> Emerald500
                            section.debtSubtotal > 0.0 -> CoralWarn
                            else -> MaterialTheme.colorScheme.onSurface
                        },
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (expanded) "Hide" else "Show (${section.accounts.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Icon(
                            imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                            contentDescription = if (expanded) "Collapse organization" else "Expand organization",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            // Organization Subtotals Strip (when organization holds multiple accounts or both cash & credit)
            if (section.accounts.size > 1 || (section.houseFundCashSubtotal > 0.0 && section.liquidCashSubtotal > 0.0) || (section.liquidCashSubtotal > 0.0 && section.debtSubtotal > 0.0)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = if (expanded) 10.dp else 14.dp),
                ) {
                    OrgMiniMetricPill(
                        label = "Cash",
                        value = MoneyFormat.maskableWhole(section.liquidCashSubtotal, privacyBlur),
                        modifier = Modifier.weight(1f),
                    )
                    if (section.houseFundCashSubtotal > 0.0) {
                        OrgMiniMetricPill(
                            label = "Home Savings",
                            value = MoneyFormat.maskableWhole(section.houseFundCashSubtotal, privacyBlur),
                            accentColor = Emerald500,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (section.debtSubtotal > 0.0) {
                        OrgMiniMetricPill(
                            label = "Owed",
                            value = "-${MoneyFormat.maskableWhole(section.debtSubtotal, privacyBlur)}",
                            accentColor = CoralWarn,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Collapsible Individual Account Rows inside this Organization
            AnimatedVisibility(visible = expanded) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                ) {
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    section.accounts.forEach { acct ->
                        val isCounted = HomeBuyerPowerTools.isAccountEligibleForMoney(acct, diamondOnlyMode)
                        val isDebt = acct.accountType == "CREDIT_CARD" || acct.accountType == "LOAN"
                        val isHouseVault = isCounted && (acct.accountType == "HOUSE_HYSA" || acct.includeInHouseFund)
                        val badgeColor = when {
                            !isCounted -> MaterialTheme.colorScheme.outline
                            isHouseVault -> Emerald500
                            isDebt -> CoralWarn
                            else -> MaterialTheme.colorScheme.primary
                        }

                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onEditAccount(acct) },
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 13.dp, vertical = 11.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(badgeColor.copy(alpha = 0.14f)),
                                        ) {
                                            Icon(
                                                imageVector = when {
                                                    isHouseVault -> Icons.Outlined.Savings
                                                    isDebt -> Icons.Outlined.CreditCard
                                                    else -> Icons.Outlined.AccountBalance
                                                },
                                                contentDescription = null,
                                                tint = badgeColor,
                                                modifier = Modifier.size(17.dp),
                                            )
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        Column {
                                            Text(
                                                text = buildString {
                                                    append(acct.accountName)
                                                    if (acct.maskLast4.isNotBlank()) append(" ••${acct.maskLast4}")
                                                },
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                            Text(
                                                text = buildString {
                                                    append(shortAccountTypeLabel(acct.accountType))
                                                    if (acct.aprPercent > 0.0) {
                                                        append(if (isDebt) " · ${acct.aprPercent}% APR" else " · ${acct.aprPercent}% APY")
                                                    }
                                                    if (acct.lastSyncedLabel.isNotBlank()) {
                                                        append(" · ${acct.lastSyncedLabel}")
                                                    }
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }

                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = (if (isDebt) "-" else "") + MoneyFormat.maskableWhole(acct.currentBalance, privacyBlur),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = when {
                                            !isCounted -> MaterialTheme.colorScheme.outline
                                            isDebt -> CoralWarn
                                            isHouseVault -> Emerald500
                                            else -> MaterialTheme.colorScheme.onSurface
                                        },
                                    )
                                }

                                if (!diamondOnlyMode || acct.isDiamondAccount()) {
                                    Spacer(Modifier.height(6.dp))
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(
                                            text = if (isHouseVault) "🏠 Home Down-Payment Fund"
                                            else if (isCounted) "Counted in Budget & Cash"
                                            else "Excluded Sub-Account",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isCounted) Emerald500 else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        FilterChip(
                                            selected = acct.includeInBudgetAndCash,
                                            onClick = {
                                                onToggleAccountInclude(acct.id, !acct.includeInBudgetAndCash)
                                            },
                                            label = {
                                                Text(
                                                    text = if (acct.includeInBudgetAndCash) "Included ✓" else "Include",
                                                    style = MaterialTheme.typography.labelSmall,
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
        }
    }
}

/**
 * Dedicated Checkbook section card for a single merchant / biller / organization,
 * keeping each organization's monthly transactions separated cleanly.
 */
@Composable
fun CheckbookOrganizationSectionCard(
    section: CheckbookOrganizationSection,
    privacyBlur: Boolean,
    onClickEntry: (CheckbookLedgerEntry) -> Unit,
    onDeleteEntry: (CheckbookLedgerEntry) -> Unit,
) {
    var expanded by remember(section.organizationKey) { mutableStateOf(false) }

    val primaryTotalLabel = when {
        section.totalMoneyOut > 0.0 -> "-${MoneyFormat.maskableCents(section.totalMoneyOut, privacyBlur)}"
        section.totalHomeSetAside > 0.0 -> "Home +${MoneyFormat.maskableCents(section.totalHomeSetAside, privacyBlur)}"
        else -> "+${MoneyFormat.maskableCents(section.totalMoneyIn, privacyBlur)}"
    }
    val primaryColor = when {
        section.totalMoneyOut > 0.0 -> MaterialTheme.colorScheme.onSurface
        section.totalHomeSetAside > 0.0 -> Brass500
        else -> Emerald500
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 16.dp, vertical = 13.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Storefront,
                            contentDescription = null,
                            tint = Emerald500,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = section.organizationName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${section.categoryLabel} · ${section.transactionCount} transaction(s)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Spacer(Modifier.width(10.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = primaryTotalLabel,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = primaryColor,
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = if (expanded) "Collapse" else "Expand",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 13.dp),
                ) {
                    HorizontalDivider(thickness = 0.5.dp)
                    section.entries.forEach { entry ->
                        val tx = entry.transaction
                        val sign = if (tx.type == "INCOME") "+" else "-"
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(13.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(13.dp))
                                .clickable { onClickEntry(entry) },
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${tx.dateIso} · ${entry.sourceBadge}" +
                                            if (!tx.isCleared) " · Pending" else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    if (tx.note.isNotBlank()) {
                                        Text(
                                            text = tx.note,
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                Text(
                                    text = "$sign${MoneyFormat.maskableCents(tx.amount, privacyBlur)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                                IconButton(
                                    onClick = { onDeleteEntry(entry) },
                                    modifier = Modifier.size(30.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Delete",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp),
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

/**
 * Clean section header banner used to separate Needs, Wants, and Debt envelopes on Budget.
 */
@Composable
fun CategorySectionGroupHeader(
    title: String,
    subtitle: String,
    spentDollars: Double,
    limitDollars: Double,
    privacyBlur: Boolean,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = "${MoneyFormat.maskableWhole(spentDollars, privacyBlur)} / ${MoneyFormat.maskableWhole(limitDollars, privacyBlur)}",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (limitDollars > 0 && spentDollars > limitDollars) CoralWarn else Emerald500,
            )
        }
    }
}

@Composable
private fun OrgMiniMetricPill(
    label: String,
    value: String,
    accentColor: Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(11.dp),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = accentColor,
            )
        }
    }
}

private fun shortAccountTypeLabel(type: String): String = when (type) {
    "CHECKING" -> "Checking"
    "HOUSE_HYSA" -> "Home HYSA"
    "EMERGENCY_SAVINGS" -> "Emergency Savings"
    "SAVINGS" -> "Savings"
    "CREDIT_CARD" -> "Credit Card"
    "LOAN" -> "Loan"
    else -> type
}
