package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.CalcUiState
import com.example.ui.ConverterUiState
import com.example.ui.GeneratorUiState
import com.example.ui.ScratchUiState
import com.example.ui.TimerUiState
import com.example.ui.components.LivePulseDot
import com.example.ui.components.ShinyText
import com.example.ui.components.SpotlightBentoCard
import com.example.ui.components.StaggeredEntrance
import com.example.ui.components.StudioEyebrow
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StudioTheme

@Composable
fun HubScreen(
    calcState: CalcUiState,
    converterState: ConverterUiState,
    timerState: TimerUiState,
    scratchState: ScratchUiState,
    genState: GeneratorUiState,
    showImportNotice: Boolean,
    onDismissImportNotice: () -> Unit,
    onOpenSettings: () -> Unit,
    onNavigateCalc: () -> Unit,
    onNavigateConvert: () -> Unit,
    onNavigateTimer: () -> Unit,
    onNavigateScratch: () -> Unit,
    onNavigateGen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val studioColors = StudioTheme.colors

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 840.dp),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Editorial top bar — clean, restrained, no clutter
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    StudioEyebrow(
                        text = stringResource(R.string.hero_eyebrow),
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.tagline),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .testTag("settings_button")
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, studioColors.glassBorder, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Tune,
                        contentDescription = stringResource(R.string.cd_settings),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Architectural Hero Banner with ShinyText sweep
        item {
            StaggeredEntrance(delayMillis = 0) {
                SpotlightBentoCard(
                    cornerRadius = 26.dp,
                    borderBeamActive = true,
                    onClick = onNavigateTimer,
                    testTag = "hero_banner_card",
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                    ) {
                        val previewPainter = if (LocalInspectionMode.current) {
                            painterResource(R.drawable.img_hero_banner)
                        } else {
                            null
                        }
                        AsyncImage(
                            model = R.drawable.img_hero_banner,
                            contentDescription = stringResource(R.string.cd_hero_art),
                            placeholder = previewPainter,
                            error = previewPainter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        // Directional editorial scrim so left typography reads effortlessly
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            studioColors.heroScrimStart,
                                            studioColors.heroScrimStart.copy(alpha = 0.65f),
                                            studioColors.heroScrimEnd
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(22.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                LivePulseDot(
                                    color = if (timerState.isTimerRunning || timerState.isStopwatchRunning) {
                                        studioColors.sage
                                    } else {
                                        studioColors.brass
                                    },
                                    active = timerState.isTimerRunning || timerState.isStopwatchRunning,
                                    modifier = Modifier.size(10.dp)
                                )
                                Text(
                                    text = if (timerState.isTimerRunning) {
                                        "TIMER · ${formatCompactTime(timerState.remainingMillis)}"
                                    } else if (timerState.isStopwatchRunning) {
                                        "WATCH · ${formatCompactTime(timerState.elapsedStopwatchMillis)}"
                                    } else {
                                        "5 UTILITIES READY"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = studioColors.heroInkMuted
                                )
                            }

                            Column(modifier = Modifier.fillMaxWidth(0.72f)) {
                                ShinyText(
                                    text = stringResource(R.string.hero_title),
                                    style = MaterialTheme.typography.displayMedium,
                                    baseColor = studioColors.heroInk,
                                    peakColor = studioColors.shinyPeak
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = stringResource(R.string.hero_subtitle),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = studioColors.heroInkMuted,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Honest, dismissible repository import note
        item {
            AnimatedVisibility(
                visible = showImportNotice,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f),
                            RoundedCornerShape(18.dp)
                        )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            StudioEyebrow(
                                text = stringResource(R.string.import_notice_title),
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.import_notice_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                        IconButton(
                            onClick = onDismissImportNotice,
                            modifier = Modifier.testTag("dismiss_notice_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.dismiss),
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // Asymmetric Bento Grid (avoiding generic 3-equal-card rows)
        item {
            StaggeredEntrance(delayMillis = 90) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Left tall focal tile: Calculator
                    SpotlightBentoCard(
                        onClick = onNavigateCalc,
                        testTag = "bento_calc_card",
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .weight(1.05f)
                            .fillMaxHeight()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ToolIconBadge(
                                    icon = Icons.Rounded.Calculate,
                                    tint = MaterialTheme.colorScheme.primary,
                                    container = MaterialTheme.colorScheme.primaryContainer
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(26.dp))

                            Column {
                                Text(
                                    text = calcState.lastResult,
                                    style = MaterialTheme.typography.headlineLarge.copy(
                                        fontFamily = MonoFontFamily,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = stringResource(R.string.tool_calc_title),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = stringResource(R.string.tool_calc_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Right stacked pair: Converter & Timer
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SpotlightBentoCard(
                            onClick = onNavigateConvert,
                            testTag = "bento_convert_card",
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ToolIconBadge(
                                        icon = Icons.Rounded.SwapHoriz,
                                        tint = studioColors.brass,
                                        container = MaterialTheme.colorScheme.secondaryContainer
                                    )
                                    Text(
                                        text = "${converterState.fromUnit.symbol}→${converterState.toUnit.symbol}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column {
                                    Text(
                                        text = stringResource(R.string.tool_convert_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = converterState.category.label,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        SpotlightBentoCard(
                            onClick = onNavigateTimer,
                            testTag = "bento_timer_card",
                            borderBeamActive = timerState.isTimerRunning || timerState.isStopwatchRunning,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ToolIconBadge(
                                        icon = Icons.Rounded.Timer,
                                        tint = studioColors.sage,
                                        container = MaterialTheme.colorScheme.tertiaryContainer
                                    )
                                    LivePulseDot(
                                        color = studioColors.sage,
                                        active = timerState.isTimerRunning || timerState.isStopwatchRunning,
                                        modifier = Modifier.size(10.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = stringResource(R.string.tool_timer_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = formatCompactTime(timerState.remainingMillis),
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = MonoFontFamily
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Wide split row for Studio tools: Scratchpad (wider) + Generators
        item {
            StaggeredEntrance(delayMillis = 170) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SpotlightBentoCard(
                        onClick = onNavigateScratch,
                        testTag = "bento_scratch_card",
                        modifier = Modifier.weight(1.25f)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ToolIconBadge(
                                    icon = Icons.Rounded.EditNote,
                                    tint = MaterialTheme.colorScheme.primary,
                                    container = MaterialTheme.colorScheme.primaryContainer
                                )
                                Text(
                                    text = "${scratchState.wordCount} W",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column {
                                Text(
                                    text = stringResource(R.string.tool_scratch_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.tool_scratch_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    SpotlightBentoCard(
                        onClick = onNavigateGen,
                        testTag = "bento_gen_card",
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ToolIconBadge(
                                    icon = Icons.Rounded.Key,
                                    tint = studioColors.brass,
                                    container = MaterialTheme.colorScheme.secondaryContainer
                                )
                                Text(
                                    text = "${genState.options.length} CH",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column {
                                Text(
                                    text = stringResource(R.string.tool_gen_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = genState.strength.label,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun ToolIconBadge(
    icon: ImageVector,
    tint: Color,
    container: Color
) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(container),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
    }
}

fun formatCompactTime(millis: Long): String {
    val totalSeconds = (millis / 1000L).coerceAtLeast(0L)
    val mins = totalSeconds / 60L
    val secs = totalSeconds % 60L
    return "%02d:%02d".format(mins, secs)
}
