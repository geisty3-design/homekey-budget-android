package com.geist.homekey.ui.screens

import android.Manifest
import android.accounts.Account
import android.accounts.AccountManager
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.geist.homekey.data.GoogleSyncAccountEntity
import com.geist.homekey.network.FinancialGmailItem
import com.geist.homekey.network.HomeKeyCalendarEvent
import com.geist.homekey.ui.HomeKeyUiState
import com.geist.homekey.ui.HomeKeyViewModel
import com.geist.homekey.ui.theme.AmberWarn
import com.geist.homekey.ui.theme.Brass500
import com.geist.homekey.ui.theme.CoralWarn
import com.geist.homekey.ui.theme.Emerald500
import com.geist.homekey.ui.theme.Emerald950
import com.geist.homekey.ui.theme.MoneyFormat
import java.time.LocalDate

private tailrec fun Context.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GoogleHubSheet(
    state: HomeKeyUiState,
    viewModel: HomeKeyViewModel,
    initialSubTab: String = "accounts",
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val hub = state.googleHubState

    var subTab by remember { mutableStateOf(initialSubTab) }
    var manualEmailInput by remember { mutableStateOf("") }
    var selectedGmailAccountFilter by remember { mutableStateOf("ALL") }
    var calendarTagFilter by remember { mutableStateOf("ALL") }
    var showAddCalendarEventDialog by remember { mutableStateOf(false) }

    val preferredCalendarId = state.settings["preferredGoogleCalendarId"]?.toLongOrNull()
    val writableCalendars = remember(hub.pixelCalendars) {
        hub.pixelCalendars.filter { it.canWrite }
    }
    var selectedTargetCalId by remember(writableCalendars, preferredCalendarId) {
        mutableStateOf(
            preferredCalendarId
                ?: writableCalendars.firstOrNull { it.isPrimary }?.id
                ?: writableCalendars.firstOrNull()?.id
        )
    }

    LaunchedEffect(Unit) {
        viewModel.refreshGoogleCalendarAndGmail(silent = true, includeRemoteApis = true)
    }

    val pixelAccountPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val pickedEmail = res.data?.getStringExtra(AccountManager.KEY_ACCOUNT_NAME)?.trim().orEmpty()
            val act = context.findHostActivity()
            if (pickedEmail.isNotBlank() && act != null) {
                viewModel.authorizePixelGoogleAccount(act, pickedEmail)
            }
        }
    }

    val calendarPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshGoogleCalendarAndGmail(silent = false, includeRemoteApis = true)
    }

    fun launchPixelAccountChooser(hintEmail: String? = null) {
        val pickerIntent = AccountManager.newChooseAccountIntent(
            hintEmail?.takeIf { it.isNotBlank() }?.let { Account(it, "com.google") },
            null,
            arrayOf("com.google"),
            null,
            null,
            null,
            null,
        )
        pixelAccountPickerLauncher.launch(pickerIntent)
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Gmail Accounts & Google Calendar",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = "${state.googleAccounts.size} Gmail/Google account(s) · ${hub.pixelCalendars.size} Google Calendar(s)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                FilledTonalButton(
                    onClick = { viewModel.refreshGoogleCalendarAndGmail(silent = false, includeRemoteApis = true) },
                    enabled = !hub.isSyncing,
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = "Sync", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(if (hub.isSyncing) "Syncing..." else "Sync All")
                }
            }

            if (hub.isSyncing) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            if (hub.statusMessage.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = hub.statusMessage,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }

            // Sub-tab switcher: Accounts | Google Calendar | Multi-Inbox Gmail
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                listOf(
                    "accounts" to "Accounts (${state.googleAccounts.size})",
                    "calendar" to "Calendar (${hub.calendarEvents.size})",
                    "gmail" to "Gmail (${hub.gmailFeed.size})",
                ).forEach { (key, label) ->
                    FilterChip(
                        selected = subTab == key,
                        onClick = { subTab = key },
                        label = { Text(label, fontWeight = if (subTab == key) FontWeight.Bold else FontWeight.Normal) },
                    )
                }
            }

            // ================================================================
            // SUB-TAB 1: LINK MULTIPLE GMAIL & GOOGLE ACCOUNTS
            // ================================================================
            if (subTab == "accounts") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(16.dp),
                    ) {
                        Text(
                            text = "Link Your Pixel Gmail & Google Calendar Accounts",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Add multiple Gmail accounts (personal, bills, family/spouse, work). HomeKey scans enabled Gmail inboxes for bank alerts, bills & mortgage emails, and unifies your Google Calendars.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        Button(
                            onClick = { launchPixelAccountChooser() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Emerald500,
                                contentColor = Color.White,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Outlined.AccountCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "+ Link Pixel Gmail / Google Account",
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    calendarPermissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.READ_CALENDAR,
                                            Manifest.permission.WRITE_CALENDAR,
                                        )
                                    )
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Outlined.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    if (hub.hasCalendarReadPerm && hub.hasCalendarWritePerm) {
                                        "Calendar Access ✓"
                                    } else {
                                        "Enable Calendar"
                                    }
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    viewModel.startBrowserGoogleOAuth(
                                        context = context,
                                        loginHintEmail = manualEmailInput.takeIf { it.isNotBlank() },
                                    )
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Outlined.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Browser OAuth")
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            OutlinedTextField(
                                value = manualEmailInput,
                                onValueChange = { manualEmailInput = it },
                                label = { Text("Or type Gmail address") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            FilledTonalButton(
                                onClick = {
                                    val act = context.findHostActivity()
                                    if (act != null && manualEmailInput.isNotBlank()) {
                                        viewModel.authorizePixelGoogleAccount(act, manualEmailInput)
                                        manualEmailInput = ""
                                    }
                                },
                                enabled = manualEmailInput.contains("@"),
                            ) {
                                Text("Authorize")
                            }
                        }
                    }
                }

                if (state.googleAccounts.isEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "No Gmail accounts linked yet — tap '+ Link Pixel Gmail / Google Account' above to pick your signed-in Gmail accounts in 1 tap.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(14.dp),
                        )
                    }
                } else {
                    state.googleAccounts.forEach { acc ->
                        LinkedGoogleAccountCard(
                            account = acc,
                            onCycleRole = { viewModel.cycleGoogleAccountRole(acc.email) },
                            onToggleService = { svc, on -> viewModel.toggleGoogleAccountService(acc.email, svc, on) },
                            onReAuthorize = {
                                val act = context.findHostActivity()
                                if (act != null) {
                                    viewModel.authorizePixelGoogleAccount(act, acc.email, acc.roleLabel)
                                } else {
                                    viewModel.startBrowserGoogleOAuth(context, acc.email)
                                }
                            },
                            onRemove = { viewModel.removeGoogleAccount(acc.email) },
                        )
                    }
                }
            }

            // ================================================================
            // SUB-TAB 2: TWO-WAY GOOGLE CALENDAR HUB
            // ================================================================
            if (subTab == "calendar") {
                if (!hub.hasCalendarReadPerm) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Brass500.copy(alpha = 0.16f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(16.dp),
                        ) {
                            Text(
                                text = "Grant Pixel Google Calendar Permission",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Allow HomeKey to read all visible Google Calendars on your Pixel 10 Pro XL and push bill due dates, House HYSA transfers, and projected house-buying milestones.",
                                style = MaterialTheme.typography.bodySmall,
                            )
                            Button(
                                onClick = {
                                    calendarPermissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.READ_CALENDAR,
                                            Manifest.permission.WRITE_CALENDAR,
                                        )
                                    )
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(Icons.Outlined.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Allow Google Calendar Read & Write")
                            }
                        }
                    }
                }

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(16.dp),
                    ) {
                        Text(
                            text = "2-Way Budget & House Milestone Sync",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        if (writableCalendars.isNotEmpty()) {
                            Text(
                                text = "Destination Google Calendar for reminders:",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                writableCalendars.take(6).forEach { cal ->
                                    FilterChip(
                                        selected = selectedTargetCalId == cal.id,
                                        onClick = {
                                            selectedTargetCalId = cal.id
                                            viewModel.saveSetting("preferredGoogleCalendarId", cal.id.toString())
                                        },
                                        label = {
                                            Text("${cal.displayName} (${cal.accountEmail.substringBefore("@")})")
                                        },
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = {
                                viewModel.pushBudgetAndMilestonesToGoogleCalendar(selectedTargetCalId)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Emerald500,
                                contentColor = Color.White,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Outlined.EventAvailable, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Push Bills, HYSA Sweep & Keys Date to Calendar")
                        }

                        OutlinedButton(
                            onClick = { showAddCalendarEventDialog = true },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("+ Add Open House / Lender / Bill Event")
                        }
                    }
                }

                // Filter upcoming calendar events
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(
                        "ALL" to "All (${hub.calendarEvents.size})",
                        "HOUSE" to "House",
                        "BILL" to "Bills",
                        "SPEND_HEADS_UP" to "Spend Heads-Up",
                        "PAYDAY" to "Paydays",
                    ).forEach { (tag, label) ->
                        FilterChip(
                            selected = calendarTagFilter == tag,
                            onClick = { calendarTagFilter = tag },
                            label = { Text(label) },
                        )
                    }
                }

                val filteredEvents = remember(hub.calendarEvents, calendarTagFilter) {
                    if (calendarTagFilter == "ALL") hub.calendarEvents
                    else hub.calendarEvents.filter { it.budgetTag == calendarTagFilter }
                }

                if (filteredEvents.isEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = if (!hub.hasCalendarReadPerm) {
                                "Tap 'Allow Google Calendar Read & Write' above to load your upcoming schedule."
                            } else {
                                "No matching upcoming events in this filter."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(14.dp),
                        )
                    }
                } else {
                    filteredEvents.take(35).forEach { ev ->
                        CalendarEventRowCard(ev)
                    }
                }
            }

            // ================================================================
            // SUB-TAB 3: UNIFIED MULTI-ACCOUNT GMAIL FINANCIAL INBOX
            // ================================================================
            if (subTab == "gmail") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(16.dp),
                    ) {
                        Text(
                            text = "Multi-Account Financial & House Gmail Scanner",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Scans every linked Gmail account (last 45 days) for bank/card purchase alerts, direct-deposit paychecks, utility/credit-card bills, subscriptions, and mortgage/realtor updates.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Button(
                                onClick = { viewModel.refreshGoogleCalendarAndGmail(silent = false, includeRemoteApis = true) },
                                enabled = !hub.isSyncing,
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Outlined.Email, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Scan All Gmail Accounts")
                            }
                            FilledTonalButton(
                                onClick = { launchPixelAccountChooser() },
                            ) {
                                Text("+ Add Gmail")
                            }
                        }
                    }
                }

                if (state.googleAccounts.size > 1) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = selectedGmailAccountFilter == "ALL",
                            onClick = { selectedGmailAccountFilter = "ALL" },
                            label = { Text("All Inboxes (${hub.gmailFeed.size})") },
                        )
                        state.googleAccounts.forEach { acc ->
                            FilterChip(
                                selected = selectedGmailAccountFilter.equals(acc.email, ignoreCase = true),
                                onClick = { selectedGmailAccountFilter = acc.email },
                                label = { Text(acc.email.substringBefore("@")) },
                            )
                        }
                    }
                }

                val visibleGmail = remember(hub.gmailFeed, selectedGmailAccountFilter) {
                    if (selectedGmailAccountFilter == "ALL") hub.gmailFeed
                    else hub.gmailFeed.filter { it.accountEmail.equals(selectedGmailAccountFilter, ignoreCase = true) }
                }

                if (visibleGmail.isEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = if (state.googleAccounts.isEmpty()) {
                                "Link one or more Gmail accounts in the Accounts tab first, then tap 'Scan All Gmail Accounts'."
                            } else {
                                "Tap 'Scan All Gmail Accounts' above to fetch recent purchase receipts, bills & mortgage emails."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(14.dp),
                        )
                    }
                } else {
                    visibleGmail.take(35).forEach { msg ->
                        FinancialGmailCard(
                            item = msg,
                            onLogTransaction = { viewModel.logGmailItemToBudget(msg, saveAsRecurringBill = false) },
                            onSaveAsBill = { viewModel.logGmailItemToBudget(msg, saveAsRecurringBill = true) },
                        )
                    }
                }
            }

            Spacer(Modifier.height(28.dp))
        }
    }

    if (showAddCalendarEventDialog) {
        AddCustomGoogleCalendarEventDialog(
            onDismiss = { showAddCalendarEventDialog = false },
            onSave = { title, desc, dateIso, time24 ->
                viewModel.addCustomEventToGoogleCalendar(
                    title = title,
                    description = desc,
                    dateIso = dateIso,
                    startTime24 = time24,
                    targetCalendarIdOverride = selectedTargetCalId,
                )
                showAddCalendarEventDialog = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LinkedGoogleAccountCard(
    account: GoogleSyncAccountEntity,
    onCycleRole: () -> Unit,
    onToggleService: (String, Boolean) -> Unit,
    onReAuthorize: () -> Unit,
    onRemove: () -> Unit,
) {
    val hasApiToken = account.accessToken.isNotBlank()
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(14.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = account.email,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = if (hasApiToken) {
                            "Gmail + Calendar + Drive Authorized"
                        } else {
                            "Local Pixel Calendar Active · Tap Re-Auth for Gmail Inbox"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (hasApiToken) Emerald500 else AmberWarn,
                    )
                }
                FilterChip(
                    selected = true,
                    onClick = onCycleRole,
                    label = { Text(account.roleLabel) },
                )
                IconButton(onClick = onRemove) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Unlink account",
                        tint = CoralWarn,
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = account.syncGmail,
                    onClick = { onToggleService("gmail", !account.syncGmail) },
                    label = { Text("Gmail") },
                )
                FilterChip(
                    selected = account.syncCalendar,
                    onClick = { onToggleService("calendar", !account.syncCalendar) },
                    label = { Text("Calendar") },
                )
                FilterChip(
                    selected = account.autoSyncEnabled,
                    onClick = { onToggleService("drive", !account.autoSyncEnabled) },
                    label = { Text("Drive Backup") },
                )
                TextButton(onClick = onReAuthorize) {
                    Text(if (hasApiToken) "Refresh Token" else "Authorize Gmail")
                }
            }
        }
    }
}

@Composable
private fun CalendarEventRowCard(event: HomeKeyCalendarEvent) {
    val badgeInfo = when (event.budgetTag) {
        "HOUSE" -> "HOUSE" to Emerald500
        "BILL" -> "BILL DUE" to CoralWarn
        "PAYDAY" -> "PAYDAY" to Emerald500
        "SPEND_HEADS_UP" -> "SPEND HEADS-UP" to Brass500
        else -> "CALENDAR" to MaterialTheme.colorScheme.outline
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(12.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        color = badgeInfo.second.copy(alpha = 0.18f),
                        shape = CircleShape,
                    ) {
                        Text(
                            text = badgeInfo.first,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (badgeInfo.second == Brass500) Emerald950 else badgeInfo.second,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                    Text(
                        text = "${event.dateIso} · ${event.timeLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = event.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "${event.calendarName} · ${event.accountEmail.substringBefore("@")}" +
                        (if (event.location.isNotBlank()) " · ${event.location}" else ""),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (event.estimatedAmount != null) {
                Text(
                    text = MoneyFormat.wholeDollars(event.estimatedAmount),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = badgeInfo.second,
                )
            }
        }
    }
}

@Composable
private fun FinancialGmailCard(
    item: FinancialGmailItem,
    onLogTransaction: () -> Unit,
    onSaveAsBill: () -> Unit,
) {
    val labelText = when (item.categoryType) {
        "HOUSE_MORTGAGE" -> "HOUSE / MORTGAGE"
        "BILL_DUE" -> "BILL / STATEMENT"
        "INCOME" -> "INCOME / DEPOSIT"
        "SUBSCRIPTION" -> "SUBSCRIPTION"
        "PURCHASE" -> "PURCHASE ALERT"
        else -> "FINANCE EMAIL"
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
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
                Text(
                    text = "$labelText · ${item.accountEmail.substringBefore("@")} · ${item.dateLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Emerald500,
                    fontWeight = FontWeight.Bold,
                )
                if (item.detectedAmount != null) {
                    Text(
                        text = MoneyFormat.dollars(item.detectedAmount),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
            }
            Text(
                text = item.subject,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
            )
            if (item.from.isNotBlank()) {
                Text(
                    text = "From: ${item.from}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (item.snippet.isNotBlank()) {
                Text(
                    text = item.snippet,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                )
            }

            if (item.detectedAmount != null) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    FilledTonalButton(
                        onClick = onLogTransaction,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(if (item.categoryType == "INCOME") "+ Log Income" else "+ Log to Budget")
                    }
                    if (item.categoryType == "BILL_DUE" || item.categoryType == "SUBSCRIPTION") {
                        OutlinedButton(
                            onClick = onSaveAsBill,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("+ Save Monthly Bill")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddCustomGoogleCalendarEventDialog(
    onDismiss: () -> Unit,
    onSave: (title: String, description: String, dateIso: String, startTime24: String) -> Unit,
) {
    var title by remember { mutableStateOf("🏡 Open House / Mortgage Check-In") }
    var notes by remember { mutableStateOf("HomeKey Budget house-hunting & budget milestone") }
    var dateIso by remember { mutableStateOf(LocalDate.now().plusDays(3).toString()) }
    var time24 by remember { mutableStateOf("10:00") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Event to Google Calendar", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Event Title (include \$amount for Spend Heads-Up)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = dateIso,
                    onValueChange = { dateIso = it },
                    label = { Text("Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = time24,
                    onValueChange = { time24 = it },
                    label = { Text("Start Time (24h HH:MM)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes") },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, notes, dateIso, time24) },
                enabled = title.isNotBlank() && dateIso.length >= 10,
            ) {
                Text("Add to Google Calendar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
