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
    val isSolid = glassAlpha >= 0.99f
    val cornerPx = with(density) { cornerRadiusDp.coerceIn(8.dp, 13.dp).toPx() }
    val shadowOffsetPx = with(density) { 3.5.dp.toPx() }
    val strokePx = with(density) { if (contourGlowAlpha > 0.15f) 1.25.dp.toPx() else 0.95.dp.toPx() }
    val bevelPx = with(density) { 3.5.dp.toPx() }
    val bodyAlpha = if (isSolid) 1.0f else (glassAlpha * 0.80f).coerceIn(0.60f, 0.92f)

    val palette = remember(isDark, bodyAlpha, contourGlowAlpha, accentColor, isSolid) {
        if (isDark) {
            PopupPalette(
                bodyTop = Color(0xFF4F5566).copy(alpha = if (isSolid) 1f else (bodyAlpha + 0.04f).coerceAtMost(0.95f)),
                bodyMid = Color(0xFF393E4D).copy(alpha = bodyAlpha),
                bodyBot = Color(0xFF282C38).copy(alpha = if (isSolid) 1f else (bodyAlpha - 0.06f).coerceAtLeast(0.54f)),
                rimTopLeft = Color.White.copy(alpha = (0.64f + contourGlowAlpha * 0.24f).coerceAtMost(0.94f)),
                rimSide = Color.White.copy(alpha = 0.16f),
                rimAccent = Color(0xFFFFF3DC).copy(alpha = (0.30f + contourGlowAlpha * 0.22f).coerceAtMost(0.54f)),
                rimBottomRight = Color.White.copy(alpha = (0.56f + contourGlowAlpha * 0.20f).coerceAtMost(0.80f)),
                innerBevelTop = Color.White.copy(alpha = if (isSolid) 0f else 0.22f),
                innerBevelBot = Color(0xFFEAF3FF).copy(alpha = if (isSolid) 0f else 0.16f),
                sheenTop = Color.White.copy(alpha = if (isSolid) 0f else 0.28f),
                causticBot = Color(0xFFFFF4E0).copy(alpha = if (isSolid) 0f else (0.14f + contourGlowAlpha * 0.08f).coerceAtMost(0.22f)),
                text = Color(0xFFFFFFFF),
                ambientShadow = Color.Black.copy(alpha = 0.34f),
                contactShadow = Color.Black.copy(alpha = 0.22f)
            )
        } else {
            PopupPalette(
                bodyTop = Color(0xFFFFFFFF).copy(alpha = if (isSolid) 1f else (bodyAlpha + 0.05f).coerceAtMost(0.96f)),
                bodyMid = Color(0xFFF6F8FC).copy(alpha = bodyAlpha),
                bodyBot = Color(0xFFE9EEF7).copy(alpha = if (isSolid) 1f else (bodyAlpha - 0.06f).coerceAtLeast(0.56f)),
                rimTopLeft = Color.White.copy(alpha = 0.98f),
                rimSide = Color(0xFF9EA6B5).copy(alpha = 0.24f),
                rimAccent = Color(0xFFFFF8EC).copy(alpha = (0.52f + contourGlowAlpha * 0.24f).coerceAtMost(0.80f)),
                rimBottomRight = Color.White.copy(alpha = 0.92f),
                innerBevelTop = Color.White.copy(alpha = if (isSolid) 0f else 0.56f),
                innerBevelBot = Color.White.copy(alpha = if (isSolid) 0f else 0.34f),
                sheenTop = Color.White.copy(alpha = if (isSolid) 0f else 0.72f),
                causticBot = Color.White.copy(alpha = if (isSolid) 0f else (0.30f + contourGlowAlpha * 0.14f).coerceAtMost(0.46f)),
                text = Color(0xFF0A0B0D),
                ambientShadow = Color(0xFF1F232E).copy(alpha = 0.15f),
                contactShadow = Color(0xFF1F232E).copy(alpha = 0.10f)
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
                        endY = h * 0.40f
                    )
                    val causticBrush = Brush.verticalGradient(
                        colors = listOf(Color.Transparent, palette.causticBot),
                        startY = h * 0.70f,
                        endY = h
                    )
                    val effectiveBevelPx = bevelPx.coerceAtMost(minOf(w, h) * 0.16f)
                    val innerBevelBrush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.00f to palette.innerBevelTop,
                            0.28f to Color.Transparent,
                            0.74f to Color.Transparent,
                            1.00f to palette.innerBevelBot
                        ),
                        startY = 0f,
                        endY = h
                    )
                    val bevelStroke = Stroke(width = effectiveBevelPx)
                    val bevelOffset = Offset(effectiveBevelPx * 0.5f, effectiveBevelPx * 0.5f)
                    val bevelSize = Size(
                        (w - effectiveBevelPx).coerceAtLeast(0f),
                        (h - effectiveBevelPx).coerceAtLeast(0f)
                    )
                    val bevelCorner = CornerRadius(
                        (cornerPx - effectiveBevelPx * 0.35f).coerceAtLeast(0f),
                        (cornerPx - effectiveBevelPx * 0.35f).coerceAtLeast(0f)
                    )
                    val rimBrush = Brush.linearGradient(
                        colorStops = arrayOf(
                            0.00f to palette.rimTopLeft,
                            0.28f to palette.rimTopLeft.copy(alpha = palette.rimTopLeft.alpha * 0.62f),
                            0.52f to palette.rimSide,
                            0.78f to palette.rimAccent,
                            1.00f to palette.rimBottomRight
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(w, h)
                    )
                    val stroke = Stroke(width = strokePx)
                    val rimSize = Size((w - strokePx).coerceAtLeast(0f), (h - strokePx).coerceAtLeast(0f))
                    val rimOffset = Offset(strokePx * 0.5f, strokePx * 0.5f)
                    val ambientOffset = Offset(0f, shadowOffsetPx)
                    val ambientSize = Size(w, h)
                    val contactOffset = Offset(strokePx * 0.5f, shadowOffsetPx * 0.45f)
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
                        if (!isSolid) {
                            drawRoundRect(brush = sheenBrush, cornerRadius = corner)
                            drawRoundRect(brush = causticBrush, cornerRadius = corner)
                            drawRoundRect(
                                brush = innerBevelBrush,
                                topLeft = bevelOffset,
                                size = bevelSize,
                                cornerRadius = bevelCorner,
                                style = bevelStroke
                            )
                        }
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
    val rimTopLeft: Color,
    val rimSide: Color,
    val rimAccent: Color,
    val rimBottomRight: Color,
    val innerBevelTop: Color,
    val innerBevelBot: Color,
    val sheenTop: Color,
    val causticBot: Color,
    val text: Color,
    val ambientShadow: Color,
    val contactShadow: Color
)

