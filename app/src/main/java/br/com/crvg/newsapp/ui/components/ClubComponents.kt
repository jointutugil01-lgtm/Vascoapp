package br.com.crvg.newsapp.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.crvg.newsapp.domain.model.ReliabilityBadge
import br.com.crvg.newsapp.ui.theme.ClubColorPalettes
import br.com.crvg.newsapp.ui.theme.LocalClubPalette

val ClubCardShape = RoundedCornerShape(22.dp)

@Composable
fun ClubSurface(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val palette = LocalClubPalette.current
    Surface(
        modifier = modifier.animateContentSize(),
        shape = ClubCardShape,
        color = palette.surface,
        border = BorderStroke(1.dp, palette.border),
        content = content
    )
}

@Composable
fun StatusDot(color: Color, modifier: Modifier = Modifier) {
    Box(modifier.size(8.dp).background(color, CircleShape))
}

@Composable
fun ReliabilityLabel(badge: ReliabilityBadge) {
    if (badge != ReliabilityBadge.OFICIAL && badge != ReliabilityBadge.RUMOR) return
    val palette = LocalClubPalette.current
    val color = when (badge) {
        ReliabilityBadge.OFICIAL -> if (palette.isDark) ClubColorPalettes.ptbrRed else palette.accent
        ReliabilityBadge.CONFIRMADO, ReliabilityBadge.SETORISTA, ReliabilityBadge.NEUTRO -> palette.textSecondary
        ReliabilityBadge.RUMOR -> palette.rumor
    }
    Surface(shape = CircleShape, color = color.copy(alpha = 0.12f)) {
        Text(
            text = badge.name,
            color = color,
            fontWeight = FontWeight.SemiBold,
            style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}
