package com.sushanth.hopshare.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

private val DarkColorScheme = darkColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color(0xFF042118),
    primaryContainer = MaroonContainer,
    onPrimaryContainer = MaroonContainerLight,

    secondary = RoseAccent,
    onSecondary = Color(0xFF3B0718),
    secondaryContainer = Color(0xFF5A1C30),
    onSecondaryContainer = Color(0xFFFFD9E2),

    tertiary = PeachAccent,
    onTertiary = Color(0xFF3A0E06),

    background = DarkCanvasBackground,
    onBackground = DarkCanvasOnBackground,

    surface = DarkCanvasSurface,
    onSurface = DarkCanvasOnSurface,

    surfaceVariant = DarkCanvasSurfaceVariant,
    onSurfaceVariant = DarkCanvasOnSurfaceVariant,

    surfaceContainer = DarkCanvasSurfaceContainer,

    outline = DarkCanvasOutline,
    outlineVariant = DarkCanvasOutlineVariant,

    error = RoseAlert,
    onError = Color(0xFF690005)
)

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldLight,
    onPrimaryContainer = Color(0xFF042118),

    secondary = MaroonPrimary,
    onSecondary = Color.White,
    secondaryContainer = MaroonContainerLight,
    onSecondaryContainer = MaroonDark,

    tertiary = PeachDark,
    onTertiary = Color.White,

    background = LightCanvasBackground,
    onBackground = LightCanvasOnBackground,

    surface = LightCanvasSurface,
    onSurface = LightCanvasOnSurface,

    surfaceVariant = LightCanvasSurfaceVariant,
    onSurfaceVariant = LightCanvasOnSurfaceVariant,

    surfaceContainer = LightCanvasSurfaceContainer,

    outline = LightCanvasOutline,
    outlineVariant = LightCanvasOutlineVariant,

    error = RoseAlert,
    onError = Color.White
)

@Composable
fun HopShareTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}