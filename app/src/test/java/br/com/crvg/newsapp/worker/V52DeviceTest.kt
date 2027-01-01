package br.com.crvg.newsapp.worker

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import br.com.crvg.newsapp.data.local.ClubNewsDatabase
import br.com.crvg.newsapp.data.local.GameFile
import br.com.crvg.newsapp.data.repository.AppUpdate
import br.com.crvg.newsapp.data.repository.CelebrationRepository
import br.com.crvg.newsapp.data.repository.MatchRepository
import br.com.crvg.newsapp.data.repository.SettingsRepository
import br.com.crvg.newsapp.data.repository.UpdateRepository
import br.com.crvg.newsapp.domain.model.MatchEvent
import br.com.crvg.newsapp.ui.components.VideoPositions
import br.com.crvg.newsapp.ui.components.aggregate
import br.com.crvg.newsapp.ui.components.youTubePage
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** O que a v5.2 guarda no aparelho: aviso de resultado, festa, versão nova, mata-mata e ponto do vídeo. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class V52DeviceTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val database = Room.inMemoryDatabaseBuilder(context, ClubNewsDatabase::class.java).allowMainThreadQueries().build()
    private val matches = MatchRepository(database)
    private val settings = SettingsRepository(database)
    private val kickoff = 1_800_000_000_000L // 05h em Brasília
    private val later = kickoff + 8 * 3_600_000L
    private val shown get() = shadowOf(context.getSystemService(NotificationManager::class.java)).allNotifications.map { it.extras.getCharSequence("android.title").toString() }
    private var onScreen = false
    private val results = ResultAlertDispatcher(context, matches, settings, NotificationHelper(context)) { onScreen }

    @After fun close() = database.close()
    private fun event(id: String, score: String?, start: Long = kickoff) = MatchEvent(id, "Bangu", "Carioca • 1ª rodada", start, scoreSummary = score, updatedAt = 0, isHome = false)
    private fun put(vararg events: MatchEvent) = runBlocking { matches.replaceAll(events.toList(), later) }

    @Test fun announcesEachResultOnce() = runBlocking {
        shadowOf(context).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        put(event("velho", "Bangu 1 × 1 Vasco"), event("a", null))
        results.dispatch(later)
        assertEquals(emptyList<String>(), shown)
        put(event("velho", "Bangu 1 × 1 Vasco"), event("a", "Bangu 0 × 2 Vasco"))
        results.dispatch(later); results.dispatch(later)
        assertEquals(listOf("Fim de jogo: Bangu 0 × 2 Vasco"), shown)
    }

    @Test fun resultSeenInTheAppIsNotAnnounced() = runBlocking {
        shadowOf(context).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        results.dispatch(later)
        put(event("a", "Bangu 0 × 2 Vasco"))
        onScreen = true; results.dispatch(later)
        onScreen = false; results.dispatch(later)
        assertEquals(emptyList<String>(), shown)
    }

    @Test fun resultWaitsForTheQuietHoursToEnd() = runBlocking {
        shadowOf(context).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        results.dispatch(later)
        settings.setQuietStart(0); settings.setQuietEnd(8 * 60); settings.setQuietEnabled(true)
        put(event("a", "Bangu 0 × 2 Vasco"))
        results.dispatch(kickoff + 3_600_000)
        assertEquals(0, shown.size)
        results.dispatch(later)
        assertEquals(1, shown.size)
    }

    @Test fun eachVictoryHasOneParty() {
        val party = CelebrationRepository(context)
        assertNull(party.take(listOf(event("a", "Bangu 2 × 0 Vasco")), later))
        assertNull(party.take(listOf(event("a", "Bangu 0 × 2 Vasco")), later + 5 * 86_400_000L))
        assertEquals("a", party.take(listOf(event("a", "Bangu 0 × 2 Vasco")), later)?.id)
        assertNull(party.take(listOf(event("a", "Bangu 0 × 2 Vasco")), later))
    }

    private fun updates(body: () -> Pair<Int, String>) = UpdateRepository(context, OkHttpClient.Builder().addInterceptor { chain ->
        val (code, text) = body()
        Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).code(code).message("").body(text.toResponseBody()).build()
    }.build(), installed = "5.2")
    private fun release(version: String, url: String = "https://github.com/jointutugil01-lgtm/Vascoapp/releases/download/v$version/Colina_News_v$version.apk") =
        """{"tag_name":"v$version","assets":[{"browser_download_url":"$url"}]}"""

    @Test fun offersOnlyANewerVersionFromThisProject() = runBlocking {
        var answer = 404 to ""
        val day = 86_400_000L
        val updates = updates { answer }
        updates.check(day); assertNull(updates.available.value)
        answer = 200 to release("5.10")
        updates.check(day + 1); assertNull("Consulta de novo só depois de 12 h", updates.available.value)
        updates.check(day * 2)
        val found = updates.available.value!!
        assertEquals("5.10", found.version)
        assertEquals(found, updates.banner.first())
        updates.dismiss(found)
        assertNull(updates.banner.first()); assertEquals(found, updates.available.value)
        answer = 200 to release("5.2"); updates.check(day * 3); assertNull(updates.available.value)
        answer = 200 to release("6.0", "https://outro.test/app.apk"); updates.check(day * 4); assertNull(updates.available.value)
        answer = 200 to release("6.0"); updates.check(day * 5); assertEquals("6.0", updates.banner.first()?.version)
        answer = 500 to ""; updates.check(day * 6); assertEquals("6.0", updates.available.value?.version)
    }

    @Test fun comparesVersionsByNumber() {
        assertTrue(UpdateRepository.isNewer("5.2.1", "5.2")); assertTrue(UpdateRepository.isNewer("5.10", "5.9"))
        listOf("5.2" to "5.2", "5.2.0" to "5.2", "4.9" to "5.2").forEach { (a, b) -> assertTrue("$a $b", !UpdateRepository.isNewer(a, b)) }
        assertEquals(AppUpdate("5.3", "https://github.com/jointutugil01-lgtm/Vascoapp/releases/download/v5.3/Colina_News_v5.3.apk"), UpdateRepository.parse(release("5.3")))
    }

    private fun cup(phase: String) = """{"atualizadoEm":"2099-01-01T08:00","jogos":[
        {"id":"ida","competicao":"Copa do Brasil","fase":"Oitavas, ida","data":"2099-05-12","hora":"20:00","adversario":"Bahia","vascoEmCasa":true,"golsVasco":2,"golsAdversario":1},
        {"id":"volta","competicao":"Copa do Brasil","fase":"Oitavas, volta","data":"2099-06-02","hora":"20:00","adversario":"Bahia","vascoEmCasa":false,"golsVasco":0,"golsAdversario":0}],
        "tabelas":[],"caminhos":[{"competicao":"Copa do Brasil","temporada":"2099","fases":[$phase]}],"escudos":{"Time Novo":"Página do Time"}}"""

    @Test fun knockoutPhaseFindsItsGames() {
        val file = GameFile.parse(cup("""{"nome":"Oitavas","jogos":["ida","volta"]},{"nome":"Quartas","datas":"22/08"}"""))
        val (round, next) = file.paths.single().phases
        assertEquals("Bahia", round.opponent)
        assertEquals(2 to 1, aggregate(round.matches))
        assertNull(next.opponent); assertNull(aggregate(next.matches)); assertNull(aggregate(round.matches.take(1)))
        assertEquals("Página do Time", file.crestPages["Time Novo"])
        assertTrue(runCatching { GameFile.parse(cup("""{"nome":"Oitavas","jogos":["nada"]}""")) }.isFailure)
        assertNotNull(GameFile.parse(java.io.File("../dados/jogos.json").readText()).paths.firstOrNull { it.competition == "Sul-Americana" })
    }

    @Test fun videoContinuesWhereItStopped() {
        VideoPositions.save("abc", 95); VideoPositions.save("abc", -1)
        assertEquals(95, VideoPositions["abc"])
        assertTrue(youTubePage("abc", "https://app", VideoPositions["abc"]).contains("&enablejsapi=1&start=95&"))
        VideoPositions.save("abc", 0)
        assertEquals(0, VideoPositions["abc"])
    }
}
