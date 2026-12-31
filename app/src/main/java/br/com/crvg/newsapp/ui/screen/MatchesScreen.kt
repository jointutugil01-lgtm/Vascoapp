package br.com.crvg.newsapp.ui.screen

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.com.crvg.newsapp.data.local.CompetitionTable
import br.com.crvg.newsapp.data.local.DefaultStandings
import br.com.crvg.newsapp.data.local.RemoteStandings
import br.com.crvg.newsapp.domain.model.MatchEvent
import br.com.crvg.newsapp.domain.util.BroadcastExtractor
import br.com.crvg.newsapp.ui.components.MatchCard
import br.com.crvg.newsapp.ui.components.StandingsTable
import br.com.crvg.newsapp.ui.components.floatingBarBottomPadding
import br.com.crvg.newsapp.ui.theme.LocalClubPalette
import br.com.crvg.newsapp.ui.vm.MainUiState

private val matchTabs = listOf("Próximos", "Resultados", "Tabela")

@Composable
fun MatchesScreen(state: MainUiState) {
    val palette = LocalClubPalette.current
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var selectedCompetition by rememberSaveable { mutableStateOf(DefaultStandings.competitions.first()) }
    var remoteTables by remember { mutableStateOf<Map<String, CompetitionTable>?>(null) }
    var loading by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        try { remoteTables = RemoteStandings.load() } finally { loading = false }
    }

    Column(Modifier.fillMaxSize()) {
        Text("Jogos", Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp), color = palette.textPrimary,
            style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
        TabRow(selectedTab, containerColor = palette.bg, contentColor = palette.textPrimary,
            divider = { HorizontalDivider(color = palette.border, thickness = 0.5.dp) }) {
            matchTabs.forEachIndexed { index, title ->
                Tab(selected = selectedTab == index, onClick = { selectedTab = index }, unselectedContentColor = palette.textSecondary,
                    text = { Text(title, fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Medium, maxLines = 1) })
            }
        }
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(top = 16.dp, bottom = floatingBarBottomPadding()),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            when (selectedTab) {
                0 -> {
                    if (state.upcoming.isEmpty()) item { EmptyState("Nenhum jogo marcado", "Os próximos jogos do Vasco aparecem aqui.") }
                    items(state.upcoming, key = { it.id }) { match -> GameCard(match, state, finished = false) }
                }
                1 -> {
                    if (state.results.isEmpty()) item { EmptyState("Nenhum resultado ainda", "Os placares aparecem aqui depois dos jogos.") }
                    items(state.results, key = { it.id }) { match -> GameCard(match, state, finished = true) }
                }
                else -> {
                    item {
                        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DefaultStandings.competitions.forEach { competition ->
                                FilterChip(selected = selectedCompetition == competition, onClick = { selectedCompetition = competition },
                                    label = { Text(competition) }, shape = CircleShape,
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = palette.textPrimary, selectedLabelColor = palette.bg))
                            }
                        }
                    }
                    val table = (remoteTables ?: DefaultStandings.tables)[selectedCompetition]
                    if (table != null && table.rows.isNotEmpty()) {
                        item {
                            Text("${table.competition} ${table.season.substringBefore(" (")}", Modifier.padding(horizontal = 16.dp),
                                color = palette.textPrimary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        item { StandingsTable(table.rows) }
                    } else if (loading) item { LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) }
                    else item { EmptyState("Tabela ainda não disponível", "A classificação da $selectedCompetition aparece aqui quando for publicada.".replace("da Brasileirão", "do Brasileirão").replace("da Carioca", "do Carioca")) }
                }
            }
        }
    }
}

@Composable
private fun GameCard(match: MatchEvent, state: MainUiState, finished: Boolean) =
    MatchCard(BroadcastExtractor.forMatch(match, state.articles), Modifier.padding(horizontal = 16.dp), finished, state.now)

@Composable
private fun EmptyState(title: String, message: String) {
    val p = LocalClubPalette.current
    Column(Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 48.dp), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, color = p.textPrimary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Text(message, color = p.textSecondary, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
    }
}
