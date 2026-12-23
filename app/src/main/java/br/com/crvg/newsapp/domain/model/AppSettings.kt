package br.com.crvg.newsapp.domain.model

data class AppSettings(
    val id: Int = SINGLETON_ID,
    val quietHoursEnabled: Boolean = true,
    val quietStartMinute: Int = 1380,
    val quietEndMinute: Int = 420,
    val syncMode: SyncMode = SyncMode.NORMAL,
    val lastSyncEpochMs: Long = 0,
    val lastSyncStatus: SyncStatus = SyncStatus.IDLE,
    val lastSyncError: String? = null,
    val notifyCategories: Set<NewsCategory> = setOf(NewsCategory.PROFISSIONAL),
    val mutedKeywords: List<String> = DEFAULT_MUTED_KEYWORDS,
    val themePreset: ThemePreset = ThemePreset.DARK_HOME,
    val subtleSoundsEnabled: Boolean = false,
    val lastNewsNotifiedAt: Long = 0,
    val lastNewsNotifiedTitle: String? = null,
    val lastNewsClusterNotifiedAt: Long = 0,
    val newsNotificationDayCount: Int = 0,
    val newsNotificationDayKey: String? = null
) {
    companion object {
        const val SINGLETON_ID = 1
        val DEFAULT_MUTED_KEYWORDS = br.com.crvg.newsapp.domain.filter.DefaultMutedKeywords.all
    }
}
