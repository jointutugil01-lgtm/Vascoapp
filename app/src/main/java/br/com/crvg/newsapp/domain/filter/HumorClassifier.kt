package br.com.crvg.newsapp.domain.filter

import br.com.crvg.newsapp.domain.model.NewsArticle
import java.time.Instant

/** Memes e provocações: ganham etiqueta, não viram aviso e têm limite por dia no feed. */
object HumorClassifier {
    const val MAX_PER_DAY = 7
    private val terms = listOf("meme", "memes", "zoeira", "zoacao", "zoa", "zoam", "zombam", "brinca com", "brincam com", "brincadeira",
        "provocacao", "provoca rival", "provoca o rival", "provoca rivais", "provoca flamengo", "provoca o flamengo", "provoca fluminense",
        "provoca o fluminense", "provoca botafogo", "provoca o botafogo", "provocam rival", "ironiza", "ironizam", "debocha", "tira onda",
        "web nao perdoa", "internet nao perdoa", "torcida nao perdoa", "torcedores nao perdoam", "bom humor", "hilario", "piada", "piadas")

    fun isHumor(article: NewsArticle): Boolean = isHumor(article.title)
    fun isHumor(title: String): Boolean {
        val normalized = TextNormalizer.normalize(title)
        return terms.any { TextNormalizer.containsPhrase(normalized, it) }
    }

    /** Mantém as mais novas de cada dia (horário de Brasília), sem mexer na ordem da lista. */
    fun limit(articles: List<NewsArticle>): List<NewsArticle> {
        val extra = articles.filter(::isHumor).sortedByDescending { it.publishedAt }
            .groupBy { Instant.ofEpochMilli(it.publishedAt).atZone(QuietHoursPolicy.CLUB_ZONE).toLocalDate() }
            .values.flatMap { it.drop(MAX_PER_DAY) }.mapTo(HashSet()) { it.id }
        return if (extra.isEmpty()) articles else articles.filter { it.id !in extra }
    }
}
