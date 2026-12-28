package com.ncertpathshala.ai.domain.exam

import java.io.File
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Compares every built-in pattern with the research file it was copied from. */
class ExamPapersTest {
    private val research = Json.parseToJsonElement(File("../docs/pyq/exam_patterns.json").readText()).jsonObject
    private val exams = research.getValue("exams").jsonArray.map { it.jsonObject }
        .associateBy { it.getValue("exam_id").jsonPrimitive.content }

    @Test
    fun everyPaperMatchesAVerifiedPattern() {
        EXAM_PAPERS.forEach { paper ->
            val exam = exams.getValue(paper.examId)
            assertTrue(exam.getValue("status").jsonPrimitive.content.startsWith("verified"))
            assertEquals(paper.id, exam.getValue("cycle").jsonPrimitive.intOrNull, paper.cycle)
            val sources = exam.getValue("source").jsonArray.map { it.jsonPrimitive.content }
            assertTrue(paper.id, paper.sourceUrl in sources)
            val matching = exam.getValue("papers").jsonArray.map { it.jsonObject }.filter {
                it.getValue("marks").jsonPrimitive.intOrNull == paper.marks &&
                    it.getValue("duration_minutes").jsonPrimitive.intOrNull == paper.durationMinutes &&
                    it.getValue("questions").jsonPrimitive.intOrNull == paper.questions
            }
            assertTrue("No such paper in the research: ${paper.id}", matching.isNotEmpty())
            val penalty = matching.first().getValue("negative_marking").jsonPrimitive.content
            val expected = when {
                penalty == "none" -> 0 to 1
                penalty.startsWith("1/3") -> 1 to 3
                penalty.startsWith("0.25") -> 1 to 4
                else -> error("Unknown marking: $penalty")
            }
            assertEquals(paper.id, expected, paper.penaltyNumerator to paper.penaltyDenominator)
        }
    }

    @Test
    fun paperIdsAreUniqueAndTheCheckDateMatches() {
        assertEquals(EXAM_PAPERS.size, EXAM_PAPERS.map { it.id }.toSet().size)
        assertEquals(research.getValue("date_checked").jsonPrimitive.content, PATTERNS_CHECKED_ON)
    }

    @Test
    fun aKnownPaperKeepsItsTimePerQuestion() {
        val config = EXAM_PAPERS.first { it.id == "rrb_ntpc_cbt1" }.practiceConfig(10)

        assertEquals(540, config.durationSeconds)
        assertEquals(MarkingScheme(100, 100, 1, 3), config.marking)
    }

    @Test
    fun anUnknownQuestionCountUsesTheAppDefaults() {
        val config = EXAM_PAPERS.first { it.id == "upsc_cse_gs1" }.practiceConfig(3)

        assertEquals(180, config.durationSeconds)
        assertEquals(MarkingScheme(1, 1, 1, 3), config.marking)
    }
}
