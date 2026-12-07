package com.example.adaptivesleep.data.local

import com.example.adaptivesleep.data.model.TmrAcousticMotif
import kotlinx.coroutines.flow.Flow

/**
 * Repository abstracting Room DAOs for the Cognitive Sleep Lab:
 * - Targeted Memory Reactivation (TMR) deck management & 50/50 blind Cued vs. Uncued splitting
 * - MIT Dormio N1 Hypnagogic Insight Journal
 * - 60-Second Morning Recall & Fluid Cognition Checks
 */
class CognitiveLabRepository(
    private val tmrCardDao: TmrCardDao,
    private val insightDao: HypnagogicInsightDao,
    private val cognitiveCheckDao: CognitiveCheckDao
) {
    val allTmrCards: Flow<List<TmrCardEntity>> = tmrCardDao.getAllCards()
    val armedTmrCards: Flow<List<TmrCardEntity>> = tmrCardDao.getArmedCards()
    val allInsights: Flow<List<HypnagogicInsightEntity>> = insightDao.getAllInsights()
    val allCognitiveChecks: Flow<List<CognitiveCheckEntity>> = cognitiveCheckDao.getAllChecks()

    suspend fun addTmrCard(
        frontPrompt: String,
        backAnswer: String,
        cueWord: String,
        motif: TmrAcousticMotif
    ): Long {
        return tmrCardDao.insertCard(
            TmrCardEntity(
                frontPrompt = frontPrompt.trim(),
                backAnswer = backAnswer.trim(),
                cueWord = cueWord.trim(),
                motifKey = motif.name,
                isArmedForTonight = true,
                assignedToCuedArm = true,
                timesCuedOvernight = 0,
                lastRecallResult = "NONE",
                createdAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun toggleCardArmed(id: Long, armed: Boolean) {
        tmrCardDao.setCardArmed(id, armed)
    }

    /**
     * Deterministically splits armed cards 50/50 into Cued (replayed in NREM) and Uncued Control
     * (withheld overnight) and resets overnight cue counters so the morning check measures real TMR lift.
     */
    suspend fun armDeckWithBalancedSplit(allCards: List<TmrCardEntity>): List<TmrCardEntity> {
        val armed = allCards.filter { it.isArmedForTonight }
        if (armed.isEmpty()) return emptyList()

        val shuffled = armed.shuffled()
        val cuedTarget = (shuffled.size + 1) / 2 // 1 -> 1 cued; 2 -> 1 cued / 1 uncued; 4 -> 2/2; 6 -> 3/3
        val updated = shuffled.mapIndexed { idx, card ->
            card.copy(
                assignedToCuedArm = idx < cuedTarget,
                timesCuedOvernight = 0,
                lastRecallResult = "NONE"
            )
        }
        tmrCardDao.updateCards(updated)
        return updated
    }

    suspend fun recordOvernightCueDelivered(cardId: Long) {
        tmrCardDao.incrementCuedCount(cardId)
    }

    suspend fun saveRecallResult(cardId: Long, recalled: Boolean) {
        tmrCardDao.updateRecallResult(cardId, if (recalled) "RECALLED" else "MISSED")
    }

    suspend fun deleteTmrCard(id: Long) {
        tmrCardDao.deleteCardById(id)
    }

    suspend fun saveHypnagogicInsight(
        problemPrompt: String,
        capturedInsight: String,
        napDurationSeconds: Long,
        cyclesCompleted: Int
    ): Long {
        return insightDao.insertInsight(
            HypnagogicInsightEntity(
                problemPrompt = problemPrompt.trim(),
                capturedInsight = capturedInsight.trim(),
                napDurationSeconds = napDurationSeconds,
                cyclesCompleted = cyclesCompleted.coerceAtLeast(1),
                createdAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteInsight(id: Long) {
        insightDao.deleteInsightById(id)
    }

    suspend fun saveCognitiveCheck(check: CognitiveCheckEntity): Long {
        return cognitiveCheckDao.insertCheck(check)
    }
}
