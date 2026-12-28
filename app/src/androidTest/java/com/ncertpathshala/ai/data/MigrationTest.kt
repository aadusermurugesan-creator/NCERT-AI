package com.ncertpathshala.ai.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ncertpathshala.ai.core.database.NoteEntity
import com.ncertpathshala.ai.core.database.PathshalaDatabase
import com.ncertpathshala.ai.core.database.PlaylistEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Creates a version 1 database and opens it with the current code. Room compares every
 * table with the entities after migrating and throws if anything differs.
 */
@RunWith(AndroidJUnit4::class)
class MigrationTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val name = "migration-test.db"

    @Before
    fun createVersionOne() {
        context.deleteDatabase(name)
        context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null).use { db: SQLiteDatabase ->
            VERSION_1_SCHEMA.forEach(db::execSQL)
            db.execSQL("INSERT INTO bookmarks (itemId, itemType, createdAt) VALUES ('t1', 'TOPIC', 5)")
            db.execSQL("INSERT INTO student_progress (topicId, chapterId, completedAt) VALUES ('t1', 'c1', 6)")
            db.version = 1
        }
    }

    @After
    fun delete() {
        context.deleteDatabase(name)
    }

    @Test
    fun migratingFromOneKeepsDataAndAddsTheNewTables() = runBlocking {
        val database = PathshalaDatabase.build(context, name)
        try {
            val dao = database.studyDao()

            assertEquals(listOf("t1"), dao.observeBookmarkedIds().first())
            assertEquals(listOf("t1"), dao.observeCompletedTopicIds().first())
            dao.putNote(NoteEntity("t1", "c1", "note", 7))
            assertEquals("note", dao.observeNote("t1").first())
            val audio = database.audioDao()
            val playlist = audio.addPlaylist(PlaylistEntity(name = "Revision"))
            audio.addToPlaylist(playlist, "c1.NOTES.en")
            audio.addToPlaylist(playlist, "c1.NOTES.en")
            assertEquals(1, audio.observePlaylistItems().first().size)
            audio.removePlaylist(playlist)
            assertEquals(emptyList<Any>(), audio.observePlaylistItems().first())
            assertEquals(5, database.openHelper.readableDatabase.version)
            // The tables added in version 5 exist and are empty until a pack is imported.
            assertEquals(0, database.contentDao().observeVisualCount("c1").first())
            // Data from before cloud sync is queued for upload (the note was added above).
            val queued = dao.pendingChanges().map { it.type to it.itemId }.toSet()
            assertEquals(setOf("bookmark" to "t1", "progress" to "t1"), queued)
        } finally {
            database.close()
        }
    }
}
