package com.example.ime.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BanglaFontFamily
import com.example.ui.theme.InterFontFamily
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Reusable zero-IPC, single-layer key preview state.
 * Lives outside WindowManager Popup creation/destruction so consecutive rapid keypresses
 * render the pressed character on the VERY FIRST FRAME (zero coroutine delay before alpha=1f),
 * update position/glyph/scale smoothly across 60 / 90 / 120 Hz displays, and never block
 * or delay character insertion.
 */
@Stable
class FastKeyPopupState {
    var label by mutableStateOf("")
        private set
    var isBangla by mutableStateOf(false)
        private set
    var isVisible by mutableStateOf(false)
        private set
    var keyId by mutableStateOf("")
        private set
    var leftPx by mutableFloatStateOf(0f)
        private set
    var topPx by mutableFloatStateOf(0f)
        private set
    var revision by mutableIntStateOf(0)
        private set

    // Synchronous opacity baseline so the very first frame drawn after ACTION_DOWN is crisp and visible
    var instantAlpha by mutableFloatStateOf(0f)
        private set

    val scale = Animatable(1f)
    val liftPx = Animatable(0f)
    val fadeAlpha = Animatable(1f)

    private var animJob: Job? = null
    private var dismissJob: Job? = null

    fun show(
        scope: CoroutineScope,
        id: String,
        text: String,
        bangla: Boolean,
        xPx: Float,
        yPx: Float,
        liftDistancePx: Float,
        motion: KeyboardMotionSpec
    ) {
        // Cancel any pending dismiss or prior pop animation immediately (never build queues!)
        dismissJob?.cancel()
        animJob?.cancel()

        val sameKey = isVisible && keyId == id
        keyId = id
        label = text
        isBangla = bangla
        leftPx = xPx
        topPx = yPx
        isVisible = true
        // Immediately opaque on frame 0 — zero coroutine dispatch delay
        instantAlpha = 1f
        revision++

        if (!motion.isActive || motion.isLightweight) {
            animJob = scope.launch {
                fadeAlpha.snapTo(1f)
                liftPx.snapTo(0f)
                scale.snapTo(1f)
            }
            return
        }

        val startScale = when {
            sameKey && motion.isBoost -> 0.90f
            sameKey -> 0.94f
            motion.isBoost -> 0.84f
            else -> 0.90f
        }
        val startLift = if (motion.isBoost) liftDistancePx else liftDistancePx * 0.55f

        animJob = scope.launch {
            fadeAlpha.snapTo(1f)
            scale.snapTo(startScale)
            liftPx.snapTo(startLift)
            val springSpec = motion.popupSpring<Float>()
            launch { scale.animateTo(targetValue = 1f, animationSpec = springSpec) }
            launch { liftPx.animateTo(targetValue = 0f, animationSpec = springSpec) }
        }
    }

    fun movePosition(xPx: Float, yPx: Float) {
        leftPx = xPx
        topPx = yPx
    }

    fun hide(
        scope: CoroutineScope,
        id: String?,
        motion: KeyboardMotionSpec
    ) {
        if (id != null && keyId != id) return
        dismissJob?.cancel()
        val expectedRevision = revision
        dismissJob = scope.launch {
            // Brief visual persistence so even ultra-fast taps show the popup cleanly without flicker
            val holdMs = when {
                !motion.isActive -> 22L
                motion.isLightweight -> 28L
                motion.isBalanced -> 38L
                else -> 44L
            }
            delay(holdMs)
            if (revision != expectedRevision) return@launch
            if (motion.isActive) {
                fadeAlpha.animateTo(0f, motion.popupDismissTween())
            } else {
                fadeAlpha.snapTo(0f)
            }
            if (revision != expectedRevision) return@launch
            instantAlpha = 0f
            isVisible = false
        }
    }

    fun hideImmediately() {
        dismissJob?.cancel()
        animJob?.cancel()
        instantAlpha = 0f
        isVisible = false
        keyId = ""
        revision++
    }
}

/**
 * Hardware-accelerated warm ivory-white iOS-inspired key preview capsule.
 * Uses drawWithCache to avoid allocating Brushes/Sizes/Offsets on every frame,
 * keeping 60 / 90 / 120 Hz typing silky-smooth on API 24–37+ devices.
 */
@Composable
fun FastKeyPopupOverlay(
    state: FastKeyPopupState,
    isDark: Boolean,
    cornerRadiusDp: Dp,
    popupWidthDp: Dp = 56.dp,
    popupHeightDp: Dp = 54.dp,
    modifier: Modifier = Modifier
) {
    if (!state.isVisible || state.label.isEmpty()) return

    val density = LocalDensity.current
    val cornerPx = with(density) { cornerRadiusDp.toPx() }
    val shadowOffsetPx = with(density) { 4.dp.toPx() }
    val strokePx = with(density) { 1.dp.toPx() }

    val palette = remember(isDark) {
        if (isDark) {
            PopupPalette(
                bodyTop = Color(0xFF4B4E57),
                bodyMid = Color(0xFF3E414A),
                bodyBot = Color(0xFF32353E),
                rimTop = Color.White.copy(alpha = 0.44f),
                rimMid = Color(0xFFD5DCF0).copy(alpha = 0.14f),
                rimBot = Color.Black.copy(alpha = 0.46f),
                sheenTop = Color.White.copy(alpha = 0.18f),
                text = Color(0xFFFFFFFF),
                ambientShadow = Color.Black.copy(alpha = 0.34f),
                contactShadow = Color.Black.copy(alpha = 0.22f)
            )
        } else {
            PopupPalette(
                bodyTop = Color(0xFFFCFBFA),
                bodyMid = Color(0xFFF6F5F3),
                bodyBot = Color(0xFFECEBE9),
                rimTop = Color.White.copy(alpha = 0.96f),
                rimMid = Color(0xFFE0E3EA).copy(alpha = 0.54f),
                rimBot = Color(0xFF9EA4B0).copy(alpha = 0.38f),
                sheenTop = Color.White.copy(alpha = 0.72f),
                text = Color(0xFF0A0B0D),
                ambientShadow = Color(0xFF232732).copy(alpha = 0.18f),
                contactShadow = Color(0xFF232732).copy(alpha = 0.11f)
            )
        }
    }

    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .width(popupWidthDp)
                .height(popupHeightDp)
                .graphicsLayer {
                    translationX = state.leftPx
                    translationY = state.topPx + state.liftPx.value
                    scaleX = state.scale.value
                    scaleY = state.scale.value
                    alpha = state.instantAlpha * state.fadeAlpha.value
                    transformOrigin = TransformOrigin(0.5f, 0.94f)
                }
                .drawWithCache {
                    val corner = CornerRadius(cornerPx, cornerPx)
                    val w = size.width
                    val h = size.height
                    val bodyBrush = Brush.verticalGradient(
                        colors = listOf(palette.bodyTop, palette.bodyMid, palette.bodyBot),
                        startY = 0f,
                        endY = h
                    )
                    val sheenBrush = Brush.verticalGradient(
                        colors = listOf(palette.sheenTop, Color.Transparent),
                        startY = 0f,
                        endY = h * 0.44f
                    )
                    val rimBrush = Brush.verticalGradient(
                        colors = listOf(palette.rimTop, palette.rimMid, palette.rimBot),
                        startY = 0f,
                        endY = h
                    )
                    val stroke = Stroke(width = strokePx)
                    val rimSize = Size((w - strokePx).coerceAtLeast(0f), (h - strokePx).coerceAtLeast(0f))
                    val rimOffset = Offset(strokePx * 0.5f, strokePx * 0.5f)
                    val ambientOffset = Offset(0f, shadowOffsetPx)
                    val ambientSize = Size(w, h)
                    val contactOffset = Offset(strokePx * 0.5f, shadowOffsetPx * 0.42f)
                    val contactSize = Size((w - strokePx).coerceAtLeast(0f), h)

                    onDrawBehind {
                        drawRoundRect(
                            color = palette.ambientShadow,
                            topLeft = ambientOffset,
                            size = ambientSize,
                            cornerRadius = corner
                        )
                        drawRoundRect(
                            color = palette.contactShadow,
                            topLeft = contactOffset,
                            size = contactSize,
                            cornerRadius = corner
                        )
                        drawRoundRect(brush = bodyBrush, cornerRadius = corner)
                        drawRoundRect(brush = sheenBrush, cornerRadius = corner)
                        drawRoundRect(
                            brush = rimBrush,
                            topLeft = rimOffset,
                            size = rimSize,
                            cornerRadius = corner,
                            style = stroke
                        )
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = state.label,
                color = palette.text,
                fontFamily = if (state.isBangla) BanglaFontFamily else InterFontFamily,
                fontSize = if (state.label.length > 2) 22.sp else 31.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

private data class PopupPalette(
    val bodyTop: Color,
    val bodyMid: Color,
    val bodyBot: Color,
    val rimTop: Color,
    val rimMid: Color,
    val rimBot: Color,
    val sheenTop: Color,
    val text: Color,
    val ambientShadow: Color,
    val contactShadow: Color
)

