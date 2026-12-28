package com.ncertpathshala.ai.domain.sync

import com.ncertpathshala.ai.domain.analytics.ChapterScore
import com.ncertpathshala.ai.domain.analytics.TestRecord
import com.ncertpathshala.ai.domain.exam.TestKind
import com.ncertpathshala.ai.domain.exam.label
import java.io.IOException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakeLocal : LocalStudyData {
    val items = mutableListOf<StudyItem>()
    val results = mutableListOf<TestRecord>()
    val times = mutableListOf<DeviceTime>()
    val applied = mutableListOf<StudyItem>()

    override suspend fun pendingItems() = items.toList()
    override suspend fun pendingResults() = results.toList()
    override suspend fun pendingTimes() = times.toList()
    override suspend fun markItemSynced(item: StudyItem) {
        items.remove(item)
    }

    override suspend fun markResultSynced(id: String) {
        results.removeAll { it.id == id }
    }

    override suspend fun markTimeSynced(time: DeviceTime) {
        times.remove(time)
    }

    override suspend fun applyRemote(
        items: List<StudyItem>,
        results: List<TestRecord>,
        times: List<DeviceTime>,
        stillOwner: () -> Boolean,
    ) {
        if (stillOwner()) applied.addAll(items)
    }

    override fun observePendingChanges() = MutableStateFlow(items.size + results.size)
    override suspend fun unsyncedCount() = items.size + results.size + times.size
}

private class FakeCloud : CloudStudyStore {
    val documents = mutableMapOf<String, Map<String, Any?>>()
    var offline = false
    var hangs = false
    var refused = emptySet<String>()

    override suspend fun list(uid: String, collection: String): List<Map<String, Any?>> {
        if (offline) throw IOException("offline")
        return documents.filterKeys { it.startsWith("$uid/$collection/") }.values.toList()
    }

    override suspend fun write(uid: String, collection: String, id: String, fields: Map<String, Any>) {
        // Firestore does not answer a write until the server has it.
        if (hangs) awaitCancellation()
        if (id in refused) throw IOException("refused")
        documents["$uid/$collection/$id"] = fields
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class StudySyncTest {
    private val local = FakeLocal()
    private val cloud = FakeCloud()
    private var uid: String? = "alice"
    private val sync = StudySync(local, cloud) { uid }

    private val note = StudyItem(StudyItem.NOTE, "t1", "c1", "remember", false, 10)
    private val result = TestRecord(
        "r1", TestKind.MOCK, label("Paper"), "", 5, 2, 1, 0, 1.5, 3.0,
        listOf(ChapterScore("c1", "PHYSICS", 2, 1)),
    )
    private val time = DeviceTime("2026-12-28", "device", 60)

    private fun queue() {
        local.items.add(note)
        local.results.add(result)
        local.times.add(time)
    }

    @Test
    fun pendingDataGoesUnderTheStudentsOwnDocuments() = runTest {
        queue()

        assertTrue(sync.sync("alice", pull = false))

        assertEquals(
            setOf("alice/study/note_t1", "alice/results/r1", "alice/studyTime/2026-12-28_device"),
            cloud.documents.keys,
        )
        assertEquals(0, local.unsyncedCount())
    }

    @Test
    fun whileOfflineEverythingStaysPendingAndGoesOutLater() = runTest {
        queue()
        cloud.hangs = true

        assertFalse(sync.sync("alice", pull = false))
        assertEquals(3, local.unsyncedCount())

        cloud.hangs = false
        assertTrue(sync.sync("alice", pull = false))
        assertEquals(0, local.unsyncedCount())
    }

    @Test
    fun aRefusedWriteStaysPendingAndTheRestAreSent() = runTest {
        queue()
        cloud.refused = setOf("note_t1")

        assertFalse(sync.sync("alice", pull = false))

        assertEquals(listOf(note), local.items)
        assertTrue(local.results.isEmpty() && local.times.isEmpty())
    }

    @Test
    fun nothingIsSentOnceTheAccountHasChanged() = runTest {
        queue()
        uid = "bob"

        assertFalse(sync.sync("alice", pull = false))

        assertTrue(cloud.documents.isEmpty())
    }

    @Test
    fun serverDataIsReadForTheSignedInStudentOnly() = runTest {
        cloud.documents["alice/study/note_t1"] = note.toDocument()
        cloud.documents["bob/study/note_t2"] = note.copy(itemId = "t2").toDocument()

        sync.sync("alice", pull = true)

        assertEquals(listOf(note), local.applied)
    }

    @Test
    fun aFailedReadSendsNothing() = runTest {
        queue()
        cloud.offline = true

        assertFalse(sync.sync("alice", pull = true))

        assertEquals(3, local.unsyncedCount())
    }

    @Test
    fun documentsKeepEveryValue() {
        assertEquals(note, itemFromDocument(note.toDocument()))
        assertEquals(result, resultFromDocument(result.toDocument()))
        assertEquals(time, timeFromDocument(time.toDocument()))
        assertEquals(null, itemFromDocument(mapOf("type" to "admin")))
    }
}
