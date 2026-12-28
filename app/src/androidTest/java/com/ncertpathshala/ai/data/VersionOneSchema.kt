package com.ncertpathshala.ai.data

/**
 * The statements of database version 1, frozen for the migration test.
 * Do not update these when entities change.
 */
internal val VERSION_1_SCHEMA = listOf(
    "CREATE TABLE IF NOT EXISTS `classes` (`id` TEXT NOT NULL, `level` INTEGER NOT NULL, PRIMARY " +
        "KEY(`id`))",
    "CREATE UNIQUE INDEX IF NOT EXISTS `index_classes_level` ON `classes` (`level`)",
    "CREATE TABLE IF NOT EXISTS `subjects` (`id` TEXT NOT NULL, `area` TEXT NOT NULL, `position` " +
        "INTEGER NOT NULL, PRIMARY KEY(`id`))",
    "CREATE TABLE IF NOT EXISTS `content_packs` (`id` TEXT NOT NULL, `version` INTEGER NOT NULL, " +
        "PRIMARY KEY(`id`))",
    "CREATE TABLE IF NOT EXISTS `source_documents` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, " +
        "`publisher` TEXT NOT NULL, `edition` TEXT NOT NULL, `license` TEXT NOT NULL, `isSample` " +
        "INTEGER NOT NULL, PRIMARY KEY(`id`))",
    "CREATE TABLE IF NOT EXISTS `books` (`id` TEXT NOT NULL, `classId` TEXT NOT NULL, " +
        "`subjectId` TEXT NOT NULL, `sourceId` TEXT NOT NULL, `version` INTEGER NOT NULL, PRIMARY " +
        "KEY(`id`), FOREIGN KEY(`sourceId`) REFERENCES `source_documents`(`id`) ON UPDATE NO ACTION " +
        "ON DELETE CASCADE)",
    "CREATE INDEX IF NOT EXISTS `index_books_classId_subjectId` ON `books` (`classId`, " +
        "`subjectId`)",
    "CREATE INDEX IF NOT EXISTS `index_books_sourceId` ON `books` (`sourceId`)",
    "CREATE TABLE IF NOT EXISTS `chapters` (`id` TEXT NOT NULL, `bookId` TEXT NOT NULL, `number` " +
        "INTEGER NOT NULL, `sourceRef` TEXT NOT NULL, `version` INTEGER NOT NULL, PRIMARY KEY(`id`), " +
        "FOREIGN KEY(`bookId`) REFERENCES `books`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)",
    "CREATE INDEX IF NOT EXISTS `index_chapters_bookId` ON `chapters` (`bookId`)",
    "CREATE TABLE IF NOT EXISTS `topics` (`id` TEXT NOT NULL, `chapterId` TEXT NOT NULL, " +
        "`position` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`chapterId`) REFERENCES " +
        "`chapters`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)",
    "CREATE INDEX IF NOT EXISTS `index_topics_chapterId` ON `topics` (`chapterId`)",
    "CREATE TABLE IF NOT EXISTS `concepts` (`id` TEXT NOT NULL, `topicId` TEXT NOT NULL, " +
        "`position` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`topicId`) REFERENCES " +
        "`topics`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)",
    "CREATE INDEX IF NOT EXISTS `index_concepts_topicId` ON `concepts` (`topicId`)",
    "CREATE TABLE IF NOT EXISTS `summaries` (`id` TEXT NOT NULL, `chapterId` TEXT NOT NULL, " +
        "`kind` TEXT NOT NULL, `position` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN " +
        "KEY(`chapterId`) REFERENCES `chapters`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)",
    "CREATE INDEX IF NOT EXISTS `index_summaries_chapterId_kind` ON `summaries` (`chapterId`, " +
        "`kind`)",
    "CREATE TABLE IF NOT EXISTS `questions` (`id` TEXT NOT NULL, `chapterId` TEXT NOT NULL, " +
        "`type` TEXT NOT NULL, `position` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN " +
        "KEY(`chapterId`) REFERENCES `chapters`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)",
    "CREATE INDEX IF NOT EXISTS `index_questions_chapterId_type` ON `questions` (`chapterId`, " +
        "`type`)",
    "CREATE INDEX IF NOT EXISTS `index_questions_type` ON `questions` (`type`)",
    "CREATE TABLE IF NOT EXISTS `answers` (`id` TEXT NOT NULL, `questionId` TEXT NOT NULL, " +
        "`position` INTEGER NOT NULL, `isCorrect` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN " +
        "KEY(`questionId`) REFERENCES `questions`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)",
    "CREATE INDEX IF NOT EXISTS `index_answers_questionId` ON `answers` (`questionId`)",
    "CREATE TABLE IF NOT EXISTS `translations` (`entityId` TEXT NOT NULL, `field` TEXT NOT NULL, " +
        "`language` TEXT NOT NULL, `text` TEXT NOT NULL, `packId` TEXT NOT NULL, PRIMARY " +
        "KEY(`entityId`, `field`, `language`))",
    "CREATE INDEX IF NOT EXISTS `index_translations_packId` ON `translations` (`packId`)",
    "CREATE TABLE IF NOT EXISTS `bookmarks` (`itemId` TEXT NOT NULL, `itemType` TEXT NOT NULL, " +
        "`createdAt` INTEGER NOT NULL, PRIMARY KEY(`itemId`))",
    "CREATE INDEX IF NOT EXISTS `index_bookmarks_createdAt` ON `bookmarks` (`createdAt`)",
    "CREATE TABLE IF NOT EXISTS `student_progress` (`topicId` TEXT NOT NULL, `chapterId` TEXT " +
        "NOT NULL, `completedAt` INTEGER NOT NULL, PRIMARY KEY(`topicId`))",
    "CREATE INDEX IF NOT EXISTS `index_student_progress_chapterId` ON `student_progress` " +
        "(`chapterId`)",
    "CREATE TABLE IF NOT EXISTS `audio_lessons` (`id` TEXT NOT NULL, `chapterId` TEXT NOT NULL, " +
        "`language` TEXT NOT NULL, `contentVersion` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN " +
        "KEY(`chapterId`) REFERENCES `chapters`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)",
    "CREATE INDEX IF NOT EXISTS `index_audio_lessons_chapterId` ON `audio_lessons` (`chapterId`)",
    "CREATE TABLE IF NOT EXISTS `downloads` (`id` TEXT NOT NULL, `audioLessonId` TEXT NOT NULL, " +
        "`status` TEXT NOT NULL, `filePath` TEXT, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`id`), " +
        "FOREIGN KEY(`audioLessonId`) REFERENCES `audio_lessons`(`id`) ON UPDATE NO ACTION ON DELETE " +
        "CASCADE)",
    "CREATE INDEX IF NOT EXISTS `index_downloads_audioLessonId` ON `downloads` (`audioLessonId`)",
    "CREATE TABLE IF NOT EXISTS `exam_records` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
        "`exam` TEXT NOT NULL, `takenAt` INTEGER NOT NULL, `correct` INTEGER NOT NULL, `incorrect` " +
        "INTEGER NOT NULL, `unanswered` INTEGER NOT NULL)",
)
