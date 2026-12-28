package com.ncertpathshala.ai.data.audio

import com.ncertpathshala.ai.domain.audio.AudioCategory
import com.ncertpathshala.ai.domain.audio.LessonId
import com.ncertpathshala.ai.domain.audio.LessonScript
import java.io.File
import java.io.IOException
import java.nio.file.Files
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioLibraryTest {
    private val root: File = Files.createTempDirectory("audio").toFile()
    private val id = LessonId("ch_1", AudioCategory.NOTES, "ta")
    private var segments: List<String>? = listOf("one", "two")
    private var failOn: String? = null
    private val spoken = mutableListOf<String>()
    private val stored = mutableMapOf<LessonId, LessonRecord>()

    private val synthesizer = object : SpeechSynthesizer {
        override suspend fun synthesize(language: String, text: String, file: File) {
            if (text == failOn) throw IOException("interrupted")
            spoken += text
            file.writeText(text)
        }
    }
    private val records = object : LessonRecords {
        override suspend fun put(record: LessonRecord) {
            stored[record.id] = record
        }

        override suspend fun all() = stored.values.toList()

        override suspend fun delete(id: LessonId) {
            stored.remove(id)
        }
    }
    private val scripts = LessonScripts { lesson -> segments?.let { LessonScript(lesson, "Title", it) } }
    private val library = AudioLibrary(root, synthesizer, records, scripts, Dispatchers.Unconfined)

    @After
    fun delete() {
        root.deleteRecursively()
    }

    private fun folders() = File(root, id.toString()).list().orEmpty().toList()

    @Test
    fun audioIsMadeOnceAndThenReused() = runBlocking {
        val first = library.prepare(id)
        val second = library.prepare(id)

        assertEquals(listOf("one", "two"), first.files.map { it.readText() })
        assertEquals(first.files, second.files)
        assertEquals(listOf("one", "two"), spoken)
        assertEquals(DownloadStatus.READY, stored.getValue(id).status)
    }

    @Test
    fun changedContentReplacesTheAudio() = runBlocking {
        val old = library.prepare(id)
        segments = listOf("new")

        library.refresh()

        assertEquals(listOf("one", "two", "new"), spoken)
        assertEquals(1, folders().size)
        assertTrue(old.files.none { it.exists() })
    }

    @Test
    fun aFailedDownloadLeavesNoPartialFilesAndCanBeRetried() = runBlocking {
        failOn = "two"
        assertThrows(IOException::class.java) { runBlocking { library.prepare(id) } }
        assertEquals(DownloadStatus.FAILED, stored.getValue(id).status)
        assertEquals(emptyList<String>(), folders())

        failOn = null
        library.prepare(id)

        assertEquals(DownloadStatus.READY, stored.getValue(id).status)
    }

    @Test
    fun aDownloadInterruptedByTheProcessEndingIsMarkedFailed() = runBlocking {
        stored[id] = LessonRecord(id, "abc", DownloadStatus.GENERATING)
        File(root, "$id/abc.part").mkdirs()

        library.refresh()

        assertEquals(DownloadStatus.FAILED, stored.getValue(id).status)
        assertEquals(emptyList<String>(), folders())
    }

    @Test
    fun removedContentAndDeletedLessonsLoseTheirFiles() = runBlocking {
        library.prepare(id)
        segments = null
        library.refresh()
        assertTrue(stored.isEmpty())
        assertTrue(!File(root, id.toString()).exists())
        assertThrows(NoLessonContentException::class.java) { runBlocking { library.prepare(id) } }

        segments = listOf("one")
        library.prepare(id)
        library.delete(id)
        assertTrue(stored.isEmpty())
        assertTrue(!File(root, id.toString()).exists())
    }
}
