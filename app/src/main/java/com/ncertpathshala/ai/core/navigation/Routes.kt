package com.ncertpathshala.ai.core.navigation

import com.ncertpathshala.ai.domain.model.ContentLink
import com.ncertpathshala.ai.domain.model.ContentSection
import com.ncertpathshala.ai.domain.model.ItemKind
import com.ncertpathshala.ai.domain.model.LastRead
import com.ncertpathshala.ai.domain.model.Subject
import com.ncertpathshala.ai.domain.model.SubjectArea

/** Routes of the screens reached from the five tabs, and builders for their arguments. */
object Routes {
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val FORGOT_PASSWORD = "forgot_password"
    const val SETTINGS = "settings"
    const val BOOKMARKS = "bookmarks"
    const val DOWNLOADS = "downloads"
    const val PDF_READER = "pdf_reader"
    const val ANALYTICS = "analytics"
    const val AI_ASSISTANT = "ai_assistant"
    const val PYQ = "pyq"
    const val MOCK = "mock"
    const val EXAM = "exam/{attemptId}"
    const val QUIZ = "quiz"
    const val PLAYER = "player"
    const val AUDIO_QUIZ = "audio_quiz"
    const val AUDIO_LIBRARY = "audio_library"
    const val AI_PRACTICE = "ai_practice"
    const val SEARCH = "search"

    const val AREA_CLASSES = "area_classes/{area}"
    const val SUBJECTS = "subjects/{classLevel}?area={area}"
    const val CHAPTERS = "chapters/{classLevel}/{subject}"
    const val CHAPTER = "chapter/{chapterId}"
    const val CONTENT = "content/{topicId}"
    const val SECTION = "section/{chapterId}/{section}"
    const val VISUALS = "visuals/{chapterId}"
    const val RESULT = "result/{correct}/{incorrect}/{unanswered}"

    fun exam(attemptId: String) = "exam/$attemptId"

    fun areaClasses(area: SubjectArea) = "area_classes/${area.name}"

    fun subjects(classLevel: Int, area: SubjectArea? = null) =
        "subjects/$classLevel" + (area?.let { "?area=${it.name}" } ?: "")

    fun chapters(classLevel: Int, subject: Subject) = "chapters/$classLevel/${subject.name}"

    fun content(topicId: String) = "content/$topicId"

    fun visuals(chapterId: String) = "visuals/$chapterId"

    fun chapter(chapterId: String) = "chapter/$chapterId"

    fun section(chapterId: String, section: ContentSection) = "section/$chapterId/${section.name}"

    /** The screen the student was reading. */
    fun resume(last: LastRead): String {
        val topicId = last.topicId
        val section = last.section
        return when {
            topicId != null -> content(topicId)
            section != null -> section(last.chapterId, section)
            else -> chapter(last.chapterId)
        }
    }

    /** The screen that shows a search result or bookmark. */
    fun link(link: ContentLink): String {
        val section = link.section
        return when {
            link.kind == ItemKind.TOPIC -> content(link.id)
            section != null -> section(link.chapterId, section)
            else -> chapter(link.chapterId)
        }
    }

    fun result(correct: Int, incorrect: Int, unanswered: Int) =
        "result/$correct/$incorrect/$unanswered"
}
