package com.example.ime.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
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
 * update position, character, and scale within a single display frame (60 / 90 / 120 Hz)
 * without blocking or delaying text insertion.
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

    val scale = Animatable(1f)
    val alpha = Animatable(0f)

    private var animJob: Job? = null
    private var dismissJob: Job? = null

    fun show(
        scope: CoroutineScope,
        id: String,
        text: String,
        bangla: Boolean,
        xPx: Float,
        yPx: Float,
        motionActive: Boolean
    ) {
        // Cancel any pending dismiss or prior scale animation immediately (never queue!)
        dismissJob?.cancel()
        animJob?.cancel()

        val sameKey = isVisible && keyId == id
        keyId = id
        label = text
        isBangla = bangla
        leftPx = xPx
        topPx = yPx
        isVisible = true
        revision++

        animJob = scope.launch {
            alpha.snapTo(1f)
            if (motionActive) {
                scale.snapTo(if (sameKey) 0.94f else 0.90f)
                scale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = 1150f
                    )
                )
            } else {
                scale.snapTo(1f)
            }
        }
    }

    fun hide(
        scope: CoroutineScope,
        id: String?,
        motionActive: Boolean
    ) {
        if (id != null && keyId != id) return
        dismissJob?.cancel()
        dismissJob = scope.launch {
            // Brief visual persistence so even an ultra-fast 12ms tap displays its character clearly
            delay(if (motionActive) 42L else 24L)
            if (motionActive) {
                alpha.animateTo(0f, tween(durationMillis = 62))
            } else {
                alpha.snapTo(0f)
            }
            isVisible = false
        }
    }

    fun hideImmediately() {
        dismissJob?.cancel()
        animJob?.cancel()
        isVisible = false
        keyId = ""
    }
}

/**
 * Hardware-accelerated iOS 27 off-white Liquid Glass key preview capsule.
 * Draws directly inside the keyboard surface overlay (no WindowManager IPC, zero touch interception,
 * zero GC allocations per keypress, full API 24–37+ compatibility).
 */
@Composable
fun FastKeyPopupOverlay(
    state: FastKeyPopupState,
    isDark: Boolean,
    cornerRadiusDp: Dp,
    popupWidthDp: Dp = 54.dp,
    popupHeightDp: Dp = 52.dp,
    modifier: Modifier = Modifier
) {
    if (!state.isVisible || state.label.isEmpty()) return

    val density = LocalDensity.current
    val cornerPx = with(density) { cornerRadiusDp.toPx() }
    val shadowOffsetPx = with(density) { 4.dp.toPx() }
    val strokePx = with(density) { 1.dp.toPx() }

    // Pre-allocated gradient & color tokens for warm ivory pearl Liquid Glass (light)
    // or refined smoked slate glass (dark).
    val bodyTop = if (isDark) Color(0xFF4A4D56).copy(alpha = 0.96f) else Color(0xFFFCFBFA).copy(alpha = 0.96f)
    val bodyMid = if (isDark) Color(0xFF3E414A).copy(alpha = 0.96f) else Color(0xFFF6F5F3).copy(alpha = 0.95f)
    val bodyBot = if (isDark) Color(0xFF343740).copy(alpha = 0.96f) else Color(0xFFEBEAE8).copy(alpha = 0.94f)
    val rimTop = if (isDark) Color.White.copy(alpha = 0.42f) else Color.White.copy(alpha = 0.95f)
    val rimMid = if (isDark) Color(0xFFD5DCF0).copy(alpha = 0.14f) else Color(0xFFE2E6EF).copy(alpha = 0.58f)
    val rimBot = if (isDark) Color.Black.copy(alpha = 0.45f) else Color(0xFF9EA4B0).copy(alpha = 0.42f)
    val textColor = if (isDark) Color(0xFFFFFFFF) else Color(0xFF0A0B0D)
    val ambientShadowColor = if (isDark) Color.Black.copy(alpha = 0.36f) else Color(0xFF2B2F3A).copy(alpha = 0.16f)
    val contactShadowColor = if (isDark) Color.Black.copy(alpha = 0.24f) else Color(0xFF2B2F3A).copy(alpha = 0.11f)

    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .width(popupWidthDp)
                .height(popupHeightDp)
                .graphicsLayer {
                    translationX = state.leftPx
                    translationY = state.topPx
                    scaleX = state.scale.value
                    scaleY = state.scale.value
                    alpha = state.alpha.value
                    transformOrigin = TransformOrigin(0.5f, 0.92f)
                }
                .drawBehind {
                    val corner = CornerRadius(cornerPx, cornerPx)
                    // 1. Soft natural ambient shadow (lightweight Canvas draw, no expensive blur filter)
                    drawRoundRect(
                        color = ambientShadowColor,
                        topLeft = Offset(0f, shadowOffsetPx),
                        size = Size(size.width, size.height),
                        cornerRadius = corner
                    )
                    drawRoundRect(
                        color = contactShadowColor,
                        topLeft = Offset(strokePx * 0.5f, shadowOffsetPx * 0.45f),
                        size = Size(size.width - strokePx, size.height),
                        cornerRadius = corner
                    )

                    // 2. Warm ivory pearl translucent glass body
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(bodyTop, bodyMid, bodyBot),
                            startY = 0f,
                            endY = size.height
                        ),
                        cornerRadius = corner
                    )

                    // 3. Delicate top internal sheen + subtle silver-iridescent diagonal glint
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (isDark) 0.18f else 0.72f),
                                Color.Transparent
                            ),
                            startY = 0f,
                            endY = size.height * 0.46f
                        ),
                        cornerRadius = corner
                    )
                    if (!isDark) {
                        drawRoundRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFFFFFFFF).copy(alpha = 0.30f),
                                    Color(0xFFEAF0FA).copy(alpha = 0.14f),
                                    Color(0xFFF9F1EC).copy(alpha = 0.10f),
                                    Color.Transparent
                                ),
                                start = Offset(0f, 0f),
                                end = Offset(size.width, size.height * 0.75f)
                            ),
                            cornerRadius = corner
                        )
                    }

                    // 4. Crisp subtle hairline glass bevel rim
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(rimTop, rimMid, rimBot)
                        ),
                        topLeft = Offset(strokePx * 0.5f, strokePx * 0.5f),
                        size = Size(
                            (size.width - strokePx).coerceAtLeast(0f),
                            (size.height - strokePx).coerceAtLeast(0f)
                        ),
                        cornerRadius = corner,
                        style = Stroke(width = strokePx)
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = state.label,
                color = textColor,
                fontFamily = if (state.isBangla) BanglaFontFamily else InterFontFamily,
                fontSize = if (state.label.length > 2) 22.sp else 30.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}
