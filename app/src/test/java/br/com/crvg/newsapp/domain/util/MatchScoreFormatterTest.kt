package br.com.crvg.newsapp.domain.util

import br.com.crvg.newsapp.domain.model.MatchEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MatchScoreFormatterTest {
    private fun match(isHome: Boolean, score: String?) = MatchEvent("id", "Fluminense", "Carioca", 100, scoreSummary = score, updatedAt = 1, isHome = isHome)

    @Test fun alignsVascoScoreToHomeAndAwayColumns() {
        assertEquals(MatchScore(2, 1), MatchScoreFormatter.parse(match(true, "Vasco 2 × 1 Fluminense")))
        assertEquals(MatchScore(1, 2), MatchScoreFormatter.parse(match(false, "Vasco 2 × 1 Fluminense")))
    }

    @Test fun malformedOrUnattributedScoreDoesNotInventColumnValues() {
        assertNull(MatchScoreFormatter.parse(match(true, "Vasco venceu por dois gols")))
        assertNull(MatchScoreFormatter.parse(match(true, "2 × 1")))
    }
}
