package br.com.crvg.newsapp.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.crvg.newsapp.domain.model.MatchEvent
import br.com.crvg.newsapp.domain.util.CountdownFormatter
import br.com.crvg.newsapp.domain.util.DecisiveDay
import br.com.crvg.newsapp.domain.util.MatchScoreFormatter
import br.com.crvg.newsapp.ui.theme.LocalClubPalette

@Composable
fun MatchCard(match: MatchEvent, modifier: Modifier = Modifier, finished: Boolean = false, now: Long = System.currentTimeMillis()) {
    val p = LocalClubPalette.current
    val score = MatchScoreFormatter.parse(match)
    val status = if (finished) "Encerrado" else if (match.hasTime) CountdownFormatter.short(match.kickoffEpochMs, now) else null
    val live = status == "AO VIVO"
    Surface(modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = p.surface, border = BorderStroke(1.dp, p.border)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(listOfNotNull(match.competition.replace("•", "·"), DecisiveDay.label(match)).joinToString(" · "), Modifier.weight(1f).testTag("match-phase"),
                    color = p.textSecondary, style = MaterialTheme.typography.bodySmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
                if (status != null) Text(status, color = if (live) p.accent else p.textSecondary,
                    style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Team(match.homeTeam, match.isHome, Modifier.weight(1f))
                Column(Modifier.widthIn(min = 96.dp).padding(horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        when { score != null -> "${score.home} – ${score.away}"; finished -> "–"; else -> match.dateLabel ?: UiFormatters.time(match.kickoffEpochMs) },
                        color = p.textPrimary, style = (if (match.hasTime || finished) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleMedium).copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold, modifier = Modifier.testTag("match-time"), maxLines = 1, softWrap = false
                    )
                    Text(if (match.hasTime) UiFormatters.matchDay(match.kickoffEpochMs) else if (finished) match.dateLabel.orEmpty() else "sem horário",
                        Modifier.testTag("match-day"), color = p.textSecondary, style = MaterialTheme.typography.bodySmall,
                        maxLines = 1, softWrap = false)
                }
                Team(match.awayTeam, !match.isHome, Modifier.weight(1f))
            }
            HorizontalDivider(color = p.border, thickness = 0.5.dp)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                InfoLine(Icons.Outlined.LocationOn, match.venue?.takeIf { it.isNotBlank() }?.replace("•", "·") ?: "Local a definir")
                match.broadcastChannel?.takeIf { it.isNotBlank() }?.let { InfoLine(Icons.Outlined.LiveTv, it) }
            }
        }
    }
}

@Composable
private fun Team(name: String, isVasco: Boolean, modifier: Modifier) {
    val p = LocalClubPalette.current
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ClubCrest(name, isVasco, size = 48.dp, flipped = DecisiveDay.isUpsideDown(name))
        Text(name, Modifier.testTag("team-name"), color = p.textPrimary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun InfoLine(icon: ImageVector, text: String) {
    val p = LocalClubPalette.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(icon, null, Modifier.size(16.dp), tint = p.textSecondary)
        Text(text, color = p.textSecondary, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
