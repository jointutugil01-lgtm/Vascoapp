package br.com.crvg.newsapp.domain.filter

import java.time.Instant
import java.time.ZoneId

object QuietHoursPolicy {
    val CLUB_ZONE: ZoneId = ZoneId.of("America/Sao_Paulo")

    fun isQuiet(
        epochMs: Long,
        enabled: Boolean,
        startMinute: Int,
        endMinute: Int,
        zone: ZoneId = CLUB_ZONE
    ): Boolean {
        require(startMinute in 0..1439 && endMinute in 0..1439)
        if (!enabled || startMinute == endMinute) return false
        val local = Instant.ofEpochMilli(epochMs).atZone(zone)
        val minute = local.hour * 60 + local.minute
        return if (startMinute < endMinute) {
            minute >= startMinute && minute < endMinute
        } else {
            minute >= startMinute || minute < endMinute
        }
    }
}
