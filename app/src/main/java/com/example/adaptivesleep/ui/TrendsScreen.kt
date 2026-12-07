package com.example.adaptivesleep.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.adaptivesleep.data.local.SleepSessionEntity
import com.example.adaptivesleep.data.model.BedtimeConfounder
import com.example.adaptivesleep.data.model.HrvBoostProtocol
import com.example.adaptivesleep.data.model.SleepTherapyMode
import com.example.adaptivesleep.data.model.TransducerType
import com.example.adaptivesleep.data.model.TrendsModeFilter
import com.example.adaptivesleep.data.model.TrendsTimeframe
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.abs

@Composable
fun TrendsScreen(
    trendsState: TrendsUiState,
    onSelectTimeframe: (TrendsTimeframe) -> Unit,
    onSelectModeFilter: (TrendsModeFilter) -> Unit,
    onToggleCleanNightsOnly: (Boolean) -> Unit,
    onDeleteSession: (Long) -> Unit,
    onStartSessionClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var sessionToDelete by remember { mutableStateOf<SleepSessionEntity?>(null) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("trends_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Timeframe & Therapy Mode Filter Controls
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TrendsTimeframe.entries.forEach { tf ->
                        FilterChip(
                            selected = trendsState.timeframe == tf,
                            onClick = { onSelectTimeframe(tf) },
                            label = { Text(tf.label, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFF2563EB),
                                selectedLabelColor = Color.White,
                                containerColor = Color(0xFF131826),
                                labelColor = Color(0xFF94A3B8)
                            ),
                            modifier = Modifier.testTag("trends_timeframe_${tf.name.lowercase()}")
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TrendsModeFilter.entries.forEach { mf ->
                        val selectedBg = when (mf) {
                            TrendsModeFilter.HRV_BOOST -> Color(0xFF10B981)
                            TrendsModeFilter.ADAPTIVE -> Color(0xFF818CF8)
                            TrendsModeFilter.ALL -> Color(0xFF334155)
                        }
                        FilterChip(
                            selected = trendsState.modeFilter == mf,
                            onClick = { onSelectModeFilter(mf) },
                            label = { Text(mf.label, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = selectedBg,
                                selectedLabelColor = if (mf == TrendsModeFilter.ALL) Color.White else Color(0xFF042F2E),
                                containerColor = Color(0xFF131826),
                                labelColor = Color(0xFF94A3B8)
                            ),
                            modifier = Modifier.testTag("trends_mode_${mf.name.lowercase()}")
                        )
                    }
                }

                // Clean Nights Only confounder filter toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = trendsState.cleanNightsOnly,
                        onClick = { onToggleCleanNightsOnly(!trendsState.cleanNightsOnly) },
                        label = {
                            Text(
                                text = if (trendsState.cleanNightsOnly) "Clean Nights Only (Active)" else "Clean Nights Only",
                                fontSize = 12.sp
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFF38BDF8),
                            selectedLabelColor = Color(0xFF0F172A),
                            containerColor = Color(0xFF131826),
                            labelColor = Color(0xFF94A3B8)
                        ),
                        modifier = Modifier.testTag("trends_clean_nights_chip")
                    )
                    Text(
                        text = "Excludes alcohol, caffeine & late-meal nights",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = Color(0xFF64748B),
                            fontSize = 11.sp
                        )
                    )
                }
            }
        }

        // Empty State when no sessions match filter or database is empty
        if (trendsState.sessions.isEmpty()) {
            val impact = trendsState.cognitiveImpact
            if (impact.completedChecksCount > 0 || impact.insightsCapturedCount > 0 || impact.totalRemProtectedMinutes > 0) {
                item {
                    CognitiveAndRemShieldImpactCard(impact = impact)
                }
            }
            item {
                TrendsEmptyStateCard(
                    hasAnyStoredSessions = trendsState.totalStoredSessions > 0,
                    onStartSessionClick = onStartSessionClick,
                    onResetFilters = {
                        onSelectTimeframe(TrendsTimeframe.ALL_TIME)
                        onSelectModeFilter(TrendsModeFilter.ALL)
                        onToggleCleanNightsOnly(false)
                    }
                )
            }
            return@LazyColumn
        }

        // 2. Hero KPI Summary Row
        item {
            TrendsKpiStrip(trendsState = trendsState)
        }

        // 2a. Cognitive Lab & REM-Shield Impact Summary
        item {
            CognitiveAndRemShieldImpactCard(impact = trendsState.cognitiveImpact)
        }

        // 2b. Protocol HRV Leaderboard Card (when 2+ protocols or any HRV Boost protocol logged)
        if (trendsState.protocolLeaderboard.isNotEmpty()) {
            item {
                ProtocolLeaderboardCard(leaderboard = trendsState.protocolLeaderboard)
            }
        }

        // 3. HRV Boost vs Adaptive Comparison Banner (shown when both modes have sessions)
        if (trendsState.hrvBoostDeltaMs != null &&
            trendsState.hrvBoostAvgRmssd != null &&
            trendsState.adaptiveAvgRmssd != null
        ) {
            item {
                HrvBoostComparisonCard(
                    hrvBoostAvg = trendsState.hrvBoostAvgRmssd,
                    adaptiveAvg = trendsState.adaptiveAvgRmssd,
                    deltaMs = trendsState.hrvBoostDeltaMs
                )
            }
        }

        // 4. Nightly HRV Trend Spline Chart (oldest -> newest left-to-right)
        item {
            HrvTrendLineChartCard(sessionsChronological = trendsState.sessions.reversed())
        }

        // 5. Sleep Architecture Stacked Bar Chart
        item {
            SleepStagesBarChartCard(sessionsChronological = trendsState.sessions.take(10).reversed())
        }

        // 6. Past Sessions Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "PAST SLEEP SESSIONS (${trendsState.sessions.size})",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = Color(0xFF64748B),
                        letterSpacing = 1.2.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    text = "Stored locally on device",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = Color(0xFF475569),
                        fontSize = 11.sp
                    )
                )
            }
        }

        // 7. Past Sessions Log
        items(items = trendsState.sessions, key = { it.id }) { session ->
            SessionHistoryCard(
                session = session,
                onDeleteClick = { sessionToDelete = session }
            )
        }

        item {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    // Delete Confirmation Dialog
    sessionToDelete?.let { pending ->
        AlertDialog(
            onDismissRequest = { sessionToDelete = null },
            containerColor = Color(0xFF131826),
            titleContentColor = Color(0xFFF8FAFC),
            textContentColor = Color(0xFF94A3B8),
            title = { Text("Delete Sleep Session?") },
            text = {
                Text("Remove the session recorded on ${formatSessionDate(pending.endTimeMillis)} from local history?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteSession(pending.id)
                        sessionToDelete = null
                    }
                ) {
                    Text("Delete", color = Color(0xFFEF4444), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { sessionToDelete = null }) {
                    Text("Cancel", color = Color(0xFF94A3B8))
                }
            }
        )
    }
}

@Composable
private fun TrendsKpiStrip(trendsState: TrendsUiState) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        KpiTile(
            label = "AVG HRV",
            value = String.format("%.0f ms", trendsState.avgHrvRmssd),
            accent = Color(0xFF34D399),
            modifier = Modifier.weight(1f)
        )
        KpiTile(
            label = "AVG SLEEP",
            value = formatDurationCompact(trendsState.avgDurationSeconds),
            accent = Color(0xFF38BDF8),
            modifier = Modifier.weight(1f)
        )
        KpiTile(
            label = "DEEP SLEEP",
            value = "${trendsState.avgDeepSleepPercent}%",
            accent = Color(0xFF818CF8),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun KpiTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF131826)),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.3f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = Color(0xFF64748B),
                    letterSpacing = 1.sp,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp
                )
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    color = accent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp
                )
            )
        }
    }
}

@Composable
private fun HrvBoostComparisonCard(
    hrvBoostAvg: Double,
    adaptiveAvg: Double,
    deltaMs: Double
) {
    val isPositive = deltaMs >= 0.0
    val deltaColor = if (isPositive) Color(0xFF34D399) else Color(0xFFFBBF24)
    val sign = if (isPositive) "+" else ""

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0C1A1B)),
        border = BorderStroke(1.dp, deltaColor.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.Spa,
                    contentDescription = "HRV Boost Comparison",
                    tint = deltaColor,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "HRV Boost vs. Adaptive",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = Color(0xFFF8FAFC),
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                    Text(
                        text = String.format(
                            "HRV Boost avg %.0f ms  •  Adaptive avg %.0f ms",
                            hrvBoostAvg,
                            adaptiveAvg
                        ),
                        style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF94A3B8))
                    )
                }
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(deltaColor.copy(alpha = 0.16f))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = String.format("%s%.1f ms", sign, deltaMs),
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = deltaColor,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }
    }
}

@Composable
private fun HrvTrendLineChartCard(sessionsChronological: List<SleepSessionEntity>) {
    var selectedIndex by remember(sessionsChronological) {
        mutableStateOf(sessionsChronological.lastIndex.coerceAtLeast(0))
    }
    val selectedSession = sessionsChronological.getOrNull(selectedIndex)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hrv_trend_chart_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF131826)),
        border = BorderStroke(1.dp, Color(0xFF1E293B))
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "NIGHTLY HRV TREND (RMSSD)",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = Color(0xFF64748B),
                            letterSpacing = 1.1.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    if (selectedSession != null) {
                        val modeLabel = if (selectedSession.therapyMode == SleepTherapyMode.HRV_BOOST.name) {
                            "HRV Boost"
                        } else {
                            "Adaptive"
                        }
                        Text(
                            text = String.format(
                                "%.0f ms • %s • %s",
                                selectedSession.avgHrvRmssd,
                                formatShortDate(selectedSession.endTimeMillis),
                                modeLabel
                            ),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = Color(0xFF34D399),
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
                Text(
                    text = "Tap points",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = Color(0xFF475569),
                        fontSize = 10.sp
                    )
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            val minHrv = (sessionsChronological.minOfOrNull { it.avgHrvRmssd } ?: 20.0) - 8.0
            val maxHrv = (sessionsChronological.maxOfOrNull { it.avgHrvRmssd } ?: 80.0) + 8.0
            val range = (maxHrv - minHrv).coerceAtLeast(15.0)
            val meanHrv = sessionsChronological.map { it.avgHrvRmssd }.average()

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(155.dp)
                    .pointerInput(sessionsChronological) {
                        detectTapGestures { offset ->
                            if (sessionsChronological.isEmpty()) return@detectTapGestures
                            val paddingX = 20.dp.toPx()
                            val usableW = (size.width - paddingX * 2).coerceAtLeast(1f)
                            val count = sessionsChronological.size
                            val closest = (0 until count).minByOrNull { idx ->
                                val x = if (count == 1) {
                                    size.width / 2f
                                } else {
                                    paddingX + (usableW * idx / (count - 1).toFloat())
                                }
                                abs(offset.x - x)
                            }
                            if (closest != null) selectedIndex = closest
                        }
                    }
            ) {
                val padX = 20.dp.toPx()
                val padTop = 14.dp.toPx()
                val padBottom = 18.dp.toPx()
                val usableW = (size.width - padX * 2).coerceAtLeast(1f)
                val usableH = (size.height - padTop - padBottom).coerceAtLeast(1f)

                // Dashed baseline average line
                val meanNorm = ((meanHrv - minHrv) / range).toFloat().coerceIn(0f, 1f)
                val meanY = padTop + usableH * (1f - meanNorm)
                drawLine(
                    color = Color(0xFF334155),
                    start = Offset(padX, meanY),
                    end = Offset(size.width - padX, meanY),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                )

                val points = sessionsChronological.mapIndexed { idx, s ->
                    val x = if (sessionsChronological.size == 1) {
                        size.width / 2f
                    } else {
                        padX + (usableW * idx / (sessionsChronological.size - 1).toFloat())
                    }
                    val norm = ((s.avgHrvRmssd - minHrv) / range).toFloat().coerceIn(0f, 1f)
                    val y = padTop + usableH * (1f - norm)
                    Offset(x, y)
                }

                if (points.size >= 2) {
                    val linePath = Path().apply {
                        moveTo(points.first().x, points.first().y)
                        for (i in 1 until points.size) {
                            val prev = points[i - 1]
                            val curr = points[i]
                            val midX = (prev.x + curr.x) / 2f
                            cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                        }
                    }

                    val fillPath = Path().apply {
                        addPath(linePath)
                        lineTo(points.last().x, size.height - padBottom)
                        lineTo(points.first().x, size.height - padBottom)
                        close()
                    }

                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF34D399).copy(alpha = 0.28f),
                                Color.Transparent
                            ),
                            startY = padTop,
                            endY = size.height - padBottom
                        )
                    )

                    drawPath(
                        path = linePath,
                        color = Color(0xFF34D399),
                        style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                // Draw data points colored by therapy mode
                points.forEachIndexed { idx, pt ->
                    val isHrvBoost = sessionsChronological[idx].therapyMode == SleepTherapyMode.HRV_BOOST.name
                    val dotColor = if (isHrvBoost) Color(0xFF34D399) else Color(0xFF818CF8)
                    val isSelected = idx == selectedIndex

                    if (isSelected) {
                        drawCircle(
                            color = dotColor.copy(alpha = 0.25f),
                            radius = 10.dp.toPx(),
                            center = pt
                        )
                    }
                    drawCircle(
                        color = Color(0xFF08090C),
                        radius = if (isSelected) 6.dp.toPx() else 4.5.dp.toPx(),
                        center = pt
                    )
                    drawCircle(
                        color = dotColor,
                        radius = if (isSelected) 4.5.dp.toPx() else 3.2.dp.toPx(),
                        center = pt
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendDot(color = Color(0xFF34D399), label = "HRV Boost")
                LegendDot(color = Color(0xFF818CF8), label = "Adaptive Sleep")
                Text(
                    text = String.format("Avg: %.0f ms", meanHrv),
                    style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFF64748B))
                )
            }
        }
    }
}

@Composable
private fun SleepStagesBarChartCard(sessionsChronological: List<SleepSessionEntity>) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sleep_stages_chart_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF131826)),
        border = BorderStroke(1.dp, Color(0xFF1E293B))
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = "SLEEP STAGE ARCHITECTURE",
                style = MaterialTheme.typography.labelSmall.copy(
                    color = Color(0xFF64748B),
                    letterSpacing = 1.1.sp,
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(modifier = Modifier.height(14.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
            ) {
                val count = sessionsChronological.size.coerceAtLeast(1)
                val slotWidth = size.width / count.toFloat()
                val barWidth = (slotWidth * 0.56f).coerceIn(10.dp.toPx(), 28.dp.toPx())
                val chartHeight = size.height - 6.dp.toPx()

                sessionsChronological.forEachIndexed { idx, session ->
                    val centerX = slotWidth * idx + slotWidth / 2f
                    val left = centerX - barWidth / 2f
                    val total = (session.deepSleepPercent + session.lightSleepPercent +
                        session.remSleepPercent + session.awakePercent).coerceAtLeast(1).toFloat()

                    val segments = listOf(
                        session.deepSleepPercent / total to Color(0xFF818CF8),
                        session.lightSleepPercent / total to Color(0xFF38BDF8),
                        session.remSleepPercent / total to Color(0xFF34D399),
                        session.awakePercent / total to Color(0xFFFBBF24)
                    )

                    var currentBottom = chartHeight
                    segments.forEach { (fraction, color) ->
                        val segHeight = chartHeight * fraction
                        if (segHeight > 1f) {
                            drawRoundRect(
                                color = color,
                                topLeft = Offset(left, currentBottom - segHeight),
                                size = Size(barWidth, segHeight),
                                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                            )
                            currentBottom -= segHeight
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                LegendDot(color = Color(0xFF818CF8), label = "Deep")
                LegendDot(color = Color(0xFF38BDF8), label = "Light")
                LegendDot(color = Color(0xFF34D399), label = "REM")
                LegendDot(color = Color(0xFFFBBF24), label = "Awake")
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(color, CircleShape)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFF94A3B8))
        )
    }
}

@Composable
private fun SessionHistoryCard(
    session: SleepSessionEntity,
    onDeleteClick: () -> Unit
) {
    val isHrvBoost = session.therapyMode == SleepTherapyMode.HRV_BOOST.name
    val modeColor = if (isHrvBoost) Color(0xFF34D399) else Color(0xFF818CF8)
    val modeLabel = if (isHrvBoost) "HRV Boost" else "Adaptive"

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("session_history_card_${session.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF131826)),
        border = BorderStroke(1.dp, Color(0xFF1E293B))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    val resolvedProtocol = HrvBoostProtocol.fromStoredKey(session.hrvProtocol)
                    val displayModeBadge = resolvedProtocol?.shortLabel ?: modeLabel
                    val transducerBadge = when (session.outputTransducer) {
                        TransducerType.HEADPHONES.name -> "Earbuds"
                        TransducerType.OPEN_SPEAKERS.name -> "Speaker"
                        else -> null
                    }
                    val confounders = BedtimeConfounder.decodeSet(session.confounderTags)

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = formatSessionDate(session.endTimeMillis),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = Color(0xFFF8FAFC),
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(modeColor.copy(alpha = 0.16f))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = displayModeBadge,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = modeColor,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                )
                            )
                        }
                        if (transducerBadge != null) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF1E293B))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = transducerBadge,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = Color(0xFF94A3B8),
                                        fontSize = 10.sp
                                    )
                                )
                            }
                        }
                        if (!session.experimentArm.isNullOrBlank()) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF38BDF8).copy(alpha = 0.16f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "Arm ${session.experimentArm}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = Color(0xFF38BDF8),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp
                                    )
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Duration: ${formatDurationCompact(session.durationSeconds)}  •  Avg HR ${session.avgHeartRateBpm} bpm (Min ${session.minHeartRateBpm})",
                        style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF94A3B8))
                    )
                    if (confounders.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Factors: ${confounders.joinToString(" • ") { it.shortLabel }}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = Color(0xFFFDA4AF),
                                fontSize = 10.sp
                            )
                        )
                    }
                }

                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier.testTag("delete_session_${session.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Delete sleep session",
                        tint = Color(0xFF64748B)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = String.format("Avg HRV: %.0f ms  (Peak %.0f ms)", session.avgHrvRmssd, session.peakHrvRmssd),
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = Color(0xFF34D399),
                        fontWeight = FontWeight.SemiBold
                    )
                )
                Text(
                    text = "D ${session.deepSleepPercent}% • L ${session.lightSleepPercent}% • R ${session.remSleepPercent}%",
                    style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFF94A3B8))
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Mini horizontal stacked stage bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0xFF1E293B))
            ) {
                if (session.deepSleepPercent > 0) {
                    Box(
                        modifier = Modifier
                            .weight(session.deepSleepPercent.toFloat())
                            .height(6.dp)
                            .background(Color(0xFF818CF8))
                    )
                }
                if (session.lightSleepPercent > 0) {
                    Box(
                        modifier = Modifier
                            .weight(session.lightSleepPercent.toFloat())
                            .height(6.dp)
                            .background(Color(0xFF38BDF8))
                    )
                }
                if (session.remSleepPercent > 0) {
                    Box(
                        modifier = Modifier
                            .weight(session.remSleepPercent.toFloat())
                            .height(6.dp)
                            .background(Color(0xFF34D399))
                    )
                }
                if (session.awakePercent > 0) {
                    Box(
                        modifier = Modifier
                            .weight(session.awakePercent.toFloat())
                            .height(6.dp)
                            .background(Color(0xFFFBBF24))
                    )
                }
            }
        }
    }
}

@Composable
private fun TrendsEmptyStateCard(
    hasAnyStoredSessions: Boolean,
    onStartSessionClick: () -> Unit,
    onResetFilters: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("trends_empty_state"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF131826)),
        border = BorderStroke(1.dp, Color(0xFF1E293B))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .background(Color(0xFF34D399).copy(alpha = 0.14f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Insights,
                    contentDescription = "No Sleep Trends Yet",
                    tint = Color(0xFF34D399),
                    modifier = Modifier.size(32.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = if (hasAnyStoredSessions) {
                    "No Sessions Match This Filter"
                } else {
                    "Your Sleep & HRV Trends Await"
                },
                style = MaterialTheme.typography.titleMedium.copy(
                    color = Color(0xFFF8FAFC),
                    fontWeight = FontWeight.Bold
                ),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = if (hasAnyStoredSessions) {
                    "Try widening the timeframe or switching back to All Modes to see your stored sessions."
                } else {
                    "Completed Adaptive Sleep and HRV Boost sessions are saved automatically on your device so you can track nightly RMSSD HRV and deep sleep trends."
                },
                style = MaterialTheme.typography.bodySmall.copy(
                    color = Color(0xFF94A3B8),
                    lineHeight = 19.sp
                ),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = if (hasAnyStoredSessions) onResetFilters else onStartSessionClick,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF10B981),
                    contentColor = Color(0xFF042F2E)
                ),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("trends_empty_cta_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Bedtime,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (hasAnyStoredSessions) "Show All Sessions" else "Go to Nightstand",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

private fun formatDurationCompact(seconds: Long): String {
    val hours = seconds / 3600
    val mins = (seconds % 3600) / 60
    val secs = seconds % 60
    return when {
        hours > 0 -> "${hours}h ${mins}m"
        mins > 0 -> "${mins}m"
        else -> "${secs}s"
    }
}

private fun formatSessionDate(millis: Long): String {
    return DateTimeFormatter.ofPattern("EEE, MMM d • h:mm a")
        .withZone(ZoneId.systemDefault())
        .format(Instant.ofEpochMilli(millis))
}

private fun formatShortDate(millis: Long): String {
    return DateTimeFormatter.ofPattern("MMM d")
        .withZone(ZoneId.systemDefault())
        .format(Instant.ofEpochMilli(millis))
}

@Composable
private fun ProtocolLeaderboardCard(
    leaderboard: List<ProtocolPerformanceSummary>
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("protocol_leaderboard_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF131826)),
        border = BorderStroke(1.dp, Color(0xFF1E293B))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "PROTOCOL HRV LEADERBOARD",
                style = MaterialTheme.typography.labelSmall.copy(
                    color = Color(0xFF38BDF8),
                    letterSpacing = 1.1.sp,
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Personal overnight RMSSD ranked by acoustic protocol",
                style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF94A3B8))
            )
            Spacer(modifier = Modifier.height(12.dp))

            leaderboard.forEachIndexed { idx, row ->
                val accent = when (row.protocolKey) {
                    HrvBoostProtocol.SWA_PINK_PULSES.name -> Color(0xFF38BDF8)
                    HrvBoostProtocol.CARDIAC_DECEL_SWA.name -> Color(0xFFF59E0B)
                    HrvBoostProtocol.THETA_DELTA_CLASSIC.name -> Color(0xFF34D399)
                    else -> Color(0xFF818CF8)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${idx + 1}. ${row.displayName}",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = Color(0xFFF8FAFC),
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                        val cleanSuffix = row.cleanAvgHrvRmssd?.let {
                            String.format(" • Clean: %.0f ms (%d)", it, row.cleanSessionCount)
                        } ?: ""
                        Text(
                            text = "${row.sessionCount} night${if (row.sessionCount == 1) "" else "s"} • Deep ${row.avgDeepSleepPercent}%$cleanSuffix",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = Color(0xFF64748B),
                                fontSize = 11.sp
                            )
                        )
                    }
                    Text(
                        text = String.format("%.1f ms", row.avgHrvRmssd),
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = accent,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun CognitiveAndRemShieldImpactCard(
    impact: CognitiveImpactSummary
) {
    val violet = Color(0xFFA78BFA)
    val emerald = Color(0xFF34D399)
    val cyan = Color(0xFF22D3EE)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("trends_cognitive_impact_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF101324)),
        border = BorderStroke(1.dp, violet.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Shield,
                    contentDescription = "REM-Shield and Cognitive Impact",
                    tint = violet,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "REM-SHIELD & COGNITIVE IMPACT",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = violet,
                        letterSpacing = 1.1.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "REM PROTECTED",
                        style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFF64748B), fontSize = 10.sp)
                    )
                    Text(
                        text = "${impact.totalRemProtectedMinutes}m",
                        style = MaterialTheme.typography.titleLarge.copy(
                            color = violet,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }

                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "FLUID SCORE",
                        style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFF64748B), fontSize = 10.sp)
                    )
                    Text(
                        text = impact.avgFluidReadinessScore?.let { "$it/100" } ?: "--",
                        style = MaterialTheme.typography.titleLarge.copy(
                            color = emerald,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }

                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "TMR LIFT",
                        style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFF64748B), fontSize = 10.sp)
                    )
                    val liftLabel = impact.avgTmrRetentionLiftPercent?.let {
                        if (it >= 0) "+$it%" else "$it%"
                    } ?: "--"
                    Text(
                        text = liftLabel,
                        style = MaterialTheme.typography.titleLarge.copy(
                            color = cyan,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Psychology,
                    contentDescription = null,
                    tint = Color(0xFF64748B),
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "${impact.totalTmrCuesDelivered} NREM cues delivered • ${impact.completedChecksCount} morning checks • ${impact.insightsCapturedCount} N1 insights",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = Color(0xFF94A3B8),
                        fontSize = 11.sp
                    )
                )
            }
        }
    }
}


