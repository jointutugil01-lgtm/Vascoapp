package br.com.crvg.newsapp.data.repository

import androidx.room.withTransaction
import br.com.crvg.newsapp.data.local.ClubNewsDatabase
import br.com.crvg.newsapp.data.local.DefaultSources
import br.com.crvg.newsapp.data.local.toDomain
import br.com.crvg.newsapp.data.local.toEntity
import br.com.crvg.newsapp.domain.model.NewsSource
import br.com.crvg.newsapp.domain.model.SourceTier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.util.UUID

class SourceRepository(private val database: ClubNewsDatabase) {
    private val dao = database.newsSourceDao()

    fun all(): Flow<List<NewsSource>> =
        dao.observeAll().map { rows -> withContext(Dispatchers.Default) { rows.map { it.toDomain() } } }

    suspend fun enabled(): List<NewsSource> = dao.getEnabled().map { it.toDomain() }

    suspend fun add(name: String, rssUrl: String, tier: SourceTier): NewsSource {
        require(name.isNotBlank())
        val url = requireNotNull(rssUrl.trim().toHttpUrlOrNull()) { "URL RSS inválida" }.toString()
        val source = NewsSource(UUID.randomUUID().toString(), name.trim(), url, tier)
        dao.insert(source.toEntity())
        return source
    }

    suspend fun update(source: NewsSource): Int {
        require(source.name.isNotBlank())
        val url = requireNotNull(source.rssUrl.trim().toHttpUrlOrNull()) { "URL RSS inválida" }.toString()
        return dao.update(source.copy(name = source.name.trim(), rssUrl = url).toEntity())
    }

    suspend fun delete(source: NewsSource) = dao.delete(source.toEntity())

    suspend fun setEnabled(id: String, enabled: Boolean) = dao.setEnabled(id, enabled)

    suspend fun setTier(id: String, tier: SourceTier) = dao.setTier(id, tier)

    suspend fun recordFetch(id: String, time: Long, ok: Boolean, error: String? = null): Int {
        val retryAt = if (ok) 0L else time + (5 * 60_000L * (1L shl (dao.getEnabled().firstOrNull { it.id == id }?.failureCount ?: 0).coerceIn(0, 6)))
        return dao.updateFetchHealth(id, time, ok, retryAt, error?.take(160))
    }

    suspend fun seedDefaults() = database.withTransaction {
        for (source in DefaultSources.all) dao.insertIgnore(source.toEntity())
    }
}
