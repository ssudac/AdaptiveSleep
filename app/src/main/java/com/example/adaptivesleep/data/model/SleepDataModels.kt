package com.example.adaptivesleep.data.model

import java.time.LocalTime
import java.time.format.DateTimeFormatter

/**
 * Standard sleep stages aligned with Health Connect SleepSessionRecord stages.
 */
enum class SleepStage(val displayName: String, val description: String) {
    AWAKE("Awake", "Conscious resting or autonomic arousal"),
    LIGHT("Light Sleep", "N1/N2 transitional settling sleep"),
    DEEP("Deep Sleep", "N3 restorative slow-wave delta sleep"),
    REM("REM Sleep", "Rapid eye movement dream state"),
    UNKNOWN("Resting", "Calibrating physiological sensors")
}

/**
 * Brainwave entrainment frequency bands.
 */
enum class BrainwaveBand(
    val displayName: String,
    val frequencyRange: ClosedFloatingPointRange<Float>,
    val stateDescription: String
) {
    DELTA("Delta (0.5 – 3.5 Hz)", 0.5f..3.5f, "Deep restorative sleep & cellular recovery"),
    THETA("Theta (4.0 – 7.0 Hz)", 4.0f..7.0f, "Drowsiness, meditation & sleep onset"),
    ALPHA("Alpha (8.0 – 12.0 Hz)", 8.0f..12.0f, "Calm alertness & stress mitigation"),
    BETA("Beta (13.0 – 20.0 Hz)", 13.0f..20.0f, "Gentle wakefulness & natural morning arousal")
}

/**
 * Output acoustic delivery method based on detected transducer.
 */
enum class AcousticMode(val displayName: String, val description: String) {
    BINAURAL("Binaural Beats", "Independent stereo channels for isolated headphones/earbuds"),
    ISOCHRONIC("Isochronic Tones", "Amplitude-pulsed pure tones for open room speakers"),
    MONAURAL("Monaural Beats", "Mathematically mixed acoustic beats for open speakers")
}

/**
 * Physical audio transducer detected by AudioManager.
 */
enum class TransducerType(val displayName: String, val isIsolatedStereo: Boolean) {
    HEADPHONES("Headphones / Earbuds", true),
    OPEN_SPEAKERS("Device / Room Speakers", false),
    UNKNOWN("Default Audio Device", false)
}

/**
 * Background soothing ambient sound generator.
 */
enum class NoiseType(val displayName: String) {
    OFF("None"),
    PINK("Pink Noise (Warm 1/f)"),
    BROWN("Brownian Noise (Deep 1/f²)")
}

/**
 * REM-Shield Zero-Noise-Loss Acoustic State grounded in 2026 Penn Medicine & MIT CSF findings.
 */
enum class RemShieldState(val displayName: String, val shortBadge: String, val detail: String) {
    DISABLED(
        displayName = "Continuous Noise",
        shortBadge = "Shield Off",
        detail = "Continuous masking enabled (note: constant noise may trim ~18 min of REM sleep)"
    ),
    ONSET_MASKING(
        displayName = "Onset Masking (0–20m)",
        shortBadge = "Onset Mask",
        detail = "Warm sleep-onset noise active; will auto-dissolve to silence after 20 min"
    ),
    FADING_TO_SILENCE(
        displayName = "Dissolving Noise (20–25m)",
        shortBadge = "Fading Out",
        detail = "Smoothly ramping broadband noise to 0% so auditory cortex rests cleanly"
    ),
    NREM_PULSE_WINDOW(
        displayName = "NREM Pulse & TMR Window",
        shortBadge = "NREM Guard",
        detail = "Broadband noise silenced; sub-arousal 50 ms SWA pulses & spaced TMR cues active"
    ),
    REM_SILENCE_ACTIVE(
        displayName = "REM Silence Shield Active",
        shortBadge = "REM Protected",
        detail = "Hard 0% acoustic silence protecting restorative REM sleep & dream integration"
    )
}

/**
 * Six distinct, velvet, zero-click polyphonic DSP harmonic motifs for Targeted Memory Reactivation.
 * Each motif has a unique pitch interval signature so the sleeping hippocampus can distinguish cards.
 */
enum class TmrAcousticMotif(
    val displayName: String,
    val noteFrequenciesHz: FloatArray,
    val noteDelaySeconds: Float
) {
    WARM_FIFTH("Warm Fifth", floatArrayOf(220.0f, 329.63f), 0.22f),
    PENTATONIC_CHIME("Pentatonic Chime", floatArrayOf(261.63f, 329.63f, 392.0f), 0.18f),
    CELESTA_TRIAD("Celesta Triad", floatArrayOf(293.66f, 369.99f, 440.0f), 0.19f),
    HARP_ARPEGGIO("Soft Harp", floatArrayOf(196.0f, 246.94f, 293.66f, 392.0f), 0.14f),
    SUB_BELL_HUM("Sub-Bell Hum", floatArrayOf(174.61f, 261.63f), 0.26f),
    LYDIAN_SHIMMER("Lydian Shimmer", floatArrayOf(246.94f, 311.13f, 369.99f), 0.20f);

    companion object {
        fun fromKey(key: String?): TmrAcousticMotif {
            return entries.firstOrNull { it.name == key } ?: WARM_FIFTH
        }
    }
}

/**
 * MIT "Dormio" N1 Hypnagogic Creative Nap Incubator state machine phases.
 */
enum class DormioNapPhase(val displayName: String, val subtitle: String) {
    IDLE("Ready for N1 Incubation", "Enter a problem or creative prompt before starting a 10–15 min nap"),
    DRIFTING("Drifting Toward N1 Twilight", "Tracking HR drop & onset timer to catch the hypnagogic sweet spot"),
    INCUBATING_N1("Incubating in Stage N1", "Soft cue delivered — letting associative ideas surface freely"),
    CAPTURING_INSIGHT("Capture Your Hypnagogic Insight", "Record fragments immediately before waking memory fades")
}

/**
 * Current physiological snapshot collected from sensors or Health Connect.
 */
data class PhysiologicalState(
    val heartRateBpm: Int = 68,
    val hrvRmssdMillis: Double = 52.0,
    val sleepStage: SleepStage = SleepStage.LIGHT,
    val baselineRestingHr: Int = 60,
    val timestampMillis: Long = System.currentTimeMillis(),
    val isLiveHealthConnect: Boolean = false,
    val hasRealDataRecord: Boolean = false,
    val dataSourceDescription: String = "",
    val lastRecordTimeFormatted: String = ""
) {
    val deltaHr: Int get() = heartRateBpm - baselineRestingHr
}

/**
 * Sleep therapy acoustic strategy.
 */
enum class SleepTherapyMode(val displayName: String, val subtitle: String) {
    ADAPTIVE(
        displayName = "Adaptive Sleep",
        subtitle = "Closed-loop HR & sleep stage entrainment"
    ),
    HRV_BOOST(
        displayName = "HRV Boost",
        subtitle = "REM-Shield vagal pacing & slow-wave acoustic pulses"
    )
}

/**
 * Selectable evidence-backed acoustic protocols inside HRV Boost & Sleep Lab.
 */
enum class HrvBoostProtocol(
    val displayName: String,
    val shortLabel: String,
    val evidenceBadge: String,
    val summary: String,
    val speakerNote: String,
    val headphoneNote: String
) {
    SWA_PINK_PULSES(
        displayName = "SWA Pink Pulses",
        shortLabel = "SWA Pulses",
        evidenceBadge = "Strongest Evidence",
        summary = "Calibrated resonant breath swell (0–15m), automatic noise fade-out, and rhythmic 50 ms pink noise trains (0.85 Hz, 6s ON / 12s OFF) in deep NREM — 100% silent in REM.",
        speakerNote = "Optimized warm 220–1400 Hz pink noise pulses & gentle isochronic bridge — no headphones required.",
        headphoneNote = "Ear-safe soft 50 ms pink noise bursts with subtle stereo grounding and strict REM silence."
    ),
    CARDIAC_DECEL_SWA(
        displayName = "Cardiac Decel + SWA",
        shortLabel = "Cardiac Decel",
        evidenceBadge = "Novel Protocol",
        summary = "Stacks a soft heart-rate-guided deceleration pulse (live HR → 7% below baseline over 15m) with calibrated breath pacing, then transitions into REM-Shielded 50 ms SWA pulses.",
        speakerNote = "Uses speaker-audible 88 Hz warm cardiac envelope so bedside playback remains palpable and soothing.",
        headphoneNote = "Uses deep 58 Hz organic lub-dub pulse paired with full stereo wind-down before fading into SWA."
    ),
    THETA_DELTA_CLASSIC(
        displayName = "Theta-Delta Classic",
        shortLabel = "Theta-Delta",
        evidenceBadge = "Relaxation Anchor",
        summary = "Calibrated resonant breathing swell (0–15m) paired with a smooth 6 Hz Theta → 1.2 Hz Delta tonal progression and REM-Shield noise fade-out.",
        speakerNote = "Automatically switches tonal carrier to smooth Isochronic pulses for open-air bedside clarity.",
        headphoneNote = "True stereo binaural separation around a warm 136.1 Hz carrier."
    ),
    BASELINE_CONTROL(
        displayName = "Quiet Baseline",
        shortLabel = "Baseline",
        evidenceBadge = "N-of-1 Control",
        summary = "Whisper-soft onset pink noise only (fading to silence with REM-Shield; no breath pacer, pulses, or beats) to scientifically benchmark your personal HRV lift.",
        speakerNote = "Steady low-level onset masking for clean N-of-1 control nights.",
        headphoneNote = "Minimal onset floor for apples-to-apples overnight RMSSD comparison."
    );

    companion object {
        fun fromStoredKey(key: String?): HrvBoostProtocol? {
            if (key.isNullOrBlank()) return null
            return entries.firstOrNull { it.name == key }
        }
    }
}

/**
 * Optional 1-tap bedtime confounders so Trends & Sleep Lab can separate clean nights
 * from nights impacted by caffeine, alcohol, late meals, late workouts, or high stress.
 */
enum class BedtimeConfounder(val label: String, val shortLabel: String) {
    LATE_CAFFEINE("Late Caffeine", "Caffeine"),
    ALCOHOL("Alcohol", "Alcohol"),
    LATE_MEAL("Late Meal", "Late Meal"),
    LATE_WORKOUT("Late Workout", "Workout"),
    HIGH_STRESS("High Stress", "Stress");

    companion object {
        fun encodeSet(tags: Set<BedtimeConfounder>): String =
            tags.sortedBy { it.ordinal }.joinToString(",") { it.name }

        fun decodeSet(raw: String?): Set<BedtimeConfounder> {
            if (raw.isNullOrBlank()) return emptySet()
            return raw.split(",")
                .mapNotNull { token -> entries.firstOrNull { it.name == token.trim() } }
                .toSet()
        }
    }
}

/**
 * Phases of the science-backed HRV Boost overnight protocol.
 */
enum class HrvBoostPhase(val displayName: String, val description: String) {
    RESONANCE_WIND_DOWN(
        displayName = "Phase 1 • Resonant Breath Wind-Down",
        description = "Calibrated asymmetric inhale/exhale audio swell to synchronize baroreflex & vagal tone"
    ),
    DEEPENING_TRANSITION(
        displayName = "Phase 2 • Parasympathetic Deepening",
        description = "Smooth acoustic glide from deep Theta into slow-wave Delta sleep as masking noise dissolves"
    ),
    VAGAL_DELTA_MAINTENANCE(
        displayName = "Phase 3 • Slow-Wave Vagal Maintenance",
        description = "Sustained Delta slow-wave stabilization (1.2–2.0 Hz) supporting high overnight RMSSD"
    ),
    SWA_PULSE_ENHANCEMENT(
        displayName = "Phase 3 • 50 ms SWA Pink Pulses",
        description = "Rhythmic 0.85 Hz pink noise bursts (6s ON / 12s OFF) reinforcing deep slow-wave CSF & cardiac recovery"
    ),
    SWA_PAUSED_REM(
        displayName = "REM Silence Shield • 0% Noise",
        description = "REM sleep or late-night REM window active — all broadband noise & pulses muted to protect ~19 min of REM"
    ),
    AROUSAL_RECOVERY(
        displayName = "Autonomic Recovery Rebound",
        description = "Elevated HR or HRV dip detected — pulses & cues paused while easing gently through calming Theta"
    )
}

/**
 * Timeframe filters for the Sleep Trends view.
 */
enum class TrendsTimeframe(val label: String, val days: Int?) {
    SEVEN_DAYS("7 Days", 7),
    THIRTY_DAYS("30 Days", 30),
    ALL_TIME("All Time", null)
}

/**
 * Therapy mode filters for the Sleep Trends view.
 */
enum class TrendsModeFilter(val label: String) {
    ALL("All Modes"),
    HRV_BOOST("HRV Boost"),
    ADAPTIVE("Adaptive")
}

/**
 * Dynamic parameters calculated by the Mapping Engine and passed to the DSP Synthesizer.
 */
data class AudioSynthesisParams(
    val carrierFrequencyHz: Float = 160.0f,
    val beatFrequencyHz: Float = 2.0f,
    val acousticMode: AcousticMode = AcousticMode.BINAURAL,
    val targetBand: BrainwaveBand = BrainwaveBand.DELTA,
    val noiseType: NoiseType = NoiseType.PINK,
    val noiseVolume: Float = 0.25f,
    val noiseFilterCutoffHz: Float = 1200.0f,
    val masterVolume: Float = 0.8f,
    val isPlaying: Boolean = false,
    val therapyMode: SleepTherapyMode = SleepTherapyMode.ADAPTIVE,
    val breathPacerDepth: Float = 0.0f,
    val breathCycleHz: Float = 0.1f,
    val hrvBoostPhase: HrvBoostPhase? = null,
    val hrvProtocol: HrvBoostProtocol = HrvBoostProtocol.SWA_PINK_PULSES,
    val swaPulseEnabled: Boolean = false,
    val swaPulseRateHz: Float = 0.85f,
    val swaPulseIntensity: Float = 0.0f,
    val swaOnWindowSeconds: Float = 6.0f,
    val swaOffWindowSeconds: Float = 12.0f,
    val cardiacDecelDepth: Float = 0.0f,
    val cardiacTargetBpm: Float = 60.0f,
    val transducerType: TransducerType = TransducerType.HEADPHONES,
    val toneLayerGain: Float = 1.0f,
    val remShieldEnabled: Boolean = true,
    val remShieldState: RemShieldState = RemShieldState.ONSET_MASKING,
    val allowTmrCues: Boolean = false
)

/**
 * Configuration and state for the Smart Alarm.
 */
data class SmartAlarmConfig(
    val isEnabled: Boolean = false,
    val windowStartHour: Int = 7,
    val windowStartMinute: Int = 0,
    val windowEndHour: Int = 7,
    val windowEndMinute: Int = 30,
    val isAlarmRinging: Boolean = false,
    val alarmTriggerReason: String = ""
) {
    fun formatWindow(): String {
        val start = LocalTime.of(windowStartHour, windowStartMinute).format(DateTimeFormatter.ofPattern("hh:mm a"))
        val end = LocalTime.of(windowEndHour, windowEndMinute).format(DateTimeFormatter.ofPattern("hh:mm a"))
        return "$start – $end"
    }

    fun isWithinWindow(currentTime: LocalTime): Boolean {
        val start = LocalTime.of(windowStartHour, windowStartMinute)
        val end = LocalTime.of(windowEndHour, windowEndMinute)
        return if (start.isBefore(end)) {
            !currentTime.isBefore(start) && !currentTime.isAfter(end)
        } else {
            !currentTime.isBefore(start) || !currentTime.isAfter(end)
        }
    }

    fun isPastWindowEnd(currentTime: LocalTime): Boolean {
        val end = LocalTime.of(windowEndHour, windowEndMinute)
        return currentTime.isAfter(end)
    }
}
