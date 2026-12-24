package br.com.crvg.newsapp.domain.filter

import java.security.MessageDigest
import br.com.crvg.newsapp.domain.util.ShareFormatter

object ArticleDeduplicator {
    const val TITLE_THRESHOLD = 0.72
    const val DEDUP_WINDOW_MS = 48L * 60 * 60 * 1000

    fun normalizeHeadline(title: String): String = TextNormalizer.normalize(title.substringBeforeLast(" - ").let { tail ->
        if (title.lastIndexOf(" - ") > 0) title.substring(0, title.lastIndexOf(" - ")) else tail
    })

    fun normalizeUrl(url: String): String = ShareFormatter.normalizeUrl(url)

    fun articleId(normalizedUrl: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(normalizedUrl.toByteArray(Charsets.UTF_8))
        val hex = "0123456789abcdef"
        return buildString(digest.size * 2) {
            for (byte in digest) {
                val value = byte.toInt() and 0xff
                append(hex[value ushr 4])
                append(hex[value and 15])
            }
        }
    }

    fun titleSimilarity(first: String, second: String): Double {
        val a = normalizeHeadline(first).split(' ').filter { it.isNotEmpty() }.toSet()
        val b = normalizeHeadline(second).split(' ').filter { it.isNotEmpty() }.toSet()
        val union = a union b
        return if (union.isEmpty()) 0.0 else (a intersect b).size.toDouble() / union.size
    }

    fun isDuplicate(firstUrl: String, firstTitle: String, secondUrl: String, secondTitle: String): Boolean {
        val a = normalizeUrl(firstUrl)
        val b = normalizeUrl(secondUrl)
        return (a.isNotEmpty() && a == b) || titleSimilarity(firstTitle, secondTitle) >= TITLE_THRESHOLD
    }
}
