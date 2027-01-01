package com.example.ime.ui

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Immutable
import com.example.data.AnimationMode
import com.example.data.KeyboardSettings
import com.example.ime.KeySpec
import com.example.ime.KeyType
import kotlin.math.roundToInt

/**
 * Unified iOS 27-inspired motion choreography & physics specification.
 * Supports four user-selectable motion tiers:
 * - ANIMATION_BOOST (default): maximum rich tactile springs, subtle key lift/bounce, fluid morphs
 * - BALANCED: smooth polished motion tuned for everyday responsiveness
 * - LIGHTWEIGHT: minimal ultra-snappy transitions for maximum typing speed
 * - REDUCE_MOTION: disables nonessential animations for accessibility
 *
 * All typing/character insertion stays strictly decoupled from decorative animations.
 */
@Immutable
data class KeyboardMotionSpec(
    val mode: AnimationMode = AnimationMode.ANIMATION_BOOST,
    val reduceMotion: Boolean = false,
    val intensity: Float = 1.0f,
    val livingFlowEnabled: Boolean = true,
    val contourGlowEnabled: Boolean = true,
    val dynamicLightTrailEnabled: Boolean = false
) {
    val effectiveMode: AnimationMode
        get() = if (reduceMotion || intensity <= 0.05f) AnimationMode.REDUCE_MOTION else mode

    val isActive: Boolean
        get() = effectiveMode != AnimationMode.REDUCE_MOTION

    val isBoost: Boolean
        get() = effectiveMode == AnimationMode.ANIMATION_BOOST

    val isBalanced: Boolean
        get() = effectiveMode == AnimationMode.BALANCED

    val isLightweight: Boolean
        get() = effectiveMode == AnimationMode.LIGHTWEIGHT

    private val modeScale: Float
        get() = when (effectiveMode) {
            AnimationMode.ANIMATION_BOOST -> 1.0f
            AnimationMode.BALANCED -> 0.78f
            AnimationMode.LIGHTWEIGHT -> 0.45f
            AnimationMode.REDUCE_MOTION -> 0.0f
        }

    val keyPressDurationMs: Int
        get() = if (!isActive) 0 else ((58 + (intensity * 42)) * modeScale).roundToInt().coerceAtLeast(28)

    val popupDurationMs: Int
        get() = if (!isActive) 0 else ((72 + (intensity * 48)) * modeScale).roundToInt().coerceAtLeast(32)

    val layoutSwitchDurationMs: Int
        get() = if (!isActive) 0 else ((130 + (intensity * 75)) * modeScale).roundToInt().coerceAtLeast(55)

    val suggestionDurationMs: Int
        get() = if (!isActive) 0 else ((105 + (intensity * 55)) * modeScale).roundToInt().coerceAtLeast(45)

    val panelDurationMs: Int
        get() = if (!isActive) 0 else ((170 + (intensity * 100)) * modeScale).roundToInt().coerceAtLeast(65)

    val themeTransitionDurationMs: Int
        get() = if (!isActive) 0 else ((180 + (intensity * 110)) * modeScale).roundToInt().coerceAtLeast(70)

    val screenTransitionDurationMs: Int
        get() = if (!isActive) 0 else ((195 + (intensity * 90)) * modeScale).roundToInt().coerceAtLeast(75)

    /** Subtle glass sheen horizontal shift factor on press/mode switch (0 when lightweight/off). */
    val glassSheenMotionEnabled: Boolean
        get() = effectiveMode == AnimationMode.ANIMATION_BOOST || effectiveMode == AnimationMode.BALANCED

    /** Subtle vertical slide distance divisor for layout transitions (0 = fade only). */
    val layoutSlideEnabled: Boolean
        get() = effectiveMode == AnimationMode.ANIMATION_BOOST || effectiveMode == AnimationMode.BALANCED

    /** Whether luminous Living Flow contour rim response is active. */
    val isContourGlowActive: Boolean
        get() = contourGlowEnabled && isActive

    /** Whether subtle trailing press highlight is allowed (never on Lightweight/Reduce Motion). */
    val isLightTrailActive: Boolean
        get() = dynamicLightTrailEnabled && livingFlowEnabled &&
            (effectiveMode == AnimationMode.ANIMATION_BOOST || effectiveMode == AnimationMode.BALANCED)

    val iosEaseOut = CubicBezierEasing(0.20f, 1.0f, 0.34f, 1.0f)
    val iosEaseInOut = CubicBezierEasing(0.32f, 0.0f, 0.24f, 1.0f)

    fun <T> keySpring(): FiniteAnimationSpec<T> = when (effectiveMode) {
        AnimationMode.REDUCE_MOTION -> snap()
        AnimationMode.LIGHTWEIGHT -> tween(durationMillis = keyPressDurationMs, easing = iosEaseOut)
        AnimationMode.BALANCED -> spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = 1150f
        )
        AnimationMode.ANIMATION_BOOST -> spring(
            dampingRatio = 0.64f,
            stiffness = 980f
        )
    }

    /**
     * Distinct tactile spring personality for each key category so letters, numbers, symbols,
     * Shift, Backspace, Enter, Spacebar, Emoji, and Mode keys each feel alive and unique.
     */
    fun <T> keySpringFor(key: KeySpec): FiniteAnimationSpec<T> = when (effectiveMode) {
        AnimationMode.REDUCE_MOTION -> snap()
        AnimationMode.LIGHTWEIGHT -> tween(durationMillis = keyPressDurationMs, easing = iosEaseOut)
        AnimationMode.BALANCED -> when (key.type) {
            KeyType.SPACE -> spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 920f)
            KeyType.RETURN, KeyType.SHIFT, KeyType.BANGLA_LAYER_SWITCH ->
                spring(dampingRatio = 0.82f, stiffness = 1050f)
            else -> spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 1180f)
        }
        AnimationMode.ANIMATION_BOOST -> when (key.type) {
            // Crisp elastic pop for alpha letters
            KeyType.CHAR, KeyType.BANGLA_HASANTA -> {
                val isDigit = key.label.length == 1 && key.label[0].isDigit()
                if (isDigit) spring(dampingRatio = 0.62f, stiffness = 1080f)
                else spring(dampingRatio = 0.58f, stiffness = 1040f)
            }
            // Weighted hydraulic press for Spacebar
            KeyType.SPACE -> spring(dampingRatio = 0.72f, stiffness = 780f)
            // Snappy confident click for Enter/Return
            KeyType.RETURN -> spring(dampingRatio = 0.54f, stiffness = 940f)
            // Expressive detent for Shift
            KeyType.SHIFT, KeyType.BANGLA_LAYER_SWITCH -> spring(dampingRatio = 0.52f, stiffness = 980f)
            // Rapid low-bounce recoil for Backspace repeat
            KeyType.BACKSPACE -> spring(dampingRatio = 0.78f, stiffness = 1320f)
            // Playful spring for Emoji button
            KeyType.EMOJI -> spring(dampingRatio = 0.48f, stiffness = 880f)
            // Balanced click for mode/special keys
            else -> spring(dampingRatio = 0.66f, stiffness = 960f)
        }
    }

    /** Pressed scale target tailored to each key type and active AnimationMode. */
    fun pressedScaleFor(key: KeySpec): Float {
        if (!isActive) return 1f
        val mult = when (effectiveMode) {
            AnimationMode.ANIMATION_BOOST -> 1.0f
            AnimationMode.BALANCED -> 0.72f
            AnimationMode.LIGHTWEIGHT -> 0.40f
            AnimationMode.REDUCE_MOTION -> 0.0f
        }
        val baseShrink = when (key.type) {
            KeyType.SPACE -> 0.020f
            KeyType.RETURN -> 0.072f
            KeyType.EMOJI -> 0.095f
            KeyType.SHIFT, KeyType.BANGLA_LAYER_SWITCH -> 0.078f
            KeyType.BACKSPACE -> 0.068f
            KeyType.MODE_SWITCH, KeyType.DOT_COM, KeyType.GLOBE, KeyType.MIC -> 0.065f
            KeyType.CHAR, KeyType.BANGLA_HASANTA -> 0.048f
        }
        return (1f - (baseShrink * mult)).coerceIn(0.88f, 1f)
    }

    /** Pressed vertical dip in dp tailored to key personality. */
    fun pressedDipDpFor(key: KeySpec): Float {
        if (!isActive || isLightweight) return 0f
        val base = when (key.type) {
            KeyType.SPACE -> 1.6f
            KeyType.RETURN -> 1.8f
            KeyType.BACKSPACE -> 1.2f
            KeyType.EMOJI -> 0.8f
            else -> 1.4f
        }
        return if (isBoost) base else base * 0.72f
    }

    fun <T> popupSpring(): FiniteAnimationSpec<T> = when (effectiveMode) {
        AnimationMode.REDUCE_MOTION -> snap()
        AnimationMode.LIGHTWEIGHT -> tween(durationMillis = 36, easing = iosEaseOut)
        AnimationMode.BALANCED -> spring(dampingRatio = 0.96f, stiffness = 1480f)
        AnimationMode.ANIMATION_BOOST -> spring(dampingRatio = 0.92f, stiffness = 1420f)
    }

    fun <T> popupDismissTween(): FiniteAnimationSpec<T> = when (effectiveMode) {
        AnimationMode.REDUCE_MOTION -> snap()
        AnimationMode.LIGHTWEIGHT -> tween(durationMillis = 28, easing = iosEaseOut)
        AnimationMode.BALANCED -> tween(durationMillis = 44, easing = iosEaseOut)
        AnimationMode.ANIMATION_BOOST -> tween(durationMillis = 56, easing = iosEaseOut)
    }

    fun <T> panelSpring(): FiniteAnimationSpec<T> = when (effectiveMode) {
        AnimationMode.REDUCE_MOTION -> snap()
        AnimationMode.LIGHTWEIGHT -> tween(durationMillis = panelDurationMs, easing = iosEaseOut)
        AnimationMode.BALANCED -> spring(dampingRatio = 0.88f, stiffness = 560f)
        AnimationMode.ANIMATION_BOOST -> spring(dampingRatio = 0.70f, stiffness = 460f)
    }

    fun <T> suggestionTween(): FiniteAnimationSpec<T> = if (!isActive) {
        snap()
    } else {
        tween(durationMillis = suggestionDurationMs, easing = iosEaseOut)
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

    /** Elastic spring for Living Flow capsule/button feedback. */
    fun <T> elasticButtonSpring(): FiniteAnimationSpec<T> = when {
        !isActive || !livingFlowEnabled -> snap()
        isLightweight -> tween(durationMillis = keyPressDurationMs, easing = iosEaseOut)
        isBalanced -> spring(dampingRatio = 0.78f, stiffness = 920f)
        else -> spring(dampingRatio = 0.56f, stiffness = 780f)
    }

    /** Smooth response curve for luminous Contour Glow transitions. */
    fun <T> contourGlowTween(): FiniteAnimationSpec<T> = if (!isContourGlowActive) {
        snap()
    } else {
        tween(durationMillis = (110 + (intensity * 90)).roundToInt(), easing = iosEaseInOut)
    }

    /** Fluid Fusion spec for elastic keyboard panel/mode morphing. */
    fun <T> fluidPanelTransitionSpec(): FiniteAnimationSpec<T> = when {
        !isActive -> snap()
        !livingFlowEnabled || isLightweight -> tween(durationMillis = panelDurationMs, easing = iosEaseOut)
        isBalanced -> spring(dampingRatio = 0.84f, stiffness = 520f)
        else -> spring(dampingRatio = 0.68f, stiffness = 420f)
    }

    companion object {
        fun from(
            settings: KeyboardSettings,
            performanceTier: com.example.ime.PerformanceTier = com.example.ime.PerformanceTier.NORMAL
        ): KeyboardMotionSpec {
            val effectiveReduce = settings.reduceMotion || settings.animationMode == AnimationMode.REDUCE_MOTION
            val baseMode = if (effectiveReduce) AnimationMode.REDUCE_MOTION else settings.animationMode
            val adaptedMode = when (performanceTier) {
                com.example.ime.PerformanceTier.NORMAL -> baseMode
                com.example.ime.PerformanceTier.CONSERVATIVE -> when (baseMode) {
                    AnimationMode.ANIMATION_BOOST -> AnimationMode.BALANCED
                    else -> baseMode
                }
                com.example.ime.PerformanceTier.CRITICAL -> when (baseMode) {
                    AnimationMode.ANIMATION_BOOST, AnimationMode.BALANCED -> AnimationMode.LIGHTWEIGHT
                    else -> baseMode
                }
            }
            val adaptedIntensity = when (performanceTier) {
                com.example.ime.PerformanceTier.NORMAL -> settings.animationIntensity
                com.example.ime.PerformanceTier.CONSERVATIVE -> settings.animationIntensity * 0.78f
                com.example.ime.PerformanceTier.CRITICAL -> settings.animationIntensity * 0.45f
            }.coerceIn(0f, 1f)
            return KeyboardMotionSpec(
                mode = adaptedMode,
                reduceMotion = effectiveReduce,
                intensity = adaptedIntensity,
                livingFlowEnabled = settings.livingFlowEnabled && performanceTier != com.example.ime.PerformanceTier.CRITICAL,
                contourGlowEnabled = settings.contourGlowEnabled && !settings.reduceTransparency,
                dynamicLightTrailEnabled = settings.dynamicLightTrailEnabled &&
                    performanceTier == com.example.ime.PerformanceTier.NORMAL
            )
        }
    }
}

