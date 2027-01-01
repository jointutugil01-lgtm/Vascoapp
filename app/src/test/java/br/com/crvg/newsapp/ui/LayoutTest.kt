package br.com.crvg.newsapp.ui

import android.app.Application
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteractionCollection
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import br.com.crvg.newsapp.data.local.GameFile
import br.com.crvg.newsapp.data.local.StandingRow
import br.com.crvg.newsapp.domain.model.AppSettings
import br.com.crvg.newsapp.domain.model.NewsArticle
import br.com.crvg.newsapp.domain.model.NewsCategory
import br.com.crvg.newsapp.domain.model.ReliabilityBadge
import br.com.crvg.newsapp.domain.model.SourceTier
import br.com.crvg.newsapp.domain.model.SyncStatus
import br.com.crvg.newsapp.domain.model.ThemePreset
import br.com.crvg.newsapp.ui.components.FeedHeader
import br.com.crvg.newsapp.domain.util.TransferStory
import br.com.crvg.newsapp.domain.util.TransferTracker
import br.com.crvg.newsapp.ui.components.KnockoutPathView
import br.com.crvg.newsapp.ui.components.MatchCard
import br.com.crvg.newsapp.ui.components.MatchDayCard
import br.com.crvg.newsapp.ui.components.TransferStoryCard
import br.com.crvg.newsapp.ui.components.NewsCard
import br.com.crvg.newsapp.ui.components.SEE_LESS
import br.com.crvg.newsapp.ui.components.SEE_MORE
import br.com.crvg.newsapp.ui.components.StandingsTable
import br.com.crvg.newsapp.ui.navigation.ClubBottomBar
import br.com.crvg.newsapp.ui.theme.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Mede as telas em um celular estreito (360 dp): nada sobreposto e nenhum texto cortado. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = Application::class, qualifiers = "w360dp-h800dp-xhdpi")
class LayoutTest {
    @get:Rule val compose = createComposeRule()
    private val games = GameFile.parse(java.io.File("../dados/jogos.json").readText())

    private fun show(fontScale: Float = 1f, content: @Composable () -> Unit) = compose.setContent {
        CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
            AppTheme(ThemePreset.DARK_HOME) { content() }
        }
    }

    private fun SemanticsNodeInteractionCollection.assertNotCut() = fetchSemanticsNodes().also { assertTrue(it.isNotEmpty()) }.forEach { node ->
        val results = mutableListOf<TextLayoutResult>()
        compose.runOnUiThread { node.config[SemanticsActions.GetTextLayoutResult].action!!(results) }
        val text = results.single()
        assertFalse("Texto cortado: ${text.layoutInput.text} em ${text.size}", isCut(text))
    }

    /** hasVisualOverflow acusa textos inteiros neste ambiente; aqui vale o que foi de fato desenhado. */
    private fun isCut(text: TextLayoutResult): Boolean = text.multiParagraph.didExceedMaxLines ||
        (0 until text.lineCount).any { text.isLineEllipsized(it) || text.getLineRight(it) - text.getLineLeft(it) > text.size.width + 1f }

    @Test fun checkerDetectsCutText() {
        show { Column(Modifier.width(40.dp)) {
            Text("Portuguesa-RJ", Modifier.testTag("ellipsis"), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("Portuguesa-RJ", Modifier.testTag("clipped"), maxLines = 1, softWrap = false)
        } }
        listOf("ellipsis", "clipped").forEach { tag ->
            assertTrue(tag, runCatching { compose.onAllNodesWithTag(tag).assertNotCut() }.exceptionOrNull() is AssertionError)
        }
    }

    @Test fun matchCardKeepsDistanceBetweenCrestAndName() {
        val match = games.matches.first { it.opponent == "Portuguesa-RJ" }
        show { MatchCard(match, now = match.kickoffEpochMs - 86_400_000L * 3) }
        repeat(2) { i ->
            val crest = compose.onAllNodesWithTag("crest")[i].getUnclippedBoundsInRoot()
            val name = compose.onAllNodesWithTag("team-name")[i].getUnclippedBoundsInRoot()
            assertTrue("distância ${name.top - crest.bottom}", name.top - crest.bottom >= 7.9.dp)
        }
        compose.onAllNodesWithTag("team-name").assertNotCut()
    }

    private fun checkTable(rows: List<StandingRow>) {
        show { StandingsTable(rows) }
        rows.indices.forEach { i ->
            val crest = compose.onAllNodesWithTag("crest")[i].getUnclippedBoundsInRoot()
            val name = compose.onAllNodesWithTag("club-name")[i].getUnclippedBoundsInRoot()
            assertTrue("distância ${name.left - crest.right}", name.left - crest.right >= 11.9.dp)
            if (i > 0) assertTrue(crest.top - compose.onAllNodesWithTag("crest")[i - 1].getUnclippedBoundsInRoot().bottom >= 20.dp)
        }
        compose.onAllNodesWithTag("club-name").assertNotCut()
    }

    @Test fun tableHasRoomForNames() = checkTable(games.tables.first { it.competition == "Carioca" }.groups.first().rows)

    @Test fun matchWithoutTimeShowsTheWholeDateRange() {
        show { MatchCard(games.matches.first { it.dateLabel == "31/03–01/04" }, now = 0) }
        listOf("match-time", "match-day", "team-name").forEach { compose.onAllNodesWithTag(it).assertNotCut() }
        compose.onNodeWithText("sem horário").assertExists()
    }

    @Test fun headerShowsMatchWithoutTime() {
        show { FeedHeader(games.matches.first { it.dateLabel == "31/03–01/04" }, AppSettings(), false, 0) {} }
        listOf("app-name", "pill-date").forEach { compose.onAllNodesWithTag(it, useUnmergedTree = true).assertNotCut() }
    }

    private fun checkHeader(fontScale: Float) {
        val match = games.matches.first { it.id == "carioca-2027-r1" }
        val now = match.kickoffEpochMs - 86_400_000L * 14
        show(fontScale) { FeedHeader(match, AppSettings(lastSyncEpochMs = now - 59 * 60_000, lastSyncStatus = SyncStatus.PARTIAL), false, now) {} }
        listOf("app-name", "sync-text", "pill-date").forEach { compose.onAllNodesWithTag(it, useUnmergedTree = true).assertNotCut() }
    }

    @Test fun headerShowsWholeUpdateText() = checkHeader(1f)
    @Test fun headerSurvivesLargerSystemFont() = checkHeader(1.15f)
    @Test fun headerSurvivesLargestCommonFont() = checkHeader(1.3f)

    @Test fun matchCardSurvivesLargerFontAndLongPhase() {
        val match = games.matches.first { it.opponent == "Portuguesa-RJ" }.copy(competition = "Copa do Brasil • Quartas, Vasco 4 a 2 nos pênaltis")
        show(1.3f) { MatchCard(match, now = match.kickoffEpochMs - 86_400_000L * 3) }
        listOf("match-phase", "match-time", "match-day", "team-name").forEach { compose.onAllNodesWithTag(it).assertNotCut() }
    }

    @Test fun narrowTableShowsThatThereAreMoreColumns() {
        show { StandingsTable(games.tables.first().groups.first().rows) }
        compose.onNodeWithTag("more-columns", useUnmergedTree = true).assertExists()
    }

    @Test fun storyFromANotificationArrivesOpen() {
        var expandedCalls = 0
        show { NewsCard(article(), false, false, { expandedCalls++ }, {}, {}, {}, {}, startExpanded = true) }
        compose.onNodeWithText("Ler em Gazeta Esportiva").assertExists()
        assertEquals(1, expandedCalls)
    }

    private fun article(video: Boolean = false) = NewsArticle(id = "1", title = "Vasco encaminha contratação", normalizedTitle = "", summary = "Resumo curto.",
        fullContent = "Texto completo da matéria, bem maior que o resumo.", url = if (video) "https://www.youtube.com/watch?v=abcdefghijk" else "https://site.test/1",
        normalizedUrl = "", sourceId = "gazeta-vasco", sourceName = "Gazeta Esportiva", sourceTier = SourceTier.TIER_2, category = NewsCategory.PROFISSIONAL,
        reliability = ReliabilityBadge.NEUTRO, clickbaitScore = 0, publishedAt = 1_800_000_000_000L, fetchedAt = 0, isVideo = video)

    @Test fun readMoreOpensTheStoryInTheFeed() {
        var expandedCalls = 0
        show { NewsCard(article(), false, false, { expandedCalls++ }, {}, {}, {}, {}) }
        compose.onNodeWithText("Ler em Gazeta Esportiva").assertDoesNotExist()
        compose.onNodeWithText("Resumo curto… $SEE_MORE", substring = true).performClick()
        compose.onNodeWithText("Texto completo da matéria, bem maior que o resumo.", substring = true).assertExists()
        compose.onNodeWithText("Ler em Gazeta Esportiva").assertExists()
        compose.onNodeWithText(SEE_LESS, substring = true).performClick()
        compose.onNodeWithText("Resumo curto… $SEE_MORE", substring = true).assertExists()
        assertEquals(1, expandedCalls)
    }

    @Test fun seeMoreStaysInsideTheThirdLine() {
        show { NewsCard(article().copy(summary = "O Vasco acertou os detalhes da negociação e aguarda os exames médicos. ".repeat(8)), false, false, {}, {}, {}, {}, {}) }
        val results = mutableListOf<TextLayoutResult>()
        val node = compose.onNodeWithTag("post-text", useUnmergedTree = true).fetchSemanticsNode()
        compose.runOnUiThread { node.config[SemanticsActions.GetTextLayoutResult].action!!(results) }
        assertEquals(3, results.single().lineCount)
        assertTrue(results.single().layoutInput.text.text.endsWith("… $SEE_MORE"))
    }

    @Test fun shortVideoTextHasNoSeeMore() {
        show { NewsCard(article(video = true), false, false, {}, {}, {}, {}, {}) }
        compose.onNodeWithText(SEE_MORE, substring = true).assertDoesNotExist()
    }

    @Test fun videoPlaysInsteadOfLeavingTheApp() {
        var played = 0
        show { NewsCard(article(video = true), false, false, {}, { played++ }, {}, {}, {}) }
        compose.onNodeWithContentDescription("Abrir vídeo").performClick()
        assertEquals(1, played)
    }

    @Test fun videoAreaGivesThePageItsRealSize() {
        lateinit var root: android.view.View
        show { root = androidx.compose.ui.platform.LocalView.current.rootView
            br.com.crvg.newsapp.ui.components.YouTubePlayer("abcdefghijk", Modifier.width(320.dp).height(180.dp)) }
        compose.waitForIdle()
        fun find(view: android.view.View): android.webkit.WebView? = view as? android.webkit.WebView
            ?: (view as? android.view.ViewGroup)?.let { group -> (0 until group.childCount).firstNotNullOfOrNull { find(group.getChildAt(it)) } }
        val web = find(root)!!
        assertEquals(android.view.ViewGroup.LayoutParams.MATCH_PARENT, web.layoutParams.height)
        assertTrue(org.robolectric.Shadows.shadowOf(web).lastLoadDataWithBaseURL.data.contains("embed/abcdefghijk"))
    }

    private fun checkMatchDay(match: br.com.crvg.newsapp.domain.model.MatchEvent, title: String, fontScale: Float) {
        show(fontScale) { MatchDayCard(match, match.kickoffEpochMs - 3 * 3_600_000, {}) }
        compose.onNodeWithText(title, useUnmergedTree = true).assertExists()
        compose.onNodeWithText("em 3 h", useUnmergedTree = true).assertExists()
        listOf("day-title", "day-status", "day-time", "day-team").forEach { compose.onAllNodesWithTag(it, useUnmergedTree = true).assertNotCut() }
    }
    @Test fun matchDayFitsWithLargeFont() = checkMatchDay(games.matches.first { it.opponent == "Portuguesa-RJ" }.copy(dateLabel = null), "HOJE TEM VASCO", 1.3f)
    @Test fun derbyDayFitsWithLargeFont() = checkMatchDay(games.matches.first { it.opponent == "Portuguesa-RJ" }.copy(opponent = "Fluminense", dateLabel = null), "DIA DE CLÁSSICO", 1.3f)

    @Test fun timelineOpensTheStoryOfEachStep() {
        var opened = ""
        val first = article().copy(id = "a", title = "Vasco faz proposta por Hinestroza"); val second = article().copy(id = "b", title = "Vasco assina com Hinestroza")
        show { TransferStoryCard(listOf(TransferStory("Hinestroza", listOf(TransferStory.Step(TransferTracker.Stage.PROPOSTA, first),
            TransferStory.Step(TransferTracker.Stage.FECHADO, second)), 2)), { opened = it.id }) }
        compose.onNodeWithText("A negociação por Hinestroza").assertExists()
        compose.onNodeWithText("Vasco faz proposta por Hinestroza").performClick()
        assertEquals("a", opened)
    }

    @Test fun victoryPostFitsWithLargeFont() {
        val match = games.matches.first { it.opponent == "Portuguesa-RJ" }.copy(dateLabel = null, isHome = true, scoreSummary = "Vasco 4 × 0 Portuguesa-RJ")
        show(1.3f) { br.com.crvg.newsapp.ui.components.VictoryPost(match, {}) }
        compose.onNodeWithText("Goleada do Gigante! Vasco 4 a 0").assertExists()
        listOf("victory-score", "victory-team").forEach { compose.onAllNodesWithTag(it, useUnmergedTree = true).assertNotCut() }
    }

    @Test fun knockoutPathShowsEveryPhase() {
        val path = games.paths.first { it.competition == "Copa do Brasil" }
        show { KnockoutPathView(path) }
        path.phases.forEach { compose.onNodeWithText(it.name).assertExists() }
        compose.onAllNodesWithTag("phase-name").assertNotCut()
    }

    @Test fun bottomBarShowsLabels() {
        show { ClubBottomBar(0) {} }
        listOf("Notícias", "Buscar", "Jogos", "Ajustes").forEach { compose.onNodeWithText(it).assertExists() }
    }
}
