package br.com.crvg.newsapp.worker

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import br.com.crvg.newsapp.di.ClubNewsApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Recebe o alarme do jogo e refaz os alarmes após reiniciar o aparelho ou atualizar o app. */
class MatchAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val container = (context.applicationContext as ClubNewsApplication).container
        val matchId = intent.data?.schemeSpecificPart
        val action = intent.action
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                container.games.load()
                when (action) {
                    ACTION_MATCH_ALERT -> matchId?.let { container.matches.getById(it) }
                        ?.let { container.matchAlerts.dispatch(it) }
                    Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED ->
                        container.matchAlarms.scheduleUpcoming()
                }
            } catch (e: Exception) {
                Log.w("MatchAlarmReceiver", "Falha ao tratar $action", e)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_MATCH_ALERT = "br.com.crvg.newsapp.MATCH_ALERT"
    }
}
