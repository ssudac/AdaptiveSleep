package com.example.adaptivesleep.data.local

import kotlinx.coroutines.flow.Flow

/**
 * Repository abstracting Room SleepSessionDao operations for ViewModel consumption.
 */
class SleepSessionRepository(private val dao: SleepSessionDao) {

    val allSessions: Flow<List<SleepSessionEntity>> = dao.getAllSessions()

    fun getSessionsSince(sinceMillis: Long): Flow<List<SleepSessionEntity>> =
        dao.getSessionsSince(sinceMillis)

    suspend fun saveSession(session: SleepSessionEntity): Long =
        dao.insertSession(session)

    suspend fun deleteSession(id: Long) =
        dao.deleteSessionById(id)

    suspend fun clearAll() =
        dao.clearAllSessions()
}
