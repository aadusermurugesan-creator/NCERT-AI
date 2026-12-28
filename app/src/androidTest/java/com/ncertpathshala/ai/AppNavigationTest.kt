package com.ncertpathshala.ai

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ncertpathshala.ai.core.navigation.TopLevelDestination
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Launches the real activity. Uses test tags, so it passes in any device language. */
@RunWith(AndroidJUnit4::class)
class AppNavigationTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun appLaunchesOnHome() {
        compose.onNodeWithTag("screen_home").assertIsDisplayed()
        compose.onNodeWithTag("nav_home").assertIsSelected()
    }

    @Test
    fun everyBottomTabOpensItsScreen() {
        // Visit Home last so that returning to it is also covered.
        (TopLevelDestination.entries.drop(1) + TopLevelDestination.HOME).forEach { destination ->
            compose.onNodeWithTag("nav_${destination.route}").performClick()

            compose.onNodeWithTag("nav_${destination.route}").assertIsSelected()
            compose.onNodeWithTag("screen_${destination.route}").assertIsDisplayed()
        }
    }

    @Test
    fun homeButtonOpensLearn() {
        compose.onNodeWithTag("home_open_learn").performScrollTo().performClick()

        compose.onNodeWithTag("screen_learn").assertIsDisplayed()
        compose.onNodeWithTag("nav_learn").assertIsSelected()
    }

    @Test
    fun backFromAnotherTabReturnsHome() {
        compose.onNodeWithTag("nav_practice").performClick()
        compose.onNodeWithTag("screen_practice").assertIsDisplayed()

        Espresso.pressBack()

        compose.onNodeWithTag("screen_home").assertIsDisplayed()
    }
}
