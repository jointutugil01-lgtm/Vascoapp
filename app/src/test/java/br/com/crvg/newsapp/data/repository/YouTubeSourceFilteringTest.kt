package br.com.crvg.newsapp.data.repository

import br.com.crvg.newsapp.data.remote.FeedFetchResult
import br.com.crvg.newsapp.data.remote.RssItem
import br.com.crvg.newsapp.domain.filter.MutedKeywordsFilter
import br.com.crvg.newsapp.domain.model.NewsSource
import br.com.crvg.newsapp.domain.model.SourceTier
import org.junit.Assert.assertEquals
import org.junit.Test

class YouTubeSourceFilteringTest {
    @Test fun multiClubChannelsOnlyKeepVascoHeadlines() {
        val now = 1_800_000_000_000L
        val source = NewsSource("youtube-cazetv", "CazéTV", "https://youtube.test/feed", SourceTier.TIER_3)
        val feed = FeedFetchResult.Success(source, listOf(
            RssItem("Jogo ao vivo hoje", "", "https://youtube.test/other", now - 1_000, null, true),
            RssItem("Vasco vence no Carioca", "", "https://youtube.test/vasco", now - 1_000, null, true)
        ))
        val articles = NewsProcessor(MutedKeywordsFilter()).prepare(listOf(feed), emptyList(), emptyList(), now).newArticles
        assertEquals(listOf("Vasco vence no Carioca"), articles.map { it.title })
    }
}
