package br.com.crvg.newsapp.di

import android.content.Context
import br.com.crvg.newsapp.data.local.ClubNewsDatabase
import br.com.crvg.newsapp.data.local.FeedMemoryCache
import br.com.crvg.newsapp.data.remote.OfflineReaderExtractor
import br.com.crvg.newsapp.data.remote.RssFetcher
import br.com.crvg.newsapp.data.repository.MatchRepository
import br.com.crvg.newsapp.data.repository.NewsProcessor
import br.com.crvg.newsapp.data.repository.NewsRepository
import br.com.crvg.newsapp.data.repository.SettingsRepository
import br.com.crvg.newsapp.data.repository.SourceRepository
import br.com.crvg.newsapp.domain.filter.MutedKeywordsFilter
import br.com.crvg.newsapp.worker.AdaptiveSyncScheduler
import br.com.crvg.newsapp.worker.NotificationHelper
import br.com.crvg.newsapp.worker.MatchAlertDispatcher
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val database by lazy { ClubNewsDatabase.getInstance(appContext) }
    val client by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()
    }
    val cache by lazy { FeedMemoryCache(database) }
    val mutedFilter by lazy { MutedKeywordsFilter() }
    val rssFetcher by lazy { RssFetcher(client) }
    val extractor by lazy { OfflineReaderExtractor(client) }
    val processor by lazy { NewsProcessor(mutedFilter) }
    val news by lazy { NewsRepository(database, cache, extractor) }
    val matches by lazy { MatchRepository(database) }
    val sources by lazy { SourceRepository(database) }
    val settings by lazy { SettingsRepository(database) }
    val notifications by lazy { NotificationHelper(appContext) }
    val matchAlerts by lazy { MatchAlertDispatcher(matches, settings, notifications) }
    val scheduler by lazy { AdaptiveSyncScheduler(appContext, matches) }
}
