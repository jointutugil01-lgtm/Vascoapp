package br.com.crvg.newsapp.domain.filter

object DefaultMutedKeywords {
    val all = listOf("bet", "betano", "apostas", "cassino")
}

class MutedKeywordsFilter {
    fun isBlocked(title: String, summary: String, keywords: List<String> = emptyList()): Boolean {
        val text = TextNormalizer.normalize(title + " " + summary)
        return (DefaultMutedKeywords.all + keywords).asSequence()
            .map(TextNormalizer::normalize).filter { it.isNotEmpty() }.distinct()
            .any { TextNormalizer.containsPhrase(text, it) }
    }
}
