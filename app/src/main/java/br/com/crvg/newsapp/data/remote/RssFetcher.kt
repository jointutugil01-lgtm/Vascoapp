package br.com.crvg.newsapp.data.remote

import br.com.crvg.newsapp.domain.model.NewsSource
import br.com.crvg.newsapp.domain.filter.ImageUrlFilter
import br.com.crvg.newsapp.BuildConfig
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

data class RssItem(val title: String, val summary: String, val url: String, val publishedAt: Long, val imageUrl: String?, val isVideo: Boolean = false)
sealed interface FeedFetchResult {
    val source: NewsSource
    data class Success(override val source: NewsSource, val items: List<RssItem>) : FeedFetchResult
    data class Failure(override val source: NewsSource, val reason: String) : FeedFetchResult
}
class RssFetcher(private val client: OkHttpClient) {
    suspend fun fetch(source: NewsSource): FeedFetchResult = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder().url(source.rssUrl).header("User-Agent", BROWSER_USER_AGENT)
                .header("Accept", "application/rss+xml, application/atom+xml, application/xml, text/xml, */*").build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) throw IOException("HTTP " + response.code)
                val body = response.body ?: throw IOException("Resposta vazia")
                val base = response.request.url
                val now = System.currentTimeMillis()
                val isYouTube = source.rssUrl.contains("youtube.com/feeds/videos.xml", true)
                FeedFetchResult.Success(source, parseXml(decodeXml(body.readAtMost(), body.contentType()?.charset()), base.toString(), now, isYouTube))
            }
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) { FeedFetchResult.Failure(source, failureReason(e)) }
    }
    internal fun parseXml(xml: String, base: String, now: Long, isVideo: Boolean): List<RssItem> {
        val doc = Jsoup.parse(xml, base, Parser.xmlParser())
        val items = doc.getElementsByTag("item")
        val entries = if (items.isNotEmpty()) items else doc.getElementsByTag("entry")
        if (entries.isEmpty() && doc.select("rss, feed, rdf|RDF").isEmpty()) throw IOException("Formato RSS/Atom inválido")
        return entries.take(200).mapNotNull { parseEntry(it, base, now, isVideo) }
    }
    private fun parseEntry(entry: Element, base: String, now: Long, isVideo: Boolean): RssItem? {
        fun child(vararg names: String) = entry.children().firstOrNull { e -> names.any { it.equals(e.tagName(), true) } }
        fun plain(value: String) = Jsoup.parseBodyFragment(value).text().trim()
        val title = plain(child("title")?.text().orEmpty())
        if (title.isBlank()) return null
        val link = entry.children().firstOrNull { it.tagName().equals("link", true) && (it.attr("rel").isEmpty() || it.attr("rel") == "alternate") } ?: return null
        val rawLink = link.attr("href").ifBlank { link.text() }.takeIf(String::isNotBlank) ?: return null
        val baseUrl = base.toHttpUrlOrNull() ?: return null
        val url = baseUrl.resolve(normalizeUrl(rawLink))?.toString() ?: return null
        val summaryElement = child("description", "summary", "content", "content:encoded")
        val summary = plain(summaryElement?.text().orEmpty()).replace(feedSignature, "").trim()
        val dateText = child("pubDate", "published", "updated", "dc:date")?.text().orEmpty()
        val publishedAt = parseDate(dateText)
        if (publishedAt == null) {
            if (BuildConfig.DEBUG) android.util.Log.d(TAG, "Item descartado por data ausente/inválida: $title")
            return null
        }
        if (!isFresh(publishedAt, now)) return null
        val metadataImage = entry.allElements.firstNotNullOfOrNull { element ->
            val tag = element.tagName().lowercase(Locale.ROOT)
            val type = element.attr("type").lowercase(Locale.ROOT)
            val medium = element.attr("medium").lowercase(Locale.ROOT)
            val isImage = tag == "media:thumbnail" ||
                tag == "media:content" && (type.startsWith("image/") || medium == "image") ||
                tag == "enclosure" && type.startsWith("image/") || tag == "link" && type.startsWith("image/")
            if (isImage) element.attr("url").ifBlank { element.attr("href") }.takeIf(String::isNotBlank)?.let { checkedImage(baseUrl, it, title) } else null
        }
        val embeddedImage = listOfNotNull(summaryElement, child("content:encoded")).distinct().firstNotNullOfOrNull { block ->
            val markup = block.data().ifBlank { block.html() }
            Jsoup.parseBodyFragment(markup).selectFirst("img[src], img[data-src]")?.let { img ->
                checkedImage(baseUrl, img.attr("src").ifBlank { img.attr("data-src") }, title)
            }
        }
        return RssItem(title, summary, url, publishedAt, metadataImage ?: embeddedImage, isVideo)
    }
    /** Assinatura que o WordPress acrescenta ao resumo: "O post … apareceu primeiro em …". */
    private val feedSignature = Regex("""\s*(?:O post|The post|O artigo)\s.*(?:apareceu primeiro em|appeared first on)\s.*$""", RegexOption.IGNORE_CASE)
    private fun normalizeUrl(value: String) = when {
        value.startsWith("//") -> "https:$value"
        value.startsWith("http://", true) -> "https://" + value.substringAfter("://")
        else -> value
    }
    private fun resolveImage(base: okhttp3.HttpUrl, value: String) = base.resolve(normalizeUrl(value))?.toString()
    private fun checkedImage(base: okhttp3.HttpUrl, value: String, title: String): String? {
        val resolved = resolveImage(base, value) ?: return null
        return ImageUrlFilter.filter(resolved) ?: run {
            if (BuildConfig.DEBUG) android.util.Log.d(TAG, "Imagem RSS rejeitada para '$title': $resolved")
            null
        }
    }
    private fun parseDate(value: String): Long? {
        val text = value.trim()
        if (text.isEmpty()) return null
        val parsers = listOf<() -> Instant>({ Instant.parse(text) }, { OffsetDateTime.parse(text).toInstant() },
            { ZonedDateTime.parse(text, DateTimeFormatter.RFC_1123_DATE_TIME).toInstant() },
            { LocalDateTime.parse(text).toInstant(ZoneOffset.UTC) })
        for (parser in parsers) try { return parser().toEpochMilli() } catch (_: java.time.DateTimeException) { }
        val formats = listOf("EEE, d MMM uuuu HH:mm:ss Z", "d MMM uuuu HH:mm:ss Z", "EEE, d MMM uuuu HH:mm Z",
            "d MMM uuuu HH:mm Z", "EEE, d MMM uuuu HH:mm:ss z", "d MMM uuuu HH:mm:ss z", "EEE, d MMM yy HH:mm:ss Z")
        for (format in formats) try { return ZonedDateTime.parse(text, DateTimeFormatter.ofPattern(format, Locale.US)).toInstant().toEpochMilli() }
        catch (_: java.time.DateTimeException) { }
        return null
    }
    companion object {
        const val MAX_FEED_AGE_DAYS = 7L
        const val MAX_FEED_AGE_MS = MAX_FEED_AGE_DAYS * 24 * 60 * 60 * 1000
        const val BROWSER_USER_AGENT = "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
        private const val TAG = "RssFetcher"
        fun isFresh(publishedAt: Long, now: Long): Boolean = publishedAt in (now - MAX_FEED_AGE_MS)..now
    }
}
