package com.ncertpathshala.ai

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ncertpathshala.ai.core.theme.PathshalaTheme
import com.ncertpathshala.ai.domain.model.AuthError
import com.ncertpathshala.ai.feature.auth.AuthFormState
import com.ncertpathshala.ai.feature.auth.ForgotPasswordScreen
import com.ncertpathshala.ai.feature.auth.LoginScreen
import com.ncertpathshala.ai.feature.auth.RegistrationScreen
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Form validation and messages, without any account service. */
@RunWith(AndroidJUnit4::class)
class AuthScreensTest {
    @get:Rule
    val compose = createComposeRule()

    private var submissions = 0

    private fun text(id: Int, vararg args: Any) =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(id, *args)

    private fun showLogin(configured: Boolean = true, form: AuthFormState = AuthFormState()) =
        compose.setContent {
            PathshalaTheme {
                LoginScreen(configured, form, { _, _ -> submissions++ }, {}, {}, {})
            }
        }

    @Test
    fun emptyLoginShowsErrorsAndSendsNothing() {
        showLogin()

        compose.scrollAndClick("auth_submit")

        compose.onNodeWithText(text(R.string.error_email_invalid)).assertExists()
        compose.onNodeWithText(text(R.string.error_password_required)).assertExists()
        assertEquals(0, submissions)
    }

    @Test
    fun completeLoginIsSubmittedOnce() {
        showLogin()
        compose.onNodeWithTag("field_email").performTextInput("student@example.com")
        compose.onNodeWithTag("field_password").performTextInput("password123")

        compose.scrollAndClick("auth_submit")

        assertEquals(1, submissions)
    }

    @Test
    fun emptyRegistrationShowsErrorsAndSendsNothing() {
        compose.setContent {
            PathshalaTheme {
                RegistrationScreen(true, AuthFormState(), { _, _, _ -> submissions++ }, {})
            }
        }

        compose.scrollAndClick("auth_submit")

        compose.onNodeWithText(text(R.string.error_name_required)).assertExists()
        compose.onNodeWithText(text(R.string.error_email_invalid)).assertExists()
        compose.onNodeWithText(text(R.string.error_password_short, 8)).assertExists()
        assertEquals(0, submissions)
    }

    @Test
    fun emptyPasswordResetSendsNothing() {
        compose.setContent {
            PathshalaTheme { ForgotPasswordScreen(true, AuthFormState(), { submissions++ }, {}) }
        }

        compose.scrollAndClick("auth_submit")

        compose.onNodeWithText(text(R.string.error_email_invalid)).assertExists()
        assertEquals(0, submissions)
    }

    @Test
    fun unconfiguredBuildSaysSoAndSendsNothing() {
        showLogin(configured = false)
        compose.onNodeWithTag("field_email").performTextInput("student@example.com")
        compose.onNodeWithTag("field_password").performTextInput("password123")

        compose.scrollAndClick("auth_submit")

        compose.onNodeWithTag("auth_not_configured").assertExists()
        assertEquals(0, submissions)
    }

    @Test
    fun serverErrorIsShownAndBusyFormCannotBeResubmitted() {
        showLogin(form = AuthFormState(busy = true, error = AuthError.INVALID_CREDENTIALS))

        compose.onNodeWithTag("auth_error").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("auth_submit").assertIsNotEnabled()
    }
}
