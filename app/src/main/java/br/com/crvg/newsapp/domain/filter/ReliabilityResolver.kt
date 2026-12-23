package br.com.crvg.newsapp.domain.filter

import br.com.crvg.newsapp.domain.model.ReliabilityBadge
import br.com.crvg.newsapp.domain.model.SourceTier

object ReliabilityResolver {
    fun resolve(tier: SourceTier, clickbaitScore: Int, matchedSourceIds: Set<String>): ReliabilityBadge {
        return when {
            tier == SourceTier.TIER_1 || matchedSourceIds.size >= 2 -> ReliabilityBadge.CONFIRMADO
            tier == SourceTier.TIER_2 && !AntiClickbaitFilter.isHigh(clickbaitScore) -> ReliabilityBadge.SETORISTA
            else -> ReliabilityBadge.RUMOR
        }
    }
}
