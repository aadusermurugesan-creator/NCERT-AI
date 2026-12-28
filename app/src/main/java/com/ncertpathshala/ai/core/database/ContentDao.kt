package com.ncertpathshala.ai.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/* Query results. Each column name matches a property name. */

data class ChapterRow(val id: String, val number: Int, val isSample: Boolean, val titleEn: String, val titleTa: String)

data class ChapterDetailRow(
    val id: String,
    val classLevel: Int,
    val subjectId: String,
    val sourceRef: String,
    val sourceTitle: String,
    val publisher: String,
    val edition: String,
    val license: String,
    val isSample: Boolean,
    val titleEn: String,
    val titleTa: String,
)

data class TopicRow(val id: String, val titleEn: String, val titleTa: String)

data class TopicDetailRow(
    val id: String,
    val chapterId: String,
    val isSample: Boolean,
    val titleEn: String,
    val titleTa: String,
    val bodyEn: String,
    val bodyTa: String,
)

data class BlockRow(val id: String, val titleEn: String, val titleTa: String, val bodyEn: String, val bodyTa: String)

data class OptionRow(
    val questionId: String,
    val chapterId: String,
    val subjectId: String,
    val explanationEn: String?,
    val explanationTa: String?,
    val isSample: Boolean,
    val questionEn: String,
    val questionTa: String,
    val isCorrect: Boolean,
    val optionEn: String,
    val optionTa: String,
)

data class LinkRow(
    val itemId: String,
    val kind: String,
    val chapterId: String,
    val section: String?,
    val isSample: Boolean,
    val titleEn: String,
    val titleTa: String,
)

/** One entry of a visual with the text of both languages. */
data class VisualItemRow(
    val id: String,
    val visualId: String,
    val parentId: String?,
    val role: String,
    val titleEn: String,
    val titleTa: String,
    val labelEn: String?,
    val labelTa: String?,
    val detailEn: String?,
    val detailTa: String?,
)

data class VisualRow(val id: String, val type: String, val titleEn: String, val titleTa: String)

/** Every row of one content pack. */
data class ContentRows(
    val pack: ContentPackEntity,
    val source: SourceDocumentEntity,
    val books: List<BookEntity>,
    val chapters: List<ChapterEntity>,
    val topics: List<TopicEntity>,
    val concepts: List<ConceptEntity>,
    val summaries: List<SummaryEntity>,
    val questions: List<QuestionEntity>,
    val answers: List<AnswerEntity>,
    val translations: List<TranslationEntity>,
    val visuals: List<VisualEntity> = emptyList(),
    val visualItems: List<VisualItemEntity> = emptyList(),
)

@Dao
interface ContentDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertClasses(rows: List<ClassEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSubjects(rows: List<SubjectEntity>)

    @Query("SELECT level FROM classes ORDER BY level")
    fun observeClassLevels(): Flow<List<Int>>

    @Query("SELECT id FROM subjects ORDER BY position")
    fun observeSubjectIds(): Flow<List<String>>

    @Query("SELECT version FROM content_packs WHERE id = :packId")
    suspend fun packVersion(packId: String): Int?

    /* Replacing a pack: deleting the source cascades to everything below it. */

    @Query("DELETE FROM source_documents WHERE id = :sourceId")
    suspend fun deleteSource(sourceId: String)

    @Query("DELETE FROM translations WHERE packId = :packId")
    suspend fun deleteTranslations(packId: String)

    @Query("DELETE FROM content_packs WHERE id = :packId")
    suspend fun deletePack(packId: String)

    @Insert suspend fun insertPack(row: ContentPackEntity)
    @Insert suspend fun insertSource(row: SourceDocumentEntity)
    @Insert suspend fun insertBooks(rows: List<BookEntity>)
    @Insert suspend fun insertChapters(rows: List<ChapterEntity>)
    @Insert suspend fun insertTopics(rows: List<TopicEntity>)
    @Insert suspend fun insertConcepts(rows: List<ConceptEntity>)
    @Insert suspend fun insertSummaries(rows: List<SummaryEntity>)
    @Insert suspend fun insertQuestions(rows: List<QuestionEntity>)
    @Insert suspend fun insertAnswers(rows: List<AnswerEntity>)
    @Insert suspend fun insertTranslations(rows: List<TranslationEntity>)
    @Insert suspend fun insertVisuals(rows: List<VisualEntity>)
    @Insert suspend fun insertVisualItems(rows: List<VisualItemEntity>)

    /** All or nothing: a failure leaves the previous version in place. */
    @Transaction
    suspend fun replacePack(rows: ContentRows) {
        deleteSource(rows.source.id)
        deleteTranslations(rows.pack.id)
        deletePack(rows.pack.id)
        insertPack(rows.pack)
        insertSource(rows.source)
        insertBooks(rows.books)
        insertChapters(rows.chapters)
        insertTopics(rows.topics)
        insertConcepts(rows.concepts)
        insertSummaries(rows.summaries)
        insertQuestions(rows.questions)
        insertAnswers(rows.answers)
        insertTranslations(rows.translations)
        insertVisuals(rows.visuals)
        insertVisualItems(rows.visualItems)
    }

    @Query("SELECT COUNT(*) FROM visuals WHERE chapterId = :chapterId")
    fun observeVisualCount(chapterId: String): Flow<Int>

    @Query(
        """
        SELECT v.id AS id, v.type AS type, en.text AS titleEn, ta.text AS titleTa
        FROM visuals v
        JOIN translations en ON en.entityId = v.id AND en.field = 'title' AND en.language = 'en'
        JOIN translations ta ON ta.entityId = v.id AND ta.field = 'title' AND ta.language = 'ta'
        WHERE v.chapterId = :chapterId
        ORDER BY v.position
        """,
    )
    fun observeVisuals(chapterId: String): Flow<List<VisualRow>>

    /** All entries of the chapter's visuals, in display order. */
    @Query(
        """
        SELECT i.id AS id, i.visualId AS visualId, i.parentId AS parentId, i.role AS role,
            en.text AS titleEn, ta.text AS titleTa, len.text AS labelEn, lta.text AS labelTa,
            den.text AS detailEn, dta.text AS detailTa
        FROM visual_items i
        JOIN visuals v ON v.id = i.visualId
        JOIN translations en ON en.entityId = i.id AND en.field = 'title' AND en.language = 'en'
        JOIN translations ta ON ta.entityId = i.id AND ta.field = 'title' AND ta.language = 'ta'
        LEFT JOIN translations len ON len.entityId = i.id AND len.field = 'label' AND len.language = 'en'
        LEFT JOIN translations lta ON lta.entityId = i.id AND lta.field = 'label' AND lta.language = 'ta'
        LEFT JOIN translations den ON den.entityId = i.id AND den.field = 'detail' AND den.language = 'en'
        LEFT JOIN translations dta ON dta.entityId = i.id AND dta.field = 'detail' AND dta.language = 'ta'
        WHERE v.chapterId = :chapterId
        ORDER BY i.visualId, i.position
        """,
    )
    fun observeVisualItems(chapterId: String): Flow<List<VisualItemRow>>

    @Query(
        """
        SELECT c.id AS id, c.number AS number, s.isSample AS isSample, en.text AS titleEn, ta.text AS titleTa
        FROM chapters c
        JOIN books b ON b.id = c.bookId
        JOIN source_documents s ON s.id = b.sourceId
        JOIN translations en ON en.entityId = c.id AND en.field = 'title' AND en.language = 'en'
        JOIN translations ta ON ta.entityId = c.id AND ta.field = 'title' AND ta.language = 'ta'
        WHERE b.classId = :classId AND b.subjectId = :subjectId
        ORDER BY c.number, c.id
        """,
    )
    fun observeChapters(classId: String, subjectId: String): Flow<List<ChapterRow>>

    @Query(
        """
        SELECT c.id AS id, c.number AS number, s.isSample AS isSample, en.text AS titleEn, ta.text AS titleTa
        FROM chapters c
        JOIN books b ON b.id = c.bookId
        JOIN source_documents s ON s.id = b.sourceId
        JOIN translations en ON en.entityId = c.id AND en.field = 'title' AND en.language = 'en'
        JOIN translations ta ON ta.entityId = c.id AND ta.field = 'title' AND ta.language = 'ta'
        WHERE s.isSample = 1
        ORDER BY c.number, c.id
        """,
    )
    fun observeSampleChapters(): Flow<List<ChapterRow>>

    @Query(
        """
        SELECT c.id AS id, c.number AS number, s.isSample AS isSample, en.text AS titleEn, ta.text AS titleTa
        FROM chapters c
        JOIN books b ON b.id = c.bookId
        JOIN classes k ON k.id = b.classId
        JOIN source_documents s ON s.id = b.sourceId
        JOIN translations en ON en.entityId = c.id AND en.field = 'title' AND en.language = 'en'
        JOIN translations ta ON ta.entityId = c.id AND ta.field = 'title' AND ta.language = 'ta'
        ORDER BY k.level, c.number, c.id
        """,
    )
    fun observeAllChapters(): Flow<List<ChapterRow>>

    @Query(
        """
        SELECT c.id AS id, k.level AS classLevel, b.subjectId AS subjectId, c.sourceRef AS sourceRef,
            s.title AS sourceTitle, s.publisher AS publisher, s.edition AS edition, s.license AS license,
            s.isSample AS isSample, en.text AS titleEn, ta.text AS titleTa
        FROM chapters c
        JOIN books b ON b.id = c.bookId
        JOIN classes k ON k.id = b.classId
        JOIN source_documents s ON s.id = b.sourceId
        JOIN translations en ON en.entityId = c.id AND en.field = 'title' AND en.language = 'en'
        JOIN translations ta ON ta.entityId = c.id AND ta.field = 'title' AND ta.language = 'ta'
        WHERE c.id = :chapterId
        """,
    )
    fun observeChapter(chapterId: String): Flow<ChapterDetailRow?>

    @Query(
        """
        SELECT t.id AS id, en.text AS titleEn, ta.text AS titleTa
        FROM topics t
        JOIN translations en ON en.entityId = t.id AND en.field = 'title' AND en.language = 'en'
        JOIN translations ta ON ta.entityId = t.id AND ta.field = 'title' AND ta.language = 'ta'
        WHERE t.chapterId = :chapterId
        ORDER BY t.position
        """,
    )
    fun observeTopics(chapterId: String): Flow<List<TopicRow>>

    @Query(
        """
        SELECT DISTINCT kind FROM summaries WHERE chapterId = :chapterId
        UNION SELECT DISTINCT type FROM questions WHERE chapterId = :chapterId
        """,
    )
    fun observeSectionNames(chapterId: String): Flow<List<String>>

    @Query(
        """
        SELECT t.id AS id, t.chapterId AS chapterId, s.isSample AS isSample,
            en.text AS titleEn, ta.text AS titleTa, ben.text AS bodyEn, bta.text AS bodyTa
        FROM topics t
        JOIN chapters c ON c.id = t.chapterId
        JOIN books b ON b.id = c.bookId
        JOIN source_documents s ON s.id = b.sourceId
        JOIN translations en ON en.entityId = t.id AND en.field = 'title' AND en.language = 'en'
        JOIN translations ta ON ta.entityId = t.id AND ta.field = 'title' AND ta.language = 'ta'
        JOIN translations ben ON ben.entityId = t.id AND ben.field = 'body' AND ben.language = 'en'
        JOIN translations bta ON bta.entityId = t.id AND bta.field = 'body' AND bta.language = 'ta'
        WHERE t.id = :topicId
        """,
    )
    fun observeTopic(topicId: String): Flow<TopicDetailRow?>

    @Query(
        """
        SELECT o.id AS id, en.text AS titleEn, ta.text AS titleTa, ben.text AS bodyEn, bta.text AS bodyTa
        FROM concepts o
        JOIN translations en ON en.entityId = o.id AND en.field = 'title' AND en.language = 'en'
        JOIN translations ta ON ta.entityId = o.id AND ta.field = 'title' AND ta.language = 'ta'
        JOIN translations ben ON ben.entityId = o.id AND ben.field = 'body' AND ben.language = 'en'
        JOIN translations bta ON bta.entityId = o.id AND bta.field = 'body' AND bta.language = 'ta'
        WHERE o.topicId = :topicId
        ORDER BY o.position
        """,
    )
    fun observeConcepts(topicId: String): Flow<List<BlockRow>>

    @Query(
        """
        SELECT m.id AS id, en.text AS titleEn, ta.text AS titleTa, ben.text AS bodyEn, bta.text AS bodyTa
        FROM summaries m
        JOIN translations en ON en.entityId = m.id AND en.field = 'title' AND en.language = 'en'
        JOIN translations ta ON ta.entityId = m.id AND ta.field = 'title' AND ta.language = 'ta'
        JOIN translations ben ON ben.entityId = m.id AND ben.field = 'body' AND ben.language = 'en'
        JOIN translations bta ON bta.entityId = m.id AND bta.field = 'body' AND bta.language = 'ta'
        WHERE m.chapterId = :chapterId AND m.kind = :kind
        ORDER BY m.position
        """,
    )
    fun observeNotes(chapterId: String, kind: String): Flow<List<BlockRow>>

    @Query(
        """
        SELECT q.id AS id, en.text AS titleEn, ta.text AS titleTa, ben.text AS bodyEn, bta.text AS bodyTa
        FROM questions q
        JOIN answers a ON a.questionId = q.id AND a.isCorrect = 1
        JOIN translations en ON en.entityId = q.id AND en.field = 'text' AND en.language = 'en'
        JOIN translations ta ON ta.entityId = q.id AND ta.field = 'text' AND ta.language = 'ta'
        JOIN translations ben ON ben.entityId = a.id AND ben.field = 'text' AND ben.language = 'en'
        JOIN translations bta ON bta.entityId = a.id AND bta.field = 'text' AND bta.language = 'ta'
        WHERE q.chapterId = :chapterId AND q.type = :type
        ORDER BY q.position
        """,
    )
    fun observeAnsweredQuestions(chapterId: String, type: String): Flow<List<BlockRow>>

    /** One row per option of every multiple-choice question, in display order. */
    @Query(
        """
        SELECT q.id AS questionId, q.chapterId AS chapterId, b.subjectId AS subjectId, een.text AS explanationEn,
            eta.text AS explanationTa, s.isSample AS isSample, qen.text AS questionEn, qta.text AS questionTa,
            a.isCorrect AS isCorrect, aen.text AS optionEn, ata.text AS optionTa
        FROM questions q
        JOIN answers a ON a.questionId = q.id
        JOIN chapters c ON c.id = q.chapterId
        JOIN books b ON b.id = c.bookId
        JOIN source_documents s ON s.id = b.sourceId
        JOIN translations qen ON qen.entityId = q.id AND qen.field = 'text' AND qen.language = 'en'
        JOIN translations qta ON qta.entityId = q.id AND qta.field = 'text' AND qta.language = 'ta'
        JOIN translations aen ON aen.entityId = a.id AND aen.field = 'text' AND aen.language = 'en'
        JOIN translations ata ON ata.entityId = a.id AND ata.field = 'text' AND ata.language = 'ta'
        LEFT JOIN translations een ON een.entityId = q.id AND een.field = 'explanation' AND een.language = 'en'
        LEFT JOIN translations eta ON eta.entityId = q.id AND eta.field = 'explanation' AND eta.language = 'ta'
        WHERE q.type = 'MCQ'
        ORDER BY q.chapterId, q.position, q.id, a.position
        """,
    )
    fun observeChoiceOptions(): Flow<List<OptionRow>>

    /**
     * Matches [pattern] (a LIKE pattern escaped with '\') in either language.
     * Text of a concept leads to its topic. Null filters match everything.
     */
    @Query(
        """
        SELECT DISTINCT i.itemId AS itemId, i.kind AS kind, i.chapterId AS chapterId, i.section AS section,
            s.isSample AS isSample, en.text AS titleEn, ta.text AS titleTa
        FROM (
            SELECT id AS textId, id AS itemId, 'CHAPTER' AS kind, id AS chapterId, NULL AS section,
                'title' AS titleField FROM chapters
            UNION ALL SELECT id, id, 'TOPIC', chapterId, NULL, 'title' FROM topics
            UNION ALL SELECT o.id, t.id, 'TOPIC', t.chapterId, NULL, 'title'
                FROM concepts o JOIN topics t ON t.id = o.topicId
            UNION ALL SELECT id, id, 'NOTE', chapterId, kind, 'title' FROM summaries
            UNION ALL SELECT id, id, 'QUESTION', chapterId, type, 'text' FROM questions WHERE type != 'MCQ'
            UNION ALL SELECT a.id, q.id, 'QUESTION', q.chapterId, q.type, 'text'
                FROM answers a JOIN questions q ON q.id = a.questionId WHERE q.type != 'MCQ'
        ) AS i
        JOIN translations m ON m.entityId = i.textId
        JOIN chapters c ON c.id = i.chapterId
        JOIN books b ON b.id = c.bookId
        JOIN source_documents s ON s.id = b.sourceId
        JOIN translations en ON en.entityId = i.itemId AND en.field = i.titleField AND en.language = 'en'
        JOIN translations ta ON ta.entityId = i.itemId AND ta.field = i.titleField AND ta.language = 'ta'
        WHERE m.text LIKE :pattern ESCAPE '\'
            AND (:classId IS NULL OR b.classId = :classId)
            AND (:subjectId IS NULL OR b.subjectId = :subjectId)
        ORDER BY i.chapterId, i.kind, i.itemId
        LIMIT 50
        """,
    )
    fun search(pattern: String, classId: String?, subjectId: String?): Flow<List<LinkRow>>
}
