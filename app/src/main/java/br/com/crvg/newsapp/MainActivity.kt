package br.com.crvg.newsapp

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.crvg.newsapp.di.ClubNewsApplication
import br.com.crvg.newsapp.domain.model.OpenRequest
import br.com.crvg.newsapp.ui.components.LocalRemoteImages
import br.com.crvg.newsapp.ui.navigation.AppNavHost
import br.com.crvg.newsapp.ui.screen.WelcomeScreen
import br.com.crvg.newsapp.ui.theme.AppTheme
import br.com.crvg.newsapp.ui.theme.ClubColorPalettes
import br.com.crvg.newsapp.ui.vm.MainViewModel

class MainActivity : ComponentActivity() {
    private val notificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    private lateinit var viewModel: MainViewModel
    private var welcome by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // A barra do app já pinta essa faixa; sem o véu cinza do sistema por cima.
        if (Build.VERSION.SDK_INT >= 29) window.isNavigationBarContrastEnforced = false
        val container = (application as ClubNewsApplication).container
        viewModel = ViewModelProvider(this, MainViewModel.Factory(container))[MainViewModel::class.java]
        // Só um toque novo conta: recriar a tela ou voltar pelos recentes não reabre a notícia do aviso.
        if (savedInstanceState == null && intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY == 0) {
            OpenRequest.of(intent.data)?.let(viewModel::open)
        }
        // Uma vez para todos, inclusive quem atualizou por cima.
        welcome = !getSharedPreferences(WELCOME, MODE_PRIVATE).getBoolean(INTRO, false)
        if (!welcome) requestNotificationsIfNeeded()
        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val palette = ClubColorPalettes.forPreset(state.settings.themePreset)
            SideEffect {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.isAppearanceLightStatusBars = !palette.isDark
                controller.isAppearanceLightNavigationBars = !palette.isDark
            }
            AppTheme(state.settings.themePreset) {
                CompositionLocalProvider(LocalRemoteImages provides container.remoteImages) {
                    val replay by viewModel.introRequested.collectAsStateWithLifecycle()
                    if (welcome || replay) WelcomeScreen(state.settings, !canNotify(), viewModel::setTheme, viewModel::setNotification, ::finishWelcome)
                    else AppNavHost(viewModel, state)
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        viewModel.refreshIfStale()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        OpenRequest.of(intent.data)?.let(viewModel::open)
    }

    private fun finishWelcome(wantsAlerts: Boolean) {
        getSharedPreferences(WELCOME, MODE_PRIVATE).edit().putBoolean(INTRO, true).apply()
        welcome = false
        viewModel.replayIntro(false)
        if (wantsAlerts) requestNotificationsIfNeeded()
        else getSharedPreferences("permission_requests", MODE_PRIVATE).edit().putBoolean("notifications_requested", true).apply()
    }

    private fun canNotify(): Boolean = Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun requestNotificationsIfNeeded() {
        if (canNotify()) return
        val preferences = getSharedPreferences("permission_requests", MODE_PRIVATE)
        if (preferences.getBoolean("notifications_requested", false)) return
        preferences.edit().putBoolean("notifications_requested", true).apply()
        notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    private companion object {
        const val WELCOME = "welcome"
        const val INTRO = "intro_5_3"
    }
}
