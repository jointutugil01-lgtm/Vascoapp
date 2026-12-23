package br.com.crvg.newsapp.ui.navigation

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.*
import br.com.crvg.newsapp.ui.screen.*
import br.com.crvg.newsapp.ui.theme.LocalClubPalette
import br.com.crvg.newsapp.ui.vm.MainUiState
import br.com.crvg.newsapp.ui.vm.MainViewModel

private data class Tab(val route: String, val label: String, val icon: ImageVector)
private val tabs = listOf(
    Tab("news", "Notícias", Icons.Default.List),
    Tab("matches", "Jogos", Icons.Default.DateRange),
    Tab("settings", "Ajustes", Icons.Default.Settings)
)

@Composable
fun ClubBottomBar(route: String?, onNavigate: (String) -> Unit) {
    val p = LocalClubPalette.current
    val shape = RoundedCornerShape(28.dp)
    Box(Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars)
        .padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(Modifier.fillMaxWidth().clip(shape).background(p.glass).border(1.dp, p.border, shape)
            .padding(6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            tabs.forEach { tab ->
                val selected = route == tab.route
                Column(Modifier.weight(1f).clip(RoundedCornerShape(22.dp))
                    .background(if (selected) p.accentSoft else p.glass.copy(alpha = 0f))
                    .clickable { onNavigate(tab.route) }.padding(vertical = 8.dp),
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
    val route = entry?.destination?.route
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            viewModel.consumeMessage(it)
        }
    }
    Scaffold(snackbarHost = { SnackbarHost(snackbar) }, bottomBar = {
        if (route != "reader/{id}") ClubBottomBar(route ?: "news") { destination ->
            nav.navigate(destination) {
                popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }) { padding ->
        NavHost(navController = nav, startDestination = "news",
            modifier = Modifier.padding(padding).consumeWindowInsets(padding)) {
            composable("news") {
                HomeScreen(state, viewModel) { id ->
                    viewModel.openArticle(id) { nav.navigate("reader/" + Uri.encode(id)) { launchSingleTop = true } }
                }
            }
            composable("matches") { MatchesScreen(state, viewModel) }
            composable("settings") { SettingsSourcesScreen(state, viewModel) }
            composable("reader/{id}") { backStack ->
                ReaderScreen(backStack.arguments?.getString("id").orEmpty(), viewModel, onBack = { nav.popBackStack() })
            }
        }
    }
}
