package br.com.crvg.newsapp.worker

import br.com.crvg.newsapp.data.repository.PreparedNews
import br.com.crvg.newsapp.domain.filter.TextNormalizer
import br.com.crvg.newsapp.domain.model.*
import org.junit.Assert.*
import org.junit.Test

class NewsNotificationThrottleTest {
    private fun article(id: String, title: String, published: Long, source: String = id) = NewsArticle(
        id = id, title = title, normalizedTitle = TextNormalizer.normalize(title), summary = "", url = "https://$id.test",
        normalizedUrl = "https://$id.test", sourceId = source, sourceName = source, sourceTier = SourceTier.TIER_1,
        category = NewsCategory.PROFISSIONAL, reliability = ReliabilityBadge.NEUTRO, clickbaitScore = 0,
        publishedAt = published, fetchedAt = published
    )
    @Test fun burstOfFifteenProducesOneSelectedArticle() {
        val now = 10_000_000L
        val batch = (1..15).map { article("$it", "Vasco oficializa reforço", now - 60_000) }
        assertNotNull(NewsNotificationThrottle.select(batch, now, 0, 0).article)
    }
    @Test fun articlesOlderThanThreeHoursAreIgnored() {
        val now = 10_000_000L
        assertNull(NewsNotificationThrottle.select(listOf(article("old", "Vasco anuncia reforço", now - NewsNotificationThrottle.MAX_AGE_MS - 1)), now, 0, 0).article)
    }
    @Test fun activeCooldownAndReachedDailyCapBlockNotifications() {
        val now = 10_000_000L
        val batch = listOf(article("a", "Vasco oficial reforço", now - 1_000))
        assertNull(NewsNotificationThrottle.select(batch, now, now - 1, 0).article)
        assertNull(NewsNotificationThrottle.select(batch, now, 0, 5).article)
    }
    @Test fun previouslyNotifiedTopicIsDeduplicatedForSixHours() {
        val now = 10_000_000L
        val batch = listOf(article("a", "Vasco oficial reforço", now - 1_000))
        val history = listOf(NotifiedTopic("vasco oficial reforco", now - 60_000))
        assertNull(NewsNotificationThrottle.select(batch, now, 0, 0, history).article)
    }

    @Test fun corroboratedRelevantStoryBeatsStaleTierOneAndRumorIsNeverNotified() {
        val now = 50_000_000L
        val staleTierOne = article("old", "Vasco confirma reforço", now - 2 * 60 * 60 * 1000, "ge").copy(sourceTier = SourceTier.TIER_1)
        val corroborated = article("new", "Vasco anuncia reforço", now - 20_000, "netvasco").copy(sourceTier = SourceTier.TIER_2, sourceCount = 2)
        val rumor = article("rumor", "Vasco negocia reforço", now - 10_000, "youtube-pedrosa").copy(sourceTier = SourceTier.TIER_2, reliability = ReliabilityBadge.RUMOR)
        val selected = NewsNotificationThrottle.select(listOf(staleTierOne, rumor, corroborated), now, 0, 0).article
        assertEquals("new", selected?.id)
    }

    @Test fun dayKeyChangesAtMidnightInBrasilia() {
        val beforeMidnight = java.time.Instant.parse("2027-01-14T02:59:59Z").toEpochMilli()
        assertEquals("2027-01-13", NewsNotificationThrottle.dayKey(beforeMidnight))
        assertEquals("2027-01-14", NewsNotificationThrottle.dayKey(beforeMidnight + 1_000))
    }

    @Test fun jokesNeverNotify() {
        val now = 20_000_000L
        val joke = article("meme", "Vasco anuncia reforço e torcida faz memes", now - 10_000).copy(sourceCount = 3)
        assertNull(NewsNotificationThrottle.select(listOf(joke), now, 0, 0).article)
    }

    @Test fun isolatedRumorCannotTriggerNotification() {
        val now = 20_000_000L
        val rumor = article("rumor", "Vasco negocia reforço", now - 10_000).copy(reliability = ReliabilityBadge.RUMOR)
        assertNull(NewsNotificationThrottle.select(listOf(rumor), now, 0, 0).article)
    }

    @Test fun importantStoryFromOneStrongSourceIsNotified() {
        val now = 20_000_000L
        val story = article("ge", "Vasco anuncia reforço", now - 10_000)
        assertEquals("ge", NewsNotificationThrottle.select(listOf(story), now, 0, 0).article?.id)
        assertNull(NewsNotificationThrottle.select(listOf(story.copy(sourceTier = SourceTier.TIER_2)), now, 0, 0).article)
        assertNull(NewsNotificationThrottle.select(listOf(article("x", "Vasco finalmente volta para casa", now - 10_000)), now, 0, 0).article)
    }

    @Test fun storyConfirmedLaterByAnotherSourceBecomesCandidate() {
        val now = 20_000_000L
        val first = article("a", "Vasco anuncia reforço", now - 60_000, "gazeta-vasco").copy(sourceTier = SourceTier.TIER_2)
        val news = PreparedNews(emptyList(), emptyMap(), mapOf("a" to setOf("gazeta-vasco", "jogada10-vasco")))
        assertNull(NewsNotificationThrottle.select(listOf(first), now, 0, 0).article)
        val candidates = NewsAlertDispatcher.candidates(emptyList(), listOf(first), emptyMap(), news)
        assertEquals("a", NewsNotificationThrottle.select(candidates, now, 0, 0).article?.id)
        // Nada novo na sincronização seguinte, e quem já leu não é avisado.
        assertTrue(NewsAlertDispatcher.candidates(emptyList(), listOf(first), news.sourceCoverage, news).isEmpty())
        assertTrue(NewsAlertDispatcher.candidates(emptyList(), listOf(first.copy(isRead = true)), emptyMap(), news).isEmpty())
    }
}
