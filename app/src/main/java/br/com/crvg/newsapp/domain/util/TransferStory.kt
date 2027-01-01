package br.com.crvg.newsapp.domain.util

import br.com.crvg.newsapp.domain.filter.HumorClassifier
import br.com.crvg.newsapp.domain.filter.TextNormalizer
import br.com.crvg.newsapp.domain.model.NewsArticle

/** A história de uma negociação: as etapas em ordem, cada uma com a notícia que a trouxe. */
data class TransferStory(val name: String, val steps: List<Step>, val articleCount: Int) {
    data class Step(val stage: TransferTracker.Stage, val article: NewsArticle)
    val updatedAt: Long get() = steps.last().article.publishedAt

    companion object {
        private const val ACTIVE_MS = 3L * 24 * 60 * 60 * 1000
        private const val MAX_STEPS = 4
        private val properName = Regex("""\p{Lu}[\p{L}'’-]+(?:\s+(?:d[aeo]s?\s+)?\p{Lu}[\p{L}'’-]+)*""")

        /** Palavras com maiúscula que não são o jogador negociado. */
        private val notPlayers = setOf("vasco", "gama", "colina", "gigante", "cruz", "maltino", "cruzmaltino", "sao", "januario", "maracana",
            "carioca", "brasileirao", "brasileiro", "copa", "brasil", "sul", "americana", "libertadores", "serie", "saf", "ct", "cbf", "ferj", "fifa",
            "conmebol", "rio", "janeiro", "europa", "arabia", "saudita", "argentina", "uruguai", "portugal", "italia", "espanha", "inglaterra", "franca",
            "janela", "mercado", "oficial", "exclusivo", "urgente", "video", "veja", "diretoria", "clube", "tecnico", "atacante", "meia", "zagueiro",
            "lateral", "goleiro", "volante", "pedrinho", "diniz", "fernando", "admar", "lopes", "real", "madrid", "milan", "benfica", "porto",
            "selecao", "copinha", "sub", "presidente", "diretor", "conselho", "justica", "ge", "globo", "sportv", "espn", "youtube", "instagram",
            "reforco", "reforcos", "contratacao", "proposta", "negociacao", "sporting", "betis", "river", "plate", "boca", "juniors", "racing", "independiente", "penarol", "nacional")

        /** A negociação mais recente com pelo menos duas etapas ou três notícias; nula se nada andou nos últimos dias. */
        fun find(articles: List<NewsArticle>, now: Long): TransferStory? {
            val moves = articles.filterNot(HumorClassifier::isHumor).mapNotNull { article ->
                TransferTracker.classify(article.title)?.let { Triple(article, it, TextNormalizer.normalize(article.title)) }
            }
            return moves.flatMap { names(it.first.title) }.groupingBy { it }.eachCount().keys.mapNotNull { name ->
                val key = TextNormalizer.normalize(name)
                val mine = moves.filter { TextNormalizer.containsPhrase(it.third, key) }.sortedBy { it.first.publishedAt }
                val steps = mine.fold(emptyList<Step>()) { steps, (article, stage, _) ->
                    if (steps.lastOrNull()?.stage == stage) steps else steps + Step(stage, article)
                }
                val story = if (mine.size >= 2) TransferStory(name, steps.takeLast(MAX_STEPS), mine.size) else null
                story?.takeIf { (steps.size >= 2 || mine.size >= 3) && now - mine.last().first.publishedAt in 0..ACTIVE_MS }
            }.maxWithOrNull(compareBy<TransferStory> { it.articleCount }.thenBy { it.updatedAt }.thenBy { it.name.length })
        }

        /** Nomes próprios no meio do título. A primeira palavra sempre tem maiúscula, então só ela não prova nada. */
        internal fun names(title: String): List<String> {
            val letters = title.filter { it.isLetter() }
            if (letters.isEmpty() || letters.count { it.isUpperCase() } > letters.length / 2) return emptyList()
            return properName.findAll(title).mapNotNull { match ->
                val words = match.value.split(Regex("\\s+"))
                val isPlayer = words.none { TextNormalizer.normalize(it).split(' ').any(notPlayers::contains) } &&
                    ClubWikiTitles.of(match.value) == null && (match.range.first > 0 || words.size > 1) && match.value.length >= 4
                match.value.takeIf { isPlayer }
            }.toList()
        }
    }
}
