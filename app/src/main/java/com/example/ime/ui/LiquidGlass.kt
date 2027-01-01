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
import com.example.ime.PerformanceTier

/**
 * Unified iOS 27 Liquid Glass × ColorOS 17 Living Flow material physics engine
 * shared across the real Android IME, interactive previews, and companion app surfaces.
 *
 * Implements a true 3-layer depth hierarchy:
 * - Layer 0 (Keyboard Tray): genuinely translucent glass letting the host app show through
 *   via Android 12+ cross-window blur or frosted translucent tint fallback.
 * - Layer 1 (Keycaps & Suggestion Capsule): medium frosted pearl/smoked glass for crisp legibility.
 * - Layer 2 (Floating Popups, Menus, Dialogs): crisp high-clarity frosted glass with Contour Glow rim.
 *
 * Classic presets, Reduce Transparency, High Contrast, Deep AMOLED, and Minimal Monochrome
 * stay strictly solid (1.0f alpha) for accessibility and OLED purity.
 */
@Immutable
data class GlassMaterialSpec(
    val preset: KeyboardThemePreset,
    val effectiveStyle: GlassStyle,
    val isDark: Boolean,
    val highContrast: Boolean,
    val surfaceAlpha: Float,
    val backgroundAlpha: Float,
    val popupAlpha: Float,
    val reflectionAlpha: Float,
    val shadowAlpha: Float,
    val highlightAlpha: Float,
    val blurFactor: Float,
    val cornerRadiusDp: Float,
    val accentColor: Color,
    val trayGradient: Brush,
    val rimLightBrush: Brush,
    val contourGlowBrush: Brush,
    val contourGlowAlpha: Float,
    val topSpecularColor: Color,
    val refractionHighlightColor: Color,
    val liveBlurActive: Boolean = false,
    val dynamicLightTrailActive: Boolean = false,
    val glassTintStrength: Float = 0.36f,
    val backgroundVisibilityLevel: Float = 0.64f,
    val perAppOpacityOverride: Float? = null,
    val performanceTier: PerformanceTier = PerformanceTier.NORMAL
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
    isDark: Boolean,
    liveBlurActive: Boolean = false,
    performanceTier: PerformanceTier = PerformanceTier.NORMAL,
    hostPackageName: String? = null
): GlassMaterialSpec {
    val preset = settings.activeThemePreset
    val effectiveDark = preset.forcesDark ?: isDark
    val effectiveStyle = when {
        settings.reduceTransparency || settings.highContrast -> GlassStyle.CLASSIC
        preset == KeyboardThemePreset.CLASSIC_LIGHT ||
            preset == KeyboardThemePreset.CLASSIC_DARK ||
            preset == KeyboardThemePreset.MINIMAL_MONOCHROME ||
            preset == KeyboardThemePreset.DEEP_AMOLED -> GlassStyle.CLASSIC
        else -> settings.glassStyle
    }

    val styleScale = when (effectiveStyle) {
        GlassStyle.LIQUID_GLASS -> 1.0f
        GlassStyle.SUBTLE_GLASS -> 0.58f
        GlassStyle.CLASSIC -> 0.0f
    }
    val tierScale = when (performanceTier) {
        PerformanceTier.NORMAL -> 1.0f
        PerformanceTier.CONSERVATIVE -> 0.72f
        PerformanceTier.CRITICAL -> 0.35f
    }
    val intensity = settings.glassIntensity.coerceIn(0f, 1f) * styleScale

    val normalizedPkg = hostPackageName?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
    val perAppOverride = normalizedPkg?.let { settings.perAppGlassProfiles[it] }?.coerceIn(0.25f, 1.0f)

    val baseKeyOpacity = settings.keySurfaceOpacity.coerceIn(0.40f, 1.0f)
    val baseBgOpacity = (perAppOverride ?: settings.backgroundOpacity).coerceIn(0.25f, 1.0f)
    val baseTransparency = settings.glassTransparency.coerceIn(0f, 1f)
    val visibilityLevel = settings.backgroundVisibilityLevel.coerceIn(0f, 1f)
    val tintStrength = settings.glassTintStrength.coerceIn(0f, 1f)

    // Layer 1: Keycap frosted glass — readable contrast over colorful real app content
    val surfaceAlpha = when {
        effectiveStyle == GlassStyle.CLASSIC || settings.highContrast -> 1.0f
        preset == KeyboardThemePreset.CRYSTAL_GLASS ->
            (baseKeyOpacity - baseTransparency * 0.10f - if (liveBlurActive) 0.06f else 0f).coerceIn(0.54f, 0.90f)
        preset == KeyboardThemePreset.FROSTED_GLASS ->
            (baseKeyOpacity + 0.04f - if (liveBlurActive) 0.05f else 0f).coerceIn(0.68f, 0.94f)
        preset == KeyboardThemePreset.SOFT_TRANSLUCENT ->
            (baseKeyOpacity - baseTransparency * 0.08f - if (liveBlurActive) 0.05f else 0f).coerceIn(0.56f, 0.90f)
        effectiveStyle == GlassStyle.SUBTLE_GLASS ->
            (baseKeyOpacity + 0.08f).coerceIn(0.70f, 0.96f)
        else -> {
            val blurEase = if (liveBlurActive) 0.05f else 0.0f
            (baseKeyOpacity - blurEase - visibilityLevel * 0.06f + tintStrength * 0.05f).coerceIn(0.60f, 0.92f)
        }
    }

    // Layer 0: Keyboard tray backdrop — genuinely translucent so the host app shows through!
    val backgroundAlpha = when {
        effectiveStyle == GlassStyle.CLASSIC || settings.highContrast -> 1.0f
        perAppOverride != null -> perAppOverride.coerceIn(0.28f, 0.96f)
        else -> {
            val presetBias = when (preset) {
                KeyboardThemePreset.CRYSTAL_GLASS -> -0.10f
                KeyboardThemePreset.SOFT_TRANSLUCENT -> -0.05f
                KeyboardThemePreset.FROSTED_GLASS -> +0.10f
                KeyboardThemePreset.SOFT_NEUTRAL -> +0.12f
                else -> 0.0f
            }
            val liveBlurEase = if (liveBlurActive) -0.08f else +0.06f
            val subtleBump = if (effectiveStyle == GlassStyle.SUBTLE_GLASS) +0.12f else 0.0f
            val raw = baseBgOpacity + presetBias + liveBlurEase + subtleBump +
                (tintStrength - 0.36f) * 0.14f - (visibilityLevel - 0.64f) * 0.18f
            raw.coerceIn(if (liveBlurActive) 0.32f else 0.44f, 0.88f)
        }
    }

    // Layer 2: Floating popups, menus, dialogs — crisp high-clarity glass
    val popupAlpha = when {
        effectiveStyle == GlassStyle.CLASSIC || settings.highContrast -> 1.0f
        liveBlurActive -> (surfaceAlpha + 0.12f).coerceIn(0.80f, 0.93f)
        else -> (surfaceAlpha + 0.16f).coerceIn(0.85f, 0.96f)
    }

    val reflectionAlpha = when {
        settings.highContrast -> if (preset == KeyboardThemePreset.DEEP_AMOLED) 0.35f else 0.18f
        preset == KeyboardThemePreset.DEEP_AMOLED -> (settings.glassReflectionIntensity * 0.42f).coerceIn(0.18f, 0.45f)
        preset == KeyboardThemePreset.CRYSTAL_GLASS ->
            (settings.glassReflectionIntensity * intensity * if (effectiveDark) 0.68f else 0.96f).coerceIn(0.16f, 0.96f)
        else -> (settings.glassReflectionIntensity * intensity * if (effectiveDark) 0.50f else 0.82f).coerceIn(0f, 0.88f)
    }

    val shadowAlpha = when (preset) {
        KeyboardThemePreset.MINIMAL_MONOCHROME -> (settings.glassShadowDepth * 0.36f).coerceIn(0.08f, 0.35f)
        KeyboardThemePreset.DEEP_AMOLED -> (settings.glassShadowDepth * 0.90f).coerceIn(0.45f, 0.96f)
        else -> (settings.glassShadowDepth * if (effectiveStyle == GlassStyle.CLASSIC) 0.56f else 0.72f).coerceIn(0.16f, 0.88f)
    }

    val highlightAlpha = (settings.glassHighlightIntensity * intensity * tierScale * if (effectiveDark) 0.36f else 0.66f)
        .coerceIn(0f, 0.72f)

    val blurFactor = if (effectiveStyle == GlassStyle.CLASSIC || performanceTier == PerformanceTier.CRITICAL) {
        0f
    } else {
        (settings.glassBlurIntensity * styleScale * tierScale).coerceIn(0f, 1f)
    }

    val palette = GradientPalette.entries.getOrElse(settings.customGradientIndex) { GradientPalette.AURORA }
    val accentColor = when (preset) {
        KeyboardThemePreset.CUSTOM_GRADIENT -> Color(palette.accentHex)
        KeyboardThemePreset.MINIMAL_MONOCHROME -> if (effectiveDark) Color(0xFFE5E5EA) else Color(0xFF1C1C1E)
        KeyboardThemePreset.SOFT_NEUTRAL -> Color(0xFF5D6B5E)
        KeyboardThemePreset.CRYSTAL_GLASS -> if (effectiveDark) Color(0xFF64D2FF) else Color(0xFF0071E3)
        KeyboardThemePreset.DEEP_AMOLED -> Color(0xFF0A84FF)
        else -> if (effectiveDark) Color(0xFF0A84FF) else Color(0xFF007AFF)
    }

    val contourGlowAlpha = if (!settings.contourGlowEnabled || effectiveStyle == GlassStyle.CLASSIC || settings.highContrast) {
        0f
    } else {
        (settings.contourGlowIntensity.coerceIn(0f, 1f) * styleScale * tierScale * if (effectiveDark) 0.78f else 0.86f)
            .coerceIn(0f, 0.86f)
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
            Color(0xFFEFEAE2).copy(alpha = backgroundAlpha),
            Color(0xFFE4DDD3).copy(alpha = (backgroundAlpha + 0.04f).coerceAtMost(1f)),
            Color(0xFFDAD1C6).copy(alpha = (backgroundAlpha + 0.07f).coerceAtMost(1f))
        )
        KeyboardThemePreset.CUSTOM_GRADIENT -> {
            val raw = if (effectiveDark) palette.darkStops else palette.lightStops
            raw.mapIndexed { idx, hex ->
                val step = (idx * 0.03f)
                Color(hex).copy(alpha = (backgroundAlpha + step).coerceAtMost(1f))
            }
        }
        KeyboardThemePreset.CRYSTAL_GLASS -> if (effectiveDark) {
            listOf(
                Color(0xFF283044).copy(alpha = (backgroundAlpha - 0.05f).coerceAtLeast(0.26f)),
                Color(0xFF181D2B).copy(alpha = backgroundAlpha),
                Color(0xFF10141F).copy(alpha = (backgroundAlpha + 0.06f).coerceAtMost(0.95f))
            )
        } else {
            listOf(
                Color(0xFFF6F9FF).copy(alpha = (backgroundAlpha - 0.05f).coerceAtLeast(0.26f)),
                Color(0xFFE7EEF9).copy(alpha = backgroundAlpha),
                Color(0xFFD7E1F2).copy(alpha = (backgroundAlpha + 0.06f).coerceAtMost(0.95f))
            )
        }
        KeyboardThemePreset.FROSTED_GLASS -> if (effectiveDark) {
            listOf(
                Color(0xFF2F3038).copy(alpha = backgroundAlpha),
                Color(0xFF22232A).copy(alpha = (backgroundAlpha + 0.04f).coerceAtMost(0.95f)),
                Color(0xFF191A21).copy(alpha = (backgroundAlpha + 0.08f).coerceAtMost(0.96f))
            )
        } else {
            listOf(
                Color(0xFFF3F5FA).copy(alpha = backgroundAlpha),
                Color(0xFFE6EAF2).copy(alpha = (backgroundAlpha + 0.04f).coerceAtMost(0.95f)),
                Color(0xFFD9DEE9).copy(alpha = (backgroundAlpha + 0.08f).coerceAtMost(0.96f))
            )
        }
        KeyboardThemePreset.SOFT_TRANSLUCENT -> if (effectiveDark) {
            listOf(
                Color(0xFF252936).copy(alpha = (backgroundAlpha - 0.04f).coerceAtLeast(0.28f)),
                Color(0xFF1B1E28).copy(alpha = (backgroundAlpha + 0.04f).coerceAtMost(0.94f))
            )
        } else {
            listOf(
                Color(0xFFF2F6FC).copy(alpha = (backgroundAlpha - 0.04f).coerceAtLeast(0.28f)),
                Color(0xFFDCE4F2).copy(alpha = (backgroundAlpha + 0.04f).coerceAtMost(0.94f))
            )
        }
        KeyboardThemePreset.CLASSIC_DARK -> listOf(Color(0xFF1B1B1D), Color(0xFF1B1B1D))
        KeyboardThemePreset.CLASSIC_LIGHT -> listOf(Color(0xFFD1D3D9), Color(0xFFD1D3D9))
        KeyboardThemePreset.LIQUID_GLASS -> if (effectiveDark) {
            if (effectiveStyle == GlassStyle.CLASSIC) {
                listOf(Color(0xFF1B1B1D), Color(0xFF1B1B1D))
            } else {
                listOf(
                    Color(0xFF2C2F3A).copy(alpha = (backgroundAlpha - 0.04f).coerceAtLeast(0.28f)),
                    Color(0xFF1D1F28).copy(alpha = backgroundAlpha),
                    Color(0xFF14161E).copy(alpha = (backgroundAlpha + 0.08f).coerceAtMost(0.94f))
                )
            }
        } else {
            if (effectiveStyle == GlassStyle.CLASSIC) {
                listOf(Color(0xFFD1D3D9), Color(0xFFD1D3D9))
            } else {
                listOf(
                    Color(0xFFF7F7F9).copy(alpha = (backgroundAlpha - 0.04f).coerceAtLeast(0.28f)),
                    Color(0xFFECEEF3).copy(alpha = backgroundAlpha),
                    Color(0xFFE0E3EB).copy(alpha = (backgroundAlpha + 0.08f).coerceAtMost(0.94f))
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
                Color.White.copy(alpha = (reflectionAlpha * 0.72f).coerceAtMost(0.56f)),
                Color.White.copy(alpha = (reflectionAlpha * 0.16f).coerceAtMost(0.18f)),
                Color.Black.copy(alpha = (shadowAlpha * 0.34f).coerceAtMost(0.40f))
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = (reflectionAlpha * 0.98f).coerceAtMost(0.92f)),
                Color.White.copy(alpha = (reflectionAlpha * 0.38f).coerceAtMost(0.44f)),
                Color(0xFF5D6470).copy(alpha = (shadowAlpha * 0.22f).coerceAtMost(0.24f))
            )
        )
    }

    // ColorOS 17 Living Flow Contour Glow — subtle luminous pearl/accent edge refraction
    val contourGlowBrush = if (effectiveDark) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = contourGlowAlpha * 0.78f),
                accentColor.copy(alpha = contourGlowAlpha * 0.42f),
                Color.White.copy(alpha = contourGlowAlpha * 0.18f),
                accentColor.copy(alpha = contourGlowAlpha * 0.32f)
            ),
            start = Offset(0f, 0f),
            end = Offset(480f, 360f)
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = contourGlowAlpha * 0.96f),
                Color(0xFFE4EEFF).copy(alpha = contourGlowAlpha * 0.56f),
                accentColor.copy(alpha = contourGlowAlpha * 0.26f),
                Color.White.copy(alpha = contourGlowAlpha * 0.68f)
            ),
            start = Offset(0f, 0f),
            end = Offset(480f, 360f)
        )
    }

    val topSpecularColor = if (effectiveDark) {
        Color.White.copy(alpha = (highlightAlpha * 0.50f).coerceAtMost(0.38f))
    } else {
        Color.White.copy(alpha = (highlightAlpha * 0.94f).coerceAtMost(0.82f))
    }

    val refractionHighlightColor = if (effectiveDark) {
        accentColor.copy(alpha = (contourGlowAlpha * 0.28f).coerceAtMost(0.24f))
    } else {
        Color.White.copy(alpha = (highlightAlpha * 0.70f).coerceAtMost(0.58f))
    }

    return GlassMaterialSpec(
        preset = preset,
        effectiveStyle = effectiveStyle,
        isDark = effectiveDark,
        highContrast = settings.highContrast,
        surfaceAlpha = surfaceAlpha,
        backgroundAlpha = backgroundAlpha,
        popupAlpha = popupAlpha,
        reflectionAlpha = reflectionAlpha,
        shadowAlpha = shadowAlpha,
        highlightAlpha = highlightAlpha,
        blurFactor = blurFactor,
        cornerRadiusDp = settings.cornerRadiusDp.coerceIn(4f, 14f),
        accentColor = accentColor,
        trayGradient = trayGradient,
        rimLightBrush = rimLightBrush,
        contourGlowBrush = contourGlowBrush,
        contourGlowAlpha = contourGlowAlpha,
        topSpecularColor = topSpecularColor,
        refractionHighlightColor = refractionHighlightColor,
        liveBlurActive = liveBlurActive,
        dynamicLightTrailActive = settings.dynamicLightTrailEnabled &&
            settings.livingFlowEnabled &&
            performanceTier == PerformanceTier.NORMAL,
        glassTintStrength = tintStrength,
        backgroundVisibilityLevel = visibilityLevel,
        perAppOpacityOverride = perAppOverride,
        performanceTier = performanceTier
    )
}

/**
 * Reusable Liquid Glass × Living Flow container modifier for companion Settings cards,
 * floating navigation capsules, dialogs, popups, and panels.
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
            material.isGlassActive -> Color(0xFF232632).copy(alpha = material.popupAlpha.coerceIn(0.68f, 0.90f))
            else -> Color(0xFF1C1C1E)
        }
    } else {
        when {
            material.preset == KeyboardThemePreset.SOFT_NEUTRAL ->
                Color(0xFFFBF7F1).copy(alpha = material.popupAlpha.coerceIn(0.76f, 0.93f))
            material.isGlassActive -> Color(0xFFFFFFFF).copy(alpha = material.popupAlpha.coerceIn(0.72f, 0.92f))
            else -> Color(0xFFFFFFFF)
        }
    }

    return if (material.isGlassActive) {
        val borderBrush = if (material.contourGlowAlpha > 0.05f) material.contourGlowBrush else material.rimLightBrush
        this
            .shadow(
                elevation = elevation * (0.45f + material.shadowAlpha * 0.72f),
                shape = shape,
                ambientColor = Color.Black.copy(alpha = if (material.isDark) 0.44f else 0.14f),
                spotColor = material.accentColor.copy(alpha = if (material.isDark) 0.18f else 0.08f)
            )
            .clip(shape)
            .background(bgColor)
            .border(width = if (material.contourGlowAlpha > 0.15f) 1.0.dp else 0.85.dp, brush = borderBrush, shape = shape)
            .drawBehind {
                // Soft top specular glass reflection
                if (material.highlightAlpha > 0.04f) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                material.topSpecularColor.copy(alpha = material.highlightAlpha * 0.28f),
                                Color.Transparent
                            ),
                            endY = size.height * 0.34f
                        )
                    )
                }
                // Ambient corner light diffusion (Living Flow condensed light)
                if (material.contourGlowAlpha > 0.08f && material.performanceTier != PerformanceTier.CRITICAL) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                material.refractionHighlightColor.copy(alpha = material.contourGlowAlpha * 0.24f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.14f, 0f),
                            radius = size.maxDimension * 0.52f
                        ),
                        radius = size.maxDimension * 0.52f,
                        center = Offset(size.width * 0.14f, 0f)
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
 * Multi-layer directional Liquid Glass × Living Flow keycap physics drawn directly in DrawScope
 * (zero extra Compose nodes, zero per-key blur). Renders:
 * 1. Convex top specular sheen
 * 2. Subtle inner lower refraction caustic arc
 * 3. Luminous Contour Glow bevel rim (brightens smoothly on press)
 * 4. Press-in radial condensed light pulse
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
            isPressed -> material.highlightAlpha * if (material.isDark) 0.56f else 0.78f
            isPrimaryBlue -> material.highlightAlpha * 0.46f
            isSpecialKey -> material.highlightAlpha * if (material.isDark) 0.18f else 0.42f
            material.isDark -> material.highlightAlpha * 0.28f
            else -> material.highlightAlpha * 0.62f
        }.coerceIn(0f, 0.62f)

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

        // Subtle lower refraction caustic reflection for authentic convex optical glass
        if (!isPressed && material.performanceTier != PerformanceTier.CRITICAL && material.contourGlowAlpha > 0.04f) {
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = if (material.isDark) 0.07f else 0.26f)
                    ),
                    startY = size.height * 0.78f,
                    endY = size.height
                ),
                cornerRadius = corner
            )
        }

        // Subtle bottom inner depth shading
        val isMinimalPearl = material.preset == KeyboardThemePreset.LIQUID_GLASS && !material.isDark
        val bottomShade = if (isPressed) 0.03f else if (material.isDark) 0.18f else if (isMinimalPearl) 0.04f else 0.06f
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    Color.Black.copy(alpha = bottomShade * (0.5f + material.shadowAlpha * 0.5f))
                ),
                startY = size.height * 0.66f,
                endY = size.height
            ),
            cornerRadius = corner
        )

        // Hairline specular & Living Flow Contour Glow rim
        val rimBoost = if (isPressed) 1.0f else if (isMinimalPearl) 0.58f else if (isSpecialKey) 0.46f else 0.68f
        val rimAlpha = (maxOf(material.reflectionAlpha, material.contourGlowAlpha) * rimBoost).coerceIn(0f, 0.88f)
        if (rimAlpha > 0.03f) {
            val useAccentTint = isPressed && material.contourGlowAlpha > 0.08f
            val rimColors = if (useAccentTint) {
                listOf(
                    Color.White.copy(alpha = rimAlpha),
                    material.accentColor.copy(alpha = (rimAlpha * 0.58f).coerceAtMost(0.65f)),
                    Color.White.copy(alpha = rimAlpha * 0.42f)
                )
            } else {
                listOf(
                    Color.White.copy(alpha = rimAlpha),
                    Color.White.copy(alpha = rimAlpha * 0.22f),
                    Color.Black.copy(alpha = if (material.isDark) 0.26f else if (isMinimalPearl) 0.07f else 0.10f)
                )
            }
            drawRoundRect(
                brush = Brush.verticalGradient(rimColors),
                topLeft = Offset(0.55f, 0.55f),
                size = Size((size.width - 1.1f).coerceAtLeast(0f), (size.height - 1.1f).coerceAtLeast(0f)),
                cornerRadius = corner,
                style = Stroke(width = if (isPressed) 1.6f else 0.95f)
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

    // Condensed light press-in radial pulse from top-center of keycap
    if (isPressed && (material.isGlassActive || material.preset == KeyboardThemePreset.DEEP_AMOLED)) {
        val pulseCore = if (material.contourGlowAlpha > 0.12f) {
            Color.White.copy(alpha = if (material.isDark) 0.30f else 0.44f)
        } else {
            Color.White.copy(alpha = if (material.isDark) 0.22f else 0.34f)
        }
        drawRoundRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    pulseCore,
                    material.accentColor.copy(alpha = if (material.contourGlowAlpha > 0.1f) 0.10f else 0f),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.5f, size.height * 0.28f),
                radius = size.maxDimension * 0.78f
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
