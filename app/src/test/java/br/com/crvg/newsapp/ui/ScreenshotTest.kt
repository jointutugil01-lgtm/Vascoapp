package br.com.crvg.newsapp.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.WorkManager
import br.com.crvg.newsapp.data.local.GameFile
import br.com.crvg.newsapp.di.AppContainer
import br.com.crvg.newsapp.domain.model.AppSettings
import br.com.crvg.newsapp.domain.model.NewsArticle
import br.com.crvg.newsapp.domain.model.NewsCategory
import br.com.crvg.newsapp.domain.model.ReliabilityBadge
import br.com.crvg.newsapp.domain.model.SourceTier
import br.com.crvg.newsapp.domain.model.SyncStatus
import br.com.crvg.newsapp.domain.model.ThemePreset
import br.com.crvg.newsapp.data.local.DefaultSources
import br.com.crvg.newsapp.ui.components.SEE_MORE
import br.com.crvg.newsapp.ui.navigation.ClubBottomBar
import br.com.crvg.newsapp.ui.screen.HomeScreen
import br.com.crvg.newsapp.ui.screen.MatchesScreen
import br.com.crvg.newsapp.ui.screen.SettingsScreen
import br.com.crvg.newsapp.ui.theme.AppTheme
import br.com.crvg.newsapp.ui.theme.LocalClubPalette
import br.com.crvg.newsapp.ui.vm.MainUiState
import br.com.crvg.newsapp.ui.vm.MainViewModel
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Fotografa as telas em app/build/telas, para conferir o visual sem um aparelho. O GitHub guarda as imagens. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = Application::class, qualifiers = "w360dp-h780dp-xhdpi")
class ScreenshotTest {
    @get:Rule val compose = createComposeRule()

    @Before fun startWorkManager() {
        // Dentro da mesma execução, só o primeiro teste precisa iniciar.
        runCatching { WorkManager.initialize(ApplicationProvider.getApplicationContext(), Configuration.Builder().build()) }
    }

    private lateinit var root: View

    private val games = GameFile.parse(File("../dados/jogos.json").readText())
    private val now = games.matches.first { it.id == "carioca-2027-r1" }.kickoffEpochMs - 13L * 86_400_000
    private val viewModel by lazy { MainViewModel(AppContainer(ApplicationProvider.getApplicationContext())) }

    private fun article(id: Int, title: String, summary: String, source: String, hoursAgo: Int, video: Boolean = false,
        badge: ReliabilityBadge = ReliabilityBadge.NEUTRO, sources: Int = 1, category: NewsCategory = NewsCategory.PROFISSIONAL) =
        DefaultSources.all.first { it.id == source }.let { from ->
            NewsArticle(id = "$id", title = title, normalizedTitle = "", summary = summary,
                fullContent = if (video) null else "$summary\n\nO clube não comentou o assunto oficialmente. A expectativa é de definição nos próximos dias, antes da estreia no Campeonato Carioca.\n\nO elenco se reapresentou no CT Moacyr Barbosa e segue a preparação para a temporada.",
                url = if (video) "https://www.youtube.com/watch?v=abcdefghij$id" else "https://site.test/$id", normalizedUrl = "", sourceId = from.id,
                sourceName = from.name, sourceTier = from.tier, category = category, reliability = badge, clickbaitScore = 0,
                publishedAt = now - hoursAgo * 3_600_000L, fetchedAt = now, isVideo = video, sourceCount = sources)
        }

    private val state = MainUiState(
        articles = listOf(
            article(1, "Vasco encaminha contratação de atacante e aguarda exames médicos para anunciar o reforço",
                "O Vasco acertou os detalhes da negociação e aguarda os exames médicos do jogador, que deve assinar contrato por três temporadas com o clube carioca.", "ge-vasco", 1, sources = 3),
            article(2, "Bastidores da reapresentação do elenco", "", "youtube-vascotv", 2, video = true, badge = ReliabilityBadge.OFICIAL),
            article(3, "Meia do futebol sul-americano entra no radar do Vasco", "Diretoria avalia o nome do jogador para a sequência da temporada.", "jogada10-vasco", 4, badge = ReliabilityBadge.RUMOR),
            article(4, "Sub-20 vence na estreia da Copinha", "Meninos da Colina começam bem a competição.", "netvasco", 5, category = NewsCategory.BASE)
        ),
        upcoming = games.matches.filter { it.kickoffEpochMs >= now }.sortedBy { it.kickoffEpochMs },
        heroMatch = games.matches.first { it.id == "carioca-2027-r1" },
        results = games.matches.filter { it.kickoffEpochMs < now },
        sources = DefaultSources.all.mapIndexed { i, s -> s.copy(lastFetchEpochMs = now - 600_000, lastFetchOk = i != 4, lastError = if (i == 4) "HTTP 403" else null) },
        settings = AppSettings(lastSyncEpochMs = now - 600_000, lastSyncStatus = SyncStatus.SUCCESS), now = now
    )

    private fun show(preset: ThemePreset = ThemePreset.DARK_HOME, fontScale: Float = 1f, page: Int, content: @Composable () -> Unit) = compose.setContent {
        root = LocalView.current.rootView
        CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
            AppTheme(preset) {
                Box(Modifier.fillMaxSize().background(LocalClubPalette.current.bg)) {
                    content()
                    Box(Modifier.align(Alignment.BottomCenter)) { ClubBottomBar(page) {} }
                }
            }
        }
    }

    private fun save(name: String) {
        compose.waitForIdle()
        val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { root.draw(Canvas(bitmap)) }
        val file = File("build/telas/$name.png").apply { parentFile!!.mkdirs() }
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        assertTrue(file.length() > 5_000)
    }

    @Composable private fun Home(state: MainUiState = this.state) = HomeScreen(state, viewModel, SnackbarHostState(), true, {}, {})

    @Test fun homeDark() { show(page = 0) { Home() }; save("noticias-negras") }
    @Test fun homeLight() { show(ThemePreset.LIGHT_AWAY, page = 0) { Home() }; save("noticias-brancas") }
    @Test fun homeYellow() { show(ThemePreset.THIRD_KIT, page = 0) { Home() }; save("noticias-amarelas") }
    @Test fun homeLargeFont() { show(fontScale = 1.3f, page = 0) { Home() }; save("noticias-letra-grande") }
    @Test fun homeOpenStory() {
        show(page = 0) { Home() }
        compose.onAllNodesWithText(SEE_MORE, substring = true).onFirst().performClick()
        save("noticias-aberta")
    }
    @Test fun homeEmpty() {
        show(page = 0) { Home(state.copy(articles = emptyList(), settings = AppSettings(lastSyncEpochMs = now, lastSyncStatus = SyncStatus.FAILED))) }
        save("noticias-vazia")
    }

    @Test fun matches() { show(page = 1) { MatchesScreen(state, games.tables) }; save("jogos-proximos") }
    @Test fun matchesLargeFont() { show(fontScale = 1.3f, page = 1) { MatchesScreen(state, games.tables) }; save("jogos-letra-grande") }
    @Test fun matchesWithoutTime() {
        show(ThemePreset.LIGHT_AWAY, page = 1) { MatchesScreen(state.copy(upcoming = state.upcoming.filter { !it.hasTime }), games.tables) }; save("jogos-sem-horario")
    }
    @Test fun results() { show(page = 1) { MatchesScreen(state, games.tables) }; compose.onNodeWithText("Resultados").performClick(); save("jogos-resultados") }
    @Test fun table() { show(page = 1) { MatchesScreen(state, games.tables) }; compose.onNodeWithText("Tabela").performClick(); save("tabela-carioca") }
    @Test fun tableYellowLargeFont() {
        show(ThemePreset.THIRD_KIT, 1.3f, 1) { MatchesScreen(state, games.tables) }
        compose.onNodeWithText("Tabela").performClick(); compose.onNodeWithText("Brasileirão").performClick(); save("tabela-brasileirao-letra-grande")
    }
    @Test fun settings() { show(page = 2) { SettingsScreen(state, viewModel, true) }; save("ajustes") }
    @Test fun settingsSources() {
        show(ThemePreset.LIGHT_AWAY, page = 2) { SettingsScreen(state, viewModel, true) }
        compose.onNodeWithText("Fontes de notícias").performClick(); save("ajustes-fontes")
    }
}
