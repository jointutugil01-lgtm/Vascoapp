package br.com.crvg.newsapp.domain.util

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReaderRouteGuardTest {
    @Test fun onlySha256ArticleIdsCanEnterReaderRoute() {
        assertTrue(ReaderRouteGuard.isValidArticleId("a".repeat(64)))
        assertFalse(ReaderRouteGuard.isValidArticleId(""))
        assertFalse(ReaderRouteGuard.isValidArticleId("not-an-id"))
        assertFalse(ReaderRouteGuard.isValidArticleId("g".repeat(64)))
    }
}
