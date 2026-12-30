package br.com.crvg.newsapp.worker

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import br.com.crvg.newsapp.data.repository.MatchRepository
import java.util.concurrent.TimeUnit

/**
 * Agenda um alarme por jogo, uma hora antes do início. Não depende da sincronização de notícias,
 * que roda a cada duas horas e pode pular inteira a janela do alerta.
 */
class MatchAlarmScheduler(private val context: Context, private val matches: MatchRepository) {
    suspend fun scheduleUpcoming(now: Long = System.currentTimeMillis()) {
        matches.inWindow(now, now + HORIZON_MS)
            .filter { !it.notifiedPreMatch }
            .forEach { match -> triggerAt(match.kickoffEpochMs, now)?.let { schedule(match.id, it) } }
    }

    private fun schedule(matchId: String, triggerAt: Long) {
        val manager = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, MatchAlarmReceiver::class.java)
            .setAction(MatchAlarmReceiver.ACTION_MATCH_ALERT)
            .setData(Uri.fromParts("club-match", matchId, null))
        val pending = PendingIntent.getBroadcast(context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val exactAllowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || manager.canScheduleExactAlarms()
        if (exactAllowed) manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
        else manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
    }

    companion object {
        private val HORIZON_MS = TimeUnit.DAYS.toMillis(60)
        private const val LATE_DELAY_MS = 1_000L

        /** Horário do alerta, ou null se o jogo já começou. Dentro da última hora, dispara em seguida. */
        fun triggerAt(kickoff: Long, now: Long): Long? =
            if (now >= kickoff) null
            else maxOf(kickoff - AdaptiveSyncScheduler.PRE_WINDOW_MS, now + LATE_DELAY_MS)
    }
}
