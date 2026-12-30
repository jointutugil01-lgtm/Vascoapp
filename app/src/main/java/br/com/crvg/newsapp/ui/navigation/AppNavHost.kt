package br.com.crvg.newsapp.ui.navigation

import android.net.Uri
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SportsSoccer
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.haze
import dev.chrisbanes.haze.hazeChild
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.*
import br.com.crvg.newsapp.ui.theme.ClubColorPalettes
import br.com.crvg.newsapp.ui.components.PhotoRequest
import br.com.crvg.newsapp.ui.components.PhotoViewer
import br.com.crvg.newsapp.ui.components.floatingBarBottomPadding
import br.com.crvg.newsapp.ui.screen.*
import br.com.crvg.newsapp.ui.theme.LocalClubPalette
import br.com.crvg.newsapp.ui.vm.MainUiState
import br.com.crvg.newsapp.ui.vm.MainViewModel
import kotlinx.coroutines.launch

private data class Tab(val label: String, val icon: ImageVector)
private val tabs = listOf(Tab("Notícias", Icons.Outlined.Newspaper), Tab("Jogos", Icons.Outlined.SportsSoccer), Tab("Ajustes", Icons.Outlined.Settings))

@Composable
private fun ClubBottomBar(selectedPage: Int, hazeState: HazeState, onNavigate: (Int) -> Unit) {
    val p = LocalClubPalette.current
    val shape = RoundedCornerShape(28.dp)
    Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(Modifier.fillMaxWidth().clip(shape).hazeChild(state = hazeState, style = HazeStyle(
            backgroundColor = p.surface, tints = listOf(HazeTint(p.glass)), blurRadius = 18.dp, noiseFactor = 0f
        )).border(1.dp, p.border, shape).padding(6.dp).widthIn(max = 720.dp).align(Alignment.Center), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            tabs.forEachIndexed { index, tab ->
                val selected = selectedPage == index
                Column(
                    Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).clip(RoundedCornerShape(22.dp))
                        .selectable(selected = selected, role = Role.Tab, onClick = { onNavigate(index) }).padding(vertical = 5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(tab.icon, contentDescription = tab.label, tint = if (selected) p.textPrimary else p.textSecondary, modifier = Modifier.size(23.dp))
                    Box(Modifier.size(4.dp).clip(CircleShape).background(if (selected) { if (p.isDark) ClubColorPalettes.ptbrRed else p.accent } else Color.Transparent))
                }
            }
        }
    }
}

@Composable
fun AppNavHost(viewModel: MainViewModel, state: MainUiState) {
    val nav = rememberNavController()
    val hazeState = remember { HazeState() }
    val entry by nav.currentBackStackEntryAsState()
    val reader = entry?.destination?.route == "reader/{id}"
    val pager = rememberPagerState(pageCount = { tabs.size })
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val bottomPadding = floatingBarBottomPadding()
    var photo by remember { mutableStateOf<PhotoRequest?>(null) }
    LaunchedEffect(state.message) { state.message?.let { snackbar.showSnackbar(it); viewModel.consumeMessage(it) } }
    Box(Modifier.fillMaxSize()) {
    Scaffold(contentWindowInsets = WindowInsets(0, 0, 0, 0), snackbarHost = {
        SnackbarHost(snackbar, Modifier.padding(bottom = if (reader) 0.dp else bottomPadding))
    }) { padding ->
        Box(Modifier.fillMaxSize().statusBarsPadding().padding(padding).consumeWindowInsets(padding)) {
            NavHost(navController = nav, startDestination = "tabs",
                modifier = Modifier.fillMaxSize().haze(state = hazeState).then(if (reader) Modifier.navigationBarsPadding() else Modifier)) {
                composable("tabs") {
                    HorizontalPager(state = pager, modifier = Modifier.fillMaxSize(), key = { page -> page },
                        beyondViewportPageCount = 1) { page ->
                        when (page) {
                            0 -> HomeScreen(state, viewModel, snackbar, onOpen = { id ->
                                if (br.com.crvg.newsapp.domain.util.ReaderRouteGuard.isValidArticleId(id)) viewModel.openArticle(id) {
                                    if (nav.currentDestination?.route == "tabs") nav.navigate("reader/" + Uri.encode(id)) { launchSingleTop = true }
                                }
                            }, onOpenGames = { scope.launch { pager.animateScrollToPage(1) } })
                            1 -> MatchesScreen(state)
                            2 -> SettingsScreen(state, viewModel, active = !reader && pager.currentPage == 2)
                            else -> Unit
                        }
                    }
                }
                composable(
                    "reader/{id}",
                    enterTransition = { fadeIn(tween(110)) },
                    exitTransition = { fadeOut(tween(90)) },
                    popEnterTransition = { fadeIn(tween(90)) },
                    popExitTransition = { fadeOut(tween(80)) }
                ) { backStack ->
                    val id = backStack.arguments?.getString("id").orEmpty()
                    ReaderScreen(id, viewModel, onOpenPhoto = { photo = it }, onBack = { if (!nav.popBackStack()) scope.launch { pager.scrollToPage(0) } })
                }
            }
            if (!reader) Box(Modifier.align(Alignment.BottomCenter)) {
                ClubBottomBar(pager.currentPage, hazeState) { page ->
                    scope.launch { pager.animateScrollToPage(page) }
                }
            }
        }
    }
    // Acima de tudo, para a foto ocupar também a área da barra de status.
    photo?.let { PhotoViewer(it) { photo = null } }
    }
}
