package com.example.adaptivesleep.engine

import com.example.adaptivesleep.data.model.AcousticMode
import com.example.adaptivesleep.data.model.AudioSynthesisParams
import com.example.adaptivesleep.data.model.BrainwaveBand
import com.example.adaptivesleep.data.model.HrvBoostPhase
import com.example.adaptivesleep.data.model.HrvBoostProtocol
import com.example.adaptivesleep.data.model.NoiseType
import com.example.adaptivesleep.data.model.PhysiologicalState
import com.example.adaptivesleep.data.model.RemShieldState
import com.example.adaptivesleep.data.model.SleepStage
import com.example.adaptivesleep.data.model.SleepTherapyMode
import com.example.adaptivesleep.data.model.SmartAlarmConfig
import com.example.adaptivesleep.data.model.TransducerType
import java.time.LocalTime

/**
 * Dynamic Rule Evaluator and Mapping Engine.
 * Translates physiological vitals (HR, HRV, sleep stage, HR delta), active therapy mode
 * (Adaptive Sleep vs. Science-Backed HRV Boost protocols), calibrated personal resonance rate,
 * live transducer routing (Speaker vs. Headphones), REM-Shield zero-noise-loss envelope
 * (Feb 2026 Penn Medicine Sleep findings), TMR NREM spindle-safe window gating, and smart alarm
 * criteria into real-time DSP audio synthesis parameters.
 */
class AdaptiveMappingEngine {

    companion object {
        const val HRV_BOOST_DEFAULT_CARRIER_HZ = 136.1f
        const val HRV_WIND_DOWN_DURATION_SECONDS = 900L // 15 minutes
        const val HRV_WIND_DOWN_FADE_START_SECONDS = 840L // Fade out breath pacer smoothly from 14m to 15m
        const val CARDIAC_DECEL_RAMP_SECONDS = 840L // 14-minute smooth cardiac deceleration ramp
        const val CARDIAC_DECEL_FADE_START_SECONDS = 780L // Fade cardiac pulse smoothly from 13m to 15m
        const val HRV_SWA_DEEPENING_END_SECONDS = 1800L // 30 minutes into SWA pink pulses
        const val HRV_DEEPENING_END_SECONDS = 2100L // 35 minutes for classic Theta->Delta
        const val RESONANT_BREATH_HZ = 0.1f // Default 6.0 breaths/minute
        const val DEFAULT_SWA_PULSE_RATE_HZ = 0.85f // ~1.18s inter-pulse slow oscillation rhythm
        const val SWA_ON_WINDOW_SECONDS = 6.0f
        const val SWA_OFF_WINDOW_SECONDS = 12.0f

        // REM-Shield Zero-Noise-Loss Constants (Basner et al., Sleep, Feb 2026)
        const val REM_SHIELD_ONSET_HOLD_SECONDS = 1200L // 20 minutes warm sleep-onset masking
        const val REM_SHIELD_FADE_END_SECONDS = 1500L // 25 minutes: broadband noise smoothly dissolved to 0%
        const val REM_SHIELD_LATE_NIGHT_SECONDS = 19800L // 5.5 hours: circadian REM-dense silence shield
        const val TMR_MIN_SPINDLE_GAP_SECONDS = 5.5 // Honors 3-6s sleep spindle refractory period
    }

    /**
     * Computes the target audio synthesis parameters based on live physiological metrics,
     * therapy mode, selected HRV science protocol, calibrated resonance rate, transducer type,
     * REM-Shield zero-noise-loss state, elapsed session duration, and smart alarm status.
     */
    fun evaluate(
        vitals: PhysiologicalState,
        baseCarrierHz: Float,
        activeAcousticMode: AcousticMode,
        noiseType: NoiseType,
        noiseVolume: Float,
        noiseFilterCutoff: Float,
        masterVolume: Float,
        isPlaying: Boolean,
        smartAlarmConfig: SmartAlarmConfig,
        currentTime: LocalTime = LocalTime.now(),
        therapyMode: SleepTherapyMode = SleepTherapyMode.ADAPTIVE,
        hrvWindDownElapsedSeconds: Long = 0L,
        hrvProtocol: HrvBoostProtocol = HrvBoostProtocol.THETA_DELTA_CLASSIC,
        personalResonanceBpm: Float = 6.0f,
        transducerType: TransducerType = TransducerType.HEADPHONES,
        sessionStartHrBpm: Int = vitals.heartRateBpm,
        remShieldEnabled: Boolean = true,
        sessionElapsedSeconds: Long = hrvWindDownElapsedSeconds
    ): Pair<AudioSynthesisParams, SmartAlarmConfig> {

        var updatedAlarm = smartAlarmConfig
        val calibratedBreathHz = (personalResonanceBpm.coerceIn(4.5f, 6.5f)) / 60.0f
        val safeSessionElapsed = sessionElapsedSeconds.coerceAtLeast(0L)

        // 1. Evaluate Smart Alarm Logic (always highest priority)
        if (smartAlarmConfig.isEnabled && !smartAlarmConfig.isAlarmRinging) {
            val inWindow = smartAlarmConfig.isWithinWindow(currentTime)
            val pastEnd = smartAlarmConfig.isPastWindowEnd(currentTime)

            if (inWindow) {
                if (vitals.sleepStage == SleepStage.LIGHT || vitals.sleepStage == SleepStage.AWAKE) {
                    updatedAlarm = smartAlarmConfig.copy(
                        isAlarmRinging = true,
                        alarmTriggerReason = "Gentle wake-up triggered: Detected ${vitals.sleepStage.displayName} phase inside window."
                    )
                }
            } else if (pastEnd) {
                updatedAlarm = smartAlarmConfig.copy(
                    isAlarmRinging = true,
                    alarmTriggerReason = "Wake-up window deadline reached."
                )
            }
        }

        // If Smart Alarm is actively ringing, override all protocols into Beta wakefulness
        if (updatedAlarm.isAlarmRinging) {
            val alarmParams = AudioSynthesisParams(
                carrierFrequencyHz = 220.0f,
                beatFrequencyHz = 14.5f,
                acousticMode = activeAcousticMode,
                targetBand = BrainwaveBand.BETA,
                noiseType = NoiseType.OFF,
                noiseVolume = 0.0f,
                noiseFilterCutoffHz = noiseFilterCutoff,
                masterVolume = masterVolume,
                isPlaying = true,
                therapyMode = therapyMode,
                breathPacerDepth = 0.0f,
                breathCycleHz = calibratedBreathHz,
                hrvBoostPhase = null,
                hrvProtocol = hrvProtocol,
                swaPulseEnabled = false,
                swaPulseIntensity = 0.0f,
                cardiacDecelDepth = 0.0f,
                transducerType = transducerType,
                toneLayerGain = 1.0f,
                remShieldEnabled = remShieldEnabled,
                remShieldState = RemShieldState.DISABLED,
                allowTmrCues = false
            )
            return Pair(alarmParams, updatedAlarm)
        }

        // 2. Science-Backed HRV Boost Protocols
        val rawParams = if (therapyMode == SleepTherapyMode.HRV_BOOST) {
            evaluateHrvBoostProtocol(
                vitals = vitals,
                baseCarrierHz = baseCarrierHz,
                activeAcousticMode = activeAcousticMode,
                noiseType = noiseType,
                noiseVolume = noiseVolume,
                noiseFilterCutoff = noiseFilterCutoff,
                masterVolume = masterVolume,
                isPlaying = isPlaying,
                elapsedSeconds = hrvWindDownElapsedSeconds.coerceAtLeast(0L),
                hrvProtocol = hrvProtocol,
                calibratedBreathHz = calibratedBreathHz,
                transducerType = transducerType,
                sessionStartHrBpm = sessionStartHrBpm
            )
        } else {
            evaluateStandardAdaptive(
                vitals = vitals,
                baseCarrierHz = baseCarrierHz,
                activeAcousticMode = activeAcousticMode,
                noiseType = noiseType,
                noiseVolume = noiseVolume,
                noiseFilterCutoff = noiseFilterCutoff,
                masterVolume = masterVolume,
                isPlaying = isPlaying,
                hrvProtocol = hrvProtocol,
                calibratedBreathHz = calibratedBreathHz,
                transducerType = transducerType
            )
        }

        // 3. Apply REM-Shield Zero-Noise-Loss Envelope & NREM TMR Safety Gate
        val shieldedParams = applyRemShieldAndTmrGate(
            baseParams = rawParams,
            vitals = vitals,
            remShieldEnabled = remShieldEnabled,
            sessionElapsedSeconds = safeSessionElapsed
        )

        return Pair(shieldedParams, updatedAlarm)
    }

    /**
     * Enforces the REM-Shield acoustic envelope across both Adaptive Sleep and HRV Boost:
     * - 0–20 min: Warm onset masking noise eases sleep latency.
     * - 20–25 min: Continuous broadband noise linearly dissolves to 0% silence.
     * - Deep NREM (>15m) or >25m NREM: Broadband noise stays 0%, while 50 ms SWA pink pulses
     *   and spaced TMR cues (>= 5.5s gap) are permitted.
     * - REM sleep or late-night circadian REM block (>= 5.5h): Hard 0% acoustic silence across
     *   all broadband noise, tones, pulses, and TMR cues to prevent the ~18.6 min/night REM penalty.
     */
    private fun applyRemShieldAndTmrGate(
        baseParams: AudioSynthesisParams,
        vitals: PhysiologicalState,
        remShieldEnabled: Boolean,
        sessionElapsedSeconds: Long
    ): AudioSynthesisParams {
        val deltaHr = vitals.deltaHr
        val isArousal = deltaHr >= 8 ||
            vitals.sleepStage == SleepStage.AWAKE ||
            (vitals.hasRealDataRecord && vitals.hrvRmssdMillis < 30.0)

        // TMR cues are strictly restricted to calm NREM sleep (Deep, or Light after 25m) and NEVER during REM/Awake/Arousal
        val isTmrSafeStage = when (vitals.sleepStage) {
            SleepStage.DEEP -> sessionElapsedSeconds >= HRV_WIND_DOWN_DURATION_SECONDS
            SleepStage.LIGHT -> sessionElapsedSeconds >= REM_SHIELD_FADE_END_SECONDS && deltaHr <= 4
            else -> false
        }
        val canDeliverTmrBase = isTmrSafeStage &&
            !isArousal &&
            vitals.sleepStage != SleepStage.REM &&
            sessionElapsedSeconds < REM_SHIELD_LATE_NIGHT_SECONDS

        if (!remShieldEnabled) {
            return baseParams.copy(
                remShieldEnabled = false,
                remShieldState = RemShieldState.DISABLED,
                allowTmrCues = canDeliverTmrBase
            )
        }

        // Hard 0% REM Silence Shield: active during detected REM OR late-night REM-dominant circadian window (>= 5.5h)
        val isRemOrCircadianRemWindow = vitals.sleepStage == SleepStage.REM ||
            sessionElapsedSeconds >= REM_SHIELD_LATE_NIGHT_SECONDS

        if (isRemOrCircadianRemWindow) {
            return baseParams.copy(
                noiseVolume = 0.0f,
                toneLayerGain = 0.0f,
                breathPacerDepth = 0.0f,
                cardiacDecelDepth = 0.0f,
                swaPulseEnabled = false,
                swaPulseIntensity = 0.0f,
                hrvBoostPhase = if (baseParams.therapyMode == SleepTherapyMode.HRV_BOOST) {
                    HrvBoostPhase.SWA_PAUSED_REM
                } else {
                    baseParams.hrvBoostPhase
                },
                remShieldEnabled = true,
                remShieldState = RemShieldState.REM_SILENCE_ACTIVE,
                allowTmrCues = false
            )
        }

        // Immediate transition into NREM Pulse Window when Deep sleep is detected post-onset
        val earlyDeepTransition = vitals.sleepStage == SleepStage.DEEP &&
            ((baseParams.therapyMode == SleepTherapyMode.HRV_BOOST && sessionElapsedSeconds >= HRV_WIND_DOWN_DURATION_SECONDS) ||
                (baseParams.therapyMode == SleepTherapyMode.ADAPTIVE && sessionElapsedSeconds >= 600L))

        return when {
            earlyDeepTransition || sessionElapsedSeconds >= REM_SHIELD_FADE_END_SECONDS -> {
                // Continuous broadband noise muted to 0% — 50 ms SWA pulses and spaced TMR cues operate cleanly
                baseParams.copy(
                    noiseVolume = 0.0f,
                    remShieldEnabled = true,
                    remShieldState = RemShieldState.NREM_PULSE_WINDOW,
                    allowTmrCues = canDeliverTmrBase
                )
            }
            sessionElapsedSeconds >= REM_SHIELD_ONSET_HOLD_SECONDS -> {
                // Smooth 5-minute dissolve (20m -> 25m) from full onset noise to 0%
                val fadeFraction = (sessionElapsedSeconds - REM_SHIELD_ONSET_HOLD_SECONDS).toFloat() /
                    (REM_SHIELD_FADE_END_SECONDS - REM_SHIELD_ONSET_HOLD_SECONDS).toFloat()
                val scale = (1.0f - fadeFraction).coerceIn(0.0f, 1.0f)
                baseParams.copy(
                    noiseVolume = baseParams.noiseVolume * scale,
                    remShieldEnabled = true,
                    remShieldState = RemShieldState.FADING_TO_SILENCE,
                    allowTmrCues = false
                )
            }
            else -> {
                // 0–20 min: Warm sleep-onset masking active
                baseParams.copy(
                    remShieldEnabled = true,
                    remShieldState = RemShieldState.ONSET_MASKING,
                    allowTmrCues = false
                )
            }
        }
    }

    private fun evaluateStandardAdaptive(
        vitals: PhysiologicalState,
        baseCarrierHz: Float,
        activeAcousticMode: AcousticMode,
        noiseType: NoiseType,
        noiseVolume: Float,
        noiseFilterCutoff: Float,
        masterVolume: Float,
        isPlaying: Boolean,
        hrvProtocol: HrvBoostProtocol,
        calibratedBreathHz: Float,
        transducerType: TransducerType
    ): AudioSynthesisParams {
        val deltaHr = vitals.deltaHr

        val (targetBand, nominalBeatHz, carrierOffset) = when (vitals.sleepStage) {
            SleepStage.AWAKE -> {
                val alphaBeat = when {
                    deltaHr > 15 -> 11.5f
                    deltaHr > 5 -> 10.0f
                    else -> 8.5f
                }
                Triple(BrainwaveBand.ALPHA, alphaBeat, 15.0f)
            }
            SleepStage.LIGHT -> {
                val thetaBeat = when {
                    deltaHr > 6 -> 6.5f
                    deltaHr < -2 -> 4.5f
                    else -> 5.5f
                }
                Triple(BrainwaveBand.THETA, thetaBeat, 0.0f)
            }
            SleepStage.DEEP -> {
                val deltaBeat = when {
                    deltaHr <= -10 -> 0.8f
                    deltaHr <= -5 -> 1.2f
                    deltaHr <= 0 -> 1.8f
                    else -> 2.5f
                }
                Triple(BrainwaveBand.DELTA, deltaBeat, -25.0f)
            }
            SleepStage.REM -> {
                val remBeat = if (deltaHr > 4) 4.8f else 3.8f
                Triple(BrainwaveBand.THETA, remBeat, -10.0f)
            }
            SleepStage.UNKNOWN -> {
                Triple(BrainwaveBand.THETA, 5.0f, 0.0f)
            }
        }

        val finalCarrier = (baseCarrierHz + carrierOffset).coerceIn(100.0f, 260.0f)
        val dynamicNoiseVol = if (vitals.sleepStage == SleepStage.AWAKE && deltaHr > 8) {
            (noiseVolume * 1.2f).coerceAtMost(0.8f)
        } else {
            noiseVolume
        }

        return AudioSynthesisParams(
            carrierFrequencyHz = finalCarrier,
            beatFrequencyHz = nominalBeatHz,
            acousticMode = activeAcousticMode,
            targetBand = targetBand,
            noiseType = noiseType,
            noiseVolume = dynamicNoiseVol,
            noiseFilterCutoffHz = noiseFilterCutoff,
            masterVolume = masterVolume,
            isPlaying = isPlaying,
            therapyMode = SleepTherapyMode.ADAPTIVE,
            breathPacerDepth = 0.0f,
            breathCycleHz = calibratedBreathHz,
            hrvBoostPhase = null,
            hrvProtocol = hrvProtocol,
            swaPulseEnabled = false,
            swaPulseIntensity = 0.0f,
            cardiacDecelDepth = 0.0f,
            transducerType = transducerType,
            toneLayerGain = 1.0f
        )
    }

    /**
     * Evaluates the selected HRV Boost acoustic protocol:
     * - SWA_PINK_PULSES: Calibrated breath wind-down -> NREM-gated 50ms rhythmic pink noise trains (0.85 Hz, 6s ON / 12s OFF)
     * - CARDIAC_DECEL_SWA: Calibrated breath + live-HR-guided acoustic deceleration pulse -> overnight 50ms SWA pink pulses
     * - THETA_DELTA_CLASSIC: Calibrated breath wind-down -> Theta 6->4 Hz -> Delta 1.2-2.0 Hz tonal progression
     * - BASELINE_CONTROL: Whisper-soft onset pink masking only for N-of-1 personal benchmarking
     */
    private fun evaluateHrvBoostProtocol(
        vitals: PhysiologicalState,
        baseCarrierHz: Float,
        activeAcousticMode: AcousticMode,
        noiseType: NoiseType,
        noiseVolume: Float,
        noiseFilterCutoff: Float,
        masterVolume: Float,
        isPlaying: Boolean,
        elapsedSeconds: Long,
        hrvProtocol: HrvBoostProtocol,
        calibratedBreathHz: Float,
        transducerType: TransducerType,
        sessionStartHrBpm: Int
    ): AudioSynthesisParams {

        // Quiet Baseline Control for N-of-1 experiments: static soft pink noise only
        if (hrvProtocol == HrvBoostProtocol.BASELINE_CONTROL) {
            return AudioSynthesisParams(
                carrierFrequencyHz = baseCarrierHz.coerceIn(100.0f, 250.0f),
                beatFrequencyHz = 2.0f,
                acousticMode = activeAcousticMode,
                targetBand = BrainwaveBand.DELTA,
                noiseType = if (noiseType == NoiseType.OFF) NoiseType.PINK else noiseType,
                noiseVolume = noiseVolume.coerceIn(0.18f, 0.35f),
                noiseFilterCutoffHz = noiseFilterCutoff.coerceAtMost(1000.0f),
                masterVolume = masterVolume,
                isPlaying = isPlaying,
                therapyMode = SleepTherapyMode.HRV_BOOST,
                breathPacerDepth = 0.0f,
                breathCycleHz = calibratedBreathHz,
                hrvBoostPhase = HrvBoostPhase.VAGAL_DELTA_MAINTENANCE,
                hrvProtocol = hrvProtocol,
                swaPulseEnabled = false,
                swaPulseIntensity = 0.0f,
                cardiacDecelDepth = 0.0f,
                transducerType = transducerType,
                toneLayerGain = 0.0f
            )
        }

        // Adapt acoustic delivery for bedside speakers automatically (stereo binaural cancels in open air)
        val effectiveAcousticMode = if (
            transducerType == TransducerType.OPEN_SPEAKERS &&
            activeAcousticMode == AcousticMode.BINAURAL
        ) {
            AcousticMode.ISOCHRONIC
        } else {
            activeAcousticMode
        }

        val deltaHr = vitals.deltaHr
        val isArousalDetected = deltaHr >= 10 ||
            vitals.sleepStage == SleepStage.AWAKE ||
            (vitals.hasRealDataRecord && vitals.hrvRmssdMillis < 30.0)

        val breathPacerDepth: Float = when {
            elapsedSeconds < HRV_WIND_DOWN_FADE_START_SECONDS -> 1.0f
            elapsedSeconds < HRV_WIND_DOWN_DURATION_SECONDS -> {
                val fadeFraction = (elapsedSeconds - HRV_WIND_DOWN_FADE_START_SECONDS).toFloat() /
                    (HRV_WIND_DOWN_DURATION_SECONDS - HRV_WIND_DOWN_FADE_START_SECONDS).toFloat()
                (1.0f - fadeFraction).coerceIn(0.0f, 1.0f)
            }
            else -> 0.0f
        }

        // Cardiac Deceleration Pulse calculation (active during first 15m of CARDIAC_DECEL_SWA)
        val isCardiacProtocol = hrvProtocol == HrvBoostProtocol.CARDIAC_DECEL_SWA
        val cardiacDecelDepth: Float = if (!isCardiacProtocol) {
            0.0f
        } else {
            when {
                elapsedSeconds < CARDIAC_DECEL_FADE_START_SECONDS -> 1.0f
                elapsedSeconds < HRV_WIND_DOWN_DURATION_SECONDS -> {
                    val fade = (elapsedSeconds - CARDIAC_DECEL_FADE_START_SECONDS).toFloat() /
                        (HRV_WIND_DOWN_DURATION_SECONDS - CARDIAC_DECEL_FADE_START_SECONDS).toFloat()
                    (1.0f - fade).coerceIn(0.0f, 1.0f)
                }
                else -> 0.0f
            }
        }

        val startHr = sessionStartHrBpm.coerceIn(48, 105).toFloat()
        val targetFloorHr = (vitals.baselineRestingHr * 0.93f).coerceIn(45.0f, 68.0f)
        val decelProgress = (elapsedSeconds.toFloat() / CARDIAC_DECEL_RAMP_SECONDS.toFloat()).coerceIn(0.0f, 1.0f)
        val cardiacTargetBpm = if (startHr > targetFloorHr) {
            startHr - ((startHr - targetFloorHr) * decelProgress)
        } else {
            (startHr * (1.0f - 0.06f * decelProgress)).coerceAtLeast(45.0f)
        }

        // Route either Classic Theta->Delta or Next-Gen SWA Pink Pulses
        if (hrvProtocol == HrvBoostProtocol.THETA_DELTA_CLASSIC) {
            return evaluateClassicThetaDelta(
                vitals = vitals,
                baseCarrierHz = baseCarrierHz,
                effectiveAcousticMode = effectiveAcousticMode,
                noiseType = noiseType,
                noiseVolume = noiseVolume,
                noiseFilterCutoff = noiseFilterCutoff,
                masterVolume = masterVolume,
                isPlaying = isPlaying,
                elapsedSeconds = elapsedSeconds,
                deltaHr = deltaHr,
                isArousalDetected = isArousalDetected,
                breathPacerDepth = breathPacerDepth,
                calibratedBreathHz = calibratedBreathHz,
                transducerType = transducerType
            )
        }

        // SWA_PINK_PULSES & CARDIAC_DECEL_SWA overnight progression
        val isSwaReadyByStage = elapsedSeconds >= HRV_WIND_DOWN_DURATION_SECONDS && vitals.sleepStage == SleepStage.DEEP
        val isSwaReadyByTime = elapsedSeconds >= HRV_SWA_DEEPENING_END_SECONDS

        val phase: HrvBoostPhase
        val beatHz: Float
        val targetBand: BrainwaveBand
        val carrierOffset: Float
        var swaEnabled = false
        var swaPulseRate = DEFAULT_SWA_PULSE_RATE_HZ
        var swaIntensity = 0.0f
        var toneGain = 0.72f

        when {
            elapsedSeconds < HRV_WIND_DOWN_DURATION_SECONDS -> {
                val progress = (elapsedSeconds.toFloat() / HRV_WIND_DOWN_DURATION_SECONDS.toFloat())
                    .coerceIn(0.0f, 1.0f)
                phase = HrvBoostPhase.RESONANCE_WIND_DOWN
                beatHz = 6.0f - (2.0f * progress)
                targetBand = BrainwaveBand.THETA
                carrierOffset = 0.0f
                toneGain = if (isCardiacProtocol) 0.45f else 0.65f
            }
            !isSwaReadyByStage && !isSwaReadyByTime -> {
                val progress = ((elapsedSeconds - HRV_WIND_DOWN_DURATION_SECONDS).toFloat() /
                    (HRV_SWA_DEEPENING_END_SECONDS - HRV_WIND_DOWN_DURATION_SECONDS).toFloat())
                    .coerceIn(0.0f, 1.0f)
                if (isArousalDetected && deltaHr >= 14) {
                    phase = HrvBoostPhase.AROUSAL_RECOVERY
                    beatHz = 5.5f
                    targetBand = BrainwaveBand.THETA
                    carrierOffset = 0.0f
                    toneGain = 0.60f
                } else {
                    phase = HrvBoostPhase.DEEPENING_TRANSITION
                    beatHz = 4.0f - (2.0f * progress)
                    targetBand = if (beatHz >= 3.5f) BrainwaveBand.THETA else BrainwaveBand.DELTA
                    carrierOffset = -8.0f * progress
                    toneGain = (0.65f - (0.45f * progress)).coerceIn(0.18f, 0.65f)
                }
            }
            isArousalDetected || deltaHr >= 8 -> {
                phase = HrvBoostPhase.AROUSAL_RECOVERY
                beatHz = 5.5f
                targetBand = BrainwaveBand.THETA
                carrierOffset = -4.0f
                swaEnabled = false
                swaIntensity = 0.0f
                toneGain = 0.55f
            }
            vitals.sleepStage == SleepStage.REM -> {
                phase = HrvBoostPhase.SWA_PAUSED_REM
                beatHz = 3.8f
                targetBand = BrainwaveBand.THETA
                carrierOffset = -10.0f
                swaEnabled = false
                swaIntensity = 0.0f
                toneGain = 0.0f
            }
            else -> {
                phase = HrvBoostPhase.SWA_PULSE_ENHANCEMENT
                swaEnabled = true
                swaPulseRate = if (vitals.sleepStage == SleepStage.DEEP && deltaHr <= -4) 0.80f else DEFAULT_SWA_PULSE_RATE_HZ
                swaIntensity = if (transducerType == TransducerType.OPEN_SPEAKERS) 0.56f else 0.42f
                beatHz = 1.4f
                targetBand = BrainwaveBand.DELTA
                carrierOffset = -12.0f
                toneGain = 0.16f // Let clean 50 ms SWA pink pulses lead with whisper-soft Delta warmth
            }
        }

        val finalCarrier = (baseCarrierHz + carrierOffset).coerceIn(100.0f, 250.0f)
        val effectiveNoiseType = if (noiseType == NoiseType.OFF && (breathPacerDepth > 0.05f || swaEnabled)) {
            NoiseType.PINK
        } else {
            noiseType
        }
        val effectiveNoiseVol = when {
            breathPacerDepth > 0.05f && effectiveNoiseType != NoiseType.OFF -> noiseVolume.coerceAtLeast(0.24f)
            swaEnabled && effectiveNoiseType != NoiseType.OFF -> noiseVolume.coerceAtLeast(0.16f)
            else -> noiseVolume
        }

        return AudioSynthesisParams(
            carrierFrequencyHz = finalCarrier,
            beatFrequencyHz = beatHz,
            acousticMode = effectiveAcousticMode,
            targetBand = targetBand,
            noiseType = effectiveNoiseType,
            noiseVolume = effectiveNoiseVol,
            noiseFilterCutoffHz = noiseFilterCutoff,
            masterVolume = masterVolume,
            isPlaying = isPlaying,
            therapyMode = SleepTherapyMode.HRV_BOOST,
            breathPacerDepth = breathPacerDepth,
            breathCycleHz = calibratedBreathHz,
            hrvBoostPhase = phase,
            hrvProtocol = hrvProtocol,
            swaPulseEnabled = swaEnabled,
            swaPulseRateHz = swaPulseRate,
            swaPulseIntensity = swaIntensity,
            swaOnWindowSeconds = SWA_ON_WINDOW_SECONDS,
            swaOffWindowSeconds = SWA_OFF_WINDOW_SECONDS,
            cardiacDecelDepth = cardiacDecelDepth,
            cardiacTargetBpm = cardiacTargetBpm,
            transducerType = transducerType,
            toneLayerGain = toneGain
        )
    }

    private fun evaluateClassicThetaDelta(
        vitals: PhysiologicalState,
        baseCarrierHz: Float,
        effectiveAcousticMode: AcousticMode,
        noiseType: NoiseType,
        noiseVolume: Float,
        noiseFilterCutoff: Float,
        masterVolume: Float,
        isPlaying: Boolean,
        elapsedSeconds: Long,
        deltaHr: Int,
        isArousalDetected: Boolean,
        breathPacerDepth: Float,
        calibratedBreathHz: Float,
        transducerType: TransducerType
    ): AudioSynthesisParams {
        val phase: HrvBoostPhase
        val beatHz: Float
        val targetBand: BrainwaveBand
        val carrierOffset: Float

        when {
            elapsedSeconds < HRV_WIND_DOWN_DURATION_SECONDS -> {
                val progress = (elapsedSeconds.toFloat() / HRV_WIND_DOWN_DURATION_SECONDS.toFloat())
                    .coerceIn(0.0f, 1.0f)
                phase = HrvBoostPhase.RESONANCE_WIND_DOWN
                beatHz = 6.0f - (2.0f * progress)
                targetBand = BrainwaveBand.THETA
                carrierOffset = 0.0f
            }
            elapsedSeconds < HRV_DEEPENING_END_SECONDS -> {
                val progress = ((elapsedSeconds - HRV_WIND_DOWN_DURATION_SECONDS).toFloat() /
                    (HRV_DEEPENING_END_SECONDS - HRV_WIND_DOWN_DURATION_SECONDS).toFloat())
                    .coerceIn(0.0f, 1.0f)
                if (isArousalDetected && deltaHr >= 14) {
                    phase = HrvBoostPhase.AROUSAL_RECOVERY
                    beatHz = 5.5f
                    targetBand = BrainwaveBand.THETA
                    carrierOffset = 0.0f
                } else {
                    phase = HrvBoostPhase.DEEPENING_TRANSITION
                    beatHz = 4.0f - (2.0f * progress)
                    targetBand = if (beatHz >= 3.5f) BrainwaveBand.THETA else BrainwaveBand.DELTA
                    carrierOffset = -6.0f * progress
                }
            }
            isArousalDetected -> {
                phase = HrvBoostPhase.AROUSAL_RECOVERY
                beatHz = 5.5f
                targetBand = BrainwaveBand.THETA
                carrierOffset = -4.0f
            }
            else -> {
                phase = HrvBoostPhase.VAGAL_DELTA_MAINTENANCE
                beatHz = when {
                    deltaHr <= -6 || vitals.hrvRmssdMillis >= 70.0 -> 1.2f
                    deltaHr <= 0 || vitals.hrvRmssdMillis >= 55.0 -> 1.6f
                    else -> 2.0f
                }
                targetBand = BrainwaveBand.DELTA
                carrierOffset = -10.0f
            }
        }

        val finalCarrier = (baseCarrierHz + carrierOffset).coerceIn(100.0f, 250.0f)
        val effectiveNoiseVol = if (breathPacerDepth > 0.05f && noiseType != NoiseType.OFF) {
            noiseVolume.coerceAtLeast(0.24f)
        } else {
            noiseVolume
        }

        return AudioSynthesisParams(
            carrierFrequencyHz = finalCarrier,
            beatFrequencyHz = beatHz,
            acousticMode = effectiveAcousticMode,
            targetBand = targetBand,
            noiseType = noiseType,
            noiseVolume = effectiveNoiseVol,
            noiseFilterCutoffHz = noiseFilterCutoff,
            masterVolume = masterVolume,
            isPlaying = isPlaying,
            therapyMode = SleepTherapyMode.HRV_BOOST,
            breathPacerDepth = breathPacerDepth,
            breathCycleHz = calibratedBreathHz,
            hrvBoostPhase = phase,
            hrvProtocol = HrvBoostProtocol.THETA_DELTA_CLASSIC,
            swaPulseEnabled = false,
            swaPulseIntensity = 0.0f,
            cardiacDecelDepth = 0.0f,
            transducerType = transducerType,
            toneLayerGain = 1.0f
        )
    }
}
