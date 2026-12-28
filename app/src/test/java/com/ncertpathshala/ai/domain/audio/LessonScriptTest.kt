package com.ncertpathshala.ai.domain.audio

import com.ncertpathshala.ai.domain.model.ContentBlock
import com.ncertpathshala.ai.domain.model.ContentSection
import com.ncertpathshala.ai.domain.model.LocalizedText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LessonScriptTest {
    private fun text(en: String, ta: String = "தமிழ் $en") = LocalizedText(en, ta)

    private fun content(answer: String = "Metre per second.", sample: Boolean = false) = LessonContent(
        title = text("Motion", "இயக்கம்"),
        isSample = sample,
        topics = emptyList(),
        sections = mapOf(
            ContentSection.ONE_LINE to listOf(ContentBlock("q", text("What is the unit?"), text(answer))),
            ContentSection.FORMULA to listOf(ContentBlock("f", text("Speed"), text("s = d ÷ t"))),
        ),
    )

    private val qa = LessonId("ch_1", AudioCategory.QA, "en")

    @Test
    fun questionsAreFollowedByTheirAnswers() {
        val script = checkNotNull(buildScript(qa, content()))

        assertEquals("Motion. Questions and answers.", script.segments.first())
        assertEquals("Question. What is the unit? Answer. Metre per second.", script.segments[1])
        assertEquals(2, script.segments.size)
    }

    @Test
    fun formulaAudioReadsOnlyFormulasInWords() {
        val script = checkNotNull(buildScript(qa.copy(category = AudioCategory.FORMULAS), content()))

        assertEquals("Speed. s equals d divided by t.", script.segments[1])
    }

    @Test
    fun tamilUsesTamilPhrasesAndSampleContentIsAnnounced() {
        val script = checkNotNull(buildScript(qa.copy(language = "ta"), content(sample = true)))

        assertTrue(script.segments.first().startsWith("இது மாதிரி"))
        assertTrue(script.segments[1].startsWith("வினா."))
    }

    @Test
    fun theHashChangesOnlyWhenTheSpeechChanges() {
        val first = checkNotNull(buildScript(qa, content())).hash

        assertEquals(first, buildScript(qa, content())?.hash)
        assertNotEquals(first, buildScript(qa, content("Kilometre per hour."))?.hash)
    }

    @Test
    fun aCategoryWithoutContentHasNoScript() {
        assertNull(buildScript(qa.copy(category = AudioCategory.FACTS), content()))
    }

    @Test
    fun longTextIsSplitWithoutLosingWords() {
        val long = List(200) { "word$it." }.joinToString(" ")

        val pieces = splitForSpeech(long, 100)

        assertTrue(pieces.all { it.length <= 100 })
        assertEquals(long, pieces.joinToString(" "))
        assertEquals(listOf("abcd", "ef"), splitForSpeech("abcdef", 4))
    }

    @Test
    fun lessonNamesRoundTripAndRejectPaths() {
        assertEquals(qa, LessonId.parse(qa.toString()))
        listOf("", "a.b", "../x.QA.en", "ch.QA.fr", "ch.NONE.en", "CH/1.QA.en").forEach {
            assertNull(it, LessonId.parse(it))
        }
    }
}
