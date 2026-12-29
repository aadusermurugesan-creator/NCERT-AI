package com.ncertpathshala.ai

import android.graphics.Bitmap
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.core.os.LocaleListCompat
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Walks through the app and saves one picture per screen. A screen that cannot be
 * reached is reported at the end, so the other pictures are still produced.
 */
@RunWith(AndroidJUnit4::class)
class ScreenshotTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val failures = mutableListOf<String>()
    private var count = 0

    private fun shot(name: String) {
        compose.waitForIdle()
        Thread.sleep(700) // lets ripples and transitions finish on a slow emulator
        val folder = InstrumentationRegistry.getArguments().getString("additionalTestOutputDir")
        val directory = folder?.let(::File) ?: instrumentation.targetContext.getExternalFilesDir(null)!!
        directory.mkdirs()
        val bitmap = instrumentation.uiAutomation.takeScreenshot()
        count += 1
        File(directory, "%02d_%s.png".format(count, name)).outputStream().use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    private fun tap(tag: String) = compose.scrollAndClick(tag)

    /** Opens a tab and returns to its first screen. */
    private fun tab(name: String) {
        compose.onNodeWithTag("nav_$name").performClick()
        compose.waitForIdle()
        if (!compose.exists("screen_$name")) compose.onNodeWithTag("nav_$name").performClick()
        compose.waitForTag("screen_$name")
    }

    private fun step(name: String, navigate: () -> Unit) {
        runCatching {
            navigate()
            shot(name)
        }.onFailure { failures += "$name: ${it.message}" }
    }

    @Test
    fun captureEveryScreen() {
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.waitUntil(20_000L) {
                compose.exists("screen_home") || compose.exists("screen_onboarding")
            }
            if (compose.exists("screen_onboarding")) shot("onboarding")
            compose.startOnHome()

            step("home") { tab("home") }
            step("learn_classes") { tab("learn") }
            step("subjects") { tap("class_8") }
            step("chapters") { tap("subject_PHYSICS") }
            step("topics") { tap("chapters_sample") }
            step("lesson") { tap("sample_topic_1") }
            step("questions_and_answers") { tap("content_qa") }
            step("listen") { tab("listen") }
            step("audio_player") { tap("listen_player") }
            step("downloads") { tab("listen"); tap("listen_downloads") }
            step("practice") { tab("practice") }
            step("mcq_quiz") { tap("practice_quiz") }
            step("previous_year_questions") { tab("practice"); tap("practice_pyq") }
            step("mock_exam") { tab("practice"); tap("practice_mock") }
            step("mock_test") { tap("mock_start") }
            step("exam_result") { tap("option_0"); tap("mock_submit") }
            step("analytics") { tab("practice"); tap("practice_analytics") }
            step("ai_assistant") { tab("practice"); tap("practice_ai_assistant") }
            step("profile") { tab("profile") }
            step("login") { tap("profile_login") }
            step("forgot_password") { tap("auth_forgot") }
            step("registration") { tab("profile"); tap("profile_register") }
            step("bookmarks") { tab("profile"); tap("profile_bookmarks") }
            step("settings") { tab("profile"); tap("profile_settings") }
            step("settings_dark") { tap("theme_option_DARK") }
            step("home_dark") { tab("home") }
            step("home_tamil") {
                tab("profile")
                tap("profile_settings")
                tap("theme_option_LIGHT")
                compose.runOnUiThread {
                    AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags("ta"))
                }
                compose.waitForIdle()
                Thread.sleep(2_000) // the activity restarts in the new language
                tab("home")
            }
            step("practice_tamil") { tab("practice") }
            compose.useDeviceLanguage()
        }
        check(failures.isEmpty()) { "Screens not captured:\n" + failures.joinToString("\n") }
    }
}
