package br.com.crvg.newsapp.worker

import br.com.crvg.newsapp.domain.filter.ArticleDeduplicator
import br.com.crvg.newsapp.domain.filter.HumorClassifier
import br.com.crvg.newsapp.domain.filter.NotificationPriorityScorer
import br.com.crvg.newsapp.domain.model.NewsArticle
import br.com.crvg.newsapp.domain.model.ReliabilityBadge
import br.com.crvg.newsapp.domain.util.NewsFeedRanking
import br.com.crvg.newsapp.domain.filter.QuietHoursPolicy
import java.time.Instant
import java.time.ZoneId

data class NotificationDecision(val article: NewsArticle?, val score: Int)
data class NotifiedTopic(val normalizedTitle: String, val notifiedAt: Long)

object NewsNotificationThrottle {
    const val COOLDOWN_MS = 75L * 60 * 1000
    const val MAX_AGE_MS = 3L * 60 * 60 * 1000
    const val CLUSTER_WINDOW_MS = 6L * 60 * 60 * 1000
    const val DAILY_CAP = 5
    const val SCORE_THRESHOLD = 50
    val ZONE: ZoneId = QuietHoursPolicy.CLUB_ZONE
    fun select(
        articles: List<NewsArticle>, now: Long, lastNotifiedAt: Long, dailyCount: Int, recentTopics: List<NotifiedTopic> = emptyList()
    ): NotificationDecision {
        if (dailyCount >= DAILY_CAP || lastNotifiedAt > 0 && now - lastNotifiedAt < COOLDOWN_MS) return NotificationDecision(null, 0)
        val recent = articles.filter { it.publishedAt <= now && now - it.publishedAt <= MAX_AGE_MS && it.reliability != ReliabilityBadge.RUMOR &&
            !HumorClassifier.isHumor(it) }
        val activeTopics = recentTopics.filter { now - it.notifiedAt >= 0 && now - it.notifiedAt < CLUSTER_WINDOW_MS }.map { it.normalizedTitle }
        val scored = recent.map { article ->
            // Notícias iguais já foram reunidas em NewsProcessor, que conta as fontes.
            article to NotificationPriorityScorer.score(article, article.sourceCount)
        }.filter { (_, score) -> score >= SCORE_THRESHOLD }
            .filterNot { (article, _) -> activeTopics.any { previous ->
                ArticleDeduplicator.titleSimilarity(article.normalizedTitle, previous) >= 0.72
            } }
        val rankIndex = NewsFeedRanking.sort(recent, now).mapIndexed { index, article -> article.id to index }.toMap()
        val best = scored.maxWithOrNull(compareBy<Pair<NewsArticle, Int>> { it.second }
            .thenBy { -(rankIndex[it.first.id] ?: Int.MAX_VALUE) })
        return NotificationDecision(best?.first, best?.second ?: 0)
    }
    fun dayKey(now: Long): String = Instant.ofEpochMilli(now).atZone(ZONE).toLocalDate().toString()
}
