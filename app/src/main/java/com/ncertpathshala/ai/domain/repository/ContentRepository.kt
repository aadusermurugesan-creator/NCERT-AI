package com.ncertpathshala.ai.domain.repository

import com.ncertpathshala.ai.domain.model.ChapterDetail
import com.ncertpathshala.ai.domain.model.ChapterItem
import com.ncertpathshala.ai.domain.model.ContentBlock
import com.ncertpathshala.ai.domain.model.ContentLink
import com.ncertpathshala.ai.domain.model.ContentSection
import com.ncertpathshala.ai.domain.model.McqQuestion
import com.ncertpathshala.ai.domain.model.SearchFilter
import com.ncertpathshala.ai.domain.model.Subject
import com.ncertpathshala.ai.domain.model.TopicDetail
import com.ncertpathshala.ai.domain.model.Visual
import kotlinx.coroutines.flow.Flow

/** Read access to the study content stored on the device. Works offline. */
interface ContentRepository {
    fun observeChapters(classLevel: Int, subject: Subject): Flow<List<ChapterItem>>

    /** Development sample chapters of any class and subject. */
    fun observeSampleChapters(): Flow<List<ChapterItem>>

    /** Every chapter on the device, ordered by class. */
    fun observeAllChapters(): Flow<List<ChapterItem>>

    fun observeChapter(chapterId: String): Flow<ChapterDetail?>

    fun observeTopic(topicId: String): Flow<TopicDetail?>

    fun observeSection(chapterId: String, section: ContentSection): Flow<List<ContentBlock>>

    /** The chapter's timelines and diagrams, in pack order. */
    fun observeVisuals(chapterId: String): Flow<List<Visual>>

    fun observePracticeQuestions(): Flow<List<McqQuestion>>

    /** A blank [query] finds nothing. */
    fun search(query: String, filter: SearchFilter): Flow<List<ContentLink>>
}
