package com.geist.homekey.wearapp

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

data class WatchReleaseUpdateInfo(
    val tagName: String,
    val versionClean: String,
    val primaryDownloadUrl: String,
    val fallbackGitHubUrl: String,
    val releaseNotes: String,
    val isNewer: Boolean,
    val sourceLabel: String,
)

enum class WatchInstallLaunchResult {
    INSTALLER_PROMPT_LAUNCHED,
    OPENED_UNKNOWN_SOURCES_SETTINGS,
    FAILED,
}

object WatchOtaUpdater {

    const val DEFAULT_REPO = "geisty3-design/homekey-budget-android"
    const val ACTION_WATCH_INSTALL_STATUS = "com.geist.homekey.watch.ACTION_INSTALL_STATUS"

    private val _lastInstallerStatus = MutableStateFlow("")
    val lastInstallerStatus: StateFlow<String> = _lastInstallerStatus

    fun reportInstallerStatus(message: String) {
        _lastInstallerStatus.value = message
    }

    fun isWatchAssetName(name: String): Boolean {
        if (!name.endsWith(".apk", ignoreCase = true)) return false
        return name.startsWith("Watch-", ignoreCase = true) ||
            name.contains("PixelWatch", ignoreCase = true) ||
            name.contains("-watch", ignoreCase = true)
    }

    fun isRemoteVersionNewer(remote: String, current: String): Boolean {
        val rParts = remote.removePrefix("v").removePrefix("V").split(".", "-").mapNotNull { it.toIntOrNull() }
        val cParts = current.removePrefix("v").removePrefix("V").split(".", "-").mapNotNull { it.toIntOrNull() }
        val maxLen = maxOf(rParts.size, cParts.size)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val c = cParts.getOrElse(i) { 0 }
            if (r > c) return true
            if (r < c) return false
        }
        return false
    }

    fun parseGitHubWatchReleaseJson(
        rawBody: String,
        currentVersion: String,
        repoSlug: String = DEFAULT_REPO,
    ): WatchReleaseUpdateInfo {
        val json = JSONObject(rawBody)
        val tagName = json.optString("tag_name", "v1.0.0")
        val remoteVer = tagName.removePrefix("v").removePrefix("V").trim()
        val notes = json.optString("body", "").trim().take(240)

        var preferredWatchUrl = ""
        var fallbackWatchUrl = ""
        val assets = json.optJSONArray("assets")
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val name = asset.optString("name", "")
                if (!isWatchAssetName(name)) continue
                val url = asset.optString("browser_download_url", "")
                if (name.equals("Watch-HomeKeyBudget-PixelWatch4.apk", ignoreCase = true)) {
                    preferredWatchUrl = url
                } else if (fallbackWatchUrl.isBlank()) {
                    fallbackWatchUrl = url
                }
            }
        }
        val resolvedUrl = preferredWatchUrl.ifBlank {
            fallbackWatchUrl.ifBlank {
                "https://github.com/$repoSlug/releases/download/$tagName/Watch-HomeKeyBudget-PixelWatch4.apk"
            }
        }

        return WatchReleaseUpdateInfo(
            tagName = tagName,
            versionClean = remoteVer,
            primaryDownloadUrl = resolvedUrl,
            fallbackGitHubUrl = resolvedUrl,
            releaseNotes = notes,
            isNewer = isRemoteVersionNewer(remoteVer, currentVersion),
            sourceLabel = "GitHub Releases",
        )
    }

    suspend fun checkLatestWatchRelease(
        currentVersion: String,
        phoneHostIp: String = "",
        repoSlug: String = DEFAULT_REPO,
    ): Result<WatchReleaseUpdateInfo> = withContext(Dispatchers.IO) {
        // 1. Try fast paired Pixel phone Wi-Fi relay first if IP is known
        if (phoneHostIp.isNotBlank()) {
            val phoneRelay = runCatching {
                val conn = (URL("http://$phoneHostIp:${WatchStoreAndClient.PHONE_PORT}/homekey/watch-release")
                    .openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 2_400
                    readTimeout = 4_500
                }
                val txt = try {
                    if (conn.responseCode !in 200..299) error("HTTP ${conn.responseCode}")
                    conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                } finally {
                    conn.disconnect()
                }
                val obj = JSONObject(txt)
                if (!obj.optBoolean("ok", false)) error(obj.optString("error", "Phone relay unavailable"))
                val tag = obj.optString("tagName", "v1.0.0")
                val remoteVer = obj.optString("versionClean", tag.removePrefix("v"))
                val ghUrl = obj.optString("watchApkUrl", "")
                val lanApkUrl = "http://$phoneHostIp:${WatchStoreAndClient.PHONE_PORT}/homekey/watch-apk"
                WatchReleaseUpdateInfo(
                    tagName = tag,
                    versionClean = remoteVer,
                    primaryDownloadUrl = lanApkUrl,
                    fallbackGitHubUrl = ghUrl,
                    releaseNotes = obj.optString("releaseNotes", ""),
                    isNewer = isRemoteVersionNewer(remoteVer, currentVersion),
                    sourceLabel = "Pixel Wi-Fi Relay",
                )
            }
            if (phoneRelay.isSuccess) return@withContext phoneRelay
        }

        // 2. Direct standalone GitHub Releases check over Watch Wi-Fi / LTE
        runCatching {
            val cleanedRepo = repoSlug.trim().removePrefix("https://github.com/").trim('/')
            val apiUrl = "https://api.github.com/repos/$cleanedRepo/releases/latest"
            val conn = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 8_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "HomeKeyWatch-WearOS/$currentVersion")
            }
            val body = try {
                if (conn.responseCode !in 200..299) {
                    throw IllegalStateException("GitHub HTTP ${conn.responseCode}")
                }
                BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
            } finally {
                conn.disconnect()
            }
            parseGitHubWatchReleaseJson(body, currentVersion, cleanedRepo)
        }
    }

    suspend fun downloadWatchApkToCache(
        context: Context,
        info: WatchReleaseUpdateInfo,
        onProgress: (Int) -> Unit,
    ): Result<File> = withContext(Dispatchers.IO) {
        val primaryAttempt = runCatching {
            downloadFromUrl(context, info.primaryDownloadUrl, onProgress)
        }
        if (primaryAttempt.isSuccess) return@withContext primaryAttempt

        if (info.fallbackGitHubUrl.isNotBlank() && info.fallbackGitHubUrl != info.primaryDownloadUrl) {
            return@withContext runCatching {
                downloadFromUrl(context, info.fallbackGitHubUrl, onProgress)
            }
        }
        primaryAttempt
    }

    private fun downloadFromUrl(
        context: Context,
        downloadUrl: String,
        onProgress: (Int) -> Unit,
    ): File {
        require(downloadUrl.isNotBlank()) { "No Watch APK URL found in release." }
        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        val targetFile = File(updatesDir, "Watch-HomeKeyBudget-latest.apk")

        val conn = (URL(downloadUrl).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = true
            connectTimeout = 10_000
            readTimeout = 20_000
            setRequestProperty("User-Agent", "HomeKeyWatch-OTA-Updater")
        }
        try {
            if (conn.responseCode !in 200..299) {
                throw IllegalStateException("Download HTTP ${conn.responseCode}")
            }
            val total = conn.contentLengthLong
            var downloaded = 0L
            conn.inputStream.use { input ->
                FileOutputStream(targetFile).use { output ->
                    val buf = ByteArray(8 * 1024)
                    while (true) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        output.write(buf, 0, read)
                        downloaded += read
                        if (total > 0L) {
                            onProgress(((downloaded * 100L) / total).toInt().coerceIn(0, 100))
                        }
                    }
                }
            }
            if (targetFile.length() < 50_000L) {
                throw IllegalStateException("Downloaded APK appears incomplete (${targetFile.length()} bytes).")
            }
            onProgress(100)
            return targetFile
        } finally {
            conn.disconnect()
        }
    }

    fun promptInstallWatchApk(
        context: Context,
        apkFile: File,
    ): WatchInstallLaunchResult {
        val appCtx = context.applicationContext
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !appCtx.packageManager.canRequestPackageInstalls()) {
            val permIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${appCtx.packageName}"),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val launchedSettings = runCatching {
                appCtx.startActivity(permIntent)
                true
            }.getOrDefault(false)
            if (launchedSettings) {
                return WatchInstallLaunchResult.OPENED_UNKNOWN_SOURCES_SETTINGS
            }
        }

        // Primary path on Wear OS: PackageInstaller Session API (streams signed APK into system PackageInstaller)
        val sessionCommitted = runCatching {
            val installer = appCtx.packageManager.packageInstaller
            val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
                setAppPackageName(appCtx.packageName)
            }
            val sessionId = installer.createSession(params)
            installer.openSession(sessionId).use { session ->
                FileInputStream(apkFile).use { input ->
                    session.openWrite("watch_ota.apk", 0, apkFile.length()).use { out ->
                        input.copyTo(out)
                        session.fsync(out)
                    }
                }
                val callbackIntent = Intent(appCtx, WatchInstallStatusReceiver::class.java).apply {
                    action = ACTION_WATCH_INSTALL_STATUS
                    setPackage(appCtx.packageName)
                }
                val pendingFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
                } else {
                    PendingIntent.FLAG_UPDATE_CURRENT
                }
                val pending = PendingIntent.getBroadcast(appCtx, sessionId, callbackIntent, pendingFlags)
                session.commit(pending.intentSender)
            }
            true
        }.getOrDefault(false)

        if (sessionCommitted) {
            return WatchInstallLaunchResult.INSTALLER_PROMPT_LAUNCHED
        }

        // Fallback path: FileProvider ACTION_VIEW package-archive intent
        return runCatching {
            val apkUri = FileProvider.getUriForFile(
                appCtx,
                "${appCtx.packageName}.fileprovider",
                apkFile,
            )
            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(apkUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            appCtx.startActivity(viewIntent)
            WatchInstallLaunchResult.INSTALLER_PROMPT_LAUNCHED
        }.getOrElse { err ->
            reportInstallerStatus("Wear OS blocked on-wrist install (${err.message?.take(45)}). Use Pixel Phone 'Push Watch Update'.")
            WatchInstallLaunchResult.FAILED
        }
    }
}

class WatchInstallStatusReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent == null) return
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        val msg = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE).orEmpty()
        when (status) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                @Suppress("DEPRECATION")
                val confirmIntent = intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
                if (confirmIntent != null) {
                    confirmIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    runCatching {
                        context.startActivity(confirmIntent)
                        WatchOtaUpdater.reportInstallerStatus("Tap Confirm to finish Watch update")
                    }.onFailure {
                        WatchOtaUpdater.reportInstallerStatus("Wear OS blocked confirmation dialog — use Phone Push")
                    }
                }
            }
            PackageInstaller.STATUS_SUCCESS -> {
                WatchOtaUpdater.reportInstallerStatus("Watch updated! Reopen HomeKey.")
            }
            else -> {
                val detail = msg.takeIf { it.isNotBlank() } ?: "status $status"
                WatchOtaUpdater.reportInstallerStatus("Wear OS install note: $detail (or use Phone 'Share Watch APK')")
            }
        }
    }
}
