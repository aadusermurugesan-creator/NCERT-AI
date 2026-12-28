package com.ncertpathshala.ai.domain.analytics

import com.ncertpathshala.ai.domain.exam.ExamResult
import com.ncertpathshala.ai.domain.exam.TestKind
import com.ncertpathshala.ai.domain.model.LocalizedText
import com.ncertpathshala.ai.domain.model.McqQuestion

/* Every figure comes from stored activity. Nothing is estimated or filled in. */

/** A chapter needs this many answered questions before it is called weak or strong. */
const val MIN_ANSWERS_TO_JUDGE = 3
const val WEAK_BELOW_PERCENT = 60
const val STRONG_FROM_PERCENT = 80
const val REVISIT_AFTER_DAYS = 7
private const val DAY_MILLIS = 86_400_000L

data class ChapterScore(val chapterId: String, val subjectId: String, val correct: Int, val incorrect: Int)

/** One finished quiz or test. */
data class TestRecord(
    val id: String,
    val kind: TestKind,
    val label: LocalizedText,
    val subjectId: String,
    val finishedAt: Long,
    val correct: Int,
    val incorrect: Int,
    val unanswered: Int,
    val score: Double,
    val maxScore: Double,
    val chapters: List<ChapterScore>,
)

data class Completion(val topicId: String, val chapterId: String, val completedAt: Long)

/** Seconds spent on study screens on one day, across the student's devices. */
data class DayTime(val day: String, val seconds: Int)

fun testRecord(
    id: String,
    kind: TestKind,
    label: LocalizedText,
    subjectId: String,
    finishedAt: Long,
    result: ExamResult,
    questions: List<McqQuestion>,
    answers: List<Int>,
): TestRecord {
    val chapters = questions.indices.filter { answers[it] >= 0 }
        .groupBy { questions[it].chapterId to (questions[it].subject?.name.orEmpty()) }
        .map { (key, indices) ->
            val right = indices.count { answers[it] == questions[it].correctIndex }
            ChapterScore(key.first, key.second, right, indices.size - right)
        }
    return TestRecord(
        id, kind, label, subjectId, finishedAt,
        result.correct, result.incorrect, result.unanswered, result.score, result.maxScore, chapters,
    )
}

/** Null when nothing has been answered: there is no accuracy to show. */
fun accuracyPercent(correct: Int, incorrect: Int): Int? =
    if (correct + incorrect == 0) null else correct * 100 / (correct + incorrect)

/** Performance in one subject or chapter. */
data class Performance(val id: String, val correct: Int, val incorrect: Int) {
    val answered get() = correct + incorrect
    val accuracy get() = accuracyPercent(correct, incorrect) ?: 0
}

data class DayActivity(val day: String, val seconds: Int, val questions: Int, val lessons: Int)

data class AnalyticsSummary(
    val lessonsCompleted: Int,
    val attempted: Int,
    val correct: Int,
    val incorrect: Int,
    val accuracy: Int?,
    val subjects: List<Performance>,
    val chapters: List<Performance>,
    val weak: List<Performance>,
    val strong: List<Performance>,
    /** The last seven days, oldest first. */
    val week: List<DayActivity>,
    val todaySeconds: Int,
    /** Newest first. */
    val mockTests: List<TestRecord>,
) {
    val isEmpty get() = lessonsCompleted == 0 && attempted == 0 && week.all { it.seconds == 0 }
}

private fun performance(scores: List<ChapterScore>, key: (ChapterScore) -> String) =
    scores.filter { key(it).isNotEmpty() }
        .groupBy(key)
        .map { (id, rows) -> Performance(id, rows.sumOf { it.correct }, rows.sumOf { it.incorrect }) }
        .sortedWith(compareBy<Performance> { it.accuracy }.thenBy { it.id })

/**
 * [days] are the last seven calendar days, oldest first and ending today;
 * [dayOf] turns a time into the same "yyyy-MM-dd" form.
 */
fun summarize(
    records: List<TestRecord>,
    time: List<DayTime>,
    completions: List<Completion>,
    days: List<String>,
    dayOf: (Long) -> String,
): AnalyticsSummary {
    val correct = records.sumOf { it.correct }
    val incorrect = records.sumOf { it.incorrect }
    val scores = records.flatMap { it.chapters }
    val chapters = performance(scores) { it.chapterId }
    val judged = chapters.filter { it.answered >= MIN_ANSWERS_TO_JUDGE }
    val seconds = time.groupBy { it.day }.mapValues { (_, rows) -> rows.sumOf { it.seconds } }
    val questions = records.groupBy { dayOf(it.finishedAt) }
        .mapValues { (_, rows) -> rows.sumOf { it.correct + it.incorrect } }
    val lessons = completions.groupingBy { dayOf(it.completedAt) }.eachCount()
    return AnalyticsSummary(
        lessonsCompleted = completions.size,
        attempted = correct + incorrect,
        correct = correct,
        incorrect = incorrect,
        accuracy = accuracyPercent(correct, incorrect),
        subjects = performance(scores) { it.subjectId },
        chapters = chapters,
        weak = judged.filter { it.accuracy < WEAK_BELOW_PERCENT },
        strong = judged.filter { it.accuracy >= STRONG_FROM_PERCENT }.reversed(),
        week = days.map { DayActivity(it, seconds[it] ?: 0, questions[it] ?: 0, lessons[it] ?: 0) },
        todaySeconds = seconds[days.lastOrNull()] ?: 0,
        mockTests = records.filter { it.kind == TestKind.MOCK }.sortedByDescending { it.finishedAt },
    )
}

/** Suggestions from fixed rules over the student's own activity; no AI model is involved. */
data class Recommendations(
    /** Weak chapters, weakest first: revise them and practise their questions. */
    val practise: List<Performance>,
    /** Chapters with completed lessons that have not been touched for a while. */
    val revisit: List<String>,
    /** Minutes still to study to reach today's target. */
    val minutesLeft: Int,
) {
    val playlistChapters get() = (practise.map { it.id } + revisit).distinct().take(MAX_PLAYLIST_CHAPTERS)

    private companion object {
        const val MAX_PLAYLIST_CHAPTERS = 5
    }
}

fun recommend(
    summary: AnalyticsSummary,
    completions: List<Completion>,
    now: Long,
    targetMinutes: Int,
): Recommendations {
    val weak = summary.weak.take(3)
    val weakIds = weak.map { it.id }.toSet()
    val revisit = completions.groupBy { it.chapterId }
        .mapValues { (_, rows) -> rows.maxOf { it.completedAt } }
        .filter { (id, last) -> id !in weakIds && now - last >= REVISIT_AFTER_DAYS * DAY_MILLIS }
        .entries.sortedBy { it.value }
        .take(3)
        .map { it.key }
    return Recommendations(weak, revisit, (targetMinutes - summary.todaySeconds / 60).coerceAtLeast(0))
}
