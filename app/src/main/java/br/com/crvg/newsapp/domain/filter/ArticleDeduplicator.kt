package br.com.crvg.newsapp.domain.filter

import java.net.URI
import java.security.MessageDigest
import java.util.Locale

object ArticleDeduplicator {
    const val TITLE_THRESHOLD = 0.72

    fun normalizeUrl(url: String): String {
        val input = url.trim()
        val uri = try {
            URI(input)
        } catch (_: java.net.URISyntaxException) {
            return input.substringBefore('#').trimEnd('/')
        }
        val scheme = uri.scheme?.lowercase(Locale.ROOT)
        val host = uri.host?.lowercase(Locale.ROOT)
        if (scheme !in setOf("http", "https") || host == null) {
            return input.substringBefore('#').trimEnd('/')
        }
        val port = uri.port
        val portPart = if (port == -1 || (scheme == "http" && port == 80) ||
            (scheme == "https" && port == 443)) "" else ":" + port
        val path = uri.rawPath.orEmpty().trimEnd('/')
        val query = uri.rawQuery.orEmpty().split('&').filter { part ->
            val key = part.substringBefore('=').lowercase(Locale.ROOT)
            part.isNotEmpty() && !key.startsWith("utm_") && key != "fbclid"
        }.joinToString("&")
        return scheme + "://" + host + portPart + path + if (query.isEmpty()) "" else "?" + query
    }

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
        val a = TextNormalizer.normalize(first).split(' ').filter { it.isNotEmpty() }.toSet()
        val b = TextNormalizer.normalize(second).split(' ').filter { it.isNotEmpty() }.toSet()
        val union = a union b
        return if (union.isEmpty()) 0.0 else (a intersect b).size.toDouble() / union.size
    }

    fun isDuplicate(firstUrl: String, firstTitle: String, secondUrl: String, secondTitle: String): Boolean {
        val a = normalizeUrl(firstUrl)
        val b = normalizeUrl(secondUrl)
        return (a.isNotEmpty() && a == b) || titleSimilarity(firstTitle, secondTitle) >= TITLE_THRESHOLD
    }
}
