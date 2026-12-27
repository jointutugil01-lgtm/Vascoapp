package br.com.crvg.newsapp.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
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
                if (state.articles.isNotEmpty() && state.settings.lastSyncStatus in setOf(SyncStatus.FAILED, SyncStatus.PARTIAL) && !syncing) {
                    item(key = "sync_status") {
                        Column(Modifier.fillMaxWidth().background(palette.surface).padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(
                                if (state.settings.lastSyncStatus == SyncStatus.PARTIAL) "Algumas fontes não atualizaram." else "Sem conexão com as fontes.",
                                color = palette.textPrimary, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold
                            )
                            val failedSources = state.sources.filter { it.enabled && it.lastFetchOk == false }
                            failedSources.take(4).forEach { source ->
                                Text("• ${source.name}: ${source.lastError ?: "não respondeu"}", color = palette.textSecondary, style = MaterialTheme.typography.labelSmall, maxLines = 2)
                            }
                            if (failedSources.size > 4) Text("e mais ${failedSources.size - 4} fontes", color = palette.textSecondary, style = MaterialTheme.typography.labelSmall)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                TextButton(onClick = viewModel::syncNow) { Text("Tentar fontes novamente") }
                            }
                        }
                    }
                }
                items(state.articles, key = { it.id }) { article ->
                    val transferStage = TransferTracker.classify(article.title + " " + article.summary)
                    NewsCard(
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
                        },
                        transferStatus = transferStage?.name?.replace("AVANCADO", "AVANÇADO")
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
                Column(Modifier.widthIn(max = 92.dp)) {
                    Text(stringResource(R.string.app_name), color = palette.textPrimary, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1)
                    Text(
                        if (state.settings.lastSyncEpochMs > 0L) "Atualizado ${UiFormatters.relative(state.settings.lastSyncEpochMs, clockNow)}" else "Aguardando notícias",
                        color = palette.textSecondary, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                }
                Surface(
                    onClick = onOpenGames,
                    shape = RoundedCornerShape(17.dp),
                    color = palette.surface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, palette.border),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            match?.let { "VAS × ${opponentCode(it)}" } ?: "Próximo jogo",
                            Modifier.fillMaxWidth(), color = palette.textPrimary,
                            style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold,
                            maxLines = 1, softWrap = false,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                        if (match != null) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    if (isMatchLive(match, clockNow)) Box(Modifier.size(6.dp).background(palette.accent, CircleShape))
                                    Text(
                                        if (isMatchLive(match, clockNow)) "AO VIVO" else CountdownFormatter.format(match.kickoffEpochMs, clockNow) ?: "AGENDA LOCAL",
                                        color = palette.textSecondary, style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"), fontWeight = FontWeight.SemiBold, maxLines = 1,
                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                    )
                                }
                                Text(UiFormatters.postDateTime(match.kickoffEpochMs), color = palette.textSecondary, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                            }
                        } else {
                            IconButton(onClick = viewModel::syncNow, modifier = Modifier.align(Alignment.End).size(24.dp)) {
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

private fun opponentCode(match: MatchEvent): String = match.opponent.take(3).uppercase()

private fun isMatchLive(match: MatchEvent, now: Long): Boolean =
    match.scoreSummary != null && now >= match.kickoffEpochMs && now <= match.estimatedEndEpochMs

private fun syncLabel(status: SyncStatus): String = when (status) {
    SyncStatus.SUCCESS -> "Sincronizado"
    SyncStatus.PARTIAL -> "Sincronização parcial"
    SyncStatus.FAILED -> "Falha na sincronização"
    SyncStatus.IDLE -> "Aguardando sincronização"
}
