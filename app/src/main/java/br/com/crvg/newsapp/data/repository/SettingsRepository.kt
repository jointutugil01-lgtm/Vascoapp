package br.com.crvg.newsapp.data.repository

import androidx.room.withTransaction
import br.com.crvg.newsapp.data.local.ClubNewsDatabase
import br.com.crvg.newsapp.data.local.toDomain
import br.com.crvg.newsapp.data.local.toEntity
import br.com.crvg.newsapp.domain.model.AppSettings
import br.com.crvg.newsapp.domain.model.NewsCategory
import br.com.crvg.newsapp.domain.model.SyncMode
import br.com.crvg.newsapp.domain.model.SyncStatus
import br.com.crvg.newsapp.domain.model.ThemePreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class SettingsRepository(private val database: ClubNewsDatabase) {
    private val dao = database.appSettingsDao()

    fun observe(): Flow<AppSettings> = dao.observe().map { it?.toDomain() ?: AppSettings() }

    suspend fun get(): AppSettings = dao.get()?.toDomain() ?: AppSettings()

    private suspend fun update(transform: (AppSettings) -> AppSettings) = database.withTransaction {
        val current = dao.get()?.toDomain() ?: AppSettings()
        dao.upsert(transform(current).copy(id = AppSettings.SINGLETON_ID).toEntity())
    }

    suspend fun setQuietHours(enabled: Boolean, startMinute: Int, endMinute: Int) {
        require(startMinute in 0..1439 && endMinute in 0..1439)
        update { it.copy(quietHoursEnabled = enabled, quietStartMinute = startMinute, quietEndMinute = endMinute) }
    }

    suspend fun setNotifyCategories(categories: Set<NewsCategory>) =
        update { it.copy(notifyCategories = categories.toSet()) }

    suspend fun setMutedKeywords(keywords: List<String>) =
        update { it.copy(mutedKeywords = keywords.map(String::trim).filter(String::isNotEmpty).distinct()) }

    suspend fun setThemePreset(preset: ThemePreset) = update { it.copy(themePreset = preset) }

    suspend fun setSyncMode(mode: SyncMode) = update { it.copy(syncMode = mode) }

    suspend fun recordSync(time: Long, status: SyncStatus, error: String?) {
        dao.recordSync(time, status, error?.take(500))
    }
}
