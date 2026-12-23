package br.com.crvg.newsapp.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.crvg.newsapp.domain.model.MatchEvent
import br.com.crvg.newsapp.ui.theme.LocalClubPalette

@Composable
fun MatchCard(match: MatchEvent, modifier: Modifier = Modifier, finished: Boolean = false) {
    val palette = LocalClubPalette.current
    ClubSurface(modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                if (finished) "Resultado" else "Próximo jogo",
                style = MaterialTheme.typography.labelLarge,
                color = palette.accent,
                fontWeight = FontWeight.SemiBold
            )
            Text("Vasco x " + match.opponent, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusDot(palette.accent)
                Text(UiFormatters.dateTime(match.kickoffEpochMs) + " BRT", color = palette.textSecondary)
            }
            Text(match.competition, style = MaterialTheme.typography.bodyMedium)
            Text(match.scoreSummary ?: match.broadcastChannel ?: "Transmissão não confirmada",
                style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
            match.venue?.takeIf { it.isNotBlank() }?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
            }
        }
    }
}
