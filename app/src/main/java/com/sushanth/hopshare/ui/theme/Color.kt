package com.sushanth.hopshare.ui.theme

import androidx.compose.ui.graphics.luminance
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

// Palette and canvas tokens are shared with PopLauncher so both apps feel like one family.

// ============================================================
// MAROON (brand)
// ============================================================
val MaroonPrimary = Color(0xFF8B1E3F)
val MaroonLight = Color(0xFFB83A5C)
val MaroonDark = Color(0xFF5E1029)
val MaroonContainer = Color(0xFF64182F)
val MaroonContainerLight = Color(0xFFFFD9E2)

// ============================================================
// WARM ACCENTS
// ============================================================
val RoseAccent = Color(0xFFC94F70)
val RoseLight = Color(0xFFE9829D)
val RoseDark = Color(0xFF8F2948)

val PeachAccent = Color(0xFFD9795B)
val PeachLight = Color(0xFFF0A58E)
val PeachDark = Color(0xFF99452F)

// ============================================================
// SELECTABLE PALETTE PRIMARIES (same set as PopLauncher)
// ============================================================
val CyanPrimary = Color(0xFF00E5FF)
val CyanSecondary = Color(0xFF80F0FF)
val AmberPrimary = Color(0xFFFFB703)
val AmberSecondary = Color(0xFFFFD166)
val MintPrimary = Color(0xFF00F5D4)
val MintSecondary = Color(0xFF7DF8E7)
val VioletPrimary = Color(0xFFC77DFF)
val VioletSecondary = Color(0xFFE0AAFF)
val CoralPrimary = Color(0xFFFF6B6B)
val CoralSecondary = Color(0xFFFF9E9E)

// ============================================================
// SEMANTIC COLOURS (meaning stays fixed whatever the palette)
// ============================================================
val EmeraldPrimary = Color(0xFF10B981) // savings / best value
val EmeraldLight = Color(0xFF34D399)
val CyanAccent = Color(0xFF06B6D4) // walking routes
val AmberSurge = Color(0xFFF59E0B) // surge
val RoseAlert = Color(0xFFF43F5E) // error / unavailable

// Route dots, Rapido style: green pickup, red drop.
val PickupGreen = Color(0xFF1FAA59)
val DropRed = Color(0xFFE5484D)

// ============================================================
// DARK CANVAS
// ============================================================
val DarkCanvasBackground = Color(0xFF10090C)
val DarkCanvasSurface = Color(0xFF180F12)
val DarkCanvasSurfaceVariant = Color(0xFF26171C)
val DarkCanvasSurfaceContainer = Color(0xFF211419)
val DarkCanvasOnBackground = Color(0xFFFFF0F3)
val DarkCanvasOnSurface = Color(0xFFFFF0F3)
val DarkCanvasOnSurfaceVariant = Color(0xFFD8BEC5)
val DarkCanvasOutline = Color(0xFF76545E)
val DarkCanvasOutlineVariant = Color(0xFF49343A)

// ============================================================
// LIGHT CANVAS
// ============================================================
val LightCanvasBackground = Color(0xFFFFF8F9)
val LightCanvasSurface = Color(0xFFFFFBFC)
val LightCanvasSurfaceVariant = Color(0xFFF3E1E5)
val LightCanvasSurfaceContainer = Color(0xFFF8ECEF)
val LightCanvasOnBackground = Color(0xFF21181B)
val LightCanvasOnSurface = Color(0xFF21181B)
val LightCanvasOnSurfaceVariant = Color(0xFF59454B)
val LightCanvasOutline = Color(0xFF8D747B)
val LightCanvasOutlineVariant = Color(0xFFD9C2C8)

// Surface aliases
val Slate950 = DarkCanvasBackground
val Slate900 = DarkCanvasSurface
val Slate800 = DarkCanvasSurfaceVariant
val Slate700 = DarkCanvasOutline
val Slate400 = DarkCanvasOnSurfaceVariant
val Slate200 = DarkCanvasOnBackground
val White = Color(0xFFFFFFFF)

/** Deep emerald: white text on it is ~5.5:1, and it reads as "savings" on light surfaces. */
val EmeraldDeep = Color(0xFF047857)

/** Savings text that stays readable: [EmeraldPrimary] is only ~2.5:1 on light surfaces. */
val ColorScheme.savingsText: Color
    get() = if (surface.luminance() > 0.5f) EmeraldDeep else EmeraldLight

/** Walking-distance text: [CyanAccent] is ~2.4:1 on light surfaces, so use a deeper cyan there. */
val ColorScheme.walkText: Color
    get() = if (surface.luminance() > 0.5f) Color(0xFF0E7490) else CyanAccent

// ============================================================
// COLOUR MATH (from PopLauncher)
// ============================================================
private val DarkContrastCandidate = Color(0xFF181516)

/** White or near-black, whichever reads better on [background]. */
fun bestOnColor(background: Color): Color {
    val whiteContrast = contrastRatio(background, Color.White)
    val darkContrast = contrastRatio(background, DarkContrastCandidate)
    return if (whiteContrast >= darkContrast) Color.White else DarkContrastCandidate
}

fun contrastRatio(first: Color, second: Color): Float {
    val l1 = relativeLuminance(first)
    val l2 = relativeLuminance(second)
    return (max(l1, l2) + 0.05f) / (min(l1, l2) + 0.05f)
}

/** Opaque mix of [foreground] over [background]; [amount] is the foreground share. */
fun blend(foreground: Color, background: Color, amount: Float): Color {
    val a = amount.coerceIn(0f, 1f)
    val inv = 1f - a
    return Color(
        red = foreground.red * a + background.red * inv,
        green = foreground.green * a + background.green * inv,
        blue = foreground.blue * a + background.blue * inv,
        alpha = 1f
    )
}

private fun relativeLuminance(color: Color): Float {
    fun linear(channel: Float): Float =
        if (channel <= 0.03928f) channel / 12.92f else ((channel + 0.055f) / 1.055f).pow(2.4f)
    return 0.2126f * linear(color.red) + 0.7152f * linear(color.green) + 0.0722f * linear(color.blue)
}
