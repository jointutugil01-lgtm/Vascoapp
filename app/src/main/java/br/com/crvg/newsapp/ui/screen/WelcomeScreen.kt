package br.com.crvg.newsapp.ui.screen

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SportsSoccer
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.crvg.newsapp.data.local.DefaultSources
import br.com.crvg.newsapp.domain.model.AppSettings
import br.com.crvg.newsapp.domain.model.NewsCategory
import br.com.crvg.newsapp.domain.model.ThemePreset
import br.com.crvg.newsapp.ui.components.CrossMark
import br.com.crvg.newsapp.ui.components.label
import br.com.crvg.newsapp.ui.theme.ClubColorPalettes
import br.com.crvg.newsapp.ui.theme.LocalClubPalette

private const val STEPS = 3

/** Apresentação em três telas: o que o app faz, a camisa e os avisos. O Android só pergunta da permissão se a pessoa quiser avisos. */
@Composable
fun WelcomeScreen(settings: AppSettings, asksPermission: Boolean, onTheme: (ThemePreset) -> Unit, onCategory: (NewsCategory, Boolean) -> Unit,
    onDone: (wantsAlerts: Boolean) -> Unit) {
    val p = LocalClubPalette.current
    var step by rememberSaveable { mutableIntStateOf(0) }
    BackHandler(enabled = step > 0) { step-- }
    Column(Modifier.fillMaxSize().background(p.bg)) {
        AnimatedContent(step, Modifier.weight(1f).fillMaxWidth(), label = "apresentação", transitionSpec = {
            val side = if (targetState > initialState) 1 else -1
            (slideInHorizontally { it / 4 * side } + fadeIn()) togetherWith (slideOutHorizontally { -it / 4 * side } + fadeOut())
        }) { current ->
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                when (current) {
                    0 -> Presentation()
                    1 -> {
                        Heading("Escolha a sua camisa", "O app inteiro muda na hora. Toque em cada uma para ver.")
                        ThemePreset.entries.forEach { preset -> ShirtOption(preset, settings.themePreset == preset) { onTheme(preset) } }
                    }
                    else -> {
                        Heading("O que vale um aviso?", "No máximo cinco notícias por dia, só as importantes. Jogo do Vasco é avisado uma hora antes, e o resultado, no fim.")
                        notifiable.forEach { category -> SwitchRow(category.label(), null, category in settings.notifyCategories) { onCategory(category, it) } }
                    }
                }
                if (current > 0) Text("Dá para mudar depois, em Ajustes.", Modifier.padding(16.dp), color = p.textSecondary, style = MaterialTheme.typography.bodySmall)
            }
        }
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.padding(bottom = 16.dp).semantics { contentDescription = "Tela ${step + 1} de $STEPS" }, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(STEPS) { index ->
                    val width by animateDpAsState(if (index == step) 22.dp else 7.dp, label = "ponto")
                    Box(Modifier.size(width, 7.dp).clip(CircleShape).background(if (index == step) ClubColorPalettes.ptbrRed else p.border))
                }
            }
            val last = step == STEPS - 1
            Button(onClick = { if (last) onDone(true) else step++ }, Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                Text(if (!last) "Continuar" else if (asksPermission) "Ativar avisos" else "Entrar na Colina", fontWeight = FontWeight.Bold)
            }
            if (last && asksPermission) TextButton(onClick = { onDone(false) }, Modifier.fillMaxWidth()) { Text("Agora não", color = p.textSecondary) }
        }
    }
}

/** A capa veste a camisa preta com a faixa, em qualquer tema. */
@Composable
private fun Presentation() {
    val p = LocalClubPalette.current
    Box(Modifier.statusBarsPadding().fillMaxWidth().background(Color.Black).clipToBounds().drawBehind {
        drawLine(Color.White, Offset(-size.width * 0.1f, size.height * 0.02f), Offset(size.width * 1.1f, size.height * 1.02f), size.height * 0.26f)
    }.height(232.dp), contentAlignment = Alignment.Center) { CrossMark(Modifier.size(104.dp), ClubColorPalettes.ptbrRed) }
    Column(Modifier.padding(horizontal = 16.dp).padding(top = 24.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Text("Boas-vindas à Colina", color = p.textPrimary, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
        Feature(Icons.Outlined.Newspaper, "Tudo do Vasco num feed só", "Notícias e vídeos de ${DefaultSources.all.size} fontes, sem repetir assunto.")
        Feature(Icons.Outlined.SwapHoriz, "Mercado explicado", "Quem chega, quem sai e em que pé está cada negociação.")
        Feature(Icons.Outlined.Search, "Busca que entende", "Escreva “quem sai”, “vídeos de hoje” ou “próximo jogo”.")
        Feature(Icons.Outlined.SportsSoccer, "Dia de jogo", "Horário, canal, tabela e festa na vitória.")
    }
}

@Composable
private fun Feature(icon: ImageVector, title: String, detail: String) {
    val p = LocalClubPalette.current
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(p.surfaceElevated), contentAlignment = Alignment.Center) {
            Icon(icon, null, Modifier.size(24.dp), tint = p.accent)
        }
        Column(Modifier.weight(1f)) {
            Text(title, color = p.textPrimary, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
            Text(detail, color = p.textSecondary, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** Amostra grande: um pedaço do feed como ele fica em cada camisa. */
@Composable
private fun ShirtOption(preset: ThemePreset, selected: Boolean, onClick: () -> Unit) {
    val p = LocalClubPalette.current
    val theme = ClubColorPalettes.forPreset(preset)
    Surface(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp).selectable(selected, role = Role.RadioButton, onClick = onClick),
        shape = RoundedCornerShape(16.dp), color = theme.bg, border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) ClubColorPalettes.ptbrRed else p.border)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(Modifier.size(44.dp).clip(CircleShape).background(theme.accent), contentAlignment = Alignment.Center) { CrossMark(Modifier.size(28.dp), theme.onAccent) }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(preset.label(), color = theme.textPrimary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(theme.textSecondary.copy(alpha = 0.55f)))
                Box(Modifier.fillMaxWidth(0.6f).height(6.dp).clip(CircleShape).background(theme.textSecondary.copy(alpha = 0.55f)))
            }
            if (selected) Icon(Icons.Filled.CheckCircle, null, Modifier.size(24.dp), tint = ClubColorPalettes.ptbrRed) else Spacer(Modifier.size(24.dp))
        }
    }
}

@Composable
private fun Heading(title: String, message: String) {
    val p = LocalClubPalette.current
    Column(Modifier.statusBarsPadding().padding(start = 16.dp, end = 16.dp, top = 40.dp, bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, color = p.textPrimary, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
        Text(message, color = p.textSecondary, style = MaterialTheme.typography.bodyLarge)
    }
}
