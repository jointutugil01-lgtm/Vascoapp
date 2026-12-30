package br.com.crvg.newsapp.domain.util

import br.com.crvg.newsapp.domain.filter.ImageUrlFilter
import br.com.crvg.newsapp.domain.model.NewsArticle
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

object ArticleMediaUrl {
    fun resolve(article: NewsArticle): String? =
        ImageUrlFilter.filter(article.imageUrl) ?: if (article.isVideo) youtubeThumbnail(article.url) else null

    fun youtubeThumbnail(url: String): String? = youtubeId(url)?.let { "https://i.ytimg.com/vi/$it/hqdefault.jpg" }

    fun youtubeId(url: String): String? {
        val parsed = url.toHttpUrlOrNull() ?: return null
        val host = parsed.host.lowercase()
        if (host !in setOf("youtube.com", "www.youtube.com", "m.youtube.com", "youtu.be", "youtube-nocookie.com", "www.youtube-nocookie.com")) return null
        return when {
            host == "youtu.be" -> parsed.pathSegments.firstOrNull()
            parsed.encodedPath == "/watch" -> parsed.queryParameter("v")
            else -> parsed.pathSegments.let { segments ->
                val marker = segments.indexOfFirst { it in setOf("shorts", "embed", "live") }
                if (marker >= 0) segments.getOrNull(marker + 1) else null
            }
        }?.takeIf { it.matches(Regex("[A-Za-z0-9_-]{6,20}")) }
    }
}
