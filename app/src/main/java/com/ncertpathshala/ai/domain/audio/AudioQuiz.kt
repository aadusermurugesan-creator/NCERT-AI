package com.ncertpathshala.ai.domain.audio

import com.ncertpathshala.ai.domain.model.McqQuestion
import com.ncertpathshala.ai.domain.model.Score
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Speaks one text and returns when it has finished. Cancelling stops the speech. */
fun interface QuizSpeaker {
    suspend fun speak(text: String)
}

sealed interface QuizState {
    data object Idle : QuizState

    /** [secondsLeft] is null while the question is still being read. */
    data class Asking(val index: Int, val total: Int, val question: McqQuestion, val secondsLeft: Int?) : QuizState

    data class Revealed(val index: Int, val total: Int, val question: McqQuestion, val selected: Int?) : QuizState

    data class Finished(val score: Score) : QuizState
}

/**
 * Question, four options, thinking pause, answer, explanation, next question.
 * An answer can be chosen as soon as the question appears.
 */
class AudioQuiz(
    private val questions: List<McqQuestion>,
    private val language: String,
    private val speaker: QuizSpeaker,
    private val thinkSeconds: Int = 8,
) {
    private val _state = MutableStateFlow<QuizState>(QuizState.Idle)
    val state: StateFlow<QuizState> = _state.asStateFlow()

    private var choice: CompletableDeferred<Int?>? = null

    /** The chosen option of each question so far, or -1. */
    val answers: MutableList<Int> = MutableList(questions.size) { -1 }

    fun select(option: Int) {
        if (option in 0..3) choice?.complete(option)
    }

    suspend fun run() {
        var correct = 0
        var incorrect = 0
        questions.forEachIndexed { index, question ->
            val selected = ask(index, question)
            answers[index] = selected ?: -1
            when (selected) {
                null -> Unit
                question.correctIndex -> correct++
                else -> incorrect++
            }
            _state.value = QuizState.Revealed(index, questions.size, question, selected)
            speaker.speak(verdict(question, selected))
            delay(PAUSE_AFTER_ANSWER_MILLIS)
        }
        _state.value = QuizState.Finished(Score(correct, incorrect, questions.size - correct - incorrect))
    }

    /** Null if the pause ran out without an answer. */
    private suspend fun ask(index: Int, question: McqQuestion): Int? = coroutineScope {
        val answer = CompletableDeferred<Int?>()
        choice = answer
        _state.value = QuizState.Asking(index, questions.size, question, secondsLeft = null)
        val reading = launch {
            speaker.speak(questionText(question))
            for (left in thinkSeconds downTo 1) {
                _state.value = QuizState.Asking(index, questions.size, question, left)
                delay(1000)
            }
            answer.complete(null)
        }
        val selected = answer.await()
        reading.cancel()
        choice = null
        selected
    }

    private fun spoken(text: String) = FormulaSpeech.spoken(text, language)

    fun questionText(question: McqQuestion): String {
        val phrases = SpokenPhrases.of(language)
        val options = question.options.mapIndexed { i, option ->
            "${phrases.option} ${i + 1}. ${spoken(option.forLanguage(language))}."
        }
        return "${phrases.question}. ${spoken(question.text.forLanguage(language))} ${options.joinToString(" ")}"
    }

    private fun verdict(question: McqQuestion, selected: Int?): String {
        val phrases = SpokenPhrases.of(language)
        val opening = when (selected) {
            null -> phrases.timeUp
            question.correctIndex -> phrases.correct
            else -> phrases.incorrect
        }
        val right = question.options[question.correctIndex].forLanguage(language)
        val explanation = question.explanation?.forLanguage(language).orEmpty()
        return "$opening ${phrases.correctAnswerIs} ${question.correctIndex + 1}. ${spoken(right)}. ${spoken(explanation)}"
    }

    private companion object {
        const val PAUSE_AFTER_ANSWER_MILLIS = 2000L
    }
}
