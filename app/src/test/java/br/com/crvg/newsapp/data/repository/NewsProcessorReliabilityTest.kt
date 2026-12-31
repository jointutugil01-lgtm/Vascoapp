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

    @Test fun genericTierOneSourceDoesNotReceiveAnOfficialBadge() {
        val now = 1_800_000_000_000L
        val source = NewsSource("ge", "ge · Vasco", "https://ge.test/rss", SourceTier.TIER_1)
        val feed = FeedFetchResult.Success(source, listOf(RssItem("Vasco vence no Carioca", "", "https://ge.test/story", now - 1_000, null)))
        assertEquals(ReliabilityBadge.NEUTRO, NewsProcessor(MutedKeywordsFilter()).prepare(listOf(feed), emptyList(), emptyList(), now).newArticles.single().reliability)
    }

    @Test fun vascoTvReceivesOfficialBadgeWhenThereIsNoRumorCue() {
        val now = 1_800_000_000_000L
        val source = NewsSource("youtube-vascotv", "VascoTV", "https://youtube.test/feed", SourceTier.TIER_1)
        val feed = FeedFetchResult.Success(source, listOf(RssItem("Bastidores da vitória", "", "https://youtube.test/video", now - 1_000, null, true)))
        val article = NewsProcessor(MutedKeywordsFilter()).prepare(listOf(feed), emptyList(), emptyList(), now).newArticles.single()
        assertEquals(ReliabilityBadge.OFICIAL, article.reliability)
        org.junit.Assert.assertTrue(article.isVideo)
    }

    @Test fun pressAboutTheClubNeverReceivesOfficialBadge() {
        val now = 1_800_000_000_000L
        listOf("ge-vasco", "netvasco").forEach { id ->
            val source = NewsSource(id, id, "https://$id.test/rss", SourceTier.TIER_1)
            listOf("Vasco vence no Carioca", "Vasco negocia contratação de atacante").forEach { title ->
                val feed = FeedFetchResult.Success(source, listOf(RssItem(title, "", "https://$id.test/story", now - 1_000, null)))
                val article = NewsProcessor(MutedKeywordsFilter()).prepare(listOf(feed), emptyList(), emptyList(), now).newArticles.single()
                assertEquals(ReliabilityBadge.NEUTRO, article.reliability)
            }
        }
    }
}
