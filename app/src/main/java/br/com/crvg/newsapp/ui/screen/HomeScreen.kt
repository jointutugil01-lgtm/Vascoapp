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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.com.crvg.newsapp.domain.model.OpenRequest
import br.com.crvg.newsapp.domain.model.SyncStatus
import br.com.crvg.newsapp.domain.util.DecisiveDay
import br.com.crvg.newsapp.ui.components.FeedHeader
import br.com.crvg.newsapp.ui.components.PhotoRequest
import br.com.crvg.newsapp.ui.components.floatingBarBottomPadding
import br.com.crvg.newsapp.ui.components.FeedHeaderHeight
import br.com.crvg.newsapp.ui.components.FeedLoadingSkeletons
import br.com.crvg.newsapp.ui.components.MatchDayCard
import br.com.crvg.newsapp.ui.components.NewsItem
import br.com.crvg.newsapp.ui.components.ShareActions
import br.com.crvg.newsapp.ui.components.TransferStoryCard
import br.com.crvg.newsapp.ui.components.UpdateBanner
import br.com.crvg.newsapp.ui.components.VictoryPost
import br.com.crvg.newsapp.ui.components.rememberPlayingVideo
import br.com.crvg.newsapp.ui.components.screenContentPadding
import br.com.crvg.newsapp.ui.theme.LocalClubPalette
import br.com.crvg.newsapp.ui.vm.MainUiState
import br.com.crvg.newsapp.ui.vm.MainViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

private const val FRESH_STORY_MS = 12L * 60 * 60 * 1000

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
    val context = LocalContext.current
    // Com letra grande no Android o topo fica mais alto; a lista começa sempre depois dele.
    var headerPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    var showHeader by remember { mutableStateOf(true) }
    val playing = rememberPlayingVideo(listState)
    val update by viewModel.updateBanner.collectAsStateWithLifecycle()
    val today = state.heroMatch?.takeIf { DecisiveDay.isToday(it, state.now) }
    // Antes das notícias: o espaço do topo, a vitória, a versão nova e o jogo do dia.
    val victory = DecisiveDay.freshVictory(state.results, state.heroMatch, state.now)
    val leading = 1 + (if (victory != null) 1 else 0) + (if (update != null) 1 else 0) + (if (today != null) 1 else 0)
    // A negociação entra como 2ª postagem quando acabou de andar e como 3ª no resto do tempo.
    val stories = state.stories.takeIf { state.articles.isNotEmpty() }.orEmpty()
    val storyIndex = if (stories.isEmpty()) Int.MAX_VALUE else minOf(if (state.now - stories.first().updatedAt < FRESH_STORY_MS) 1 else 2, state.articles.size)

    // Veio de um aviso: mostra a notícia já aberta, logo abaixo do topo.
    val request by viewModel.openRequest.collectAsStateWithLifecycle()
    var openedId by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(request, state.articles) {
        val target = request as? OpenRequest.Article ?: return@LaunchedEffect
        val index = state.articles.indexOfFirst { it.id == target.id }
        if (index >= 0) {
            openedId = target.id
            listState.scrollToItem(leading + index + (if (index >= storyIndex) 1 else 0), -maxOf(headerPx, with(density) { FeedHeaderHeight.roundToPx() }))
        } else delay(5_000) // A lista pode estar chegando; se a notícia já saiu do feed, desiste.
        viewModel.openRequestDone(target)
    }

    // Com o cartão do jogo à vista, a pílula do topo repetiria a mesma coisa.
    val showPill by remember(today == null, leading) { derivedStateOf { today == null || listState.firstVisibleItemIndex >= leading } }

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
                item(key = "header_space") { Spacer(Modifier.height(maxOf(FeedHeaderHeight + 1.dp, with(density) { headerPx.toDp() }))) }
                if (victory != null) item(key = "victory") { VictoryPost(victory, onOpenGames) }
                update?.let { new ->
                    item(key = "update") {
                        UpdateBanner(new.version, onDownload = { ShareActions.openOriginal(context, new.url) }, onDismiss = { viewModel.dismissUpdate(new) },
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp))
                    }
                }
                if (today != null) item(key = "match_day") {
                    MatchDayCard(today, state.now, onOpenGames, Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp))
                }
                if (state.articles.isEmpty()) {
                    if (syncing) item { FeedLoadingSkeletons() }
                    else item {
                        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(if (state.settings.lastSyncStatus == SyncStatus.FAILED) "Não foi possível carregar as notícias." else "Nenhuma notícia disponível.", color = palette.textSecondary)
                            Button(onClick = viewModel::syncNow) { Text("Tentar novamente") }
                        }
                    }
                }
                fun news(from: Int, to: Int) = items(state.articles.subList(from, to), key = { it.id }) { article ->
                    NewsItem(article, article.id in state.loadingArticles, viewModel, snackbar, scope, playing, active, onOpenPhoto,
                        startExpanded = openedId == article.id, onExpand = { openedId = null })
                }
                val split = minOf(storyIndex, state.articles.size)
                news(0, split)
                if (stories.isNotEmpty()) item(key = "transfer_story") {
                    TransferStoryCard(stories, onOpen = { viewModel.open(OpenRequest.Article(it.id)) })
                }
                news(split, state.articles.size)
            }
        }

        AnimatedVisibility(showHeader, Modifier.align(Alignment.TopCenter)) {
            Box(Modifier.onSizeChanged { headerPx = it.height }) { FeedHeader(state.heroMatch.takeIf { showPill }, state.settings, syncing, state.now, onOpenGames) }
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
