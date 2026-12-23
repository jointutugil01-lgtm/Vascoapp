package br.com.crvg.newsapp.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import br.com.crvg.newsapp.domain.model.*

@Entity(tableName = "app_settings")
data class AppSettingsEntity(
    @PrimaryKey val id: Int = AppSettings.SINGLETON_ID,
    @ColumnInfo(defaultValue = "1") val quietHoursEnabled: Boolean = true,
    @ColumnInfo(defaultValue = "1380") val quietStartMinute: Int = 1380,
    @ColumnInfo(defaultValue = "420") val quietEndMinute: Int = 420,
    @ColumnInfo(defaultValue = "'NORMAL'") val syncMode: SyncMode = SyncMode.NORMAL,
    @ColumnInfo(defaultValue = "0") val lastSyncEpochMs: Long = 0,
    @ColumnInfo(defaultValue = "'IDLE'") val lastSyncStatus: SyncStatus = SyncStatus.IDLE,
    val lastSyncError: String? = null,
    @ColumnInfo(defaultValue = "'[\"PROFISSIONAL\"]'") val notifyCategories: Set<NewsCategory> = setOf(NewsCategory.PROFISSIONAL),
    @ColumnInfo(defaultValue = "'[\"bet\",\"betano\",\"apostas\",\"cassino\",\"odds\"]'") val mutedKeywords: List<String> = AppSettings.DEFAULT_MUTED_KEYWORDS,
    @ColumnInfo(defaultValue = "'DARK_HOME'") val themePreset: ThemePreset = ThemePreset.DARK_HOME,
    @ColumnInfo(defaultValue = "0") val subtleSoundsEnabled: Boolean = false,
    @ColumnInfo(defaultValue = "0") val lastNewsNotifiedAt: Long = 0,
    val lastNewsNotifiedTitle: String? = null,
    @ColumnInfo(defaultValue = "0") val lastNewsClusterNotifiedAt: Long = 0,
    @ColumnInfo(defaultValue = "0") val newsNotificationDayCount: Int = 0,
    val newsNotificationDayKey: String? = null
)
