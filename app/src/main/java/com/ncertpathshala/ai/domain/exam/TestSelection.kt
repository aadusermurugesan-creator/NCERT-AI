package com.ncertpathshala.ai.domain.exam

import com.ncertpathshala.ai.domain.model.McqQuestion
import com.ncertpathshala.ai.domain.model.Subject
import java.util.Random

const val DAILY_QUIZ_SIZE = 10
const val MAX_TEST_QUESTIONS = 200

fun chapterQuestions(bank: List<McqQuestion>, chapterId: String) =
    bank.filter { it.chapterId == chapterId }.take(MAX_TEST_QUESTIONS)

fun subjectQuestions(bank: List<McqQuestion>, subjects: Set<Subject>) =
    bank.filter { it.subject in subjects }.take(MAX_TEST_QUESTIONS)

/** A random draw over every subject when the bank is larger than one test. */
fun fullSyllabusQuestions(bank: List<McqQuestion>, seed: Long) =
    bank.sortedBy { it.id }.shuffled(Random(seed)).take(MAX_TEST_QUESTIONS)

/** The same questions all day, a different draw on another [day] ("yyyy-MM-dd"). */
fun dailyQuestions(bank: List<McqQuestion>, day: String) =
    bank.sortedBy { it.id }.shuffled(Random(day.hashCode().toLong())).take(DAILY_QUIZ_SIZE)

private fun <T> List<T>.shuffled(random: Random): List<T> =
    toMutableList().also { java.util.Collections.shuffle(it, random) }
