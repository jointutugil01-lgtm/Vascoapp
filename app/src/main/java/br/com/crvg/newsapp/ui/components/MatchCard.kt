package br.com.crvg.newsapp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.crvg.newsapp.domain.model.MatchEvent
import br.com.crvg.newsapp.domain.util.DecisiveDay
import br.com.crvg.newsapp.domain.util.MatchScoreFormatter
import br.com.crvg.newsapp.ui.theme.LocalClubPalette

@Composable
fun MatchCard(match: MatchEvent, modifier: Modifier = Modifier, finished: Boolean = false, now: Long = System.currentTimeMillis()) {
    val p = LocalClubPalette.current
    val score = MatchScoreFormatter.parse(match)
    val live = !finished && score != null && now in match.kickoffEpochMs..match.estimatedEndEpochMs
    val status = when {
        live -> "AO VIVO"
        finished -> "ENCERRADO"
        match.updatedAt == 0L -> "AGENDA LOCAL"
        else -> "PRÓXIMO JOGO"
    }
    val statusColor = if (live) p.accent else p.textSecondary
    Surface(
        modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), color = p.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, p.border.copy(alpha = 0.8f))
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(match.competition + (DecisiveDay.label(match)?.let { " · $it" } ?: ""), Modifier.weight(1f),
                    color = p.textSecondary, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Medium,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (live) Box(Modifier.padding(end = 5.dp).size(6.dp).clip(CircleShape).background(statusColor))
                Text(status, color = statusColor, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TeamCompact(match.homeTeam, match.isHome, Modifier.weight(1f))
                Column(Modifier.widthIn(min = 72.dp, max = 104.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (score != null) {
                        Text("${score.home}  :  ${score.away}", color = p.textPrimary,
                            style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"), fontWeight = FontWeight.Bold, maxLines = 1)
                    } else {
                        Text(if (finished) "—" else "VS", color = p.textSecondary, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Text(if (finished) "Sem placar" else UiFormatters.postDateTime(match.kickoffEpochMs),
                            color = p.textPrimary, style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"), fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                }
                TeamCompact(match.awayTeam, !match.isHome, Modifier.weight(1f), alignEnd = true)
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Outlined.LocationOn, null, Modifier.size(14.dp), tint = p.textSecondary)
                    Text(match.venue?.takeIf { it.isNotBlank() } ?: "Local a definir", color = p.textSecondary,
                        style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (!match.broadcastChannel.isNullOrBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Outlined.LiveTv, null, Modifier.size(14.dp), tint = p.textSecondary)
                        Text(match.broadcastChannel, color = p.textSecondary, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun TeamCompact(name: String, isVasco: Boolean, modifier: Modifier, alignEnd: Boolean = false) {
    val p = LocalClubPalette.current
    Row(modifier, verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (alignEnd) Arrangement.End else Arrangement.Start) {
        if (alignEnd) {
            Text(name, Modifier.weight(1f, fill = false), color = p.textPrimary, style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isVasco) FontWeight.Bold else FontWeight.Medium, textAlign = TextAlign.End, maxLines = 1, overflow = TextOverflow.Ellipsis)
            ClubCrest(name, isVasco, modifier = Modifier.padding(start = 7.dp).size(30.dp))
        } else {
            ClubCrest(name, isVasco, modifier = Modifier.padding(end = 7.dp).size(30.dp))
            Text(name, Modifier.weight(1f, fill = false), color = p.textPrimary, style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isVasco) FontWeight.Bold else FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
