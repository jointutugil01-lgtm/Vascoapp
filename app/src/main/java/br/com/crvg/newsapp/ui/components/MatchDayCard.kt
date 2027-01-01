package br.com.crvg.newsapp.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.crvg.newsapp.domain.model.MatchEvent
import br.com.crvg.newsapp.domain.util.CountdownFormatter
import br.com.crvg.newsapp.domain.util.DecisiveDay
import br.com.crvg.newsapp.ui.theme.ClubColorPalettes
import br.com.crvg.newsapp.ui.theme.LocalClubPalette

/** Abre o feed no dia do jogo. No clássico, veste a camisa preta com a faixa branca em qualquer tema. */
@Composable
fun MatchDayCard(match: MatchEvent, now: Long, onOpenGames: () -> Unit, modifier: Modifier = Modifier) {
    val p = LocalClubPalette.current
    val derby = DecisiveDay.isDerby(match)
    val main = if (derby) Color.White else p.textPrimary
    val detail = if (derby) Color(0xFFC9C9CE) else p.textSecondary
    val status = CountdownFormatter.short(match.kickoffEpochMs, now)
    Surface(onClick = onOpenGames, modifier = modifier.fillMaxWidth().testTag("match-day-card"), shape = RoundedCornerShape(16.dp),
        color = if (derby) Color(0xFF0B0B0B) else p.surfaceElevated,
        border = BorderStroke(1.dp, if (derby) ClubColorPalettes.ptbrRed else p.border)) {
        Column(Modifier.drawBehind {
            if (derby) drawLine(Color.White.copy(alpha = 0.07f), Offset(-size.height * 0.2f, -size.height * 0.2f),
                Offset(size.width * 1.05f, size.height * 1.2f), size.height * 0.34f)
        }.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.weight(1f)) {
                    Surface(shape = RoundedCornerShape(6.dp), color = ClubColorPalettes.ptbrRed) {
                        Text(if (derby) "DIA DE CLÁSSICO" else "HOJE TEM VASCO", Modifier.padding(horizontal = 8.dp, vertical = 4.dp).testTag("day-title"),
                            color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, maxLines = 1, softWrap = false)
                    }
                }
                if (status != null) Text(status, Modifier.testTag("day-status"), color = main, style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                DayTeam(match.homeTeam, match.isHome, main, Modifier.weight(1f))
                Text(UiFormatters.time(match.kickoffEpochMs), Modifier.padding(horizontal = 8.dp).testTag("day-time"), color = main,
                    style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"), fontWeight = FontWeight.ExtraBold, maxLines = 1, softWrap = false)
                DayTeam(match.awayTeam, !match.isHome, main, Modifier.weight(1f))
            }
            val place = listOfNotNull(match.competition.replace("•", "·"), match.venue?.takeIf { it.isNotBlank() }?.replace("•", "·"))
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                place.forEach { Text(it, color = detail, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis) }
                match.broadcastChannel?.takeIf { it.isNotBlank() }?.let {
                    Text("Onde assistir: $it", color = main, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun DayTeam(name: String, isVasco: Boolean, color: Color, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ClubCrest(name, isVasco, size = 56.dp, flipped = DecisiveDay.isUpsideDown(name))
        Text(name, Modifier.testTag("day-team"), color = color, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}
