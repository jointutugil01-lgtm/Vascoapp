package br.com.crvg.newsapp.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import br.com.crvg.newsapp.domain.model.ThemePreset
import org.junit.Assert.assertTrue
import org.junit.Test

/** Texto pequeno precisa de contraste mínimo de 4,5 para 1 (WCAG AA) nos três temas. */
class ThemeContrastTest {
    private fun contrast(text: Color, background: Color): Float {
        val (light, dark) = listOf(text.luminance(), background.luminance()).sortedDescending()
        return (light + 0.05f) / (dark + 0.05f)
    }

    @Test fun smallTextIsReadableInEveryTheme() = ThemePreset.entries.forEach { preset ->
        val p = ClubColorPalettes.forPreset(preset)
        fun badge(color: Color) = color.copy(alpha = 0.10f).compositeOver(p.bg)
        mapOf(
            "título" to (p.textPrimary to p.bg), "texto" to (p.textBody to p.bg), "secundário" to (p.textSecondary to p.bg),
            "secundário no topo" to (p.textSecondary to p.surfaceElevated), "destaque" to (p.accent to p.bg),
            "linha do Vasco" to (p.textSecondary to p.accentSoft.compositeOver(p.bg)),
            "oficial" to (p.official to badge(p.official)), "rumor" to (p.rumor to badge(p.rumor))
        ).forEach { (name, colors) ->
            val value = contrast(colors.first, colors.second)
            assertTrue("$preset, $name: $value", value >= 4.5f)
        }
    }
}
