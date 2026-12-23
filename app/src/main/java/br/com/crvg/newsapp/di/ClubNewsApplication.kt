package br.com.crvg.newsapp.di

import android.app.Application

class ClubNewsApplication : Application() {
    val container by lazy { AppContainer(this) }

    override fun onCreate() {
        super.onCreate()
        container.scheduler.ensureScheduled()
        container.scheduler.scheduleDailyCleanup()
    }
}
