package br.com.crvg.newsapp.domain.util

import br.com.crvg.newsapp.domain.model.NewsArticle
import br.com.crvg.newsapp.domain.model.ReliabilityBadge

object NewsFeedRanking {
    fun sort(articles: List<NewsArticle>): List<NewsArticle> = articles.sortedWith(
        compareBy<NewsArticle> { if (it.reliability == ReliabilityBadge.OFICIAL) 0 else it.sourceTier.ordinal + 1 }
            .thenByDescending { it.sourceCount.coerceAtLeast(1) }
            .thenByDescending { it.publishedAt }
            .thenBy { it.id }
    )
}
