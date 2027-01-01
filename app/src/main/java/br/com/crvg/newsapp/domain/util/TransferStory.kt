package br.com.crvg.newsapp.domain.util

import br.com.crvg.newsapp.domain.filter.HumorClassifier
import br.com.crvg.newsapp.domain.filter.TextNormalizer
import br.com.crvg.newsapp.domain.model.NewsArticle
import br.com.crvg.newsapp.domain.model.ReliabilityBadge
import br.com.crvg.newsapp.domain.util.TransferTracker.Direction
import br.com.crvg.newsapp.domain.util.TransferTracker.Move
import br.com.crvg.newsapp.domain.util.TransferTracker.Stage

/** A história de uma negociação: as etapas em ordem, cada uma com a primeira notícia que a trouxe. */
data class TransferStory(val name: String, val steps: List<Step>, val articleCount: Int, val direction: Direction? = null) {
    /** [sources] conta os veículos que deram a mesma etapa. Com uma fonte só e sem confirmação, é [rumor]. */
    data class Step(val stage: Stage, val article: NewsArticle, val sources: Int = 1, val rumor: Boolean = false)
    val updatedAt: Long get() = steps.last().article.publishedAt
    val headline: String get() = when {
        direction == Direction.SAIDA -> "A saída de $name"
        direction == Direction.RENOVACAO -> "A renovação de $name"
        direction == Direction.CHEGADA && steps.last().stage == Stage.FECHADO -> "A chegada de $name"
        else -> "A negociação por $name"
    }

    companion object {
        private const val HOUR_MS = 60L * 60 * 1000
        private const val ACTIVE_MS = 3 * 24 * HOUR_MS
        private const val MAX_STEPS = 5
        private const val MAX_STORIES = 4
        private val properName = Regex("""\p{Lu}[\p{L}'’-]+(?:\s+(?:d[aeo]s?\s+)?\p{Lu}[\p{L}'’-]+)*""")

        /** Palavras com maiúscula que não são o jogador negociado. */
        private val notPlayers = setOf("vasco", "gama", "colina", "gigante", "cruz", "maltino", "cruzmaltino", "sao", "januario", "maracana",
            "carioca", "brasileirao", "brasileiro", "copa", "brasil", "sul", "americana", "libertadores", "serie", "saf", "ct", "cbf", "ferj", "fifa",
            "conmebol", "rio", "janeiro", "europa", "arabia", "saudita", "argentina", "uruguai", "portugal", "italia", "espanha", "inglaterra", "franca",
            "mexico", "colombia", "janela", "mercado", "oficial", "exclusivo", "urgente", "video", "veja", "diretoria", "clube", "tecnico", "atacante", "meia",
            "zagueiro", "lateral", "goleiro", "volante", "ponta", "pedrinho", "diniz", "emanuel", "admar", "lamacchia", "almirante", "real", "madrid", "milan",
            "benfica", "porto", "selecao", "copinha", "sub", "presidente", "diretor", "conselho", "justica", "ge", "globo", "sportv", "espn", "youtube",
            "instagram", "reforco", "reforcos", "contratacao", "proposta", "negociacao", "sporting", "betis", "river", "plate", "boca", "juniors", "racing",
            "independiente", "penarol", "nacional", "zenit", "atencao", "vascainos")
        /** "do Copenhagen", "ao Santos Laguna": quem vem depois de artigo costuma ser clube; jogador vem como "de", "por" ou "com". */
        private val articles = setOf("do", "da", "dos", "das", "ao", "aos", "à", "às", "no", "na", "nos", "nas", "pelo", "pela", "o", "a", "os", "as")
        private val roles = setOf("tecnico", "treinador", "presidente", "diretor", "executivo", "jornalista", "empresario", "comentarista", "narrador", "idolo")
        /** Só estes verbos provam que a primeira palavra do título é o nome de alguém. */
        private val personVerbs = setOf("se", "assina", "chega", "desembarca", "deixa", "despede")
        private val clauses = Regex("""[;:.]\s|,\s|\s+e\s+(?=(?:negocia|encaminha|anuncia|avança|faz|prepara|acerta|vende|empresta|mira|sonda|tenta|busca|desiste|aguarda|quer|fecha|renova|contrata|libera|recusa|aumenta|chegou|sondou)\b)""")

        private class News(val article: NewsArticle, val title: String)

        /** As negociações em andamento, da mais quente para a menos. Vazia se nada andou nos últimos dias. */
        fun findAll(news: List<NewsArticle>, now: Long): List<TransferStory> {
            val moving = news.filter { !HumorClassifier.isHumor(it) && TransferTracker.read(it.title, it.summary) != null }
                .map { News(it, TextNormalizer.normalize(it.title)) }.sortedBy { it.article.publishedAt }
            return players(moving).mapNotNull { (name, keys) -> story(name, keys, moving, now) }
                .sortedByDescending { heat(it, now) }.distinctBy { it.steps.last().article.id }.take(MAX_STORIES)
        }

        fun find(news: List<NewsArticle>, now: Long): TransferStory? = findAll(news, now).firstOrNull()

        /** Recente, muito noticiada e adiantada vem primeiro. */
        private fun heat(story: TransferStory, now: Long): Double = minOf(story.articleCount, 8) + 2.0 * progress(story.steps.last().stage) -
            (now - story.updatedAt).toDouble() / (6 * HOUR_MS)

        /** Nome para mostrar e as formas dele nos títulos: "Hinestroza" e "Marino Hinestroza" são o mesmo jogador. */
        private fun players(moving: List<News>): Map<String, Set<String>> {
            val spellings = moving.flatMap { names(it.article.title) }.groupBy(TextNormalizer::normalize)
                .mapValues { (_, forms) -> forms.groupingBy { it }.eachCount().maxBy { it.value }.key }
            val fuller = spellings.keys.associateWith { key -> spellings.keys.filter { it != key && TextNormalizer.containsPhrase(it, key) } }
            return spellings.filterKeys { fuller.getValue(it).isEmpty() }.entries.associate { (key, name) ->
                // Um sobrenome que serve a dois nomes não pertence a nenhum.
                name to (setOf(key) + fuller.filterValues { it == listOf(key) }.keys)
            }
        }

        private fun story(name: String, keys: Set<String>, moving: List<News>, now: Long): TransferStory? {
            val mine = moving.filter { news -> keys.any { TextNormalizer.containsPhrase(news.title, it) } }
            if (mine.size < 2 || now - mine.last().article.publishedAt !in 0..ACTIVE_MS) return null
            val moves = mine.mapNotNull { news -> moveOf(news.article, keys)?.let { news.article to it } }
            val steps = moves.fold(emptyList<List<Pair<NewsArticle, Stage>>>()) { steps, (article, move) ->
                val stage = move.stage ?: return@fold steps
                // Um boato sozinho não fecha negócio.
                val entry = article to if (stage == Stage.FECHADO && article.reliability == ReliabilityBadge.RUMOR) Stage.AVANCADO else stage
                val last = steps.lastOrNull()?.first()?.second
                when {
                    last == entry.second -> steps.dropLast(1) + listOf(steps.last() + entry)
                    last == null || follows(last, entry.second) -> steps + listOf(listOf(entry))
                    else -> steps // Notícia atrasada, repetindo uma etapa já vencida.
                }
            }.map { entries ->
                val sources = maxOf(entries.mapNotNull { it.first.sourceId }.distinct().size, entries.maxOf { it.first.sourceCount })
                Step(entries.first().second, entries.first().first, sources, sources < 2 && entries.all { it.first.reliability == ReliabilityBadge.RUMOR })
            }
            if (steps.isEmpty() || steps.size < 2 && mine.size < 3) return null
            val direction = moves.mapNotNull { it.second.direction }.let { all -> all.groupingBy { it }.eachCount().maxWithOrNull(
                compareBy<Map.Entry<Direction, Int>> { it.value }.thenBy { all.lastIndexOf(it.key) })?.key }
            return TransferStory(name, steps.takeLast(MAX_STEPS), mine.size, direction)
        }

        /** "Vasco anuncia empréstimo de Spinelli e negocia com Amuzu": cada jogador fica com o trecho dele. */
        private fun moveOf(article: NewsArticle, keys: Set<String>): Move? {
            val whole = TransferTracker.read(article.title, article.summary)
            val own = article.title.split(clauses).firstOrNull { part -> TextNormalizer.normalize(part).let { text -> keys.any { TextNormalizer.containsPhrase(text, it) } } }
                ?.let(TransferTracker::readClause)?.takeIf { it.stage != null }
            return if (own == null || whole?.stage == Stage.MELOU) whole else Move(own.direction ?: whole?.direction, own.stage)
        }

        private fun progress(stage: Stage) = when (stage) {
            Stage.MELOU, Stage.NEGADO -> 0; Stage.SONDAGEM -> 1; Stage.NEGOCIACAO -> 2; Stage.PROPOSTA, Stage.RECUSADA -> 3; Stage.AVANCADO -> 4; Stage.FECHADO -> 5
        }

        private fun follows(last: Stage, next: Stage): Boolean = when {
            next == Stage.MELOU -> true
            last == Stage.FECHADO -> false
            next == Stage.NEGADO || last == Stage.NEGADO -> true // Versões se contradizem: mostra as duas, em ordem.
            last == Stage.MELOU -> progress(next) >= 3 // Negócio retomado.
            next == Stage.RECUSADA -> true
            else -> progress(next) > progress(last) || last == Stage.RECUSADA && next == Stage.PROPOSTA
        }

        /** Nomes de pessoas no título, pela palavra que vem antes e pelo que não pode ser jogador. */
        internal fun names(title: String): List<String> {
            val letters = title.filter { it.isLetter() }
            if (letters.isEmpty() || letters.count { it.isUpperCase() } > letters.length / 2) return emptyList()
            return properName.findAll(title).mapNotNull { match ->
                val words = match.value.split(Regex("\\s+"))
                val before = title.substring(0, match.range.first).trimEnd().takeLastWhile { it.isLetter() || it == '-' }.lowercase()
                val after = title.substring(match.range.last + 1).trimStart().takeWhile { it.isLetter() }.lowercase()
                val startsTitle = match.range.first == 0
                match.value.takeIf {
                    match.value.length >= 4 && ClubWikiTitles.of(match.value) == null && (!startsTitle || words.size > 1 || after in personVerbs) &&
                        before !in articles && TextNormalizer.normalize(before) !in roles &&
                        words.none { TextNormalizer.normalize(it).split(' ').any(notPlayers::contains) }
                }
            }.toList()
        }
    }
}
