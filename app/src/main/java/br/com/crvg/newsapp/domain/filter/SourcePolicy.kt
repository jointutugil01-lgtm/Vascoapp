package br.com.crvg.newsapp.domain.filter

import br.com.crvg.newsapp.domain.model.SourceTier

/** Regras por fonte, usadas tanto na coleta quanto na limpeza do banco. */
object SourcePolicy {
    /** Fontes que só tratam do Vasco: não precisam citar o clube no título. */
    private val dedicatedSources = setOf(
        "ge-vasco", "netvasco", "youtube-vascotv", "youtube-pedrosa", "youtube-garone", "youtube-avascainos"
    )

    /** Canais do próprio clube. Imprensa e canais de torcedores não entram aqui. */
    private val officialSources = setOf("youtube-vascotv")

    fun isOfficial(sourceId: String?): Boolean = sourceId in officialSources

    fun accepts(sourceId: String?, title: String, summary: String, tier: SourceTier): Boolean =
        sourceId in dedicatedSources || StrictClubFilter.accepts(title, summary, tier)
}
