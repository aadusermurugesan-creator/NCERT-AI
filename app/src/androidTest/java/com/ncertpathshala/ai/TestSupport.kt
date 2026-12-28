package com.ncertpathshala.ai

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.core.os.LocaleListCompat

/*
 * Helpers for tests that launch the real app. Settings persist between tests on
 * one device, so every test starts from whatever state the last one left.
 */

private const val TIMEOUT_MILLIS = 10_000L

fun ComposeTestRule.exists(tag: String): Boolean =
    onAllNodesWithTag(tag).fetchSemanticsNodes(atLeastOneRootRequired = false).isNotEmpty()

fun ComposeTestRule.waitForTag(tag: String) = waitUntil(TIMEOUT_MILLIS) { exists(tag) }

/** Waits for the app to load, skips onboarding if shown, and ends on Home. */
fun ComposeTestRule.startOnHome() {
    waitUntil(TIMEOUT_MILLIS) { exists("screen_home") || exists("screen_onboarding") }
    if (exists("screen_onboarding")) {
        onNodeWithTag("onboarding_skip").performScrollTo().performClick()
        waitForTag("screen_home")
    }
}

/** Scrolls to a control in a screen, clicks it and lets the UI settle. */
fun ComposeTestRule.scrollAndClick(tag: String) {
    onNodeWithTag(tag).performScrollTo().performClick()
    waitForIdle()
}

fun ComposeTestRule.useDeviceLanguage() {
    runOnUiThread {
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.getEmptyLocaleList())
    }
    waitForIdle()
}
