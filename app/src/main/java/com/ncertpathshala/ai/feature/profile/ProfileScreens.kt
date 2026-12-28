package com.ncertpathshala.ai.feature.profile

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.ncertpathshala.ai.R
import com.ncertpathshala.ai.core.common.ChipGroup
import com.ncertpathshala.ai.core.common.PrimaryButton
import com.ncertpathshala.ai.core.common.ScreenColumn
import com.ncertpathshala.ai.core.common.SecondaryButton
import com.ncertpathshala.ai.core.common.SectionCard
import com.ncertpathshala.ai.core.navigation.Routes
import com.ncertpathshala.ai.domain.model.AppSettings
import com.ncertpathshala.ai.domain.model.AuthState
import com.ncertpathshala.ai.domain.model.ProfileLimits
import com.ncertpathshala.ai.domain.model.SyncStatus
import com.ncertpathshala.ai.feature.home.CurriculumContent

/** Student profile and preferences, synced to the account when signed in. */
@Composable
fun ProfileScreen(
    settings: AppSettings,
    account: AccountUiState,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onSignOut: () -> Unit,
    onConfirmSignOut: () -> Unit,
    onCancelSignOut: () -> Unit,
    onRetrySync: () -> Unit,
    onOpen: (String) -> Unit,
) {
    // Keyed on the stored name so that a profile loaded from the account is shown.
    var name by rememberSaveable(settings.studentName) { mutableStateOf(settings.studentName) }
    val signedIn = account.auth as? AuthState.SignedIn

    SignOutDialog(account.signOut, onConfirmSignOut, onCancelSignOut)

    ScreenColumn(stringResource(R.string.nav_profile), "screen_profile") {
        if (signedIn == null) {
            Text(stringResource(R.string.profile_not_signed_in))
        } else {
            // A failure of either sync is shown, and one retry repeats both.
            val status = if (account.studySync == SyncStatus.FAILED) SyncStatus.FAILED else account.sync
            AccountCard(signedIn.email, status, onSignOut, onRetrySync)
        }
        OutlinedTextField(
            value = name,
            onValueChange = { name = it.take(ProfileLimits.MAX_NAME_LENGTH) },
            label = { Text(stringResource(R.string.profile_name_label)) },
            singleLine = true,
            modifier = Modifier.testTag("profile_name"),
        )
        PrimaryButton(
            text = stringResource(R.string.action_save),
            onClick = { onUpdateSettings { it.copy(studentName = name.trim()) } },
            modifier = Modifier.testTag("profile_save"),
        )
        // Shown only once the stored value matches, so it never claims a save too early.
        if (name.isNotBlank() && name.trim() == settings.studentName) {
            Text(stringResource(R.string.profile_saved))
        }
        SectionCard(stringResource(R.string.profile_class_label)) {
            CurriculumContent { curriculum ->
                ChipGroup(
                    options = curriculum.classLevels,
                    selected = settings.preferredClass,
                    label = { stringResource(R.string.class_label, it) },
                    tag = { "profile_class_$it" },
                    onSelect = { level -> onUpdateSettings { it.copy(preferredClass = level) } },
                )
            }
        }
        val accountLinks = if (signedIn == null) {
            listOf(Routes.LOGIN to R.string.auth_login_title, Routes.REGISTER to R.string.auth_register_title)
        } else {
            emptyList()
        }
        (listOf(
            Routes.SETTINGS to R.string.settings_title,
            Routes.BOOKMARKS to R.string.bookmarks_title,
            Routes.DOWNLOADS to R.string.downloads_title,
            Routes.ANALYTICS to R.string.analytics_title,
        ) + accountLinks).forEach { (route, label) ->
            SecondaryButton(
                text = stringResource(label),
                onClick = { onOpen(route) },
                modifier = Modifier.testTag("profile_$route"),
            )
        }
    }
}

@Composable
private fun AccountCard(
    email: String,
    sync: SyncStatus,
    onSignOut: () -> Unit,
    onRetrySync: () -> Unit,
) {
    SectionCard(stringResource(R.string.profile_account_title)) {
        Text(
            stringResource(R.string.profile_signed_in_as, email),
            modifier = Modifier.testTag("profile_email"),
        )
        val statusRes = when (sync) {
            SyncStatus.IDLE -> null
            SyncStatus.SYNCING -> R.string.profile_sync_running
            SyncStatus.SYNCED -> R.string.profile_sync_done
            SyncStatus.FAILED -> R.string.profile_sync_failed
        }
        if (statusRes != null) Text(stringResource(statusRes))
        if (sync == SyncStatus.FAILED) {
            SecondaryButton(
                text = stringResource(R.string.action_retry),
                onClick = onRetrySync,
                modifier = Modifier.testTag("profile_sync_retry"),
            )
        }
        Text(stringResource(R.string.profile_sign_out_note))
        SecondaryButton(
            text = stringResource(R.string.profile_sign_out),
            onClick = onSignOut,
            modifier = Modifier.testTag("profile_sign_out"),
        )
    }
}

/** Nothing is removed until the student confirms here. */
@Composable
internal fun SignOutDialog(step: SignOutStep, onConfirm: () -> Unit, onCancel: () -> Unit) {
    if (step == SignOutStep.None) return
    val message = when (step) {
        is SignOutStep.Confirm -> if (step.unsynced == 0) {
            stringResource(R.string.sign_out_confirm)
        } else {
            stringResource(R.string.sign_out_confirm_pending, step.unsynced)
        }

        is SignOutStep.Unsaved -> stringResource(R.string.sign_out_unsaved, step.unsynced)
        SignOutStep.Saving, SignOutStep.None -> stringResource(R.string.sign_out_saving)
    }
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(stringResource(R.string.sign_out_title)) },
        text = { Text(message) },
        confirmButton = {
            if (step != SignOutStep.Saving) {
                TextButton(onClick = onConfirm, modifier = Modifier.testTag("sign_out_confirm")) {
                    Text(
                        stringResource(
                            if (step is SignOutStep.Unsaved) R.string.sign_out_anyway else R.string.profile_sign_out,
                        ),
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onCancel, modifier = Modifier.testTag("sign_out_cancel")) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}
