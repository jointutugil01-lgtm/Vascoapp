package br.com.crvg.newsapp.data.repository

import br.com.crvg.newsapp.data.local.ClubNewsDatabase
import br.com.crvg.newsapp.data.local.toDomain
import br.com.crvg.newsapp.domain.model.NewsSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class SourceRepository(database: ClubNewsDatabase) {
    private val dao = database.newsSourceDao()

    fun all(): Flow<List<NewsSource>> =
        dao.observeAll().map { rows -> withContext(Dispatchers.Default) { rows.map { it.toDomain() } } }

    suspend fun enabled(): List<NewsSource> = dao.getEnabled().map { it.toDomain() }

    suspend fun setEnabled(id: String, enabled: Boolean) = dao.setEnabled(id, enabled)

    /** Depois de uma falha, a pausa dobra a cada nova tentativa: 5 min, 10 min… até cerca de 5 h. */
    suspend fun recordFetch(source: NewsSource, time: Long, ok: Boolean, error: String? = null): Int {
        val retryAt = if (ok) 0L else time + (FIRST_PAUSE_MS shl source.failureCount.coerceIn(0, 6))
        return dao.updateFetchHealth(source.id, time, ok, retryAt, error?.take(160))
    }

    private companion object { const val FIRST_PAUSE_MS = 5 * 60_000L }
}
