package com.ncertpathshala.ai.feature.auth

import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import com.ncertpathshala.ai.R
import com.ncertpathshala.ai.core.common.EmptyState
import com.ncertpathshala.ai.core.common.PrimaryButton
import com.ncertpathshala.ai.core.common.ScreenColumn
import com.ncertpathshala.ai.domain.usecase.InputValidation

/*
 * The forms validate input but there is no account service yet, so a valid
 * submission reports that nothing was sent. Passwords are deliberately kept out
 * of saved instance state.
 */

@Composable
fun LoginScreen(onBack: () -> Unit, onRegister: () -> Unit, onForgotPassword: () -> Unit) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var submitted by rememberSaveable { mutableStateOf(false) }
    val emailOk = InputValidation.isValidEmail(email)

    ScreenColumn(stringResource(R.string.auth_login_title), "screen_login", onBack = onBack) {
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
        PrimaryButton(
            text = stringResource(R.string.auth_login_title),
            onClick = { submitted = true },
            modifier = Modifier.testTag("auth_submit"),
        )
        if (submitted && emailOk && password.isNotEmpty()) {
            AccountsComingSoon()
        }
        TextButton(onClick = onForgotPassword, modifier = Modifier.testTag("auth_forgot")) {
            Text(stringResource(R.string.auth_forgot_title))
        }
        TextButton(onClick = onRegister, modifier = Modifier.testTag("auth_register")) {
            Text(stringResource(R.string.auth_register_title))
        }
    }
}

@Composable
fun RegistrationScreen(onBack: () -> Unit) {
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
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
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
        PrimaryButton(
            text = stringResource(R.string.auth_register_title),
            onClick = { submitted = true },
            modifier = Modifier.testTag("auth_submit"),
        )
        if (submitted && nameOk && emailOk && passwordOk && matches) {
            AccountsComingSoon()
        }
    }
}

@Composable
fun ForgotPasswordScreen(onBack: () -> Unit) {
    var email by rememberSaveable { mutableStateOf("") }
    var submitted by rememberSaveable { mutableStateOf(false) }
    val emailOk = InputValidation.isValidEmail(email)

    ScreenColumn(stringResource(R.string.auth_forgot_title), "screen_forgot_password", onBack = onBack) {
        EmailField(email, showError = submitted && !emailOk) { email = it }
        PrimaryButton(
            text = stringResource(R.string.auth_send_reset),
            onClick = { submitted = true },
            modifier = Modifier.testTag("auth_submit"),
        )
        if (submitted && emailOk) AccountsComingSoon()
    }
}

@Composable
private fun AccountsComingSoon() {
    EmptyState(
        title = stringResource(R.string.coming_soon),
        message = stringResource(R.string.auth_unavailable),
    )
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
