package br.com.crvg.newsapp.domain.filter

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.net.URI
import java.util.Locale

/**
 * Rejects aggregator marks and generic portal assets before URLs reach Coil.
 * It deliberately does not probe remote image dimensions: URL metadata is used
 * for deterministic filtering without adding network work to feed rendering.
 */
object ImageUrlFilter {
    private val blockedMarkers = listOf("google_news", "google-news")
    private val genericAssetName = Regex("(?i)(?:^|[/_-])(favicon|logo|default|placeholder)(?:[/_.?-]|$)")
    private val squareDimensions = Regex("""(?i)(?:^|[/=_-])(\d{1,3})x(\d{1,3})(?:[/_.?&=-]|$)""")
    private val googleSizedIcon = Regex("""(?i)(?:=|[?&])s(\d{1,3})(?:-c|&|$)""")
    private val googleSizedPair = Regex("""(?i)(?:=|[?&])w(\d{1,3})-h(\d{1,3})(?:-|&|$)""")

    fun isGoogleNewsUrl(value: String?): Boolean {
        val host = host(value) ?: return false
        return host == "news.google.com" || host.endsWith(".news.google.com")
    }

    fun filter(value: String?): String? {
        val candidate = value?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        // Nomes de arquivo com acento ou espaço são comuns e válidos; o OkHttp os codifica.
        val uri = runCatching { URI(candidate) }.getOrNull() ?: candidate.toHttpUrlOrNull()?.toUri() ?: return null
        val scheme = uri.scheme?.lowercase(Locale.ROOT)
        if (scheme != "http" && scheme != "https") return null
        val host = uri.host?.lowercase(Locale.ROOT) ?: return null
        if (host == "news.google.com" || host.endsWith(".news.google.com") ||
            host == "googleusercontent.com" || host.endsWith(".googleusercontent.com")) return null

        val fingerprint = (host + uri.rawPath.orEmpty() + "?" + uri.rawQuery.orEmpty()).lowercase(Locale.ROOT)
        if (blockedMarkers.any(fingerprint::contains) || genericAssetName.containsMatchIn(uri.rawPath.orEmpty())) return null
        if (isTinySquareIcon(uri, fingerprint)) return null
        return candidate
    }

    private fun isTinySquareIcon(uri: URI, fingerprint: String): Boolean {
        val pair = googleSizedPair.find(fingerprint)
        if (pair != null) {
            val width = pair.groupValues[1].toIntOrNull() ?: return false
            val height = pair.groupValues[2].toIntOrNull() ?: return false
            if (width <= 160 && height <= 160) return true
        }
        val googleSize = googleSizedIcon.find(fingerprint)?.groupValues?.getOrNull(1)?.toIntOrNull()
        if (googleSize != null && googleSize <= 96) return true

        val dimensions = squareDimensions.find(uri.rawPath.orEmpty() + "?" + uri.rawQuery.orEmpty())
        if (dimensions != null) {
            val width = dimensions.groupValues[1].toIntOrNull() ?: return false
            val height = dimensions.groupValues[2].toIntOrNull() ?: return false
            if (width <= 160 && height <= 160 && kotlin.math.abs(width - height) <= 16) return true
        }

        val query = uri.rawQuery.orEmpty().split('&').mapNotNull { part ->
            val pieces = part.split('=', limit = 2)
            if (pieces.size == 2) pieces[0].lowercase(Locale.ROOT) to pieces[1].toIntOrNull() else null
        }.toMap()
        val width = query["width"] ?: query["w"] ?: query["sz"] ?: query["size"]
        val height = query["height"] ?: query["h"] ?: width
        return width != null && height != null && width <= 160 && height <= 160 &&
            kotlin.math.abs(width - height) <= 16
    }

    private fun host(value: String?): String? {
        val candidate = value?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return runCatching { URI(candidate).host?.lowercase(Locale.ROOT) }.getOrNull()
    }
}
