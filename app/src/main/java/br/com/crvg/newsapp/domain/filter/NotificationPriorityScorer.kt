package br.com.crvg.newsapp.domain.filter

import br.com.crvg.newsapp.domain.model.NewsArticle
import br.com.crvg.newsapp.domain.model.SourceTier

object NotificationPriorityScorer {
    private val high = listOf("fechou", "anunciado", "oficial", "acordo", "proposta", "negocia", "sonda", "reforco",
        "contratacao", "demitido", "tecnico", "lesao", "desfalque", "retorno", "escalacao", "renovacao", "multa", "classico", "final")
    private val medium = listOf("coletiva", "entrevista", "ingressos", "arbitragem", "treino")
    private val low = listOf("opiniao", "coluna", "analise", "veja como", "retrospectiva", "quiz", "curiosidade")
    fun score(article: NewsArticle, distinctSourcesCoveringTopic: Int): Int {
        val title = TextNormalizer.normalize(article.title)
        var score = if (distinctSourcesCoveringTopic >= 2) 35 else 0
        score += when (article.sourceTier) { SourceTier.TIER_1 -> 25; SourceTier.TIER_2 -> 15; SourceTier.TIER_3 -> 5 }
        if (high.any { title.contains(it) }) score += 25
        if (medium.any { title.contains(it) }) score += 10
        if (low.any { title.contains(it) }) score -= 25
        return score.coerceIn(0, 100)
    }
}
