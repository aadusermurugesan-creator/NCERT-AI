package com.ncertpathshala.ai.feature.reader

import android.net.Uri
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ncertpathshala.ai.R
import com.ncertpathshala.ai.data.audio.SpeechError
import com.ncertpathshala.ai.data.audio.SpeechException
import com.ncertpathshala.ai.data.audio.TtsEngine
import com.ncertpathshala.ai.data.reader.PdfTextSource
import com.ncertpathshala.ai.domain.reader.speechChunks
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PdfReaderState(
    val pages: List<String> = emptyList(),
    val page: Int = 0,
    val speed: Float = 1f,
    val loading: Boolean = false,
    val playing: Boolean = false,
    @StringRes val problem: Int? = null,
)

@HiltViewModel
class PdfReaderViewModel @Inject constructor(
    private val source: PdfTextSource,
    private val engine: TtsEngine,
) : ViewModel() {
    private val _state = MutableStateFlow(PdfReaderState())
    val state: StateFlow<PdfReaderState> = _state.asStateFlow()

    private var loadJob: Job? = null
    private var readJob: Job? = null

    /** The sentence to continue from after a pause. */
    private var chunk = 0

    fun open(uri: Uri) {
        pause()
        loadJob?.cancel()
        chunk = 0
        _state.update { PdfReaderState(speed = it.speed, loading = true) }
        loadJob = viewModelScope.launch {
            try {
                val pages = source.pages(uri)
                val problem = R.string.pdf_no_text.takeIf { pages.all { it.isBlank() } }
                _state.update { it.copy(pages = pages, loading = false, problem = problem) }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                // Damaged and password-protected files both end here.
                _state.update { it.copy(loading = false, problem = R.string.pdf_open_failed) }
            } catch (error: OutOfMemoryError) {
                _state.update { it.copy(loading = false, problem = R.string.pdf_too_large) }
            }
        }
    }

    fun play() {
        if (_state.value.pages.isEmpty() || readJob?.isActive == true) return
        _state.update { it.copy(playing = true, problem = null) }
        readJob = viewModelScope.launch {
            try {
                while (true) {
                    val current = _state.value
                    val chunks = speechChunks(current.pages[current.page])
                    while (chunk < chunks.size) {
                        val next = chunks[chunk]
                        engine.speaker(next.language, _state.value.speed).speak(next.text)
                        chunk++
                    }
                    if (current.page == current.pages.lastIndex) break
                    chunk = 0
                    _state.update { it.copy(page = it.page + 1) }
                }
                // Finished: the next play starts this page again.
                chunk = 0
                _state.update { it.copy(playing = false) }
            } catch (error: SpeechException) {
                val problem = if (error.error == SpeechError.VOICE_MISSING) {
                    R.string.pdf_voice_missing
                } else {
                    R.string.pdf_speech_failed
                }
                _state.update { it.copy(playing = false, problem = problem) }
            }
        }
    }

    fun pause() {
        readJob?.cancel()
        readJob = null
        _state.update { it.copy(playing = false) }
    }

    fun goToPage(page: Int) {
        val pages = _state.value.pages
        if (page !in pages.indices) return
        val resume = _state.value.playing
        pause()
        chunk = 0
        _state.update { it.copy(page = page) }
        if (resume) play()
    }

    /** Takes effect from the next sentence. */
    fun setSpeed(speed: Float) = _state.update { it.copy(speed = speed) }
}
