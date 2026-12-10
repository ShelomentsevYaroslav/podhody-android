package com.artem.podhody.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

val LocalAppColors = staticCompositionLocalOf { DarkAppColors }

object PodhodyTheme {
    val colors: AppColors
        @Composable
        @ReadOnlyComposable
        get() = LocalAppColors.current
}

@Composable
fun PodhodyTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val appColors = if (darkTheme) DarkAppColors else LightAppColors
    val m3Scheme = if (darkTheme) {
        darkColorScheme(
            primary = appColors.primaryAccent,
            onPrimary = appColors.onPrimaryAccent,
            background = appColors.background,
            onBackground = appColors.textPrimary,
            surface = appColors.blockSurface,
            onSurface = appColors.textPrimary,
            surfaceVariant = appColors.exerciseSurface,
            onSurfaceVariant = appColors.textSecondary,
            outline = appColors.blockBorder
        )
    } else {
        lightColorScheme(
            primary = appColors.primaryAccent,
            onPrimary = appColors.onPrimaryAccent,
            background = appColors.background,
            onBackground = appColors.textPrimary,
            surface = appColors.blockSurface,
            onSurface = appColors.textPrimary,
            surfaceVariant = appColors.exerciseSurface,
            onSurfaceVariant = appColors.textSecondary,
            outline = appColors.blockBorder
        )
    }

    CompositionLocalProvider(LocalAppColors provides appColors) {
        MaterialTheme(
            colorScheme = m3Scheme,
            typography = AppTypography,
            content = content
        )
    }
}
