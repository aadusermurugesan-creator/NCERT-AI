package com.ncertpathshala.ai.data.sample

import androidx.annotation.StringRes
import com.ncertpathshala.ai.R

/*
 * Preview data for screens whose real content arrives later. None of it is NCERT
 * material or a previous-year question, and every screen showing it says "sample".
 */

data class SampleTopic(val id: String, @StringRes val titleRes: Int, @StringRes val bodyRes: Int)

data class SampleQuestion(
    @StringRes val textRes: Int,
    val options: List<Int>,
    val correctIndex: Int,
)

object SampleContent {
    val topics = listOf(
        SampleTopic("sample_topic_1", R.string.sample_topic_1_title, R.string.sample_topic_1_body),
        SampleTopic("sample_topic_2", R.string.sample_topic_2_title, R.string.sample_topic_2_body),
    )

    // Options are plain numbers, so they need no translation.
    val questions = listOf(
        SampleQuestion(R.string.sample_q1, options = listOf(3, 4, 5, 6), correctIndex = 2),
        SampleQuestion(R.string.sample_q2, options = listOf(2, 3, 4, 5), correctIndex = 1),
        SampleQuestion(R.string.sample_q3, options = listOf(5, 6, 7, 8), correctIndex = 2),
    )

    fun topic(id: String?): SampleTopic? = topics.firstOrNull { it.id == id }
}

/** Counts for a finished sample quiz or test. -1 in [answers] means unanswered. */
data class Score(val correct: Int, val incorrect: Int, val unanswered: Int)

fun scoreOf(questions: List<SampleQuestion>, answers: IntArray): Score {
    val correct = questions.indices.count { answers[it] == questions[it].correctIndex }
    val unanswered = questions.indices.count { answers[it] < 0 }
    return Score(correct, questions.size - correct - unanswered, unanswered)
}
