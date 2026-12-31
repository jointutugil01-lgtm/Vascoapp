package br.com.crvg.newsapp.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import br.com.crvg.newsapp.data.local.entity.MatchEventEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MatchEventDao {
    @Query("SELECT * FROM match_events WHERE kickoffEpochMs >= :now ORDER BY kickoffEpochMs ASC")
    fun observeUpcoming(now: Long): Flow<List<MatchEventEntity>>

    @Query("SELECT * FROM match_events WHERE kickoffEpochMs > :earliest ORDER BY kickoffEpochMs ASC LIMIT 1")
    fun observeHero(earliest: Long): Flow<MatchEventEntity?>

    @Query("SELECT * FROM match_events WHERE kickoffEpochMs >= :now ORDER BY kickoffEpochMs ASC LIMIT 1")
    fun observeNext(now: Long): Flow<MatchEventEntity?>

    @Query("SELECT * FROM match_events WHERE kickoffEpochMs < :now ORDER BY kickoffEpochMs DESC LIMIT :limit")
    fun observeRecentResults(now: Long, limit: Int): Flow<List<MatchEventEntity>>

    @Query("SELECT * FROM match_events WHERE estimatedEndEpochMs >= :from AND kickoffEpochMs <= :to AND dateLabel IS NULL ORDER BY kickoffEpochMs ASC")
    suspend fun getInWindow(from: Long, to: Long): List<MatchEventEntity>

    @Query("SELECT * FROM match_events WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): MatchEventEntity?

    @Query("UPDATE match_events SET notifiedPreMatch = 1 WHERE id = :id AND notifiedPreMatch = 0")
    suspend fun claimPreMatch(id: String): Int

    @Query("UPDATE match_events SET notifiedPreMatch = 0 WHERE id = :id")
    suspend fun releasePreMatch(id: String): Int

    @Query("SELECT * FROM match_events")
    suspend fun getAll(): List<MatchEventEntity>

    @Upsert
    suspend fun upsertAll(events: List<MatchEventEntity>)

    @Query("DELETE FROM match_events WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<String>)

    /** Deixa a tabela igual à lista. O alerta já enviado só é esquecido se o jogo mudar de horário. */
    @Transaction
    suspend fun replaceAll(events: List<MatchEventEntity>) {
        val existing = getAll().associateBy { it.id }
        val ids = events.map { it.id }.toSet()
        deleteByIds(existing.keys.filterNot { it in ids })
        upsertAll(events.map { event ->
            val old = existing[event.id]
            event.copy(notifiedPreMatch = old != null && old.notifiedPreMatch && old.kickoffEpochMs == event.kickoffEpochMs)
        }.filter { it != existing[it.id] })
    }

    @Query("UPDATE match_events SET notifiedPreMatch = 1 WHERE id = :id")
    suspend fun markPreMatchNotified(id: String): Int

    @Query("DELETE FROM match_events WHERE estimatedEndEpochMs < :cutoff AND scoreSummary IS NULL")
    suspend fun deleteExpired(cutoff: Long): Int
}
