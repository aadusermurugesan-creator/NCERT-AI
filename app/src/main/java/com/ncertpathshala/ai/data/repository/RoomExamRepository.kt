package com.ncertpathshala.ai.data.repository

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import com.ncertpathshala.ai.core.database.ExamAttemptEntity
import com.ncertpathshala.ai.core.database.ExamDao
import com.ncertpathshala.ai.domain.analytics.testRecord
import com.ncertpathshala.ai.domain.exam.Attempt
import com.ncertpathshala.ai.domain.exam.ClockReading
import com.ncertpathshala.ai.domain.exam.label
import com.ncertpathshala.ai.domain.repository.ExamRepository
import com.ncertpathshala.ai.domain.repository.ExamTime
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class AndroidExamTime(private val context: Context) : ExamTime {
    override fun now() = ClockReading(
        wallMillis = System.currentTimeMillis(),
        elapsedMillis = SystemClock.elapsedRealtime(),
        bootCount = Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, 0),
    )
}

class RoomExamRepository @Inject constructor(private val dao: ExamDao) : ExamRepository {
    override suspend fun save(attempt: Attempt) {
        val row = ExamAttemptEntity(
            attempt.id,
            AttemptCodec.encode(attempt),
            attempt.clock.start.wallMillis,
            attempt.submittedAt,
        )
        val result = attempt.submittedAt?.let { finishedAt ->
            val config = attempt.config
            testRecord(
                attempt.id, config.kind, config.label ?: label(""), config.subject?.name.orEmpty(),
                finishedAt, attempt.result(), attempt.questions, attempt.answers,
            ).toEntity(synced = false)
        }
        dao.save(row, result)
    }

    override suspend fun load(id: String): Attempt? = dao.attempt(id)?.let(::decode)

    override fun observeRunning(): Flow<Attempt?> = dao.observeRunning().map { it?.let(::decode) }

    override suspend fun delete(id: String) = dao.delete(id)

    /** A damaged row is treated as absent rather than stopping the app. */
    private fun decode(row: ExamAttemptEntity) = runCatching { AttemptCodec.decode(row.payload) }.getOrNull()
}
