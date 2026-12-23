package br.com.crvg.newsapp.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UiFormattersTest {
    @Test fun parsesAndFormatsBrasiliaTime() {
        val epoch = UiFormatters.parseKickoff("23/12/2026", "19:30")!!
        assertEquals("23/12/2026 · 19:30", UiFormatters.dateTime(epoch))
        assertEquals("07:00", UiFormatters.minute(420))
        assertEquals(1380, UiFormatters.parseMinute("23:00"))
    }

    @Test fun rejectsInvalidDatesAndTimes() {
        assertNull(UiFormatters.parseKickoff("31/02/2026", "19:30"))
        assertNull(UiFormatters.parseKickoff("23/12/2026", "25:00"))
        assertNull(UiFormatters.parseMinute("99:99"))
    }
}
