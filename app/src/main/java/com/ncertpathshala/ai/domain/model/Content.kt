package com.ncertpathshala.ai.domain.model

/*
 * Study content. Every text exists in Tamil and English under one stable ID, so the
 * app can switch language without moving to a different item.
 */

data class LocalizedText(val en: String, val ta: String) {
    /** [language] is a language code such as "ta" or "en"; anything else gets English. */
    fun forLanguage(language: String): String = if (language == "ta") ta else en
}

/** Parts of a chapter besides its topics. [isQuestion] parts have a hidden answer. */
enum class ContentSection(val isQuestion: Boolean = false) {
    SUMMARY,
    ONE_LINE(isQuestion = true),
    SHORT(isQuestion = true),
    DETAILED(isQuestion = true),
    FACT,
    DEFINITION,
    FORMULA,
    DATE_EVENT,
    EXAM_POINT,
    REVISION,
}

/** What can be bookmarked or found by search. */
enum class ItemKind { CHAPTER, TOPIC, NOTE, QUESTION }

/** Where a piece of content came from. [isSample] content is not official material. */
data class SourceInfo(
    val title: String,
    val publisher: String,
    val edition: String,
    val license: String,
    val isSample: Boolean,
)

data class ChapterItem(
    val id: String,
    val number: Int,
    val title: LocalizedText,
    val isSample: Boolean,
)

data class TopicItem(val id: String, val title: LocalizedText)

data class ChapterDetail(
    val id: String,
    val classLevel: Int,
    val subject: Subject,
    val title: LocalizedText,
    val source: SourceInfo,
    /** Page or section of the source that the chapter is based on. */
    val sourceRef: String,
    val topics: List<TopicItem>,
    val sections: List<ContentSection>,
    val hasVisuals: Boolean = false,
)

enum class VisualType { TIMELINE, FLOW, CONCEPT_MAP, COMPARISON }

/** An [ITEM] is a date, step, branch or comparison row; a [CELL] is one value of a row. */
enum class VisualItemRole { ITEM, COLUMN, CELL }

/** [label] is the date of a timeline entry. [cells] line up with [Visual.columns]. */
data class VisualItem(
    val id: String,
    val title: LocalizedText,
    val label: LocalizedText? = null,
    val detail: LocalizedText? = null,
    val cells: List<LocalizedText> = emptyList(),
)

/** A timeline or diagram. [columns] is used by comparisons only. */
data class Visual(
    val id: String,
    val type: VisualType,
    val title: LocalizedText,
    val items: List<VisualItem>,
    val columns: List<LocalizedText> = emptyList(),
)

/** A titled paragraph. For questions, [title] is the question and [body] the answer. */
data class ContentBlock(val id: String, val title: LocalizedText, val body: LocalizedText)

data class TopicDetail(
    val id: String,
    val chapterId: String,
    val title: LocalizedText,
    val explanation: LocalizedText,
    val concepts: List<ContentBlock>,
    val isSample: Boolean,
    val previousId: String?,
    val nextId: String?,
)

data class McqQuestion(
    val id: String,
    val text: LocalizedText,
    val options: List<LocalizedText>,
    val correctIndex: Int,
    val isSample: Boolean,
    val chapterId: String = "",
    val explanation: LocalizedText? = null,
    /** Null for questions that do not come from the content on the device. */
    val subject: Subject? = null,
)

/** A chapter, topic, note or question shown in search results and bookmarks. */
data class ContentLink(
    val id: String,
    val kind: ItemKind,
    val chapterId: String,
    /** The section that lists a note or question; null for chapters and topics. */
    val section: ContentSection?,
    val title: LocalizedText,
    val isSample: Boolean,
)

/** Null fields mean "any". */
data class SearchFilter(val classLevel: Int? = null, val subject: Subject? = null)

/** The screen the student read most recently. [topicId] or [section] says which. */
data class LastRead(
    val chapterId: String,
    val classLevel: Int,
    val subject: Subject,
    val chapterTitle: LocalizedText,
    val topicId: String?,
    val section: ContentSection?,
)

data class LessonProgress(val completed: Int, val total: Int)

/** Counts for a finished quiz or test. */
data class Score(val correct: Int, val incorrect: Int, val unanswered: Int)
