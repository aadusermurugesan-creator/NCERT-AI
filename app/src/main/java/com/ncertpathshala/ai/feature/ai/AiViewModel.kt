package com.ncertpathshala.ai.feature.ai

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ncertpathshala.ai.domain.model.AiError
import com.ncertpathshala.ai.domain.model.AiResult
import com.ncertpathshala.ai.domain.model.AnswerStyle
import com.ncertpathshala.ai.domain.model.ChapterItem
import com.ncertpathshala.ai.domain.model.ChatTurn
import com.ncertpathshala.ai.domain.model.DoubtAnswer
import com.ncertpathshala.ai.domain.model.DoubtRequest
import com.ncertpathshala.ai.domain.model.McqQuestion
import com.ncertpathshala.ai.domain.repository.AiRepository
import com.ncertpathshala.ai.domain.repository.ContentRepository
import com.ncertpathshala.ai.domain.usecase.MAX_QUESTION_LENGTH
import com.ncertpathshala.ai.domain.usecase.historyFor
import com.ncertpathshala.ai.domain.usecase.languageOfQuestion
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class Exchange(val question: String, val answer: DoubtAnswer)

data class AssistantState(
    val exchanges: List<Exchange> = emptyList(),
    val draft: String = "",
    val style: AnswerStyle = AnswerStyle.SIMPLE,
    val sending: Boolean = false,
    val emptyQuestion: Boolean = false,
    val error: AiError? = null,
)

private fun chaptersOf(content: ContentRepository) =
    content.observeAllChapters().catch { emit(emptyList()) }

/** The doubt assistant. Follow-up questions carry the recent exchanges with them. */
@HiltViewModel
class AiViewModel @Inject constructor(
    content: ContentRepository,
    private val ai: AiRepository,
    private val savedState: SavedStateHandle,
) : ViewModel() {
    val chapters: StateFlow<List<ChapterItem>> =
        chaptersOf(content).stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val chapterId: StateFlow<String> = savedState.getStateFlow(CHAPTER, "")

    private val _state = MutableStateFlow(AssistantState())
    val state: StateFlow<AssistantState> = _state.asStateFlow()

    private var request: Job? = null

    /** A conversation is about one chapter, so changing chapter starts a new one. */
    fun selectChapter(id: String) {
        if (id == chapterId.value) return
        request?.cancel()
        savedState[CHAPTER] = id
        _state.update { AssistantState(draft = it.draft, style = it.style) }
    }

    fun setDraft(text: String) = _state.update {
        it.copy(draft = text.take(MAX_QUESTION_LENGTH), emptyQuestion = false, error = null)
    }

    fun setStyle(style: AnswerStyle) = _state.update { it.copy(style = style) }

    fun send() {
        val current = _state.value
        val chapter = chapterId.value
        if (current.sending || chapter.isEmpty()) return
        val question = current.draft.trim()
        if (question.isEmpty()) {
            _state.update { it.copy(emptyQuestion = true) }
            return
        }
        val history = historyFor(
            current.exchanges.filter { it.answer.supported }.flatMap {
                listOf(ChatTurn(true, it.question), ChatTurn(false, it.answer.answer))
            },
        )
        _state.update { it.copy(sending = true, error = null) }
        request = viewModelScope.launch {
            val doubt = DoubtRequest(chapter, languageOfQuestion(question), current.style, question, history)
            val result = ai.askDoubt(doubt)
            _state.update {
                when (result) {
                    is AiResult.Success -> it.copy(
                        sending = false,
                        draft = "",
                        exchanges = it.exchanges + Exchange(question, result.value),
                    )
                    // The draft is kept, so sending again is one tap.
                    is AiResult.Failure -> it.copy(sending = false, error = result.error)
                }
            }
        }
    }

    private companion object {
        const val CHAPTER = "ai_chapter"
    }
}

data class AiPracticeState(
    val chapterId: String? = null,
    val loading: Boolean = false,
    val questions: List<McqQuestion>? = null,
    val error: AiError? = null,
)

/** Reviewed AI practice questions of one chapter. */
@HiltViewModel
class AiPracticeViewModel @Inject constructor(
    content: ContentRepository,
    private val ai: AiRepository,
) : ViewModel() {
    val chapters: StateFlow<List<ChapterItem>> =
        chaptersOf(content).stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _state = MutableStateFlow(AiPracticeState())
    val state: StateFlow<AiPracticeState> = _state.asStateFlow()

    private var request: Job? = null

    fun load(chapterId: String) {
        request?.cancel()
        _state.value = AiPracticeState(chapterId, loading = true)
        request = viewModelScope.launch {
            _state.value = when (val result = ai.publishedQuestions(chapterId)) {
                is AiResult.Success -> AiPracticeState(chapterId, questions = result.value)
                is AiResult.Failure -> AiPracticeState(chapterId, error = result.error)
            }
        }
    }
}
