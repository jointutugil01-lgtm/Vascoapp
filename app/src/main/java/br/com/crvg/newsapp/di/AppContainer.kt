package br.com.crvg.newsapp.di

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import br.com.crvg.newsapp.data.local.ClubNewsDatabase
import br.com.crvg.newsapp.data.remote.OfflineReaderExtractor
import br.com.crvg.newsapp.data.remote.RssFetcher
import br.com.crvg.newsapp.data.repository.CelebrationRepository
import br.com.crvg.newsapp.data.repository.GameRepository
import br.com.crvg.newsapp.data.repository.MatchRepository
import br.com.crvg.newsapp.data.repository.NewsProcessor
import br.com.crvg.newsapp.data.repository.NewsRepository
import br.com.crvg.newsapp.data.repository.RemoteImageRepository
import br.com.crvg.newsapp.data.repository.SettingsRepository
import br.com.crvg.newsapp.data.repository.SourceRepository
import br.com.crvg.newsapp.data.repository.UpdateRepository
import br.com.crvg.newsapp.domain.filter.MutedKeywordsFilter
import br.com.crvg.newsapp.worker.AdaptiveSyncScheduler
import br.com.crvg.newsapp.worker.NewsAlertDispatcher
import br.com.crvg.newsapp.worker.NotificationHelper
import br.com.crvg.newsapp.worker.MatchAlarmScheduler
import br.com.crvg.newsapp.worker.MatchAlertDispatcher
import br.com.crvg.newsapp.worker.ResultAlertDispatcher
import okhttp3.Cache
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val database by lazy { ClubNewsDatabase.getInstance(appContext) }
    val client by lazy {
        OkHttpClient.Builder().connectTimeout(15, TimeUnit.SECONDS).readTimeout(20, TimeUnit.SECONDS)
            .cache(Cache(appContext.cacheDir.resolve("http_cache"), 48L * 1024 * 1024))
            .addInterceptor { chain ->
                // Sem AVIF: aparelhos antes do Android 12 não abrem esse formato.
                // Só completa o que falta: cada chamada pode definir os próprios cabeçalhos.
                val original = chain.request()
                val request = original.newBuilder().apply {
                    fun default(name: String, value: String) { if (original.header(name) == null) header(name, value) }
                    default("User-Agent", RssFetcher.BROWSER_USER_AGENT)
                    default("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,image/webp,*/*;q=0.8")
                    default("Accept-Language", "pt-BR,pt;q=0.9,en-US;q=0.8,en;q=0.7")
                }.build()
                chain.proceed(request)
            }.build()
    }
    fun isOnline(): Boolean = appContext.getSystemService(ConnectivityManager::class.java)?.run {
        getNetworkCapabilities(activeNetwork)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    } ?: false
    val mutedFilter by lazy { MutedKeywordsFilter() }
    val rssFetcher by lazy { RssFetcher(client) }
    val extractor by lazy { OfflineReaderExtractor(client) }
    val processor by lazy { NewsProcessor(mutedFilter) }
    val news by lazy { NewsRepository(database, extractor) }
    val matches by lazy { MatchRepository(database) }
    val games by lazy { GameRepository(appContext, matches, client) }
    val remoteImages by lazy { RemoteImageRepository(appContext, client) }
    val sources by lazy { SourceRepository(database) }
    val settings by lazy { SettingsRepository(database) }
    val notifications by lazy { NotificationHelper(appContext) }
    val newsAlerts by lazy { NewsAlertDispatcher(appContext, settings, notifications) }
    val resultAlerts by lazy { ResultAlertDispatcher(appContext, matches, settings, notifications) }
    val celebrations by lazy { CelebrationRepository(appContext) }
    val updates by lazy { UpdateRepository(appContext, client) }
    val matchAlerts by lazy { MatchAlertDispatcher(matches, settings, notifications) }
    val matchAlarms by lazy { MatchAlarmScheduler(appContext, matches) }
    val scheduler by lazy { AdaptiveSyncScheduler(appContext, matches) }
}
