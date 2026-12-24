package br.com.crvg.newsapp.domain.model

data class NewsArticle(
    val id: String,
    val title: String,
    val normalizedTitle: String,
    val summary: String,
    val fullContent: String? = null,
    val fullContentFetchedAt: Long? = null,
    val url: String,
    val normalizedUrl: String,
    val imageUrl: String? = null,
    val sourceId: String?,
    val sourceName: String,
    val sourceTier: SourceTier,
    val category: NewsCategory,
    val reliability: ReliabilityBadge,
    val clickbaitScore: Int,
    val publishedAt: Long,
    val fetchedAt: Long,
    val isRead: Boolean = false,
    val isDismissed: Boolean = false,
    val isVideo: Boolean = false,
    val sourceCount: Int = 1
)
