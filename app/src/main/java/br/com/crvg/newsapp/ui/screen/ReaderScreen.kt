package br.com.crvg.newsapp.ui.screen

import androidx.compose.foundation.layout.height
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.crvg.newsapp.ui.components.ReliabilityLabel
import br.com.crvg.newsapp.ui.components.ShareActions
import br.com.crvg.newsapp.ui.components.UiFormatters
import br.com.crvg.newsapp.ui.theme.LocalClubPalette
import br.com.crvg.newsapp.ui.vm.MainViewModel

@Composable
fun ReaderScreen(id: String, viewModel: MainViewModel, onBack: () -> Unit) {
    val flow = remember(id, viewModel) { viewModel.article(id) }
    val article by flow.collectAsStateWithLifecycle(initialValue = null)
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val palette = LocalClubPalette.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scroll = rememberScrollState()
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Voltar") }
            Text("Leitura", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            article?.let { current ->
                IconButton(onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    if (!ShareActions.share(context, current)) viewModel.showMessage("Compartilhamento indisponível.")
                }) { Icon(Icons.Default.Share, contentDescription = "Compartilhar") }
            }
        }
        val progress = if (scroll.maxValue > 0 && scroll.maxValue != Int.MAX_VALUE)
            (scroll.value.toFloat() / scroll.maxValue).coerceIn(0f, 1f) else 0f
        LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(2.dp),
            color = palette.accent, trackColor = palette.surfaceElevated)
        val current = article
        if (current == null) {
            Text("Matéria indisponível.", Modifier.padding(20.dp), color = palette.textSecondary)
        } else {
            Column(
                Modifier.fillMaxSize().verticalScroll(scroll).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(current.title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(current.sourceName + " · " + UiFormatters.dateTime(current.publishedAt) + " BRT",
                    style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                ReliabilityLabel(current.reliability)
                val content = current.fullContent ?: current.summary
                content.split("\n\n").filter { it.isNotBlank() }.forEach { paragraph ->
                    Text(paragraph, style = MaterialTheme.typography.bodyLarge, color = palette.textPrimary)
                }
                if (current.fullContent == null) {
                    Button(
                        onClick = { viewModel.loadFullArticle(id) },
                        enabled = state.loadingArticleId == null
                    ) {
                        if (state.loadingArticleId == id) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                        else Text("Carregar matéria completa")
                    }
                }
                TextButton(onClick = {
                    if (!ShareActions.openOriginal(context, current.url)) viewModel.showMessage("Navegador indisponível.")
                }) { Text("Abrir no navegador") }
            }
        }
    }
}
