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
    private data class Known(val handle: String, val pageUrl: String, val avatarPageUrl: String = pageUrl)

    private val sites = mapOf(
        "ge-vasco" to Known("ge.globo.com", "https://ge.globo.com/futebol/times/vasco/", "https://ge.globo.com/"),
        "netvasco" to Known("netvasco.com.br", "https://www.netvasco.com.br/"),
        "espn-futebol" to Known("espn.com.br", "https://www.espn.com.br/")
    )
    private val channels = mapOf(
        "youtube-vascotv" to "@vascodagama2108",
        "youtube-pedrosa" to "@Canaldopedrosa",
        "youtube-garone" to "@CanaldoGarone",
        "youtube-avascainos" to "@avascainos",
        "youtube-futebol-maximo" to "@futebolmaximo",
        "youtube-cazetv" to "@CazeTV"
    )

    fun of(sourceId: String?, sourceName: String, channelId: String?, outletUrl: String?): SourceProfile {
        sites[sourceId]?.let { return SourceProfile(sourceId!!, sourceName, it.handle, it.pageUrl, it.avatarPageUrl) }
        if (sourceId != null && channelId != null) {
            return SourceProfile(sourceId, sourceName, channels[sourceId],
                "https://www.youtube.com/channel/$channelId", isYouTube = true)
        }
        // Google Notícias só indica o caminho: o crédito é do veículo que publicou.
        val domain = outletUrl?.substringAfter("://")?.substringBefore('/')?.removePrefix("www.")?.takeIf { it.isNotBlank() }
        return SourceProfile("outlet:" + (domain ?: sourceName.lowercase()), sourceName, domain, outletUrl)
    }
}
