package br.com.crvg.newsapp.worker

import android.content.Context
import android.util.Log
import br.com.crvg.newsapp.domain.util.ArticleMediaUrl
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import br.com.crvg.newsapp.di.ClubNewsApplication
import br.com.crvg.newsapp.domain.model.NewsArticle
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
            container.games.refresh()
            container.resultAlerts.dispatch()
        }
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
            container.sources.recordFetch(result.source, fetchedAt, result is FeedFetchResult.Success, (result as? FeedFetchResult.Failure)?.reason)
        }
        val existing = container.news.recentSince(fetchedAt - TimeUnit.DAYS.toMillis(7))
        val knownSources = container.news.sourceIds(existing.map { it.id })
        val prepared = withContext(Dispatchers.Default) {
            container.processor.prepare(results.filterIsInstance<FeedFetchResult.Success>(), existing, settings.mutedKeywords, fetchedAt, knownSources)
        }
        val inserted = container.news.save(prepared, fetchedAt)
        recordStatus(results, fetchedAt)

        // Na primeira vez tudo é novo e a pessoa está com o app aberto: não há o que avisar.
        if (settings.lastSyncEpochMs > 0) {
            container.newsAlerts.dispatch(NewsAlertDispatcher.candidates(inserted, existing, knownSources, prepared), System.currentTimeMillis())
        }
        downloadMissingContent(inserted)
    }

    private suspend fun recordStatus(results: List<FeedFetchResult>, now: Long) {
        val failures = results.filterIsInstance<FeedFetchResult.Failure>()
        val paused = container.sources.enabled().count { it.lastFetchOk == false }
        val status = when {
            failures.size == results.size -> SyncStatus.FAILED
            paused > 0 -> SyncStatus.PARTIAL
            else -> SyncStatus.SUCCESS
        }
        val error = when {
            failures.isNotEmpty() -> failures.joinToString("; ") { it.source.name + ": " + it.reason }.take(500)
            paused > 0 -> "$paused fonte(s) em pausa temporária após falhas."
            else -> null
        }
        container.settings.recordSync(now, status, error)
    }

    /** Toda notícia do último dia sem foto passa pela página original; as novas também ganham o texto completo. */
    private suspend fun downloadMissingContent(inserted: List<NewsArticle>) {
        val withoutPhoto = container.news.recentSince(System.currentTimeMillis() - TimeUnit.DAYS.toMillis(1))
            .filter { !it.isVideo && it.fullContent == null && ArticleMediaUrl.resolve(it) == null }.take(MAX_PHOTO_LOOKUPS)
        val pending = (withoutPhoto + inserted.filter { !it.isVideo }.take(10)).distinctBy { it.id }
        val limit = Semaphore(3)
        coroutineScope {
            pending.map { article -> async {
                limit.withPermit {
                    try { container.news.fetchAndCacheArticleContent(article.id) }
                    catch (e: CancellationException) { throw e } catch (_: Exception) { }
                }
            } }.awaitAll()
        }
    }

    companion object {
        const val KEY_FORCE = "force_source_retry"
        private const val TAG = "SyncWorker"
        private const val MAX_PHOTO_LOOKUPS = 25
        private val syncMutex = Mutex()
    }
}
