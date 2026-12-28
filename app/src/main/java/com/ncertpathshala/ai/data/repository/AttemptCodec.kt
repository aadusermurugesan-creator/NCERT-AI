package com.ncertpathshala.ai.data.repository

import com.ncertpathshala.ai.domain.exam.Attempt
import com.ncertpathshala.ai.domain.exam.ClockReading
import com.ncertpathshala.ai.domain.exam.ExamClock
import com.ncertpathshala.ai.domain.exam.MarkingScheme
import com.ncertpathshala.ai.domain.exam.TestConfig
import com.ncertpathshala.ai.domain.exam.TestKind
import com.ncertpathshala.ai.domain.model.LocalizedText
import com.ncertpathshala.ai.domain.model.McqQuestion
import com.ncertpathshala.ai.domain.model.Subject
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import kotlinx.serialization.json.add

/** The stored JSON form of an attempt. */
object AttemptCodec {
    fun encode(attempt: Attempt): String = buildJsonObject {
        val config = attempt.config
        put("id", attempt.id)
        put("kind", config.kind.name)
        put("duration", config.durationSeconds)
        put("marks", config.marking.marksNumerator)
        put("marksOver", config.marking.marksDenominator)
        put("penalty", config.marking.penaltyNumerator)
        put("penaltyOver", config.marking.penaltyDenominator)
        config.label?.let { putText("label", it) }
        config.subject?.let { put("subject", it.name) }
        config.paperId?.let { put("paper", it) }
        putJsonArray("questions") {
            attempt.questions.forEach { question ->
                addJsonObject {
                    put("id", question.id)
                    putText("text", question.text)
                    putJsonArray("options") {
                        question.options.forEach { option ->
                            addJsonObject {
                                put("en", option.en)
                                put("ta", option.ta)
                            }
                        }
                    }
                    put("correct", question.correctIndex)
                    put("sample", question.isSample)
                    put("chapter", question.chapterId)
                    question.explanation?.let { putText("explanation", it) }
                    question.subject?.let { put("subject", it.name) }
                }
            }
        }
        putJsonArray("answers") { attempt.answers.forEach { add(it) } }
        putJsonArray("marked") { attempt.marked.forEach { add(it) } }
        put("index", attempt.index)
        put("startWall", attempt.clock.start.wallMillis)
        put("startElapsed", attempt.clock.start.elapsedMillis)
        put("boot", attempt.clock.start.bootCount)
        put("used", attempt.clock.usedMillis)
        attempt.submittedAt?.let { put("submittedAt", it) }
    }.toString()

    /** Throws if [text] is damaged. */
    fun decode(text: String): Attempt {
        val root = Json.parseToJsonElement(text).jsonObject
        fun value(name: String) = root.getValue(name).jsonPrimitive
        fun optional(name: String) = root[name]?.takeIf { it != JsonNull }
        val questions = root.getValue("questions").jsonArray.map { element ->
            val row = element.jsonObject
            McqQuestion(
                id = row.getValue("id").jsonPrimitive.content,
                text = text(row.getValue("text")),
                options = row.getValue("options").jsonArray.map(::text),
                correctIndex = row.getValue("correct").jsonPrimitive.int,
                isSample = row.getValue("sample").jsonPrimitive.boolean,
                chapterId = row.getValue("chapter").jsonPrimitive.content,
                explanation = row["explanation"]?.let(::text),
                subject = row["subject"]?.let { subject(it.jsonPrimitive.content) },
            )
        }
        val config = TestConfig(
            kind = TestKind.valueOf(value("kind").content),
            durationSeconds = value("duration").int,
            marking = MarkingScheme(
                value("marks").int,
                value("marksOver").int,
                value("penalty").int,
                value("penaltyOver").int,
            ),
            label = optional("label")?.let(::text),
            subject = optional("subject")?.let { subject(it.jsonPrimitive.content) },
            paperId = optional("paper")?.jsonPrimitive?.content,
        )
        return Attempt(
            id = value("id").content,
            config = config,
            questions = questions,
            answers = root.getValue("answers").jsonArray.map { it.jsonPrimitive.int },
            marked = root.getValue("marked").jsonArray.map { it.jsonPrimitive.int }.toSet(),
            index = value("index").int,
            clock = ExamClock(
                ClockReading(value("startWall").long, value("startElapsed").long, value("boot").int),
                value("used").long,
            ),
            submittedAt = optional("submittedAt")?.jsonPrimitive?.long,
        )
    }

    private fun JsonObjectBuilder.putText(name: String, value: LocalizedText) {
        putJsonObject(name) {
            put("en", value.en)
            put("ta", value.ta)
        }
    }

    private fun text(element: JsonElement): LocalizedText {
        val row = element.jsonObject
        return LocalizedText(row.getValue("en").jsonPrimitive.content, row.getValue("ta").jsonPrimitive.content)
    }

    private fun subject(name: String) = Subject.entries.firstOrNull { it.name == name }
}
