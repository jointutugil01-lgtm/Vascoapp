package br.com.crvg.newsapp.domain.filter

object AntiClickbaitFilter {
    const val HIGH_THRESHOLD = 50
    private val phrases = listOf(
        "bomba", "urgente", "veja quem", "nao vai acreditar",
        "parou a internet", "enlouqueceu", "chocou"
    )

    fun score(title: String): Int {
        val letters = title.count { it.isLetter() }
        val uppercaseRatio = if (letters == 0) 0.0 else title.count { it.isUpperCase() }.toDouble() / letters
        val normalized = TextNormalizer.normalize(title)
        val uppercase = if (uppercaseRatio > 0.45) 30 else 0
        val exclamations = if (title.count { it == '!' } >= 2) 20 else 0
        val bait = phrases.count { TextNormalizer.containsPhrase(normalized, it) } * 25
        return (uppercase + exclamations + bait).coerceIn(0, 100)
    }

    fun isHigh(score: Int): Boolean = score >= HIGH_THRESHOLD
}
