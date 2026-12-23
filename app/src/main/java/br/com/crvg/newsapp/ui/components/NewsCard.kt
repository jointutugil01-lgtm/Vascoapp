package br.com.crvg.newsapp.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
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
import br.com.crvg.newsapp.domain.filter.TextNormalizer
import coil.compose.AsyncImage
import br.com.crvg.newsapp.domain.model.NewsArticle
import br.com.crvg.newsapp.ui.theme.LocalClubPalette

@Composable
fun NewsCard(article: NewsArticle, now: Long, onClick: () -> Unit, onShareError: () -> Unit) {
    val p = LocalClubPalette.current
    val context = LocalContext.current
    Surface(onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = ClubCardShape,
        color = p.surface, border = BorderStroke(1.dp, p.border)) {
        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(78.dp).clip(RoundedCornerShape(15.dp))
                .background(Brush.linearGradient(listOf(p.surfaceElevated, p.accentSoft))),
                contentAlignment = Alignment.Center) {
                if (!article.imageUrl.isNullOrBlank()) {
                    AsyncImage(model = article.imageUrl, contentDescription = null,
                        modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                } else {
                    Text(portalMonogram(article.sourceName), color = p.textSecondary,
                        style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                    ReliabilityLabel(article.reliability)
                    Surface(shape = CircleShape, color = p.surfaceElevated, modifier = Modifier.weight(1f, fill = false)) {
                        Text(article.category.label(), Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            color = p.textSecondary, style = MaterialTheme.typography.labelSmall,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Text(article.title, color = if (article.isRead) p.textSecondary else p.textPrimary,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (article.isRead) FontWeight.Medium else FontWeight.Bold,
                    maxLines = 3, overflow = TextOverflow.Ellipsis)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(article.sourceName + " · " + UiFormatters.relative(article.publishedAt, now),
                        Modifier.weight(1f), color = p.textSecondary, style = MaterialTheme.typography.bodySmall,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    IconButton(onClick = { if (!ShareActions.share(context, article)) onShareError() },
                        modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Default.Share, "Compartilhar", tint = p.textSecondary, modifier = Modifier.size(17.dp))
                    }
                }
            }
        }
    }
}


private fun portalMonogram(source: String): String {
    val words = TextNormalizer.normalize(source).split(' ').filter { it.isNotBlank() && it != "vasco" }
    if (words.isEmpty()) return "NV"
    return if (words.size > 1) words.take(2).joinToString("") { it.take(1) }.uppercase()
        else when (words.first()) {
            "netvasco" -> "NV"
            else -> words.first().take(2).uppercase()
        }
}
