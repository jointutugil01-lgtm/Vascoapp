package br.com.crvg.newsapp.ui.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.crvg.newsapp.domain.util.BroadcastExtractor
import br.com.crvg.newsapp.ui.components.MatchCard
import br.com.crvg.newsapp.ui.components.PortugalBrazilDivider
import br.com.crvg.newsapp.ui.components.screenContentPadding
import br.com.crvg.newsapp.ui.theme.LocalClubPalette
import br.com.crvg.newsapp.ui.vm.MainUiState

@Composable
fun MatchesScreen(state: MainUiState) {
    val p = LocalClubPalette.current
    LazyColumn(contentPadding = screenContentPadding(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Jogos", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                PortugalBrazilDivider()
            }
        }
        item { Text("Próximos", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) }
        if (state.upcoming.isEmpty()) item { Text("Nenhum jogo agendado.", color = p.textSecondary) }
        items(state.upcoming, key = { it.id }) { MatchCard(BroadcastExtractor.forMatch(it, state.articles)) }
        item { Text("Resultados recentes", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) }
        if (state.results.isEmpty()) item { Text("Nenhum resultado recente.", color = p.textSecondary) }
        items(state.results, key = { it.id }) { MatchCard(BroadcastExtractor.forMatch(it, state.articles), finished = true) }
    }
}
