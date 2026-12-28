package com.ncertpathshala.ai.domain.model

/* The AI assistant. Answers come from a Cloud Function; the app holds no API key. */

enum class AnswerStyle(val wire: String) { SIMPLE("simple"), EXAMPLE("example"), STEPS("steps") }

data class ChatTurn(val fromStudent: Boolean, val text: String)

data class DoubtRequest(
    val chapterId: String,
    val language: String,
    val style: AnswerStyle,
    val question: String,
    val history: List<ChatTurn>,
)

data class AnswerSource(val title: String, val edition: String, val sourceRef: String)

/** [supported] is false when the approved material does not answer the question. */
data class DoubtAnswer(
    val supported: Boolean,
    val answer: String,
    val sources: List<AnswerSource>,
    val isSample: Boolean,
)

enum class AiError { NOT_CONFIGURED, SIGN_IN_REQUIRED, LIMIT_REACHED, NO_MATERIAL, NETWORK, REJECTED, UNKNOWN }

sealed interface AiResult<out T> {
    data class Success<T>(val value: T) : AiResult<T>
    data class Failure(val error: AiError) : AiResult<Nothing>
}
