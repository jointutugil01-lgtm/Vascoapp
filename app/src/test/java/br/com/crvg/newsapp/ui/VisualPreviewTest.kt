package br.com.crvg.newsapp.ui

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.unit.dp
import br.com.crvg.newsapp.domain.model.*
import br.com.crvg.newsapp.ui.components.*
import br.com.crvg.newsapp.ui.navigation.ClubBottomBar
import br.com.crvg.newsapp.ui.theme.AppTheme
import br.com.crvg.newsapp.ui.theme.LocalClubPalette
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w392dp-h805dp-mdpi", application = Application::class)
class VisualPreviewTest {
    @get:Rule val compose = createComposeRule()

    private val match = MatchEvent(
        id = "preview", opponent = "Atlético-MG", competition = "Brasileirão",
        kickoffEpochMs = 1765137600000L, broadcastChannel = "Premiere",
        venue = "Arena MRV", updatedAt = 1765000000000L, isHome = false
    )
    private val article = NewsArticle(
        id = "preview", title = "Vasco prepara equipe para o próximo jogo",
        normalizedTitle = "vasco prepara equipe para o proximo jogo", summary = "",
        url = "https://example.org/noticia", normalizedUrl = "https://example.org/noticia",
        sourceId = null, sourceName = "Colina", sourceTier = SourceTier.TIER_2,
        category = NewsCategory.PROFISSIONAL, reliability = ReliabilityBadge.SETORISTA,
        clickbaitScore = 0, publishedAt = 1765000000000L, fetchedAt = 1765000000000L
    )

    @Composable
    private fun Preview(preset: ThemePreset, event: MatchEvent) {
        AppTheme(preset) {
            val p = LocalClubPalette.current
            Column(Modifier.fillMaxSize().background(p.bg)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Colina News", style = MaterialTheme.typography.headlineSmall, color = p.textPrimary)
                    PortugalBrazilDivider()
                    NextMatchHero(event)
                    SwipeToDismissBox(onDismiss = {}) { NewsCard(article, 1765003600000L, {}, {}) }
                    MatchCard(event)
                }
                Spacer(Modifier.weight(1f))
                ClubBottomBar("news") {}
            }
        }
    }

    @Test fun darkAwayMatch() {
        compose.setContent { Preview(ThemePreset.DARK_HOME, match) }
        compose.onAllNodesWithText("ATLÉTICO-MG")[0].assertExists()
        compose.onAllNodesWithText("VASCO")[0].assertExists()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/dark-away.png")
    }

    @Test fun lightHomeMatch() {
        compose.setContent { Preview(ThemePreset.LIGHT_AWAY, match.copy(isHome = true, venue = "São Januário")) }
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/light-home.png")
    }

    @Test fun thirdKit() {
        compose.setContent { Preview(ThemePreset.THIRD_KIT, match.copy(isHome = true, venue = "São Januário")) }
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/third-home.png")
    }
}
