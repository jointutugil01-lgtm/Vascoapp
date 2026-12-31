package br.com.crvg.newsapp.domain.model

/** Identidade pública de quem publicou a notícia. A foto vem sempre da página do próprio autor. */
data class SourceProfile(
    val key: String,
    val name: String,
    val handle: String?,
    val pageUrl: String?,
    val avatarPageUrl: String? = pageUrl,
    val isYouTube: Boolean = false
)

object SourceProfiles {
    private data class Known(val pageUrl: String, val avatarPageUrl: String = pageUrl)

    private val sites = mapOf(
        "ge-vasco" to Known("https://ge.globo.com/futebol/times/vasco/", "https://ge.globo.com/"),
        "netvasco" to Known("https://www.netvasco.com.br/"),
        "espn-futebol" to Known("https://www.espn.com.br/"),
        "gazeta-vasco" to Known("https://www.gazetaesportiva.com/times/vasco/", "https://www.gazetaesportiva.com/"),
        "jogada10-vasco" to Known("https://jogada10.com.br/vasco/", "https://jogada10.com.br/")
    )
    private val channels = mapOf(
        "youtube-vascotv" to "@vascodagama2108",
        "youtube-pedrosa" to "@Canaldopedrosa",
        "youtube-garone" to "@CanaldoGarone",
        "youtube-avascainos" to "@avascainos",
        "youtube-futebol-maximo" to "@futebolmaximo",
        "youtube-cazetv" to "@CazeTV"
    )

    fun of(sourceId: String?, sourceName: String, channelId: String?): SourceProfile {
        sites[sourceId]?.let { return SourceProfile(sourceId!!, sourceName, null, it.pageUrl, it.avatarPageUrl) }
        if (sourceId != null && channelId != null) {
            return SourceProfile(sourceId, sourceName, channels[sourceId],
                "https://www.youtube.com/channel/$channelId", isYouTube = true)
        }
        return SourceProfile("name:" + sourceName.lowercase(), sourceName, null, null)
    }
}
