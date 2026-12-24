package br.com.crvg.newsapp.domain

import br.com.crvg.newsapp.domain.model.*
import br.com.crvg.newsapp.domain.util.DecisiveDay
import br.com.crvg.newsapp.domain.util.ClubCrestSlug
import br.com.crvg.newsapp.domain.util.PressConferenceDigest
import br.com.crvg.newsapp.domain.util.TransferTracker
import org.junit.Assert.*
import org.junit.Test

class Wave2IntelligenceTest {
    @Test fun transferStagesAreDeterministic() {
        assertEquals(TransferTracker.Stage.SONDAGEM, TransferTracker.classify("Vasco faz sondagem por atacante"))
        assertEquals(TransferTracker.Stage.PROPOSTA, TransferTracker.classify("Vasco envia proposta"))
        assertEquals(TransferTracker.Stage.AVANCADO, TransferTracker.classify("Negociação avançada"))
        assertEquals(TransferTracker.Stage.FECHADO, TransferTracker.classify("Negócio fechado e jogador assinou"))
        assertEquals(TransferTracker.Stage.MELOU, TransferTracker.classify("Negócio melou"))
        assertNull(TransferTracker.classify("Vasco anuncia novidades no treino"))
        val grouped = TransferTracker.group(listOf(
            article("Vasco faz sondagem por João Silva", "ge"),
            article("Vasco envia proposta por João Silva", "lance")
        )).single()
        assertEquals(TransferTracker.Stage.PROPOSTA, grouped.stage)
        assertEquals(2, grouped.articles.size)
    }

    @Test fun pressConferenceDetectionCountsDistinctSources() {
        val items = listOf(article("coletiva com técnico", "ge", 2), article("VascoTV transmite entrevista coletiva", "vascotv"))
        val digest = PressConferenceDigest.create(items)
        assertNotNull(digest)
        assertEquals(2, digest?.sourceCount)
        assertEquals("coletiva com técnico", digest?.articles?.first()?.title)
        assertNull(PressConferenceDigest.create(listOf(article("Vasco vence jogo", "ge"))))
    }

    @Test fun decisiveMatchesAreDerbiesOrKnockoutsOnly() {
        assertEquals("Clássico", DecisiveDay.label(match("Flamengo", "Brasileirão")))
        assertEquals("Jogo decisivo", DecisiveDay.label(match("Bangu", "Semifinal")))
        assertNull(DecisiveDay.label(match("Bangu", "Brasileirão")))
    }

    @Test fun crestSlugsAreAsciiDrawableNames() {
        assertEquals("sao_paulo", ClubCrestSlug.from("São Paulo"))
        assertEquals("atletico_mg", ClubCrestSlug.from("Atlético-MG"))
        assertEquals("madureira", ClubCrestSlug.from("Madureira"))
    }

    private fun match(opponent: String, competition: String) = MatchEvent("id", opponent, competition, 10L, updatedAt = 0L)
    private fun article(title: String, source: String, sourceCount: Int = 1) = NewsArticle(
        id = "$source-$title", title = title, normalizedTitle = title.lowercase(), summary = "", url = "https://example.com/$source",
        normalizedUrl = "https://example.com/$source", sourceId = source, sourceName = source, sourceTier = SourceTier.TIER_2,
        category = NewsCategory.PROFISSIONAL, reliability = ReliabilityBadge.NEUTRO, clickbaitScore = 0,
        publishedAt = 0, fetchedAt = 0, isVideo = true, sourceCount = sourceCount
    )
}
