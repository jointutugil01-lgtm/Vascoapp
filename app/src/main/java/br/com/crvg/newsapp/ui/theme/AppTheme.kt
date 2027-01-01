package br.com.crvg.newsapp.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import br.com.crvg.newsapp.domain.model.ThemePreset

val LocalClubPalette = staticCompositionLocalOf { ClubColorPalettes.darkHome }

@Composable
fun AppTheme(preset: ThemePreset, content: @Composable () -> Unit) {
    val palette = ClubColorPalettes.forPreset(preset)
    val scheme = if (palette.isDark) darkColorScheme(
        primary = palette.accent, onPrimary = palette.onAccent,
        background = palette.bg, onBackground = palette.textPrimary,
        surface = palette.surface, onSurface = palette.textPrimary,
        surfaceVariant = palette.surfaceElevated, onSurfaceVariant = palette.textSecondary,
        outline = palette.border
    ) else lightColorScheme(
        primary = palette.accent, onPrimary = palette.onAccent,
        background = palette.bg, onBackground = palette.textPrimary,
        surface = palette.surface, onSurface = palette.textPrimary,
        surfaceVariant = palette.surface, onSurfaceVariant = palette.textSecondary,
        outline = palette.border
    )
    val clubScheme = scheme.copy(
        secondary = palette.accent, onSecondary = palette.onAccent,
        secondaryContainer = palette.surface, onSecondaryContainer = palette.textPrimary,
        // Sem isto, o seletor de hora e o "Desfazer" usam o roxo padrão do Android.
        primaryContainer = lerp(palette.surface, palette.accent, 0.25f), onPrimaryContainer = palette.textPrimary,
        inverseSurface = palette.textPrimary, inverseOnSurface = palette.bg,
        inversePrimary = if (palette.isDark) ClubColorPalettes.ptbrRed else Color(0xFFFF8A8F),
        tertiary = palette.confirmed, outlineVariant = palette.border,
        surfaceContainer = palette.surface, surfaceContainerLow = palette.surface,
        surfaceContainerHigh = palette.surfaceElevated, surfaceContainerHighest = palette.surfaceElevated,
        surfaceContainerLowest = palette.bg
    )
    CompositionLocalProvider(LocalClubPalette provides palette) {
        MaterialTheme(colorScheme = clubScheme, content = content)
    }
}
