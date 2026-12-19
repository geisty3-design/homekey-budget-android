package com.geist.homekey

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.geist.homekey.ui.HomeKeyApp
import com.geist.homekey.ui.HomeKeyViewModel
import com.geist.homekey.ui.theme.HomeKeyTheme

class MainActivity : ComponentActivity() {

    private val vm: HomeKeyViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        vm.handleDeepLink(intent?.data)
        if (intent?.data?.scheme == "com.geist.homekey" ||
            intent?.data?.scheme?.startsWith("com.googleusercontent.apps.") == true
        ) {
            intent?.data = null
        }

        setContent {
            val state by vm.uiState.collectAsStateWithLifecycle()
            val themeMode = state.settings["theme"] ?: "system"
            val useDynamic = state.settings["dynamicColor"] == "true"
            val isDark = when (themeMode) {
                "dark" -> true
                "light" -> false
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
                HomeKeyApp(state = state, viewModel = vm)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        vm.handleDeepLink(intent.data)
        if (intent.data?.scheme == "com.geist.homekey" ||
            intent.data?.scheme?.startsWith("com.googleusercontent.apps.") == true
        ) {
            intent.data = null
        }
        setIntent(intent)
    }
}
