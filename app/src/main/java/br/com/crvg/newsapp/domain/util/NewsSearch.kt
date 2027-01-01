package br.com.crvg.newsapp.domain.util

import br.com.crvg.newsapp.domain.filter.HumorClassifier
import br.com.crvg.newsapp.domain.filter.QuietHoursPolicy
import br.com.crvg.newsapp.domain.filter.TextNormalizer
import br.com.crvg.newsapp.domain.model.MatchEvent
import br.com.crvg.newsapp.domain.model.NewsArticle
import br.com.crvg.newsapp.domain.model.NewsCategory
import br.com.crvg.newsapp.domain.model.ReliabilityBadge
import br.com.crvg.newsapp.domain.util.TransferTracker.Direction
import java.time.Instant
import java.time.LocalDate
import kotlin.math.exp

/**
 * @param understood o que virou filtro ("Saídas", "Hoje"), para a tela mostrar como a busca foi entendida
 * @param corrected palavra usada no lugar de uma que não existe em notícia nenhuma
 * @param exact falso quando nenhuma notícia tem tudo, e estas são só as mais parecidas
 */
data class SearchResult(val articles: List<NewsArticle>, val games: List<MatchEvent> = emptyList(), val understood: List<String> = emptyList(),
    val corrected: String? = null, val exact: Boolean = true)

/**
 * Busca nas notícias e jogos guardados, toda no aparelho. Entende perguntas simples ("quem sai", "vídeos de hoje",
 * "próximo jogo"), apelidos, plural e erro de digitação.
 */
class NewsSearch {
    private class Prepared(val article: NewsArticle, val title: String, val titleWords: Set<String>, val words: Set<String>) {
        val move by lazy { TransferTracker.read(article.title, article.summary) }
        val day: LocalDate = day(article.publishedAt)
    }
    private class Filter(val label: String, val phrases: List<String>, val accepts: Prepared.(today: LocalDate) -> Boolean)
    private class Term(val words: Set<String>)
    private var prepared = emptyMap<String, Prepared>()

    fun find(articles: List<NewsArticle>, query: String, now: Long, upcoming: List<MatchEvent> = emptyList(), results: List<MatchEvent> = emptyList()): SearchResult {
        var text = " " + TextNormalizer.normalize(query) + " "
        if (text.trim().replace(" ", "").length < MIN_LETTERS) return SearchResult(emptyList())
        fun take(phrases: List<String>): Boolean = phrases.any { " $it " in text }.also { found ->
            if (found) phrases.forEach { text = text.replace(" $it ", "  ") }
        }
        val games = games(text, upcoming, results)
        take(gameQuestions)
        val before = prepared
        val current = articles.map { article -> before[article.id]?.takeIf { it.article == article } ?: prepare(article) }
        prepared = current.associateBy { it.article.id }

        val filters = filters.filter { take(it.phrases) }
        val words = text.split(' ').filter { it.isNotEmpty() }
        val asked = words.filter { it !in connectors }.ifEmpty { if (filters.isEmpty() && games.isEmpty()) words else emptyList() }
        if (asked.isEmpty() && filters.isEmpty()) return SearchResult(emptyList(), games)

        val today = day(now)
        val candidates = current.filter { news -> filters.all { filter -> filter.accepts(news, today) } }
        val vocabulary = HashSet<String>().apply { current.forEach { addAll(it.words) } }
        var corrected: String? = null
        val terms = asked.map { word ->
            val known = meanings(word).flatMapTo(HashSet()) { meaning -> vocabulary.filter { it.startsWith(meaning) } }
            if (known.isEmpty()) closest(stem(word), vocabulary)?.let { corrected = it; known += it }
            Term(known)
        }
        val matches = candidates.map { news -> news to terms.count { term -> term.words.any(news.words::contains) } }
        val best = matches.maxOfOrNull { it.second } ?: 0
        val exact = best == terms.size
        if (!exact && best == 0) return SearchResult(emptyList(), games, filters.map { it.label })
        val phrase = asked.joinToString(" ")
        val found = matches.filter { it.second == best }.map { it.first }.sortedByDescending { news ->
            val age = (now - news.article.publishedAt).coerceAtLeast(0) / DAY_MS
            terms.sumOf { term -> if (term.words.any(news.titleWords::contains)) 10.0 else 3.0 } +
                (if (asked.size > 1 && phrase in news.title) 6 else 0) + 5 * exp(-age / 4) + minOf(news.article.sourceCount, 3) * 0.5
        }
        // Só com filtro ("vídeos de hoje") a ordem natural é a mais nova primeiro.
        val ordered = if (terms.isEmpty()) found.sortedByDescending { it.article.publishedAt } else found
        return SearchResult(ordered.map { it.article }, games, filters.map { it.label }, corrected?.replaceFirstChar { it.uppercase() }, exact)
    }

    private fun prepare(article: NewsArticle): Prepared {
        val title = TextNormalizer.normalize(article.title)
        val rest = TextNormalizer.normalize(article.sourceName + " " + article.summary + " " + article.fullContent.orEmpty())
        val titleWords = title.split(' ').mapTo(HashSet(), ::stem)
        return Prepared(article, title, titleWords, rest.split(' ').mapTo(HashSet(titleWords), ::stem))
    }

    private fun games(text: String, upcoming: List<MatchEvent>, results: List<MatchEvent>): List<MatchEvent> {
        fun asks(phrases: List<String>) = phrases.any { " $it " in text }
        val words = text.split(' ').flatMap(::meanings)
        fun List<MatchEvent>.against() = filter { match -> TextNormalizer.normalize(match.opponent).split(' ').all { part -> stem(part) in words } }
        val played = results.sortedByDescending { it.kickoffEpochMs }
        return buildList {
            val opponents = upcoming.against() + played.against()
            if (asks(nextQuestions)) (upcoming.against().ifEmpty { upcoming }).firstOrNull()?.let(::add)
            else if (asks(lastQuestions)) (played.against().ifEmpty { played }).firstOrNull()?.let(::add)
            else if (opponents.isNotEmpty()) { upcoming.against().firstOrNull()?.let(::add); played.against().firstOrNull()?.let(::add) }
        }
    }

    companion object {
        const val MIN_LETTERS = 2
        private const val DAY_MS = 86_400_000.0
        private fun day(epoch: Long): LocalDate = Instant.ofEpochMilli(epoch).atZone(QuietHoursPolicy.CLUB_ZONE).toLocalDate()
        fun isSearchable(query: String) = query.count { it.isLetterOrDigit() } >= MIN_LETTERS

        private val nextQuestions = listOf("proximo jogo", "proximos jogos", "proxima partida", "quando joga", "quando e o jogo", "que horas", "que horas e o jogo",
            "onde assistir", "onde passa", "jogo de hoje")
        private val lastQuestions = listOf("ultimo jogo", "ultima partida", "ultimo resultado", "placar", "quanto foi")
        private val gameQuestions = (nextQuestions + lastQuestions).sortedByDescending { it.length }

        private fun market(direction: Direction, literal: String): Prepared.(LocalDate) -> Boolean = { move?.direction == direction || literal in titleWords }
        private fun category(category: NewsCategory): Prepared.(LocalDate) -> Boolean = { article.category == category }
        private val filters = listOf(
            Filter("Últimos 7 dias", listOf("essa semana", "esta semana", "nesta semana", "nessa semana", "ultimos dias")) { today -> day > today.minusDays(7) },
            Filter("Semana passada", listOf("semana passada")) { today -> day <= today.minusDays(7) },
            Filter("Hoje", listOf("de hoje", "hoje")) { today -> day == today },
            Filter("Ontem", listOf("de ontem", "ontem")) { today -> day == today.minusDays(1) },
            Filter("Vídeos", listOf("videos", "video")) { article.isVideo },
            Filter("Renovações", listOf("quem renova", "renovacoes", "renovacao"), market(Direction.RENOVACAO, "renovacao")),
            Filter("Saídas", listOf("quem sai", "quem saiu", "quem vai sair", "saidas", "saida", "vendas", "barca"), market(Direction.SAIDA, "saida")),
            Filter("Chegadas", listOf("quem chega", "quem chegou", "quem vem", "chegadas", "chegada", "reforcos", "reforco", "contratacoes", "contratacao"), market(Direction.CHEGADA, "reforco")),
            Filter("Mercado", listOf("mercado da bola", "mercado", "transferencias", "negociacoes")) { move != null },
            Filter("Base", listOf("categorias de base", "da base", "na base", "base", "sub 20", "sub 17", "sub 15", "copinha"), category(NewsCategory.BASE)),
            Filter("Feminino", listOf("futebol feminino", "feminino", "meninas da colina"), category(NewsCategory.FEMININO)),
            Filter("Futsal", listOf("futsal"), category(NewsCategory.FUTSAL)),
            Filter("Oficial", listOf("oficial", "oficiais")) { article.reliability == ReliabilityBadge.OFICIAL },
            Filter("Rumores", listOf("rumores", "rumor", "boatos", "boato")) { article.reliability == ReliabilityBadge.RUMOR },
            Filter("Humor", listOf("memes", "meme", "humor", "zoeira")) { HumorClassifier.isHumor(article) }
        )

        /** Palavras de ligação e as que estariam em todas as notícias. */
        private val connectors = ("a o as os e de da do das dos em no na nos nas um uma com por para pra pro que qual quais quem quando onde como foi vai ser esta ta tem " +
            "sobre noticia noticias ultima ultimas ultimo ultimos tudo mais vasco vascao gigante jogador jogadores").split(' ').toSet()

        private val groups = listOf("flamengo mengo mengao flamerda urubu framengo", "fluminense flu fluzao fluminenc", "botafogo fogao bota",
            "tecnico treinador", "lesao lesionado machucado contundido contusao", "milhoes dinheiro grana valores", "arbitragem arbitro juiz var",
            "torcida torcedores torcedor", "zagueiro zaga", "goleiro arqueiro", "uniforme camisa", "ingresso bilhete", "escalacao escalado time titular", "sao januario caldeirao")
            .map { it.split(' ').map(::stem) }

        /** A palavra e seus apelidos ou sinônimos. */
        private fun meanings(word: String): Set<String> = stem(word).let { stem -> groups.filter { stem in it }.flatten().toSet() + stem }

        /** Plural e singular viram a mesma palavra. */
        internal fun stem(word: String): String = when {
            word.length < 5 -> word
            word.endsWith("oes") || word.endsWith("aes") -> word.dropLast(3) + "ao"
            word.endsWith("ais") -> word.dropLast(2) + "l"
            word.endsWith("ores") -> word.dropLast(2)
            word.endsWith("ns") -> word.dropLast(2) + "m"
            word.endsWith("s") && !word.endsWith("ss") -> word.dropLast(1)
            else -> word
        }

        /** A palavra conhecida mais próxima, com a mesma inicial: uma letra errada, ou duas nas longas. */
        internal fun closest(word: String, vocabulary: Collection<String>): String? {
            if (word.length < 4) return null
            val limit = if (word.length >= 8) 2 else 1
            return vocabulary.asSequence().filter { it.first() == word.first() && kotlin.math.abs(it.length - word.length) <= limit }
                .map { it to distance(word, it) }.filter { it.second <= limit }.minWithOrNull(compareBy({ it.second }, { it.first }))?.first
        }

        /** Letras trocadas, faltando, sobrando ou fora de ordem. */
        private fun distance(a: String, b: String): Int {
            val rows = Array(a.length + 1) { i -> IntArray(b.length + 1) { j -> if (i == 0) j else if (j == 0) i else 0 } }
            for (i in 1..a.length) for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                rows[i][j] = minOf(rows[i - 1][j] + 1, rows[i][j - 1] + 1, rows[i - 1][j - 1] + cost)
                if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) rows[i][j] = minOf(rows[i][j], rows[i - 2][j - 2] + 1)
            }
            return rows[a.length][b.length]
        }

        /** Nomes mais citados nos últimos dias, para sugerir antes de a pessoa digitar. */
        fun trending(articles: List<NewsArticle>, now: Long, limit: Int = 6): List<String> =
            articles.filter { now - it.publishedAt <= 3 * DAY_MS }.flatMap { TransferStory.names(it.title).distinct() }
                .groupingBy { it }.eachCount().entries.filter { it.value >= 2 }.sortedByDescending { it.value }.take(limit).map { it.key }
    }
}
