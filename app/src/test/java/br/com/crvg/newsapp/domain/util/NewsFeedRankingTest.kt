package br.com.crvg.newsapp.domain.util

import br.com.crvg.newsapp.domain.model.*
import org.junit.Assert.assertEquals
import org.junit.Test

class NewsFeedRankingTest {
    @Test fun higherTierAndCorroboratedStoriesRankAheadOfSingleSourceNoise() {
        val noise = article("noise", SourceTier.TIER_3, sources = 1, published = 3)
        val corroborated = article("corroborated", SourceTier.TIER_2, sources = 3, published = 2)
        val official = article("official", SourceTier.TIER_1, sources = 1, published = 1, badge = ReliabilityBadge.OFICIAL)
        assertEquals(listOf("official", "corroborated", "noise"), NewsFeedRanking.sort(listOf(noise, corroborated, official)).map { it.id })
    }

    private fun article(id: String, tier: SourceTier, sources: Int, published: Long, badge: ReliabilityBadge = ReliabilityBadge.NEUTRO) =
        NewsArticle(id, id, id, "", url = "https://example.test/$id", normalizedUrl = id, sourceId = id, sourceName = id,
            sourceTier = tier, category = NewsCategory.PROFISSIONAL, reliability = badge, clickbaitScore = 0, publishedAt = published,
            fetchedAt = published, sourceCount = sources)
}
