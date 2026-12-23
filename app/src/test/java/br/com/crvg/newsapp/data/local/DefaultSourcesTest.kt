package br.com.crvg.newsapp.data.local

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.URI

class DefaultSourcesTest {
    @Test fun googleNewsSevenDayFilterLivesInsideSearchQuery() {
        val url = URI(DefaultSources.all.single { it.id == "google-vasco" }.rssUrl)
        val params = url.rawQuery.orEmpty().split('&')
        val searchQuery = params.firstOrNull { it.startsWith("q=") }.orEmpty()
        assertTrue(searchQuery.contains("when:7d"))
        assertFalse(params.any { it.startsWith("when=") })
    }
}
