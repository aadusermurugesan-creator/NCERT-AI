package com.ncertpathshala.ai.data.repository

import com.ncertpathshala.ai.core.database.TestResultEntity
import com.ncertpathshala.ai.domain.analytics.ChapterScore
import com.ncertpathshala.ai.domain.analytics.TestRecord
import com.ncertpathshala.ai.domain.exam.TestKind
import com.ncertpathshala.ai.domain.model.LocalizedText
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** The local calendar day of [millis] as "yyyy-MM-dd". */
fun dayOf(millis: Long): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(millis))

/** The seven days ending with the day of [now], oldest first. */
fun lastSevenDays(now: Long): List<String> = (6 downTo 0).map { back ->
    val calendar = Calendar.getInstance()
    calendar.timeInMillis = now
    calendar.add(Calendar.DAY_OF_YEAR, -back)
    dayOf(calendar.timeInMillis)
}

private fun encodeChapters(chapters: List<ChapterScore>): String = JsonArray(
    chapters.map {
        JsonObject(
            mapOf(
                "chapterId" to JsonPrimitive(it.chapterId),
                "subject" to JsonPrimitive(it.subjectId),
                "correct" to JsonPrimitive(it.correct),
                "incorrect" to JsonPrimitive(it.incorrect),
            ),
        )
    },
).toString()

private fun decodeChapters(text: String): List<ChapterScore> = runCatching {
    Json.parseToJsonElement(text).jsonArray.map {
        val row = it.jsonObject
        ChapterScore(
            row.getValue("chapterId").jsonPrimitive.content,
            row.getValue("subject").jsonPrimitive.content,
            row.getValue("correct").jsonPrimitive.int,
            row.getValue("incorrect").jsonPrimitive.int,
        )
    }
}.getOrDefault(emptyList())

fun TestRecord.toEntity(synced: Boolean) = TestResultEntity(
    id, kind.name, label.en, label.ta, subjectId, finishedAt, correct, incorrect, unanswered,
    score, maxScore, encodeChapters(chapters), synced,
)

/** Null for a kind written by a newer version of the app. */
fun TestResultEntity.toRecord(): TestRecord? {
    val testKind = TestKind.entries.firstOrNull { it.name == kind } ?: return null
    return TestRecord(
        id, testKind, LocalizedText(labelEn, labelTa), subjectId, finishedAt, correct, incorrect,
        unanswered, score, maxScore, decodeChapters(chapters),
    )
}
