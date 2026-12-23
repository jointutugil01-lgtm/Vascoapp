package br.com.crvg.newsapp.data.local

import android.util.LruCache
import androidx.room.InvalidationTracker
import br.com.crvg.newsapp.domain.model.NewsArticle

class FeedMemoryCache(private val database: ClubNewsDatabase) : AutoCloseable {
    private val cache = LruCache<String, List<NewsArticle>>(12)
    private val observer = object : InvalidationTracker.Observer("news_articles", "news_sources") {
        override fun onInvalidated(tables: Set<String>) {
            invalidate()
        }
    }

    init {
        database.invalidationTracker.addObserver(observer)
    }

    @Synchronized
    fun get(key: String): List<NewsArticle>? = cache.get(key)

    @Synchronized
    fun put(key: String, articles: List<NewsArticle>) {
        cache.put(key, articles.toList())
    }

    @Synchronized
    fun invalidate() {
        cache.evictAll()
    }

    override fun close() {
        database.invalidationTracker.removeObserver(observer)
        invalidate()
    }

    companion object {
        fun categoryKey(category: br.com.crvg.newsapp.domain.model.NewsCategory?): String =
            category?.name ?: "ALL"

        const val FAVORITES_KEY = "FAVORITES"
    }
}
