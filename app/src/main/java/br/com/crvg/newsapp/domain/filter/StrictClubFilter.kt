package br.com.crvg.newsapp.domain.filter

object StrictClubFilter {
    fun accepts(title: String, summary: String): Boolean {
        val words = TextNormalizer.normalize(title + " " + summary).split(' ')
        return words.any { it == "vasco" || it == "crvg" || it.startsWith("cruzmaltin") } ||
            TextNormalizer.containsPhrase(words.joinToString(" "), "gigante da colina")
    }
}
