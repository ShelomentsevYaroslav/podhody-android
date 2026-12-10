package com.artem.podhody.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
data class AppColors(
    val isDark: Boolean,
    val background: Color,
    val blockSurface: Color,
    val blockBorder: Color,
    val exerciseSurface: Color,
    val chipSurface: Color,
    val chipBorder: Color,
    val primaryAccent: Color,
    val onPrimaryAccent: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val up: Color,
    val upContainer: Color,
    val down: Color,
    val downContainer: Color,
    val mixed: Color,
    val mixedContainer: Color,
    val warmup: Color,
    val warmupContainer: Color,
    val neutral: Color,
    val neutralContainer: Color,
    val divider: Color
)

val DarkAppColors = AppColors(
    isDark = true,
    background = Color(0xFF0E1014),
    blockSurface = Color(0xFF171A21),
    blockBorder = Color(0xFF252A36),
    exerciseSurface = Color(0xFF1E222B),
    chipSurface = Color(0xFF262B37),
    chipBorder = Color(0xFF353C4D),
    primaryAccent = Color(0xFFB8F135),
    onPrimaryAccent = Color(0xFF0E1014),
    textPrimary = Color(0xFFF3F4F6),
    textSecondary = Color(0xFF9CA3AF),
    textMuted = Color(0xFF6B7280),
    up = Color(0xFF34D399),
    upContainer = Color(0xFF132D24),
    down = Color(0xFFF87171),
    downContainer = Color(0xFF33181B),
    mixed = Color(0xFFFBBF24),
    mixedContainer = Color(0xFF332611),
    warmup = Color(0xFFFBBF24),
    warmupContainer = Color(0xFF2F2310),
    neutral = Color(0xFF9CA3AF),
    neutralContainer = Color(0xFF232834),
    divider = Color(0xFF262B36)
)

val LightAppColors = AppColors(
    isDark = false,
    background = Color(0xFFF5F6F8),
    blockSurface = Color(0xFFFFFFFF),
    blockBorder = Color(0xFFE2E6EE),
    exerciseSurface = Color(0xFFF1F3F7),
    chipSurface = Color(0xFFFFFFFF),
    chipBorder = Color(0xFFD5DBE6),
    primaryAccent = Color(0xFF16A34A),
    onPrimaryAccent = Color(0xFFFFFFFF),
    textPrimary = Color(0xFF111827),
    textSecondary = Color(0xFF4B5563),
    textMuted = Color(0xFF9CA3AF),
    up = Color(0xFF059669),
    upContainer = Color(0xFFD1FAE5),
    down = Color(0xFFDC2626),
    downContainer = Color(0xFFFEE2E2),
    mixed = Color(0xFFD97706),
    mixedContainer = Color(0xFFFEF3C7),
    warmup = Color(0xFFB45309),
    warmupContainer = Color(0xFFFEF3C7),
    neutral = Color(0xFF6B7280),
    neutralContainer = Color(0xFFE5E7EB),
    divider = Color(0xFFE5E7EB)
)

val BlockAccentColors: List<Color> = listOf(
    Color(0xFFB8F135), // Electric Lime
    Color(0xFF38BDF8), // Sky Blue
    Color(0xFFFB923C), // Coral Orange
    Color(0xFFA78BFA), // Violet
    Color(0xFF34D399), // Emerald
    Color(0xFFF472B6), // Rose
    Color(0xFFFBBF24)  // Amber
)

fun blockAccentColor(index: Int): Color {
    val safeIndex = ((index % BlockAccentColors.size) + BlockAccentColors.size) % BlockAccentColors.size
    return BlockAccentColors[safeIndex]
}
