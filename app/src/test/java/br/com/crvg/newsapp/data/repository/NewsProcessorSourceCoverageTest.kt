package br.com.crvg.newsapp.data.repository

import br.com.crvg.newsapp.data.remote.FeedFetchResult
import br.com.crvg.newsapp.data.remote.RssItem
import br.com.crvg.newsapp.domain.filter.MutedKeywordsFilter
import br.com.crvg.newsapp.domain.model.NewsSource
import br.com.crvg.newsapp.domain.model.SourceTier
import org.junit.Assert.assertEquals
import org.junit.Test

class NewsProcessorSourceCoverageTest {
    @Test fun deduplicatedStoryRetainsDistinctSourceCoverageForRanking() {
        val now = 1_800_000_000_000L
        val primary = NewsSource("ge", "ge · Vasco", "https://ge.test/rss", SourceTier.TIER_1)
        val secondary = NewsSource("google", "Google Notícias · Vasco", "https://example.test/rss", SourceTier.TIER_3)
        val title = "Vasco negocia reforço para a temporada"
        val feeds = listOf(
            FeedFetchResult.Success(primary, listOf(RssItem(title, "", "https://ge.test/story", now - 60_000, null))),
            FeedFetchResult.Success(secondary, listOf(RssItem(title, "", "https://google.test/story", now - 60_000, null)))
        )
        val prepared = NewsProcessor(MutedKeywordsFilter()).prepare(feeds, emptyList(), emptyList(), now)
        assertEquals(1, prepared.newArticles.size)
        assertEquals(setOf("ge", "google"), prepared.sourceCoverage[prepared.newArticles.single().id])
    }

    @Test fun sourceAssociationsRemainCorroboratedAfterAnotherSync() {
        val now = 1_800_000_000_000L
        val article = br.com.crvg.newsapp.domain.model.NewsArticle(
            id = "existing", title = "Vasco negocia reforço para a temporada", normalizedTitle = "vasco negocia reforco para a temporada", summary = "",
            url = "https://ge.test/story", normalizedUrl = "https://ge.test/story", sourceId = "ge", sourceName = "ge · Vasco",
            sourceTier = SourceTier.TIER_1, category = br.com.crvg.newsapp.domain.model.NewsCategory.PROFISSIONAL,
            reliability = br.com.crvg.newsapp.domain.model.ReliabilityBadge.NEUTRO, clickbaitScore = 0, publishedAt = now - 60_000, fetchedAt = now - 60_000
        )
        val secondary = NewsSource("netvasco", "NETVASCO", "https://netvasco.test/rss", SourceTier.TIER_1)
        val feed = FeedFetchResult.Success(secondary, listOf(RssItem(article.title, "", "https://netvasco.test/story", now - 60_000, null)))
        val prepared = NewsProcessor(MutedKeywordsFilter()).prepare(listOf(feed), listOf(article), emptyList(), now, mapOf(article.id to setOf("ge")))
        assertEquals(setOf("ge", "netvasco"), prepared.sourceCoverage[article.id])
        // Duas fontes de imprensa corroboram a notícia, mas não a tornam oficial do clube.
        assertEquals(null, prepared.reliabilityUpdates[article.id])
    }
}
