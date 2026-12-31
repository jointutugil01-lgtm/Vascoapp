package br.com.crvg.newsapp.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.crvg.newsapp.domain.model.NewsArticle
import br.com.crvg.newsapp.domain.model.ReliabilityBadge
import br.com.crvg.newsapp.domain.util.ArticleMediaUrl
import br.com.crvg.newsapp.ui.theme.LocalClubPalette
import kotlinx.coroutines.launch

/** A notícia inteira vive no feed: "ler mais" abre o texto ali mesmo, a foto amplia e o vídeo toca no lugar. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NewsCard(
    article: NewsArticle,
    loadingFullText: Boolean,
    playing: Boolean,
    onExpand: () -> Unit,
    onPlay: () -> Unit,
    onOpenPhoto: (PhotoRequest) -> Unit,
    onShareError: () -> Unit,
    onHide: () -> Unit,
    transferStatus: String? = null,
    startExpanded: Boolean = false
) {
    val palette = LocalClubPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val top = remember { BringIntoViewRequester() }
    val imageUrl = ArticleMediaUrl.resolve(article)
    var menuExpanded by remember { mutableStateOf(false) }
    var expanded by rememberSaveable(article.id) { mutableStateOf(false) }
    var overflows by remember(article.id, article.title, article.summary) { mutableStateOf(false) }
    var photoBounds by remember(article.id) { mutableStateOf<Rect?>(null) }
    val share = { if (!ShareActions.share(context, article)) onShareError() }
    val openSource = { ShareActions.openOriginal(context, article.url); Unit }
    val canExpand = !article.isVideo || overflows
    val toggle = {
        expanded = !expanded
        if (expanded) onExpand() else scope.launch { top.bringIntoView() }
        Unit
    }
    LaunchedEffect(startExpanded) { if (startExpanded && !expanded && !article.isVideo) toggle() }

    Column(Modifier.fillMaxWidth().bringIntoViewRequester(top)) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
            SourceIdentity(article.sourceId, article.sourceName, Modifier.fillMaxWidth(), detail = UiFormatters.postDateTime(article.publishedAt))
            Column(
                Modifier.fillMaxWidth().animateContentSize()
                    .clickable(remember { MutableInteractionSource() }, indication = null, enabled = canExpand,
                        onClickLabel = if (expanded) "Ler menos" else "Ler mais", onClick = toggle)
                    .padding(top = 12.dp)
            ) {
                if (transferStatus != null) Text("MERCADO  /  $transferStatus", Modifier.padding(bottom = 6.dp), color = palette.accent,
                    style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                Text(article.title, color = palette.textPrimary, fontSize = 17.sp, lineHeight = 23.sp, fontWeight = FontWeight.Bold,
                    maxLines = if (expanded) Int.MAX_VALUE else 4, overflow = TextOverflow.Ellipsis,
                    onTextLayout = { if (!expanded && it.hasVisualOverflow) overflows = true })
                PostText(article.summary, article.fullContent?.takeIf { it.length > article.summary.length } ?: article.summary, expanded,
                    hasMore = canExpand, onCut = { overflows = true }, modifier = Modifier.padding(top = 8.dp))
                if (expanded && loadingFullText) Text("Buscando o texto completo…", Modifier.padding(top = 8.dp), color = palette.textSecondary,
                    style = MaterialTheme.typography.bodySmall)
            }
            if (expanded && !article.isVideo) Row(Modifier.padding(top = 4.dp).heightIn(min = 48.dp).clickable(onClick = openSource),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Ler em ${article.sourceName}", Modifier.weight(1f, fill = false), color = palette.accent,
                    style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Icon(Icons.AutoMirrored.Outlined.OpenInNew, null, Modifier.size(16.dp), tint = palette.accent)
            }
            val videoId = if (article.isVideo) ArticleMediaUrl.youtubeId(article.url) else null
            // Sem cantos arredondados: recortar a área do vídeo pode deixar a imagem preta em alguns aparelhos.
            if (playing && videoId != null) YouTubePlayer(videoId,
                Modifier.fillMaxWidth().padding(top = 12.dp).aspectRatio(16f / 9f))
            else if (imageUrl != null || article.isVideo) ArticleMedia(article,
                Modifier.fillMaxWidth().padding(top = 12.dp).aspectRatio(16f / 9f).onGloballyPositioned { photoBounds = it.boundsInRoot() }) {
                when {
                    videoId != null -> onPlay()
                    article.isVideo -> openSource()
                    imageUrl != null -> onOpenPhoto(PhotoRequest(imageUrl, "Imagem da matéria: ${article.title}", photoBounds, share))
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(article.category.label(), color = palette.textSecondary, style = MaterialTheme.typography.labelMedium)
                if (article.sourceCount >= 2) Text("Em ${article.sourceCount} fontes", color = palette.textSecondary, style = MaterialTheme.typography.labelMedium)
                if (article.reliability == ReliabilityBadge.OFICIAL || article.reliability == ReliabilityBadge.RUMOR) ReliabilityLabel(article.reliability)
                Spacer(Modifier.weight(1f))
                IconButton(onClick = share, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.Share, "Compartilhar", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                }
                Box {
                    IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.MoreVert, "Mais opções", tint = palette.textSecondary, modifier = Modifier.size(20.dp))
                    }
                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                        DropdownMenuItem(text = { Text(if (article.isVideo) "Abrir no YouTube" else "Abrir no site") }, onClick = { menuExpanded = false; openSource() })
                        DropdownMenuItem(text = { Text("Ocultar notícia") }, onClick = { menuExpanded = false; onHide() })
                    }
                }
            }
        }
        HorizontalDivider(color = palette.border.copy(alpha = 0.75f), thickness = 0.5.dp)
    }
}
