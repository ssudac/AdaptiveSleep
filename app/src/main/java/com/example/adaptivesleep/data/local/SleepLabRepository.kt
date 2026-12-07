package com.example.adaptivesleep.data.local

import kotlinx.coroutines.flow.Flow

/**
 * Repository abstracting Room SleepExperimentDao operations for Sleep Lab ViewModel logic.
 */
class SleepLabRepository(private val experimentDao: SleepExperimentDao) {

    val allExperiments: Flow<List<SleepExperimentEntity>> = experimentDao.getAllExperiments()

    val activeExperiment: Flow<SleepExperimentEntity?> = experimentDao.getActiveExperiment()

    suspend fun startNewExperiment(
        title: String,
        armAProtocol: String,
        armBProtocol: String,
        targetNightsPerArm: Int = 4
    ): Long {
        experimentDao.deactivateAllExperiments()
        val entity = SleepExperimentEntity(
            title = title,
            armAProtocol = armAProtocol,
            armBProtocol = armBProtocol,
            targetNightsPerArm = targetNightsPerArm,
            isActive = true,
            startedAtMillis = System.currentTimeMillis()
        )
        return experimentDao.insertExperiment(entity)
    }

    suspend fun completeExperiment(id: Long) {
        experimentDao.completeExperiment(id, System.currentTimeMillis())
    }

    suspend fun stopActiveExperiment() {
        experimentDao.deactivateAllExperiments()
    }

    suspend fun deleteExperiment(id: Long) {
        experimentDao.deleteExperimentById(id)
    }
}
