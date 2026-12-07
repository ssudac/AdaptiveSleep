package com.example.adaptivesleep.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * Room DAO for querying and mutating personal N-of-1 sleep experiments.
 */
@Dao
interface SleepExperimentDao {

    @Query("SELECT * FROM sleep_experiments ORDER BY startedAtMillis DESC")
    fun getAllExperiments(): Flow<List<SleepExperimentEntity>>

    @Query("SELECT * FROM sleep_experiments WHERE isActive = 1 ORDER BY startedAtMillis DESC LIMIT 1")
    fun getActiveExperiment(): Flow<SleepExperimentEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExperiment(experiment: SleepExperimentEntity): Long

    @Query("UPDATE sleep_experiments SET isActive = 0 WHERE isActive = 1")
    suspend fun deactivateAllExperiments()

    @Query("UPDATE sleep_experiments SET isActive = 0, completedAtMillis = :completedAtMillis WHERE id = :id")
    suspend fun completeExperiment(id: Long, completedAtMillis: Long)

    @Query("DELETE FROM sleep_experiments WHERE id = :id")
    suspend fun deleteExperimentById(id: Long)
}
