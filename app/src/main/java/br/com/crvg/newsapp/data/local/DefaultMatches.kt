package br.com.crvg.newsapp.data.local

import br.com.crvg.newsapp.domain.filter.TextNormalizer
import br.com.crvg.newsapp.domain.model.MatchEvent
import java.time.OffsetDateTime

object DefaultMatches {
    private data class Fixture(val date: String, val opponent: String, val round: Int, val home: Boolean, val venue: String)
    private val fixtures = listOf(
        Fixture("2027-01-13T15:00:00-03:00", "Madureira", 1, true, "Arena da Amazônia • Manaus"),
        Fixture("2027-01-17T17:00:00-03:00", "Boavista", 2, false, "Elcyr Resende • Bacaxá"),
        Fixture("2027-01-20T17:00:00-03:00", "Botafogo", 3, true, "Local a definir"),
        Fixture("2027-01-24T17:00:00-03:00", "Fluminense", 4, false, "Maracanã (previsto)"),
        Fixture("2027-01-31T17:00:00-03:00", "Americano", 5, false, "Local a definir"),
        Fixture("2027-02-07T17:00:00-03:00", "Portuguesa-RJ", 6, true, "São Januário (previsto)")
    )
    fun fixtureId(opponent: String, kickoff: Long): String =
        "seed-" + TextNormalizer.normalize(opponent).replace(' ', '-') + "-" + kickoff

    fun missing(existingIds: Set<String>): List<MatchEvent> = all.filterNot { it.id in existingIds }

    val all: List<MatchEvent> = fixtures.map {
        val kickoff = OffsetDateTime.parse(it.date).toInstant().toEpochMilli()
        MatchEvent(
            id = fixtureId(it.opponent, kickoff), opponent = it.opponent,
            competition = "Carioca • Grupo A • R" + it.round,
            kickoffEpochMs = kickoff, isHome = it.home, venue = it.venue, updatedAt = 0L
        )
    } + run {
        val kickoff = OffsetDateTime.parse("2026-12-02T21:30:00-03:00").toInstant().toEpochMilli()
        MatchEvent(
            id = fixtureId("Vitória", kickoff), opponent = "Vitória",
            competition = "Brasileirão • R38", kickoffEpochMs = kickoff,
            venue = "São Januário", scoreSummary = "Vasco 3 × 0 Vitória",
            isHome = true, updatedAt = 0L
        )
    }
}
