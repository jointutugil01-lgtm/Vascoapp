package br.com.crvg.newsapp.domain.filter

import java.time.LocalDateTime
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuietHoursPolicyTest {
    private fun at(time: String): Long = LocalDateTime.parse(time)
        .atZone(QuietHoursPolicy.CLUB_ZONE).toInstant().toEpochMilli()

    @Test fun overnightWindowIncludesStartAndExcludesEnd() {
        fun quiet(time: String) = QuietHoursPolicy.isQuiet(at(time), true, 1380, 420)
        assertFalse(quiet("2026-12-23T22:59"))
        assertTrue(quiet("2026-12-23T23:00"))
        assertTrue(quiet("2026-12-24T00:00"))
        assertTrue(quiet("2026-12-24T06:59"))
        assertFalse(quiet("2026-12-24T07:00"))
    }

    @Test fun supportsDaytimeDisabledAndEmptyWindows() {
        val noon = at("2026-12-23T12:00")
        assertTrue(QuietHoursPolicy.isQuiet(noon, true, 660, 780))
        assertFalse(QuietHoursPolicy.isQuiet(noon, false, 660, 780))
        assertFalse(QuietHoursPolicy.isQuiet(noon, true, 720, 720))
    }
}
