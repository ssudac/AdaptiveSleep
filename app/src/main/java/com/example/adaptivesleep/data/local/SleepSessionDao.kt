package com.example.adaptivesleep.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * Room DAO for querying and mutating local sleep session history.
 */
@Dao
interface SleepSessionDao {

    @Query("SELECT * FROM sleep_sessions ORDER BY endTimeMillis DESC")
    fun getAllSessions(): Flow<List<SleepSessionEntity>>

    @Query("SELECT * FROM sleep_sessions WHERE endTimeMillis >= :sinceMillis ORDER BY endTimeMillis DESC")
    fun getSessionsSince(sinceMillis: Long): Flow<List<SleepSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: SleepSessionEntity): Long

    @Query("DELETE FROM sleep_sessions WHERE id = :id")
    suspend fun deleteSessionById(id: Long)

    @Query("DELETE FROM sleep_sessions")
    suspend fun clearAllSessions()
}
