package br.com.crvg.newsapp.ui.navigation

import android.net.Uri
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import br.com.crvg.newsapp.ui.screen.HomeScreen
import br.com.crvg.newsapp.ui.screen.MatchesScreen
import br.com.crvg.newsapp.ui.screen.ReaderScreen
import br.com.crvg.newsapp.ui.screen.SettingsSourcesScreen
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
fun AppNavHost(viewModel: MainViewModel, state: MainUiState) {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val palette = LocalClubPalette.current
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            viewModel.consumeMessage(it)
        }
    }
    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            if (route != "reader/{id}") {
                NavigationBar(containerColor = palette.surface) {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = route == tab.route,
                            onClick = {
                                nav.navigate(tab.route) {
                                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = palette.accent, selectedTextColor = palette.accent,
                                indicatorColor = palette.accent.copy(alpha = 0.14f),
                                unselectedIconColor = palette.textSecondary, unselectedTextColor = palette.textSecondary
                            ),
                            icon = { Icon(tab.icon, contentDescription = null) },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = "news",
            modifier = Modifier.padding(padding).consumeWindowInsets(padding)
        ) {
            composable("news") {
                HomeScreen(state, viewModel) { id ->
                    viewModel.openArticle(id) { nav.navigate("reader/" + Uri.encode(id)) { launchSingleTop = true } }
                }
            }
            composable("matches") { MatchesScreen(state, viewModel) }
            composable("settings") { SettingsSourcesScreen(state, viewModel) }
            composable("reader/{id}") { backStack ->
                val id = backStack.arguments?.getString("id").orEmpty()
                ReaderScreen(id, viewModel, onBack = { nav.popBackStack() })
            }
        }
    }
}
