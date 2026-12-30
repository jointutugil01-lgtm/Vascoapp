package br.com.crvg.newsapp.domain.util

import org.jsoup.Jsoup

/** Localiza a imagem de perfil que o próprio site ou canal publica na sua página. */
object ProfileImageParser {
    private const val MIN_ICON_SIZE = 96

    fun youTubeAvatar(html: String): String? =
        sequenceOf(
            Regex("<meta property=\"og:image\" content=\"(https://[^\"]+)\""),
            Regex("<link rel=\"image_src\" href=\"(https://[^\"]+)\""),
            Regex("\"avatar\":\\{\"thumbnails\":\\[\\{\"url\":\"(https://[^\"]+)\"")
        ).firstNotNullOfOrNull { it.find(html)?.groupValues?.get(1) }

    fun siteIcon(html: String, pageUrl: String): String? {
        val links = Jsoup.parse(html, pageUrl).select("link[rel][href]").mapNotNull { link ->
            val rel = link.attr("rel").lowercase()
            val url = link.absUrl("href")
            if (!rel.contains("icon") || !url.startsWith("https://") || url.substringBefore('?').endsWith(".svg", true)) null
            else Triple(rel.contains("apple-touch-icon"), largestSide(link.attr("sizes")), url)
        }
        return links.filter { it.first }.maxByOrNull { it.second }?.third
            ?: links.filter { it.second >= MIN_ICON_SIZE }.maxByOrNull { it.second }?.third
    }

    private fun largestSide(sizes: String): Int =
        Regex("(\\d+)x\\d+", RegexOption.IGNORE_CASE).findAll(sizes).maxOfOrNull { it.groupValues[1].toIntOrNull() ?: 0 } ?: 0
}
