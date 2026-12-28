package com.ncertpathshala.ai.feature.chapters

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.ncertpathshala.ai.R
import com.ncertpathshala.ai.core.common.EmptyState
import com.ncertpathshala.ai.core.common.SampleNotice
import com.ncertpathshala.ai.core.common.ScreenColumn
import com.ncertpathshala.ai.core.common.SecondaryButton
import com.ncertpathshala.ai.data.sample.SampleContent
import com.ncertpathshala.ai.domain.model.Subject
import com.ncertpathshala.ai.feature.home.labelRes

@Composable
fun ChapterSelectionScreen(
    classLevel: Int,
    subject: Subject,
    onOpenSample: () -> Unit,
    onBack: () -> Unit,
) {
    ScreenColumn(stringResource(R.string.chapters_title), "screen_chapters", onBack = onBack) {
        Text(stringResource(R.string.home_continue_value, classLevel, stringResource(subject.labelRes)))
        EmptyState(
            title = stringResource(R.string.coming_soon),
            message = stringResource(R.string.chapters_empty),
        )
        SecondaryButton(
            text = stringResource(R.string.chapters_open_sample),
            onClick = onOpenSample,
            modifier = Modifier.testTag("chapters_sample"),
        )
    }
}

@Composable
fun TopicSelectionScreen(onTopicSelected: (String) -> Unit, onBack: () -> Unit) {
    ScreenColumn(stringResource(R.string.topics_title), "screen_topics", onBack = onBack) {
        SampleNotice()
        SampleContent.topics.forEach { topic ->
            SecondaryButton(
                text = stringResource(topic.titleRes),
                onClick = { onTopicSelected(topic.id) },
                modifier = Modifier.testTag(topic.id),
            )
        }
    }
}
