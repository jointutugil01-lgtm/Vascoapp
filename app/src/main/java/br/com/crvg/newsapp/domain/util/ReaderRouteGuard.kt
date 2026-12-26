package br.com.crvg.newsapp.domain.util

object ReaderRouteGuard {
    private val articleIdPattern = Regex("[a-fA-F0-9]{64}")
    fun isValidArticleId(id: String): Boolean = articleIdPattern.matches(id)
}
