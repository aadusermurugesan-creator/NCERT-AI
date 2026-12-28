package com.ncertpathshala.ai.data.audio

import com.ncertpathshala.ai.domain.audio.LessonId
import com.ncertpathshala.ai.domain.audio.LessonScript
import java.io.File
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class PreparedLesson(val id: LessonId, val title: String, val files: List<File>)

/** The lesson has no content to read. */
class NoLessonContentException : Exception()

/**
 * Generates lesson audio once and keeps it for offline use.
 *
 * Files live in root/<lesson>/<script hash>/. A lesson is generated into a ".part"
 * folder and renamed only when complete, so a folder without that suffix is whole.
 * New content gives a new hash, so the old audio is replaced.
 */
class AudioLibrary(
    val root: File,
    private val synthesizer: SpeechSynthesizer,
    private val records: LessonRecords,
    private val scripts: LessonScripts,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) {
    /** One generation at a time: speech engines do not work well in parallel. */
    private val mutex = Mutex()

    /** Returns the cached audio, generating it first if needed. */
    suspend fun prepare(id: LessonId): PreparedLesson = mutex.withLock {
        val script = scripts.script(id) ?: throw NoLessonContentException()
        withContext(io) { generate(script) }
    }

    private suspend fun generate(script: LessonScript): PreparedLesson {
        val lessonDir = File(root, script.id.toString())
        val target = File(lessonDir, script.hash)
        val expected = script.segments.indices.map { File(target, "%04d.wav".format(it)) }
        if (expected.all { it.length() > 0 }) {
            records.put(LessonRecord(script.id, script.hash, DownloadStatus.READY))
            return PreparedLesson(script.id, script.title, expected)
        }

        records.put(LessonRecord(script.id, script.hash, DownloadStatus.GENERATING))
        val part = File(lessonDir, "${script.hash}.part")
        try {
            part.deleteRecursively()
            if (!part.mkdirs()) throw IOException("Cannot create the audio folder")
            script.segments.forEachIndexed { index, text ->
                val file = File(part, "%04d.wav".format(index))
                synthesizer.synthesize(script.id.language, text, file)
                if (file.length() == 0L) throw SpeechException(SpeechError.FAILED)
            }
            target.deleteRecursively()
            if (!part.renameTo(target)) throw IOException("Cannot store the audio")
        } catch (error: CancellationException) {
            part.deleteRecursively()
            throw error
        } catch (error: Exception) {
            part.deleteRecursively()
            records.put(LessonRecord(script.id, script.hash, DownloadStatus.FAILED))
            throw error
        }
        // Audio of older content is removed once the new audio is complete.
        lessonDir.listFiles().orEmpty().filter { it.name != script.hash }.forEach { it.deleteRecursively() }
        records.put(LessonRecord(script.id, script.hash, DownloadStatus.READY))
        return PreparedLesson(script.id, script.title, expected)
    }

    suspend fun delete(id: LessonId) = mutex.withLock {
        withContext(io) { File(root, id.toString()).deleteRecursively() }
        records.delete(id)
    }

    /**
     * Run when the audio screens open. Marks interrupted downloads as failed, and
     * regenerates lessons whose approved content has changed.
     */
    suspend fun refresh() {
        val outdated = mutex.withLock {
            records.all().mapNotNull { record ->
                val script = scripts.script(record.id)
                when {
                    script == null -> {
                        withContext(io) { File(root, record.id.toString()).deleteRecursively() }
                        records.delete(record.id)
                        null
                    }

                    // Nothing generates while the lock is held, so this was interrupted.
                    record.status == DownloadStatus.GENERATING -> {
                        withContext(io) { File(root, "${record.id}/${record.hash}.part").deleteRecursively() }
                        records.put(record.copy(status = DownloadStatus.FAILED))
                        null
                    }

                    record.status == DownloadStatus.READY && record.hash != script.hash -> record.id
                    else -> null
                }
            }
        }
        outdated.forEach { id ->
            try {
                prepare(id)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                // Already marked as failed; the student can try again.
            }
        }
    }
}
