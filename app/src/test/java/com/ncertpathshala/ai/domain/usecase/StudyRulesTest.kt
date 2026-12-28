package com.ncertpathshala.ai.domain.usecase

import com.ncertpathshala.ai.domain.model.ContentSection
import com.ncertpathshala.ai.domain.model.LocalizedText
import com.ncertpathshala.ai.domain.model.McqQuestion
import com.ncertpathshala.ai.domain.model.Score
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StudyRulesTest {
    @Test
    fun completionIsRoundedDownAndIgnoresOtherChapters() {
        val topics = listOf("a", "b", "c")

        assertEquals(0, completionPercent(topics, setOf("other")))
        assertEquals(66, completionPercent(topics, setOf("a", "b", "other")))
        assertEquals(100, completionPercent(topics, topics.toSet()))
        assertEquals(0, completionPercent(emptyList(), setOf("a")))
    }

    @Test
    fun scoreSeparatesCorrectIncorrectAndUnanswered() {
        val text = LocalizedText("x", "x")
        val questions = List(3) { McqQuestion("q$it", text, List(4) { text }, correctIndex = 2, isSample = true) }

        assertEquals(Score(1, 1, 1), scoreOf(questions, intArrayOf(2, 0, -1)))
    }

    @Test
    fun readingKeysCanBeReadBack() {
        assertEquals("t1", ReadingKeys.topicId(ReadingKeys.topic("t1")))
        assertNull(ReadingKeys.sectionOf(ReadingKeys.topic("t1")))
        val key = ReadingKeys.section("c1", ContentSection.FORMULA)
        assertEquals(ContentSection.FORMULA, ReadingKeys.sectionOf(key))
        assertNull(ReadingKeys.topicId(key))
    }

    @Test
    fun textFollowsTheLanguage() {
        val text = LocalizedText("Speed", "வேகம்")

        assertEquals("வேகம்", text.forLanguage("ta"))
        assertEquals("Speed", text.forLanguage("fr"))
    }
}
