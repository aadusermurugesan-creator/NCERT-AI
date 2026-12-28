package com.ncertpathshala.ai.data.audio

import com.ncertpathshala.ai.domain.audio.LessonId
import com.ncertpathshala.ai.domain.audio.LessonScript
import java.io.File

/* What the audio library needs from the outside, so that it can be tested on the JVM. */

enum class SpeechError { VOICE_MISSING, ENGINE_UNAVAILABLE, FAILED }

class SpeechException(val error: SpeechError) : Exception(error.name)

interface SpeechSynthesizer {
    /** Writes [text] as audio to [file]. Throws [SpeechException]. */
    suspend fun synthesize(language: String, text: String, file: File)
}

fun interface LessonScripts {
    /** Null if the chapter or this kind of content no longer exists. */
    suspend fun script(id: LessonId): LessonScript?
}

enum class DownloadStatus { GENERATING, READY, FAILED }

data class LessonRecord(val id: LessonId, val hash: String, val status: DownloadStatus)

interface LessonRecords {
    suspend fun put(record: LessonRecord)

    suspend fun all(): List<LessonRecord>

    suspend fun delete(id: LessonId)
}
