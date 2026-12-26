package br.com.crvg.newsapp.domain.util

import br.com.crvg.newsapp.domain.model.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ArticleMediaUrlTest {
    @Test fun derivesPosterForYouTubeWatchShortsAndShortLinks() {
        val expected = "https://i.ytimg.com/vi/abc_123xyz/hqdefault.jpg"
        assertEquals(expected, ArticleMediaUrl.youtubeThumbnail("https://www.youtube.com/watch?v=abc_123xyz"))
        assertEquals(expected, ArticleMediaUrl.youtubeThumbnail("https://youtube.com/shorts/abc_123xyz"))
        assertEquals(expected, ArticleMediaUrl.youtubeThumbnail("https://youtu.be/abc_123xyz"))
    }

    @Test fun rejectsMalformedAndUnrelatedVideoLinks() {
        assertNull(ArticleMediaUrl.youtubeThumbnail("https://example.com/watch?v=abc_123xyz"))
        assertNull(ArticleMediaUrl.youtubeThumbnail("https://youtube.com/watch?v=short"))
        assertNull(ArticleMediaUrl.youtubeThumbnail("not a URL"))
    }

    @Test fun validFeedImageWinsAndVideoPosterIsUsedWhenImageIsMissing() {
        val article = NewsArticle("id", "title", "title", "", url = "https://youtube.com/watch?v=abc_123xyz",
            normalizedUrl = "", sourceId = null, sourceName = "VascoTV", sourceTier = SourceTier.TIER_1,
            category = NewsCategory.PROFISSIONAL, reliability = ReliabilityBadge.OFICIAL, clickbaitScore = 0,
            publishedAt = 1, fetchedAt = 1, isVideo = true)
        assertEquals("https://i.ytimg.com/vi/abc_123xyz/hqdefault.jpg", ArticleMediaUrl.resolve(article))
        assertEquals("https://site.test/photo.jpg", ArticleMediaUrl.resolve(article.copy(imageUrl = "https://site.test/photo.jpg")))
    }
}
