package com.sushanth.hopshare.ui.theme

import androidx.compose.ui.graphics.Color

/** Accent palette the user can pick in Settings (same set as PopLauncher). */
data class ThemePalette(
    val id: String,
    val displayName: String,
    val primary: Color,
    val onPrimary: Color,
    val accent: Color,
    val isMonochrome: Boolean = false
) {
    companion object {
        val DEFAULT_MAROON = ThemePalette("default_maroon", "Pop Maroon", MaroonLight, Color.White, RoseAccent)
        val AMBER = ThemePalette("amber", "Amber Gold", AmberPrimary, Color.Black, AmberSecondary)
        val CYAN = ThemePalette("cyan", "Cyan Pop", CyanPrimary, Color.Black, CyanSecondary)
        val MINT = ThemePalette("emerald", "Emerald", MintPrimary, Color.Black, MintSecondary)
        val VIOLET = ThemePalette("violet", "Electric Violet", VioletPrimary, Color.White, VioletSecondary)
        val CORAL = ThemePalette("coral", "Coral Flame", CoralPrimary, Color.White, CoralSecondary)
        val MONOCHROME = ThemePalette(
            "monochrome", "Monochrome", Color(0xFFE0E0E0), Color.Black, Color(0xFFB0B0B0), isMonochrome = true
        )

        val entries: List<ThemePalette> = listOf(DEFAULT_MAROON, AMBER, CYAN, MINT, VIOLET, CORAL, MONOCHROME)

        fun fromId(id: String?): ThemePalette =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: DEFAULT_MAROON
    }
}
