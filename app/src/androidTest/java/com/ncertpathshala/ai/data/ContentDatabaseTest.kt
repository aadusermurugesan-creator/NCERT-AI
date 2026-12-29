package com.ncertpathshala.ai.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ncertpathshala.ai.core.database.PathshalaDatabase
import com.ncertpathshala.ai.data.content.ContentInitializer
import com.ncertpathshala.ai.data.repository.RoomContentRepository
import com.ncertpathshala.ai.data.repository.RoomCurriculumRepository
import com.ncertpathshala.ai.data.repository.RoomStudyRepository
import com.ncertpathshala.ai.domain.model.AppSettings
import com.ncertpathshala.ai.domain.model.ContentSection
import com.ncertpathshala.ai.domain.model.ItemKind
import com.ncertpathshala.ai.domain.model.LessonProgress
import com.ncertpathshala.ai.domain.model.SearchFilter
import com.ncertpathshala.ai.domain.model.Subject
import com.ncertpathshala.ai.domain.model.VisualType
import com.ncertpathshala.ai.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

private class MemorySettings(initial: AppSettings) : SettingsRepository {
    override val settings = MutableStateFlow(initial)

    override suspend fun update(transform: (AppSettings) -> AppSettings) {
        settings.value = transform(settings.value)
    }
}

/** Topics in all bundled packs: 2 in the sample and 26 in the history study aid. */
private const val TOPIC_COUNT = 29

/** The real database, bundled packs and repositories, using a separate database file. */
@RunWith(AndroidJUnit4::class)
class ContentDatabaseTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val name = "content-test.db"
    private val settings = MemorySettings(AppSettings(bookmarkedTopicIds = setOf("sample_topic_2")))
    private lateinit var database: PathshalaDatabase

    private val initializer get() = ContentInitializer(context, database.contentDao())
    private val content get() = RoomContentRepository(database.contentDao(), initializer)
    private val study get() = RoomStudyRepository(database.studyDao(), initializer, settings)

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

    @Test
    fun classesSubjectsChaptersAndTopicsLoad() = runBlocking {
        val curriculum = RoomCurriculumRepository(database.contentDao(), initializer)
            .observeCurriculum().first()
        assertEquals((6..12).toList(), curriculum.classLevels)
        assertEquals(Subject.entries.toList(), curriculum.subjectsByArea.values.flatten())

        val chapter = content.observeChapters(8, Subject.PHYSICS).first().single()
        val detail = checkNotNull(content.observeChapter(chapter.id).first())
        assertEquals(listOf("sample_topic_1", "sample_topic_2"), detail.topics.map { it.id })
        assertEquals(ContentSection.entries.toList(), detail.sections)
        assertTrue(detail.source.isSample)
    }

    @Test
    fun everySectionAndTopicCanBeRead() = runBlocking {
        ContentSection.entries.forEach { section ->
            assertTrue(section.name, content.observeSection("sample_ch_motion", section).first().isNotEmpty())
        }
        val topic = checkNotNull(content.observeTopic("sample_topic_1").first())
        assertEquals("sample_topic_2", topic.nextId)
        assertEquals("Distance and displacement", topic.title.en)
        assertEquals("தொலைவும் இடப்பெயர்ச்சியும்", topic.title.ta)
        val practice = content.observePracticeQuestions().first()
        assertEquals(3, practice.count { it.chapterId.startsWith("sample_") })
    }

    @Test
    fun timelinesAndDiagramsLoadWithTheirRows() = runBlocking {
        assertTrue(checkNotNull(content.observeChapter("wh11_c7").first()).hasVisuals)

        val visuals = content.observeVisuals("wh11_c7").first()
        val comparison = visuals.single { it.id == "wh11_c7_v1" }
        assertEquals(VisualType.COMPARISON, comparison.type)
        assertEquals(listOf("Japan", "China"), comparison.columns.map { it.en })
        assertTrue(comparison.items.all { it.cells.size == 2 })
        val timeline = visuals.first { it.type == VisualType.TIMELINE }
        assertEquals("1839-42", timeline.items.first().label?.en)
        assertTrue(content.observeVisuals("sample_ch_motion").first().isEmpty())
    }

    @Test
    fun searchWorksInBothLanguagesAndFilters() = runBlocking {
        val english = content.search("displacement", SearchFilter()).first()
        assertTrue(english.any { it.id == "sample_topic_1" })
        val tamil = content.search("வேகம்", SearchFilter(8, Subject.PHYSICS)).first()
        assertTrue(tamil.any { it.id == "sample_topic_2" })
        assertTrue(content.search("displacement", SearchFilter(classLevel = 6)).first().isEmpty())
        // A wildcard typed by the student is ordinary text.
        assertTrue(content.search("%", SearchFilter()).first().isEmpty())
    }

    @Test
    fun oldBookmarksMoveIntoTheDatabase() = runBlocking {
        assertEquals(setOf("sample_topic_2"), study.observeBookmarkedIds().first())
        assertTrue(settings.settings.value.bookmarkedTopicIds.isEmpty())
        assertEquals("sample_topic_2", study.observeBookmarks().first().single().id)
    }

    @Test
    fun studyDataSurvivesReopeningAndCanBeCleared() = runBlocking {
        study.observeProgress().first()
        study.setBookmarked("sample_motion_q1", ItemKind.QUESTION, true)
        study.setCompleted("sample_topic_1", "sample_ch_motion", true)
        study.saveNote("sample_topic_1", "sample_ch_motion", "  Revise this  ")
        study.saveReadingPosition("topic:sample_topic_1", "sample_ch_motion", 2)

        reopen()

        assertTrue("sample_motion_q1" in study.observeBookmarkedIds().first())
        assertEquals(LessonProgress(1, TOPIC_COUNT), study.observeProgress().first())
        assertEquals("Revise this", study.observeNote("sample_topic_1").first())
        assertEquals(2, study.readingPosition("topic:sample_topic_1"))
        assertEquals("sample_topic_1", study.observeLastRead().first()?.topicId)

        study.clear()

        assertTrue(study.observeBookmarkedIds().first().isEmpty())
        assertEquals(LessonProgress(0, TOPIC_COUNT), study.observeProgress().first())
        assertEquals("", study.observeNote("sample_topic_1").first())
    }
}
