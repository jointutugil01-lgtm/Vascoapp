package br.com.crvg.newsapp.ui.components

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.*
import br.com.crvg.newsapp.domain.filter.HumorClassifier
import br.com.crvg.newsapp.domain.model.NewsArticle
import br.com.crvg.newsapp.domain.util.TransferTracker
import br.com.crvg.newsapp.ui.vm.MainViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Qual vídeo está tocando na lista. Só um por vez, e rolar para longe encerra; o ponto em que parou fica guardado. */
@Composable
fun rememberPlayingVideo(listState: LazyListState): MutableState<String?> {
    val playing = remember { mutableStateOf<String?>(null) }
    LaunchedEffect(listState) {
        snapshotFlow { playing.value?.let { id -> listState.layoutInfo.visibleItemsInfo.any { it.key == id } } }
            .collect { visible -> if (visible == false) playing.value = null }
    }
    return playing
}

/** O cartão de notícia ligado às ações do app, igual no feed e na busca. */
@Composable
fun NewsItem(
    article: NewsArticle, loading: Boolean, viewModel: MainViewModel, snackbar: SnackbarHostState, scope: CoroutineScope,
    playing: MutableState<String?>, active: Boolean, onOpenPhoto: (PhotoRequest) -> Unit,
    startExpanded: Boolean = false, onExpand: () -> Unit = {}
) {
    val humor = remember(article.title) { HumorClassifier.isHumor(article) }
    val stage = remember(article.title, article.summary) { TransferTracker.classify(article.title + " " + article.summary) }
    NewsCard(
        article = article,
        loadingFullText = loading,
        playing = playing.value == article.id,
        onExpand = { onExpand(); viewModel.expandArticle(article) },
        onPlay = { playing.value = article.id },
        onOpenPhoto = onOpenPhoto,
        onShareError = { viewModel.showMessage("Não há aplicativo disponível para compartilhar.") },
        onHide = {
            viewModel.dismissNews(article.id) {
                scope.launch {
                    val result = snackbar.showSnackbar("Notícia ocultada", "Desfazer", duration = SnackbarDuration.Short)
                    if (result == SnackbarResult.ActionPerformed) viewModel.restoreNews(article.id)
                }
            }
        },
        stage = stage,
        humor = humor,
        startExpanded = startExpanded,
        active = active
    )
}
