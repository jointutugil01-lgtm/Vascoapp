package br.com.crvg.newsapp.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.crvg.newsapp.data.local.KnockoutPath
import br.com.crvg.newsapp.data.local.KnockoutPhase
import br.com.crvg.newsapp.domain.model.MatchEvent
import br.com.crvg.newsapp.domain.util.DecisiveDay
import br.com.crvg.newsapp.domain.util.MatchScoreFormatter
import br.com.crvg.newsapp.ui.theme.LocalClubPalette

/** As fases que o Vasco tem pela frente, da estreia à final. */
@Composable
fun KnockoutPathView(path: KnockoutPath, modifier: Modifier = Modifier) {
    val p = LocalClubPalette.current
    Column(modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Text("Caminho do Vasco", color = p.textPrimary, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        path.notice?.let { Text(it, Modifier.padding(top = 4.dp), color = p.textSecondary, style = MaterialTheme.typography.bodyMedium) }
        Spacer(Modifier.height(8.dp))
        path.phases.forEachIndexed { index, phase ->
            val started = phase.matches.any { it.scoreSummary != null }
            Row(Modifier.fillMaxWidth().drawBehind {
                val x = 6.dp.toPx(); val dot = 21.dp.toPx()
                drawLine(p.border, Offset(x, if (index == 0) dot else 0f), Offset(x, if (index == path.phases.lastIndex) dot else size.height), 2.dp.toPx())
                drawCircle(p.bg, 7.dp.toPx(), Offset(x, dot))
                if (started) drawCircle(p.accent, 6.dp.toPx(), Offset(x, dot)) else drawCircle(p.textSecondary, 5.dp.toPx(), Offset(x, dot), style = Stroke(2.dp.toPx()))
            }.padding(start = 28.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PhaseText(phase, Modifier.weight(1f))
                phase.opponent?.let { ClubCrest(it, isVasco = false, size = 36.dp, flipped = DecisiveDay.isUpsideDown(it)) }
            }
        }
    }
}

@Composable
private fun PhaseText(phase: KnockoutPhase, modifier: Modifier) {
    val p = LocalClubPalette.current
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(phase.name, Modifier.testTag("phase-name"), color = p.textPrimary, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
        @Composable fun line(text: String) = Text(text, color = p.textSecondary, style = MaterialTheme.typography.bodySmall)
        if (phase.matches.isEmpty()) {
            line(listOfNotNull(phase.dates, phase.opponent ?: "adversário a definir".takeIf { phase.detail == null }).joinToString(" · "))
            phase.detail?.let { line(it) }
        } else {
            phase.matches.forEach { match ->
                line((match.scoreSummary ?: match.pairing) + " · " + (match.dateLabel ?: UiFormatters.postDateTime(match.kickoffEpochMs)))
            }
            aggregate(phase.matches)?.let { (vasco, other) -> line("Placar somado: Vasco $vasco × $other ${phase.opponent}") }
            phase.detail?.let { line(it) }
        }
    }
}

/** Soma de ida e volta, só quando os dois jogos já terminaram. */
internal fun aggregate(matches: List<MatchEvent>): Pair<Int, Int>? {
    val scores = matches.map { match -> MatchScoreFormatter.parse(match)?.let { if (match.isHome) it.home to it.away else it.away to it.home } ?: return null }
    return if (scores.size < 2) null else scores.sumOf { it.first } to scores.sumOf { it.second }
}
