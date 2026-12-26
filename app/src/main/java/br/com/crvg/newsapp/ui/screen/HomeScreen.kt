package br.com.crvg.newsapp.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.crvg.newsapp.R
import br.com.crvg.newsapp.domain.model.MatchEvent
import br.com.crvg.newsapp.domain.model.SyncStatus
import br.com.crvg.newsapp.domain.util.CountdownFormatter
import br.com.crvg.newsapp.domain.util.TransferTracker
import br.com.crvg.newsapp.ui.components.FeedLoadingSkeletons
import br.com.crvg.newsapp.ui.components.NewsCard
import br.com.crvg.newsapp.ui.components.UiFormatters
import br.com.crvg.newsapp.ui.components.screenContentPadding
import br.com.crvg.newsapp.ui.theme.LocalClubPalette
import br.com.crvg.newsapp.ui.vm.MainUiState
import br.com.crvg.newsapp.ui.vm.MainViewModel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: MainUiState,
    viewModel: MainViewModel,
    snackbar: SnackbarHostState,
    heroVisible: Boolean,
    onOpen: (String) -> Unit,
    onOpenGames: () -> Unit
) {
    val palette = LocalClubPalette.current
    val syncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    val now = if (heroVisible) viewModel.countdownNow.collectAsStateWithLifecycle().value else state.now
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var showHeader by remember { mutableStateOf(true) }

    LaunchedEffect(listState) {
        var previousPosition = 0
        snapshotFlow { listState.firstVisibleItemIndex * 100_000 + listState.firstVisibleItemScrollOffset }
            .distinctUntilChanged()
            .collect { position ->
                showHeader = position < 32 || position < previousPosition
                previousPosition = position
            }
    }

    Box(Modifier.fillMaxSize()) {
        PullToRefreshBox(isRefreshing = syncing, onRefresh = viewModel::syncNow, modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(bottom = screenContentPadding().calculateBottomPadding()),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                item(key = "header_space") { Spacer(Modifier.height(76.dp)) }
                if (state.articles.isEmpty()) {
                    if (syncing) item { FeedLoadingSkeletons() }
                    else item {
                        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(if (state.settings.lastSyncStatus == SyncStatus.FAILED) "Não foi possível carregar as notícias." else "Nenhuma notícia disponível.", color = palette.textSecondary)
                            Button(onClick = viewModel::syncNow) { Text("Tentar novamente") }
                        }
                    }
                }
                items(state.articles, key = { it.id }) { article ->
                    val transferStage = TransferTracker.classify(article.title + " " + article.summary)
                    if (transferStage != null) TransferQuote(article.title, transferStage.name.replace("AVANCADO", "AVANÇADO")) { onOpen(article.id) }
                    else NewsCard(
                        article = article,
                        onClick = { onOpen(article.id) },
                        onShareError = { viewModel.showMessage("Não há aplicativo disponível para compartilhar.") },
                        onHide = {
                            viewModel.dismissNews(article.id) {
                                scope.launch {
                                    val result = snackbar.showSnackbar(
                                        message = "Notícia ocultada",
                                        actionLabel = "Desfazer",
                                        duration = SnackbarDuration.Short
                                    )
                                    if (result == SnackbarResult.ActionPerformed) viewModel.restoreNews(article.id)
                                }
                            }
                        }
                    )
                }
            }
        }

        AnimatedVisibility(showHeader, Modifier.align(Alignment.TopCenter)) {
            val match = state.heroMatch
            val clockNow = now
            Row(
                Modifier.fillMaxWidth().background(palette.bg.copy(alpha = 0.98f)).padding(horizontal = 16.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(Modifier.size(42.dp).clip(CircleShape).background(palette.surfaceElevated), contentAlignment = Alignment.Center) {
                    androidx.compose.foundation.Image(
                        painter = androidx.compose.ui.res.painterResource(R.drawable.ic_club_mark),
                        contentDescription = stringResource(R.string.app_name),
                        modifier = Modifier.size(28.dp),
                        colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(palette.textPrimary)
                    )
                }
                Surface(
                    onClick = onOpenGames,
                    shape = RoundedCornerShape(17.dp),
                    color = palette.surface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, palette.border),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(match?.let { "VAS x ${opponentCode(it)}" } ?: stringResource(R.string.app_name), Modifier.weight(1f), color = palette.textPrimary, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1)
                        if (match != null) {
                            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    if (isMatchLive(match, clockNow)) Box(Modifier.size(6.dp).background(palette.textSecondary, CircleShape))
                                    Text(if (isMatchLive(match, clockNow)) "AO VIVO" else CountdownFormatter.format(match.kickoffEpochMs, clockNow).orEmpty(), color = palette.textSecondary, style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"), fontWeight = FontWeight.SemiBold, maxLines = 1)
                                }
                                Text(UiFormatters.dateTime(match.kickoffEpochMs), color = palette.textSecondary, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                            }
                        } else {
                            IconButton(onClick = viewModel::syncNow, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Default.Refresh, "Atualizar", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = listState.firstVisibleItemIndex > 1,
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 18.dp, bottom = 82.dp)
        ) {
            SmallFloatingActionButton(
                onClick = { scope.launch { listState.animateScrollToItem(0) } },
                containerColor = palette.surfaceElevated,
                contentColor = palette.textPrimary
            ) {
                Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Voltar ao topo")
            }
        }
    }
}

@Composable
private fun TransferQuote(title: String, status: String, onClick: () -> Unit) {
    val palette = LocalClubPalette.current
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
        Text("MERCADO · $status", color = palette.textSecondary, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        Text(title, Modifier.fillMaxWidth().padding(top = 5.dp).background(palette.surface, RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(12.dp), color = palette.textPrimary, style = MaterialTheme.typography.bodyMedium)
        HorizontalDivider(color = palette.border.copy(alpha = 0.75f), thickness = 0.5.dp)
    }
}

@Composable
private fun TransferTrackerTimeline(topics: List<TransferTracker.Topic>) {
    val palette = LocalClubPalette.current
    Column(Modifier.fillMaxWidth()) {
        Text("Mercado", Modifier.padding(start = 16.dp, top = 12.dp, bottom = 3.dp), color = palette.textSecondary, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        topics.forEach { topic ->
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(topic.player, Modifier.weight(1f), color = palette.textPrimary, maxLines = 1, fontWeight = FontWeight.Medium)
                Text(topic.stage.name, color = palette.textSecondary, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
            }
            HorizontalDivider(color = palette.border.copy(alpha = 0.75f), thickness = 0.5.dp)
        }
    }
}

private fun opponentCode(match: MatchEvent): String = match.opponent.take(3).uppercase()

private fun isMatchLive(match: MatchEvent, now: Long): Boolean =
    now >= match.kickoffEpochMs && now <= match.estimatedEndEpochMs

private fun syncLabel(status: SyncStatus): String = when (status) {
    SyncStatus.SUCCESS -> "Sincronizado"
    SyncStatus.PARTIAL -> "Sincronização parcial"
    SyncStatus.FAILED -> "Falha na sincronização"
    SyncStatus.IDLE -> "Aguardando sincronização"
}
