package com.ncertpathshala.ai.feature.analytics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ncertpathshala.ai.core.database.AudioDao
import com.ncertpathshala.ai.core.database.PlaylistEntity
import com.ncertpathshala.ai.data.repository.dayOf
import com.ncertpathshala.ai.data.repository.lastSevenDays
import com.ncertpathshala.ai.domain.analytics.AnalyticsSummary
import com.ncertpathshala.ai.domain.analytics.Completion
import com.ncertpathshala.ai.domain.analytics.summarize
import com.ncertpathshala.ai.domain.audio.AudioCategory
import com.ncertpathshala.ai.domain.audio.LessonId
import com.ncertpathshala.ai.domain.exam.DEFAULT_SECONDS_PER_QUESTION
import com.ncertpathshala.ai.domain.exam.MarkingScheme
import com.ncertpathshala.ai.domain.exam.TestConfig
import com.ncertpathshala.ai.domain.exam.TestKind
import com.ncertpathshala.ai.domain.exam.chapterQuestions
import com.ncertpathshala.ai.domain.exam.startAttempt
import com.ncertpathshala.ai.domain.model.ChapterItem
import com.ncertpathshala.ai.domain.repository.ActivityRepository
import com.ncertpathshala.ai.domain.repository.ContentRepository
import com.ncertpathshala.ai.domain.repository.ExamRepository
import com.ncertpathshala.ai.domain.repository.ExamTime
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface AnalyticsUi {
    data object Loading : AnalyticsUi
    data object Failed : AnalyticsUi
    data class Ready(
        val summary: AnalyticsSummary,
        val completions: List<Completion>,
        val chapters: List<ChapterItem>,
    ) : AnalyticsUi
}

/** The result of pressing a recommendation. */
data class AnalyticsAction(
    val startedTest: String? = null,
    val playlistCreated: Boolean = false,
    val noQuestions: Boolean = false,
    val failed: Boolean = false,
)

@HiltViewModel
class AnalyticsViewModel @Inject constructor(
    activity: ActivityRepository,
    private val content: ContentRepository,
    private val exams: ExamRepository,
    private val time: ExamTime,
    private val audio: AudioDao,
) : ViewModel() {
    val state: StateFlow<AnalyticsUi> = combine(
        activity.observeResults(),
        activity.observeStudyTime(),
        activity.observeCompletions(),
        content.observeAllChapters(),
    ) { results, studyTime, completions, chapters ->
        val days = lastSevenDays(System.currentTimeMillis())
        val summary = summarize(results, studyTime, completions, days, ::dayOf)
        AnalyticsUi.Ready(summary, completions, chapters) as AnalyticsUi
    }
        .catch { emit(AnalyticsUi.Failed) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AnalyticsUi.Loading)

    private val _action = MutableStateFlow(AnalyticsAction())
    val action: StateFlow<AnalyticsAction> = _action.asStateFlow()

    /** Starts a chapter test, or opens the one already running. */
    fun practise(chapterId: String) = perform {
        val running = exams.observeRunning().first()
        if (running != null) {
            _action.value = AnalyticsAction(startedTest = running.id)
            return@perform
        }
        val questions = chapterQuestions(content.observePracticeQuestions().first(), chapterId)
        if (questions.isEmpty()) {
            _action.value = AnalyticsAction(noQuestions = true)
            return@perform
        }
        val title = content.observeAllChapters().first().firstOrNull { it.id == chapterId }?.title
        val config = TestConfig(
            kind = TestKind.CHAPTER,
            durationSeconds = questions.size * DEFAULT_SECONDS_PER_QUESTION,
            marking = MarkingScheme(),
            label = title,
        )
        val attempt = startAttempt(UUID.randomUUID().toString(), config, questions, time.now())
        exams.save(attempt)
        _action.value = AnalyticsAction(startedTest = attempt.id)
    }

    fun onTestOpened() {
        _action.value = AnalyticsAction()
    }

    /** A playlist of revision audio for the recommended chapters. */
    fun createPlaylist(name: String, chapterIds: List<String>, language: String) = perform {
        val playlist = audio.addPlaylist(PlaylistEntity(name = name))
        chapterIds.forEach {
            audio.addToPlaylist(playlist, LessonId(it, AudioCategory.REVISION, language).toString())
        }
        _action.value = AnalyticsAction(playlistCreated = true)
    }

    private fun perform(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _action.value = AnalyticsAction(failed = true)
            }
        }
    }
}
