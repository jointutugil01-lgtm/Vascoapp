package br.com.crvg.newsapp.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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

fun TransferTracker.Stage.label(): String = when (this) {
    TransferTracker.Stage.NEGOCIACAO -> "NEGOCIANDO"
    TransferTracker.Stage.RECUSADA -> "RECUSADA"
    TransferTracker.Stage.AVANCADO -> "AVANÇADO"
    else -> name
}

fun TransferTracker.Direction.label(): String = when (this) {
    TransferTracker.Direction.CHEGADA -> "CHEGADA"
    TransferTracker.Direction.SAIDA -> "SAÍDA"
    TransferTracker.Direction.RENOVACAO -> "RENOVAÇÃO"
}

/** Entra, sai ou fica: dá para saber pelo desenho, sem ler. */
val TransferTracker.Direction?.icon: ImageVector get() = when (this) {
    TransferTracker.Direction.CHEGADA -> Icons.AutoMirrored.Filled.CallReceived
    TransferTracker.Direction.SAIDA -> Icons.AutoMirrored.Filled.CallMade
    TransferTracker.Direction.RENOVACAO -> Icons.Filled.Autorenew
    null -> Icons.Filled.SwapHoriz
}

/** Selo acima do título: humor, ou o mercado com a direção no desenho e a etapa na cor. */
@Composable
fun StoryTag(move: TransferTracker.Move?, humor: Boolean, modifier: Modifier = Modifier) {
    val palette = LocalClubPalette.current
    if (humor) return Tag("HUMOR", palette.humor, modifier)
    if (move == null) return
    val parts = listOfNotNull(move.direction?.label(), move.stage?.label())
    Tag(if (parts.size == 2) parts.joinToString("  /  ") else (listOf("MERCADO") + parts).joinToString("  /  "),
        move.stage?.let { palette.stage(it) } ?: palette.textSecondary, modifier, move.direction.icon)
}

@Composable
fun Tag(text: String, color: Color, modifier: Modifier = Modifier, icon: ImageVector? = null) {
    Surface(modifier, shape = CircleShape, color = color.copy(alpha = 0.10f)) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            if (icon != null) Icon(icon, null, Modifier.size(13.dp), tint = color)
            Text(text, color = color, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        }
    }
}
