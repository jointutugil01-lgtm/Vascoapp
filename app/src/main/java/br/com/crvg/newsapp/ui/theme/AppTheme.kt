package br.com.crvg.newsapp.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import br.com.crvg.newsapp.domain.model.ThemePreset

val LocalClubPalette = staticCompositionLocalOf { ClubColorPalettes.darkHome }

@Composable
fun AppTheme(preset: ThemePreset, content: @Composable () -> Unit) {
    val palette = ClubColorPalettes.forPreset(preset)
    val scheme = if (palette.isDark) darkColorScheme(
        primary = palette.accent, onPrimary = palette.onAccent,
        background = palette.background, onBackground = palette.textPrimary,
        surface = palette.surface, onSurface = palette.textPrimary,
        surfaceVariant = palette.surface, onSurfaceVariant = palette.textSecondary,
        outline = palette.border
    ) else lightColorScheme(
        primary = palette.accent, onPrimary = palette.onAccent,
        background = palette.background, onBackground = palette.textPrimary,
        surface = palette.surface, onSurface = palette.textPrimary,
        surfaceVariant = palette.surface, onSurfaceVariant = palette.textSecondary,
        outline = palette.border
    )
    val clubScheme = scheme.copy(
        secondary = palette.accent, onSecondary = palette.onAccent,
        secondaryContainer = palette.surface, onSecondaryContainer = palette.textPrimary,
        tertiary = palette.confirmed, outlineVariant = palette.border,
        surfaceContainer = palette.surface, surfaceContainerLow = palette.surface,
        surfaceContainerHigh = palette.surface, surfaceContainerHighest = palette.surface,
        surfaceContainerLowest = palette.background
    )
    CompositionLocalProvider(LocalClubPalette provides palette) {
        MaterialTheme(colorScheme = clubScheme, content = content)
    }
}
