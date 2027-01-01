package br.com.crvg.newsapp.domain

import br.com.crvg.newsapp.domain.model.MatchEvent
import br.com.crvg.newsapp.domain.util.DecisiveDay
import br.com.crvg.newsapp.domain.util.TransferTracker
import br.com.crvg.newsapp.domain.util.TransferTracker.Stage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MatchAndTransferLabelsTest {
    @Test fun transferStagesAreRecognized() {
        mapOf(
            "Vasco faz sondagem por atacante" to Stage.SONDAGEM, "Meia entra no radar do Vasco" to Stage.SONDAGEM,
            "Vasco envia proposta" to Stage.PROPOSTA, "Negociação avançada" to Stage.AVANCADO,
            "Vasco encaminha contratação de lateral" to Stage.AVANCADO, "Negócio fechado e jogador assinou" to Stage.FECHADO,
            "Vasco anuncia reforço" to Stage.FECHADO, "Negócio melou" to Stage.MELOU
        ).forEach { (title, stage) -> assertEquals(title, stage, TransferTracker.classify(title)) }
    }

    @Test fun ordinaryNewsGetsNoTransferLabel() {
        listOf("Vasco anuncia novidades no treino", "Vasco não vem bem no Carioca", "Diniz comanda treino fechado",
            "Time avançado cede espaços", "Torcedor interessado pode comprar", "Vasco negocia patrocínio máster",
            "Diniz explica proposta de jogo", "Justiça analisa proposta na recuperação judicial")
            .forEach { assertNull(it, TransferTracker.classify(it)) }
    }

    @Test fun decisiveMatchesAreDerbiesOrKnockoutsOnly() {
        assertEquals("Clássico", DecisiveDay.label(match("Flamengo", "Brasileirão • 5ª rodada")))
        assertEquals("Jogo decisivo", DecisiveDay.label(match("Bangu", "Carioca • Semifinal, ida")))
        assertEquals("Jogo decisivo", DecisiveDay.label(match("Bahia", "Copa do Brasil • Quartas, volta")))
        assertNull(DecisiveDay.label(match("Bangu", "Brasileirão • 38ª rodada")))
        assertNull(DecisiveDay.label(match("Botafogo-SP", "Copa do Brasil • 5ª fase, ida")))
    }

    private fun match(opponent: String, competition: String) = MatchEvent("id", opponent, competition, 10L, updatedAt = 0L, isHome = true)
}
