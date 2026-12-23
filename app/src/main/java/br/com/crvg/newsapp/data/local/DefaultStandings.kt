package br.com.crvg.newsapp.data.local

data class StandingRow(val position: Int, val club: String, val points: Int, val played: Int, val wins: Int, val draws: Int, val losses: Int)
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
