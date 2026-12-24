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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material3.Icon
import br.com.crvg.newsapp.domain.util.CountdownFormatter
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
fun NextMatchHero(match: MatchEvent, now: Long, modifier: Modifier = Modifier) {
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
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 13.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
            Text("Próximo Jogo" + (br.com.crvg.newsapp.domain.util.DecisiveDay.label(match)?.let { " • $it" } ?: "") + " • " + match.competition,
                Modifier.background(p.accentSoft, CircleShape).padding(horizontal = 11.dp, vertical = 5.dp),
                color = p.accent, style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TeamColumn(match.homeTeam, match.isHome, Modifier.weight(1f))
                Text("×", Modifier.padding(horizontal = 8.dp), color = p.textSecondary,
                    style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Medium)
                TeamColumn(match.awayTeam, !match.isHome, Modifier.weight(1f))
            }
            CountdownPill(match.kickoffEpochMs, now)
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
private fun CountdownPill(kickoff: Long, now: Long) {
    val label = CountdownFormatter.format(kickoff, now) ?: return
    val p = LocalClubPalette.current
    Text(label, Modifier.background(p.accentSoft, CircleShape).padding(horizontal = 12.dp, vertical = 6.dp),
        color = p.accent, style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
        fontWeight = FontWeight.Bold)
}

@Composable
fun MatchMetadataRow(match: MatchEvent) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            MetadataItem(Icons.Outlined.AccessTime,
                UiFormatters.date(match.kickoffEpochMs).take(5) + " · " + UiFormatters.time(match.kickoffEpochMs),
                Modifier.weight(0.95f), maxLines = 1)
            MetadataItem(Icons.Outlined.LocationOn, match.venue?.takeIf { it.isNotBlank() } ?: "Local a definir",
                Modifier.weight(1.35f), maxLines = 2)
        }
        MetadataItem(Icons.Outlined.LiveTv, match.broadcastChannel?.takeIf { it.isNotBlank() } ?: "A definir",
            Modifier.fillMaxWidth(), maxLines = 1)
    }
}

@Composable
private fun MetadataItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    modifier: Modifier,
    maxLines: Int
) {
    val p = LocalClubPalette.current
    Row(modifier.padding(horizontal = 3.dp), verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(icon, contentDescription = null, modifier = Modifier.padding(top = 1.dp).size(16.dp), tint = p.textSecondary)
        Text(value, color = p.textSecondary, style = MaterialTheme.typography.labelSmall,
            maxLines = maxLines, overflow = TextOverflow.Ellipsis)
    }
}
