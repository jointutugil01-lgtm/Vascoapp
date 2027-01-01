package br.com.crvg.newsapp.domain

import br.com.crvg.newsapp.domain.util.CountdownFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CountdownFormatterTest {
    @Test fun liveWindowHasExclusiveEnd() {
        val kickoff = 1_000_000L
        assertEquals("AO VIVO", CountdownFormatter.short(kickoff, kickoff))
        assertEquals("AO VIVO", CountdownFormatter.short(kickoff, kickoff + CountdownFormatter.LIVE_WINDOW_MS - 1))
        assertNull(CountdownFormatter.short(kickoff, kickoff + CountdownFormatter.LIVE_WINDOW_MS))
    }
}
