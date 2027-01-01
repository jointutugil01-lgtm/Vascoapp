package br.com.crvg.newsapp.domain.filter

import br.com.crvg.newsapp.domain.model.NewsArticle
import br.com.crvg.newsapp.domain.model.SourceTier

/**
 * Nota de 0 a 100 que decide se a notícia vira aviso (mínimo em NewsNotificationThrottle.SCORE_THRESHOLD).
 * As palavras são comparadas inteiras, sem acento, e cada grupo conta uma vez só.
 */
object NotificationPriorityScorer {
    private val high = listOf(
        // Contratações
        "reforco", "reforcos", "contratacao", "contratacoes", "contrata", "contratado", "contratados", "acordo", "acerto", "acerta",
        "fechou", "fecha", "proposta", "propostas", "negocia", "negociam", "negociacao", "negociacoes", "sonda", "sondagem",
        "emprestimo", "emprestado", "assina", "assinou",
        // Saídas
        "venda", "vende", "vendido", "multa", "rescisao", "rescinde", "despedida", "deixa o vasco",
        // Anúncios
        "oficial", "oficializa", "anunciado", "anuncia", "anunciou", "confirma", "confirmado", "confirmada", "apresentado", "apresenta",
        // Renovação
        "renovacao", "renova", "renovou",
        // Técnico
        "tecnico", "treinador", "demitido", "demissao", "demite",
        // Time e lesões
        "escalacao", "escalado", "escalados", "relacionados", "desfalque", "desfalques", "lesao", "lesoes", "lesionado", "cirurgia",
        "retorno", "suspenso", "suspensos",
        // Jogos
        "classico", "semifinal", "semifinais", "finalista", "grande final", "na final", "final da", "final do carioca",
        "final do campeonato", "final do brasileirao", "classificado", "classifica", "eliminado", "sorteio", "adiado", "remarcado",
        // Clube
        "saf", "recuperacao judicial", "transfer ban", "punicao", "punido"
    )
    private val medium = listOf("coletiva", "entrevista", "ingressos", "arbitragem", "treino")
    private val low = listOf("opiniao", "coluna", "analise", "veja como", "retrospectiva", "quiz", "curiosidade", "curiosidades")

    /** Expressões que contêm uma palavra da lista com outro sentido. */
    private val misleading = listOf("fecha preparacao", "fecha a preparacao", "fecha treino", "fecha o treino", "venda de ingressos", "venda dos ingressos", "vende ingressos", "na final de semana", "final da tarde",
        "final da noite", "final da manha", "final da temporada", "final da semana")
    private val injury = listOf("lesao", "lesoes", "lesionado", "dor", "dores", "cirurgia", "hernia", "na coluna")

    fun score(article: NewsArticle, distinctSourcesCoveringTopic: Int): Int {
        val title = TextNormalizer.normalize(article.title)
        val subject = misleading.fold(" $title ") { text, phrase -> text.replace(" $phrase ", " ") }.trim()
        fun String.hasAny(terms: List<String>) = terms.any { TextNormalizer.containsPhrase(this, it) }
        val penalties = if (title.hasAny(injury)) low - "coluna" else low
        var score = if (distinctSourcesCoveringTopic >= 2) 35 else 0
        score += when (article.sourceTier) { SourceTier.TIER_1 -> 25; SourceTier.TIER_2 -> 15; SourceTier.TIER_3 -> 5 }
        if (subject.hasAny(high)) score += 25
        if (title.hasAny(medium)) score += 10
        if (title.hasAny(penalties)) score -= 25
        return score.coerceIn(0, 100)
    }
}
