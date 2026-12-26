package br.com.crvg.newsapp.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.crvg.newsapp.domain.model.NewsArticle
import br.com.crvg.newsapp.domain.model.ReliabilityBadge
import br.com.crvg.newsapp.ui.theme.LocalClubPalette
import br.com.crvg.newsapp.domain.util.ArticleMediaUrl

@Composable
fun NewsCard(article: NewsArticle, onClick: () -> Unit, onShareError: () -> Unit, onHide: () -> Unit, transferStatus: String? = null) {
    val palette = LocalClubPalette.current
    val context = LocalContext.current
    val imageUrl = ArticleMediaUrl.resolve(article)
    var menuExpanded by remember { mutableStateOf(false) }
    var expanded by rememberSaveable(article.id) { mutableStateOf(false) }
    var titleOverflows by remember(article.id, article.title) { mutableStateOf(false) }
    var summaryOverflows by remember(article.id, article.summary) { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 15.dp)) {
            Row(
                Modifier.fillMaxWidth().clickable(onClick = onClick),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SourceIdentity(article.sourceId, article.sourceName, Modifier.weight(1f))
                Text(UiFormatters.postDateTime(article.publishedAt), color = palette.textSecondary, style = MaterialTheme.typography.labelSmall, maxLines = 1)
            }
            Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(top = 10.dp)) {
                if (transferStatus != null) {
                    Text("MERCADO  /  $transferStatus", Modifier.padding(bottom = 5.dp), color = palette.accent, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
                Text(
                    article.title,
                    color = palette.textPrimary,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = if (expanded) Int.MAX_VALUE else 2,
                    overflow = TextOverflow.Ellipsis,
                    onTextLayout = { titleOverflows = it.hasVisualOverflow }
                )
                if (article.summary.isNotBlank()) {
                    Text(article.summary, Modifier.padding(top = 4.dp), color = palette.textSecondary, style = MaterialTheme.typography.bodyMedium,
                        maxLines = if (expanded) Int.MAX_VALUE else 2, overflow = TextOverflow.Ellipsis,
                        onTextLayout = { summaryOverflows = it.hasVisualOverflow })
                }
                if (titleOverflows || summaryOverflows || expanded) {
                    TextButton(onClick = { expanded = !expanded }, contentPadding = PaddingValues(horizontal = 0.dp, vertical = 0.dp)) {
                        Text(if (expanded) "Ler menos" else "Ler mais...", color = palette.accent, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
            if (imageUrl != null || article.isVideo) {
                ArticleMedia(article, Modifier.fillMaxWidth().padding(top = 12.dp).aspectRatio(16f / 9f), onClick = onClick)
            }
            Row(Modifier.fillMaxWidth().padding(top = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
