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
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Launches the real activity. Uses test tags, so it passes in any device language. */
@RunWith(AndroidJUnit4::class)
class AppNavigationTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Before
    fun setUp() = compose.startOnHome()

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

    @Test
    fun homeTabReturnsToDashboardFromANestedScreen() {
        compose.scrollAndClick("home_pyq")
        compose.onNodeWithTag("screen_pyq").assertIsDisplayed()

        compose.onNodeWithTag("nav_home").performClick()

        compose.onNodeWithTag("screen_home").assertIsDisplayed()
    }

    @Test
    fun eachTabKeepsItsOwnScreens() {
        compose.onNodeWithTag("nav_learn").performClick()
        compose.scrollAndClick("class_8")
        compose.onNodeWithTag("nav_listen").performClick()

        compose.onNodeWithTag("nav_learn").performClick()

        compose.onNodeWithTag("screen_subjects").assertIsDisplayed()
        // Choosing the current tab again goes back to its first screen.
        compose.onNodeWithTag("nav_learn").performClick()
        compose.onNodeWithTag("screen_learn").assertIsDisplayed()
    }

    @Test
    fun audioButtonOnDownloadsReturnsToListen() {
        compose.onNodeWithTag("nav_listen").performClick()
        compose.scrollAndClick("listen_downloads")
        compose.onNodeWithTag("screen_downloads").assertIsDisplayed()

        compose.scrollAndClick("downloads_listen")

        compose.onNodeWithTag("screen_listen").assertIsDisplayed()
    }

    @Test
    fun learnPathReachesSampleContentAndQuestions() {
        compose.onNodeWithTag("nav_learn").performClick()
        compose.scrollAndClick("class_8")
        compose.scrollAndClick("subject_PHYSICS")
        compose.onNodeWithTag("screen_chapters").assertIsDisplayed()
        compose.scrollAndClick("chapter_sample_ch_motion")
        compose.scrollAndClick("sample_topic_1")
        compose.scrollToInLesson("sample_notice")
        compose.scrollAndClickInLesson("content_qa")
        compose.waitForTag("screen_qa")
    }

    @Test
    fun sampleTestCanBeSubmitted() {
        compose.onNodeWithTag("nav_practice").performClick()
        compose.scrollAndClick("practice_mock")
        compose.waitForTag("screen_mock")
        compose.discardRunningTest()
        compose.scrollAndClick("mock_start")
        compose.scrollAndClick("option_0")
        compose.scrollAndClick("mock_submit")
        compose.onNodeWithTag("submit_confirm").performClick()

        compose.waitForTag("screen_result")
    }

    @Test
    fun subjectWithoutChaptersOffersTheSample() {
        compose.onNodeWithTag("nav_learn").performClick()
        compose.scrollAndClick("class_9")
        compose.scrollAndClick("subject_HISTORY")

        compose.scrollAndClick("chapters_sample")

        compose.waitForTag("screen_topics")
    }

    @Test
    fun historyChapterOpensItsTimelinesAndDiagrams() {
        compose.onNodeWithTag("nav_learn").performClick()
        compose.scrollAndClick("class_11")
        compose.scrollAndClick("subject_HISTORY")
        compose.scrollAndClick("chapter_wh11_c1")

        compose.scrollAndClick("chapter_visuals")

        compose.waitForTag("visual_wh11_c1_v1")
        compose.onNodeWithTag("sample_notice").assertExists()
    }

    @Test
    fun profileLinksOpenAccountScreens() {
        compose.onNodeWithTag("nav_profile").performClick()
        compose.scrollAndClick("profile_login")
        compose.onNodeWithTag("screen_login").assertIsDisplayed()
        compose.scrollAndClick("auth_register")
        compose.onNodeWithTag("screen_register").assertIsDisplayed()

        Espresso.pressBack()

        compose.scrollAndClick("auth_forgot")
        compose.onNodeWithTag("screen_forgot_password").assertIsDisplayed()
    }
}
