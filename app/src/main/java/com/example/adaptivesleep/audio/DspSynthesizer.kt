package com.example.adaptivesleep.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Process
import android.util.Log
import com.example.adaptivesleep.data.model.AcousticMode
import com.example.adaptivesleep.data.model.AudioSynthesisParams
import com.example.adaptivesleep.data.model.NoiseType
import com.example.adaptivesleep.data.model.TmrAcousticMotif
import com.example.adaptivesleep.data.model.TransducerType
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/**
 * Real-time Algorithmic DSP AudioTrack Synthesizer.
 * Generates continuous stereo PCM audio streams with zero-latency buffer updates,
 * continuous phase accumulators, linear parameter slewing, cross-fading,
 * calibrated asymmetric respiratory resonance modulation (45% inhale / 55% exhale),
 * open-loop 50 ms rhythmic SWA pink noise pulse trains (ON/OFF blocks),
 * heart-rate-guided acoustic cardiac deceleration pulses,
 * 6 zero-click polyphonic Targeted Memory Reactivation (TMR) harmonic motifs, and
 * gentle MIT Dormio N1 wake chimes.
 */
class DspSynthesizer {

    private val tag = "DspSynthesizer"
    val sampleRate = 44100
    private val bufferSizeSamples = 2048 // ~46ms buffer chunk for low latency and zero dropouts

    private var audioTrack: AudioTrack? = null
    private var synthesisThread: Thread? = null
    private val isRunning = AtomicBoolean(false)

    // Current target parameters
    @Volatile
    private var targetParams = AudioSynthesisParams()

    // Smoothly slewed internal synthesis state (sample-by-sample linear interpolation)
    private var currentCarrierHz = 160.0f
    private var currentBeatHz = 2.0f
    private var currentMasterVolume = 0.0f
    private var currentNoiseVolume = 0.0f
    private var currentCutoffHz = 1200.0f
    private var currentBreathPacerDepth = 0.0f
    private var currentToneLayerGain = 1.0f
    private var currentSwaPulseIntensity = 0.0f
    private var currentCardiacDecelDepth = 0.0f
    private var currentCardiacBpm = 62.0f

    // Phase accumulators (radians in [0, 2*PI))
    private var phaseLeft = 0.0
    private var phaseRight = 0.0
    private var phaseModulation = 0.0
    private var phaseMonaural1 = 0.0
    private var phaseMonaural2 = 0.0

    // Normalized resonant breathing phase [0.0, 1.0)
    // 0.00..0.45 = inhale; 0.45..1.00 = extended parasympathetic exhale
    @Volatile
    private var phaseBreath = 0.0

    @Volatile
    var currentBreathEnvelope: Float = 0.0f
        private set

    @Volatile
    var isBreathInhaling: Boolean = true
        private set

    // Open-loop 50 ms SWA Pink Noise Pulse state
    private var swaBlockTimerSeconds = 0.0
    private var swaPulseTimerSeconds = 0.0
    private var sp0 = 0.0
    private var sp1 = 0.0
    private var sp2 = 0.0
    private var sp3 = 0.0
    private var sp4 = 0.0
    private var sp5 = 0.0
    private var sp6 = 0.0
    private var swaLpState = 0.0
    private var swaHpState = 0.0

    @Volatile
    var isSwaPulseWindowActive: Boolean = false
        private set

    @Volatile
    var currentSwaPulseEnvelope: Float = 0.0f
        private set

    // Heart-Rate-Guided Acoustic Deceleration Pulse state
    private var cardiacCycleSeconds = 0.0
    private var cardiacPhase1 = 0.0
    private var cardiacPhase2 = 0.0

    @Volatile
    var currentCardiacPulseEnvelope: Float = 0.0f
        private set

    // Targeted Memory Reactivation (TMR) & Dormio Wake Chime one-shot overlay state
    private data class ActiveMotifRequest(
        val frequencies: FloatArray,
        val noteDelaySeconds: Float,
        val gain: Float,
        val durationSeconds: Double
    )

    @Volatile
    private var pendingMotifRequest: ActiveMotifRequest? = null
    private var activeMotif: ActiveMotifRequest? = null
    private var motifElapsedSeconds: Double = 0.0
    private val motifPhases = DoubleArray(6)

    @Volatile
    var currentTmrMotifEnvelope: Float = 0.0f
        private set

    // Mode cross-fading state
    private var activeMode = AcousticMode.BINAURAL
    private var previousMode = AcousticMode.BINAURAL
    private var crossfadeProgress = 1.0f // 1.0 = fully transitioned

    // Ambient Noise Generator internal state (Paul Kellet 6-stage filter)
    private var p0 = 0.0
    private var p1 = 0.0
    private var p2 = 0.0
    private var p3 = 0.0
    private var p4 = 0.0
    private var p5 = 0.0
    private var p6 = 0.0

    // Brown noise leaky integrator
    private var brownVal = 0.0

    // Low-pass filter state for ambient noise
    private var lpFilteredNoise = 0.0

    // Smart Alarm Chime State
    @Volatile
    var isAlarmChiming = false
    private var alarmTimerSamples = 0L
    private val chimeFrequencies = floatArrayOf(329.63f, 440.0f, 554.37f, 659.25f) // E4, A4, C#5, E5
    private val chimePhases = DoubleArray(4)

    /**
     * Resets the resonant breathing phase and cardiac cycle cleanly to the start of an inhale.
     */
    fun resetBreathPhase() {
        phaseBreath = 0.0
        currentBreathEnvelope = 0.0f
        isBreathInhaling = true
        swaBlockTimerSeconds = 0.0
        swaPulseTimerSeconds = 0.0
        cardiacCycleSeconds = 0.0
        isSwaPulseWindowActive = false
        currentSwaPulseEnvelope = 0.0f
        currentCardiacPulseEnvelope = 0.0f
        currentTmrMotifEnvelope = 0.0f
    }

    /**
     * Triggers one of the 6 smooth polyphonic TMR harmonic motifs.
     * - When the continuous sleep stream is active, mixes seamlessly inside the DSP audio loop.
     * - When idle (e.g., during Pre-Sleep Study & Anchor Drill), renders a clean one-shot AudioTrack preview.
     */
    fun triggerTmrMotif(motif: TmrAcousticMotif, gain: Float = 0.24f) {
        val request = ActiveMotifRequest(
            frequencies = motif.noteFrequenciesHz,
            noteDelaySeconds = motif.noteDelaySeconds,
            gain = gain.coerceIn(0.05f, 0.70f),
            durationSeconds = 2.0
        )
        if (isRunning.get()) {
            pendingMotifRequest = request
        } else {
            playStandaloneOneShot(request)
        }
    }

    /**
     * Plays a gentle crystalline major-9th chime to softly lift the user out of MIT Dormio Stage N1
     * without triggering a startle reflex that erases hypnagogic imagery.
     */
    fun triggerDormioWakeChime() {
        val request = ActiveMotifRequest(
            frequencies = floatArrayOf(523.25f, 659.25f, 783.99f, 987.77f, 1174.66f), // C5, E5, G5, B5, D6
            noteDelaySeconds = 0.22f,
            gain = 0.42f,
            durationSeconds = 2.6
        )
        if (isRunning.get()) {
            pendingMotifRequest = request
        } else {
            playStandaloneOneShot(request)
        }
    }

    private fun playStandaloneOneShot(request: ActiveMotifRequest) {
        Thread {
            var track: AudioTrack? = null
            try {
                val totalSamples = (sampleRate * request.durationSeconds).toInt()
                val pcm = ShortArray(totalSamples * 2)
                val dt = 1.0 / sampleRate
                val twoPi = 2.0 * PI
                val localPhases = DoubleArray(request.frequencies.size)
                var idx = 0

                for (s in 0 until totalSamples) {
                    val elapsed = s * dt
                    var sum = 0.0
                    var envPeak = 0.0
                    for (n in request.frequencies.indices) {
                        val t = elapsed - (n * request.noteDelaySeconds)
                        if (t > 0.0) {
                            val attack = if (t < 0.035) 0.5 * (1.0 - cos(PI * (t / 0.035))) else 1.0
                            val decay = exp(-t * 2.6)
                            val env = attack * decay
                            localPhases[n] = (localPhases[n] + twoPi * request.frequencies[n] * dt) % twoPi
                            val fundamental = sin(localPhases[n])
                            val warmHarmonic = 0.14 * sin(localPhases[n] * 2.0)
                            sum += (fundamental + warmHarmonic) * env * (0.45 / request.frequencies.size.coerceAtLeast(1))
                            if (env > envPeak) envPeak = env
                        }
                    }
                    val scaled = softClip(sum * request.gain * 2.4)
                    val sampleShort = (scaled * 32767.0).toInt().coerceIn(-32768, 32767).toShort()
                    pcm[idx++] = sampleShort
                    pcm[idx++] = sampleShort
                    if (s % 1024 == 0) {
                        currentTmrMotifEnvelope = envPeak.toFloat()
                    }
                }

                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .build()
                    )
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(pcm, 0, pcm.size)
                track.play()
                Thread.sleep((request.durationSeconds * 1000).toLong() + 120L)
            } catch (e: Exception) {
                Log.w(tag, "One-shot harmonic motif preview skipped: ${e.message}")
            } finally {
                currentTmrMotifEnvelope = 0.0f
                try {
                    track?.stop()
                    track?.release()
                } catch (_: Exception) {
                    // Safe ignore
                }
            }
        }.apply {
            name = "AdaptiveSleep-MotifPreview"
            isDaemon = true
            start()
        }
    }

    /**
     * Updates synthesis target parameters smoothly.
     */
    fun updateParams(params: AudioSynthesisParams) {
        if (params.acousticMode != targetParams.acousticMode) {
            previousMode = activeMode
            activeMode = params.acousticMode
            crossfadeProgress = 0.0f // Trigger smooth crossfade
        }
        targetParams = params
    }

    /**
     * Starts the audio synthesis thread and stream.
     */
    @Synchronized
    fun start() {
        if (isRunning.get()) return

        val minBufferSize = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_STEREO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        val trackBufferSize = maxOf(minBufferSize * 2, bufferSizeSamples * 4)

        audioTrack = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .build()
            )
            .setBufferSizeInBytes(trackBufferSize)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        isRunning.set(true)
        audioTrack?.play()

        synthesisThread = Thread {
            Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO)
            runSynthesisLoop()
        }.apply {
            name = "AdaptiveSleep-DSP"
            start()
        }
        Log.d(tag, "AudioTrack synthesis engine initialized and running")
    }

    /**
     * Stops the audio synthesis thread cleanly.
     */
    @Synchronized
    fun stop() {
        if (!isRunning.get()) return
        isRunning.set(false)
        try {
            synthesisThread?.interrupt()
            synthesisThread?.join(500)
            audioTrack?.stop()
            audioTrack?.release()
        } catch (e: Exception) {
            Log.e(tag, "Error stopping DSP engine", e)
        } finally {
            audioTrack = null
            synthesisThread = null
            isSwaPulseWindowActive = false
            currentSwaPulseEnvelope = 0.0f
            currentCardiacPulseEnvelope = 0.0f
            currentTmrMotifEnvelope = 0.0f
        }
        Log.d(tag, "AudioTrack synthesis engine stopped")
    }

    /**
     * Main high-priority DSP synthesis loop.
     */
    private fun runSynthesisLoop() {
        val pcmBuffer = ShortArray(bufferSizeSamples * 2) // Interleaved Stereo (L, R)
        val twoPi = 2.0 * PI
        val dt = 1.0 / sampleRate

        // Slewing filter coefficients (low-pass smoothing for zero clicks)
        val freqSlewFactor = 0.0015f
        val volSlewFactor = 0.002f
        val depthSlewFactor = 0.0005f

        while (isRunning.get() && !Thread.currentThread().isInterrupted) {
            val params = targetParams
            val targetCarrier = params.carrierFrequencyHz.coerceIn(80.0f, 350.0f)
            val targetBeat = params.beatFrequencyHz.coerceIn(0.2f, 30.0f)
            val targetMaster = if (params.isPlaying) params.masterVolume.coerceIn(0.0f, 1.0f) else 0.0f
            val targetNoise = if (params.isPlaying && params.noiseType != NoiseType.OFF) {
                params.noiseVolume.coerceIn(0.0f, 1.0f)
            } else 0.0f
            val targetCutoff = params.noiseFilterCutoffHz.coerceIn(200.0f, 4000.0f)
            val targetBreathDepth = if (params.isPlaying) params.breathPacerDepth.coerceIn(0.0f, 1.0f) else 0.0f
            val breathRateHz = params.breathCycleHz.coerceIn(0.05f, 0.25f).toDouble()
            val targetToneGain = if (params.isPlaying) params.toneLayerGain.coerceIn(0.0f, 1.0f) else 0.0f

            val targetSwaIntensity = if (params.isPlaying && params.swaPulseEnabled) {
                params.swaPulseIntensity.coerceIn(0.0f, 1.0f)
            } else 0.0f
            val swaOnSeconds = params.swaOnWindowSeconds.coerceIn(2.0f, 20.0f).toDouble()
            val swaOffSeconds = params.swaOffWindowSeconds.coerceIn(2.0f, 30.0f).toDouble()
            val swaBlockTotal = swaOnSeconds + swaOffSeconds
            val swaPulsePeriod = 1.0 / params.swaPulseRateHz.coerceIn(0.5f, 1.5f).toDouble()

            val targetCardiacDepth = if (params.isPlaying) params.cardiacDecelDepth.coerceIn(0.0f, 1.0f) else 0.0f
            val targetCardiacBpm = params.cardiacTargetBpm.coerceIn(42.0f, 110.0f)
            val isSpeakerOutput = params.transducerType == TransducerType.OPEN_SPEAKERS

            // Pick up any newly queued TMR motif / Dormio wake chime
            val incomingMotif = pendingMotifRequest
            if (incomingMotif != null) {
                activeMotif = incomingMotif
                motifElapsedSeconds = 0.0
                for (k in motifPhases.indices) motifPhases[k] = 0.0
                pendingMotifRequest = null
            }

            var bufferIdx = 0
            var peakSwaEnvInBuffer = 0.0
            var peakCardiacEnvInBuffer = 0.0
            var peakMotifEnvInBuffer = 0.0
            var swaOnInBuffer = false

            for (i in 0 until bufferSizeSamples) {
                // 1. Slew parameters continuously
                currentCarrierHz += (targetCarrier - currentCarrierHz) * freqSlewFactor
                currentBeatHz += (targetBeat - currentBeatHz) * freqSlewFactor
                currentMasterVolume += (targetMaster - currentMasterVolume) * volSlewFactor
                currentNoiseVolume += (targetNoise - currentNoiseVolume) * volSlewFactor
                currentCutoffHz += (targetCutoff - currentCutoffHz) * freqSlewFactor
                currentBreathPacerDepth += (targetBreathDepth - currentBreathPacerDepth) * depthSlewFactor
                currentToneLayerGain += (targetToneGain - currentToneLayerGain) * depthSlewFactor
                currentSwaPulseIntensity += (targetSwaIntensity - currentSwaPulseIntensity) * depthSlewFactor
                currentCardiacDecelDepth += (targetCardiacDepth - currentCardiacDecelDepth) * depthSlewFactor
                currentCardiacBpm += (targetCardiacBpm - currentCardiacBpm) * depthSlewFactor

                if (crossfadeProgress < 1.0f) {
                    crossfadeProgress = (crossfadeProgress + (1.0f / 8820.0f)).coerceAtMost(1.0f)
                }

                // 2. Advance Calibrated Asymmetric Respiratory Resonance Envelope (45% inhale / 55% exhale)
                var breathCurve = 0.5
                if (currentBreathPacerDepth > 0.0005f) {
                    phaseBreath = (phaseBreath + breathRateHz * dt) % 1.0
                    breathCurve = computeAsymmetricBreathEnvelope(phaseBreath)
                }

                // 3. Synthesize Entrainment Tone Signals
                val sampleCarrier = currentCarrierHz.toDouble()
                val sampleBeat = currentBeatHz.toDouble()

                phaseLeft = (phaseLeft + twoPi * sampleCarrier * dt) % twoPi
                phaseRight = (phaseRight + twoPi * (sampleCarrier + sampleBeat) * dt) % twoPi
                phaseModulation = (phaseModulation + twoPi * sampleBeat * dt) % twoPi
                phaseMonaural1 = (phaseMonaural1 + twoPi * sampleCarrier * dt) % twoPi
                phaseMonaural2 = (phaseMonaural2 + twoPi * (sampleCarrier + sampleBeat) * dt) % twoPi

                val (currL, currR) = computeModeSample(activeMode)
                val (rawToneL, rawToneR) = if (crossfadeProgress < 1.0f) {
                    val (prevL, prevR) = computeModeSample(previousMode)
                    val wCurr = crossfadeProgress
                    val wPrev = 1.0f - crossfadeProgress
                    Pair(prevL * wPrev + currL * wCurr, prevR * wPrev + currR * wCurr)
                } else {
                    Pair(currL, currR)
                }

                val toneBreathGain = 1.0 + ((breathCurve - 0.5) * 0.28 * currentBreathPacerDepth)
                val finalToneL = rawToneL * toneBreathGain * currentToneLayerGain
                val finalToneR = rawToneR * toneBreathGain * currentToneLayerGain

                // 4. Generate Ambient Masking Noise with resonant breath filter sweep
                val modulatedCutoff = if (currentBreathPacerDepth > 0.0005f) {
                    val swellRatio = (0.55 + 0.65 * breathCurve).toFloat()
                    val blendedRatio = 1.0f + (swellRatio - 1.0f) * currentBreathPacerDepth
                    (currentCutoffHz * blendedRatio).coerceIn(250.0f, 3600.0f)
                } else {
                    currentCutoffHz
                }
                val noiseBreathGain = 1.0 + ((breathCurve - 0.5) * 0.36 * currentBreathPacerDepth)
                val noiseSample = generateNoiseSample(params.noiseType, modulatedCutoff) *
                    currentNoiseVolume * noiseBreathGain

                // 5. Open-Loop 50 ms SWA Pink Noise Pulse Layer (ON/OFF rhythmic bursts)
                var swaPulseSample = 0.0
                if (currentSwaPulseIntensity > 0.0005f) {
                    swaBlockTimerSeconds = (swaBlockTimerSeconds + dt) % swaBlockTotal
                    val inOnWindow = swaBlockTimerSeconds < swaOnSeconds
                    if (inOnWindow) {
                        swaOnInBuffer = true
                        swaPulseTimerSeconds = (swaPulseTimerSeconds + dt) % swaPulsePeriod
                        val pulseDurationSec = 0.050
                        if (swaPulseTimerSeconds < pulseDurationSec) {
                            val hannEnv = 0.5 * (1.0 - cos(twoPi * (swaPulseTimerSeconds / pulseDurationSec)))
                            val softPinkBurst = generateSwaWarmPinkSample()
                            swaPulseSample = softPinkBurst * hannEnv * currentSwaPulseIntensity * 0.42
                            if (hannEnv > peakSwaEnvInBuffer) peakSwaEnvInBuffer = hannEnv
                        }
                    } else {
                        swaPulseTimerSeconds = 0.0
                    }
                }

                // 6. Heart-Rate-Guided Acoustic Deceleration Pulse ("lub-dub" organic sub/warm resonance)
                var cardiacSample = 0.0
                if (currentCardiacDecelDepth > 0.0005f) {
                    val beatPeriodSec = 60.0 / currentCardiacBpm.toDouble()
                    cardiacCycleSeconds = (cardiacCycleSeconds + dt) % beatPeriodSec
                    val (cSample, cEnv) = computeCardiacDecelSample(
                        cycleSec = cardiacCycleSeconds,
                        dt = dt,
                        isSpeakerOutput = isSpeakerOutput
                    )
                    cardiacSample = cSample * currentCardiacDecelDepth * 0.28
                    if (cEnv > peakCardiacEnvInBuffer) peakCardiacEnvInBuffer = cEnv
                }

                // 7. Polyphonic TMR Harmonic Motif / Dormio Chime Overlay
                var motifSample = 0.0
                val motif = activeMotif
                if (motif != null) {
                    val (mSample, mEnv) = computeMotifSample(motif, dt)
                    motifSample = mSample
                    if (mEnv > peakMotifEnvInBuffer) peakMotifEnvInBuffer = mEnv
                    motifElapsedSeconds += dt
                    if (motifElapsedSeconds >= motif.durationSeconds) {
                        activeMotif = null
                    }
                }

                // 8. Synthesize Gentle Smart Alarm Chime if active
                var alarmSampleL = 0.0
                var alarmSampleR = 0.0
                if (isAlarmChiming) {
                    val (alL, alR) = computeAlarmChime(dt)
                    alarmSampleL = alL
                    alarmSampleR = alR
                }

                // 9. Mix all acoustic layers and apply Master Volume
                val mixedL = (finalToneL * 0.62 + noiseSample * 0.32 + swaPulseSample + cardiacSample + motifSample + alarmSampleL) *
                    currentMasterVolume
                val mixedR = (finalToneR * 0.62 + noiseSample * 0.32 + swaPulseSample + cardiacSample + motifSample + alarmSampleR) *
                    currentMasterVolume

                // 10. Soft-clipping saturation to prevent digital distortion
                val clippedL = softClip(mixedL)
                val clippedR = softClip(mixedR)

                pcmBuffer[bufferIdx++] = (clippedL * 32767.0).toInt().coerceIn(-32768, 32767).toShort()
                pcmBuffer[bufferIdx++] = (clippedR * 32767.0).toInt().coerceIn(-32768, 32767).toShort()
            }

            // Publish latest telemetry snapshot once per ~46ms buffer for smooth UI sync
            if (currentBreathPacerDepth > 0.0005f) {
                currentBreathEnvelope = computeAsymmetricBreathEnvelope(phaseBreath).toFloat()
                isBreathInhaling = phaseBreath < 0.45
            } else {
                currentBreathEnvelope = 0.0f
                isBreathInhaling = true
            }
            isSwaPulseWindowActive = swaOnInBuffer
            currentSwaPulseEnvelope = peakSwaEnvInBuffer.toFloat()
            currentCardiacPulseEnvelope = peakCardiacEnvInBuffer.toFloat()
            currentTmrMotifEnvelope = peakMotifEnvInBuffer.toFloat()

            val written = audioTrack?.write(pcmBuffer, 0, pcmBuffer.size) ?: -1
            if (written < 0) {
                Log.w(tag, "AudioTrack write returned $written")
            }
        }
    }

    private fun computeMotifSample(request: ActiveMotifRequest, dt: Double): Pair<Double, Double> {
        val twoPi = 2.0 * PI
        var mixed = 0.0
        var envPeak = 0.0
        val count = minOf(request.frequencies.size, motifPhases.size)
        for (n in 0 until count) {
            val t = motifElapsedSeconds - (n * request.noteDelaySeconds)
            if (t > 0.0) {
                val attack = if (t < 0.035) 0.5 * (1.0 - cos(PI * (t / 0.035))) else 1.0
                val decay = exp(-t * 2.6)
                val env = attack * decay
                motifPhases[n] = (motifPhases[n] + twoPi * request.frequencies[n] * dt) % twoPi
                val fundamental = sin(motifPhases[n])
                val warmHarmonic = 0.14 * sin(motifPhases[n] * 2.0)
                mixed += (fundamental + warmHarmonic) * env * (0.45 / count.coerceAtLeast(1))
                if (env > envPeak) envPeak = env
            }
        }
        return Pair(mixed * request.gain * 2.0, envPeak)
    }

    /**
     * Asymmetric raised-cosine breath envelope:
     * - 0.00..0.45: smooth inhale rise from 0.0 to 1.0
     * - 0.45..1.00: extended parasympathetic exhale fall from 1.0 to 0.0
     */
    private fun computeAsymmetricBreathEnvelope(normalizedPhase: Double): Double {
        return if (normalizedPhase < 0.45) {
            val inhaleProgress = normalizedPhase / 0.45
            0.5 * (1.0 - cos(PI * inhaleProgress))
        } else {
            val exhaleProgress = (normalizedPhase - 0.45) / 0.55
            0.5 * (1.0 + cos(PI * exhaleProgress))
        }
    }

    /**
     * Generates band-shaped warm pink noise (approx 160 Hz - 1350 Hz) for velvety 50 ms SWA pulses
     * that sound soothing and never harsh on either bedside speakers or sleep earbuds.
     */
    private fun generateSwaWarmPinkSample(): Double {
        val white = (Random.nextDouble() * 2.0) - 1.0
        sp0 = 0.99886 * sp0 + white * 0.0555179
        sp1 = 0.99332 * sp1 + white * 0.0750759
        sp2 = 0.96900 * sp2 + white * 0.1538520
        sp3 = 0.86650 * sp3 + white * 0.3104856
        sp4 = 0.55000 * sp4 + white * 0.5329522
        sp5 = -0.7616 * sp5 - white * 0.0168980
        val rawPink = (sp0 + sp1 + sp2 + sp3 + sp4 + sp5 + sp6 + white * 0.5362) * 0.14
        sp6 = white * 0.115926

        val lpAlpha = 0.16
        swaLpState += lpAlpha * (rawPink - swaLpState)

        val hpAlpha = 0.02
        swaHpState += hpAlpha * (swaLpState - swaHpState)
        return swaLpState - swaHpState
    }

    /**
     * Synthesizes a subtle, organic muted cardiac pulse ("lub-dub") tuned for speaker or headphones.
     */
    private fun computeCardiacDecelSample(
        cycleSec: Double,
        dt: Double,
        isSpeakerOutput: Boolean
    ): Pair<Double, Double> {
        val twoPi = 2.0 * PI
        val primaryFreq = if (isSpeakerOutput) 88.0 else 58.0
        val secondaryFreq = if (isSpeakerOutput) 74.0 else 48.0

        cardiacPhase1 = (cardiacPhase1 + twoPi * primaryFreq * dt) % twoPi
        cardiacPhase2 = (cardiacPhase2 + twoPi * secondaryFreq * dt) % twoPi

        var env1 = 0.0
        if (cycleSec < 0.18) {
            val attack = (cycleSec / 0.015).coerceAtMost(1.0)
            env1 = attack * exp(-cycleSec * 20.0)
        }

        var env2 = 0.0
        val t2 = cycleSec - 0.23
        if (t2 in 0.0..0.14) {
            val attack2 = (t2 / 0.015).coerceAtMost(1.0)
            env2 = attack2 * exp(-t2 * 25.0) * 0.45
        }

        val sample = (sin(cardiacPhase1) * env1) + (sin(cardiacPhase2) * env2)
        val peakEnv = maxOf(env1, env2)
        return Pair(sample, peakEnv)
    }

    private fun computeModeSample(mode: AcousticMode): Pair<Double, Double> {
        return when (mode) {
            AcousticMode.BINAURAL -> {
                val l = sin(phaseLeft)
                val r = sin(phaseRight)
                Pair(l, r)
            }
            AcousticMode.ISOCHRONIC -> {
                val carrier = sin(phaseLeft)
                val envelope = ((0.5 + 0.5 * cos(phaseModulation)).coerceIn(0.0, 1.0)).pow(1.6)
                val isochronic = carrier * envelope
                Pair(isochronic, isochronic)
            }
            AcousticMode.MONAURAL -> {
                val monaural = 0.5 * (sin(phaseMonaural1) + sin(phaseMonaural2))
                Pair(monaural, monaural)
            }
        }
    }

    private fun generateNoiseSample(noiseType: NoiseType, cutoffHz: Float): Double {
        if (noiseType == NoiseType.OFF) return 0.0

        val white = (Random.nextDouble() * 2.0) - 1.0

        val rawNoise = when (noiseType) {
            NoiseType.PINK -> {
                p0 = 0.99886 * p0 + white * 0.0555179
                p1 = 0.99332 * p1 + white * 0.0750759
                p2 = 0.96900 * p2 + white * 0.1538520
                p3 = 0.86650 * p3 + white * 0.3104856
                p4 = 0.55000 * p4 + white * 0.5329522
                p5 = -0.7616 * p5 - white * 0.0168980
                val pink = (p0 + p1 + p2 + p3 + p4 + p5 + p6 + white * 0.5362) * 0.11
                p6 = white * 0.115926
                pink
            }
            NoiseType.BROWN -> {
                brownVal = (0.985 * brownVal) + (0.015 * white)
                brownVal * 3.5
            }
            NoiseType.OFF -> 0.0
        }

        val rc = 1.0 / (2.0 * PI * cutoffHz)
        val alpha = (1.0 / sampleRate) / (rc + (1.0 / sampleRate))
        lpFilteredNoise += alpha * (rawNoise - lpFilteredNoise)
        return lpFilteredNoise
    }

    private fun computeAlarmChime(dt: Double): Pair<Double, Double> {
        alarmTimerSamples++
        val twoPi = 2.0 * PI
        val cycleSamples = (sampleRate * 2.5).toLong()
        val cyclePos = (alarmTimerSamples % cycleSamples).toDouble() / sampleRate

        var mixedChime = 0.0
        for (idx in chimeFrequencies.indices) {
            val noteDelay = idx * 0.35
            val noteTime = cyclePos - noteDelay
            if (noteTime > 0.0) {
                val decay = exp(-noteTime * 2.2)
                chimePhases[idx] = (chimePhases[idx] + twoPi * chimeFrequencies[idx] * dt) % twoPi
                mixedChime += sin(chimePhases[idx]) * decay * 0.35
            }
        }

        val chimeL = mixedChime * 0.9
        val chimeR = mixedChime * 0.85
        return Pair(chimeL, chimeR)
    }

    private fun softClip(x: Double): Double {
        return when {
            x > 1.0 -> (2.0 / 3.0) + (x - 1.0) / (1.0 + (x - 1.0).pow(2))
            x < -1.0 -> -((2.0 / 3.0) + (-x - 1.0) / (1.0 + (-x - 1.0).pow(2)))
            else -> x - (x.pow(3) / 3.0)
        }
    }
}
