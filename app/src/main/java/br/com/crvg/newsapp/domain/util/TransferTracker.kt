package br.com.crvg.newsapp.domain.util

import br.com.crvg.newsapp.domain.filter.TextNormalizer

/** Etapa de uma negociação citada na notícia. Compara palavras e expressões inteiras, sem acento. */
object TransferTracker {
    enum class Stage { SONDAGEM, PROPOSTA, AVANCADO, FECHADO, MELOU }

    private val stages = listOf(
        Stage.MELOU to listOf("melou", "desiste da contratacao", "desistiu da contratacao", "desiste de contratar", "desistiu de contratar",
            "negocio cancelado", "negociacao encerrada", "encerra negociacao", "encerra negociacoes", "nao vem mais"),
        Stage.FECHADO to listOf("negocio fechado", "acordo fechado", "acerto fechado", "contrato assinado", "acertado", "assinou", "assina contrato",
            "contratacao anunciada", "anuncia contratacao", "anuncia a contratacao", "anuncia reforco", "e o novo reforco"),
        Stage.AVANCADO to listOf("negociacao avancada", "negociacoes avancadas", "negocio avancado", "conversas avancadas", "acordo encaminhado",
            "encaminha contratacao", "encaminha a contratacao", "encaminha acerto", "detalhes finais", "reta final da negociacao"),
        Stage.PROPOSTA to listOf("proposta", "propostas", "oferta oficial", "oferta por", "oferta pelo"),
        Stage.SONDAGEM to listOf("sondagem", "sonda", "sondou", "interesse em", "interesse no", "interesse na", "interesse por", "interesse pelo",
            "interesse do vasco", "negocia", "negociam", "negociacao", "negociacoes", "na mira", "no radar")
    )

    /** Assuntos que usam as mesmas palavras sem ser contratação de jogador. */
    private val unrelated = listOf("patrocinio", "patrocinador", "patrocinadora", "saf", "ingresso", "ingressos", "naming rights",
        "proposta de jogo", "direitos de transmissao", "recuperacao judicial", "fornecedora")

    fun classify(text: String): Stage? {
        val value = TextNormalizer.normalize(text)
        fun mentions(terms: List<String>) = terms.any { TextNormalizer.containsPhrase(value, it) }
        return if (mentions(unrelated)) null else stages.firstOrNull { (_, terms) -> mentions(terms) }?.first
    }
}
