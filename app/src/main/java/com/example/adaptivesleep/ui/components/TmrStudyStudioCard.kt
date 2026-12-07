package com.example.adaptivesleep.ui.components

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.School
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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.adaptivesleep.data.local.TmrCardEntity
import com.example.adaptivesleep.data.model.TmrAcousticMotif
import com.example.adaptivesleep.ui.CognitiveLabUiState

/**
 * Module A: Targeted Memory Reactivation (TMR) Study Studio with 6 DSP Harmonic Motifs,
 * optional soft Android TTS whisper cues, Pre-Sleep Anchor Drill, and 50/50 Blind Overnight Split.
 */
@Composable
fun TmrStudyStudioCard(
    cognitiveState: CognitiveLabUiState,
    onAddCard: (String, String, String, TmrAcousticMotif) -> Unit,
    onDeleteCard: (Long) -> Unit,
    onPreviewMotif: (TmrAcousticMotif, String) -> Unit,
    onToggleWhisper: (Boolean) -> Unit,
    onArmDeck: () -> Unit,
    onDisarmDeck: () -> Unit,
    onStartPreSleepDrill: () -> Unit,
    onRevealDrillAnswer: () -> Unit,
    onNextDrillCard: () -> Unit,
    onCloseDrill: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cyan = Color(0xFF22D3EE)
    val sky = Color(0xFF38BDF8)

    var showAddForm by rememberSaveable { mutableStateOf(false) }
    var frontPrompt by rememberSaveable { mutableStateOf("") }
    var backAnswer by rememberSaveable { mutableStateOf("") }
    var cueWord by rememberSaveable { mutableStateOf("") }
    var selectedMotif by remember { mutableStateOf(TmrAcousticMotif.WARM_FIFTH) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("tmr_study_studio_card"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0C1522)),
        border = BorderStroke(1.dp, cyan.copy(alpha = 0.36f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF083344).copy(alpha = 0.28f),
                            Color(0xFF0A101C).copy(alpha = 0.7f)
                        )
                    )
                )
                .padding(18.dp)
        ) {
            // Header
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
                            .size(40.dp)
                            .background(cyan.copy(alpha = 0.16f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Psychology,
                            contentDescription = "Targeted Memory Reactivation",
                            tint = cyan,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "TARGETED MEMORY REACTIVATION",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = cyan,
                                letterSpacing = 1.0.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = "Spindle-Timed TMR Study Studio",
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = Color(0xFFF8FAFC),
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
                IconButton(
                    onClick = { showAddForm = !showAddForm },
                    modifier = Modifier.testTag("tmr_toggle_add_form_button")
                ) {
                    Icon(
                        imageVector = if (showAddForm) Icons.Default.Close else Icons.Default.Add,
                        contentDescription = if (showAddForm) "Close Add Card" else "Add TMR Study Card",
                        tint = cyan
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Bind study items to consonant DSP motifs before bed. Tonight's NREM engine quietly replays half your deck at a ≥5.5s spindle-refractory gap (keeping the rest uncued as your blind control).",
                style = MaterialTheme.typography.bodySmall.copy(
                    color = Color(0xFF94A3B8),
                    lineHeight = 18.sp
                )
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Whisper Cue Delivery Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF0E1729))
                    .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.RecordVoiceOver,
                        contentDescription = "Soft Whisper Cue Mode",
                        tint = sky,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = if (cognitiveState.tmrWhisperEnabled) {
                                "Harmonic Motifs + Soft Whisper"
                            } else {
                                "Harmonic Motifs Only"
                            },
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = Color(0xFFF1F5F9),
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                        Text(
                            text = "On-device 0.78x soft TTS after motif • Zero mic/cloud",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = Color(0xFF64748B),
                                fontSize = 10.sp
                            )
                        )
                    }
                }
                Switch(
                    checked = cognitiveState.tmrWhisperEnabled,
                    onCheckedChange = onToggleWhisper,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color(0xFF042F2E),
                        checkedTrackColor = cyan,
                        uncheckedThumbColor = Color(0xFF94A3B8),
                        uncheckedTrackColor = Color(0xFF1E293B)
                    ),
                    modifier = Modifier.testTag("tmr_whisper_toggle")
                )
            }

            // Expandable Add New Study Card Form
            AnimatedVisibility(
                visible = showAddForm,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF0B111E))
                        .border(1.dp, cyan.copy(alpha = 0.28f), RoundedCornerShape(16.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "New Memory Anchor Card",
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = cyan,
                            fontWeight = FontWeight.Bold
                        )
                    )

                    val fieldColors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = cyan,
                        unfocusedBorderColor = Color(0xFF334155),
                        focusedTextColor = Color(0xFFF8FAFC),
                        unfocusedTextColor = Color(0xFFE2E8F0),
                        focusedLabelColor = cyan,
                        unfocusedLabelColor = Color(0xFF64748B)
                    )

                    OutlinedTextField(
                        value = frontPrompt,
                        onValueChange = { frontPrompt = it },
                        label = { Text("Concept / Question") },
                        placeholder = { Text("e.g., What triggers hippocampal sharp-wave ripples?") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tmr_front_input")
                    )

                    OutlinedTextField(
                        value = backAnswer,
                        onValueChange = { backAnswer = it },
                        label = { Text("Answer / Key Fact") },
                        placeholder = { Text("e.g., Slow oscillations coupled with 12–15 Hz sleep spindles") },
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tmr_back_input")
                    )

                    OutlinedTextField(
                        value = cueWord,
                        onValueChange = { cueWord = it },
                        label = { Text("Soft Whisper Cue Word (optional, 1–3 words)") },
                        placeholder = { Text("e.g., Sharp-wave ripples") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tmr_cue_word_input")
                    )

                    Text(
                        text = "Paired DSP Harmonic Motif (tap to preview):",
                        style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFF94A3B8))
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TmrAcousticMotif.entries.forEach { motif ->
                            val isSelected = selectedMotif == motif
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedMotif = motif
                                    onPreviewMotif(motif, cueWord)
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.MusicNote,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                },
                                label = { Text(motif.displayName, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = cyan.copy(alpha = 0.24f),
                                    selectedLabelColor = cyan,
                                    selectedLeadingIconColor = cyan,
                                    containerColor = Color(0xFF131B2E),
                                    labelColor = Color(0xFF94A3B8)
                                ),
                                modifier = Modifier.testTag("tmr_motif_${motif.name.lowercase()}")
                            )
                        }
                    }

                    Button(
                        onClick = {
                            if (frontPrompt.isNotBlank() && backAnswer.isNotBlank()) {
                                onAddCard(frontPrompt, backAnswer, cueWord, selectedMotif)
                                frontPrompt = ""
                                backAnswer = ""
                                cueWord = ""
                                showAddForm = false
                            }
                        },
                        enabled = frontPrompt.isNotBlank() && backAnswer.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = cyan,
                            contentColor = Color(0xFF042F2E)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("tmr_save_card_button")
                    ) {
                        Text("Add to Study Deck", fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Study Deck Cards List
            if (cognitiveState.tmrCards.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF0B111E))
                        .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(14.dp))
                        .clickable { showAddForm = true }
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "No study anchors yet",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = Color(0xFFE2E8F0),
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tap + to add 2–6 facts, formulas, or vocabulary pairs for tonight's 50/50 blind TMR consolidation test.",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = Color(0xFF64748B),
                                textAlign = TextAlign.Center
                            )
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    cognitiveState.tmrCards.take(8).forEach { card ->
                        TmrCardRow(
                            card = card,
                            onPreview = {
                                onPreviewMotif(TmrAcousticMotif.fromKey(card.motifKey), card.cueWord)
                            },
                            onDelete = { onDeleteCard(card.id) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Deck Actions: Pre-Sleep Anchor Drill + 1-Tap Arm 50/50 Split
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onStartPreSleepDrill,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, cyan.copy(alpha = 0.55f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = cyan),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("tmr_start_drill_button")
                    ) {
                        Icon(Icons.Default.School, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Anchor Drill", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = {
                            if (cognitiveState.isDeckArmed) onDisarmDeck() else onArmDeck()
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (cognitiveState.isDeckArmed) Color(0xFF10B981) else cyan,
                            contentColor = Color(0xFF042F2E)
                        ),
                        modifier = Modifier
                            .weight(1.15f)
                            .height(48.dp)
                            .testTag("tmr_arm_deck_button")
                    ) {
                        Icon(
                            imageVector = if (cognitiveState.isDeckArmed) Icons.Default.CheckCircle else Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (cognitiveState.isDeckArmed) "Armed (50/50)" else "Arm for Tonight",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (cognitiveState.isDeckArmed) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Blind split active: ${cognitiveState.cuedArmCount} card(s) queued for deep NREM replay • ${cognitiveState.uncuedControlCount} withheld as control • ≥5.5s spindle gap enforced.",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = Color(0xFF34D399),
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )
                    )
                }
            }
        }
    }

    // Pre-Sleep Study & Anchor Drill Modal
    val armedCards = cognitiveState.tmrCards.filter { it.isArmedForTonight }
    if (cognitiveState.isPreSleepDrillActive && armedCards.isNotEmpty()) {
        val currentCard = armedCards.getOrNull(cognitiveState.drillCardIndex) ?: armedCards.first()
        PreSleepAnchorDrillDialog(
            card = currentCard,
            index = cognitiveState.drillCardIndex,
            total = armedCards.size,
            isAnswerVisible = cognitiveState.isDrillAnswerVisible,
            onReplaySound = {
                onPreviewMotif(TmrAcousticMotif.fromKey(currentCard.motifKey), currentCard.cueWord)
            },
            onRevealAnswer = onRevealDrillAnswer,
            onNext = onNextDrillCard,
            onDismiss = onCloseDrill
        )
    }
}

@Composable
private fun TmrCardRow(
    card: TmrCardEntity,
    onPreview: () -> Unit,
    onDelete: () -> Unit
) {
    val motif = TmrAcousticMotif.fromKey(card.motifKey)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF0E1728))
            .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = card.frontPrompt,
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = Color(0xFFF1F5F9),
                    fontWeight = FontWeight.SemiBold
                )
            )
            Spacer(modifier = Modifier.height(2.dp))
            val cueSuffix = if (card.cueWord.isNotBlank()) " • \"${card.cueWord}\"" else ""
            Text(
                text = "${motif.displayName}$cueSuffix",
                style = MaterialTheme.typography.labelSmall.copy(
                    color = Color(0xFF22D3EE),
                    fontSize = 11.sp
                )
            )
        }
        IconButton(
            onClick = onPreview,
            modifier = Modifier.testTag("tmr_preview_card_${card.id}")
        ) {
            Icon(
                imageVector = Icons.Default.MusicNote,
                contentDescription = "Preview Harmonic Motif",
                tint = Color(0xFF38BDF8),
                modifier = Modifier.size(18.dp)
            )
        }
        IconButton(
            onClick = onDelete,
            modifier = Modifier.testTag("tmr_delete_card_${card.id}")
        ) {
            Icon(
                imageVector = Icons.Default.DeleteOutline,
                contentDescription = "Delete Study Card",
                tint = Color(0xFF64748B),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun PreSleepAnchorDrillDialog(
    card: TmrCardEntity,
    index: Int,
    total: Int,
    isAnswerVisible: Boolean,
    onReplaySound: () -> Unit,
    onRevealAnswer: () -> Unit,
    onNext: () -> Unit,
    onDismiss: () -> Unit
) {
    val cyan = Color(0xFF22D3EE)
    val motif = TmrAcousticMotif.fromKey(card.motifKey)

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xFF0B1322))
                .border(1.dp, cyan.copy(alpha = 0.5f), RoundedCornerShape(24.dp))
                .padding(20.dp)
                .testTag("tmr_pre_sleep_drill_dialog")
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "PRE-SLEEP ANCHOR • ${index + 1}/$total",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = cyan,
                            letterSpacing = 1.1.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close Drill", tint = Color(0xFF94A3B8))
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(cyan.copy(alpha = 0.14f))
                        .clickable { onReplaySound() }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.MusicNote, contentDescription = "Replay Motif", tint = cyan, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${motif.displayName} (Tap to replay)",
                        style = MaterialTheme.typography.labelSmall.copy(color = cyan, fontWeight = FontWeight.Bold)
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = card.frontPrompt,
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = Color(0xFFF8FAFC),
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                )

                Spacer(modifier = Modifier.height(16.dp))

                if (isAnswerVisible) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF111C30))
                            .border(1.dp, Color(0xFF34D399).copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                            .padding(14.dp)
                    ) {
                        Text(
                            text = card.backAnswer,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = Color(0xFFD1FAE5),
                                textAlign = TextAlign.Center
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                } else {
                    Text(
                        text = "Picture the answer while listening to its harmonic motif...",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = Color(0xFF64748B),
                            textAlign = TextAlign.Center
                        )
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = if (isAnswerVisible) onNext else onRevealAnswer,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isAnswerVisible) Color(0xFF10B981) else cyan,
                        contentColor = Color(0xFF042F2E)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("tmr_drill_action_button")
                ) {
                    Text(
                        text = when {
                            !isAnswerVisible -> "Reveal & Replay Motif"
                            index + 1 >= total -> "Finish Anchor Drill"
                            else -> "Next Card"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
