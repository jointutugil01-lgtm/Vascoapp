package br.com.crvg.newsapp.worker

import android.content.Context
import android.util.Log
import br.com.crvg.newsapp.domain.util.ArticleMediaUrl
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import br.com.crvg.newsapp.di.ClubNewsApplication
import br.com.crvg.newsapp.domain.model.SyncStatus
import br.com.crvg.newsapp.data.remote.FeedFetchResult
import br.com.crvg.newsapp.domain.filter.QuietHoursPolicy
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
        try { container.games.refresh() }
        catch (e: CancellationException) { throw e }
        catch (e: Exception) { Log.w(TAG, "Falha ao atualizar os jogos", e) }
        try { syncMutex.withLock { sync() } }
        catch (e: CancellationException) { throw e }
        catch (e: Throwable) {
            // Inclui Error (ex.: NoSuchMethodError): a próxima sincronização precisa ser agendada de qualquer forma.
            Log.e(TAG, "Falha na sincronização", e)
            succeeded = false
            try { container.settings.recordSync(System.currentTimeMillis(), SyncStatus.FAILED, e.message ?: "Falha na sincronização") }
            catch (cancel: CancellationException) { throw cancel } catch (_: Exception) { }
        }
        try { container.scheduler.scheduleNext(lane) }
        catch (e: CancellationException) { throw e }
        catch (_: Exception) { container.scheduler.scheduleFallback(lane) }
        try { container.matchAlarms.scheduleUpcoming() }
        catch (e: CancellationException) { throw e }
        catch (e: Exception) { Log.w(TAG, "Falha ao agendar alertas de jogo", e) }
        return if (succeeded) Result.success() else Result.failure()
    }

    private suspend fun sync() {
        val started = System.currentTimeMillis()
        container.settings.setSyncMode(container.scheduler.modeForNow(started))
        val settings = container.settings.get()
        val allSources = container.sources.enabled()
        val force = inputData.getBoolean(KEY_FORCE, false)
        val sources = if (force) allSources else allSources.filter { it.nextRetryEpochMs <= started }
        if (sources.isEmpty()) {
            val message = if (allSources.isEmpty()) "Nenhuma fonte RSS ativa." else "Fontes em pausa temporária após falhas; nova tentativa agendada."
            container.settings.recordSync(started, if (allSources.isEmpty()) SyncStatus.FAILED else SyncStatus.PARTIAL, message)
            return
        }
        val networkLimit = Semaphore(4)
        val results = coroutineScope {
            sources.map { source -> async(Dispatchers.IO) { networkLimit.withPermit { container.rssFetcher.fetch(source) } } }.awaitAll()
        }
        val fetchedAt = System.currentTimeMillis()
        results.forEach { result ->
            val failure = result as? FeedFetchResult.Failure
            container.sources.recordFetch(result.source.id, fetchedAt, result is FeedFetchResult.Success, failure?.reason)
        }
        val successes = results.filterIsInstance<FeedFetchResult.Success>()
        val failures = results.filterIsInstance<FeedFetchResult.Failure>()
        val sourceHealth = container.sources.enabled()
        val existing = container.news.recentSince(fetchedAt - TimeUnit.DAYS.toMillis(7))
        val existingSourceIds = container.news.sourceIds(existing.map { it.id })
        val prepared = withContext(Dispatchers.Default) { container.processor.prepare(successes, existing, settings.mutedKeywords, fetchedAt, existingSourceIds) }
        prepared.reliabilityUpdates.forEach { (id, badge) -> container.news.updateReliability(id, badge) }
        prepared.imageUpdates.forEach { (id, imageUrl) -> container.news.updateImageUrl(id, imageUrl) }
        val newArticleIds = prepared.newArticles.map { it.id }.toSet()
        prepared.sourceCoverage.filterKeys { it !in newArticleIds }.forEach { (id, sourceIds) -> container.news.addSourceAssociations(id, sourceIds, fetchedAt) }
        val inserted = mutableListOf<br.com.crvg.newsapp.domain.model.NewsArticle>()
        prepared.newArticles.forEach { article ->
            if (container.news.insertNew(article)) {
                inserted.add(article)
                container.news.addSourceAssociations(article.id, prepared.sourceCoverage[article.id].orEmpty(), fetchedAt)
            }
        }
        val paused = sourceHealth.filter { it.lastFetchOk == false }
        val status = when { allSources.isEmpty() || successes.isEmpty() -> SyncStatus.FAILED; failures.isNotEmpty() || paused.isNotEmpty() -> SyncStatus.PARTIAL; else -> SyncStatus.SUCCESS }
        val error = when {
            allSources.isEmpty() -> "Nenhuma fonte RSS ativa."
            failures.isNotEmpty() -> failures.joinToString("; ") { it.source.name + ": " + it.reason }.take(500)
            paused.isNotEmpty() -> "${paused.size} fonte(s) em pausa temporária após falhas."
            else -> null
        }
        container.settings.recordSync(fetchedAt, status, error)

        val now = System.currentTimeMillis()
        val currentSettings = container.settings.get()
        val dayKey = NewsNotificationThrottle.dayKey(now)
        val quiet = QuietHoursPolicy.isQuiet(now, currentSettings.quietHoursEnabled, currentSettings.quietStartMinute, currentSettings.quietEndMinute)
        val eligible = if (quiet) emptyList() else inserted.filter { it.category in currentSettings.notifyCategories &&
            !container.mutedFilter.isBlocked(it.title, it.summary, currentSettings.mutedKeywords) }
        val preferences = applicationContext.getSharedPreferences(NOTIFICATION_HISTORY, Context.MODE_PRIVATE)
        val history = preferences.getString(HISTORY_KEY, "").orEmpty().lineSequence().mapNotNull { line ->
            val parts = line.split('\t', limit = 2)
            if (parts.size != 2) null else parts[0].toLongOrNull()?.let { NotifiedTopic(parts[1], it) }
        }.filter { now - it.notifiedAt in 0..NewsNotificationThrottle.CLUSTER_WINDOW_MS }.toList()
        val decision = NewsNotificationThrottle.select(eligible, now, currentSettings.lastNewsNotifiedAt,
            if (currentSettings.newsNotificationDayKey == dayKey) currentSettings.newsNotificationDayCount else 0,
            currentSettings.lastNewsNotifiedTitle, currentSettings.lastNewsClusterNotifiedAt, history,
            prepared.sourceCoverage.mapValues { (_, sources) -> sources.size.coerceAtLeast(1) })
        decision.article?.let { article ->
            if (container.notifications.notifyNews(article, currentSettings, now)) {
                container.settings.recordNewsNotification(now, article.normalizedTitle, dayKey)
                val updated = (history + NotifiedTopic(article.normalizedTitle, now)).takeLast(20)
                preferences.edit().putString(HISTORY_KEY, updated.joinToString("\n") { "${it.notifiedAt}\t${it.normalizedTitle}" }).apply()
            }
        }

        val upcoming = container.matches.inWindow(now, now + AdaptiveSyncScheduler.PRE_WINDOW_MS)
        for (event in upcoming) if (!event.notifiedPreMatch &&
            now in (event.kickoffEpochMs - AdaptiveSyncScheduler.PRE_WINDOW_MS)..event.kickoffEpochMs) container.matchAlerts.dispatch(event)

        // Toda notícia recente sem foto passa pela página original; as novas também ganham o texto completo.
        val withoutPhoto = container.news.recentSince(now - TimeUnit.DAYS.toMillis(3))
            .filter { !it.isVideo && it.fullContent == null && ArticleMediaUrl.resolve(it) == null }.take(MAX_PHOTO_LOOKUPS)
        val pending = (withoutPhoto + inserted.filter { !it.isVideo }.take(10)).distinctBy { it.id }
        val extractionLimit = Semaphore(3)
        coroutineScope {
            pending.map { article -> async {
                extractionLimit.withPermit {
                    try { container.news.fetchAndCacheArticleContent(article.id) }
                    catch (e: CancellationException) { throw e } catch (_: Exception) { }
                }
            } }.awaitAll()
        }
        container.database.newsArticleDao().deleteExpired(now - TimeUnit.DAYS.toMillis(14))
    }
    companion object {
        const val KEY_FORCE = "force_source_retry"
        private const val TAG = "SyncWorker"
        private const val MAX_PHOTO_LOOKUPS = 25
        private val syncMutex = Mutex()
        private const val NOTIFICATION_HISTORY = "news_notification_history"
        private const val HISTORY_KEY = "notified_topics"
    }
}
