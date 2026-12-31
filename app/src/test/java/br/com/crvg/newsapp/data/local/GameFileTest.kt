package br.com.crvg.newsapp.data.local

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import br.com.crvg.newsapp.data.repository.GameRepository
import br.com.crvg.newsapp.data.repository.MatchRepository
import br.com.crvg.newsapp.domain.model.MatchEvent
import br.com.crvg.newsapp.domain.util.ClubWikiTitles
import br.com.crvg.newsapp.domain.util.MatchScore
import br.com.crvg.newsapp.domain.util.MatchScoreFormatter
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.time.OffsetDateTime

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class GameFileTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val database = Room.inMemoryDatabaseBuilder(context, ClubNewsDatabase::class.java).allowMainThreadQueries().build()
    private val matches = MatchRepository(database)
    private val dao = database.matchEventDao()

    @After fun close() = database.close()

    private fun epoch(text: String) = OffsetDateTime.parse(text).toInstant().toEpochMilli()

    private fun json(updated: String, games: String) = """{"atualizadoEm":"$updated","jogos":[$games],"tabelas":[
        {"competicao":"Carioca","temporada":"2099","grupos":[{"clubes":[{"clube":"Vasco","v":3,"e":1,"d":0,"gp":9,"gc":2}]}]}]}"""

    private fun game(id: String, date: String = "2099-01-13", extra: String = ",\"hora\":\"21:30\"") =
        """{"id":"$id","competicao":"Carioca","fase":"1ª rodada","data":"$date","adversario":"Bangu","vascoEmCasa":false$extra}"""

    private fun repository(body: () -> Pair<Int, String>) = GameRepository(context, matches, OkHttpClient.Builder().addInterceptor { chain ->
        val (code, text) = body()
        Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).code(code).message("").body(text.toResponseBody()).build()
    }.build())

    @Test fun realFileIsValidAndEveryClubHasACrest() {
        val file = GameFile.parse(File("../dados/jogos.json").readText())
        val clubs = file.matches.map { it.opponent } + file.tables.flatMap { t -> t.groups.flatMap { g -> g.rows.map { it.club } } }
        clubs.toSet().forEach { assertNotNull("Sem escudo: $it", ClubWikiTitles.of(it)) }
        assertTrue(file.tables.all { it.competition in GameFile.COMPETITIONS })
    }

    @Test fun readsBrasiliaTimeScoreAndTable() {
        val file = GameFile.parse(json("2099-01-14T08:00", game("a", extra = ",\"hora\":\"21:30\",\"golsVasco\":2,\"golsAdversario\":1")))
        val match = file.matches.single()
        assertEquals(epoch("2099-01-13T21:30:00-03:00"), match.kickoffEpochMs)
        assertEquals(MatchScore(1, 2), MatchScoreFormatter.parse(match))
        assertEquals(StandingRow(1, "Vasco", 10, 4, 3, 1, 0, 9, 2), file.tables.single().groups.single().rows.single())
    }

    @Test fun matchWithoutTimeKeepsTheRangeAndGetsNoAlert() = runBlocking {
        val match = GameFile.parse(json("2099-01-01T08:00", game("a", "2099-03-31", ",\"ate\":\"2099-04-01\""))).matches.single()
        assertEquals("31/03–01/04", match.dateLabel)
        assertFalse(match.hasTime)
        matches.replaceAll(listOf(match))
        assertTrue(matches.inWindow(0, Long.MAX_VALUE).isEmpty())
    }

    @Test fun rescheduledMatchIsNotDuplicatedAndAlertsAgain() = runBlocking {
        fun event(id: String, kickoff: Long) = MatchEvent(id, "Bangu", "Carioca", kickoff, updatedAt = 0, isHome = true)
        val kickoff = epoch("2099-01-13T21:30:00-03:00")
        matches.replaceAll(listOf(event("seed-antigo", kickoff), event("a", kickoff)))
        assertTrue(matches.claimPreMatch("a"))
        matches.replaceAll(listOf(event("a", kickoff)))
        assertEquals(listOf("a"), dao.getAll().map { it.id })
        assertTrue(dao.getAll().single().notifiedPreMatch)
        matches.replaceAll(listOf(event("a", kickoff + 86_400_000)))
        assertFalse(dao.getAll().single().notifiedPreMatch)
    }

    @Test fun newerRemoteFileReplacesGamesAndBadOneIsIgnored() = runBlocking {
        var answer = 200 to json("2099-01-01T08:00", game("novo"))
        val repository = repository { answer }
        repository.load()
        assertNotNull(matches.getById("carioca-2027-r1"))
        assertTrue(repository.refresh())
        assertEquals(listOf("novo"), dao.getAll().map { it.id })
        assertEquals("2099", repository.tables.value.single().season)

        listOf(404 to "", 200 to "{", 200 to json("2099-02-01T08:00", game("x", "31/12")), 200 to json("2098-01-01T08:00", game("velho"))).forEach {
            answer = it
            assertFalse(repository.refresh())
            assertEquals(listOf("novo"), dao.getAll().map { it.id })
        }

        // Reabrir sem internet mantém o último arquivo baixado.
        matches.replaceAll(emptyList())
        repository { 404 to "" }.load()
        assertNotNull(matches.getById("novo"))
        assertNull(matches.getById("carioca-2027-r1"))
    }
}
