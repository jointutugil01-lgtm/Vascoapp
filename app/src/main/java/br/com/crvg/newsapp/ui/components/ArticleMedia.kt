package br.com.crvg.newsapp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.crvg.newsapp.domain.model.NewsArticle
import br.com.crvg.newsapp.domain.util.ArticleMediaUrl
import br.com.crvg.newsapp.ui.theme.LocalClubPalette
import coil.compose.AsyncImage
import coil.request.ImageRequest

@Composable
fun ArticleMedia(
    article: NewsArticle,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    onClick: () -> Unit
) {
    val palette = LocalClubPalette.current
    val context = LocalContext.current
    val imageUrl = remember(article.imageUrl, article.url, article.isVideo) { ArticleMediaUrl.resolve(article) }
    var loading by remember(imageUrl) { mutableStateOf(imageUrl != null) }
    var failed by remember(imageUrl) { mutableStateOf(imageUrl == null) }
    // Foto que não abre não deixa um quadro vazio no meio da leitura.
    if (failed && !article.isVideo) return
    var aspectRatio by remember(imageUrl) { mutableFloatStateOf(16f / 9f) }
    val imageModifier = if (contentScale == ContentScale.Fit) {
        Modifier.fillMaxWidth().aspectRatio(aspectRatio).heightIn(max = 480.dp)
    } else Modifier.fillMaxSize()
    Box(
        modifier.clip(RoundedCornerShape(16.dp)).background(palette.surfaceElevated).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (imageUrl != null) {
            AsyncImage(
                model = ImageRequest.Builder(context).data(imageUrl).crossfade(true).build(),
                contentDescription = if (article.isVideo) "Miniatura do vídeo: ${article.title}" else "Imagem da matéria: ${article.title}",
                modifier = imageModifier,
                contentScale = contentScale,
                onLoading = { loading = true; failed = false },
                onSuccess = { state ->
                    loading = false
                    failed = false
                    val width = state.result.drawable.intrinsicWidth
                    val height = state.result.drawable.intrinsicHeight
                    if (width > 0 && height > 0) (width.toFloat() / height.toFloat()).takeIf { it.isFinite() && it > 0f }?.let { aspectRatio = it }
                },
                onError = { loading = false; failed = true }
            )
        }
        if (loading) CircularProgressIndicator(Modifier.size(26.dp), strokeWidth = 2.dp, color = palette.textSecondary)
        if (failed) {
            Column(Modifier.fillMaxSize().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Icon(Icons.Outlined.Image, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(24.dp))
                Text("Miniatura indisponível", color = palette.textSecondary,
                    style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Medium)
                Text("Toque para abrir", color = palette.textSecondary, style = MaterialTheme.typography.labelSmall)
            }
        }
        if (article.isVideo && !failed) {
            Box(Modifier.align(Alignment.Center).size(46.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.68f)), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.PlayArrow, contentDescription = "Abrir vídeo", tint = Color.White, modifier = Modifier.size(30.dp))
            }
            Text("VÍDEO", Modifier.align(Alignment.BottomStart).padding(8.dp).clip(RoundedCornerShape(7.dp)).background(Color.Black.copy(alpha = 0.72f)).padding(horizontal = 8.dp, vertical = 4.dp),
                color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        }
    }
}
