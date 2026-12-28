package com.ncertpathshala.ai.data.content

import com.ncertpathshala.ai.core.database.AnswerEntity
import com.ncertpathshala.ai.core.database.BookEntity
import com.ncertpathshala.ai.core.database.ChapterEntity
import com.ncertpathshala.ai.core.database.ConceptEntity
import com.ncertpathshala.ai.core.database.ContentPackEntity
import com.ncertpathshala.ai.core.database.ContentRows
import com.ncertpathshala.ai.core.database.QuestionEntity
import com.ncertpathshala.ai.core.database.SourceDocumentEntity
import com.ncertpathshala.ai.core.database.SummaryEntity
import com.ncertpathshala.ai.core.database.TopicEntity
import com.ncertpathshala.ai.core.database.TranslationEntity
import com.ncertpathshala.ai.core.database.VisualEntity
import com.ncertpathshala.ai.core.database.VisualItemEntity
import com.ncertpathshala.ai.domain.model.ContentSection
import com.ncertpathshala.ai.domain.model.ProfileLimits
import com.ncertpathshala.ai.domain.model.Subject
import com.ncertpathshala.ai.domain.model.VisualItemRole
import com.ncertpathshala.ai.domain.model.VisualType
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/** The pack does not follow the format in docs/CONTENT_FORMAT.md. */
class ContentFormatException(message: String) : Exception(message)

fun classId(level: Int) = "class_$level"

private const val FORMAT_VERSION = 1
private const val MULTIPLE_CHOICE = "MCQ"
private const val OPTION_COUNT = 4
private val ID_PATTERN = Regex("[a-z0-9_-]{1,64}")

/**
 * Reads and validates a content pack and turns it into database rows.
 * Nothing is imported unless the whole pack is valid.
 */
fun parseContentPack(json: String): ContentRows = try {
    PackReader().read(Json.parseToJsonElement(json) as? JsonObject ?: fail("The pack is not a JSON object"))
} catch (error: IllegalArgumentException) {
    // kotlinx.serialization reports malformed JSON this way.
    throw ContentFormatException("Malformed JSON: ${error.message}")
}

private fun fail(message: String): Nothing = throw ContentFormatException(message)

private class PackReader {
    private val ids = mutableSetOf<String>()
    private val books = mutableListOf<BookEntity>()
    private val chapters = mutableListOf<ChapterEntity>()
    private val topics = mutableListOf<TopicEntity>()
    private val concepts = mutableListOf<ConceptEntity>()
    private val summaries = mutableListOf<SummaryEntity>()
    private val questions = mutableListOf<QuestionEntity>()
    private val answers = mutableListOf<AnswerEntity>()
    private val translations = mutableListOf<TranslationEntity>()
    private val visuals = mutableListOf<VisualEntity>()
    private val visualItems = mutableListOf<VisualItemEntity>()
    private var packId = ""
    private var version = 0

    fun read(root: JsonObject): ContentRows {
        if (root.int("formatVersion") != FORMAT_VERSION) fail("Unsupported formatVersion")
        packId = root.id("packId")
        version = root.int("version")
        if (version < 1) fail("version must be 1 or more")
        val source = readSource(root["source"] as? JsonObject ?: fail("Missing source"))
        root.objects("books").forEach { readBook(it, source.id) }
        if (books.isEmpty()) fail("A pack needs at least one book")
        return ContentRows(
            ContentPackEntity(packId, version), source, books, chapters, topics,
            concepts, summaries, questions, answers, translations, visuals, visualItems,
        )
    }

    private fun readSource(source: JsonObject): SourceDocumentEntity {
        return SourceDocumentEntity(
            id = source.id("id"),
            title = source.string("title"),
            publisher = source.string("publisher"),
            edition = source.string("edition"),
            license = source.string("license"),
            isSample = source.boolean("isSample"),
        )
    }

    private fun readBook(book: JsonObject, sourceId: String) {
        val id = book.id("id")
        val level = book.int("classLevel")
        if (level !in ProfileLimits.CLASS_LEVELS) fail("$id: classLevel must be 6 to 12")
        val subject = book.string("subject")
        if (Subject.entries.none { it.name == subject }) fail("$id: unknown subject $subject")
        books += BookEntity(id, classId(level), subject, sourceId, version)
        book.objects("chapters").forEach { readChapter(it, id) }
    }

    private fun readChapter(chapter: JsonObject, bookId: String) {
        val id = chapter.id("id")
        chapters += ChapterEntity(id, bookId, chapter.int("number"), chapter.string("sourceRef"), version)
        translate(id, "title", chapter)
        chapter.objects("topics").forEachIndexed { index, topic -> readTopic(topic, id, index) }
        chapter.objects("notes").forEachIndexed { index, note ->
            val noteId = note.id("id")
            val kind = note.string("kind")
            if (ContentSection.entries.none { it.name == kind && !it.isQuestion }) {
                fail("$noteId: unknown note kind $kind")
            }
            summaries += SummaryEntity(noteId, id, kind, index)
            translate(noteId, "title", note)
            translate(noteId, "body", note)
        }
        chapter.objects("questions").forEachIndexed { index, question -> readQuestion(question, id, index) }
        chapter.objects("visuals").forEachIndexed { index, visual -> readVisual(visual, id, index) }
    }

    private fun readVisual(visual: JsonObject, chapterId: String, position: Int) {
        val id = visual.id("id")
        val typeName = visual.string("type")
        val type = VisualType.entries.firstOrNull { it.name == typeName }
            ?: fail("$id: unknown visual type $typeName")
        visuals += VisualEntity(id, chapterId, type.name, position)
        translate(id, "title", visual)

        val items = visual.objects("items")
        if (items.isEmpty()) fail("$id: needs at least one item")
        val columns = visual.objects("columns")
        if (type == VisualType.COMPARISON) {
            if (columns.size < 2) fail("$id: a comparison needs at least two columns")
        } else if (columns.isNotEmpty()) {
            fail("$id: only a comparison has columns")
        }
        columns.forEachIndexed { index, column -> readVisualItem(column, id, null, VisualItemRole.COLUMN, index) }

        items.forEachIndexed { index, item ->
            val itemId = readVisualItem(item, id, null, VisualItemRole.ITEM, index)
            // A date is what makes an entry belong to a timeline.
            if (type == VisualType.TIMELINE && item["label"] == null) fail("$itemId: a timeline entry needs a label")
            val cells = item.objects("cells")
            if (cells.size != columns.size) fail("$itemId: needs one cell for each column")
            cells.forEachIndexed { cell, value -> readVisualItem(value, id, itemId, VisualItemRole.CELL, cell) }
        }
    }

    private fun readVisualItem(
        item: JsonObject,
        visualId: String,
        parentId: String?,
        role: VisualItemRole,
        position: Int,
    ): String {
        val id = item.id("id")
        visualItems += VisualItemEntity(id, visualId, parentId, role.name, position)
        translate(id, "title", item)
        // Optional, but never in one language only.
        listOf("label", "detail").forEach { field -> if (item[field] != null) translate(id, field, item) }
        return id
    }

    private fun readTopic(topic: JsonObject, chapterId: String, position: Int) {
        val id = topic.id("id")
        topics += TopicEntity(id, chapterId, position)
        translate(id, "title", topic)
        translate(id, "body", topic)
        topic.objects("concepts").forEachIndexed { index, concept ->
            val conceptId = concept.id("id")
            concepts += ConceptEntity(conceptId, id, index)
            translate(conceptId, "title", concept)
            translate(conceptId, "body", concept)
        }
    }

    private fun readQuestion(question: JsonObject, chapterId: String, position: Int) {
        val id = question.id("id")
        val type = question.string("type")
        val isChoice = type == MULTIPLE_CHOICE
        if (!isChoice && ContentSection.entries.none { it.name == type && it.isQuestion }) {
            fail("$id: unknown question type $type")
        }
        questions += QuestionEntity(id, chapterId, type, position)
        translate(id, "text", question)
        // Optional, but never in one language only.
        if (question["explanation"] != null) translate(id, "explanation", question)

        val options = question.objects("answers")
        val expected = if (isChoice) OPTION_COUNT else 1
        if (options.size != expected) fail("$id: needs exactly $expected answers")
        if (options.count { it.boolean("correct") } != 1) fail("$id: needs exactly one correct answer")
        options.forEachIndexed { index, answer ->
            val answerId = answer.id("id")
            answers += AnswerEntity(answerId, id, index, answer.boolean("correct"))
            translate(answerId, "text", answer)
        }
    }

    /** Requires both languages, so every item stays linked across them. */
    private fun translate(entityId: String, field: String, owner: JsonObject) {
        val text = owner[field] as? JsonObject ?: fail("$entityId: missing $field")
        ProfileLimits.LANGUAGES.forEach { language ->
            translations += TranslationEntity(entityId, field, language, text.string(language), packId)
        }
    }

    private fun JsonObject.primitive(key: String): JsonPrimitive =
        this[key] as? JsonPrimitive ?: fail("Missing value: $key")

    private fun JsonObject.string(key: String): String {
        val value = primitive(key)
        if (!value.isString || value.content.isBlank()) fail("$key must be non-empty text")
        return value.content
    }

    private fun JsonObject.int(key: String): Int =
        primitive(key).content.toIntOrNull() ?: fail("$key must be a whole number")

    private fun JsonObject.boolean(key: String): Boolean =
        primitive(key).content.toBooleanStrictOrNull() ?: fail("$key must be true or false")

    /** IDs are unique across the whole pack because translations are keyed by them. */
    private fun JsonObject.id(key: String): String {
        val value = string(key)
        if (!ID_PATTERN.matches(value)) fail("Invalid ID: $value")
        // packId names the pack itself, not a row.
        if (key == "id" && !ids.add(value)) fail("Duplicate ID: $value")
        return value
    }

    /** A missing list means an empty one. */
    private fun JsonObject.objects(key: String): List<JsonObject> {
        val value = this[key] ?: return emptyList()
        val array = value as? JsonArray ?: fail("$key must be a list")
        return array.map { it as? JsonObject ?: fail("$key must contain objects") }
    }
}
