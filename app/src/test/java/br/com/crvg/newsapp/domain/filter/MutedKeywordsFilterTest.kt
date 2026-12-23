package br.com.crvg.newsapp.domain.filter

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MutedKeywordsFilterTest {
    private val filter = MutedKeywordsFilter()

    @Test fun ignoresCaseAndAccents() {
        assertTrue(filter.isBlocked("Apostas no Vasco", "", listOf("APÓSTAS")))
        assertTrue(filter.isBlocked("Vasco", "Novas opções de CASSÍNO", listOf("cassino")))
    }

    @Test fun ignoresBlankKeywordsAndPartialWords() {
        assertFalse(filter.isBlocked("Futebol do Vasco", "", listOf("", "  ", "bet")))
        assertFalse(filter.isBlocked("Vasco vence", "", emptyList()))
    }

    @Test fun matchesNormalizedPhrases() {
        assertTrue(filter.isBlocked("Vasco", "Oferta de bônus grátis", listOf("bonus gratis")))
    }
}
