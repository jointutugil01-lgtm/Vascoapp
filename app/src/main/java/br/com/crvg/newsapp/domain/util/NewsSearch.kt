package br.com.crvg.newsapp.domain.util

import br.com.crvg.newsapp.domain.filter.TextNormalizer
import br.com.crvg.newsapp.domain.model.NewsArticle

/** Procura nas notícias guardadas, sem diferenciar acentos nem maiúsculas. Guarda o texto já preparado entre uma letra e outra. */
class NewsSearch {
    private class Prepared(val article: NewsArticle, val title: String, val all: String)
    private var prepared = emptyMap<String, Prepared>()

    fun find(articles: List<NewsArticle>, query: String): List<NewsArticle> {
        val terms = TextNormalizer.normalize(query).split(' ').filter { it.isNotEmpty() }
        if (terms.sumOf { it.length } < MIN_LETTERS) return emptyList()
        val before = prepared
        val current = articles.map { article -> before[article.id]?.takeIf { it.article == article } ?: prepare(article) }
        prepared = current.associateBy { it.article.id }
        // Cada palavra digitada vale pelo começo: "couti" acha "Coutinho", mas "ana" não acha "semana".
        fun String.hasAll() = terms.all { contains(" $it") }
        return current.filter { it.all.hasAll() }
            .sortedWith(compareByDescending<Prepared> { it.title.hasAll() }.thenByDescending { it.article.publishedAt })
            .map { it.article }
    }

    private fun prepare(article: NewsArticle): Prepared {
        val title = " " + TextNormalizer.normalize(article.title)
        return Prepared(article, title, title + " " + TextNormalizer.normalize(
            article.sourceName + " " + article.summary + " " + article.fullContent.orEmpty()))
    }

    companion object { const val MIN_LETTERS = 2 }
}
