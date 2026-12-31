package br.com.crvg.newsapp.domain.filter

import br.com.crvg.newsapp.domain.model.*
import org.junit.Assert.assertEquals
import org.junit.Test

class NotificationPriorityScorerTest {
    private fun article(title: String, tier: SourceTier = SourceTier.TIER_1) = NewsArticle(
        id = "a", title = title, normalizedTitle = TextNormalizer.normalize(title), summary = "", url = "https://a.test",
        normalizedUrl = "https://a.test", sourceId = "a", sourceName = "Fonte", sourceTier = tier,
        category = NewsCategory.PROFISSIONAL, reliability = ReliabilityBadge.RUMOR, clickbaitScore = 0,
        publishedAt = 1_000, fetchedAt = 1_000
    )
    @Test fun hotMultiSourceRumorQualifies() { assertEquals(85, NotificationPriorityScorer.score(article("Vasco negocia reforço"), 2)) }
    @Test fun opinionPieceIsPenalizedBelowThreshold() { assertEquals(10, NotificationPriorityScorer.score(article("Opinião sobre treino"), 1)) }

    private fun score(title: String, tier: SourceTier = SourceTier.TIER_1, sources: Int = 1) = NotificationPriorityScorer.score(article(title, tier), sources)

    @Test fun strongSourceAloneQualifiesOnlyWithAnImportantWord() {
        listOf("Vasco anuncia reforço", "Vasco abre negociação por atacante", "Meia deixa o Vasco", "Vasco renova com lateral",
            "Jogador sente dores na coluna e é desfalque", "Vasco vence e está na final do Carioca", "Justiça aprova recuperação judicial")
            .forEach { assertEquals(it, 50, score(it)) }
        assertEquals(40, score("Vasco anuncia reforço", SourceTier.TIER_2))
        assertEquals(75, score("Vasco anuncia reforço", SourceTier.TIER_2, sources = 2))
    }

    @Test fun partsOfWordsAndOtherMeaningsDoNotCount() {
        listOf("Vasco finalmente volta a jogar em casa", "Elenco descansa no final de semana", "Finalização é a arma do Vasco")
            .forEach { assertEquals(it, 25, score(it)) }
        assertEquals(35, score("Vasco abre venda de ingressos"))
        assertEquals(35, score("Veja imagens do final do treino"))
    }

    @Test fun severalImportantWordsCountOnce() { assertEquals(50, score("Oficial: Vasco anuncia contratação de reforço")) }
}
