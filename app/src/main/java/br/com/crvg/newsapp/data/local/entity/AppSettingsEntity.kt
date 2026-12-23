package br.com.crvg.newsapp.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import br.com.crvg.newsapp.domain.model.AppSettings
import br.com.crvg.newsapp.domain.model.SyncMode

@Entity(tableName = "app_settings")
data class AppSettingsEntity(
    @PrimaryKey val id: Int = AppSettings.SINGLETON_ID,
    @ColumnInfo(defaultValue = "1") val quietHoursEnabled: Boolean = true,
    @ColumnInfo(defaultValue = "1380") val quietStartMinute: Int = 1380,
    @ColumnInfo(defaultValue = "420") val quietEndMinute: Int = 420,
    @ColumnInfo(defaultValue = "'NORMAL'") val syncMode: SyncMode = SyncMode.NORMAL,
    @ColumnInfo(defaultValue = "0") val lastSyncEpochMs: Long = 0
)
