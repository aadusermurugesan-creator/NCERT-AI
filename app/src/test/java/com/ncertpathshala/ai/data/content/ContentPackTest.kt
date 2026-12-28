package com.ncertpathshala.ai.data.content

import com.ncertpathshala.ai.domain.model.ContentSection
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** Checks the bundled pack and the validation of the import format. */
class ContentPackTest {
    // Unit tests run from the app module folder.
    private val json = File("src/main/assets/content/sample_pack.json").readText()
    private val rows = parseContentPack(json)

    @Test
    fun theBundledPackIsMarkedAsSample() {
        assertTrue(rows.source.isSample)
        assertTrue(rows.source.title.contains("not NCERT"))
    }

    @Test
    fun everyTextExistsInBothLanguages() {
        val byLanguage = rows.translations.groupBy { it.language }
        assertEquals(setOf("en", "ta"), byLanguage.keys)
        assertEquals(
            byLanguage.getValue("en").map { it.entityId to it.field },
            byLanguage.getValue("ta").map { it.entityId to it.field },
        )
    }

    @Test
    fun oneSampleChapterHasEverySection() {
        val used = rows.summaries.filter { it.chapterId == "sample_ch_motion" }.map { it.kind } +
            rows.questions.filter { it.chapterId == "sample_ch_motion" }.map { it.type }

        assertEquals(ContentSection.entries.map { it.name }.toSet(), used.toSet())
    }

    @Test
    fun practiceAnswerKeyIsCorrect() {
        val choices = rows.questions.filter { it.type == "MCQ" }
        val correct = choices.map { question ->
            val answer = rows.answers.single { it.questionId == question.id && it.isCorrect }
            rows.translations.first { it.entityId == answer.id }.text
        }

        assertEquals(listOf("5", "3", "7"), correct)
    }

    @Test
    fun explanationsAreOptionalButNeverOneLanguageOnly() {
        assertEquals(6, rows.translations.count { it.field == "explanation" })
        val oneLanguage = json.replaceFirst(Regex("\"explanation\": \\{\\s*\"en\""), "\"explanation\": {\"xx\"")
        assertThrows(ContentFormatException::class.java) { parseContentPack(oneLanguage) }
    }

    @Test
    fun badPacksAreRejected() {
        listOf(
            "not json",
            "[]",
            json.replace("\"formatVersion\": 1", "\"formatVersion\": 2"),
            json.replace("\"classLevel\": 8", "\"classLevel\": 5"),
            json.replace("\"PHYSICS\"", "\"ASTROLOGY\""),
            json.replace("\"sample_topic_2\"", "\"sample_topic_1\""),
            json.replaceFirst("\"ta\":", "\"xx\":"),
            json.replaceFirst("\"correct\": false", "\"correct\": true"),
            json.replace("\"kind\": \"FACT\"", "\"kind\": \"SHORT\""),
        ).forEach { bad ->
            assertThrows(ContentFormatException::class.java) { parseContentPack(bad) }
        }
    }
}
