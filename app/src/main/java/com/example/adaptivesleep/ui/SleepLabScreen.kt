package com.example.adaptivesleep.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Speaker
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.adaptivesleep.data.model.HrvBoostProtocol
import com.example.adaptivesleep.data.model.PhysiologicalState
import com.example.adaptivesleep.data.model.TmrAcousticMotif
import com.example.adaptivesleep.data.model.TransducerType
import com.example.adaptivesleep.ui.components.DormioIncubatorCard
import com.example.adaptivesleep.ui.components.MorningCognitiveCheckCard
import com.example.adaptivesleep.ui.components.TmrStudyStudioCard

private val CALIBRATION_BPM_OPTIONS = listOf(4.5f, 5.0f, 5.5f, 6.0f, 6.5f)

@Composable
fun SleepLabScreen(
    selectedSection: SleepLabSection,
    onSelectSection: (SleepLabSection) -> Unit,
    labState: SleepLabUiState,
    cognitiveState: CognitiveLabUiState,
    vitals: PhysiologicalState,
    isSleepSessionPlaying: Boolean,
    activeTransducer: TransducerType,
    onSelectCalibrationBpm: (Float) -> Unit,
    onToggleCalibrationPreview: () -> Unit,
    onSaveResonanceBpm: (Float) -> Unit,
    onToggleHapticPacer: (Boolean) -> Unit,
    onStartExperiment: (LabExperimentPreset) -> Unit,
    onCompleteExperiment: () -> Unit,
    onStopExperiment: () -> Unit,
    onDeleteExperiment: (Long) -> Unit,
    onSelectProtocolAndGoNightstand: (HrvBoostProtocol) -> Unit,
    // Cognitive Lab Callbacks
    onAddTmrCard: (String, String, String, TmrAcousticMotif) -> Unit,
    onDeleteTmrCard: (Long) -> Unit,
    onPreviewTmrMotif: (TmrAcousticMotif, String) -> Unit,
    onToggleTmrWhisper: (Boolean) -> Unit,
    onArmTmrDeck: () -> Unit,
    onDisarmTmrDeck: () -> Unit,
    onStartPreSleepDrill: () -> Unit,
    onRevealDrillAnswer: () -> Unit,
    onNextDrillCard: () -> Unit,
    onCloseDrill: () -> Unit,
    onDormioPromptChanged: (String) -> Unit,
    onDormioUpdateConfig: (Int?, Int?, Int?) -> Unit,
    onStartDormioNap: () -> Unit,
    onTriggerDormioN1Early: () -> Unit,
    onTriggerDormioWakeCaptureNow: () -> Unit,
    onStopDormioNap: () -> Unit,
    onSaveDormioInsight: (String, Boolean) -> Unit,
    onDeleteDormioInsight: (Long) -> Unit,
    onSelectFluidNBackLevel: (Int) -> Unit,
    onStartMorningCheck: (Boolean) -> Unit,
    onRevealMorningRecallAnswer: () -> Unit,
    onGradeMorningRecallCard: (Boolean) -> Unit,
    onTapFluidMatch: () -> Unit,
    onDismissMorningCheck: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("sleep_lab_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 0. Top Mode Switcher: HRV Lab | Cognitive Lab
        item {
            SleepLabSectionSwitcher(
                selectedSection = selectedSection,
                onSelectSection = onSelectSection
            )
        }

        if (selectedSection == SleepLabSection.COGNITIVE_LAB) {
            // Module A: Targeted Memory Reactivation (TMR) Study Studio
            item {
                TmrStudyStudioCard(
                    cognitiveState = cognitiveState,
                    onAddCard = onAddTmrCard,
                    onDeleteCard = onDeleteTmrCard,
                    onPreviewMotif = onPreviewTmrMotif,
                    onToggleWhisper = onToggleTmrWhisper,
                    onArmDeck = onArmTmrDeck,
                    onDisarmDeck = onDisarmTmrDeck,
                    onStartPreSleepDrill = onStartPreSleepDrill,
                    onRevealDrillAnswer = onRevealDrillAnswer,
                    onNextDrillCard = onNextDrillCard,
                    onCloseDrill = onCloseDrill
                )
            }

            // Module B: MIT "Dormio" N1 Hypnagogic Creative Nap Incubator
            item {
                DormioIncubatorCard(
                    dormioState = cognitiveState.dormioState,
                    insights = cognitiveState.hypnagogicInsights,
                    vitals = vitals,
                    isSleepSessionPlaying = isSleepSessionPlaying,
                    onPromptChanged = onDormioPromptChanged,
                    onUpdateConfig = onDormioUpdateConfig,
                    onStartNap = onStartDormioNap,
                    onTriggerN1Early = onTriggerDormioN1Early,
                    onTriggerWakeCaptureNow = onTriggerDormioWakeCaptureNow,
                    onStopNap = onStopDormioNap,
                    onSaveInsight = onSaveDormioInsight,
                    onDeleteInsight = onDeleteDormioInsight
                )
            }

            // Module C: 60-Second Morning Recall & Fluid Cognition Check
            item {
                MorningCognitiveCheckCard(
                    cognitiveState = cognitiveState,
                    onSelectNBackLevel = onSelectFluidNBackLevel,
                    onStartFullCheck = { onStartMorningCheck(true) },
                    onStartFluidOnly = { onStartMorningCheck(false) },
                    onRevealRecallAnswer = onRevealMorningRecallAnswer,
                    onGradeRecallCard = onGradeMorningRecallCard,
                    onTapFluidMatch = onTapFluidMatch,
                    onDismissCheck = onDismissMorningCheck
                )
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        } else {
            // 1. Personal Resonance Frequency Calibration Studio (4.5 - 6.5 bpm)
            item {
                ResonanceCalibrationStudioCard(
                    labState = labState,
                    vitals = vitals,
                    isSleepSessionPlaying = isSleepSessionPlaying,
                    onSelectCalibrationBpm = onSelectCalibrationBpm,
                    onTogglePreview = onToggleCalibrationPreview,
                    onSaveBpm = onSaveResonanceBpm,
                    onToggleHaptic = onToggleHapticPacer
                )
            }

            // 2. Active N-of-1 Crossover Study OR Preset Study Launcher
            item {
                SectionHeaderLabel(
                    title = "PERSONAL N-OF-1 SLEEP LAB",
                    subtitle = "Prove what truly moves your RMSSD"
                )
            }

            if (labState.activeExperimentStats != null) {
                item {
                    ActiveExperimentCard(
                        stats = labState.activeExperimentStats,
                        onGoToNightstand = {
                            onSelectProtocolAndGoNightstand(labState.activeExperimentStats.nextProtocol)
                        },
                        onCompleteExperiment = onCompleteExperiment,
                        onStopExperiment = onStopExperiment
                    )
                }
            } else {
                items(DefaultLabExperimentPresets, key = { it.id }) { preset ->
                    ExperimentPresetCard(
                        preset = preset,
                        onStartClick = { onStartExperiment(preset) }
                    )
                }
            }

            // 3. Completed / Past Experiments
            if (labState.pastExperiments.isNotEmpty()) {
                item {
                    SectionHeaderLabel(
                        title = "COMPLETED STUDIES (${labState.pastExperiments.size})",
                        subtitle = "Local crossover results"
                    )
                }
                items(labState.pastExperiments, key = { it.experiment.id }) { pastStats ->
                    PastExperimentSummaryCard(
                        stats = pastStats,
                        onDeleteClick = { onDeleteExperiment(pastStats.experiment.id) }
                    )
                }
            }

            // 4. Candid Evidence & Speaker/Headphone Acoustic Guide
            item {
                SectionHeaderLabel(
                    title = "SCIENCE & ACOUSTIC GUIDE",
                    subtitle = if (activeTransducer == TransducerType.HEADPHONES) {
                        "Currently tuned for Earbuds/Headphones"
                    } else {
                        "Currently tuned for Bedside Speaker"
                    }
                )
            }

            items(
                listOf(
                    HrvBoostProtocol.SWA_PINK_PULSES,
                    HrvBoostProtocol.CARDIAC_DECEL_SWA,
                    HrvBoostProtocol.THETA_DELTA_CLASSIC
                ),
                key = { it.name }
            ) { protocol ->
                ProtocolScienceCard(
                    protocol = protocol,
                    activeTransducer = activeTransducer,
                    onUseProtocol = { onSelectProtocolAndGoNightstand(protocol) }
                )
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun SleepLabSectionSwitcher(
    selectedSection: SleepLabSection,
    onSelectSection: (SleepLabSection) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF0F172A))
            .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(18.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        SleepLabSection.entries.forEach { section ->
            val isSelected = selectedSection == section
            val accent = if (section == SleepLabSection.COGNITIVE_LAB) {
                Color(0xFF22D3EE)
            } else {
                Color(0xFF34D399)
            }
            val bgColor by animateColorAsState(
                targetValue = if (isSelected) accent.copy(alpha = 0.22f) else Color.Transparent,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "LabSectionBg"
            )
            val borderColor by animateColorAsState(
                targetValue = if (isSelected) accent.copy(alpha = 0.65f) else Color.Transparent,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "LabSectionBorder"
            )
            val contentColor by animateColorAsState(
                targetValue = if (isSelected) accent else Color(0xFF94A3B8),
                label = "LabSectionContent"
            )

            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(bgColor)
                    .border(1.dp, borderColor, RoundedCornerShape(14.dp))
                    .clickable { onSelectSection(section) }
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("sleep_lab_section_${section.name.lowercase()}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = if (section == SleepLabSection.COGNITIVE_LAB) Icons.Default.Psychology else Icons.Default.Science,
                    contentDescription = section.label,
                    tint = contentColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = section.label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        color = contentColor,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    )
                )
            }
        }
    }
}

@Composable
private fun SectionHeaderLabel(title: String, subtitle: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall.copy(
                color = Color(0xFF94A3B8),
                letterSpacing = 1.2.sp,
                fontWeight = FontWeight.Bold
            )
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall.copy(
                color = Color(0xFF64748B),
                fontSize = 11.sp
            )
        )
    }
}

@Composable
private fun ResonanceCalibrationStudioCard(
    labState: SleepLabUiState,
    vitals: PhysiologicalState,
    isSleepSessionPlaying: Boolean,
    onSelectCalibrationBpm: (Float) -> Unit,
    onTogglePreview: () -> Unit,
    onSaveBpm: (Float) -> Unit,
    onToggleHaptic: (Boolean) -> Unit
) {
    val emerald = Color(0xFF34D399)
    val teal = Color(0xFF2DD4BF)
    val testBpm = labState.calibrationTestBpm
    val cycleSec = 60.0f / testBpm.coerceIn(4.5f, 6.5f)
    val inhaleSec = cycleSec * 0.45f
    val exhaleSec = cycleSec * 0.55f
    val hz = testBpm / 60.0f
    val isSavedRate = kotlin.math.abs(testBpm - labState.personalResonanceBpm) < 0.05f

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("resonance_calibration_card"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0E1721)),
        border = BorderStroke(1.dp, emerald.copy(alpha = 0.38f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF064E3B).copy(alpha = 0.22f),
                            Color(0xFF0B111C).copy(alpha = 0.6f)
                        )
                    )
                )
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(emerald.copy(alpha = 0.16f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Air,
                            contentDescription = "Resonance Frequency Tuner",
                            tint = emerald,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "RESONANCE FREQUENCY TUNER",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = teal,
                                letterSpacing = 1.1.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = String.format("Saved Rate: %.1f bpm (%.3f Hz)", labState.personalResonanceBpm, labState.personalResonanceBpm / 60f),
                            style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFFCBD5E1))
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Animated Organic Resonance Breathing Ring
            Box(
                modifier = Modifier
                    .size(152.dp)
                    .testTag("calibration_breath_ring"),
                contentAlignment = Alignment.Center
            ) {
                val env = if (labState.isCalibrationPreviewActive) labState.calibrationBreathEnvelope else 0.45f
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val maxRadius = size.minDimension / 2f - 6.dp.toPx()
                    val innerRadius = maxRadius * (0.48f + 0.44f * env)

                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                emerald.copy(alpha = 0.28f + 0.22f * env),
                                teal.copy(alpha = 0.08f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = maxRadius
                        ),
                        center = center,
                        radius = maxRadius
                    )

                    drawCircle(
                        color = Color(0xFF1E293B),
                        radius = maxRadius * 0.92f,
                        center = center,
                        style = Stroke(width = 2.dp.toPx())
                    )

                    drawCircle(
                        color = emerald,
                        radius = innerRadius,
                        center = center,
                        style = Stroke(width = 3.dp.toPx())
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (labState.isCalibrationPreviewActive) {
                            if (labState.calibrationIsInhaling) "INHALE" else "EXHALE"
                        } else {
                            String.format("%.1f", testBpm)
                        },
                        style = MaterialTheme.typography.titleLarge.copy(
                            color = Color(0xFFF8FAFC),
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    )
                    Text(
                        text = if (labState.isCalibrationPreviewActive) {
                            String.format("%.1fs in • %.1fs out", inhaleSec, exhaleSec)
                        } else {
                            "breaths / min"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = emerald,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                    if (labState.isCalibrationPreviewActive) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = String.format(
                                "%02d:%02d • %d BPM",
                                labState.calibrationElapsedSeconds / 60,
                                labState.calibrationElapsedSeconds % 60,
                                vitals.heartRateBpm
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = Color(0xFF94A3B8),
                                fontSize = 10.sp
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = String.format(
                    "Testing %.1f bpm (%.3f Hz) — %.1fs inhale / %.1fs exhale. Pick the rate that feels effortless and maximizes calm.",
                    testBpm,
                    hz,
                    inhaleSec,
                    exhaleSec
                ),
                style = MaterialTheme.typography.bodySmall.copy(
                    color = Color(0xFF94A3B8),
                    lineHeight = 18.sp
                )
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 5 Calibration Frequency Chips (4.5 - 6.5 bpm)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CALIBRATION_BPM_OPTIONS.forEach { bpm ->
                    val selected = kotlin.math.abs(testBpm - bpm) < 0.05f
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectCalibrationBpm(bpm) },
                        label = {
                            Text(
                                text = String.format("%.1f", bpm),
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = emerald,
                            selectedLabelColor = Color(0xFF042F2E),
                            containerColor = Color(0xFF131C2B),
                            labelColor = Color(0xFF94A3B8)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("calibration_bpm_${bpm.toString().replace(".", "_")}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Preview + Save Action Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onTogglePreview,
                    enabled = !isSleepSessionPlaying,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        1.dp,
                        if (labState.isCalibrationPreviewActive) Color(0xFFEF4444) else emerald.copy(alpha = 0.6f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("calibration_preview_button")
                ) {
                    Icon(
                        imageVector = if (labState.isCalibrationPreviewActive) Icons.Default.Stop else Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = if (labState.isCalibrationPreviewActive) Color(0xFFF87171) else emerald,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (labState.isCalibrationPreviewActive) "Stop Preview" else "Live Preview",
                        color = if (labState.isCalibrationPreviewActive) Color(0xFFF87171) else emerald,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }

                Button(
                    onClick = { onSaveBpm(testBpm) },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSavedRate) Color(0xFF1E293B) else Color(0xFF10B981),
                        contentColor = if (isSavedRate) emerald else Color(0xFF042F2E)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("save_resonance_bpm_button")
                ) {
                    if (isSavedRate) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Text(
                        text = if (isSavedRate) "Saved" else "Save Rate",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Gentle Haptic Breath Cue Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF111827))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Vibration,
                        contentDescription = "Haptic Breath Cue",
                        tint = teal,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Gentle Haptic Breath Cue",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = Color(0xFFF1F5F9),
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                        Text(
                            text = "Soft inhale/exhale tick for eyes-closed wind-down pacing",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = Color(0xFF64748B),
                                fontSize = 10.sp
                            )
                        )
                    }
                }
                Switch(
                    checked = labState.hapticBreathPacerEnabled,
                    onCheckedChange = onToggleHaptic,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color(0xFF042F2E),
                        checkedTrackColor = emerald,
                        uncheckedTrackColor = Color(0xFF1E293B)
                    ),
                    modifier = Modifier.testTag("haptic_breath_pacer_switch")
                )
            }
        }
    }
}

@Composable
private fun ActiveExperimentCard(
    stats: ExperimentStats,
    onGoToNightstand: () -> Unit,
    onCompleteExperiment: () -> Unit,
    onStopExperiment: () -> Unit
) {
    val cyan = Color(0xFF38BDF8)
    val emerald = Color(0xFF34D399)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("active_experiment_card"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF101929)),
        border = BorderStroke(1.dp, cyan.copy(alpha = 0.45f))
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Science,
                        contentDescription = "Active Experiment",
                        tint = cyan,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "ACTIVE CROSSOVER STUDY",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = cyan,
                            letterSpacing = 1.1.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(cyan.copy(alpha = 0.16f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "${stats.totalCompletedNights}/${stats.totalTargetNights} nights",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = cyan,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = stats.experiment.title,
                style = MaterialTheme.typography.titleMedium.copy(
                    color = Color(0xFFF8FAFC),
                    fontWeight = FontWeight.Bold
                )
            )

            Spacer(modifier = Modifier.height(10.dp))

            LinearProgressIndicator(
                progress = { stats.progressFraction.coerceAtLeast(0.04f) },
                color = cyan,
                trackColor = Color(0xFF1E293B),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Tonight's scheduled arm callout
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF0A2424))
                    .border(1.dp, emerald.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "TONIGHT'S AUTO-SCHEDULED ARM",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = emerald,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = "Arm ${stats.nextArm}: ${stats.nextProtocol.displayName}",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = Color(0xFFF8FAFC),
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
                Button(
                    onClick = onGoToNightstand,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = emerald,
                        contentColor = Color(0xFF042F2E)
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Bedtime, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Sleep", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Arm A vs Arm B Live RMSSD Scorecard
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ArmScoreTile(
                    armLabel = "ARM A (${stats.armACount}/${stats.experiment.targetNightsPerArm})",
                    protocolName = stats.armAProtocol.shortLabel,
                    allAvgMs = stats.armAAvgRmssd,
                    cleanAvgMs = stats.armACleanAvgRmssd,
                    accent = emerald,
                    modifier = Modifier.weight(1f)
                )
                ArmScoreTile(
                    armLabel = "ARM B (${stats.armBCount}/${stats.experiment.targetNightsPerArm})",
                    protocolName = stats.armBProtocol.shortLabel,
                    allAvgMs = stats.armBAvgRmssd,
                    cleanAvgMs = stats.armBCleanAvgRmssd,
                    accent = Color(0xFF818CF8),
                    modifier = Modifier.weight(1f)
                )
            }

            // Personal Lift Verdict if both arms have at least 1 night
            val primaryDelta = stats.cleanNightsDeltaMs ?: stats.allNightsDeltaMs
            if (primaryDelta != null) {
                Spacer(modifier = Modifier.height(10.dp))
                val isPositive = primaryDelta >= 0.0
                val deltaColor = if (isPositive) emerald else Color(0xFFFBBF24)
                val deltaBasis = if (stats.cleanNightsDeltaMs != null) "Clean Nights Lift" else "All Nights Lift"
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(deltaColor.copy(alpha = 0.14f))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$deltaBasis (Arm A vs B)",
                        style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFFCBD5E1))
                    )
                    Text(
                        text = String.format("%+.1f ms RMSSD", primaryDelta),
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = deltaColor,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onCompleteExperiment,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFF334155)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("complete_experiment_button")
                ) {
                    Text("Finish Study", color = Color(0xFFCBD5E1), fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = onStopExperiment,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFF334155)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("pause_experiment_button")
                ) {
                    Text("End Early", color = Color(0xFF94A3B8), fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun ArmScoreTile(
    armLabel: String,
    protocolName: String,
    allAvgMs: Double?,
    cleanAvgMs: Double?,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF151E30))
            .padding(12.dp)
    ) {
        Text(
            text = armLabel,
            style = MaterialTheme.typography.labelSmall.copy(
                color = accent,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp
            )
        )
        Text(
            text = protocolName,
            style = MaterialTheme.typography.bodySmall.copy(
                color = Color(0xFFF8FAFC),
                fontWeight = FontWeight.SemiBold
            )
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = allAvgMs?.let { String.format("%.1f ms", it) } ?: "—",
            style = MaterialTheme.typography.titleMedium.copy(
                color = Color(0xFFF8FAFC),
                fontWeight = FontWeight.Bold
            )
        )
        Text(
            text = cleanAvgMs?.let { String.format("Clean: %.1f ms", it) } ?: "Waiting for nights",
            style = MaterialTheme.typography.labelSmall.copy(
                color = Color(0xFF64748B),
                fontSize = 10.sp
            )
        )
    }
}

@Composable
private fun ExperimentPresetCard(
    preset: LabExperimentPreset,
    onStartClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("experiment_preset_${preset.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF111520)),
        border = BorderStroke(1.dp, Color(0xFF1E293B))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = preset.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        color = Color(0xFFF8FAFC),
                        fontWeight = FontWeight.Bold
                    ),
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF38BDF8).copy(alpha = 0.14f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "${preset.targetNightsPerArm * 2} Nights",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = Color(0xFF38BDF8),
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = preset.subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = Color(0xFF94A3B8),
                    lineHeight = 18.sp
                )
            )

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = onStartClick,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF1E293B),
                    contentColor = Color(0xFF38BDF8)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("start_experiment_${preset.id}")
            ) {
                Icon(Icons.Default.Science, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Start N-of-1 Crossover Study", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun PastExperimentSummaryCard(
    stats: ExperimentStats,
    onDeleteClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF111520)),
        border = BorderStroke(1.dp, Color(0xFF1E293B))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stats.experiment.title,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = Color(0xFFF8FAFC),
                        fontWeight = FontWeight.Bold
                    )
                )
                val delta = stats.cleanNightsDeltaMs ?: stats.allNightsDeltaMs
                val resultLine = if (delta != null) {
                    String.format(
                        "%d nights logged • Arm A vs B: %+.1f ms RMSSD",
                        stats.totalCompletedNights,
                        delta
                    )
                } else {
                    "${stats.totalCompletedNights} nights logged"
                }
                Text(
                    text = resultLine,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = if (delta != null && delta >= 0) Color(0xFF34D399) else Color(0xFF94A3B8)
                    )
                )
            }
            IconButton(onClick = onDeleteClick) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = "Delete past study",
                    tint = Color(0xFF64748B)
                )
            }
        }
    }
}

@Composable
private fun ProtocolScienceCard(
    protocol: HrvBoostProtocol,
    activeTransducer: TransducerType,
    onUseProtocol: () -> Unit
) {
    var expanded by rememberSaveable(protocol.name) { mutableStateOf(false) }

    val badgeColor = when (protocol) {
        HrvBoostProtocol.SWA_PINK_PULSES -> Color(0xFF38BDF8)
        HrvBoostProtocol.CARDIAC_DECEL_SWA -> Color(0xFFF59E0B)
        HrvBoostProtocol.THETA_DELTA_CLASSIC -> Color(0xFF34D399)
        HrvBoostProtocol.BASELINE_CONTROL -> Color(0xFF94A3B8)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded }
            .testTag("science_card_${protocol.name.lowercase()}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF111520)),
        border = BorderStroke(1.dp, Color(0xFF1E293B))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = protocol.displayName,
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = Color(0xFFF8FAFC),
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(badgeColor.copy(alpha = 0.16f))
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = protocol.evidenceBadge,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = badgeColor,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = "Expand protocol details",
                    tint = Color(0xFF64748B)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = protocol.summary,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = Color(0xFFCBD5E1),
                    lineHeight = 18.sp
                )
            )

            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    TransducerNoteRow(
                        icon = Icons.Default.Speaker,
                        label = "Bedside Speaker",
                        note = protocol.speakerNote,
                        isActive = activeTransducer != TransducerType.HEADPHONES
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    TransducerNoteRow(
                        icon = Icons.Default.Headphones,
                        label = "Sleep Earbuds / Headphones",
                        note = protocol.headphoneNote,
                        isActive = activeTransducer == TransducerType.HEADPHONES
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = onUseProtocol,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text(
                            text = "Use ${protocol.shortLabel} Tonight",
                            color = badgeColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TransducerNoteRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    note: String,
    isActive: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (isActive) Color(0xFF162233) else Color(0xFF0D111A))
            .padding(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (isActive) Color(0xFF34D399) else Color(0xFF64748B),
            modifier = Modifier
                .padding(top = 2.dp)
                .size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(
                text = if (isActive) "$label (Active Now)" else label,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = if (isActive) Color(0xFF34D399) else Color(0xFF94A3B8),
                    fontWeight = FontWeight.Bold
                )
            )
            Text(
                text = note,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = Color(0xFF94A3B8),
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
            )
        }
    }
}
