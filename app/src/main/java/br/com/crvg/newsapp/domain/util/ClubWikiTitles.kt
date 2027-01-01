package br.com.crvg.newsapp.domain.util

import br.com.crvg.newsapp.domain.filter.TextNormalizer

/** Página de cada clube na Wikipédia em português, de onde vem o escudo. */
object ClubWikiTitles {
    private val titles = mapOf(
        "vasco" to "Club de Regatas Vasco da Gama", "madureira" to "Madureira Esporte Clube",
        "boavista" to "Boavista Sport Club", "botafogo" to "Botafogo de Futebol e Regatas",
        "fluminense" to "Fluminense Football Club", "americano" to "Americano Futebol Clube",
        "portuguesa rj" to "Associação Atlética Portuguesa (Rio de Janeiro)",
        "flamengo" to "Clube de Regatas do Flamengo", "volta redonda" to "Volta Redonda Futebol Clube",
        "bangu" to "Bangu Atlético Clube", "nova iguacu" to "Nova Iguaçu Futebol Clube",
        "sampaio correa rj" to "Sampaio Corrêa Futebol e Esporte",
        "vitoria" to "Esporte Clube Vitória", "palmeiras" to "Sociedade Esportiva Palmeiras",
        "corinthians" to "Sport Club Corinthians Paulista", "sao paulo" to "São Paulo Futebol Clube",
        "santos" to "Santos Futebol Clube", "gremio" to "Grêmio Foot-Ball Porto Alegrense",
        "internacional" to "Sport Club Internacional", "atletico mg" to "Clube Atlético Mineiro",
        "atletico mineiro" to "Clube Atlético Mineiro", "cruzeiro" to "Cruzeiro Esporte Clube",
        "bahia" to "Esporte Clube Bahia", "athletico pr" to "Club Athletico Paranaense",
        "coritiba" to "Coritiba Foot Ball Club", "bragantino" to "Red Bull Bragantino",
        "red bull bragantino" to "Red Bull Bragantino", "mirassol" to "Mirassol Futebol Clube",
        "chapecoense" to "Associação Chapecoense de Futebol", "remo" to "Clube do Remo",
        "fortaleza" to "Fortaleza Esporte Clube", "novorizontino" to "Grêmio Novorizontino",
        "vila nova" to "Vila Nova Futebol Clube", "juventude" to "Esporte Clube Juventude"
    )

    /** Páginas informadas em dados/jogos.json: um clube novo ganha escudo sem precisar de APK novo. */
    @Volatile var extra: Map<String, String> = emptyMap()
        set(value) { field = value.mapKeys { TextNormalizer.normalize(it.key) } }

    fun of(club: String): String? = TextNormalizer.normalize(club).let { extra[it] ?: titles[it] }
}
