package br.com.crvg.newsapp.data.remote

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RssFetcherFreshnessTest {
    @Test fun dropsEightAndSixtyDayOldItems() {
        val now = 1_800_000_000_000L
        assertFalse(RssFetcher.isFresh(now - 8L * 24 * 60 * 60 * 1000, now))
        assertFalse(RssFetcher.isFresh(now - 60L * 24 * 60 * 60 * 1000, now))
    }
    @Test fun keepsItemsWithinSevenDays() {
        val now = 1_800_000_000_000L
        assertTrue(RssFetcher.isFresh(now, now))
        assertTrue(RssFetcher.isFresh(now - 7L * 24 * 60 * 60 * 1000, now))
        assertTrue(RssFetcher.isFresh(now - 3L * 24 * 60 * 60 * 1000, now))
    }
}
