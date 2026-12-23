package br.com.crvg.newsapp.domain.filter

import br.com.crvg.newsapp.domain.model.ReliabilityBadge
import br.com.crvg.newsapp.domain.model.SourceTier
import org.junit.Assert.assertEquals
import org.junit.Test

class ReliabilityResolverTest {
    @Test fun historicalArticleIsNotRumor() {
        val result = ReliabilityResolver.resolve(
            SourceTier.TIER_3, 0, setOf("google"),
            "Histórico do Vasco no Campeonato Carioca"
        )
        assertEquals(ReliabilityBadge.NEUTRO, result)
    }

    @Test fun analysisAndOpinionQuestionIsNotRumor() {
        val result = ReliabilityResolver.resolve(
            SourceTier.TIER_3, 0, setOf("google"),
            "Fabrício Bruno seria uma boa contratação? Felipe Barros analisa"
        )
        assertEquals(ReliabilityBadge.NEUTRO, result)
    }

    @Test fun explicitSearchForTransferIsRumor() {
        val result = ReliabilityResolver.resolve(
            SourceTier.TIER_3, 0, setOf("google"),
            "Vasco volta a procurar o Cruzeiro por Fabrício Bruno"
        )
        assertEquals(ReliabilityBadge.RUMOR, result)
    }

    @Test fun genericTierThreeNewsDoesNotReceiveAnAlarmistBadge() {
        assertEquals(
            ReliabilityBadge.NEUTRO,
            ReliabilityResolver.resolve(SourceTier.TIER_3, 0, setOf("google"), "Vasco vence no Carioca")
        )
    }

    @Test fun unrelatedNewsFromOtherTrustedSourcesStaysNeutral() {
        assertEquals(ReliabilityBadge.NEUTRO,
            ReliabilityResolver.resolve(SourceTier.TIER_1, 0, setOf("ge"), "Vasco vence no Carioca"))
    }
}
