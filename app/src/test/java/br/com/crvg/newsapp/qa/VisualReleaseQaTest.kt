package br.com.crvg.newsapp.qa

import br.com.crvg.newsapp.data.local.DefaultMatches
import br.com.crvg.newsapp.data.remote.FeedFetchResult
import br.com.crvg.newsapp.data.remote.RssItem
import br.com.crvg.newsapp.data.repository.NewsProcessor
import br.com.crvg.newsapp.domain.filter.*
import br.com.crvg.newsapp.domain.model.NewsSource
import br.com.crvg.newsapp.domain.model.SourceTier
import br.com.crvg.newsapp.domain.util.ShareFormatter
import org.junit.Assert.*
import org.junit.Test

class VisualReleaseQaTest {
    @Test fun strictFilterRequiresClubInTitleExceptTierOne() {
        assertFalse(StrictClubFilter.accepts("Athletico-PR vence", "Jogo no campeonato", SourceTier.TIER_1))
        assertFalse(StrictClubFilter.accepts("Athletico-PR vence", "Vasco joga amanhã", SourceTier.TIER_3))
        assertTrue(StrictClubFilter.accepts("Notícias do elenco", "Treino em São Januário", SourceTier.TIER_1))
        assertTrue(StrictClubFilter.accepts("Vasco anuncia elenco", "", SourceTier.TIER_3))
        assertFalse(StrictClubFilter.accepts("Vasconcelos anuncia elenco", "", SourceTier.TIER_1))
    }

    @Test fun removesGoogleOutletSuffix() {
        val result = GoogleHeadlineCleaner.clean("Vasco vence - NETVASCO")
        assertEquals("Vasco vence", result.title)
        assertEquals("NETVASCO", result.outlet)
        assertEquals(null, GoogleHeadlineCleaner.clean("Vasco vence").outlet)
    }

    @Test fun seedIsIdempotentAndChronological() {
        val all = DefaultMatches.all
        val ids = all.map { it.id }.toSet()
        assertEquals(all.size, ids.size)
        assertTrue(DefaultMatches.missing(ids).isEmpty())
        assertEquals(all.size, DefaultMatches.missing(emptySet()).size)
        val first = all.filter { it.kickoffEpochMs >= 1798000000000L }.minByOrNull { it.kickoffEpochMs }!!
        assertEquals("Madureira", first.opponent)
        val next = all.filter { it.kickoffEpochMs > first.kickoffEpochMs }.minByOrNull { it.kickoffEpochMs }!!
        assertEquals("Boavista", next.opponent)
        assertEquals("Vasco × Madureira", first.pairing)
        assertEquals("Boavista × Vasco", next.pairing)
    }

    @Test fun cariocaVenuesFollowProvidedFixtures() {
        val venues = DefaultMatches.all.filter { it.competition.startsWith("Carioca") }
            .associate { it.opponent to it.venue }
        assertEquals(mapOf(
            "Madureira" to "Arena da Amazônia • Manaus",
            "Boavista" to "Elcyr Resende • Bacaxá",
            "Botafogo" to "Local a definir",
            "Fluminense" to "Maracanã (previsto)",
            "Americano" to "Local a definir",
            "Portuguesa-RJ" to "São Januário (previsto)"
        ), venues)
    }

    @Test fun canonicalTrackingDoesNotDuplicateAcrossSyncs() {
        val source = NewsSource("ge", "ge", "https://example.com/rss", SourceTier.TIER_1)
        fun item(url: String) = RssItem("Vasco vence", "", url, 1000L, null)
        val processor = NewsProcessor(MutedKeywordsFilter())
        val first = processor.prepare(listOf(FeedFetchResult.Success(source, listOf(
            item("https://example.com/story?utm_source=x&id=1&fbclid=y"),
            item("https://example.com/story?id=1&gclid=z")
        ))), emptyList(), emptyList(), 1000L)
        assertEquals(1, first.newArticles.size)
        val second = processor.prepare(listOf(FeedFetchResult.Success(source, listOf(
            item("https://example.com/story?gclid=z&id=1")
        ))), first.newArticles, emptyList(), 2000L)
        assertTrue(second.newArticles.isEmpty())
        assertEquals("https://example.com/story?a=1&z=2", ShareFormatter.normalizeUrl(
            "https://example.com/story/?z=2&utm_medium=x&a=1#top"))
    }

    @Test fun defaultKeywordsAreAlwaysBlocked() {
        val filter = MutedKeywordsFilter()
        listOf("bet", "betano", "apostas", "cassino").forEach {
            assertTrue(filter.isBlocked("Vasco " + it, ""))
        }
        assertFalse(filter.isBlocked("Vasco futebol", ""))
    }
}
