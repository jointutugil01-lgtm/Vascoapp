package br.com.crvg.newsapp.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import br.com.crvg.newsapp.domain.model.MatchEvent

@Entity(tableName = "match_events", indices = [Index("kickoffEpochMs")])
data class MatchEventEntity(
    @PrimaryKey val id: String,
    val opponent: String,
    val competition: String,
    val kickoffEpochMs: Long,
    val estimatedEndEpochMs: Long = kickoffEpochMs + MatchEvent.DEFAULT_DURATION_MS,
    val broadcastChannel: String?,
    val venue: String?,
    val scoreSummary: String?,
    @ColumnInfo(defaultValue = "0") val notifiedPreMatch: Boolean = false,
    val updatedAt: Long,
    @ColumnInfo(defaultValue = "1") val isHome: Boolean = true,
    val dateLabel: String? = null
)
