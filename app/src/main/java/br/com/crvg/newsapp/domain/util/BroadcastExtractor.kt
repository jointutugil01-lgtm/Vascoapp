package br.com.crvg.newsapp.domain.util

import br.com.crvg.newsapp.domain.filter.TextNormalizer
import br.com.crvg.newsapp.domain.model.MatchEvent
import br.com.crvg.newsapp.domain.model.NewsArticle
import kotlin.math.abs

object BroadcastExtractor {
    private val channels = listOf(
        "VascoTV" to "vascotv", "CazéTV" to "cazetv", "SporTV" to "sportv",
        "Premiere" to "premiere", "Globo" to "globo", "ESPN" to "espn",
        "Record" to "record", "SBT" to "sbt", "Disney+" to "disney plus"
    )
    fun extract(text: String): String? {
        val normalized = TextNormalizer.normalize(text.replace("Disney+", "Disney plus", ignoreCase = true))
        return channels.firstOrNull { TextNormalizer.containsPhrase(normalized, it.second) }?.first
    }
    fun forMatch(match: MatchEvent, articles: List<NewsArticle>): MatchEvent {
        if (!match.broadcastChannel.isNullOrBlank()) return match
        val opponent = TextNormalizer.normalize(match.opponent)
        val channel = articles.asSequence()
            .filter { abs(it.publishedAt - match.kickoffEpochMs) <= 7L * 24 * 60 * 60 * 1000 }
            .filter {
                val text = TextNormalizer.normalize(it.title + " " + it.summary)
                TextNormalizer.containsPhrase(text, "vasco") && TextNormalizer.containsPhrase(text, opponent)
            }
            .mapNotNull { extract(it.title + " " + it.summary) }.firstOrNull()
        return if (channel == null) match else match.copy(broadcastChannel = channel)
    }
}
