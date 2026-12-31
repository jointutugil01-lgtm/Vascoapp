package br.com.crvg.newsapp.data.local

import br.com.crvg.newsapp.domain.model.NewsSource
import br.com.crvg.newsapp.domain.model.SourceTier

object DefaultSources {
    val all = listOf(
        NewsSource("ge-vasco", "ge · Vasco", "https://pox.globo.com/rss/ge/futebol/times/vasco", SourceTier.TIER_1),
        NewsSource("netvasco", "NETVASCO", "https://www.netvasco.com.br/news/rss.xml", SourceTier.TIER_1),
        NewsSource("gazeta-vasco", "Gazeta Esportiva", "https://www.gazetaesportiva.com/times/vasco/feed/", SourceTier.TIER_2),
        NewsSource("jogada10-vasco", "Jogada10", "https://jogada10.com.br/vasco/feed/", SourceTier.TIER_2),
        NewsSource("espn-futebol", "ESPN · Futebol", "https://www.espn.com.br/rss/futebol", SourceTier.TIER_2),
        NewsSource("youtube-vascotv", "VascoTV", youtube("UCZD5qcen7lbLPFTjfvdLFcw"), SourceTier.TIER_1),
        NewsSource("youtube-pedrosa", "Canal do Pedrosa", youtube("UCYso1FunnN8smnrhdcqpWbQ"), SourceTier.TIER_2),
        NewsSource("youtube-garone", "Canal do Garone", youtube("UCFjD1Afh_d7O7NZTzM3_OuQ"), SourceTier.TIER_2),
        NewsSource("youtube-avascainos", "Atenção Vascaínos!", youtube("UCRfPAk1AyQXr0VHVHFtaaag"), SourceTier.TIER_2),
        NewsSource("youtube-futebol-maximo", "Futebol Máximo", youtube("UCjbnazLwevrhQxGfbws_VmQ"), SourceTier.TIER_3),
        NewsSource("youtube-cazetv", "CazéTV", youtube("UCZiYbVptd3PVPf4f6eR6UaQ"), SourceTier.TIER_3)
    )

    private fun youtube(channelId: String) = "https://www.youtube.com/feeds/videos.xml?channel_id=$channelId"
}
