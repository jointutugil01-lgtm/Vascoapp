package br.com.crvg.newsapp.data.remote

import br.com.crvg.newsapp.domain.model.NewsSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import org.jsoup.parser.Parser
import java.io.IOException
import java.time.Instant
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

data class RssItem(
    val title: String,
    val summary: String,
    val url: String,
    val publishedAt: Long,
    val imageUrl: String?
)

sealed interface FeedFetchResult {
    val source: NewsSource

    data class Success(override val source: NewsSource, val items: List<RssItem>) : FeedFetchResult
    data class Failure(override val source: NewsSource, val reason: String) : FeedFetchResult
}

class RssFetcher(private val client: OkHttpClient) {
    suspend fun fetch(source: NewsSource): FeedFetchResult = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder().url(source.rssUrl)
                .header("User-Agent", "Android-NewsReader/1.0")
                .header("Accept", "application/rss+xml, application/atom+xml, application/xml, text/xml, */*")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) throw IOException("HTTP " + response.code)
                val body = response.body ?: throw IOException("Resposta vazia")
                val base = response.request.url
                val doc = Jsoup.parse(body.byteStream(), null, base.toString(), Parser.xmlParser())
                val items = doc.getElementsByTag("item")
                val entries = if (items.isNotEmpty()) items else doc.getElementsByTag("entry")
                if (entries.isEmpty() && doc.select("rss, feed, rdf|RDF").isEmpty()) {
                    throw IOException("Formato RSS/Atom inválido")
                }
                val now = System.currentTimeMillis()
                FeedFetchResult.Success(source, entries.take(200).mapNotNull { parseEntry(it, base.toString(), now) })
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FeedFetchResult.Failure(source, e.message?.take(200) ?: "Falha ao consultar fonte")
        }
    }

    private fun parseEntry(entry: Element, base: String, now: Long): RssItem? {
        fun child(vararg names: String): Element? = entry.children().firstOrNull { element ->
            names.any { it.equals(element.tagName(), ignoreCase = true) }
        }
        fun plain(value: String): String = Jsoup.parseBodyFragment(value).text().trim()
        val title = plain(child("title")?.text().orEmpty())
        if (title.isBlank()) return null
        val linkElements = entry.children().filter { it.tagName().equals("link", true) }
        val link = linkElements.firstOrNull { it.attr("rel").isEmpty() || it.attr("rel") == "alternate" }
            ?: return null
        val rawLink = link.attr("href").ifBlank { link.text() }.takeIf { it.isNotBlank() } ?: return null
        val url = base.toHttpUrlOrNull()?.resolve(rawLink)?.toString() ?: return null
        val summary = plain(child("description", "summary", "content", "content:encoded")?.text().orEmpty())
        val date = child("pubDate", "published", "updated", "dc:date")?.text().orEmpty()
        val image = entry.allElements.firstNotNullOfOrNull { element ->
            val tag = element.tagName().lowercase(Locale.ROOT)
            val type = element.attr("type").lowercase(Locale.ROOT)
            val medium = element.attr("medium").lowercase(Locale.ROOT)
            val isImage = tag == "media:thumbnail" ||
                ((tag == "enclosure" || tag == "media:content" || tag == "link") &&
                    (type.startsWith("image/") || medium == "image"))
            if (isImage) element.attr("url").ifBlank { element.attr("href") }.takeIf { it.isNotBlank() }
                ?.let { base.toHttpUrlOrNull()?.resolve(it)?.toString() } else null
        }
        return RssItem(title, summary, url, parseDate(date) ?: now, image)
    }

    private fun parseDate(value: String): Long? {
        val text = value.trim()
        if (text.isEmpty()) return null
        val iso = listOf<() -> Instant>(
            { Instant.parse(text) },
            { OffsetDateTime.parse(text).toInstant() },
            { ZonedDateTime.parse(text, DateTimeFormatter.RFC_1123_DATE_TIME).toInstant() },
            { LocalDateTime.parse(text).toInstant(ZoneOffset.UTC) }
        )
        for (parse in iso) {
            val instant = try { parse() } catch (_: java.time.DateTimeException) { null }
            if (instant != null) return instant.toEpochMilli()
        }
        val formats = listOf(
            "EEE, d MMM uuuu HH:mm:ss Z", "d MMM uuuu HH:mm:ss Z",
            "EEE, d MMM uuuu HH:mm Z", "d MMM uuuu HH:mm Z",
            "EEE, d MMM uuuu HH:mm:ss z", "d MMM uuuu HH:mm:ss z",
            "EEE, d MMM yy HH:mm:ss Z"
        )
        for (format in formats) {
            try {
                return ZonedDateTime.parse(text, DateTimeFormatter.ofPattern(format, Locale.US)).toInstant().toEpochMilli()
            } catch (_: java.time.DateTimeException) {
                // Try the next feed date format.
            }
        }
        return null
    }
}
