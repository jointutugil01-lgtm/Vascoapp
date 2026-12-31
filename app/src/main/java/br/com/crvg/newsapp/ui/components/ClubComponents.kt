package br.com.crvg.newsapp.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.crvg.newsapp.domain.model.ReliabilityBadge
import br.com.crvg.newsapp.ui.theme.LocalClubPalette
import br.com.crvg.newsapp.ui.theme.official

@Composable
fun ReliabilityLabel(badge: ReliabilityBadge) {
    if (badge != ReliabilityBadge.OFICIAL && badge != ReliabilityBadge.RUMOR) return
    val palette = LocalClubPalette.current
    val color = when (badge) {
        ReliabilityBadge.OFICIAL -> palette.official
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
