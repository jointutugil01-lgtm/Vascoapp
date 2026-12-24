package br.com.crvg.newsapp.ui.screen

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.crvg.newsapp.domain.filter.ImageUrlFilter
import br.com.crvg.newsapp.ui.components.ReliabilityLabel
import br.com.crvg.newsapp.ui.components.ShareActions
import br.com.crvg.newsapp.ui.components.UiFormatters
import br.com.crvg.newsapp.ui.theme.LocalClubPalette
import br.com.crvg.newsapp.ui.vm.MainViewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import androidx.compose.ui.layout.ContentScale
import br.com.crvg.newsapp.BuildConfig
import android.util.Log

@Composable
fun ReaderScreen(id: String, viewModel: MainViewModel, playClick: () -> Unit = {}, onBack: () -> Unit) {
    val flow = remember(id, viewModel) { viewModel.article(id) }
    val article by flow.collectAsStateWithLifecycle(initialValue = null)
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val palette = LocalClubPalette.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scroll = rememberScrollState()
    LaunchedEffect(id, article?.imageUrl) {
        if (article != null && article?.isVideo != true && ImageUrlFilter.filter(article?.imageUrl) == null && state.loadingArticleId == null) {
            viewModel.loadFullArticle(id)
        }
    }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Voltar") }
            Text("Leitura", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            article?.let { current -> IconButton(onClick = {
                playClick()
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                if (!ShareActions.share(context, current)) viewModel.showMessage("Compartilhamento indisponível.")
            }) { Icon(Icons.Default.Share, contentDescription = "Compartilhar") } }
        }
        val progress = if (scroll.maxValue > 0 && scroll.maxValue != Int.MAX_VALUE) (scroll.value.toFloat() / scroll.maxValue).coerceIn(0f, 1f) else 0f
        LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(2.dp), color = palette.accent, trackColor = palette.surfaceElevated)
        val current = article
        if (current == null) Text("Matéria indisponível.", Modifier.padding(20.dp), color = palette.textSecondary)
        else {
            val heroImageUrl = ImageUrlFilter.filter(current.imageUrl)
            Column(Modifier.fillMaxSize().verticalScroll(scroll).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                val openVideo = { playClick(); runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(current.url))) }
                    .onFailure { viewModel.showMessage("Não foi possível abrir o vídeo.") }; Unit }
                if (heroImageUrl != null) Box(Modifier.fillMaxWidth().heightIn(min = if (current.isVideo) 220.dp else 170.dp, max = if (current.isVideo) 300.dp else 260.dp)
                    .then(if (current.isVideo) Modifier.clickable(onClick = openVideo) else Modifier)) {
                    AsyncImage(model = ImageRequest.Builder(context).data(heroImageUrl).crossfade(true).build(),
                        contentDescription = if (current.isVideo) "Assistir vídeo no YouTube" else "Imagem da matéria",
                        modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop,
                        onError = { if (BuildConfig.DEBUG) Log.w("ReaderScreen", "Falha ao carregar imagem: $heroImageUrl", it.result.throwable) })
                    if (current.isVideo) Icon(Icons.Default.PlayArrow, "Assistir no YouTube", Modifier.align(Alignment.Center).size(58.dp)
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.88f), CircleShape).padding(8.dp), tint = palette.accent)
                }
                Text(current.title, style = if (current.isVideo) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(current.sourceName + " · " + UiFormatters.dateTime(current.publishedAt) + " BRT",
                    style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    ReliabilityLabel(current.reliability)
                    if (current.isVideo) Text("▶ VÍDEO", color = palette.accent, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
                if (current.isVideo) Button(onClick = openVideo, modifier = Modifier.fillMaxWidth()) { Text("Assistir no YouTube") }
                (current.fullContent ?: current.summary).split("\n\n").filter { it.isNotBlank() }.forEach {
                    Text(it, style = MaterialTheme.typography.bodyLarge, color = palette.textPrimary)
                }
                TextButton(onClick = { playClick(); if (!ShareActions.openOriginal(context, current.url)) viewModel.showMessage("Navegador indisponível.") }) {
                    Text("Abrir no navegador")
                }
            }
        }
    }
}
