package com.example.adaptivesleep.engine

import com.example.adaptivesleep.data.local.CognitiveCheckEntity
import com.example.adaptivesleep.data.local.HypnagogicInsightEntity
import com.example.adaptivesleep.data.local.SleepSessionEntity
import com.example.adaptivesleep.ui.CognitiveImpactSummary
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Pure scientific logic engine for the Cognitive Sleep Lab:
 * - Tandem SWA + TMR NREM cue scheduler respecting the 3-6s sleep-spindle refractory period
 * - Blind 50/50 Cued vs. Uncued TMR retention lift calculator
 * - 3x3 Spatial N-Back Fluid Working-Memory Sprint generator & Readiness scorer
 * - Longitudinal REM-Shield & Cognitive Impact aggregator for Trends
 */
object CognitiveLabEngine {

    /**
     * Minimum spacing between overnight TMR memory cues (seconds) to honor the 3-6s
     * human sleep-spindle refractory period (Antony et al., Current Biology / Princeton-Northwestern).
     */
    const val MIN_SPINDLE_REFRACTORY_GAP_SECONDS = 5.5

    /**
     * Tandem SWA + TMR Gate:
     * Fires a single memory cue strictly when:
     * 1. Mapping engine confirms safe NREM window (`allowTmrCues == true`, never REM/Awake/Arousal)
     * 2. Not currently inside an active 6-second 50 ms SWA pink noise pulse train (fires cleanly in the 12s rest window)
     * 3. User has armed a TMR study deck with at least one card assigned to the Cued arm
     * 4. At least 5.5 seconds have elapsed since the previous TMR cue
     */
    fun shouldFireOvernightTmrCue(
        allowTmrCues: Boolean,
        isSwaPulseWindowActive: Boolean,
        isDeckArmed: Boolean,
        hasCuedCards: Boolean,
        secondsSinceLastCue: Double
    ): Boolean {
        if (!allowTmrCues) return false
        if (isSwaPulseWindowActive) return false
        if (!isDeckArmed || !hasCuedCards) return false
        return secondsSinceLastCue >= MIN_SPINDLE_REFRACTORY_GAP_SECONDS
    }

    /**
     * Generates the next 3x3 grid cell index (0..8) for the 1-Back or 2-Back fluid sprint,
     * biasing matches to ~38% so the 30-second test yields a balanced, discriminative signal.
     */
    fun generateNextFluidGridCell(
        history: List<Int>,
        nBackLevel: Int,
        random: Random = Random.Default
    ): Int {
        val level = nBackLevel.coerceIn(1, 2)
        if (history.size >= level && random.nextFloat() < 0.38f) {
            return history[history.size - level]
        }
        val forbidden = if (history.size >= level) history[history.size - level] else -1
        val candidates = (0..8).filter { it != forbidden }
        return candidates[random.nextInt(candidates.size)]
    }

    /**
     * Computes normalized accuracy (%) and Morning Fluid Readiness Score (0..100)
     * combining hit rate, false-alarm penalty, reaction speed bonus, and 2-Back difficulty credit.
     */
    fun computeFluidReadinessScore(
        correctMatches: Int,
        totalTargets: Int,
        falseAlarms: Int,
        avgReactionMs: Int,
        nBackLevel: Int
    ): Pair<Int, Int> {
        val safeTargets = totalTargets.coerceAtLeast(1)
        val hitRate = (correctMatches.toDouble() / safeTargets.toDouble()).coerceIn(0.0, 1.0)
        val falseAlarmPenalty = (falseAlarms * 0.08).coerceAtMost(0.45)
        val accuracyPct = ((hitRate - falseAlarmPenalty).coerceIn(0.0, 1.0) * 100.0).roundToInt()

        // Speed score: 350ms -> 100%, 1400ms -> 25%
        val speedScore = if (avgReactionMs <= 0) {
            50.0
        } else {
            val normalized = 1.0 - ((avgReactionMs - 350.0) / 1150.0)
            (normalized.coerceIn(0.20, 1.0) * 100.0)
        }

        val difficultyBonus = if (nBackLevel >= 2 && accuracyPct >= 50) 8.0 else 0.0
        val readiness = ((accuracyPct * 0.72) + (speedScore * 0.28) + difficultyBonus)
            .roundToInt()
            .coerceIn(0, 100)

        return Pair(accuracyPct, readiness)
    }

    /**
     * Computes the personal TMR Retention Lift (Cued Recall % minus Uncued Control Recall %)
     * for a single blind morning check. Returns null if either arm had 0 cards tested.
     */
    fun computeTmrRetentionLiftPercent(check: CognitiveCheckEntity): Int? {
        if (check.cuedTotal <= 0 || check.uncuedTotal <= 0) return null
        val cuedPct = (check.cuedRecalled.toDouble() / check.cuedTotal.toDouble()) * 100.0
        val uncuedPct = (check.uncuedRecalled.toDouble() / check.uncuedTotal.toDouble()) * 100.0
        return (cuedPct - uncuedPct).roundToInt()
    }

    /**
     * Aggregates cumulative REM-Shield protected minutes, overnight TMR cues delivered,
     * average Morning Fluid Readiness Score, and personal TMR Cued vs. Uncued lift.
     */
    fun computeCognitiveImpactSummary(
        sessions: List<SleepSessionEntity>,
        checks: List<CognitiveCheckEntity>,
        insights: List<HypnagogicInsightEntity>
    ): CognitiveImpactSummary {
        val totalProtectedSec = sessions.sumOf { it.remShieldProtectedSeconds }
        val totalRemMinutes = (totalProtectedSec / 60L).toInt()
        val totalCues = sessions.sumOf { it.tmrCuesDelivered }

        val avgFluid = checks
            .filter { it.fluidReadinessScore > 0 }
            .takeIf { it.isNotEmpty() }
            ?.map { it.fluidReadinessScore }
            ?.average()
            ?.roundToInt()

        val lifts = checks.mapNotNull { computeTmrRetentionLiftPercent(it) }
        val avgLift = lifts.takeIf { it.isNotEmpty() }?.average()?.roundToInt()

        return CognitiveImpactSummary(
            totalRemProtectedMinutes = totalRemMinutes,
            totalTmrCuesDelivered = totalCues,
            avgFluidReadinessScore = avgFluid,
            avgTmrRetentionLiftPercent = avgLift,
            completedChecksCount = checks.size,
            insightsCapturedCount = insights.size
        )
    }
}
