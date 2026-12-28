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

/** MCQ practice: each answer is checked before moving on. */
@Composable
fun McqPracticeScreen(
    questions: List<McqQuestion>,
    onFinished: (Score) -> Unit,
    onBack: () -> Unit,
    title: String? = null,
) {
    if (questions.isEmpty()) return NoQuestions(R.string.quiz_title, "screen_quiz", onBack)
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
                        onFinished(scoreOf(questions, answers))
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

/** Sample examination: move freely between questions, then submit. */
@Composable
fun MockTestScreen(questions: List<McqQuestion>, onSubmitted: (Score) -> Unit, onBack: () -> Unit) {
    if (questions.isEmpty()) return NoQuestions(R.string.mock_test_title, "screen_mock_test", onBack)
    var index by rememberSaveable { mutableIntStateOf(0) }
    var answers by rememberSaveable { mutableStateOf(IntArray(questions.size) { -1 }) }

    ScreenColumn(stringResource(R.string.mock_test_title), "screen_mock_test", onBack = onBack) {
        if (questions[index].isSample) SampleNotice()
        Text(stringResource(R.string.quiz_progress, index + 1, questions.size))
        QuestionOptions(questions[index], selected = answers[index], enabled = true) { option ->
            answers = answers.copyOf().also { it[index] = option }
        }
        if (index > 0) {
            SecondaryButton(
                text = stringResource(R.string.action_previous),
                onClick = { index-- },
                modifier = Modifier.testTag("mock_previous"),
            )
        }
        if (index < questions.lastIndex) {
            SecondaryButton(
                text = stringResource(R.string.action_next),
                onClick = { index++ },
                modifier = Modifier.testTag("mock_next"),
            )
        }
        Text(stringResource(R.string.mock_unanswered, answers.count { it < 0 }))
        PrimaryButton(
            text = stringResource(R.string.mock_submit),
            onClick = { onSubmitted(scoreOf(questions, answers)) },
            modifier = Modifier.testTag("mock_submit"),
        )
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
