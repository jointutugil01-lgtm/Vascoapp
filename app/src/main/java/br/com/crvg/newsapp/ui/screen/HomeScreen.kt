package br.com.crvg.newsapp.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.com.crvg.newsapp.domain.model.SyncStatus
import br.com.crvg.newsapp.domain.util.TransferTracker
import br.com.crvg.newsapp.ui.components.FeedHeader
import br.com.crvg.newsapp.ui.components.PhotoRequest
import br.com.crvg.newsapp.ui.components.floatingBarBottomPadding
import br.com.crvg.newsapp.ui.components.FeedHeaderHeight
import br.com.crvg.newsapp.ui.components.FeedLoadingSkeletons
import br.com.crvg.newsapp.ui.components.NewsCard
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
    active: Boolean,
    onOpenPhoto: (PhotoRequest) -> Unit,
    onOpenGames: () -> Unit
) {
    val palette = LocalClubPalette.current
    val syncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var showHeader by remember { mutableStateOf(true) }
    // Um vídeo por vez; sair da aba ou rolar para longe encerra, e voltar mostra a capa de novo.
    var playingId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(active) { if (!active) playingId = null }
    LaunchedEffect(listState) {
        snapshotFlow { playingId?.let { id -> listState.layoutInfo.visibleItemsInfo.any { it.key == id } } }
            .collect { visible -> if (visible == false) playingId = null }
    }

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
                item(key = "header_space") { Spacer(Modifier.height(FeedHeaderHeight + 1.dp)) }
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
                    NewsCard(
                        article = article,
                        loadingFullText = article.id in state.loadingArticles,
                        playing = playingId == article.id,
                        onExpand = { viewModel.expandArticle(article) },
                        onPlay = { playingId = article.id },
                        onOpenPhoto = onOpenPhoto,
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
            FeedHeader(state.heroMatch, state.settings, syncing, state.now, onOpenGames)
        }

        AnimatedVisibility(
            visible = listState.firstVisibleItemIndex > 1,
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 18.dp, bottom = floatingBarBottomPadding())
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
