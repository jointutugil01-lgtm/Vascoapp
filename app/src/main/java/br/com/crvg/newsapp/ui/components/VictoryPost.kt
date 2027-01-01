package br.com.crvg.newsapp.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.crvg.newsapp.domain.model.MatchEvent
import br.com.crvg.newsapp.domain.util.DecisiveDay
import br.com.crvg.newsapp.domain.util.MatchScore
import br.com.crvg.newsapp.domain.util.MatchScoreFormatter
import br.com.crvg.newsapp.ui.theme.ClubColorPalettes
import br.com.crvg.newsapp.ui.theme.LocalClubPalette

/** "Vasco vence o Bangu por 2 a 0" ou, no empate decidido nos pênaltis, "Vasco passa pelo Bangu nos pênaltis". */
internal fun victoryTitle(match: MatchEvent, score: MatchScore): String {
    val (ours, theirs) = if (match.isHome) score.home to score.away else score.away to score.home
    return when {
        ours == theirs -> "É vitória do Gigante! Vasco vence nos pênaltis"
        DecisiveDay.isDerby(match) -> "O clássico é nosso! Vasco $ours a $theirs"
        ours - theirs >= 3 -> "Goleada do Gigante! Vasco $ours a $theirs"
        else -> "É vitória do Gigante! Vasco $ours a $theirs"
    }
}

/** A vitória na mesma disposição de uma notícia: autor, título e o placar no lugar da foto. Sempre abre o feed. */
@Composable
fun VictoryPost(match: MatchEvent, onOpenGames: () -> Unit, modifier: Modifier = Modifier) {
    val p = LocalClubPalette.current
    val score = MatchScoreFormatter.parse(match) ?: return
    Column(modifier.fillMaxWidth().testTag("victory-post")) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(40.dp).clip(CircleShape).background(Color.Black), contentAlignment = Alignment.Center) { CrossMark(Modifier.size(28.dp)) }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text("Colina News", color = p.textPrimary, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("Fim de jogo · ${UiFormatters.postDateTime(match.estimatedEndEpochMs)}", color = p.textSecondary, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                }
            }
            Text(victoryTitle(match, score), Modifier.padding(top = 12.dp), color = p.textPrimary, fontSize = 17.sp, lineHeight = 23.sp, fontWeight = FontWeight.Bold)
            Surface(onClick = onOpenGames, modifier = Modifier.fillMaxWidth().padding(top = 12.dp), shape = RoundedCornerShape(16.dp), color = Color(0xFF0B0B0B),
                border = BorderStroke(1.dp, if (p.isDark) p.border else Color(0xFF0B0B0B))) {
                // A camisa preta com a faixa, em qualquer tema.
                Column(Modifier.fillMaxWidth().heightIn(min = 184.dp).drawBehind {
                    drawLine(Color.White.copy(alpha = 0.10f), Offset(-size.width * 0.05f, -size.height * 0.2f), Offset(size.width * 1.05f, size.height * 1.2f), size.height * 0.36f)
                    drawRect(ClubColorPalettes.ptbrRed, Offset(0f, size.height - 4.dp.toPx()))
                }.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ScoreTeam(match.homeTeam, match.isHome, Modifier.weight(1f))
                        Text("${score.home} – ${score.away}", Modifier.padding(horizontal = 8.dp).testTag("victory-score"), color = Color.White,
                            style = MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum"), fontWeight = FontWeight.Black, maxLines = 1, softWrap = false)
                        ScoreTeam(match.awayTeam, !match.isHome, Modifier.weight(1f))
                    }
                    Text(listOfNotNull(match.competition.replace("•", "·"), match.venue?.takeIf { it.isNotBlank() }).joinToString(" · "), color = Color(0xFFC9C9CE),
                        style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        HorizontalDivider(color = p.border.copy(alpha = 0.75f), thickness = 0.5.dp)
    }
}

@Composable
private fun ScoreTeam(name: String, isVasco: Boolean, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ClubCrest(name, isVasco, size = 56.dp, flipped = DecisiveDay.isUpsideDown(name))
        Text(name, Modifier.testTag("victory-team"), color = Color.White, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}
