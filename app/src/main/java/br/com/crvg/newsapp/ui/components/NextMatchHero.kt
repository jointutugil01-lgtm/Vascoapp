package br.com.crvg.newsapp.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.crvg.newsapp.domain.model.MatchEvent
import br.com.crvg.newsapp.ui.theme.ClubColorPalettes
import br.com.crvg.newsapp.ui.theme.LocalClubPalette

@Composable
fun PortugalBrazilDivider() {
    Box(Modifier.fillMaxWidth().height(2.dp).background(
        Brush.horizontalGradient(listOf(ClubColorPalettes.ptbrRed, ClubColorPalettes.ptbrGold, ClubColorPalettes.ptbrGreen))
    ))
}

@Composable
fun NextMatchHero(match: MatchEvent, modifier: Modifier = Modifier) {
    val p = LocalClubPalette.current
    val shape = RoundedCornerShape(26.dp)
    Box(modifier.fillMaxWidth().clip(shape)
        .background(Brush.linearGradient(listOf(p.heroStart, p.heroMiddle, p.heroEnd)))
        .border(1.dp, p.border, shape)) {
        Canvas(Modifier.matchParentSize()) {
            val w = size.width; val h = size.height
            val sash = Path().apply {
                moveTo(w * 0.48f, 0f); lineTo(w * 0.68f, 0f)
                lineTo(w * 0.24f, h); lineTo(w * 0.04f, h); close()
            }
            drawPath(sash, p.sash)
        }
        CrossMark(Modifier.align(Alignment.BottomEnd).offset(x = 22.dp, y = 24.dp).size(150.dp),
            p.accent.copy(alpha = p.watermark))
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Próximo Jogo • " + match.competition,
                Modifier.background(p.accentSoft, CircleShape).padding(horizontal = 11.dp, vertical = 5.dp),
                color = p.accent, style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TeamColumn(match.homeTeam, match.isHome, Modifier.weight(1f))
                Text("×", Modifier.padding(horizontal = 8.dp), color = p.textSecondary,
                    style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Medium)
                TeamColumn(match.awayTeam, !match.isHome, Modifier.weight(1f))
            }
            MatchMetadataRow(match)
        }
    }
}

@Composable
private fun TeamColumn(name: String, isVasco: Boolean, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(7.dp)) {
        ClubCrest(name, isVasco)
        Text(name.uppercase(), color = LocalClubPalette.current.textPrimary,
            style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun MatchMetadataRow(match: MatchEvent) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        MetadataItem(0, UiFormatters.date(match.kickoffEpochMs).take(5) + " " +
            UiFormatters.time(match.kickoffEpochMs) + " BRT", Modifier.weight(1f))
        match.venue?.takeIf { it.isNotBlank() }?.let { MetadataItem(1, it, Modifier.weight(1f)) }
        match.broadcastChannel?.takeIf { it.isNotBlank() }?.let { MetadataItem(2, it, Modifier.weight(1f)) }
    }
}

@Composable
private fun MetadataItem(kind: Int, value: String, modifier: Modifier) {
    val p = LocalClubPalette.current
    Row(modifier.padding(horizontal = 3.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Canvas(Modifier.size(14.dp)) {
            val u = size.width / 16f
            fun pt(x: Float, y: Float) = Offset(x * u, y * u)
            val stroke = Stroke(width = 1.4f * u)
            when (kind) {
                0 -> {
                    drawCircle(p.textSecondary, 6f * u, pt(8f, 8f), style = stroke)
                    drawLine(p.textSecondary, pt(8f, 4f), pt(8f, 8f), 1.4f * u)
                    drawLine(p.textSecondary, pt(8f, 8f), pt(11f, 10f), 1.4f * u)
                }
                1 -> {
                    val path = Path().apply {
                        moveTo(8f*u, 15f*u); quadraticTo(2f*u, 8f*u, 2f*u, 6f*u)
                        quadraticTo(2f*u, 1f*u, 8f*u, 1f*u)
                        quadraticTo(14f*u, 1f*u, 14f*u, 6f*u)
                        quadraticTo(14f*u, 8f*u, 8f*u, 15f*u); close()
                    }
                    drawPath(path, p.textSecondary, style = stroke)
                    drawCircle(p.textSecondary, 2f*u, pt(8f, 6f), style = stroke)
                }
                else -> {
                    drawRoundRect(p.textSecondary, pt(1f, 3f), Size(14f*u, 10f*u), style = stroke)
                    drawLine(p.textSecondary, pt(5f, 15f), pt(11f, 15f), 1.4f*u)
                }
            }
        }
        Text(value, color = p.textSecondary, style = MaterialTheme.typography.labelSmall,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
