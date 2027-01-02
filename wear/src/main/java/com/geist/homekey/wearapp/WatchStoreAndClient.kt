package com.geist.homekey.wearapp

import android.content.ComponentName
import android.content.Context
import androidx.wear.tiles.TileService
import androidx.wear.watchface.complications.datasource.ComplicationDataSourceUpdateRequester
import com.geist.homekey.wearapp.complication.HomeKeyCheckingComplicationService
import com.geist.homekey.wearapp.complication.HomeKeyStreakAndBillComplicationService
import com.geist.homekey.wearapp.complication.HomeKeyWatchComplicationService
import com.geist.homekey.wearapp.tile.HomeKeyWatchTileService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.URL
import java.util.Locale

data class WristPurchaseSafetyVerdict(
    val level: String, // SAFE | CAUTION | HOLD
    val badgeLabel: String,
    val detailLabel: String,
)

data class WatchDiamondSnapshot(
    val checkingBalance: Double = 0.0,
    val trueAvailableChecking: Double = 0.0,
    val sevenDaySpent: Double = 0.0,
    val noSpendStreakDays: Int = 0,
    val totalDiamondCash: Double = 0.0,
    val spendableCash: Double = 0.0,
    val leftToSpendPerDay: Double = 0.0,
    val monthSafeToSpendLeft: Double = 0.0,
    val monthSpent: Double = 0.0,
    val homeSaved: Double = 0.0,
    val homeTarget: Double = 109_875.0,
    val homeProgressPct: Double = 0.0,
    val safeSetAsideToday: Double = 0.0,
    val lowestBalance30d: Double = 0.0,
    val lowestBalanceDateLabel: String = "30d",
    val duplicateAlertCount: Int = 0,
    val nextBillLabel: String = "Sync with Pixel phone",
    val upcomingBillsLines: List<String> = emptyList(),
    val threeAcctBillsDollars: Double = 0.0,
    val threeAcctFunLeftDollars: Double = 0.0,
    val threeAcctFunWeekendDollars: Double = 0.0,
    val threeAcctSaveDebtDollars: Double = 0.0,
    val funFreezeStatusCode: String = "HEALTHY",
    val hapticShouldTick: Boolean = false,
    val hapticAlertSignature: String = "",
    val hapticAlertMessage: String = "",
    val phoneHostIp: String = "",
    val updatedAtEpochMs: Long = 0L,
) {
    val hasSyncedOnce: Boolean get() = updatedAtEpochMs > 0L

    fun evaluateWristPurchaseCheck(candidateAmount: Double): WristPurchaseSafetyVerdict {
        if (!hasSyncedOnce) {
            return WristPurchaseSafetyVerdict(
                level = "CAUTION",
                badgeLabel = "SYNC PIXEL FIRST",
                detailLabel = "Tap top badge to sync live Diamond Checking",
            )
        }
        val lowAfter = lowestBalance30d - candidateAmount
        val safeLeftAfter = monthSafeToSpendLeft - candidateAmount
        return when {
            lowAfter < 0.0 -> WristPurchaseSafetyVerdict(
                level = "HOLD",
                badgeLabel = "⛔ HOLD · OVERDRAFT",
                detailLabel = "Drops 30d low to -${fmtWhole(-lowAfter)} (${lowestBalanceDateLabel})",
            )
            lowAfter < 250.0 -> WristPurchaseSafetyVerdict(
                level = "HOLD",
                badgeLabel = "⛔ HOLD · <$250 LOW",
                detailLabel = "30d low hits ${fmtWhole(lowAfter)} on $lowestBalanceDateLabel",
            )
            safeLeftAfter < 0.0 || candidateAmount > spendableCash + 0.5 -> WristPurchaseSafetyVerdict(
                level = "CAUTION",
                badgeLabel = "⚠ OVER SAFE ROOM",
                detailLabel = "30d low ${fmtWhole(lowAfter)}, over month room by ${fmtWhole(-safeLeftAfter.coerceAtMost(0.0))}",
            )
            else -> WristPurchaseSafetyVerdict(
                level = "SAFE",
                badgeLabel = "✓ SAFE TO BUY",
                detailLabel = "30d low stays ${fmtWhole(lowAfter)} · ${fmtWhole(safeLeftAfter)} left",
            )
        }
    }

    companion object {
        fun fmtWhole(v: Double): String = String.format(Locale.US, "$%,.0f", v)

        fun parseWristSpokenExpense(transcript: String): Triple<String, Double, String>? {
            val clean = transcript.trim()
            if (clean.isBlank()) return null
            val normalized = clean
                .replace(Regex("""(\d+)\s+dollars?\s+(?:and\s+)?(\d{1,2})\s+cents?""", RegexOption.IGNORE_CASE)) { m ->
                    "${m.groupValues[1]}.${m.groupValues[2].padStart(2, '0')}"
                }
                .replace(Regex("""(\d+(?:\.\d{1,2})?)\s+(?:dollars?|bucks)""", RegexOption.IGNORE_CASE), "$1")
            val numMatch = Regex("""\$?\s*(\d+(?:\.\d{1,2})?)""").find(normalized) ?: return null
            val amount = numMatch.groupValues[1].toDoubleOrNull()?.takeIf { it > 0.0 } ?: return null
            val rest = normalized.replaceFirst(numMatch.value, "")
                .replace(Regex("""^(?:please\s+)?(?:log|spent|spend|paid|pay|at|for|on)\s+""", RegexOption.IGNORE_CASE), "")
                .replace(Regex("""\b(?:at|for|on)\b""", RegexOption.IGNORE_CASE), " ")
                .replace(Regex("""\s+"""), " ")
                .trim()
                .ifBlank { "Voice Log" }
            val lower = clean.lowercase(Locale.US)
            val cat = when {
                lower.contains("gas") || lower.contains("wawa") || lower.contains("sheetz") || lower.contains("fuel") -> "cat_transport"
                lower.contains("grocer") || lower.contains("aldi") || lower.contains("wegmans") || lower.contains("giant") -> "cat_groceries"
                lower.contains("house") || lower.contains("set aside") || lower.contains("save") -> "house_fund"
                else -> "cat_dining"
            }
            return Triple(rest.take(28), amount, cat)
        }
    }
}

data class QueuedWristCommand(
    val queueId: String,
    val action: String,
    val title: String,
    val amount: Double,
    val categoryId: String,
    val queuedDateIso: String,
)

object WatchStoreAndClient {

    const val PHONE_PORT = 19519
    private const val PREFS_NAME = "homekey_watch_prefs"

    private val _snapshot = MutableStateFlow(WatchDiamondSnapshot())
    val snapshot: StateFlow<WatchDiamondSnapshot> = _snapshot

    private val _pendingQueue = MutableStateFlow<List<QueuedWristCommand>>(emptyList())
    val pendingQueue: StateFlow<List<QueuedWristCommand>> = _pendingQueue

    @Volatile
    private var loaded = false

    fun isWristHapticsMuted(context: Context): Boolean =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean("wristHapticsMuted", false)

    fun setWristHapticsMuted(context: Context, muted: Boolean) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean("wristHapticsMuted", muted)
            .apply()
    }

    fun consumeNewHapticSignatureIfUnseen(context: Context, sig: String): Boolean {
        if (sig.isBlank() || isWristHapticsMuted(context)) return false
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val lastSeen = prefs.getString("lastFiredHapticSig", "").orEmpty()
        if (lastSeen == sig) return false
        prefs.edit().putString("lastFiredHapticSig", sig).apply()
        return true
    }

    fun ensureLoaded(context: Context) {
        if (loaded) return
        synchronized(this) {
            if (loaded) return
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val savedIp = prefs.getString("phoneHostIp", "").orEmpty()
            val rawJson = prefs.getString("lastSnapshotJson", "").orEmpty()
            _snapshot.value = if (rawJson.isNotBlank()) {
                parseSnapshot(rawJson, savedIp)
            } else {
                WatchDiamondSnapshot(phoneHostIp = savedIp)
            }
            _pendingQueue.value = parseOfflineQueue(prefs.getString("pendingOfflineQueueJson", "[]"))
            loaded = true
        }
    }

    private fun parseOfflineQueue(raw: String?): List<QueuedWristCommand> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = org.json.JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val qid = o.optString("queueId").trim()
                    val amt = o.optDouble("amount", 0.0)
                    if (qid.isNotBlank() && amt > 0.0) {
                        add(
                            QueuedWristCommand(
                                queueId = qid,
                                action = o.optString("action", "LOG_EXPENSE"),
                                title = o.optString("title", "Watch Quick Spend"),
                                amount = amt,
                                categoryId = o.optString("categoryId", "cat_dining"),
                                queuedDateIso = o.optString("queuedDateIso", java.time.LocalDate.now().toString()),
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveOfflineQueue(context: Context, items: List<QueuedWristCommand>) {
        val arr = org.json.JSONArray()
        items.forEach { q ->
            arr.put(
                JSONObject()
                    .put("queueId", q.queueId)
                    .put("action", q.action)
                    .put("title", q.title)
                    .put("amount", q.amount)
                    .put("categoryId", q.categoryId)
                    .put("queuedDateIso", q.queuedDateIso)
            )
        }
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString("pendingOfflineQueueJson", arr.toString())
            .apply()
        _pendingQueue.value = items
    }

    private fun enqueueOfflineAndOptimisticallyUpdate(
        context: Context,
        cmd: QueuedWristCommand,
    ): WatchDiamondSnapshot {
        val updatedQueue = _pendingQueue.value + cmd
        saveOfflineQueue(context, updatedQueue)
        val cur = _snapshot.value
        val optimistic = if (cmd.action == "LOG_SET_ASIDE") {
            cur.copy(
                checkingBalance = (cur.checkingBalance - cmd.amount).coerceAtLeast(0.0),
                homeSaved = cur.homeSaved + cmd.amount,
            )
        } else {
            cur.copy(
                checkingBalance = cur.checkingBalance - cmd.amount,
                monthSpent = cur.monthSpent + cmd.amount,
                monthSafeToSpendLeft = cur.monthSafeToSpendLeft - cmd.amount,
                threeAcctFunLeftDollars = (cur.threeAcctFunLeftDollars - cmd.amount).coerceAtLeast(0.0),
                lowestBalance30d = cur.lowestBalance30d - cmd.amount,
            )
        }
        persistAndBroadcast(context, optimistic, cur.phoneHostIp)
        return optimistic
    }

    private fun postCommandHttp(ip: String, cmd: QueuedWristCommand): WatchDiamondSnapshot {
        val url = URL("http://$ip:$PHONE_PORT/homekey/command")
        val payload = JSONObject()
            .put("clientQueueId", cmd.queueId)
            .put("queuedDateIso", cmd.queuedDateIso)
            .put("action", cmd.action)
            .put("title", cmd.title)
            .put("amount", cmd.amount)
            .put("categoryId", cmd.categoryId)
            .toString()

        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 3_200
            readTimeout = 4_200
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
        }
        val body = try {
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(payload) }
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
        return parseSnapshot(body, ip)
    }

    private fun flushOfflineQueueInternal(context: Context, ip: String) {
        val current = _pendingQueue.value
        if (current.isEmpty()) return
        val remaining = mutableListOf<QueuedWristCommand>()
        var anyFailed = false
        for (item in current) {
            if (anyFailed) {
                remaining.add(item)
            } else {
                val sent = runCatching { postCommandHttp(ip, item) }
                if (sent.isFailure) {
                    anyFailed = true
                    remaining.add(item)
                }
            }
        }
        saveOfflineQueue(context, remaining)
    }

    fun savePhoneIp(context: Context, ip: String) {
        val clean = ip.trim().substringBefore(":")
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString("phoneHostIp", clean)
            .apply()
        _snapshot.value = _snapshot.value.copy(phoneHostIp = clean)
    }

    suspend fun syncFromPhone(context: Context): Result<WatchDiamondSnapshot> = withContext(Dispatchers.IO) {
        ensureLoaded(context)
        var ip = _snapshot.value.phoneHostIp
        if (ip.isBlank()) {
            ip = autoDiscoverPhoneOnSubnet() ?: return@withContext Result.failure(
                IllegalStateException("Open HomeKey on your Pixel phone on Wi-Fi, or enter the Phone IP shown on Overview.")
            )
            savePhoneIp(context, ip)
        }

        val fetched = runCatching {
            flushOfflineQueueInternal(context, ip)
            fetchSnapshotHttp(ip)
        }
        if (fetched.isSuccess) {
            val snap = fetched.getOrThrow()
            persistAndBroadcast(context, snap, ip)
            return@withContext Result.success(snap)
        }

        // Phone DHCP lease may have rotated — try subnet auto-discovery once
        val rediscovered = autoDiscoverPhoneOnSubnet()
        if (!rediscovered.isNullOrBlank() && rediscovered != ip) {
            savePhoneIp(context, rediscovered)
            return@withContext runCatching {
                flushOfflineQueueInternal(context, rediscovered)
                val snap = fetchSnapshotHttp(rediscovered)
                persistAndBroadcast(context, snap, rediscovered)
                snap
            }
        }
        Result.failure(fetched.exceptionOrNull() ?: IllegalStateException("Phone unreachable on Wi-Fi"))
    }

    /**
     * Wave 10 (v7.0.0): Sends command immediately over Wi-Fi if reachable, OR automatically
     * queues in the persistent Pixel Watch 4 Offline Store-and-Forward Queue (updating wrist
     * Fun & Checking balances optimistically) so entries logged away from home sync upon reconnect!
     */
    suspend fun sendQuickCommand(
        context: Context,
        action: String, // LOG_EXPENSE | LOG_SET_ASIDE
        title: String,
        amount: Double,
        categoryId: String = "cat_dining",
    ): Result<Pair<WatchDiamondSnapshot, Boolean>> = withContext(Dispatchers.IO) {
        ensureLoaded(context)
        val cmd = QueuedWristCommand(
            queueId = "wq_${System.currentTimeMillis()}_${(100..999).random()}",
            action = action,
            title = title,
            amount = amount,
            categoryId = categoryId,
            queuedDateIso = java.time.LocalDate.now().toString(),
        )
        val ip = _snapshot.value.phoneHostIp.ifBlank {
            autoDiscoverPhoneOnSubnet()?.also { savePhoneIp(context, it) }.orEmpty()
        }
        if (ip.isNotBlank()) {
            val onlineAttempt = runCatching {
                flushOfflineQueueInternal(context, ip)
                val snap = postCommandHttp(ip, cmd)
                persistAndBroadcast(context, snap, ip)
                snap to false // false = sent live immediately (not queued offline)
            }
            if (onlineAttempt.isSuccess) {
                return@withContext onlineAttempt
            }
        }
        // Away from Wi-Fi / phone unreachable -> Store-and-Forward Offline Queue!
        val optimistic = enqueueOfflineAndOptimisticallyUpdate(context, cmd)
        Result.success(optimistic to true) // true = stored in offline wrist queue!
    }

    private fun fetchSnapshotHttp(ip: String): WatchDiamondSnapshot {
        val url = URL("http://$ip:$PHONE_PORT/homekey/snapshot")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 2_800
            readTimeout = 3_800
        }
        val body = try {
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
        return parseSnapshot(body, ip)
    }

    private fun persistAndBroadcast(context: Context, snap: WatchDiamondSnapshot, ip: String) {
        val appCtx = context.applicationContext
        val billsArr = org.json.JSONArray()
        snap.upcomingBillsLines.forEach { billsArr.put(it) }
        val json = JSONObject()
            .put("checkingBalance", snap.checkingBalance)
            .put("trueAvailableChecking", snap.trueAvailableChecking)
            .put("sevenDaySpent", snap.sevenDaySpent)
            .put("noSpendStreakDays", snap.noSpendStreakDays)
            .put("totalDiamondCash", snap.totalDiamondCash)
            .put("spendableCash", snap.spendableCash)
            .put("leftToSpendPerDay", snap.leftToSpendPerDay)
            .put("monthSafeToSpendLeft", snap.monthSafeToSpendLeft)
            .put("monthSpent", snap.monthSpent)
            .put("homeSaved", snap.homeSaved)
            .put("homeTarget", snap.homeTarget)
            .put("homeProgressPct", snap.homeProgressPct)
            .put("safeSetAsideToday", snap.safeSetAsideToday)
            .put("lowestBalance30d", snap.lowestBalance30d)
            .put("lowestBalanceDateLabel", snap.lowestBalanceDateLabel)
            .put("duplicateAlertCount", snap.duplicateAlertCount)
            .put("nextBillLabel", snap.nextBillLabel)
            .put("upcomingBillsLines", billsArr)
            .put("threeAcctBillsDollars", snap.threeAcctBillsDollars)
            .put("threeAcctFunLeftDollars", snap.threeAcctFunLeftDollars)
            .put("threeAcctFunWeekendDollars", snap.threeAcctFunWeekendDollars)
            .put("threeAcctSaveDebtDollars", snap.threeAcctSaveDebtDollars)
            .put("funFreezeStatusCode", snap.funFreezeStatusCode)
            .put("hapticShouldTick", snap.hapticShouldTick)
            .put("hapticAlertSignature", snap.hapticAlertSignature)
            .put("hapticAlertMessage", snap.hapticAlertMessage)
            .put("updatedAtEpochMs", snap.updatedAtEpochMs)
            .toString()

        appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString("phoneHostIp", ip)
            .putString("lastSnapshotJson", json)
            .apply()

        _snapshot.value = snap

        runCatching {
            TileService.getUpdater(appCtx).requestUpdate(HomeKeyWatchTileService::class.java)
        }
        runCatching {
            ComplicationDataSourceUpdateRequester.create(
                appCtx,
                ComponentName(appCtx, HomeKeyWatchComplicationService::class.java)
            ).requestUpdateAll()
        }
        runCatching {
            ComplicationDataSourceUpdateRequester.create(
                appCtx,
                ComponentName(appCtx, HomeKeyCheckingComplicationService::class.java)
            ).requestUpdateAll()
        }
        runCatching {
            ComplicationDataSourceUpdateRequester.create(
                appCtx,
                ComponentName(appCtx, HomeKeyStreakAndBillComplicationService::class.java)
            ).requestUpdateAll()
        }
    }

    private fun parseSnapshot(rawJson: String, ip: String): WatchDiamondSnapshot {
        val obj = JSONObject(rawJson)
        val chk = obj.optDouble("checkingBalance", 0.0)
        val spendable = obj.optDouble("spendableCash", 0.0)
        val billsArr = obj.optJSONArray("upcomingBillsLines")
        val billLines = buildList {
            if (billsArr != null) {
                for (i in 0 until billsArr.length()) {
                    val line = billsArr.optString(i).trim()
                    if (line.isNotBlank()) add(line)
                }
            }
        }
        return WatchDiamondSnapshot(
            checkingBalance = chk,
            trueAvailableChecking = obj.optDouble("trueAvailableChecking", chk),
            sevenDaySpent = obj.optDouble("sevenDaySpent", 0.0),
            noSpendStreakDays = obj.optInt("noSpendStreakDays", 0),
            totalDiamondCash = obj.optDouble("totalDiamondCash", 0.0),
            spendableCash = spendable,
            leftToSpendPerDay = obj.optDouble("leftToSpendPerDay", 0.0),
            monthSafeToSpendLeft = obj.optDouble("monthSafeToSpendLeft", spendable),
            monthSpent = obj.optDouble("monthSpent", 0.0),
            homeSaved = obj.optDouble("homeSaved", 0.0),
            homeTarget = obj.optDouble("homeTarget", 109_875.0),
            homeProgressPct = obj.optDouble("homeProgressPct", 0.0),
            safeSetAsideToday = obj.optDouble("safeSetAsideToday", 0.0),
            lowestBalance30d = obj.optDouble("lowestBalance30d", chk),
            lowestBalanceDateLabel = obj.optString("lowestBalanceDateLabel", "30d"),
            duplicateAlertCount = obj.optInt("duplicateAlertCount", 0),
            nextBillLabel = obj.optString("nextBillLabel", "Synced"),
            upcomingBillsLines = billLines,
            threeAcctBillsDollars = obj.optDouble("threeAcctBillsDollars", 0.0),
            threeAcctFunLeftDollars = obj.optDouble("threeAcctFunLeftDollars", 0.0),
            threeAcctFunWeekendDollars = obj.optDouble("threeAcctFunWeekendDollars", 0.0),
            threeAcctSaveDebtDollars = obj.optDouble("threeAcctSaveDebtDollars", 0.0),
            funFreezeStatusCode = obj.optString("funFreezeStatusCode", "HEALTHY"),
            hapticShouldTick = obj.optBoolean("hapticShouldTick", false),
            hapticAlertSignature = obj.optString("hapticAlertSignature", ""),
            hapticAlertMessage = obj.optString("hapticAlertMessage", ""),
            phoneHostIp = ip,
            updatedAtEpochMs = obj.optLong("updatedAtEpochMs", System.currentTimeMillis()),
        )
    }

    private suspend fun autoDiscoverPhoneOnSubnet(): String? = coroutineScope {
        val watchIp = findLocalWatchIpv4() ?: return@coroutineScope null
        val prefix = watchIp.substringBeforeLast(".", "")
        if (prefix.isBlank()) return@coroutineScope null

        // Scan subnet in 4 fast parallel waves (~350ms timeout per host)
        for (chunk in (1..254).chunked(64)) {
            val found = chunk.map { host ->
                async(Dispatchers.IO) {
                    val candidate = "$prefix.$host"
                    if (candidate == watchIp) return@async null
                    probeHomeKeyPing(candidate)
                }
            }.awaitAll().firstOrNull { it != null }
            if (found != null) return@coroutineScope found
        }
        null
    }

    private fun probeHomeKeyPing(ip: String): String? {
        return runCatching {
            val conn = (URL("http://$ip:$PHONE_PORT/homekey/ping").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 340
                readTimeout = 450
            }
            try {
                if (conn.responseCode == 200) {
                    val txt = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    if (txt.contains("\"homekey\"")) ip else null
                } else null
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }

    private fun findLocalWatchIpv4(): String? {
        return runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return@runCatching null
            while (interfaces.hasMoreElements()) {
                val nif = interfaces.nextElement()
                if (!nif.isUp || nif.isLoopback) continue
                val addrs = nif.inetAddresses
                while (addrs.hasMoreElements()) {
                    val a = addrs.nextElement()
                    if (a is Inet4Address && !a.isLoopbackAddress) {
                        val ip = a.hostAddress.orEmpty()
                        if (ip.startsWith("192.168.") || ip.startsWith("10.") || ip.startsWith("172.")) {
                            return@runCatching ip
                        }
                    }
                }
            }
            null
        }.getOrNull()
    }
}
