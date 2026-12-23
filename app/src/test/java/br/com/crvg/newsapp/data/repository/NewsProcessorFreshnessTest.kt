package br.com.crvg.newsapp.data.repository

import br.com.crvg.newsapp.data.remote.FeedFetchResult
import br.com.crvg.newsapp.data.remote.RssItem
import br.com.crvg.newsapp.domain.filter.MutedKeywordsFilter
import br.com.crvg.newsapp.domain.model.NewsSource
import br.com.crvg.newsapp.domain.model.SourceTier
import org.junit.Assert.assertEquals
import org.junit.Test

class NewsProcessorFreshnessTest {
    @Test fun dropsEightAndSixtyDayOldItemsBeforeProcessing() {
        val now = 1_800_000_000_000L
        val source = NewsSource("ge", "ge · Vasco", "https://example.test/rss", SourceTier.TIER_1)
        val items = listOf(
            RssItem("Vasco vence partida", "", "https://example.test/8", now - 8L * 24 * 60 * 60 * 1000, null),
            RssItem("Vasco anuncia reforço", "", "https://example.test/60", now - 60L * 24 * 60 * 60 * 1000, null),
            RssItem("Vasco treina hoje", "", "https://example.test/7", now - 7L * 24 * 60 * 60 * 1000, null)
        )
        val prepared = NewsProcessor(MutedKeywordsFilter()).prepare(
            listOf(FeedFetchResult.Success(source, items)), emptyList(), emptyList(), now
        )
        assertEquals(listOf("https://example.test/7"), prepared.newArticles.map { it.url })
    }
}
