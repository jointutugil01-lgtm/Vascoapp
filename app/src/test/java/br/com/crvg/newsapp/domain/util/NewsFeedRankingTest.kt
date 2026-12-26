package br.com.crvg.newsapp.domain.util

import br.com.crvg.newsapp.domain.model.*
import org.junit.Assert.assertEquals
import org.junit.Test

class NewsFeedRankingTest {
    private val now = 2_000_000_000L

    @Test fun corroborationRanksAheadOfSingleSourceNoiseInsideSameFreshnessWindow() {
        val noise = article("noise", SourceTier.TIER_3, sources = 1, published = now - 60_000)
        val corroborated = article("corroborated", SourceTier.TIER_2, sources = 3, published = now - 120_000)
        val official = article("official", SourceTier.TIER_1, sources = 1, published = now - 180_000, badge = ReliabilityBadge.OFICIAL)
        assertEquals(listOf("official", "corroborated", "noise"), NewsFeedRanking.sort(listOf(noise, corroborated, official), now).map { it.id })
    }

    @Test fun freshCorroboratedReportingBeatsStaleTierOneArticle() {
        val stale = article("stale", SourceTier.TIER_1, sources = 1, published = now - 30L * 60 * 60 * 1000)
        val fresh = article("fresh", SourceTier.TIER_2, sources = 2, published = now - 10 * 60 * 1000)
        assertEquals(listOf("fresh", "stale"), NewsFeedRanking.sort(listOf(stale, fresh), now).map { it.id })
    }

    @Test fun videoUploadsAreInterleavedWithReporting() {
        val feed = listOf(
            article("v1", SourceTier.TIER_1, 1, now, video = true),
            article("v2", SourceTier.TIER_1, 1, now - 1, video = true),
            article("v3", SourceTier.TIER_1, 1, now - 2, video = true),
            article("n1", SourceTier.TIER_2, 1, now - 3),
            article("n2", SourceTier.TIER_2, 1, now - 4),
            article("n3", SourceTier.TIER_2, 1, now - 5)
        )
        val ids = NewsFeedRanking.sort(feed, now).map { it.id }
        assertEquals(listOf("n1", "n2", "v1", "n3", "v2", "v3"), ids)
    }

    @Test fun videoInterleavingNeverMovesOlderStoriesAheadOfFreshNews() {
        val freshNews = article("fresh", SourceTier.TIER_3, 1, now - 30_000)
        val olderVideo = article("older-video", SourceTier.TIER_1, 1, now - 8 * 60 * 60 * 1000, video = true)
        assertEquals(listOf("fresh", "older-video"), NewsFeedRanking.sort(listOf(olderVideo, freshNews), now).map { it.id })
    }

    private fun article(id: String, tier: SourceTier, sources: Int, published: Long, badge: ReliabilityBadge = ReliabilityBadge.NEUTRO, video: Boolean = false) =
        NewsArticle(id, id, id, "", url = "https://example.test/$id", normalizedUrl = id, sourceId = id, sourceName = id,
            sourceTier = tier, category = NewsCategory.PROFISSIONAL, reliability = badge, clickbaitScore = 0, publishedAt = published,
            fetchedAt = published, sourceCount = sources, isVideo = video)
}
