package br.com.crvg.newsapp.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextAlign
import br.com.crvg.newsapp.domain.filter.ImageUrlFilter
import br.com.crvg.newsapp.domain.filter.TextNormalizer
import coil.compose.AsyncImage
import coil.request.ImageRequest
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import br.com.crvg.newsapp.domain.model.NewsArticle
import br.com.crvg.newsapp.ui.theme.LocalClubPalette
import android.util.Log
import br.com.crvg.newsapp.BuildConfig

@Composable
fun NewsCard(article: NewsArticle, now: Long, onClick: () -> Unit, onShare: () -> Unit = {}, onShareError: () -> Unit) {
    val p = LocalClubPalette.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val imageUrl = ImageUrlFilter.filter(article.imageUrl)
    Surface(onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = ClubCardShape, color = p.surface, border = BorderStroke(1.dp, p.border)) {
        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(78.dp).clip(RoundedCornerShape(15.dp)).background(Brush.linearGradient(listOf(p.surfaceElevated, p.accentSoft))), contentAlignment = Alignment.Center) {
                var imageLoaded by remember(imageUrl) { mutableStateOf(false) }
                if (imageUrl != null) AsyncImage(
                    model = ImageRequest.Builder(context).data(imageUrl).crossfade(true).build(), contentDescription = null,
                    modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop,
                    onSuccess = { imageLoaded = true },
                    onError = { imageLoaded = false; if (BuildConfig.DEBUG) Log.w("NewsCard", "Falha ao carregar imagem: $imageUrl", it.result.throwable) }
                )
                if (!imageLoaded) Text(portalMonogram(article.sourceName), color = p.textSecondary, style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                if (article.isVideo) Surface(
                    modifier = Modifier.align(Alignment.TopEnd).padding(5.dp),
                    shape = RoundedCornerShape(8.dp), color = p.surface.copy(alpha = 0.9f)
                ) {
                    Text("▶ VÍDEO", Modifier.padding(horizontal = 6.dp, vertical = 3.dp), color = p.accent,
                        style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                    ReliabilityLabel(article.reliability)
                    Surface(shape = CircleShape, color = p.surfaceElevated, modifier = Modifier.weight(1f, fill = false)) {
                        Text(article.category.label(), Modifier.padding(horizontal = 8.dp, vertical = 4.dp), color = p.textSecondary,
                            style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Text(article.title, color = if (article.isRead) p.textSecondary else p.textPrimary, style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (article.isRead) FontWeight.Medium else FontWeight.Bold, maxLines = 3, overflow = TextOverflow.Ellipsis)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(article.sourceName + " · " + UiFormatters.relative(article.publishedAt, now), Modifier.weight(1f),
                        color = p.textSecondary, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    IconButton(onClick = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onShare(); if (!ShareActions.share(context, article)) onShareError() }, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Default.Share, "Compartilhar", tint = p.textSecondary, modifier = Modifier.size(17.dp))
                    }
                }
            }
        }
    }
}
private fun portalMonogram(source: String): String {
    when (TextNormalizer.normalize(source)) {
        "lance", "lance net" -> return "L!"
        "ge", "ge vasco" -> return "GE"
        "netvasco" -> return "NV"
        "google noticias", "google news" -> return "GN"
        "uol", "uol esporte" -> return "UOL"
    }
    val words = TextNormalizer.normalize(source).split(' ').filter { it.isNotBlank() && it != "vasco" }
    if (words.isEmpty()) return "NV"
    return if (words.size > 1) words.take(2).joinToString("") { it.take(1) }.uppercase() else words.first().take(2).uppercase()
}
