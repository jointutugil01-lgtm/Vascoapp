package br.com.crvg.newsapp.di

import android.app.Application
import android.util.Log
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class ClubNewsApplication : Application(), ImageLoaderFactory {
    val container by lazy { AppContainer(this) }
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    override fun onCreate() {
        super.onCreate()
        container.scheduler.ensureScheduled()
        container.scheduler.scheduleDailyCleanup()
        appScope.launch {
            try {
                container.games.load()
                container.matchAlarms.scheduleUpcoming()
                if (container.games.refresh()) container.matchAlarms.scheduleUpcoming()
            }
            catch (e: Exception) { Log.w("ClubNewsApplication", "Falha ao preparar os jogos", e) }
        }
    }
    override fun newImageLoader(): ImageLoader = ImageLoader.Builder(this)
        .okHttpClient { container.client }
        .memoryCache { MemoryCache.Builder(this).maxSizePercent(0.25).build() }
        .diskCache { DiskCache.Builder().directory(cacheDir.resolve("coil_images")).maxSizeBytes(64L * 1024 * 1024).build() }
        .crossfade(true)
        .build()
}
