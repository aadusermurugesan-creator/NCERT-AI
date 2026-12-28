package com.ncertpathshala.ai.data.content

import com.ncertpathshala.ai.core.database.ContentRows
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

    private val historyJson = File("src/main/assets/content/history11_pack.json").readText()
    private val history = parseContentPack(historyJson)

    @Test
    fun theHistoryStudyAidIsLabelledAsUnreviewedAndNotNcertText() {
        assertTrue(history.source.isSample)
        assertTrue(history.source.license.contains("not NCERT text; not yet reviewed by a subject expert"))
    }

    @Test
    fun everyHistoryChapterHasQuestionsAndVisuals() {
        assertEquals((1..7).toList(), history.chapters.map { it.number })
        history.chapters.forEach { chapter ->
            val questions = history.questions.filter { it.chapterId == chapter.id }
            val visuals = history.visuals.filter { it.chapterId == chapter.id }
            // The floor is the smallest chapter, so losing a chapter's section content fails here.
            assertTrue(chapter.id, questions.count { it.type == "MCQ" } >= 20)
            assertTrue(chapter.id, questions.count { it.type == "SHORT" } >= 5)
            assertTrue(chapter.id, history.summaries.count { it.chapterId == chapter.id && it.kind == "REVISION" } >= 14)
            assertTrue(chapter.id, visuals.any { it.type == "TIMELINE" })
            assertTrue(chapter.id, visuals.any { it.type != "TIMELINE" })
        }
        // Every question explains or answers in both languages.
        val explained = history.translations.filter { it.field == "explanation" }.map { it.entityId }.toSet()
        assertTrue(history.questions.filter { it.type == "MCQ" }.all { it.id in explained })
    }

    @Test
    fun idsAreUniqueAcrossBundledPacks() {
        fun ids(pack: ContentRows) = pack.translations.map { it.entityId }.toSet()
        assertEquals(emptySet<String>(), ids(rows) intersect ids(history))
    }

    @Test
    fun badVisualsAreRejected() {
        listOf(
            historyJson.replaceFirst("\"type\": \"TIMELINE\"", "\"type\": \"PIE\""),
            historyJson.replaceFirst("\"label\":", "\"note\":"),
            historyJson.replaceFirst("\"cells\":", "\"values\":"),
            historyJson.replaceFirst("\"columns\":", "\"headings\":"),
        ).forEach { bad ->
            assertThrows(ContentFormatException::class.java) { parseContentPack(bad) }
        }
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
