package com.ncertpathshala.ai.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** Version history: 1 = content, bookmarks and progress; 2 = notes and reading positions. */
@Database(
    version = 2,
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
    ],
)
abstract class PathshalaDatabase : RoomDatabase() {
    abstract fun contentDao(): ContentDao

    abstract fun studyDao(): StudyDao

    abstract fun recordsDao(): RecordsDao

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

        /** No destructive fallback: a missing migration must fail rather than delete data. */
        fun build(context: Context, name: String = NAME): PathshalaDatabase =
            Room.databaseBuilder(context, PathshalaDatabase::class.java, name)
                .addMigrations(MIGRATION_1_2)
                .build()
    }
}
