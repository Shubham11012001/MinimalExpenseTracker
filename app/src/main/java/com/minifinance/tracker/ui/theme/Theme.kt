package com.minifinance.tracker.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class FinanceColors(
    val border: Color,
    val textTertiary: Color,
    val emerald: Color,
    val emeraldSoft: Color,
    val coral: Color,
    val coralSoft: Color,
    val amber: Color,
    val amberSoft: Color
)

val LocalFinanceColors = staticCompositionLocalOf {
    FinanceColors(
        border = LightBorder,
        textTertiary = LightTextTertiary,
        emerald = LightEmerald,
        emeraldSoft = LightEmeraldSoft,
        coral = LightCoral,
        coralSoft = LightCoralSoft,
        amber = LightAmber,
        amberSoft = LightAmberSoft
    )
}

private val LightColorScheme = lightColorScheme(
    primary = LightEmerald,
    onPrimary = Color.White,
    primaryContainer = LightEmeraldSoft,
    onPrimaryContainer = LightEmerald,
    secondary = LightTextPrimary,
    onSecondary = Color.White,
    secondaryContainer = LightSurfaceVariant,
    onSecondaryContainer = LightTextPrimary,
    error = LightCoral,
    onError = Color.White,
    errorContainer = LightCoralSoft,
    onErrorContainer = LightCoral,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    outline = LightBorder,
    outlineVariant = LightBorder
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkEmerald,
    onPrimary = Color(0xFF0A241A),
    primaryContainer = DarkEmeraldSoft,
    onPrimaryContainer = DarkEmerald,
    secondary = DarkTextPrimary,
    onSecondary = Color(0xFF141615),
    secondaryContainer = DarkSurfaceVariant,
    onSecondaryContainer = DarkTextPrimary,
    error = DarkCoral,
    onError = Color(0xFF2D1010),
    errorContainer = DarkCoralSoft,
    onErrorContainer = DarkCoral,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkBorder,
    outlineVariant = DarkBorder
)

private val LightExtendedColors = FinanceColors(
    border = LightBorder,
    textTertiary = LightTextTertiary,
    emerald = LightEmerald,
    emeraldSoft = LightEmeraldSoft,
    coral = LightCoral,
    coralSoft = LightCoralSoft,
    amber = LightAmber,
    amberSoft = LightAmberSoft
)

private val DarkExtendedColors = FinanceColors(
    border = DarkBorder,
    textTertiary = DarkTextTertiary,
    emerald = DarkEmerald,
    emeraldSoft = DarkEmeraldSoft,
    coral = DarkCoral,
    coralSoft = DarkCoralSoft,
    amber = DarkAmber,
    amberSoft = DarkAmberSoft
)

object MiniFinanceTheme {
    val colors: FinanceColors
        @Composable
        get() = LocalFinanceColors.current
}

@Composable
fun MiniFinanceTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalFinanceColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MiniFinanceTypography,
            content = content
        )
    }
}
