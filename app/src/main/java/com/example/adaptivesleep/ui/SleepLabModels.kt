package com.example.adaptivesleep.ui

import com.example.adaptivesleep.data.local.CognitiveCheckEntity
import com.example.adaptivesleep.data.local.HypnagogicInsightEntity
import com.example.adaptivesleep.data.local.SleepExperimentEntity
import com.example.adaptivesleep.data.local.TmrCardEntity
import com.example.adaptivesleep.data.model.DormioNapPhase
import com.example.adaptivesleep.data.model.HrvBoostProtocol

/**
 * Top-level mode switcher inside the Sleep Lab tab.
 */
enum class SleepLabSection(val label: String) {
    HRV_LAB("HRV Lab"),
    COGNITIVE_LAB("Cognitive Lab")
}

/**
 * Aggregated personal HRV & sleep metrics per acoustic protocol.
 */
data class ProtocolPerformanceSummary(
    val protocolKey: String,
    val displayName: String,
    val sessionCount: Int,
    val cleanSessionCount: Int,
    val avgHrvRmssd: Double,
    val cleanAvgHrvRmssd: Double?,
    val avgDeepSleepPercent: Int
)

/**
 * Live N-of-1 crossover experiment statistics comparing Arm A vs Arm B across all nights
 * and clean nights only (excluding tagged bedtime confounders).
 */
data class ExperimentStats(
    val experiment: SleepExperimentEntity,
    val armAProtocol: HrvBoostProtocol,
    val armBProtocol: HrvBoostProtocol,
    val armACount: Int,
    val armBCount: Int,
    val armACleanCount: Int,
    val armBCleanCount: Int,
    val armAAvgRmssd: Double?,
    val armBAvgRmssd: Double?,
    val armACleanAvgRmssd: Double?,
    val armBCleanAvgRmssd: Double?,
    val allNightsDeltaMs: Double?, // Arm A - Arm B
    val cleanNightsDeltaMs: Double?, // Clean Arm A - Clean Arm B
    val nextArm: String, // "A" or "B"
    val nextProtocol: HrvBoostProtocol
) {
    val totalCompletedNights: Int get() = armACount + armBCount
    val totalTargetNights: Int get() = experiment.targetNightsPerArm * 2
    val progressFraction: Float
        get() = if (totalTargetNights > 0) {
            (totalCompletedNights.toFloat() / totalTargetNights.toFloat()).coerceIn(0f, 1f)
        } else 0f
}

/**
 * Predefined N-of-1 personal study templates users can start with one tap.
 */
data class LabExperimentPreset(
    val id: String,
    val title: String,
    val subtitle: String,
    val armA: HrvBoostProtocol,
    val armB: HrvBoostProtocol,
    val targetNightsPerArm: Int = 4
)

/**
 * Reactive UI State for the HRV Lab section inside the Sleep Lab tab.
 */
data class SleepLabUiState(
    val personalResonanceBpm: Float = 6.0f,
    val hapticBreathPacerEnabled: Boolean = true,
    val isCalibrationPreviewActive: Boolean = false,
    val calibrationTestBpm: Float = 6.0f,
    val calibrationElapsedSeconds: Long = 0L,
    val calibrationBreathEnvelope: Float = 0.0f,
    val calibrationIsInhaling: Boolean = true,
    val activeExperiment: SleepExperimentEntity? = null,
    val activeExperimentStats: ExperimentStats? = null,
    val pastExperiments: List<ExperimentStats> = emptyList(),
    val protocolLeaderboard: List<ProtocolPerformanceSummary> = emptyList()
)

/**
 * MIT "Dormio" N1 Hypnagogic Creative Nap Incubator UI state.
 */
data class DormioNapUiState(
    val problemPrompt: String = "",
    val driftWindowMinutes: Int = 8,
    val incubationHoldMinutes: Int = 4,
    val targetCycles: Int = 1,
    val currentCycle: Int = 0,
    val phase: DormioNapPhase = DormioNapPhase.IDLE,
    val elapsedSeconds: Long = 0L,
    val phaseElapsedSeconds: Long = 0L,
    val napStartHrBpm: Int = 68,
    val n1TriggerReason: String = ""
)

/**
 * Stages of the 60-Second Morning Recall & Fluid Cognition Check.
 */
enum class MorningCheckStep {
    IDLE,
    BLIND_RECALL,
    FLUID_SPRINT,
    RESULTS
}

/**
 * Interactive state for the 60-Second Morning Recall & 3x3 Fluid N-Back Sprint.
 */
data class MorningCheckUiState(
    val step: MorningCheckStep = MorningCheckStep.IDLE,
    val recallQueue: List<TmrCardEntity> = emptyList(),
    val currentCardIndex: Int = 0,
    val isAnswerRevealed: Boolean = false,
    val cuedRecalled: Int = 0,
    val cuedTotal: Int = 0,
    val uncuedRecalled: Int = 0,
    val uncuedTotal: Int = 0,
    val nBackLevel: Int = 1,
    val sprintSecondsRemaining: Int = 30,
    val activeCellIndex: Int = -1,
    val stepCount: Int = 0,
    val canRespondToCurrentStep: Boolean = false,
    val alreadyRespondedThisStep: Boolean = false,
    val lastTapFeedback: String = "",
    val correctMatches: Int = 0,
    val totalTargets: Int = 0,
    val falseAlarms: Int = 0,
    val avgReactionMs: Int = 0,
    val latestResult: CognitiveCheckEntity? = null
)

/**
 * Longitudinal REM-Shield & Cognitive Lab summary displayed in Trends and Cognitive Lab.
 */
data class CognitiveImpactSummary(
    val totalRemProtectedMinutes: Int = 0,
    val totalTmrCuesDelivered: Int = 0,
    val avgFluidReadinessScore: Int? = null,
    val avgTmrRetentionLiftPercent: Int? = null,
    val completedChecksCount: Int = 0,
    val insightsCapturedCount: Int = 0
)

/**
 * Reactive UI State for the Cognitive Lab section inside the Sleep Lab tab.
 */
data class CognitiveLabUiState(
    val tmrCards: List<TmrCardEntity> = emptyList(),
    val isDeckArmed: Boolean = false,
    val tmrWhisperEnabled: Boolean = true,
    val isPreSleepDrillActive: Boolean = false,
    val drillCardIndex: Int = 0,
    val isDrillAnswerVisible: Boolean = false,
    val dormioState: DormioNapUiState = DormioNapUiState(),
    val hypnagogicInsights: List<HypnagogicInsightEntity> = emptyList(),
    val morningCheck: MorningCheckUiState = MorningCheckUiState(),
    val recentChecks: List<CognitiveCheckEntity> = emptyList(),
    val impactSummary: CognitiveImpactSummary = CognitiveImpactSummary()
) {
    val armedCardsCount: Int get() = tmrCards.count { it.isArmedForTonight }
    val cuedArmCount: Int get() = tmrCards.count { it.isArmedForTonight && it.assignedToCuedArm }
    val uncuedControlCount: Int get() = tmrCards.count { it.isArmedForTonight && !it.assignedToCuedArm }
}

val DefaultLabExperimentPresets: List<LabExperimentPreset> = listOf(
    LabExperimentPreset(
        id = "swa_vs_baseline",
        title = "SWA Pink Pulses vs. Quiet Baseline",
        subtitle = "Gold-standard 8-night crossover testing whether 50 ms NREM pink pulses lift your RMSSD above baseline.",
        armA = HrvBoostProtocol.SWA_PINK_PULSES,
        armB = HrvBoostProtocol.BASELINE_CONTROL,
        targetNightsPerArm = 4
    ),
    LabExperimentPreset(
        id = "swa_vs_classic",
        title = "SWA Pink Pulses vs. Theta-Delta",
        subtitle = "Compare rhythmic slow-wave pink noise bursts against classic Theta-to-Delta binaural/isochronic beats.",
        armA = HrvBoostProtocol.SWA_PINK_PULSES,
        armB = HrvBoostProtocol.THETA_DELTA_CLASSIC,
        targetNightsPerArm = 4
    ),
    LabExperimentPreset(
        id = "cardiac_vs_swa",
        title = "Cardiac Decel + SWA vs. SWA Only",
        subtitle = "Measure whether adding a 15-minute heart-rate deceleration pulse accelerates vagal onset and HRV.",
        armA = HrvBoostProtocol.CARDIAC_DECEL_SWA,
        armB = HrvBoostProtocol.SWA_PINK_PULSES,
        targetNightsPerArm = 4
    )
)
