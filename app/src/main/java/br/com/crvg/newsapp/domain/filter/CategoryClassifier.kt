package br.com.crvg.newsapp.domain.filter

import br.com.crvg.newsapp.domain.model.NewsCategory

object CategoryClassifier {
    private val keywords = mapOf(
        NewsCategory.PROFISSIONAL to listOf("profissional", "time principal", "escalacao", "transferencia", "lesao"),
        // "base" sozinha também é "com base em".
        NewsCategory.BASE to listOf("da base", "de base", "pela base", "copinha", "copa sao paulo de futebol junior",
            "sub 20", "sub20", "sub 17", "sub17", "sub 16", "sub16", "sub 15", "sub15", "sub 14", "sub14", "sub 13", "sub13"),
        NewsCategory.FEMININO to listOf("feminino", "feminina", "mulheres", "meninas da colina"),
        NewsCategory.FUTSAL to listOf("futsal", "futebol de salao"),
        NewsCategory.AREIA to listOf("futebol de areia", "beach soccer"),
        // "remo" sozinho também é o Clube do Remo, adversário no futebol.
        NewsCategory.OUTRAS to listOf("basquete", "de remo", "remo do vasco", "remador", "remadores", "regata", "natacao", "atletismo", "esportes olimpicos", "judo", "volei")
    )

    fun classify(title: String, summary: String): NewsCategory {
        val text = TextNormalizer.normalize(title + " " + summary)
        val scores = keywords.map { (category, terms) ->
            category to terms.count { TextNormalizer.containsPhrase(text, it) }
        }
        val best = scores.sortedWith(
            compareByDescending<Pair<NewsCategory, Int>> { it.second }
                .thenByDescending { it.first.priority }
                .thenBy { it.first.ordinal }
        ).firstOrNull()
        return if (best == null || best.second == 0) NewsCategory.PROFISSIONAL else best.first
    }
}
