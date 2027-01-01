package br.com.crvg.newsapp.ui.screen

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Celebration
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.crvg.newsapp.BuildConfig
import br.com.crvg.newsapp.domain.model.NewsCategory
import br.com.crvg.newsapp.domain.model.NewsSource
import br.com.crvg.newsapp.domain.model.ThemePreset
import br.com.crvg.newsapp.ui.components.*
import br.com.crvg.newsapp.ui.theme.ClubColorPalettes
import br.com.crvg.newsapp.ui.theme.LocalClubPalette
import br.com.crvg.newsapp.ui.vm.MainUiState
import br.com.crvg.newsapp.ui.vm.MainViewModel

private enum class SettingsPage(val title: String) { MAIN("Ajustes"), NOTIFICATIONS("Notificações"), QUIET("Horário silencioso"), SOURCES("Fontes de notícias"), ABOUT("Sobre") }
internal val notifiable = listOf(NewsCategory.PROFISSIONAL, NewsCategory.BASE, NewsCategory.FEMININO, NewsCategory.FUTSAL, NewsCategory.AREIA)
private const val PROJECT_URL = "https://github.com/jointutugil01-lgtm/Vascoapp"

@Composable
fun SettingsScreen(state: MainUiState, viewModel: MainViewModel, active: Boolean) {
    val p = LocalClubPalette.current
    var page by rememberSaveable { mutableStateOf(SettingsPage.MAIN) }
    BackHandler(enabled = active && page != SettingsPage.MAIN) { page = SettingsPage.MAIN }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(start = if (page == SettingsPage.MAIN) 16.dp else 4.dp, end = 16.dp),
            verticalAlignment = Alignment.CenterVertically) {
            if (page != SettingsPage.MAIN) IconButton(onClick = { page = SettingsPage.MAIN }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar aos ajustes", tint = p.textPrimary)
            }
            Text(page.title, color = p.textPrimary, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
        }
        HorizontalDivider(color = p.border, thickness = 0.5.dp)
        when (page) {
            SettingsPage.MAIN -> MainPage(state, viewModel) { page = it }
            SettingsPage.NOTIFICATIONS -> NotificationsPage(state, viewModel)
            SettingsPage.QUIET -> QuietPage(state, viewModel)
            SettingsPage.SOURCES -> SourcesPage(state, viewModel)
            SettingsPage.ABOUT -> AboutPage({ viewModel.replayIntro(true) }, { viewModel.testParty(true) })
        }
    }
}

@Composable
private fun MainPage(state: MainUiState, viewModel: MainViewModel, open: (SettingsPage) -> Unit) {
    val settings = state.settings
    val notificationsOn = rememberNotificationsEnabled()
    val chosen = notifiable.filter { it in settings.notifyCategories }
    val activeSources = state.sources.count { it.enabled }
    val context = LocalContext.current
    val update by viewModel.update.collectAsStateWithLifecycle()
    LazyColumn(contentPadding = PaddingValues(bottom = floatingBarBottomPadding())) {
        item { GroupTitle("Aparência") }
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ThemePreset.entries.forEach { preset ->
                    ThemeOption(preset, settings.themePreset == preset, Modifier.weight(1f)) { viewModel.setTheme(preset) }
                }
            }
        }
        item { GroupTitle("Alertas") }
        item {
            LinkRow(if (notificationsOn) Icons.Outlined.Notifications else Icons.Outlined.NotificationsOff, "Notificações", when {
                !notificationsOn -> "Desativadas no Android"
                chosen.isEmpty() -> "Nenhuma categoria"
                else -> chosen.joinToString(", ") { it.label() }
            }) { open(SettingsPage.NOTIFICATIONS) }
        }
        item {
            LinkRow(Icons.Outlined.Bedtime, "Horário silencioso",
                if (settings.quietHoursEnabled) "${UiFormatters.minute(settings.quietStartMinute)} às ${UiFormatters.minute(settings.quietEndMinute)}" else "Desativado"
            ) { open(SettingsPage.QUIET) }
        }
        item { GroupTitle("Conteúdo") }
        item {
            LinkRow(Icons.Outlined.Newspaper, "Fontes de notícias", "$activeSources de ${state.sources.size} ativas") { open(SettingsPage.SOURCES) }
        }
        item { GroupTitle("Aplicativo") }
        update?.let { item { LinkRow(Icons.Outlined.SystemUpdate, "Atualizar o app", "Versão ${it.version} disponível") { ShareActions.openOriginal(context, it.url) } } }
        item { LinkRow(Icons.Outlined.Info, "Sobre", "Versão ${BuildConfig.VERSION_NAME}") { open(SettingsPage.ABOUT) } }
    }
}

@Composable
private fun NotificationsPage(state: MainUiState, viewModel: MainViewModel) {
    val context = LocalContext.current
    val enabled = rememberNotificationsEnabled()
    LazyColumn(contentPadding = PaddingValues(bottom = floatingBarBottomPadding())) {
        if (!enabled) item {
            LinkRow(Icons.Outlined.NotificationsOff, "Ativar no Android", "O celular está bloqueando os avisos do Colina News") { openNotificationSettings(context) }
        }
        item { GroupTitle("Avisar sobre notícias de") }
        items(notifiable) { category ->
            SwitchRow(category.label(), null, category in state.settings.notifyCategories, enabled) { viewModel.setNotification(category, it) }
        }
        item { Note("Os jogos do Vasco são avisados uma hora antes e, quando o placar sai, no fim. Vale para qualquer categoria escolhida.") }
    }
}

@Composable
private fun QuietPage(state: MainUiState, viewModel: MainViewModel) {
    val settings = state.settings
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    LazyColumn(contentPadding = PaddingValues(top = 8.dp, bottom = floatingBarBottomPadding())) {
        item { SwitchRow("Silenciar avisos", "Nenhuma notificação chega nesse período", settings.quietHoursEnabled, onChange = viewModel::setQuietEnabled) }
        item { ValueRow("Início", UiFormatters.minute(settings.quietStartMinute), settings.quietHoursEnabled) { editing = "start" } }
        item { ValueRow("Fim", UiFormatters.minute(settings.quietEndMinute), settings.quietHoursEnabled) { editing = "end" } }
        item { Note("Horário de Brasília. Um jogo que começa nesse período também não é avisado.") }
    }
    editing?.let { field ->
        val start = field == "start"
        TimePickerDialog(if (start) "Início do silêncio" else "Fim do silêncio",
            if (start) settings.quietStartMinute else settings.quietEndMinute, onDismiss = { editing = null }) { minute ->
            if (start) viewModel.setQuietStart(minute) else viewModel.setQuietEnd(minute)
            editing = null
        }
    }
}

@Composable
private fun SourcesPage(state: MainUiState, viewModel: MainViewModel) {
    val p = LocalClubPalette.current
    val syncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    LazyColumn(contentPadding = PaddingValues(bottom = floatingBarBottomPadding())) {
        item {
            Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Toque na foto para visitar a página.", Modifier.weight(1f), color = p.textSecondary, style = MaterialTheme.typography.bodySmall)
                TextButton(onClick = viewModel::syncNow, enabled = !syncing) { Text(if (syncing) "Atualizando…" else "Atualizar") }
            }
        }
        items(state.sources, key = { it.id }) { source ->
            Row(Modifier.fillMaxWidth().toggleable(source.enabled, role = Role.Switch) { viewModel.setSourceEnabled(source.id, it) }
                .padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SourceAvatar(rememberSourceProfile(source.id, source.name))
                Column(Modifier.weight(1f)) {
                    Text(source.name, color = p.textPrimary, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(sourceStatus(source, state.now), color = p.textSecondary, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                }
                Switch(checked = source.enabled, onCheckedChange = null)
            }
        }
    }
}

private fun sourceStatus(source: NewsSource, now: Long): String = when {
    !source.enabled -> "Desativada"
    source.lastFetchEpochMs == null -> "Ainda não consultada"
    source.lastFetchOk == false -> "Não respondeu" + (source.lastError?.let { " ($it)" } ?: "") + ". O app tenta de novo sozinho."
    else -> "Atualizada " + UiFormatters.relative(source.lastFetchEpochMs, now).replaceFirstChar { it.lowercase() }
}

@Composable
private fun AboutPage(onReplayIntro: () -> Unit, onTestParty: () -> Unit) {
    val context = LocalContext.current
    LazyColumn(contentPadding = PaddingValues(top = 8.dp, bottom = floatingBarBottomPadding())) {
        item { LinkRow(Icons.Outlined.Info, "Colina News", "Versão ${BuildConfig.VERSION_NAME} · ver o projeto") { ShareActions.openOriginal(context, PROJECT_URL) } }
        item { LinkRow(Icons.Outlined.AutoAwesome, "Rever a apresentação", "O que o app faz, tema e avisos", onReplayIntro) }
        item { LinkRow(Icons.Outlined.Celebration, "Testar a comemoração", "Os confetes que caem quando o Vasco vence", onTestParty) }
        item { GroupTitle("Créditos") }
        item { Note("Notícias, vídeos, nomes e fotos de perfil pertencem aos veículos e canais que os publicaram. Cada notícia leva à página original.") }
        item { Note("Os escudos vêm da Wikipédia em português e são marcas dos respectivos clubes.") }
        item { Note("Aplicativo feito por torcedores, sem vínculo com o Club de Regatas Vasco da Gama.") }
    }
}

@Composable
private fun rememberNotificationsEnabled(): Boolean {
    val context = LocalContext.current
    var enabled by remember { mutableStateOf(NotificationManagerCompat.from(context).areNotificationsEnabled()) }
    LifecycleResumeEffect(context) {
        enabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        onPauseOrDispose { }
    }
    return enabled
}

private fun openNotificationSettings(context: Context) {
    runCatching {
        context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
    }
}

@Composable
private fun ThemeOption(preset: ThemePreset, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val p = LocalClubPalette.current
    val theme = ClubColorPalettes.forPreset(preset)
    Column(modifier.selectable(selected, role = Role.RadioButton, onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(Modifier.fillMaxWidth().height(96.dp), shape = RoundedCornerShape(14.dp), color = theme.bg,
            border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) ClubColorPalettes.ptbrRed else p.border)) {
            Box {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(Modifier.size(18.dp).clip(CircleShape).background(theme.accent))
                        Box(Modifier.fillMaxWidth(0.7f).height(6.dp).clip(CircleShape).background(theme.textPrimary))
                    }
                    Box(Modifier.fillMaxWidth().height(5.dp).clip(CircleShape).background(theme.textSecondary.copy(alpha = 0.6f)))
                    Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(6.dp)).background(theme.border))
                }
                if (selected) Icon(Icons.Filled.CheckCircle, null, Modifier.align(Alignment.BottomEnd).padding(6.dp).size(20.dp), tint = ClubColorPalettes.ptbrRed)
            }
        }
        Text(preset.label(), color = if (selected) p.textPrimary else p.textSecondary, style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, textAlign = TextAlign.Center, maxLines = 2)
    }
}

@Composable
private fun GroupTitle(text: String) {
    Text(text, Modifier.padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 8.dp), color = LocalClubPalette.current.textPrimary,
        style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
}

@Composable
private fun Note(text: String) {
    Text(text, Modifier.padding(horizontal = 16.dp, vertical = 8.dp), color = LocalClubPalette.current.textSecondary, style = MaterialTheme.typography.bodySmall)
}

@Composable
private fun RowText(title: String, detail: String?, modifier: Modifier) {
    val p = LocalClubPalette.current
    Column(modifier) {
        Text(title, color = p.textPrimary, style = MaterialTheme.typography.bodyLarge)
        if (detail != null) Text(detail, color = p.textSecondary, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun LinkRow(icon: ImageVector, title: String, detail: String, onClick: () -> Unit) {
    val p = LocalClubPalette.current
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).heightIn(min = 72.dp).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Icon(icon, null, Modifier.size(24.dp), tint = p.textSecondary)
        RowText(title, detail, Modifier.weight(1f))
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, Modifier.size(20.dp), tint = p.textSecondary)
    }
}

@Composable
internal fun SwitchRow(title: String, detail: String?, checked: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().toggleable(checked, enabled, Role.Switch, onChange).heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        RowText(title, detail, Modifier.weight(1f).alpha(if (enabled) 1f else 0.5f))
        Switch(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}

@Composable
private fun ValueRow(title: String, value: String, enabled: Boolean, onClick: () -> Unit) {
    val p = LocalClubPalette.current
    Row(Modifier.fillMaxWidth().clickable(enabled, onClick = onClick).heightIn(min = 56.dp).padding(horizontal = 16.dp).alpha(if (enabled) 1f else 0.5f),
        verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), color = p.textPrimary, style = MaterialTheme.typography.bodyLarge)
        Text(value, color = p.textPrimary, style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"), fontWeight = FontWeight.SemiBold)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimePickerDialog(title: String, minute: Int, onDismiss: () -> Unit, onConfirm: (Int) -> Unit) {
    val picker = rememberTimePickerState(initialHour = minute / 60, initialMinute = minute % 60, is24Hour = true)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { TimePicker(state = picker) },
        confirmButton = { TextButton(onClick = { onConfirm(picker.hour * 60 + picker.minute) }) { Text("Salvar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}
