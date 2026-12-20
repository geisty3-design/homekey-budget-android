package com.geist.homekey.network

import android.Manifest
import android.accounts.AccountManager
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import com.geist.homekey.data.BudgetTransactionEntity
import com.geist.homekey.data.GoogleSyncAccountEntity
import com.geist.homekey.data.HouseGoalEntity
import com.geist.homekey.data.RecurringBillEntity
import com.geist.homekey.domain.CashToCloseBreakdown
import com.geist.homekey.domain.SavingsTimelineProjection
import com.geist.homekey.domain.TransactionClassifier
import com.geist.homekey.ui.theme.MoneyFormat
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

data class PixelCalendarInfo(
    val id: Long,
    val accountEmail: String,
    val displayName: String,
    val colorInt: Int,
    val isPrimary: Boolean,
    val canWrite: Boolean,
    val ownerAccount: String = "",
)

data class HomeKeyCalendarEvent(
    val id: String,
    val accountEmail: String,
    val calendarName: String,
    val title: String,
    val startMillis: Long,
    val endMillis: Long,
    val dateIso: String,
    val timeLabel: String,
    val allDay: Boolean = false,
    val location: String = "",
    val source: String = "pixel", // pixel | oauth
    val budgetTag: String = "GENERAL", // HOUSE | BILL | PAYDAY | SPEND_HEADS_UP | GENERAL
    val estimatedAmount: Double? = null,
    val homeKeySyncKey: String = "",
)

data class FinancialGmailItem(
    val id: String,
    val accountEmail: String,
    val subject: String,
    val from: String,
    val snippet: String,
    val dateIso: String,
    val dateLabel: String,
    val detectedAmount: Double?,
    val categoryType: String, // PURCHASE | BILL_DUE | INCOME | HOUSE_MORTGAGE | SUBSCRIPTION | FINANCE_NOTE
)

data class ScheduledCalendarPayload(
    val syncKey: String,
    val title: String,
    val description: String,
    val dateIso: String,
    val startTime24: String,
    val endTime24: String,
    val reminderMinutesBefore: Int,
)

data class GmailScanAccountResult(
    val inboxItems: List<FinancialGmailItem>,
    val autoTransactions: List<BudgetTransactionEntity>,
)

object GoogleWorkspaceBridge {

    private val timeFmt = DateTimeFormatter.ofPattern("h:mm a")
    private val shortDateFmt = DateTimeFormatter.ofPattern("MMM d", Locale.US)
    private val homeKeyTagRegex = Regex("""\[HOMEKEY_ID:([^\]]+)]""")
    private val dollarRegex = Regex("""\$\s*([0-9]{1,3}(?:,[0-9]{3})*(?:\.[0-9]{1,2})?)""")

    fun extractHomeKeySyncKey(description: String?): String =
        if (description.isNullOrBlank()) "" else homeKeyTagRegex.find(description)?.groupValues?.getOrNull(1).orEmpty()

    fun extractDollarAmount(text: String): Double? {
        val raw = dollarRegex.find(text)?.groupValues?.getOrNull(1)?.replace(",", "") ?: return null
        return raw.toDoubleOrNull()?.takeIf { it > 0.0 }
    }

    fun hasCalendarReadPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

    fun hasCalendarWritePermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CALENDAR) == PackageManager.PERMISSION_GRANTED

    fun discoverSignedInDeviceGoogleEmails(context: Context): List<String> =
        runCatching {
            AccountManager.get(context).getAccountsByType("com.google")
                .mapNotNull { it.name?.trim()?.takeIf { e -> e.isNotBlank() } }
                .distinct()
        }.getOrDefault(emptyList())

    /**
     * Classifies a Google Calendar event by how it impacts the user's budget & house-buying plan.
     */
    fun classifyCalendarEventForBudget(title: String, description: String = ""): Pair<String, Double?> {
        val combined = "$title $description"
        val upper = combined.uppercase(Locale.US)
        val amt = extractDollarAmount(combined)

        val tag = when {
            upper.contains("[HOMEKEY_ID:") && upper.contains("HOUSE") -> "HOUSE"
            upper.contains("OPEN HOUSE") || upper.contains("MORTGAGE") || upper.contains("LENDER") ||
                upper.contains("PRE-APPROVAL") || upper.contains("PREAPPROVAL") || upper.contains("REALTOR") ||
                upper.contains("HOME INSPECTION") || upper.contains("CLOSING") || upper.contains("ESCROW") ||
                upper.contains("HOUSE FUND") || upper.contains("HOUSE HYSA") || upper.contains("DOWN PAYMENT") -> "HOUSE"
            upper.contains("BILL") || upper.contains("RENT") || upper.contains("DUE") ||
                upper.contains("AUTOPAY") || upper.contains("PAYMENT") || upper.contains("INSURANCE") ||
                upper.contains("UTILITY") || upper.contains("ELECTRIC") -> "BILL"
            upper.contains("PAYDAY") || upper.contains("PAYCHECK") || upper.contains("PAYROLL") ||
                upper.contains("DIRECT DEPOSIT") -> "PAYDAY"
            upper.contains("DINNER") || upper.contains("BRUNCH") || upper.contains("FLIGHT") ||
                upper.contains("HOTEL") || upper.contains("VACATION") || upper.contains("TRIP") ||
                upper.contains("CONCERT") || upper.contains("WEDDING") || upper.contains("BIRTHDAY") ||
                upper.contains("PARTY") || upper.contains("TICKETS") || upper.contains("AIRBNB") -> "SPEND_HEADS_UP"
            else -> "GENERAL"
        }
        return tag to amt
    }

    /**
     * Classifies a Gmail financial/house message for the unified multi-inbox Gmail feed.
     */
    fun classifyFinancialGmailThread(subject: String, from: String, snippet: String): Pair<String, Double?> {
        val combined = "$subject $from $snippet"
        val upper = combined.uppercase(Locale.US)
        val amt = extractDollarAmount("$subject $snippet")

        val cat = when {
            upper.contains("MORTGAGE") || upper.contains("PRE-APPROVAL") || upper.contains("PREAPPROVAL") ||
                upper.contains("ESCROW") || upper.contains("CLOSING") || upper.contains("REALTOR") ||
                upper.contains("ZILLOW") || upper.contains("REDFIN") || upper.contains("HIGH-YIELD") ||
                upper.contains("APY") -> "HOUSE_MORTGAGE"
            upper.contains("DIRECT DEPOSIT") || upper.contains("PAYROLL") || upper.contains("PAYCHECK") ||
                upper.contains("YOU RECEIVED") -> "INCOME"
            upper.contains("STATEMENT IS READY") || upper.contains("PAYMENT DUE") || upper.contains("BILL IS READY") ||
                upper.contains("AUTOPAY") || upper.contains("UPCOMING PAYMENT") || upper.contains("MINIMUM PAYMENT") -> "BILL_DUE"
            upper.contains("SUBSCRIPTION") || upper.contains("RENEWAL") || upper.contains("MEMBERSHIP") ||
                upper.contains("NETFLIX") || upper.contains("SPOTIFY") || upper.contains("YOUTUBE") ||
                upper.contains("APPLE.COM/BILL") || upper.contains("GOOGLE PLAY") -> "SUBSCRIPTION"
            amt != null && (upper.contains("PURCHASE") || upper.contains("TRANSACTION") ||
                upper.contains("CHARGED") || upper.contains("RECEIPT") || upper.contains("ORDER")) -> "PURCHASE"
            else -> "FINANCE_NOTE"
        }
        return cat to amt
    }

    // =========================================================================
    // 1. Native Pixel Google Calendar Provider (CalendarContract — Offline & Online)
    // =========================================================================

    fun readPixelGoogleCalendars(
        context: Context,
        enabledAccountEmails: Set<String> = emptySet(),
    ): List<PixelCalendarInfo> {
        if (!hasCalendarReadPermission(context)) return emptyList()

        val projection = arrayOf(
            CalendarContract.Calendars._ID,
            CalendarContract.Calendars.ACCOUNT_NAME,
            CalendarContract.Calendars.ACCOUNT_TYPE,
            CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
            CalendarContract.Calendars.CALENDAR_COLOR,
            CalendarContract.Calendars.IS_PRIMARY,
            CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL,
            CalendarContract.Calendars.VISIBLE,
            CalendarContract.Calendars.OWNER_ACCOUNT,
        )

        val result = mutableListOf<PixelCalendarInfo>()
        runCatching {
            context.contentResolver.query(
                CalendarContract.Calendars.CONTENT_URI,
                projection,
                null,
                null,
                "${CalendarContract.Calendars.ACCOUNT_NAME} ASC"
            )?.use { cursor ->
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(0)
                    val accountName = cursor.getString(1).orEmpty()
                    val displayName = cursor.getString(3).orEmpty().ifBlank { accountName }
                    val color = cursor.getInt(4)
                    val isPrimary = cursor.getInt(5) == 1 || accountName.equals(displayName, ignoreCase = true)
                    val access = cursor.getInt(6)
                    val visible = cursor.getInt(7) == 1
                    val ownerAccount = cursor.getString(8).orEmpty()
                    val canWrite = access >= CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR

                    if (!visible) continue
                    if (enabledAccountEmails.isNotEmpty() &&
                        enabledAccountEmails.none { it.equals(accountName, ignoreCase = true) }
                    ) {
                        continue
                    }

                    result.add(
                        PixelCalendarInfo(
                            id = id,
                            accountEmail = accountName,
                            displayName = displayName,
                            colorInt = color,
                            isPrimary = isPrimary,
                            canWrite = canWrite,
                            ownerAccount = ownerAccount,
                        )
                    )
                }
            }
        }
        return result
    }

    fun readUpcomingPixelEvents(
        context: Context,
        enabledAccountEmails: Set<String> = emptySet(),
        daysBack: Long = 7,
        daysAhead: Long = 60,
    ): List<HomeKeyCalendarEvent> {
        if (!hasCalendarReadPermission(context)) return emptyList()

        val now = System.currentTimeMillis()
        val startRange = now - daysBack * 24L * 60L * 60L * 1000L
        val endRange = now + daysAhead * 24L * 60L * 60L * 1000L

        val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
        ContentUris.appendId(builder, startRange)
        ContentUris.appendId(builder, endRange)

        val projection = arrayOf(
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY,
            CalendarContract.Instances.EVENT_LOCATION,
            CalendarContract.Calendars.ACCOUNT_NAME,
            CalendarContract.Instances.CALENDAR_DISPLAY_NAME,
            CalendarContract.Instances.DESCRIPTION,
            CalendarContract.Calendars.VISIBLE,
            CalendarContract.Instances.STATUS,
        )

        val zone = ZoneId.systemDefault()
        val utcZone = ZoneId.of("UTC")
        val events = mutableListOf<HomeKeyCalendarEvent>()

        runCatching {
            context.contentResolver.query(
                builder.build(),
                projection,
                null,
                null,
                "${CalendarContract.Instances.BEGIN} ASC"
            )?.use { cursor ->
                while (cursor.moveToNext()) {
                    val eventId = cursor.getLong(0)
                    val rawTitle = cursor.getString(1).orEmpty().trim()
                    val begin = cursor.getLong(2)
                    val finish = cursor.getLong(3)
                    val allDay = cursor.getInt(4) == 1
                    val location = cursor.getString(5).orEmpty()
                    val accountEmail = cursor.getString(6).orEmpty()
                    val calName = cursor.getString(7).orEmpty()
                    val desc = cursor.getString(8).orEmpty()
                    val isVisible = cursor.getInt(9) == 1
                    val status = cursor.getInt(10)

                    if (!isVisible) continue
                    if (status == CalendarContract.Instances.STATUS_CANCELED) continue
                    if (enabledAccountEmails.isNotEmpty() &&
                        enabledAccountEmails.none { it.equals(accountEmail, ignoreCase = true) }
                    ) {
                        continue
                    }

                    val title = rawTitle.ifBlank { calName.ifBlank { "(Calendar Event)" } }
                    val startZdt = Instant.ofEpochMilli(begin).atZone(if (allDay) utcZone else zone)
                    val dateIso = startZdt.toLocalDate().toString()
                    val timeLabel = if (allDay) "All day" else startZdt.toLocalTime().format(timeFmt)
                    val (budgetTag, estAmount) = classifyCalendarEventForBudget(title, desc)

                    events.add(
                        HomeKeyCalendarEvent(
                            id = "pixel-$eventId-$begin",
                            accountEmail = accountEmail,
                            calendarName = calName.ifBlank { accountEmail },
                            title = title,
                            startMillis = begin,
                            endMillis = finish,
                            dateIso = dateIso,
                            timeLabel = timeLabel,
                            allDay = allDay,
                            location = location,
                            source = "pixel",
                            budgetTag = budgetTag,
                            estimatedAmount = estAmount,
                            homeKeySyncKey = extractHomeKeySyncKey(desc),
                        )
                    )
                }
            }
        }
        return events.take(400)
    }

    fun upsertEventInPixelCalendar(
        context: Context,
        calendarId: Long,
        payload: ScheduledCalendarPayload,
        location: String = "",
    ): Result<Long> = runCatching {
        require(hasCalendarWritePermission(context)) { "Grant Calendar permission first." }
        val zone = ZoneId.systemDefault()
        val date = LocalDate.parse(payload.dateIso)
        val sTime = runCatching { LocalTime.parse(payload.startTime24) }.getOrDefault(LocalTime.of(9, 0))
        val eTime = runCatching { LocalTime.parse(payload.endTime24) }.getOrDefault(sTime.plusMinutes(45))

        val startMillis = date.atTime(sTime).atZone(zone).toInstant().toEpochMilli()
        val endMillis = date.atTime(eTime).atZone(zone).toInstant().toEpochMilli().coerceAtLeast(startMillis + 30 * 60_000L)

        val taggedDesc = if (payload.syncKey.isNotBlank() && !payload.description.contains("[HOMEKEY_ID:")) {
            "${payload.description.trim()}\n\n[HOMEKEY_ID:${payload.syncKey}]".trim()
        } else {
            payload.description
        }

        var existingEventId: Long? = null
        if (payload.syncKey.isNotBlank() && hasCalendarReadPermission(context)) {
            runCatching {
                context.contentResolver.query(
                    CalendarContract.Events.CONTENT_URI,
                    arrayOf(CalendarContract.Events._ID),
                    "${CalendarContract.Events.DESCRIPTION} LIKE ? AND ${CalendarContract.Events.DELETED} = 0",
                    arrayOf("%[HOMEKEY_ID:${payload.syncKey}]%"),
                    null
                )?.use { cur ->
                    if (cur.moveToFirst()) {
                        existingEventId = cur.getLong(0)
                    }
                }
            }
        }

        val values = ContentValues().apply {
            put(CalendarContract.Events.DTSTART, startMillis)
            put(CalendarContract.Events.DTEND, endMillis)
            put(CalendarContract.Events.TITLE, payload.title)
            put(CalendarContract.Events.DESCRIPTION, taggedDesc)
            put(CalendarContract.Events.EVENT_LOCATION, location)
            put(CalendarContract.Events.CALENDAR_ID, calendarId)
            put(CalendarContract.Events.EVENT_TIMEZONE, TimeZone.getDefault().id)
        }

        val existingId = existingEventId
        if (existingId != null) {
            val updateUri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, existingId)
            context.contentResolver.update(updateUri, values, null, null)
            return@runCatching existingId
        }

        val uri: Uri = context.contentResolver.insert(CalendarContract.Events.CONTENT_URI, values)
            ?: throw IllegalStateException("Calendar provider declined insert.")
        val eventId = ContentUris.parseId(uri)

        if (payload.reminderMinutesBefore > 0) {
            val remValues = ContentValues().apply {
                put(CalendarContract.Reminders.MINUTES, payload.reminderMinutesBefore)
                put(CalendarContract.Reminders.EVENT_ID, eventId)
                put(CalendarContract.Reminders.METHOD, CalendarContract.Reminders.METHOD_ALERT)
            }
            runCatching {
                context.contentResolver.insert(CalendarContract.Reminders.CONTENT_URI, remValues)
            }
        }
        eventId
    }

    /**
     * Deletes every event previously created by HomeKey Budget (tagged with [HOMEKEY_ID:...])
     * from the Pixel's Google Calendar provider without touching any personal/manual events.
     */
    fun removeAllHomeKeyEventsFromPixelCalendar(context: Context): Result<Int> = runCatching {
        require(hasCalendarReadPermission(context) && hasCalendarWritePermission(context)) {
            "Grant Calendar permission first."
        }
        val idsToDelete = mutableListOf<Long>()
        context.contentResolver.query(
            CalendarContract.Events.CONTENT_URI,
            arrayOf(CalendarContract.Events._ID, CalendarContract.Events.DESCRIPTION),
            "${CalendarContract.Events.DESCRIPTION} LIKE ?",
            arrayOf("%[HOMEKEY_ID:%"),
            null
        )?.use { cur ->
            val idIdx = cur.getColumnIndexOrThrow(CalendarContract.Events._ID)
            val descIdx = cur.getColumnIndexOrThrow(CalendarContract.Events.DESCRIPTION)
            while (cur.moveToNext()) {
                val desc = cur.getString(descIdx).orEmpty()
                if (desc.contains("[HOMEKEY_ID:")) {
                    idsToDelete.add(cur.getLong(idIdx))
                }
            }
        }
        var deletedCount = 0
        for (eventId in idsToDelete) {
            val deleteUri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, eventId)
            val rows = context.contentResolver.delete(deleteUri, null, null)
            if (rows > 0) deletedCount += rows
        }
        deletedCount
    }

    fun openPreFilledCalendarInsertIntent(
        context: Context,
        title: String,
        description: String,
        dateIso: String,
        startTime24: String = "09:00",
    ) {
        runCatching {
            val zone = ZoneId.systemDefault()
            val date = runCatching { LocalDate.parse(dateIso) }.getOrDefault(LocalDate.now().plusDays(1))
            val sTime = runCatching { LocalTime.parse(startTime24) }.getOrDefault(LocalTime.of(9, 0))
            val startMillis = date.atTime(sTime).atZone(zone).toInstant().toEpochMilli()
            val endMillis = startMillis + 45 * 60_000L

            val intent = Intent(Intent.ACTION_INSERT)
                .setData(CalendarContract.Events.CONTENT_URI)
                .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMillis)
                .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMillis)
                .putExtra(CalendarContract.Events.TITLE, title)
                .putExtra(CalendarContract.Events.DESCRIPTION, description)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    /**
     * Builds idempotent Google Calendar payloads for recurring monthly bills, monthly House HYSA
     * transfers, and projected house-buying milestones.
     */
    fun buildBudgetScheduleCalendarPayloads(
        goal: HouseGoalEntity,
        cashToClose: CashToCloseBreakdown,
        timeline: SavingsTimelineProjection,
        recurringBills: List<RecurringBillEntity>,
        today: LocalDate = LocalDate.now(),
    ): List<ScheduledCalendarPayload> {
        val payloads = mutableListOf<ScheduledCalendarPayload>()
        val curYm = YearMonth.from(today)
        val nextYm = curYm.plusMonths(1)

        // 1. Recurring bills for current & next month
        for (ym in listOf(curYm, nextYm)) {
            for (bill in recurringBills) {
                val safeDay = bill.dueDayOfMonth.coerceIn(1, ym.lengthOfMonth())
                val dueDate = ym.atDay(safeDay)
                if (dueDate.isBefore(today.minusDays(2))) continue
                val autoTag = if (bill.autoPay) "AutoPay" else "Manual Pay"
                payloads.add(
                    ScheduledCalendarPayload(
                        syncKey = "bill_${bill.id}_${ym}",
                        title = "💳 Bill Due: ${bill.title} (${MoneyFormat.wholeDollars(bill.amount)})",
                        description = "HomeKey Budget recurring bill reminder ($autoTag · ${MoneyFormat.dollars(bill.amount)}).",
                        dateIso = dueDate.toString(),
                        startTime24 = "09:00",
                        endTime24 = "09:30",
                        reminderMinutesBefore = 60,
                    )
                )
            }
        }

        // 2. Monthly House HYSA Savings Sweep (1st of next 2 months)
        if (goal.plannedMonthlyContribution > 0.0) {
            for (offset in 1..2) {
                val sweepDate = curYm.plusMonths(offset.toLong()).atDay(1)
                payloads.add(
                    ScheduledCalendarPayload(
                        syncKey = "house_sweep_${YearMonth.from(sweepDate)}",
                        title = "🏡 House HYSA Transfer: ${MoneyFormat.wholeDollars(goal.plannedMonthlyContribution)}",
                        description = "Sweep ${MoneyFormat.wholeDollars(goal.plannedMonthlyContribution)} into ${goal.goalName} (${goal.hysaApyPercent}% APY) toward ${MoneyFormat.wholeDollars(cashToClose.totalCashNeeded)} cash-to-close.",
                        dateIso = sweepDate.toString(),
                        startTime24 = "08:30",
                        endTime24 = "09:00",
                        reminderMinutesBefore = 30,
                    )
                )
            }
        }

        // 3. Projected House-Buying Keys Milestone
        if (timeline.monthsToGoal in 1..240) {
            val projectedDate = curYm.plusMonths(timeline.monthsToGoal.toLong()).atDay(1)
            payloads.add(
                ScheduledCalendarPayload(
                    syncKey = "house_keys_projected_target",
                    title = "🔑 Projected House Keys Ready (${MoneyFormat.wholeDollars(cashToClose.totalCashNeeded)})",
                    description = "HomeKey Budget projected 100% Cash-to-Close milestone for ${goal.goalName} (${MoneyFormat.wholeDollars(goal.targetHomePrice)} home target).",
                    dateIso = projectedDate.toString(),
                    startTime24 = "10:00",
                    endTime24 = "11:00",
                    reminderMinutesBefore = 120,
                )
            )
        }

        return payloads
    }

    // =========================================================================
    // 2. Google Calendar REST API v3 (OAuth Multi-Account Read & Push)
    // =========================================================================

    fun fetchOAuthCalendarEvents(
        account: GoogleSyncAccountEntity,
        accessToken: String,
        daysBack: Long = 7,
        daysAhead: Long = 60,
    ): List<HomeKeyCalendarEvent> = runCatching {
        val timeMin = URLEncoder.encode(Instant.now().minusSeconds(daysBack * 86_400L).toString(), "UTF-8")
        val timeMax = URLEncoder.encode(Instant.now().plusSeconds(daysAhead * 86_400L).toString(), "UTF-8")

        val calTargets = mutableListOf("primary" to account.displayName.ifBlank { account.email })
        runCatching {
            val calListJson = JSONObject(
                httpGetWithBearer("https://www.googleapis.com/calendar/v3/users/me/calendarList?maxResults=30", accessToken)
            )
            val items = calListJson.optJSONArray("items") ?: JSONArray()
            val discovered = mutableListOf<Pair<String, String>>()
            for (i in 0 until items.length()) {
                val c = items.optJSONObject(i) ?: continue
                val cid = c.optString("id")
                if (!c.optBoolean("deleted", false) && !c.optBoolean("hidden", false) && cid.isNotBlank()) {
                    val label = c.optString("summaryOverride").ifBlank { c.optString("summary", account.email) }
                    discovered.add(cid to label)
                }
            }
            if (discovered.isNotEmpty()) {
                calTargets.clear()
                calTargets.addAll(discovered.take(12))
            }
        }

        val results = mutableListOf<HomeKeyCalendarEvent>()
        for ((calId, calLabel) in calTargets) {
            runCatching {
                val encCal = URLEncoder.encode(calId, "UTF-8")
                val url = "https://www.googleapis.com/calendar/v3/calendars/$encCal/events?singleEvents=true&orderBy=startTime&maxResults=120&timeMin=$timeMin&timeMax=$timeMax"
                val json = JSONObject(httpGetWithBearer(url, accessToken))
                results.addAll(parseGoogleCalendarApiEventsJson(json, account.email, calLabel))
            }
        }
        results
    }.getOrDefault(emptyList())

    fun parseGoogleCalendarApiEventsJson(
        eventsJson: JSONObject,
        accountEmail: String,
        calendarName: String,
    ): List<HomeKeyCalendarEvent> {
        val items = eventsJson.optJSONArray("items") ?: JSONArray()
        val zone = ZoneId.systemDefault()
        val parsed = mutableListOf<HomeKeyCalendarEvent>()

        for (i in 0 until items.length()) {
            val ev = items.optJSONObject(i) ?: continue
            if (ev.optString("status") == "cancelled") continue
            val evId = ev.optString("id").ifBlank { UUID.randomUUID().toString() }
            val title = ev.optString("summary").ifBlank { "(Calendar Event)" }
            val desc = ev.optString("description", "")
            val loc = ev.optString("location", "")

            val startObj = ev.optJSONObject("start") ?: continue
            val endObj = ev.optJSONObject("end")
            val allDayDate = startObj.optString("date", "")
            val dateTimeStr = startObj.optString("dateTime", "")

            var startMillis = System.currentTimeMillis()
            var endMillis = startMillis + 3_600_000L
            var dateIso = LocalDate.now().toString()
            var timeLabel = "All day"
            var isAllDay = false

            if (allDayDate.length >= 10) {
                isAllDay = true
                dateIso = allDayDate.take(10)
                startMillis = runCatching {
                    LocalDate.parse(dateIso).atStartOfDay(zone).toInstant().toEpochMilli()
                }.getOrDefault(startMillis)
                endMillis = startMillis + 86_400_000L
            } else if (dateTimeStr.isNotBlank()) {
                val inst = runCatching { Instant.parse(dateTimeStr) }.getOrNull()
                    ?: runCatching { java.time.OffsetDateTime.parse(dateTimeStr).toInstant() }.getOrNull()
                if (inst != null) {
                    startMillis = inst.toEpochMilli()
                    val zdt = inst.atZone(zone)
                    dateIso = zdt.toLocalDate().toString()
                    timeLabel = zdt.toLocalTime().format(timeFmt)
                }
                val endDtStr = endObj?.optString("dateTime", "").orEmpty()
                val endInst = runCatching { Instant.parse(endDtStr) }.getOrNull()
                    ?: runCatching { java.time.OffsetDateTime.parse(endDtStr).toInstant() }.getOrNull()
                if (endInst != null) {
                    endMillis = endInst.toEpochMilli()
                }
            }

            val (budgetTag, estAmt) = classifyCalendarEventForBudget(title, desc)
            parsed.add(
                HomeKeyCalendarEvent(
                    id = "oauth-$evId-$startMillis",
                    accountEmail = accountEmail,
                    calendarName = calendarName,
                    title = title,
                    startMillis = startMillis,
                    endMillis = endMillis,
                    dateIso = dateIso,
                    timeLabel = timeLabel,
                    allDay = isAllDay,
                    location = loc,
                    source = "oauth",
                    budgetTag = budgetTag,
                    estimatedAmount = estAmt,
                    homeKeySyncKey = extractHomeKeySyncKey(desc),
                )
            )
        }
        return parsed
    }

    fun pushEventViaGoogleCalendarRest(
        accessToken: String,
        payload: ScheduledCalendarPayload,
    ): Result<String> = runCatching {
        val zoneId = TimeZone.getDefault().id
        val startIso = "${payload.dateIso}T${payload.startTime24}:00"
        val endIso = "${payload.dateIso}T${payload.endTime24}:00"
        val taggedDesc = if (payload.syncKey.isNotBlank() && !payload.description.contains("[HOMEKEY_ID:")) {
            "${payload.description.trim()}\n\n[HOMEKEY_ID:${payload.syncKey}]".trim()
        } else {
            payload.description
        }

        val body = JSONObject()
            .put("summary", payload.title)
            .put("description", taggedDesc)
            .put("start", JSONObject().put("dateTime", startIso).put("timeZone", zoneId))
            .put("end", JSONObject().put("dateTime", endIso).put("timeZone", zoneId))

        val resp = JSONObject(
            httpPostJsonWithBearer(
                "https://www.googleapis.com/calendar/v3/calendars/primary/events",
                accessToken,
                body.toString(),
            )
        )
        resp.optString("id", "ok")
    }

    /**
     * Deletes every event previously created by HomeKey Budget (tagged with [HOMEKEY_ID:...])
     * from the user's primary Google Calendar via REST API v3.
     */
    fun removeAllHomeKeyEventsViaGoogleCalendarRest(
        accessToken: String,
    ): Result<Int> = runCatching {
        val q = URLEncoder.encode("HOMEKEY_ID", "UTF-8")
        val listUrl = "https://www.googleapis.com/calendar/v3/calendars/primary/events?q=$q&maxResults=250&singleEvents=false"
        val root = JSONObject(httpGetWithBearer(listUrl, accessToken))
        val items = root.optJSONArray("items") ?: return@runCatching 0
        var deletedCount = 0
        for (i in 0 until items.length()) {
            val ev = items.optJSONObject(i) ?: continue
            val desc = ev.optString("description", "")
            val id = ev.optString("id", "")
            if (id.isNotBlank() && desc.contains("[HOMEKEY_ID:")) {
                val encodedId = URLEncoder.encode(id, "UTF-8")
                runCatching {
                    httpDeleteWithBearer(
                        "https://www.googleapis.com/calendar/v3/calendars/primary/events/$encodedId",
                        accessToken,
                    )
                    deletedCount++
                }
            }
        }
        deletedCount
    }

    // =========================================================================
    // 3. Multi-Account Gmail Financial Inbox & Auto-Transaction Scanner
    // =========================================================================

    fun scanFinancialGmailForAccount(
        accountEmail: String,
        accessToken: String,
        existingSyncIds: Set<String>,
        diamondOnlyMode: Boolean = true,
        diamondAccountMasks: Set<String> = emptySet(),
    ): Result<GmailScanAccountResult> = runCatching {
        val query = URLEncoder.encode(
            """("diamond" OR "transaction" OR "purchase" OR "charged" OR "direct deposit" OR "payment due" OR "statement" OR "subscription" OR "mortgage" OR "pre-approval" OR "escrow") newer_than:45d""",
            "UTF-8"
        )
        val listUrl = "https://gmail.googleapis.com/gmail/v1/users/me/messages?q=$query&maxResults=30"
        val listJson = JSONObject(httpGetWithBearer(listUrl, accessToken))
        val messages = listJson.optJSONArray("messages") ?: return@runCatching GmailScanAccountResult(emptyList(), emptyList())

        val inboxItems = mutableListOf<FinancialGmailItem>()
        val newTxs = mutableListOf<BudgetTransactionEntity>()
        val seenIds = existingSyncIds.toMutableSet()

        for (i in 0 until messages.length()) {
            val msgId = messages.optJSONObject(i)?.optString("id").orEmpty()
            if (msgId.isBlank()) continue
            val detailUrl = "https://gmail.googleapis.com/gmail/v1/users/me/messages/$msgId?format=metadata&metadataHeaders=Subject&metadataHeaders=From&metadataHeaders=Date"
            val detail = runCatching { JSONObject(httpGetWithBearer(detailUrl, accessToken)) }.getOrNull() ?: continue

            val snippet = detail.optString("snippet", "").trim()
            val internalDateMs = detail.optString("internalDate", "").toLongOrNull() ?: System.currentTimeMillis()
            val localDate = Instant.ofEpochMilli(internalDateMs).atZone(ZoneId.systemDefault()).toLocalDate()
            val dateIso = localDate.toString()
            val dateLabel = localDate.format(shortDateFmt)

            var subject = ""
            var from = ""
            val headers = detail.optJSONObject("payload")?.optJSONArray("headers") ?: JSONArray()
            for (h in 0 until headers.length()) {
                val hdr = headers.optJSONObject(h) ?: continue
                when (hdr.optString("name")) {
                    "Subject" -> subject = hdr.optString("value", "")
                    "From" -> from = hdr.optString("value", "")
                }
            }

            val cleanFrom = from.substringBefore("<").trim().removeSurrounding("\"").ifBlank { from }
            val (catType, detectedAmt) = classifyFinancialGmailThread(subject, cleanFrom, snippet)

            inboxItems.add(
                FinancialGmailItem(
                    id = "gmail_${accountEmail}_$msgId",
                    accountEmail = accountEmail,
                    subject = subject.ifBlank { "(No Subject)" },
                    from = cleanFrom,
                    snippet = snippet,
                    dateIso = dateIso,
                    dateLabel = dateLabel,
                    detectedAmount = detectedAmt,
                    categoryType = catType,
                )
            )

            // Auto-capture real bank/card purchase & paycheck alert emails into Budget transactions
            val syncId = "gmail_$msgId"
            if (syncId !in seenIds && detectedAmt != null && (catType == "PURCHASE" || catType == "INCOME")) {
                val combined = "$subject $cleanFrom $snippet"
                val upper = combined.uppercase(Locale.US)
                val matchesDiamond = upper.contains("DIAMOND") ||
                    diamondAccountMasks.any { m -> m.length >= 3 && upper.contains(m.uppercase(Locale.US)) }
                val looksLikeAlert = matchesDiamond ||
                    (!diamondOnlyMode && (
                        upper.contains("CHASE") || upper.contains("CAPITAL ONE") ||
                            upper.contains("WELLS FARGO") || upper.contains("BANK OF AMERICA") ||
                            upper.contains("CITI") || upper.contains("DISCOVER") ||
                            upper.contains("AMERICAN EXPRESS") || upper.contains("AMEX") ||
                            upper.contains("VENMO") || upper.contains("PAYPAL") ||
                            upper.contains("ALLY") || upper.contains("SOFI") ||
                            upper.contains("PURCHASE") || upper.contains("DIRECT DEPOSIT")
                        ))

                if (looksLikeAlert) {
                    val isIncome = catType == "INCOME"
                    val merchantGuess = subject.ifBlank { cleanFrom }.take(56)
                    val classified = TransactionClassifier.classify(
                        rawDescription = merchantGuess,
                        signedAmount = if (isIncome) detectedAmt else -detectedAmt,
                        accountType = "CHECKING",
                    )
                    if (classified.type != "IGNORE_TRANSFER") {
                        seenIds.add(syncId)
                        newTxs.add(
                            BudgetTransactionEntity(
                                id = "tx_gm_${UUID.randomUUID().toString().take(10)}",
                                dateIso = dateIso,
                                monthKey = dateIso.take(7),
                                type = classified.type,
                                categoryId = classified.categoryId,
                                title = classified.cleanTitle,
                                amount = detectedAmt,
                                note = "Gmail ($accountEmail)",
                                merchantRaw = subject.take(80),
                                sourceChannel = "GMAIL_RECEIPT",
                                externalSyncId = syncId,
                            )
                        )
                    }
                }
            }
        }

        GmailScanAccountResult(
            inboxItems = inboxItems,
            autoTransactions = newTxs,
        )
    }

    private fun httpGetWithBearer(urlStr: String, accessToken: String): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 12_000
            setRequestProperty("Authorization", "Bearer $accessToken")
            setRequestProperty("Accept", "application/json")
        }
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val body = stream?.let { BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { r -> r.readText() } }.orEmpty()
        if (code !in 200..299) {
            throw IllegalStateException("HTTP $code: ${body.take(160)}")
        }
        return body
    }

    private fun httpPostJsonWithBearer(urlStr: String, accessToken: String, jsonBody: String): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 10_000
            readTimeout = 12_000
            setRequestProperty("Authorization", "Bearer $accessToken")
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("Accept", "application/json")
        }
        OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
            writer.write(jsonBody)
            writer.flush()
        }
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val body = stream?.let { BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { r -> r.readText() } }.orEmpty()
        if (code !in 200..299) {
            throw IllegalStateException("HTTP $code: ${body.take(160)}")
        }
        return body
    }

    private fun httpDeleteWithBearer(urlStr: String, accessToken: String) {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "DELETE"
            connectTimeout = 10_000
            readTimeout = 12_000
            setRequestProperty("Authorization", "Bearer $accessToken")
        }
        val code = conn.responseCode
        if (code !in 200..299 && code != 404 && code != 410) {
            val body = conn.errorStream?.let { BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { r -> r.readText() } }.orEmpty()
            throw IllegalStateException("HTTP $code: ${body.take(160)}")
        }
    }
}
