package br.com.crvg.newsapp.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class UiFormattersTest {
    @Test fun showsBrasiliaTime() {
        val epoch = Instant.parse("2026-12-23T22:30:00Z").toEpochMilli()
        assertEquals("23/12 · 19:30", UiFormatters.postDateTime(epoch))
        assertEquals("19:30", UiFormatters.time(epoch))
        assertEquals("07:00", UiFormatters.minute(420))
    }

    @Test fun relativeTimeIsShort() {
        assertEquals("Agora", UiFormatters.relative(1_000, 2_000))
        assertEquals("Há 5 min", UiFormatters.relative(0, 5 * 60_000))
        assertEquals("Há 2 h", UiFormatters.relative(0, 2 * 3_600_000))
    }
}
