package com.example.adaptivesleep.data.local

import android.content.Context
import com.example.adaptivesleep.data.model.HrvBoostProtocol

/**
 * Lightweight local preference store for calibrated personal resonance frequency,
 * optional haptic breath pacing, REM-Shield acoustic protection, TMR whisper mode,
 * and preferred default HRV Boost protocol.
 */
class LabPreferencesStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(
        "adaptive_sleep_lab_prefs",
        Context.MODE_PRIVATE
    )

    companion object {
        private const val KEY_RESONANCE_BPM = "personal_resonance_bpm"
        private const val KEY_HAPTIC_BREATH_PACER = "haptic_breath_pacer_enabled"
        private const val KEY_DEFAULT_PROTOCOL = "default_hrv_protocol"
        private const val KEY_REM_SHIELD_ENABLED = "rem_shield_enabled"
        private const val KEY_TMR_WHISPER_ENABLED = "tmr_whisper_enabled"
        private const val KEY_TMR_DECK_ARMED = "tmr_deck_armed"
    }

    fun getPersonalResonanceBpm(): Float =
        prefs.getFloat(KEY_RESONANCE_BPM, 6.0f).coerceIn(4.5f, 6.5f)

    fun setPersonalResonanceBpm(bpm: Float) {
        prefs.edit().putFloat(KEY_RESONANCE_BPM, bpm.coerceIn(4.5f, 6.5f)).apply()
    }

    fun isHapticBreathPacerEnabled(): Boolean =
        prefs.getBoolean(KEY_HAPTIC_BREATH_PACER, true)

    fun setHapticBreathPacerEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_HAPTIC_BREATH_PACER, enabled).apply()
    }

    fun getDefaultHrvProtocol(): HrvBoostProtocol {
        val raw = prefs.getString(KEY_DEFAULT_PROTOCOL, HrvBoostProtocol.SWA_PINK_PULSES.name)
        return HrvBoostProtocol.fromStoredKey(raw) ?: HrvBoostProtocol.SWA_PINK_PULSES
    }

    fun setDefaultHrvProtocol(protocol: HrvBoostProtocol) {
        prefs.edit().putString(KEY_DEFAULT_PROTOCOL, protocol.name).apply()
    }

    fun isRemShieldEnabled(): Boolean =
        prefs.getBoolean(KEY_REM_SHIELD_ENABLED, true)

    fun setRemShieldEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_REM_SHIELD_ENABLED, enabled).apply()
    }

    fun isTmrWhisperEnabled(): Boolean =
        prefs.getBoolean(KEY_TMR_WHISPER_ENABLED, true)

    fun setTmrWhisperEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_TMR_WHISPER_ENABLED, enabled).apply()
    }

    fun isTmrDeckArmed(): Boolean =
        prefs.getBoolean(KEY_TMR_DECK_ARMED, false)

    fun setTmrDeckArmed(armed: Boolean) {
        prefs.edit().putBoolean(KEY_TMR_DECK_ARMED, armed).apply()
    }
}
