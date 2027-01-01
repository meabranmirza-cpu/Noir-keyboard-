package com.example.ime.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import com.example.data.GlassStyle
import com.example.data.KeyboardThemePreset

@Immutable
data class IosKeyboardColors(
    val isDark: Boolean,
    val background: Color,
    val candidateBarBg: Color,
    val candidateDivider: Color,
    val keyBg: Color,
    val keyPressedBg: Color,
    val keyShadow: Color,
    val specialKeyBg: Color,
    val specialKeyPressedBg: Color,
    val shiftActiveBg: Color,
    val shiftActiveGlyph: Color,
    val keyText: Color,
    val specialKeyText: Color,
    val primaryActionBg: Color,
    val primaryActionPressedBg: Color,
    val primaryActionText: Color,
    val popupBg: Color,
    val popupText: Color,
    val popupHighlightBg: Color,
    val popupHighlightText: Color,
    val accent: Color,
    val secondaryText: Color,
    val panelSurface: Color,
    val chipBg: Color
)

/**
 * Resolves genuinely distinct visual palettes for all 10 built-in iOS 27-inspired theme presets
 * while enforcing accessibility contrast under High Contrast and Classic fallbacks.
 */
fun resolveKeyboardColors(glass: GlassMaterialSpec): IosKeyboardColors {
    val isClassic = glass.effectiveStyle == GlassStyle.CLASSIC || glass.highContrast
    val keyAlpha = if (isClassic) 1.0f else glass.surfaceAlpha.coerceIn(0.50f, 0.96f)
    val specialAlpha = if (isClassic) 1.0f else (glass.surfaceAlpha - 0.08f).coerceIn(0.42f, 0.92f)
    val bgAlpha = if (isClassic) 1.0f else glass.backgroundAlpha.coerceIn(0.28f, 0.94f)
    val popupAlpha = if (isClassic) 1.0f else glass.popupAlpha.coerceIn(0.76f, 0.94f)
    val accent = glass.accentColor

    return when (glass.preset) {
        KeyboardThemePreset.DEEP_AMOLED -> IosKeyboardColors(
            isDark = true,
            background = Color(0xFF000000),
            candidateBarBg = Color(0xFF050507),
            candidateDivider = Color(0xFF28282D),
            keyBg = Color(0xFF141418),
            keyPressedBg = Color(0xFF2A2A32),
            keyShadow = Color(0xFF000000),
            specialKeyBg = Color(0xFF0D0D11),
            specialKeyPressedBg = Color(0xFF23232A),
            shiftActiveBg = Color(0xFFFFFFFF),
            shiftActiveGlyph = Color(0xFF000000),
            keyText = Color(0xFFFFFFFF),
            specialKeyText = Color(0xFFE5E5EA),
            primaryActionBg = accent,
            primaryActionPressedBg = Color(0xFF0062CC),
            primaryActionText = Color(0xFFFFFFFF),
            popupBg = Color(0xFF1E1E24),
            popupText = Color(0xFFFFFFFF),
            popupHighlightBg = accent,
            popupHighlightText = Color(0xFFFFFFFF),
            accent = accent,
            secondaryText = Color(0xFF98989F),
            panelSurface = Color(0xFF0C0C0E),
            chipBg = Color(0xFF1C1C22)
        )

        KeyboardThemePreset.MINIMAL_MONOCHROME -> if (glass.isDark) {
            IosKeyboardColors(
                isDark = true,
                background = Color(0xFF101012),
                candidateBarBg = Color(0xFF141416),
                candidateDivider = Color(0xFF2E2E32),
                keyBg = Color(0xFF28282C),
                keyPressedBg = Color(0xFF3E3E44),
                keyShadow = Color(0xFF000000).copy(alpha = glass.shadowAlpha),
                specialKeyBg = Color(0xFF1A1A1D),
                specialKeyPressedBg = Color(0xFF303036),
                shiftActiveBg = Color(0xFFFFFFFF),
                shiftActiveGlyph = Color(0xFF000000),
                keyText = Color(0xFFF5F5F7),
                specialKeyText = Color(0xFFD1D1D6),
                primaryActionBg = Color(0xFFF5F5F7),
                primaryActionPressedBg = Color(0xFFD1D1D6),
                primaryActionText = Color(0xFF000000),
                popupBg = Color(0xFF323236),
                popupText = Color(0xFFFFFFFF),
                popupHighlightBg = Color(0xFFFFFFFF),
                popupHighlightText = Color(0xFF000000),
                accent = Color(0xFFE5E5EA),
                secondaryText = Color(0xFF8E8E93),
                panelSurface = Color(0xFF18181A),
                chipBg = Color(0xFF262629)
            )
        } else {
            IosKeyboardColors(
                isDark = false,
                background = Color(0xFFF0F0F2),
                candidateBarBg = Color(0xFFF4F4F6),
                candidateDivider = Color(0xFFD6D6DA),
                keyBg = Color(0xFFFFFFFF),
                keyPressedBg = Color(0xFFE4E4E7),
                keyShadow = Color(0xFF9EA0A6).copy(alpha = glass.shadowAlpha),
                specialKeyBg = Color(0xFFE0E0E4),
                specialKeyPressedBg = Color(0xFFCECED4),
                shiftActiveBg = Color(0xFF141416),
                shiftActiveGlyph = Color(0xFFFFFFFF),
                keyText = Color(0xFF111113),
                specialKeyText = Color(0xFF1C1C1E),
                primaryActionBg = Color(0xFF141416),
                primaryActionPressedBg = Color(0xFF3A3A3C),
                primaryActionText = Color(0xFFFFFFFF),
                popupBg = Color(0xFFFFFFFF),
                popupText = Color(0xFF111113),
                popupHighlightBg = Color(0xFF141416),
                popupHighlightText = Color(0xFFFFFFFF),
                accent = Color(0xFF1C1C1E),
                secondaryText = Color(0xFF5A5A5E),
                panelSurface = Color(0xFFE8E8EC),
                chipBg = Color(0xFFFFFFFF)
            )
        }

        KeyboardThemePreset.SOFT_NEUTRAL -> IosKeyboardColors(
            isDark = false,
            background = Color(0xFFE9E2D9).copy(alpha = bgAlpha),
            candidateBarBg = Color(0xFFEEE8E0).copy(alpha = (bgAlpha * 0.68f).coerceIn(0.18f, 0.72f)),
            candidateDivider = Color(0xFFC5BCB0).copy(alpha = 0.65f),
            keyBg = Color(0xFFFCF9F5).copy(alpha = keyAlpha),
            keyPressedBg = Color(0xFFEDE6DC).copy(alpha = (keyAlpha + 0.10f).coerceAtMost(0.98f)),
            keyShadow = Color(0xFF8C8174).copy(alpha = glass.shadowAlpha.coerceIn(0.18f, 0.62f)),
            specialKeyBg = Color(0xFFCFC6B9).copy(alpha = specialAlpha),
            specialKeyPressedBg = Color(0xFFBEB4A6).copy(alpha = (specialAlpha + 0.12f).coerceAtMost(0.96f)),
            shiftActiveBg = Color(0xFFFFFFFF),
            shiftActiveGlyph = Color(0xFF2B2620),
            keyText = Color(0xFF2B2620),
            specialKeyText = Color(0xFF2B2620),
            primaryActionBg = accent,
            primaryActionPressedBg = Color(0xFF475448),
            primaryActionText = Color(0xFFFFFFFF),
            popupBg = Color(0xFFFCF9F5).copy(alpha = popupAlpha),
            popupText = Color(0xFF2B2620),
            popupHighlightBg = accent,
            popupHighlightText = Color(0xFFFFFFFF),
            accent = accent,
            secondaryText = Color(0xFF5E554B),
            panelSurface = Color(0xFFEEE8E0).copy(alpha = (bgAlpha + 0.12f).coerceIn(0.45f, 0.88f)),
            chipBg = Color(0xFFFCF9F5).copy(alpha = keyAlpha)
        )

        else -> if (glass.isDark) {
            val baseBg = when {
                isClassic -> Color(0xFF1B1B1D)
                glass.preset == KeyboardThemePreset.CRYSTAL_GLASS -> Color(0xFF151923)
                glass.preset == KeyboardThemePreset.FROSTED_GLASS -> Color(0xFF212126)
                glass.preset == KeyboardThemePreset.SOFT_TRANSLUCENT -> Color(0xFF1B1D24)
                glass.preset == KeyboardThemePreset.CUSTOM_GRADIENT -> Color(0xFF1A2236)
                else -> Color(0xFF181920)
            }
            val baseBarBg = when {
                isClassic -> Color(0xFF202022)
                glass.preset == KeyboardThemePreset.CRYSTAL_GLASS -> Color(0xFF1C212E)
                glass.preset == KeyboardThemePreset.FROSTED_GLASS -> Color(0xFF27272D)
                glass.preset == KeyboardThemePreset.SOFT_TRANSLUCENT -> Color(0xFF22242D)
                glass.preset == KeyboardThemePreset.CUSTOM_GRADIENT -> Color(0xFF202A40)
                else -> Color(0xFF1F2028)
            }
            IosKeyboardColors(
                isDark = true,
                background = if (isClassic) baseBg else baseBg.copy(alpha = bgAlpha),
                candidateBarBg = if (isClassic) baseBarBg else baseBarBg.copy(alpha = (bgAlpha * 0.56f).coerceIn(0.16f, 0.60f)),
                candidateDivider = if (glass.highContrast) Color(0xFF72727A) else Color.White.copy(alpha = 0.22f),
                keyBg = when {
                    glass.highContrast -> Color(0xFF56565C)
                    glass.preset == KeyboardThemePreset.CRYSTAL_GLASS -> Color(0xFF70788D).copy(alpha = keyAlpha)
                    glass.preset == KeyboardThemePreset.FROSTED_GLASS -> Color(0xFF60626E).copy(alpha = keyAlpha)
                    glass.preset == KeyboardThemePreset.CUSTOM_GRADIENT -> Color(0xFF646B7D).copy(alpha = keyAlpha)
                    else -> Color(0xFF6A6C78).copy(alpha = keyAlpha)
                },
                keyPressedBg = Color(0xFF9094A4).copy(alpha = (keyAlpha + 0.16f).coerceAtMost(0.98f)),
                keyShadow = Color(0xFF07070A).copy(alpha = glass.shadowAlpha.coerceIn(0.24f, 0.85f)),
                specialKeyBg = when {
                    glass.highContrast -> Color(0xFF34343A)
                    glass.preset == KeyboardThemePreset.CRYSTAL_GLASS -> Color(0xFF424858).copy(alpha = specialAlpha)
                    else -> Color(0xFF3B3D4A).copy(alpha = specialAlpha)
                },
                specialKeyPressedBg = Color(0xFF5A5D6E).copy(alpha = (specialAlpha + 0.18f).coerceAtMost(0.96f)),
                shiftActiveBg = Color(0xFFFFFFFF),
                shiftActiveGlyph = Color(0xFF000000),
                keyText = Color(0xFFFFFFFF),
                specialKeyText = Color(0xFFFFFFFF),
                primaryActionBg = accent.copy(alpha = if (isClassic) 1f else 0.90f),
                primaryActionPressedBg = accent.copy(alpha = 0.76f),
                primaryActionText = Color(0xFFFFFFFF),
                popupBg = if (isClassic) Color(0xFF505054) else Color(0xFF3E414E).copy(alpha = popupAlpha),
                popupText = Color(0xFFFFFFFF),
                popupHighlightBg = accent,
                popupHighlightText = Color(0xFFFFFFFF),
                accent = accent,
                secondaryText = if (glass.highContrast) Color(0xFFD6D6DC) else Color(0xFFC2C4CE),
                panelSurface = if (isClassic) Color(0xFF28282C) else Color(0xFF262934).copy(alpha = (keyAlpha * 0.72f).coerceIn(0.38f, 0.82f)),
                chipBg = if (isClassic) Color(0xFF3A3A3E) else Color(0xFF424554).copy(alpha = keyAlpha.coerceIn(0.54f, 0.88f))
            )
        } else {
            val isMinimalPearl = glass.preset == KeyboardThemePreset.LIQUID_GLASS && !isClassic
            val baseBg = when {
                isClassic -> Color(0xFFD1D3D9)
                isMinimalPearl -> Color(0xFFC5C9CF)
                glass.preset == KeyboardThemePreset.CRYSTAL_GLASS -> Color(0xFFD4DEEE)
                glass.preset == KeyboardThemePreset.FROSTED_GLASS -> Color(0xFFDDE0E7)
                glass.preset == KeyboardThemePreset.SOFT_TRANSLUCENT -> Color(0xFFDCE2EE)
                glass.preset == KeyboardThemePreset.CUSTOM_GRADIENT -> Color(0xFFCFD8EE)
                else -> Color(0xFFD5D8E2)
            }
            val baseBarBg = when {
                isClassic -> Color(0xFFD5D7DD)
                isMinimalPearl -> Color(0xFFC7CBD1)
                glass.preset == KeyboardThemePreset.CRYSTAL_GLASS -> Color(0xFFDAE4F3)
                glass.preset == KeyboardThemePreset.FROSTED_GLASS -> Color(0xFFE3E6ED)
                glass.preset == KeyboardThemePreset.SOFT_TRANSLUCENT -> Color(0xFFE1E7F3)
                glass.preset == KeyboardThemePreset.CUSTOM_GRADIENT -> Color(0xFFD6DFF3)
                else -> Color(0xFFDCE0EA)
            }
            IosKeyboardColors(
                isDark = false,
                background = if (isClassic) baseBg else baseBg.copy(alpha = bgAlpha),
                candidateBarBg = if (isClassic) baseBarBg else baseBarBg.copy(alpha = (bgAlpha * 0.42f).coerceIn(0.14f, 0.50f)),
                candidateDivider = when {
                    glass.highContrast -> Color(0xFF727680)
                    isMinimalPearl -> Color(0xFF6B707A).copy(alpha = 0.34f)
                    else -> Color(0xFF7E8492).copy(alpha = 0.36f)
                },
                keyBg = if (isMinimalPearl) Color(0xFFFAFAFC).copy(alpha = keyAlpha) else Color(0xFFFFFFFF).copy(alpha = keyAlpha),
                keyPressedBg = if (isMinimalPearl) Color(0xFFEAECEF).copy(alpha = (keyAlpha + 0.14f).coerceAtMost(0.98f))
                else Color(0xFFE8ECF5).copy(alpha = (keyAlpha + 0.14f).coerceAtMost(0.98f)),
                keyShadow = if (isMinimalPearl) Color(0xFF6D727D).copy(alpha = (glass.shadowAlpha * 0.44f).coerceIn(0.14f, 0.42f))
                else Color(0xFF787D89).copy(alpha = (glass.shadowAlpha * 0.52f).coerceIn(0.16f, 0.50f)),
                specialKeyBg = when {
                    glass.highContrast -> Color(0xFF9EA4B0)
                    isMinimalPearl -> Color(0xFFFAFAFC).copy(alpha = keyAlpha)
                    glass.preset == KeyboardThemePreset.CRYSTAL_GLASS -> Color(0xFFCAD4E6).copy(alpha = specialAlpha)
                    glass.preset == KeyboardThemePreset.CUSTOM_GRADIENT -> Color(0xFFCAD2E6).copy(alpha = specialAlpha)
                    else -> Color(0xFFD6DBE6).copy(alpha = specialAlpha)
                },
                specialKeyPressedBg = if (isMinimalPearl) Color(0xFFE4E6EC).copy(alpha = (specialAlpha + 0.16f).coerceAtMost(0.96f))
                else Color(0xFFB5BCCC).copy(alpha = (specialAlpha + 0.18f).coerceAtMost(0.96f)),
                shiftActiveBg = Color(0xFFFFFFFF),
                shiftActiveGlyph = Color(0xFF000000),
                keyText = Color(0xFF0B0C0E),
                specialKeyText = Color(0xFF0B0C0E),
                primaryActionBg = if (isMinimalPearl) Color(0xFFFAFAFC).copy(alpha = keyAlpha.coerceAtLeast(0.76f))
                else accent.copy(alpha = if (isClassic) 1f else 0.90f),
                primaryActionPressedBg = if (isMinimalPearl) Color(0xFFE4E6EC) else accent.copy(alpha = 0.78f),
                primaryActionText = if (isMinimalPearl) Color(0xFF0B0C0E) else Color(0xFFFFFFFF),
                popupBg = if (isMinimalPearl) Color(0xFFFCFCFE).copy(alpha = popupAlpha)
                else Color(0xFFFFFFFF).copy(alpha = popupAlpha),
                popupText = Color(0xFF0B0C0E),
                popupHighlightBg = accent,
                popupHighlightText = Color(0xFFFFFFFF),
                accent = accent,
                secondaryText = if (glass.highContrast) Color(0xFF1F2329) else Color(0xFF2D3138),
                panelSurface = if (isClassic) Color(0xFFE3E5EA) else Color(0xFFF3F5FA).copy(alpha = (keyAlpha * 0.68f).coerceIn(0.36f, 0.80f)),
                chipBg = if (isMinimalPearl) Color(0xFFFAFAFC).copy(alpha = keyAlpha.coerceIn(0.58f, 0.88f))
                else Color(0xFFFFFFFF).copy(alpha = if (isClassic) 1f else keyAlpha.coerceIn(0.56f, 0.88f))
            )
        }
    }
}

/**
 * Smoothly animates keyboard palette transitions when switching themes or toggling Light/Dark mode.
 * Zero flashing, honors Reduce Motion instantly.
 */
@Composable
fun rememberAnimatedKeyboardColors(
    target: IosKeyboardColors,
    motion: KeyboardMotionSpec
): IosKeyboardColors {
    if (!motion.isActive) return target
    val spec = motion.themeTween<Color>()
    val bg by animateColorAsState(target.background, spec, label = "theme_bg")
    val barBg by animateColorAsState(target.candidateBarBg, spec, label = "theme_bar")
    val divider by animateColorAsState(target.candidateDivider, spec, label = "theme_div")
    val keyBg by animateColorAsState(target.keyBg, spec, label = "theme_key")
    val keyPressedBg by animateColorAsState(target.keyPressedBg, spec, label = "theme_key_p")
    val keyShadow by animateColorAsState(target.keyShadow, spec, label = "theme_shadow")
    val specialBg by animateColorAsState(target.specialKeyBg, spec, label = "theme_spec")
    val specialPressedBg by animateColorAsState(target.specialKeyPressedBg, spec, label = "theme_spec_p")
    val shiftBg by animateColorAsState(target.shiftActiveBg, spec, label = "theme_shift")
    val shiftGlyph by animateColorAsState(target.shiftActiveGlyph, spec, label = "theme_shift_g")
    val keyText by animateColorAsState(target.keyText, spec, label = "theme_kt")
    val specialText by animateColorAsState(target.specialKeyText, spec, label = "theme_st")
    val primaryBg by animateColorAsState(target.primaryActionBg, spec, label = "theme_pa")
    val accent by animateColorAsState(target.accent, spec, label = "theme_accent")
    val secondaryText by animateColorAsState(target.secondaryText, spec, label = "theme_sec")
    val panelSurface by animateColorAsState(target.panelSurface, spec, label = "theme_panel")
    val chipBg by animateColorAsState(target.chipBg, spec, label = "theme_chip")

    return target.copy(
        background = bg,
        candidateBarBg = barBg,
        candidateDivider = divider,
        keyBg = keyBg,
        keyPressedBg = keyPressedBg,
        keyShadow = keyShadow,
        specialKeyBg = specialBg,
        specialKeyPressedBg = specialPressedBg,
        shiftActiveBg = shiftBg,
        shiftActiveGlyph = shiftGlyph,
        keyText = keyText,
        specialKeyText = specialText,
        primaryActionBg = primaryBg,
        accent = accent,
        secondaryText = secondaryText,
        panelSurface = panelSurface,
        chipBg = chipBg
    )
}

val LightKeyboardColors = resolveKeyboardColors(
    resolveGlassMaterial(
        com.example.data.KeyboardSettings(activeThemePreset = KeyboardThemePreset.CLASSIC_LIGHT, glassStyle = GlassStyle.CLASSIC),
        isDark = false
    )
)

val DarkKeyboardColors = resolveKeyboardColors(
    resolveGlassMaterial(
        com.example.data.KeyboardSettings(activeThemePreset = KeyboardThemePreset.CLASSIC_DARK, glassStyle = GlassStyle.CLASSIC),
        isDark = true
    )
)
