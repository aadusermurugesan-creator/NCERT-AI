package com.ncertpathshala.ai.domain.audio

import com.ncertpathshala.ai.domain.model.ContentBlock
import com.ncertpathshala.ai.domain.model.ContentSection
import com.ncertpathshala.ai.domain.model.LocalizedText
import com.ncertpathshala.ai.domain.model.TopicDetail
import java.security.MessageDigest

/** The kinds of audio lesson. The quiz is interactive and is not a recorded lesson. */
enum class AudioCategory { CHAPTER, TOPICS, NOTES, FACTS, QA, FORMULAS, REVISION }

/** Stable name of one lesson: what is read, from which chapter, in which language. */
data class LessonId(val chapterId: String, val category: AudioCategory, val language: String) {
    /** Content IDs contain no dots, so this can be taken apart again. */
    override fun toString() = "$chapterId.${category.name}.$language"

    companion object {
        private val CHAPTER_ID = Regex("[a-z0-9_-]{1,64}")

        /** Null if [text] is not a lesson name. The result is safe to use in a file path. */
        fun parse(text: String): LessonId? {
            val parts = text.split('.')
            if (parts.size != 3 || !CHAPTER_ID.matches(parts[0])) return null
            val category = AudioCategory.entries.firstOrNull { it.name == parts[1] } ?: return null
            if (parts[2] != "en" && parts[2] != "ta") return null
            return LessonId(parts[0], category, parts[2])
        }
    }
}

/** The stored content of one chapter. */
data class LessonContent(
    val title: LocalizedText,
    val isSample: Boolean,
    val topics: List<TopicDetail>,
    val sections: Map<ContentSection, List<ContentBlock>>,
)

/** A spoken-friendly script. Each segment becomes one audio file. */
data class LessonScript(val id: LessonId, val title: String, val segments: List<String>) {
    /** Changes when the content or the way it is read changes, which triggers regeneration. */
    val hash: String = MessageDigest.getInstance("SHA-256")
        .digest("$SCRIPT_VERSION\u0000${segments.joinToString("\u0000")}".toByteArray())
        .take(12)
        .joinToString("") { "%02x".format(it) }
}

/** Raise this when the script or formula rules change. */
private const val SCRIPT_VERSION = 1
const val MAX_SEGMENT_LENGTH = 500

private val QUESTIONS = listOf(ContentSection.ONE_LINE, ContentSection.SHORT, ContentSection.DETAILED)

private fun sectionsOf(category: AudioCategory): List<ContentSection> = when (category) {
    AudioCategory.CHAPTER -> ContentSection.entries
    AudioCategory.TOPICS -> emptyList()
    AudioCategory.NOTES -> listOf(ContentSection.SUMMARY, ContentSection.EXAM_POINT, ContentSection.REVISION)
    AudioCategory.FACTS -> listOf(ContentSection.FACT, ContentSection.DEFINITION, ContentSection.DATE_EVENT)
    AudioCategory.QA -> QUESTIONS
    AudioCategory.FORMULAS -> listOf(ContentSection.FORMULA)
    AudioCategory.REVISION -> listOf(
        ContentSection.SUMMARY,
        ContentSection.REVISION,
        ContentSection.EXAM_POINT,
        ContentSection.FORMULA,
    )
}

/** Null if the chapter has nothing of this category. */
fun buildScript(id: LessonId, content: LessonContent): LessonScript? {
    val language = id.language
    val phrases = SpokenPhrases.of(language)
    val parts = mutableListOf<String>()

    fun say(vararg texts: String) {
        val text = texts.joinToString(" ") { sentence(FormulaSpeech.spoken(it.replace("\n", ". "), language)) }
        parts += splitForSpeech(text, MAX_SEGMENT_LENGTH)
    }

    if (id.category == AudioCategory.CHAPTER || id.category == AudioCategory.TOPICS) {
        content.topics.forEach { topic ->
            say(topic.title.forLanguage(language), topic.explanation.forLanguage(language))
            topic.concepts.forEach { say(it.title.forLanguage(language), it.body.forLanguage(language)) }
        }
    }
    sectionsOf(id.category).forEach { section ->
        content.sections[section].orEmpty().forEach { block ->
            val title = block.title.forLanguage(language)
            val body = block.body.forLanguage(language)
            if (section.isQuestion) {
                say("${phrases.question}. $title", "${phrases.answer}. $body")
            } else {
                say(title, body)
            }
        }
    }
    if (parts.isEmpty()) return null

    val chapter = content.title.forLanguage(language)
    val opening = listOfNotNull(
        phrases.sampleNotice.takeIf { content.isSample },
        sentence(chapter),
        sentence(phrases.category(id.category)),
    ).joinToString(" ")
    return LessonScript(id, "$chapter · ${phrases.category(id.category)}", listOf(opening) + parts)
}

/** Ends with a full stop, so the engine pauses between a heading and its text. */
private fun sentence(text: String): String {
    val trimmed = text.trim().replace("..", ".")
    return if (trimmed.isEmpty() || trimmed.last() in ".?!:") trimmed else "$trimmed."
}

/** Splits at sentence ends, then at spaces, so that no piece exceeds [limit]. */
fun splitForSpeech(text: String, limit: Int): List<String> {
    val pieces = mutableListOf<String>()
    var current = ""
    for (word in text.split(Regex("(?<=[.?!])\\s+")).flatMap { if (it.length > limit) it.split(' ') else listOf(it) }) {
        val joined = if (current.isEmpty()) word else "$current $word"
        if (joined.length <= limit) {
            current = joined
        } else {
            if (current.isNotEmpty()) pieces += current
            val chunks = word.chunked(limit)
            pieces += chunks.dropLast(1)
            current = chunks.lastOrNull().orEmpty()
        }
    }
    if (current.isNotBlank()) pieces += current
    return pieces
}
