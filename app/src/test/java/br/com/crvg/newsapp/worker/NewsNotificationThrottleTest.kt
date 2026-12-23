package br.com.crvg.newsapp.worker

import br.com.crvg.newsapp.domain.filter.TextNormalizer
import br.com.crvg.newsapp.domain.model.*
import org.junit.Assert.*
import org.junit.Test

class NewsNotificationThrottleTest {
    private fun article(id: String, title: String, published: Long, source: String = id) = NewsArticle(
        id = id, title = title, normalizedTitle = TextNormalizer.normalize(title), summary = "", url = "https://$id.test",
        normalizedUrl = "https://$id.test", sourceId = source, sourceName = source, sourceTier = SourceTier.TIER_1,
        category = NewsCategory.PROFISSIONAL, reliability = ReliabilityBadge.RUMOR, clickbaitScore = 0,
        publishedAt = published, fetchedAt = published
    )
    @Test fun burstOfFifteenProducesOneSelectedArticle() {
        val now = 10_000_000L
        val batch = (1..15).map { article("$it", "Vasco oficializa reforço", now - 60_000) }
        assertNotNull(NewsNotificationThrottle.select(batch, now, 0, 0, null, 0).article)
    }
    @Test fun articlesOlderThanThreeHoursAreIgnored() {
        val now = 10_000_000L
        assertNull(NewsNotificationThrottle.select(listOf(article("old", "Vasco anuncia reforço", now - NewsNotificationThrottle.MAX_AGE_MS - 1)), now, 0, 0, null, 0).article)
    }
    @Test fun activeCooldownAndReachedDailyCapBlockNotifications() {
        val now = 10_000_000L
        val batch = listOf(article("a", "Vasco oficial reforço", now - 1_000))
        assertNull(NewsNotificationThrottle.select(batch, now, now - 1, 0, null, 0).article)
        assertNull(NewsNotificationThrottle.select(batch, now, 0, 5, null, 0).article)
    }
    @Test fun previouslyNotifiedTopicIsDeduplicatedForSixHours() {
        val now = 10_000_000L
        val batch = listOf(article("a", "Vasco oficial reforço", now - 1_000))
        val history = listOf(NotifiedTopic("vasco oficial reforco", now - 60_000))
        assertNull(NewsNotificationThrottle.select(batch, now, 0, 0, null, 0, history).article)
    }
}
