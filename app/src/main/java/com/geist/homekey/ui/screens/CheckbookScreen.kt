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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.geist.homekey.R
import com.geist.homekey.domain.CheckbookLedgerEntry
import com.geist.homekey.domain.SpendingDestinationSlice
import com.geist.homekey.ui.HomeKeyUiState
import com.geist.homekey.ui.HomeKeyViewModel
import com.geist.homekey.ui.components.PhotoHeroCard
import com.geist.homekey.ui.theme.Brass400
import com.geist.homekey.ui.theme.CoralWarn
import com.geist.homekey.ui.theme.Emerald500
import com.geist.homekey.ui.theme.MoneyFormat
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun CheckbookScreen(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
    onOpenQuickLog: (String) -> Unit,
) {
    val report = state.checkbookReport
    val privacyBlur = state.settings["privacyBlurEnabled"] == "true"

    var breakdownMode by remember { mutableStateOf("CATEGORIES") }
    var filterMode by remember { mutableStateOf("ALL") }
    var searchQuery by remember { mutableStateOf("") }

    val formattedMonth = remember(state.selectedMonthKey) {
        runCatching {
            YearMonth.parse(state.selectedMonthKey).format(DateTimeFormatter.ofPattern("MMMM yyyy"))
        }.getOrDefault(state.selectedMonthKey)
    }

    val visibleEntries = remember(report.entries, filterMode, searchQuery) {
        val q = searchQuery.trim().lowercase(Locale.US)
        report.entries.filter { entry ->
            val typeOk = when (filterMode) {
                "OUT" -> entry.transaction.type == "EXPENSE"
                "IN" -> entry.transaction.type == "INCOME"
                "HOME" -> entry.transaction.type == "HOUSE_DEPOSIT"
                else -> true
            }
            val searchOk = if (q.isEmpty()) true else {
                entry.displayTitle.lowercase(Locale.US).contains(q) ||
                    entry.categoryLabel.lowercase(Locale.US).contains(q) ||
                    entry.transaction.note.lowercase(Locale.US).contains(q) ||
                    entry.sourceBadge.lowercase(Locale.US).contains(q)
            }
            typeOk && searchOk
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        // 1. Month Switcher
        item {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                IconButton(onClick = { viewModel.shiftSelectedMonth(-1) }) {
                    Icon(Icons.Outlined.ChevronLeft, contentDescription = "Previous Month")
                }
                Text(
                    text = formattedMonth,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                IconButton(onClick = { viewModel.shiftSelectedMonth(1) }) {
                    Icon(Icons.Outlined.ChevronRight, contentDescription = "Next Month")
                }
            }
        }

        // 2. Checkbook Balance & Monthly Cash-Flow Hero Card
        item {
            PhotoHeroCard(
                imageRes = R.drawable.photo_hero_budget,
                contentDescription = "Checkbook and monthly cash flow",
                scrimTopAlpha = 0.44f,
                scrimBottomAlpha = 0.91f,
            ) {
                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp)) {
                    Text(
                        text = if (report.hasLinkedCheckingBalance) "CHECKING BALANCE" else "REGISTER BALANCE",
                        style = MaterialTheme.typography.labelMedium,
                        color = Brass400,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = MoneyFormat.maskableCents(report.currentCheckingBalance, privacyBlur),
                        style = MaterialTheme.typography.displaySmall,
                        color = Color.White,
                    )

                    Spacer(Modifier.height(16.dp))

                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column {
                            Text("MONEY IN", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.72f))
                            Text(
                                text = "+${MoneyFormat.maskableWhole(report.monthMoneyIn, privacyBlur)}",
                                style = MaterialTheme.typography.titleSmall,
                                color = Color(0xFF86EFAC),
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Column {
                            Text("MONEY OUT", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.72f))
                            Text(
                                text = "-${MoneyFormat.maskableWhole(report.monthMoneyOut, privacyBlur)}",
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("SET ASIDE", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.72f))
                            Text(
                                text = MoneyFormat.maskableWhole(report.monthSetAsideForHome, privacyBlur),
                                style = MaterialTheme.typography.titleSmall,
                                color = Brass400,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }

        // 3. "Where Your Money Goes" Automatic Breakdown Card
        item {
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
                        Text(
                            text = "Where Your Money Goes",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = breakdownMode == "CATEGORIES",
                                onClick = { breakdownMode = "CATEGORIES" },
                                label = { Text("Categories") },
                            )
                            FilterChip(
                                selected = breakdownMode == "MERCHANTS",
                                onClick = { breakdownMode = "MERCHANTS" },
                                label = { Text("Top Places") },
                            )
                        }
                    }

                    val slices: List<SpendingDestinationSlice> =
                        if (breakdownMode == "CATEGORIES") report.topCategories else report.topMerchants

                    if (slices.isEmpty()) {
                        Text(
                            text = "Spending breakdown appears automatically as transactions sync or get logged.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        slices.forEach { slice ->
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Text(
                                            text = slice.label,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "· ${slice.transactionCount}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Text(
                                        text = "${MoneyFormat.maskableWhole(slice.amount, privacyBlur)}  (${slice.sharePercent}%)",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { slice.shareFraction },
                                    color = Emerald500,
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

        // 4. Checkbook Register Header, Search & Filters
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Checkbook Log (${visibleEntries.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    TextButton(onClick = { onOpenQuickLog("EXPENSE") }) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add Entry")
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search place, category, check #, or memo") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "ALL" to "All",
                        "OUT" to "Money Out",
                        "IN" to "Money In",
                        "HOME" to "Set Aside",
                    ).forEach { (k, label) ->
                        FilterChip(
                            selected = filterMode == k,
                            onClick = { filterMode = k },
                            label = { Text(label) },
                        )
                    }
                }
            }
        }

        // 5. Checkbook Register Rows with Running Balance
        if (visibleEntries.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "No entries in $formattedMonth yet. Sync your Diamond account or tap Add Entry to start your checkbook log.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(18.dp),
                    )
                }
            }
        } else {
            items(visibleEntries, key = { it.transaction.id }) { entry ->
                CheckbookLedgerRow(
                    entry = entry,
                    privacyBlur = privacyBlur,
                    onDelete = { viewModel.deleteTransaction(entry.transaction) },
                )
            }
        }

        item { Spacer(Modifier.height(88.dp)) }
    }
}

@Composable
private fun CheckbookLedgerRow(
    entry: CheckbookLedgerEntry,
    privacyBlur: Boolean,
    onDelete: () -> Unit,
) {
    val tx = entry.transaction
    val isCredit = tx.type == "INCOME"
    val isHome = tx.type == "HOUSE_DEPOSIT"

    val amountColor = when {
        isCredit -> Emerald500
        isHome -> Brass400
        else -> MaterialTheme.colorScheme.onSurface
    }
    val signPrefix = when {
        isCredit -> "+"
        else -> "-"
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = entry.displayTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Spacer(Modifier.width(6.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(999.dp),
                    ) {
                        Text(
                            text = entry.sourceBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        )
                    }
                }
                Spacer(Modifier.height(3.dp))
                val metaParts = buildList {
                    add(tx.dateIso)
                    add(entry.categoryLabel)
                    if (entry.accountBadge.isNotBlank()) add(entry.accountBadge)
                    if (tx.note.isNotBlank()) add(tx.note)
                }
                Text(
                    text = metaParts.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(Modifier.width(10.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "$signPrefix${MoneyFormat.maskableCents(tx.amount, privacyBlur)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = amountColor,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(2.dp))
                HorizontalDivider(modifier = Modifier.width(64.dp), thickness = 0.5.dp)
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Bal ${MoneyFormat.maskableCents(entry.runningBalanceAfter, privacyBlur)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(32.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Delete entry",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                    modifier = Modifier.size(17.dp),
                )
            }
        }
    }
}
