package com.ncertpathshala.ai.domain.exam

import com.ncertpathshala.ai.domain.model.McqQuestion
import com.ncertpathshala.ai.domain.model.Subject

internal fun question(
    id: String,
    correct: Int = 0,
    chapter: String = "c1",
    subject: Subject? = Subject.PHYSICS,
) = McqQuestion(
    id = id,
    text = label("Question $id"),
    options = listOf(label("a"), label("b"), label("c"), label("d")),
    correctIndex = correct,
    isSample = true,
    chapterId = chapter,
    subject = subject,
)

internal fun clock(wall: Long, elapsed: Long, boot: Int = 1) = ClockReading(wall, elapsed, boot)
