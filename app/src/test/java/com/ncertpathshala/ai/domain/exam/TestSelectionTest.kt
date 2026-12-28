package com.ncertpathshala.ai.domain.exam

import com.ncertpathshala.ai.domain.model.Subject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class TestSelectionTest {
    private val bank = (10..49).map {
        question("q$it", chapter = "c${it % 2}", subject = if (it < 30) Subject.PHYSICS else Subject.HISTORY)
    }

    @Test
    fun chapterAndSubjectTestsTakeOnlyTheirQuestions() {
        assertEquals(20, chapterQuestions(bank, "c1").size)
        assertEquals(20, subjectQuestions(bank, setOf(Subject.HISTORY)).size)
        assertEquals(0, subjectQuestions(bank, setOf(Subject.ALGEBRA)).size)
    }

    @Test
    fun theDailyQuizIsStableForADayAndChangesWithIt() {
        val today = dailyQuestions(bank, "2026-12-28")

        assertEquals(DAILY_QUIZ_SIZE, today.size)
        assertEquals(today, dailyQuestions(bank.reversed(), "2026-12-28"))
        assertNotEquals(today, dailyQuestions(bank, "2026-12-29"))
    }

    @Test
    fun aFullSyllabusTestUsesEveryQuestionOnce() {
        assertEquals(bank.map { it.id }, fullSyllabusQuestions(bank, 7).map { it.id }.sorted())
    }
}
