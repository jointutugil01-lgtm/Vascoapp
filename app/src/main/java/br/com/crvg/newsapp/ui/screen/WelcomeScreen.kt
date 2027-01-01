package br.com.crvg.newsapp.ui.screen

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.crvg.newsapp.domain.model.AppSettings
import br.com.crvg.newsapp.domain.model.NewsCategory
import br.com.crvg.newsapp.domain.model.ThemePreset
import br.com.crvg.newsapp.ui.components.CrossMark
import br.com.crvg.newsapp.ui.components.label
import br.com.crvg.newsapp.ui.theme.LocalClubPalette

/** Só na primeira instalação: tema e avisos, em duas telas. O Android pergunta da permissão depois de a pessoa dizer que quer. */
@Composable
fun WelcomeScreen(settings: AppSettings, onTheme: (ThemePreset) -> Unit, onCategory: (NewsCategory, Boolean) -> Unit, onDone: (wantsAlerts: Boolean) -> Unit,
    asksPermission: Boolean = Build.VERSION.SDK_INT >= 33) {
    val p = LocalClubPalette.current
    var step by rememberSaveable { mutableIntStateOf(0) }
    BackHandler(enabled = step > 0) { step = 0 }
    Column(Modifier.fillMaxSize().background(p.bg).systemBarsPadding()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 32.dp)) {
            CrossMark(Modifier.padding(horizontal = 16.dp).size(56.dp), p.textPrimary)
            if (step == 0) {
                Heading("Boas-vindas à Colina", "Notícias, vídeos e jogos do Vasco num lugar só. Para começar, escolha a sua camisa.")
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ThemePreset.entries.forEach { preset -> ThemeOption(preset, settings.themePreset == preset, Modifier.weight(1f)) { onTheme(preset) } }
                }
            } else {
                Heading("O que vale um aviso?", "No máximo cinco notícias por dia, só as importantes. Os jogos são avisados uma hora antes.")
                notifiable.forEach { category -> SwitchRow(category.label(), null, category in settings.notifyCategories) { onCategory(category, it) } }
            }
            Text("Dá para mudar tudo depois, em Ajustes.", Modifier.padding(16.dp), color = p.textSecondary, style = MaterialTheme.typography.bodySmall)
        }
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Button(onClick = { if (step == 0) step = 1 else onDone(true) }, Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                Text(if (step == 0) "Continuar" else if (asksPermission) "Ativar avisos" else "Concluir", fontWeight = FontWeight.Bold)
            }
            if (step == 1 && asksPermission) TextButton(onClick = { onDone(false) }, Modifier.fillMaxWidth()) { Text("Agora não", color = p.textSecondary) }
        }
    }
}

@Composable
private fun Heading(title: String, message: String) {
    val p = LocalClubPalette.current
    Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, color = p.textPrimary, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
        Text(message, color = p.textSecondary, style = MaterialTheme.typography.bodyLarge)
    }
}
