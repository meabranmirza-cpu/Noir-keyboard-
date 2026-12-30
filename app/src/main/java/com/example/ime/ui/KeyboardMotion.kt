package com.example.ime.ui

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Immutable
import com.example.data.KeyboardSettings
import kotlin.math.roundToInt

/**
 * Unified iOS 27-inspired motion choreography & physics specification.
 * Coordinates keypress springs, popup blooms, layout morphs, panel transitions,
 * theme color interpolation, and companion app navigation under a single easing language.
 */
@Immutable
data class KeyboardMotionSpec(
    val reduceMotion: Boolean,
    val intensity: Float
) {
    val isActive: Boolean get() = !reduceMotion && intensity > 0.05f

    val keyPressDurationMs: Int
        get() = if (!isActive) 0 else (60 + (intensity * 45)).roundToInt()

    val popupDurationMs: Int
        get() = if (!isActive) 0 else (75 + (intensity * 55)).roundToInt()

    val layoutSwitchDurationMs: Int
        get() = if (!isActive) 0 else (115 + (intensity * 75)).roundToInt()

    val panelDurationMs: Int
        get() = if (!isActive) 0 else (155 + (intensity * 105)).roundToInt()

    val themeTransitionDurationMs: Int
        get() = if (!isActive) 0 else (180 + (intensity * 110)).roundToInt()

    val screenTransitionDurationMs: Int
        get() = if (!isActive) 0 else (190 + (intensity * 90)).roundToInt()

    val iosEaseOut = CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f)
    val iosEaseInOut = CubicBezierEasing(0.32f, 0.0f, 0.24f, 1.0f)

    fun <T> keySpring(): FiniteAnimationSpec<T> = if (!isActive) {
        snap()
    } else {
        spring(
            dampingRatio = if (intensity > 0.7f) 0.78f else Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessHigh
        )
    }

    fun <T> popupSpring(): FiniteAnimationSpec<T> = if (!isActive) {
        snap()
    } else {
        spring(
            dampingRatio = if (intensity > 0.65f) 0.76f else Spring.DampingRatioNoBouncy,
            stiffness = 620f
        )
    }

    fun <T> layoutTween(): FiniteAnimationSpec<T> = if (!isActive) {
        snap()
    } else {
        tween(durationMillis = layoutSwitchDurationMs, easing = iosEaseOut)
    }

    fun <T> panelTween(): FiniteAnimationSpec<T> = if (!isActive) {
        snap()
    } else {
        tween(durationMillis = panelDurationMs, easing = iosEaseOut)
    }

    fun <T> themeTween(): FiniteAnimationSpec<T> = if (!isActive) {
        snap()
    } else {
        tween(durationMillis = themeTransitionDurationMs, easing = iosEaseInOut)
    }

    fun <T> screenTween(): FiniteAnimationSpec<T> = if (!isActive) {
        snap()
    } else {
        tween(durationMillis = screenTransitionDurationMs, easing = iosEaseOut)
    }

    companion object {
        fun from(settings: KeyboardSettings): KeyboardMotionSpec =
            KeyboardMotionSpec(
                reduceMotion = settings.reduceMotion,
                intensity = settings.animationIntensity.coerceIn(0f, 1f)
            )
    }
}
