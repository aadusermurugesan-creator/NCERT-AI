package com.ncertpathshala.ai.data.audio

import com.ncertpathshala.ai.domain.audio.LessonId
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Why audio could not be made. */
enum class AudioProblem { VOICE_MISSING, ENGINE_UNAVAILABLE, NO_CONTENT, FAILED }

fun audioProblem(error: Exception): AudioProblem = when {
    error is NoLessonContentException -> AudioProblem.NO_CONTENT
    error is SpeechException && error.error == SpeechError.VOICE_MISSING -> AudioProblem.VOICE_MISSING
    error is SpeechException && error.error == SpeechError.ENGINE_UNAVAILABLE -> AudioProblem.ENGINE_UNAVAILABLE
    else -> AudioProblem.FAILED
}

/** Downloads that keep running when the student leaves the screen. */
@Singleton
class AudioJobs @Inject constructor(private val library: AudioLibrary) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _busy = MutableStateFlow(emptySet<LessonId>())
    val busy: StateFlow<Set<LessonId>> = _busy.asStateFlow()
    private val _problem = MutableStateFlow<AudioProblem?>(null)
    val problem: StateFlow<AudioProblem?> = _problem.asStateFlow()

    fun download(id: LessonId) {
        if (id in _busy.value) return
        _busy.update { it + id }
        _problem.value = null
        scope.launch {
            try {
                library.prepare(id)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _problem.value = audioProblem(error)
            } finally {
                _busy.update { it - id }
            }
        }
    }

    fun refresh() {
        scope.launch {
            try {
                library.refresh()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _problem.value = audioProblem(error)
            }
        }
    }
}
