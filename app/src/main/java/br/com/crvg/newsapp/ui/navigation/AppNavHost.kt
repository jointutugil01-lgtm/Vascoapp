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
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.compose.*
import br.com.crvg.newsapp.ui.components.floatingBarBottomPadding
import br.com.crvg.newsapp.ui.screen.*
import br.com.crvg.newsapp.ui.theme.LocalClubPalette
import br.com.crvg.newsapp.ui.vm.MainUiState
import br.com.crvg.newsapp.ui.vm.MainViewModel
import kotlinx.coroutines.launch

private data class Tab(val label: String, val icon: ImageVector)
private val tabs = listOf(
    Tab("Notícias", Icons.Default.List),
    Tab("Jogos", Icons.Default.DateRange),
    Tab("Ajustes", Icons.Default.Settings)
)

@Composable
private fun ClubBottomBar(selectedPage: Int, onNavigate: (Int) -> Unit) {
    val p = LocalClubPalette.current
    val shape = RoundedCornerShape(28.dp)
    Box(Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars)
        .padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(Modifier.fillMaxWidth().clip(shape).background(p.glass).border(1.dp, p.border, shape)
            .padding(6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            tabs.forEachIndexed { index, tab ->
                val selected = selectedPage == index
                Column(Modifier.weight(1f).clip(RoundedCornerShape(22.dp))
                    .background(if (selected) p.accentSoft else p.glass.copy(alpha = 0f))
                    .clickable { onNavigate(index) }.padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Icon(tab.icon, contentDescription = null, tint = if (selected) p.accent else p.textSecondary,
                        modifier = Modifier.size(22.dp))
                    Text(tab.label, color = if (selected) p.accent else p.textSecondary,
                        fontSize = 11.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
fun AppNavHost(viewModel: MainViewModel, state: MainUiState) {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val reader = entry?.destination?.route == "reader/{id}"
    val pager = rememberPagerState(pageCount = { tabs.size })
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val bottomPadding = floatingBarBottomPadding()
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            viewModel.consumeMessage(it)
        }
    }
    Scaffold(contentWindowInsets = WindowInsets.statusBars, snackbarHost = {
        SnackbarHost(snackbar, Modifier.padding(bottom = if (reader) 0.dp else bottomPadding))
    }) { padding ->
        Box(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
            NavHost(navController = nav, startDestination = "tabs",
                modifier = Modifier.fillMaxSize().then(if (reader) Modifier.navigationBarsPadding() else Modifier)) {
                composable("tabs") {
                    HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
                        when (page) {
                            0 -> HomeScreen(state, viewModel, snackbar) { id ->
                                viewModel.openArticle(id) { nav.navigate("reader/" + Uri.encode(id)) { launchSingleTop = true } }
                            }
                            1 -> MatchesScreen(state)
                            2 -> SettingsSourcesScreen(state, viewModel)
                            else -> Unit
                        }
                    }
                }
                composable("reader/{id}") { backStack ->
                    ReaderScreen(backStack.arguments?.getString("id").orEmpty(), viewModel, onBack = { nav.popBackStack() })
                }
            }
            if (!reader) Box(Modifier.align(Alignment.BottomCenter)) {
                ClubBottomBar(pager.currentPage) { page ->
                    scope.launch { pager.animateScrollToPage(page) }
                }
            }
        }
    }
}
