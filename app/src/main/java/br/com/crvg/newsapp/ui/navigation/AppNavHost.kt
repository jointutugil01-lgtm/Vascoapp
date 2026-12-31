package br.com.crvg.newsapp.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SportsSoccer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.crvg.newsapp.domain.model.OpenRequest
import br.com.crvg.newsapp.ui.components.BottomBarHeight
import br.com.crvg.newsapp.ui.components.PhotoRequest
import br.com.crvg.newsapp.ui.components.PhotoViewer
import br.com.crvg.newsapp.ui.components.floatingBarBottomPadding
import br.com.crvg.newsapp.ui.screen.*
import br.com.crvg.newsapp.ui.theme.LocalClubPalette
import br.com.crvg.newsapp.ui.vm.MainUiState
import br.com.crvg.newsapp.ui.vm.MainViewModel
import kotlinx.coroutines.launch

private data class Tab(val label: String, val icon: ImageVector, val selectedIcon: ImageVector)
private val tabs = listOf(
    Tab("Notícias", Icons.Outlined.Newspaper, Icons.Filled.Newspaper),
    Tab("Jogos", Icons.Outlined.SportsSoccer, Icons.Filled.SportsSoccer),
    Tab("Ajustes", Icons.Outlined.Settings, Icons.Filled.Settings)
)

/** Presa à borda e acima dos botões do aparelho, que ficam numa faixa só deles. */
@Composable
internal fun ClubBottomBar(selectedPage: Int, onNavigate: (Int) -> Unit) {
    val p = LocalClubPalette.current
    Column(Modifier.fillMaxWidth().background(p.bg).navigationBarsPadding()) {
        HorizontalDivider(color = p.border, thickness = 0.5.dp)
        Row(Modifier.fillMaxWidth().height(BottomBarHeight)) {
            tabs.forEachIndexed { index, tab ->
                val selected = selectedPage == index
                val color = if (selected) p.textPrimary else p.textSecondary
                Column(
                    Modifier.weight(1f).fillMaxHeight().selectable(selected = selected, role = Role.Tab, onClick = { onNavigate(index) }),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
                ) {
                    Icon(if (selected) tab.selectedIcon else tab.icon, contentDescription = null, tint = color, modifier = Modifier.size(24.dp))
                    Text(tab.label, color = color, style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, maxLines = 1)
                }
            }
        }
    }
}

@Composable
fun AppNavHost(viewModel: MainViewModel, state: MainUiState) {
    val pager = rememberPagerState(pageCount = { tabs.size })
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var photo by remember { mutableStateOf<PhotoRequest?>(null) }
    LaunchedEffect(state.message) { state.message?.let { snackbar.showSnackbar(it); viewModel.consumeMessage(it) } }
    // Toque em um aviso: os de jogo param aqui; os de notícia seguem para a tela de notícias, que rola até ela.
    val request by viewModel.openRequest.collectAsStateWithLifecycle()
    LaunchedEffect(request) {
        when (val target = request) {
            is OpenRequest.Article -> { photo = null; pager.scrollToPage(0) }
            OpenRequest.Games -> { photo = null; pager.scrollToPage(1); viewModel.openRequestDone(target!!) }
            null -> Unit
        }
    }
    BackHandler(enabled = pager.currentPage != 0) { scope.launch { pager.animateScrollToPage(0) } }
    Box(Modifier.fillMaxSize()) {
        Scaffold(contentWindowInsets = WindowInsets(0, 0, 0, 0), snackbarHost = {
            SnackbarHost(snackbar, Modifier.padding(bottom = floatingBarBottomPadding()))
        }) { padding ->
            Box(Modifier.fillMaxSize().statusBarsPadding().padding(padding).consumeWindowInsets(padding)) {
                HorizontalPager(state = pager, modifier = Modifier.fillMaxSize(), key = { page -> page }, beyondViewportPageCount = 1) { page ->
                    when (page) {
                        0 -> HomeScreen(state, viewModel, snackbar, active = pager.currentPage == 0, onOpenPhoto = { photo = it },
                            onOpenGames = { scope.launch { pager.animateScrollToPage(1) } })
                        1 -> MatchesScreen(state, viewModel.tables.collectAsStateWithLifecycle().value)
                        2 -> SettingsScreen(state, viewModel, active = pager.currentPage == 2)
                        else -> Unit
                    }
                }
                Box(Modifier.align(Alignment.BottomCenter)) {
                    ClubBottomBar(pager.currentPage) { page -> scope.launch { pager.animateScrollToPage(page) } }
                }
            }
        }
        // Acima de tudo, para a foto ocupar também a área da barra de status.
        photo?.let { PhotoViewer(it) { photo = null } }
    }
}
