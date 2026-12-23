package br.com.crvg.newsapp.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import br.com.crvg.newsapp.data.local.entity.AppSettingsEntity
import br.com.crvg.newsapp.domain.model.SyncStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface AppSettingsDao {
    @Query("SELECT * FROM app_settings WHERE id = 1")
    fun observe(): Flow<AppSettingsEntity?>

    @Query("SELECT * FROM app_settings WHERE id = 1")
    suspend fun get(): AppSettingsEntity?

    @Query("UPDATE app_settings SET lastSyncEpochMs = :time, lastSyncStatus = :status, lastSyncError = :error WHERE id = 1")
    suspend fun recordSync(time: Long, status: SyncStatus, error: String?): Int

    @Upsert
    suspend fun upsert(settings: AppSettingsEntity)
}
