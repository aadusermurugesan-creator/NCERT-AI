package com.ncertpathshala.ai

import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ncertpathshala.ai.core.navigation.PathshalaApp
import com.ncertpathshala.ai.core.theme.PathshalaTheme
import com.ncertpathshala.ai.domain.model.ThemeMode
import com.ncertpathshala.ai.feature.profile.AccountViewModel
import dagger.hilt.android.AndroidEntryPoint

/**
 * The single activity that hosts all Compose screens.
 * It extends AppCompatActivity so the in-app language also applies below Android 13.
 */
@AndroidEntryPoint
class MainActivity : AppCompatActivity() {
    private val appViewModel: AppViewModel by viewModels()
    private val accountViewModel: AccountViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        // Must be called before super.onCreate to hand over from the splash theme.
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        // A language change recreates the activity; this also starts the profile sync.
        accountViewModel.onLanguageMayHaveChanged()
        // Holding the splash avoids a flash of the wrong theme or screen.
        splashScreen.setKeepOnScreenCondition { appViewModel.settings.value == null }
        enableEdgeToEdge()
        setContent {
            val settings by appViewModel.settings.collectAsStateWithLifecycle()
            val saveFailed by appViewModel.saveFailed.collectAsStateWithLifecycle()
            val account by accountViewModel.state.collectAsStateWithLifecycle()
            val darkTheme = when (settings?.themeMode) {
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
                ThemeMode.SYSTEM, null -> isSystemInDarkTheme()
            }

            // Keeps status and navigation bar icons readable when the app theme
            // differs from the system theme.
            DisposableEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme },
                    navigationBarStyle = SystemBarStyle.auto(LIGHT_SCRIM, DARK_SCRIM) { darkTheme },
                )
                onDispose {}
            }

            PathshalaTheme(darkTheme = darkTheme) {
                PathshalaApp(
                    settings = settings,
                    darkTheme = darkTheme,
                    saveFailed = saveFailed,
                    onSaveFailureShown = appViewModel::onSaveFailureShown,
                    onUpdateSettings = appViewModel::update,
                    account = account,
                    onSignOut = accountViewModel::requestSignOut,
                    onConfirmSignOut = accountViewModel::confirmSignOut,
                    onCancelSignOut = accountViewModel::cancelSignOut,
                    onRetrySync = accountViewModel::retrySync,
                )
            }
        }
    }

    private companion object {
        // The same scrims enableEdgeToEdge uses by default behind a 3-button navigation bar.
        val LIGHT_SCRIM = Color.argb(0xe6, 0xFF, 0xFF, 0xFF)
        val DARK_SCRIM = Color.argb(0x80, 0x1b, 0x1b, 0x1b)
    }
}
