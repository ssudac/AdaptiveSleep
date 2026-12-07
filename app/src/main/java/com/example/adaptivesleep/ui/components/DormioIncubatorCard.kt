package com.example.adaptivesleep.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.window.Dialog
import com.example.adaptivesleep.data.local.HypnagogicInsightEntity
import com.example.adaptivesleep.data.model.DormioNapPhase
import com.example.adaptivesleep.data.model.PhysiologicalState
import com.example.adaptivesleep.ui.DormioNapUiState

/**
 * Module B: MIT "Dormio" N1 Hypnagogic Creative Nap Incubator & Local Insight Journal.
 * Targets the N1 twilight creative sweet spot (Horowitz et al., Scientific Reports / MIT Media Lab).
 */
@Composable
fun DormioIncubatorCard(
    dormioState: DormioNapUiState,
    insights: List<HypnagogicInsightEntity>,
    vitals: PhysiologicalState,
    isSleepSessionPlaying: Boolean,
    onPromptChanged: (String) -> Unit,
    onUpdateConfig: (Int?, Int?, Int?) -> Unit,
    onStartNap: () -> Unit,
    onTriggerN1Early: () -> Unit,
    onTriggerWakeCaptureNow: () -> Unit,
    onStopNap: () -> Unit,
    onSaveInsight: (String, Boolean) -> Unit,
    onDeleteInsight: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val amber = Color(0xFFFBBF24)
    val gold = Color(0xFFF59E0B)
    val isActive = dormioState.phase != DormioNapPhase.IDLE

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("dormio_incubator_card"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF17130B)),
        border = BorderStroke(1.dp, amber.copy(alpha = if (isActive) 0.65f else 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF451A03).copy(alpha = 0.30f),
                            Color(0xFF0E0D0B).copy(alpha = 0.72f)
                        )
                    )
                )
                .padding(18.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(amber.copy(alpha = 0.16f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Lightbulb,
                        contentDescription = "MIT Dormio N1 Creative Nap Incubator",
                        tint = amber,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "MIT \"DORMIO\" N1 INCUBATOR",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = amber,
                            letterSpacing = 1.0.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = "Hypnagogic Creative Nap",
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = Color(0xFFF8FAFC),
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Catch Stage N1 twilight — where associative creativity peaks — with a gentle prompt cue before deep sleep arrives, then wake to a soft chime to capture ideas.",
                style = MaterialTheme.typography.bodySmall.copy(
                    color = Color(0xFFCBD5E1),
                    lineHeight = 18.sp
                )
            )

            Spacer(modifier = Modifier.height(14.dp))

            if (!isActive) {
                OutlinedTextField(
                    value = dormioState.problemPrompt,
                    onValueChange = onPromptChanged,
                    label = { Text("Problem or Creative Theme to Incubate") },
                    placeholder = { Text("e.g., Redesign our caching pipeline / Novel metaphor") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = amber,
                        unfocusedBorderColor = Color(0xFF334155),
                        focusedTextColor = Color(0xFFF8FAFC),
                        unfocusedTextColor = Color(0xFFE2E8F0),
                        focusedLabelColor = amber,
                        unfocusedLabelColor = Color(0xFF94A3B8)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dormio_prompt_input")
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Drift Window & Hold Time Config
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Drift Window (or HR −5 bpm):",
                        style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFF94A3B8))
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(6, 8, 10).forEach { mins ->
                            FilterChip(
                                selected = dormioState.driftWindowMinutes == mins,
                                onClick = { onUpdateConfig(mins, null, null) },
                                label = { Text("${mins}m", fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = amber.copy(alpha = 0.25f),
                                    selectedLabelColor = amber,
                                    containerColor = Color(0xFF14120D),
                                    labelColor = Color(0xFF94A3B8)
                                )
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "N1 Hold / Cycles:",
                        style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFF94A3B8))
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(3, 4, 5).forEach { hold ->
                            FilterChip(
                                selected = dormioState.incubationHoldMinutes == hold,
                                onClick = { onUpdateConfig(null, hold, null) },
                                label = { Text("${hold}m", fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = gold.copy(alpha = 0.25f),
                                    selectedLabelColor = amber,
                                    containerColor = Color(0xFF14120D),
                                    labelColor = Color(0xFF94A3B8)
                                )
                            )
                        }
                        listOf(1, 2, 3).forEach { cycles ->
                            FilterChip(
                                selected = dormioState.targetCycles == cycles,
                                onClick = { onUpdateConfig(null, null, cycles) },
                                label = { Text("${cycles}x", fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = amber.copy(alpha = 0.25f),
                                    selectedLabelColor = amber,
                                    containerColor = Color(0xFF14120D),
                                    labelColor = Color(0xFF94A3B8)
                                )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = onStartNap,
                    enabled = !isSleepSessionPlaying,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = amber,
                        contentColor = Color(0xFF1C1304)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("dormio_start_nap_button")
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isSleepSessionPlaying) "Stop Sleep Session to Start Nap" else "Start N1 Incubation Nap",
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                // Live Dormio Nap Telemetry Card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF1F190D))
                        .border(1.dp, amber.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val mins = dormioState.phaseElapsedSeconds / 60
                    val secs = dormioState.phaseElapsedSeconds % 60
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "CYCLE ${dormioState.currentCycle}/${dormioState.targetCycles} • ${dormioState.phase.displayName.uppercase()}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = amber,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = String.format("%02d:%02d", mins, secs),
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = Color(0xFFF8FAFC),
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }

                    Text(
                        text = "Prompt: \"${dormioState.problemPrompt}\"",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = Color(0xFFFEF3C7),
                            fontWeight = FontWeight.SemiBold
                        )
                    )

                    val liveDelta = dormioState.napStartHrBpm - vitals.heartRateBpm
                    Text(
                        text = if (dormioState.n1TriggerReason.isNotBlank()) {
                            dormioState.n1TriggerReason
                        } else {
                            "Live HR: ${vitals.heartRateBpm} bpm (Start ${dormioState.napStartHrBpm} bpm, Δ${if (liveDelta >= 0) "-$liveDelta" else "+${-liveDelta}"})"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFF94A3B8))
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (dormioState.phase == DormioNapPhase.DRIFTING) {
                            OutlinedButton(
                                onClick = onTriggerN1Early,
                                border = BorderStroke(1.dp, amber.copy(alpha = 0.6f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = amber),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("dormio_enter_n1_button")
                            ) {
                                Text("Enter N1 Now", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        } else if (dormioState.phase == DormioNapPhase.INCUBATING_N1) {
                            OutlinedButton(
                                onClick = onTriggerWakeCaptureNow,
                                border = BorderStroke(1.dp, amber.copy(alpha = 0.6f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = amber),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("dormio_capture_now_button")
                            ) {
                                Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Capture Now", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Button(
                            onClick = onStopNap,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFEF4444),
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(0.8f)
                                .heightIn(min = 48.dp)
                                .testTag("dormio_stop_nap_button")
                        ) {
                            Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("End", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Local Hypnagogic Idea Journal
            if (insights.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "HYPNAGOGIC IDEA JOURNAL (${insights.size})",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = amber,
                        letterSpacing = 1.0.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    insights.take(5).forEach { entry ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF14110B))
                                .border(1.dp, Color(0xFF292524), RoundedCornerShape(14.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.problemPrompt,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = amber,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = entry.capturedInsight,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = Color(0xFFF8FAFC),
                                        lineHeight = 18.sp
                                    )
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                val dMins = (entry.napDurationSeconds / 60L).coerceAtLeast(1L)
                                Text(
                                    text = "${dMins}m nap • ${entry.cyclesCompleted} cycle(s)",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = Color(0xFF64748B),
                                        fontSize = 10.sp
                                    )
                                )
                            }
                            IconButton(
                                onClick = { onDeleteInsight(entry.id) },
                                modifier = Modifier.testTag("dormio_delete_insight_${entry.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = "Delete Hypnagogic Insight",
                                    tint = Color(0xFF64748B),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // 1-Tap Hypnagogic Insight Capture Modal
    if (dormioState.phase == DormioNapPhase.CAPTURING_INSIGHT) {
        DormioInsightCaptureDialog(
            prompt = dormioState.problemPrompt,
            hasMoreCycles = dormioState.currentCycle < dormioState.targetCycles,
            onSave = onSaveInsight,
            onDismiss = onStopNap
        )
    }
}

@Composable
private fun DormioInsightCaptureDialog(
    prompt: String,
    hasMoreCycles: Boolean,
    onSave: (String, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val amber = Color(0xFFFBBF24)
    var insightText by rememberSaveable { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xFF14110B))
                .border(1.dp, amber.copy(alpha = 0.6f), RoundedCornerShape(24.dp))
                .padding(20.dp)
                .testTag("dormio_capture_dialog")
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = amber, modifier = Modifier.size(22.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Capture N1 Hypnagogic Insight",
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = Color(0xFFF8FAFC),
                            fontWeight = FontWeight.Bold
                        )
                    )
                }

                Text(
                    text = "Prompt: $prompt",
                    style = MaterialTheme.typography.bodySmall.copy(color = amber)
                )

                OutlinedTextField(
                    value = insightText,
                    onValueChange = { insightText = it },
                    label = { Text("What images, words, or connections surfaced?") },
                    minLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = amber,
                        unfocusedBorderColor = Color(0xFF334155),
                        focusedTextColor = Color(0xFFF8FAFC),
                        unfocusedTextColor = Color(0xFFE2E8F0)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dormio_insight_text_input")
                )

                Button(
                    onClick = { onSave(insightText, false) },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = amber,
                        contentColor = Color(0xFF1C1304)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("dormio_save_insight_button")
                ) {
                    Text("Save to Insight Journal", fontWeight = FontWeight.Bold)
                }

                if (hasMoreCycles) {
                    OutlinedButton(
                        onClick = { onSave(insightText, true) },
                        border = BorderStroke(1.dp, amber.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = amber),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Text("Save & Start Next N1 Cycle", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
