package com.ncertpathshala.ai.feature.audio

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.ncertpathshala.ai.R
import com.ncertpathshala.ai.core.common.EmptyState
import com.ncertpathshala.ai.core.common.LoadingState
import com.ncertpathshala.ai.core.common.ScreenColumn
import com.ncertpathshala.ai.core.common.SecondaryButton
import com.ncertpathshala.ai.core.common.SectionCard
import com.ncertpathshala.ai.core.database.AudioBookmarkEntity
import com.ncertpathshala.ai.core.database.LessonDownloadRow
import com.ncertpathshala.ai.core.database.PlaylistEntity
import com.ncertpathshala.ai.core.database.PlaylistItemEntity
import com.ncertpathshala.ai.data.audio.AudioProblem
import com.ncertpathshala.ai.data.audio.DownloadStatus
import com.ncertpathshala.ai.domain.audio.LessonId
import com.ncertpathshala.ai.domain.model.ChapterItem

/** Lessons stored on the device. They play without a connection. */
@Composable
fun DownloadsScreen(
    downloads: List<LessonDownloadRow>,
    chapters: List<ChapterItem>,
    downloading: Set<LessonId>,
    preparing: Boolean,
    problem: AudioProblem?,
    onPlay: (LessonId) -> Unit,
    onRetry: (LessonId) -> Unit,
    onDelete: (LessonId) -> Unit,
    onOpenListen: () -> Unit,
    onBack: () -> Unit,
) {
    ScreenColumn(stringResource(R.string.downloads_title), "screen_downloads", onBack = onBack) {
        AudioProblemMessage(problem)
        if (preparing) LoadingState()
        if (downloads.isEmpty()) EmptyState(stringResource(R.string.downloads_empty))
        downloads.forEach { row ->
            val id = LessonId.parse(row.lessonId) ?: return@forEach
            SectionCard(lessonLabel(id, chapters)) {
                val busy = id in downloading || row.status == DownloadStatus.GENERATING.name
                val ready = row.status == DownloadStatus.READY.name
                Text(
                    stringResource(
                        when {
                            ready -> R.string.audio_status_ready
                            busy -> R.string.audio_downloading
                            else -> R.string.audio_status_failed
                        },
                    ),
                )
                if (ready) {
                    SecondaryButton(stringResource(R.string.player_play), { onPlay(id) })
                } else if (!busy) {
                    SecondaryButton(stringResource(R.string.action_retry), { onRetry(id) })
                }
                SecondaryButton(
                    text = stringResource(R.string.action_delete),
                    onClick = { onDelete(id) },
                    modifier = Modifier.testTag("delete_${row.lessonId}"),
                )
            }
        }
        SecondaryButton(
            text = stringResource(R.string.listen_title),
            onClick = onOpenListen,
            modifier = Modifier.testTag("downloads_listen"),
        )
    }
}

/** Audio bookmarks and playlists. */
@Composable
fun AudioLibraryScreen(
    chapters: List<ChapterItem>,
    bookmarks: List<AudioBookmarkEntity>,
    playlists: List<PlaylistEntity>,
    items: List<PlaylistItemEntity>,
    preparing: Boolean,
    problem: AudioProblem?,
    onPlayBookmark: (AudioBookmarkEntity) -> Unit,
    onRemoveBookmark: (Long) -> Unit,
    onPlayPlaylist: (Long) -> Unit,
    onRemovePlaylist: (Long) -> Unit,
    onRemoveFromPlaylist: (Long, String) -> Unit,
    onBack: () -> Unit,
) {
    ScreenColumn(stringResource(R.string.audio_library_title), "screen_audio_library", onBack = onBack) {
        AudioProblemMessage(problem)
        if (preparing) LoadingState()
        if (bookmarks.isEmpty() && playlists.isEmpty()) EmptyState(stringResource(R.string.audio_library_empty))
        playlists.forEach { playlist ->
            SectionCard(playlist.name) {
                val entries = items.filter { it.playlistId == playlist.id }
                entries.forEach { entry ->
                    Text(lessonLabel(LessonId.parse(entry.lessonId), chapters))
                    SecondaryButton(
                        text = stringResource(R.string.audio_remove_from_playlist),
                        onClick = { onRemoveFromPlaylist(playlist.id, entry.lessonId) },
                    )
                }
                if (entries.isNotEmpty()) {
                    SecondaryButton(stringResource(R.string.player_play), { onPlayPlaylist(playlist.id) })
                }
                SecondaryButton(stringResource(R.string.action_delete), { onRemovePlaylist(playlist.id) })
            }
        }
        bookmarks.forEach { bookmark ->
            val seconds = bookmark.positionMs / 1000
            SectionCard(lessonLabel(LessonId.parse(bookmark.lessonId), chapters)) {
                Text(
                    stringResource(
                        R.string.audio_bookmark_at,
                        bookmark.itemIndex + 1,
                        "%d:%02d".format(seconds / 60, seconds % 60),
                    ),
                )
                SecondaryButton(stringResource(R.string.player_play), { onPlayBookmark(bookmark) })
                SecondaryButton(stringResource(R.string.action_delete), { onRemoveBookmark(bookmark.id) })
            }
        }
    }
}
