package br.com.crvg.newsapp.ui.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.crvg.newsapp.domain.model.NewsCategory
import br.com.crvg.newsapp.domain.model.ThemePreset
import br.com.crvg.newsapp.ui.components.*
import br.com.crvg.newsapp.ui.theme.LocalClubPalette
import br.com.crvg.newsapp.ui.vm.MainUiState
import br.com.crvg.newsapp.ui.vm.MainViewModel

@Composable
fun SettingsScreen(state: MainUiState, viewModel: MainViewModel) {
    var timePicker by rememberSaveable { mutableStateOf<String?>(null) }
    val settings = state.settings
    LazyColumn(contentPadding = screenContentPadding(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Ajustes", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                PortugalBrazilDivider()
            }
        }
        item { SectionTitle("Aparência") }
        item {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemePreset.entries.forEach { preset ->
                    FilterChip(selected = settings.themePreset == preset, onClick = { viewModel.setTheme(preset) },
                        label = { Text(preset.label(), maxLines = 1) })
                }
            }
        }
        item { SectionTitle("Sons sutis") }
        item {
            ClubSurface(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    SwitchRow("Sons sutis", settings.subtleSoundsEnabled, viewModel::setSubtleSoundsEnabled)
                }
            }
        }
        item { SectionTitle("Notificações por categoria") }
        item {
            ClubSurface(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    listOf(NewsCategory.PROFISSIONAL, NewsCategory.BASE, NewsCategory.FEMININO,
                        NewsCategory.FUTSAL, NewsCategory.AREIA).forEach { category ->
                        SwitchRow(category.label(), category in settings.notifyCategories) { viewModel.setNotification(category, it) }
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
}

@Composable
private fun SectionTitle(title: String) {
    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = LocalClubPalette.current.textPrimary)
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
