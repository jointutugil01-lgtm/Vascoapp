package br.com.crvg.newsapp.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.crvg.newsapp.data.local.CompetitionTable
import br.com.crvg.newsapp.data.local.DefaultStandings
import br.com.crvg.newsapp.data.local.RemoteStandings
import br.com.crvg.newsapp.data.local.StandingRow
import br.com.crvg.newsapp.domain.util.BroadcastExtractor
import br.com.crvg.newsapp.ui.components.ClubCrest
import br.com.crvg.newsapp.ui.components.MatchCard
import br.com.crvg.newsapp.ui.components.screenContentPadding
import br.com.crvg.newsapp.ui.theme.LocalClubPalette
import br.com.crvg.newsapp.ui.vm.MainUiState
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MatchesScreen(state: MainUiState) {
    val palette = LocalClubPalette.current
    val scope = rememberCoroutineScope()
    var selectedTab by rememberSaveable { mutableStateOf("Próximos") }
    var selectedCompetition by rememberSaveable { mutableStateOf(DefaultStandings.competitions.first()) }
    var remoteTables by remember { mutableStateOf<Map<String, CompetitionTable>?>(null) }
    var standingsLoaded by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        try { remoteTables = RemoteStandings.load() }
        catch (cancel: CancellationException) { throw cancel }
        finally { standingsLoaded = true }
    }

    LazyColumn(contentPadding = screenContentPadding(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("Jogos", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text("Calendário e classificação do Vasco", color = palette.textSecondary, style = MaterialTheme.typography.bodySmall)
            }
        }
        item {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                listOf("Próximos", "Tabela").forEachIndexed { index, tab ->
                    SegmentedButton(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = 2),
                        label = { Text(tab) }
                    )
                }
            }
        }
        if (selectedTab == "Próximos") {
            item { SectionHeading("Próximos jogos", if (state.upcoming.isEmpty()) "Nenhum jogo marcado" else "${state.upcoming.size} na agenda") }
            if (state.upcoming.isEmpty()) item { EmptyMatchState("A agenda não tem próximos jogos.") }
            items(state.upcoming, key = { "next-${it.id}" }) { match ->
                MatchCard(BroadcastExtractor.forMatch(match, state.articles), now = state.now)
            }
            item { SectionHeading("Resultados recentes", null) }
            if (state.results.isEmpty()) item { EmptyMatchState("Os resultados recentes aparecerão aqui.") }
            items(state.results, key = { "result-${it.id}" }) {
                MatchCard(BroadcastExtractor.forMatch(it, state.articles), finished = true, now = state.now)
            }
        } else {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DefaultStandings.competitions.forEach { competition ->
                        FilterChip(selected = selectedCompetition == competition, onClick = { selectedCompetition = competition }, label = { Text(competition) })
                    }
                }
            }
            val table = (remoteTables ?: DefaultStandings.tables)[selectedCompetition]
            if (!standingsLoaded && table == null) {
                item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
            } else if (table == null || table.rows.isEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("${selectedCompetition} · modelo de tabela", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("A estrutura está pronta. Quando houver dados da temporada, os times e a classificação aparecem aqui.", color = palette.textSecondary, style = MaterialTheme.typography.bodyMedium)
                        StandingsHeader()
                        EmptyMatchState("Ainda sem times para exibir")
                        OutlinedButton(onClick = {
                            scope.launch {
                                standingsLoaded = false
                                try { remoteTables = RemoteStandings.load() }
                                catch (cancel: CancellationException) { throw cancel }
                                finally { standingsLoaded = true }
                            }
                        }, enabled = standingsLoaded) { Text(if (standingsLoaded) "Atualizar tabela" else "Atualizando…") }
                    }
                }
            } else {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Histórica · ${table.competition} ${table.season}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(
                            if (remoteTables == null) "Snapshot offline. Pode não refletir a classificação atual." else "Tabela publicada no arquivo do projeto; temporada ${table.season}.",
                            color = palette.textSecondary, style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                item { StandingsTable(table.rows) }
            }
        }
    }
}

@Composable
private fun SectionHeading(title: String, detail: String?) {
    val p = LocalClubPalette.current
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = p.textPrimary)
        if (detail != null) Text(detail, color = p.textSecondary, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun EmptyMatchState(message: String) {
    val p = LocalClubPalette.current
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = p.surface, border = androidx.compose.foundation.BorderStroke(1.dp, p.border)) {
        Text(message, Modifier.padding(18.dp), color = p.textSecondary, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun StandingsTable(rows: List<StandingRow>) {
    val p = LocalClubPalette.current
    val scroll = rememberScrollState()
    Column(Modifier.fillMaxWidth().horizontalScroll(scroll)) {
        Surface(
            Modifier.widthIn(min = 354.dp).fillMaxWidth(),
            shape = RoundedCornerShape(18.dp), color = p.surface,
            border = androidx.compose.foundation.BorderStroke(1.dp, p.border)
        ) {
            Column {
                StandingsHeader()
                rows.forEachIndexed { index, row ->
                    StandingsRow(row)
                    if (index != rows.lastIndex) HorizontalDivider(Modifier.padding(start = 12.dp), color = p.border.copy(alpha = 0.75f), thickness = 0.5.dp)
                }
            }
        }
    }
}

@Composable
private fun StandingsHeader() {
    val p = LocalClubPalette.current
    Row(Modifier.fillMaxWidth().background(p.surfaceElevated).padding(horizontal = 12.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("#", Modifier.width(26.dp), color = p.textSecondary, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Text("CLUBE", Modifier.weight(1f).padding(start = 8.dp), color = p.textSecondary, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        listOf("PTS", "J", "V", "E", "D").forEachIndexed { index, label ->
            Text(label, Modifier.width(if (index == 0) 36.dp else 27.dp), textAlign = TextAlign.End,
                color = p.textSecondary, style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"), fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun StandingsRow(row: StandingRow) {
    val p = LocalClubPalette.current
    val vasco = row.club.equals("Vasco", ignoreCase = true)
    Row(
        Modifier.fillMaxWidth().background(if (vasco) p.accentSoft else p.surface).padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(row.position.toString(), Modifier.width(26.dp), textAlign = TextAlign.Center, color = p.textSecondary,
            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"), fontWeight = if (vasco) FontWeight.Bold else FontWeight.Normal)
        Row(Modifier.weight(1f).padding(start = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ClubCrest(row.club, vasco, Modifier.size(24.dp), crestUrl = row.crestUrl)
            Text(row.club, color = p.textPrimary, style = MaterialTheme.typography.bodyMedium, fontWeight = if (vasco) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        listOf(row.points, row.played, row.wins, row.draws, row.losses).forEachIndexed { index, value ->
            Text(value.toString(), Modifier.width(if (index == 0) 36.dp else 27.dp), textAlign = TextAlign.End, color = if (index == 0) p.textPrimary else p.textSecondary,
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"), fontWeight = if (index == 0 || vasco) FontWeight.Bold else FontWeight.Normal)
        }
    }
}
