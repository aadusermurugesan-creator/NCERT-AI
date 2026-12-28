package com.ncertpathshala.ai.data.sample

import org.junit.Assert.assertEquals
import org.junit.Test

class SampleContentTest {
    @Test
    fun answerKeyMatchesTheSampleQuestions() {
        assertEquals(
            listOf(5, 3, 7),
            SampleContent.questions.map { it.options[it.correctIndex] },
        )
    }

    @Test
    fun scoreSeparatesCorrectIncorrectAndUnanswered() {
        val questions = SampleContent.questions
        val answers = intArrayOf(questions[0].correctIndex, 0, -1)

        assertEquals(Score(correct = 1, incorrect = 1, unanswered = 1), scoreOf(questions, answers))
    }
}
