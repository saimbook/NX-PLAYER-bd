package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Cinema Obsidian & Electric Amber Palette
val ObsidianVoid = Color(0xFF090B10)
val ObsidianSurface = Color(0xFF111520)
val ObsidianCard = Color(0xFF171C2A)
val ObsidianElevated = Color(0xFF1F2638)
val ObsidianOutline = Color(0xFF2B344D)

val AmberGlow = Color(0xFFFFB300)
val AmberMuted = Color(0xFF3E2D05)
val CoralFlame = Color(0xFFFF6D00)
val CoralMuted = Color(0xFF3A1A06)
val CyanWave = Color(0xFF26C6DA)
val CyanMuted = Color(0xFF0A2E36)

val IvoryText = Color(0xFFF2F4F8)
val SteelText = Color(0xFF9AA4B8)
val DimText = Color(0xFF68728A)

val ErrorCrimson = Color(0xFFFF5252)
val ErrorContainerDark = Color(0xFF3B1216)

enum class AppThemeColor(
    val primary: Color,
    val mutedContainer: Color,
    val secondary: Color,
    val secondaryMuted: Color,
) {
    AMBER(
        primary = Color(0xFFFFB300),
        mutedContainer = Color(0xFF3E2D05),
        secondary = Color(0xFFFF6D00),
        secondaryMuted = Color(0xFF3A1A06),
    ),
    CYAN(
        primary = Color(0xFF26C6DA),
        mutedContainer = Color(0xFF0A2E36),
        secondary = Color(0xFF00E5FF),
        secondaryMuted = Color(0xFF062A30),
    ),
    EMERALD(
        primary = Color(0xFF10B981),
        mutedContainer = Color(0xFF083525),
        secondary = Color(0xFF34D399),
        secondaryMuted = Color(0xFF0B2F22),
    ),
    CRIMSON(
        primary = Color(0xFFF43F5E),
        mutedContainer = Color(0xFF3D0C17),
        secondary = Color(0xFFFB7185),
        secondaryMuted = Color(0xFF36101B),
    ),
    VIOLET(
        primary = Color(0xFFA855F7),
        mutedContainer = Color(0xFF2B1045),
        secondary = Color(0xFFC084FC),
        secondaryMuted = Color(0xFF24103B),
    ),
}

enum class AppLanguage(val tag: String) {
    BENGALI("bn"),
    ENGLISH("en"),
}
