package com.example.ime.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.GlassStyle
import com.example.data.GradientPalette
import com.example.data.KeyboardSettings
import com.example.data.KeyboardThemePreset

/**
 * Unified Liquid Glass & Material Physics Engine shared across the real Android IME,
 * every interactive preview, and companion Settings surfaces.
 *
 * Honors all 10 KeyboardThemePresets, GradientPalettes, Light/Dark mode,
 * Reduce Transparency, High Contrast, cornerRadiusDp, keySurfaceOpacity, and backgroundOpacity.
 */
@Immutable
data class GlassMaterialSpec(
    val preset: KeyboardThemePreset,
    val effectiveStyle: GlassStyle,
    val isDark: Boolean,
    val highContrast: Boolean,
    val surfaceAlpha: Float,
    val backgroundAlpha: Float,
    val reflectionAlpha: Float,
    val shadowAlpha: Float,
    val highlightAlpha: Float,
    val blurFactor: Float,
    val cornerRadiusDp: Float,
    val accentColor: Color,
    val trayGradient: Brush,
    val rimLightBrush: Brush,
    val topSpecularColor: Color
) {
    val isGlassActive: Boolean get() = effectiveStyle != GlassStyle.CLASSIC
    val keyCornerDp: Dp get() = cornerRadiusDp.dp
    val padCornerDp: Dp get() = (cornerRadiusDp + 2.5f).coerceAtMost(16f).dp
}

val LocalGlassMaterial = compositionLocalOf {
    resolveGlassMaterial(
        settings = KeyboardSettings(),
        isDark = false
    )
}

fun resolveGlassMaterial(
    settings: KeyboardSettings,
    isDark: Boolean
): GlassMaterialSpec {
    val preset = settings.activeThemePreset
    val effectiveDark = preset.forcesDark ?: isDark
    val effectiveStyle = when {
        settings.reduceTransparency -> GlassStyle.CLASSIC
        preset == KeyboardThemePreset.CLASSIC_LIGHT ||
            preset == KeyboardThemePreset.CLASSIC_DARK ||
            preset == KeyboardThemePreset.MINIMAL_MONOCHROME ||
            preset == KeyboardThemePreset.DEEP_AMOLED -> GlassStyle.CLASSIC
        else -> settings.glassStyle
    }

    val styleScale = when (effectiveStyle) {
        GlassStyle.LIQUID_GLASS -> 1.0f
        GlassStyle.SUBTLE_GLASS -> 0.56f
        GlassStyle.CLASSIC -> 0.0f
    }
    val intensity = settings.glassIntensity.coerceIn(0f, 1f) * styleScale

    val baseKeyOpacity = settings.keySurfaceOpacity.coerceIn(0.60f, 1.0f)
    val baseBgOpacity = settings.backgroundOpacity.coerceIn(0.55f, 1.0f)
    val baseTransparency = settings.glassTransparency.coerceIn(0f, 1f)

    val surfaceAlpha = when {
        effectiveStyle == GlassStyle.CLASSIC || settings.highContrast -> 1.0f
        preset == KeyboardThemePreset.CRYSTAL_GLASS ->
            (baseKeyOpacity.coerceAtLeast(0.88f) - baseTransparency * 0.06f).coerceIn(0.86f, 0.96f)
        preset == KeyboardThemePreset.FROSTED_GLASS ->
            (baseKeyOpacity.coerceAtLeast(0.92f) - baseTransparency * 0.03f).coerceIn(0.90f, 0.98f)
        preset == KeyboardThemePreset.SOFT_TRANSLUCENT ->
            (baseKeyOpacity.coerceAtLeast(0.88f) - baseTransparency * 0.05f).coerceIn(0.86f, 0.95f)
        effectiveStyle == GlassStyle.SUBTLE_GLASS ->
            (baseKeyOpacity.coerceAtLeast(0.92f) - baseTransparency * 0.04f).coerceIn(0.90f, 0.98f)
        preset == KeyboardThemePreset.LIQUID_GLASS && !effectiveDark ->
            (baseKeyOpacity.coerceAtLeast(0.98f) - baseTransparency * 0.01f).coerceIn(0.97f, 1.0f)
        else ->
            (baseKeyOpacity.coerceAtLeast(0.92f) - baseTransparency * 0.04f).coerceIn(0.90f, 0.98f)
    }

    // Keep the keyboard tray backdrop opaque/near-opaque so underlying host app text & bars never ghost through
    val backgroundAlpha = when {
        effectiveStyle == GlassStyle.CLASSIC || settings.highContrast -> 1.0f
        preset == KeyboardThemePreset.LIQUID_GLASS && !effectiveDark -> 1.0f
        else -> (baseBgOpacity.coerceAtLeast(0.96f) - baseTransparency * 0.02f).coerceIn(0.96f, 1.0f)
    }

    val reflectionAlpha = when {
        settings.highContrast -> if (preset == KeyboardThemePreset.DEEP_AMOLED) 0.35f else 0.18f
        preset == KeyboardThemePreset.DEEP_AMOLED -> (settings.glassReflectionIntensity * 0.42f).coerceIn(0.18f, 0.45f)
        preset == KeyboardThemePreset.CRYSTAL_GLASS -> (settings.glassReflectionIntensity * intensity * if (effectiveDark) 0.62f else 0.94f).coerceIn(0.12f, 0.92f)
        else -> (settings.glassReflectionIntensity * intensity * if (effectiveDark) 0.44f else 0.78f).coerceIn(0f, 0.85f)
    }

    val shadowAlpha = when (preset) {
        KeyboardThemePreset.MINIMAL_MONOCHROME -> (settings.glassShadowDepth * 0.36f).coerceIn(0.08f, 0.35f)
        KeyboardThemePreset.DEEP_AMOLED -> (settings.glassShadowDepth * 0.90f).coerceIn(0.45f, 0.96f)
        else -> (settings.glassShadowDepth * if (effectiveStyle == GlassStyle.CLASSIC) 0.56f else 0.76f).coerceIn(0.16f, 0.92f)
    }

    val highlightAlpha = (settings.glassHighlightIntensity * intensity * if (effectiveDark) 0.32f else 0.62f)
        .coerceIn(0f, 0.68f)

    val blurFactor = (settings.glassBlurIntensity * styleScale).coerceIn(0f, 1f)

    val palette = GradientPalette.entries.getOrElse(settings.customGradientIndex) { GradientPalette.AURORA }
    val accentColor = when (preset) {
        KeyboardThemePreset.CUSTOM_GRADIENT -> Color(palette.accentHex)
        KeyboardThemePreset.MINIMAL_MONOCHROME -> if (effectiveDark) Color(0xFFE5E5EA) else Color(0xFF1C1C1E)
        KeyboardThemePreset.SOFT_NEUTRAL -> Color(0xFF5D6B5E)
        KeyboardThemePreset.CRYSTAL_GLASS -> if (effectiveDark) Color(0xFF64D2FF) else Color(0xFF0071E3)
        KeyboardThemePreset.DEEP_AMOLED -> Color(0xFF0A84FF)
        else -> if (effectiveDark) Color(0xFF0A84FF) else Color(0xFF007AFF)
    }

    val trayStops: List<Color> = when (preset) {
        KeyboardThemePreset.DEEP_AMOLED -> listOf(
            Color(0xFF000000),
            Color(0xFF000000),
            Color(0xFF040406)
        )
        KeyboardThemePreset.MINIMAL_MONOCHROME -> if (effectiveDark) {
            listOf(Color(0xFF111111), Color(0xFF0F0F0F))
        } else {
            listOf(Color(0xFFF2F2F2), Color(0xFFEBEBEB))
        }
        KeyboardThemePreset.SOFT_NEUTRAL -> listOf(
            Color(0xFFEAE4DC).copy(alpha = backgroundAlpha),
            Color(0xFFDFD8CE).copy(alpha = backgroundAlpha),
            Color(0xFFD5CDC2).copy(alpha = backgroundAlpha)
        )
        KeyboardThemePreset.CUSTOM_GRADIENT -> {
            val raw = if (effectiveDark) palette.darkStops else palette.lightStops
            raw.map { Color(it).copy(alpha = backgroundAlpha) }
        }
        KeyboardThemePreset.CRYSTAL_GLASS -> if (effectiveDark) {
            listOf(
                Color(0xFF232834).copy(alpha = backgroundAlpha.coerceAtLeast(0.96f)),
                Color(0xFF151923).copy(alpha = backgroundAlpha.coerceAtLeast(0.98f)),
                Color(0xFF0F121A).copy(alpha = 1.0f)
            )
        } else {
            listOf(
                Color(0xFFECF1F8).copy(alpha = backgroundAlpha.coerceAtLeast(0.96f)),
                Color(0xFFD9E1EE).copy(alpha = backgroundAlpha.coerceAtLeast(0.98f)),
                Color(0xFFCAD3E4).copy(alpha = 1.0f)
            )
        }
        KeyboardThemePreset.FROSTED_GLASS -> if (effectiveDark) {
            listOf(
                Color(0xFF2B2B30).copy(alpha = backgroundAlpha.coerceAtLeast(0.97f)),
                Color(0xFF212126).copy(alpha = backgroundAlpha.coerceAtLeast(0.98f)),
                Color(0xFF1B1B20).copy(alpha = 1.0f)
            )
        } else {
            listOf(
                Color(0xFFE9ECF2).copy(alpha = backgroundAlpha.coerceAtLeast(0.97f)),
                Color(0xFFDDE0E7).copy(alpha = backgroundAlpha.coerceAtLeast(0.98f)),
                Color(0xFFD3D7DF).copy(alpha = 1.0f)
            )
        }
        KeyboardThemePreset.SOFT_TRANSLUCENT -> if (effectiveDark) {
            listOf(
                Color(0xFF24262E).copy(alpha = backgroundAlpha.coerceAtLeast(0.96f)),
                Color(0xFF1B1D24).copy(alpha = backgroundAlpha.coerceAtLeast(0.99f))
            )
        } else {
            listOf(
                Color(0xFFEAEFF7).copy(alpha = backgroundAlpha.coerceAtLeast(0.96f)),
                Color(0xFFD7DCE6).copy(alpha = backgroundAlpha.coerceAtLeast(0.99f))
            )
        }
        KeyboardThemePreset.CLASSIC_DARK -> listOf(Color(0xFF1B1B1D), Color(0xFF1B1B1D))
        KeyboardThemePreset.CLASSIC_LIGHT -> listOf(Color(0xFFD1D3D9), Color(0xFFD1D3D9))
        KeyboardThemePreset.LIQUID_GLASS -> if (effectiveDark) {
            if (effectiveStyle == GlassStyle.CLASSIC) {
                listOf(Color(0xFF1B1B1D), Color(0xFF1B1B1D))
            } else {
                listOf(
                    Color(0xFF25262E).copy(alpha = 0.99f),
                    Color(0xFF1B1B21).copy(alpha = 1.0f),
                    Color(0xFF131318).copy(alpha = 1.0f)
                )
            }
        } else {
            if (effectiveStyle == GlassStyle.CLASSIC) {
                listOf(Color(0xFFD1D3D9), Color(0xFFD1D3D9))
            } else {
                listOf(
                    Color(0xFFC9CDD3),
                    Color(0xFFC5C9CF),
                    Color(0xFFC1C6CD)
                )
            }
        }
    }

    val trayGradient = if (preset == KeyboardThemePreset.CUSTOM_GRADIENT) {
        Brush.linearGradient(
            colors = trayStops,
            start = Offset(0f, 0f),
            end = Offset(720f, 920f)
        )
    } else {
        Brush.verticalGradient(colors = trayStops)
    }

    val rimLightBrush = if (effectiveDark) {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = (reflectionAlpha * 0.65f).coerceAtMost(0.48f)),
                Color.White.copy(alpha = (reflectionAlpha * 0.14f).coerceAtMost(0.14f)),
                Color.Black.copy(alpha = (shadowAlpha * 0.34f).coerceAtMost(0.40f))
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = (reflectionAlpha * 0.96f).coerceAtMost(0.86f)),
                Color.White.copy(alpha = (reflectionAlpha * 0.34f).coerceAtMost(0.40f)),
                Color(0xFF5D6470).copy(alpha = (shadowAlpha * 0.24f).coerceAtMost(0.26f))
            )
        )
    }

    val topSpecularColor = if (effectiveDark) {
        Color.White.copy(alpha = (highlightAlpha * 0.46f).coerceAtMost(0.34f))
    } else {
        Color.White.copy(alpha = (highlightAlpha * 0.92f).coerceAtMost(0.76f))
    }

    return GlassMaterialSpec(
        preset = preset,
        effectiveStyle = effectiveStyle,
        isDark = effectiveDark,
        highContrast = settings.highContrast,
        surfaceAlpha = surfaceAlpha,
        backgroundAlpha = backgroundAlpha,
        reflectionAlpha = reflectionAlpha,
        shadowAlpha = shadowAlpha,
        highlightAlpha = highlightAlpha,
        blurFactor = blurFactor,
        cornerRadiusDp = settings.cornerRadiusDp.coerceIn(4f, 14f),
        accentColor = accentColor,
        trayGradient = trayGradient,
        rimLightBrush = rimLightBrush,
        topSpecularColor = topSpecularColor
    )
}

/**
 * Reusable Liquid Glass container modifier for companion Settings cards, popups, panels, and floating bars.
 * Falls back cleanly to crisp elevated solid surfaces in Classic / Reduce Transparency modes.
 */
@Composable
fun Modifier.liquidGlassCard(
    material: GlassMaterialSpec,
    shape: Shape,
    elevation: Dp = 6.dp
): Modifier {
    val bgColor = if (material.isDark) {
        when {
            material.preset == KeyboardThemePreset.DEEP_AMOLED -> Color(0xFF0A0A0C)
            material.isGlassActive -> Color(0xFF23242B).copy(alpha = material.surfaceAlpha.coerceAtLeast(0.78f))
            else -> Color(0xFF1C1C1E)
        }
    } else {
        when {
            material.preset == KeyboardThemePreset.SOFT_NEUTRAL -> Color(0xFFF8F4EE).copy(alpha = material.surfaceAlpha.coerceAtLeast(0.88f))
            material.isGlassActive -> Color(0xFFFFFFFF).copy(alpha = material.surfaceAlpha.coerceAtLeast(0.82f))
            else -> Color(0xFFFFFFFF)
        }
    }

    return if (material.isGlassActive) {
        this
            .shadow(
                elevation = elevation * (0.4f + material.shadowAlpha * 0.7f),
                shape = shape,
                ambientColor = Color.Black.copy(alpha = if (material.isDark) 0.42f else 0.14f),
                spotColor = Color.Black.copy(alpha = if (material.isDark) 0.42f else 0.12f)
            )
            .clip(shape)
            .background(bgColor)
            .border(width = 0.85.dp, brush = material.rimLightBrush, shape = shape)
            .drawBehind {
                if (material.highlightAlpha > 0.04f) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                material.topSpecularColor.copy(alpha = material.highlightAlpha * 0.24f),
                                Color.Transparent
                            ),
                            endY = size.height * 0.28f
                        )
                    )
                }
            }
    } else {
        this
            .clip(shape)
            .background(bgColor)
            .then(
                if (material.highContrast || material.preset == KeyboardThemePreset.DEEP_AMOLED) {
                    Modifier.border(
                        width = 0.85.dp,
                        color = if (material.isDark) Color.White.copy(alpha = if (material.highContrast) 0.45f else 0.14f)
                        else Color.Black.copy(alpha = 0.30f),
                        shape = shape
                    )
                } else Modifier
            )
    }
}

/**
 * Multi-layer directional Liquid Glass keycap physics drawn directly in DrawScope (zero extra Compose nodes).
 * Renders convex top specular sheen, subtle inner lower shading, hairline rim light, and
 * touch-responsive illumination on press.
 */
fun Modifier.liquidKeySheen(
    material: GlassMaterialSpec,
    cornerRadiusPx: Float,
    isPressed: Boolean,
    isPrimaryBlue: Boolean,
    isSpecialKey: Boolean = false
): Modifier = this.drawBehind {
    val corner = CornerRadius(cornerRadiusPx, cornerRadiusPx)
    val showAmoledBorder = material.preset == KeyboardThemePreset.DEEP_AMOLED

    if (material.isGlassActive) {
        val topAlpha = when {
            isPressed -> material.highlightAlpha * if (material.isDark) 0.50f else 0.72f
            isPrimaryBlue -> material.highlightAlpha * 0.42f
            isSpecialKey -> material.highlightAlpha * if (material.isDark) 0.16f else 0.38f
            material.isDark -> material.highlightAlpha * 0.26f
            else -> material.highlightAlpha * 0.58f
        }.coerceIn(0f, 0.58f)

        if (topAlpha > 0.02f) {
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = topAlpha),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = size.height * 0.46f
                ),
                cornerRadius = corner
            )
        }

        // Subtle convex bottom inner shading for physical keycap curvature
        val isMinimalPearl = material.preset == KeyboardThemePreset.LIQUID_GLASS && !material.isDark
        val bottomShade = if (isPressed) 0.03f else if (material.isDark) 0.16f else if (isMinimalPearl) 0.03f else 0.055f
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    Color.Black.copy(alpha = bottomShade * (0.5f + material.shadowAlpha * 0.5f))
                ),
                startY = size.height * 0.65f,
                endY = size.height
            ),
            cornerRadius = corner
        )

        // Hairline specular bevel rim
        val rimAlpha = (material.reflectionAlpha * if (isPressed) 0.88f else if (isMinimalPearl) 0.36f else if (isSpecialKey) 0.38f else 0.54f)
            .coerceIn(0f, 0.72f)
        if (rimAlpha > 0.03f) {
            drawRoundRect(
                brush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = rimAlpha),
                        Color.White.copy(alpha = rimAlpha * 0.16f),
                        Color.Black.copy(alpha = if (material.isDark) 0.24f else if (isMinimalPearl) 0.05f else 0.09f)
                    )
                ),
                topLeft = Offset(0.55f, 0.55f),
                size = Size((size.width - 1.1f).coerceAtLeast(0f), (size.height - 1.1f).coerceAtLeast(0f)),
                cornerRadius = corner,
                style = Stroke(width = if (isPressed) 1.4f else 0.9f)
            )
        }
    } else if (showAmoledBorder || material.highContrast) {
        drawRoundRect(
            color = if (material.isDark) {
                Color.White.copy(alpha = if (material.highContrast) 0.42f else if (isPressed) 0.40f else 0.16f)
            } else {
                Color.Black.copy(alpha = 0.24f)
            },
            topLeft = Offset(0.5f, 0.5f),
            size = Size((size.width - 1f).coerceAtLeast(0f), (size.height - 1f).coerceAtLeast(0f)),
            cornerRadius = corner,
            style = Stroke(width = 1.0f)
        )
    }

    // Subtle press-in radial lighting pulse from top-center of keycap
    if (isPressed && (material.isGlassActive || material.preset == KeyboardThemePreset.DEEP_AMOLED)) {
        drawRoundRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (material.isDark) 0.22f else 0.35f),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.5f, size.height * 0.28f),
                radius = size.maxDimension * 0.72f
            ),
            cornerRadius = corner
        )
    }
}

object LiquidGlassHelper {
    @Composable
    fun Modifier.applyCard(material: GlassMaterialSpec, shape: Shape): Modifier =
        this.liquidGlassCard(material = material, shape = shape, elevation = 5.dp)
}
