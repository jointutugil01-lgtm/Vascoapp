package br.com.crvg.newsapp.domain.model

import android.net.Uri

/** O que o app deve mostrar quando a pessoa toca em um aviso. */
sealed interface OpenRequest {
    data class Article(val id: String) : OpenRequest
    data object Games : OpenRequest

    fun toUri(): Uri = when (this) {
        is Article -> Uri.fromParts(ARTICLE, id, null)
        Games -> Uri.fromParts(GAMES, "proximos", null)
    }

    companion object {
        private const val ARTICLE = "colina-noticia"
        private const val GAMES = "colina-jogos"

        fun of(uri: Uri?): OpenRequest? = when (uri?.scheme) {
            ARTICLE -> uri.schemeSpecificPart?.takeIf { it.isNotBlank() }?.let(::Article)
            GAMES -> Games
            else -> null
        }
    }
}
