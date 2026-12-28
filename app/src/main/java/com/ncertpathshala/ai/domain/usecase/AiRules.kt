package com.ncertpathshala.ai.domain.usecase

import com.ncertpathshala.ai.domain.model.ChatTurn

/* The limits the Cloud Function enforces (functions/src/input.js). */

const val MAX_QUESTION_LENGTH = 500
private const val MAX_HISTORY_TURNS = 6
private const val MAX_TURN_LENGTH = 2000

/** The recent turns that are sent with a follow-up question. */
fun historyFor(turns: List<ChatTurn>): List<ChatTurn> = turns
    .filter { it.text.isNotBlank() }
    .takeLast(MAX_HISTORY_TURNS)
    .map { it.copy(text = it.text.take(MAX_TURN_LENGTH)) }

/** The answer is given in the language of the question: Tamil script means Tamil. */
fun languageOfQuestion(question: String): String =
    if (question.any { it in '\u0B80'..'\u0BFF' }) "ta" else "en"
