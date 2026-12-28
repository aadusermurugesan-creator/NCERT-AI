package com.ncertpathshala.ai.data.audio

import android.app.PendingIntent
import android.content.Intent
import android.net.Uri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.ncertpathshala.ai.MainActivity
import com.ncertpathshala.ai.core.database.AudioDao
import com.ncertpathshala.ai.core.database.AudioPositionEntity
import com.ncertpathshala.ai.domain.audio.SleepTimer
import dagger.hilt.android.AndroidEntryPoint
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private const val SEEK_MILLIS = 10_000L

/** Identifies one file of one lesson. */
fun mediaId(lessonId: String, index: Int) = "$lessonId#$index"

/**
 * Plays lessons in the background. The media session provides the notification,
 * lock screen and Bluetooth controls. Positions and the sleep timer are handled
 * here, so they work with the app closed.
 */
@AndroidEntryPoint
class PlaybackService : MediaSessionService() {
    @Inject lateinit var dao: AudioDao

    @Inject lateinit var sleepTimer: SleepTimer

    private var session: MediaSession? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    /** Outlives the service, so the last position is still written while it stops. */
    private val writes = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        val speech = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
            .build()
        val player = ExoPlayer.Builder(this)
            // Pauses for calls and other audio, and when headphones are unplugged.
            .setAudioAttributes(speech, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .setSeekBackIncrementMs(SEEK_MILLIS)
            .setSeekForwardIncrementMs(SEEK_MILLIS)
            .build()
        player.addListener(
            object : Player.Listener {
                override fun onEvents(player: Player, events: Player.Events) {
                    if (events.containsAny(
                            Player.EVENT_IS_PLAYING_CHANGED,
                            Player.EVENT_MEDIA_ITEM_TRANSITION,
                            Player.EVENT_POSITION_DISCONTINUITY,
                            Player.EVENT_PLAYBACK_STATE_CHANGED,
                        )
                    ) {
                        savePosition(player)
                    }
                }
            },
        )
        val openApp = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        session = MediaSession.Builder(this, player)
            .setSessionActivity(openApp)
            .setCallback(OwnFilesOnly(File(filesDir, "audio")))
            .build()

        scope.launch {
            var seconds = 0
            while (isActive) {
                delay(1000)
                if (sleepTimer.takeExpired()) player.pause()
                if (++seconds % 5 == 0 && player.isPlaying) savePosition(player)
            }
        }
    }

    private fun savePosition(player: Player) {
        val id = player.currentMediaItem?.mediaId ?: return
        val lesson = id.substringBefore('#')
        val index = id.substringAfter('#').toIntOrNull() ?: return
        // A finished lesson starts from the beginning next time.
        val ended = player.playbackState == Player.STATE_ENDED
        val row = AudioPositionEntity(
            lessonId = lesson,
            itemIndex = if (ended) 0 else index,
            positionMs = if (ended) 0 else player.currentPosition.coerceAtLeast(0),
            updatedAt = System.currentTimeMillis(),
        )
        writes.launch { runCatching { dao.putPosition(row) } }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onDestroy() {
        scope.cancel()
        session?.run {
            savePosition(player)
            player.release()
            release()
        }
        session = null
        super.onDestroy()
    }

    /**
     * The service is visible to other apps (for system and Bluetooth controls), so it
     * accepts only files from this app's own audio folder.
     */
    private class OwnFilesOnly(private val root: File) : MediaSession.Callback {
        override fun onAddMediaItems(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            mediaItems: MutableList<MediaItem>,
        ): ListenableFuture<MutableList<MediaItem>> {
            val prefix = root.canonicalPath + File.separator
            val resolved = mediaItems.map { item ->
                // The address is dropped between processes; the request metadata keeps it.
                val uri: Uri? = item.requestMetadata.mediaUri ?: item.localConfiguration?.uri
                val path = uri?.takeIf { it.scheme == "file" }?.path
                if (path == null || !File(path).canonicalPath.startsWith(prefix)) {
                    return Futures.immediateFailedFuture(UnsupportedOperationException("Not a lesson file"))
                }
                item.buildUpon().setUri(uri).build()
            }
            return Futures.immediateFuture(resolved.toMutableList())
        }
    }
}
