package com.ncertpathshala.ai.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface ExamDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putAttempt(row: ExamAttemptEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addResult(row: TestResultEntity)

    /** A submitted test and its result are stored together or not at all. */
    @Transaction
    suspend fun save(attempt: ExamAttemptEntity, result: TestResultEntity?) {
        putAttempt(attempt)
        if (result != null) addResult(result)
    }

    @Query("SELECT * FROM exam_attempts WHERE id = :id")
    suspend fun attempt(id: String): ExamAttemptEntity?

    @Query("SELECT * FROM exam_attempts WHERE submittedAt IS NULL ORDER BY startedAt DESC LIMIT 1")
    fun observeRunning(): Flow<ExamAttemptEntity?>

    @Query("DELETE FROM exam_attempts WHERE id = :id")
    suspend fun delete(id: String)
}
