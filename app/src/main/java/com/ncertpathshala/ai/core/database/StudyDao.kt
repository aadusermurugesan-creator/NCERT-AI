package com.ncertpathshala.ai.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

data class ProgressCount(val completed: Int, val total: Int)

data class LastReadRow(
    val itemKey: String,
    val chapterId: String,
    val classLevel: Int,
    val subjectId: String,
    val titleEn: String,
    val titleTa: String,
)

@Dao
interface StudyDao {
    @Query("SELECT itemId FROM bookmarks")
    fun observeBookmarkedIds(): Flow<List<String>>

    /** IGNORE keeps the original time and makes repeating a migration harmless. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addBookmarks(rows: List<BookmarkEntity>)

    @Query("DELETE FROM bookmarks WHERE itemId = :itemId")
    suspend fun removeBookmark(itemId: String)

    @Query(
        """
        SELECT i.itemId AS itemId, i.kind AS kind, i.chapterId AS chapterId, i.section AS section,
            s.isSample AS isSample, en.text AS titleEn, ta.text AS titleTa
        FROM bookmarks bm
        JOIN (
            SELECT id AS itemId, 'CHAPTER' AS kind, id AS chapterId, NULL AS section,
                'title' AS titleField FROM chapters
            UNION ALL SELECT id, 'TOPIC', chapterId, NULL, 'title' FROM topics
            UNION ALL SELECT id, 'NOTE', chapterId, kind, 'title' FROM summaries
            UNION ALL SELECT id, 'QUESTION', chapterId, type, 'text' FROM questions
        ) AS i ON i.itemId = bm.itemId
        JOIN chapters c ON c.id = i.chapterId
        JOIN books b ON b.id = c.bookId
        JOIN source_documents s ON s.id = b.sourceId
        JOIN translations en ON en.entityId = i.itemId AND en.field = i.titleField AND en.language = 'en'
        JOIN translations ta ON ta.entityId = i.itemId AND ta.field = i.titleField AND ta.language = 'ta'
        ORDER BY bm.createdAt DESC, bm.itemId
        """,
    )
    fun observeBookmarks(): Flow<List<LinkRow>>

    @Query("SELECT topicId FROM student_progress")
    fun observeCompletedTopicIds(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addCompletion(row: ProgressEntity)

    @Query("DELETE FROM student_progress WHERE topicId = :topicId")
    suspend fun removeCompletion(topicId: String)

    @Query(
        """
        SELECT (SELECT COUNT(*) FROM student_progress p JOIN topics t ON t.id = p.topicId) AS completed,
            (SELECT COUNT(*) FROM topics) AS total
        """,
    )
    fun observeProgress(): Flow<ProgressCount>

    @Query("SELECT body FROM notes WHERE targetId = :targetId")
    fun observeNote(targetId: String): Flow<String?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putNote(row: NoteEntity)

    @Query("DELETE FROM notes WHERE targetId = :targetId")
    suspend fun removeNote(targetId: String)

    @Query("SELECT itemIndex FROM reading_positions WHERE itemKey = :itemKey")
    suspend fun readingPosition(itemKey: String): Int?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putReadingPosition(row: ReadingPositionEntity)

    @Query(
        """
        SELECT r.itemKey AS itemKey, c.id AS chapterId, k.level AS classLevel, b.subjectId AS subjectId,
            en.text AS titleEn, ta.text AS titleTa
        FROM reading_positions r
        JOIN chapters c ON c.id = r.chapterId
        JOIN books b ON b.id = c.bookId
        JOIN classes k ON k.id = b.classId
        JOIN translations en ON en.entityId = c.id AND en.field = 'title' AND en.language = 'en'
        JOIN translations ta ON ta.entityId = c.id AND ta.field = 'title' AND ta.language = 'ta'
        ORDER BY r.updatedAt DESC
        LIMIT 1
        """,
    )
    fun observeLastRead(): Flow<LastReadRow?>

    @Query("DELETE FROM bookmarks") suspend fun clearBookmarks()
    @Query("DELETE FROM student_progress") suspend fun clearProgress()
    @Query("DELETE FROM notes") suspend fun clearNotes()
    @Query("DELETE FROM reading_positions") suspend fun clearReadingPositions()
    @Query("DELETE FROM exam_records") suspend fun clearExamRecords()

    @Query("DELETE FROM audio_positions") suspend fun clearAudioPositions()
    @Query("DELETE FROM audio_bookmarks") suspend fun clearAudioBookmarks()
    @Query("DELETE FROM playlists") suspend fun clearPlaylists()
    @Query("DELETE FROM exam_attempts") suspend fun clearExamAttempts()
    @Query("DELETE FROM test_results") suspend fun clearTestResults()
    @Query("DELETE FROM study_time") suspend fun clearStudyTime()
    @Query("DELETE FROM study_changes") suspend fun clearStudyChanges()

    @Transaction
    suspend fun clearPersonalData() {
        clearAudioPositions()
        clearAudioBookmarks()
        clearPlaylists()
        clearBookmarks()
        clearProgress()
        clearNotes()
        clearReadingPositions()
        clearExamRecords()
        clearExamAttempts()
        clearTestResults()
        clearStudyTime()
        clearStudyChanges()
    }

    /* Changes made by the student: the data and its change record are written together. */

    @Query("SELECT * FROM study_changes WHERE type = :type AND itemId = :itemId")
    suspend fun change(type: String, itemId: String): StudyChangeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putChange(row: StudyChangeEntity)

    /** Always later than the previous change, even if that came from a faster clock. */
    suspend fun recordChange(type: String, itemId: String, extra: String, body: String, deleted: Boolean, at: Long) {
        val previous = change(type, itemId)
        val time = maxOf(at, (previous?.updatedAt ?: 0L) + 1)
        putChange(StudyChangeEntity(type, itemId, extra, body, deleted, time, dirty = true))
    }

    @Transaction
    suspend fun saveBookmarks(rows: List<BookmarkEntity>) {
        addBookmarks(rows)
        rows.forEach { recordChange("bookmark", it.itemId, it.itemType, "", false, it.createdAt) }
    }

    @Transaction
    suspend fun deleteBookmark(itemId: String, kind: String, at: Long) {
        removeBookmark(itemId)
        recordChange("bookmark", itemId, kind, "", true, at)
    }

    @Transaction
    suspend fun saveCompletion(row: ProgressEntity) {
        addCompletion(row)
        recordChange("progress", row.topicId, row.chapterId, "", false, row.completedAt)
    }

    @Transaction
    suspend fun deleteCompletion(topicId: String, chapterId: String, at: Long) {
        removeCompletion(topicId)
        recordChange("progress", topicId, chapterId, "", true, at)
    }

    @Transaction
    suspend fun saveNoteRow(row: NoteEntity) {
        putNote(row)
        recordChange("note", row.targetId, row.chapterId, row.body, false, row.updatedAt)
    }

    @Transaction
    suspend fun deleteNote(targetId: String, chapterId: String, at: Long) {
        removeNote(targetId)
        recordChange("note", targetId, chapterId, "", true, at)
    }

    /* Activity. */

    @Query("SELECT * FROM student_progress")
    fun observeCompletions(): Flow<List<ProgressEntity>>

    @Query("SELECT * FROM test_results ORDER BY finishedAt DESC")
    fun observeResults(): Flow<List<TestResultEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addResult(row: TestResultEntity)

    @Query("SELECT * FROM study_time")
    fun observeStudyTime(): Flow<List<StudyTimeEntity>>

    @Query("SELECT * FROM study_time WHERE day = :day AND deviceId = :deviceId")
    suspend fun studyTime(day: String, deviceId: String): StudyTimeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putStudyTime(row: StudyTimeEntity)

    @Transaction
    suspend fun addStudySeconds(day: String, deviceId: String, seconds: Int) {
        val total = (studyTime(day, deviceId)?.seconds ?: 0) + seconds
        putStudyTime(StudyTimeEntity(day, deviceId, total.coerceAtMost(86_400), synced = false))
    }

    /* Cloud sync. */

    @Query("SELECT * FROM study_changes WHERE dirty = 1 ORDER BY updatedAt")
    suspend fun pendingChanges(): List<StudyChangeEntity>

    @Query("SELECT * FROM test_results WHERE synced = 0 ORDER BY finishedAt")
    suspend fun pendingResults(): List<TestResultEntity>

    @Query("SELECT * FROM study_time WHERE synced = 0")
    suspend fun pendingTimes(): List<StudyTimeEntity>

    @Query("UPDATE study_changes SET dirty = 0 WHERE type = :type AND itemId = :itemId AND updatedAt = :updatedAt")
    suspend fun markChangeSynced(type: String, itemId: String, updatedAt: Long)

    @Query("UPDATE test_results SET synced = 1 WHERE id = :id")
    suspend fun markResultSynced(id: String)

    @Query("UPDATE study_time SET synced = 1 WHERE day = :day AND deviceId = :deviceId AND seconds = :seconds")
    suspend fun markTimeSynced(day: String, deviceId: String, seconds: Int)

    @Query(
        """
        SELECT (SELECT COUNT(*) FROM study_changes WHERE dirty = 1) +
            (SELECT COUNT(*) FROM test_results WHERE synced = 0)
        """,
    )
    fun observePendingCount(): Flow<Int>

    /** Applies a change from the account unless this device has one as new or newer. */
    @Transaction
    suspend fun applyRemoteChange(row: StudyChangeEntity) {
        val local = change(row.type, row.itemId)
        if (local != null && local.updatedAt >= row.updatedAt) return
        when (row.type) {
            "bookmark" -> {
                removeBookmark(row.itemId)
                if (!row.deleted) addBookmarks(listOf(BookmarkEntity(row.itemId, row.extra, row.updatedAt)))
            }

            "progress" -> {
                removeCompletion(row.itemId)
                if (!row.deleted) addCompletion(ProgressEntity(row.itemId, row.extra, row.updatedAt))
            }

            "note" -> if (row.deleted) {
                removeNote(row.itemId)
            } else {
                putNote(NoteEntity(row.itemId, row.extra, row.body, row.updatedAt))
            }
        }
        putChange(row.copy(dirty = false))
    }

    @Transaction
    suspend fun applyRemote(
        changes: List<StudyChangeEntity>,
        results: List<TestResultEntity>,
        times: List<StudyTimeEntity>,
    ) {
        changes.forEach { applyRemoteChange(it) }
        results.forEach {
            addResult(it)
            markResultSynced(it.id)
        }
        times.forEach {
            val local = studyTime(it.day, it.deviceId)
            if (local == null || local.seconds < it.seconds) putStudyTime(it)
        }
    }
}

/** Examination records. Screens start using them in Phase 8. */
@Dao
interface RecordsDao {
    @Insert
    suspend fun addExamRecord(row: ExamRecordEntity)

    @Query("SELECT * FROM exam_records ORDER BY takenAt DESC")
    fun observeExamRecords(): Flow<List<ExamRecordEntity>>
}
