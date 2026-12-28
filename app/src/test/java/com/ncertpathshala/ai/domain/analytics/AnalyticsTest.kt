package com.ncertpathshala.ai.domain.analytics

import com.ncertpathshala.ai.domain.exam.MarkingScheme
import com.ncertpathshala.ai.domain.exam.TestKind
import com.ncertpathshala.ai.domain.exam.label
import com.ncertpathshala.ai.domain.exam.question
import com.ncertpathshala.ai.domain.exam.resultOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val DAY = 86_400_000L

class AnalyticsTest {
    private val days = (1..7).map { "d$it" }
    private val dayOf: (Long) -> String = { "d${it / DAY}" }

    private fun record(id: String, answers: List<Int>, chapter: String, kind: TestKind = TestKind.CHAPTER): TestRecord {
        val questions = answers.indices.map { question("$id-$it", chapter = chapter) }
        return testRecord(
            id, kind, label(id), "", 7 * DAY,
            resultOf(questions, answers, MarkingScheme()), questions, answers,
        )
    }

    private fun summary(
        records: List<TestRecord> = emptyList(),
        time: List<DayTime> = emptyList(),
        completions: List<Completion> = emptyList(),
    ) = summarize(records, time, completions, days, dayOf)

    @Test
    fun noActivityMeansNoFigures() {
        val empty = summary()

        assertTrue(empty.isEmpty)
        assertNull(empty.accuracy)
        assertEquals(7, empty.week.size)
    }

    @Test
    fun accuracyIgnoresUnansweredQuestions() {
        val result = summary(listOf(record("a", listOf(0, 0, 1, -1), "c1")))

        assertEquals(3, result.attempted)
        assertEquals(2, result.correct)
        assertEquals(66, result.accuracy)
        assertEquals("PHYSICS", result.subjects.single().id)
    }

    @Test
    fun weakAndStrongChaptersNeedEnoughAnswers() {
        val result = summary(
            listOf(
                record("a", listOf(1, 1, 0), "weak"),
                record("b", listOf(0, 0, 0), "strong"),
                record("c", listOf(1, 1), "tooFew"),
            ),
        )

        assertEquals(listOf("weak"), result.weak.map { it.id })
        assertEquals(listOf("strong"), result.strong.map { it.id })
    }

    @Test
    fun timeFromSeveralDevicesIsAddedPerDay() {
        val result = summary(
            time = listOf(DayTime("d7", 60), DayTime("d7", 120), DayTime("d1", 30), DayTime("old", 999)),
            completions = listOf(Completion("t", "c", 7 * DAY)),
        )

        assertEquals(180, result.todaySeconds)
        assertEquals(30, result.week.first().seconds)
        assertEquals(1, result.week.last().lessons)
        assertEquals(1, result.lessonsCompleted)
    }

    @Test
    fun onlyMockTestsAreListedAsMockScores() {
        val result = summary(listOf(record("m", listOf(0), "c", TestKind.MOCK), record("q", listOf(0), "c")))

        assertEquals(listOf("m"), result.mockTests.map { it.id })
    }

    @Test
    fun recommendationsFollowTheStudentsActivity() {
        val completions = listOf(
            Completion("t1", "old", 0),
            Completion("t2", "recent", 29 * DAY),
            Completion("t3", "weak", 0),
        )
        val result = summary(listOf(record("a", listOf(1, 1, 1), "weak")), listOf(DayTime("d7", 600)), completions)

        val advice = recommend(result, completions, now = 30 * DAY, targetMinutes = 30)

        assertEquals(listOf("weak"), advice.practise.map { it.id })
        assertEquals(listOf("old"), advice.revisit)
        assertEquals(20, advice.minutesLeft)
        assertEquals(listOf("weak", "old"), advice.playlistChapters)
    }
}
