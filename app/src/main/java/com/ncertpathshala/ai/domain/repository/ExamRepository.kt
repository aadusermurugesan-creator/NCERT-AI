package com.ncertpathshala.ai.domain.repository

import com.ncertpathshala.ai.domain.exam.Attempt
import com.ncertpathshala.ai.domain.exam.ClockReading
import kotlinx.coroutines.flow.Flow

/** Device clocks used to time tests. */
fun interface ExamTime {
    fun now(): ClockReading
}

interface ExamRepository {
    /** A submitted attempt is also recorded as a result. */
    suspend fun save(attempt: Attempt)

    suspend fun load(id: String): Attempt?

    /** The newest unsubmitted attempt, or null. */
    fun observeRunning(): Flow<Attempt?>

    suspend fun delete(id: String)
}
