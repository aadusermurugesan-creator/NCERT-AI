package com.ncertpathshala.ai.feature.audio

import androidx.activity.compose.LocalActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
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
import com.ncertpathshala.ai.core.common.PrimaryButton
import com.ncertpathshala.ai.core.common.RadioRow
import com.ncertpathshala.ai.core.common.SampleNotice
import com.ncertpathshala.ai.core.common.ScreenColumn
import com.ncertpathshala.ai.core.common.SecondaryButton
import com.ncertpathshala.ai.core.common.SectionCard
import com.ncertpathshala.ai.data.audio.AudioProblem
import com.ncertpathshala.ai.domain.audio.QuizState
import com.ncertpathshala.ai.domain.model.McqQuestion
import com.ncertpathshala.ai.domain.model.ProfileLimits

/** A spoken quiz. It needs the screen, so it starts only after the safety notice. */
@Composable
fun AudioQuizScreen(
    questionCount: Int,
    state: QuizState,
    defaultLanguage: String,
    problem: AudioProblem?,
    onStart: (String) -> Unit,
    onSelect: (Int) -> Unit,
    onStop: () -> Unit,
    onBack: () -> Unit,
) {
    var accepted by rememberSaveable { mutableStateOf(false) }
    var language by rememberSaveable { mutableStateOf(defaultLanguage) }

    // Speech must not continue after leaving, but a rotation is not leaving.
    val activity = LocalActivity.current
    val stop by rememberUpdatedState(onStop)
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        if (activity?.isChangingConfigurations != true) stop()
    }
    DisposableEffect(Unit) {
        onDispose { if (activity?.isChangingConfigurations != true) stop() }
    }

    ScreenColumn(stringResource(R.string.audio_type_7), "screen_audio_quiz", onBack = onBack) {
        if (!accepted) {
            SectionCard(stringResource(R.string.audio_safety_title)) {
                Text(stringResource(R.string.audio_safety_body))
                PrimaryButton(
                    text = stringResource(R.string.audio_safety_accept),
                    onClick = { accepted = true },
                    modifier = Modifier.testTag("audio_safety_accept"),
                )
            }
            return@ScreenColumn
        }
        AudioProblemMessage(problem)
        when (state) {
            QuizState.Idle -> {
                ChipGroup(
                    options = ProfileLimits.LANGUAGES,
                    selected = language,
                    label = { stringResource(languageLabel(it)) },
                    tag = { "audio_language_$it" },
                    onSelect = { language = it },
                )
                Start(questionCount) { onStart(language) }
            }

            is QuizState.Asking -> {
                Question(state.question, state.index, state.total, language, selected = null, onSelect)
                state.secondsLeft?.let { Text(stringResource(R.string.audio_quiz_thinking, it)) }
                SecondaryButton(stringResource(R.string.audio_quiz_stop), onStop)
            }

            is QuizState.Revealed -> {
                Question(state.question, state.index, state.total, language, state.selected) {}
                Text(
                    text = if (state.selected == state.question.correctIndex) {
                        stringResource(R.string.quiz_correct)
                    } else {
                        stringResource(
                            R.string.quiz_incorrect,
                            state.question.options[state.question.correctIndex].forLanguage(language),
                        )
                    },
                    style = MaterialTheme.typography.titleMedium,
                )
                state.question.explanation?.let { Text(it.forLanguage(language)) }
                SecondaryButton(stringResource(R.string.audio_quiz_stop), onStop)
            }

            is QuizState.Finished -> {
                Text(stringResource(R.string.result_correct, state.score.correct))
                Text(stringResource(R.string.result_incorrect, state.score.incorrect))
                Text(stringResource(R.string.result_unanswered, state.score.unanswered))
                Start(questionCount) { onStart(language) }
            }
        }
    }
}

@Composable
private fun Start(questionCount: Int, onStart: () -> Unit) {
    if (questionCount == 0) {
        EmptyState(stringResource(R.string.section_empty))
    } else {
        PrimaryButton(
            text = stringResource(R.string.audio_quiz_start, questionCount),
            onClick = onStart,
            modifier = Modifier.testTag("audio_quiz_start"),
        )
    }
}

/** Shown in the language that is being spoken. */
@Composable
private fun Question(
    question: McqQuestion,
    index: Int,
    total: Int,
    language: String,
    selected: Int?,
    onSelect: (Int) -> Unit,
) {
    if (question.isSample) SampleNotice()
    Text(stringResource(R.string.quiz_progress, index + 1, total))
    Text(question.text.forLanguage(language), style = MaterialTheme.typography.titleMedium)
    question.options.forEachIndexed { option, text ->
        RadioRow(
            text = text.forLanguage(language),
            selected = selected == option,
            onClick = { onSelect(option) },
            modifier = Modifier.testTag("option_$option"),
        )
    }
}
