package br.com.crvg.newsapp.domain.filter

import br.com.crvg.newsapp.domain.model.ReliabilityBadge
import br.com.crvg.newsapp.domain.model.SourceTier

object ReliabilityResolver {
    private val unconfirmedTransferPhrases = listOf(
        "estaria", "pode fechar", "no radar", "de olho", "segundo jornalista"
    )
    private val unconfirmedTransferStems = listOf("sond", "negoci", "propost", "interess", "procur")
    /** Começam igual, mas não falam de contratação. */
    private val unrelatedStems = listOf("interessante", "procurador", "proposital")

    fun containsUnconfirmedTransferCue(title: String, body: String = ""): Boolean {
        val normalized = TextNormalizer.normalize("$title $body")
        val hasPhrase = unconfirmedTransferPhrases.any { TextNormalizer.containsPhrase(normalized, it) }
        val hasStem = normalized.split(' ').any { token ->
            unconfirmedTransferStems.any(token::startsWith) && unrelatedStems.none(token::startsWith)
        }
        return hasPhrase || hasStem
    }

    fun resolve(
        tier: SourceTier,
        clickbaitScore: Int,
        matchedSourceIds: Set<String>,
        title: String = "",
        body: String = "",
        isOfficialVascoSource: Boolean = false,
        sourceCount: Int = matchedSourceIds.distinct().size
    ): ReliabilityBadge {
        if (tier != SourceTier.TIER_1 && sourceCount < 2 && matchedSourceIds.distinct().size < 2 && containsUnconfirmedTransferCue(title, body)) return ReliabilityBadge.RUMOR
        return if (isOfficialVascoSource) ReliabilityBadge.OFICIAL else ReliabilityBadge.NEUTRO
    }
}
