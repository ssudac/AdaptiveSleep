package com.example.adaptivesleep.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TmrCardDao {

    @Query("SELECT * FROM tmr_cards ORDER BY createdAtMillis DESC")
    fun getAllCards(): Flow<List<TmrCardEntity>>

    @Query("SELECT * FROM tmr_cards WHERE isArmedForTonight = 1 ORDER BY createdAtMillis ASC")
    fun getArmedCards(): Flow<List<TmrCardEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCard(card: TmrCardEntity): Long

    @Update
    suspend fun updateCards(cards: List<TmrCardEntity>)

    @Query("UPDATE tmr_cards SET isArmedForTonight = :armed WHERE id = :id")
    suspend fun setCardArmed(id: Long, armed: Boolean)

    @Query("UPDATE tmr_cards SET timesCuedOvernight = timesCuedOvernight + 1 WHERE id = :id")
    suspend fun incrementCuedCount(id: Long)

    @Query("UPDATE tmr_cards SET lastRecallResult = :result WHERE id = :id")
    suspend fun updateRecallResult(id: Long, result: String)

    @Query("DELETE FROM tmr_cards WHERE id = :id")
    suspend fun deleteCardById(id: Long)
}

@Dao
interface HypnagogicInsightDao {

    @Query("SELECT * FROM hypnagogic_insights ORDER BY createdAtMillis DESC")
    fun getAllInsights(): Flow<List<HypnagogicInsightEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInsight(insight: HypnagogicInsightEntity): Long

    @Query("DELETE FROM hypnagogic_insights WHERE id = :id")
    suspend fun deleteInsightById(id: Long)
}

@Dao
interface CognitiveCheckDao {

    @Query("SELECT * FROM cognitive_checks ORDER BY timestampMillis DESC")
    fun getAllChecks(): Flow<List<CognitiveCheckEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCheck(check: CognitiveCheckEntity): Long

    @Query("DELETE FROM cognitive_checks WHERE id = :id")
    suspend fun deleteCheckById(id: Long)
}
