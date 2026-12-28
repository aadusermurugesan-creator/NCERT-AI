package com.ncertpathshala.ai.feature.practice

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.ncertpathshala.ai.R
import com.ncertpathshala.ai.core.common.EmptyState
import com.ncertpathshala.ai.core.common.PrimaryButton
import com.ncertpathshala.ai.core.common.ScreenColumn
import com.ncertpathshala.ai.core.common.SecondaryButton
import com.ncertpathshala.ai.core.navigation.Routes

@Composable
fun PracticeScreen(onOpen: (String) -> Unit) {
    ScreenColumn(stringResource(R.string.practice_title), "screen_practice") {
        listOf(
            Routes.QUIZ to R.string.practice_quiz,
            Routes.AI_PRACTICE to R.string.ai_practice_title,
            Routes.PYQ to R.string.practice_pyq,
            Routes.MOCK to R.string.practice_mock,
            Routes.ANALYTICS to R.string.practice_analytics,
            Routes.AI_ASSISTANT to R.string.practice_ai,
        ).forEach { (route, label) ->
            SecondaryButton(
                text = stringResource(label),
                onClick = { onOpen(route) },
                modifier = Modifier.testTag("practice_$route"),
            )
        }
    }
}

/** Shows no questions at all until verified, sourced ones exist. */
@Composable
fun PreviousYearQuestionsScreen(onBack: () -> Unit) {
    var exam by rememberSaveable { mutableStateOf(Exam.UPSC) }
    ScreenColumn(stringResource(R.string.pyq_title), "screen_pyq", onBack = onBack) {
        ExamPicker(exam) { exam = it }
        EmptyState(
            title = stringResource(R.string.coming_soon),
            message = stringResource(R.string.pyq_empty, stringResource(exam.labelRes)),
        )
    }
}

@Composable
fun MockExamScreen(onStartSample: () -> Unit, onBack: () -> Unit) {
    var exam by rememberSaveable { mutableStateOf(Exam.UPSC) }
    ScreenColumn(stringResource(R.string.mock_title), "screen_mock", onBack = onBack) {
        ExamPicker(exam) { exam = it }
        Text(stringResource(R.string.mock_note, stringResource(exam.labelRes)))
        PrimaryButton(
            text = stringResource(R.string.mock_start),
            onClick = onStartSample,
            modifier = Modifier.testTag("mock_start"),
        )
    }
}
