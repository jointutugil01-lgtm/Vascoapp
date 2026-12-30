package br.com.crvg.newsapp

import android.Manifest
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
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.crvg.newsapp.di.ClubNewsApplication
import br.com.crvg.newsapp.ui.components.LocalRemoteImages
import br.com.crvg.newsapp.ui.navigation.AppNavHost
import br.com.crvg.newsapp.ui.theme.AppTheme
import br.com.crvg.newsapp.ui.theme.ClubColorPalettes
import br.com.crvg.newsapp.ui.vm.MainViewModel

class MainActivity : ComponentActivity() {
    private val notificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as ClubNewsApplication).container
        val viewModel = ViewModelProvider(this, MainViewModel.Factory(container))[MainViewModel::class.java]
        container.scheduler.ensureScheduled()
        container.scheduler.scheduleDailyCleanup()
        requestNotificationsIfNeeded()
        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val palette = ClubColorPalettes.forPreset(state.settings.themePreset)
            SideEffect {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.isAppearanceLightStatusBars = !palette.isDark
                controller.isAppearanceLightNavigationBars = !palette.isDark
                controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(WindowInsetsCompat.Type.navigationBars())
            }
            AppTheme(state.settings.themePreset) {
                CompositionLocalProvider(LocalRemoteImages provides container.remoteImages) { AppNavHost(viewModel, state) }
            }
        }
    }

    private fun requestNotificationsIfNeeded() {
        if (Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) return
        val preferences = getSharedPreferences("permission_requests", MODE_PRIVATE)
        if (preferences.getBoolean("notifications_requested", false)) return
        preferences.edit().putBoolean("notifications_requested", true).apply()
        notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
}
