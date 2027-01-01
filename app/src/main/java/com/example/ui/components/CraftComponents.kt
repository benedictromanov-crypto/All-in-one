package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.ui.motion.LocalReducedMotion
import com.example.ui.motion.MotionTokens
import com.example.ui.theme.StudioTheme
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * Architectural dot-matrix studio canvas (inspired by react-bits DotGrid & taste-skill restraint).
 */
@Composable
fun StudioDotBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val dotColor = StudioTheme.colors.dotGrid
    val bgColor = MaterialTheme.colorScheme.background
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
            .drawBehind {
                val spacing = 26.dp.toPx()
                val radius = 1.dp.toPx()
                var y = spacing * 0.5f
                while (y < size.height) {
                    var x = spacing * 0.5f
                    while (x < size.width) {
                        drawCircle(
                            color = dotColor,
                            radius = radius,
                            center = Offset(x, y)
                        )
                        x += spacing
                    }
                    y += spacing
                }
            },
        content = content
    )
}

/**
 * Touch-reactive Spotlight Bento Card with 1px specular glass inner edge
 * (combining react-bits SpotlightCard + taste-skill edge refraction).
 */
@Composable
fun SpotlightBentoCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    spotlightColor: Color = StudioTheme.colors.spotlightGlow,
    borderBeamActive: Boolean = false,
    onClick: (() -> Unit)? = null,
    testTag: String? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val studioColors = StudioTheme.colors
    val reducedMotion = LocalReducedMotion.current

    var pointerOffset by remember { mutableStateOf<Offset?>(null) }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && !reducedMotion && onClick != null) 0.974f else 1f,
        animationSpec = MotionTokens.PressSpring,
        label = "card_press_scale"
    )

    val beamProgress = if (borderBeamActive && !reducedMotion) {
        val transition = rememberInfiniteTransition(label = "border_beam")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = MotionTokens.Ambient, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "beam_phase"
        ).value
    } else {
        -1f
    }

    val clickableMod = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = ripple(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
            onClick = onClick
        )
    } else {
        Modifier
    }

    val tagMod = if (testTag != null) Modifier.testTag(testTag) else Modifier

    Box(
        modifier = modifier
            .then(tagMod)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(shape)
            .background(containerColor)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull()
                        when (event.type) {
                            PointerEventType.Press,
                            PointerEventType.Move,
                            PointerEventType.Enter -> {
                                pointerOffset = change?.position
                            }
                            PointerEventType.Release,
                            PointerEventType.Exit -> {
                                pointerOffset = null
                            }
                            else -> Unit
                        }
                    }
                }
            }
            .drawWithContent {
                drawContent()
                val radiusPx = cornerRadius.toPx()

                // Interactive radial spotlight glow following finger position
                val focus = pointerOffset
                if (focus != null && !reducedMotion) {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(spotlightColor, Color.Transparent),
                            center = focus,
                            radius = size.maxDimension * 0.72f
                        )
                    )
                }

                // Hairline glass border with top specular edge refraction
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            studioColors.specularTopEdge,
                            studioColors.glassBorder,
                            studioColors.glassBorder.copy(alpha = studioColors.glassBorder.alpha * 0.55f)
                        )
                    ),
                    cornerRadius = CornerRadius(radiusPx, radiusPx),
                    style = Stroke(width = 1.dp.toPx())
                )

                // Animated Border Beam when featured/active (inspired by react-bits)
                if (beamProgress >= 0f) {
                    val path = Path().apply {
                        addRoundRect(
                            RoundRect(
                                left = 0.75.dp.toPx(),
                                top = 0.75.dp.toPx(),
                                right = size.width - 0.75.dp.toPx(),
                                bottom = size.height - 0.75.dp.toPx(),
                                cornerRadius = CornerRadius(radiusPx, radiusPx)
                            )
                        )
                    }
                    val measure = PathMeasure().apply { setPath(path, true) }
                    val total = measure.length
                    val segmentLen = total * 0.24f
                    val start = beamProgress * total
                    val end = start + segmentLen
                    val segment = Path()
                    if (end <= total) {
                        measure.getSegment(start, end, segment, true)
                    } else {
                        measure.getSegment(start, total, segment, true)
                        measure.getSegment(0f, end - total, segment, true)
                    }
                    drawPath(
                        path = segment,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                studioColors.beamPrimary.copy(alpha = 0.1f),
                                studioColors.beamPrimary,
                                studioColors.beamSecondary.copy(alpha = 0.9f),
                                Color.Transparent
                            )
                        ),
                        style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }
            .then(clickableMod),
        content = content
    )
}

/**
 * ShinyText — sweeping metallic highlight across display headings (inspired by react-bits).
 */
@Composable
fun ShinyText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    baseColor: Color = StudioTheme.colors.shinyBase,
    peakColor: Color = StudioTheme.colors.shinyPeak,
    maxLines: Int = 1
) {
    val reducedMotion = LocalReducedMotion.current
    if (reducedMotion) {
        Text(
            text = text,
            style = style.copy(color = baseColor),
            modifier = modifier,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis
        )
        return
    }

    val transition = rememberInfiniteTransition(label = "shiny_text")
    val shift by transition.animateFloat(
        initialValue = -0.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3800, easing = MotionTokens.EaseInOutCubic),
            repeatMode = RepeatMode.Restart
        ),
        label = "shiny_shift"
    )

    val brush = Brush.linearGradient(
        colors = listOf(baseColor, baseColor, peakColor, baseColor, baseColor),
        start = Offset(shift * 650f - 180f, 0f),
        end = Offset(shift * 650f + 180f, 120f)
    )

    Text(
        text = text,
        style = style.copy(brush = brush),
        modifier = modifier,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis
    )
}

/**
 * Rolling numeric transition for calculator, converter, timer, and random picks.
 */
@Composable
fun RollingValueText(
    text: String,
    style: TextStyle,
    color: Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier,
    maxLines: Int = 1,
    increase: Boolean = true
) {
    val reducedMotion = LocalReducedMotion.current
    AnimatedContent(
        targetState = text,
        transitionSpec = {
            MotionTokens.rollingNumberTransform(reducedMotion, increase) using
                SizeTransform(clip = false)
        },
        label = "rolling_value",
        modifier = modifier
    ) { target ->
        Text(
            text = target,
            style = style,
            color = color,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Tactile horizontal error shake wrapper (inspired by transitions.dev error states).
 */
@Composable
fun ErrorShakeBox(
    triggerCount: Int,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val reducedMotion = LocalReducedMotion.current
    val shakeOffset = remember { Animatable(0f) }

    LaunchedEffect(triggerCount) {
        if (triggerCount > 0 && !reducedMotion) {
            for (target in listOf(-14f, 12f, -8f, 6f, -3f, 0f)) {
                shakeOffset.animateTo(target, animationSpec = tween(42))
            }
        }
    }

    Box(
        modifier = modifier.offset { IntOffset(shakeOffset.value.roundToInt(), 0) },
        content = content
    )
}

/**
 * Staggered entrance wrapper for bento tiles and sections.
 */
@Composable
fun StaggeredEntrance(
    delayMillis: Int,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val reducedMotion = LocalReducedMotion.current
    var visible by remember { mutableStateOf(reducedMotion) }

    LaunchedEffect(Unit) {
        if (!reducedMotion) {
            delay(delayMillis.toLong())
            visible = true
        }
    }

    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(MotionTokens.Slow, easing = MotionTokens.EaseOutQuint),
        label = "stagger_alpha"
    )
    val offsetY by animateFloatAsState(
        targetValue = if (visible) 0f else 22f,
        animationSpec = tween(MotionTokens.Slow, easing = MotionTokens.EaseOutQuint),
        label = "stagger_y"
    )

    Box(
        modifier = modifier.graphicsLayer {
            this.alpha = alpha
            translationY = if (reducedMotion) 0f else offsetY
        },
        content = content
    )
}

/**
 * Expandable container with calibrated transitions.dev resize spring.
 */
@Composable
fun SmoothResizeCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    content: @Composable BoxScope.() -> Unit
) {
    val studioColors = StudioTheme.colors
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .animateContentSize(animationSpec = MotionTokens.GentleSizeSpring)
            .clip(shape)
            .background(containerColor)
            .border(width = 1.dp, color = studioColors.glassBorder, shape = shape),
        content = content
    )
}

/**
 * Subtle studio eyebrow label with crisp monospace tracking.
 */
@Composable
fun StudioEyebrow(
    text: String,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    modifier: Modifier = Modifier
) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

/**
 * Subtle hairline status indicator dot used for live running tools.
 */
@Composable
fun LivePulseDot(
    color: Color,
    active: Boolean,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    val pulse = if (active && !reducedMotion) {
        val t = rememberInfiniteTransition(label = "pulse_dot")
        t.animateFloat(
            initialValue = 0.35f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(900, easing = MotionTokens.EaseInOutCubic),
                repeatMode = RepeatMode.Reverse
            ),
            label = "dot_alpha"
        ).value
    } else {
        1f
    }

    Canvas(modifier = modifier) {
        if (active) {
            drawCircle(
                color = color.copy(alpha = 0.25f * pulse),
                radius = size.minDimension * 0.5f
            )
        }
        drawCircle(
            color = color.copy(alpha = if (active) pulse else 0.7f),
            radius = size.minDimension * 0.28f
        )
    }
}
