package com.geist.homekey.network

import android.accounts.Account
import android.accounts.AccountManager
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.Uri
import android.util.Base64
import com.geist.homekey.data.GoogleSyncAccountEntity
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom

object CloudSyncManager {

    const val DEFAULT_ANDROID_CLIENT_ID =
        "1060786127983-2prq4en2t2613hntap74nt1k1du98grq.apps.googleusercontent.com"
    const val REDIRECT_URI = "com.geist.homekey:/oauth2redirect"
    const val DRIVE_SYNC_FILENAME = "homekey-budget-vault.json"
    const val ANDROID_NATIVE_REFRESH_MARKER = "ANDROID_ACCOUNT_MANAGER"

    const val ANDROID_DRIVE_AUTH_TOKEN_TYPE =
        "oauth2:https://www.googleapis.com/auth/calendar.readonly " +
            "https://www.googleapis.com/auth/calendar.events " +
            "https://www.googleapis.com/auth/drive.file " +
            "https://www.googleapis.com/auth/gmail.readonly"

    private val OAUTH_SCOPES = listOf(
        "openid",
        "email",
        "profile",
        "https://www.googleapis.com/auth/calendar.readonly",
        "https://www.googleapis.com/auth/calendar.events",
        "https://www.googleapis.com/auth/drive.file",
        "https://www.googleapis.com/auth/gmail.readonly",
    ).joinToString(" ")

    fun isCurrentlyOnline(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    fun observeOnlineStatus(context: Context): Flow<Boolean> = callbackFlow {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        if (cm == null) {
            trySend(false)
            close()
            return@callbackFlow
        }

        trySend(isCurrentlyOnline(context))

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                trySend(isCurrentlyOnline(context))
            }

            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                val online = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                    networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                trySend(online)
            }

            override fun onLost(network: Network) {
                trySend(isCurrentlyOnline(context))
            }
        }

        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        runCatching { cm.registerNetworkCallback(request, callback) }

        awaitClose {
            runCatching { cm.unregisterNetworkCallback(callback) }
        }
    }.distinctUntilChanged()

    // 1. Zero-Setup Pixel Google Drive Live File Sync (Storage Access Framework Persistable URI)
    fun writeToPersistedDriveUri(context: Context, uriString: String, jsonPayload: String): Result<Unit> = runCatching {
        require(uriString.isNotBlank()) { "No Drive file linked yet." }
        val uri = Uri.parse(uriString)
        val out = context.contentResolver.openOutputStream(uri, "wt")
            ?: context.contentResolver.openOutputStream(uri)
            ?: throw IllegalStateException("Unable to open linked Google Drive file for writing.")
        out.use { stream ->
            stream.write(jsonPayload.toByteArray(Charsets.UTF_8))
            stream.flush()
        }
    }

    fun readFromPersistedDriveUri(context: Context, uriString: String): Result<String> = runCatching {
        require(uriString.isNotBlank()) { "No Drive file linked yet." }
        val uri = Uri.parse(uriString)
        val input = context.contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("Unable to open linked Google Drive file for reading.")
        input.use { stream ->
            BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).readText()
        }
    }

    // 2. Google OAuth 2.0 / Pixel AccountManager Direct Google Drive v3 API Sync
    fun generatePkceVerifier(): String {
        val bytes = ByteArray(32)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }

    fun computePkceChallenge(verifier: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII))
        return Base64.encodeToString(digest, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }

    fun buildOAuthUri(
        clientId: String?,
        codeChallenge: String,
        stateNonce: String,
        loginHintEmail: String? = null,
    ): Uri {
        val resolvedId = clientId?.trim()?.takeIf { it.isNotBlank() } ?: DEFAULT_ANDROID_CLIENT_ID
        val builder = Uri.parse("https://accounts.google.com/o/oauth2/v2/auth").buildUpon()
            .appendQueryParameter("client_id", resolvedId)
            .appendQueryParameter("redirect_uri", REDIRECT_URI)
            .appendQueryParameter("response_type", "code")
            .appendQueryParameter("scope", OAUTH_SCOPES)
            .appendQueryParameter("code_challenge", codeChallenge)
            .appendQueryParameter("code_challenge_method", "S256")
            .appendQueryParameter("prompt", "select_account consent")
            .appendQueryParameter("state", stateNonce)
        if (!loginHintEmail.isNullOrBlank()) {
            builder.appendQueryParameter("login_hint", loginHintEmail.trim())
        }
        return builder.build()
    }

    fun inspectTokenRemainingSeconds(accessToken: String): Long? = runCatching {
        val encoded = URLEncoder.encode(accessToken, "UTF-8")
        val conn = (URL("https://www.googleapis.com/oauth2/v3/tokeninfo?access_token=$encoded")
            .openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 7_000
            readTimeout = 7_000
        }
        if (conn.responseCode !in 200..299) return@runCatching null
        val body = BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
        JSONObject(body).optString("expires_in", "").toLongOrNull() ?: 3000L
    }.getOrNull()

    fun ensureFreshAccessToken(
        clientId: String?,
        account: GoogleSyncAccountEntity,
        context: Context? = null,
    ): GoogleSyncAccountEntity? {
        if (account.accessToken.isBlank()) return null
        if (System.currentTimeMillis() < account.tokenExpiresAt - 60_000L) return account

        if (account.refreshToken == ANDROID_NATIVE_REFRESH_MARKER && context != null) {
            return runCatching {
                val am = AccountManager.get(context)
                am.invalidateAuthToken("com.google", account.accessToken)
                val acct = Account(account.email, "com.google")
                val freshToken = am.blockingGetAuthToken(acct, ANDROID_DRIVE_AUTH_TOKEN_TYPE, false)
                if (freshToken.isNullOrBlank()) {
                    null
                } else {
                    val ttl = inspectTokenRemainingSeconds(freshToken) ?: 3000L
                    account.copy(
                        accessToken = freshToken,
                        tokenExpiresAt = System.currentTimeMillis() + ttl * 1000L,
                    )
                }
            }.getOrNull()
        }

        val resolvedId = clientId?.trim()?.takeIf { it.isNotBlank() } ?: DEFAULT_ANDROID_CLIENT_ID
        if (account.refreshToken.isBlank()) return null
        return runCatching {
            val form = mapOf(
                "client_id" to resolvedId,
                "refresh_token" to account.refreshToken,
                "grant_type" to "refresh_token",
            )
            val json = JSONObject(httpFormPost("https://oauth2.googleapis.com/token", form))
            val newToken = json.getString("access_token")
            val expiresIn = json.optLong("expires_in", 3600L)
            account.copy(
                accessToken = newToken,
                tokenExpiresAt = System.currentTimeMillis() + expiresIn * 1000L,
            )
        }.getOrNull()
    }

    fun exchangeAuthCode(
        clientId: String?,
        code: String,
        codeVerifier: String,
    ): Result<GoogleSyncAccountEntity> = runCatching {
        val resolvedId = clientId?.trim()?.takeIf { it.isNotBlank() } ?: DEFAULT_ANDROID_CLIENT_ID
        val form = mapOf(
            "client_id" to resolvedId,
            "code" to code,
            "code_verifier" to codeVerifier,
            "grant_type" to "authorization_code",
            "redirect_uri" to REDIRECT_URI,
        )
        val tokenJson = JSONObject(httpFormPost("https://oauth2.googleapis.com/token", form))
        val accessToken = tokenJson.getString("access_token")
        val refreshToken = tokenJson.optString("refresh_token", "")
        val expiresIn = tokenJson.optLong("expires_in", 3600L)
        val userInfo = JSONObject(
            httpRequest("GET", "https://www.googleapis.com/oauth2/v3/userinfo", accessToken)
        )
        val email = userInfo.getString("email")
        val name = userInfo.optString("name", email)
        GoogleSyncAccountEntity(
            email = email,
            displayName = name,
            roleLabel = "Personal",
            authSource = "oauth",
            accessToken = accessToken,
            refreshToken = refreshToken,
            tokenExpiresAt = System.currentTimeMillis() + expiresIn * 1000L,
            syncGmail = true,
            syncCalendar = true,
            autoSyncEnabled = true,
        )
    }

    fun uploadVaultToGoogleDrive(accessToken: String, jsonPayload: String): Result<String> = runCatching {
        val existingId = findDriveFileId(accessToken, DRIVE_SYNC_FILENAME)
        if (existingId != null) {
            httpRequest(
                method = "PATCH",
                urlStr = "https://www.googleapis.com/upload/drive/v3/files/$existingId?uploadType=media",
                bearerToken = accessToken,
                body = jsonPayload,
                contentType = "application/json; charset=UTF-8",
            )
            existingId
        } else {
            val boundary = "homekey_sync_${System.currentTimeMillis()}"
            val metadata = JSONObject()
                .put("name", DRIVE_SYNC_FILENAME)
                .put("mimeType", "application/json")
                .toString()
            val multipart = buildString {
                append("--$boundary\r\n")
                append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
                append(metadata).append("\r\n")
                append("--$boundary\r\n")
                append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
                append(jsonPayload).append("\r\n")
                append("--$boundary--")
            }
            val resp = JSONObject(
                httpRequest(
                    method = "POST",
                    urlStr = "https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart",
                    bearerToken = accessToken,
                    body = multipart,
                    contentType = "multipart/related; boundary=$boundary",
                )
            )
            resp.optString("id")
        }
    }

    fun downloadVaultFromGoogleDrive(accessToken: String): Result<String> = runCatching {
        val fileId = findDriveFileId(accessToken, DRIVE_SYNC_FILENAME)
            ?: throw IllegalStateException("No $DRIVE_SYNC_FILENAME backup found in Google Drive yet.")
        httpRequest(
            method = "GET",
            urlStr = "https://www.googleapis.com/drive/v3/files/$fileId?alt=media",
            bearerToken = accessToken,
        )
    }

    // 3. Optional Personal Cloud REST Sync Endpoint (PUT/POST push, GET pull)
    fun pushToCustomCloudEndpoint(endpointUrl: String, bearerToken: String, jsonPayload: String): Result<Unit> =
        runCatching {
            val cleanUrl = endpointUrl.trim()
            require(cleanUrl.startsWith("https://") || cleanUrl.startsWith("http://")) {
                "Cloud endpoint must start with https://"
            }
            httpRequest(
                method = "PUT",
                urlStr = cleanUrl,
                bearerToken = bearerToken.trim(),
                body = jsonPayload,
                contentType = "application/json; charset=UTF-8",
            )
        }

    fun pullFromCustomCloudEndpoint(endpointUrl: String, bearerToken: String): Result<String> =
        runCatching {
            val cleanUrl = endpointUrl.trim()
            require(cleanUrl.startsWith("https://") || cleanUrl.startsWith("http://")) {
                "Cloud endpoint must start with https://"
            }
            httpRequest(
                method = "GET",
                urlStr = cleanUrl,
                bearerToken = bearerToken.trim(),
            )
        }

    private fun findDriveFileId(accessToken: String, filename: String): String? {
        val q = URLEncoder.encode("name='$filename' and trashed=false", "UTF-8")
        val url = "https://www.googleapis.com/drive/v3/files?q=$q&spaces=drive&fields=files(id,name,modifiedTime)&pageSize=1"
        val json = JSONObject(httpRequest("GET", url, accessToken))
        val files = json.optJSONArray("files") ?: return null
        return if (files.length() > 0) files.optJSONObject(0)?.optString("id") else null
    }

    private fun httpFormPost(urlStr: String, params: Map<String, String>): String {
        val encoded = params.entries.joinToString("&") { (k, v) ->
            "${URLEncoder.encode(k, "UTF-8")}=${URLEncoder.encode(v, "UTF-8")}"
        }
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 8_000
            readTimeout = 8_000
            setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
        }
        try {
            OutputStreamWriter(conn.outputStream).use { it.write(encoded) }
            val stream = if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.let { BufferedReader(InputStreamReader(it)).use { r -> r.readText() } }.orEmpty()
            if (conn.responseCode !in 200..299) {
                throw IllegalStateException("OAuth HTTP ${conn.responseCode}: ${text.take(140)}")
            }
            return text
        } finally {
            conn.disconnect()
        }
    }

    private fun httpRequest(
        method: String,
        urlStr: String,
        bearerToken: String,
        body: String? = null,
        contentType: String = "application/json; charset=UTF-8",
    ): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            if (method == "PATCH") {
                requestMethod = "POST"
                setRequestProperty("X-HTTP-Method-Override", "PATCH")
            } else {
                requestMethod = method
            }
            connectTimeout = 9_000
            readTimeout = 9_000
            if (bearerToken.isNotBlank()) {
                setRequestProperty("Authorization", "Bearer $bearerToken")
            }
            setRequestProperty("Accept", "application/json")
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", contentType)
            }
        }
        try {
            if (body != null) {
                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(body) }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val resp = stream?.let { BufferedReader(InputStreamReader(it)).use { r -> r.readText() } }.orEmpty()
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code: ${resp.take(150)}")
            }
            return resp
        } finally {
            conn.disconnect()
        }
    }
}
