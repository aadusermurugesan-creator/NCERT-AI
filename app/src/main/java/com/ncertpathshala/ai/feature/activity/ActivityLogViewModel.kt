package com.ncertpathshala.ai.feature.activity

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ncertpathshala.ai.domain.analytics.testRecord
import com.ncertpathshala.ai.domain.exam.MarkingScheme
import com.ncertpathshala.ai.domain.exam.TestKind
import com.ncertpathshala.ai.domain.exam.label
import com.ncertpathshala.ai.domain.exam.resultOf
import com.ncertpathshala.ai.domain.model.McqQuestion
import com.ncertpathshala.ai.domain.repository.ActivityRepository
import com.ncertpathshala.ai.domain.repository.ContentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Records quizzes and study time. Scoped to the activity, so leaving a screen loses nothing. */
@HiltViewModel
class ActivityLogViewModel @Inject constructor(
    private val activity: ActivityRepository,
    private val content: ContentRepository,
) : ViewModel() {
    /** [id] identifies one run of a quiz, so recording it twice keeps one result. */
    fun recordQuiz(id: String, kind: TestKind, questions: List<McqQuestion>, answers: List<Int>) = attempt {
        val subjects = questions.map { it.chapterId }.distinct().associateWith { chapterId ->
            content.observeChapter(chapterId).first()?.subject
        }
        val known = questions.map { it.copy(subject = it.subject ?: subjects[it.chapterId]) }
        activity.recordResult(
            testRecord(
                id, kind, label(""), "", System.currentTimeMillis(),
                resultOf(known, answers, MarkingScheme()), known, answers,
            ),
        )
    }

    fun addStudyTime(seconds: Int) = attempt { activity.addStudyTime(seconds) }

    private fun attempt(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                // A figure that cannot be stored is left out rather than guessed later.
            }
        }
    }
}
