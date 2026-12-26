package br.com.crvg.newsapp.ui.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.border
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.crvg.newsapp.BuildConfig
import br.com.crvg.newsapp.domain.model.NewsCategory
import br.com.crvg.newsapp.domain.model.ThemePreset
import br.com.crvg.newsapp.ui.components.*
import br.com.crvg.newsapp.ui.theme.ClubColorPalettes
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
                HorizontalDivider(color = LocalClubPalette.current.border, thickness = 1.dp)
            }
        }
        item { SectionTitle("Aparência") }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.Top) {
                ThemePreset.entries.forEach { preset ->
                    ThemePresetCard(
                        preset = preset,
                        selected = settings.themePreset == preset,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.setTheme(preset) }
                    )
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
        item {
            Text(BuildConfig.VERSION_NAME, Modifier.fillMaxWidth().padding(top = 4.dp), color = LocalClubPalette.current.textSecondary,
                style = MaterialTheme.typography.labelSmall, textAlign = androidx.compose.ui.text.style.TextAlign.End)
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
private fun ThemePresetCard(preset: ThemePreset, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val background = when (preset) {
        ThemePreset.DARK_HOME -> Color(0xFF000000)
        ThemePreset.LIGHT_AWAY -> Color(0xFFFFFFFF)
        ThemePreset.THIRD_KIT -> Color(0xFFFBF4D8)
    }
    val ink = when (preset) {
        ThemePreset.DARK_HOME -> Color.White
        ThemePreset.LIGHT_AWAY -> Color(0xFF0F1419)
        ThemePreset.THIRD_KIT -> Color(0xFF1A170E)
    }
    val sash = when (preset) {
        ThemePreset.DARK_HOME -> Color.White
        ThemePreset.LIGHT_AWAY -> Color(0xFF0F1419)
        ThemePreset.THIRD_KIT -> Color(0xFFC41625)
    }
    val border = if (selected) ClubColorPalettes.ptbrRed else when (preset) {
        ThemePreset.DARK_HOME -> Color(0xFF292929)
        ThemePreset.LIGHT_AWAY -> Color(0xFFE6E7EA)
        ThemePreset.THIRD_KIT -> Color(0xFFE3D59C)
    }
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = background,
        border = androidx.compose.foundation.BorderStroke(if (selected) 2.dp else 1.dp, border)
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 5.dp, vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Box(Modifier.size(54.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.size(48.dp).clip(CircleShape).background(background).border(1.dp, ink.copy(alpha = 0.42f), CircleShape), contentAlignment = Alignment.Center) {
                    Box(Modifier.fillMaxWidth().height(10.dp).rotate(-38f).background(sash))
                }
                if (selected) Text("✓", Modifier.align(Alignment.TopEnd).clip(CircleShape).background(ClubColorPalettes.ptbrRed).padding(horizontal = 5.dp, vertical = 1.dp),
                    color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            }
            Text(preset.label(), color = ink, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, minLines = 2, maxLines = 2, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }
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
