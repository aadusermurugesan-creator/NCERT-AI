package com.ncertpathshala.ai.domain.usecase

import com.ncertpathshala.ai.domain.model.ContentSection
import com.ncertpathshala.ai.domain.model.McqQuestion
import com.ncertpathshala.ai.domain.model.Score

/** The longest personal note that can be saved. */
const val MAX_NOTE_LENGTH = 2_000

/** Whole percent, rounded down, so 100 appears only when everything is complete. */
fun completionPercent(topicIds: List<String>, completedIds: Set<String>): Int =
    if (topicIds.isEmpty()) 0 else topicIds.count { it in completedIds } * 100 / topicIds.size

/** [answers] holds the chosen option of each question, or -1 if unanswered. */
fun scoreOf(questions: List<McqQuestion>, answers: IntArray): Score {
    val correct = questions.indices.count { answers[it] == questions[it].correctIndex }
    val unanswered = questions.indices.count { answers[it] < 0 }
    return Score(correct, questions.size - correct - unanswered, unanswered)
}

/** Keys under which the reading position of a screen is stored. IDs never contain ':'. */
object ReadingKeys {
    fun topic(topicId: String) = "topic:$topicId"

    fun section(chapterId: String, section: ContentSection) = "section:$chapterId:${section.name}"

    fun topicId(key: String): String? = key.takeIf { it.startsWith("topic:") }?.substringAfter(':')

    fun sectionOf(key: String): ContentSection? = key.takeIf { it.startsWith("section:") }
        ?.let { found -> ContentSection.entries.firstOrNull { it.name == found.substringAfterLast(':') } }
}
