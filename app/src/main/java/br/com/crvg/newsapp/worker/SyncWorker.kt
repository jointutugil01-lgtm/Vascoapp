package br.com.crvg.newsapp.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import br.com.crvg.newsapp.di.ClubNewsApplication
import br.com.crvg.newsapp.domain.model.SyncStatus
import br.com.crvg.newsapp.data.remote.FeedFetchResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

class SyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    private val container get() = (applicationContext as ClubNewsApplication).container

    override suspend fun doWork(): Result {
        val lane = inputData.getString(AdaptiveSyncScheduler.KEY_LANE)
        var succeeded = true
        try {
            syncMutex.withLock { sync() }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            succeeded = false
            try {
                container.settings.recordSync(System.currentTimeMillis(), SyncStatus.FAILED, e.message ?: "Falha na sincronização")
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Exception) {
                // The database may itself be unavailable.
            }
        }
        try {
            container.scheduler.scheduleNext(lane)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            container.scheduler.scheduleFallback(lane)
        }
        return if (succeeded) Result.success() else Result.failure()
    }

    private suspend fun sync() {
        val started = System.currentTimeMillis()
        container.settings.setSyncMode(container.scheduler.modeForNow(started))
        val settings = container.settings.get()
        val sources = container.sources.enabled()
        val networkLimit = Semaphore(4)
        val results = coroutineScope {
            sources.map { source ->
                async(Dispatchers.IO) { networkLimit.withPermit { container.rssFetcher.fetch(source) } }
            }.awaitAll()
        }
        val fetchedAt = System.currentTimeMillis()
        for (result in results) {
            container.sources.recordFetch(result.source.id, fetchedAt, result is FeedFetchResult.Success)
        }
        val successes = results.filterIsInstance<FeedFetchResult.Success>()
        val failures = results.filterIsInstance<FeedFetchResult.Failure>()
        val existing = container.news.recentSince(fetchedAt - TimeUnit.DAYS.toMillis(7))
        val prepared = withContext(Dispatchers.Default) {
            container.processor.prepare(successes, existing, settings.mutedKeywords, fetchedAt)
        }
        for ((id, badge) in prepared.reliabilityUpdates) container.news.updateReliability(id, badge)
        val inserted = mutableListOf<br.com.crvg.newsapp.domain.model.NewsArticle>()
        for (article in prepared.newArticles) {
            if (container.news.insertNew(article)) inserted.add(article)
        }

        val status = when {
            sources.isEmpty() || successes.isEmpty() -> SyncStatus.FAILED
            failures.isNotEmpty() -> SyncStatus.PARTIAL
            else -> SyncStatus.SUCCESS
        }
        val error = when {
            sources.isEmpty() -> "Nenhuma fonte RSS ativa."
            failures.isNotEmpty() -> failures.joinToString("; ") { it.source.name + ": " + it.reason }.take(500)
            else -> null
        }
        container.settings.recordSync(fetchedAt, status, error)

        val currentSettings = container.settings.get()
        for (article in inserted) {
            if (!container.mutedFilter.isBlocked(article.title, article.summary, currentSettings.mutedKeywords)) {
                container.notifications.notifyNews(article, currentSettings, System.currentTimeMillis())
            }
        }
        val now = System.currentTimeMillis()
        val upcoming = container.matches.inWindow(now, now + AdaptiveSyncScheduler.PRE_WINDOW_MS)
        for (event in upcoming) {
            if (!event.notifiedPreMatch && now in
                (event.kickoffEpochMs - AdaptiveSyncScheduler.PRE_WINDOW_MS)..event.kickoffEpochMs) {
                if (container.notifications.notifyMatch(event, container.settings.get(), System.currentTimeMillis())) {
                    container.matches.markPreMatchNotified(event.id)
                }
            }
        }

        val extractionLimit = Semaphore(3)
        coroutineScope {
            inserted.take(10).map { article ->
                async {
                    extractionLimit.withPermit {
                        try {
                            container.news.fetchAndCacheArticleContent(article.id)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            // Keep the RSS summary when enrichment fails.
                        }
                    }
                }
            }.awaitAll()
        }
    }

    companion object {
        private val syncMutex = Mutex()
    }
}
