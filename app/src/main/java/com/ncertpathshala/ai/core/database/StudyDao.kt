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

    @Transaction
    suspend fun clearPersonalData() {
        clearBookmarks()
        clearProgress()
        clearNotes()
        clearReadingPositions()
        clearExamRecords()
    }
}

/** Audio, download and examination records. Screens start using them in Phases 7 and 8. */
@Dao
interface RecordsDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putAudioLesson(row: AudioLessonEntity)

    @Query("SELECT * FROM audio_lessons WHERE chapterId = :chapterId ORDER BY id")
    fun observeAudioLessons(chapterId: String): Flow<List<AudioLessonEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putDownload(row: DownloadEntity)

    @Query("SELECT * FROM downloads ORDER BY updatedAt DESC")
    fun observeDownloads(): Flow<List<DownloadEntity>>

    @Insert
    suspend fun addExamRecord(row: ExamRecordEntity)

    @Query("SELECT * FROM exam_records ORDER BY takenAt DESC")
    fun observeExamRecords(): Flow<List<ExamRecordEntity>>
}
