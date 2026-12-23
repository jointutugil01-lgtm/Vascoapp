package br.com.crvg.newsapp.domain.model

data class AppSettings(
    val id: Int = SINGLETON_ID,
    val quietHoursEnabled: Boolean = true,
    val quietStartMinute: Int = 1380,
    val quietEndMinute: Int = 420,
    val syncMode: SyncMode = SyncMode.NORMAL,
    val lastSyncEpochMs: Long = 0
) {
    companion object {
        const val SINGLETON_ID = 1
    }
}
