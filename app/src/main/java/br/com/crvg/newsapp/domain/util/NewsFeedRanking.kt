package br.com.crvg.newsapp.domain.util

import br.com.crvg.newsapp.domain.filter.HumorClassifier
import br.com.crvg.newsapp.domain.model.NewsArticle
import br.com.crvg.newsapp.domain.model.ReliabilityBadge

object NewsFeedRanking {
    private const val FRESH_WINDOW_MS = 6L * 60 * 60 * 1000
    private const val RECENT_WINDOW_MS = 24L * 60 * 60 * 1000
    private const val FEED_WINDOW_MS = 48L * 60 * 60 * 1000

    /** Freshness is a hard bucket; source quality and corroboration rank stories inside it. */
    fun sort(articles: List<NewsArticle>, now: Long = System.currentTimeMillis()): List<NewsArticle> {
        val ranked = HumorClassifier.limit(articles).sortedWith(
            compareBy<NewsArticle> { freshnessBucket(it.publishedAt, now) }
                .thenBy { it.sourceTier.ordinal }
                .thenByDescending { it.sourceCount.coerceAtLeast(1) }
                .thenBy { if (it.reliability == ReliabilityBadge.RUMOR) 1 else 0 }
                .thenBy { it.clickbaitScore }
                .thenByDescending { it.publishedAt }
                .thenBy { it.id }
        )
        return ranked.groupBy { freshnessBucket(it.publishedAt, now) }.values.flatMap(::interleaveVideos)
    }

    private fun freshnessBucket(publishedAt: Long, now: Long): Int {
        val age = (now - publishedAt).coerceAtLeast(0)
        return when {
            age <= FRESH_WINDOW_MS -> 0
            age <= RECENT_WINDOW_MS -> 1
            age <= FEED_WINDOW_MS -> 2
            else -> 3
        }
    }

    /** Keeps video useful but prevents a burst of channel uploads from burying reporting. */
    private fun interleaveVideos(ranked: List<NewsArticle>): List<NewsArticle> {
        val reporting = ArrayDeque(ranked.filterNot { it.isVideo })
        val videos = ArrayDeque(ranked.filter { it.isVideo })
        if (reporting.isEmpty()) return videos.toList()
        if (videos.isEmpty()) return reporting.toList()

        val result = ArrayList<NewsArticle>(ranked.size)
        var reportingSinceVideo = 0
        var videoTurn = false
        while (reporting.isNotEmpty() || videos.isNotEmpty()) {
            val shouldShowVideo = videos.isNotEmpty() && (reporting.isEmpty() || videoTurn && reportingSinceVideo >= 2)
            if (shouldShowVideo) {
                result += videos.removeFirst()
                reportingSinceVideo = 0
                videoTurn = false
            } else {
                result += reporting.removeFirst()
                reportingSinceVideo++
                if (reportingSinceVideo >= 2) videoTurn = true
            }
        }
        return result
    }
}
