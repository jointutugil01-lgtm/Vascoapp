package br.com.crvg.newsapp.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.crvg.newsapp.domain.model.MatchEvent
import br.com.crvg.newsapp.ui.theme.LocalClubPalette

@Composable
fun MatchCard(match: MatchEvent, modifier: Modifier = Modifier, finished: Boolean = false) {
    val p = LocalClubPalette.current
    ClubSurface(modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(match.competition, color = p.accent, style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    ClubCrest(match.homeTeam, match.isHome)
                    Text(match.homeTeam.uppercase(), textAlign = TextAlign.Center, color = p.textPrimary,
                        style = MaterialTheme.typography.labelLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                Text("×", Modifier.padding(horizontal = 8.dp), color = p.textSecondary)
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    ClubCrest(match.awayTeam, !match.isHome)
                    Text(match.awayTeam.uppercase(), textAlign = TextAlign.Center, color = p.textPrimary,
                        style = MaterialTheme.typography.labelLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            Text(UiFormatters.dateTime(match.kickoffEpochMs) + " BRT", color = p.textSecondary,
                style = MaterialTheme.typography.bodySmall)
            if (finished) match.scoreSummary?.let { Text(it, color = p.textPrimary) }
            match.venue?.let { Text(it, color = p.textSecondary, style = MaterialTheme.typography.bodySmall) }
            match.broadcastChannel?.let { Text(it, color = p.textSecondary, style = MaterialTheme.typography.bodySmall) }
        }
    }
}

