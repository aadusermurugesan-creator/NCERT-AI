package com.ncertpathshala.ai.data.audio

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.ncertpathshala.ai.domain.audio.QuizSpeaker
import com.ncertpathshala.ai.domain.audio.splitForSpeech
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull

private const val UTTERANCE_TIMEOUT_MILLIS = 120_000L

/**
 * The device's speech engine. Needs no key and works offline once the voice for a
 * language is installed. Speed is set by the player, so audio is made at 1x.
 */
@Singleton
class TtsEngine @Inject constructor(@ApplicationContext private val context: Context) : SpeechSynthesizer {
    private val mutex = Mutex()
    private var engine: TextToSpeech? = null
    private val waiting = ConcurrentHashMap<String, (Boolean) -> kotlin.Unit>()

    private val listener = object : UtteranceProgressListener() {
        override fun onStart(utteranceId: String) = kotlin.Unit

        override fun onDone(utteranceId: String) = finish(utteranceId, true)

        @Deprecated("Deprecated in Java")
        override fun onError(utteranceId: String) = finish(utteranceId, false)

        override fun onError(utteranceId: String, errorCode: Int) = finish(utteranceId, false)

        override fun onStop(utteranceId: String, interrupted: Boolean) = finish(utteranceId, false)

        private fun finish(id: String, success: Boolean) {
            waiting.remove(id)?.invoke(success)
        }
    }

    private suspend fun engine(): TextToSpeech {
        engine?.let { return it }
        val ready = CompletableDeferred<Int>()
        val created = TextToSpeech(context) { ready.complete(it) }
        if (withTimeoutOrNull(20_000) { ready.await() } != TextToSpeech.SUCCESS) {
            created.shutdown()
            throw SpeechException(SpeechError.ENGINE_UNAVAILABLE)
        }
        created.setOnUtteranceProgressListener(listener)
        engine = created
        return created
    }

    /** Selects the voice, preferring Indian English and Tamil. */
    private fun TextToSpeech.useLanguage(language: String) {
        val locales = if (language == "ta") {
            listOf(Locale("ta", "IN"), Locale("ta"))
        } else {
            listOf(Locale("en", "IN"), Locale.UK, Locale.US)
        }
        val locale = locales.firstOrNull { isLanguageAvailable(it) >= TextToSpeech.LANG_AVAILABLE }
        if (locale == null || setLanguage(locale) < TextToSpeech.LANG_AVAILABLE) {
            throw SpeechException(SpeechError.VOICE_MISSING)
        }
    }

    private suspend fun awaitUtterance(start: (String) -> Int) {
        val id = UUID.randomUUID().toString()
        // Not withTimeout: its exception is a cancellation, which callers do not report.
        withTimeoutOrNull(UTTERANCE_TIMEOUT_MILLIS) {
            suspendCancellableCoroutine<kotlin.Unit> { continuation ->
                waiting[id] = { success ->
                    if (success) {
                        continuation.resume(kotlin.Unit)
                    } else {
                        continuation.resumeWithException(SpeechException(SpeechError.FAILED))
                    }
                }
                continuation.invokeOnCancellation {
                    waiting.remove(id)
                    engine?.stop()
                }
                if (start(id) != TextToSpeech.SUCCESS) {
                    waiting.remove(id)?.invoke(false)
                }
            }
        } ?: throw SpeechException(SpeechError.FAILED)
    }

    override suspend fun synthesize(language: String, text: String, file: File) = mutex.withLock {
        val tts = engine()
        tts.useLanguage(language)
        awaitUtterance { id -> tts.synthesizeToFile(text, Bundle(), file, id) }
    }

    /** Speaks aloud, for the audio quiz. */
    fun speaker(language: String, rate: Float = 1f) = QuizSpeaker { text ->
        mutex.withLock {
            val tts = engine()
            tts.useLanguage(language)
            tts.setSpeechRate(rate)
            try {
                splitForSpeech(text, TextToSpeech.getMaxSpeechInputLength()).forEach { piece ->
                    awaitUtterance { id -> tts.speak(piece, TextToSpeech.QUEUE_FLUSH, Bundle(), id) }
                }
            } finally {
                // The engine is shared, and lesson audio is generated at normal speed.
                tts.setSpeechRate(1f)
            }
        }
    }
}
