package com.geist.homekey.wearapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val WatchDarkColors = darkColorScheme(
    primary = Color(0xFF52B788),
    secondary = Color(0xFFE9BC62),
    background = Color(0xFF000000),
    surface = Color(0xFF132C21),
    onSurface = Color(0xFFF3F8F5),
)

class WatchMainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WatchStoreAndClient.ensureLoaded(applicationContext)
        val quickAction = intent?.getStringExtra("quickTileAction").orEmpty()

        setContent {
            MaterialTheme(colorScheme = WatchDarkColors) {
                HomeKeyWatchScreen(initialTileAction = quickAction)
            }
        }
    }
}

@Composable
private fun HomeKeyWatchScreen(initialTileAction: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snap by WatchStoreAndClient.snapshot.collectAsStateWithLifecycle()
    val installerCallbackNote by WatchOtaUpdater.lastInstallerStatus.collectAsStateWithLifecycle()

    var statusNote by remember { mutableStateOf("") }
    var isBusy by remember { mutableStateOf(false) }
    var showPairEditor by remember { mutableStateOf(false) }
    var ipInput by remember(snap.phoneHostIp) { mutableStateOf(snap.phoneHostIp) }
    var customAmount by remember { mutableStateOf(25.0) }

    var latestWatchRelease by remember { mutableStateOf<WatchReleaseUpdateInfo?>(null) }
    var watchUpdateChecking by remember { mutableStateOf(false) }
    var watchDownloadProgress by remember { mutableStateOf<Int?>(null) }
    var watchUpdateNote by remember { mutableStateOf("") }
    var pendingDownloadedApk by remember { mutableStateOf<java.io.File?>(null) }

    fun checkWatchUpdate(silent: Boolean = false) {
        if (watchUpdateChecking) return
        watchUpdateChecking = true
        if (!silent) watchUpdateNote = "Checking for Watch update…"
        scope.launch {
            WatchOtaUpdater.checkLatestWatchRelease(
                currentVersion = BuildConfig.VERSION_NAME,
                phoneHostIp = snap.phoneHostIp,
            ).fold(
                onSuccess = { info ->
                    watchUpdateChecking = false
                    latestWatchRelease = info
                    if (!silent) {
                        watchUpdateNote = if (info.isNewer) {
                            "Update ${info.tagName} ready (${info.sourceLabel})!"
                        } else {
                            "Up to date (v${BuildConfig.VERSION_NAME})"
                        }
                    }
                },
                onFailure = { err ->
                    watchUpdateChecking = false
                    if (!silent) {
                        watchUpdateNote = err.message ?: "Update check failed"
                    }
                }
            )
        }
    }

    fun downloadAndInstallWatchUpdate(info: WatchReleaseUpdateInfo) {
        if (watchDownloadProgress != null) return
        watchDownloadProgress = 0
        watchUpdateNote = "Downloading ${info.tagName}…"
        scope.launch {
            WatchOtaUpdater.downloadWatchApkToCache(
                context = context,
                info = info,
                onProgress = { pct -> watchDownloadProgress = pct },
            ).fold(
                onSuccess = { apkFile ->
                    watchDownloadProgress = null
                    pendingDownloadedApk = apkFile
                    when (WatchOtaUpdater.promptInstallWatchApk(context, apkFile)) {
                        WatchInstallLaunchResult.INSTALLER_PROMPT_LAUNCHED -> {
                            watchUpdateNote = "Installer launched for ${info.tagName}"
                        }
                        WatchInstallLaunchResult.OPENED_UNKNOWN_SOURCES_SETTINGS -> {
                            watchUpdateNote = "Allow Unknown Apps, then tap Resume Install"
                        }
                        WatchInstallLaunchResult.FAILED -> {
                            watchUpdateNote = "Wear OS blocked install — use Phone Push Watch APK"
                        }
                    }
                },
                onFailure = { err ->
                    watchDownloadProgress = null
                    watchUpdateNote = "Download error: ${err.message}"
                }
            )
        }
    }

    fun triggerSync() {
        val hadQueued = WatchStoreAndClient.pendingQueue.value.size
        isBusy = true
        statusNote = if (hadQueued > 0) "Flushing $hadQueued queued & syncing…" else "Syncing with Pixel…"
        scope.launch {
            WatchStoreAndClient.syncFromPhone(context).fold(
                onSuccess = {
                    isBusy = false
                    val left = WatchStoreAndClient.pendingQueue.value.size
                    statusNote = if (hadQueued > 0 && left == 0) {
                        "Flushed $hadQueued offline log(s) & synced!"
                    } else {
                        "Synced live Diamond data"
                    }
                },
                onFailure = { err ->
                    isBusy = false
                    statusNote = err.message ?: "Sync failed"
                }
            )
        }
    }

    fun triggerQuickCommand(action: String, title: String, amount: Double, catId: String = "cat_dining") {
        isBusy = true
        statusNote = "Logging $title…"
        scope.launch {
            WatchStoreAndClient.sendQuickCommand(context, action, title, amount, catId).fold(
                onSuccess = { (_, wasQueuedOffline) ->
                    isBusy = false
                    statusNote = if (wasQueuedOffline) {
                        "📦 Queued $title (${WatchDiamondSnapshot.fmtWhole(amount)}) offline — syncs on Wi-Fi"
                    } else {
                        "Logged $title (${WatchDiamondSnapshot.fmtWhole(amount)})"
                    }
                },
                onFailure = { err ->
                    isBusy = false
                    statusNote = err.message ?: "Queued offline"
                }
            )
        }
    }

    val pendingQueue by WatchStoreAndClient.pendingQueue.collectAsStateWithLifecycle()
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    var wristHapticsMuted by remember { mutableStateOf(WatchStoreAndClient.isWristHapticsMuted(context)) }

    val watchSpeechLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == android.app.Activity.RESULT_OK) {
            val top = res.data
                ?.getStringArrayListExtra(android.speech.RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                .orEmpty()
                .trim()
            val parsed = WatchDiamondSnapshot.parseWristSpokenExpense(top)
            if (parsed != null) {
                val (title, amt, cat) = parsed
                val act = if (cat == "house_fund") "LOG_SET_ASIDE" else "LOG_EXPENSE"
                triggerQuickCommand(act, title, amt, cat)
            } else if (top.isNotBlank()) {
                statusNote = "Include dollar amount (e.g. \"14 dollars lunch\")"
            }
        }
    }

    LaunchedEffect(snap.hapticAlertSignature, snap.hapticShouldTick, wristHapticsMuted) {
        if (snap.hapticShouldTick && !wristHapticsMuted &&
            WatchStoreAndClient.consumeNewHapticSignatureIfUnseen(context, snap.hapticAlertSignature)
        ) {
            runCatching {
                val vib = context.getSystemService(android.os.Vibrator::class.java)
                vib?.vibrate(android.os.VibrationEffect.createPredefined(android.os.VibrationEffect.EFFECT_TICK))
            }
        }
    }

    LaunchedEffect(Unit) {
        if (initialTileAction == "quick_set_aside") {
            triggerQuickCommand("LOG_SET_ASIDE", "Watch Home Set-Aside", 100.0, "house_fund")
        } else {
            triggerSync()
            if (initialTileAction == "open_spend_check") {
                runCatching { listState.scrollToItem(3) }
            }
        }
        checkWatchUpdate(silent = true)
    }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 26.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        // 1. Top Brand Capsule (dynamic version from BuildConfig)
        item {
            Surface(
                shape = CircleShape,
                color = Color(0xFF153224),
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable { triggerSync() },
            ) {
                Text(
                    text = if (isBusy) "HOMEKEY · SYNCING…" else "HOMEKEY v${BuildConfig.VERSION_NAME} · DIAMOND",
                    color = Color(0xFFE9BC62),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                )
            }
        }

        // 1a. v7.0 Offline Store-and-Forward Queue Pill (appears automatically when wrist logs are queued offline)
        if (pendingQueue.isNotEmpty()) {
            item {
                WatchActionPill(
                    label = "📦 ${pendingQueue.size} Queued Offline · Tap to Sync",
                    bg = Color(0xFF292214),
                    fg = Color(0xFFE9BC62),
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { triggerSync() },
                )
            }
        }

        // 1b. Auto-Detected Newer Watch Update Pill (lights up automatically when a new release ships)
        val availUpdate = latestWatchRelease
        if (availUpdate != null && availUpdate.isNewer) {
            item {
                WatchActionPill(
                    label = if (watchDownloadProgress != null) {
                        "Downloading ${availUpdate.tagName} (${watchDownloadProgress}%)…"
                    } else {
                        "⬆ Update Watch → ${availUpdate.tagName}"
                    },
                    bg = Color(0xFFE9BC62),
                    fg = Color(0xFF071913),
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { downloadAndInstallWatchUpdate(availUpdate) },
                )
            }
        }

        // 2. Hero Checking & Daily Safe-to-Spend Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFF132C21),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = "CHECKING",
                        color = Color(0xFFA7F3D0),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = WatchDiamondSnapshot.fmtWhole(snap.checkingBalance),
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = "Left: ${WatchDiamondSnapshot.fmtWhole(snap.leftToSpendPerDay)}/day · Out ${WatchDiamondSnapshot.fmtWhole(snap.monthSpent)}",
                        color = Color(0xFFD8F3E5),
                        fontSize = 10.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // 2a. Wave 1 (v5.4.0) Pixel Watch 4 "3-Account Glance" & Fun Weekend Runway Card
        item {
            val freezeWarn = snap.funFreezeStatusCode == "FREEZE_UNTIL_PAYDAY"
            val watchWarn = snap.funFreezeStatusCode == "WATCH_80_PCT"
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = when {
                    freezeWarn -> Color(0xFF2D1917)
                    watchWarn -> Color(0xFF292214)
                    else -> Color(0xFF15261F)
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                ) {
                    Text(
                        text = when {
                            freezeWarn -> "3-ACCT · FUN CARD AT $0"
                            watchWarn -> "3-ACCT · FUN >80% USED"
                            else -> "3-ACCOUNT LIVE GLANCE"
                        },
                        color = if (freezeWarn) Color(0xFFFCA5A5) else Color(0xFFE9BC62),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                            Text("Bills", color = Color(0xFFA6B8AE), fontSize = 8.5.sp)
                            Text(
                                text = WatchDiamondSnapshot.fmtWhole(snap.threeAcctBillsDollars),
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                            Text("Fun Left", color = Color(0xFFE9BC62), fontSize = 8.5.sp)
                            Text(
                                text = WatchDiamondSnapshot.fmtWhole(snap.threeAcctFunLeftDollars),
                                color = if (freezeWarn) Color(0xFFF87171) else Color(0xFFE9BC62),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                            Text("Save/Debt", color = Color(0xFFA7F3D0), fontSize = 8.5.sp)
                            Text(
                                text = WatchDiamondSnapshot.fmtWhole(snap.threeAcctSaveDebtDollars),
                                color = Color(0xFF52B788),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                            )
                        }
                    }
                    Text(
                        text = "Weekend Fun Cap: ${WatchDiamondSnapshot.fmtWhole(snap.threeAcctFunWeekendDollars)}",
                        color = Color(0xFFD8F3E5),
                        fontSize = 9.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // 2b. v3.0.0 30-Day Lowest Balance Radar & Duplicate-Charge Watchdog Card
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (snap.duplicateAlertCount > 0 || (snap.hasSyncedOnce && snap.lowestBalance30d < 250.0)) {
                    Color(0xFF2B1C16)
                } else {
                    Color(0xFF13231D)
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                ) {
                    Text(
                        text = "30-DAY RADAR & WATCHDOG",
                        color = Color(0xFFE9BC62),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = "30d Low: ${WatchDiamondSnapshot.fmtWhole(snap.lowestBalance30d)} (${snap.lowestBalanceDateLabel})",
                        color = Color.White,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (snap.duplicateAlertCount > 0) {
                            "⚠ ${snap.duplicateAlertCount} Duplicate Charge Alert(s)"
                        } else {
                            "✓ Watchdog Clean · Safe +${WatchDiamondSnapshot.fmtWhole(snap.safeSetAsideToday)}"
                        },
                        color = if (snap.duplicateAlertCount > 0) Color(0xFFFCA5A5) else Color(0xFFA7F3D0),
                        fontSize = 9.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // 2c. v4.0.0 Wrist "Can I Buy This?" Live Safety Check Card ($50 / $100 / $250)
        item {
            var testAmt by remember { mutableStateOf(100.0) }
            val verdict = remember(snap, testAmt) { snap.evaluateWristPurchaseCheck(testAmt) }
            val badgeCol = when (verdict.level) {
                "SAFE" -> Color(0xFF52B788)
                "CAUTION" -> Color(0xFFE9BC62)
                else -> Color(0xFFF87171)
            }
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF13221B),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                ) {
                    Text(
                        text = "CAN I BUY THIS? (WRIST CHECK)",
                        color = Color(0xFFA6B8AE),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        listOf(50.0, 100.0, 250.0).forEach { candidate ->
                            val sel = testAmt == candidate
                            WatchActionPill(
                                label = WatchDiamondSnapshot.fmtWhole(candidate),
                                bg = if (sel) Color(0xFFE9BC62) else Color(0xFF1F3128),
                                fg = if (sel) Color(0xFF071913) else Color.White,
                                modifier = Modifier.weight(1f),
                                onClick = { testAmt = candidate },
                            )
                        }
                    }
                    Text(
                        text = verdict.badgeLabel,
                        color = badgeCol,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = verdict.detailLabel,
                        color = Color(0xFFD8F3E5),
                        fontSize = 9.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // 3. Home Goal Progress & Upcoming 3 Bills Countdown Card
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF19241E),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Home Goal",
                            color = Color(0xFFE9BC62),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "${snap.homeProgressPct.roundToInt()}% (${WatchDiamondSnapshot.fmtWhole(snap.homeSaved)})",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                    LinearProgressIndicator(
                        progress = { (snap.homeProgressPct / 100.0).toFloat().coerceIn(0f, 1f) },
                        color = Color(0xFFE9BC62),
                        trackColor = Color.White.copy(alpha = 0.16f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(CircleShape),
                    )
                    if (snap.upcomingBillsLines.isNotEmpty()) {
                        snap.upcomingBillsLines.take(3).forEach { billLine ->
                            Text(
                                text = "• $billLine",
                                color = Color(0xFFD1E2D9),
                                fontSize = 9.8.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    } else {
                        Text(
                            text = snap.nextBillLabel,
                            color = Color(0xFFA6B8AE),
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        // 4. 1-Tap Wrist Quick Spend, Voice Log & Gentle Haptic Controls
        if (snap.hapticShouldTick && snap.hapticAlertMessage.isNotBlank()) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF292214),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "🔔 ${snap.hapticAlertMessage}",
                        color = Color(0xFFE9BC62),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }
        }

        item {
            Text(
                text = "QUICK WRIST & VOICE LOG",
                color = Color(0xFFA6B8AE),
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
            )
        }

        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                WatchActionPill(
                    label = "🎙 Voice Log",
                    bg = Color(0xFF2E8564),
                    fg = Color.White,
                    modifier = Modifier.weight(1.2f),
                    onClick = {
                        val intent = android.content.Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(
                                android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
                            )
                            putExtra(android.speech.RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                            putExtra(android.speech.RecognizerIntent.EXTRA_PROMPT, "Say e.g. \"14 dollars lunch\"")
                        }
                        runCatching { watchSpeechLauncher.launch(intent) }
                            .onFailure { statusNote = "Voice input unavailable" }
                    },
                )
                WatchActionPill(
                    label = if (wristHapticsMuted) "🔕 Muted" else "🔔 Haptic",
                    bg = Color(0xFF1E2D26),
                    fg = Color(0xFFD8F3E5),
                    modifier = Modifier.weight(0.9f),
                    onClick = {
                        val next = !wristHapticsMuted
                        wristHapticsMuted = next
                        WatchStoreAndClient.setWristHapticsMuted(context, next)
                        statusNote = if (next) "Wrist haptics muted" else "Gentle wrist ticks on"
                    },
                )
            }
        }

        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                WatchActionPill(
                    label = "-$6 Coffee",
                    bg = Color(0xFF1E2D26),
                    fg = Color.White,
                    modifier = Modifier.weight(1f),
                    onClick = { triggerQuickCommand("LOG_EXPENSE", "Coffee", 6.0, "cat_dining") },
                )
                WatchActionPill(
                    label = "-$15 Lunch",
                    bg = Color(0xFF1E2D26),
                    fg = Color.White,
                    modifier = Modifier.weight(1f),
                    onClick = { triggerQuickCommand("LOG_EXPENSE", "Lunch", 15.0, "cat_dining") },
                )
            }
        }

        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                WatchActionPill(
                    label = "-$45 Gas",
                    bg = Color(0xFF1E2D26),
                    fg = Color.White,
                    modifier = Modifier.weight(1f),
                    onClick = { triggerQuickCommand("LOG_EXPENSE", "Gas Fill-Up", 45.0, "cat_transport") },
                )
                WatchActionPill(
                    label = "+$100 Home",
                    bg = Color(0xFFE9BC62),
                    fg = Color(0xFF071913),
                    modifier = Modifier.weight(1f),
                    onClick = { triggerQuickCommand("LOG_SET_ASIDE", "Watch Home Set-Aside", 100.0, "house_fund") },
                )
            }
        }

        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                WatchActionPill(
                    label = "-$35 Groc",
                    bg = Color(0xFF1E2D26),
                    fg = Color.White,
                    modifier = Modifier.weight(1f),
                    onClick = { triggerQuickCommand("LOG_EXPENSE", "Groceries", 35.0, "cat_groceries") },
                )
                WatchActionPill(
                    label = "-$25 Fun",
                    bg = Color(0xFF1E2D26),
                    fg = Color.White,
                    modifier = Modifier.weight(1f),
                    onClick = { triggerQuickCommand("LOG_EXPENSE", "Weekend Fun", 25.0, "cat_fun") },
                )
            }
        }

        // 4b. Wave 10 Custom Dollar Stepper + 6 Selectable Wrist Category Chips
        item {
            val wristCategories = remember {
                listOf(
                    Triple("Dining", "cat_dining", "Watch Dining"),
                    Triple("Groc", "cat_groceries", "Watch Groceries"),
                    Triple("Gas", "cat_transport", "Watch Gas/Transit"),
                    Triple("Shop", "cat_shopping", "Watch Shopping"),
                    Triple("Fun", "cat_fun", "Watch Fun"),
                    Triple("Bills", "cat_utilities", "Watch Utility/Bill"),
                )
            }
            var selectedCatIdx by remember { mutableStateOf(0) }
            val activeCat = wristCategories[selectedCatIdx]

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF14211B),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                ) {
                    Text(
                        text = "CUSTOM $ + CATEGORY",
                        color = Color(0xFFA6B8AE),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    wristCategories.chunked(3).forEachIndexed { rowIdx, rowList ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            rowList.forEachIndexed { colIdx, item ->
                                val idx = rowIdx * 3 + colIdx
                                val isSel = idx == selectedCatIdx
                                WatchActionPill(
                                    label = item.first,
                                    bg = if (isSel) Color(0xFFE9BC62) else Color(0xFF1F3128),
                                    fg = if (isSel) Color(0xFF071913) else Color.White,
                                    modifier = Modifier.weight(1f),
                                    onClick = { selectedCatIdx = idx },
                                )
                            }
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        WatchActionPill(
                            label = "-$10",
                            bg = Color(0xFF22332B),
                            fg = Color.White,
                            modifier = Modifier.weight(1f),
                            onClick = { customAmount = (customAmount - 10.0).coerceAtLeast(5.0) },
                        )
                        Text(
                            text = WatchDiamondSnapshot.fmtWhole(customAmount),
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1.1f),
                        )
                        WatchActionPill(
                            label = "+$25",
                            bg = Color(0xFF22332B),
                            fg = Color.White,
                            modifier = Modifier.weight(1f),
                            onClick = { customAmount = (customAmount + 25.0).coerceAtMost(5_000.0) },
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        WatchActionPill(
                            label = "${activeCat.first} ${WatchDiamondSnapshot.fmtWhole(customAmount)}",
                            bg = Color(0xFF2A3A33),
                            fg = Color.White,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                triggerQuickCommand("LOG_EXPENSE", activeCat.third, customAmount, activeCat.second)
                            },
                        )
                        WatchActionPill(
                            label = "+Home ${WatchDiamondSnapshot.fmtWhole(customAmount)}",
                            bg = Color(0xFF52B788),
                            fg = Color(0xFF071913),
                            modifier = Modifier.weight(1f),
                            onClick = {
                                triggerQuickCommand("LOG_SET_ASIDE", "Watch Custom Set-Aside", customAmount, "house_fund")
                            },
                        )
                    }
                }
            }
        }

        if (statusNote.isNotBlank()) {
            item {
                Text(
                    text = statusNote,
                    color = Color(0xFFA7F3D0),
                    fontSize = 10.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 8.dp),
                )
            }
        }

        // 5. Phone Pairing / Wi-Fi Sync Controls
        item {
            WatchActionPill(
                label = if (snap.phoneHostIp.isNotBlank()) "Phone ${snap.phoneHostIp}" else "Pair Pixel Phone IP",
                bg = Color(0xFF141E19),
                fg = Color(0xFFA6B8AE),
                modifier = Modifier.fillMaxWidth(),
                onClick = { showPairEditor = !showPairEditor },
            )
        }

        if (showPairEditor) {
            item {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    OutlinedTextField(
                        value = ipInput,
                        onValueChange = { ipInput = it },
                        label = { Text("Phone IP", fontSize = 10.sp) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(
                        onClick = {
                            WatchStoreAndClient.savePhoneIp(context, ipInput)
                            showPairEditor = false
                            triggerSync()
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF52B788),
                            contentColor = Color(0xFF071913),
                        ),
                    ) {
                        Text("Save & Sync", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 6. Built-In Pixel Watch 4 OTA Auto-Updater Card
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF13221B),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = "WATCH OTA UPDATER · v${BuildConfig.VERSION_NAME}",
                        color = Color(0xFFE9BC62),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )

                    val dlPct = watchDownloadProgress
                    if (dlPct != null) {
                        LinearProgressIndicator(
                            progress = { (dlPct / 100f).coerceIn(0f, 1f) },
                            color = Color(0xFF52B788),
                            trackColor = Color.White.copy(alpha = 0.16f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(CircleShape),
                        )
                    }

                    val rel = latestWatchRelease
                    if (rel != null && rel.isNewer) {
                        WatchActionPill(
                            label = if (dlPct != null) "Downloading ${dlPct}%…" else "Install ${rel.tagName} Now",
                            bg = Color(0xFF52B788),
                            fg = Color(0xFF071913),
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { downloadAndInstallWatchUpdate(rel) },
                        )
                    } else {
                        WatchActionPill(
                            label = if (watchUpdateChecking) "Checking…" else "Check Watch Update",
                            bg = Color(0xFF1F332A),
                            fg = Color.White,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { checkWatchUpdate(silent = false) },
                        )
                    }

                    val readyApk = pendingDownloadedApk
                    if (readyApk != null && readyApk.exists()) {
                        WatchActionPill(
                            label = "Resume Install",
                            bg = Color(0xFFE9BC62),
                            fg = Color(0xFF071913),
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { WatchOtaUpdater.promptInstallWatchApk(context, readyApk) },
                        )
                    }

                    val combinedWatchMsg = listOf(watchUpdateNote, installerCallbackNote)
                        .filter { it.isNotBlank() }
                        .distinct()
                        .joinToString(" · ")
                    if (combinedWatchMsg.isNotBlank()) {
                        Text(
                            text = combinedWatchMsg,
                            color = Color(0xFFA7F3D0),
                            fontSize = 9.5.sp,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(14.dp)) }
    }
}

@Composable
private fun WatchActionPill(
    label: String,
    bg: Color,
    fg: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(CircleShape)
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 9.dp),
    ) {
        Text(
            text = label,
            color = fg,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
