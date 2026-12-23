package br.com.crvg.newsapp.data.remote

import br.com.crvg.newsapp.domain.filter.TextNormalizer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import org.jsoup.nodes.Element

class OfflineReaderExtractor(private val client: OkHttpClient) {
    suspend fun extract(url: String): String? = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder().url(url).header("User-Agent", "Android-NewsReader/1.0").build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val body = response.body ?: return@use null
                val doc = Jsoup.parse(body.byteStream(), null, response.request.url.toString())
                val restricted = doc.select(
                    "meta[content=false][property=article:content_is_restricted], " +
                        "[data-paywall=true], .paywall, #paywall"
                ).isNotEmpty()
                val text = TextNormalizer.normalize(doc.body().text())
                if (restricted || listOf("conteudo exclusivo para assinantes", "assine para continuar lendo",
                        "subscribe to continue reading").any { TextNormalizer.containsPhrase(text, it) }) {
                    return@use null
                }
                doc.select("script, style, nav, footer, aside, iframe, form, noscript, header, .ads, .advertisement, .share, .comments, .related").remove()
                val article = doc.select("article").maxByOrNull { it.text().length }
                val container = article ?: largestParagraphContainer(doc.body())
                val paragraphs = container?.select("p")?.map { it.text().trim() }
                    ?.filter { it.isNotBlank() }.orEmpty()
                val content = if (paragraphs.isNotEmpty()) paragraphs.joinToString("\n\n")
                    else article?.text().orEmpty()
                content.trim().take(MAX_CHARS).takeIf { it.isNotBlank() }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    private fun largestParagraphContainer(body: Element): Element? {
        val candidates = body.select("p").flatMap { paragraph ->
            listOfNotNull(paragraph.parent(), paragraph.parent()?.parent())
        }.filter { it != body && it.tagName() != "html" }.distinct()
        return candidates.maxByOrNull { candidate -> candidate.select("p").sumOf { it.text().length } }
            ?: body.takeIf { it.select("p").isNotEmpty() }
    }

    companion object {
        const val MAX_CHARS = 25_000
    }
}
