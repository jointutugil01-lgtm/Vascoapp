package br.com.crvg.newsapp.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import br.com.crvg.newsapp.domain.model.ThemePreset
import br.com.crvg.newsapp.domain.util.TransferTracker

data class ClubPalette(
    val bg: Color, val surface: Color, val surfaceElevated: Color, val border: Color,
    val textPrimary: Color, val textSecondary: Color, val accent: Color, val accentSoft: Color,
    val onAccent: Color, val confirmed: Color, val setorista: Color, val rumor: Color,
    val glass: Color, val heroStart: Color, val heroMiddle: Color, val heroEnd: Color,
    val sash: Color, val watermark: Float, val isDark: Boolean
)

/** Texto de leitura: abaixo do título em destaque, mas com contraste confortável. */
val ClubPalette.textBody: Color get() = lerp(textSecondary, textPrimary, 0.75f)

/** Selo do clube. No tema escuro, o vermelho da camisa não tem contraste para letras pequenas. */
val ClubPalette.official: Color get() = if (isDark) Color(0xFFFF5263) else accent

/** Cada etapa da negociação tem sua cor; sondagem é neutra, porque ainda não diz nada. */
fun ClubPalette.stage(stage: TransferTracker.Stage): Color = when (stage) {
    TransferTracker.Stage.SONDAGEM, TransferTracker.Stage.NEGADO -> textSecondary
    TransferTracker.Stage.NEGOCIACAO -> if (isDark) Color(0xFF5ED3D0) else Color(0xFF0B6663)
    TransferTracker.Stage.PROPOSTA -> if (isDark) Color(0xFF6FB1FF) else Color(0xFF0A5FB4)
    TransferTracker.Stage.AVANCADO -> if (isDark) Color(0xFFFFC24D) else Color(0xFF7A4A00)
    TransferTracker.Stage.FECHADO -> if (isDark) Color(0xFF30D158) else Color(0xFF12663A)
    TransferTracker.Stage.RECUSADA, TransferTracker.Stage.MELOU -> if (isDark) Color(0xFFFF5263) else Color(0xFFB3102A)
}

val ClubPalette.humor: Color get() = if (isDark) Color(0xFFC9A0FF) else Color(0xFF7A3DB8)

/** Papel picado neutro, sempre um tom distante do fundo. Os poucos vermelhos entram em Confetti. */
val ClubPalette.confetti: List<Color> get() = when {
    isDark -> listOf(Color(0xFFE5E5E5), Color(0xFF9B9B9B), Color(0xFF6A6A70))
    bg == Color.White -> listOf(Color(0xFF0F1419), Color(0xFF6B7A86), Color(0xFF9AA6B0))
    else -> listOf(Color(0xFF1A170E), Color(0xFF8A7A3C), Color(0xFFAA9752))
}

object ClubColorPalettes {
    val ptbrRed = Color(0xFFC8102E)
    val thirdKitRed = Color(0xFFC41625)
    val ptbrGold = Color(0xFFE5B94C)
    val ptbrGreen = Color(0xFF1B7A43)
    val darkHome = ClubPalette(
        bg = Color(0xFF000000), surface = Color(0xFF080808), surfaceElevated = Color(0xFF111111),
        border = Color(0xFF242424), textPrimary = Color(0xFFFFFFFF), textSecondary = Color(0xFF9B9B9B),
        accent = Color(0xFFE5E5E5), accentSoft = Color(0x18FFFFFF), onAccent = Color.Black,
        confirmed = Color(0xFF30D158), setorista = Color(0xFF9B9B9B), rumor = Color(0xFF8B8B8B),
        glass = Color(0xD0080808), heroStart = Color(0xFF0B0B0B), heroMiddle = Color(0xFF050505),
        heroEnd = Color(0xFF000000), sash = Color.White.copy(alpha = 0.05f), watermark = 0.06f, isDark = true
    )
    val lightAway = ClubPalette(
        bg = Color(0xFFFFFFFF), surface = Color.White, surfaceElevated = Color(0xFFF7F8FA),
        border = Color(0xFFE6E7EA), textPrimary = Color(0xFF0F1419), textSecondary = Color(0xFF536471),
        accent = ptbrRed, accentSoft = Color(0x1AC8102E), onAccent = Color.White,
        confirmed = Color(0xFF1E8E3E), setorista = Color(0xFF0071E3), rumor = Color(0xFFB83000),
        glass = Color(0xD8FFFFFF), heroStart = Color.White, heroMiddle = Color(0xFFF7F8FA),
        heroEnd = Color(0xFFFFFFFF), sash = Color.Black.copy(alpha = 0.04f), watermark = 0.04f, isDark = false
    )
    val thirdKit = ClubPalette(
        bg = Color(0xFFFBF4D8), surface = Color(0xFFFFF9E5), surfaceElevated = Color(0xFFF6EECF),
        border = Color(0xFFE3D59C), textPrimary = Color(0xFF1A170E), textSecondary = Color(0xFF6B6247),
        accent = thirdKitRed, accentSoft = Color(0x1AC41625), onAccent = Color.White,
        confirmed = Color(0xFF267A43), setorista = Color(0xFF536471), rumor = Color(0xFF665C45),
        glass = Color(0xD9FBF4D8), heroStart = Color(0xFFFFF9E5), heroMiddle = Color(0xFFFBF4D8),
        heroEnd = Color(0xFFF8EBC2), sash = Color(0xFFC41625).copy(alpha = 0.07f), watermark = 0.05f, isDark = false
    )
    fun forPreset(preset: ThemePreset): ClubPalette = when (preset) {
        ThemePreset.DARK_HOME -> darkHome
        ThemePreset.LIGHT_AWAY -> lightAway
        ThemePreset.THIRD_KIT -> thirdKit
    }
}
