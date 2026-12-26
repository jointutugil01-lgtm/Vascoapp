package br.com.crvg.newsapp.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.withStyle
import br.com.crvg.newsapp.domain.filter.ImageUrlFilter
import br.com.crvg.newsapp.domain.model.NewsArticle
import br.com.crvg.newsapp.domain.model.ReliabilityBadge
import br.com.crvg.newsapp.ui.theme.LocalClubPalette
import coil.compose.AsyncImage
import coil.request.ImageRequest

@Composable
fun NewsCard(article: NewsArticle, onClick: () -> Unit, onShareError: () -> Unit, onHide: () -> Unit, transferStatus: String? = null) {
    val palette = LocalClubPalette.current
    val context = LocalContext.current
    val imageUrl = ImageUrlFilter.filter(article.imageUrl)
    var menuExpanded by remember { mutableStateOf(false) }
    var expanded by rememberSaveable(article.id) { mutableStateOf(false) }
    var textOverflows by remember(article.id) { mutableStateOf(false) }
    val postText = remember(article.title, article.summary) {
        buildAnnotatedString {
            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(article.title) }
            if (article.summary.isNotBlank()) {
                append("\n")
                withStyle(SpanStyle(fontWeight = FontWeight.Normal)) { append(article.summary) }
            }
        }
    }

    Column(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 13.dp)) {
            Row(
                Modifier.fillMaxWidth().clickable(onClick = onClick),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SourceIdentity(article.sourceId, article.sourceName, Modifier.weight(1f))
                Text(UiFormatters.postDateTime(article.publishedAt), color = palette.textSecondary, style = MaterialTheme.typography.labelSmall, maxLines = 1)
            }
            Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(top = 7.dp)) {
                if (transferStatus != null) {
                    Text("MERCADO · $transferStatus", color = palette.textSecondary, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
                Text(
                    postText,
                    color = palette.textPrimary,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = if (expanded) Int.MAX_VALUE else 3,
                    overflow = TextOverflow.Ellipsis,
                    onTextLayout = { textOverflows = it.hasVisualOverflow }
                )
                if (textOverflows || expanded) {
                    TextButton(onClick = { expanded = !expanded }, contentPadding = PaddingValues(horizontal = 0.dp, vertical = 0.dp)) {
                        Text(if (expanded) "Ler menos" else "Ler mais...", color = palette.textSecondary, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
            if (imageUrl != null) {
                AsyncImage(
                    model = ImageRequest.Builder(context).data(imageUrl).crossfade(true).build(),
                    contentDescription = null,
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp).aspectRatio(16f / 9f).clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick),
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopCenter
                )
            }
            Row(Modifier.fillMaxWidth().padding(top = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(article.category.label(), color = palette.textSecondary, style = MaterialTheme.typography.labelSmall)
                if (article.sourceCount >= 2) Text("Em ${article.sourceCount} fontes", color = palette.textSecondary, style = MaterialTheme.typography.labelSmall)
                if (article.reliability == ReliabilityBadge.OFICIAL || article.reliability == ReliabilityBadge.RUMOR) ReliabilityLabel(article.reliability)
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { if (!ShareActions.share(context, article)) onShareError() }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Share, "Compartilhar", tint = palette.textSecondary, modifier = Modifier.size(17.dp))
                }
                Box {
                    IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.MoreVert, "Mais opções", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                    }
                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                        DropdownMenuItem(text = { Text("Ocultar notícia") }, onClick = { menuExpanded = false; onHide() })
                    }
                }
            }
        }
        HorizontalDivider(color = palette.border.copy(alpha = 0.75f), thickness = 0.5.dp)
    }
}
