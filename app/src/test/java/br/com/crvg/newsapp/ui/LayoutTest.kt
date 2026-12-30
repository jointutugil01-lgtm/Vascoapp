package br.com.crvg.newsapp.ui

import android.app.Application
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteractionCollection
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import br.com.crvg.newsapp.data.local.DefaultMatches
import br.com.crvg.newsapp.data.local.DefaultStandings
import br.com.crvg.newsapp.data.local.StandingRow
import br.com.crvg.newsapp.domain.model.AppSettings
import br.com.crvg.newsapp.domain.model.SyncStatus
import br.com.crvg.newsapp.domain.model.ThemePreset
import br.com.crvg.newsapp.ui.components.FeedHeader
import br.com.crvg.newsapp.ui.components.MatchCard
import br.com.crvg.newsapp.ui.components.StandingsTable
import br.com.crvg.newsapp.ui.theme.AppTheme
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

    private fun show(fontScale: Float = 1f, content: @Composable () -> Unit) = compose.setContent {
        CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
            AppTheme(ThemePreset.DARK_HOME) { content() }
        }
    }

    private fun SemanticsNodeInteractionCollection.assertNotCut() = fetchSemanticsNodes().also { assertTrue(it.isNotEmpty()) }.forEach { node ->
        val results = mutableListOf<TextLayoutResult>()
        compose.runOnUiThread { node.config[SemanticsActions.GetTextLayoutResult].action!!(results) }
        val text = results.single()
        val cut = text.hasVisualOverflow || (0 until text.lineCount).any(text::isLineEllipsized)
        assertFalse("Texto cortado: ${text.layoutInput.text}", cut)
    }

    @Test fun matchCardKeepsDistanceBetweenCrestAndName() {
        val match = DefaultMatches.all.first { it.opponent == "Portuguesa-RJ" }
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

    @Test fun tableHasRoomForNames() = checkTable(DefaultStandings.tables.getValue("Carioca").rows)

    @Test fun tableWithGoalsStillShowsFullNames() =
        checkTable(DefaultStandings.tables.getValue("Carioca").rows.map { it.copy(goalsFor = 20, goalsAgainst = 8) })

    private fun checkHeader(fontScale: Float) {
        val match = DefaultMatches.all.first()
        val now = match.kickoffEpochMs - 86_400_000L * 14
        show(fontScale) { FeedHeader(match, AppSettings(lastSyncEpochMs = now - 59 * 60_000, lastSyncStatus = SyncStatus.PARTIAL), false, now) {} }
        listOf("app-name", "sync-text", "pill-date").forEach { compose.onAllNodesWithTag(it).assertNotCut() }
    }

    @Test fun headerShowsWholeUpdateText() = checkHeader(1f)
    @Test fun headerSurvivesLargerSystemFont() = checkHeader(1.15f)
}
