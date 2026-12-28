package com.ncertpathshala.ai.domain.sync

import com.ncertpathshala.ai.domain.analytics.ChapterScore
import com.ncertpathshala.ai.domain.analytics.TestRecord
import com.ncertpathshala.ai.domain.exam.TestKind
import com.ncertpathshala.ai.domain.model.AuthState
import com.ncertpathshala.ai.domain.model.LocalizedText
import com.ncertpathshala.ai.domain.model.SyncStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

/*
 * Copies bookmarks, lesson completion, notes, test results and study time between this
 * device and users/{uid} in the cloud. Keep the document layout in step with
 * firestore.rules.
 */

/** A bookmark, completion or note, including its removal. The newest change wins. */
data class StudyItem(
    val type: String,
    val itemId: String,
    /** Bookmark: the item kind. Completion and note: the chapter ID. */
    val extra: String,
    val body: String,
    val deleted: Boolean,
    val updatedAt: Long,
) {
    companion object {
        const val BOOKMARK = "bookmark"
        const val PROGRESS = "progress"
        const val NOTE = "note"
    }
}

/** Study time recorded by one device on one day. Only that device raises it. */
data class DeviceTime(val day: String, val deviceId: String, val seconds: Int)

/** The device side. "Pending" means not yet accepted by the server. */
interface LocalStudyData {
    suspend fun pendingItems(): List<StudyItem>
    suspend fun pendingResults(): List<TestRecord>
    suspend fun pendingTimes(): List<DeviceTime>

    /** Does nothing if the row changed after it was read. */
    suspend fun markItemSynced(item: StudyItem)
    suspend fun markResultSynced(id: String)
    suspend fun markTimeSynced(time: DeviceTime)

    /** Stores server data, unless [stillOwner] says the account has changed meanwhile. */
    suspend fun applyRemote(
        items: List<StudyItem>,
        results: List<TestRecord>,
        times: List<DeviceTime>,
        stillOwner: () -> Boolean,
    )

    /** Changes and results waiting to be sent; study time is not counted here. */
    fun observePendingChanges(): Flow<Int>

    /** Everything that would be lost if the device were cleared now. */
    suspend fun unsyncedCount(): Int
}

/** The signed-in student's cloud collections. Both functions throw on failure. */
interface CloudStudyStore {
    /** Reads from the server, never from a cache. */
    suspend fun list(uid: String, collection: String): List<Map<String, Any?>>

    /** Returns once the server has accepted the write. */
    suspend fun write(uid: String, collection: String, id: String, fields: Map<String, Any>)
}

const val ITEMS = "study"
const val RESULTS = "results"
const val TIMES = "studyTime"

fun StudyItem.documentId() = "${type}_$itemId"

fun StudyItem.toDocument(): Map<String, Any> = mapOf(
    "type" to type,
    "itemId" to itemId,
    "extra" to extra,
    "body" to body,
    "deleted" to deleted,
    "updatedAt" to updatedAt,
)

fun itemFromDocument(data: Map<String, Any?>): StudyItem? {
    val type = data["type"] as? String
    if (type != StudyItem.BOOKMARK && type != StudyItem.PROGRESS && type != StudyItem.NOTE) return null
    return StudyItem(
        type = type,
        itemId = data["itemId"] as? String ?: return null,
        extra = data["extra"] as? String ?: return null,
        body = data["body"] as? String ?: return null,
        deleted = data["deleted"] as? Boolean ?: return null,
        updatedAt = (data["updatedAt"] as? Number)?.toLong() ?: return null,
    )
}

fun TestRecord.toDocument(): Map<String, Any> = mapOf(
    "id" to id,
    "kind" to kind.name,
    "labelEn" to label.en,
    "labelTa" to label.ta,
    "subject" to subjectId,
    "finishedAt" to finishedAt,
    "correct" to correct,
    "incorrect" to incorrect,
    "unanswered" to unanswered,
    "score" to score,
    "maxScore" to maxScore,
    "chapters" to chapters.map {
        mapOf(
            "chapterId" to it.chapterId,
            "subject" to it.subjectId,
            "correct" to it.correct,
            "incorrect" to it.incorrect,
        )
    },
)

fun resultFromDocument(data: Map<String, Any?>): TestRecord? {
    fun number(name: String) = data[name] as? Number
    val chapters = (data["chapters"] as? List<*>).orEmpty().mapNotNull { row ->
        val map = row as? Map<*, *> ?: return@mapNotNull null
        ChapterScore(
            chapterId = map["chapterId"] as? String ?: return@mapNotNull null,
            subjectId = map["subject"] as? String ?: return@mapNotNull null,
            correct = (map["correct"] as? Number)?.toInt() ?: return@mapNotNull null,
            incorrect = (map["incorrect"] as? Number)?.toInt() ?: return@mapNotNull null,
        )
    }
    return TestRecord(
        id = data["id"] as? String ?: return null,
        kind = TestKind.entries.firstOrNull { it.name == data["kind"] } ?: return null,
        label = LocalizedText(data["labelEn"] as? String ?: "", data["labelTa"] as? String ?: ""),
        subjectId = data["subject"] as? String ?: "",
        finishedAt = number("finishedAt")?.toLong() ?: return null,
        correct = number("correct")?.toInt() ?: return null,
        incorrect = number("incorrect")?.toInt() ?: return null,
        unanswered = number("unanswered")?.toInt() ?: return null,
        score = number("score")?.toDouble() ?: return null,
        maxScore = number("maxScore")?.toDouble() ?: return null,
        chapters = chapters,
    )
}

fun DeviceTime.documentId() = "${day}_$deviceId"

fun DeviceTime.toDocument(): Map<String, Any> =
    mapOf("day" to day, "deviceId" to deviceId, "seconds" to seconds)

fun timeFromDocument(data: Map<String, Any?>): DeviceTime? {
    val day = data["day"] as? String ?: return null
    val deviceId = data["deviceId"] as? String ?: return null
    val seconds = (data["seconds"] as? Number)?.toInt() ?: return null
    return DeviceTime(day, deviceId, seconds)
}

private const val WRITE_TIMEOUT_MILLIS = 10_000L
private const val SETTLE_MILLIS = 3_000L

class StudySync(
    private val local: LocalStudyData,
    private val cloud: CloudStudyStore,
    private val currentUid: () -> String?,
) {
    private val mutex = Mutex()
    private val _status = MutableStateFlow(SyncStatus.IDLE)
    val status: StateFlow<SyncStatus> = _status.asStateFlow()

    /**
     * Runs until cancelled. Syncs only while the signed-in account is also the owner of the
     * data on the device, which the profile sync establishes. [reconnected] (and each retry)
     * reads and writes; a new local change only writes.
     */
    @OptIn(FlowPreview::class)
    suspend fun run(auth: Flow<AuthState>, ownerUid: Flow<String?>, reconnected: Flow<Any>) {
        combine(auth, ownerUid) { state, owner -> (state as? AuthState.SignedIn)?.uid?.takeIf { it == owner } }
            .distinctUntilChanged()
            .collectLatest { uid ->
                if (uid == null) {
                    _status.value = SyncStatus.IDLE
                    return@collectLatest
                }
                merge(
                    reconnected.map { true }.onStart { emit(true) },
                    local.observePendingChanges().distinctUntilChanged()
                        .filter { it > 0 }.debounce(SETTLE_MILLIS).map { false },
                ).collect { pull -> sync(uid, pull) }
            }
    }

    /** Returns true only if everything pending was accepted. */
    suspend fun sync(uid: String, pull: Boolean): Boolean = mutex.withLock {
        _status.value = SyncStatus.SYNCING
        val done = try {
            if (pull) download(uid)
            upload(uid)
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            false
        }
        _status.value = if (done) SyncStatus.SYNCED else SyncStatus.FAILED
        done
    }

    private suspend fun download(uid: String) {
        val items = cloud.list(uid, ITEMS).mapNotNull(::itemFromDocument)
        val results = cloud.list(uid, RESULTS).mapNotNull(::resultFromDocument)
        val times = cloud.list(uid, TIMES).mapNotNull(::timeFromDocument)
        local.applyRemote(items, results, times) { currentUid() == uid }
    }

    private suspend fun upload(uid: String): Boolean {
        var allAccepted = true

        /* False ends the upload: no reply means offline, so the rest would only wait too. */
        suspend fun send(collection: String, id: String, fields: Map<String, Any>, sent: suspend () -> Unit): Boolean {
            if (currentUid() != uid) return false
            try {
                withTimeoutOrNull(WRITE_TIMEOUT_MILLIS) { cloud.write(uid, collection, id, fields) }
                    ?: return false
                sent()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                // Refused, for example because the server has a newer change. Keep going.
                allAccepted = false
            }
            return true
        }

        for (item in local.pendingItems()) {
            if (!send(ITEMS, item.documentId(), item.toDocument()) { local.markItemSynced(item) }) return false
        }
        for (result in local.pendingResults()) {
            if (!send(RESULTS, result.id, result.toDocument()) { local.markResultSynced(result.id) }) return false
        }
        for (time in local.pendingTimes()) {
            if (!send(TIMES, time.documentId(), time.toDocument()) { local.markTimeSynced(time) }) return false
        }
        return allAccepted
    }
}
