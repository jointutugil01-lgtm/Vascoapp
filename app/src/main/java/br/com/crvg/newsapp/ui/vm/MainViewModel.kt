package br.com.crvg.newsapp.ui.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import br.com.crvg.newsapp.di.AppContainer
import br.com.crvg.newsapp.domain.model.AppSettings
import br.com.crvg.newsapp.domain.model.MatchEvent
import br.com.crvg.newsapp.domain.model.NewsArticle
import br.com.crvg.newsapp.domain.model.NewsCategory
import br.com.crvg.newsapp.domain.model.NewsSource
import br.com.crvg.newsapp.domain.model.ThemePreset
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MainUiState(
    val articles: List<NewsArticle> = emptyList(),
    val upcoming: List<MatchEvent> = emptyList(),
    val heroMatch: MatchEvent? = null,
    val results: List<MatchEvent> = emptyList(),
    val sources: List<NewsSource> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val selectedCategory: NewsCategory? = null,
    val unreadCounts: Map<NewsCategory, Int> = emptyMap(),
    val categoryCounts: Map<NewsCategory, Int> = emptyMap(),
    val now: Long = System.currentTimeMillis(),
    val loadingArticleId: String? = null,
    val message: String? = null
) {
    val visibleArticles: List<NewsArticle>
        get() = selectedCategory?.let { category -> articles.filter { it.category == category } } ?: articles
}

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(private val container: AppContainer) : ViewModel() {
    private val selection = MutableStateFlow<NewsCategory?>(null)
    private val loadingArticle = MutableStateFlow<String?>(null)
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
    val countdownNow = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(1_000)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(stopTimeoutMillis = 0), System.currentTimeMillis())
    private val base = combine(
        container.news.feed(), matches, container.sources.all(), container.settings.observe(), hero
    ) { articles, games, sources, settings, heroMatch ->
        MainUiState(
            articles = articles,
            upcoming = games.second,
            heroMatch = heroMatch,
            results = games.third,
            sources = sources,
            settings = settings,
            unreadCounts = articles.filterNot { it.isRead }.groupingBy { it.category }.eachCount(),
            categoryCounts = articles.groupingBy { it.category }.eachCount(),
            now = games.first
        )
    }
    val uiState = combine(base, selection, loadingArticle, messages) { state, selected, loading, message ->
        state.copy(selectedCategory = selected, loadingArticleId = loading, message = message)
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MainUiState())

    fun selectCategory(category: NewsCategory) {
        selection.value = if (selection.value == category) null else category
    }

    fun article(id: String): Flow<NewsArticle?> = container.news.article(id)

    fun openArticle(id: String, onReady: () -> Unit) = action(onReady) {
        checkNotNull(container.news.markAsRead(id))
    }

    fun loadFullArticle(id: String) {
        if (loadingArticle.value != null) return
        loadingArticle.value = id
        viewModelScope.launch {
            try {
                container.news.fetchAndCacheArticleContent(id)
                if (container.news.article(id).first()?.fullContent == null) {
                    messages.value = "Matéria completa indisponível. O resumo continua disponível."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                messages.value = "Não foi possível carregar a matéria."
            } finally {
                loadingArticle.value = null
            }
        }
    }

    val isSyncing = container.scheduler.observeSyncRunning()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    fun dismissNews(id: String, onDismissed: () -> Unit = {}) =
        action(onDismissed) { container.news.dismissNews(id) }

    fun restoreNews(id: String) = action { container.news.restoreNews(id) }

    fun getUnreadSince(epochMs: Long): Flow<List<NewsArticle>> = container.news.getUnreadSince(epochMs)

    fun setTheme(preset: ThemePreset) = action { container.settings.setThemePreset(preset) }
    fun setSubtleSoundsEnabled(enabled: Boolean) = action { container.settings.setSubtleSoundsEnabled(enabled) }

    fun setNotification(category: NewsCategory, enabled: Boolean) =
        action { container.settings.setCategoryNotification(category, enabled) }

    fun setQuietEnabled(enabled: Boolean) = action { container.settings.setQuietEnabled(enabled) }
    fun setQuietStart(minute: Int) = action { container.settings.setQuietStart(minute) }
    fun setQuietEnd(minute: Int) = action { container.settings.setQuietEnd(minute) }
    fun syncNow() {
        container.scheduler.triggerImmediateSync()
        messages.value = "Sincronização solicitada."
    }

    fun clearCache() = action({ messages.value = "Cache local limpo." }) { container.news.clearCache() }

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
