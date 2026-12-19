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

    fun checkLatestRelease(repoSlug: String, currentVersion: String): Result<ReleaseUpdateInfo> = runCatching {
        val cleanedRepo = repoSlug.trim().removePrefix("https://github.com/").trim('/')
        require(cleanedRepo.contains("/") && cleanedRepo.split("/").size == 2) {
            "Repository must be in owner/repo format."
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
        val notes = json.optString("body", "").take(400)
        val htmlUrl = json.optString("html_url", "https://github.com/$cleanedRepo/releases")

        var apkUrl = ""
        val assets = json.optJSONArray("assets")
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val name = asset.optString("name", "")
                if (name.endsWith(".apk", ignoreCase = true)) {
                    apkUrl = asset.optString("browser_download_url", "")
                    if (apkUrl.isNotBlank()) break
                }
            }
        }

        ReleaseUpdateInfo(
            tagName = tagName,
            versionClean = remoteVer,
            releaseNotes = notes,
            apkDownloadUrl = apkUrl,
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

    fun promptInstallApk(context: Context, apkFile: File) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            val permIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(permIntent)
            return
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
    }
}
