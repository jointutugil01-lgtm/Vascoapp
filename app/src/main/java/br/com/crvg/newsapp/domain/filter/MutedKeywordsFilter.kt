package br.com.crvg.newsapp.domain.filter

class MutedKeywordsFilter {
    fun isBlocked(title: String, summary: String, keywords: List<String>): Boolean {
        val text = TextNormalizer.normalize(title + " " + summary)
        return keywords.asSequence()
            .map(TextNormalizer::normalize)
            .filter { it.isNotEmpty() }
            .distinct()
            .any { TextNormalizer.containsPhrase(text, it) }
    }
}
