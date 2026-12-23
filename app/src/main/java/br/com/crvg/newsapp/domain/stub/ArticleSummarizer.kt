package br.com.crvg.newsapp.domain.stub

class ArticleSummarizer {
    @Suppress("UNUSED_PARAMETER")
    suspend fun summarize(text: String): Result<String> =
        Result.failure(UnsupportedOperationException("Article summarization is unavailable in v1."))
}
