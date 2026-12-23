package br.com.crvg.newsapp.ui.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.crvg.newsapp.domain.model.NewsCategory
import br.com.crvg.newsapp.domain.model.NewsSource
import br.com.crvg.newsapp.domain.model.SourceTier
import br.com.crvg.newsapp.domain.model.ThemePreset
import br.com.crvg.newsapp.ui.components.ClubSurface
import br.com.crvg.newsapp.ui.components.StatusDot
import br.com.crvg.newsapp.ui.components.UiFormatters
import br.com.crvg.newsapp.ui.components.label
import br.com.crvg.newsapp.ui.theme.LocalClubPalette
import br.com.crvg.newsapp.ui.vm.MainUiState
import br.com.crvg.newsapp.ui.vm.MainViewModel
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

@Composable
fun SettingsSourcesScreen(state: MainUiState, viewModel: MainViewModel) {
    var timePicker by rememberSaveable { mutableStateOf<String?>(null) }
    var sourceEditor by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<NewsSource?>(null) }
    var deleting by remember { mutableStateOf<NewsSource?>(null) }
    var clearDialog by rememberSaveable { mutableStateOf(false) }
    var keyword by rememberSaveable { mutableStateOf("") }
    val palette = LocalClubPalette.current
    val settings = state.settings
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Text("Ajustes", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold) }
        item { SectionTitle("Aparência") }
        item {
            ClubSurface(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    ThemePreset.entries.forEach { preset ->
                        ChoiceRow(preset.label(), settings.themePreset == preset) { viewModel.setTheme(preset) }
                    }
                }
            }
        }
        item { SectionTitle("Notificações por categoria") }
        item {
            ClubSurface(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    NewsCategory.entries.forEach { category ->
                        SwitchRow(category.label(), category in settings.notifyCategories) {
                            viewModel.setNotification(category, it)
                        }
                    }
                }
            }
        }
        item { SectionTitle("Horário silencioso · BRT") }
        item {
            ClubSurface(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    SwitchRow("Ativar horário silencioso", settings.quietHoursEnabled, viewModel::setQuietEnabled)
                    TimeRow("Início", settings.quietStartMinute) { timePicker = "start" }
                    TimeRow("Fim", settings.quietEndMinute) { timePicker = "end" }
                }
            }
        }
        item { SectionTitle("Palavras bloqueadas") }
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(keyword, { keyword = it }, Modifier.weight(1f), label = { Text("Nova palavra") }, singleLine = true)
                IconButton(onClick = { viewModel.addKeyword(keyword); keyword = "" }, enabled = keyword.isNotBlank()) {
                    Icon(Icons.Default.Add, contentDescription = "Adicionar palavra")
                }
            }
        }
        items(settings.mutedKeywords, key = { it }) { term ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(term, Modifier.weight(1f))
                IconButton(onClick = { viewModel.removeKeyword(term) }) { Icon(Icons.Default.Close, contentDescription = "Remover palavra") }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Fontes RSS", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                IconButton(onClick = { editing = null; sourceEditor = true }) { Icon(Icons.Default.Add, contentDescription = "Adicionar fonte") }
            }
        }
        items(state.sources, key = { it.id }) { source ->
            ClubSurface(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        val color = when (source.lastFetchOk) {
                            true -> palette.confirmed
                            false -> palette.accent
                            null -> palette.textSecondary
                        }
                        StatusDot(color)
                        Text(source.name, Modifier.weight(1f).padding(start = 8.dp), fontWeight = FontWeight.SemiBold)
                        Switch(source.enabled, { viewModel.setSourceEnabled(source.id, it) })
                    }
                    Text(source.rssUrl, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                    Text(source.tier.name.replace("_", " "), style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                    Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                        IconButton(onClick = { editing = source; sourceEditor = true }) { Icon(Icons.Default.Edit, contentDescription = "Editar fonte") }
                        IconButton(onClick = { deleting = source }) { Icon(Icons.Default.Delete, contentDescription = "Excluir fonte") }
                    }
                }
            }
        }
        item { SectionTitle("Dados locais") }
        item { Button(onClick = viewModel::syncNow, modifier = Modifier.fillMaxWidth()) { Text("Sincronizar agora") } }
        item { TextButton(onClick = { clearDialog = true }, modifier = Modifier.fillMaxWidth()) { Text("Limpar cache") } }
    }
    if (timePicker != null) {
        val start = timePicker == "start"
        TimePickerDialog(
            title = if (start) "Início do horário silencioso" else "Fim do horário silencioso",
            minute = if (start) settings.quietStartMinute else settings.quietEndMinute,
            onDismiss = { timePicker = null },
            onConfirm = { minute ->
                if (start) viewModel.setQuietStart(minute) else viewModel.setQuietEnd(minute)
                timePicker = null
            }
        )
    }
    if (sourceEditor) {
        SourceEditorDialog(editing, onDismiss = { sourceEditor = false }, onSave = { name, url, tier ->
            viewModel.saveSource(editing, name, url, tier) { sourceEditor = false }
        })
    }
    deleting?.let { source ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Excluir fonte?") },
            text = { Text(source.name) },
            confirmButton = { TextButton(onClick = { viewModel.deleteSource(source); deleting = null }) { Text("Excluir") } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancelar") } }
        )
    }
    if (clearDialog) AlertDialog(
        onDismissRequest = { clearDialog = false },
        title = { Text("Limpar cache local?") },
        text = { Text("As notícias locais serão removidas. Uma nova sincronização pode baixá-las novamente.") },
        confirmButton = { TextButton(onClick = { viewModel.clearCache(); clearDialog = false }) { Text("Limpar") } },
        dismissButton = { TextButton(onClick = { clearDialog = false }) { Text("Cancelar") } }
    )
}

@Composable
private fun SectionTitle(title: String) {
    Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
}

@Composable
private fun ChoiceRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically) {
        RadioButton(selected = selected, onClick = null)
        Text(label, Modifier.padding(start = 12.dp))
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun TimeRow(label: String, minute: Int, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Text(UiFormatters.minute(minute), color = LocalClubPalette.current.accent)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimePickerDialog(title: String, minute: Int, onDismiss: () -> Unit, onConfirm: (Int) -> Unit) {
    val picker = rememberTimePickerState(initialHour = minute / 60, initialMinute = minute % 60, is24Hour = true)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title + " · BRT") },
        text = { TimePicker(state = picker) },
        confirmButton = { TextButton(onClick = { onConfirm(picker.hour * 60 + picker.minute) }) { Text("Salvar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
private fun SourceEditorDialog(source: NewsSource?, onDismiss: () -> Unit, onSave: (String, String, SourceTier) -> Unit) {
    var name by rememberSaveable(source?.id) { mutableStateOf(source?.name.orEmpty()) }
    var url by rememberSaveable(source?.id) { mutableStateOf(source?.rssUrl.orEmpty()) }
    var tier by remember(source?.id) { mutableStateOf(source?.tier ?: SourceTier.TIER_3) }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (source == null) "Adicionar fonte" else "Editar fonte") },
        text = {
            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Nome") }, singleLine = true)
                OutlinedTextField(url, { url = it }, label = { Text("URL RSS") }, singleLine = true)
                Text("Nível da fonte", style = MaterialTheme.typography.labelLarge)
                SourceTier.entries.forEach { option -> ChoiceRow(option.name.replace("_", " "), tier == option) { tier = option } }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (name.isBlank() || url.trim().toHttpUrlOrNull() == null) error = "Informe nome e URL HTTP(S) válidos."
                else onSave(name.trim(), url.trim(), tier)
            }) { Text("Salvar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}
