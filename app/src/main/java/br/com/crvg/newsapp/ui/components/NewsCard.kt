package br.com.crvg.newsapp.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.vector.ImageVector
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
import br.com.crvg.newsapp.ui.theme.textBody
import kotlinx.coroutines.launch

/** A notícia inteira vive no feed: "Ler mais" abre o texto ali mesmo, a foto amplia e o vídeo toca no lugar. */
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
    transferStatus: String? = null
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

    Column(Modifier.fillMaxWidth().bringIntoViewRequester(top)) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
            SourceIdentity(article.sourceId, article.sourceName, Modifier.fillMaxWidth(), detail = UiFormatters.postDateTime(article.publishedAt))
            Column(
                Modifier.fillMaxWidth().animateContentSize()
                    .clickable(remember { MutableInteractionSource() }, indication = null, enabled = canExpand, onClick = toggle)
                    .padding(top = 12.dp)
            ) {
                if (transferStatus != null) Text("MERCADO  /  $transferStatus", Modifier.padding(bottom = 6.dp), color = palette.accent,
                    style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                Text(article.title, color = palette.textPrimary, fontSize = 17.sp, lineHeight = 23.sp, fontWeight = FontWeight.Bold,
                    maxLines = if (expanded) Int.MAX_VALUE else 4, overflow = TextOverflow.Ellipsis,
                    onTextLayout = { if (!expanded && it.hasVisualOverflow) overflows = true })
                val body = if (expanded) article.fullContent?.takeIf { it.length > article.summary.length } ?: article.summary else article.summary
                if (body.isNotBlank()) Text(body, Modifier.padding(top = 8.dp), color = palette.textBody, fontSize = 15.sp, lineHeight = 22.sp,
                    maxLines = if (expanded) Int.MAX_VALUE else 3, overflow = TextOverflow.Ellipsis,
                    onTextLayout = { if (!expanded && it.hasVisualOverflow) overflows = true })
                if (expanded && loadingFullText) Text("Buscando o texto completo…", Modifier.padding(top = 8.dp), color = palette.textSecondary,
                    style = MaterialTheme.typography.bodySmall)
            }
            if (canExpand) Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CardButton(if (expanded) "Ler menos" else "Ler mais", if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    strong = !expanded, onClick = toggle)
                if (expanded && !article.isVideo) CardButton("Ler em ${article.sourceName}", Icons.AutoMirrored.Outlined.OpenInNew,
                    strong = false, modifier = Modifier.weight(1f, fill = false), onClick = openSource)
            }
            val videoId = if (article.isVideo) ArticleMediaUrl.youtubeId(article.url) else null
            if (playing && videoId != null) YouTubePlayer(videoId,
                Modifier.fillMaxWidth().padding(top = 12.dp).aspectRatio(16f / 9f).clip(RoundedCornerShape(16.dp)))
            else if (imageUrl != null || article.isVideo) ArticleMedia(article,
                Modifier.fillMaxWidth().padding(top = 12.dp).aspectRatio(16f / 9f).onGloballyPositioned { photoBounds = it.boundsInRoot() }) {
                when {
                    videoId != null -> onPlay()
                    article.isVideo -> openSource()
                    imageUrl != null -> onOpenPhoto(PhotoRequest(imageUrl, "Imagem da matéria: ${article.title}", photoBounds, share))
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(article.category.label(), color = palette.textSecondary, style = MaterialTheme.typography.labelMedium)
                if (article.sourceCount >= 2) Text("Em ${article.sourceCount} fontes", color = palette.textSecondary, style = MaterialTheme.typography.labelMedium)
                if (article.reliability == ReliabilityBadge.OFICIAL || article.reliability == ReliabilityBadge.RUMOR) ReliabilityLabel(article.reliability)
                Spacer(Modifier.weight(1f))
                IconButton(onClick = share, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Default.Share, "Compartilhar", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                }
                Box {
                    IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(40.dp)) {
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

@Composable
private fun CardButton(text: String, icon: ImageVector, strong: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val palette = LocalClubPalette.current
    Surface(onClick = onClick, modifier = modifier, shape = CircleShape, color = if (strong) palette.accentSoft else palette.bg,
        contentColor = if (strong) palette.accent else palette.textBody, border = if (strong) null else BorderStroke(1.dp, palette.border)) {
        Row(Modifier.heightIn(min = 36.dp).padding(start = 14.dp, end = 10.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(text, Modifier.weight(1f, fill = false), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Icon(icon, null, Modifier.size(18.dp))
        }
    }
}
