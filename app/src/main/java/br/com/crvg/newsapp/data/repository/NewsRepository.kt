package br.com.crvg.newsapp.data.repository

import androidx.room.withTransaction
import br.com.crvg.newsapp.data.local.ClubNewsDatabase
import br.com.crvg.newsapp.data.local.entity.NewsArticleEntity
import br.com.crvg.newsapp.data.local.toDomain
import br.com.crvg.newsapp.data.local.toEntity
import br.com.crvg.newsapp.data.remote.OfflineReaderExtractor
import br.com.crvg.newsapp.domain.filter.ImageUrlFilter
import br.com.crvg.newsapp.domain.model.NewsArticle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class NewsRepository(private val database: ClubNewsDatabase, private val extractor: OfflineReaderExtractor) {
    private val dao = database.newsArticleDao()

    /** Limpar o texto custa caro: só as notícias que mudaram passam por isso de novo. */
    @Volatile private var known: Map<String, Pair<NewsArticleEntity, NewsArticle>> = emptyMap()

    fun feed(): Flow<List<NewsArticle>> = dao.observeFeed().map { rows ->
        withContext(Dispatchers.Default) {
            val before = known
            val current = rows.map { row -> before[row.id]?.takeIf { it.first == row } ?: (row to row.toDomain()) }
            known = current.associateBy { it.first.id }
            current.map { it.second }
        }
    }

    suspend fun recentSince(epochMs: Long): List<NewsArticle> =
        withContext(Dispatchers.Default) { dao.getRecentSince(epochMs).map { it.toDomain() } }

    suspend fun sourceIds(articleIds: List<String>): Map<String, Set<String>> =
        articleIds.chunked(500).flatMap { dao.getSourceAssociations(it) }.groupBy({ it.articleId }, { it.sourceId }).mapValues { it.value.toSet() }

    /** Grava tudo de uma vez, para a tela ser avisada uma única vez. Devolve as notícias que entraram agora. */
    suspend fun save(news: PreparedNews, now: Long): List<NewsArticle> = database.withTransaction {
        news.reliabilityUpdates.forEach { (id, badge) -> dao.updateReliability(id, badge) }
        news.imageUpdates.forEach { (id, url) -> dao.updateImageUrl(id, url) }
        val inserted = news.newArticles.filter { dao.insertIgnore(it.toEntity()) != -1L }
        news.sourceCoverage.forEach { (id, sources) ->
            sources.forEach { dao.addSource(id, it, now) }
            dao.raiseSourceCount(id, sources.size)
        }
        inserted
    }

    suspend fun markAsRead(id: String) = dao.markRead(id)
    suspend fun restoreNews(id: String) = dao.restoreNews(id)
    suspend fun dismissNews(id: String) = dao.dismissNews(id)

    /** Busca na página original o texto completo e, se faltar, a foto. */
    suspend fun fetchAndCacheArticleContent(id: String) {
        val article = dao.getById(id) ?: return
        val hasImage = ImageUrlFilter.filter(article.imageUrl) != null
        if (article.fullContent != null && hasImage) return
        val extracted = extractor.extractArticle(article.url)
        extracted.content?.let { dao.setFullContent(id, it, System.currentTimeMillis()) }
        if (!hasImage) ImageUrlFilter.filter(extracted.imageUrl)?.let { dao.updateImageUrl(id, it) }
    }
}
