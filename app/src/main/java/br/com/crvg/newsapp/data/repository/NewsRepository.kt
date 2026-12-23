package br.com.crvg.newsapp.data.repository

import br.com.crvg.newsapp.data.local.ClubNewsDatabase
import br.com.crvg.newsapp.data.local.FeedMemoryCache
import br.com.crvg.newsapp.data.local.toDomain
import br.com.crvg.newsapp.data.local.toEntity
import br.com.crvg.newsapp.data.remote.OfflineReaderExtractor
import br.com.crvg.newsapp.domain.model.NewsArticle
import br.com.crvg.newsapp.domain.model.NewsCategory
import br.com.crvg.newsapp.domain.model.ReliabilityBadge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class NewsRepository(
    database: ClubNewsDatabase,
    private val cache: FeedMemoryCache,
    private val extractor: OfflineReaderExtractor
) {
    private val dao = database.newsArticleDao()

    fun feed(category: NewsCategory? = null): Flow<List<NewsArticle>> {
        val rows = if (category == null) dao.observeFeed() else dao.observeCategory(category)
        val key = FeedMemoryCache.categoryKey(category)
        return rows.map { entities ->
            withContext(Dispatchers.Default) {
                val mapped = entities.map { it.toDomain() }
                cache.get(key)?.takeIf { it == mapped } ?: mapped.also { cache.put(key, it) }
            }
        }
    }

    fun article(id: String): Flow<NewsArticle?> =
        dao.observeById(id).map { it?.toDomain() }

    suspend fun clearCache() {
        dao.clearNonFavorites()
        cache.invalidate()
    }

    suspend fun markAsRead(id: String): NewsArticle? {
        val article = dao.markReadAndGet(id)
        cache.invalidate()
        return article?.toDomain()
    }

    suspend fun restoreNews(id: String) {
        dao.restoreNews(id)
        cache.invalidate()
    }

    suspend fun dismissNews(id: String) {
        dao.dismissNews(id)
        cache.invalidate()
    }

    fun getUnreadSince(epochMs: Long): Flow<List<NewsArticle>> =
        dao.getUnreadSince(epochMs).map { rows -> withContext(Dispatchers.Default) { rows.map { it.toDomain() } } }

    suspend fun recentSince(epochMs: Long): List<NewsArticle> =
        withContext(Dispatchers.Default) { dao.getRecentSince(epochMs).map { it.toDomain() } }

    suspend fun insertNew(article: NewsArticle): Boolean {
        val inserted = dao.insertIgnore(article.toEntity()) != -1L
        if (inserted) cache.invalidate()
        return inserted
    }

    suspend fun updateReliability(id: String, badge: ReliabilityBadge) {
        dao.updateReliability(id, badge)
        cache.invalidate()
    }

    suspend fun fetchAndCacheArticleContent(id: String): String? {
        val article = dao.getById(id) ?: return null
        article.fullContent?.let { return it }
        val content = extractor.extract(article.url) ?: return article.summary
        dao.setFullContent(id, content, System.currentTimeMillis())
        cache.invalidate()
        return content
    }
}
