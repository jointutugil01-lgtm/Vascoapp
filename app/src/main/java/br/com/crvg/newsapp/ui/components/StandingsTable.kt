package br.com.crvg.newsapp.ui.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import br.com.crvg.newsapp.data.local.StandingRow
import br.com.crvg.newsapp.ui.theme.LocalClubPalette

private data class Stat(val label: String, val width: Dp, val strong: Boolean = false, val value: (StandingRow) -> String)

private val stats: List<Stat> = buildList {
    add(Stat("PTS", 40.dp, strong = true) { it.points.toString() })
    add(Stat("J", 32.dp) { it.played.toString() })
    add(Stat("V", 32.dp) { it.wins.toString() })
    add(Stat("E", 32.dp) { it.draws.toString() })
    add(Stat("D", 32.dp) { it.losses.toString() })
    add(Stat("GP", 36.dp) { it.goalsFor.toString() })
    add(Stat("GC", 36.dp) { it.goalsAgainst.toString() })
    add(Stat("SG", 36.dp) { row -> row.goalDifference.let { if (it > 0) "+$it" else it.toString() } })
}

/** Posição, escudo e nome ficam fixos; se os números não couberem, só eles rolam para o lado. */
@Composable
fun StandingsTable(rows: List<StandingRow>, modifier: Modifier = Modifier) {
    val p = LocalClubPalette.current
    val scroll = rememberScrollState()
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val statsWidth = stats.fold(0.dp) { total, stat -> total + stat.width }
        val clubWidth = maxOf(maxWidth - statsWidth - 12.dp, 184.dp)
        Column {
            Row(Modifier.fillMaxWidth().height(32.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Clube", Modifier.width(clubWidth).padding(start = 16.dp), color = p.textSecondary, style = MaterialTheme.typography.labelMedium)
                Box(Modifier.weight(1f)) {
                    Row(Modifier.fillMaxWidth()) { Stats(scroll) { stats.forEach { Cell(it.label, it, p.textSecondary, header = true) } } }
                    if (scroll.canScrollForward) Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Deslize para ver mais colunas",
                        Modifier.align(Alignment.CenterEnd).background(p.bg).size(20.dp).testTag("more-columns"), tint = p.textPrimary)
                }
            }
            HorizontalDivider(color = p.border, thickness = 0.5.dp)
            rows.forEach { row ->
                val vasco = row.club.equals("Vasco", ignoreCase = true)
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).height(IntrinsicSize.Min).background(if (vasco) p.accentSoft else p.bg),
                    verticalAlignment = Alignment.CenterVertically) {
                    Row(Modifier.width(clubWidth), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.width(3.dp).height(48.dp).background(if (vasco) p.accent else p.bg))
                        Text(row.position.toString(), Modifier.width(33.dp), color = p.textSecondary, textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"), maxLines = 1)
                        ClubCrest(row.club, vasco, size = 24.dp)
                        Text(row.club.removeSuffix("-RJ"), Modifier.padding(start = 12.dp, end = 4.dp).testTag("club-name"), color = p.textPrimary,
                            style = MaterialTheme.typography.bodyMedium, fontWeight = if (vasco) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Stats(scroll) { stats.forEach { Cell(it.value(row), it, if (it.strong) p.textPrimary else p.textSecondary) } }
                }
                HorizontalDivider(color = p.border, thickness = 0.5.dp)
            }
        }
    }
}

@Composable
private fun RowScope.Stats(scroll: ScrollState, content: @Composable RowScope.() -> Unit) {
    Row(Modifier.weight(1f).horizontalScroll(scroll).padding(end = 12.dp), verticalAlignment = Alignment.CenterVertically, content = content)
}

@Composable
private fun Cell(text: String, stat: Stat, color: androidx.compose.ui.graphics.Color, header: Boolean = false) {
    Text(text, Modifier.width(stat.width), color = color, textAlign = TextAlign.Center, maxLines = 1, softWrap = false,
        style = (if (header) MaterialTheme.typography.labelMedium else MaterialTheme.typography.bodyMedium).copy(fontFeatureSettings = "tnum"),
        fontWeight = if (stat.strong) FontWeight.Bold else FontWeight.Normal)
}
