package com.geist.homekey.ui.components

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.annotation.Keep
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.json.JSONObject

@Keep
class PlaidJsBridge(
    private val mainHandler: Handler,
    private val onSuccessCallback: (publicToken: String, institutionName: String) -> Unit,
    private val onExitCallback: (errorMessage: String?) -> Unit,
) {
    @JavascriptInterface
    fun onSuccess(publicToken: String, metadataJson: String) {
        val instName = runCatching {
            JSONObject(metadataJson).optJSONObject("institution")?.optString("name").orEmpty()
        }.getOrDefault("").ifBlank { "Plaid Linked Bank" }
        mainHandler.post {
            onSuccessCallback(publicToken, instName)
        }
    }

    @JavascriptInterface
    fun onExit(errorMessage: String?) {
        mainHandler.post {
            onExitCallback(errorMessage?.takeIf { it.isNotBlank() && it != "null" })
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun PlaidLinkWebViewDialog(
    linkToken: String,
    hostedLinkUrl: String,
    onSuccess: (publicToken: String, institutionName: String) -> Unit,
    onOpenHostedInChrome: (String) -> Unit,
    onExit: (String?) -> Unit,
) {
    val context = LocalContext.current
    val escapedToken = linkToken.replace("\\", "\\\\").replace("'", "\\'")

    val htmlContent = """
        <!DOCTYPE html>
        <html>
        <head>
            <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
            <style>
                html, body {
                    margin: 0; padding: 0; width: 100%; height: 100%;
                    background-color: #090F0D; color: #ECF4F0;
                    font-family: sans-serif;
                    display: flex; align-items: center; justify-content: center;
                }
                .loader { text-align: center; padding: 24px; font-size: 14px; color: #9BB2A8; }
            </style>
            <script src="https://cdn.plaid.com/link/v2/stable/link-initialize.js"></script>
        </head>
        <body>
            <div class="loader" id="status">Opening secure Plaid Link...</div>
            <script>
                (function() {
                    if (typeof Plaid === 'undefined') {
                        document.getElementById('status').innerText = 'Could not load Plaid CDN. Check your internet connection.';
                        return;
                    }
                    var handler = Plaid.create({
                        token: '$escapedToken',
                        onLoad: function() {
                            handler.open();
                        },
                        onSuccess: function(public_token, metadata) {
                            HomeKeyPlaid.onSuccess(public_token, JSON.stringify(metadata || {}));
                        },
                        onExit: function(err, metadata) {
                            var msg = err ? (err.display_message || err.error_message || err.error_code || '') : '';
                            HomeKeyPlaid.onExit(msg);
                        }
                    });
                })();
            </script>
        </body>
        </html>
    """.trimIndent()

    Dialog(
        onDismissRequest = { onExit(null) },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnClickOutside = false,
        ),
    ) {
        Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier.fillMaxSize(),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Plaid Secure Bank Link",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (hostedLinkUrl.isNotBlank()) {
                            FilledTonalButton(
                                onClick = { onOpenHostedInChrome(hostedLinkUrl) }
                            ) {
                                Icon(Icons.Outlined.OpenInBrowser, contentDescription = null)
                                Spacer(Modifier.width(5.dp))
                                Text("Chrome OAuth")
                            }
                            Spacer(Modifier.width(6.dp))
                        }
                        IconButton(onClick = { onExit(null) }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Close Plaid Link")
                        }
                    }
                }

                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.javaScriptCanOpenWindowsAutomatically = true
                            settings.setSupportMultipleWindows(false)
                            webChromeClient = WebChromeClient()
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                ): Boolean {
                                    val url = request?.url?.toString().orEmpty()
                                    if (url.isBlank()) return false
                                    if (url.startsWith("http://") || url.startsWith("https://")) {
                                        return false
                                    }
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                    }
                                    return true
                                }
                            }
                            addJavascriptInterface(
                                PlaidJsBridge(
                                    mainHandler = Handler(Looper.getMainLooper()),
                                    onSuccessCallback = onSuccess,
                                    onExitCallback = onExit,
                                ),
                                "HomeKeyPlaid"
                            )
                            loadDataWithBaseURL(
                                "https://cdn.plaid.com",
                                htmlContent,
                                "text/html",
                                "UTF-8",
                                null
                            )
                        }
                    },
                )
            }
        }
    }
}
