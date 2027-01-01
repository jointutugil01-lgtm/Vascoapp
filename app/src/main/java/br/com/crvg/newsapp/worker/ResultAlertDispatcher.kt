package br.com.crvg.newsapp.worker

import android.app.ActivityManager
import android.content.Context
import br.com.crvg.newsapp.data.repository.MatchRepository
import br.com.crvg.newsapp.data.repository.SettingsRepository
import br.com.crvg.newsapp.domain.model.MatchEvent
import java.util.concurrent.TimeUnit

/** Avisa o placar final uma vez por jogo, quando ele entra no arquivo de jogos. No horário silencioso, espera amanhecer. */
class ResultAlertDispatcher(
    context: Context,
    private val matches: MatchRepository,
    private val settings: SettingsRepository,
    private val notifications: NotificationHelper,
    private val onScreen: () -> Boolean = { isOnScreen() }
) {
    private val preferences = context.getSharedPreferences("match_results", Context.MODE_PRIVATE)

    suspend fun dispatch(now: Long = System.currentTimeMillis()) {
        val finished = matches.finished()
        val seen = preferences.getStringSet(KEY, null)
        // Primeira vez: os resultados antigos que vieram com o app não são novidade.
        // Com o app na tela, a pessoa já está vendo o placar.
        if (seen == null || onScreen()) return markSeen(finished)
        val current = settings.get()
        finished.filter { it.id !in seen }.forEach { match ->
            val old = now - match.estimatedEndEpochMs > RECENT_MS
            if (old || notifications.notifyResult(match, current, now)) markSeen(listOf(match))
        }
    }

    /** Ao abrir o app, os placares já estão à vista. */
    suspend fun markAllSeen() = markSeen(matches.finished())

    private fun markSeen(events: List<MatchEvent>) {
        val seen = preferences.getStringSet(KEY, null).orEmpty() + events.map { it.id }
        preferences.edit().putStringSet(KEY, seen).apply()
    }

    private companion object {
        const val KEY = "seen"
        fun isOnScreen(): Boolean = ActivityManager.RunningAppProcessInfo().also(ActivityManager::getMyMemoryState)
            .importance == ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND
        val RECENT_MS = TimeUnit.HOURS.toMillis(48)
    }
}
