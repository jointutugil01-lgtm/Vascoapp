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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import br.com.crvg.newsapp.data.repository.SearchHistory
import br.com.crvg.newsapp.domain.util.NewsSearch
import br.com.crvg.newsapp.domain.util.SearchResult
import br.com.crvg.newsapp.ui.components.MatchCard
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
    val context = LocalContext.current
    val history = remember { SearchHistory(context) }
    var recent by remember { mutableStateOf(history.all()) }
    var query by rememberSaveable { mutableStateOf("") }
    // Nulo enquanto não há resposta; lista vazia é busca sem resultado.
    var results by remember { mutableStateOf<SearchResult?>(null) }
    val searching = NewsSearch.isSearchable(query)
    val trending = remember(state.articles) { NewsSearch.trending(state.articles, state.now) }
    fun saveRecent() { if (searching && results?.articles?.isNotEmpty() == true) recent = history.add(query) }

    LaunchedEffect(active) { if (!active) { focus.clearFocus(); saveRecent() } }
    LaunchedEffect(query) { if (listState.firstVisibleItemIndex > 0) listState.scrollToItem(0) }
    LaunchedEffect(query, state.articles, state.upcoming, state.results) {
        if (!searching) { results = null; return@LaunchedEffect }
        delay(150)
        results = withContext(Dispatchers.Default) { search.find(state.articles, query, state.now, state.upcoming, state.results) }
    }

    Column(Modifier.fillMaxSize().imePadding()) {
        OutlinedTextField(
            value = query, onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp).testTag("search-field"),
            placeholder = { Text("Busque ou pergunte", maxLines = 1) },
            leadingIcon = { Icon(Icons.Default.Search, null) },
            trailingIcon = { if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Default.Close, "Limpar a busca") } },
            singleLine = true, shape = CircleShape,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focus.clearFocus(); saveRecent() }),
            colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = p.surfaceElevated, unfocusedContainerColor = p.surfaceElevated,
                unfocusedBorderColor = p.border, focusedBorderColor = p.textSecondary, cursorColor = p.accent,
                focusedPlaceholderColor = p.textSecondary, unfocusedPlaceholderColor = p.textSecondary,
                focusedLeadingIconColor = p.textSecondary, unfocusedLeadingIconColor = p.textSecondary)
        )
        HorizontalDivider(color = p.border, thickness = 0.5.dp)
        val found = results
        LazyColumn(Modifier.weight(1f), state = listState, contentPadding = PaddingValues(bottom = floatingBarBottomPadding())) {
            when {
                !searching -> {
                    if (recent.isNotEmpty()) item {
                        Suggestions("Buscas recentes", recent, onClear = { history.clear(); recent = emptyList() }) { query = it }
                    }
                    if (trending.isNotEmpty()) item { Suggestions("Em alta", trending) { query = it } }
                    item { Suggestions("Atalhos", shortcuts) { query = it } }
                    item { Hint("Pode perguntar do seu jeito", "“Quem sai”, “vídeos de ontem”, “próximo jogo” ou só um sobrenome, mesmo com erro de digitação. Vale para as notícias dos últimos 14 dias.") }
                }
                found == null -> Unit
                found.articles.isEmpty() && found.games.isEmpty() ->
                    item { Hint("Nada encontrado", "Nenhuma notícia guardada fala de “${query.trim()}”. Tente só o sobrenome ou um dos atalhos.") }
                else -> {
                    items(found.games, key = { "game:" + it.id }) { match ->
                        MatchCard(match, Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp), finished = match.scoreSummary != null, now = state.now)
                    }
                    if (found.articles.isNotEmpty()) item(key = "count") { Summary(found) }
                    items(found.articles, key = { it.id }) { article ->
                        NewsItem(article, article.id in state.loadingArticles, viewModel, snackbar, scope, playing, active, onOpenPhoto)
                    }
                }
            }
        }
    }
}

private val shortcuts = listOf("Quem chega", "Quem sai", "Renovações", "Hoje", "Vídeos", "Próximo jogo", "Base")

/** Diz como a busca foi entendida, para a pessoa confiar no que está vendo. */
@Composable
private fun Summary(found: SearchResult) {
    val p = LocalClubPalette.current
    Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        val count = if (found.articles.size == 1) "1 notícia" else "${found.articles.size} notícias"
        Text((listOf(count) + found.understood).joinToString(" · "), Modifier.testTag("search-summary"), color = p.textSecondary, style = MaterialTheme.typography.labelMedium)
        found.corrected?.let { Text("Mostrando resultados para “$it”", color = p.textPrimary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold) }
        if (!found.exact) Text("Nenhuma notícia tem tudo isso. Estas são as mais parecidas.", color = p.textPrimary, style = MaterialTheme.typography.bodyMedium)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Suggestions(title: String, options: List<String>, onClear: (() -> Unit)? = null, onPick: (String) -> Unit) {
    val p = LocalClubPalette.current
    Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 40.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(title, Modifier.weight(1f), color = p.textPrimary, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            if (onClear != null) TextButton(onClick = onClear) { Text("Limpar", color = p.textSecondary) }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { option ->
                SuggestionChip(onClick = { onPick(option) }, label = { Text(option, maxLines = 1) }, shape = CircleShape,
                    colors = SuggestionChipDefaults.suggestionChipColors(labelColor = p.textPrimary))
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
