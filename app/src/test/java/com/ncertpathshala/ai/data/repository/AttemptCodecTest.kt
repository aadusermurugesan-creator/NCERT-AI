package com.ncertpathshala.ai.data.repository

import com.ncertpathshala.ai.domain.exam.ClockReading
import com.ncertpathshala.ai.domain.exam.MarkingScheme
import com.ncertpathshala.ai.domain.exam.TestConfig
import com.ncertpathshala.ai.domain.exam.TestKind
import com.ncertpathshala.ai.domain.exam.label
import com.ncertpathshala.ai.domain.exam.startAttempt
import com.ncertpathshala.ai.domain.model.LocalizedText
import com.ncertpathshala.ai.domain.model.McqQuestion
import com.ncertpathshala.ai.domain.model.Subject
import org.junit.Assert.assertEquals
import org.junit.Test

class AttemptCodecTest {
    private val question = McqQuestion(
        id = "q",
        text = LocalizedText("A \"quoted\" question", "வினா"),
        options = List(4) { LocalizedText("o$it", "வி$it") },
        correctIndex = 2,
        isSample = true,
        chapterId = "c",
        explanation = label("because"),
        subject = Subject.BIOLOGY,
    )
    private val now = ClockReading(1_000, 2_000, 3)

    @Test
    fun everyPartOfARunningAttemptSurvives() {
        val config = TestConfig(
            TestKind.MOCK, 90, MarkingScheme(200, 170, 1, 4), label("Paper"), Subject.BIOLOGY, "paper",
        )
        val attempt = startAttempt("a", config, listOf(question, question.copy(explanation = null)), now)
            .select(1, now).toggleMark(now).goTo(1, now)

        assertEquals(attempt, AttemptCodec.decode(AttemptCodec.encode(attempt)))
    }

    @Test
    fun aSubmittedAttemptWithoutOptionalFieldsSurvives() {
        val config = TestConfig(TestKind.FULL, 60, MarkingScheme())
        val attempt = startAttempt("a", config, listOf(question), now).submit(now)

        assertEquals(attempt, AttemptCodec.decode(AttemptCodec.encode(attempt)))
    }
}
