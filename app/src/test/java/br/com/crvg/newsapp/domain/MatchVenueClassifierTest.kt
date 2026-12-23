package br.com.crvg.newsapp.domain

import br.com.crvg.newsapp.domain.model.MatchEvent
import br.com.crvg.newsapp.domain.util.MatchVenueClassifier
import org.junit.Assert.*
import org.junit.Test

class MatchVenueClassifierTest {
    @Test fun recognizesAwayVenue() {
        assertFalse(MatchVenueClassifier.isHome("Atlético-MG", "Arena MRV"))
        assertFalse(MatchVenueClassifier.isHome("Corinthians", "Neo Química Arena"))
        assertFalse(MatchVenueClassifier.isHome("Palmeiras", "Allianz Parque"))
    }

    @Test fun defaultsToHomeAndRecognizesSaoJanuario() {
        assertTrue(MatchVenueClassifier.isHome("Palmeiras", null))
        assertTrue(MatchVenueClassifier.isHome("Palmeiras", "São Januário"))
        assertTrue(MatchVenueClassifier.isHome("Palmeiras", "Estádio neutro"))
    }

    @Test fun pairingFollowsHomeAndAway() {
        val match = MatchEvent("1", "Palmeiras", "Brasileirão", 1000L, updatedAt = 0L)
        assertEquals("Vasco × Palmeiras", match.copy(isHome = true).pairing)
        assertEquals("Palmeiras × Vasco", match.copy(isHome = false).pairing)
    }
}
