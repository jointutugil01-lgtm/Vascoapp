package br.com.crvg.newsapp.domain.util

import java.net.URI
import java.net.URISyntaxException
import java.util.Locale

object ShareFormatter {
    private val trackingKeys = setOf(
        "fbclid", "gclid", "dclid", "msclkid", "igshid", "mc_cid", "mc_eid",
        "gbraid", "wbraid", "_ga", "_gl", "ref", "referrer", "cmpid", "ocid", "mkt_tok", "vero_id"
    )

    fun format(title: String, url: String): String = title + "\n" + normalizeUrl(url)

    fun normalizeUrl(url: String): String {
        val input = url.trim()
        val uri = try {
            URI(input)
        } catch (_: URISyntaxException) {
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
            part.isNotEmpty() && !key.startsWith("utm_") && key !in trackingKeys
        }.sorted().joinToString("&")
        return scheme + "://" + host + portPart + path + if (query.isEmpty()) "" else "?" + query
    }
}
