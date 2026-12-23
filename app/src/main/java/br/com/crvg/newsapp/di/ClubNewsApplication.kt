package br.com.crvg.newsapp.di

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache

class ClubNewsApplication : Application(), ImageLoaderFactory {
    val container by lazy { AppContainer(this) }
    override fun onCreate() { super.onCreate(); container.scheduler.ensureScheduled(); container.scheduler.scheduleDailyCleanup() }
    override fun newImageLoader(): ImageLoader = ImageLoader.Builder(this)
        .okHttpClient { container.client }
        .memoryCache { MemoryCache.Builder(this).maxSizePercent(0.25).build() }
        .diskCache { DiskCache.Builder().directory(cacheDir.resolve("coil_images")).maxSizeBytes(64L * 1024 * 1024).build() }
        .crossfade(true)
        .build()
}
