package br.com.crvg.newsapp.data.remote

import br.com.crvg.newsapp.domain.model.NewsSource
import br.com.crvg.newsapp.domain.model.SourceTier
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class YouTubeFeedParserTest {
    @Test fun extractsImageFromHtmlInsideDescriptionCdata() {
        val now = 1_800_000_000_000L
        val xml = """<rss><channel><item><title>Vasco vence</title><link>https://site.test/noticia</link><pubDate>${java.time.Instant.ofEpochMilli(now).toString()}</pubDate><description><![CDATA[<p>Resumo</p><img src="https://site.test/vasco.jpg"/>]]></description></item></channel></rss>"""
        val item = RssFetcher(OkHttpClient()).parseXml(xml, "https://site.test/rss", now, isVideo = false).single()
        assertEquals("https://site.test/vasco.jpg", item.imageUrl)
    }

    @Test fun parsesAtomVideoAndDropsEntriesOutsideSevenDayWindow() {
        val now = 1_800_000_000_000L
        val fresh = java.time.Instant.ofEpochMilli(now - 60_000).toString()
        val stale = java.time.Instant.ofEpochMilli(now - 8L * 24 * 60 * 60 * 1000).toString()
        val xml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <feed xmlns="http://www.w3.org/2005/Atom" xmlns:media="http://search.yahoo.com/mrss/">
              <entry>
                <title>Vasco TV: bastidores da vitória</title>
                <link rel="alternate" href="https://www.youtube.com/watch?v=vasco123" />
                <published>$fresh</published>
                <media:group><media:thumbnail url="https://i.ytimg.com/vi/vasco123/hqdefault.jpg" /></media:group>
              </entry>
              <entry>
                <title>Vídeo antigo</title>
                <link rel="alternate" href="https://www.youtube.com/watch?v=old123" />
                <published>$stale</published>
                <media:group><media:thumbnail url="https://i.ytimg.com/vi/old123/hqdefault.jpg" /></media:group>
              </entry>
            </feed>
        """.trimIndent()
        val source = NewsSource("youtube-vascotv", "VascoTV", "https://www.youtube.com/feeds/videos.xml?channel_id=UCZD5qcen7lbLPFTjfvdLFcw", SourceTier.TIER_1)
        val result = RssFetcher(OkHttpClient()).parseXml(xml, source.rssUrl, now, isVideo = true)
        assertEquals(1, result.size)
        assertEquals("Vasco TV: bastidores da vitória", result.single().title)
        assertEquals("https://www.youtube.com/watch?v=vasco123", result.single().url)
        assertEquals("https://i.ytimg.com/vi/vasco123/hqdefault.jpg", result.single().imageUrl)
        assertTrue(result.single().isVideo)
        assertFalse(result.single().publishedAt < now - RssFetcher.MAX_FEED_AGE_MS)
    }
}
