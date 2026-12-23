package br.com.crvg.newsapp.ui.theme

import androidx.compose.ui.graphics.Color
import br.com.crvg.newsapp.domain.model.ThemePreset

data class ClubPalette(
    val background: Color,
    val surface: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color,
    val onAccent: Color,
    val confirmed: Color,
    val rumor: Color,
    val isDark: Boolean
)

object ClubColorPalettes {
    val darkHome = ClubPalette(
        background = Color(0xFF0A0A0C), surface = Color(0xFF16161A),
        border = Color(0xFF26262C), textPrimary = Color(0xFFF5F5F7),
        textSecondary = Color(0xFF98989F), accent = Color(0xFFC8102E), onAccent = Color.White,
        confirmed = Color(0xFF30D158), rumor = Color(0xFFFF9F0A), isDark = true
    )
    val lightAway = ClubPalette(
        background = Color(0xFFF5F5F7), surface = Color(0xFFFFFFFF),
        border = Color(0xFFE5E5EA), textPrimary = Color(0xFF111113),
        textSecondary = Color(0xFF636366), accent = Color(0xFFC8102E), onAccent = Color.White,
        confirmed = Color(0xFF248A3D), rumor = Color(0xFFC93400), isDark = false
    )
    // seasonal swap target
    val thirdKit = ClubPalette(
        background = Color(0xFF101113), surface = Color(0xFF1D2024),
        border = Color(0xFF34383E), textPrimary = Color(0xFFF5F5F7),
        textSecondary = Color(0xFFA6A8AE), accent = Color(0xFFD5A944), onAccent = Color(0xFF101113),
        confirmed = Color(0xFF30D158), rumor = Color(0xFFFF9F0A), isDark = true
    )

    fun forPreset(preset: ThemePreset): ClubPalette = when (preset) {
        ThemePreset.DARK_HOME -> darkHome
        ThemePreset.LIGHT_AWAY -> lightAway
        ThemePreset.THIRD_KIT -> thirdKit
    }
}
