package br.com.crvg.newsapp.data.local

import br.com.crvg.newsapp.domain.model.NewsSource
import br.com.crvg.newsapp.domain.model.SourceTier

object DefaultSources {
    val all = listOf(
        NewsSource("google-vasco", "Google Notícias · Vasco", "https://news.google.com/rss/search?q=Vasco+da+Gama+when:7d&hl=pt-BR&gl=BR&ceid=BR:pt-419", SourceTier.TIER_3),
        NewsSource("ge-vasco", "ge · Vasco", "https://pox.globo.com/rss/ge/vas/", SourceTier.TIER_1)
    )
}
