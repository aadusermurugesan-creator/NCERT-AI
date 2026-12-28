package com.ncertpathshala.ai.feature.practice

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ncertpathshala.ai.domain.exam.Attempt
import com.ncertpathshala.ai.domain.exam.ClockReading
import com.ncertpathshala.ai.domain.exam.TestConfig
import com.ncertpathshala.ai.domain.exam.startAttempt
import com.ncertpathshala.ai.domain.model.ChapterItem
import com.ncertpathshala.ai.domain.model.McqQuestion
import com.ncertpathshala.ai.domain.pyq.PyqLink
import com.ncertpathshala.ai.domain.pyq.parsePyqCatalogue
import com.ncertpathshala.ai.domain.repository.ContentRepository
import com.ncertpathshala.ai.domain.repository.ExamRepository
import com.ncertpathshala.ai.domain.repository.ExamTime
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class TestHubUi(
    val bank: List<McqQuestion>,
    val chapters: List<ChapterItem>,
    /** A test that has not been submitted yet. */
    val running: Attempt?,
)

@HiltViewModel
class TestHubViewModel @Inject constructor(
    content: ContentRepository,
    private val exams: ExamRepository,
    private val time: ExamTime,
) : ViewModel() {
    /** Null while loading. */
    val state: StateFlow<TestHubUi?> = combine(
        content.observePracticeQuestions(),
        content.observeAllChapters(),
        exams.observeRunning(),
        ::TestHubUi,
    )
        .catch { emit(TestHubUi(emptyList(), emptyList(), null)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _started = MutableStateFlow<String?>(null)

    /** The ID of a test that is ready to open. */
    val started: StateFlow<String?> = _started.asStateFlow()

    private val _failed = MutableStateFlow(false)
    val failed: StateFlow<Boolean> = _failed.asStateFlow()

    private var starting = false

    fun start(config: TestConfig, questions: List<McqQuestion>) {
        if (starting || questions.isEmpty()) return
        starting = true
        change {
            val attempt = startAttempt(UUID.randomUUID().toString(), config, questions, time.now())
            exams.save(attempt)
            _started.value = attempt.id
        }
    }

    fun onOpened() {
        _started.value = null
        starting = false
    }

    fun discard(id: String) = change { exams.delete(id) }

    private fun change(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
                _failed.value = false
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _failed.value = true
                starting = false
            }
        }
    }
}

sealed interface ExamUi {
    data object Loading : ExamUi
    data object Missing : ExamUi
    data class Ready(val attempt: Attempt, val remainingSeconds: Long, val saveFailed: Boolean) : ExamUi
}

private const val TICK_MILLIS = 500L
private const val SAVE_EVERY_MILLIS = 10_000L

/**
 * Runs one attempt. Every change is stored at once, so the test continues where it was
 * after the process has ended. Time is always recomputed from the device clocks.
 */
@HiltViewModel
class ExamViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val exams: ExamRepository,
    private val time: ExamTime,
) : ViewModel() {
    private val id = savedState.get<String>("attemptId").orEmpty()
    private var attempt: Attempt? = null
    private var saveFailed = false
    private val saving = Mutex()

    private val _state = MutableStateFlow<ExamUi>(ExamUi.Loading)
    val state: StateFlow<ExamUi> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val loaded = try {
                exams.load(id)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                null
            }
            if (loaded == null) {
                _state.value = ExamUi.Missing
                return@launch
            }
            // Time may have run out while the app was closed.
            val now = time.now()
            val current = loaded.at(now)
            attempt = current
            publish(now)
            if (current != loaded) save()
            var sinceSave = 0L
            while (attempt?.submitted == false) {
                delay(TICK_MILLIS)
                val tick = time.now()
                val next = attempt?.at(tick) ?: break
                attempt = next
                publish(tick)
                sinceSave += TICK_MILLIS
                if (next.submitted || sinceSave >= SAVE_EVERY_MILLIS) {
                    sinceSave = 0
                    save()
                }
            }
        }
    }

    fun select(option: Int) = apply { select(option, it) }
    fun clearAnswer() = apply { clearAnswer(it) }
    fun toggleMark() = apply { toggleMark(it) }
    fun goTo(index: Int) = apply { goTo(index, it) }
    fun submit() = apply { submit(it) }

    /** Called when the app leaves the foreground. */
    fun persist() = apply { at(it) }

    private fun apply(change: Attempt.(ClockReading) -> Attempt) {
        val current = attempt ?: return
        if (current.submitted) return
        val now = time.now()
        attempt = current.change(now)
        publish(now)
        save()
    }

    private fun publish(now: ClockReading) {
        val current = attempt ?: return
        val seconds = if (current.submitted) 0 else (current.remainingMillis(now) + 999) / 1000
        _state.value = ExamUi.Ready(current, seconds, saveFailed)
    }

    /** Writes the newest state, one write at a time, even if the screen is closing. */
    private fun save() {
        viewModelScope.launch(Dispatchers.Main.immediate) {
            withContext(NonCancellable) {
                saving.withLock {
                    val latest = attempt ?: return@withLock
                    val failed = runCatching { exams.save(latest) }.isFailure
                    if (failed != saveFailed) {
                        saveFailed = failed
                        publish(time.now())
                    }
                }
            }
        }
    }
}

private const val CATALOGUE = "pyq/pyq_catalogue.csv"

@HiltViewModel
class PyqViewModel @Inject constructor(@ApplicationContext context: Context) : ViewModel() {
    private val _links = MutableStateFlow<List<PyqLink>?>(null)
    val links: StateFlow<List<PyqLink>?> = _links.asStateFlow()

    init {
        viewModelScope.launch {
            _links.value = withContext(Dispatchers.IO) {
                runCatching {
                    parsePyqCatalogue(context.assets.open(CATALOGUE).bufferedReader().use { it.readText() })
                }.getOrDefault(emptyList())
            }
        }
    }
}
