package br.com.crvg.newsapp.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import br.com.crvg.newsapp.data.local.entity.NewsArticleEntity
import br.com.crvg.newsapp.data.local.entity.ArticleSourceEntity
import br.com.crvg.newsapp.domain.model.ReliabilityBadge
import kotlinx.coroutines.flow.Flow

@Dao
interface NewsArticleDao {
    /** A ordem final é decidida em NewsFeedRanking. */
    @Query("SELECT * FROM news_articles WHERE isDismissed = 0 ORDER BY publishedAt DESC, id ASC")
    fun observeFeed(): Flow<List<NewsArticleEntity>>

    @Query("SELECT * FROM news_articles WHERE id = :articleId LIMIT 1")
    suspend fun getById(articleId: String): NewsArticleEntity?

    @Query("SELECT * FROM news_articles WHERE publishedAt >= :since ORDER BY publishedAt DESC")
    suspend fun getRecentSince(since: Long): List<NewsArticleEntity>

    /** Só grava quando aumenta: uma gravação sem efeito faria o feed inteiro ser relido. */
    @Query("UPDATE news_articles SET sourceCount = :count WHERE id = :id AND sourceCount < :count")
    suspend fun raiseSourceCount(id: String, count: Int): Int

    @Query("SELECT * FROM article_sources WHERE articleId IN (:articleIds)")
    suspend fun getSourceAssociations(articleIds: List<String>): List<ArticleSourceEntity>

    /** Não grava nada se a notícia tiver sido apagada nesse meio-tempo. */
    @Query("INSERT OR IGNORE INTO article_sources (articleId, sourceId, observedAt) SELECT id, :sourceId, :observedAt FROM news_articles WHERE id = :articleId")
    suspend fun addSource(articleId: String, sourceId: String, observedAt: Long)

    @Query("UPDATE news_articles SET reliability = :badge WHERE id = :id")
    suspend fun updateReliability(id: String, badge: ReliabilityBadge): Int

    @Query("UPDATE news_articles SET imageUrl = :url WHERE id = :id")
    suspend fun updateImageUrl(id: String, url: String): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(article: NewsArticleEntity): Long

    @Query("UPDATE news_articles SET isRead = 1 WHERE id = :articleId")
    suspend fun markRead(articleId: String): Int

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
}
