package com.example.adaptivesleep.audio

import android.content.Context
import android.media.AudioAttributes
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.util.Log
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

/**
 * On-device, zero-permission soft whisper cue controller built on Android's native TextToSpeech.
 * Delivers slowed (0.78x), warm low-pitch (0.85x), low-gain spoken anchor words for:
 * - Targeted Memory Reactivation (TMR) pre-sleep study drills and deep NREM consolidation cues
 * - MIT "Dormio" N1 hypnagogic creative nap incubation prompts
 *
 * Gracefully degrades to a silent no-op if a device has no TTS voice installed.
 */
class WhisperCueController(context: Context) {

    private val tag = "WhisperCueController"
    private val appContext = context.applicationContext
    private var textToSpeech: TextToSpeech? = null
    private val isReady = AtomicBoolean(false)
    private val isReleased = AtomicBoolean(false)

    init {
        try {
            textToSpeech = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS && !isReleased.get()) {
                    try {
                        val tts = textToSpeech
                        tts?.language = Locale.getDefault()
                        tts?.setSpeechRate(0.78f)
                        tts?.setPitch(0.85f)
                        tts?.setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_MEDIA)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                                .build()
                        )
                        isReady.set(true)
                        Log.d(tag, "On-device soft whisper TTS initialized")
                    } catch (e: Exception) {
                        Log.w(tag, "TTS configuration failed: ${e.message}")
                        isReady.set(false)
                    }
                } else {
                    Log.w(tag, "On-device TTS unavailable (status=$status); motifs will play alone")
                    isReady.set(false)
                }
            }
        } catch (e: Exception) {
            Log.w(tag, "Unable to create TextToSpeech engine: ${e.message}")
            isReady.set(false)
        }
    }

    /**
     * Speaks a brief anchor cue word or prompt gently at the requested volume [0.05..0.65].
     * Uses low gain (default 0.18f) for sub-arousal overnight NREM playback.
     */
    fun speakSoftCue(text: String, volume: Float = 0.18f) {
        val cleaned = text.trim()
        if (cleaned.isEmpty() || !isReady.get() || isReleased.get()) return

        try {
            val tts = textToSpeech ?: return
            val clampedVol = volume.coerceIn(0.05f, 0.70f)
            val params = Bundle().apply {
                putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, clampedVol)
            }
            tts.setSpeechRate(0.78f)
            tts.setPitch(0.85f)
            tts.speak(
                cleaned,
                TextToSpeech.QUEUE_FLUSH,
                params,
                "tmr_whisper_${System.currentTimeMillis()}"
            )
        } catch (e: Exception) {
            Log.w(tag, "Soft whisper playback skipped: ${e.message}")
        }
    }

    fun stop() {
        try {
            textToSpeech?.stop()
        } catch (_: Exception) {
            // Safe ignore
        }
    }

    fun release() {
        if (isReleased.compareAndSet(false, true)) {
            isReady.set(false)
            try {
                textToSpeech?.stop()
                textToSpeech?.shutdown()
            } catch (_: Exception) {
                // Safe ignore
            } finally {
                textToSpeech = null
            }
        }
    }
}
