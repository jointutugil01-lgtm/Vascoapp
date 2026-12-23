package br.com.crvg.newsapp.data.local

import org.junit.Assert.assertFalse
import org.junit.Assert.assertEquals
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

    @Test fun youtubeChannelsUseOnlyVerifiedChannelIds() {
        val ids = DefaultSources.all.filter { it.id.startsWith("youtube-") }.map { it.rssUrl.substringAfter("channel_id=") }.toSet()
        assertEquals(setOf(
            "UCZD5qcen7lbLPFTjfvdLFcw", "UCYso1FunnN8smnrhdcqpWbQ", "UCFjD1Afh_d7O7NZTzM3_OuQ",
            "UCRfPAk1AyQXr0VHVHFtaaag", "UCjbnazLwevrhQxGfbws_VmQ", "UCZiYbVptd3PVPf4f6eR6UaQ"
        ), ids)
    }
}
