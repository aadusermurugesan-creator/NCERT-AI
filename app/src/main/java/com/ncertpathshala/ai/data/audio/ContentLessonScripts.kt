package com.ncertpathshala.ai.data.audio

import com.ncertpathshala.ai.domain.audio.LessonContent
import com.ncertpathshala.ai.domain.audio.LessonId
import com.ncertpathshala.ai.domain.audio.LessonScript
import com.ncertpathshala.ai.domain.audio.buildScript
import com.ncertpathshala.ai.domain.repository.ContentRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.first

/** Builds scripts from the approved content stored on the device. */
class ContentLessonScripts @Inject constructor(private val content: ContentRepository) : LessonScripts {
    override suspend fun script(id: LessonId): LessonScript? {
        val chapter = content.observeChapter(id.chapterId).first() ?: return null
        val lesson = LessonContent(
            title = chapter.title,
            isSample = chapter.source.isSample,
            topics = chapter.topics.mapNotNull { content.observeTopic(it.id).first() },
            sections = chapter.sections.associateWith { content.observeSection(id.chapterId, it).first() },
        )
        return buildScript(id, lesson)
    }
}
