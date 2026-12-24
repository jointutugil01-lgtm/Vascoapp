package br.com.crvg.newsapp.domain.model

import br.com.crvg.newsapp.domain.util.MatchVenueClassifier
import java.util.concurrent.TimeUnit

data class MatchEvent(
    val id: String,
    val opponent: String,
    val competition: String,
    val kickoffEpochMs: Long,
    val estimatedEndEpochMs: Long = kickoffEpochMs + DEFAULT_DURATION_MS,
    val broadcastChannel: String? = null,
    val venue: String? = null,
    val scoreSummary: String? = null,
    val notifiedPreMatch: Boolean = false,
    val updatedAt: Long,
    val isHome: Boolean = MatchVenueClassifier.isHome(opponent, venue),
    val crestUrl: String? = null
) {
    val homeTeam: String get() = if (isHome) "Vasco" else opponent
    val awayTeam: String get() = if (isHome) opponent else "Vasco"
    val pairing: String get() = homeTeam + " × " + awayTeam

    companion object {
        val DEFAULT_DURATION_MS: Long = TimeUnit.MINUTES.toMillis(125)
    }
}
