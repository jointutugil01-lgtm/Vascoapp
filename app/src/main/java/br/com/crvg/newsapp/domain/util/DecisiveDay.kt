package br.com.crvg.newsapp.domain.util

import br.com.crvg.newsapp.domain.filter.TextNormalizer
import br.com.crvg.newsapp.domain.model.MatchEvent

object DecisiveDay {
    // Nome exato: Botafogo-SP e Botafogo-PB também jogam a Copa do Brasil.
    private val rivals = setOf("flamengo", "fluminense", "botafogo")
    private val knockout = listOf("final", "semifinal", "quartas", "oitavas", "mata mata", "eliminatoria")

    fun label(match: MatchEvent): String? {
        val competition = TextNormalizer.normalize(match.competition)
        return when {
            TextNormalizer.normalize(match.opponent) in rivals -> "Clássico"
            knockout.any { TextNormalizer.containsPhrase(competition, it) } -> "Jogo decisivo"
            else -> null
        }
    }
}
