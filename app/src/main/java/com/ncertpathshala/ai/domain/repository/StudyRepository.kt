package com.ncertpathshala.ai.domain.repository

import com.ncertpathshala.ai.domain.model.ContentLink
import com.ncertpathshala.ai.domain.model.ItemKind
import com.ncertpathshala.ai.domain.model.LastRead
import com.ncertpathshala.ai.domain.model.LessonProgress
import kotlinx.coroutines.flow.Flow

/** Data that belongs to the person using the device, not to the content. */
interface PersonalDataStore {
    /** Removes bookmarks, completion marks, notes, reading positions and results. */
    suspend fun clear()
}

/** The student's own study data. Writes throw if the database cannot be changed. */
interface StudyRepository : PersonalDataStore {
    fun observeBookmarkedIds(): Flow<Set<String>>

    /** Newest first. Bookmarks whose content no longer exists are left out. */
    fun observeBookmarks(): Flow<List<ContentLink>>

    suspend fun setBookmarked(itemId: String, kind: ItemKind, bookmarked: Boolean)

    fun observeCompletedTopicIds(): Flow<Set<String>>

    suspend fun setCompleted(topicId: String, chapterId: String, completed: Boolean)

    /** Lessons completed out of all lessons on the device. */
    fun observeProgress(): Flow<LessonProgress>

    /** Empty if there is no note. */
    fun observeNote(targetId: String): Flow<String>

    /** Saving blank text deletes the note. */
    suspend fun saveNote(targetId: String, chapterId: String, text: String)

    /** Index of the first visible list item when this screen was last read, or 0. */
    suspend fun readingPosition(itemKey: String): Int

    suspend fun saveReadingPosition(itemKey: String, chapterId: String, itemIndex: Int)

    fun observeLastRead(): Flow<LastRead?>
}
