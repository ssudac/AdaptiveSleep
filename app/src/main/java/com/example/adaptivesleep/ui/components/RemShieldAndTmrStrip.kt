package com.example.adaptivesleep.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.adaptivesleep.data.model.RemShieldState

/**
 * Compact Nightstand acoustic safety bar displaying:
 * 1. REM-Shield Zero-Noise-Loss toggle & live state badge (Onset Mask -> Fade -> NREM Guard -> 0% REM Silence)
 * 2. Slim TMR Armed chip when a study deck is active for tonight's NREM consolidation
 */
@Composable
fun RemShieldAndTmrStrip(
    remShieldEnabled: Boolean,
    remShieldState: RemShieldState,
    remShieldProtectedSeconds: Long,
    isPlaying: Boolean,
    isTmrDeckArmed: Boolean,
    tmrWhisperEnabled: Boolean,
    tmrArmedCuedCount: Int,
    tmrCuesDeliveredTonight: Int,
    onToggleRemShield: (Boolean) -> Unit,
    onOpenCognitiveLab: () -> Unit,
    modifier: Modifier = Modifier
) {
    val violet = Color(0xFFA78BFA)
    val indigo = Color(0xFF818CF8)
    val cyan = Color(0xFF22D3EE)
    val amber = Color(0xFFFBBF24)

    val isRemSilenceNow = remShieldEnabled && remShieldState == RemShieldState.REM_SILENCE_ACTIVE
    val stateAccent by animateColorAsState(
        targetValue = when {
            !remShieldEnabled -> amber
            remShieldState == RemShieldState.REM_SILENCE_ACTIVE -> violet
            remShieldState == RemShieldState.NREM_PULSE_WINDOW -> cyan
            remShieldState == RemShieldState.FADING_TO_SILENCE -> indigo
            else -> Color(0xFF93C5FD)
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "RemShieldAccent"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("rem_shield_nightstand_card"),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (isRemSilenceNow) Color(0xFF151226) else Color(0xFF101522)
            ),
            border = BorderStroke(
                1.dp,
                if (remShieldEnabled) stateAccent.copy(alpha = if (isRemSilenceNow) 0.65f else 0.32f)
                else Color(0xFF334155)
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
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
                                .size(32.dp)
                                .background(stateAccent.copy(alpha = 0.16f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isRemSilenceNow) Icons.Default.VolumeOff else Icons.Default.Shield,
                                contentDescription = "REM-Shield Protection",
                                tint = stateAccent,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "REM-Shield",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        color = Color(0xFFF8FAFC),
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(stateAccent.copy(alpha = 0.18f))
                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = if (!remShieldEnabled) {
                                            "Continuous"
                                        } else if (!isPlaying) {
                                            "Auto 0% REM"
                                        } else {
                                            remShieldState.shortBadge
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = stateAccent,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }
                            }
                            val subtitle = when {
                                !remShieldEnabled -> "Constant noise active (may trim ~18m REM)"
                                isRemSilenceNow -> {
                                    val mins = remShieldProtectedSeconds / 60
                                    val secs = remShieldProtectedSeconds % 60
                                    if (mins > 0) "0% silence active • ${mins}m ${secs}s REM protected"
                                    else "0% silence active • ${secs}s REM protected"
                                }
                                !isPlaying -> "Fades onset noise at 20m • 0% silence during REM"
                                else -> remShieldState.detail
                            }
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (isRemSilenceNow) Color(0xFFDDD6FE) else Color(0xFF94A3B8),
                                    fontSize = 11.sp,
                                    lineHeight = 14.sp
                                )
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = remShieldEnabled,
                        onCheckedChange = onToggleRemShield,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF0F0B1E),
                            checkedTrackColor = violet,
                            uncheckedThumbColor = Color(0xFF94A3B8),
                            uncheckedTrackColor = Color(0xFF1E293B)
                        ),
                        modifier = Modifier.testTag("rem_shield_toggle")
                    )
                }
            }
        }

        // Slim TMR Armed status chip on Nightstand (shown whenever user armed a study deck)
        if (isTmrDeckArmed && tmrArmedCuedCount > 0) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF0B1C26))
                    .border(1.dp, cyan.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                    .clickable { onOpenCognitiveLab() }
                    .padding(horizontal = 12.dp, vertical = 9.dp)
                    .testTag("nightstand_tmr_armed_chip"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Psychology,
                        contentDescription = "TMR Memory Deck Armed",
                        tint = cyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        val cueMode = if (tmrWhisperEnabled) "Motifs + Soft Whisper" else "Harmonic Motifs"
                        Text(
                            text = "TMR Armed • $tmrArmedCuedCount Cued ($cueMode)",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = Color(0xFFE0F2FE),
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = if (isPlaying) {
                                "$tmrCuesDeliveredTonight NREM cues delivered • ≥5.5s spindle gap"
                            } else {
                                "50/50 blind split ready • Fires strictly in deep NREM"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = Color(0xFF7DD3FC),
                                fontSize = 10.sp
                            )
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = cyan,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Lab →",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = cyan,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }
    }
}
