package com.ncertpathshala.ai.feature.learning

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.ncertpathshala.ai.R
import com.ncertpathshala.ai.core.common.PrimaryButton
import com.ncertpathshala.ai.core.common.SampleNotice
import com.ncertpathshala.ai.core.common.ScreenColumn
import com.ncertpathshala.ai.core.common.SecondaryButton
import com.ncertpathshala.ai.core.common.SectionCard
import com.ncertpathshala.ai.data.sample.SampleContent
import com.ncertpathshala.ai.data.sample.SampleTopic

@Composable
fun LearningContentScreen(
    topic: SampleTopic,
    bookmarked: Boolean,
    onToggleBookmark: () -> Unit,
    onOpenQuestions: () -> Unit,
    onBack: () -> Unit,
) {
    ScreenColumn(stringResource(topic.titleRes), "screen_content", onBack = onBack) {
        SampleNotice()
        Text(stringResource(topic.bodyRes), style = MaterialTheme.typography.bodyLarge)
        PrimaryButton(
            text = stringResource(
                if (bookmarked) R.string.content_bookmark_remove else R.string.content_bookmark_add,
            ),
            onClick = onToggleBookmark,
            modifier = Modifier.testTag("content_bookmark"),
        )
        SecondaryButton(
            text = stringResource(R.string.content_open_qa),
            onClick = onOpenQuestions,
            modifier = Modifier.testTag("content_qa"),
        )
    }
}

@Composable
fun QuestionAnswerScreen(onBack: () -> Unit) {
    ScreenColumn(stringResource(R.string.qa_title), "screen_qa", onBack = onBack) {
        SampleNotice()
        SampleContent.questions.forEachIndexed { index, question ->
            // key() gives each question its own saved state.
            key(index) {
                var shown by rememberSaveable { mutableStateOf(false) }
                SectionCard(stringResource(question.textRes)) {
                    if (shown) Text(question.options[question.correctIndex].toString())
                    SecondaryButton(
                        text = stringResource(if (shown) R.string.qa_hide else R.string.qa_show),
                        onClick = { shown = !shown },
                        modifier = Modifier.testTag("qa_toggle_$index"),
                    )
                }
            }
        }
    }
}
