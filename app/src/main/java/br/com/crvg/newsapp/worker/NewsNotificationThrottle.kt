package br.com.crvg.newsapp.worker

import br.com.crvg.newsapp.domain.filter.ArticleDeduplicator
import br.com.crvg.newsapp.domain.filter.NotificationPriorityScorer
import br.com.crvg.newsapp.domain.model.NewsArticle
import br.com.crvg.newsapp.domain.model.ReliabilityBadge
import br.com.crvg.newsapp.domain.util.NewsFeedRanking
import br.com.crvg.newsapp.domain.filter.QuietHoursPolicy
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class NotificationDecision(val article: NewsArticle?, val score: Int)
data class NotifiedTopic(val normalizedTitle: String, val notifiedAt: Long)

object NewsNotificationThrottle {
    const val COOLDOWN_MS = 75L * 60 * 1000
    const val MAX_AGE_MS = 3L * 60 * 60 * 1000
    const val CLUSTER_WINDOW_MS = 6L * 60 * 60 * 1000
    const val DAILY_CAP = 5
    const val SCORE_THRESHOLD = 55
    val ZONE: ZoneId = QuietHoursPolicy.CLUB_ZONE
    fun select(
        articles: List<NewsArticle>, now: Long, lastNotifiedAt: Long, dailyCount: Int,
        lastNotifiedTitle: String?, lastClusterNotifiedAt: Long,
        recentTopics: List<NotifiedTopic> = listOfNotNull(lastNotifiedTitle?.let { NotifiedTopic(it, lastClusterNotifiedAt) }),
        sourceCoverage: Map<String, Int> = emptyMap()
    ): NotificationDecision {
        if (dailyCount >= DAILY_CAP || lastNotifiedAt > 0 && now - lastNotifiedAt < COOLDOWN_MS) return NotificationDecision(null, 0)
        val recent = articles.filter { it.publishedAt <= now && now - it.publishedAt <= MAX_AGE_MS && it.reliability != ReliabilityBadge.RUMOR }
        val activeTopics = recentTopics.filter { now - it.notifiedAt >= 0 && now - it.notifiedAt < CLUSTER_WINDOW_MS }.map { it.normalizedTitle }
        val scored = recent.map { article ->
            val distinctSources = recent.filter { other ->
                other.id != article.id && other.sourceId != null && other.sourceId != article.sourceId &&
                    ArticleDeduplicator.titleSimilarity(article.normalizedTitle, other.normalizedTitle) >= 0.72
            }.mapNotNull { it.sourceId }.toSet() + listOfNotNull(article.sourceId)
            val coverage = maxOf(sourceCoverage[article.id] ?: 1, article.sourceCount, distinctSources.size)
            article to NotificationPriorityScorer.score(article, coverage)
        }.filter { (_, score) -> score >= SCORE_THRESHOLD }
            .filterNot { (article, _) -> activeTopics.any { previous ->
                ArticleDeduplicator.titleSimilarity(article.normalizedTitle, previous) >= 0.72
            } }
        val rankIndex = NewsFeedRanking.sort(recent, now).mapIndexed { index, article -> article.id to index }.toMap()
        val best = scored.maxWithOrNull(compareBy<Pair<NewsArticle, Int>> { it.second }
            .thenBy { -(rankIndex[it.first.id] ?: Int.MAX_VALUE) })
        return NotificationDecision(best?.first, best?.second ?: 0)
    }
    fun dayKey(now: Long): String = LocalDate.ofInstant(Instant.ofEpochMilli(now), ZONE).toString()
}
