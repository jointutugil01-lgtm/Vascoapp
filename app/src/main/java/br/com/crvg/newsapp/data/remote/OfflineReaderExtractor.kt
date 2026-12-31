package br.com.crvg.newsapp.data.remote

import br.com.crvg.newsapp.domain.filter.ImageUrlFilter
import br.com.crvg.newsapp.domain.filter.TextNormalizer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import org.jsoup.nodes.Element

data class ExtractedArticle(val content: String?, val imageUrl: String?)

class OfflineReaderExtractor(private val client: OkHttpClient) {
    suspend fun extract(url: String): String? = extractArticle(url).content

    suspend fun extractArticle(url: String): ExtractedArticle = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder().url(url).header("User-Agent", RssFetcher.BROWSER_USER_AGENT)
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8").build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use ExtractedArticle(null, null)
                val body = response.body ?: return@use ExtractedArticle(null, null)
                val resolvedPageUrl = response.request.url.toString()
                val doc = Jsoup.parse(body.byteStream(), null, resolvedPageUrl)
                val canonicalUrl = doc.selectFirst("link[rel=canonical][href]")?.absUrl("href")
                    ?.takeIf(String::isNotBlank)
                val googleRedirect = ImageUrlFilter.isGoogleNewsUrl(url)
                val publisherPageUrl = when {
                    !ImageUrlFilter.isGoogleNewsUrl(resolvedPageUrl) -> resolvedPageUrl
                    googleRedirect && !canonicalUrl.isNullOrBlank() &&
                        !ImageUrlFilter.isGoogleNewsUrl(canonicalUrl) -> canonicalUrl
                    else -> null
                }
                val imageCandidate = doc.selectFirst(
                    "meta[property=og:image][content], meta[name=twitter:image][content], meta[property=twitter:image][content]"
                )?.attr("content")?.takeIf(String::isNotBlank)
                    ?.let { raw -> response.request.url.resolve(raw)?.newBuilder()?.scheme("https")?.build()?.toString() }
                val image = if (googleRedirect && publisherPageUrl == null) null
                    else ImageUrlFilter.filter(imageCandidate.takeIf { publisherPageUrl != null || !googleRedirect })

                val restricted = doc.select("meta[content=false][property=article:content_is_restricted], [data-paywall=true], .paywall, #paywall").isNotEmpty()
                val text = TextNormalizer.normalize(doc.body().text())
                if (restricted || listOf("conteudo exclusivo para assinantes", "assine para continuar lendo",
                        "subscribe to continue reading").any { TextNormalizer.containsPhrase(text, it) }) {
                    return@use ExtractedArticle(null, image)
                }
                doc.select("script, style, nav, footer, aside, iframe, form, noscript, header, .ads, .advertisement, .share, .comments, .related").remove()
                val article = doc.select("article").maxByOrNull { it.text().length }
                val container = article ?: largestParagraphContainer(doc.body())
                val paragraphs = container?.select("p")?.filterNot(::isOnlyLinks)?.map { it.text().trim() }?.filter { it.isNotBlank() }.orEmpty()
                val content = (if (paragraphs.isNotEmpty()) paragraphs.joinToString("\n\n") else article?.text().orEmpty())
                    .trim().take(MAX_CHARS).takeIf { it.isNotBlank() }
                ExtractedArticle(content, image)
            }
        } catch (e: CancellationException) { throw e }
        catch (_: Exception) { ExtractedArticle(null, null) }
    }

    /** Parágrafo feito quase só de links é chamada para outra matéria, não texto da notícia. */
    private fun isOnlyLinks(paragraph: Element): Boolean {
        val total = paragraph.text().length
        return total > 0 && paragraph.select("a").sumOf { it.text().length } >= total * 0.8
    }

    private fun largestParagraphContainer(body: Element): Element? {
        val candidates = body.select("p").flatMap { listOfNotNull(it.parent(), it.parent()?.parent()) }
            .filter { it != body && it.tagName() != "html" }.distinct()
        return candidates.maxByOrNull { c -> c.select("p").sumOf { it.text().length } } ?: body.takeIf { it.select("p").isNotEmpty() }
    }

    companion object { const val MAX_CHARS = 25_000 }
}
