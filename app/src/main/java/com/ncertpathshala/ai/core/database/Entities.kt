package com.ncertpathshala.ai.core.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/*
 * Content hierarchy: class + subject -> book -> chapter -> topic -> concept.
 * Text lives in `translations`, keyed by the stable ID of the row it belongs to.
 * Student data refers to content by ID without foreign keys, so it survives when
 * a newer content pack replaces the rows.
 * Any change here needs a new database version and a migration.
 */

@Entity(tableName = "classes", indices = [Index(value = ["level"], unique = true)])
data class ClassEntity(@PrimaryKey val id: String, val level: Int)

@Entity(tableName = "subjects")
data class SubjectEntity(@PrimaryKey val id: String, val area: String, val position: Int)

@Entity(tableName = "content_packs")
data class ContentPackEntity(@PrimaryKey val id: String, val version: Int)

@Entity(tableName = "source_documents")
data class SourceDocumentEntity(
    @PrimaryKey val id: String,
    val title: String,
    val publisher: String,
    val edition: String,
    val license: String,
    val isSample: Boolean,
)

@Entity(
    tableName = "books",
    foreignKeys = [
        ForeignKey(
            entity = SourceDocumentEntity::class,
            parentColumns = ["id"],
            childColumns = ["sourceId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["classId", "subjectId"]), Index(value = ["sourceId"])],
)
data class BookEntity(
    @PrimaryKey val id: String,
    val classId: String,
    val subjectId: String,
    val sourceId: String,
    val version: Int,
)

@Entity(
    tableName = "chapters",
    foreignKeys = [
        ForeignKey(
            entity = BookEntity::class,
            parentColumns = ["id"],
            childColumns = ["bookId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["bookId"])],
)
data class ChapterEntity(
    @PrimaryKey val id: String,
    val bookId: String,
    val number: Int,
    val sourceRef: String,
    val version: Int,
)

@Entity(
    tableName = "topics",
    foreignKeys = [
        ForeignKey(
            entity = ChapterEntity::class,
            parentColumns = ["id"],
            childColumns = ["chapterId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["chapterId"])],
)
data class TopicEntity(@PrimaryKey val id: String, val chapterId: String, val position: Int)

@Entity(
    tableName = "concepts",
    foreignKeys = [
        ForeignKey(
            entity = TopicEntity::class,
            parentColumns = ["id"],
            childColumns = ["topicId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["topicId"])],
)
data class ConceptEntity(@PrimaryKey val id: String, val topicId: String, val position: Int)

/** Chapter notes: summary, facts, definitions, formulas and so on, told apart by [kind]. */
@Entity(
    tableName = "summaries",
    foreignKeys = [
        ForeignKey(
            entity = ChapterEntity::class,
            parentColumns = ["id"],
            childColumns = ["chapterId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["chapterId", "kind"])],
)
data class SummaryEntity(@PrimaryKey val id: String, val chapterId: String, val kind: String, val position: Int)

@Entity(
    tableName = "questions",
    foreignKeys = [
        ForeignKey(
            entity = ChapterEntity::class,
            parentColumns = ["id"],
            childColumns = ["chapterId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["chapterId", "type"]), Index(value = ["type"])],
)
data class QuestionEntity(@PrimaryKey val id: String, val chapterId: String, val type: String, val position: Int)

@Entity(
    tableName = "answers",
    foreignKeys = [
        ForeignKey(
            entity = QuestionEntity::class,
            parentColumns = ["id"],
            childColumns = ["questionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["questionId"])],
)
data class AnswerEntity(
    @PrimaryKey val id: String,
    val questionId: String,
    val position: Int,
    val isCorrect: Boolean,
)

/* Added in database version 5. */

/** A timeline or diagram of a chapter; [type] is a `VisualType` name. */
@Entity(
    tableName = "visuals",
    foreignKeys = [
        ForeignKey(
            entity = ChapterEntity::class,
            parentColumns = ["id"],
            childColumns = ["chapterId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["chapterId"])],
)
data class VisualEntity(@PrimaryKey val id: String, val chapterId: String, val type: String, val position: Int)

/** An entry, column or cell of a visual. [parentId] is the row that a cell belongs to. */
@Entity(
    tableName = "visual_items",
    foreignKeys = [
        ForeignKey(
            entity = VisualEntity::class,
            parentColumns = ["id"],
            childColumns = ["visualId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["visualId"])],
)
data class VisualItemEntity(
    @PrimaryKey val id: String,
    val visualId: String,
    val parentId: String?,
    val role: String,
    val position: Int,
)

@Entity(
    tableName = "translations",
    primaryKeys = ["entityId", "field", "language"],
    indices = [Index(value = ["packId"])],
)
data class TranslationEntity(
    val entityId: String,
    val field: String,
    val language: String,
    val text: String,
    val packId: String,
)

@Entity(tableName = "bookmarks", indices = [Index(value = ["createdAt"])])
data class BookmarkEntity(@PrimaryKey val itemId: String, val itemType: String, val createdAt: Long)

/** One row per completed topic. */
@Entity(tableName = "student_progress", indices = [Index(value = ["chapterId"])])
data class ProgressEntity(@PrimaryKey val topicId: String, val chapterId: String, val completedAt: Long)

/**
 * A generated audio lesson. No foreign key to chapters: a new content pack replaces
 * them, and the record is needed to regenerate the audio afterwards.
 */
@Entity(tableName = "audio_lessons", indices = [Index(value = ["chapterId"])])
data class AudioLessonEntity(
    @PrimaryKey val id: String,
    val chapterId: String,
    val language: String,
    val contentHash: String,
)

@Entity(
    tableName = "downloads",
    foreignKeys = [
        ForeignKey(
            entity = AudioLessonEntity::class,
            parentColumns = ["id"],
            childColumns = ["audioLessonId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["audioLessonId"])],
)
data class DownloadEntity(
    @PrimaryKey val id: String,
    val audioLessonId: String,
    val status: String,
    val filePath: String?,
    val updatedAt: Long,
)

/** Filled from Phase 8, when real examinations exist. */
@Entity(tableName = "exam_records")
data class ExamRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val exam: String,
    val takenAt: Long,
    val correct: Int,
    val incorrect: Int,
    val unanswered: Int,
)

/* Added in database version 2. */

/** The student's own note on a topic or chapter. */
@Entity(tableName = "notes", indices = [Index(value = ["chapterId"])])
data class NoteEntity(@PrimaryKey val targetId: String, val chapterId: String, val body: String, val updatedAt: Long)

@Entity(tableName = "reading_positions", indices = [Index(value = ["updatedAt"])])
data class ReadingPositionEntity(
    @PrimaryKey val itemKey: String,
    val chapterId: String,
    val itemIndex: Int,
    val updatedAt: Long,
)

/* Added in database version 3. */

/** Where listening to a lesson stopped. */
@Entity(tableName = "audio_positions")
data class AudioPositionEntity(
    @PrimaryKey val lessonId: String,
    val itemIndex: Int,
    val positionMs: Long,
    val updatedAt: Long,
)

@Entity(tableName = "audio_bookmarks")
data class AudioBookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val lessonId: String,
    val itemIndex: Int,
    val positionMs: Long,
    val createdAt: Long,
)

@Entity(tableName = "playlists")
data class PlaylistEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, val name: String)

@Entity(
    tableName = "playlist_items",
    primaryKeys = ["playlistId", "lessonId"],
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class PlaylistItemEntity(val playlistId: Long, val lessonId: String, val position: Int)

/* Added in database version 4. */

/** A timed test with its questions and answers, so it survives the process ending. */
@Entity(tableName = "exam_attempts")
data class ExamAttemptEntity(
    @PrimaryKey val id: String,
    val payload: String,
    val startedAt: Long,
    val submittedAt: Long?,
)

/** One finished quiz or test. */
@Entity(tableName = "test_results", indices = [Index(value = ["finishedAt"])])
data class TestResultEntity(
    @PrimaryKey val id: String,
    val kind: String,
    val labelEn: String,
    val labelTa: String,
    val subjectId: String,
    val finishedAt: Long,
    val correct: Int,
    val incorrect: Int,
    val unanswered: Int,
    val score: Double,
    val maxScore: Double,
    val chapters: String,
    val synced: Boolean,
)

/** Seconds on study screens per day and device. */
@Entity(tableName = "study_time", primaryKeys = ["day", "deviceId"])
data class StudyTimeEntity(val day: String, val deviceId: String, val seconds: Int, val synced: Boolean)

/** The latest change to a bookmark, completion or note, kept for cloud sync. */
@Entity(tableName = "study_changes", primaryKeys = ["type", "itemId"])
data class StudyChangeEntity(
    val type: String,
    val itemId: String,
    val extra: String,
    val body: String,
    val deleted: Boolean,
    val updatedAt: Long,
    val dirty: Boolean,
)
