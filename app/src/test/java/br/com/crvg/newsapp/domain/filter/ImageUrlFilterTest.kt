package br.com.crvg.newsapp.domain.filter

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ImageUrlFilterTest {
    @Test fun rejectsGoogleNewsAndGenericAggregatorAssets() {
        assertNull(ImageUrlFilter.filter("https://news.google.com/images/logo.png"))
        assertNull(ImageUrlFilter.filter("https://lh3.googleusercontent.com/a/brand-mark"))
        assertNull(ImageUrlFilter.filter("https://cdn.publisher.test/assets/google_news_icon.webp"))
    }

    @Test fun rejectsLogosFaviconsPlaceholdersAndTinySquareIcons() {
        assertNull(ImageUrlFilter.filter("https://cdn.publisher.test/assets/logo-vasco.png"))
        assertNull(ImageUrlFilter.filter("https://cdn.publisher.test/favicon.ico"))
        assertNull(ImageUrlFilter.filter("https://cdn.publisher.test/images/default-image.jpg"))
        assertNull(ImageUrlFilter.filter("https://cdn.publisher.test/thumb/64x64/photo.jpg"))
        assertNull(ImageUrlFilter.filter("https://cdn.publisher.test/image?width=80&height=80"))
    }

    @Test fun keepsRealEditorialPhotographyUrls() {
        assertNotNull(ImageUrlFilter.filter("https://cdn.publisher.test/2026/12/vasco-em-campo-1200x675.webp"))
        assertNotNull(ImageUrlFilter.filter("https://i.ytimg.com/vi/abc123/hqdefault.jpg"))
        assertNotNull(ImageUrlFilter.filter("https://i.ytimg.com/vi/abc123/maxresdefault.jpg"))
        assertTrue(ImageUrlFilter.isGoogleNewsUrl("https://news.google.com/rss/articles/CBMi-example"))
    }
}
