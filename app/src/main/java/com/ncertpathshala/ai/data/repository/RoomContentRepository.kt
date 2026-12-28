package com.ncertpathshala.ai.data.repository

import com.ncertpathshala.ai.core.database.BlockRow
import com.ncertpathshala.ai.core.database.ChapterRow
import com.ncertpathshala.ai.core.database.ContentDao
import com.ncertpathshala.ai.core.database.LinkRow
import com.ncertpathshala.ai.core.database.VisualItemRow
import com.ncertpathshala.ai.core.database.VisualRow
import com.ncertpathshala.ai.data.content.ContentInitializer
import com.ncertpathshala.ai.data.content.classId
import com.ncertpathshala.ai.domain.model.ChapterDetail
import com.ncertpathshala.ai.domain.model.ChapterItem
import com.ncertpathshala.ai.domain.model.ContentBlock
import com.ncertpathshala.ai.domain.model.ContentLink
import com.ncertpathshala.ai.domain.model.ContentSection
import com.ncertpathshala.ai.domain.model.ItemKind
import com.ncertpathshala.ai.domain.model.LocalizedText
import com.ncertpathshala.ai.domain.model.McqQuestion
import com.ncertpathshala.ai.domain.model.SearchFilter
import com.ncertpathshala.ai.domain.model.SourceInfo
import com.ncertpathshala.ai.domain.model.Subject
import com.ncertpathshala.ai.domain.model.TopicDetail
import com.ncertpathshala.ai.domain.model.TopicItem
import com.ncertpathshala.ai.domain.model.Visual
import com.ncertpathshala.ai.domain.model.VisualItem
import com.ncertpathshala.ai.domain.model.VisualItemRole
import com.ncertpathshala.ai.domain.model.VisualType
import com.ncertpathshala.ai.domain.repository.ContentRepository
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/** Reads study content from Room, importing the bundled packs first if needed. */
class RoomContentRepository @Inject constructor(
    private val dao: ContentDao,
    private val initializer: ContentInitializer,
) : ContentRepository {

    private fun <T> whenReady(source: () -> Flow<T>): Flow<T> = flow {
        initializer.ensureReady()
        emitAll(source())
    }

    override fun observeChapters(classLevel: Int, subject: Subject): Flow<List<ChapterItem>> =
        whenReady { dao.observeChapters(classId(classLevel), subject.name) }.map { it.map(::chapter) }

    override fun observeSampleChapters(): Flow<List<ChapterItem>> =
        whenReady { dao.observeSampleChapters() }.map { it.map(::chapter) }

    override fun observeAllChapters(): Flow<List<ChapterItem>> =
        whenReady { dao.observeAllChapters() }.map { it.map(::chapter) }

    override fun observeChapter(chapterId: String): Flow<ChapterDetail?> = whenReady {
        combine(
            dao.observeChapter(chapterId),
            dao.observeTopics(chapterId),
            dao.observeSectionNames(chapterId),
            dao.observeVisualCount(chapterId),
        ) { row, topics, sections, visualCount ->
            val subject = Subject.entries.firstOrNull { it.name == row?.subjectId }
            if (row == null || subject == null) {
                null
            } else {
                ChapterDetail(
                    id = row.id,
                    classLevel = row.classLevel,
                    subject = subject,
                    title = LocalizedText(row.titleEn, row.titleTa),
                    source = SourceInfo(row.sourceTitle, row.publisher, row.edition, row.license, row.isSample),
                    sourceRef = row.sourceRef,
                    topics = topics.map { TopicItem(it.id, LocalizedText(it.titleEn, it.titleTa)) },
                    sections = ContentSection.entries.filter { it.name in sections },
                    hasVisuals = visualCount > 0,
                )
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeTopic(topicId: String): Flow<TopicDetail?> = whenReady {
        dao.observeTopic(topicId).flatMapLatest { row ->
            if (row == null) {
                flowOf(null)
            } else {
                // The sibling list gives the previous and next topic.
                combine(dao.observeConcepts(topicId), dao.observeTopics(row.chapterId)) { concepts, siblings ->
                    val index = siblings.indexOfFirst { it.id == row.id }
                    TopicDetail(
                        id = row.id,
                        chapterId = row.chapterId,
                        title = LocalizedText(row.titleEn, row.titleTa),
                        explanation = LocalizedText(row.bodyEn, row.bodyTa),
                        concepts = concepts.map(::block),
                        isSample = row.isSample,
                        previousId = siblings.getOrNull(index - 1)?.id,
                        nextId = siblings.getOrNull(index + 1)?.id,
                    )
                }
            }
        }
    }

    override fun observeSection(chapterId: String, section: ContentSection): Flow<List<ContentBlock>> =
        whenReady {
            if (section.isQuestion) {
                dao.observeAnsweredQuestions(chapterId, section.name)
            } else {
                dao.observeNotes(chapterId, section.name)
            }
        }.map { it.map(::block) }

    override fun observeVisuals(chapterId: String): Flow<List<Visual>> = whenReady {
        combine(dao.observeVisuals(chapterId), dao.observeVisualItems(chapterId), ::visuals)
    }

    override fun observePracticeQuestions(): Flow<List<McqQuestion>> =
        whenReady { dao.observeChoiceOptions() }.map { rows ->
            rows.groupBy { it.questionId }.map { (id, options) ->
                McqQuestion(
                    id = id,
                    text = LocalizedText(options.first().questionEn, options.first().questionTa),
                    options = options.map { LocalizedText(it.optionEn, it.optionTa) },
                    correctIndex = options.indexOfFirst { it.isCorrect },
                    isSample = options.first().isSample,
                    chapterId = options.first().chapterId,
                    subject = Subject.entries.firstOrNull { it.name == options.first().subjectId },
                    explanation = options.first().explanationEn?.let { en ->
                        options.first().explanationTa?.let { ta -> LocalizedText(en, ta) }
                    },
                )
            }
        }

    override fun search(query: String, filter: SearchFilter): Flow<List<ContentLink>> {
        val text = query.trim()
        if (text.isEmpty()) return flowOf(emptyList())
        return whenReady {
            dao.search(likePattern(text), filter.classLevel?.let(::classId), filter.subject?.name)
        }.map { rows -> rows.mapNotNull(::contentLink) }
    }

    private fun chapter(row: ChapterRow) =
        ChapterItem(row.id, row.number, LocalizedText(row.titleEn, row.titleTa), row.isSample)

    private fun block(row: BlockRow) = ContentBlock(
        row.id,
        LocalizedText(row.titleEn, row.titleTa),
        LocalizedText(row.bodyEn, row.bodyTa),
    )
}

/** Puts each visual together from its flat rows. Rows of an unknown type are left out. */
internal fun visuals(rows: List<VisualRow>, items: List<VisualItemRow>): List<Visual> {
    val byVisual = items.groupBy { it.visualId }
    return rows.mapNotNull { row ->
        val type = VisualType.entries.firstOrNull { it.name == row.type } ?: return@mapNotNull null
        val own = byVisual[row.id].orEmpty()
        val cells = own.filter { it.role == VisualItemRole.CELL.name }.groupBy { it.parentId }
        Visual(
            id = row.id,
            type = type,
            title = LocalizedText(row.titleEn, row.titleTa),
            items = own.filter { it.role == VisualItemRole.ITEM.name }.map { item ->
                VisualItem(
                    id = item.id,
                    title = LocalizedText(item.titleEn, item.titleTa),
                    label = optionalText(item.labelEn, item.labelTa),
                    detail = optionalText(item.detailEn, item.detailTa),
                    cells = cells[item.id].orEmpty().map { LocalizedText(it.titleEn, it.titleTa) },
                )
            },
            columns = own.filter { it.role == VisualItemRole.COLUMN.name }
                .map { LocalizedText(it.titleEn, it.titleTa) },
        )
    }
}

private fun optionalText(en: String?, ta: String?): LocalizedText? =
    if (en != null && ta != null) LocalizedText(en, ta) else null

/** Treats %, _ and \ typed by the student as ordinary characters. */
internal fun likePattern(text: String): String =
    "%" + text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%"

internal fun contentLink(row: LinkRow): ContentLink? {
    val kind = ItemKind.entries.firstOrNull { it.name == row.kind } ?: return null
    return ContentLink(
        id = row.itemId,
        kind = kind,
        chapterId = row.chapterId,
        section = ContentSection.entries.firstOrNull { it.name == row.section },
        title = LocalizedText(row.titleEn, row.titleTa),
        isSample = row.isSample,
    )
}
