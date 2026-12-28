package com.ncertpathshala.ai.data.repository

import com.ncertpathshala.ai.core.database.BookmarkEntity
import com.ncertpathshala.ai.core.database.NoteEntity
import com.ncertpathshala.ai.core.database.ProgressEntity
import com.ncertpathshala.ai.core.database.ReadingPositionEntity
import com.ncertpathshala.ai.core.database.StudyChangeEntity
import com.ncertpathshala.ai.core.database.StudyTimeEntity
import com.ncertpathshala.ai.core.database.StudyDao
import com.ncertpathshala.ai.data.content.ContentInitializer
import com.ncertpathshala.ai.domain.analytics.Completion
import com.ncertpathshala.ai.domain.analytics.DayTime
import com.ncertpathshala.ai.domain.analytics.TestRecord
import com.ncertpathshala.ai.domain.model.ContentLink
import com.ncertpathshala.ai.domain.model.ItemKind
import com.ncertpathshala.ai.domain.model.LastRead
import com.ncertpathshala.ai.domain.model.LessonProgress
import com.ncertpathshala.ai.domain.model.LocalizedText
import com.ncertpathshala.ai.domain.model.Subject
import com.ncertpathshala.ai.domain.repository.ActivityRepository
import com.ncertpathshala.ai.domain.repository.SettingsRepository
import com.ncertpathshala.ai.domain.repository.StudyRepository
import com.ncertpathshala.ai.domain.sync.DeviceTime
import com.ncertpathshala.ai.domain.sync.LocalStudyData
import com.ncertpathshala.ai.domain.sync.StudyItem
import com.ncertpathshala.ai.domain.usecase.LegacyBookmarkMigrator
import com.ncertpathshala.ai.domain.usecase.MAX_NOTE_LENGTH
import com.ncertpathshala.ai.domain.usecase.ReadingKeys
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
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
) : StudyRepository, ActivityRepository, LocalStudyData {
    /** Stops a bookmark move from running while personal data is being removed. */
    private val mutex = Mutex()
    private val migrator = LegacyBookmarkMigrator(settings) { ids ->
        // Earlier versions could only bookmark topics.
        dao.saveBookmarks(ids.map { BookmarkEntity(it, ItemKind.TOPIC.name, now()) })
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
            dao.saveBookmarks(listOf(BookmarkEntity(itemId, kind.name, now())))
        } else {
            dao.deleteBookmark(itemId, kind.name, now())
        }
    }

    override fun observeCompletedTopicIds(): Flow<Set<String>> =
        withContent { dao.observeCompletedTopicIds() }.map { it.toSet() }

    override suspend fun setCompleted(topicId: String, chapterId: String, completed: Boolean) {
        if (completed) {
            dao.saveCompletion(ProgressEntity(topicId, chapterId, now()))
        } else {
            dao.deleteCompletion(topicId, chapterId, now())
        }
    }

    override fun observeProgress(): Flow<LessonProgress> =
        withContent { dao.observeProgress() }.map { LessonProgress(it.completed, it.total) }

    override fun observeNote(targetId: String): Flow<String> =
        dao.observeNote(targetId).map { it.orEmpty() }

    override suspend fun saveNote(targetId: String, chapterId: String, text: String) {
        val body = text.trim().take(MAX_NOTE_LENGTH)
        if (body.isEmpty()) {
            dao.deleteNote(targetId, chapterId, now())
        } else {
            dao.saveNoteRow(NoteEntity(targetId, chapterId, body, now()))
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

    override suspend fun recordResult(record: TestRecord) = dao.addResult(record.toEntity(synced = false))

    /** Names this installation's study time, so devices never overwrite each other's. */
    private suspend fun deviceId(): String {
        val stored = settings.settings.first().deviceId
        if (stored.isNotEmpty()) return stored
        settings.update { if (it.deviceId.isEmpty()) it.copy(deviceId = UUID.randomUUID().toString()) else it }
        return settings.settings.first().deviceId
    }

    override suspend fun addStudyTime(seconds: Int) {
        if (seconds > 0) dao.addStudySeconds(dayOf(now()), deviceId(), seconds)
    }

    override fun observeResults(): Flow<List<TestRecord>> =
        dao.observeResults().map { rows -> rows.mapNotNull { it.toRecord() } }

    override fun observeStudyTime(): Flow<List<DayTime>> =
        dao.observeStudyTime().map { rows -> rows.map { DayTime(it.day, it.seconds) } }

    override fun observeCompletions(): Flow<List<Completion>> =
        dao.observeCompletions().map { rows -> rows.map { Completion(it.topicId, it.chapterId, it.completedAt) } }

    override suspend fun pendingItems(): List<StudyItem> = dao.pendingChanges().map {
        StudyItem(it.type, it.itemId, it.extra, it.body, it.deleted, it.updatedAt)
    }

    override suspend fun pendingResults(): List<TestRecord> = dao.pendingResults().mapNotNull { it.toRecord() }

    override suspend fun pendingTimes(): List<DeviceTime> =
        dao.pendingTimes().map { DeviceTime(it.day, it.deviceId, it.seconds) }

    override suspend fun markItemSynced(item: StudyItem) =
        dao.markChangeSynced(item.type, item.itemId, item.updatedAt)

    override suspend fun markResultSynced(id: String) = dao.markResultSynced(id)

    override suspend fun markTimeSynced(time: DeviceTime) =
        dao.markTimeSynced(time.day, time.deviceId, time.seconds)

    override suspend fun applyRemote(
        items: List<StudyItem>,
        results: List<TestRecord>,
        times: List<DeviceTime>,
        stillOwner: () -> Boolean,
    ) = mutex.withLock {
        // Checked under the same lock as clear(), so removed data cannot come back.
        if (stillOwner()) {
            dao.applyRemote(
                items.map {
                    StudyChangeEntity(it.type, it.itemId, it.extra, it.body, it.deleted, it.updatedAt, dirty = false)
                },
                results.map { it.toEntity(synced = true) },
                times.map { StudyTimeEntity(it.day, it.deviceId, it.seconds, synced = true) },
            )
        }
    }

    override fun observePendingChanges(): Flow<Int> = dao.observePendingCount()

    override suspend fun unsyncedCount(): Int =
        dao.pendingChanges().size + dao.pendingResults().size + dao.pendingTimes().size

    private fun now() = System.currentTimeMillis()
}
