package br.com.crvg.newsapp.data.local

import org.junit.Assert.assertFalse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DefaultSourcesTest {
    @Test fun everySourceIsDirectAndSecure() {
        assertTrue(DefaultSources.all.all { it.rssUrl.startsWith("https://") })
        assertFalse(DefaultSources.all.any { it.rssUrl.contains("news.google.com") })
        assertEquals(DefaultSources.all.size, DefaultSources.all.map { it.id }.toSet().size)
    }

    @Test fun youtubeChannelsUseOnlyVerifiedChannelIds() {
        val ids = DefaultSources.all.filter { it.id.startsWith("youtube-") }.map { it.rssUrl.substringAfter("channel_id=") }.toSet()
        assertEquals(setOf(
            "UCZD5qcen7lbLPFTjfvdLFcw", "UCYso1FunnN8smnrhdcqpWbQ", "UCFjD1Afh_d7O7NZTzM3_OuQ",
            "UCRfPAk1AyQXr0VHVHFtaaag", "UCjbnazLwevrhQxGfbws_VmQ", "UCZiYbVptd3PVPf4f6eR6UaQ"
        ), ids)
    }
}
