package com.ncertpathshala.ai.data.audio

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.ncertpathshala.ai.domain.audio.LessonId
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine

/** What the player screen shows. */
data class PlayerState(
    val lessonId: LessonId? = null,
    val index: Int = 0,
    val title: String = "",
    val part: Int = 0,
    val parts: Int = 0,
    val playing: Boolean = false,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val failed: Boolean = false,
)

/**
 * One screen's link to the [PlaybackService]. Call [release] when the screen's
 * ViewModel is cleared, so that the service can stop. Use from the main thread.
 */
class PlayerConnection @Inject constructor(@ApplicationContext private val context: Context) {
    private var future: ListenableFuture<MediaController>? = null
    private val _state = MutableStateFlow(PlayerState())
    val state: StateFlow<PlayerState> = _state.asStateFlow()

    suspend fun controller(): MediaController {
        val current = future ?: MediaController.Builder(
            context,
            SessionToken(context, ComponentName(context, PlaybackService::class.java)),
        ).buildAsync().also { future = it }
        val controller = current.await()
        if (!listening) {
            listening = true
            controller.addListener(
                object : Player.Listener {
                    override fun onEvents(player: Player, events: Player.Events) = update(player)
                },
            )
        }
        update(controller)
        return controller
    }

    private var listening = false

    /** Refreshes the position, which changes without events. */
    fun tick() {
        val controller = future?.takeIf { it.isDone && !it.isCancelled }?.let { runCatching { it.get() }.getOrNull() }
        if (controller != null) update(controller)
    }

    private fun update(player: Player) {
        val id = player.currentMediaItem?.mediaId.orEmpty()
        val lesson = LessonId.parse(id.substringBefore('#'))
        val index = id.substringAfter('#').toIntOrNull() ?: 0
        val lessonParts = (0 until player.mediaItemCount).count {
            player.getMediaItemAt(it).mediaId.substringBefore('#') == id.substringBefore('#')
        }
        _state.value = PlayerState(
            lessonId = lesson,
            index = index,
            title = player.currentMediaItem?.mediaMetadata?.title?.toString().orEmpty(),
            part = if (lesson == null) 0 else index + 1,
            parts = lessonParts,
            playing = player.isPlaying,
            positionMs = player.currentPosition.coerceAtLeast(0),
            durationMs = player.duration.takeIf { it != C.TIME_UNSET } ?: 0,
            failed = player.playerError != null,
        )
    }

    fun release() {
        future?.let { MediaController.releaseFuture(it) }
        future = null
        listening = false
    }

    private suspend fun <T> ListenableFuture<T>.await(): T = suspendCancellableCoroutine { continuation ->
        addListener(
            {
                try {
                    continuation.resume(get())
                } catch (error: Exception) {
                    continuation.resumeWithException(error)
                }
            },
            ContextCompat.getMainExecutor(context),
        )
    }
}

/** One lesson as playlist entries, one per file. */
fun mediaItems(lesson: PreparedLesson): List<MediaItem> = lesson.files.mapIndexed { index, file ->
    val uri = Uri.fromFile(file)
    MediaItem.Builder()
        .setMediaId(mediaId(lesson.id.toString(), index))
        .setUri(uri)
        .setRequestMetadata(MediaItem.RequestMetadata.Builder().setMediaUri(uri).build())
        .setMediaMetadata(
            MediaMetadata.Builder().setTitle(lesson.title).setArtist("NCERT Pathshala AI").build(),
        )
        .build()
}
