package com.ncertpathshala.ai.data.repository

import com.ncertpathshala.ai.core.database.BookmarkEntity
import com.ncertpathshala.ai.core.database.NoteEntity
import com.ncertpathshala.ai.core.database.ProgressEntity
import com.ncertpathshala.ai.core.database.ReadingPositionEntity
import com.ncertpathshala.ai.core.database.StudyDao
import com.ncertpathshala.ai.data.content.ContentInitializer
import com.ncertpathshala.ai.domain.model.ContentLink
import com.ncertpathshala.ai.domain.model.ItemKind
import com.ncertpathshala.ai.domain.model.LastRead
import com.ncertpathshala.ai.domain.model.LessonProgress
import com.ncertpathshala.ai.domain.model.LocalizedText
import com.ncertpathshala.ai.domain.model.Subject
import com.ncertpathshala.ai.domain.repository.SettingsRepository
import com.ncertpathshala.ai.domain.repository.StudyRepository
import com.ncertpathshala.ai.domain.usecase.LegacyBookmarkMigrator
import com.ncertpathshala.ai.domain.usecase.MAX_NOTE_LENGTH
import com.ncertpathshala.ai.domain.usecase.ReadingKeys
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Keeps study data in Room. Older DataStore bookmarks are moved in on first use. */
@Singleton
class RoomStudyRepository @Inject constructor(
    private val dao: StudyDao,
    private val content: ContentInitializer,
    private val settings: SettingsRepository,
) : StudyRepository {
    /** Stops a bookmark move from running while personal data is being removed. */
    private val mutex = Mutex()
    private val migrator = LegacyBookmarkMigrator(settings) { ids ->
        // Earlier versions could only bookmark topics.
        dao.addBookmarks(ids.map { BookmarkEntity(it, ItemKind.TOPIC.name, now()) })
    }

    private suspend fun migrateBookmarks() = mutex.withLock { migrator.migrate() }

    private fun <T> withContent(source: () -> Flow<T>): Flow<T> = flow {
        content.ensureReady()
        migrateBookmarks()
        emitAll(source())
    }

    override fun observeBookmarkedIds(): Flow<Set<String>> =
        withContent { dao.observeBookmarkedIds() }.map { it.toSet() }

    override fun observeBookmarks(): Flow<List<ContentLink>> =
        withContent { dao.observeBookmarks() }.map { rows -> rows.mapNotNull(::contentLink) }

    override suspend fun setBookmarked(itemId: String, kind: ItemKind, bookmarked: Boolean) {
        migrateBookmarks()
        if (bookmarked) {
            dao.addBookmarks(listOf(BookmarkEntity(itemId, kind.name, now())))
        } else {
            dao.removeBookmark(itemId)
        }
    }

    override fun observeCompletedTopicIds(): Flow<Set<String>> =
        withContent { dao.observeCompletedTopicIds() }.map { it.toSet() }

    override suspend fun setCompleted(topicId: String, chapterId: String, completed: Boolean) {
        if (completed) {
            dao.addCompletion(ProgressEntity(topicId, chapterId, now()))
        } else {
            dao.removeCompletion(topicId)
        }
    }

    override fun observeProgress(): Flow<LessonProgress> =
        withContent { dao.observeProgress() }.map { LessonProgress(it.completed, it.total) }

    override fun observeNote(targetId: String): Flow<String> =
        dao.observeNote(targetId).map { it.orEmpty() }

    override suspend fun saveNote(targetId: String, chapterId: String, text: String) {
        val body = text.trim().take(MAX_NOTE_LENGTH)
        if (body.isEmpty()) {
            dao.removeNote(targetId)
        } else {
            dao.putNote(NoteEntity(targetId, chapterId, body, now()))
        }
    }

    override suspend fun readingPosition(itemKey: String): Int = dao.readingPosition(itemKey) ?: 0

    override suspend fun saveReadingPosition(itemKey: String, chapterId: String, itemIndex: Int) =
        dao.putReadingPosition(ReadingPositionEntity(itemKey, chapterId, itemIndex, now()))

    override fun observeLastRead(): Flow<LastRead?> = withContent { dao.observeLastRead() }.map { row ->
        val subject = Subject.entries.firstOrNull { it.name == row?.subjectId }
        if (row == null || subject == null) {
            null
        } else {
            LastRead(
                chapterId = row.chapterId,
                classLevel = row.classLevel,
                subject = subject,
                chapterTitle = LocalizedText(row.titleEn, row.titleTa),
                topicId = ReadingKeys.topicId(row.itemKey),
                section = ReadingKeys.sectionOf(row.itemKey),
            )
        }
    }

    override suspend fun clear() = mutex.withLock {
        dao.clearPersonalData()
        settings.update { it.copy(bookmarkedTopicIds = emptySet()) }
    }

    private fun now() = System.currentTimeMillis()
}
