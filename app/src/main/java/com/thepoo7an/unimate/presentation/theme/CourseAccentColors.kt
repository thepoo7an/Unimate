package com.thepoo7an.unimate.presentation.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import kotlin.math.abs

/**
 * Provides deterministic, theme-aware accent colors for courses, timeline tracks, and quick tiles
 * using tokens defined strictly inside Color.kt.
 */
object CourseAccentColors {
    private val darkPalette = listOf(
        AccentSkyDark,
        AccentIndigoDark,
        AccentEmeraldDark,
        AccentAmberDark,
        AccentVioletDark,
        AccentRoseDark
    )

    private val lightPalette = listOf(
        AccentSkyLight,
        AccentIndigoLight,
        AccentEmeraldLight,
        AccentAmberLight,
        AccentVioletLight,
        AccentRoseLight
    )

    fun accentFor(key: String, colorScheme: ColorScheme): Color {
        val isDark = colorScheme.background.luminance() < 0.5f
        val palette = if (isDark) darkPalette else lightPalette
        val index = abs(key.hashCode()) % palette.size
        return palette[index]
    }

    fun warningAccent(colorScheme: ColorScheme): Color {
        return if (colorScheme.background.luminance() < 0.5f) AccentAmberDark else AccentAmberLight
    }
}
