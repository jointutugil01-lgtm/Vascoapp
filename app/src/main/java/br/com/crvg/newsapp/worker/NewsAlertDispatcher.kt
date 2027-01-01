package br.com.crvg.newsapp.worker

import android.content.Context
import br.com.crvg.newsapp.data.repository.PreparedNews
import br.com.crvg.newsapp.data.repository.SettingsRepository
import br.com.crvg.newsapp.domain.filter.QuietHoursPolicy
import br.com.crvg.newsapp.domain.model.NewsArticle

/** Escolhe, entre as notícias da última sincronização, no máximo uma para virar aviso. */
class NewsAlertDispatcher(
    context: Context,
    private val settings: SettingsRepository,
    private val notifications: NotificationHelper
) {
    private val preferences = context.getSharedPreferences("news_notification_history", Context.MODE_PRIVATE)

    suspend fun dispatch(candidates: List<NewsArticle>, now: Long): Boolean {
        val current = settings.get()
        if (QuietHoursPolicy.isQuiet(now, current.quietHoursEnabled, current.quietStartMinute, current.quietEndMinute)) return false
        val dayKey = NewsNotificationThrottle.dayKey(now)
        val history = history(now)
        val article = NewsNotificationThrottle.select(
            candidates.filter { it.category in current.notifyCategories }, now, current.lastNewsNotifiedAt,
            if (current.newsNotificationDayKey == dayKey) current.newsNotificationDayCount else 0, history
        ).article ?: return false
        if (!notifications.notifyNews(article, current, now)) return false
        settings.recordNewsNotification(now, article.normalizedTitle, dayKey)
        val updated = (history + NotifiedTopic(article.normalizedTitle, now)).takeLast(20)
        preferences.edit().putString(HISTORY_KEY, updated.joinToString("\n") { "${it.notifiedAt}\t${it.normalizedTitle}" }).apply()
        return true
    }

    private fun history(now: Long): List<NotifiedTopic> = preferences.getString(HISTORY_KEY, "").orEmpty().lines().mapNotNull { line ->
        line.substringBefore('\t').toLongOrNull()?.let { NotifiedTopic(line.substringAfter('\t'), it) }
    }.filter { now - it.notifiedAt in 0..NewsNotificationThrottle.CLUSTER_WINDOW_MS }

    companion object {
        private const val HISTORY_KEY = "notified_topics"

        /**
         * As que acabaram de entrar e as que acabaram de ser confirmadas por outra fonte. Estas já estavam no
         * app, mas ainda não tinham nota para avisar quando chegaram.
         */
        fun candidates(inserted: List<NewsArticle>, existing: List<NewsArticle>, knownSources: Map<String, Set<String>>, news: PreparedNews): List<NewsArticle> =
            inserted + existing.mapNotNull { article ->
                val sources = news.sourceCoverage[article.id].orEmpty()
                val before = knownSources[article.id].orEmpty() + listOfNotNull(article.sourceId)
                if (article.isRead || article.isDismissed || sources.size < 2 || before.containsAll(sources)) null
                else article.copy(sourceCount = maxOf(article.sourceCount, sources.size),
                    reliability = news.reliabilityUpdates[article.id] ?: article.reliability)
            }
    }
}
