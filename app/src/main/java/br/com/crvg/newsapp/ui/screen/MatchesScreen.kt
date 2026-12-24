package br.com.crvg.newsapp.ui.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.crvg.newsapp.data.local.DefaultStandings
import br.com.crvg.newsapp.data.local.RemoteStandings
import br.com.crvg.newsapp.data.local.CompetitionTable
import br.com.crvg.newsapp.domain.util.BroadcastExtractor
import br.com.crvg.newsapp.domain.util.DecisiveDay
import br.com.crvg.newsapp.ui.components.MatchCard
import br.com.crvg.newsapp.ui.components.screenContentPadding
import br.com.crvg.newsapp.ui.theme.LocalClubPalette
import br.com.crvg.newsapp.ui.vm.MainUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun MatchesScreen(state: MainUiState) {
    val p = LocalClubPalette.current
    var selectedTab by remember { mutableStateOf("Próximos") }
    var selectedCompetition by remember { mutableStateOf(DefaultStandings.competitions.first()) }
    var remoteTables by remember { mutableStateOf<Map<String, CompetitionTable>?>(null) }
    LaunchedEffect(Unit) { remoteTables = withContext(Dispatchers.IO) { RemoteStandings.load() } }
    LazyColumn(contentPadding = screenContentPadding(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("Jogos", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Próximos", "Tabela").forEach { tab ->
                    FilterChip(selectedTab == tab, { selectedTab = tab }, label = { Text(tab) })
                }
            }
        }
        if (selectedTab == "Próximos") {
            item { Text("Próximos", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) }
            if (state.upcoming.isEmpty()) item { Text("Nenhum jogo agendado.", color = p.textSecondary) }
            items(state.upcoming, key = { "next-" + it.id }) { match ->
                MatchCard(BroadcastExtractor.forMatch(match, state.articles))
            }
            item { Text("Resultados recentes", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) }
            if (state.results.isEmpty()) item { Text("Nenhum resultado recente.", color = p.textSecondary) }
            items(state.results, key = { "result-" + it.id }) { MatchCard(BroadcastExtractor.forMatch(it, state.articles), finished = true) }
        } else {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DefaultStandings.competitions.forEach { competition ->
                        FilterChip(selectedCompetition == competition, { selectedCompetition = competition }, label = { Text(competition) })
                    }
                }
            }
            val table = (remoteTables ?: DefaultStandings.tables)[selectedCompetition]
            if (table == null || table.rows.isEmpty()) item { Text("Tabela ainda não disponível para esta competição.", color = p.textSecondary) }
            else {
                item { Text("${table.competition} · ${table.season}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) }
                item { StandingsHeader() }
                items(table.rows) { row ->
                    Surface(color = if (row.club == "Vasco") p.accentSoft else p.surface, shape = CircleShape) {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Text("${row.position}. ${row.club}", Modifier.weight(1f), fontWeight = if (row.club == "Vasco") FontWeight.Bold else FontWeight.Normal, maxLines = 1)
                            listOf(row.points, row.played, row.wins, row.draws, row.losses).forEachIndexed { index, value ->
                                Text(value.toString(), Modifier.width(if (index == 0) 34.dp else 24.dp), textAlign = androidx.compose.ui.text.style.TextAlign.End,
                                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StandingsHeader() {
    val palette = LocalClubPalette.current
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        Text("#  Clube", Modifier.weight(1f), color = palette.textSecondary)
        listOf("PTS", "J", "V", "E", "D").forEachIndexed { index, label ->
            Text(label, Modifier.width(if (index == 0) 34.dp else 24.dp), textAlign = androidx.compose.ui.text.style.TextAlign.End,
                color = palette.textSecondary, style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"))
        }
    }
}
