package com.example.adaptivesleep.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.adaptivesleep.data.model.AcousticMode
import com.example.adaptivesleep.data.model.BrainwaveBand
import com.example.adaptivesleep.data.model.RemShieldState
import com.example.adaptivesleep.data.model.SleepTherapyMode
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/**
 * Real-time canvas visualizer rendering acoustic wave envelopes, carrier oscillations,
 * calibrated respiratory swell halo, rhythmic 50 ms SWA slow-wave pulse ripples,
 * subtle warm cardiac deceleration aura, ethereal violet REM-Shield silence state,
 * and cyan-teal TMR harmonic motif shimmer pulses.
 */
@Composable
fun WaveformVisualizer(
    carrierHz: Float,
    beatHz: Float,
    targetBand: BrainwaveBand,
    mode: AcousticMode,
    isPlaying: Boolean,
    isDimmed: Boolean,
    therapyMode: SleepTherapyMode = SleepTherapyMode.ADAPTIVE,
    breathEnvelope: Float = 0.0f,
    breathPacerDepth: Float = 0.0f,
    isSwaPulseWindowActive: Boolean = false,
    swaPulseEnvelope: Float = 0.0f,
    cardiacPulseEnvelope: Float = 0.0f,
    remShieldState: RemShieldState = RemShieldState.ONSET_MASKING,
    tmrMotifEnvelope: Float = 0.0f,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "WaveformAnimation")

    val animPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "WavePhase"
    )

    val pulseDuration = (1000f / beatHz.coerceIn(0.5f, 15f)).toInt().coerceIn(300, 2500)
    val pulseAlpha by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.75f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = pulseDuration, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "PulseAlpha"
    )

    val isHrvBoost = therapyMode == SleepTherapyMode.HRV_BOOST
    val isRemShieldSilence = remShieldState == RemShieldState.REM_SILENCE_ACTIVE

    val primaryColor = when {
        isRemShieldSilence -> Color(0xFFA78BFA) // Ethereal Violet REM Protection
        isHrvBoost && isSwaPulseWindowActive -> Color(0xFF38BDF8) // Slow-Wave Cyan
        isHrvBoost -> Color(0xFF34D399) // Parasympathetic Emerald
        else -> when (targetBand) {
            BrainwaveBand.DELTA -> Color(0xFF818CF8)
            BrainwaveBand.THETA -> Color(0xFF38BDF8)
            BrainwaveBand.ALPHA -> Color(0xFFFBBF24)
            BrainwaveBand.BETA -> Color(0xFF34D399)
        }
    }

    val secondaryColor = when {
        isRemShieldSilence -> Color(0xFF818CF8) // Deep Indigo REM Shield
        isHrvBoost && isSwaPulseWindowActive -> Color(0xFF818CF8) // Deep SWA Indigo
        isHrvBoost -> Color(0xFF2DD4BF) // Vagal Teal
        else -> when (targetBand) {
            BrainwaveBand.DELTA -> Color(0xFFC084FC)
            BrainwaveBand.THETA -> Color(0xFF2DD4BF)
            BrainwaveBand.ALPHA -> Color(0xFFF97316)
            BrainwaveBand.BETA -> Color(0xFF60A5FA)
        }
    }

    val glowAlphaMultiplier = if (isDimmed) 0.3f else 1.0f

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(170.dp)
            .testTag("waveform_visualizer")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height
            val centerY = height / 2f
            val center = Offset(width / 2f, centerY)

            if (!isPlaying) {
                val restingPath = Path()
                restingPath.moveTo(0f, centerY)
                for (x in 0..width.toInt() step 8) {
                    val y = centerY + sin((x / width * 4 * PI + animPhase).toDouble()).toFloat() * 3f
                    restingPath.lineTo(x.toFloat(), y)
                }
                drawPath(
                    path = restingPath,
                    color = primaryColor.copy(alpha = 0.28f * glowAlphaMultiplier),
                    style = Stroke(width = 2.dp.toPx())
                )
                return@Canvas
            }

            // REM-Shield 0% Acoustic Silence Mode: Serene dimmed violet flatline & protective halo
            if (isRemShieldSilence) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFA78BFA).copy(alpha = (0.14f + 0.08f * pulseAlpha) * glowAlphaMultiplier),
                            Color.Transparent
                        ),
                        center = center,
                        radius = (width * 0.38f).coerceAtLeast(16f)
                    )
                )
                val shieldPath = Path()
                shieldPath.moveTo(0f, centerY)
                for (x in 0..width.toInt() step 6) {
                    val gentleDrift = sin((x / width * 2 * PI + animPhase * 0.4f).toDouble()).toFloat() * 2.5f
                    shieldPath.lineTo(x.toFloat(), centerY + gentleDrift)
                }
                drawPath(
                    path = shieldPath,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFF818CF8).copy(alpha = 0.15f * glowAlphaMultiplier),
                            Color(0xFFA78BFA).copy(alpha = 0.65f * glowAlphaMultiplier),
                            Color(0xFF818CF8).copy(alpha = 0.15f * glowAlphaMultiplier)
                        )
                    ),
                    style = Stroke(width = 2.2.dp.toPx())
                )
                return@Canvas
            }

            // Breath Swell Halo when HRV Boost wind-down is active
            val activeBreathBlend = breathPacerDepth.coerceIn(0f, 1f)
            val breathScale = 1.0f + ((breathEnvelope - 0.5f) * 0.45f * activeBreathBlend)

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryColor.copy(
                            alpha = ((0.22f * pulseAlpha) + (0.14f * breathEnvelope * activeBreathBlend)) * glowAlphaMultiplier
                        ),
                        Color.Transparent
                    ),
                    center = center,
                    radius = (width * 0.42f * breathScale).coerceAtLeast(16f)
                )
            )

            // Subtle breathing resonance ring outline during calibrated wind-down
            if (isHrvBoost && activeBreathBlend > 0.05f) {
                val ringRadius = (height * 0.22f) + (height * 0.22f * breathEnvelope)
                drawCircle(
                    color = primaryColor.copy(alpha = (0.30f * activeBreathBlend) * glowAlphaMultiplier),
                    radius = ringRadius,
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }

            // Soft cyan-indigo ripple during 50 ms SWA Pink Noise Pulse trains
            if (isSwaPulseWindowActive || swaPulseEnvelope > 0.02f) {
                val swaRadius = (height * 0.26f) + (height * 0.20f * swaPulseEnvelope)
                drawCircle(
                    color = Color(0xFF38BDF8).copy(alpha = (0.18f + 0.36f * swaPulseEnvelope) * glowAlphaMultiplier),
                    radius = swaRadius,
                    center = center,
                    style = Stroke(width = 2.dp.toPx())
                )
            }

            // Bioluminescent cyan-teal shimmer ring when a TMR harmonic memory cue fires in NREM
            if (tmrMotifEnvelope > 0.02f) {
                val tmrRadius = (height * 0.20f) + (height * 0.28f * tmrMotifEnvelope)
                drawCircle(
                    color = Color(0xFF22D3EE).copy(alpha = (0.45f * tmrMotifEnvelope) * glowAlphaMultiplier),
                    radius = tmrRadius,
                    center = center,
                    style = Stroke(width = 2.5.dp.toPx())
                )
            }

            // Soft warm coral-amber pulse aura during Cardiac Deceleration onset
            if (cardiacPulseEnvelope > 0.04f) {
                val cardiacRadius = (height * 0.16f) + (height * 0.14f * cardiacPulseEnvelope)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFF59E0B).copy(alpha = 0.24f * cardiacPulseEnvelope * glowAlphaMultiplier),
                            Color.Transparent
                        ),
                        center = center,
                        radius = cardiacRadius.coerceAtLeast(12f)
                    )
                )
            }

            val wavePath1 = Path()
            val wavePath2 = Path()

            val steps = width.toInt()
            val carrierCycles = 5.0f
            val beatCycles = (beatHz * 0.6f).coerceIn(0.8f, 3.5f)
            val ampSwell = 1.0f + ((breathEnvelope - 0.5f) * 0.35f * activeBreathBlend) + (swaPulseEnvelope * 0.18f)

            for (x in 0..steps step 4) {
                val progress = x / width
                val carrierWave = sin((progress * carrierCycles * 2 * PI + animPhase * 2).toDouble()).toFloat()

                val (envelope1, envelope2) = when (mode) {
                    AcousticMode.BINAURAL -> {
                        val envL = sin((progress * beatCycles * 2 * PI + animPhase).toDouble()).toFloat() * 0.5f + 0.5f
                        val envR = sin((progress * beatCycles * 2 * PI + animPhase + PI * 0.5).toDouble()).toFloat() * 0.5f + 0.5f
                        Pair(envL, envR)
                    }
                    AcousticMode.ISOCHRONIC -> {
                        val mod = (0.5f + 0.5f * cos((progress * beatCycles * 2 * PI + animPhase).toDouble()).toFloat()).pow(1.8f)
                        Pair(mod, mod)
                    }
                    AcousticMode.MONAURAL -> {
                        val monEnv = cos((progress * beatCycles * PI + animPhase).toDouble()).toFloat()
                        Pair(monEnv, monEnv)
                    }
                }

                val amp = (height * 0.33f) * ampSwell * (if (isDimmed) 0.6f else 1.0f)
                val y1 = centerY + (carrierWave * envelope1 * amp)
                val y2 = centerY - (carrierWave * envelope2 * amp * 0.85f)

                if (x == 0) {
                    wavePath1.moveTo(x.toFloat(), y1)
                    wavePath2.moveTo(x.toFloat(), y2)
                } else {
                    wavePath1.lineTo(x.toFloat(), y1)
                    wavePath2.lineTo(x.toFloat(), y2)
                }
            }

            drawPath(
                path = wavePath1,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = 0.3f * glowAlphaMultiplier),
                        primaryColor.copy(alpha = 0.95f * glowAlphaMultiplier),
                        secondaryColor.copy(alpha = 0.95f * glowAlphaMultiplier),
                        secondaryColor.copy(alpha = 0.3f * glowAlphaMultiplier)
                    )
                ),
                style = Stroke(width = 3.dp.toPx())
            )

            if (mode == AcousticMode.BINAURAL) {
                drawPath(
                    path = wavePath2,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            secondaryColor.copy(alpha = 0.2f * glowAlphaMultiplier),
                            secondaryColor.copy(alpha = 0.75f * glowAlphaMultiplier),
                            primaryColor.copy(alpha = 0.75f * glowAlphaMultiplier),
                            secondaryColor.copy(alpha = 0.2f * glowAlphaMultiplier)
                        )
                    ),
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }
    }
}
