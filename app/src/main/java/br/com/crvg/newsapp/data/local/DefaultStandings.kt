package br.com.crvg.newsapp.data.local

data class StandingRow(val position: Int, val club: String, val points: Int, val played: Int, val wins: Int, val draws: Int, val losses: Int,
    val crestUrl: String? = null, val goalsFor: Int? = null, val goalsAgainst: Int? = null) {
    val goalDifference: Int? get() = if (goalsFor != null && goalsAgainst != null) goalsFor - goalsAgainst else null
}
data class CompetitionTable(val competition: String, val season: String, val rows: List<StandingRow>)

object DefaultStandings {
    val competitions = listOf("Carioca", "Brasileirão", "Copa do Brasil", "Sul-Americana")
    val tables = mapOf(
        "Carioca" to CompetitionTable("Carioca", "2025", listOf(
            StandingRow(1, "Flamengo", 23, 11, 7, 2, 2), StandingRow(2, "Volta Redonda", 20, 11, 6, 2, 3),
            StandingRow(3, "Fluminense", 17, 11, 4, 5, 2), StandingRow(4, "Vasco", 17, 11, 4, 5, 2))),
        "Brasileirão" to CompetitionTable("Brasileirão", "2025", emptyList()),
        "Copa do Brasil" to CompetitionTable("Copa do Brasil", "2026", emptyList()),
        "Sul-Americana" to CompetitionTable("Sul-Americana", "2027", emptyList())
    )
}

object RemoteStandings {
    const val RAW_URL = "https://raw.githubusercontent.com/jointutugil01-lgtm/Vascoapp/main/standings.json"
    suspend fun load(): Map<String, CompetitionTable>? = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        var connection: java.net.HttpURLConnection? = null
        try {
            connection = java.net.URL(RAW_URL).openConnection() as java.net.HttpURLConnection
            connection.connectTimeout = 2500
            connection.readTimeout = 2500
            connection.requestMethod = "GET"
            val root = connection.inputStream.bufferedReader().use { org.json.JSONObject(it.readText()) }
            val competitions = root.getJSONArray("competitions")
            val result = buildMap {
                for (i in 0 until competitions.length()) {
                    val item = competitions.getJSONObject(i)
                    val rowsJson = item.getJSONArray("rows")
                    val rows = buildList {
                        for (j in 0 until rowsJson.length()) {
                            val row = rowsJson.getJSONObject(j)
                            add(StandingRow(row.getInt("position"), row.getString("club"), row.getInt("points"), row.getInt("played"), row.getInt("wins"), row.getInt("draws"), row.getInt("losses"), row.optString("crestUrl").takeIf(String::isNotBlank),
                                goalsFor = if (row.has("goalsFor")) row.getInt("goalsFor") else null, goalsAgainst = if (row.has("goalsAgainst")) row.getInt("goalsAgainst") else null))
                        }
                    }
                    put(item.getString("competition"), CompetitionTable(item.getString("competition"), item.getString("season"), rows))
                }
            }
            result.takeIf { it.isNotEmpty() }
        } catch (e: kotlinx.coroutines.CancellationException) { throw e }
        catch (_: Exception) { null }
        finally { connection?.disconnect() }
    }
}
