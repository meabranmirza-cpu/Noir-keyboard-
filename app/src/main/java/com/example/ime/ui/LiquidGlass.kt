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
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.GlassStyle
import com.example.data.GradientPalette
import com.example.data.KeyboardSettings
import com.example.data.KeyboardThemePreset
import com.example.ime.PerformanceTier

/**
 * Unified iOS 27 Liquid Glass × ColorOS 17 Living Flow optical material engine.
 *
 * Recreates physical curved optical glass physics across the IME, floating capsules,
 * circular controls, keycaps, popups, and companion app surfaces:
 * 1. Clear optical core: minimal tint wash so background colors & shapes stay vividly visible.
 * 2. Inner thickness bevel: soft inset refraction band simulating curved optical glass walls.
 * 3. Diagonal Fresnel outer rim: bright white-pearl top-left highlight tapering to quiet sides
 *    and catching a soft bounced caustic rim on the bottom-right arc.
 * 4. Top meniscus sheen & bottom caustic glow: subtle dimensional lighting inside the glass.
 * 5. Soft diffused ambient shadow: grounds floating capsules and circular buttons in 3D space.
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
    val fresnelRimBrush: Brush,
    val innerBevelBrush: Brush,
    val causticBottomColor: Color,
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

    // Layer 1: Optical glass keycaps — clear enough for background hues to pass through,
    // balanced with crisp contrast and edge refraction for fast typing legibility.
    val surfaceAlpha = when {
        effectiveStyle == GlassStyle.CLASSIC || settings.highContrast -> 1.0f
        preset == KeyboardThemePreset.CRYSTAL_GLASS ->
            (baseKeyOpacity - baseTransparency * 0.14f - if (liveBlurActive) 0.08f else 0f).coerceIn(0.54f, 0.86f)
        preset == KeyboardThemePreset.FROSTED_GLASS ->
            (baseKeyOpacity + 0.02f - if (liveBlurActive) 0.05f else 0f).coerceIn(0.62f, 0.90f)
        preset == KeyboardThemePreset.SOFT_TRANSLUCENT ->
            (baseKeyOpacity - baseTransparency * 0.12f - if (liveBlurActive) 0.06f else 0f).coerceIn(0.54f, 0.84f)
        effectiveStyle == GlassStyle.SUBTLE_GLASS ->
            (baseKeyOpacity + 0.06f).coerceIn(0.66f, 0.92f)
        else -> {
            val blurEase = if (liveBlurActive) 0.08f else 0.02f
            (baseKeyOpacity - blurEase - visibilityLevel * 0.08f + tintStrength * 0.05f).coerceIn(0.54f, 0.88f)
        }
    }

    // Layer 0: Clear-core keyboard tray — visibly passes background colors & shapes straight through.
    val backgroundAlpha = when {
        effectiveStyle == GlassStyle.CLASSIC || settings.highContrast -> 1.0f
        perAppOverride != null -> perAppOverride.coerceIn(0.25f, 0.96f)
        else -> {
            val presetBias = when (preset) {
                KeyboardThemePreset.CRYSTAL_GLASS -> -0.12f
                KeyboardThemePreset.SOFT_TRANSLUCENT -> -0.07f
                KeyboardThemePreset.FROSTED_GLASS -> +0.08f
                KeyboardThemePreset.SOFT_NEUTRAL -> +0.10f
                else -> 0.0f
            }
            val liveBlurEase = if (liveBlurActive) -0.08f else +0.02f
            val subtleBump = if (effectiveStyle == GlassStyle.SUBTLE_GLASS) +0.12f else 0.0f
            val raw = baseBgOpacity + presetBias + liveBlurEase + subtleBump +
                (tintStrength - 0.36f) * 0.14f - (visibilityLevel - 0.64f) * 0.20f
            raw.coerceIn(if (liveBlurActive) 0.22f else 0.32f, 0.84f)
        }
    }

    // Layer 2: Floating popups, menus, capsules — luminous clear-edge glass with crisp label readability
    val popupAlpha = when {
        effectiveStyle == GlassStyle.CLASSIC || settings.highContrast -> 1.0f
        liveBlurActive -> (surfaceAlpha + 0.10f).coerceIn(0.64f, 0.86f)
        else -> (surfaceAlpha + 0.12f).coerceIn(0.70f, 0.90f)
    }

    val reflectionAlpha = when {
        settings.highContrast -> if (preset == KeyboardThemePreset.DEEP_AMOLED) 0.35f else 0.18f
        preset == KeyboardThemePreset.DEEP_AMOLED -> (settings.glassReflectionIntensity * 0.42f).coerceIn(0.18f, 0.45f)
        preset == KeyboardThemePreset.CRYSTAL_GLASS ->
            (settings.glassReflectionIntensity * intensity * if (effectiveDark) 0.82f else 1.0f).coerceIn(0.24f, 1.0f)
        else -> (settings.glassReflectionIntensity * intensity * if (effectiveDark) 0.68f else 0.92f).coerceIn(0f, 0.96f)
    }

    val shadowAlpha = when (preset) {
        KeyboardThemePreset.MINIMAL_MONOCHROME -> (settings.glassShadowDepth * 0.36f).coerceIn(0.08f, 0.35f)
        KeyboardThemePreset.DEEP_AMOLED -> (settings.glassShadowDepth * 0.90f).coerceIn(0.45f, 0.96f)
        else -> (settings.glassShadowDepth * if (effectiveStyle == GlassStyle.CLASSIC) 0.56f else 0.68f).coerceIn(0.14f, 0.84f)
    }

    val highlightAlpha = (settings.glassHighlightIntensity * intensity * tierScale * if (effectiveDark) 0.48f else 0.78f)
        .coerceIn(0f, 0.82f)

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
        (settings.contourGlowIntensity.coerceIn(0f, 1f) * styleScale * tierScale * if (effectiveDark) 0.86f else 0.94f)
            .coerceIn(0f, 0.94f)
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
            Color(0xFFF4EFE8).copy(alpha = backgroundAlpha),
            Color(0xFFEAE3DA).copy(alpha = (backgroundAlpha + 0.03f).coerceAtMost(1f)),
            Color(0xFFDFD7CC).copy(alpha = (backgroundAlpha + 0.06f).coerceAtMost(1f))
        )
        KeyboardThemePreset.CUSTOM_GRADIENT -> {
            val raw = if (effectiveDark) palette.darkStops else palette.lightStops
            raw.mapIndexed { idx, hex ->
                Color(hex).copy(alpha = (backgroundAlpha + idx * 0.025f).coerceAtMost(1f))
            }
        }
        KeyboardThemePreset.CRYSTAL_GLASS -> if (effectiveDark) {
            listOf(
                Color(0xFF283246).copy(alpha = (backgroundAlpha - 0.04f).coerceAtLeast(0.18f)),
                Color(0xFF161C29).copy(alpha = backgroundAlpha),
                Color(0xFF0E131F).copy(alpha = (backgroundAlpha + 0.05f).coerceAtMost(0.90f))
            )
        } else {
            listOf(
                Color(0xFFFAFCFF).copy(alpha = (backgroundAlpha - 0.05f).coerceAtLeast(0.18f)),
                Color(0xFFEBF2FC).copy(alpha = backgroundAlpha),
                Color(0xFFDCE6F5).copy(alpha = (backgroundAlpha + 0.05f).coerceAtMost(0.90f))
            )
        }
        KeyboardThemePreset.FROSTED_GLASS -> if (effectiveDark) {
            listOf(
                Color(0xFF30333D).copy(alpha = backgroundAlpha),
                Color(0xFF22242D).copy(alpha = (backgroundAlpha + 0.04f).coerceAtMost(0.92f)),
                Color(0xFF181A22).copy(alpha = (backgroundAlpha + 0.08f).coerceAtMost(0.94f))
            )
        } else {
            listOf(
                Color(0xFFF6F8FC).copy(alpha = backgroundAlpha),
                Color(0xFFE9EDF5).copy(alpha = (backgroundAlpha + 0.04f).coerceAtMost(0.92f)),
                Color(0xFFDCE1EC).copy(alpha = (backgroundAlpha + 0.08f).coerceAtMost(0.94f))
            )
        }
        KeyboardThemePreset.SOFT_TRANSLUCENT -> if (effectiveDark) {
            listOf(
                Color(0xFF242836).copy(alpha = (backgroundAlpha - 0.04f).coerceAtLeast(0.20f)),
                Color(0xFF191D28).copy(alpha = (backgroundAlpha + 0.04f).coerceAtMost(0.90f))
            )
        } else {
            listOf(
                Color(0xFFF4F8FE).copy(alpha = (backgroundAlpha - 0.04f).coerceAtLeast(0.20f)),
                Color(0xFFDFEAFA).copy(alpha = (backgroundAlpha + 0.04f).coerceAtMost(0.90f))
            )
        }
        KeyboardThemePreset.CLASSIC_DARK -> listOf(Color(0xFF1B1B1D), Color(0xFF1B1B1D))
        KeyboardThemePreset.CLASSIC_LIGHT -> listOf(Color(0xFFD1D3D9), Color(0xFFD1D3D9))
        KeyboardThemePreset.LIQUID_GLASS -> if (effectiveDark) {
            if (effectiveStyle == GlassStyle.CLASSIC) {
                listOf(Color(0xFF1B1B1D), Color(0xFF1B1B1D))
            } else {
                listOf(
                    Color(0xFF2A2E3A).copy(alpha = (backgroundAlpha - 0.05f).coerceAtLeast(0.18f)),
                    Color(0xFF1B1F29).copy(alpha = backgroundAlpha),
                    Color(0xFF12151E).copy(alpha = (backgroundAlpha + 0.07f).coerceAtMost(0.90f))
                )
            }
        } else {
            if (effectiveStyle == GlassStyle.CLASSIC) {
                listOf(Color(0xFFD1D3D9), Color(0xFFD1D3D9))
            } else {
                listOf(
                    Color(0xFFFCFCFE).copy(alpha = (backgroundAlpha - 0.05f).coerceAtLeast(0.20f)),
                    Color(0xFFF0F2F7).copy(alpha = backgroundAlpha),
                    Color(0xFFE3E7F0).copy(alpha = (backgroundAlpha + 0.06f).coerceAtMost(0.90f))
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

    // Authentic reference-matched diagonal Fresnel outer glass rim:
    // bright pearl top-left -> quiet translucent sides -> soft refracted bottom-right bounce.
    val rimLightBrush = if (effectiveDark) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = (reflectionAlpha * 0.94f).coerceAtMost(0.88f)),
                Color.White.copy(alpha = (reflectionAlpha * 0.20f).coerceAtMost(0.22f)),
                Color.White.copy(alpha = (reflectionAlpha * 0.14f).coerceAtMost(0.16f)),
                Color(0xFFE6EEFF).copy(alpha = (reflectionAlpha * 0.62f).coerceAtMost(0.58f))
            ),
            start = Offset(0f, 0f),
            end = Offset(520f, 380f)
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = (reflectionAlpha * 1.0f).coerceAtMost(0.98f)),
                Color.White.copy(alpha = (reflectionAlpha * 0.34f).coerceAtMost(0.38f)),
                Color(0xFF7B8596).copy(alpha = (shadowAlpha * 0.16f).coerceAtMost(0.18f)),
                Color.White.copy(alpha = (reflectionAlpha * 0.80f).coerceAtMost(0.76f))
            ),
            start = Offset(0f, 0f),
            end = Offset(520f, 380f)
        )
    }

    // Reference-grade Fresnel perimeter highlight with subtle optical warmth/coolness shift
    val fresnelRimBrush = if (effectiveDark) {
        Brush.linearGradient(
            colorStops = arrayOf(
                0.00f to Color.White.copy(alpha = (0.78f * maxOf(reflectionAlpha, 0.55f)).coerceAtMost(0.94f)),
                0.24f to Color(0xFFE8F4E8).copy(alpha = (0.48f * maxOf(reflectionAlpha, 0.45f)).coerceAtMost(0.58f)),
                0.50f to Color.White.copy(alpha = 0.14f),
                0.76f to Color(0xFFFFF3DC).copy(alpha = (0.40f * maxOf(contourGlowAlpha, 0.45f)).coerceAtMost(0.50f)),
                1.00f to Color.White.copy(alpha = (0.74f * maxOf(reflectionAlpha, 0.52f)).coerceAtMost(0.84f))
            ),
            start = Offset(0f, 0f),
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
        )
    } else {
        Brush.linearGradient(
            colorStops = arrayOf(
                0.00f to Color.White.copy(alpha = 0.98f),
                0.26f to Color(0xFFF3F8FF).copy(alpha = 0.72f),
                0.52f to Color(0xFF9AA4B4).copy(alpha = 0.22f),
                0.78f to Color(0xFFFFF9EE).copy(alpha = 0.64f),
                1.00f to Color.White.copy(alpha = 0.94f)
            ),
            start = Offset(0f, 0f),
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
        )
    }

    // Soft thick inner refraction bevel simulating curved optical glass edges bending ambient light
    val innerBevelBrush = if (effectiveDark) {
        Brush.verticalGradient(
            colorStops = arrayOf(
                0.00f to Color.White.copy(alpha = (0.28f * maxOf(highlightAlpha, 0.4f)).coerceAtMost(0.28f)),
                0.22f to Color.White.copy(alpha = 0.03f),
                0.78f to Color.Transparent,
                1.00f to Color(0xFFEAF3FF).copy(alpha = (0.18f * maxOf(contourGlowAlpha, 0.35f)).coerceAtMost(0.22f))
            )
        )
    } else {
        Brush.verticalGradient(
            colorStops = arrayOf(
                0.00f to Color.White.copy(alpha = 0.58f),
                0.24f to Color.White.copy(alpha = 0.08f),
                0.76f to Color.Transparent,
                1.00f to Color.White.copy(alpha = 0.36f)
            )
        )
    }

    // ColorOS 17 Living Flow Contour Glow — refined edge refraction (never excessive neon)
    val contourGlowBrush = if (effectiveDark) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = (contourGlowAlpha * 0.92f).coerceAtMost(0.88f)),
                Color(0xFFDCEEF8).copy(alpha = contourGlowAlpha * 0.46f),
                Color.White.copy(alpha = contourGlowAlpha * 0.16f),
                accentColor.copy(alpha = contourGlowAlpha * 0.28f),
                Color.White.copy(alpha = contourGlowAlpha * 0.68f)
            ),
            start = Offset(0f, 0f),
            end = Offset(520f, 380f)
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = (contourGlowAlpha * 1.0f).coerceAtMost(0.98f)),
                Color(0xFFEAF2FF).copy(alpha = contourGlowAlpha * 0.62f),
                Color(0xFFB5BECD).copy(alpha = (contourGlowAlpha * 0.24f).coerceAtMost(0.24f)),
                accentColor.copy(alpha = contourGlowAlpha * 0.20f),
                Color.White.copy(alpha = (contourGlowAlpha * 0.86f).coerceAtMost(0.90f))
            ),
            start = Offset(0f, 0f),
            end = Offset(520f, 380f)
        )
    }

    val topSpecularColor = if (effectiveDark) {
        Color.White.copy(alpha = (highlightAlpha * 0.56f).coerceAtMost(0.42f))
    } else {
        Color.White.copy(alpha = (highlightAlpha * 0.96f).coerceAtMost(0.86f))
    }

    val refractionHighlightColor = if (effectiveDark) {
        Color(0xFFEBF4FF).copy(alpha = (contourGlowAlpha * 0.30f).coerceAtMost(0.26f))
    } else {
        Color.White.copy(alpha = (highlightAlpha * 0.78f).coerceAtMost(0.64f))
    }

    val causticBottomColor = if (effectiveDark) {
        Color(0xFFFFF4E0).copy(alpha = (contourGlowAlpha * 0.20f).coerceAtMost(0.18f))
    } else {
        Color.White.copy(alpha = (highlightAlpha * 0.44f).coerceAtMost(0.38f))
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
        fresnelRimBrush = fresnelRimBrush,
        innerBevelBrush = innerBevelBrush,
        causticBottomColor = causticBottomColor,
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
 * Reusable reference-grade optical Liquid Glass container modifier for cards, floating capsules,
 * circular buttons, dialogs, popups, and search bars.
 *
 * Renders the full optical stack in a single zero-extra-node draw pass:
 * 1. Soft diffused ambient shadow
 * 2. Clear high-transparency core tint (never milky/opaque)
 * 3. Curved top meniscus glossy reflection + bottom caustic bounce
 * 4. Soft wide inner refraction bevel simulating thick curved glass edges
 * 5. Thin varying-opacity diagonal Fresnel outer hairline border
 *
 * Falls back cleanly to crisp solid surfaces in Classic / Reduce Transparency / High Contrast modes.
 */
@Composable
fun Modifier.liquidGlassCard(
    material: GlassMaterialSpec,
    shape: Shape,
    elevation: Dp = 6.dp,
    coreAlphaOverride: Float? = null
): Modifier {
    val coreAlpha = coreAlphaOverride ?: when {
        material.isDark -> (material.popupAlpha * 0.56f).coerceIn(0.24f, 0.62f)
        else -> (material.popupAlpha * 0.68f).coerceIn(0.32f, 0.72f)
    }
    val bgColor = if (material.isDark) {
        when {
            material.preset == KeyboardThemePreset.DEEP_AMOLED -> Color(0xFF0A0A0C)
            material.isGlassActive -> Color(0xFF1D222D).copy(alpha = coreAlpha)
            else -> Color(0xFF1C1C1E)
        }
    } else {
        when {
            material.preset == KeyboardThemePreset.SOFT_NEUTRAL ->
                Color(0xFFFBF7F1).copy(alpha = (coreAlpha + 0.08f).coerceAtMost(0.84f))
            material.isGlassActive -> Color(0xFFFFFFFF).copy(alpha = coreAlpha)
            else -> Color(0xFFFFFFFF)
        }
    }

    return if (material.isGlassActive) {
        this
            .shadow(
                elevation = elevation * (0.48f + material.shadowAlpha * 0.68f),
                shape = shape,
                ambientColor = Color.Black.copy(alpha = if (material.isDark) 0.48f else 0.14f),
                spotColor = Color.Black.copy(alpha = if (material.isDark) 0.36f else 0.10f)
            )
            .clip(shape)
            .background(bgColor)
            .drawBehind {
                val outline = shape.createOutline(size, layoutDirection, this)
                val clipShapePath = Path().apply {
                    when (outline) {
                        is Outline.Rounded -> addRoundRect(outline.roundRect)
                        is Outline.Rectangle -> addRect(outline.rect)
                        is Outline.Generic -> addPath(outline.path)
                    }
                }
                clipPath(clipShapePath) {
                    // 1. Subtle curved top meniscus glossy sheen
                    if (material.highlightAlpha > 0.04f) {
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    material.topSpecularColor.copy(alpha = if (material.isDark) 0.20f else 0.46f),
                                    Color.Transparent
                                ),
                                startY = 0f,
                                endY = size.height * 0.40f
                            )
                        )
                    }
                    // 2. Soft bottom inner caustic bounce
                    if (material.performanceTier != PerformanceTier.CRITICAL) {
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    material.causticBottomColor.copy(alpha = if (material.isDark) 0.14f else 0.30f)
                                ),
                                startY = size.height * 0.68f,
                                endY = size.height
                            )
                        )
                    }
                    // 3. Ambient corner light diffusion (Living Flow condensed light)
                    if (material.contourGlowAlpha > 0.08f && material.performanceTier != PerformanceTier.CRITICAL) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    material.refractionHighlightColor.copy(alpha = material.contourGlowAlpha * 0.26f),
                                    Color.Transparent
                                ),
                                center = Offset(size.width * 0.12f, 0f),
                                radius = size.maxDimension * 0.56f
                            ),
                            radius = size.maxDimension * 0.56f,
                            center = Offset(size.width * 0.12f, 0f)
                        )
                    }
                    // 4. Wide soft inner optical thickness bevel (curved edge bending light)
                    if (material.performanceTier != PerformanceTier.CRITICAL) {
                        val bevelStrokePx = (4.5.dp.toPx()).coerceAtMost(size.minDimension * 0.16f)
                        drawPath(
                            path = clipShapePath,
                            brush = material.innerBevelBrush,
                            style = Stroke(width = bevelStrokePx)
                        )
                    }
                }
                // 5. Varying-opacity diagonal Fresnel outer hairline border
                val borderStrokePx = if (material.contourGlowAlpha > 0.16f) 1.25.dp.toPx() else 0.95.dp.toPx()
                drawPath(
                    path = clipShapePath,
                    brush = if (material.contourGlowAlpha > 0.08f) material.fresnelRimBrush else material.rimLightBrush,
                    style = Stroke(width = borderStrokePx)
                )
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
 * Convenience modifier for ultra-clear circular glass buttons (matches reference flashlight & camera orbs).
 */
@Composable
fun Modifier.liquidGlassCircle(
    material: GlassMaterialSpec,
    elevation: Dp = 6.dp,
    coreAlphaOverride: Float? = null
): Modifier = this.liquidGlassCard(
    material = material,
    shape = androidx.compose.foundation.shape.CircleShape,
    elevation = elevation,
    coreAlphaOverride = coreAlphaOverride ?: if (material.isDark) 0.22f else 0.42f
)

/**
 * Convenience modifier for organic floating glass capsules (search pills, suggestion bars, nav capsule).
 */
@Composable
fun Modifier.liquidGlassCapsule(
    material: GlassMaterialSpec,
    elevation: Dp = 8.dp,
    coreAlphaOverride: Float? = null
): Modifier = this.liquidGlassCard(
    material = material,
    shape = androidx.compose.foundation.shape.RoundedCornerShape(percent = 50),
    elevation = elevation,
    coreAlphaOverride = coreAlphaOverride ?: if (material.isDark) 0.24f else 0.46f
)

/**
 * Multi-layer directional Liquid Glass × Living Flow keycap physics drawn directly in DrawScope
 * (zero extra Compose nodes, zero per-key blur). Renders:
 * 1. Convex top meniscus sheen
 * 2. Lower optical caustic bounce arc
 * 3. Soft inner bevel thickness highlight
 * 4. Varying-opacity diagonal Fresnel outer rim (brightens softly on press)
 * 5. Condensed light radial press-in pulse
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
            isPressed -> material.highlightAlpha * if (material.isDark) 0.56f else 0.80f
            isPrimaryBlue -> material.highlightAlpha * 0.48f
            isSpecialKey -> material.highlightAlpha * if (material.isDark) 0.22f else 0.48f
            material.isDark -> material.highlightAlpha * 0.30f
            else -> material.highlightAlpha * 0.66f
        }.coerceIn(0f, 0.68f)

        // 1. Curved top meniscus highlight
        if (topAlpha > 0.02f) {
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = topAlpha),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = size.height * 0.44f
                ),
                cornerRadius = corner
            )
        }

        // 2. Lower optical caustic reflection simulating convex glass thickness
        if (!isPressed && material.performanceTier != PerformanceTier.CRITICAL && material.contourGlowAlpha > 0.04f) {
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        material.causticBottomColor.copy(alpha = if (material.isDark) 0.14f else 0.32f)
                    ),
                    startY = size.height * 0.72f,
                    endY = size.height
                ),
                cornerRadius = corner
            )
        }

        // 3. Subtle bottom inner depth shading
        val isMinimalPearl = material.preset == KeyboardThemePreset.LIQUID_GLASS && !material.isDark
        val bottomShade = if (isPressed) 0.02f else if (material.isDark) 0.18f else if (isMinimalPearl) 0.03f else 0.055f
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    Color.Black.copy(alpha = bottomShade * (0.5f + material.shadowAlpha * 0.5f))
                ),
                startY = size.height * 0.68f,
                endY = size.height
            ),
            cornerRadius = corner
        )

        // 4. Thin varying-opacity diagonal Fresnel outer glass rim
        val rimBoost = if (isPressed) 1.0f else if (isMinimalPearl) 0.76f else if (isSpecialKey) 0.62f else 0.84f
        val rimAlpha = (maxOf(material.reflectionAlpha, material.contourGlowAlpha) * rimBoost).coerceIn(0f, 0.94f)
        if (rimAlpha > 0.03f) {
            val useAccentTint = isPressed && material.contourGlowAlpha > 0.08f
            val rimBrush = if (useAccentTint) {
                Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = rimAlpha),
                        material.accentColor.copy(alpha = (rimAlpha * 0.56f).coerceAtMost(0.62f)),
                        Color.White.copy(alpha = rimAlpha * 0.58f)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(size.width, size.height)
                )
            } else {
                Brush.linearGradient(
                    colorStops = arrayOf(
                        0.00f to Color.White.copy(alpha = rimAlpha),
                        0.32f to Color.White.copy(alpha = rimAlpha * 0.42f),
                        0.55f to Color.White.copy(alpha = rimAlpha * 0.12f),
                        0.82f to Color(0xFFFFF8EC).copy(alpha = rimAlpha * if (material.isDark) 0.36f else 0.24f),
                        1.00f to Color.White.copy(alpha = rimAlpha * 0.72f)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(size.width, size.height)
                )
            }
            drawRoundRect(
                brush = rimBrush,
                topLeft = Offset(0.6f, 0.6f),
                size = Size((size.width - 1.2f).coerceAtLeast(0f), (size.height - 1.2f).coerceAtLeast(0f)),
                cornerRadius = corner,
                style = Stroke(width = if (isPressed) 1.65f else 1.05f)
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

    // 5. Condensed light press-in radial pulse from top-center of keycap
    if (isPressed && (material.isGlassActive || material.preset == KeyboardThemePreset.DEEP_AMOLED)) {
        val pulseCore = if (material.contourGlowAlpha > 0.12f) {
            Color.White.copy(alpha = if (material.isDark) 0.34f else 0.48f)
        } else {
            Color.White.copy(alpha = if (material.isDark) 0.24f else 0.36f)
        }
        drawRoundRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    pulseCore,
                    material.accentColor.copy(alpha = if (material.contourGlowAlpha > 0.1f) 0.12f else 0f),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.5f, size.height * 0.26f),
                radius = size.maxDimension * 0.80f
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
