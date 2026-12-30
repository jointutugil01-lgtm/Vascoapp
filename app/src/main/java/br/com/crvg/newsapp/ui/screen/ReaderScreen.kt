package br.com.crvg.newsapp.ui.screen

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.crvg.newsapp.domain.util.ArticleMediaUrl
import br.com.crvg.newsapp.ui.components.ArticleMedia
import br.com.crvg.newsapp.domain.model.ReliabilityBadge
import br.com.crvg.newsapp.ui.components.PhotoRequest
import br.com.crvg.newsapp.ui.components.ReliabilityLabel
import br.com.crvg.newsapp.ui.components.ShareActions
import br.com.crvg.newsapp.ui.components.SourceIdentity
import br.com.crvg.newsapp.ui.components.UiFormatters
import br.com.crvg.newsapp.ui.theme.LocalClubPalette
import br.com.crvg.newsapp.ui.vm.MainViewModel

@Composable
fun ReaderScreen(id: String, viewModel: MainViewModel, onOpenPhoto: (PhotoRequest) -> Unit, onBack: () -> Unit) {
    val article by remember(id, viewModel) { viewModel.article(id) }.collectAsStateWithLifecycle(initialValue = null)
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val palette = LocalClubPalette.current
    val context = LocalContext.current
    val scroll = rememberScrollState()
    var photoBounds by remember(id) { mutableStateOf<Rect?>(null) }
    val needsFullText = article?.let { !it.isVideo && it.fullContent == null } == true
    LaunchedEffect(id, needsFullText) { if (needsFullText) viewModel.loadFullArticle(id) }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") }
            Text("Notícia", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            article?.let { current -> IconButton(onClick = { if (!ShareActions.share(context, current)) viewModel.showMessage("Compartilhamento indisponível.") }) { Icon(Icons.Default.Share, "Compartilhar") } }
        }
        val progress = if (scroll.maxValue > 0 && scroll.maxValue != Int.MAX_VALUE) (scroll.value.toFloat() / scroll.maxValue).coerceIn(0f, 1f) else 0f
        LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(2.dp), color = palette.accent, trackColor = palette.surfaceElevated)
        val current = article
        if (current == null) Text("Matéria indisponível.", Modifier.padding(20.dp), color = palette.textSecondary)
        else {
            val imageUrl = ArticleMediaUrl.resolve(current)
            val openVideo = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(current.url))) }.onFailure { viewModel.showMessage("Não foi possível abrir o vídeo.") }; Unit }
            Column(Modifier.fillMaxSize().verticalScroll(scroll).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                SourceIdentity(current.sourceId, current.sourceName, Modifier.fillMaxWidth().padding(top = 12.dp), detail = UiFormatters.postDateTime(current.publishedAt))
                if (current.isVideo || current.reliability == ReliabilityBadge.OFICIAL || current.reliability == ReliabilityBadge.RUMOR) Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    ReliabilityLabel(current.reliability)
                    if (current.isVideo) Text("▶ VÍDEO", color = palette.accent, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
                Text(current.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                val body = current.fullContent ?: current.summary
                if (body.isNotBlank()) Text(body, style = MaterialTheme.typography.bodyLarge, color = palette.textPrimary)
                if (state.loadingArticleId == current.id) Text("Buscando o texto completo…", color = palette.textSecondary, style = MaterialTheme.typography.bodySmall)
                if (imageUrl != null || current.isVideo) ArticleMedia(
                    current,
                    Modifier.fillMaxWidth().heightIn(max = 480.dp).onGloballyPositioned { photoBounds = it.boundsInRoot() },
                    contentScale = ContentScale.Fit
                ) { 
                    if (current.isVideo) openVideo()
                    else if (imageUrl != null) onOpenPhoto(PhotoRequest(imageUrl, "Imagem da matéria: ${current.title}", photoBounds) {
                        if (!ShareActions.share(context, current)) viewModel.showMessage("Compartilhamento indisponível.")
                    })
                }
                if (current.isVideo) Button(onClick = openVideo, modifier = Modifier.fillMaxWidth()) { Text("Assistir no YouTube") }
                else OutlinedButton(onClick = { if (!ShareActions.openOriginal(context, current.url)) viewModel.showMessage("Navegador indisponível.") }, modifier = Modifier.fillMaxWidth()) {
                    Text("Ler em ${current.sourceName}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text("Conteúdo publicado por ${current.sourceName}. Todos os direitos são do autor.", color = palette.textSecondary, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}
