package com.example.adaptivesleep.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Local Targeted Memory Reactivation (TMR) study flashcard paired with a distinct DSP harmonic motif
 * and optional short whisper cue word. Automatically split 50/50 into Cued vs. Uncued Control
 * when armed for tonight's sleep so the Morning Recall Check proves genuine personal lift.
 */
@Entity(tableName = "tmr_cards")
data class TmrCardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val frontPrompt: String,
    val backAnswer: String,
    val cueWord: String = "",
    val motifKey: String = "WARM_FIFTH",
    val isArmedForTonight: Boolean = true,
    val assignedToCuedArm: Boolean = true,
    val timesCuedOvernight: Int = 0,
    val lastRecallResult: String = "NONE", // NONE, RECALLED, MISSED
    val createdAtMillis: Long = System.currentTimeMillis()
)

/**
 * Local MIT "Dormio" N1 Hypnagogic Creative Nap Incubator journal entry.
 */
@Entity(tableName = "hypnagogic_insights")
data class HypnagogicInsightEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val problemPrompt: String,
    val capturedInsight: String,
    val napDurationSeconds: Long,
    val cyclesCompleted: Int = 1,
    val createdAtMillis: Long = System.currentTimeMillis()
)

/**
 * Local 60-second Morning Recall & Fluid Working-Memory Micro-Check record.
 */
@Entity(tableName = "cognitive_checks")
data class CognitiveCheckEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val timestampMillis: Long = System.currentTimeMillis(),
    val cuedRecalled: Int = 0,
    val cuedTotal: Int = 0,
    val uncuedRecalled: Int = 0,
    val uncuedTotal: Int = 0,
    val fluidAccuracyPercent: Int = 0,
    val avgReactionMs: Int = 0,
    val fluidReadinessScore: Int = 0,
    val linkedSessionId: Long? = null
)
