package com.ncertpathshala.ai.data.remote

import com.ncertpathshala.ai.domain.model.AnswerSource
import com.ncertpathshala.ai.domain.model.DoubtAnswer
import com.ncertpathshala.ai.domain.model.DoubtRequest
import com.ncertpathshala.ai.domain.model.LocalizedText
import com.ncertpathshala.ai.domain.model.McqQuestion

/* Conversion to and from the maps that Firebase sends. Nothing received is trusted. */

internal fun doubtPayload(request: DoubtRequest): Map<String, Any> = mapOf(
    "chapterId" to request.chapterId,
    "language" to request.language,
    "style" to request.style.wire,
    "question" to request.question,
    "history" to request.history.map {
        mapOf("role" to if (it.fromStudent) "student" else "assistant", "text" to it.text)
    },
)

/** Null if the response does not have the expected form. */
internal fun parseDoubtAnswer(data: Any?): DoubtAnswer? {
    val map = data as? Map<*, *> ?: return null
    val supported = map["supported"] as? Boolean ?: return null
    val answer = map["answer"] as? String ?: return null
    val sources = (map["sources"] as? List<*>).orEmpty().mapNotNull { item ->
        val source = item as? Map<*, *> ?: return@mapNotNull null
        AnswerSource(
            title = source["title"] as? String ?: return@mapNotNull null,
            edition = source["edition"] as? String ?: "",
            sourceRef = source["sourceRef"] as? String ?: "",
        )
    }
    // An answer without a source is not shown.
    if (supported && (answer.isBlank() || sources.isEmpty())) return null
    return DoubtAnswer(supported, answer, sources, map["isSample"] == true)
}

/** Null for anything that is not an approved, complete multiple-choice question. */
internal fun parsePublishedQuestion(data: Map<String, Any?>): McqQuestion? {
    if (data["reviewStatus"] != "APPROVED") return null
    val options = (data["options"] as? List<*>)?.map(::localized) ?: return null
    val correct = (data["correctIndex"] as? Number)?.toInt() ?: return null
    if (options.size != 4 || options.any { it == null } || correct !in 0..3) return null
    return McqQuestion(
        id = data["id"] as? String ?: return null,
        text = localized(data["text"]) ?: return null,
        options = options.filterNotNull(),
        correctIndex = correct,
        isSample = data["isSample"] == true,
        chapterId = data["chapterId"] as? String ?: return null,
        explanation = localized(data["explanation"]),
    )
}

private fun localized(value: Any?): LocalizedText? {
    val map = value as? Map<*, *> ?: return null
    val en = (map["en"] as? String)?.takeIf { it.isNotBlank() } ?: return null
    val ta = (map["ta"] as? String)?.takeIf { it.isNotBlank() } ?: return null
    return LocalizedText(en, ta)
}
