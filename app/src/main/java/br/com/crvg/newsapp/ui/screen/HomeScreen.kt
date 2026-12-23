package br.com.crvg.newsapp.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.crvg.newsapp.R
import br.com.crvg.newsapp.domain.util.BroadcastExtractor
import br.com.crvg.newsapp.domain.model.NewsCategory
import br.com.crvg.newsapp.domain.model.SyncStatus
import br.com.crvg.newsapp.ui.components.*
import br.com.crvg.newsapp.ui.theme.LocalClubPalette
import br.com.crvg.newsapp.ui.vm.MainUiState
import br.com.crvg.newsapp.ui.vm.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(state: MainUiState, viewModel: MainViewModel, snackbar: SnackbarHostState, onOpen: (String) -> Unit) {
    val p = LocalClubPalette.current
    val syncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    PullToRefreshBox(isRefreshing = syncing, onRefresh = viewModel::syncNow, modifier = Modifier.fillMaxSize()) {
    LazyColumn(contentPadding = screenContentPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.size(38.dp).background(p.accent, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center) {
                        CrossMark(Modifier.size(27.dp), p.onAccent)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold, color = p.textPrimary)
                        val status = state.settings.lastSyncStatus
                        val color = when (status) {
                            SyncStatus.SUCCESS -> p.confirmed
                            SyncStatus.PARTIAL -> p.rumor
                            SyncStatus.FAILED -> p.accent
                            SyncStatus.IDLE -> p.textSecondary
                        }
                        val label = when (status) {
                            SyncStatus.SUCCESS -> "Sincronizado"
                            SyncStatus.PARTIAL -> "Sincronização parcial"
                            SyncStatus.FAILED -> "Falha na sincronização"
                            SyncStatus.IDLE -> "Aguardando sincronização"
                        }
                        Row(verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusDot(color)
                            Text(label, color = p.textSecondary, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    IconButton(onClick = viewModel::syncNow) {
                        Icon(Icons.Default.Refresh, "Sincronizar", tint = p.textSecondary)
                    }
                }
                PortugalBrazilDivider()
            }
        }
        state.upcoming.firstOrNull()?.let { match -> item { NextMatchHero(BroadcastExtractor.forMatch(match, state.articles)) } }
        item {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NewsCategory.entries.forEach { category ->
                    val selected = state.selectedCategory == category
                    val available = (state.categoryCounts[category] ?: 0) > 0
                    Surface(onClick = { viewModel.selectCategory(category) }, enabled = true,
                        shape = CircleShape, color = if (selected) p.accent else p.surface,
                        border = BorderStroke(1.dp, if (selected) p.accent else p.border)) {
                        Text(category.label() + " " + (state.unreadCounts[category] ?: 0),
                            Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            color = if (selected) p.onAccent else p.textPrimary.copy(alpha = if (available) 1f else 0.45f),
                            style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
        if (state.visibleArticles.isEmpty()) item {
            Text(if (state.selectedCategory == null) "Nenhuma notícia disponível. Puxe para atualizar."
                else "Nenhuma notícia nesta categoria.", color = p.textSecondary, modifier = Modifier.padding(vertical = 20.dp))
        }
        items(state.visibleArticles, key = { it.id }) { article ->
            SwipeToDismissBox(onDismiss = {
                viewModel.dismissNews(article.id) {
                    scope.launch {
                        val result = snackbar.showSnackbar("Notícia dispensada", actionLabel = "Desfazer", duration = SnackbarDuration.Short)
                        if (result == SnackbarResult.ActionPerformed) viewModel.restoreNews(article.id)
                    }
                }
            }) {
                NewsCard(article, state.now, { onOpen(article.id) }) {
                    viewModel.showMessage("Não há aplicativo disponível para compartilhar.")
                }
            }
        }
    }
    }
}
