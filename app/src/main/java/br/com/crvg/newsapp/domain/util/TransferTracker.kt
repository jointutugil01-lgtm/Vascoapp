package br.com.crvg.newsapp.domain.util

import br.com.crvg.newsapp.domain.filter.TextNormalizer

/**
 * Lê o mercado numa manchete: se é chegada, saída ou renovação, e em que etapa está. Trabalha sobre o texto sem
 * acento e por expressões inteiras. Na dúvida não etiqueta: etiqueta errada é pior que nenhuma.
 */
object TransferTracker {
    enum class Direction { CHEGADA, SAIDA, RENOVACAO }
    enum class Stage { SONDAGEM, NEGOCIACAO, PROPOSTA, RECUSADA, AVANCADO, FECHADO, MELOU, NEGADO }
    /** Sem etapa, é notícia geral de mercado. Sem direção, o título não deixa claro quem chega ou sai. */
    data class Move(val direction: Direction?, val stage: Stage?)

    private const val POSITION = "(?:zagueiros?|volantes?|laterais|lateral|atacantes?|pontas?|goleiros?|meias?|meia atacante|centroavantes?|jogador(?:es)?|reforcos?)"
    private const val DEAL = "(?:contratac(?:ao|oes)|vendas?|emprestimos?|saidas?|renovac(?:ao|oes)|reforcos?|compras?|rescis(?:ao|oes)|transferencias?|chegadas?)"
    private const val BID = "(?:propostas?|ofertas?|investidas?|sondage(?:m|ns))"
    private fun expression(pattern: String) = Regex("(?<!\\w)(?:$pattern)(?!\\w)")

    /** Assuntos que usam as mesmas palavras sem ser transferência de jogador. */
    private val unrelated = expression("patrocini\\w*|patrocinador\\w*|saf|ingressos?|naming rights|proposta de jogo|direitos de transmissao|" +
        "recuperacao judicial|fornecedora|camisas?|uniformes?|dividas?|credor(?:es)?|socios?")
    private val stays = expression("(?:evita|descarta|nega) (?:a |as |o )?(?:saidas?|vendas?|vender|negociar|emprestimo)|(?:fica|permanece|segue) no vasco")

    private val stages = listOf(
        Stage.MELOU to expression("melou|desist\\w+ d[aeo]|negocio cancelado|negociac(?:ao|oes) (?:encerradas?|frustradas?)|" +
            "encerra\\w* (?:a |as )?(?:negociac(?:ao|oes)|conversas|tratativas)|fim da negociacao|nao vem mais|fora de cogitacao|" +
            "descarta\\w* (?:a )?(?:contratac(?:ao|oes)|contratar|$POSITION)|perde\\w* (?:a )?(?:disputa|corrida)|leva a melhor|da chapeu|atravessa|" +
            "nao (?:deve|vai) mais (?:contratar|vender|emprestar|negociar)|nao cheg\\w+ a (?:um )?acordo|sem acordo"),
        // "Vasco não negocia com Amuzu": a palavra é de negociação, mas a notícia diz o contrário.
        Stage.NEGADO to expression("nao (?:(?:mais|esta|ha|tem|abriu|fez|faz|pretende|vai|quer|deve|uma|nenhuma) ){0,3}(?:negocia\\w*|sondou|sonda|interesse|$BID|contratar|vender)|" +
            "nega (?:\\w+ ){0,3}(?:negociac\\w+|interesse|$BID|contratacao|acerto|acordo)|sem (?:negociacao|interesse)"),
        Stage.FECHADO to expression("(?:negocio|acordo|acerto) fechado|contrato assinado|acertado|assin(?:ou|a) (?:com|contrato|pre contrato)|assinou|" +
            "(?:anuncia|anunciou|anunciam|oficializa|oficializou|confirma|confirmou|sacramenta|sela) (?:a |o |as |os )?(?:\\w+ )?$DEAL|e o novo reforco|" +
            "contrata|contratou|fecha com|fechou com|fecha (?:a )?contratacao|vende|vendeu|e vendido|empresta|emprestou|e emprestado|rescinde|rescindiu|" +
            "se despede|despede se|renova (?:com|contrato|por|ate)|renovou|deixa o vasco|apresenta (?:\\w+ )?reforcos?"),
        Stage.RECUSADA to expression("(?:recus|rejeit)\\w+ (?:\\w+ ){0,3}$BID|$BID (?:\\w+ ){0,4}(?:recus|rejeit)ad\\w+"),
        Stage.AVANCADO to expression("encaminh\\w+|negoci\\w+ avancad\\w+|conversas avancadas|" +
            "avanc\\w+ (?:\\w+ ){0,4}(?:negociac\\w+|conversas|tratativas|contratacao|contratar|acordo|acerto|compra|venda)|" +
            "(?:perto|proximo) de (?:\\w+ )?(?:acert\\w+|fechar|anunciar|contratar|vender|assinar|renovar|ser|um acordo)|detalhes finais|" +
            "(?:por|faltam|ultimos) detalhes|reta final da negociacao|exames medicos|acordo (?:verbal|por|para (?:contratar|ter|fechar)|com o jogador)|" +
            "acert(?:a|ou) (?:a |o |as )?(?:$DEAL|bases|salarios|com)|deve (?:anunciar|assinar|fechar)"),
        Stage.PROPOSTA to expression("propostas?|oferta (?:oficial|por|pelo|de|ao|do|para)|ofertas|oferece\\w*|investida|formaliza"),
        Stage.NEGOCIACAO to expression("negocia|negociam|negociar|negociando|negociac(?:ao|oes)|conversas? (?:com|por|para|pel[oa])|tratativas|" +
            "tent(?:a|ou) (?:\\w+ )?(?:contratar|contratacao|$POSITION|renovar|vender|saidas?)|esbarra"),
        Stage.SONDAGEM to expression("sonda|sondou|sondagem|sondado|interesse (?:em|no|na|por|pel[oa]|do vasco)|interessad[oa] em|na mira|(?:no|ao) radar|em pauta|" +
            "monitora\\w*|consulta (?:por|sobre)|(?:mira|busca|quer|procura|avalia|estuda|prioriza) (?:\\w+ ){0,3}$POSITION|mira (?:\\w+ )?opcoes|alvo d[oe]|" +
            "podem? (?:vender|deixar o|sair|emprestar|negociar|renovar)|(?:avalia|estuda) (?:\\w+ )?$DEAL")
    )
    private val general = expression("mercado da bola|no mercado|janela|reforcos|contratac(?:ao|oes)|transferencias|barca|saidas|quem (?:chega|sai)|contratar")
    private val renews = expression("renov\\w+|prorrog\\w+|(?:estende|amplia) (?:o )?contrato|extensao de contrato")
    private val arrives = expression("contrat(?:a|ar|ou|acao|acoes|ado)|reforcos?|chegadas?|compras?|comprar|repatriar|quem chega")
    private val leaves = expression("vend(?:a|as|e|er|eu|ido)|saidas?|sair|deix(?:a|ar|am|ou) o (?:vasco|clube)|se despede|despede se|empresta|emprestar|emprestou|" +
        "emprestado ao|rescis\\w+|rescind\\w+|barca|enxugar|fora dos planos|ex vasco|quem sai|recebe\\w* (?:\\w+ )?$BID|vasco (?:recusa|rejeita|aceita) (?:\\w+ ){0,3}$BID|" +
        "emprestimo de \\w+(?: \\w+)? (?:ao|para o)|(?:$BID|interesse|sonda|consulta|negocia|contratar?) (?:\\w+ )*(?:por|pelo|pela|em|no|na|com) (?:\\w+ )+do vasco|" +
        "(?:contratar?|quer|mira|sonda) (?:\\w+ )+do vasco")
    private val offeredByVasco = expression("(?:$BID|interesse) do vasco|(?:mira|radar) do vasco")
    private val lostTarget = expression("(?:alvo|na mira|pretendid[oa]|radar) (?:d[oe]|pelo) vasco|que interessava ao vasco|negociava com o vasco")
    private val withVasco = expression("(?:do|ao|com o|ex) vasco")
    /** "Após saída de Jair, Vasco busca volante": a notícia está depois da vírgula. */
    private val opening = Regex("^(?:Com|Após|Depois d[aeo]|Além d[aeo]|Sem|De olho|Apesar d[aeo]|Enquanto|Encaminhado)\\b[^,]*,\\s*", RegexOption.IGNORE_CASE)
    /** Num resumo, palavras soltas de mercado enganam mais; só valem as etapas fortes. */
    private val strong = setOf(Stage.PROPOSTA, Stage.AVANCADO, Stage.FECHADO, Stage.MELOU)

    fun read(title: String): Move? {
        if (blocked(title)) return null
        val main = opening.replace(title, "")
        return (if (main != title) readClause(main) else null) ?: readClause(title)
    }

    /** O título manda. O começo do resumo só completa quando o título não fala de mercado. */
    fun read(title: String, summary: String): Move? = read(title) ?: if (blocked(title)) null
        else read(summary.substringBefore(". ").take(240))?.takeIf { it.stage in strong && it.direction != null }

    fun classify(text: String): Stage? = read(text)?.stage

    private fun blocked(text: String) = TextNormalizer.normalize(text).let { unrelated.containsMatchIn(it) || stays.containsMatchIn(it) }

    internal fun readClause(text: String): Move? {
        val value = TextNormalizer.normalize(text)
        operator fun Regex.invoke() = containsMatchIn(value)
        if (unrelated() || stays()) return null
        val stage = stages.firstOrNull { (_, terms) -> terms() }?.first
        if (stage == null && !general()) return null
        if (stage == Stage.NEGADO) return if (TextNormalizer.containsPhrase(value, "vasco")) Move(null, stage) else null
        val otherClub = startsWithAnotherClub(value)
        if (otherClub && (stage == Stage.FECHADO || stage == Stage.AVANCADO) && lostTarget()) return Move(Direction.CHEGADA, Stage.MELOU)
        val direction = when {
            renews() -> Direction.RENOVACAO
            offeredByVasco() -> Direction.CHEGADA
            // Negócio entre outros clubes não é mercado do Vasco.
            otherClub -> if (withVasco()) Direction.SAIDA else return null
            leaves() -> Direction.SAIDA
            arrives() || stage != null && TextNormalizer.containsPhrase(value, "vasco") -> Direction.CHEGADA
            else -> null
        }
        return Move(direction, stage)
    }

    private fun startsWithAnotherClub(value: String): Boolean {
        val words = value.split(' ').let { if (it.first() == "o" || it.first() == "a") it.drop(1) else it }
        return words.firstOrNull() != "vasco" && (1..2).any { size -> words.size > size && ClubWikiTitles.of(words.take(size).joinToString(" ")) != null }
    }
}
