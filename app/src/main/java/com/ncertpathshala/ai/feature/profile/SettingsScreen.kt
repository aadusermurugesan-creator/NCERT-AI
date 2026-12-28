package com.ncertpathshala.ai.feature.profile

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.core.os.LocaleListCompat
import com.ncertpathshala.ai.R
import com.ncertpathshala.ai.core.common.RadioRow
import com.ncertpathshala.ai.core.common.ScreenColumn
import com.ncertpathshala.ai.core.common.SecondaryButton
import com.ncertpathshala.ai.core.common.SectionCard
import com.ncertpathshala.ai.domain.model.ThemeMode

/** [tag] is a BCP 47 language tag; empty follows the device language. */
private enum class AppLanguage(val tag: String, val labelRes: Int) {
    SYSTEM("", R.string.settings_system),
    ENGLISH("en", R.string.language_english),
    TAMIL("ta", R.string.language_tamil),
}

private val ThemeMode.labelRes: Int
    get() = when (this) {
        ThemeMode.SYSTEM -> R.string.settings_system
        ThemeMode.LIGHT -> R.string.settings_light
        ThemeMode.DARK -> R.string.settings_dark
    }

@Composable
fun SettingsScreen(
    themeMode: ThemeMode,
    onThemeSelected: (ThemeMode) -> Unit,
    onShowOnboarding: () -> Unit,
    onBack: () -> Unit,
) {
    // Keyed on the configuration so the selection refreshes after a language change.
    val configuration = LocalConfiguration.current
    val tags = remember(configuration) { AppCompatDelegate.getApplicationLocales().toLanguageTags() }
    val language = AppLanguage.entries.firstOrNull { it.tag.isNotEmpty() && tags.startsWith(it.tag) }
        ?: AppLanguage.SYSTEM

    ScreenColumn(stringResource(R.string.settings_title), "screen_settings", onBack = onBack) {
        SectionCard(stringResource(R.string.settings_language)) {
            Column(modifier = Modifier.selectableGroup()) {
                AppLanguage.entries.forEach { option ->
                    RadioRow(
                        text = stringResource(option.labelRes),
                        selected = option == language,
                        // AppCompat stores the choice and recreates the activity.
                        onClick = {
                            AppCompatDelegate.setApplicationLocales(
                                LocaleListCompat.forLanguageTags(option.tag),
                            )
                        },
                        modifier = Modifier.testTag("language_${option.name}"),
                    )
                }
            }
        }
        SectionCard(stringResource(R.string.settings_theme)) {
            Column(modifier = Modifier.selectableGroup()) {
                ThemeMode.entries.forEach { mode ->
                    RadioRow(
                        text = stringResource(mode.labelRes),
                        selected = mode == themeMode,
                        onClick = { onThemeSelected(mode) },
                        modifier = Modifier.testTag("theme_option_${mode.name}"),
                    )
                }
            }
        }
        SecondaryButton(
            text = stringResource(R.string.settings_show_onboarding),
            onClick = onShowOnboarding,
            modifier = Modifier.testTag("settings_onboarding"),
        )
    }
}
