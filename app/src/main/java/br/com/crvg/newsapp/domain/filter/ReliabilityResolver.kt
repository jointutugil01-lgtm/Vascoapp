package br.com.crvg.newsapp.domain.filter

import br.com.crvg.newsapp.domain.model.ReliabilityBadge
import br.com.crvg.newsapp.domain.model.SourceTier

object ReliabilityResolver {
    private val unconfirmedTransferPhrases = listOf(
        "estaria", "pode fechar", "no radar", "de olho", "segundo jornalista"
    )
    private val unconfirmedTransferStems = listOf("sond", "negoci", "propost", "interess", "procur")

    fun containsUnconfirmedTransferCue(title: String, body: String = ""): Boolean {
        val normalized = TextNormalizer.normalize("$title $body")
        val hasPhrase = unconfirmedTransferPhrases.any { TextNormalizer.containsPhrase(normalized, it) }
        val hasStem = normalized.split(' ').any { token -> unconfirmedTransferStems.any { stem -> token.startsWith(stem) } }
        return hasPhrase || hasStem
    }

    fun resolve(
        tier: SourceTier,
        clickbaitScore: Int,
        matchedSourceIds: Set<String>,
        title: String = "",
        body: String = "",
        isOfficialVascoSource: Boolean = false
    ): ReliabilityBadge {
        if (containsUnconfirmedTransferCue(title, body)) return ReliabilityBadge.RUMOR
        return if (isOfficialVascoSource) ReliabilityBadge.OFICIAL else ReliabilityBadge.NEUTRO
    }
}
