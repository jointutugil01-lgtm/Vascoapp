package br.com.crvg.newsapp.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "article_sources",
    primaryKeys = ["articleId", "sourceId"],
    foreignKeys = [
        ForeignKey(
            entity = NewsArticleEntity::class,
            parentColumns = ["id"],
            childColumns = ["articleId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("sourceId")]
)
data class ArticleSourceEntity(
    val articleId: String,
    val sourceId: String,
    val observedAt: Long
)
