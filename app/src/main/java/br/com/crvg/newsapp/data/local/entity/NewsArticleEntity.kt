package br.com.crvg.newsapp.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import br.com.crvg.newsapp.domain.model.NewsCategory
import br.com.crvg.newsapp.domain.model.ReliabilityBadge
import br.com.crvg.newsapp.domain.model.SourceTier

@Entity(
    tableName = "news_articles",
    foreignKeys = [
        ForeignKey(
            entity = NewsSourceEntity::class,
            parentColumns = ["id"],
            childColumns = ["sourceId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index("normalizedTitle"), Index(value = ["normalizedUrl"], unique = true),
        Index("sourceId"), Index("category"), Index("publishedAt"),
        Index("isRead"), Index("isDismissed")
    ]
)
data class NewsArticleEntity(
    @PrimaryKey val id: String,
    val title: String,
    val normalizedTitle: String,
    val summary: String,
    val fullContent: String?,
    val fullContentFetchedAt: Long?,
    val url: String,
    val normalizedUrl: String,
    val imageUrl: String?,
    val sourceId: String?,
    val sourceName: String,
    val sourceTier: SourceTier,
    val category: NewsCategory,
    val reliability: ReliabilityBadge,
    val clickbaitScore: Int,
    val publishedAt: Long,
    val fetchedAt: Long,
    @ColumnInfo(defaultValue = "0") val isRead: Boolean = false,
    @ColumnInfo(defaultValue = "0") val isDismissed: Boolean = false,
    @ColumnInfo(defaultValue = "0") val isVideo: Boolean = false,
    @ColumnInfo(defaultValue = "1") val sourceCount: Int = 1
)
