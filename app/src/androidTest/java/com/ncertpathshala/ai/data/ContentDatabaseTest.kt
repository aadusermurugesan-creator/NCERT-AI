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

/** The real database, bundled pack and repositories, using a separate database file. */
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
        assertEquals(3, content.observePracticeQuestions().first().size)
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
        assertEquals(LessonProgress(1, 3), study.observeProgress().first())
        assertEquals("Revise this", study.observeNote("sample_topic_1").first())
        assertEquals(2, study.readingPosition("topic:sample_topic_1"))
        assertEquals("sample_topic_1", study.observeLastRead().first()?.topicId)

        study.clear()

        assertTrue(study.observeBookmarkedIds().first().isEmpty())
        assertEquals(LessonProgress(0, 3), study.observeProgress().first())
        assertEquals("", study.observeNote("sample_topic_1").first())
    }
}
