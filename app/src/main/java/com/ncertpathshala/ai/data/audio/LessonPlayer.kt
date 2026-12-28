package com.ncertpathshala.ai.data.audio

import androidx.media3.common.C
import com.ncertpathshala.ai.core.database.AudioDao
import com.ncertpathshala.ai.domain.audio.LessonId
import javax.inject.Inject

/** A place inside a lesson. */
data class ListeningPosition(val itemIndex: Int, val positionMs: Long)

/** Prepares lessons and hands them to the player as one queue. */
class LessonPlayer @Inject constructor(
    private val library: AudioLibrary,
    val connection: PlayerConnection,
    private val dao: AudioDao,
) {
    /**
     * Starts at [start], or where the first lesson was left. Lessons without content
     * are skipped; throws if none has any, or if audio cannot be made.
     */
    suspend fun play(ids: List<LessonId>, speed: Float, start: ListeningPosition? = null) {
        val prepared = ids.mapNotNull { id ->
            try {
                library.prepare(id)
            } catch (_: NoLessonContentException) {
                null
            }
        }
        val first = prepared.firstOrNull() ?: throw NoLessonContentException()
        val saved = start ?: dao.position(first.id.toString())?.let { ListeningPosition(it.itemIndex, it.positionMs) }
        // Regenerated audio can be shorter than the audio the position was saved in.
        val valid = saved?.takeIf { it.itemIndex in first.files.indices }

        val controller = connection.controller()
        controller.setMediaItems(
            prepared.flatMap(::mediaItems),
            valid?.itemIndex ?: 0,
            valid?.positionMs ?: C.TIME_UNSET,
        )
        controller.setPlaybackSpeed(speed)
        controller.prepare()
        controller.play()
    }
}
