package com.ncertpathshala.ai.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Version history: 1 = content, bookmarks and progress; 2 = notes and reading positions;
 * 3 = audio lessons without a chapter key, listening positions, audio bookmarks and playlists;
 * 4 = test attempts, results, study time and the change log used for cloud sync;
 * 5 = chapter timelines and diagrams.
 */
@Database(
    version = 5,
    exportSchema = true,
    entities = [
        ClassEntity::class,
        SubjectEntity::class,
        ContentPackEntity::class,
        SourceDocumentEntity::class,
        BookEntity::class,
        ChapterEntity::class,
        TopicEntity::class,
        ConceptEntity::class,
        SummaryEntity::class,
        QuestionEntity::class,
        AnswerEntity::class,
        TranslationEntity::class,
        BookmarkEntity::class,
        ProgressEntity::class,
        AudioLessonEntity::class,
        DownloadEntity::class,
        ExamRecordEntity::class,
        NoteEntity::class,
        ReadingPositionEntity::class,
        AudioPositionEntity::class,
        AudioBookmarkEntity::class,
        PlaylistEntity::class,
        PlaylistItemEntity::class,
        ExamAttemptEntity::class,
        TestResultEntity::class,
        StudyTimeEntity::class,
        StudyChangeEntity::class,
        VisualEntity::class,
        VisualItemEntity::class,
    ],
)
abstract class PathshalaDatabase : RoomDatabase() {
    abstract fun contentDao(): ContentDao

    abstract fun studyDao(): StudyDao

    abstract fun recordsDao(): RecordsDao

    abstract fun audioDao(): AudioDao

    abstract fun examDao(): ExamDao

    companion object {
        const val NAME = "pathshala.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `notes` (`targetId` TEXT NOT NULL, `chapterId` TEXT NOT NULL, " +
                        "`body` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`targetId`))",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_notes_chapterId` ON `notes` (`chapterId`)")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `reading_positions` (`itemKey` TEXT NOT NULL, " +
                        "`chapterId` TEXT NOT NULL, `itemIndex` INTEGER NOT NULL, " +
                        "`updatedAt` INTEGER NOT NULL, PRIMARY KEY(`itemKey`))",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_reading_positions_updatedAt` " +
                        "ON `reading_positions` (`updatedAt`)",
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Versions 1 and 2 never wrote to the two audio tables, so nothing is lost.
                db.execSQL(
                    "DROP TABLE IF EXISTS `downloads`",
                )
                db.execSQL(
                    "DROP TABLE IF EXISTS `audio_lessons`",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `audio_lessons` (`id` TEXT NOT NULL, `chapterId` TEXT NOT NULL, `language` TEXT NOT NULL, `contentHash` TEXT NOT NULL, PRIMARY KEY(`id`))",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_audio_lessons_chapterId` ON `audio_lessons` (`chapterId`)",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `downloads` (`id` TEXT NOT NULL, `audioLessonId` TEXT NOT NULL, `status` TEXT NOT NULL, `filePath` TEXT, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`audioLessonId`) REFERENCES `audio_lessons`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_downloads_audioLessonId` ON `downloads` (`audioLessonId`)",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `audio_positions` (`lessonId` TEXT NOT NULL, `itemIndex` INTEGER NOT NULL, `positionMs` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`lessonId`))",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `audio_bookmarks` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `lessonId` TEXT NOT NULL, `itemIndex` INTEGER NOT NULL, `positionMs` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL)",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `playlists` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL)",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `playlist_items` (`playlistId` INTEGER NOT NULL, `lessonId` TEXT NOT NULL, `position` INTEGER NOT NULL, PRIMARY KEY(`playlistId`, `lessonId`), FOREIGN KEY(`playlistId`) REFERENCES `playlists`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `exam_attempts` (`id` TEXT NOT NULL, `payload` TEXT NOT NULL, " +
                        "`startedAt` INTEGER NOT NULL, `submittedAt` INTEGER, PRIMARY KEY(`id`))",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `test_results` (`id` TEXT NOT NULL, `kind` TEXT NOT NULL, " +
                        "`labelEn` TEXT NOT NULL, `labelTa` TEXT NOT NULL, `subjectId` TEXT NOT NULL, " +
                        "`finishedAt` INTEGER NOT NULL, `correct` INTEGER NOT NULL, " +
                        "`incorrect` INTEGER NOT NULL, `unanswered` INTEGER NOT NULL, `score` REAL NOT NULL, " +
                        "`maxScore` REAL NOT NULL, `chapters` TEXT NOT NULL, `synced` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`id`))",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_test_results_finishedAt` ON `test_results` (`finishedAt`)",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `study_time` (`day` TEXT NOT NULL, `deviceId` TEXT NOT NULL, " +
                        "`seconds` INTEGER NOT NULL, `synced` INTEGER NOT NULL, PRIMARY KEY(`day`, `deviceId`))",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `study_changes` (`type` TEXT NOT NULL, `itemId` TEXT NOT NULL, " +
                        "`extra` TEXT NOT NULL, `body` TEXT NOT NULL, `deleted` INTEGER NOT NULL, " +
                        "`updatedAt` INTEGER NOT NULL, `dirty` INTEGER NOT NULL, PRIMARY KEY(`type`, `itemId`))",
                )
                // Data saved before this version still has to reach the account.
                db.execSQL(
                    "INSERT INTO study_changes SELECT 'bookmark', itemId, itemType, '', 0, createdAt, 1 " +
                        "FROM bookmarks",
                )
                db.execSQL(
                    "INSERT INTO study_changes SELECT 'progress', topicId, chapterId, '', 0, completedAt, 1 " +
                        "FROM student_progress",
                )
                db.execSQL(
                    "INSERT INTO study_changes SELECT 'note', targetId, chapterId, body, 0, updatedAt, 1 " +
                        "FROM notes",
                )
            }
        }

        /** The new tables are content only; the next pack import fills them. */
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `visuals` (`id` TEXT NOT NULL, `chapterId` TEXT NOT NULL, " +
                        "`type` TEXT NOT NULL, `position` INTEGER NOT NULL, PRIMARY KEY(`id`), " +
                        "FOREIGN KEY(`chapterId`) REFERENCES `chapters`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE CASCADE )",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_visuals_chapterId` ON `visuals` (`chapterId`)")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `visual_items` (`id` TEXT NOT NULL, `visualId` TEXT NOT NULL, " +
                        "`parentId` TEXT, `role` TEXT NOT NULL, `position` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`id`), FOREIGN KEY(`visualId`) REFERENCES `visuals`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE CASCADE )",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_visual_items_visualId` ON `visual_items` (`visualId`)",
                )
            }
        }

        /** No destructive fallback: a missing migration must fail rather than delete data. */
        fun build(context: Context, name: String = NAME): PathshalaDatabase =
            Room.databaseBuilder(context, PathshalaDatabase::class.java, name)
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                .build()
    }
}
