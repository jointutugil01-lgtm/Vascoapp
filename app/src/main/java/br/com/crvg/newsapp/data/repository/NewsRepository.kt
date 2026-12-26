package br.com.crvg.newsapp.data.repository

import br.com.crvg.newsapp.data.local.ClubNewsDatabase
import br.com.crvg.newsapp.data.local.FeedMemoryCache
import br.com.crvg.newsapp.data.local.toDomain
import br.com.crvg.newsapp.data.local.toEntity
import br.com.crvg.newsapp.data.remote.OfflineReaderExtractor
import br.com.crvg.newsapp.domain.filter.ImageUrlFilter
import br.com.crvg.newsapp.domain.model.NewsArticle
import br.com.crvg.newsapp.domain.model.NewsCategory
import br.com.crvg.newsapp.domain.model.ReliabilityBadge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class NewsRepository(database: ClubNewsDatabase, private val cache: FeedMemoryCache, private val extractor: OfflineReaderExtractor) {
    private val dao = database.newsArticleDao()
    fun feed(category: NewsCategory? = null): Flow<List<NewsArticle>> {
        val rows = if (category == null) dao.observeFeed() else dao.observeCategory(category)
        val key = FeedMemoryCache.categoryKey(category)
        return rows.map { entities -> withContext(Dispatchers.Default) {
            val mapped = entities.map { it.toDomain() }
            cache.get(key)?.takeIf { it == mapped } ?: mapped.also { cache.put(key, it) }
        } }
    }
    fun article(id: String): Flow<NewsArticle?> = dao.observeById(id).map { it?.toDomain() }
    suspend fun clearCache() { dao.clearArticles(); cache.invalidate() }
    suspend fun markAsRead(id: String): NewsArticle? {
        val article = dao.markReadAndGet(id); cache.invalidate(); return article?.toDomain()
    }
    suspend fun restoreNews(id: String) { dao.restoreNews(id); cache.invalidate() }
    suspend fun dismissNews(id: String) { dao.dismissNews(id); cache.invalidate() }
    fun getUnreadSince(epochMs: Long): Flow<List<NewsArticle>> =
        dao.getUnreadSince(epochMs).map { rows -> withContext(Dispatchers.Default) { rows.map { it.toDomain() } } }
    suspend fun recentSince(epochMs: Long): List<NewsArticle> =
        withContext(Dispatchers.Default) { dao.getRecentSince(epochMs).map { it.toDomain() } }
    suspend fun insertNew(article: NewsArticle): Boolean {
        val inserted = dao.insertIgnore(article.toEntity()) != -1L
        if (inserted) cache.invalidate()
        return inserted
    }
    suspend fun updateSourceCount(id: String, count: Int) { dao.updateSourceCount(id, count.coerceAtLeast(1)); cache.invalidate() }
    suspend fun sourceIds(articleIds: List<String>): Map<String, Set<String>> =
        if (articleIds.isEmpty()) emptyMap() else dao.getSourceAssociations(articleIds).groupBy { it.articleId }.mapValues { (_, rows) -> rows.map { it.sourceId }.toSet() }
    suspend fun addSourceAssociations(id: String, sourceIds: Set<String>, observedAt: Long) {
        dao.addSourceAssociations(id, sourceIds, observedAt)
        cache.invalidate()
    }
    suspend fun updateImageUrl(id: String, url: String) { dao.updateImageUrl(id, url); cache.invalidate() }
    suspend fun updateReliability(id: String, badge: ReliabilityBadge) { dao.updateReliability(id, badge); cache.invalidate() }
    suspend fun fetchAndCacheArticleContent(id: String): String? {
        val article = dao.getById(id) ?: return null
        val currentImage = ImageUrlFilter.filter(article.imageUrl)
        if (article.fullContent != null && currentImage != null) return article.fullContent
        val extracted = extractor.extractArticle(article.url)
        extracted.content?.let { dao.setFullContent(id, it, System.currentTimeMillis()) }
        val extractedImage = ImageUrlFilter.filter(extracted.imageUrl)
        if (currentImage == null && extractedImage != null) dao.updateImageUrl(id, extractedImage)
        cache.invalidate()
        return extracted.content ?: article.fullContent ?: article.summary
    }
}
