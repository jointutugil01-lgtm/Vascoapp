package br.com.crvg.newsapp.data.repository

import br.com.crvg.newsapp.data.local.ClubNewsDatabase
import br.com.crvg.newsapp.data.local.toDomain
import br.com.crvg.newsapp.data.local.toEntity
import br.com.crvg.newsapp.domain.model.MatchEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class MatchRepository(database: ClubNewsDatabase) {
    private val dao = database.matchEventDao()

    fun upcoming(now: Long): Flow<List<MatchEvent>> =
        dao.observeUpcoming(now).map { rows -> withContext(Dispatchers.Default) { rows.map { it.toDomain() } } }

    fun hero(now: Long): Flow<MatchEvent?> =
        dao.observeHero(now - 2 * 60 * 60 * 1000L).map { it?.toDomain() }

    fun nextMatch(now: Long): Flow<MatchEvent?> =
        dao.observeNext(now).map { it?.toDomain() }

    fun recentResults(now: Long, limit: Int = 5): Flow<List<MatchEvent>> {
        require(limit > 0)
        return dao.observeRecentResults(now, limit).map { rows -> withContext(Dispatchers.Default) { rows.map { it.toDomain() } } }
    }

    suspend fun inWindow(from: Long, to: Long): List<MatchEvent> =
        dao.getInWindow(from, to).map { it.toDomain() }

    suspend fun replaceAll(events: List<MatchEvent>, now: Long = System.currentTimeMillis()) =
        dao.replaceAll(events.filter { it.scoreSummary != null || it.estimatedEndEpochMs >= now - RESULT_WAIT_MS }.map { it.toEntity() })

    suspend fun getById(id: String): MatchEvent? = dao.getById(id)?.toDomain()

    suspend fun claimPreMatch(id: String): Boolean = dao.claimPreMatch(id) == 1

    suspend fun releasePreMatch(id: String) {
        dao.releasePreMatch(id)
    }

    suspend fun markPreMatchNotified(id: String) {
        dao.markPreMatchNotified(id)
    }

    companion object {
        /** Jogo passado sem placar some depois deste prazo. */
        const val RESULT_WAIT_MS = 3L * 24 * 60 * 60 * 1000
    }
}
