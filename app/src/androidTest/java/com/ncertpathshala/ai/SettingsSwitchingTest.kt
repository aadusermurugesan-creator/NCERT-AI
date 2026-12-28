package com.ncertpathshala.ai

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Changes language and theme through the Settings screen of the real app. */
@RunWith(AndroidJUnit4::class)
class SettingsSwitchingTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    // Launched by hand so that the test can recreate the activity.
    private lateinit var scenario: ActivityScenario<MainActivity>

    @Before
    fun openSettings() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
        compose.startOnHome()
        compose.scrollAndClick("home_open_settings")
        compose.waitForTag("screen_settings")
    }

    @After
    fun restoreDefaults() {
        compose.waitForTag("screen_settings")
        compose.scrollAndClick("theme_option_SYSTEM")
        compose.useDeviceLanguage()
        scenario.close()
    }

    @Test
    fun languageSwitchesBetweenTamilAndEnglishAndSurvivesRecreation() {
        compose.scrollAndClick("language_TAMIL")
        waitForText("அமைப்புகள்")
        compose.onNodeWithText("முகப்பு").assertIsDisplayed()

        scenario.recreate()
        waitForText("அமைப்புகள்")

        compose.scrollAndClick("language_ENGLISH")
        waitForText("Settings")
        compose.onNodeWithText("Home").assertIsDisplayed()
    }

    @Test
    fun themeSwitchesAndSurvivesRecreation() {
        compose.scrollAndClick("theme_option_DARK")
        compose.waitForTag("theme_dark")

        scenario.recreate()
        compose.waitForTag("theme_dark")
        compose.onNodeWithTag("theme_option_DARK").assertIsSelected()

        compose.scrollAndClick("theme_option_LIGHT")
        compose.waitForTag("theme_light")
    }

    private fun waitForText(text: String) = compose.waitUntil(10_000L) {
        compose.onAllNodesWithText(text)
            .fetchSemanticsNodes(atLeastOneRootRequired = false)
            .isNotEmpty()
    }
}
