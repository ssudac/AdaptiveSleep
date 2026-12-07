package com.example.adaptivesleep.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.adaptivesleep.engine.CognitiveLabEngine
import com.example.adaptivesleep.ui.CognitiveLabUiState
import com.example.adaptivesleep.ui.MorningCheckStep
import com.example.adaptivesleep.ui.MorningCheckUiState

/**
 * Module C: 60-Second Morning Recall & Fluid Working-Memory Sprint Check.
 * Quantifies blind Cued vs. Uncued TMR Retention Lift (%) + 30-second 3x3 Spatial N-Back Readiness Score.
 */
@Composable
fun MorningCognitiveCheckCard(
    cognitiveState: CognitiveLabUiState,
    onSelectNBackLevel: (Int) -> Unit,
    onStartFullCheck: () -> Unit,
    onStartFluidOnly: () -> Unit,
    onRevealRecallAnswer: () -> Unit,
    onGradeRecallCard: (Boolean) -> Unit,
    onTapFluidMatch: () -> Unit,
    onDismissCheck: () -> Unit,
    modifier: Modifier = Modifier
) {
    val emerald = Color(0xFF34D399)
    val cyan = Color(0xFF22D3EE)
    val check = cognitiveState.morningCheck

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("morning_cognitive_check_card"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0C1816)),
        border = BorderStroke(1.dp, emerald.copy(alpha = 0.40f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF064E3B).copy(alpha = 0.24f),
                            Color(0xFF090F17).copy(alpha = 0.72f)
                        )
                    )
                )
                .padding(18.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(emerald.copy(alpha = 0.16f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Speed,
                            contentDescription = "60-Second Morning Cognition Check",
                            tint = emerald,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "60-SECOND MORNING VERIFICATION",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = emerald,
                                letterSpacing = 1.0.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = "Recall & Fluid Cognition Check",
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = Color(0xFFF8FAFC),
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
                if (check.step != MorningCheckStep.IDLE) {
                    TextButton(onClick = onDismissCheck) {
                        Text("Exit", color = Color(0xFF94A3B8), fontSize = 12.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            when (check.step) {
                MorningCheckStep.IDLE -> {
                    IdleMorningCheckBody(
                        cognitiveState = cognitiveState,
                        onSelectNBackLevel = onSelectNBackLevel,
                        onStartFullCheck = onStartFullCheck,
                        onStartFluidOnly = onStartFluidOnly
                    )
                }
                MorningCheckStep.BLIND_RECALL -> {
                    BlindRecallBody(
                        check = check,
                        onRevealAnswer = onRevealRecallAnswer,
                        onGrade = onGradeRecallCard
                    )
                }
                MorningCheckStep.FLUID_SPRINT -> {
                    FluidSprintBody(
                        check = check,
                        onTapMatch = onTapFluidMatch
                    )
                }
                MorningCheckStep.RESULTS -> {
                    MorningCheckResultsBody(
                        check = check,
                        emerald = emerald,
                        cyan = cyan,
                        onDone = onDismissCheck
                    )
                }
            }
        }
    }
}

@Composable
private fun IdleMorningCheckBody(
    cognitiveState: CognitiveLabUiState,
    onSelectNBackLevel: (Int) -> Unit,
    onStartFullCheck: () -> Unit,
    onStartFluidOnly: () -> Unit
) {
    val emerald = Color(0xFF34D399)
    val cyan = Color(0xFF22D3EE)
    val impact = cognitiveState.impactSummary
    val nBack = cognitiveState.morningCheck.nBackLevel

    Text(
        text = "Measure blind Cued vs. Uncued TMR retention plus a 30-second spatial working-memory sprint to prove your personal overnight cognitive lift.",
        style = MaterialTheme.typography.bodySmall.copy(
            color = Color(0xFF94A3B8),
            lineHeight = 18.sp
        )
    )

    Spacer(modifier = Modifier.height(12.dp))

    // Longitudinal quick KPI strip
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF0E1726))
            .padding(12.dp),
        horizontalArrangement = Arrangement.SpaceAround
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("FLUID AVG", style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFF64748B), fontSize = 10.sp))
            Text(
                text = impact.avgFluidReadinessScore?.let { "$it/100" } ?: "--",
                style = MaterialTheme.typography.titleMedium.copy(color = emerald, fontWeight = FontWeight.Bold)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("TMR LIFT", style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFF64748B), fontSize = 10.sp))
            val liftText = impact.avgTmrRetentionLiftPercent?.let {
                if (it >= 0) "+$it%" else "$it%"
            } ?: "--"
            Text(
                text = liftText,
                style = MaterialTheme.typography.titleMedium.copy(color = cyan, fontWeight = FontWeight.Bold)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("CHECKS", style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFF64748B), fontSize = 10.sp))
            Text(
                text = "${impact.completedChecksCount}",
                style = MaterialTheme.typography.titleMedium.copy(color = Color(0xFFF8FAFC), fontWeight = FontWeight.Bold)
            )
        }
    }

    Spacer(modifier = Modifier.height(12.dp))

    // 1-Back vs 2-Back selector
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "Fluid Sprint Difficulty:",
            style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFF94A3B8))
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(1 to "1-Back", 2 to "2-Back Challenge").forEach { (lvl, label) ->
                FilterChip(
                    selected = nBack == lvl,
                    onClick = { onSelectNBackLevel(lvl) },
                    label = { Text(label, fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = emerald.copy(alpha = 0.24f),
                        selectedLabelColor = emerald,
                        containerColor = Color(0xFF101925),
                        labelColor = Color(0xFF94A3B8)
                    ),
                    modifier = Modifier.testTag("fluid_nback_$lvl")
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(12.dp))

    val hasArmedCards = cognitiveState.armedCardsCount > 0
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Button(
            onClick = onStartFullCheck,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = emerald,
                contentColor = Color(0xFF042F2E)
            ),
            modifier = Modifier
                .weight(1.2f)
                .height(48.dp)
                .testTag("start_morning_check_button")
        ) {
            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (hasArmedCards) "Start 60s Check" else "Start 30s Fluid Sprint",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }

        if (hasArmedCards) {
            OutlinedButton(
                onClick = onStartFluidOnly,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, emerald.copy(alpha = 0.55f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = emerald),
                modifier = Modifier
                    .weight(0.9f)
                    .height(48.dp)
                    .testTag("start_fluid_only_button")
            ) {
                Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Fluid Only", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun BlindRecallBody(
    check: MorningCheckUiState,
    onRevealAnswer: () -> Unit,
    onGrade: (Boolean) -> Unit
) {
    val cyan = Color(0xFF22D3EE)
    val card = check.recallQueue.getOrNull(check.currentCardIndex) ?: return

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF0E1728))
            .border(1.dp, cyan.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "PART 1 • BLIND TMR RECALL (${check.currentCardIndex + 1}/${check.recallQueue.size})",
            style = MaterialTheme.typography.labelSmall.copy(
                color = cyan,
                letterSpacing = 1.0.sp,
                fontWeight = FontWeight.Bold
            )
        )
        Text(
            text = "Cued vs. Control arm hidden until graded",
            style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFF64748B), fontSize = 10.sp)
        )

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = card.frontPrompt,
            style = MaterialTheme.typography.titleMedium.copy(
                color = Color(0xFFF8FAFC),
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        )

        Spacer(modifier = Modifier.height(14.dp))

        if (!check.isAnswerRevealed) {
            Button(
                onClick = onRevealAnswer,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = cyan, contentColor = Color(0xFF042F2E)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("morning_recall_reveal_button")
            ) {
                Text("Reveal Answer", fontWeight = FontWeight.Bold)
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF132035))
                    .padding(12.dp)
            ) {
                Text(
                    text = card.backAnswer,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = Color(0xFFE0F2FE),
                        textAlign = TextAlign.Center
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { onGrade(false) },
                    border = BorderStroke(1.dp, Color(0xFFF43F5E).copy(alpha = 0.6f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFB7185)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("morning_recall_missed_button")
                ) {
                    Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Missed", fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = { onGrade(true) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF10B981),
                        contentColor = Color(0xFF042F2E)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("morning_recall_recalled_button")
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Recalled", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun FluidSprintBody(
    check: MorningCheckUiState,
    onTapMatch: () -> Unit
) {
    val emerald = Color(0xFF34D399)
    val cyan = Color(0xFF22D3EE)

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "FLUID ${check.nBackLevel}-BACK SPRINT",
                style = MaterialTheme.typography.labelSmall.copy(
                    color = emerald,
                    letterSpacing = 1.0.sp,
                    fontWeight = FontWeight.Bold
                )
            )
            Text(
                text = "${check.sprintSecondsRemaining}s left",
                style = MaterialTheme.typography.titleSmall.copy(
                    color = Color(0xFFF8FAFC),
                    fontWeight = FontWeight.Bold
                )
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        LinearProgressIndicator(
            progress = { (check.sprintSecondsRemaining / 30f).coerceIn(0f, 1f) },
            color = emerald,
            trackColor = Color(0xFF1E293B),
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = if (check.nBackLevel == 1) {
                "Tap MATCH whenever the glowing tile matches the PREVIOUS step"
            } else {
                "Tap MATCH whenever the glowing tile matches 2 STEPS BACK"
            },
            style = MaterialTheme.typography.labelSmall.copy(
                color = Color(0xFF94A3B8),
                textAlign = TextAlign.Center
            )
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Crisp 3x3 OLED Spatial Grid (each tile >= 68.dp)
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.testTag("fluid_sprint_grid")
        ) {
            for (row in 0..2) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (col in 0..2) {
                        val idx = row * 3 + col
                        val isActive = check.activeCellIndex == idx
                        val tileScale by animateFloatAsState(
                            targetValue = if (isActive) 1.06f else 1.0f,
                            animationSpec = spring(stiffness = Spring.StiffnessMedium),
                            label = "GridTileScale_$idx"
                        )
                        val tileColor by animateColorAsState(
                            targetValue = if (isActive) cyan else Color(0xFF111827),
                            label = "GridTileColor_$idx"
                        )
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .scale(tileScale)
                                .clip(RoundedCornerShape(16.dp))
                                .background(tileColor)
                                .border(
                                    width = if (isActive) 2.dp else 1.dp,
                                    color = if (isActive) Color(0xFFE0F2FE) else Color(0xFF1E293B),
                                    shape = RoundedCornerShape(16.dp)
                                )
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        val feedbackText = when (check.lastTapFeedback) {
            "HIT" -> "Match Hit! (${check.avgReactionMs} ms avg)"
            "FALSE_ALARM" -> "No match on this step"
            else -> "Hits: ${check.correctMatches} • False Alarms: ${check.falseAlarms}"
        }
        Text(
            text = feedbackText,
            style = MaterialTheme.typography.labelMedium.copy(
                color = when (check.lastTapFeedback) {
                    "HIT" -> emerald
                    "FALSE_ALARM" -> Color(0xFFFB7185)
                    else -> Color(0xFF94A3B8)
                },
                fontWeight = FontWeight.SemiBold
            )
        )

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = onTapMatch,
            enabled = check.canRespondToCurrentStep && !check.alreadyRespondedThisStep,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = emerald,
                contentColor = Color(0xFF042F2E),
                disabledContainerColor = Color(0xFF1E293B),
                disabledContentColor = Color(0xFF64748B)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .testTag("fluid_sprint_match_button")
        ) {
            Text(
                text = "MATCH (${check.nBackLevel}-BACK)",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        }
    }
}

@Composable
private fun MorningCheckResultsBody(
    check: MorningCheckUiState,
    emerald: Color,
    cyan: Color,
    onDone: () -> Unit
) {
    val result = check.latestResult ?: return
    val liftPct = CognitiveLabEngine.computeTmrRetentionLiftPercent(result)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF0D1A18))
            .border(1.dp, emerald.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "MORNING COGNITIVE SCORE LOGGED",
            style = MaterialTheme.typography.labelSmall.copy(
                color = emerald,
                letterSpacing = 1.0.sp,
                fontWeight = FontWeight.Bold
            )
        )

        Text(
            text = "${result.fluidReadinessScore} / 100",
            style = MaterialTheme.typography.displaySmall.copy(
                color = Color(0xFFF8FAFC),
                fontWeight = FontWeight.Bold
            )
        )

        Text(
            text = "Fluid Accuracy ${result.fluidAccuracyPercent}% • Avg Reaction ${if (result.avgReactionMs > 0) "${result.avgReactionMs} ms" else "--"}",
            style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF94A3B8))
        )

        if (result.cuedTotal > 0 || result.uncuedTotal > 0) {
            val cuedPct = if (result.cuedTotal > 0) (result.cuedRecalled * 100) / result.cuedTotal else 0
            val uncuedPct = if (result.uncuedTotal > 0) (result.uncuedRecalled * 100) / result.uncuedTotal else 0
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF0A1422))
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("CUED IN NREM", style = MaterialTheme.typography.labelSmall.copy(color = cyan, fontSize = 10.sp))
                    Text(
                        "$cuedPct% (${result.cuedRecalled}/${result.cuedTotal})",
                        style = MaterialTheme.typography.titleSmall.copy(color = Color(0xFFF8FAFC), fontWeight = FontWeight.Bold)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("UNCUED CTRL", style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFF94A3B8), fontSize = 10.sp))
                    Text(
                        "$uncuedPct% (${result.uncuedRecalled}/${result.uncuedTotal})",
                        style = MaterialTheme.typography.titleSmall.copy(color = Color(0xFFF8FAFC), fontWeight = FontWeight.Bold)
                    )
                }
                if (liftPct != null) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("TMR LIFT", style = MaterialTheme.typography.labelSmall.copy(color = emerald, fontSize = 10.sp))
                        Text(
                            if (liftPct >= 0) "+$liftPct%" else "$liftPct%",
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = if (liftPct >= 0) emerald else Color(0xFFFB7185),
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }
        }

        Button(
            onClick = onDone,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = emerald, contentColor = Color(0xFF042F2E)),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("morning_check_done_button")
        ) {
            Text("Save & Close", fontWeight = FontWeight.Bold)
        }
    }
}
