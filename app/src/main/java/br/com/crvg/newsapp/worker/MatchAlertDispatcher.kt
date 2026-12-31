package br.com.crvg.newsapp.worker

import br.com.crvg.newsapp.data.repository.MatchRepository
import br.com.crvg.newsapp.data.repository.SettingsRepository
import br.com.crvg.newsapp.domain.model.MatchEvent
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

class MatchAlertDispatcher(
    private val matches: MatchRepository,
    private val settings: SettingsRepository,
    private val notifications: NotificationHelper
) {
    suspend fun dispatch(event: MatchEvent): Boolean {
        val now = System.currentTimeMillis()
        if (!event.hasTime || now !in (event.kickoffEpochMs - AdaptiveSyncScheduler.PRE_WINDOW_MS)..event.kickoffEpochMs) return false
        val preferences = settings.get()
        if (!matches.claimPreMatch(event.id)) return false
        var posted = false
        try {
            posted = notifications.notifyMatch(event, preferences, System.currentTimeMillis())
            return posted
        } finally {
            if (!posted) {
                withContext(NonCancellable) { matches.releasePreMatch(event.id) }
            }
        }
    }
}
