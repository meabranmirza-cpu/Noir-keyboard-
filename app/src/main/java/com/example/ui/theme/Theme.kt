package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = IosBlueDark,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF003A75),
    onPrimaryContainer = Color(0xFFD6E9FF),
    secondary = IosGreenDark,
    onSecondary = Color.White,
    error = IosRedDark,
    onError = Color.White,
    background = IosGroupedBgDark,
    onBackground = IosLabelDark,
    surface = IosCardBgDark,
    onSurface = IosLabelDark,
    surfaceVariant = IosSecondaryFillDark,
    onSurfaceVariant = IosSecondaryLabelDark,
    outline = IosSeparatorDark,
    outlineVariant = Color(0xFF2C2E34)
)

private val LightColorScheme = lightColorScheme(
    primary = IosBlueLight,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDDEEFF),
    onPrimaryContainer = Color(0xFF003D80),
    secondary = IosGreenLight,
    onSecondary = Color.White,
    error = IosRedLight,
    onError = Color.White,
    background = IosGroupedBgLight,
    onBackground = IosLabelLight,
    surface = IosCardBgLight,
    onSurface = IosLabelLight,
    surfaceVariant = IosSecondaryFillLight,
    onSurfaceVariant = IosSecondaryLabelLight,
    outline = IosSeparatorLight,
    outlineVariant = Color(0xFFE3E3DF)
)

val KeyflowShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun KeyflowTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = KeyflowShapes,
        content = content
    )
}
