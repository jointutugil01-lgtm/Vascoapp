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
import br.com.crvg.newsapp.data.local.GameFile
import br.com.crvg.newsapp.data.local.KnockoutPath
import br.com.crvg.newsapp.domain.model.MatchEvent
import br.com.crvg.newsapp.ui.components.KnockoutPathView
import br.com.crvg.newsapp.ui.components.MatchCard
import br.com.crvg.newsapp.ui.components.StandingsTable
import br.com.crvg.newsapp.ui.components.floatingBarBottomPadding
import br.com.crvg.newsapp.ui.theme.LocalClubPalette
import br.com.crvg.newsapp.ui.vm.MainUiState

private val matchTabs = listOf("Próximos", "Resultados", "Tabela")

@Composable
fun MatchesScreen(state: MainUiState, tables: List<CompetitionTable>, paths: List<KnockoutPath> = emptyList()) {
    val palette = LocalClubPalette.current
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var selectedCompetition by rememberSaveable { mutableStateOf(GameFile.COMPETITIONS.first()) }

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
                            GameFile.COMPETITIONS.forEach { competition ->
                                FilterChip(selected = selectedCompetition == competition, onClick = { selectedCompetition = competition },
                                    label = { Text(competition) }, shape = CircleShape,
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = palette.textPrimary, selectedLabelColor = palette.bg))
                            }
                        }
                    }
                    val table = tables.firstOrNull { it.competition == selectedCompetition }
                    val path = paths.firstOrNull { it.competition == selectedCompetition }
                    val groups = table?.groups.orEmpty().filter { it.rows.isNotEmpty() }
                    if (path != null || groups.isNotEmpty()) {
                        item {
                            Text("$selectedCompetition ${table?.season ?: path?.season}", Modifier.padding(horizontal = 16.dp),
                                color = palette.textPrimary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        groups.forEach { group ->
                            group.name?.let { name ->
                                item { Text(name, Modifier.padding(start = 16.dp, top = 8.dp), color = palette.textPrimary,
                                    style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold) }
                            }
                            item { StandingsTable(group.rows) }
                        }
                        if (path != null) item { KnockoutPathView(path) }
                    }
                    else item { EmptyState("Tabela ainda não disponível", "A classificação da $selectedCompetition aparece aqui quando for publicada.".replace("da Brasileirão", "do Brasileirão").replace("da Carioca", "do Carioca")) }
                }
            }
        }
    }
}

@Composable
private fun GameCard(match: MatchEvent, state: MainUiState, finished: Boolean) =
    // Com a bola rolando o jogo já saiu de "Próximos", mas ainda não está encerrado.
    MatchCard(match, Modifier.padding(horizontal = 16.dp),
        finished && (match.scoreSummary != null || match.estimatedEndEpochMs < state.now), state.now)

@Composable
private fun EmptyState(title: String, message: String) {
    val p = LocalClubPalette.current
    Column(Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 48.dp), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, color = p.textPrimary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Text(message, color = p.textSecondary, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
    }
}
