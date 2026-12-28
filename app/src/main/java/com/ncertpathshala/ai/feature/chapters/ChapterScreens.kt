package com.ncertpathshala.ai.feature.chapters

import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.ncertpathshala.ai.domain.model.ChapterDetail
import com.ncertpathshala.ai.domain.model.ContentSection
import com.ncertpathshala.ai.domain.model.LastRead
import com.ncertpathshala.ai.domain.model.Subject
import com.ncertpathshala.ai.domain.usecase.completionPercent
import com.ncertpathshala.ai.feature.home.labelRes
import com.ncertpathshala.ai.feature.learning.ChapterListUi
import com.ncertpathshala.ai.feature.learning.ChapterUi
import com.ncertpathshala.ai.feature.learning.LoadContent
import com.ncertpathshala.ai.feature.learning.LoadState
import com.ncertpathshala.ai.feature.learning.NoteEditor
import com.ncertpathshala.ai.feature.learning.SaveError
import com.ncertpathshala.ai.feature.learning.labelRes
import com.ncertpathshala.ai.feature.learning.localized

@Composable
fun ChapterSelectionScreen(
    classLevel: Int,
    subject: Subject,
    state: LoadState<ChapterListUi>,
    onRetry: () -> Unit,
    onOpenChapter: (String) -> Unit,
    onBack: () -> Unit,
) {
    ScreenColumn(stringResource(R.string.chapters_title), "screen_chapters", onBack = onBack) {
        Text(stringResource(R.string.home_continue_value, classLevel, stringResource(subject.labelRes)))
        LoadContent(state, onRetry) { ui ->
            if (ui.chapters.isEmpty()) {
                EmptyState(
                    title = stringResource(R.string.coming_soon),
                    message = stringResource(R.string.chapters_empty),
                )
                ui.samples.firstOrNull()?.let { sample ->
                    SecondaryButton(
                        text = stringResource(R.string.chapters_open_sample),
                        onClick = { onOpenChapter(sample.id) },
                        modifier = Modifier.testTag("chapters_sample"),
                    )
                }
            } else {
                if (ui.chapters.any { it.isSample }) SampleNotice()
                ui.chapters.forEach { chapter ->
                    SecondaryButton(
                        text = "${chapter.number}. ${chapter.title.localized()}",
                        onClick = { onOpenChapter(chapter.id) },
                        modifier = Modifier.testTag("chapter_${chapter.id}"),
                    )
                }
            }
        }
    }
}

/** A chapter's overview: progress, topics and the other sections. */
@Composable
fun ChapterScreen(
    ui: ChapterUi,
    saveFailed: Boolean,
    onOpenTopic: (String) -> Unit,
    onOpenSection: (ContentSection) -> Unit,
    onContinue: (LastRead) -> Unit,
    onOpenVisuals: () -> Unit,
    onSetBookmarked: (Boolean) -> Unit,
    onSaveNote: (String) -> Unit,
    onBack: () -> Unit,
) {
    val chapter: ChapterDetail? = ui.chapter
    val title = chapter?.title?.localized() ?: stringResource(R.string.app_name)
    ScreenColumn(title, "screen_topics", onBack = onBack) {
        if (chapter == null) {
            EmptyState(stringResource(R.string.error_page))
            return@ScreenColumn
        }
        if (chapter.source.isSample) SampleNotice()
        Text(
            stringResource(
                R.string.home_continue_value,
                chapter.classLevel,
                stringResource(chapter.subject.labelRes),
            ),
        )
        val percent = completionPercent(chapter.topics.map { it.id }, ui.completedIds)
        Text(stringResource(R.string.chapter_progress, percent), modifier = Modifier.testTag("chapter_progress"))
        LinearProgressIndicator(progress = { percent / 100f })
        SaveError(saveFailed)
        ui.lastRead?.takeIf { it.chapterId == chapter.id }?.let { last ->
            PrimaryButton(
                text = stringResource(R.string.chapter_continue),
                onClick = { onContinue(last) },
                modifier = Modifier.testTag("chapter_continue"),
            )
        }
        SectionCard(stringResource(R.string.topics_title)) {
            chapter.topics.forEach { topic ->
                val name = topic.title.localized()
                SecondaryButton(
                    text = if (topic.id in ui.completedIds) {
                        stringResource(R.string.topic_completed, name)
                    } else {
                        name
                    },
                    onClick = { onOpenTopic(topic.id) },
                    modifier = Modifier.testTag(topic.id),
                )
            }
        }
        SectionCard(stringResource(R.string.chapter_sections)) {
            if (chapter.hasVisuals) {
                SecondaryButton(
                    text = stringResource(R.string.visuals_title),
                    onClick = onOpenVisuals,
                    modifier = Modifier.testTag("chapter_visuals"),
                )
            }
            chapter.sections.forEach { section ->
                SecondaryButton(
                    text = stringResource(section.labelRes),
                    onClick = { onOpenSection(section) },
                    modifier = Modifier.testTag("section_${section.name}"),
                )
            }
        }
        val bookmarked = chapter.id in ui.bookmarkedIds
        SecondaryButton(
            text = stringResource(
                if (bookmarked) R.string.content_bookmark_remove else R.string.content_bookmark_add,
            ),
            onClick = { onSetBookmarked(!bookmarked) },
            modifier = Modifier.testTag("chapter_bookmark"),
        )
        NoteEditor(ui.note, onSaveNote)
        Text(
            stringResource(
                R.string.chapter_source,
                chapter.source.title,
                chapter.source.edition,
                chapter.sourceRef,
            ),
            style = MaterialTheme.typography.bodySmall,
        )
    }
}
