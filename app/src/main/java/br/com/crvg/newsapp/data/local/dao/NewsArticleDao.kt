package br.com.crvg.newsapp.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import br.com.crvg.newsapp.data.local.entity.NewsArticleEntity
import br.com.crvg.newsapp.data.local.entity.ArticleSourceEntity
import br.com.crvg.newsapp.domain.model.NewsCategory
import br.com.crvg.newsapp.domain.model.ReliabilityBadge
import kotlinx.coroutines.flow.Flow

@Dao
interface NewsArticleDao {
    @Query("SELECT * FROM news_articles WHERE isDismissed = 0 ORDER BY CASE category WHEN 'PROFISSIONAL' THEN 3 WHEN 'BASE' THEN 2 WHEN 'FEMININO' THEN 2 ELSE 1 END DESC, publishedAt DESC, id ASC")
    fun observeFeed(): Flow<List<NewsArticleEntity>>

    @Query("SELECT * FROM news_articles WHERE category = :category AND isDismissed = 0 ORDER BY CASE category WHEN 'PROFISSIONAL' THEN 3 WHEN 'BASE' THEN 2 WHEN 'FEMININO' THEN 2 ELSE 1 END DESC, publishedAt DESC, id ASC")
    fun observeCategory(category: NewsCategory): Flow<List<NewsArticleEntity>>

    @Query("SELECT * FROM news_articles WHERE isRead = 0 AND isDismissed = 0 AND publishedAt >= :epochMs ORDER BY CASE category WHEN 'PROFISSIONAL' THEN 3 WHEN 'BASE' THEN 2 WHEN 'FEMININO' THEN 2 ELSE 1 END DESC, publishedAt DESC, id ASC")
    fun getUnreadSince(epochMs: Long): Flow<List<NewsArticleEntity>>

    @Query("SELECT * FROM news_articles WHERE id = :articleId LIMIT 1")
    fun observeById(articleId: String): Flow<NewsArticleEntity?>

    @Query("SELECT * FROM news_articles WHERE id = :articleId LIMIT 1")
    suspend fun getById(articleId: String): NewsArticleEntity?

    @Query("SELECT * FROM news_articles WHERE normalizedUrl = :url LIMIT 1")
    suspend fun getByNormalizedUrl(url: String): NewsArticleEntity?

    @Query("SELECT * FROM news_articles WHERE publishedAt >= :since ORDER BY publishedAt DESC")
    suspend fun getRecentSince(since: Long): List<NewsArticleEntity>

    @Query("UPDATE news_articles SET sourceCount = max(sourceCount, :count) WHERE id = :id")
    suspend fun updateSourceCount(id: String, count: Int): Int

    @Query("SELECT * FROM article_sources WHERE articleId IN (:articleIds)")
    suspend fun getSourceAssociations(articleIds: List<String>): List<ArticleSourceEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSourceAssociations(rows: List<ArticleSourceEntity>)

    @Transaction
    suspend fun addSourceAssociations(articleId: String, sourceIds: Set<String>, observedAt: Long) {
        if (sourceIds.isNotEmpty()) insertSourceAssociations(sourceIds.map { ArticleSourceEntity(articleId, it, observedAt) })
        updateSourceCount(articleId, sourceIds.size.coerceAtLeast(1))
    }

    @Query("UPDATE news_articles SET reliability = :badge WHERE id = :id")
    suspend fun updateReliability(id: String, badge: ReliabilityBadge): Int

    @Query("UPDATE news_articles SET imageUrl = :url WHERE id = :id")
    suspend fun updateImageUrl(id: String, url: String): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(article: NewsArticleEntity): Long

    @Update
    suspend fun update(article: NewsArticleEntity): Int

    @Query("UPDATE news_articles SET isRead = 1 WHERE id = :articleId")
    suspend fun markRead(articleId: String): Int

    @Transaction
    suspend fun markReadAndGet(articleId: String): NewsArticleEntity? {
        markRead(articleId)
        return getById(articleId)
    }

    @Query("UPDATE news_articles SET isDismissed = 1 WHERE id = :articleId")
    suspend fun dismissNews(articleId: String): Int

    @Query("UPDATE news_articles SET isDismissed = 0 WHERE id = :articleId")
    suspend fun restoreNews(articleId: String): Int

    @Query("UPDATE news_articles SET fullContent = :content, fullContentFetchedAt = :fetchedAt WHERE id = :articleId")
    suspend fun setFullContent(articleId: String, content: String?, fetchedAt: Long?): Int

    @Query("UPDATE news_articles SET fullContent = NULL, fullContentFetchedAt = NULL WHERE fullContentFetchedAt < :cutoff")
    suspend fun clearExpiredContent(cutoff: Long): Int

    @Query("DELETE FROM news_articles WHERE publishedAt < :cutoff")
    suspend fun deleteExpired(cutoff: Long): Int

    @Query("DELETE FROM news_articles")
    suspend fun clearArticles(): Int
}
