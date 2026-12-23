package br.com.crvg.newsapp.domain.util

import br.com.crvg.newsapp.domain.filter.TextNormalizer

object MatchVenueClassifier {
    private val venues = mapOf(
        "atletico mg" to listOf("arena mrv"),
        "atletico mineiro" to listOf("arena mrv"),
        "corinthians" to listOf("neo quimica arena"),
        "palmeiras" to listOf("allianz parque"),
        "sao paulo" to listOf("morumbi", "cicero pompeu de toledo"),
        "gremio" to listOf("arena do gremio"),
        "bahia" to listOf("arena fonte nova"),
        "botafogo" to listOf("nilton santos", "engenhao"),
        "athletico pr" to listOf("ligga arena", "arena da baixada"),
        "fortaleza" to listOf("castelao"),
        "ceara" to listOf("castelao")
    )

    fun isHome(opponent: String, venue: String?): Boolean {
        val club = TextNormalizer.normalize(opponent)
        val location = TextNormalizer.normalize(venue.orEmpty())
        if (club.isEmpty() || location.isEmpty()) return true
        if (TextNormalizer.containsPhrase(location, "sao januario")) return true
        if (TextNormalizer.containsPhrase(location, club)) return false
        val known = venues.entries.firstOrNull { (name, _) ->
            TextNormalizer.containsPhrase(club, name)
        } ?: return true
        return known.value.none { TextNormalizer.containsPhrase(location, it) }
    }
}
