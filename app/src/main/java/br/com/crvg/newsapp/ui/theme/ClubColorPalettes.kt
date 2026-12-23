package br.com.crvg.newsapp.ui.theme

import androidx.compose.ui.graphics.Color
import br.com.crvg.newsapp.domain.model.ThemePreset

data class ClubPalette(
    val bg: Color, val surface: Color, val surfaceElevated: Color, val border: Color,
    val textPrimary: Color, val textSecondary: Color, val accent: Color, val accentSoft: Color,
    val onAccent: Color, val confirmed: Color, val setorista: Color, val rumor: Color,
    val glass: Color, val heroStart: Color, val heroMiddle: Color, val heroEnd: Color,
    val sash: Color, val watermark: Float, val isDark: Boolean
)

object ClubColorPalettes {
    val ptbrRed = Color(0xFFC8102E)
    val ptbrGold = Color(0xFFE5B94C)
    val ptbrGreen = Color(0xFF1B7A43)
    val darkHome = ClubPalette(
        bg = Color(0xFF070709), surface = Color(0xFF131318), surfaceElevated = Color(0xFF1D1D24),
        border = Color(0xFF292930), textPrimary = Color(0xFFF7F7FA), textSecondary = Color(0xFF9A9AA3),
        accent = ptbrRed, accentSoft = Color(0x26C8102E), onAccent = Color.White,
        confirmed = Color(0xFF30D158), setorista = Color(0xFF64D2FF), rumor = Color(0xFFFF9F0A),
        glass = Color(0xB8121218), heroStart = Color(0xFF16161C), heroMiddle = Color(0xFF0C0C10),
        heroEnd = Color(0xFF2B0810), sash = Color.White.copy(alpha = 0.085f), watermark = 0.14f, isDark = true
    )
    val lightAway = ClubPalette(
        bg = Color(0xFFF3F3F7), surface = Color.White, surfaceElevated = Color(0xFFEAEAF0),
        border = Color(0xFFDCDCE4), textPrimary = Color(0xFF111114), textSecondary = Color(0xFF63636B),
        accent = ptbrRed, accentSoft = Color(0x1AC8102E), onAccent = Color.White,
        confirmed = Color(0xFF1E8E3E), setorista = Color(0xFF0071E3), rumor = Color(0xFFC93400),
        glass = Color(0xC7FFFFFF), heroStart = Color.White, heroMiddle = Color(0xFFF0F0F5),
        heroEnd = Color(0xFFFBE6EA), sash = Color.Black.copy(alpha = 0.06f), watermark = 0.1f, isDark = false
    )
    val thirdKit = ClubPalette(
        bg = Color(0xFF050907), surface = Color(0xFF0F1713), surfaceElevated = Color(0xFF17231D),
        border = Color(0x33D4AF37), textPrimary = Color(0xFFF7F5EC), textSecondary = Color(0xFFA5B0A9),
        accent = Color(0xFFD4AF37), accentSoft = Color(0x26D4AF37), onAccent = Color(0xFF10160F),
        confirmed = Color(0xFF30D158), setorista = Color(0xFF70D7FF), rumor = Color(0xFFFF9F0A),
        glass = Color(0xC20D1511), heroStart = Color(0xFF12211A), heroMiddle = Color(0xFF09100C),
        heroEnd = Color(0xFF261E0A), sash = Color(0xFFD4AF37).copy(alpha = 0.09f), watermark = 0.16f, isDark = true
    )
    fun forPreset(preset: ThemePreset): ClubPalette = when (preset) {
        ThemePreset.DARK_HOME -> darkHome
        ThemePreset.LIGHT_AWAY -> lightAway
        ThemePreset.THIRD_KIT -> thirdKit
    }
}
