package br.com.crvg.newsapp.data.local

data class StandingRow(val position: Int, val club: String, val points: Int, val played: Int, val wins: Int, val draws: Int, val losses: Int, val crestUrl: String? = null)
data class CompetitionTable(val competition: String, val season: String, val rows: List<StandingRow>)

object DefaultStandings {
    val competitions = listOf("Carioca", "Brasileirão")
    val tables = mapOf(
        "Carioca" to CompetitionTable("Carioca", "2025", listOf(
            StandingRow(1, "Flamengo", 23, 11, 7, 2, 2), StandingRow(2, "Volta Redonda", 20, 11, 6, 2, 3),
            StandingRow(3, "Fluminense", 17, 11, 4, 5, 2), StandingRow(4, "Vasco", 17, 11, 4, 5, 2))),
        "Brasileirão" to CompetitionTable("Brasileirão", "2025", emptyList())
    )
}

object RemoteStandings {
    const val RAW_URL = "https://raw.githubusercontent.com/jointutugil01-lgtm/Vascoapp/main/standings.json"
    fun load(): Map<String, CompetitionTable>? = try {
        val connection = java.net.URL(RAW_URL).openConnection() as java.net.HttpURLConnection
        connection.connectTimeout = 2500
        connection.readTimeout = 2500
        connection.requestMethod = "GET"
        connection.inputStream.bufferedReader().use { reader ->
            val root = org.json.JSONObject(reader.readText())
            val competitions = root.getJSONArray("competitions")
            buildMap {
                for (i in 0 until competitions.length()) {
                    val item = competitions.getJSONObject(i)
                    val rowsJson = item.getJSONArray("rows")
                    val rows = buildList {
                        for (j in 0 until rowsJson.length()) {
                            val row = rowsJson.getJSONObject(j)
                            add(StandingRow(row.getInt("position"), row.getString("club"), row.getInt("points"), row.getInt("played"), row.getInt("wins"), row.getInt("draws"), row.getInt("losses"), row.optString("crestUrl").takeIf(String::isNotBlank)))
                        }
                    }
                    put(item.getString("competition"), CompetitionTable(item.getString("competition"), item.getString("season"), rows))
                }
            }
        }
    } catch (_: Exception) { null }
}
