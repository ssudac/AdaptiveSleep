package com.example.adaptivesleep.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.adaptivesleep.data.model.SleepTherapyMode

data class SleepSessionSummary(
    val durationSeconds: Long,
    val avgHeartRate: Int,
    val minHeartRate: Int,
    val avgHrvRmssd: Double,
    val peakHrvRmssd: Double = avgHrvRmssd,
    val deepSleepPercent: Int,
    val lightSleepPercent: Int,
    val remSleepPercent: Int,
    val awakePercent: Int = 0,
    val wakeUpTrigger: String,
    val therapyMode: SleepTherapyMode = SleepTherapyMode.ADAPTIVE,
    val protocolLabel: String? = null,
    val transducerLabel: String? = null,
    val experimentArmLabel: String? = null,
    val remShieldProtectedSeconds: Long = 0L,
    val tmrCuesDelivered: Int = 0,
    val savedToHistory: Boolean = true
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SleepSummaryDialog(
    summary: SleepSessionSummary,
    onDismiss: () -> Unit
) {
    val accentColor = if (summary.therapyMode == SleepTherapyMode.HRV_BOOST) {
        Color(0xFF34D399)
    } else {
        Color(0xFF38BDF8)
    }

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF0F172A),
                            Color(0xFF08090C)
                        )
                    )
                )
                .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(24.dp))
                .padding(22.dp)
                .testTag("sleep_summary_dialog")
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .background(accentColor.copy(alpha = 0.16f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (summary.therapyMode == SleepTherapyMode.HRV_BOOST) {
                            Icons.Default.Spa
                        } else {
                            Icons.Default.AutoAwesome
                        },
                        contentDescription = "Sleep Summary",
                        tint = accentColor,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Sleep Session Insights",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFF8FAFC)
                    )
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Therapy Mode + Protocol + Experiment Pills
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SummaryBadgePill(
                        text = summary.protocolLabel ?: summary.therapyMode.displayName,
                        color = accentColor
                    )
                    if (!summary.experimentArmLabel.isNullOrBlank()) {
                        SummaryBadgePill(
                            text = summary.experimentArmLabel,
                            color = Color(0xFF38BDF8)
                        )
                    }
                    if (summary.remShieldProtectedSeconds > 0L) {
                        val remMins = (summary.remShieldProtectedSeconds / 60L).coerceAtLeast(1L)
                        SummaryBadgePill(
                            text = "REM Protected • ${remMins}m",
                            color = Color(0xFFA78BFA)
                        )
                    }
                    if (summary.tmrCuesDelivered > 0) {
                        SummaryBadgePill(
                            text = "TMR • ${summary.tmrCuesDelivered} cues",
                            color = Color(0xFF22D3EE)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                val hours = summary.durationSeconds / 3600
                val mins = (summary.durationSeconds % 3600) / 60
                val secs = summary.durationSeconds % 60
                val durationStr = if (hours > 0) "${hours}h ${mins}m" else "${mins}m ${secs}s"

                Text(
                    text = "Total Sleep Entrainment: $durationStr",
                    style = MaterialTheme.typography.bodyMedium.copy(color = Color(0xFF94A3B8))
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Vitals Row Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF131826))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("AVG HR", style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFF64748B)))
                            Text(
                                "${summary.avgHeartRate} BPM",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = Color(0xFFF1F5F9),
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("MIN HR", style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFF64748B)))
                            Text(
                                "${summary.minHeartRate} BPM",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = Color(0xFF38BDF8),
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("AVG HRV", style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFF64748B)))
                            Text(
                                "${summary.avgHrvRmssd.toInt()} ms",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = Color(0xFF34D399),
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Sleep Stage Distribution Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF131826))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Sleep Stage Architecture",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = Color(0xFFCBD5E1),
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        StageProgressRow(
                            label = "Deep Sleep (Slow-Wave)",
                            percent = summary.deepSleepPercent,
                            color = Color(0xFF818CF8)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        StageProgressRow(
                            label = "Light Sleep (Settling)",
                            percent = summary.lightSleepPercent,
                            color = Color(0xFF38BDF8)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        StageProgressRow(
                            label = "REM Dream State",
                            percent = summary.remSleepPercent,
                            color = Color(0xFF34D399)
                        )
                    }
                }

                if (summary.wakeUpTrigger.isNotBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = summary.wakeUpTrigger,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = Color(0xFFF59E0B),
                            textAlign = TextAlign.Center
                        )
                    )
                }

                if (summary.savedToHistory) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Saved locally to Sleep Trends & Lab",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = Color(0xFF34D399),
                            fontSize = 11.sp
                        )
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("dismiss_summary_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (summary.therapyMode == SleepTherapyMode.HRV_BOOST) {
                            Color(0xFF10B981)
                        } else {
                            Color(0xFF2563EB)
                        },
                        contentColor = if (summary.therapyMode == SleepTherapyMode.HRV_BOOST) {
                            Color(0xFF042F2E)
                        } else {
                            Color.White
                        }
                    )
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Done", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun SummaryBadgePill(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(color.copy(alpha = 0.16f))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                color = color,
                fontWeight = FontWeight.Bold
            )
        )
    }
}

@Composable
private fun StageProgressRow(
    label: String,
    percent: Int,
    color: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall.copy(color = color))
        Text(
            "$percent%",
            style = MaterialTheme.typography.bodySmall.copy(
                color = Color(0xFFF8FAFC),
                fontWeight = FontWeight.Bold
            )
        )
    }
    Spacer(modifier = Modifier.height(4.dp))
    LinearProgressIndicator(
        progress = { (percent / 100f).coerceIn(0f, 1f) },
        color = color,
        trackColor = Color(0xFF1E293B),
        modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(3.dp))
    )
}
