package br.com.crvg.newsapp.domain.stub

import br.com.crvg.newsapp.domain.model.MatchEvent

interface MatchScheduleProvider {
    suspend fun upcomingMatches(): List<MatchEvent>
}
