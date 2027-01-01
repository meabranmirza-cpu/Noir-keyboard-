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
    var widthPx by mutableFloatStateOf(0f)
        private set
    var heightPx by mutableFloatStateOf(0f)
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
        motion: KeyboardMotionSpec,
        popupWidthPx: Float = 0f,
        popupHeightPx: Float = 0f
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
        if (popupWidthPx > 0f) widthPx = popupWidthPx
        if (popupHeightPx > 0f) heightPx = popupHeightPx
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

        // Crisp subtle pop anchored right above the pressed key (no oversized wobble/disconnect)
        val startScale = when {
            sameKey -> 0.96f
            motion.isBoost -> 0.93f
            else -> 0.95f
        }
        val startLift = if (motion.isBoost) liftDistancePx.coerceAtMost(10f) else liftDistancePx.coerceAtMost(6f)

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
                !motion.isActive -> 18L
                motion.isLightweight -> 22L
                motion.isBalanced -> 30L
                else -> 36L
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
 * Sized proportionally to the pressed key and anchored cleanly right above it.
 * Uses drawWithCache to avoid allocating Brushes/Sizes/Offsets on every frame,
 * keeping 60 / 90 / 120 Hz typing silky-smooth on API 24–37+ devices.
 */
@Composable
fun FastKeyPopupOverlay(
    state: FastKeyPopupState,
    isDark: Boolean,
    cornerRadiusDp: Dp,
    popupWidthDp: Dp = 46.dp,
    popupHeightDp: Dp = 46.dp,
    glassAlpha: Float = 0.88f,
    contourGlowAlpha: Float = 0.50f,
    accentColor: Color = Color(0xFF007AFF),
    modifier: Modifier = Modifier
) {
    if (!state.isVisible || state.label.isEmpty()) return

    val density = LocalDensity.current
    val effectiveWidthDp = if (state.widthPx > 0f) with(density) { state.widthPx.toDp() } else popupWidthDp
    val effectiveHeightDp = if (state.heightPx > 0f) with(density) { state.heightPx.toDp() } else popupHeightDp
    val cornerPx = with(density) { cornerRadiusDp.coerceIn(8.dp, 13.dp).toPx() }
    val shadowOffsetPx = with(density) { 3.0.dp.toPx() }
    val strokePx = with(density) { if (contourGlowAlpha > 0.15f) 1.05.dp.toPx() else 0.85.dp.toPx() }
    val bodyAlpha = glassAlpha.coerceIn(0.76f, 1.0f)

    val palette = remember(isDark, bodyAlpha, contourGlowAlpha, accentColor) {
        if (isDark) {
            PopupPalette(
                bodyTop = Color(0xFF565A69).copy(alpha = (bodyAlpha + 0.02f).coerceAtMost(1f)),
                bodyMid = Color(0xFF424654).copy(alpha = bodyAlpha),
                bodyBot = Color(0xFF333642).copy(alpha = (bodyAlpha - 0.04f).coerceAtLeast(0.72f)),
                rimTop = Color.White.copy(alpha = (0.48f + contourGlowAlpha * 0.24f).coerceAtMost(0.82f)),
                rimMid = accentColor.copy(alpha = (0.12f + contourGlowAlpha * 0.30f).coerceAtMost(0.46f)),
                rimBot = Color.Black.copy(alpha = 0.42f),
                sheenTop = Color.White.copy(alpha = 0.22f),
                text = Color(0xFFFFFFFF),
                ambientShadow = Color.Black.copy(alpha = 0.32f),
                contactShadow = Color.Black.copy(alpha = 0.22f)
            )
        } else {
            PopupPalette(
                bodyTop = Color(0xFFFFFFFF).copy(alpha = (bodyAlpha + 0.04f).coerceAtMost(1f)),
                bodyMid = Color(0xFFF7F8FC).copy(alpha = bodyAlpha),
                bodyBot = Color(0xFFECEFF6).copy(alpha = (bodyAlpha - 0.04f).coerceAtLeast(0.74f)),
                rimTop = Color.White.copy(alpha = 0.98f),
                rimMid = accentColor.copy(alpha = (0.06f + contourGlowAlpha * 0.22f).coerceAtMost(0.32f)),
                rimBot = Color(0xFF9EA4B0).copy(alpha = 0.38f),
                sheenTop = Color.White.copy(alpha = 0.74f),
                text = Color(0xFF0A0B0D),
                ambientShadow = Color(0xFF1F232E).copy(alpha = 0.16f),
                contactShadow = Color(0xFF1F232E).copy(alpha = 0.12f)
            )
        }
    }

    val glyphFontSize = when {
        state.label.length > 2 -> 18.sp
        state.isBangla -> 22.sp
        effectiveWidthDp < 42.dp -> 23.sp
        else -> 26.sp
    }

    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .width(effectiveWidthDp)
                .height(effectiveHeightDp)
                .graphicsLayer {
                    translationX = state.leftPx
                    translationY = state.topPx + state.liftPx.value
                    scaleX = state.scale.value
                    scaleY = state.scale.value
                    alpha = state.instantAlpha * state.fadeAlpha.value
                    transformOrigin = TransformOrigin(0.5f, 1.0f)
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
                        endY = h * 0.42f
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
                    val contactOffset = Offset(strokePx * 0.5f, shadowOffsetPx * 0.48f)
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
                fontSize = glyphFontSize,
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

