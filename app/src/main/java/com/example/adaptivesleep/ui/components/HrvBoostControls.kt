package com.example.adaptivesleep.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Speaker
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.adaptivesleep.data.model.BedtimeConfounder
import com.example.adaptivesleep.data.model.HrvBoostPhase
import com.example.adaptivesleep.data.model.HrvBoostProtocol
import com.example.adaptivesleep.data.model.SleepTherapyMode
import com.example.adaptivesleep.data.model.TransducerType

/**
 * Two-segment OLED switcher selecting between Standard Adaptive Sleep and HRV Boost Mode.
 */
@Composable
fun SleepModeSelector(
    selectedMode: SleepTherapyMode,
    onSelectMode: (SleepTherapyMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF0F172A))
            .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(18.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        SleepTherapyMode.entries.forEach { mode ->
            val isSelected = selectedMode == mode
            val accent = if (mode == SleepTherapyMode.HRV_BOOST) {
                Color(0xFF10B981)
            } else {
                Color(0xFF2563EB)
            }
            val bgColor by animateColorAsState(
                targetValue = if (isSelected) accent.copy(alpha = 0.22f) else Color.Transparent,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "ModeBg"
            )
            val borderColor by animateColorAsState(
                targetValue = if (isSelected) accent.copy(alpha = 0.65f) else Color.Transparent,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "ModeBorder"
            )
            val contentColor by animateColorAsState(
                targetValue = if (isSelected) {
                    if (mode == SleepTherapyMode.HRV_BOOST) Color(0xFF34D399) else Color(0xFF93C5FD)
                } else {
                    Color(0xFF94A3B8)
                },
                label = "ModeText"
            )

            val tag = if (mode == SleepTherapyMode.HRV_BOOST) {
                "mode_selector_hrv_boost"
            } else {
                "mode_selector_adaptive"
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(bgColor)
                    .border(1.dp, borderColor, RoundedCornerShape(14.dp))
                    .clickable { onSelectMode(mode) }
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag(tag),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = if (mode == SleepTherapyMode.HRV_BOOST) Icons.Default.Spa else Icons.Default.Bedtime,
                    contentDescription = mode.displayName,
                    tint = contentColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = mode.displayName,
                    style = MaterialTheme.typography.labelLarge.copy(
                        color = contentColor,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    )
                )
            }
        }
    }
}

/**
 * Horizontal row of selectable science protocols shown when HRV Boost mode is active.
 */
@Composable
fun HrvProtocolSelectorRow(
    visible: Boolean,
    selectedProtocol: HrvBoostProtocol,
    activeExperimentSummary: String?,
    onSelectProtocol: (HrvBoostProtocol) -> Unit,
    onOpenSleepLab: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically()
    ) {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Active N-of-1 Experiment Banner (1-tap jump to Sleep Lab)
            if (!activeExperimentSummary.isNullOrBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF0E2232))
                        .border(1.dp, Color(0xFF38BDF8).copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                        .clickable { onOpenSleepLab() }
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                        .testTag("nightstand_experiment_banner"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Science,
                            contentDescription = "Active Sleep Lab Experiment",
                            tint = Color(0xFF38BDF8),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = activeExperimentSummary,
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = Color(0xFFE0F2FE),
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }
                    Text(
                        text = "Lab →",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = Color(0xFF38BDF8),
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }

            // Selectable Protocol Pills
            val selectableProtocols = listOf(
                HrvBoostProtocol.SWA_PINK_PULSES,
                HrvBoostProtocol.CARDIAC_DECEL_SWA,
                HrvBoostProtocol.THETA_DELTA_CLASSIC,
                HrvBoostProtocol.BASELINE_CONTROL
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                selectableProtocols.forEach { protocol ->
                    val isSelected = selectedProtocol == protocol
                    val pillAccent = when (protocol) {
                        HrvBoostProtocol.SWA_PINK_PULSES -> Color(0xFF38BDF8)
                        HrvBoostProtocol.CARDIAC_DECEL_SWA -> Color(0xFFF59E0B)
                        HrvBoostProtocol.THETA_DELTA_CLASSIC -> Color(0xFF34D399)
                        HrvBoostProtocol.BASELINE_CONTROL -> Color(0xFF94A3B8)
                    }

                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectProtocol(protocol) },
                        leadingIcon = {
                            val icon = when (protocol) {
                                HrvBoostProtocol.SWA_PINK_PULSES -> Icons.Default.GraphicEq
                                HrvBoostProtocol.CARDIAC_DECEL_SWA -> Icons.Default.Favorite
                                HrvBoostProtocol.THETA_DELTA_CLASSIC -> Icons.Default.Air
                                HrvBoostProtocol.BASELINE_CONTROL -> Icons.Default.Science
                            }
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                        },
                        label = {
                            Text(
                                text = protocol.shortLabel,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = pillAccent.copy(alpha = 0.24f),
                            selectedLabelColor = pillAccent,
                            selectedLeadingIconColor = pillAccent,
                            containerColor = Color(0xFF111520),
                            labelColor = Color(0xFF94A3B8),
                            iconColor = Color(0xFF64748B)
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = Color(0xFF1E293B),
                            selectedBorderColor = pillAccent.copy(alpha = 0.65f)
                        ),
                        modifier = Modifier.testTag("protocol_chip_${protocol.name.lowercase()}")
                    )
                }
            }
        }
    }
}

/**
 * Optional, zero-friction collapsible bedtime confounder tag row.
 * Never blocks pressing Play; expands inline only when tapped.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OptionalBedtimeConfoundersBar(
    selectedTags: Set<BedtimeConfounder>,
    onToggleTag: (BedtimeConfounder) -> Unit,
    onClearTags: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF111520))
            .border(
                1.dp,
                if (selectedTags.isNotEmpty()) Color(0xFFF43F5E).copy(alpha = 0.35f) else Color(0xFF1E293B),
                RoundedCornerShape(14.dp)
            )
            .testTag("bedtime_confounders_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable { expanded = !expanded }
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.Tune,
                    contentDescription = "Optional Bedtime Factors",
                    tint = if (selectedTags.isNotEmpty()) Color(0xFFFB7185) else Color(0xFF64748B),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                val summaryText = if (selectedTags.isEmpty()) {
                    "Bedtime factors (optional) • None tagged"
                } else {
                    "Tagged: ${selectedTags.joinToString(", ") { it.shortLabel }}"
                }
                Text(
                    text = summaryText,
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = if (selectedTags.isNotEmpty()) Color(0xFFFDA4AF) else Color(0xFF94A3B8),
                        fontWeight = if (selectedTags.isNotEmpty()) FontWeight.SemiBold else FontWeight.Normal
                    )
                )
            }
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = if (expanded) "Collapse bedtime factors" else "Expand bedtime factors",
                tint = Color(0xFF64748B),
                modifier = Modifier.size(20.dp)
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, bottom = 12.dp)
            ) {
                Text(
                    text = "Tagging confounders lets Trends & Sleep Lab isolate your true audio HRV lift on clean nights.",
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = Color(0xFF64748B),
                        fontSize = 11.sp,
                        lineHeight = 16.sp
                    )
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    BedtimeConfounder.entries.forEach { tag ->
                        val isSelected = tag in selectedTags
                        FilterChip(
                            selected = isSelected,
                            onClick = { onToggleTag(tag) },
                            label = { Text(tag.label, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFFF43F5E).copy(alpha = 0.22f),
                                selectedLabelColor = Color(0xFFFDA4AF),
                                containerColor = Color(0xFF0B0F19),
                                labelColor = Color(0xFF94A3B8)
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = Color(0xFF1E293B),
                                selectedBorderColor = Color(0xFFF43F5E).copy(alpha = 0.55f)
                            ),
                            modifier = Modifier.testTag("confounder_chip_${tag.name.lowercase()}")
                        )
                    }
                }
                if (selectedTags.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = onClearTags) {
                            Text(
                                text = "Clear Tags",
                                style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFF94A3B8))
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Live science-backed HRV Boost status card displaying the active protocol, transducer adaptation,
 * calibrated resonance breathing cue, cardiac deceleration readout, and live 50 ms SWA pulse block status.
 */
@Composable
fun HrvProtocolBanner(
    visible: Boolean,
    protocol: HrvBoostProtocol,
    phase: HrvBoostPhase?,
    transducerType: TransducerType,
    personalResonanceBpm: Float,
    isPlaying: Boolean,
    windDownRemainingSeconds: Long,
    breathPacerDepth: Float,
    breathEnvelope: Float,
    isBreathInhaling: Boolean,
    swaPulseEnabled: Boolean,
    isSwaPulseWindowActive: Boolean,
    cardiacDecelDepth: Float,
    cardiacTargetBpm: Float,
    onRestartWindDown: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically()
    ) {
        val activePhase = phase ?: HrvBoostPhase.RESONANCE_WIND_DOWN
        val emerald = Color(0xFF34D399)
        val cyan = Color(0xFF38BDF8)
        val amber = Color(0xFFF59E0B)

        val bannerAccent = when {
            activePhase == HrvBoostPhase.SWA_PULSE_ENHANCEMENT -> cyan
            cardiacDecelDepth > 0.1f -> amber
            else -> emerald
        }

        val cycleSeconds = 60.0f / personalResonanceBpm.coerceIn(4.5f, 6.5f)
        val inhaleSec = cycleSeconds * 0.45f
        val exhaleSec = cycleSeconds * 0.55f
        val bpmStr = String.format("%.1f", personalResonanceBpm)

        Card(
            modifier = modifier
                .fillMaxWidth()
                .testTag("hrv_protocol_banner"),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0C1A1B)),
            border = BorderStroke(1.dp, bannerAccent.copy(alpha = 0.42f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                bannerAccent.copy(alpha = 0.16f),
                                Color(0xFF0F172A).copy(alpha = 0.40f)
                            )
                        )
                    )
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(bannerAccent.copy(alpha = 0.18f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = when {
                                    swaPulseEnabled -> Icons.Default.GraphicEq
                                    cardiacDecelDepth > 0.1f -> Icons.Default.Favorite
                                    else -> Icons.Default.Air
                                },
                                contentDescription = protocol.displayName,
                                tint = bannerAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = protocol.displayName.uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = bannerAccent,
                                        letterSpacing = 1.0.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                // Transducer DSP adaptation pill
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color(0xFF1E293B))
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (transducerType == TransducerType.HEADPHONES) {
                                            Icons.Default.Headphones
                                        } else {
                                            Icons.Default.Speaker
                                        },
                                        contentDescription = transducerType.displayName,
                                        tint = Color(0xFF94A3B8),
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = if (transducerType == TransducerType.HEADPHONES) "Earbuds" else "Speaker",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = Color(0xFFCBD5E1),
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    )
                                }
                            }
                            Text(
                                text = if (protocol == HrvBoostProtocol.BASELINE_CONTROL) {
                                    "Quiet Baseline Control • Static Pink Floor"
                                } else {
                                    activePhase.displayName
                                },
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = Color(0xFFF8FAFC),
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }

                    if (protocol != HrvBoostProtocol.BASELINE_CONTROL && windDownRemainingSeconds < 900L) {
                        TextButton(
                            onClick = onRestartWindDown,
                            modifier = Modifier.testTag("restart_hrv_winddown_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Restart 15-minute wind-down",
                                tint = emerald,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "15m Reset",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = emerald,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = if (protocol == HrvBoostProtocol.BASELINE_CONTROL) {
                        protocol.summary
                    } else {
                        activePhase.description
                    },
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = Color(0xFFCBD5E1),
                        lineHeight = 18.sp
                    )
                )

                // Live Cardiac Deceleration Pulse indicator when active
                if (protocol == HrvBoostProtocol.CARDIAC_DECEL_SWA && cardiacDecelDepth > 0.05f) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(amber.copy(alpha = 0.14f))
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Cardiac Deceleration Pulse",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = amber,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = String.format("Guiding → %.0f BPM", cardiacTargetBpm),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = Color(0xFFFDE68A),
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }
                }

                // Live 50 ms SWA Pink Pulse ON/OFF Block indicator during Phase 3
                if (swaPulseEnabled) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (isSwaPulseWindowActive) cyan.copy(alpha = 0.18f) else Color(0xFF131B2E)
                            )
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (!isPlaying) {
                                "50 ms SWA Pink Pulses • Ready"
                            } else if (isSwaPulseWindowActive) {
                                "50 ms SWA Pulse Train • ACTIVE (6s ON)"
                            } else {
                                "SWA Rest Interval • Listening (12s OFF)"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (isSwaPulseWindowActive) cyan else Color(0xFF94A3B8),
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = "0.85 Hz",
                            style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFF64748B))
                        )
                    }
                }

                // Live Calibrated Breath Swell Indicator during 15-minute wind-down
                if (protocol != HrvBoostProtocol.BASELINE_CONTROL && windDownRemainingSeconds > 0L) {
                    Spacer(modifier = Modifier.height(12.dp))
                    val minsLeft = windDownRemainingSeconds / 60
                    val secsLeft = windDownRemainingSeconds % 60
                    val countdownText = String.format("%02d:%02d wind-down", minsLeft, secsLeft)

                    val breathCueLabel = when {
                        !isPlaying -> "Ready • Calibrated $bpmStr bpm Swell"
                        breathPacerDepth < 0.95f -> "Fading smoothly into overnight stage..."
                        isBreathInhaling -> String.format("Audio Swell Rising • Inhale (%.1fs)", inhaleSec)
                        else -> String.format("Audio Swell Easing • Exhale (%.1fs)", exhaleSec)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = breathCueLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = emerald,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                        Text(
                            text = countdownText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = Color(0xFF94A3B8)
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    val barProgress = if (isPlaying) breathEnvelope.coerceIn(0.05f, 1f) else 0.45f
                    LinearProgressIndicator(
                        progress = { barProgress },
                        color = emerald,
                        trackColor = Color(0xFF1E293B),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = if (transducerType == TransducerType.HEADPHONES) {
                        protocol.headphoneNote
                    } else {
                        protocol.speakerNote
                    },
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = Color(0xFF64748B),
                        fontSize = 10.sp,
                        lineHeight = 14.sp
                    )
                )
            }
        }
    }
}
