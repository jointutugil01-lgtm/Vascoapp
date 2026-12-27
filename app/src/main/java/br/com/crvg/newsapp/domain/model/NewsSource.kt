package br.com.crvg.newsapp.domain.model

data class NewsSource(
    val id: String,
    val name: String,
    val rssUrl: String,
    val tier: SourceTier,
    val enabled: Boolean = true,
    val lastFetchEpochMs: Long? = null,
    val lastFetchOk: Boolean? = null,
    val failureCount: Int = 0,
    val nextRetryEpochMs: Long = 0,
    val lastError: String? = null
)
