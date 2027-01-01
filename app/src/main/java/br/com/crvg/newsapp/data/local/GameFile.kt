package br.com.crvg.newsapp.data.local

import br.com.crvg.newsapp.domain.filter.QuietHoursPolicy
import br.com.crvg.newsapp.domain.model.MatchEvent
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

data class StandingRow(val position: Int, val club: String, val points: Int, val played: Int, val wins: Int, val draws: Int, val losses: Int,
    val goalsFor: Int, val goalsAgainst: Int) {
    val goalDifference: Int get() = goalsFor - goalsAgainst
}
data class StandingGroup(val name: String?, val rows: List<StandingRow>)
data class CompetitionTable(val competition: String, val season: String, val groups: List<StandingGroup>)

/** Uma fase do mata-mata, com os jogos do Vasco nela (nenhum, só a ida ou ida e volta). */
data class KnockoutPhase(val name: String, val dates: String?, val detail: String?, val opponent: String?, val matches: List<MatchEvent>)
data class KnockoutPath(val competition: String, val season: String, val notice: String?, val phases: List<KnockoutPhase>)

/**
 * Conteúdo de dados/jogos.json: a única fonte de jogos e classificação. O formato está em AGENTS.md.
 * Qualquer campo inválido recusa o arquivo inteiro, para nunca mostrar dados pela metade.
 */
data class GameFile(val updatedAt: Long, val matches: List<MatchEvent>, val tables: List<CompetitionTable>,
    val paths: List<KnockoutPath> = emptyList(), val crestPages: Map<String, String> = emptyMap()) {
    companion object {
        const val NAME = "jogos.json"
        val COMPETITIONS = listOf("Carioca", "Brasileirão", "Copa do Brasil", "Sul-Americana")

        fun parse(text: String): GameFile {
            val root = JSONObject(text)
            val updatedAt = LocalDateTime.parse(root.getString("atualizadoEm")).toEpoch()
            val matches = root.getJSONArray("jogos").objects().map { match(it, updatedAt) }
            require(matches.isNotEmpty()) { "Nenhum jogo no arquivo" }
            require(matches.map { it.id }.toSet().size == matches.size) { "Jogo com id repetido" }
            return GameFile(updatedAt, matches, root.getJSONArray("tabelas").objects().map(::table),
                root.optJSONArray("caminhos")?.objects().orEmpty().map { path(it, matches) },
                root.optJSONObject("escudos")?.let { crests -> crests.keys().asSequence().associateWith(crests::getString) }.orEmpty())
        }

        private fun match(json: JSONObject, updatedAt: Long): MatchEvent {
            val opponent = json.getString("adversario").also { require(it.isNotBlank()) }
            val home = json.getBoolean("vascoEmCasa")
            val first = LocalDate.parse(json.getString("data"))
            val time = json.text("hora")?.let(LocalTime::parse)
            val last = json.text("ate")?.let(LocalDate::parse) ?: first
            require(last >= first) { "Intervalo de datas invertido" }
            // Sem horário, o jogo vale até o fim do último dia possível e não gera alerta.
            val kickoff = (if (time != null) first.atTime(time) else last.atTime(23, 59)).toEpoch()
            val score = if (json.has("golsVasco") || json.has("golsAdversario")) {
                val vasco = json.count("golsVasco"); val other = json.count("golsAdversario")
                if (home) "Vasco $vasco × $other $opponent" else "$opponent $other × $vasco Vasco"
            } else null
            return MatchEvent(
                id = json.getString("id").also { require(it.isNotBlank()) }, opponent = opponent,
                competition = json.getString("competicao") + " • " + json.getString("fase"),
                kickoffEpochMs = kickoff, broadcastChannel = json.text("transmissao"), venue = json.text("local"),
                scoreSummary = score, updatedAt = updatedAt, isHome = home,
                dateLabel = if (time == null) dayRange(first, last) else null
            )
        }

        private fun path(json: JSONObject, matches: List<MatchEvent>) = KnockoutPath(json.getString("competicao"), json.getString("temporada"),
            json.text("aviso"), json.getJSONArray("fases").objects().map { phase ->
                val ids = phase.optJSONArray("jogos")?.let { ids -> List(ids.length()) { ids.getString(it) } }.orEmpty()
                val games = ids.map { id -> requireNotNull(matches.firstOrNull { it.id == id }) { "Fase com jogo inexistente: $id" } }
                KnockoutPhase(phase.getString("nome"), phase.text("datas"), phase.text("detalhe"),
                    phase.text("adversario") ?: games.firstOrNull()?.opponent, games)
            })

        private fun table(json: JSONObject) = CompetitionTable(json.getString("competicao"), json.getString("temporada"),
            json.getJSONArray("grupos").objects().map { group ->
                StandingGroup(group.text("nome"), group.getJSONArray("clubes").objects().mapIndexed { index, row ->
                    val wins = row.count("v"); val draws = row.count("e"); val losses = row.count("d")
                    StandingRow(index + 1, row.getString("clube"), 3 * wins + draws - row.optInt("punicao", 0),
                        wins + draws + losses, wins, draws, losses, row.count("gp"), row.count("gc"))
                })
            })

        internal fun dayRange(first: LocalDate, last: LocalDate): String {
            fun day(date: LocalDate) = "%02d".format(date.dayOfMonth)
            fun full(date: LocalDate) = day(date) + "/" + "%02d".format(date.monthValue)
            return when {
                first == last -> full(first)
                first.month == last.month -> day(first) + "–" + full(last)
                else -> full(first) + "–" + full(last)
            }
        }

        private fun LocalDateTime.toEpoch() = atZone(QuietHoursPolicy.CLUB_ZONE).toInstant().toEpochMilli()
        private fun JSONArray.objects(): List<JSONObject> = List(length()) { getJSONObject(it) }
        private fun JSONObject.text(key: String): String? = if (isNull(key)) null else getString(key).trim().takeIf { it.isNotEmpty() }
        private fun JSONObject.count(key: String): Int = getInt(key).also { require(it >= 0) { "$key negativo" } }
    }
}
