package com.geist.homekey.wear

import android.content.Context
import com.geist.homekey.data.AppSettingEntity
import com.geist.homekey.data.BudgetTransactionEntity
import com.geist.homekey.data.HomeKeyDatabase
import com.geist.homekey.data.HouseDepositEntity
import com.geist.homekey.data.SeedData
import com.geist.homekey.domain.CashFlowIntelligenceV3Engine
import com.geist.homekey.domain.CheckbookAndCashFlowEngine
import com.geist.homekey.domain.HomeBuyerPowerTools
import com.geist.homekey.domain.HomeKeyPowerPlusEngine
import com.geist.homekey.domain.HomeSavingsCalculator
import com.geist.homekey.domain.VirtualBucketsEngine
import com.geist.homekey.widget.HomeKeyWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale
import java.util.UUID

object PhoneWatchSyncServer {

    const val LAN_PORT = 19519

    @Volatile
    private var serverSocket: ServerSocket? = null

    @Volatile
    private var lastWatchPingAtMs: Long = 0L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun ensureStarted(context: Context) {
        if (serverSocket?.isClosed == false) return
        val appCtx = context.applicationContext
        synchronized(this) {
            if (serverSocket?.isClosed == false) return
            Thread(
                {
                    runCatching {
                        val server = ServerSocket(LAN_PORT).apply { reuseAddress = true }
                        serverSocket = server
                        while (!server.isClosed) {
                            val client = runCatching { server.accept() }.getOrNull() ?: break
                            scope.launch { handleClient(appCtx, client) }
                        }
                    }
                },
                "HomeKey-WatchLanServer"
            ).apply {
                isDaemon = true
                start()
            }
        }
    }

    fun isRunning(): Boolean = serverSocket?.isClosed == false

    fun getLastWatchSyncLabel(): String {
        val ts = lastWatchPingAtMs
        if (ts <= 0L) return "Ready on Wi-Fi port $LAN_PORT"
        val secs = ((System.currentTimeMillis() - ts) / 1000L).coerceAtLeast(0L)
        return when {
            secs < 60L -> "Pixel Watch synced ${secs}s ago"
            secs < 3600L -> "Pixel Watch synced ${secs / 60L}m ago"
            else -> "Pixel Watch synced ${secs / 3600L}h ago"
        }
    }

    fun discoverLocalLanIp(): String {
        return runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return@runCatching ""
            val candidates = mutableListOf<String>()
            while (interfaces.hasMoreElements()) {
                val nif = interfaces.nextElement()
                if (!nif.isUp || nif.isLoopback) continue
                val addrs = nif.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        val ip = addr.hostAddress.orEmpty()
                        if (ip.startsWith("192.168.") || ip.startsWith("10.") || ip.startsWith("172.")) {
                            candidates.add(ip)
                        }
                    }
                }
            }
            candidates.firstOrNull { it.startsWith("192.168.") }
                ?: candidates.firstOrNull()
                ?: ""
        }.getOrDefault("")
    }

    private fun handleClient(context: Context, socket: Socket) {
        socket.use { client ->
            client.soTimeout = 5_000
            val reader = BufferedReader(InputStreamReader(client.getInputStream(), Charsets.UTF_8))
            val requestLine = reader.readLine() ?: return
            val parts = requestLine.split(" ")
            val method = parts.getOrNull(0).orEmpty().uppercase(Locale.US)
            val path = parts.getOrNull(1).orEmpty().substringBefore("?")

            var contentLength = 0
            while (true) {
                val header = reader.readLine()
                if (header.isNullOrEmpty()) break
                if (header.startsWith("Content-Length:", ignoreCase = true)) {
                    contentLength = header.substringAfter(":").trim().toIntOrNull() ?: 0
                }
            }

            val bodyText = if (contentLength in 1..65_536) {
                val buf = CharArray(contentLength)
                var readTotal = 0
                while (readTotal < contentLength) {
                    val n = reader.read(buf, readTotal, contentLength - readTotal)
                    if (n <= 0) break
                    readTotal += n
                }
                String(buf, 0, readTotal)
            } else ""

            lastWatchPingAtMs = System.currentTimeMillis()

            if (method == "GET" && path == "/homekey/watch-apk") {
                client.soTimeout = 30_000
                val apkFile = runBlocking(Dispatchers.IO) {
                    val dao = HomeKeyDatabase.getInstance(context).dao()
                    val repo = dao.getSettingValue("githubRepoSlug")
                        ?.ifBlank { com.geist.homekey.network.AppUpdater.DEFAULT_REPO }
                        ?: com.geist.homekey.network.AppUpdater.DEFAULT_REPO
                    val release = com.geist.homekey.network.AppUpdater.checkLatestWatchRelease(repo).getOrNull()
                        ?: return@runBlocking null
                    val targetName = "Watch-HomeKeyBudget-PixelWatch4-${release.tagName}.apk"
                    val cached = java.io.File(java.io.File(context.cacheDir, "updates"), targetName)
                    if (cached.exists() && cached.length() > 50_000L) {
                        cached
                    } else {
                        com.geist.homekey.network.AppUpdater.downloadApkToCache(
                            context = context,
                            downloadUrl = release.apkDownloadUrl,
                            targetFilename = targetName,
                            onProgress = {},
                        ).getOrNull()
                    }
                }
                val rawOut = client.getOutputStream()
                if (apkFile != null && apkFile.exists() && apkFile.length() > 50_000L) {
                    val header = buildString {
                        append("HTTP/1.1 200 OK\r\n")
                        append("Content-Type: application/vnd.android.package-archive\r\n")
                        append("Content-Length: ${apkFile.length()}\r\n")
                        append("Connection: close\r\n\r\n")
                    }
                    rawOut.write(header.toByteArray(Charsets.UTF_8))
                    java.io.FileInputStream(apkFile).use { fis -> fis.copyTo(rawOut) }
                    rawOut.flush()
                } else {
                    val errBytes = """{"ok":false,"error":"Watch APK unavailable"}""".toByteArray(Charsets.UTF_8)
                    val header = "HTTP/1.1 502 Bad Gateway\r\nContent-Type: application/json\r\nContent-Length: ${errBytes.size}\r\nConnection: close\r\n\r\n"
                    rawOut.write(header.toByteArray(Charsets.UTF_8))
                    rawOut.write(errBytes)
                    rawOut.flush()
                }
                return
            }

            val responseJson: String = when {
                method == "GET" && path == "/homekey/ping" -> {
                    JSONObject()
                        .put("ok", true)
                        .put("app", "homekey")
                        .put("port", LAN_PORT)
                        .toString()
                }
                method == "GET" && path == "/homekey/watch-release" -> {
                    runBlocking(Dispatchers.IO) {
                        val dao = HomeKeyDatabase.getInstance(context).dao()
                        val repo = dao.getSettingValue("githubRepoSlug")
                            ?.ifBlank { com.geist.homekey.network.AppUpdater.DEFAULT_REPO }
                            ?: com.geist.homekey.network.AppUpdater.DEFAULT_REPO
                        com.geist.homekey.network.AppUpdater.checkLatestWatchRelease(repo).fold(
                            onSuccess = { info ->
                                JSONObject()
                                    .put("ok", true)
                                    .put("tagName", info.tagName)
                                    .put("versionClean", info.versionClean)
                                    .put("watchApkUrl", info.apkDownloadUrl)
                                    .put("releaseNotes", info.releaseNotes)
                                    .toString()
                            },
                            onFailure = { err ->
                                JSONObject()
                                    .put("ok", false)
                                    .put("error", err.message ?: "GitHub release check failed")
                                    .toString()
                            }
                        )
                    }
                }
                method == "GET" && path == "/homekey/snapshot" -> {
                    runBlocking(Dispatchers.IO) { buildSnapshotJson(context).toString() }
                }
                method == "GET" && path == "/homekey/p2p-household-bundle" -> {
                    runBlocking(Dispatchers.IO) { buildP2pHouseholdBundleResponseJson(context) }
                }
                method == "POST" && path == "/homekey/command" -> {
                    runBlocking(Dispatchers.IO) {
                        executeWatchCommand(context, bodyText)
                        buildSnapshotJson(context).put("commandApplied", true).toString()
                    }
                }
                else -> JSONObject().put("ok", false).put("error", "Not found").toString()
            }

            val bytes = responseJson.toByteArray(Charsets.UTF_8)
            val writer = OutputStreamWriter(client.getOutputStream(), Charsets.UTF_8)
            writer.write("HTTP/1.1 200 OK\r\n")
            writer.write("Content-Type: application/json; charset=utf-8\r\n")
            writer.write("Content-Length: ${bytes.size}\r\n")
            writer.write("Connection: close\r\n\r\n")
            writer.write(responseJson)
            writer.flush()
        }
    }

    suspend fun buildSnapshotJson(context: Context): JSONObject {
        val dao = HomeKeyDatabase.getInstance(context).dao()
        val settings = dao.getAllSettings().associate { it.key to it.value }
        val diamondOnly = settings["diamondOnlyMode"] != "false"
        val allAccounts = dao.getAllFinancialAccounts()
        val scope = HomeBuyerPowerTools.evaluateDiamondScope(allAccounts, diamondOnly)

        val buckets = VirtualBucketsEngine.evaluateBuckets(
            totalRealDiamondCash = scope.eligibleDiamondCashTotal,
            dedicatedHouseAccountCash = scope.eligibleDiamondHouseCash,
            allocation = VirtualBucketsEngine.parseAllocation(settings["virtualBucketsJson"]),
        )

        val rawGoal = dao.getHouseGoal() ?: SeedData.zeroSlateHouseGoal()
        val hasHouseAcct = scope.eligibleAccounts.any { it.accountType == "HOUSE_HYSA" || it.includeInHouseFund }
        val effectiveSaved = when {
            hasHouseAcct || buckets.earmarkedHomeDownPayment > 0.0 -> buckets.effectiveHouseSavedCash
            allAccounts.isNotEmpty() -> 0.0
            else -> rawGoal.currentSavedAmount
        }
        val effectiveGoal = rawGoal.copy(currentSavedAmount = effectiveSaved)
        val cashToClose = HomeSavingsCalculator.computeCashToClose(effectiveGoal)

        val categories = dao.getAllCategories()
        val allEligibleTxs = HomeBuyerPowerTools.filterEligibleTransactions(
            transactions = dao.getAllTransactions(),
            allAccounts = allAccounts,
            diamondOnlyMode = diamondOnly,
        )
        val currentMonthKey = YearMonth.now().toString()
        val monthTxs = allEligibleTxs.filter { it.monthKey == currentMonthKey }
        val budgetSummary = HomeSavingsCalculator.computeMonthlyBudgetSummary(
            monthKey = currentMonthKey,
            goal = effectiveGoal,
            categories = categories,
            monthTransactions = monthTxs,
        )
        val checkbook = CheckbookAndCashFlowEngine.buildRegisterReport(
            monthTransactions = monthTxs,
            allEligibleTransactions = allEligibleTxs,
            eligibleAccounts = scope.eligibleAccounts,
            categories = categories,
        )
        val bills = dao.getAllRecurringBills()
        val safeMove = HomeKeyPowerPlusEngine.computeSafeHouseTransfer(
            eligibleDiamondAccounts = scope.eligibleAccounts,
            recurringBills = bills,
        )

        val today = LocalDate.now()
        val nextBillLabel = findNextBillLabel(bills, today)
        val detected = HomeKeyPowerPlusEngine.detectRecurringBillsFromTransactions(allEligibleTxs, bills)
        val forecast = CashFlowIntelligenceV3Engine.buildThirtyDayCheckingForecast(
            eligibleAccounts = scope.eligibleAccounts,
            recurringBills = bills,
            detectedRecurringBills = detected,
            eligibleTransactions = allEligibleTxs,
            goal = effectiveGoal,
            today = today,
        )
        val watchdog = CashFlowIntelligenceV3Engine.analyzeWatchdogAndVelocity(
            selectedMonthKey = currentMonthKey,
            allEligibleTransactions = allEligibleTxs,
            monthlyBudgetLimitTotal = categories.sumOf { it.monthlyLimit },
            today = today,
        )

        val upcomingTop3Arr = org.json.JSONArray()
        findTopUpcomingBillLabels(bills, today, limit = 3).forEach { upcomingTop3Arr.put(it) }

        val sevenDayFloor = today.minusDays(6).toString()
        val sevenDaySpent = allEligibleTxs
            .filter { it.type == "EXPENSE" && it.dateIso >= sevenDayFloor && it.dateIso <= today.toString() }
            .sumOf { it.amount }
        val streakReport = com.geist.homekey.domain.FlagshipV43Engine.evaluateNoSpendStreakAndChallenge(
            allEligibleTransactions = allEligibleTxs,
            categories = categories,
            today = today,
        )
        val floatReport = com.geist.homekey.domain.FlagshipV44Engine.evaluatePendingFloatShield(
            eligibleAccounts = scope.eligibleAccounts,
            allEligibleTransactions = allEligibleTxs,
            today = today,
        )
        val threeAcct = com.geist.homekey.domain.FlagshipV53Engine.evaluateThreeAccountSmartBudgetAndTransfers(
            eligibleAccounts = scope.eligibleAccounts,
            recurringBills = bills,
            detectedRecurringBills = detected,
            monthTransactions = monthTxs,
            allEligibleTransactions = allEligibleTxs,
            categories = categories,
            goal = effectiveGoal,
            selectedMonthKey = currentMonthKey,
            strategyModeRaw = settings["threeAccountStrategyMode"] ?: "BALANCED_DEBT_AND_SAVE",
            funAllowancePercentRaw = settings["threeAccountFunAllowancePct"]?.toIntOrNull() ?: 15,
            starterEmergencyShieldRaw = settings["threeAccountStarterShieldDollars"]?.toDoubleOrNull() ?: 1_000.0,
            rawRoleAssignmentsJson = settings["threeAccountRoleAssignmentsJson"],
            today = today,
        )
        val wave1Autopilot = com.geist.homekey.domain.FlagshipV54Engine.evaluateWave1ThreeAccountAutopilot(
            threeAcctReport = threeAcct,
            allEligibleTransactions = allEligibleTxs,
            recurringBills = bills,
            detectedRecurringBills = detected,
            houseDeposits = dao.getAllHouseDeposits(),
            categories = categories,
            goal = effectiveGoal,
            rawCheckedPaydayJson = settings["payday3AcctCheckedJson"],
            customExtraInflowDollars = settings["extraInflowCandidateDollars"]?.toDoubleOrNull() ?: 0.0,
            extraInflowFunRewardPercentRaw = settings["extraInflowFunRewardPct"]?.toIntOrNull() ?: 15,
            today = today,
        )

        val hapticEval = com.geist.homekey.domain.FlagshipV64Engine.evaluateWatchHapticNudges(
            watchHapticsEnabled = settings["watchGentleHapticsEnabled"] != "false",
            recurringBills = bills,
            wave1Autopilot = wave1Autopilot,
            today = today,
        )

        return JSONObject()
            .put("ok", true)
            .put("checkingBalance", checkbook.currentCheckingBalance)
            .put("trueAvailableChecking", floatReport.trueAvailableCheckingAfterFloat)
            .put("sevenDaySpent", sevenDaySpent)
            .put("noSpendStreakDays", streakReport.currentNoWantStreakDays)
            .put("totalDiamondCash", buckets.totalRealDiamondCash)
            .put("spendableCash", buckets.spendableUnallocatedCash)
            .put("leftToSpendPerDay", budgetSummary.dailySafeAllowance)
            .put("monthSafeToSpendLeft", budgetSummary.safeToSpendRemaining)
            .put("monthSpent", checkbook.monthMoneyOut)
            .put("homeSaved", effectiveSaved)
            .put("homeTarget", cashToClose.totalCashNeeded)
            .put("homeProgressPct", (cashToClose.progressFraction * 100.0).coerceIn(0.0, 100.0))
            .put("safeSetAsideToday", safeMove.safeToTransferToHouseToday)
            .put("lowestBalance30d", forecast.lowestProjectedBalance)
            .put("lowestBalanceDateLabel", forecast.lowestBalanceShortLabel)
            .put("duplicateAlertCount", watchdog.duplicateAlerts.size)
            .put("nextBillLabel", nextBillLabel)
            .put("upcomingBillsLines", upcomingTop3Arr)
            .put("threeAcctBillsDollars", threeAcct.billsBucket.recommendedTodayBalanceDollars)
            .put("threeAcctFunLeftDollars", wave1Autopilot.funRunwayAndFreeze.funRemainingUntilPaydayDollars)
            .put("threeAcctFunWeekendDollars", wave1Autopilot.funRunwayAndFreeze.weekendFriSunSafeBudgetDollars)
            .put("threeAcctSaveDebtDollars", threeAcct.savingsBucket.recommendedTodayBalanceDollars + threeAcct.immediateExtraDebtKillTodayDollars)
            .put("funFreezeStatusCode", wave1Autopilot.funRunwayAndFreeze.freezeStatusCode)
            .put("hapticShouldTick", hapticEval.shouldTriggerGentleWristTick)
            .put("hapticAlertSignature", hapticEval.alertSignature)
            .put("hapticAlertMessage", hapticEval.wristBannerMessage)
            .put("updatedAtEpochMs", System.currentTimeMillis())
    }

    private suspend fun buildP2pHouseholdBundleResponseJson(context: Context): String {
        val dao = HomeKeyDatabase.getInstance(context).dao()
        val settings = dao.getAllSettings().associate { it.key to it.value }
        val passphrase = settings["p2pHouseholdSyncPassphrase"].orEmpty().trim()
        if (passphrase.length < 4) {
            return JSONObject()
                .put("ok", false)
                .put("error", "Set a 4+ character Household Wi-Fi Passphrase on the sender Pixel first.")
                .toString()
        }
        return runCatching {
            val armored = com.geist.homekey.domain.FlagshipV70Engine.buildEncryptedP2pHouseholdPacket(
                passphrase = passphrase,
                senderDeviceLabel = android.os.Build.MODEL ?: "Pixel",
                savedProperties = dao.getAllSavedProperties(),
                dualBuyerTourRatingsJson = settings["dualBuyerTourRatingsJson"].orEmpty(),
                buyerANickname = settings["buyerANickname"] ?: "Buyer A (Me)",
                buyerBNickname = settings["buyerBNickname"] ?: "Partner / Co-Buyer",
                householdSplitMode = settings["householdSplitMode"] ?: "PROPORTIONAL",
                householdSplitCustomBuyerAPct = settings["householdSplitCustomBuyerAPct"] ?: "50",
                householdSharedUtilitiesMonthlyDollars = settings["householdSharedUtilitiesMonthlyDollars"] ?: "450",
            )
            JSONObject()
                .put("ok", true)
                .put("armoredPacket", armored)
                .toString()
        }.getOrElse { err ->
            JSONObject()
                .put("ok", false)
                .put("error", err.message ?: "Failed to encrypt P2P household bundle")
                .toString()
        }
    }

    private suspend fun executeWatchCommand(context: Context, rawBody: String) {
        if (rawBody.isBlank()) return
        val json = runCatching { JSONObject(rawBody) }.getOrNull() ?: return
        val action = json.optString("action").uppercase(Locale.US)
        val amount = json.optDouble("amount", 0.0)
        if (amount <= 0.0) return

        val rawQueueId = json.optString("clientQueueId", "").replace(Regex("[^A-Za-z0-9_-]"), "").take(24)
        val dao = HomeKeyDatabase.getInstance(context).dao()
        if (rawQueueId.isNotBlank()) {
            val expectedTxId = "tx_watch_$rawQueueId"
            if (dao.getAllTransactions().any { it.id == expectedTxId }) {
                // Already applied from an earlier flush attempt — idempotent no-op!
                return
            }
        }

        val deterministicSuffix = rawQueueId.ifBlank { UUID.randomUUID().toString().take(10) }
        val queuedDateIso = json.optString("queuedDateIso", "").takeIf { Regex("""^\d{4}-\d{2}-\d{2}$""").matches(it) }
        val todayIso = queuedDateIso ?: LocalDate.now().toString()
        val monthKey = todayIso.take(7)
        val now = System.currentTimeMillis()
        val settings = dao.getAllSettings().associate { it.key to it.value }
        val diamondOnly = settings["diamondOnlyMode"] != "false"
        val eligible = dao.getAllFinancialAccounts().filter {
            HomeBuyerPowerTools.isAccountEligibleForMoney(it, diamondOnly)
        }
        val checkingAcct = eligible.firstOrNull { it.accountType == "CHECKING" }

        when (action) {
            "LOG_EXPENSE" -> {
                val title = json.optString("title", "Watch Quick Spend").ifBlank { "Watch Quick Spend" }
                val categoryId = json.optString("categoryId", "cat_dining").ifBlank { "cat_dining" }
                dao.upsertTransaction(
                    BudgetTransactionEntity(
                        id = "tx_watch_$deterministicSuffix",
                        dateIso = todayIso,
                        monthKey = monthKey,
                        type = "EXPENSE",
                        categoryId = categoryId,
                        title = title,
                        amount = amount,
                        note = if (rawQueueId.isNotBlank()) "Synced from Pixel Watch 4 Offline Queue" else "Logged from Pixel Watch 4",
                        accountId = checkingAcct?.id.orEmpty(),
                        sourceChannel = "MANUAL",
                        pendingCloudSync = true,
                        updatedAt = now,
                    )
                )
            }
            "LOG_SET_ASIDE" -> {
                val title = json.optString("title", "Watch Home Set-Aside").ifBlank { "Watch Home Set-Aside" }
                val houseAcct = eligible.firstOrNull { it.accountType == "HOUSE_HYSA" || it.includeInHouseFund }
                if (houseAcct != null) {
                    dao.upsertFinancialAccount(
                        houseAcct.copy(currentBalance = houseAcct.currentBalance + amount, updatedAt = now)
                    )
                } else if (eligible.isNotEmpty()) {
                    val curAlloc = VirtualBucketsEngine.parseAllocation(settings["virtualBucketsJson"])
                    val totalCash = eligible
                        .filter { it.accountType in setOf("CHECKING", "HOUSE_HYSA", "EMERGENCY_SAVINGS") }
                        .sumOf { it.currentBalance.coerceAtLeast(0.0) }
                    val updatedHome = (curAlloc.homeDownPaymentDollars + amount).coerceAtMost(totalCash)
                    dao.upsertSetting(
                        AppSettingEntity(
                            "virtualBucketsJson",
                            VirtualBucketsEngine.serializeAllocation(curAlloc.copy(homeDownPaymentDollars = updatedHome))
                        )
                    )
                }
                dao.upsertHouseDeposit(
                    HouseDepositEntity(
                        id = "dep_watch_$deterministicSuffix",
                        dateIso = todayIso,
                        sourceType = "BUDGET_SWEEP",
                        title = title,
                        amount = amount,
                        note = "Set aside from Pixel Watch 4",
                        updatedAt = now,
                    )
                )
                dao.upsertTransaction(
                    BudgetTransactionEntity(
                        id = "tx_watch_$deterministicSuffix",
                        dateIso = todayIso,
                        monthKey = monthKey,
                        type = "HOUSE_DEPOSIT",
                        categoryId = "house_fund",
                        title = title,
                        amount = amount,
                        note = "Set aside from Pixel Watch 4",
                        accountId = (houseAcct ?: checkingAcct)?.id.orEmpty(),
                        sourceChannel = "MANUAL",
                        pendingCloudSync = true,
                        updatedAt = now,
                    )
                )
            }
        }
        HomeKeyWidgetProvider.refreshAllWidgets(context)
    }

    fun findNextBillLabel(
        bills: List<com.geist.homekey.data.RecurringBillEntity>,
        today: LocalDate = LocalDate.now(),
    ): String {
        if (bills.isEmpty()) return "No recurring bills added yet"
        val ym = YearMonth.from(today)
        val upcoming = bills.map { bill ->
            val dueThis = ym.atDay(bill.dueDayOfMonth.coerceIn(1, ym.lengthOfMonth()))
            val nextDate = if (dueThis.isBefore(today) || bill.lastPaidMonthKey == ym.toString()) {
                val nYm = ym.plusMonths(1)
                nYm.atDay(bill.dueDayOfMonth.coerceIn(1, nYm.lengthOfMonth()))
            } else {
                dueThis
            }
            bill to nextDate
        }.minByOrNull { it.second } ?: return "No upcoming bills"

        val (bill, date) = upcoming
        return String.format(
            Locale.US,
            "%s · $%,.0f due %s %d",
            bill.title.take(18),
            bill.amount,
            date.month.name.take(3).lowercase(Locale.US).replaceFirstChar { it.uppercase() },
            date.dayOfMonth,
        )
    }

    fun findTopUpcomingBillLabels(
        bills: List<com.geist.homekey.data.RecurringBillEntity>,
        today: LocalDate = LocalDate.now(),
        limit: Int = 3,
    ): List<String> {
        if (bills.isEmpty()) return emptyList()
        val ym = YearMonth.from(today)
        return bills.map { bill ->
            val dueThis = ym.atDay(bill.dueDayOfMonth.coerceIn(1, ym.lengthOfMonth()))
            val nextDate = if (dueThis.isBefore(today) || bill.lastPaidMonthKey == ym.toString()) {
                val nYm = ym.plusMonths(1)
                nYm.atDay(bill.dueDayOfMonth.coerceIn(1, nYm.lengthOfMonth()))
            } else {
                dueThis
            }
            bill to nextDate
        }
            .sortedBy { it.second }
            .take(limit)
            .map { (bill, date) ->
                String.format(
                    Locale.US,
                    "%s · $%,.0f (%s %d)",
                    bill.title.take(15),
                    bill.amount,
                    date.month.name.take(3).lowercase(Locale.US).replaceFirstChar { it.uppercase() },
                    date.dayOfMonth,
                )
            }
    }
}
