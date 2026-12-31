package br.com.crvg.newsapp.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import br.com.crvg.newsapp.data.local.entity.NewsSourceEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface NewsSourceDao {
    @Query("SELECT * FROM news_sources ORDER BY name COLLATE NOCASE, id")
    fun observeAll(): Flow<List<NewsSourceEntity>>

    @Query("SELECT * FROM news_sources WHERE enabled = 1 ORDER BY name COLLATE NOCASE, id")
    suspend fun getEnabled(): List<NewsSourceEntity>

    @Query("UPDATE news_sources SET lastFetchEpochMs = :time, lastFetchOk = :ok, failureCount = CASE WHEN :ok THEN 0 ELSE failureCount + 1 END, nextRetryEpochMs = CASE WHEN :ok THEN 0 ELSE :nextRetry END, lastError = :error WHERE id = :id")
    suspend fun updateFetchHealth(id: String, time: Long, ok: Boolean, nextRetry: Long, error: String?): Int

    @Query("UPDATE news_sources SET enabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: String, enabled: Boolean): Int
}
