package com.sushanth.hopshare.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

// Base schemes mirror PopLauncher's maroon / rose / peach scheme.
private val DarkColorScheme = darkColorScheme(
    primary = MaroonLight,
    onPrimary = Color.White,
    primaryContainer = MaroonContainer,
    onPrimaryContainer = MaroonContainerLight,
    secondary = RoseLight,
    onSecondary = Color(0xFF3B0718),
    secondaryContainer = Color(0xFF5A1C30),
    onSecondaryContainer = Color(0xFFFFD9E2),
    tertiary = PeachLight,
    onTertiary = Color(0xFF3A0E06),
    tertiaryContainer = Color(0xFF633021),
    onTertiaryContainer = Color(0xFFFFDBD0),
    background = DarkCanvasBackground,
    onBackground = DarkCanvasOnBackground,
    surface = DarkCanvasSurface,
    onSurface = DarkCanvasOnSurface,
    surfaceVariant = DarkCanvasSurfaceVariant,
    onSurfaceVariant = DarkCanvasOnSurfaceVariant,
    surfaceContainer = DarkCanvasSurfaceContainer,
    outline = DarkCanvasOutline,
    outlineVariant = DarkCanvasOutlineVariant,
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

private val LightColorScheme = lightColorScheme(
    primary = MaroonPrimary,
    onPrimary = Color.White,
    primaryContainer = MaroonContainerLight,
    onPrimaryContainer = MaroonDark,
    secondary = RoseDark,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFD9E2),
    onSecondaryContainer = Color(0xFF4A0B20),
    tertiary = PeachDark,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFDBD0),
    onTertiaryContainer = Color(0xFF4A160D),
    background = LightCanvasBackground,
    onBackground = LightCanvasOnBackground,
    surface = LightCanvasSurface,
    onSurface = LightCanvasOnSurface,
    surfaceVariant = LightCanvasSurfaceVariant,
    onSurfaceVariant = LightCanvasOnSurfaceVariant,
    surfaceContainer = LightCanvasSurfaceContainer,
    outline = LightCanvasOutline,
    outlineVariant = LightCanvasOutlineVariant,
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002)
)

@Composable
fun HopShareTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    palette: ThemePalette = ThemePalette.DEFAULT_MAROON,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = remember(palette, darkTheme) {
        val base = if (darkTheme) DarkColorScheme else LightColorScheme
        when {
            palette.isMonochrome -> {
                val primary = if (darkTheme) Color(0xFFEEEEEE) else Color(0xFF1E1E1E)
                val onPrimary = if (darkTheme) Color(0xFF121212) else Color.White
                val onBg = if (darkTheme) Color(0xFFF5F5F5) else Color(0xFF151515)
                base.copy(
                    primary = primary,
                    onPrimary = onPrimary,
                    primaryContainer = if (darkTheme) Color(0xFF333333) else Color(0xFFDDDDDD),
                    onPrimaryContainer = primary,
                    secondary = if (darkTheme) Color(0xFFCCCCCC) else Color(0xFF333333),
                    onSecondary = onPrimary,
                    secondaryContainer = if (darkTheme) Color(0xFF2A2A2A) else Color(0xFFE8E8E8),
                    onSecondaryContainer = onBg,
                    tertiary = if (darkTheme) Color(0xFFAAAAAA) else Color(0xFF555555),
                    onTertiary = onPrimary,
                    background = if (darkTheme) Color(0xFF121212) else Color(0xFFF8F8F8),
                    onBackground = onBg,
                    surface = if (darkTheme) Color(0xFF1C1C1C) else Color(0xFFFFFFFF),
                    onSurface = onBg,
                    surfaceVariant = if (darkTheme) Color(0xFF282828) else Color(0xFFE2E2E2),
                    onSurfaceVariant = if (darkTheme) Color(0xFFCCCCCC) else Color(0xFF444444),
                    surfaceContainer = if (darkTheme) Color(0xFF222222) else Color(0xFFF0F0F0),
                    outline = if (darkTheme) Color(0xFF6A6A6A) else Color(0xFF8A8A8A),
                    outlineVariant = if (darkTheme) Color(0xFF3A3A3A) else Color(0xFFD6D6D6)
                )
            }
            palette != ThemePalette.DEFAULT_MAROON -> {
                val background = base.background
                // Bright accents (amber, cyan) are unreadable as text on light surfaces; deepen them there.
                val primary = if (darkTheme) palette.primary else blend(palette.primary, Color.Black, 0.65f)
                val accent = palette.accent
                val primaryContainer = blend(palette.primary, background, if (darkTheme) 0.28f else 0.18f)
                val secondaryContainer = blend(accent, background, if (darkTheme) 0.22f else 0.14f)
                base.copy(
                    primary = primary,
                    onPrimary = bestOnColor(primary),
                    primaryContainer = primaryContainer,
                    onPrimaryContainer = bestOnColor(primaryContainer),
                    secondary = accent,
                    onSecondary = bestOnColor(accent),
                    secondaryContainer = secondaryContainer,
                    onSecondaryContainer = bestOnColor(secondaryContainer),
                    tertiary = accent,
                    onTertiary = bestOnColor(accent),
                    tertiaryContainer = secondaryContainer,
                    onTertiaryContainer = bestOnColor(secondaryContainer)
                )
            }
            else -> base
        }
    }

    // enableEdgeToEdge() follows the system theme; match the status/nav bar icons to the in-app theme instead.
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
