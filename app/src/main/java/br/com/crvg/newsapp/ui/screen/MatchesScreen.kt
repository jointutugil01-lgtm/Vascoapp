package br.com.crvg.newsapp.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.Switch
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.Alignment
import br.com.crvg.newsapp.domain.util.MatchVenueClassifier
import br.com.crvg.newsapp.ui.components.PortugalBrazilDivider
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.crvg.newsapp.ui.components.MatchCard
import br.com.crvg.newsapp.ui.components.UiFormatters
import br.com.crvg.newsapp.ui.theme.LocalClubPalette
import br.com.crvg.newsapp.ui.vm.MainUiState
import br.com.crvg.newsapp.ui.vm.MainViewModel

@Composable
fun MatchesScreen(state: MainUiState, viewModel: MainViewModel) {
    var adding by rememberSaveable { mutableStateOf(false) }
    val palette = LocalClubPalette.current
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Jogos", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                PortugalBrazilDivider()
            }
        }
        item {
            Button(onClick = { adding = true }) {
                Icon(Icons.Default.Add, contentDescription = null)
                Text("Adicionar jogo")
            }
        }
        item { Text("Próximos", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold) }
        if (state.upcoming.isEmpty()) item {
            Text("Nenhum jogo agendado.", color = palette.textSecondary)
        }
        items(state.upcoming, key = { it.id }) { MatchCard(it) }
        item { Text("Resultados recentes", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold) }
        if (state.results.isEmpty()) item { Text("Nenhum resultado registrado.", color = palette.textSecondary) }
        items(state.results, key = { it.id }) { MatchCard(it, finished = true) }
    }
    if (adding) AddMatchDialog(
        onDismiss = { adding = false },
        onSave = { opponent, competition, kickoff, channel, venue, isHome ->
            viewModel.addMatch(opponent, competition, kickoff, channel, venue, isHome) { adding = false }
        }
    )
}

@Composable
private fun AddMatchDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, Long, String?, String?, Boolean) -> Unit
) {
    var opponent by rememberSaveable { mutableStateOf("") }
    var competition by rememberSaveable { mutableStateOf("") }
    var date by rememberSaveable { mutableStateOf("") }
    var time by rememberSaveable { mutableStateOf("") }
    var channel by rememberSaveable { mutableStateOf("") }
    var venue by rememberSaveable { mutableStateOf("") }
    var homeOverride by rememberSaveable { mutableStateOf<Boolean?>(null) }
    val isHome = homeOverride ?: MatchVenueClassifier.isHome(opponent, venue)
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Adicionar jogo") },
        text = {
            Column(
                Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(opponent, { opponent = it }, label = { Text("Adversário") }, singleLine = true)
                OutlinedTextField(competition, { competition = it }, label = { Text("Competição") }, singleLine = true)
                OutlinedTextField(date, { date = it }, label = { Text("Data (dd/MM/aaaa)") }, singleLine = true)
                OutlinedTextField(time, { time = it }, label = { Text("Hora BRT (HH:mm)") }, singleLine = true)
                OutlinedTextField(channel, { channel = it }, label = { Text("Transmissão (opcional)") }, singleLine = true)
                OutlinedTextField(venue, { venue = it }, label = { Text("Local (opcional)") }, singleLine = true)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Jogo em casa (Mandante)", Modifier.weight(1f))
                    Switch(checked = isHome, onCheckedChange = { homeOverride = it })
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val kickoff = UiFormatters.parseKickoff(date, time)
                when {
                    opponent.isBlank() || competition.isBlank() -> error = "Informe adversário e competição."
                    kickoff == null || kickoff <= System.currentTimeMillis() -> error = "Informe uma data e hora futuras válidas."
                    else -> onSave(opponent, competition, kickoff, channel, venue, isHome)
                }
            }) { Text("Salvar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}
