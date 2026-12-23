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
        assertEquals(2, prepared.sourceCoverage[prepared.newArticles.single().id])
    }
}
