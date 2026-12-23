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

    fun nextMatch(now: Long): Flow<MatchEvent?> =
        dao.observeNext(now).map { it?.toDomain() }

    fun recentResults(limit: Int = 10): Flow<List<MatchEvent>> {
        require(limit > 0)
        return dao.observeRecentResults(limit).map { rows -> withContext(Dispatchers.Default) { rows.map { it.toDomain() } } }
    }

    suspend fun inWindow(from: Long, to: Long): List<MatchEvent> =
        dao.getInWindow(from, to).map { it.toDomain() }

    suspend fun upsert(event: MatchEvent) = dao.upsert(event.toEntity())

    suspend fun markPreMatchNotified(id: String) {
        dao.markPreMatchNotified(id)
    }
}
