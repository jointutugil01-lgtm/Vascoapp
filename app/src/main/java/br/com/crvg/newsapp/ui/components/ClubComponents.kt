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
import br.com.crvg.newsapp.domain.util.TransferTracker
import br.com.crvg.newsapp.ui.theme.LocalClubPalette
import br.com.crvg.newsapp.ui.theme.humor
import br.com.crvg.newsapp.ui.theme.official
import br.com.crvg.newsapp.ui.theme.stage

@Composable
fun ReliabilityLabel(badge: ReliabilityBadge) {
    if (badge != ReliabilityBadge.OFICIAL && badge != ReliabilityBadge.RUMOR) return
    val palette = LocalClubPalette.current
    val color = when (badge) {
        ReliabilityBadge.OFICIAL -> palette.official
        ReliabilityBadge.CONFIRMADO, ReliabilityBadge.SETORISTA, ReliabilityBadge.NEUTRO -> palette.textSecondary
        ReliabilityBadge.RUMOR -> palette.rumor
    }
    Tag(badge.name, color)
}

fun TransferTracker.Stage.label(): String = if (this == TransferTracker.Stage.AVANCADO) "AVANÇADO" else name

/** Selo de mercado (cor da etapa) ou de humor, acima do título. */
@Composable
fun StoryTag(stage: TransferTracker.Stage?, humor: Boolean, modifier: Modifier = Modifier) {
    val palette = LocalClubPalette.current
    if (humor) Tag("HUMOR", palette.humor, modifier) else if (stage != null) Tag("MERCADO  /  ${stage.label()}", palette.stage(stage), modifier)
}

@Composable
fun Tag(text: String, color: Color, modifier: Modifier = Modifier) {
    Surface(modifier, shape = CircleShape, color = color.copy(alpha = 0.10f)) {
        Text(
            text = text,
            color = color,
            fontWeight = FontWeight.SemiBold,
            style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}
