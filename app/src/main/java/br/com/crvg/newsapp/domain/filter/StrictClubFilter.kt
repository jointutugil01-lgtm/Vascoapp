package br.com.crvg.newsapp.domain.filter

import br.com.crvg.newsapp.domain.model.SourceTier

object StrictClubFilter {
    private fun mentionsClub(text: String): Boolean {
        val normalized = TextNormalizer.normalize(text)
        val words = normalized.split(' ')
        return words.any { it == "vasco" || it == "crvg" || it.startsWith("cruzmaltin") } ||
            TextNormalizer.containsPhrase(normalized, "cruz maltino") ||
            TextNormalizer.containsPhrase(normalized, "cruz maltina") ||
            TextNormalizer.containsPhrase(normalized, "gigante da colina") ||
            TextNormalizer.containsPhrase(normalized, "sao januario")
    }

    fun accepts(title: String, summary: String, tier: SourceTier = SourceTier.TIER_2): Boolean =
        mentionsClub(title) || (tier == SourceTier.TIER_1 && mentionsClub(summary))
}
