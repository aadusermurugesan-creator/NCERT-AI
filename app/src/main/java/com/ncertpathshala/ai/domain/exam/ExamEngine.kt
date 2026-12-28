package com.ncertpathshala.ai.domain.exam

import com.ncertpathshala.ai.domain.model.LocalizedText
import com.ncertpathshala.ai.domain.model.McqQuestion
import com.ncertpathshala.ai.domain.model.Subject

/* The rules of a timed test. Pure functions, so they are tested without a device. */

enum class TestKind { CHAPTER, SUBJECT, FULL, DAILY, MOCK, QUIZ, AI_PRACTICE, AUDIO_QUIZ }

fun label(text: String) = LocalizedText(text, text)

/**
 * Exact fractions, so that negative marking has no rounding drift. A correct answer earns
 * marksNumerator / marksDenominator; a wrong one loses that times the penalty fraction.
 */
data class MarkingScheme(
    val marksNumerator: Int = 1,
    val marksDenominator: Int = 1,
    val penaltyNumerator: Int = 0,
    val penaltyDenominator: Int = 1,
) {
    init {
        require(marksNumerator > 0 && marksDenominator > 0)
        require(penaltyNumerator >= 0 && penaltyDenominator > 0)
    }
}

data class TestConfig(
    val kind: TestKind,
    val durationSeconds: Int,
    val marking: MarkingScheme,
    /** Chapter or paper name; null where the kind or subject names the test. */
    val label: LocalizedText? = null,
    val subject: Subject? = null,
    val paperId: String? = null,
)

/** The device clocks at one moment. [bootCount] changes when the device restarts. */
data class ClockReading(val wallMillis: Long, val elapsedMillis: Long, val bootCount: Int)

/** [usedMillis] is the most time ever seen to have passed, so it can never go back. */
data class ExamClock(val start: ClockReading, val usedMillis: Long = 0)

data class Attempt(
    val id: String,
    val config: TestConfig,
    /** A copy of the questions, so a content update cannot change a test or its review. */
    val questions: List<McqQuestion>,
    /** The chosen option of each question, or -1. */
    val answers: List<Int>,
    val marked: Set<Int>,
    val index: Int,
    val clock: ExamClock,
    /** Wall clock time of submission; null while the test is running. */
    val submittedAt: Long? = null,
) {
    val submitted get() = submittedAt != null
    private val durationMillis get() = config.durationSeconds * 1000L

    /**
     * Time passed since the start. Within one boot the monotonic clock is used, which
     * ignores changes to the date and time and includes sleep. After a restart only the
     * wall clock is left.
     */
    fun usedMillis(now: ClockReading): Long {
        val start = clock.start
        val sameBoot = now.bootCount == start.bootCount && now.elapsedMillis >= start.elapsedMillis
        val passed = if (sameBoot) {
            now.elapsedMillis - start.elapsedMillis
        } else {
            now.wallMillis - start.wallMillis
        }
        return passed.coerceAtLeast(clock.usedMillis).coerceAtMost(durationMillis)
    }

    fun remainingMillis(now: ClockReading): Long = durationMillis - usedMillis(now)

    /** Records the time used, and submits the test once none is left. */
    fun at(now: ClockReading): Attempt {
        if (submitted) return this
        val used = usedMillis(now)
        val next = copy(clock = clock.copy(usedMillis = used))
        if (used < durationMillis) return next
        // It ended when the time ran out, even if the app was closed then.
        val end = (clock.start.wallMillis + durationMillis).coerceAtMost(now.wallMillis)
        return next.copy(submittedAt = end)
    }

    /** Applies [change] only if the test is still running at [now]. */
    private inline fun whileRunning(now: ClockReading, change: (Attempt) -> Attempt): Attempt {
        val current = at(now)
        return if (current.submitted) current else change(current)
    }

    fun select(option: Int, now: ClockReading) = whileRunning(now) {
        if (option !in it.questions[it.index].options.indices) return@whileRunning it
        it.copy(answers = it.answers.toMutableList().also { list -> list[it.index] = option })
    }

    fun clearAnswer(now: ClockReading) = whileRunning(now) {
        it.copy(answers = it.answers.toMutableList().also { list -> list[it.index] = -1 })
    }

    fun toggleMark(now: ClockReading) = whileRunning(now) {
        it.copy(marked = if (it.index in it.marked) it.marked - it.index else it.marked + it.index)
    }

    fun goTo(target: Int, now: ClockReading) = whileRunning(now) {
        it.copy(index = target.coerceIn(it.questions.indices))
    }

    fun submit(now: ClockReading) = whileRunning(now) { it.copy(submittedAt = now.wallMillis) }

    fun result(): ExamResult = resultOf(questions, answers, config.marking)
}

fun startAttempt(id: String, config: TestConfig, questions: List<McqQuestion>, now: ClockReading): Attempt {
    require(questions.isNotEmpty() && config.durationSeconds > 0)
    return Attempt(id, config, questions, List(questions.size) { -1 }, emptySet(), 0, ExamClock(now))
}

data class ExamResult(
    val correct: Int,
    val incorrect: Int,
    val unanswered: Int,
    val score: Double,
    val maxScore: Double,
)

/** Unanswered questions neither earn nor lose marks. The score may be negative. */
fun resultOf(questions: List<McqQuestion>, answers: List<Int>, marking: MarkingScheme): ExamResult {
    val correct = questions.indices.count { answers[it] == questions[it].correctIndex }
    val unanswered = questions.indices.count { answers[it] < 0 }
    val incorrect = questions.size - correct - unanswered
    // Whole numbers until the one final division.
    val units = correct.toLong() * marking.penaltyDenominator - incorrect.toLong() * marking.penaltyNumerator
    val divisor = marking.marksDenominator.toLong() * marking.penaltyDenominator
    return ExamResult(
        correct = correct,
        incorrect = incorrect,
        unanswered = unanswered,
        score = (units * marking.marksNumerator).toDouble() / divisor,
        maxScore = questions.size.toLong().times(marking.marksNumerator).toDouble() / marking.marksDenominator,
    )
}
