package com.geist.homekey

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.geist.homekey.ui.HomeKeyApp
import com.geist.homekey.ui.HomeKeyViewModel
import com.geist.homekey.ui.theme.Brass400
import com.geist.homekey.ui.theme.Brass500
import com.geist.homekey.ui.theme.Emerald800
import com.geist.homekey.ui.theme.Emerald900
import com.geist.homekey.ui.theme.Emerald950
import com.geist.homekey.ui.theme.HomeKeyTheme

class MainActivity : FragmentActivity() {

    private val vm: HomeKeyViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        consumeIncomingIntent(intent)

        setContent {
            val state by vm.uiState.collectAsStateWithLifecycle()
            val themeMode = state.settings["theme"] ?: "system"
            val useDynamic = state.settings["dynamicColor"] == "true"
            val biometricEnabled = state.settings["biometricLockEnabled"] == "true"
            val isDark = when (themeMode) {
                "dark" -> true
                "light", "sunlight" -> false
                else -> isSystemInDarkTheme()
            }

            SideEffect {
                enableEdgeToEdge(
                    statusBarStyle = if (isDark) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    },
                    navigationBarStyle = if (isDark) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    },
                )
            }

            HomeKeyTheme(
                themeMode = themeMode,
                dynamicColor = useDynamic,
            ) {
                BiometricVaultLockGate(
                    activity = this@MainActivity,
                    lockEnabled = biometricEnabled,
                ) {
                    HomeKeyApp(state = state, viewModel = vm)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        consumeIncomingIntent(intent)
        setIntent(intent)
    }

    private fun consumeIncomingIntent(incoming: Intent?) {
        if (incoming == null) return
        if (incoming.action == Intent.ACTION_SEND && incoming.type?.startsWith("text/") == true) {
            val subject = incoming.getStringExtra(Intent.EXTRA_SUBJECT).orEmpty().trim()
            val body = incoming.getStringExtra(Intent.EXTRA_TEXT).orEmpty().trim()
            val combinedShared = listOf(subject, body).filter { it.isNotBlank() }.distinct().joinToString("\n")
            if (combinedShared.isNotBlank()) {
                vm.handleSharedListingText(combinedShared)
                incoming.removeExtra(Intent.EXTRA_SUBJECT)
                incoming.removeExtra(Intent.EXTRA_TEXT)
                incoming.action = Intent.ACTION_MAIN
            }
            return
        }
        vm.handleDeepLink(incoming.data)
        if (incoming.data?.scheme == "com.geist.homekey" ||
            incoming.data?.scheme?.startsWith("com.googleusercontent.apps.") == true
        ) {
            incoming.data = null
        }
    }
}

@Composable
private fun BiometricVaultLockGate(
    activity: FragmentActivity,
    lockEnabled: Boolean,
    content: @Composable () -> Unit,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var unlockedInSession by rememberSaveable { mutableStateOf(false) }
    var lastBackgroundedAt by rememberSaveable { mutableLongStateOf(0L) }
    var authErrorNote by remember { mutableStateOf("") }

    val authenticators = BIOMETRIC_STRONG or BIOMETRIC_WEAK or DEVICE_CREDENTIAL
    val canAuthenticate = remember(activity, lockEnabled) {
        BiometricManager.from(activity).canAuthenticate(authenticators) == BiometricManager.BIOMETRIC_SUCCESS
    }

    fun triggerPrompt() {
        if (!canAuthenticate) {
            unlockedInSession = true
            return
        }
        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    unlockedInSession = true
                    authErrorNote = ""
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    authErrorNote = errString.toString()
                }
            }
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock HomeKey Vault")
            .setSubtitle("Use Pixel Face Unlock, Fingerprint, or PIN")
            .setAllowedAuthenticators(authenticators)
            .build()
        runCatching { prompt.authenticate(info) }.onFailure {
            unlockedInSession = true
        }
    }

    LaunchedEffect(lockEnabled, canAuthenticate) {
        if (!lockEnabled || !canAuthenticate) {
            unlockedInSession = true
        } else if (!unlockedInSession) {
            triggerPrompt()
        }
    }

    DisposableEffect(lifecycleOwner, lockEnabled, canAuthenticate) {
        val observer = LifecycleEventObserver { _, event ->
            if (!lockEnabled || !canAuthenticate) return@LifecycleEventObserver
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    lastBackgroundedAt = System.currentTimeMillis()
                }
                Lifecycle.Event.ON_START -> {
                    val awayMs = System.currentTimeMillis() - lastBackgroundedAt
                    if (lastBackgroundedAt > 0L && awayMs > 45_000L) {
                        unlockedInSession = false
                        triggerPrompt()
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    if (!lockEnabled || !canAuthenticate || unlockedInSession) {
        content()
    } else {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Emerald950, Emerald900, Emerald800)
                    )
                )
                .padding(32.dp),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(76.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color.White.copy(alpha = 0.08f)),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = "Vault Locked",
                        tint = Brass400,
                        modifier = Modifier.size(38.dp),
                    )
                }
                Text(
                    text = "HomeKey Vault Locked",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                )
                Text(
                    text = "Your Diamond checkbook, balances, and house goal are protected on this Pixel.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.78f),
                    textAlign = TextAlign.Center,
                )
                if (authErrorNote.isNotBlank()) {
                    Text(
                        text = authErrorNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = Brass400,
                        textAlign = TextAlign.Center,
                    )
                }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { triggerPrompt() },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Brass500,
                        contentColor = Emerald950,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Fingerprint,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.size(8.dp))
                    Text("Unlock with Face / Fingerprint", fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}
