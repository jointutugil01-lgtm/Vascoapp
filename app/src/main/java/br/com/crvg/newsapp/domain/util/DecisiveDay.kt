package br.com.crvg.newsapp.domain.util

import br.com.crvg.newsapp.domain.filter.QuietHoursPolicy
import br.com.crvg.newsapp.domain.filter.TextNormalizer
import br.com.crvg.newsapp.domain.model.MatchEvent
import java.time.Instant

object DecisiveDay {
    // Nome exato: Botafogo-SP e Botafogo-PB também jogam a Copa do Brasil.
    private val rivals = setOf("flamengo", "fluminense", "botafogo")
    /** Pedido da casa: em jogo contra estes dois, o escudo aparece de cabeça para baixo. */
    private val upsideDown = setOf("flamengo", "fluminense")
    private val knockout = listOf("final", "semifinal", "quartas", "oitavas", "mata mata", "eliminatoria")

    fun isDerby(match: MatchEvent): Boolean = TextNormalizer.normalize(match.opponent) in rivals
    fun isUpsideDown(club: String): Boolean = TextNormalizer.normalize(club) in upsideDown

    private val shootout = Regex("vasco (\\d+) a (\\d+) nos penaltis")

    /** Vitória no placar ou, com empate, na disputa de pênaltis escrita na fase. */
    fun vascoWon(match: MatchEvent): Boolean {
        val score = MatchScoreFormatter.parse(match) ?: return false
        val (vasco, other) = if (match.isHome) score.home to score.away else score.away to score.home
        if (vasco != other) return vasco > other
        val (ours, theirs) = shootout.find(TextNormalizer.normalize(match.competition))?.destructured ?: return false
        return ours.toInt() > theirs.toInt()
    }

    /** A última partida, se foi vitória e ainda é assunto: fica no topo do feed por dois dias ou até o dia do próximo jogo. */
    fun freshVictory(results: List<MatchEvent>, next: MatchEvent?, now: Long): MatchEvent? =
        results.filter { it.scoreSummary != null }.maxByOrNull { it.kickoffEpochMs }
            ?.takeIf { vascoWon(it) && now - it.estimatedEndEpochMs < VICTORY_MS && (next == null || !isToday(next, now)) }

    private const val VICTORY_MS = 48L * 60 * 60 * 1000

    /** O dia inteiro do jogo, até a bola parar. */
    fun isToday(match: MatchEvent, now: Long): Boolean {
        fun day(epoch: Long) = Instant.ofEpochMilli(epoch).atZone(QuietHoursPolicy.CLUB_ZONE).toLocalDate()
        return match.hasTime && match.scoreSummary == null && now < match.estimatedEndEpochMs && day(now) == day(match.kickoffEpochMs)
    }

    fun label(match: MatchEvent): String? {
        val competition = TextNormalizer.normalize(match.competition)
        return when {
            isDerby(match) -> "Clássico"
            knockout.any { TextNormalizer.containsPhrase(competition, it) } -> "Jogo decisivo"
            else -> null
        }
    }
}
