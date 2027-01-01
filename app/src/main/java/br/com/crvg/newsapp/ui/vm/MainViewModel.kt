package br.com.crvg.newsapp.ui.vm

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import br.com.crvg.newsapp.data.repository.AppUpdate
import br.com.crvg.newsapp.di.AppContainer
import br.com.crvg.newsapp.domain.model.AppSettings
import br.com.crvg.newsapp.domain.model.MatchEvent
import br.com.crvg.newsapp.domain.model.NewsArticle
import br.com.crvg.newsapp.domain.model.NewsCategory
import br.com.crvg.newsapp.domain.model.NewsSource
import br.com.crvg.newsapp.domain.model.OpenRequest
import br.com.crvg.newsapp.domain.model.SyncStatus
import br.com.crvg.newsapp.domain.model.ThemePreset
import br.com.crvg.newsapp.domain.util.NewsFeedRanking
import br.com.crvg.newsapp.domain.util.TransferStory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MainUiState(
    val articles: List<NewsArticle> = emptyList(),
    val upcoming: List<MatchEvent> = emptyList(),
    val heroMatch: MatchEvent? = null,
    val results: List<MatchEvent> = emptyList(),
    val stories: List<TransferStory> = emptyList(),
    val sources: List<NewsSource> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val now: Long = System.currentTimeMillis(),
    val loadingArticles: Set<String> = emptySet(),
    val message: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(private val container: AppContainer) : ViewModel() {
    private val loadingArticles = MutableStateFlow<Set<String>>(emptySet())
    private val messages = MutableStateFlow<String?>(null)
    private val ticks = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(60_000)
        }
    }
    private val upcoming = ticks.flatMapLatest { now ->
        container.matches.upcoming(now).map { now to it }
    }
    private val matches = combine(upcoming, ticks.flatMapLatest { container.matches.recentResults(it) }) { next, results ->
        Triple(next.first, next.second, results)
    }
    private val hero = ticks.flatMapLatest { container.matches.hero(it) }
    private val base = combine(
        container.news.feed(), matches, container.sources.all(), container.settings.observe(), hero
    ) { articles, games, sources, settings, heroMatch ->
        MainUiState(
            articles = NewsFeedRanking.sort(articles, games.first),
            upcoming = games.second,
            heroMatch = heroMatch,
            results = games.third,
            stories = TransferStory.findAll(articles, games.first),
            sources = sources,
            settings = settings,
            now = games.first
        )
    }
    val uiState = combine(base, loadingArticles, messages) { state, loading, message ->
        state.copy(loadingArticles = loading, message = message)
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MainUiState())

    /** "Ler mais": marca como lida e busca o texto completo, se ainda não estiver salvo. */
    fun expandArticle(article: NewsArticle) {
        val load = !article.isVideo && article.fullContent == null && article.id !in loadingArticles.value
        if (load) loadingArticles.update { it + article.id }
        viewModelScope.launch {
            try {
                container.news.markAsRead(article.id)
                if (load) container.news.fetchAndCacheArticleContent(article.id)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // O resumo e o botão para a matéria original continuam na tela.
            } finally {
                if (load) loadingArticles.update { it - article.id }
            }
        }
    }

    val tables = container.games.tables
    val paths = container.games.paths

    val update = container.updates.available
    val updateBanner = container.updates.banner.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    fun dismissUpdate(update: AppUpdate) = container.updates.dismiss(update)

    /** Pedido em Ajustes para rever a apresentação. */
    private val _introRequested = MutableStateFlow(false)
    val introRequested = _introRequested.asStateFlow()
    fun replayIntro(show: Boolean) { _introRequested.value = show }

    /** Confetes de teste, pedidos em Ajustes. */
    private val _testParty = MutableStateFlow(false)
    val testParty = _testParty.asStateFlow()
    fun testParty(show: Boolean) { _testParty.value = show }

    /** Vitória recente ainda sem festa; cada uma só sai daqui uma vez. */
    fun takeVictory(state: MainUiState): MatchEvent? = container.celebrations.take(state.results, state.now)

    val isSyncing = container.scheduler.observeSyncRunning()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    fun dismissNews(id: String, onDismissed: () -> Unit = {}) =
        action(onDismissed) { container.news.dismissNews(id) }

    fun restoreNews(id: String) = action { container.news.restoreNews(id) }

    fun setTheme(preset: ThemePreset) = action { container.settings.setThemePreset(preset) }
    fun setNotification(category: NewsCategory, enabled: Boolean) =
        action { container.settings.setCategoryNotification(category, enabled) }

    fun setQuietEnabled(enabled: Boolean) = action { container.settings.setQuietEnabled(enabled) }
    fun setQuietStart(minute: Int) = action { container.settings.setQuietStart(minute) }
    fun setQuietEnd(minute: Int) = action { container.settings.setQuietEnd(minute) }
    fun setSourceEnabled(id: String, enabled: Boolean) = action { container.sources.setEnabled(id, enabled) }

    /** Puxar a tela sem internet não pode parecer que nada aconteceu. */
    fun syncNow() {
        if (!container.isOnline()) messages.value = "Sem internet. As notícias salvas continuam aqui."
        container.scheduler.triggerImmediateSync()
    }

    /** Chamado ao abrir o app ou voltar para ele. A sincronização de notícias também baixa os jogos. */
    fun refreshIfStale() {
        viewModelScope.launch { container.updates.check() }
        viewModelScope.launch {
            try {
                container.resultAlerts.markAllSeen()
                val settings = container.settings.get()
                val lastGoodSync = if (settings.lastSyncStatus == SyncStatus.FAILED) 0L else settings.lastSyncEpochMs
                if (container.scheduler.syncIfStale(lastGoodSync)) return@launch
                if (container.games.refresh()) container.matchAlarms.scheduleUpcoming()
                container.resultAlerts.markAllSeen()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("MainViewModel", "Falha ao atualizar ao abrir", e)
            }
        }
    }

    private val _openRequest = MutableStateFlow<OpenRequest?>(null)
    val openRequest = _openRequest.asStateFlow()
    fun open(request: OpenRequest) { _openRequest.value = request }
    fun openRequestDone(request: OpenRequest) { _openRequest.compareAndSet(request, null) }

    fun showMessage(message: String) { messages.value = message }

    fun consumeMessage(message: String) {
        messages.compareAndSet(message, null)
    }

    private fun action(onSuccess: () -> Unit = {}, block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
                onSuccess()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                messages.value = "Não foi possível concluir a ação. Confira os dados e tente novamente."
            }
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(MainViewModel::class.java))
            return MainViewModel(container) as T
        }
    }
}
