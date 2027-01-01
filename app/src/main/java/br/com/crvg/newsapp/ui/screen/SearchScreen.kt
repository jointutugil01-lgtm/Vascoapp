package br.com.crvg.newsapp.ui.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import br.com.crvg.newsapp.domain.model.NewsArticle
import br.com.crvg.newsapp.domain.util.NewsSearch
import br.com.crvg.newsapp.ui.components.NewsItem
import br.com.crvg.newsapp.ui.components.PhotoRequest
import br.com.crvg.newsapp.ui.components.floatingBarBottomPadding
import br.com.crvg.newsapp.ui.components.rememberPlayingVideo
import br.com.crvg.newsapp.ui.theme.LocalClubPalette
import br.com.crvg.newsapp.ui.vm.MainUiState
import br.com.crvg.newsapp.ui.vm.MainViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
fun SearchScreen(state: MainUiState, viewModel: MainViewModel, snackbar: SnackbarHostState, active: Boolean, onOpenPhoto: (PhotoRequest) -> Unit) {
    val p = LocalClubPalette.current
    val focus = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val playing = rememberPlayingVideo(listState)
    val search = remember { NewsSearch() }
    var query by rememberSaveable { mutableStateOf("") }
    // Nulo enquanto não há busca; lista vazia é busca sem resultado.
    var results by remember { mutableStateOf<List<NewsArticle>?>(null) }
    val searching = query.count { it.isLetterOrDigit() } >= NewsSearch.MIN_LETTERS

    LaunchedEffect(active) { if (!active) focus.clearFocus() }
    LaunchedEffect(query) { if (listState.firstVisibleItemIndex > 0) listState.scrollToItem(0) }
    LaunchedEffect(query, state.articles) {
        if (!searching) { results = null; return@LaunchedEffect }
        delay(150)
        results = withContext(Dispatchers.Default) { search.find(state.articles, query) }
    }

    Column(Modifier.fillMaxSize().imePadding()) {
        OutlinedTextField(
            value = query, onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp).testTag("search-field"),
            placeholder = { Text("Buscar nas notícias", maxLines = 1) },
            leadingIcon = { Icon(Icons.Default.Search, null) },
            trailingIcon = { if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Default.Close, "Limpar a busca") } },
            singleLine = true, shape = CircleShape,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
            colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = p.surfaceElevated, unfocusedContainerColor = p.surfaceElevated,
                unfocusedBorderColor = p.border, focusedBorderColor = p.textSecondary, cursorColor = p.accent,
                focusedPlaceholderColor = p.textSecondary, unfocusedPlaceholderColor = p.textSecondary,
                focusedLeadingIconColor = p.textSecondary, unfocusedLeadingIconColor = p.textSecondary)
        )
        HorizontalDivider(color = p.border, thickness = 0.5.dp)
        val found = results
        LazyColumn(Modifier.weight(1f), state = listState, contentPadding = PaddingValues(bottom = floatingBarBottomPadding())) {
            when {
                !searching -> item { Hint("O que você procura?", "Jogador, adversário, competição ou fonte. A busca olha o título e o texto das notícias dos últimos 14 dias.") }
                found == null -> Unit
                found.isEmpty() -> item { Hint("Nada encontrado", "Nenhuma notícia guardada fala de “${query.trim()}”. Tente só o sobrenome ou uma palavra mais curta.") }
                else -> {
                    item(key = "count") {
                        Text(if (found.size == 1) "1 notícia" else "${found.size} notícias", Modifier.padding(start = 16.dp, top = 12.dp), color = p.textSecondary,
                            style = MaterialTheme.typography.labelMedium)
                    }
                    items(found, key = { it.id }) { article ->
                        NewsItem(article, article.id in state.loadingArticles, viewModel, snackbar, scope, playing, active, onOpenPhoto)
                    }
                }
            }
        }
    }
}

@Composable
private fun Hint(title: String, message: String) {
    val p = LocalClubPalette.current
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 24.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, color = p.textPrimary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(message, color = p.textSecondary, style = MaterialTheme.typography.bodyMedium)
    }
}
