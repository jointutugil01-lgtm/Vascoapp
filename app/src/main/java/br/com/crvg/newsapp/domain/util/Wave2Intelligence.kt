package br.com.crvg.newsapp.domain.util

import br.com.crvg.newsapp.domain.filter.TextNormalizer
import br.com.crvg.newsapp.domain.model.MatchEvent
import br.com.crvg.newsapp.domain.model.NewsArticle

object TransferTracker {
    enum class Stage { SONDAGEM, PROPOSTA, AVANCADO, FECHADO, MELOU }
    data class Topic(val player: String, val stage: Stage, val articles: List<NewsArticle>)

    fun classify(text: String): Stage? {
        val value = TextNormalizer.normalize(text)
        return when {
            listOf("melou", "desistiu", "negocio cancelado", "nao vem").any(value::contains) -> Stage.MELOU
            listOf("fechado", "acertado", "assinou", "contratacao anunciada").any(value::contains) -> Stage.FECHADO
            listOf("avancado", "avancada", "reta final", "detalhes finais").any(value::contains) -> Stage.AVANCADO
            listOf("proposta", "oferta oficial").any(value::contains) -> Stage.PROPOSTA
            listOf("sondagem", "interesse", "negocia", "negociacao").any(value::contains) -> Stage.SONDAGEM
            else -> null
        }
    }

    fun group(articles: List<NewsArticle>): List<Topic> {
        val grouped = articles.mapNotNull { article ->
            val stage = classify(article.title + " " + article.summary) ?: return@mapNotNull null
            val normalized = TextNormalizer.normalize(article.title)
            val player = Regex("\\b(?:por|de) ([\\p{L}][\\p{L} .'-]{1,40})", RegexOption.IGNORE_CASE)
                .find(article.title)?.groupValues?.getOrNull(1)?.trim()?.trimEnd('.', ',', ':')
                ?: normalized.substringBefore(" proposta").substringBefore(" sondagem").substringBefore(" negocia").trim()
            Topic(player.take(48).ifBlank { article.title.take(48) }, stage, listOf(article))
        }.groupBy { TextNormalizer.normalize(it.player) }
        val priority = mapOf(Stage.SONDAGEM to 1, Stage.PROPOSTA to 2, Stage.AVANCADO to 3, Stage.FECHADO to 4, Stage.MELOU to 5)
        return grouped.values.map { group ->
            val latest = group.maxBy { priority.getValue(it.stage) }
            latest.copy(articles = group.flatMap { it.articles }.distinctBy { it.id })
        }.sortedWith(compareByDescending<Topic> { it.articles.size }.thenBy { TextNormalizer.normalize(it.player) }).take(4)
    }
}

object PressConferenceDigest {
    data class Digest(val articles: List<NewsArticle>, val sourceCount: Int)
    private val cues = listOf("coletiva", "entrevista coletiva", " coletiva de imprensa", " coletiva pos")
    fun create(articles: List<NewsArticle>): Digest? {
        val matches = articles.filter { article ->
            val text = TextNormalizer.normalize(article.title + " " + article.summary)
            cues.any(text::contains)
        }
        if (matches.isEmpty()) return null
        val sources = matches.maxOfOrNull { it.sourceCount } ?: matches.mapNotNull { it.sourceId }.distinct().size
        return Digest(matches.sortedByDescending { it.sourceCount }.take(3), sources)
    }
}

object DecisiveDay {
    fun label(match: MatchEvent): String? {
        val opponent = TextNormalizer.normalize(match.opponent)
        val competition = TextNormalizer.normalize(match.competition)
        return when {
            listOf("flamengo", "fluminense", "botafogo").any(opponent::contains) -> "Clássico"
            listOf("final", "mata mata", "mata-mata", "quartas", "semifinal", "oitavas", "eliminatoria").any(competition::contains) -> "Jogo decisivo"
            else -> null
        }
    }
}

object ClubCrestSlug {
    fun from(name: String): String = TextNormalizer.normalize(name)
        .replace(Regex("[^a-z0-9]+"), "_").trim('_')
}
