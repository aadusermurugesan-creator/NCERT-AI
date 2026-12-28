package com.ncertpathshala.ai.feature.auth

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import com.ncertpathshala.ai.R
import com.ncertpathshala.ai.core.common.PrimaryButton
import com.ncertpathshala.ai.core.common.ScreenColumn
import com.ncertpathshala.ai.domain.model.AuthError
import com.ncertpathshala.ai.domain.model.ProfileLimits
import com.ncertpathshala.ai.domain.usecase.InputValidation

/* Passwords are deliberately kept out of saved instance state. */

@Composable
fun LoginScreen(
    configured: Boolean,
    form: AuthFormState,
    onSubmit: (email: String, password: String) -> Unit,
    onBack: () -> Unit,
    onRegister: () -> Unit,
    onForgotPassword: () -> Unit,
) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var submitted by rememberSaveable { mutableStateOf(false) }
    val emailOk = InputValidation.isValidEmail(email)

    ScreenColumn(stringResource(R.string.auth_login_title), "screen_login", onBack = onBack) {
        if (!configured) NotConfiguredNotice()
        EmailField(email, showError = submitted && !emailOk) { email = it }
        PasswordField(
            value = password,
            label = stringResource(R.string.auth_password),
            tag = "field_password",
            error = if (submitted && password.isEmpty()) {
                stringResource(R.string.error_password_required)
            } else {
                null
            },
        ) { password = it }
        SubmitButton(R.string.auth_login_title, form.busy) {
            submitted = true
            if (configured && emailOk && password.isNotEmpty()) onSubmit(email, password)
        }
        FormError(form.error)
        TextButton(onClick = onForgotPassword, modifier = Modifier.testTag("auth_forgot")) {
            Text(stringResource(R.string.auth_forgot_title))
        }
        TextButton(onClick = onRegister, modifier = Modifier.testTag("auth_register")) {
            Text(stringResource(R.string.auth_register_title))
        }
    }
}

@Composable
fun RegistrationScreen(
    configured: Boolean,
    form: AuthFormState,
    onSubmit: (name: String, email: String, password: String) -> Unit,
    onBack: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    var submitted by rememberSaveable { mutableStateOf(false) }

    val nameOk = name.isNotBlank()
    val emailOk = InputValidation.isValidEmail(email)
    val passwordOk = InputValidation.isValidNewPassword(password)
    val matches = password == confirmation

    ScreenColumn(stringResource(R.string.auth_register_title), "screen_register", onBack = onBack) {
        if (!configured) NotConfiguredNotice()
        OutlinedTextField(
            value = name,
            onValueChange = { name = it.take(ProfileLimits.MAX_NAME_LENGTH) },
            label = { Text(stringResource(R.string.auth_name)) },
            isError = submitted && !nameOk,
            supportingText = if (submitted && !nameOk) {
                { Text(stringResource(R.string.error_name_required)) }
            } else {
                null
            },
            singleLine = true,
            modifier = Modifier.testTag("field_name"),
        )
        EmailField(email, showError = submitted && !emailOk) { email = it }
        PasswordField(
            value = password,
            label = stringResource(R.string.auth_password),
            tag = "field_password",
            error = if (submitted && !passwordOk) {
                stringResource(R.string.error_password_short, InputValidation.MIN_PASSWORD_LENGTH)
            } else {
                null
            },
        ) { password = it }
        PasswordField(
            value = confirmation,
            label = stringResource(R.string.auth_confirm_password),
            tag = "field_confirm_password",
            error = if (submitted && !matches) stringResource(R.string.error_password_mismatch) else null,
        ) { confirmation = it }
        SubmitButton(R.string.auth_register_title, form.busy) {
            submitted = true
            if (configured && nameOk && emailOk && passwordOk && matches) {
                onSubmit(name, email, password)
            }
        }
        FormError(form.error)
    }
}

@Composable
fun ForgotPasswordScreen(
    configured: Boolean,
    form: AuthFormState,
    onSubmit: (email: String) -> Unit,
    onBack: () -> Unit,
) {
    var email by rememberSaveable { mutableStateOf("") }
    var submitted by rememberSaveable { mutableStateOf(false) }
    val emailOk = InputValidation.isValidEmail(email)

    ScreenColumn(stringResource(R.string.auth_forgot_title), "screen_forgot_password", onBack = onBack) {
        if (!configured) NotConfiguredNotice()
        EmailField(email, showError = submitted && !emailOk) { email = it }
        SubmitButton(R.string.auth_send_reset, form.busy) {
            submitted = true
            if (configured && emailOk) onSubmit(email)
        }
        FormError(form.error)
        if (form.succeeded) {
            Text(
                stringResource(R.string.auth_reset_sent),
                modifier = Modifier.testTag("auth_reset_sent").announced(),
            )
        }
    }
}

@Composable
private fun NotConfiguredNotice() {
    Text(
        stringResource(R.string.auth_not_configured),
        color = MaterialTheme.colorScheme.error,
        modifier = Modifier.testTag("auth_not_configured"),
    )
}

@Composable
private fun SubmitButton(labelRes: Int, busy: Boolean, onClick: () -> Unit) {
    PrimaryButton(
        text = stringResource(if (busy) R.string.auth_working else labelRes),
        onClick = onClick,
        enabled = !busy,
        modifier = Modifier.testTag("auth_submit"),
    )
}

@Composable
private fun FormError(error: AuthError?) {
    if (error != null) {
        Text(
            stringResource(error.messageRes),
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.testTag("auth_error").announced(),
        )
    }
}

/** Makes screen readers speak a message when it appears. */
private fun Modifier.announced() = semantics { liveRegion = LiveRegionMode.Polite }

private val AuthError.messageRes: Int
    get() = when (this) {
        AuthError.INVALID_CREDENTIALS -> R.string.auth_error_credentials
        AuthError.INVALID_EMAIL -> R.string.error_email_invalid
        AuthError.EMAIL_IN_USE -> R.string.auth_error_email_in_use
        AuthError.WEAK_PASSWORD -> R.string.auth_error_weak_password
        AuthError.USER_DISABLED -> R.string.auth_error_disabled
        AuthError.TOO_MANY_REQUESTS -> R.string.auth_error_too_many
        AuthError.NETWORK -> R.string.auth_error_network
        AuthError.NOT_ENABLED -> R.string.auth_error_not_enabled
        AuthError.NOT_CONFIGURED -> R.string.auth_not_configured
        AuthError.UNKNOWN -> R.string.auth_error_unknown
    }

@Composable
private fun EmailField(value: String, showError: Boolean, onValueChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(stringResource(R.string.auth_email)) },
        isError = showError,
        supportingText = if (showError) {
            { Text(stringResource(R.string.error_email_invalid)) }
        } else {
            null
        },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
        singleLine = true,
        modifier = Modifier.testTag("field_email"),
    )
}

@Composable
private fun PasswordField(
    value: String,
    label: String,
    tag: String,
    error: String?,
    onValueChange: (String) -> Unit,
) {
    var visible by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        isError = error != null,
        supportingText = if (error != null) {
            { Text(error) }
        } else {
            null
        },
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        singleLine = true,
        modifier = Modifier.testTag(tag),
    )
    TextButton(onClick = { visible = !visible }) {
        Text(stringResource(if (visible) R.string.auth_hide_password else R.string.auth_show_password))
    }
}
