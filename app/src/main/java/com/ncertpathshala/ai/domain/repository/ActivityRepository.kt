package com.ncertpathshala.ai.domain.repository

import com.ncertpathshala.ai.domain.analytics.Completion
import com.ncertpathshala.ai.domain.analytics.DayTime
import com.ncertpathshala.ai.domain.analytics.TestRecord
import kotlinx.coroutines.flow.Flow

/** What the student has actually done on the app. Works offline. */
interface ActivityRepository {
    /** Saving a result with the same ID again changes nothing. */
    suspend fun recordResult(record: TestRecord)

    suspend fun addStudyTime(seconds: Int)

    fun observeResults(): Flow<List<TestRecord>>

    fun observeStudyTime(): Flow<List<DayTime>>

    fun observeCompletions(): Flow<List<Completion>>
}
