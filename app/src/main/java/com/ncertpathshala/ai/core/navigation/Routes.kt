package com.ncertpathshala.ai.core.navigation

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
    const val ANALYTICS = "analytics"
    const val AI_ASSISTANT = "ai_assistant"
    const val PYQ = "pyq"
    const val MOCK = "mock"
    const val MOCK_TEST = "mock_test"
    const val QUIZ = "quiz"
    const val PLAYER = "player"

    const val AREA_CLASSES = "area_classes/{area}"
    const val SUBJECTS = "subjects/{classLevel}?area={area}"
    const val CHAPTERS = "chapters/{classLevel}/{subject}"
    const val TOPICS = "topics"
    const val CONTENT = "content/{topicId}"
    const val QA = "qa/{topicId}"
    const val RESULT = "result/{correct}/{incorrect}/{unanswered}"

    fun areaClasses(area: SubjectArea) = "area_classes/${area.name}"

    fun subjects(classLevel: Int, area: SubjectArea? = null) =
        "subjects/$classLevel" + (area?.let { "?area=${it.name}" } ?: "")

    fun chapters(classLevel: Int, subject: Subject) = "chapters/$classLevel/${subject.name}"

    fun content(topicId: String) = "content/$topicId"

    fun qa(topicId: String) = "qa/$topicId"

    fun result(correct: Int, incorrect: Int, unanswered: Int) =
        "result/$correct/$incorrect/$unanswered"
}
