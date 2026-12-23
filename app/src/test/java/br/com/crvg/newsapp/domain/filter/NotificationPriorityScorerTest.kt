package br.com.crvg.newsapp.domain.filter

import br.com.crvg.newsapp.domain.model.*
import org.junit.Assert.assertEquals
import org.junit.Test

class NotificationPriorityScorerTest {
    private fun article(title: String, tier: SourceTier = SourceTier.TIER_1) = NewsArticle(
        id = "a", title = title, normalizedTitle = TextNormalizer.normalize(title), summary = "", url = "https://a.test",
        normalizedUrl = "https://a.test", sourceId = "a", sourceName = "Fonte", sourceTier = tier,
        category = NewsCategory.PROFISSIONAL, reliability = ReliabilityBadge.RUMOR, clickbaitScore = 0,
        publishedAt = 1_000, fetchedAt = 1_000
    )
    @Test fun hotMultiSourceRumorQualifies() { assertEquals(85, NotificationPriorityScorer.score(article("Vasco negocia reforço"), 2)) }
    @Test fun opinionPieceIsPenalizedBelowThreshold() { assertEquals(10, NotificationPriorityScorer.score(article("Opinião sobre treino"), 1)) }
}
