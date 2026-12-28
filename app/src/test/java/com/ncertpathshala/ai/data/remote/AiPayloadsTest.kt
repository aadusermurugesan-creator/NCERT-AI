package com.ncertpathshala.ai.data.remote

import com.ncertpathshala.ai.domain.model.AnswerStyle
import com.ncertpathshala.ai.domain.model.ChatTurn
import com.ncertpathshala.ai.domain.model.DoubtRequest
import com.ncertpathshala.ai.domain.usecase.historyFor
import com.ncertpathshala.ai.domain.usecase.languageOfQuestion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class AiPayloadsTest {
    private val source = mapOf("title" to "Sample", "edition" to "1", "sourceRef" to "Chapter 1")
    private val answer = mapOf("supported" to true, "answer" to "Speed is…", "sources" to listOf(source))

    private val question: Map<String, Any?> = mapOf(
        "id" to "ai_1",
        "chapterId" to "c1",
        "reviewStatus" to "APPROVED",
        "text" to mapOf("en" to "Q", "ta" to "வினா"),
        "options" to List(4) { mapOf("en" to "o$it", "ta" to "த$it") },
        "correctIndex" to 2L,
        "explanation" to mapOf("en" to "E", "ta" to "விளக்கம்"),
    )

    @Test
    fun requestUsesTheNamesTheFunctionExpects() {
        val payload = doubtPayload(
            DoubtRequest("c1", "ta", AnswerStyle.STEPS, "ஏன்?", listOf(ChatTurn(true, "a"), ChatTurn(false, "b"))),
        )

        assertEquals("steps", payload["style"])
        assertEquals(
            listOf(mapOf("role" to "student", "text" to "a"), mapOf("role" to "assistant", "text" to "b")),
            payload["history"],
        )
    }

    @Test
    fun answersNeedASource() {
        assertEquals("Chapter 1", parseDoubtAnswer(answer)?.sources?.single()?.sourceRef)
        assertNotNull(parseDoubtAnswer(mapOf("supported" to false, "answer" to "")))
        assertNull(parseDoubtAnswer(answer + ("sources" to emptyList<Any>())))
        assertNull(parseDoubtAnswer("text"))
        assertNull(parseDoubtAnswer(mapOf("answer" to "no flag")))
    }

    @Test
    fun onlyApprovedCompleteQuestionsAreAccepted() {
        assertEquals(2, parsePublishedQuestion(question)?.correctIndex)
        assertNull(parsePublishedQuestion(question + ("reviewStatus" to "PENDING")))
        assertNull(parsePublishedQuestion(question + ("correctIndex" to 4L)))
        assertNull(parsePublishedQuestion(question + ("options" to emptyList<Any>())))
        assertNull(parsePublishedQuestion(question + ("text" to mapOf("en" to "only English"))))
    }

    @Test
    fun historyIsLimitedAndLanguageFollowsTheQuestion() {
        val turns = List(10) { ChatTurn(it % 2 == 0, "x".repeat(3000)) }

        assertEquals(6, historyFor(turns).size)
        assertEquals(2000, historyFor(turns).first().text.length)
        assertEquals("ta", languageOfQuestion("Speed என்றால் என்ன?"))
        assertEquals("en", languageOfQuestion("What is speed?"))
    }
}
