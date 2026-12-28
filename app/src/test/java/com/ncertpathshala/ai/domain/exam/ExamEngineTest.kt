package com.ncertpathshala.ai.domain.exam

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExamEngineTest {
    private val questions = (1..5).map { question("q$it") }
    private val oneThird = MarkingScheme(1, 1, 1, 3)
    private val start = clock(wall = 1_000_000, elapsed = 50_000)

    private fun attempt(seconds: Int = 60) =
        startAttempt("a", TestConfig(TestKind.FULL, seconds, oneThird), questions, start)

    private fun after(seconds: Long) = clock(start.wallMillis + seconds * 1000, start.elapsedMillis + seconds * 1000)

    @Test
    fun correctWrongAndUnansweredAreCountedAndOnlyWrongIsPenalised() {
        val result = resultOf(questions, listOf(0, 0, 1, 2, -1), oneThird)

        assertEquals(2, result.correct)
        assertEquals(2, result.incorrect)
        assertEquals(1, result.unanswered)
        assertEquals(2.0 - 2.0 / 3.0, result.score, 1e-9)
        assertEquals(5.0, result.maxScore, 0.0)
    }

    @Test
    fun threeWrongAnswersCancelExactlyOneCorrectAnswer() {
        assertEquals(0.0, resultOf(questions, listOf(0, 1, 1, 1, -1), oneThird).score, 0.0)
    }

    @Test
    fun theScoreCanBeNegative() {
        val quarter = MarkingScheme(2, 1, 1, 4)

        assertEquals(-2.5, resultOf(questions, listOf(1, 1, 1, 1, 1), quarter).score, 0.0)
    }

    @Test
    fun marksPerQuestionMayBeAFraction() {
        // 200 marks for 170 questions.
        val scheme = MarkingScheme(200, 170, 1, 4)

        val result = resultOf(questions, listOf(0, 0, 0, 0, 0), scheme)

        assertEquals(1000.0 / 170.0, result.score, 1e-9)
        assertEquals(result.maxScore, result.score, 0.0)
    }

    @Test
    fun answersCanBeChosenChangedAndCleared() {
        var attempt = attempt().select(2, after(1)).select(1, after(2))
        assertEquals(1, attempt.answers[0])

        attempt = attempt.clearAnswer(after(3))

        assertEquals(-1, attempt.answers[0])
        assertEquals(attempt, attempt.select(9, after(3)))
    }

    @Test
    fun navigationStaysInRangeAndMarksToggle() {
        var attempt = attempt().goTo(4, after(1)).toggleMark(after(1)).goTo(99, after(1))
        assertEquals(4, attempt.index)
        assertEquals(setOf(4), attempt.marked)

        attempt = attempt.toggleMark(after(2)).goTo(-3, after(2))

        assertTrue(attempt.marked.isEmpty())
        assertEquals(0, attempt.index)
    }

    @Test
    fun timeRunsOnTheMonotonicClock() {
        // The user moves the date back an hour; the test is not extended.
        val changed = clock(start.wallMillis - 3_600_000, start.elapsedMillis + 20_000)

        assertEquals(40_000, attempt().remainingMillis(changed))
    }

    @Test
    fun timeRunsOnTheWallClockAfterARestart() {
        val rebooted = clock(start.wallMillis + 25_000, elapsed = 3_000, boot = 2)

        assertEquals(35_000, attempt().remainingMillis(rebooted))
    }

    @Test
    fun timeAlreadySeenIsNeverGivenBack() {
        val seen = attempt().at(after(30))

        val rolledBack = clock(start.wallMillis - 1_000, elapsed = 10, boot = 2)

        assertEquals(30_000, seen.remainingMillis(rolledBack))
    }

    @Test
    fun theTestSubmitsItselfWhenTimeRunsOutAndKeepsThatTime() {
        val answered = attempt().select(0, after(10))

        val late = answered.at(after(600))

        assertTrue(late.submitted)
        assertEquals(start.wallMillis + 60_000, late.submittedAt)
        assertEquals(1, late.result().correct)
    }

    @Test
    fun nothingChangesAfterTimeOrSubmission() {
        assertEquals(-1, attempt().select(0, after(60)).answers[0])

        val submitted = attempt().submit(after(5))

        assertEquals(submitted, submitted.select(0, after(6)).toggleMark(after(6)).goTo(2, after(6)))
        assertEquals(start.wallMillis + 5_000, submitted.submittedAt)
    }

    @Test
    fun aRunningTestIsNotSubmitted() {
        assertNull(attempt().at(after(59)).submittedAt)
        assertFalse(attempt().at(after(59)).submitted)
    }
}
