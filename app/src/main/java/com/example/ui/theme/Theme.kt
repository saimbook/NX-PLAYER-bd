package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private fun buildDarkColorScheme(themeColor: AppThemeColor) = darkColorScheme(
    primary = themeColor.primary,
    onPrimary = ObsidianVoid,
    primaryContainer = themeColor.mutedContainer,
    onPrimaryContainer = themeColor.primary,
    secondary = themeColor.secondary,
    onSecondary = ObsidianVoid,
    secondaryContainer = themeColor.secondaryMuted,
    onSecondaryContainer = themeColor.secondary,
    tertiary = CyanWave,
    onTertiary = ObsidianVoid,
    tertiaryContainer = CyanMuted,
    onTertiaryContainer = CyanWave,
    background = ObsidianVoid,
    onBackground = IvoryText,
    surface = ObsidianSurface,
    onSurface = IvoryText,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = SteelText,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianCard,
    surfaceContainerHigh = ObsidianElevated,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutline.copy(alpha = 0.5f),
    error = ErrorCrimson,
    onError = IvoryText,
    errorContainer = ErrorContainerDark,
    onErrorContainer = ErrorCrimson,
)

private val DrishyaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun DrishyaPlayerTheme(
    themeColor: AppThemeColor = AppThemeColor.AMBER,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = buildDarkColorScheme(themeColor),
        typography = DrishyaTypography,
        shapes = DrishyaShapes,
        content = content,
    )
}
