package br.com.crvg.newsapp.data.repository

import br.com.crvg.newsapp.data.remote.FeedFetchResult
import br.com.crvg.newsapp.data.remote.RssItem
import br.com.crvg.newsapp.domain.filter.MutedKeywordsFilter
import br.com.crvg.newsapp.domain.model.NewsSource
import br.com.crvg.newsapp.domain.model.ReliabilityBadge
import br.com.crvg.newsapp.domain.model.SourceTier
import org.junit.Assert.assertEquals
import org.junit.Test

class NewsProcessorReliabilityTest {
    private fun prepare(title: String): ReliabilityBadge {
        val now = 1_800_000_000_000L
        val source = NewsSource("google", "Google Notícias · Vasco", "https://news.google.com/rss", SourceTier.TIER_3)
        val feed = FeedFetchResult.Success(
            source,
            listOf(RssItem(title, "Notícia sobre o Vasco.", "https://news.google.com/rss/articles/$now", now - 60_000, null))
        )
        return NewsProcessor(MutedKeywordsFilter()).prepare(listOf(feed), emptyList(), emptyList(), now)
            .newArticles.single().reliability
    }

    @Test fun historyDoesNotBecomeRumorDuringIngestion() {
        assertEquals(ReliabilityBadge.NEUTRO, prepare("Histórico do Vasco no Campeonato Carioca"))
    }

    @Test fun opinionAnalysisDoesNotBecomeRumorDuringIngestion() {
        assertEquals(ReliabilityBadge.NEUTRO, prepare("Vasco: Fabrício Bruno seria uma boa contratação? Felipe Barros analisa"))
    }

    @Test fun explicitTransferSearchBecomesRumorDuringIngestion() {
        assertEquals(ReliabilityBadge.RUMOR, prepare("Vasco volta a procurar o Cruzeiro por Fabrício Bruno"))
    }
}
