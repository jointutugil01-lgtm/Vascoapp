package br.com.crvg.newsapp.domain.util

import org.junit.Assert.assertEquals
import org.junit.Test

class ShareFormatterTest {
    @Test fun stripsTrackingAndPreservesUsefulParameters() {
        assertEquals(
            "Vasco vence\nhttps://example.com/noticia?id=42",
            ShareFormatter.format("Vasco vence", "https://EXAMPLE.com/noticia/?utm_source=x&fbclid=y&gclid=z&id=42#section")
        )
    }

    @Test fun removesAllKnownTrackingKeysCaseInsensitively() {
        assertEquals(
            "https://example.com/story",
            ShareFormatter.normalizeUrl("https://example.com/story/?UTM_MEDIUM=social&gClId=1&fbclid=2&mc_cid=3")
        )
    }
}
