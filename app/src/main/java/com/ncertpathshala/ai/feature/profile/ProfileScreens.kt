package com.ncertpathshala.ai.feature.profile

import androidx.compose.material3.OutlinedTextField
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
import com.ncertpathshala.ai.core.common.EmptyState
import com.ncertpathshala.ai.core.common.PrimaryButton
import com.ncertpathshala.ai.core.common.SampleNotice
import com.ncertpathshala.ai.core.common.ScreenColumn
import com.ncertpathshala.ai.core.common.SecondaryButton
import com.ncertpathshala.ai.core.common.SectionCard
import com.ncertpathshala.ai.core.navigation.Routes
import com.ncertpathshala.ai.data.sample.SampleContent
import com.ncertpathshala.ai.domain.model.AppSettings
import com.ncertpathshala.ai.feature.home.CurriculumContent

private const val MAX_NAME_LENGTH = 40

/** Student profile kept on this device until accounts exist. */
@Composable
fun ProfileScreen(
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onOpen: (String) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(settings.studentName) }

    ScreenColumn(stringResource(R.string.nav_profile), "screen_profile") {
        Text(stringResource(R.string.profile_not_signed_in))
        OutlinedTextField(
            value = name,
            onValueChange = { name = it.take(MAX_NAME_LENGTH) },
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
        listOf(
            Routes.SETTINGS to R.string.settings_title,
            Routes.BOOKMARKS to R.string.bookmarks_title,
            Routes.DOWNLOADS to R.string.downloads_title,
            Routes.ANALYTICS to R.string.analytics_title,
            Routes.LOGIN to R.string.auth_login_title,
            Routes.REGISTER to R.string.auth_register_title,
        ).forEach { (route, label) ->
            SecondaryButton(
                text = stringResource(label),
                onClick = { onOpen(route) },
                modifier = Modifier.testTag("profile_$route"),
            )
        }
    }
}

@Composable
fun BookmarksScreen(
    bookmarkedIds: Set<String>,
    onOpen: (String) -> Unit,
    onRemove: (String) -> Unit,
    onBack: () -> Unit,
) {
    // Ids without matching content are ignored.
    val topics = SampleContent.topics.filter { it.id in bookmarkedIds }
    ScreenColumn(stringResource(R.string.bookmarks_title), "screen_bookmarks", onBack = onBack) {
        if (topics.isEmpty()) {
            EmptyState(message = stringResource(R.string.bookmarks_empty))
        } else {
            SampleNotice()
            topics.forEach { topic ->
                SectionCard(stringResource(topic.titleRes)) {
                    SecondaryButton(
                        text = stringResource(topic.titleRes),
                        onClick = { onOpen(topic.id) },
                        modifier = Modifier.testTag("bookmark_open_${topic.id}"),
                    )
                    SecondaryButton(
                        text = stringResource(R.string.content_bookmark_remove),
                        onClick = { onRemove(topic.id) },
                        modifier = Modifier.testTag("bookmark_remove_${topic.id}"),
                    )
                }
            }
        }
    }
}

@Composable
fun DownloadsScreen(onOpenListen: () -> Unit, onBack: () -> Unit) {
    ScreenColumn(stringResource(R.string.downloads_title), "screen_downloads", onBack = onBack) {
        EmptyState(message = stringResource(R.string.downloads_empty))
        SecondaryButton(
            text = stringResource(R.string.listen_title),
            onClick = onOpenListen,
            modifier = Modifier.testTag("downloads_listen"),
        )
    }
}
