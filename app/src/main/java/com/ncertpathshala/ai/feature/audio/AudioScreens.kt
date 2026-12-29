package com.ncertpathshala.ai.feature.audio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.unit.dp
import com.ncertpathshala.ai.R
import com.ncertpathshala.ai.core.common.ChipGroup
import com.ncertpathshala.ai.core.common.EmptyState
import com.ncertpathshala.ai.core.common.LoadingState
import com.ncertpathshala.ai.core.common.PrimaryButton
import com.ncertpathshala.ai.core.common.ScreenColumn
import com.ncertpathshala.ai.core.common.SecondaryButton
import com.ncertpathshala.ai.core.common.SectionCard
import com.ncertpathshala.ai.core.database.PlaylistEntity
import com.ncertpathshala.ai.data.audio.AudioProblem
import com.ncertpathshala.ai.data.audio.PlayerState
import com.ncertpathshala.ai.domain.audio.AudioCategory
import com.ncertpathshala.ai.domain.audio.LessonId
import com.ncertpathshala.ai.domain.audio.SLEEP_MINUTES
import com.ncertpathshala.ai.domain.model.ChapterItem
import com.ncertpathshala.ai.domain.model.ProfileLimits
import com.ncertpathshala.ai.feature.learning.localized

/** Choose what to hear, then play it or keep it for offline use. */
@Composable
fun ListenScreen(
    chapters: List<ChapterItem>,
    selection: Selection,
    playlists: List<PlaylistEntity>,
    preparing: Boolean,
    downloading: Boolean,
    problem: AudioProblem?,
    onSelectLanguage: (String) -> Unit,
    onSelectChapter: (String) -> Unit,
    onSelectCategory: (AudioCategory) -> Unit,
    onPlay: () -> Unit,
    onDownload: () -> Unit,
    onDailyRevision: () -> Unit,
    onAddToPlaylist: (Long) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onOpenQuiz: () -> Unit,
    onOpenPlayer: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenPdfReader: () -> Unit,
) {
    ScreenColumn(stringResource(R.string.listen_title), "screen_listen") {
        Text(stringResource(R.string.audio_driving_note), style = MaterialTheme.typography.bodySmall)
        ChipGroup(
            options = ProfileLimits.LANGUAGES,
            selected = selection.language,
            label = { stringResource(languageLabel(it)) },
            tag = { "audio_language_$it" },
            onSelect = onSelectLanguage,
        )
        SecondaryButton(
            text = stringResource(R.string.pdf_title),
            onClick = onOpenPdfReader,
            modifier = Modifier.testTag("listen_pdf"),
        )
        SectionCard(stringResource(R.string.ai_choose_chapter)) {
            ChipGroup(
                options = chapters,
                selected = chapters.firstOrNull { it.id == selection.chapterId },
                label = { it.title.localized() },
                tag = { "chapter_chip_${it.id}" },
                onSelect = { onSelectChapter(it.id) },
            )
        }
        SectionCard(stringResource(R.string.audio_choose_type)) {
            ChipGroup(
                options = AudioCategory.entries,
                selected = selection.category,
                label = { stringResource(it.labelRes) },
                tag = { "audio_type_${it.name}" },
                onSelect = onSelectCategory,
            )
            Text(stringResource(R.string.audio_pyq_none), style = MaterialTheme.typography.bodySmall)
        }
        AudioProblemMessage(problem)
        if (preparing) {
            LoadingState()
            Text(stringResource(R.string.audio_preparing))
        }
        if (selection.chapterId.isEmpty()) {
            EmptyState(stringResource(R.string.ai_pick_first))
        } else {
            PrimaryButton(
                text = stringResource(R.string.player_play),
                onClick = onPlay,
                enabled = !preparing,
                modifier = Modifier.testTag("audio_play"),
            )
            SecondaryButton(
                text = stringResource(if (downloading) R.string.audio_downloading else R.string.audio_download),
                onClick = onDownload,
                modifier = Modifier.testTag("audio_download"),
            )
            PlaylistAdder(playlists, onAddToPlaylist, onCreatePlaylist)
        }
        if (chapters.isNotEmpty()) {
            SecondaryButton(
                text = stringResource(R.string.audio_daily_revision),
                onClick = onDailyRevision,
                modifier = Modifier.testTag("audio_revision"),
            )
        }
        SecondaryButton(
            text = stringResource(R.string.audio_type_7),
            onClick = onOpenQuiz,
            modifier = Modifier.testTag("audio_quiz"),
        )
        SecondaryButton(
            text = stringResource(R.string.listen_open_player),
            onClick = onOpenPlayer,
            modifier = Modifier.testTag("listen_player"),
        )
        SecondaryButton(
            text = stringResource(R.string.listen_open_downloads),
            onClick = onOpenDownloads,
            modifier = Modifier.testTag("listen_downloads"),
        )
        SecondaryButton(
            text = stringResource(R.string.audio_library_title),
            onClick = onOpenLibrary,
            modifier = Modifier.testTag("listen_library"),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlaylistAdder(playlists: List<PlaylistEntity>, onAdd: (Long) -> Unit, onCreate: (String) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    SectionCard(stringResource(R.string.audio_add_to_playlist)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            playlists.forEach { playlist ->
                OutlinedButton(onClick = { onAdd(playlist.id) }) { Text("+ ${playlist.name}") }
            }
        }
        OutlinedTextField(
            value = name,
            onValueChange = { name = it.take(ListenViewModel.MAX_PLAYLIST_NAME) },
            label = { Text(stringResource(R.string.audio_playlist_name)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("playlist_name"),
        )
        if (name.isNotBlank()) {
            SecondaryButton(
                text = stringResource(R.string.audio_create_playlist),
                onClick = {
                    onCreate(name)
                    name = ""
                },
                modifier = Modifier.testTag("playlist_create"),
            )
        }
    }
}

private fun time(millis: Long): String {
    val seconds = millis / 1000
    return "%d:%02d".format(seconds / 60, seconds % 60)
}

/** Controls for the lesson that is loaded in the playback service. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlayerScreen(
    state: PlayerState,
    speed: Float,
    sleepMinutes: Int?,
    bookmarked: Boolean,
    onTogglePlay: () -> Unit,
    onRewind: () -> Unit,
    onForward: () -> Unit,
    onPreviousPart: () -> Unit,
    onNextPart: () -> Unit,
    onSpeedSelected: (Float) -> Unit,
    onSleepSelected: (Int?) -> Unit,
    onBookmark: () -> Unit,
    onBack: () -> Unit,
) {
    ScreenColumn(stringResource(R.string.player_title), "screen_player", onBack = onBack) {
        val loaded = state.lessonId != null
        if (!loaded) {
            EmptyState(stringResource(R.string.player_empty))
        } else {
            Text(state.title, style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.player_part, state.part, state.parts))
            LinearProgressIndicator(
                progress = {
                    if (state.durationMs > 0) state.positionMs.toFloat() / state.durationMs else 0f
                },
                modifier = Modifier.fillMaxWidth(),
            )
            Text("${time(state.positionMs)} / ${time(state.durationMs)}")
            if (state.failed) {
                Text(stringResource(R.string.audio_error_playback), color = MaterialTheme.colorScheme.error)
            }
        }
        PrimaryButton(
            text = stringResource(if (state.playing) R.string.player_pause else R.string.player_play),
            onClick = onTogglePlay,
            enabled = loaded,
            modifier = Modifier.testTag("player_play_pause"),
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                R.string.player_previous_part to onPreviousPart,
                R.string.player_back to onRewind,
                R.string.player_forward to onForward,
                R.string.player_next_part to onNextPart,
            ).forEach { (label, action) ->
                Button(onClick = action, enabled = loaded) { Text(stringResource(label)) }
            }
        }
        if (loaded) {
            SecondaryButton(
                text = stringResource(if (bookmarked) R.string.audio_bookmark_added else R.string.content_bookmark_add),
                onClick = onBookmark,
                modifier = Modifier.testTag("player_bookmark"),
            )
        }
        SectionCard(stringResource(R.string.player_speed)) {
            ChipGroup(
                options = ProfileLimits.PLAYBACK_SPEEDS,
                selected = speed,
                label = { stringResource(R.string.player_speed_value, it.toString().removeSuffix(".0")) },
                tag = { "speed_$it" },
                onSelect = onSpeedSelected,
            )
        }
        SectionCard(stringResource(R.string.player_sleep)) {
            ChipGroup(
                options = listOf(0) + SLEEP_MINUTES,
                selected = sleepMinutes ?: 0,
                label = {
                    if (it == 0) {
                        stringResource(R.string.player_sleep_off)
                    } else {
                        stringResource(R.string.home_target_minutes, it)
                    }
                },
                tag = { "sleep_$it" },
                onSelect = { onSleepSelected(it.takeIf { minutes -> minutes > 0 }) },
            )
        }
    }
}
