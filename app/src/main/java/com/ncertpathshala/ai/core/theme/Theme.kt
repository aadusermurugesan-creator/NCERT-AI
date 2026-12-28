package com.ncertpathshala.ai.core.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Indigo40,
    onPrimary = Color.White,
    primaryContainer = Indigo90,
    onPrimaryContainer = Indigo10,
    secondary = Saffron40,
    onSecondary = Color.White,
    secondaryContainer = Saffron90,
    onSecondaryContainer = Saffron10,
)

private val DarkColors = darkColorScheme(
    primary = Indigo80,
    onPrimary = Indigo20,
    primaryContainer = Indigo40,
    onPrimaryContainer = Indigo90,
    secondary = Saffron80,
    onSecondary = Saffron20,
    secondaryContainer = Saffron40,
    onSecondaryContainer = Saffron90,
)

/**
 * App-wide Material 3 theme. The activity decides [darkTheme] from the saved setting.
 * The default type scale is kept so the device's own Tamil font is used.
 */
@Composable
fun PathshalaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}
