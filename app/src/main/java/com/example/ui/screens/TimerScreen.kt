package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.TimerMode
import com.example.ui.TimerUiState
import com.example.ui.components.LivePulseDot
import com.example.ui.components.SmoothResizeCard
import com.example.ui.components.StudioEyebrow
import com.example.ui.motion.LocalReducedMotion
import com.example.ui.motion.MotionTokens
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StudioTheme
import kotlin.math.cos
import kotlin.math.sin

private val TimerPresets = listOf(
    "1m" to 60_000L,
    "5m" to 5 * 60_000L,
    "15m" to 15 * 60_000L,
    "25m" to 25 * 60_000L,
    "45m" to 45 * 60_000L
)

@Composable
fun TimerScreen(
    state: TimerUiState,
    onSelectMode: (TimerMode) -> Unit,
    onSelectPreset: (Long) -> Unit,
    onToggleCountdown: () -> Unit,
    onResetCountdown: () -> Unit,
    onToggleStopwatch: () -> Unit,
    onRecordLap: () -> Unit,
    onResetStopwatch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val studioColors = StudioTheme.colors
    val reducedMotion = LocalReducedMotion.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 640.dp)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header + segmented pill switch
        Column(modifier = Modifier.fillMaxWidth()) {
            StudioEyebrow(text = "CHRONO")
            Text(
                text = stringResource(R.string.tool_timer_title),
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(12.dp))
            SegmentedModeToggle(
                options = listOf(
                    TimerMode.COUNTDOWN to stringResource(R.string.timer_mode_countdown),
                    TimerMode.STOPWATCH to stringResource(R.string.timer_mode_stopwatch)
                ),
                selected = state.mode,
                onSelect = onSelectMode
            )
        }

        AnimatedContent(
            targetState = state.mode,
            transitionSpec = { MotionTokens.softSwapTransform(reducedMotion) },
            label = "timer_mode_content",
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) { mode ->
            when (mode) {
                TimerMode.COUNTDOWN -> CountdownContent(
                    state = state,
                    onSelectPreset = onSelectPreset,
                    onToggle = onToggleCountdown,
                    onReset = onResetCountdown
                )
                TimerMode.STOPWATCH -> StopwatchContent(
                    state = state,
                    onToggle = onToggleStopwatch,
                    onLap = onRecordLap,
                    onReset = onResetStopwatch
                )
            }
        }
    }
}

@Composable
private fun CountdownContent(
    state: TimerUiState,
    onSelectPreset: (Long) -> Unit,
    onToggle: () -> Unit,
    onReset: () -> Unit
) {
    val studioColors = StudioTheme.colors
    val animatedProgress by animateFloatAsState(
        targetValue = state.progress,
        animationSpec = tween(durationMillis = 120),
        label = "timer_ring_progress"
    )

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Presets row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
        ) {
            TimerPresets.forEach { (label, ms) ->
                val selected = state.totalDurationMillis == ms && !state.isTimerRunning
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .testTag("timer_preset_$label")
                        .border(
                            1.dp,
                            if (selected) studioColors.brass else studioColors.glassBorder,
                            RoundedCornerShape(14.dp)
                        )
                        .clickable { onSelectPreset(ms) }
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                        color = if (selected) studioColors.brass else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                }
            }
        }

        // Precision Brass/Cobalt Dial Ring
        Box(
            modifier = Modifier.size(260.dp),
            contentAlignment = Alignment.Center
        ) {
            val trackColor = studioColors.glassBorder
            val activePrimary = if (state.isTimerFinished) studioColors.sage else studioColors.brass
            val activeSecondary = MaterialTheme.colorScheme.primary
            val tickColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)

            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 10.dp.toPx()
                val inset = 22.dp.toPx()
                val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                val center = Offset(size.width / 2f, size.height / 2f)
                val tickOuter = size.minDimension / 2f - 4.dp.toPx()

                // 60 hairline drafting dial ticks
                for (i in 0 until 60) {
                    val angleRad = Math.toRadians((i * 6 - 90).toDouble())
                    val isMajor = i % 5 == 0
                    val tickInner = tickOuter - if (isMajor) 9.dp.toPx() else 4.dp.toPx()
                    drawLine(
                        color = if (isMajor) tickColor.copy(alpha = 0.5f) else tickColor,
                        start = Offset(
                            center.x + (cos(angleRad) * tickInner).toFloat(),
                            center.y + (sin(angleRad) * tickInner).toFloat()
                        ),
                        end = Offset(
                            center.x + (cos(angleRad) * tickOuter).toFloat(),
                            center.y + (sin(angleRad) * tickOuter).toFloat()
                        ),
                        strokeWidth = if (isMajor) 1.5.dp.toPx() else 1.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Background ring track
                drawArc(
                    color = trackColor,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )

                // Active luminous progress sweep
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(activeSecondary, activePrimary, activeSecondary)
                    ),
                    startAngle = -90f,
                    sweepAngle = 360f * animatedProgress,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LivePulseDot(
                        color = if (state.isTimerFinished) studioColors.sage else studioColors.brass,
                        active = state.isTimerRunning,
                        modifier = Modifier.size(10.dp)
                    )
                    StudioEyebrow(
                        text = when {
                            state.isTimerFinished -> stringResource(R.string.timer_done)
                            state.isTimerRunning -> "RUNNING"
                            else -> "READY"
                        },
                        color = if (state.isTimerFinished) studioColors.sage else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = formatCountdownDisplay(state.remainingMillis),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontFamily = MonoFontFamily,
                        fontSize = 46.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.testTag("timer_display_text")
                )
            }
        }

        // Controls
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier.padding(bottom = 12.dp)
        ) {
            IconButton(
                onClick = onReset,
                modifier = Modifier
                    .testTag("timer_reset_button")
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, studioColors.glassBorder, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = stringResource(R.string.timer_reset),
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }

            Surface(
                shape = CircleShape,
                color = if (state.isTimerRunning) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                modifier = Modifier
                    .testTag("timer_toggle_button")
                    .size(76.dp)
                    .clickable(onClick = onToggle)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (state.isTimerRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (state.isTimerRunning) {
                            stringResource(R.string.timer_pause)
                        } else {
                            stringResource(R.string.timer_start)
                        },
                        tint = if (state.isTimerRunning) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondary,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.size(56.dp))
        }
    }
}

@Composable
private fun StopwatchContent(
    state: TimerUiState,
    onToggle: () -> Unit,
    onLap: () -> Unit,
    onReset: () -> Unit
) {
    val studioColors = StudioTheme.colors
    val fastestSplit = state.laps.minByOrNull { it.splitMillis }?.splitMillis
    val slowestSplit = if (state.laps.size > 1) state.laps.maxByOrNull { it.splitMillis }?.splitMillis else null

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Stopwatch readout
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, studioColors.glassBorder, RoundedCornerShape(26.dp))
                .padding(vertical = 32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LivePulseDot(
                        color = studioColors.sage,
                        active = state.isStopwatchRunning,
                        modifier = Modifier.size(10.dp)
                    )
                    StudioEyebrow(text = if (state.isStopwatchRunning) "TIMING" else "STANDBY")
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = formatStopwatchDisplay(state.elapsedStopwatchMillis),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontFamily = MonoFontFamily,
                        fontSize = 44.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.testTag("stopwatch_display_text")
                )
            }
        }

        // Action controls
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            IconButton(
                onClick = onReset,
                modifier = Modifier
                    .testTag("stopwatch_reset_button")
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, studioColors.glassBorder, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = stringResource(R.string.timer_reset),
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }

            Surface(
                shape = CircleShape,
                color = if (state.isStopwatchRunning) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                modifier = Modifier
                    .testTag("stopwatch_toggle_button")
                    .size(72.dp)
                    .clickable(onClick = onToggle)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (state.isStopwatchRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (state.isStopwatchRunning) {
                            stringResource(R.string.timer_pause)
                        } else {
                            stringResource(R.string.timer_start)
                        },
                        tint = if (state.isStopwatchRunning) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondary,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }

            IconButton(
                onClick = onLap,
                modifier = Modifier
                    .testTag("stopwatch_lap_button")
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, studioColors.glassBorder, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Flag,
                    contentDescription = stringResource(R.string.timer_lap),
                    tint = studioColors.brass
                )
            }
        }

        // Laps list
        SmoothResizeCard(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                StudioEyebrow(text = stringResource(R.string.timer_laps_title))
                Spacer(modifier = Modifier.height(8.dp))
                if (state.laps.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.timer_no_laps),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(contentPadding = PaddingValues(vertical = 4.dp)) {
                        items(state.laps, key = { it.index }) { lap ->
                            val isFastest = state.laps.size > 1 && lap.splitMillis == fastestSplit
                            val isSlowest = state.laps.size > 1 && lap.splitMillis == slowestSplit
                            val splitColor = when {
                                isFastest -> studioColors.sage
                                isSlowest -> studioColors.rose
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "#${lap.index.toString().padStart(2, '0')}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "+${formatStopwatchDisplay(lap.splitMillis)}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                                    color = splitColor
                                )
                                Text(
                                    text = formatStopwatchDisplay(lap.totalMillis),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = MonoFontFamily,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            HorizontalDivider(color = studioColors.glassBorder, thickness = 1.dp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun <T> SegmentedModeToggle(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val studioColors = StudioTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, studioColors.glassBorder, RoundedCornerShape(16.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEach { (value, label) ->
            val isActive = value == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .testTag("segment_${label.lowercase()}")
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isActive) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                    .clickable { onSelect(value) }
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun formatCountdownDisplay(millis: Long): String {
    val totalSeconds = ((millis + 999L) / 1000L).coerceAtLeast(0L)
    val mins = totalSeconds / 60L
    val secs = totalSeconds % 60L
    return "%02d:%02d".format(mins, secs)
}

private fun formatStopwatchDisplay(millis: Long): String {
    val totalCentis = (millis / 10L).coerceAtLeast(0L)
    val centis = totalCentis % 100L
    val totalSecs = totalCentis / 100L
    val secs = totalSecs % 60L
    val mins = totalSecs / 60L
    return "%02d:%02d.%02d".format(mins, secs, centis)
}
