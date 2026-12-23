package br.com.crvg.newsapp.domain

import br.com.crvg.newsapp.domain.util.CountdownFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CountdownFormatterTest {
    @Test fun formatsDaysAndHours() {
        val seconds = 21 * 86_400L + 4 * 3600 + 36 * 60 + 12
        assertEquals("21d · 04:36:12", CountdownFormatter.format(seconds * 1000, 0))
        assertEquals("1d · 00:00:00", CountdownFormatter.format(86_400_000, 0))
    }

    @Test fun formatsUnderOneDayAndRoundsUp() {
        assertEquals("23:59:59", CountdownFormatter.format(86_399_000, 0))
        assertEquals("00:00:01", CountdownFormatter.format(1, 0))
    }

    @Test fun liveWindowHasExclusiveEnd() {
        val kickoff = 1_000_000L
        assertEquals("AO VIVO", CountdownFormatter.format(kickoff, kickoff))
        assertEquals("AO VIVO", CountdownFormatter.format(kickoff, kickoff + CountdownFormatter.LIVE_WINDOW_MS - 1))
        assertNull(CountdownFormatter.format(kickoff, kickoff + CountdownFormatter.LIVE_WINDOW_MS))
    }
}
