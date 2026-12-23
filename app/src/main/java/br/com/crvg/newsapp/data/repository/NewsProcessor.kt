package br.com.crvg.newsapp.data.repository

import br.com.crvg.newsapp.data.remote.FeedFetchResult
import br.com.crvg.newsapp.domain.filter.GoogleHeadlineCleaner
import br.com.crvg.newsapp.domain.filter.AntiClickbaitFilter
import br.com.crvg.newsapp.domain.filter.ArticleDeduplicator
import br.com.crvg.newsapp.domain.filter.CategoryClassifier
import br.com.crvg.newsapp.domain.filter.MutedKeywordsFilter
import br.com.crvg.newsapp.domain.filter.ReliabilityResolver
import br.com.crvg.newsapp.domain.filter.StrictClubFilter
import br.com.crvg.newsapp.domain.filter.TextNormalizer
import br.com.crvg.newsapp.domain.model.NewsArticle
import br.com.crvg.newsapp.domain.model.ReliabilityBadge
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

data class PreparedNews(
    val newArticles: List<NewsArticle>,
    val reliabilityUpdates: Map<String, ReliabilityBadge>
)

class NewsProcessor(
    private val mutedFilter: MutedKeywordsFilter
) {
    fun prepare(
        feeds: List<FeedFetchResult.Success>,
        existing: List<NewsArticle>,
        mutedKeywords: List<String>,
        now: Long
    ): PreparedNews {
        val candidates = feeds.flatMap { feed ->
            feed.items.mapNotNull { item ->
                val headline = if (feed.source.rssUrl.contains("news.google.com", ignoreCase = true))
                    GoogleHeadlineCleaner.clean(item.title) else null
                val title = headline?.title ?: item.title
                if (!StrictClubFilter.accepts(title, item.summary, feed.source.tier) ||
                    mutedFilter.isBlocked(title, item.summary, mutedKeywords) ||
                    item.url.toHttpUrlOrNull() == null) return@mapNotNull null
                val normalizedUrl = ArticleDeduplicator.normalizeUrl(item.url)
                val score = AntiClickbaitFilter.score(title)
                NewsArticle(
                    id = ArticleDeduplicator.articleId(normalizedUrl),
                    title = title,
                    normalizedTitle = TextNormalizer.normalize(title),
                    summary = item.summary,
                    url = item.url,
                    normalizedUrl = normalizedUrl,
                    imageUrl = item.imageUrl,
                    sourceId = feed.source.id,
                    sourceName = headline?.outlet ?: feed.source.name,
                    sourceTier = feed.source.tier,
                    category = CategoryClassifier.classify(title, item.summary),
                    reliability = ReliabilityResolver.resolve(feed.source.tier, score, setOf(feed.source.id)),
                    clickbaitScore = score,
                    publishedAt = item.publishedAt,
                    fetchedAt = now
                )
            }
        }.sortedWith(compareBy<NewsArticle> { it.sourceTier.ordinal }
            .thenBy { it.clickbaitScore }.thenByDescending { it.publishedAt }.thenBy { it.id })

        val groups = mutableListOf<MutableList<NewsArticle>>()
        for (candidate in candidates) {
            val matching = groups.filter { group -> group.any { duplicate(it, candidate) } }
            if (matching.isEmpty()) {
                groups.add(mutableListOf(candidate))
            } else {
                val first = matching.first()
                first.add(candidate)
                for (other in matching.drop(1)) {
                    first.addAll(other)
                    groups.remove(other)
                }
            }
        }

        val inserts = mutableListOf<NewsArticle>()
        val updates = mutableMapOf<String, ReliabilityBadge>()
        for (group in groups) {
            val previous = existing.filter { old -> group.any { duplicate(old, it) } }
            val sources = (group.mapNotNull { it.sourceId } + previous.mapNotNull { it.sourceId }).toSet()
            if (previous.isNotEmpty()) {
                for (old in previous) {
                    val bestTier = (group.map { it.sourceTier } + old.sourceTier).minBy { it.ordinal }
                    val resolved = ReliabilityResolver.resolve(bestTier, old.clickbaitScore, sources)
                    if (old.reliability != ReliabilityBadge.CONFIRMADO && resolved != old.reliability) {
                        updates[old.id] = resolved
                    }
                }
            } else {
                val best = group.minWith(compareBy<NewsArticle> { it.sourceTier.ordinal }
                    .thenBy { it.clickbaitScore }.thenByDescending { it.publishedAt }.thenBy { it.id })
                inserts.add(best.copy(reliability = ReliabilityResolver.resolve(best.sourceTier, best.clickbaitScore, sources)))
            }
        }
        return PreparedNews(inserts, updates)
    }

    private fun duplicate(first: NewsArticle, second: NewsArticle): Boolean =
        ArticleDeduplicator.isDuplicate(first.normalizedUrl, first.normalizedTitle, second.normalizedUrl, second.normalizedTitle)
}
