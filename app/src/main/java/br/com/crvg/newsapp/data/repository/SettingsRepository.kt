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
    suspend fun recordNewsNotification(now: Long, title: String, dayKey: String) = update { current ->
        val count = if (current.newsNotificationDayKey == dayKey) current.newsNotificationDayCount else 0
        current.copy(lastNewsNotifiedAt = now, lastNewsNotifiedTitle = title, lastNewsClusterNotifiedAt = now,
            newsNotificationDayCount = count + 1, newsNotificationDayKey = dayKey)
    }
    suspend fun setQuietHours(enabled: Boolean, startMinute: Int, endMinute: Int) {
        require(startMinute in 0..1439 && endMinute in 0..1439)
        update { it.copy(quietHoursEnabled = enabled, quietStartMinute = startMinute, quietEndMinute = endMinute) }
    }
    suspend fun setQuietEnabled(enabled: Boolean) = update { it.copy(quietHoursEnabled = enabled) }
    suspend fun setQuietStart(minute: Int) { require(minute in 0..1439); update { it.copy(quietStartMinute = minute) } }
    suspend fun setQuietEnd(minute: Int) { require(minute in 0..1439); update { it.copy(quietEndMinute = minute) } }
    suspend fun setCategoryNotification(category: NewsCategory, enabled: Boolean) =
        update { it.copy(notifyCategories = if (enabled) it.notifyCategories + category else it.notifyCategories - category) }
    suspend fun addMutedKeyword(keyword: String) {
        val term = keyword.trim()
        if (term.isNotEmpty()) update { current ->
            if (current.mutedKeywords.any { it.equals(term, true) }) current else current.copy(mutedKeywords = current.mutedKeywords + term)
        }
    }
    suspend fun removeMutedKeyword(keyword: String) = update { it.copy(mutedKeywords = it.mutedKeywords - keyword) }
    suspend fun setNotifyCategories(categories: Set<NewsCategory>) = update { it.copy(notifyCategories = categories.toSet()) }
    suspend fun setMutedKeywords(keywords: List<String>) = update { it.copy(mutedKeywords = keywords.map(String::trim).filter(String::isNotEmpty).distinct()) }
    suspend fun setThemePreset(preset: ThemePreset) = update { it.copy(themePreset = preset) }
    suspend fun setSubtleSoundsEnabled(enabled: Boolean) = update { it.copy(subtleSoundsEnabled = enabled) }
    suspend fun setSyncMode(mode: SyncMode) = update { it.copy(syncMode = mode) }
    suspend fun recordSync(time: Long, status: SyncStatus, error: String?) { dao.recordSync(time, status, error?.take(500)) }
}
