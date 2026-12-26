package br.com.crvg.newsapp.domain.util

import br.com.crvg.newsapp.domain.filter.TextNormalizer
import br.com.crvg.newsapp.domain.model.MatchEvent

data class MatchScore(val home: Int, val away: Int)

object MatchScoreFormatter {
    private val scorePattern = Regex("\\b(\\d{1,2})\\s*[×x:-]\\s*(\\d{1,2})\\b")

    fun parse(match: MatchEvent): MatchScore? {
        val rawSummary = match.scoreSummary ?: return null
        val summary = TextNormalizer.normalize(rawSummary)
        val found = scorePattern.find(rawSummary) ?: return null
        val first = found.groupValues[1].toIntOrNull() ?: return null
        val second = found.groupValues[2].toIntOrNull() ?: return null
        val homeAt = summary.indexOf(TextNormalizer.normalize(match.homeTeam)).takeIf { it >= 0 } ?: return null
        val awayAt = summary.indexOf(TextNormalizer.normalize(match.awayTeam)).takeIf { it >= 0 } ?: return null
        return if (homeAt < awayAt) MatchScore(first, second) else MatchScore(second, first)
    }
}
