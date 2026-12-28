package com.ncertpathshala.ai.feature.learning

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
import com.ncertpathshala.ai.core.common.PrimaryButton
import com.ncertpathshala.ai.core.common.SampleNotice
import com.ncertpathshala.ai.core.common.ScreenColumn
import com.ncertpathshala.ai.core.common.SecondaryButton
import com.ncertpathshala.ai.core.common.SectionCard

@Composable
private fun NotFound(screenTag: String, onBack: () -> Unit) {
    ScreenColumn(stringResource(R.string.app_name), screenTag, onBack = onBack) {
        EmptyState(message = stringResource(R.string.error_page))
    }
}

@Composable
fun TopicScreen(
    ui: TopicUi,
    saveFailed: Boolean,
    onSetCompleted: (chapterId: String, Boolean) -> Unit,
    onSetBookmarked: (Boolean) -> Unit,
    onSaveNote: (chapterId: String, String) -> Unit,
    onPositionChanged: (chapterId: String, Int) -> Unit,
    onOpenQuestions: (chapterId: String) -> Unit,
    onOpenTopic: (String) -> Unit,
    onBack: () -> Unit,
) {
    val topic = ui.topic ?: return NotFound("screen_content", onBack)
    ReadingColumn(
        title = topic.title.localized(),
        screenTag = "screen_content",
        startIndex = ui.startIndex,
        onPositionChanged = { onPositionChanged(topic.chapterId, it) },
        onBack = onBack,
    ) {
        if (topic.isSample) item(key = "notice") { SampleNotice() }
        item(key = "explanation") {
            Text(topic.explanation.localized(), style = MaterialTheme.typography.bodyLarge)
        }
        topic.concepts.forEach { concept ->
            item(key = "content_${concept.id}") {
                SectionCard(concept.title.localized()) { Text(concept.body.localized()) }
            }
        }
        item(key = "actions") {
            SaveError(saveFailed)
            PrimaryButton(
                text = stringResource(
                    if (ui.completed) R.string.content_mark_incomplete else R.string.content_mark_complete,
                ),
                onClick = { onSetCompleted(topic.chapterId, !ui.completed) },
                modifier = Modifier.testTag("content_complete"),
            )
            SecondaryButton(
                text = stringResource(
                    if (ui.bookmarked) R.string.content_bookmark_remove else R.string.content_bookmark_add,
                ),
                onClick = { onSetBookmarked(!ui.bookmarked) },
                modifier = Modifier.testTag("content_bookmark"),
            )
            SecondaryButton(
                text = stringResource(R.string.content_open_qa),
                onClick = { onOpenQuestions(topic.chapterId) },
                modifier = Modifier.testTag("content_qa"),
            )
        }
        item(key = "note") { NoteEditor(ui.note) { onSaveNote(topic.chapterId, it) } }
        item(key = "siblings") {
            topic.previousId?.let { id ->
                SecondaryButton(
                    text = stringResource(R.string.content_previous_topic),
                    onClick = { onOpenTopic(id) },
                    modifier = Modifier.testTag("content_previous"),
                )
            }
            topic.nextId?.let { id ->
                SecondaryButton(
                    text = stringResource(R.string.content_next_topic),
                    onClick = { onOpenTopic(id) },
                    modifier = Modifier.testTag("content_next"),
                )
            }
        }
    }
}

/** Notes of one kind, or the questions of one type with answers hidden until asked. */
@Composable
fun SectionScreen(
    ui: SectionUi,
    sectionTitle: String,
    isQuestion: Boolean,
    saveFailed: Boolean,
    onSetBookmarked: (String, Boolean) -> Unit,
    onPositionChanged: (Int) -> Unit,
    onBack: () -> Unit,
) {
    val screenTag = if (isQuestion) "screen_qa" else "screen_section"
    val chapter = ui.chapter ?: return NotFound(screenTag, onBack)
    ReadingColumn(sectionTitle, screenTag, ui.startIndex, onPositionChanged, onBack) {
        if (chapter.source.isSample) item(key = "notice") { SampleNotice() }
        item(key = "chapter") {
            Text(chapter.title.localized())
            SaveError(saveFailed)
        }
        if (ui.blocks.isEmpty()) item(key = "empty") { EmptyState(stringResource(R.string.section_empty)) }
        ui.blocks.forEach { block ->
            item(key = "content_${block.id}") {
                var shown by rememberSaveable { mutableStateOf(false) }
                SectionCard(block.title.localized()) {
                    if (!isQuestion || shown) {
                        Text(block.body.localized(), style = MaterialTheme.typography.bodyLarge)
                    }
                    if (isQuestion) {
                        SecondaryButton(
                            text = stringResource(if (shown) R.string.qa_hide else R.string.qa_show),
                            onClick = { shown = !shown },
                            modifier = Modifier.testTag("qa_toggle_${block.id}"),
                        )
                    }
                    val bookmarked = block.id in ui.bookmarkedIds
                    SecondaryButton(
                        text = stringResource(
                            if (bookmarked) R.string.content_bookmark_remove else R.string.content_bookmark_add,
                        ),
                        onClick = { onSetBookmarked(block.id, !bookmarked) },
                        modifier = Modifier.testTag("bookmark_${block.id}"),
                    )
                }
            }
        }
    }
}
