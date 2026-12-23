package br.com.crvg.newsapp.ui.navigation

import android.net.Uri

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SportsSoccer
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalContext
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.haze
import dev.chrisbanes.haze.hazeChild
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.compose.*
import br.com.crvg.newsapp.ui.components.SoundFeedback
import br.com.crvg.newsapp.ui.components.floatingBarBottomPadding
import br.com.crvg.newsapp.ui.screen.*
import br.com.crvg.newsapp.ui.theme.LocalClubPalette
import br.com.crvg.newsapp.ui.vm.MainUiState
import br.com.crvg.newsapp.ui.vm.MainViewModel
import kotlinx.coroutines.launch

private data class Tab(val label: String, val icon: ImageVector)
private val tabs = listOf(Tab("Notícias", Icons.Outlined.Newspaper), Tab("Jogos", Icons.Outlined.SportsSoccer), Tab("Ajustes", Icons.Outlined.Settings))

@Composable
private fun ClubBottomBar(selectedPage: Int, hazeState: HazeState, playSound: () -> Unit, onNavigate: (Int) -> Unit) {
    val p = LocalClubPalette.current
    val shape = RoundedCornerShape(28.dp)
    val haptic = LocalHapticFeedback.current
    Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(Modifier.fillMaxWidth().clip(shape).hazeChild(state = hazeState, style = HazeStyle(
            backgroundColor = p.surface, tints = listOf(HazeTint(p.glass)), blurRadius = 18.dp, noiseFactor = 0f
        )).border(1.dp, p.border, shape).padding(6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            tabs.forEachIndexed { index, tab ->
                val selected = selectedPage == index
                IconButton(onClick = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); playSound(); onNavigate(index) },
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(22.dp)).background(if (selected) p.accentSoft else p.glass.copy(alpha = 0f))) {
                    Icon(tab.icon, contentDescription = tab.label, tint = if (selected) p.accent else p.textSecondary, modifier = Modifier.size(24.dp))
                }
            }
        }
    }
}

@Composable
fun AppNavHost(viewModel: MainViewModel, state: MainUiState) {
    val context = LocalContext.current
    val soundFeedback = remember(context.applicationContext) { SoundFeedback(context.applicationContext) }
    DisposableEffect(soundFeedback) { onDispose { soundFeedback.close() } }
    val nav = rememberNavController()
    val hazeState = remember { HazeState() }
    val entry by nav.currentBackStackEntryAsState()
    val reader = entry?.destination?.route == "reader/{id}"
    val pager = rememberPagerState(pageCount = { tabs.size })
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val bottomPadding = floatingBarBottomPadding()
    LaunchedEffect(state.message) { state.message?.let { snackbar.showSnackbar(it); viewModel.consumeMessage(it) } }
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
                            0 -> HomeScreen(state, viewModel, snackbar, heroVisible = !reader && pager.currentPage == 0,
                                playClick = { soundFeedback.play(state.settings.subtleSoundsEnabled) }) { id ->
                                val article = state.articles.firstOrNull { it.id == id }
                                viewModel.openArticle(id) {
                                    soundFeedback.play(state.settings.subtleSoundsEnabled)
                                    nav.navigate("reader/" + Uri.encode(id)) { launchSingleTop = true }
                                }
                            }
                            1 -> MatchesScreen(state, playClick = { soundFeedback.play(state.settings.subtleSoundsEnabled) })
                            2 -> SettingsScreen(state, viewModel)
                            else -> Unit
                        }
                    }
                }
                composable("reader/{id}") { backStack ->
                    ReaderScreen(backStack.arguments?.getString("id").orEmpty(), viewModel, playClick = { soundFeedback.play(state.settings.subtleSoundsEnabled) }, onBack = { nav.popBackStack() })
                }
            }
            if (!reader) Box(Modifier.align(Alignment.BottomCenter)) {
                ClubBottomBar(pager.currentPage, hazeState, { soundFeedback.play(state.settings.subtleSoundsEnabled) }) { page ->
                    scope.launch { pager.animateScrollToPage(page) }
                }
            }
        }
    }
}
