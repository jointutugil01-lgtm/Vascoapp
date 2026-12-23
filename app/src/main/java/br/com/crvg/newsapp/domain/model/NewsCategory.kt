package br.com.crvg.newsapp.domain.model

enum class NewsCategory(val priority: Int) {
    PROFISSIONAL(3),
    BASE(2),
    FEMININO(2),
    FUTSAL(1),
    AREIA(1),
    OUTRAS(1)
}
