package com.geist.homekey.network

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.io.BufferedReader
import java.io.File
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

data class ReleaseUpdateInfo(
    val tagName: String,
    val versionClean: String,
    val releaseNotes: String,
    val apkDownloadUrl: String,
    val htmlUrl: String,
    val isNewer: Boolean,
)

object AppUpdater {

    const val DEFAULT_REPO = "geisty3-design/homekey-budget-android"

    fun checkLatestRelease(repoSlug: String, currentVersion: String): Result<ReleaseUpdateInfo> = runCatching {
        val cleanedRepo = repoSlug.trim().removePrefix("https://github.com/").trim('/')
        require(cleanedRepo.contains("/") && cleanedRepo.split("/").size == 2) {
            "Set your GitHub repo in 'owner/repo' format (e.g. $DEFAULT_REPO)."
        }
        val apiUrl = "https://api.github.com/repos/$cleanedRepo/releases/latest"
        val conn = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8_000
            readTimeout = 8_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "HomeKeyBudget-Android/$currentVersion")
        }
        val body = try {
            if (conn.responseCode == 404) {
                throw IllegalStateException("No published GitHub Release found yet for $cleanedRepo.")
            }
            if (conn.responseCode !in 200..299) {
                throw IllegalStateException("GitHub API returned HTTP ${conn.responseCode}.")
            }
            BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
        } finally {
            conn.disconnect()
        }

        val json = JSONObject(body)
        val tagName = json.optString("tag_name", "v1.0.0")
        val remoteVer = tagName.removePrefix("v").removePrefix("V").trim()
        val notes = json.optString("body", "").trim().take(480)
        val htmlUrl = json.optString("html_url", "https://github.com/$cleanedRepo/releases")

        var preferredApkUrl = ""
        var fallbackApkUrl = ""
        val assets = json.optJSONArray("assets")
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val name = asset.optString("name", "")
                if (!name.endsWith(".apk", ignoreCase = true)) continue
                if (name.startsWith("Watch-", ignoreCase = true) || name.contains("PixelWatch", ignoreCase = true)) continue
                val url = asset.optString("browser_download_url", "")
                if (name.equals("HomeKeyBudget.apk", ignoreCase = true)) {
                    preferredApkUrl = url
                } else if (fallbackApkUrl.isBlank()) {
                    fallbackApkUrl = url
                }
            }
        }
        val resolvedApkUrl = preferredApkUrl.ifBlank {
            fallbackApkUrl.ifBlank {
                "https://github.com/$cleanedRepo/releases/download/$tagName/HomeKeyBudget.apk"
            }
        }

        ReleaseUpdateInfo(
            tagName = tagName,
            versionClean = remoteVer,
            releaseNotes = notes,
            apkDownloadUrl = resolvedApkUrl,
            htmlUrl = htmlUrl,
            isNewer = isRemoteVersionNewer(remoteVer, currentVersion),
        )
    }

    fun isRemoteVersionNewer(remote: String, current: String): Boolean {
        val rParts = remote.split(".", "-").mapNotNull { it.toIntOrNull() }
        val cParts = current.removePrefix("v").split(".", "-").mapNotNull { it.toIntOrNull() }
        val maxLen = maxOf(rParts.size, cParts.size)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val c = cParts.getOrElse(i) { 0 }
            if (r > c) return true
            if (r < c) return false
        }
        return false
    }

    fun downloadApkToCache(
        context: Context,
        downloadUrl: String,
        targetFilename: String = "HomeKeyBudget-latest.apk",
        onProgress: (Int) -> Unit,
    ): Result<File> = runCatching {
        require(downloadUrl.isNotBlank()) { "Release does not contain an .apk asset." }
        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        val targetFile = File(updatesDir, targetFilename)

        val conn = (URL(downloadUrl).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = true
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("User-Agent", "HomeKeyBudget-Updater")
        }
        try {
            if (conn.responseCode !in 200..299) {
                throw IllegalStateException("Download failed with HTTP ${conn.responseCode}")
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
                        if (total > 0) {
                            onProgress(((downloaded * 100) / total).toInt().coerceIn(0, 100))
                        }
                    }
                }
            }
            onProgress(100)
            targetFile
        } finally {
            conn.disconnect()
        }
    }

    fun canInstallPackagesDirectly(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }

    /**
     * Returns true if the system package installer launched immediately, or false if the user was sent to
     * Android Settings -> "Install unknown apps" first (so the UI can offer a 1-tap Resume Install button).
     */
    fun promptInstallApk(context: Context, apkFile: File): Boolean {
        if (!canInstallPackagesDirectly(context)) {
            val permIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(permIntent)
            return false
        }

        val apkUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile,
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(installIntent)
        return true
    }

    fun isWatchApkAssetName(name: String): Boolean {
        if (!name.endsWith(".apk", ignoreCase = true)) return false
        return name.startsWith("Watch-", ignoreCase = true) ||
            name.contains("PixelWatch", ignoreCase = true) ||
            name.contains("-watch", ignoreCase = true)
    }

    fun extractWatchApkAssetUrl(
        json: JSONObject,
        cleanedRepo: String,
        tagName: String,
    ): String {
        var preferredWatchUrl = ""
        var fallbackWatchUrl = ""
        val assets = json.optJSONArray("assets")
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val name = asset.optString("name", "")
                if (!isWatchApkAssetName(name)) continue
                val url = asset.optString("browser_download_url", "")
                if (name.equals("Watch-HomeKeyBudget-PixelWatch4.apk", ignoreCase = true)) {
                    preferredWatchUrl = url
                } else if (fallbackWatchUrl.isBlank()) {
                    fallbackWatchUrl = url
                }
            }
        }
        return preferredWatchUrl.ifBlank {
            fallbackWatchUrl.ifBlank {
                "https://github.com/$cleanedRepo/releases/download/$tagName/Watch-HomeKeyBudget-PixelWatch4.apk"
            }
        }
    }

    fun checkLatestWatchRelease(
        repoSlug: String,
        currentWatchVersion: String = "0.0.0",
    ): Result<ReleaseUpdateInfo> = runCatching {
        val cleanedRepo = repoSlug.trim().removePrefix("https://github.com/").trim('/').ifBlank { DEFAULT_REPO }
        val apiUrl = "https://api.github.com/repos/$cleanedRepo/releases/latest"
        val conn = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8_000
            readTimeout = 8_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "HomeKeyBudget-WatchRelay/$currentWatchVersion")
        }
        val body = try {
            if (conn.responseCode !in 200..299) {
                throw IllegalStateException("GitHub API returned HTTP ${conn.responseCode}.")
            }
            BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
        } finally {
            conn.disconnect()
        }

        val json = JSONObject(body)
        val tagName = json.optString("tag_name", "v1.0.0")
        val remoteVer = tagName.removePrefix("v").removePrefix("V").trim()
        val notes = json.optString("body", "").trim().take(360)
        val htmlUrl = json.optString("html_url", "https://github.com/$cleanedRepo/releases")
        val watchUrl = extractWatchApkAssetUrl(json, cleanedRepo, tagName)

        ReleaseUpdateInfo(
            tagName = tagName,
            versionClean = remoteVer,
            releaseNotes = notes,
            apkDownloadUrl = watchUrl,
            htmlUrl = htmlUrl,
            isNewer = isRemoteVersionNewer(remoteVer, currentWatchVersion),
        )
    }

    fun shareDownloadedWatchApkToWearInstaller(
        context: Context,
        apkFile: File,
        tagName: String,
    ) {
        val apkUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile,
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/vnd.android.package-archive"
            putExtra(Intent.EXTRA_STREAM, apkUri)
            putExtra(Intent.EXTRA_SUBJECT, "HomeKey Pixel Watch 4 Update ($tagName)")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(
            Intent.createChooser(shareIntent, "Send Watch Update ($tagName) to Wear Installer 2 / Bugjaeger")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
