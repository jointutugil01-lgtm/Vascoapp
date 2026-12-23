package br.com.crvg.newsapp.domain.filter

import java.text.Normalizer
import java.util.Locale

object TextNormalizer {
    private val marks = Regex("\\p{M}+")
    private val nonTokens = Regex("[^\\p{L}\\p{N}]+")

    fun normalize(text: String): String = Normalizer.normalize(text, Normalizer.Form.NFD)
        .replace(marks, "")
        .lowercase(Locale.ROOT)
        .replace(nonTokens, " ")
        .trim()

    fun containsPhrase(normalizedText: String, normalizedPhrase: String): Boolean =
        (" " + normalizedText + " ").contains(" " + normalizedPhrase + " ")
}
