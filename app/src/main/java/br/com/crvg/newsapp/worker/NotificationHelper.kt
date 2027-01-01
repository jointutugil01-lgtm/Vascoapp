package br.com.crvg.newsapp.worker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import br.com.crvg.newsapp.MainActivity
import br.com.crvg.newsapp.R
import br.com.crvg.newsapp.domain.filter.QuietHoursPolicy
import br.com.crvg.newsapp.domain.model.AppSettings
import br.com.crvg.newsapp.domain.model.MatchEvent
import br.com.crvg.newsapp.domain.model.NewsArticle
import br.com.crvg.newsapp.domain.model.OpenRequest
import br.com.crvg.newsapp.domain.util.MatchScoreFormatter
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.util.Locale

class NotificationHelper(private val context: Context) {
    private val appName get() = context.getString(R.string.app_name)
    init {
        val manager = requireNotNull(context.getSystemService(NotificationManager::class.java))
        manager.createNotificationChannels(listOf(
            NotificationChannel(MATCH_CHANNEL, "Alertas de partidas", NotificationManager.IMPORTANCE_HIGH),
            NotificationChannel(NEWS_CHANNEL, "Notícias", NotificationManager.IMPORTANCE_DEFAULT)
        ))
    }
    private fun allowed(settings: AppSettings, now: Long, channelId: String): Boolean {
        if (QuietHoursPolicy.isQuiet(now, settings.quietHoursEnabled, settings.quietStartMinute, settings.quietEndMinute)) return false
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return false
        val manager = requireNotNull(context.getSystemService(NotificationManager::class.java))
        if (manager.getNotificationChannel(channelId)?.importance == NotificationManager.IMPORTANCE_NONE) return false
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }
    fun notifyNews(article: NewsArticle, settings: AppSettings, now: Long): Boolean {
        if (article.category !in settings.notifyCategories || !allowed(settings, now, NEWS_CHANNEL)) return false
        val builder = NotificationCompat.Builder(context, NEWS_CHANNEL).setSmallIcon(R.drawable.ic_notification)
            .setSubText(appName).setContentTitle(article.title).setContentText(article.sourceName)
            .setAutoCancel(true)
        builder.setContentIntent(open(OpenRequest.Article(article.id)))
        return post("news:" + article.id, builder)
    }
    fun notifyMatch(event: MatchEvent, settings: AppSettings, now: Long): Boolean {
        if (!allowed(settings, now, MATCH_CHANNEL)) return false
        val kickoff = TIME_FORMAT.format(Instant.ofEpochMilli(event.kickoffEpochMs))
        val detail = event.competition + " · " + (event.broadcastChannel ?: "Transmissão não confirmada")
        val builder = NotificationCompat.Builder(context, MATCH_CHANNEL).setSmallIcon(R.drawable.ic_notification)
            .setSubText(appName).setContentTitle(event.pairing + " · " + kickoff + " BRT").setContentText(detail)
            .setStyle(NotificationCompat.BigTextStyle().bigText(detail)).setAutoCancel(true)
        builder.setContentIntent(open(OpenRequest.Games))
        return post("match:" + event.id, builder)
    }
    fun notifyResult(event: MatchEvent, settings: AppSettings, now: Long): Boolean {
        val score = MatchScoreFormatter.parse(event) ?: return false
        if (!allowed(settings, now, MATCH_CHANNEL)) return false
        val builder = NotificationCompat.Builder(context, MATCH_CHANNEL).setSmallIcon(R.drawable.ic_notification).setSubText(appName)
            .setContentTitle("Fim de jogo: ${event.homeTeam} ${score.home} × ${score.away} ${event.awayTeam}")
            .setContentText(event.competition.replace("•", "·")).setAutoCancel(true)
        builder.setContentIntent(open(OpenRequest.Games))
        return post("result:" + event.id, builder)
    }
    /** O endereço diferente em cada aviso impede que um toque abra a notícia do outro. */
    private fun open(target: OpenRequest): PendingIntent = PendingIntent.getActivity(context, 0,
        Intent(context, MainActivity::class.java).setData(target.toUri()), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    private fun post(tag: String, builder: NotificationCompat.Builder): Boolean = try {
        NotificationManagerCompat.from(context).notify(tag, 1, builder.build()); true
    } catch (_: SecurityException) { false }
    companion object {
        const val MATCH_CHANNEL = "match_alerts"
        const val NEWS_CHANNEL = "news_alerts"
        private val TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm", Locale.forLanguageTag("pt-BR")).withZone(QuietHoursPolicy.CLUB_ZONE)
    }
}
