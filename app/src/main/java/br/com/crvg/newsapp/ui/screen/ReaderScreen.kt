package br.com.crvg.newsapp.ui.screen

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.crvg.newsapp.domain.filter.ImageUrlFilter
import br.com.crvg.newsapp.ui.components.ReliabilityLabel
import br.com.crvg.newsapp.ui.components.ShareActions
import br.com.crvg.newsapp.ui.components.SourceIdentity
import br.com.crvg.newsapp.ui.components.UiFormatters
import br.com.crvg.newsapp.ui.theme.LocalClubPalette
import br.com.crvg.newsapp.ui.vm.MainViewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest

@Composable
fun ReaderScreen(id: String, viewModel: MainViewModel, onBack: () -> Unit) {
    val article by remember(id, viewModel) { viewModel.article(id) }.collectAsStateWithLifecycle(initialValue = null)
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val palette = LocalClubPalette.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scroll = rememberScrollState()
    var lightbox by remember { mutableStateOf(false) }
    var expanded by remember(id) { mutableStateOf(false) }
    DisposableEffect(id) { onDispose { lightbox = false } }
    LaunchedEffect(id, article?.imageUrl) {
        if (article != null && article?.isVideo != true && ImageUrlFilter.filter(article?.imageUrl) == null && state.loadingArticleId == null) viewModel.loadFullArticle(id)
    }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Voltar") }
            Text("Leitura", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            article?.let { current -> IconButton(onClick = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); if (!ShareActions.share(context, current)) viewModel.showMessage("Compartilhamento indisponível.") }) { Icon(Icons.Default.Share, "Compartilhar") } }
        }
        val progress = if (scroll.maxValue > 0 && scroll.maxValue != Int.MAX_VALUE) (scroll.value.toFloat() / scroll.maxValue).coerceIn(0f, 1f) else 0f
        LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(2.dp), color = palette.accent, trackColor = palette.surfaceElevated)
        val current = article
        if (current == null) Text("Matéria indisponível.", Modifier.padding(20.dp), color = palette.textSecondary)
        else {
            val imageUrl = ImageUrlFilter.filter(current.imageUrl)
            val openVideo = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(current.url))) }.onFailure { viewModel.showMessage("Não foi possível abrir o vídeo.") }; Unit }
            Column(Modifier.fillMaxSize().verticalScroll(scroll).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                SourceIdentity(current.sourceId, current.sourceName, Modifier.fillMaxWidth(), showHandle = true)
                Text(UiFormatters.postDateTime(current.publishedAt), color = palette.textSecondary, style = MaterialTheme.typography.labelSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    ReliabilityLabel(current.reliability)
                    if (current.isVideo) Text("▶ VÍDEO", color = palette.accent, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
                Text(current.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                val body = current.fullContent ?: current.summary
                var bodyOverflow by remember(current.id) { mutableStateOf(false) }
                Text(body, style = MaterialTheme.typography.bodyLarge, color = palette.textPrimary, maxLines = if (expanded) Int.MAX_VALUE else 7, onTextLayout = { bodyOverflow = it.hasVisualOverflow })
                if (bodyOverflow || expanded) TextButton(onClick = { expanded = !expanded }, contentPadding = PaddingValues(0.dp)) { Text(if (expanded) "Ler menos" else "Ler mais...") }
                if (imageUrl != null) Box(Modifier.fillMaxWidth().heightIn(max = 480.dp)) {
                    AsyncImage(ImageRequest.Builder(context).data(imageUrl).crossfade(true).build(), if (current.isVideo) "Miniatura do vídeo" else "Imagem da matéria",
                        Modifier.fillMaxWidth().heightIn(max = 480.dp).clickable { if (current.isVideo) openVideo() else lightbox = true }, contentScale = ContentScale.Fit)
                    if (current.isVideo) Text("▶", Modifier.align(Alignment.Center).clickable(onClick = openVideo), color = androidx.compose.ui.graphics.Color.White,
                        style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Bold)
                }
                if (current.isVideo) Button(onClick = openVideo, modifier = Modifier.fillMaxWidth()) { Text("Assistir no YouTube") }
                TextButton(onClick = { if (!ShareActions.openOriginal(context, current.url)) viewModel.showMessage("Navegador indisponível.") }, modifier = Modifier.fillMaxWidth()) { Text("Ler matéria original") }
                Spacer(Modifier.height(16.dp))
            }
            if (lightbox && imageUrl != null) ImageLightbox(imageUrl) { lightbox = false }
        }
    }
}

@Composable
private fun ImageLightbox(url: String, onClose: () -> Unit) {
    var scale by remember(url) { mutableFloatStateOf(1f) }
    var offsetX by remember(url) { mutableFloatStateOf(0f) }
    var offsetY by remember(url) { mutableFloatStateOf(0f) }
    val transform = rememberTransformableState { zoom, pan, _ -> scale = (scale * zoom).coerceIn(1f, 5f); offsetX += pan.x; offsetY += pan.y }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = true, dismissOnClickOutside = false)) {
        Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Black)) {
            var loaded by remember(url) { mutableStateOf(false) }
            var failed by remember(url) { mutableStateOf(false) }
            AsyncImage(url, null, Modifier.fillMaxSize().graphicsLayer { scaleX = scale; scaleY = scale; translationX = offsetX; translationY = offsetY }.transformable(transform), contentScale = ContentScale.Fit,
                onSuccess = { loaded = true }, onError = { failed = true })
            if (!loaded && !failed) CircularProgressIndicator(Modifier.align(Alignment.Center), color = androidx.compose.ui.graphics.Color.White)
            if (failed) Text("Não foi possível carregar a imagem.", Modifier.align(Alignment.Center).padding(24.dp), color = androidx.compose.ui.graphics.Color.White)
            IconButton(onClick = onClose, modifier = Modifier.align(Alignment.TopEnd).padding(12.dp)) { Icon(Icons.Default.Close, "Fechar", tint = androidx.compose.ui.graphics.Color.White) }
        }
    }
}
