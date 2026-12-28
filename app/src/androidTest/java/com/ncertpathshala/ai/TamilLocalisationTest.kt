package com.ncertpathshala.ai

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ncertpathshala.ai.core.navigation.PathshalaBottomBar
import com.ncertpathshala.ai.core.theme.PathshalaTheme
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TamilLocalisationTest {
    @get:Rule
    val compose = createComposeRule()

    private val tamilLabels = listOf("முகப்பு", "கற்றல்", "கேட்டல்", "பயிற்சி", "சுயவிவரம்")

    private fun tamilConfiguration(): Configuration {
        val base = InstrumentationRegistry.getInstrumentation().targetContext
        return Configuration(base.resources.configuration).apply { setLocale(Locale("ta")) }
    }

    @Test
    fun tamilResourcesAreUsedForTheTamilLocale() {
        val target = InstrumentationRegistry.getInstrumentation().targetContext
        val tamil = target.createConfigurationContext(tamilConfiguration())

        assertEquals("முகப்பு", tamil.getString(R.string.nav_home))
        assertEquals("நல்வரவு", tamil.getString(R.string.home_welcome))
    }

    @Test
    fun bottomBarRendersTamilLabels() {
        compose.setContent {
            InTamil {
                PathshalaTheme {
                    PathshalaBottomBar(selectedRoute = "home", onDestinationClick = {})
                }
            }
        }

        tamilLabels.forEach { compose.onNodeWithText(it).assertIsDisplayed() }
    }

    /** Renders [content] with Tamil resources, whatever the device language is. */
    @Composable
    private fun InTamil(content: @Composable () -> Unit) {
        val configuration = tamilConfiguration()
        val context = LocalContext.current.createConfigurationContext(configuration)
        CompositionLocalProvider(
            LocalContext provides context,
            LocalConfiguration provides configuration,
            content = content,
        )
    }
}
