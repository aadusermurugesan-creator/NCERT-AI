package com.ncertpathshala.ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.ncertpathshala.ai.core.navigation.PathshalaApp
import com.ncertpathshala.ai.core.theme.PathshalaTheme
import dagger.hilt.android.AndroidEntryPoint

/** The single activity that hosts all Compose screens. */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // Must be called before super.onCreate to hand over from the splash theme.
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PathshalaTheme {
                PathshalaApp()
            }
        }
    }
}
