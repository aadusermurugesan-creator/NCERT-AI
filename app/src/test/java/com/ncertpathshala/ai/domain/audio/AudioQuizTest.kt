package com.ncertpathshala.ai.domain.audio

import com.ncertpathshala.ai.domain.model.LocalizedText
import com.ncertpathshala.ai.domain.model.McqQuestion
import com.ncertpathshala.ai.domain.model.Score
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioQuizTest {
    private fun text(value: String) = LocalizedText(value, value)

    private fun question(id: String) = McqQuestion(
        id = id,
        text = text("What is 2 + 3?"),
        options = listOf("3", "4", "5", "6").map(::text),
        correctIndex = 2,
        isSample = true,
        explanation = text("Adding gives 5."),
    )

    @Test
    fun speaksTheQuestionFourOptionsVerdictAndExplanationInTurn() = runTest {
        val spoken = mutableListOf<String>()
        val quiz = AudioQuiz(listOf(question("q1"), question("q2")), "en", { spoken += it }, thinkSeconds = 1)

        quiz.run()

        assertEquals(4, spoken.size)
        assertEquals(
            "Question. What is 2 plus 3? Option 1. 3. Option 2. 4. Option 3. 5. Option 4. 6.",
            spoken[0],
        )
        assertEquals("Time is up. The correct answer is option 3. 5. Adding gives 5.", spoken[1])
        assertEquals(QuizState.Finished(Score(0, 0, 2)), quiz.state.value)
    }

    @Test
    fun answersChosenWhileReadingAreCounted() = runTest {
        lateinit var quiz: AudioQuiz
        val choices = ArrayDeque(listOf(2, 0))
        val spoken = mutableListOf<String>()
        quiz = AudioQuiz(
            listOf(question("q1"), question("q2")),
            "en",
            { text ->
                spoken += text
                if (text.startsWith("Question")) quiz.select(choices.removeFirst())
            },
            thinkSeconds = 1,
        )

        quiz.run()

        assertEquals(QuizState.Finished(Score(1, 1, 0)), quiz.state.value)
        assertTrue(spoken[1].startsWith("Correct."))
        assertTrue(spoken[3].startsWith("That is not correct."))
    }
}
