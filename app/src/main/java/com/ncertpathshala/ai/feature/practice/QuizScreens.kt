package com.ncertpathshala.ai.feature.practice

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.ncertpathshala.ai.R
import com.ncertpathshala.ai.core.common.EmptyState
import com.ncertpathshala.ai.core.common.PrimaryButton
import com.ncertpathshala.ai.core.common.RadioRow
import com.ncertpathshala.ai.core.common.SampleNotice
import com.ncertpathshala.ai.core.common.ScreenColumn
import com.ncertpathshala.ai.core.common.SecondaryButton
import com.ncertpathshala.ai.domain.model.McqQuestion
import com.ncertpathshala.ai.domain.model.Score
import com.ncertpathshala.ai.domain.usecase.scoreOf
import com.ncertpathshala.ai.feature.learning.localized
import java.util.UUID

/** A finished quiz. [id] is the same if it is reported twice. */
data class QuizRun(val id: String, val score: Score, val questions: List<McqQuestion>, val answers: List<Int>)

/** MCQ practice: each answer is checked before moving on. */
@Composable
fun McqPracticeScreen(
    questions: List<McqQuestion>,
    onFinished: (QuizRun) -> Unit,
    onBack: () -> Unit,
    title: String? = null,
) {
    if (questions.isEmpty()) return NoQuestions(R.string.quiz_title, "screen_quiz", onBack)
    val runId = rememberSaveable { UUID.randomUUID().toString() }
    var index by rememberSaveable { mutableIntStateOf(0) }
    var checked by rememberSaveable { mutableStateOf(false) }
    var answers by rememberSaveable { mutableStateOf(IntArray(questions.size) { -1 }) }
    val question = questions[index]
    val isLast = index == questions.lastIndex

    ScreenColumn(title ?: stringResource(R.string.quiz_title), "screen_quiz", onBack = onBack) {
        if (question.isSample) SampleNotice()
        Text(stringResource(R.string.quiz_progress, index + 1, questions.size))
        QuestionOptions(question, selected = answers[index], enabled = !checked) { option ->
            answers = answers.copyOf().also { it[index] = option }
        }
        if (checked) {
            Text(
                text = if (answers[index] == question.correctIndex) {
                    stringResource(R.string.quiz_correct)
                } else {
                    stringResource(R.string.quiz_incorrect, question.options[question.correctIndex].localized())
                },
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.testTag("quiz_feedback"),
            )
            question.explanation?.let { Text(it.localized()) }
            PrimaryButton(
                text = stringResource(if (isLast) R.string.quiz_finish else R.string.action_next),
                onClick = {
                    if (isLast) {
                        onFinished(QuizRun(runId, scoreOf(questions, answers), questions, answers.toList()))
                    } else {
                        index++
                        checked = false
                    }
                },
                modifier = Modifier.testTag("quiz_next"),
            )
        } else if (answers[index] >= 0) {
            // Offered only after a choice, so there is never a button that does nothing.
            PrimaryButton(
                text = stringResource(R.string.quiz_check),
                onClick = { checked = true },
                modifier = Modifier.testTag("quiz_check"),
            )
        }
    }
}

@Composable
fun ExamResultScreen(score: Score, onDone: () -> Unit) {
    ScreenColumn(stringResource(R.string.result_title), "screen_result", onBack = onDone) {
        SampleNotice()
        Text(stringResource(R.string.result_correct, score.correct))
        Text(stringResource(R.string.result_incorrect, score.incorrect))
        Text(stringResource(R.string.result_unanswered, score.unanswered))
        Text(stringResource(R.string.result_note))
        PrimaryButton(
            text = stringResource(R.string.result_done),
            onClick = onDone,
            modifier = Modifier.testTag("result_done"),
        )
    }
}

@Composable
private fun NoQuestions(titleRes: Int, screenTag: String, onBack: () -> Unit) {
    ScreenColumn(stringResource(titleRes), screenTag, onBack = onBack) {
        EmptyState(message = stringResource(R.string.section_empty))
    }
}

@Composable
private fun QuestionOptions(
    question: McqQuestion,
    selected: Int,
    enabled: Boolean,
    onSelect: (Int) -> Unit,
) {
    Text(question.text.localized(), style = MaterialTheme.typography.titleLarge)
    Column(modifier = Modifier.selectableGroup()) {
        question.options.forEachIndexed { index, option ->
            RadioRow(
                text = option.localized(),
                selected = index == selected,
                enabled = enabled,
                onClick = { onSelect(index) },
                modifier = Modifier.testTag("option_$index"),
            )
        }
    }
}
