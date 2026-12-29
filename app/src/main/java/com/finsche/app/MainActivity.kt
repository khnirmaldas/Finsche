package com.finsche.app

import android.graphics.Color
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.finsche.app.core.security.AppPreferences
import com.finsche.app.core.security.UserPreferences
import com.finsche.app.core.theme.FinscheTheme
import com.finsche.app.ui.navigation.FinscheNavHost
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var userPreferences: UserPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Default to FLAG_SECURE before Compose attaches if enabled (never expose balances in screenshots)
        val initialPrefs = runBlocking { userPreferences.preferences.first() }
        applyScreenshotProtection(initialPrefs.screenshotProtectionEnabled)

        setContent {
            val prefs by userPreferences.preferences.collectAsState(initial = initialPrefs)
            LaunchedEffect(prefs.darkThemeEnabled) {
                enableEdgeToEdge(
                    statusBarStyle = if (prefs.darkThemeEnabled) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (prefs.darkThemeEnabled) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    }
                )
            }
            applyScreenshotProtection(prefs.screenshotProtectionEnabled)
            FinscheTheme(darkTheme = prefs.darkThemeEnabled) {
                FinscheNavHost()
            }
        }
    }

    private fun applyScreenshotProtection(enabled: Boolean) {
        if (enabled) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }
}
