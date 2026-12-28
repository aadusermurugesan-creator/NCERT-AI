package com.ncertpathshala.ai.feature.ai

import androidx.compose.material3.MaterialTheme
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
import com.ncertpathshala.ai.core.common.LoadingState
import com.ncertpathshala.ai.core.common.PrimaryButton
import com.ncertpathshala.ai.core.common.ScreenColumn
import com.ncertpathshala.ai.domain.model.ChapterItem
import com.ncertpathshala.ai.feature.practice.McqPracticeScreen
import com.ncertpathshala.ai.feature.practice.QuizRun

/** Pick a chapter, then practise its reviewed AI questions. */
@Composable
fun AiPracticeScreen(
    chapters: List<ChapterItem>,
    state: AiPracticeState,
    onSelectChapter: (String) -> Unit,
    onFinished: (QuizRun) -> Unit,
    onBack: () -> Unit,
) {
    var started by rememberSaveable(state.chapterId) { mutableStateOf(false) }
    val questions = state.questions.orEmpty()
    if (started && questions.isNotEmpty()) {
        McqPracticeScreen(questions, onFinished, onBack, title = stringResource(R.string.ai_practice_title))
        return
    }
    ScreenColumn(stringResource(R.string.ai_practice_title), "screen_ai_practice", onBack = onBack) {
        Text(stringResource(R.string.ai_practice_note))
        ChapterPicker(chapters, state.chapterId, onSelectChapter)
        state.error?.let {
            Text(stringResource(it.messageRes), color = MaterialTheme.colorScheme.error)
        }
        if (state.loading) {
            LoadingState()
        } else if (questions.isNotEmpty()) {
            PrimaryButton(
                text = stringResource(R.string.ai_practice_start, questions.size),
                onClick = { started = true },
                modifier = Modifier.testTag("ai_practice_start"),
            )
        } else if (state.questions != null) {
            EmptyState(stringResource(R.string.ai_practice_empty))
        }
    }
}
