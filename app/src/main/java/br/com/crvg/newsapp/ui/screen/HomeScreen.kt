package br.com.crvg.newsapp.ui.screen

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.crvg.newsapp.domain.model.NewsArticle
import br.com.crvg.newsapp.domain.model.NewsCategory
import br.com.crvg.newsapp.domain.model.SyncStatus
import br.com.crvg.newsapp.ui.components.MatchCard
import br.com.crvg.newsapp.ui.components.ReliabilityLabel
import br.com.crvg.newsapp.ui.components.ShareActions
import br.com.crvg.newsapp.ui.components.StatusDot
import br.com.crvg.newsapp.ui.components.UiFormatters
import br.com.crvg.newsapp.ui.components.label
import br.com.crvg.newsapp.ui.theme.LocalClubPalette
import br.com.crvg.newsapp.ui.vm.MainUiState
import br.com.crvg.newsapp.ui.vm.MainViewModel

@Composable
fun HomeScreen(state: MainUiState, viewModel: MainViewModel, onOpen: (String) -> Unit) {
    val palette = LocalClubPalette.current
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Notícias", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                val status = state.settings.lastSyncStatus
                val color = when (status) {
                    SyncStatus.SUCCESS -> palette.confirmed
                    SyncStatus.PARTIAL -> palette.rumor
                    SyncStatus.FAILED -> palette.accent
                    SyncStatus.IDLE -> palette.textSecondary
                }
                val label = when (status) {
                    SyncStatus.SUCCESS -> "Sincronizado"
                    SyncStatus.PARTIAL -> "Sincronização parcial"
                    SyncStatus.FAILED -> "Falha na sincronização"
                    SyncStatus.IDLE -> "Aguardando sincronização"
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusDot(color)
                    val time = state.settings.lastSyncEpochMs
                    Text(
                        label + if (time > 0) " · " + UiFormatters.dateTime(time) + " BRT" else "",
                        style = MaterialTheme.typography.bodySmall, color = palette.textSecondary
                    )
                }
            }
        }
        state.upcoming.firstOrNull()?.let { match -> item { MatchCard(match) } }
        item {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NewsCategory.entries.forEach { category ->
                    val selected = state.selectedCategory == category
                    val available = (state.categoryCounts[category] ?: 0) > 0
                    val color = if (selected) palette.accent else palette.surface
                    Surface(
                        onClick = { viewModel.selectCategory(category) },
                        enabled = available || selected,
                        shape = CircleShape, color = color,
                        border = BorderStroke(1.dp, if (selected) palette.accent else palette.border)
                    ) {
                        Text(
                            category.label() + " " + (state.unreadCounts[category] ?: 0),
                            Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            color = if (selected) palette.onAccent
                                else palette.textPrimary.copy(alpha = if (available) 1f else 0.45f),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
        val articles = state.visibleArticles
        if (articles.isEmpty()) {
            item {
                Text(
                    if (state.selectedCategory == null) "Nenhuma notícia disponível. Sincronize em Ajustes."
                    else "Nenhuma notícia nesta categoria.",
                    color = palette.textSecondary, modifier = Modifier.padding(vertical = 20.dp)
                )
            }
        }
        items(articles, key = { it.id }) { article ->
            NewsCard(article, state.now, { onOpen(article.id) }) {
                viewModel.showMessage("Não há aplicativo disponível para compartilhar.")
            }
        }
    }
}

@Composable
private fun NewsCard(article: NewsArticle, now: Long, onClick: () -> Unit, onShareError: () -> Unit) {
    val palette = LocalClubPalette.current
    val context = LocalContext.current
    Surface(
        onClick = onClick, modifier = Modifier.fillMaxWidth().animateContentSize(),
        shape = br.com.crvg.newsapp.ui.components.ClubCardShape,
        color = palette.surface, border = BorderStroke(1.dp, palette.border)
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                article.title, style = MaterialTheme.typography.titleMedium,
                fontWeight = if (article.isRead) FontWeight.Medium else FontWeight.Bold,
                color = if (article.isRead) palette.textSecondary else palette.textPrimary,
                maxLines = 4, overflow = TextOverflow.Ellipsis
            )
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(article.sourceName + " · " + UiFormatters.relative(article.publishedAt, now),
                        style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                    ReliabilityLabel(article.reliability)
                }
                IconButton(onClick = { if (!ShareActions.share(context, article)) onShareError() }) {
                    Icon(Icons.Default.Share, contentDescription = "Compartilhar", tint = palette.textSecondary)
                }
            }
        }
    }
}
