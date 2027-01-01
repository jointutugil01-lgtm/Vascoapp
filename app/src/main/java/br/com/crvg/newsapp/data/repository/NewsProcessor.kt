package br.com.crvg.newsapp.data.repository

import br.com.crvg.newsapp.data.remote.FeedFetchResult
import br.com.crvg.newsapp.data.remote.RssFetcher
import br.com.crvg.newsapp.domain.filter.*
import br.com.crvg.newsapp.domain.model.*
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

data class PreparedNews(
    val newArticles: List<NewsArticle>,
    val reliabilityUpdates: Map<String, ReliabilityBadge>,
    val sourceCoverage: Map<String, Set<String>> = emptyMap(),
    val imageUpdates: Map<String, String> = emptyMap()
)
class NewsProcessor(private val mutedFilter: MutedKeywordsFilter) {
    fun prepare(
        feeds: List<FeedFetchResult.Success>,
        existing: List<NewsArticle>,
        mutedKeywords: List<String>,
        now: Long,
        existingSourceIds: Map<String, Set<String>> = emptyMap()
    ): PreparedNews {
        val cutoff = now - RssFetcher.MAX_FEED_AGE_MS
        val candidates = feeds.flatMap { feed ->
            feed.items.asSequence().filter { it.publishedAt in cutoff..now }.mapNotNull { item ->
                val headline = if (feed.source.rssUrl.contains("news.google.com", true)) GoogleHeadlineCleaner.clean(item.title) else null
                val title = headline?.title ?: item.title
                if (!SourcePolicy.accepts(feed.source.id, title, item.summary, feed.source.tier) ||
                    mutedFilter.isBlocked(title, item.summary, mutedKeywords) || item.url.toHttpUrlOrNull() == null) return@mapNotNull null
                val normalizedUrl = ArticleDeduplicator.normalizeUrl(item.url)
                val score = AntiClickbaitFilter.score(title)
                NewsArticle(ArticleDeduplicator.articleId(normalizedUrl), title, TextNormalizer.normalize(title), item.summary,
                    url = item.url, normalizedUrl = normalizedUrl, imageUrl = ImageUrlFilter.filter(item.imageUrl), sourceId = feed.source.id,
                    sourceName = headline?.outlet ?: feed.source.name, sourceTier = feed.source.tier,
                    category = CategoryClassifier.classify(title, item.summary),
                    reliability = ReliabilityResolver.resolve(feed.source.tier, score, setOf(feed.source.id), title, item.summary,
                        isOfficialVascoSource = SourcePolicy.isOfficial(feed.source.id)),
                    clickbaitScore = score, publishedAt = item.publishedAt, fetchedAt = now, isVideo = item.isVideo)
            }.toList()
        }.sortedWith(compareBy<NewsArticle> { it.sourceTier.ordinal }.thenBy { it.clickbaitScore }.thenByDescending { it.publishedAt }.thenBy { it.id })
        val words = HashMap<String, Set<String>>()
        fun duplicate(a: NewsArticle, b: NewsArticle): Boolean {
            if (a.normalizedUrl.isNotBlank() && a.normalizedUrl == b.normalizedUrl) return true
            if (kotlin.math.abs(a.publishedAt - b.publishedAt) > ArticleDeduplicator.DEDUP_WINDOW_MS) return false
            return ArticleDeduplicator.similarity(words.getOrPut(a.title) { ArticleDeduplicator.words(a.title) },
                words.getOrPut(b.title) { ArticleDeduplicator.words(b.title) }) >= ArticleDeduplicator.TITLE_THRESHOLD
        }
        val groups = mutableListOf<MutableList<NewsArticle>>()
        for (candidate in candidates) {
            val matching = groups.filter { group -> group.any { duplicate(it, candidate) } }
            if (matching.isEmpty()) groups.add(mutableListOf(candidate)) else {
                val first = matching.first(); first.add(candidate)
                matching.drop(1).forEach { first.addAll(it); groups.remove(it) }
            }
        }
        val inserts = mutableListOf<NewsArticle>()
        val updates = mutableMapOf<String, ReliabilityBadge>()
        val coverage = mutableMapOf<String, Set<String>>()
        val imageUpdates = mutableMapOf<String, String>()
        for (group in groups) {
            val previous = existing.filter { old -> group.any { duplicate(old, it) } }
            val sources = (group.mapNotNull { it.sourceId } + previous.mapNotNull { it.sourceId } + previous.flatMap { existingSourceIds[it.id].orEmpty() }).toSet()
            if (previous.isNotEmpty()) previous.forEach { old ->
                val bestTier = (group.map { it.sourceTier } + old.sourceTier).minBy { it.ordinal }
                val resolved = ReliabilityResolver.resolve(bestTier, old.clickbaitScore, sources, old.title, old.summary,
                    isOfficialVascoSource = sources.any(SourcePolicy::isOfficial), sourceCount = maxOf(sources.size, old.sourceCount))
                if (resolved != old.reliability) updates[old.id] = resolved
                if (old.imageUrl == null) group.firstNotNullOfOrNull { it.imageUrl }?.let { imageUpdates[old.id] = it }
                coverage[old.id] = sources
            } else {
                val best = group.minWith(compareBy<NewsArticle> { it.sourceTier.ordinal }.thenBy { it.clickbaitScore }.thenByDescending { it.publishedAt }.thenBy { it.id })
                inserts.add(best.copy(imageUrl = best.imageUrl ?: group.firstNotNullOfOrNull { it.imageUrl },
                    reliability = ReliabilityResolver.resolve(best.sourceTier, best.clickbaitScore, sources, best.title, best.summary,
                        isOfficialVascoSource = sources.any(SourcePolicy::isOfficial)), sourceCount = sources.size.coerceAtLeast(1)))
                coverage[best.id] = sources
            }
        }
        return PreparedNews(inserts, updates, coverage, imageUpdates)
    }
}
