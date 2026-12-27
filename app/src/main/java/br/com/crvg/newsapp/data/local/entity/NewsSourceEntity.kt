package br.com.crvg.newsapp.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import br.com.crvg.newsapp.domain.model.SourceTier

@Entity(tableName = "news_sources", indices = [Index(value = ["rssUrl"], unique = true)])
data class NewsSourceEntity(
    @PrimaryKey val id: String,
    val name: String,
    val rssUrl: String,
    val tier: SourceTier,
    @ColumnInfo(defaultValue = "1") val enabled: Boolean = true,
    val lastFetchEpochMs: Long? = null,
    val lastFetchOk: Boolean? = null,
    @ColumnInfo(defaultValue = "0") val failureCount: Int = 0,
    @ColumnInfo(defaultValue = "0") val nextRetryEpochMs: Long = 0,
    val lastError: String? = null
)
