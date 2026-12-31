package br.com.crvg.newsapp.domain.filter

import br.com.crvg.newsapp.domain.model.NewsCategory
import br.com.crvg.newsapp.domain.model.ReliabilityBadge
import br.com.crvg.newsapp.domain.model.SourceTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ClubFiltersTest {
    @Test fun strictFilterUsesNormalizedTokens() {
        assertTrue(StrictClubFilter.accepts("Gigante da Colina vence", ""))
        assertTrue(StrictClubFilter.accepts("Cruz-maltino", "CRVG vence"))
        assertTrue(StrictClubFilter.accepts("Notícias", "Torcida cruzmaltina", SourceTier.TIER_1))
        assertFalse(StrictClubFilter.accepts("Notícias", "Torcida cruzmaltina", SourceTier.TIER_3))
        assertFalse(StrictClubFilter.accepts("Vascão vence", "Outro clube"))
        assertFalse(StrictClubFilter.accepts("Vasconcelos", "Notícia"))
    }

    @Test fun categoryUsesKeywordsAndPriority() {
        assertEquals(NewsCategory.BASE, CategoryClassifier.classify("Vasco Sub20 vence", ""))
        assertEquals(NewsCategory.FEMININO, CategoryClassifier.classify("Vasco feminino vence", ""))
        assertEquals(NewsCategory.AREIA, CategoryClassifier.classify("Vasco futebol de areia", ""))
        assertEquals(NewsCategory.PROFISSIONAL, CategoryClassifier.classify("Vasco anuncia novidade", ""))
        assertEquals(NewsCategory.PROFISSIONAL, CategoryClassifier.classify("Profissional base", ""))
    }

    @Test fun clickbaitIsCappedAndThresholdIsInclusive() {
        assertEquals(100, AntiClickbaitFilter.score("BOMBA URGENTE VEJA QUEM!!!"))
        assertEquals(50, AntiClickbaitFilter.score("VASCO!!"))
        assertTrue(AntiClickbaitFilter.isHigh(50))
        assertFalse(AntiClickbaitFilter.isHigh(49))
        assertEquals(0, AntiClickbaitFilter.score("Vasco vence partida"))
    }

    @Test fun deduplicationNormalizesTrackingAndTitles() {
        val url = ArticleDeduplicator.normalizeUrl("https://EXAMPLE.com:443/news/?utm_source=x&x=1&fbclid=y#part")
        assertEquals("https://example.com/news?x=1", url)
        assertEquals(64, ArticleDeduplicator.articleId(url).length)
        assertEquals(1.0, ArticleDeduplicator.titleSimilarity("Vasco vence!", "vasco vence"), 0.0)
        assertEquals(0.0, ArticleDeduplicator.titleSimilarity("", ""), 0.0)
        assertEquals(0.0, ArticleDeduplicator.titleSimilarity("Vasco vence", "Time treina"), 0.0)
    }

    @Test fun textAfterTheDashIsPartOfTheStory() {
        assertEquals("vasco x santos ingressos", ArticleDeduplicator.normalizeHeadline("Vasco x Santos - ingressos"))
        assertTrue(ArticleDeduplicator.titleSimilarity("Vasco x Santos - ingressos", "Vasco x Santos - escalação") < ArticleDeduplicator.TITLE_THRESHOLD)
    }

    @Test fun commonExpressionsDoNotChangeTheCategory() {
        assertEquals(NewsCategory.PROFISSIONAL, CategoryClassifier.classify("Vasco monta time com base no estudo do rival", ""))
        assertEquals(NewsCategory.BASE, CategoryClassifier.classify("Vasco estreia na Copinha", ""))
        assertEquals(NewsCategory.BASE, CategoryClassifier.classify("Joia da base renova", ""))
    }

    @Test fun similarWordsAreNotRumors() {
        listOf("Procurador denuncia jogador do Vasco", "Vasco faz jogo interessante").forEach {
            assertEquals(it, ReliabilityBadge.NEUTRO, ReliabilityResolver.resolve(SourceTier.TIER_3, 0, setOf("a"), it))
        }
    }

    @Test fun onlyOfficialSourcesAndExplicitRumorsReceiveStatusBadges() {
        assertEquals(ReliabilityBadge.NEUTRO, ReliabilityResolver.resolve(SourceTier.TIER_1, 100, setOf("a")))
        assertEquals(ReliabilityBadge.NEUTRO, ReliabilityResolver.resolve(SourceTier.TIER_3, 100, setOf("a", "b")))
        assertEquals(ReliabilityBadge.NEUTRO, ReliabilityResolver.resolve(SourceTier.TIER_2, 49, setOf("a")))
        assertEquals(ReliabilityBadge.OFICIAL, ReliabilityResolver.resolve(SourceTier.TIER_1, 0, setOf("vascotv"), isOfficialVascoSource = true))
        assertEquals(ReliabilityBadge.NEUTRO, ReliabilityResolver.resolve(SourceTier.TIER_3, 0, setOf("a")))
        assertEquals(ReliabilityBadge.RUMOR, ReliabilityResolver.resolve(
            SourceTier.TIER_3, 0, setOf("a"), "Vasco negocia reforço"
        ))
    }

    @Test fun headlineDedupStripsOutletAndAccents() {
        assertEquals("vasco negocia reforco", ArticleDeduplicator.normalizeHeadline("Vasco negocia reforço - ge"))
        assertEquals(1.0, ArticleDeduplicator.titleSimilarity("Vasco negocia reforço - ge", "VASCO NEGOCIA REFORCO - NETVASCO"), 0.0)
    }

    @Test fun tierOneAndCorroboratedReportsNeverShowRumor() {
        assertEquals(ReliabilityBadge.NEUTRO, ReliabilityResolver.resolve(SourceTier.TIER_1, 0, setOf("ge"), "Vasco negocia reforço"))
        assertEquals(ReliabilityBadge.NEUTRO, ReliabilityResolver.resolve(SourceTier.TIER_2, 0, setOf("ge", "netvasco"), "Vasco negocia reforço"))
        assertEquals(ReliabilityBadge.NEUTRO, ReliabilityResolver.resolve(SourceTier.TIER_3, 0, setOf("google"), "Vasco negocia reforço", sourceCount = 2))
    }
}
