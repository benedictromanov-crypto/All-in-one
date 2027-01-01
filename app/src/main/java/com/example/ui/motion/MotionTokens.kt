package com.example.ui.motion

import android.provider.Settings
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize

/**
 * Centralized motion tokens inspired by transitions.dev:
 * consistent curves, durations, calibrated springs, and a reduced-motion guard.
 */
object MotionTokens {
    const val Fast = 150
    const val Medium = 260
    const val Slow = 380
    const val Ambient = 3600

    val EaseOutQuint = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    val EaseOutExpo = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
    val EaseInOutCubic = CubicBezierEasing(0.65f, 0f, 0.35f, 1f)

    val SnappySpring = spring<Float>(
        dampingRatio = 0.82f,
        stiffness = Spring.StiffnessMedium
    )

    val BadgePopSpring = spring<Float>(
        dampingRatio = 0.56f,
        stiffness = Spring.StiffnessMediumLow
    )

    val GentleSizeSpring = spring<IntSize>(
        dampingRatio = 0.85f,
        stiffness = Spring.StiffnessMediumLow
    )

    val PressSpring = spring<Float>(
        dampingRatio = 0.72f,
        stiffness = Spring.StiffnessHigh
    )

    fun screenEnterTransition(reducedMotion: Boolean) = if (reducedMotion) {
        fadeIn(animationSpec = tween(80))
    } else {
        fadeIn(animationSpec = tween(Medium, easing = EaseOutQuint)) +
            scaleIn(initialScale = 0.965f, animationSpec = tween(Medium, easing = EaseOutQuint)) +
            slideInVertically(animationSpec = tween(Medium, easing = EaseOutQuint)) { it / 28 }
    }

    fun screenExitTransition(reducedMotion: Boolean) = if (reducedMotion) {
        fadeOut(animationSpec = tween(80))
    } else {
        fadeOut(animationSpec = tween(Fast, easing = EaseInOutCubic)) +
            scaleOut(targetScale = 0.985f, animationSpec = tween(Fast, easing = EaseInOutCubic))
    }

    fun rollingNumberTransform(reducedMotion: Boolean, increase: Boolean = true): ContentTransform {
        if (reducedMotion) {
            return fadeIn(tween(60)) togetherWith fadeOut(tween(60))
        }
        val dir = if (increase) 1 else -1
        return (slideInVertically(
            animationSpec = tween(220, easing = EaseOutQuint)
        ) { height -> dir * (height / 2) } + fadeIn(tween(180))) togetherWith
            (slideOutVertically(
                animationSpec = tween(160, easing = EaseInOutCubic)
            ) { height -> -dir * (height / 2) } + fadeOut(tween(120)))
    }

    fun softSwapTransform(reducedMotion: Boolean): ContentTransform {
        if (reducedMotion) {
            return fadeIn(tween(60)) togetherWith fadeOut(tween(60))
        }
        return (fadeIn(tween(220, easing = EaseOutQuint)) +
            scaleIn(initialScale = 0.95f, animationSpec = tween(220, easing = EaseOutQuint))) togetherWith
            (fadeOut(tween(140, easing = EaseInOutCubic)) +
                scaleOut(targetScale = 1.02f, animationSpec = tween(140, easing = EaseInOutCubic)))
    }

    fun offsetSpring() = spring<IntOffset>(
        dampingRatio = 0.8f,
        stiffness = Spring.StiffnessMedium
    )
}

val LocalReducedMotion = staticCompositionLocalOf { false }

@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        try {
            val scale = Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
            scale == 0f
        } catch (_: Exception) {
            false
        }
    }
}
