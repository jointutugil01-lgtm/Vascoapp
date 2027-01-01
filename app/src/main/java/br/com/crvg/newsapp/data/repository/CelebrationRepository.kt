package br.com.crvg.newsapp.data.repository

import android.content.Context
import br.com.crvg.newsapp.domain.model.MatchEvent
import br.com.crvg.newsapp.domain.util.DecisiveDay
import java.util.concurrent.TimeUnit

/** Uma festa por vitória, na primeira vez que o app abre depois dela. */
class CelebrationRepository(context: Context) {
    private val preferences = context.getSharedPreferences("celebrations", Context.MODE_PRIVATE)

    /** A vitória ainda não comemorada, se o último resultado for recente. Já conta como comemorada. */
    fun take(results: List<MatchEvent>, now: Long): MatchEvent? {
        val last = results.filter { it.scoreSummary != null }.maxByOrNull { it.kickoffEpochMs } ?: return null
        val recent = now - last.kickoffEpochMs <= RECENT_MS
        if (!recent || !DecisiveDay.vascoWon(last) || preferences.getString(KEY, null) == last.id) return null
        preferences.edit().putString(KEY, last.id).apply()
        return last
    }

    private companion object {
        const val KEY = "last"
        val RECENT_MS = TimeUnit.HOURS.toMillis(72)
    }
}
