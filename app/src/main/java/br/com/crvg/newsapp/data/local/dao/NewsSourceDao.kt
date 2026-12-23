package br.com.crvg.newsapp.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import br.com.crvg.newsapp.data.local.entity.NewsSourceEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface NewsSourceDao {
    @Query("SELECT * FROM news_sources ORDER BY name COLLATE NOCASE, id")
    fun observeAll(): Flow<List<NewsSourceEntity>>

    @Query("SELECT * FROM news_sources WHERE enabled = 1 ORDER BY name COLLATE NOCASE, id")
    suspend fun getEnabled(): List<NewsSourceEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(source: NewsSourceEntity)

    @Update
    suspend fun update(source: NewsSourceEntity): Int

    @Delete
    suspend fun delete(source: NewsSourceEntity): Int

    @Query("UPDATE news_sources SET enabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: String, enabled: Boolean): Int
}
