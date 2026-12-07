package com.example

import com.example.adaptivesleep.data.local.CognitiveCheckEntity
import com.example.adaptivesleep.data.local.HypnagogicInsightEntity
import com.example.adaptivesleep.data.local.SleepSessionEntity
import com.example.adaptivesleep.data.model.AcousticMode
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
import com.example.adaptivesleep.engine.AdaptiveMappingEngine
import com.example.adaptivesleep.engine.CognitiveLabEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalTime

class AdaptiveSleepEngineTest {

    private val engine = AdaptiveMappingEngine()

    @Test
    fun `deep sleep with low heart rate produces delta band slow-wave`() {
        val vitals = PhysiologicalState(
            heartRateBpm = 50,
            hrvRmssdMillis = 75.0,
            sleepStage = SleepStage.DEEP,
            baselineRestingHr = 60
        )

        val (params, alarm) = engine.evaluate(
            vitals = vitals,
            baseCarrierHz = 160f,
            activeAcousticMode = AcousticMode.BINAURAL,
            noiseType = NoiseType.PINK,
            noiseVolume = 0.2f,
            noiseFilterCutoff = 1200f,
            masterVolume = 0.8f,
            isPlaying = true,
            smartAlarmConfig = SmartAlarmConfig(isEnabled = false),
            currentTime = LocalTime.of(3, 0)
        )

        assertEquals(BrainwaveBand.DELTA, params.targetBand)
        assertTrue("Delta beat frequency should be <= 1.5 Hz", params.beatFrequencyHz <= 1.5f)
        assertFalse("Alarm should not be ringing", alarm.isAlarmRinging)
    }

    @Test
    fun `light sleep produces theta band settling wave`() {
        val vitals = PhysiologicalState(
            heartRateBpm = 64,
            hrvRmssdMillis = 52.0,
            sleepStage = SleepStage.LIGHT,
            baselineRestingHr = 60
        )

        val (params, _) = engine.evaluate(
            vitals = vitals,
            baseCarrierHz = 160f,
            activeAcousticMode = AcousticMode.ISOCHRONIC,
            noiseType = NoiseType.BROWN,
            noiseVolume = 0.3f,
            noiseFilterCutoff = 1000f,
            masterVolume = 0.8f,
            isPlaying = true,
            smartAlarmConfig = SmartAlarmConfig(isEnabled = false),
            currentTime = LocalTime.of(4, 0)
        )

        assertEquals(BrainwaveBand.THETA, params.targetBand)
        assertTrue("Theta beat should be in 4-7 Hz range", params.beatFrequencyHz in 4.0f..7.0f)
    }

    @Test
    fun `awake state with elevated heart rate targets alpha band for autonomic calming`() {
        val vitals = PhysiologicalState(
            heartRateBpm = 82,
            hrvRmssdMillis = 30.0,
            sleepStage = SleepStage.AWAKE,
            baselineRestingHr = 60
        )

        val (params, _) = engine.evaluate(
            vitals = vitals,
            baseCarrierHz = 160f,
            activeAcousticMode = AcousticMode.BINAURAL,
            noiseType = NoiseType.PINK,
            noiseVolume = 0.25f,
            noiseFilterCutoff = 1200f,
            masterVolume = 0.8f,
            isPlaying = true,
            smartAlarmConfig = SmartAlarmConfig(isEnabled = false),
            currentTime = LocalTime.of(23, 30)
        )

        assertEquals(BrainwaveBand.ALPHA, params.targetBand)
        assertTrue("Alpha beat should be in 8-12 Hz range", params.beatFrequencyHz in 8.0f..12.0f)
    }

    @Test
    fun `smart alarm triggers when light sleep detected inside wake-up window`() {
        val vitals = PhysiologicalState(
            heartRateBpm = 66,
            hrvRmssdMillis = 50.0,
            sleepStage = SleepStage.LIGHT, // Light Sleep detected inside window
            baselineRestingHr = 60
        )

        val alarmConfig = SmartAlarmConfig(
            isEnabled = true,
            windowStartHour = 7,
            windowStartMinute = 0,
            windowEndHour = 7,
            windowEndMinute = 30,
            isAlarmRinging = false
        )

        val (params, updatedAlarm) = engine.evaluate(
            vitals = vitals,
            baseCarrierHz = 160f,
            activeAcousticMode = AcousticMode.BINAURAL,
            noiseType = NoiseType.OFF,
            noiseVolume = 0f,
            noiseFilterCutoff = 1200f,
            masterVolume = 0.8f,
            isPlaying = true,
            smartAlarmConfig = alarmConfig,
            currentTime = LocalTime.of(7, 12) // Inside window 7:00 - 7:30
        )

        assertTrue("Smart alarm should trigger upon light sleep detection", updatedAlarm.isAlarmRinging)
        assertEquals(BrainwaveBand.BETA, params.targetBand) // Switches to Beta for gentle wakefulness
        assertTrue(updatedAlarm.alarmTriggerReason.contains("Light Sleep"))
    }

    @Test
    fun `smart alarm does not trigger before window starts`() {
        val vitals = PhysiologicalState(
            heartRateBpm = 65,
            hrvRmssdMillis = 50.0,
            sleepStage = SleepStage.LIGHT,
            baselineRestingHr = 60
        )

        val alarmConfig = SmartAlarmConfig(
            isEnabled = true,
            windowStartHour = 7,
            windowStartMinute = 0,
            windowEndHour = 7,
            windowEndMinute = 30,
            isAlarmRinging = false
        )

        val (_, updatedAlarm) = engine.evaluate(
            vitals = vitals,
            baseCarrierHz = 160f,
            activeAcousticMode = AcousticMode.BINAURAL,
            noiseType = NoiseType.OFF,
            noiseVolume = 0f,
            noiseFilterCutoff = 1200f,
            masterVolume = 0.8f,
            isPlaying = true,
            smartAlarmConfig = alarmConfig,
            currentTime = LocalTime.of(6, 45) // Before window
        )

        assertFalse("Alarm should not trigger before window start", updatedAlarm.isAlarmRinging)
    }

    @Test
    fun `smart alarm triggers at window end deadline even if still in deep sleep`() {
        val vitals = PhysiologicalState(
            heartRateBpm = 52,
            hrvRmssdMillis = 70.0,
            sleepStage = SleepStage.DEEP, // Still in deep sleep at deadline
            baselineRestingHr = 60
        )

        val alarmConfig = SmartAlarmConfig(
            isEnabled = true,
            windowStartHour = 7,
            windowStartMinute = 0,
            windowEndHour = 7,
            windowEndMinute = 30,
            isAlarmRinging = false
        )

        val (_, updatedAlarm) = engine.evaluate(
            vitals = vitals,
            baseCarrierHz = 160f,
            activeAcousticMode = AcousticMode.BINAURAL,
            noiseType = NoiseType.OFF,
            noiseVolume = 0f,
            noiseFilterCutoff = 1200f,
            masterVolume = 0.8f,
            isPlaying = true,
            smartAlarmConfig = alarmConfig,
            currentTime = LocalTime.of(7, 31) // Past window deadline
        )

        assertTrue("Alarm should trigger as failsafe when deadline is reached", updatedAlarm.isAlarmRinging)
        assertTrue(updatedAlarm.alarmTriggerReason.contains("deadline reached"))
    }

    @Test
    fun `hrv boost phase 1 engages 0_1 Hz breath pacer and ramps theta 6 to 4 Hz`() {
        val vitals = PhysiologicalState(
            heartRateBpm = 62,
            hrvRmssdMillis = 52.0,
            sleepStage = SleepStage.AWAKE,
            baselineRestingHr = 60
        )

        val (startParams, _) = engine.evaluate(
            vitals = vitals,
            baseCarrierHz = AdaptiveMappingEngine.HRV_BOOST_DEFAULT_CARRIER_HZ,
            activeAcousticMode = AcousticMode.BINAURAL,
            noiseType = NoiseType.PINK,
            noiseVolume = 0.2f,
            noiseFilterCutoff = 1200f,
            masterVolume = 0.8f,
            isPlaying = true,
            smartAlarmConfig = SmartAlarmConfig(isEnabled = false),
            currentTime = LocalTime.of(22, 30),
            therapyMode = SleepTherapyMode.HRV_BOOST,
            hrvWindDownElapsedSeconds = 0L
        )

        assertEquals(SleepTherapyMode.HRV_BOOST, startParams.therapyMode)
        assertEquals(HrvBoostPhase.RESONANCE_WIND_DOWN, startParams.hrvBoostPhase)
        assertEquals(BrainwaveBand.THETA, startParams.targetBand)
        assertEquals(6.0f, startParams.beatFrequencyHz, 0.01f)
        assertEquals(1.0f, startParams.breathPacerDepth, 0.01f)
        assertEquals(0.1f, startParams.breathCycleHz, 0.001f)
        assertTrue("Soft pink noise floor enforced during pacer", startParams.noiseVolume >= 0.24f)

        val (midParams, _) = engine.evaluate(
            vitals = vitals,
            baseCarrierHz = AdaptiveMappingEngine.HRV_BOOST_DEFAULT_CARRIER_HZ,
            activeAcousticMode = AcousticMode.BINAURAL,
            noiseType = NoiseType.PINK,
            noiseVolume = 0.25f,
            noiseFilterCutoff = 1200f,
            masterVolume = 0.8f,
            isPlaying = true,
            smartAlarmConfig = SmartAlarmConfig(isEnabled = false),
            currentTime = LocalTime.of(22, 37),
            therapyMode = SleepTherapyMode.HRV_BOOST,
            hrvWindDownElapsedSeconds = 450L
        )

        assertEquals(5.0f, midParams.beatFrequencyHz, 0.05f)
        assertEquals(1.0f, midParams.breathPacerDepth, 0.01f)
    }

    @Test
    fun `hrv boost breath pacer fades linearly between minute 14 and 15`() {
        val vitals = PhysiologicalState(
            heartRateBpm = 60,
            hrvRmssdMillis = 58.0,
            sleepStage = SleepStage.LIGHT,
            baselineRestingHr = 60
        )

        val (fadeMidParams, _) = engine.evaluate(
            vitals = vitals,
            baseCarrierHz = 136.1f,
            activeAcousticMode = AcousticMode.BINAURAL,
            noiseType = NoiseType.PINK,
            noiseVolume = 0.25f,
            noiseFilterCutoff = 1200f,
            masterVolume = 0.8f,
            isPlaying = true,
            smartAlarmConfig = SmartAlarmConfig(isEnabled = false),
            currentTime = LocalTime.of(22, 44),
            therapyMode = SleepTherapyMode.HRV_BOOST,
            hrvWindDownElapsedSeconds = 870L // Halfway through 840s..900s fade window
        )

        assertEquals(HrvBoostPhase.RESONANCE_WIND_DOWN, fadeMidParams.hrvBoostPhase)
        assertEquals(0.5f, fadeMidParams.breathPacerDepth, 0.02f)
    }

    @Test
    fun `hrv boost phase 2 glides from theta to delta with pacer disabled`() {
        val vitals = PhysiologicalState(
            heartRateBpm = 58,
            hrvRmssdMillis = 62.0,
            sleepStage = SleepStage.LIGHT,
            baselineRestingHr = 60
        )

        val (params, _) = engine.evaluate(
            vitals = vitals,
            baseCarrierHz = 136.1f,
            activeAcousticMode = AcousticMode.BINAURAL,
            noiseType = NoiseType.PINK,
            noiseVolume = 0.25f,
            noiseFilterCutoff = 1200f,
            masterVolume = 0.8f,
            isPlaying = true,
            smartAlarmConfig = SmartAlarmConfig(isEnabled = false),
            currentTime = LocalTime.of(22, 55),
            therapyMode = SleepTherapyMode.HRV_BOOST,
            hrvWindDownElapsedSeconds = 1500L // Midpoint of 900s..2100s
        )

        assertEquals(HrvBoostPhase.DEEPENING_TRANSITION, params.hrvBoostPhase)
        assertEquals(0.0f, params.breathPacerDepth, 0.001f)
        assertEquals(3.0f, params.beatFrequencyHz, 0.05f)
        assertEquals(BrainwaveBand.DELTA, params.targetBand)
    }

    @Test
    fun `hrv boost phase 3 maintains delta vagal resonance and rebounds on arousal`() {
        val calmVitals = PhysiologicalState(
            heartRateBpm = 52,
            hrvRmssdMillis = 74.0,
            sleepStage = SleepStage.DEEP,
            baselineRestingHr = 60
        )

        val (vagalParams, _) = engine.evaluate(
            vitals = calmVitals,
            baseCarrierHz = 136.1f,
            activeAcousticMode = AcousticMode.BINAURAL,
            noiseType = NoiseType.PINK,
            noiseVolume = 0.25f,
            noiseFilterCutoff = 1200f,
            masterVolume = 0.8f,
            isPlaying = true,
            smartAlarmConfig = SmartAlarmConfig(isEnabled = false),
            currentTime = LocalTime.of(1, 30),
            therapyMode = SleepTherapyMode.HRV_BOOST,
            hrvWindDownElapsedSeconds = 2400L
        )

        assertEquals(HrvBoostPhase.VAGAL_DELTA_MAINTENANCE, vagalParams.hrvBoostPhase)
        assertEquals(BrainwaveBand.DELTA, vagalParams.targetBand)
        assertEquals(1.2f, vagalParams.beatFrequencyHz, 0.01f)
        assertEquals(0.0f, vagalParams.breathPacerDepth, 0.001f)

        val arousalVitals = PhysiologicalState(
            heartRateBpm = 76,
            hrvRmssdMillis = 26.0,
            sleepStage = SleepStage.AWAKE,
            baselineRestingHr = 60,
            hasRealDataRecord = true
        )

        val (reboundParams, _) = engine.evaluate(
            vitals = arousalVitals,
            baseCarrierHz = 136.1f,
            activeAcousticMode = AcousticMode.BINAURAL,
            noiseType = NoiseType.PINK,
            noiseVolume = 0.25f,
            noiseFilterCutoff = 1200f,
            masterVolume = 0.8f,
            isPlaying = true,
            smartAlarmConfig = SmartAlarmConfig(isEnabled = false),
            currentTime = LocalTime.of(2, 15),
            therapyMode = SleepTherapyMode.HRV_BOOST,
            hrvWindDownElapsedSeconds = 3600L
        )

        assertEquals(HrvBoostPhase.AROUSAL_RECOVERY, reboundParams.hrvBoostPhase)
        assertEquals(BrainwaveBand.THETA, reboundParams.targetBand)
        assertEquals(5.5f, reboundParams.beatFrequencyHz, 0.01f)
    }

    @Test
    fun `smart alarm overrides hrv boost protocol into beta wakefulness`() {
        val vitals = PhysiologicalState(
            heartRateBpm = 64,
            hrvRmssdMillis = 55.0,
            sleepStage = SleepStage.LIGHT,
            baselineRestingHr = 60
        )

        val alarmConfig = SmartAlarmConfig(
            isEnabled = true,
            windowStartHour = 7,
            windowStartMinute = 0,
            windowEndHour = 7,
            windowEndMinute = 30
        )

        val (params, updatedAlarm) = engine.evaluate(
            vitals = vitals,
            baseCarrierHz = 136.1f,
            activeAcousticMode = AcousticMode.BINAURAL,
            noiseType = NoiseType.PINK,
            noiseVolume = 0.25f,
            noiseFilterCutoff = 1200f,
            masterVolume = 0.8f,
            isPlaying = true,
            smartAlarmConfig = alarmConfig,
            currentTime = LocalTime.of(7, 10),
            therapyMode = SleepTherapyMode.HRV_BOOST,
            hrvWindDownElapsedSeconds = 300L
        )

        assertTrue(updatedAlarm.isAlarmRinging)
        assertEquals(BrainwaveBand.BETA, params.targetBand)
        assertEquals(0.0f, params.breathPacerDepth, 0.001f)
        assertNull(params.hrvBoostPhase)
    }

    @Test
    fun `swa pink pulses engages 50ms nrem pulses and pauses on rem or arousal`() {
        val deepVitals = PhysiologicalState(
            heartRateBpm = 53,
            hrvRmssdMillis = 72.0,
            sleepStage = SleepStage.DEEP,
            baselineRestingHr = 60
        )

        // Phase 3 on Bedside Speaker: coerces Binaural -> Isochronic and enables SWA pulses
        val (swaParams, _) = engine.evaluate(
            vitals = deepVitals,
            baseCarrierHz = 136.1f,
            activeAcousticMode = AcousticMode.BINAURAL,
            noiseType = NoiseType.PINK,
            noiseVolume = 0.25f,
            noiseFilterCutoff = 1200f,
            masterVolume = 0.8f,
            isPlaying = true,
            smartAlarmConfig = SmartAlarmConfig(isEnabled = false),
            currentTime = LocalTime.of(1, 0),
            therapyMode = SleepTherapyMode.HRV_BOOST,
            hrvWindDownElapsedSeconds = 2000L,
            hrvProtocol = HrvBoostProtocol.SWA_PINK_PULSES,
            personalResonanceBpm = 5.5f,
            transducerType = TransducerType.OPEN_SPEAKERS
        )

        assertEquals(HrvBoostPhase.SWA_PULSE_ENHANCEMENT, swaParams.hrvBoostPhase)
        assertTrue(swaParams.swaPulseEnabled)
        assertEquals(0.80f, swaParams.swaPulseRateHz, 0.01f)
        assertEquals(AcousticMode.ISOCHRONIC, swaParams.acousticMode)
        assertEquals(5.5f / 60.0f, swaParams.breathCycleHz, 0.001f)
        assertTrue("Speaker SWA headroom tuned higher than earbuds", swaParams.swaPulseIntensity > 0.50f)

        // REM gate must immediately pause SWA pulses
        val remVitals = deepVitals.copy(sleepStage = SleepStage.REM, heartRateBpm = 60)
        val (remParams, _) = engine.evaluate(
            vitals = remVitals,
            baseCarrierHz = 136.1f,
            activeAcousticMode = AcousticMode.BINAURAL,
            noiseType = NoiseType.PINK,
            noiseVolume = 0.25f,
            noiseFilterCutoff = 1200f,
            masterVolume = 0.8f,
            isPlaying = true,
            smartAlarmConfig = SmartAlarmConfig(isEnabled = false),
            currentTime = LocalTime.of(2, 30),
            therapyMode = SleepTherapyMode.HRV_BOOST,
            hrvWindDownElapsedSeconds = 3600L,
            hrvProtocol = HrvBoostProtocol.SWA_PINK_PULSES,
            transducerType = TransducerType.HEADPHONES
        )

        assertEquals(HrvBoostPhase.SWA_PAUSED_REM, remParams.hrvBoostPhase)
        assertFalse("SWA pulses must pause during REM sleep", remParams.swaPulseEnabled)
    }

    @Test
    fun `cardiac deceleration pulse ramps down from start hr then hands off to swa pulses`() {
        val onsetVitals = PhysiologicalState(
            heartRateBpm = 72,
            hrvRmssdMillis = 48.0,
            sleepStage = SleepStage.AWAKE,
            baselineRestingHr = 60
        )

        val (startParams, _) = engine.evaluate(
            vitals = onsetVitals,
            baseCarrierHz = 136.1f,
            activeAcousticMode = AcousticMode.BINAURAL,
            noiseType = NoiseType.PINK,
            noiseVolume = 0.25f,
            noiseFilterCutoff = 1200f,
            masterVolume = 0.8f,
            isPlaying = true,
            smartAlarmConfig = SmartAlarmConfig(isEnabled = false),
            currentTime = LocalTime.of(22, 45),
            therapyMode = SleepTherapyMode.HRV_BOOST,
            hrvWindDownElapsedSeconds = 0L,
            hrvProtocol = HrvBoostProtocol.CARDIAC_DECEL_SWA,
            sessionStartHrBpm = 74
        )

        assertEquals(1.0f, startParams.cardiacDecelDepth, 0.01f)
        assertEquals(74.0f, startParams.cardiacTargetBpm, 0.5f)
        assertFalse(startParams.swaPulseEnabled)

        val (midFadeParams, _) = engine.evaluate(
            vitals = onsetVitals,
            baseCarrierHz = 136.1f,
            activeAcousticMode = AcousticMode.BINAURAL,
            noiseType = NoiseType.PINK,
            noiseVolume = 0.25f,
            noiseFilterCutoff = 1200f,
            masterVolume = 0.8f,
            isPlaying = true,
            smartAlarmConfig = SmartAlarmConfig(isEnabled = false),
            currentTime = LocalTime.of(22, 59),
            therapyMode = SleepTherapyMode.HRV_BOOST,
            hrvWindDownElapsedSeconds = 840L, // Midpoint of 780..900s cardiac fade
            hrvProtocol = HrvBoostProtocol.CARDIAC_DECEL_SWA,
            sessionStartHrBpm = 74
        )

        assertEquals(0.5f, midFadeParams.cardiacDecelDepth, 0.02f)
        assertTrue("Cardiac target BPM decelerated below baseline", midFadeParams.cardiacTargetBpm < 60.0f)

        val (deepHandoffParams, _) = engine.evaluate(
            vitals = onsetVitals.copy(heartRateBpm = 54, sleepStage = SleepStage.DEEP),
            baseCarrierHz = 136.1f,
            activeAcousticMode = AcousticMode.BINAURAL,
            noiseType = NoiseType.PINK,
            noiseVolume = 0.25f,
            noiseFilterCutoff = 1200f,
            masterVolume = 0.8f,
            isPlaying = true,
            smartAlarmConfig = SmartAlarmConfig(isEnabled = false),
            currentTime = LocalTime.of(0, 15),
            therapyMode = SleepTherapyMode.HRV_BOOST,
            hrvWindDownElapsedSeconds = 2000L,
            hrvProtocol = HrvBoostProtocol.CARDIAC_DECEL_SWA,
            sessionStartHrBpm = 74
        )

        assertEquals(0.0f, deepHandoffParams.cardiacDecelDepth, 0.001f)
        assertTrue("Hands off cleanly to overnight SWA pink pulses", deepHandoffParams.swaPulseEnabled)
    }

    @Test
    fun `baseline control protocol disables beats, breath swell, and swa pulses for clean n-of-1 control`() {
        val vitals = PhysiologicalState(
            heartRateBpm = 58,
            hrvRmssdMillis = 60.0,
            sleepStage = SleepStage.LIGHT,
            baselineRestingHr = 60
        )

        val (params, _) = engine.evaluate(
            vitals = vitals,
            baseCarrierHz = 136.1f,
            activeAcousticMode = AcousticMode.BINAURAL,
            noiseType = NoiseType.OFF,
            noiseVolume = 0.25f,
            noiseFilterCutoff = 1200f,
            masterVolume = 0.8f,
            isPlaying = true,
            smartAlarmConfig = SmartAlarmConfig(isEnabled = false),
            currentTime = LocalTime.of(23, 0),
            therapyMode = SleepTherapyMode.HRV_BOOST,
            hrvWindDownElapsedSeconds = 120L,
            hrvProtocol = HrvBoostProtocol.BASELINE_CONTROL
        )

        assertEquals(0.0f, params.toneLayerGain, 0.001f)
        assertEquals(0.0f, params.breathPacerDepth, 0.001f)
        assertEquals(0.0f, params.cardiacDecelDepth, 0.001f)
        assertFalse(params.swaPulseEnabled)
        assertEquals(NoiseType.PINK, params.noiseType)
    }

    @Test
    fun `rem shield masks onset, fades linearly 20 to 25m, and mutes broadband noise in nrem pulse window`() {
        val lightVitals = PhysiologicalState(
            heartRateBpm = 60,
            hrvRmssdMillis = 60.0,
            sleepStage = SleepStage.LIGHT,
            baselineRestingHr = 60
        )

        // 0-20m: Onset masking preserves broadband noise and blocks TMR
        val (onsetParams, _) = engine.evaluate(
            vitals = lightVitals,
            baseCarrierHz = 136.1f,
            activeAcousticMode = AcousticMode.BINAURAL,
            noiseType = NoiseType.PINK,
            noiseVolume = 0.40f,
            noiseFilterCutoff = 1200f,
            masterVolume = 0.8f,
            isPlaying = true,
            smartAlarmConfig = SmartAlarmConfig(isEnabled = false),
            currentTime = LocalTime.of(22, 30),
            therapyMode = SleepTherapyMode.ADAPTIVE,
            remShieldEnabled = true,
            sessionElapsedSeconds = 600L
        )
        assertEquals(RemShieldState.ONSET_MASKING, onsetParams.remShieldState)
        assertEquals(0.40f, onsetParams.noiseVolume, 0.01f)
        assertFalse(onsetParams.allowTmrCues)

        // 22.5m (1350s): Halfway through 1200..1500s fade-out -> 50% broadband noise
        val (fadeParams, _) = engine.evaluate(
            vitals = lightVitals,
            baseCarrierHz = 136.1f,
            activeAcousticMode = AcousticMode.BINAURAL,
            noiseType = NoiseType.PINK,
            noiseVolume = 0.40f,
            noiseFilterCutoff = 1200f,
            masterVolume = 0.8f,
            isPlaying = true,
            smartAlarmConfig = SmartAlarmConfig(isEnabled = false),
            currentTime = LocalTime.of(22, 42),
            therapyMode = SleepTherapyMode.ADAPTIVE,
            remShieldEnabled = true,
            sessionElapsedSeconds = 1350L
        )
        assertEquals(RemShieldState.FADING_TO_SILENCE, fadeParams.remShieldState)
        assertEquals(0.20f, fadeParams.noiseVolume, 0.01f)
        assertFalse(fadeParams.allowTmrCues)

        // 30m (1800s) in Deep NREM with SWA Pink Pulses -> broadband noise 0%, SWA pulses & TMR allowed
        val deepVitals = lightVitals.copy(heartRateBpm = 52, sleepStage = SleepStage.DEEP, hrvRmssdMillis = 74.0)
        val (nremParams, _) = engine.evaluate(
            vitals = deepVitals,
            baseCarrierHz = 136.1f,
            activeAcousticMode = AcousticMode.BINAURAL,
            noiseType = NoiseType.PINK,
            noiseVolume = 0.40f,
            noiseFilterCutoff = 1200f,
            masterVolume = 0.8f,
            isPlaying = true,
            smartAlarmConfig = SmartAlarmConfig(isEnabled = false),
            currentTime = LocalTime.of(23, 0),
            therapyMode = SleepTherapyMode.HRV_BOOST,
            hrvWindDownElapsedSeconds = 1800L,
            hrvProtocol = HrvBoostProtocol.SWA_PINK_PULSES,
            remShieldEnabled = true,
            sessionElapsedSeconds = 1800L
        )
        assertEquals(RemShieldState.NREM_PULSE_WINDOW, nremParams.remShieldState)
        assertEquals(0.0f, nremParams.noiseVolume, 0.001f)
        assertTrue(nremParams.swaPulseEnabled)
        assertTrue(nremParams.allowTmrCues)
    }

    @Test
    fun `rem shield enforces hard 0 percent silence during rem sleep and late night circadian window`() {
        val remVitals = PhysiologicalState(
            heartRateBpm = 62,
            hrvRmssdMillis = 55.0,
            sleepStage = SleepStage.REM,
            baselineRestingHr = 60
        )

        val (remParams, _) = engine.evaluate(
            vitals = remVitals,
            baseCarrierHz = 136.1f,
            activeAcousticMode = AcousticMode.BINAURAL,
            noiseType = NoiseType.PINK,
            noiseVolume = 0.35f,
            noiseFilterCutoff = 1200f,
            masterVolume = 0.8f,
            isPlaying = true,
            smartAlarmConfig = SmartAlarmConfig(isEnabled = false),
            currentTime = LocalTime.of(2, 0),
            therapyMode = SleepTherapyMode.HRV_BOOST,
            hrvWindDownElapsedSeconds = 7200L,
            hrvProtocol = HrvBoostProtocol.SWA_PINK_PULSES,
            remShieldEnabled = true,
            sessionElapsedSeconds = 7200L
        )
        assertEquals(RemShieldState.REM_SILENCE_ACTIVE, remParams.remShieldState)
        assertEquals(0.0f, remParams.noiseVolume, 0.001f)
        assertEquals(0.0f, remParams.toneLayerGain, 0.001f)
        assertFalse(remParams.swaPulseEnabled)
        assertFalse(remParams.allowTmrCues)

        // Late-night circadian REM block (>= 5.5 hours = 19800s) even if wearable reports LIGHT/DEEP
        val lateNightVitals = remVitals.copy(sleepStage = SleepStage.LIGHT, heartRateBpm = 56)
        val (lateParams, _) = engine.evaluate(
            vitals = lateNightVitals,
            baseCarrierHz = 136.1f,
            activeAcousticMode = AcousticMode.BINAURAL,
            noiseType = NoiseType.PINK,
            noiseVolume = 0.35f,
            noiseFilterCutoff = 1200f,
            masterVolume = 0.8f,
            isPlaying = true,
            smartAlarmConfig = SmartAlarmConfig(isEnabled = false),
            currentTime = LocalTime.of(5, 0),
            therapyMode = SleepTherapyMode.HRV_BOOST,
            hrvWindDownElapsedSeconds = AdaptiveMappingEngine.REM_SHIELD_LATE_NIGHT_SECONDS,
            hrvProtocol = HrvBoostProtocol.SWA_PINK_PULSES,
            remShieldEnabled = true,
            sessionElapsedSeconds = AdaptiveMappingEngine.REM_SHIELD_LATE_NIGHT_SECONDS
        )
        assertEquals(RemShieldState.REM_SILENCE_ACTIVE, lateParams.remShieldState)
        assertEquals(0.0f, lateParams.noiseVolume, 0.001f)
        assertEquals(0.0f, lateParams.toneLayerGain, 0.001f)
        assertFalse(lateParams.swaPulseEnabled)
        assertFalse(lateParams.allowTmrCues)
    }

    @Test
    fun `rem shield disabled preserves continuous noise across sleep stages`() {
        val remVitals = PhysiologicalState(
            heartRateBpm = 60,
            hrvRmssdMillis = 56.0,
            sleepStage = SleepStage.REM,
            baselineRestingHr = 60
        )

        val (params, _) = engine.evaluate(
            vitals = remVitals,
            baseCarrierHz = 160f,
            activeAcousticMode = AcousticMode.BINAURAL,
            noiseType = NoiseType.PINK,
            noiseVolume = 0.35f,
            noiseFilterCutoff = 1200f,
            masterVolume = 0.8f,
            isPlaying = true,
            smartAlarmConfig = SmartAlarmConfig(isEnabled = false),
            currentTime = LocalTime.of(3, 0),
            therapyMode = SleepTherapyMode.ADAPTIVE,
            remShieldEnabled = false,
            sessionElapsedSeconds = 7200L
        )
        assertEquals(RemShieldState.DISABLED, params.remShieldState)
        assertEquals(0.35f, params.noiseVolume, 0.01f)
        assertFalse(params.allowTmrCues)
    }

    @Test
    fun `tmr overnight cue scheduler enforces 5_5s spindle refractory gap and swa rest window`() {
        // Blocked before 5.5s spindle refractory gap completes
        assertFalse(
            CognitiveLabEngine.shouldFireOvernightTmrCue(
                allowTmrCues = true,
                isSwaPulseWindowActive = false,
                isDeckArmed = true,
                hasCuedCards = true,
                secondsSinceLastCue = 5.4
            )
        )
        // Blocked during active 6s 50ms SWA pulse train
        assertFalse(
            CognitiveLabEngine.shouldFireOvernightTmrCue(
                allowTmrCues = true,
                isSwaPulseWindowActive = true,
                isDeckArmed = true,
                hasCuedCards = true,
                secondsSinceLastCue = 10.0
            )
        )
        // Blocked when mapping engine disallows TMR (REM / Awake / Arousal)
        assertFalse(
            CognitiveLabEngine.shouldFireOvernightTmrCue(
                allowTmrCues = false,
                isSwaPulseWindowActive = false,
                isDeckArmed = true,
                hasCuedCards = true,
                secondsSinceLastCue = 10.0
            )
        )
        // Blocked when deck disarmed or no cued cards
        assertFalse(
            CognitiveLabEngine.shouldFireOvernightTmrCue(
                allowTmrCues = true,
                isSwaPulseWindowActive = false,
                isDeckArmed = false,
                hasCuedCards = true,
                secondsSinceLastCue = 10.0
            )
        )
        // Allowed cleanly in NREM SWA rest window after >= 5.5s
        assertTrue(
            CognitiveLabEngine.shouldFireOvernightTmrCue(
                allowTmrCues = true,
                isSwaPulseWindowActive = false,
                isDeckArmed = true,
                hasCuedCards = true,
                secondsSinceLastCue = 5.5
            )
        )
    }

    @Test
    fun `fluid readiness score, tmr retention lift, and cognitive impact summary compute accurately`() {
        val (accPct, readiness) = CognitiveLabEngine.computeFluidReadinessScore(
            correctMatches = 7,
            totalTargets = 8,
            falseAlarms = 1,
            avgReactionMs = 450,
            nBackLevel = 2
        )
        assertTrue("Accuracy should reflect hit rate minus false alarm penalty", accPct in 75..85)
        assertTrue("2-Back fast accurate performance yields high readiness", readiness in 85..100)

        val check1 = CognitiveCheckEntity(
            cuedRecalled = 4,
            cuedTotal = 4,
            uncuedRecalled = 2,
            uncuedTotal = 4,
            fluidAccuracyPercent = accPct,
            avgReactionMs = 450,
            fluidReadinessScore = 90
        )
        val check2 = CognitiveCheckEntity(
            cuedRecalled = 3,
            cuedTotal = 4,
            uncuedRecalled = 2,
            uncuedTotal = 4,
            fluidAccuracyPercent = 76,
            avgReactionMs = 600,
            fluidReadinessScore = 80
        )
        assertEquals(50, CognitiveLabEngine.computeTmrRetentionLiftPercent(check1))
        assertEquals(25, CognitiveLabEngine.computeTmrRetentionLiftPercent(check2))

        val session = SleepSessionEntity(
            startTimeMillis = 1000L,
            endTimeMillis = 28900_000L,
            durationSeconds = 28800L,
            avgHeartRateBpm = 54,
            minHeartRateBpm = 48,
            avgHrvRmssd = 72.0,
            peakHrvRmssd = 86.0,
            deepSleepPercent = 25,
            lightSleepPercent = 50,
            remSleepPercent = 20,
            awakePercent = 5,
            therapyMode = SleepTherapyMode.HRV_BOOST.name,
            wakeUpTrigger = "Manual",
            remShieldEnabled = true,
            remShieldProtectedSeconds = 5400L, // 90 min
            tmrCuesDelivered = 18
        )
        val insight = HypnagogicInsightEntity(
            problemPrompt = "Kernel scheduling",
            capturedInsight = "Wavelet priority queue",
            napDurationSeconds = 540L,
            cyclesCompleted = 1
        )

        val summary = CognitiveLabEngine.computeCognitiveImpactSummary(
            sessions = listOf(session),
            checks = listOf(check1, check2),
            insights = listOf(insight)
        )
        assertEquals(90, summary.totalRemProtectedMinutes)
        assertEquals(18, summary.totalTmrCuesDelivered)
        assertEquals(85, summary.avgFluidReadinessScore)
        assertEquals(38, summary.avgTmrRetentionLiftPercent)
        assertEquals(2, summary.completedChecksCount)
        assertEquals(1, summary.insightsCapturedCount)
    }
}
