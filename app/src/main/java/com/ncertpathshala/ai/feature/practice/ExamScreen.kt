package com.ncertpathshala.ai.feature.practice

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.ncertpathshala.ai.R
import com.ncertpathshala.ai.core.common.ChipGroup
import com.ncertpathshala.ai.core.common.EmptyState
import com.ncertpathshala.ai.core.common.LoadingState
import com.ncertpathshala.ai.core.common.PrimaryButton
import com.ncertpathshala.ai.core.common.RadioRow
import com.ncertpathshala.ai.core.common.SampleNotice
import com.ncertpathshala.ai.core.common.ScreenColumn
import com.ncertpathshala.ai.core.common.SecondaryButton
import com.ncertpathshala.ai.core.common.SectionCard
import com.ncertpathshala.ai.domain.exam.Attempt
import com.ncertpathshala.ai.feature.learning.localized
import java.util.Locale

/** One timed test, and its review once submitted. */
@Composable
fun ExamScreen(
    state: ExamUi,
    onSelect: (Int) -> Unit,
    onClear: () -> Unit,
    onToggleMark: () -> Unit,
    onGoTo: (Int) -> Unit,
    onSubmit: () -> Unit,
    onPersist: () -> Unit,
    onBack: () -> Unit,
) {
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { onPersist() }
    when (state) {
        ExamUi.Loading -> ScreenColumn(stringResource(R.string.mock_title), "screen_exam_loading", onBack = onBack) {
            LoadingState()
        }

        ExamUi.Missing -> ScreenColumn(stringResource(R.string.mock_title), "screen_exam_missing", onBack = onBack) {
            EmptyState(stringResource(R.string.error_page))
        }

        is ExamUi.Ready -> if (state.attempt.submitted) {
            Review(state.attempt, onBack)
        } else {
            Running(state, onSelect, onClear, onToggleMark, onGoTo, onSubmit, onBack)
        }
    }
}

@Composable
private fun Running(
    state: ExamUi.Ready,
    onSelect: (Int) -> Unit,
    onClear: () -> Unit,
    onToggleMark: () -> Unit,
    onGoTo: (Int) -> Unit,
    onSubmit: () -> Unit,
    onBack: () -> Unit,
) {
    val attempt = state.attempt
    val index = attempt.index
    val question = attempt.questions[index]
    val selected = attempt.answers[index]
    var confirming by rememberSaveable { mutableStateOf(false) }

    ScreenColumn(testTitle(attempt.config), "screen_mock_test", onBack = onBack) {
        Text(
            stringResource(R.string.exam_time_left, clockText(state.remainingSeconds)),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.testTag("exam_timer"),
        )
        if (state.saveFailed) Text(stringResource(R.string.error_save), color = MaterialTheme.colorScheme.error)
        if (question.isSample) SampleNotice()
        Text(stringResource(R.string.quiz_progress, index + 1, attempt.questions.size))
        Text(question.text.localized(), style = MaterialTheme.typography.titleLarge)
        Column(modifier = Modifier.selectableGroup()) {
            question.options.forEachIndexed { option, text ->
                RadioRow(
                    text = text.localized(),
                    selected = option == selected,
                    onClick = { onSelect(option) },
                    modifier = Modifier.testTag("option_$option"),
                )
            }
        }
        if (selected >= 0) {
            SecondaryButton(stringResource(R.string.exam_clear), onClear, Modifier.testTag("exam_clear"))
        }
        SecondaryButton(
            text = stringResource(if (index in attempt.marked) R.string.exam_unmark else R.string.exam_mark),
            onClick = onToggleMark,
            modifier = Modifier.testTag("exam_mark"),
        )
        if (index > 0) {
            SecondaryButton(
                stringResource(R.string.action_previous),
                { onGoTo(index - 1) },
                Modifier.testTag("mock_previous"),
            )
        }
        if (index < attempt.questions.lastIndex) {
            SecondaryButton(
                stringResource(R.string.action_next),
                { onGoTo(index + 1) },
                Modifier.testTag("mock_next"),
            )
        }
        SectionCard(stringResource(R.string.exam_palette)) {
            Text(stringResource(R.string.exam_palette_key))
            ChipGroup(
                options = attempt.questions.indices.toList(),
                selected = index,
                label = { number ->
                    val answered = if (attempt.answers[number] >= 0) " ✓" else ""
                    val marked = if (number in attempt.marked) " ★" else ""
                    "${number + 1}$answered$marked"
                },
                tag = { "exam_q_$it" },
                onSelect = onGoTo,
            )
        }
        val unanswered = attempt.answers.count { it < 0 }
        Text(stringResource(R.string.mock_unanswered, unanswered))
        PrimaryButton(
            text = stringResource(R.string.mock_submit),
            onClick = { confirming = true },
            modifier = Modifier.testTag("mock_submit"),
        )
    }

    if (confirming) {
        AlertDialog(
            onDismissRequest = { confirming = false },
            title = { Text(stringResource(R.string.exam_submit_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.exam_submit_body,
                        attempt.answers.count { it < 0 },
                        attempt.marked.size,
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirming = false
                        onSubmit()
                    },
                    modifier = Modifier.testTag("submit_confirm"),
                ) { Text(stringResource(R.string.mock_submit)) }
            },
            dismissButton = {
                TextButton(onClick = { confirming = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
}

@Composable
private fun Review(attempt: Attempt, onDone: () -> Unit) {
    val result = attempt.result()
    val marking = attempt.config.marking
    ScreenColumn(stringResource(R.string.result_title), "screen_result", onBack = onDone) {
        if (attempt.questions.any { it.isSample }) SampleNotice()
        Text(testTitle(attempt.config), style = MaterialTheme.typography.titleMedium)
        Text(
            stringResource(R.string.result_score, numberText(result.score), numberText(result.maxScore)),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.testTag("result_score"),
        )
        Text(stringResource(R.string.result_correct, result.correct))
        Text(stringResource(R.string.result_incorrect, result.incorrect))
        Text(stringResource(R.string.result_unanswered, result.unanswered))
        Text(
            stringResource(
                R.string.result_marking,
                numberText(marking.marksNumerator.toDouble() / marking.marksDenominator),
                "${marking.penaltyNumerator}/${marking.penaltyDenominator}",
            ),
        )
        attempt.questions.forEachIndexed { index, question ->
            val chosen = attempt.answers[index]
            SectionCard(stringResource(R.string.quiz_progress, index + 1, attempt.questions.size)) {
                Text(question.text.localized())
                Text(
                    if (chosen < 0) {
                        stringResource(R.string.review_unanswered)
                    } else {
                        stringResource(R.string.review_your_answer, question.options[chosen].localized())
                    },
                )
                Text(
                    stringResource(
                        R.string.review_correct_answer,
                        question.options[question.correctIndex].localized(),
                    ),
                )
                question.explanation?.let { Text(it.localized()) }
                if (index in attempt.marked) Text(stringResource(R.string.review_marked))
            }
        }
        PrimaryButton(
            text = stringResource(R.string.result_done),
            onClick = onDone,
            modifier = Modifier.testTag("result_done"),
        )
    }
}

internal fun clockText(seconds: Long): String {
    val hours = seconds / 3600
    val rest = "%02d:%02d".format(Locale.US, seconds / 60 % 60, seconds % 60)
    return if (hours > 0) "$hours:$rest" else rest
}

/** Up to two decimals, without trailing zeros. */
internal fun numberText(value: Double): String =
    "%.2f".format(Locale.US, value).trimEnd('0').trimEnd('.').let { if (it == "-0") "0" else it }
