package com.ncertpathshala.ai.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ncertpathshala.ai.core.database.PathshalaDatabase
import com.ncertpathshala.ai.core.database.StudyChangeEntity
import com.ncertpathshala.ai.data.repository.RoomExamRepository
import com.ncertpathshala.ai.data.repository.toRecord
import com.ncertpathshala.ai.domain.exam.ClockReading
import com.ncertpathshala.ai.domain.exam.MarkingScheme
import com.ncertpathshala.ai.domain.exam.TestConfig
import com.ncertpathshala.ai.domain.exam.TestKind
import com.ncertpathshala.ai.domain.exam.label
import com.ncertpathshala.ai.domain.exam.startAttempt
import com.ncertpathshala.ai.domain.model.McqQuestion
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Tests, results and sync records in the real database, across reopening it. */
@RunWith(AndroidJUnit4::class)
class ExamPersistenceTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val name = "exam-test.db"
    private lateinit var database: PathshalaDatabase
    private val exams get() = RoomExamRepository(database.examDao())
    private val now = ClockReading(1_000, 1_000, 1)

    @Before
    fun open() {
        context.deleteDatabase(name)
        database = PathshalaDatabase.build(context, name)
    }

    @After
    fun close() {
        database.close()
        context.deleteDatabase(name)
    }

    private fun reopen() {
        database.close()
        database = PathshalaDatabase.build(context, name)
    }

    private val question = McqQuestion("q", label("q"), List(4) { label("$it") }, 0, true, "c")
    private val attempt =
        startAttempt("a", TestConfig(TestKind.MOCK, 60, MarkingScheme()), listOf(question), now)

    @Test
    fun aRunningTestSurvivesAndSubmittingRecordsOneResult() = runBlocking {
        val answered = attempt.select(0, now)
        exams.save(answered)
        reopen()

        assertEquals(answered, exams.load("a"))
        assertEquals(answered, exams.observeRunning().first())
        assertEquals(0, database.studyDao().observeResults().first().size)

        val submitted = answered.submit(now)
        exams.save(submitted)
        exams.save(submitted)
        reopen()

        assertNull(exams.observeRunning().first())
        val result = database.studyDao().observeResults().first().single().toRecord()
        assertEquals(1, result?.correct)

        database.studyDao().clearPersonalData()

        assertNull(exams.load("a"))
        assertEquals(0, database.studyDao().observeResults().first().size)
    }

    @Test
    fun anOlderChangeFromTheAccountDoesNotReplaceANewerOne() = runBlocking {
        val dao = database.studyDao()
        dao.recordChange("note", "t", "c", "local", deleted = false, at = 100)

        dao.applyRemoteChange(StudyChangeEntity("note", "t", "c", "older", false, 99, dirty = false))
        assertEquals("local", dao.change("note", "t")?.body)

        dao.applyRemoteChange(StudyChangeEntity("note", "t", "c", "newer", false, 101, dirty = false))
        assertEquals("newer", dao.observeNote("t").first())
        assertEquals(0, dao.pendingChanges().size)

        dao.applyRemoteChange(StudyChangeEntity("note", "t", "c", "", true, 102, dirty = false))
        assertNull(dao.observeNote("t").first())
    }

    @Test
    fun studyTimeAddsUpAndOnlyAnUnchangedRowIsMarkedSent() = runBlocking {
        val dao = database.studyDao()
        dao.addStudySeconds("2026-12-28", "d", 30)
        dao.addStudySeconds("2026-12-28", "d", 15)
        assertEquals(45, dao.pendingTimes().single().seconds)

        dao.markTimeSynced("2026-12-28", "d", 30)
        assertEquals(1, dao.pendingTimes().size)

        dao.markTimeSynced("2026-12-28", "d", 45)
        assertEquals(0, dao.pendingTimes().size)
    }
}
