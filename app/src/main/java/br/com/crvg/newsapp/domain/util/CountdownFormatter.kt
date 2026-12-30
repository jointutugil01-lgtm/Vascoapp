package br.com.crvg.newsapp.domain.util

import java.util.Locale

object CountdownFormatter {
    const val LIVE_WINDOW_MS = 2 * 60 * 60 * 1000L

    /** Versão curta, legível de relance: "em 14 dias", "em 3 h", "em 20 min". */
    fun short(kickoff: Long, now: Long): String? {
        if (now >= kickoff) return if (now - kickoff < LIVE_WINDOW_MS) "AO VIVO" else null
        val minutes = (kickoff - now + 59_999) / 60_000
        val days = minutes / 1_440
        return when {
            days == 1L -> "em 1 dia"
            days > 1 -> "em $days dias"
            minutes >= 60 -> "em ${minutes / 60} h"
            else -> "em $minutes min"
        }
    }

    fun format(kickoff: Long, now: Long): String? {
        if (now >= kickoff) return if (now - kickoff < LIVE_WINDOW_MS) "AO VIVO" else null
        val seconds = (kickoff - now + 999) / 1000
        val days = seconds / 86_400
        val time = String.format(Locale.ROOT, "%02d:%02d:%02d",
            seconds / 3600 % 24, seconds / 60 % 60, seconds % 60)
        return if (days > 0) "${days}d · $time" else time
    }
}
