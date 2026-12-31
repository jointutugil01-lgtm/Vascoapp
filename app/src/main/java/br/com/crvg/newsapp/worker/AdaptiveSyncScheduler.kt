package br.com.crvg.newsapp.worker

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import br.com.crvg.newsapp.data.repository.MatchRepository
import br.com.crvg.newsapp.domain.model.MatchEvent
import br.com.crvg.newsapp.domain.model.SyncMode
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class AdaptiveSyncScheduler(
    private val context: Context,
    private val matches: MatchRepository
) {
    private val workManager: WorkManager get() = WorkManager.getInstance(context)

    suspend fun modeForNow(now: Long = System.currentTimeMillis()): SyncMode {
        val events = matches.inWindow(now - POST_WINDOW_MS, now + PRE_WINDOW_MS)
        return modeAt(now, events)
    }

    suspend fun scheduleNext(currentLane: String?) {
        val mode = modeForNow()
        val battery = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val status = battery?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
        val level = battery?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = battery?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val percent = if (level >= 0 && scale > 0) level * 100 / scale else 0
        val lane = if (currentLane == LANE_A) LANE_B else LANE_A
        enqueue(lane, delayMinutes(mode, charging, percent), ExistingWorkPolicy.REPLACE)
    }

    fun scheduleFallback(currentLane: String?) {
        val lane = if (currentLane == LANE_A) LANE_B else LANE_A
        enqueue(lane, 120, ExistingWorkPolicy.REPLACE)
    }

    fun observeSyncRunning(): Flow<Boolean> = workManager.getWorkInfosByTagFlow(SYNC_TAG)
        .map { infos -> infos.any { it.state == WorkInfo.State.RUNNING } }

    fun triggerImmediateSync(force: Boolean = true) {
        workManager.cancelUniqueWork(LANE_A)
        workManager.cancelUniqueWork(LANE_B)
        enqueue(IMMEDIATE, 0, ExistingWorkPolicy.REPLACE, force)
    }

    /** Ao abrir o app, notícias com mais de meia hora são atualizadas sem precisar puxar a tela. */
    suspend fun syncIfStale(lastSync: Long, now: Long = System.currentTimeMillis()): Boolean {
        if (now - lastSync in 0 until STALE_MS || observeSyncRunning().first()) return false
        triggerImmediateSync(force = false)
        return true
    }

    fun ensureScheduled() {
        val pending = workManager.getWorkInfosByTag(SYNC_TAG)
        pending.addListener({
            val active = try {
                pending.get().any { it.state == WorkInfo.State.ENQUEUED || it.state == WorkInfo.State.RUNNING || it.state == WorkInfo.State.BLOCKED }
            } catch (_: Exception) {
                true
            }
            if (!active) enqueue(IMMEDIATE, 0, ExistingWorkPolicy.KEEP)
        }, ContextCompat.getMainExecutor(context))
    }

    fun scheduleDailyCleanup() {
        val constraints = Constraints.Builder()
            .setRequiresCharging(true)
            .setRequiresDeviceIdle(true)
            .build()
        val request = PeriodicWorkRequestBuilder<CleanupWorker>(24, TimeUnit.HOURS)
            .setConstraints(constraints)
            .build()
        workManager.enqueueUniquePeriodicWork(CLEANUP, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    private fun enqueue(lane: String, delayMinutes: Long, policy: ExistingWorkPolicy, force: Boolean = false) {
        val constraints = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
        val request = OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(constraints)
            .setInitialDelay(delayMinutes, TimeUnit.MINUTES)
            .setInputData(workDataOf(KEY_LANE to lane, SyncWorker.KEY_FORCE to force))
            .addTag(SYNC_TAG)
            .build()
        workManager.enqueueUniqueWork(lane, policy, request)
    }

    companion object {
        const val KEY_LANE = "sync_lane"
        private const val LANE_A = "club-sync-a"
        private const val LANE_B = "club-sync-b"
        private const val IMMEDIATE = "club-sync-immediate"
        private const val SYNC_TAG = "club-sync"
        private const val CLEANUP = "club-cleanup"
        private const val STALE_MS = 30 * 60 * 1000L
        const val PRE_WINDOW_MS = 60 * 60 * 1000L
        const val POST_WINDOW_MS = 120 * 60 * 1000L

        fun modeAt(now: Long, events: List<MatchEvent>): SyncMode = when {
            events.any { now in (it.kickoffEpochMs - PRE_WINDOW_MS)..it.kickoffEpochMs } -> SyncMode.PRE_MATCH
            events.any { now in it.estimatedEndEpochMs..(it.estimatedEndEpochMs + POST_WINDOW_MS) } -> SyncMode.POST_MATCH
            else -> SyncMode.NORMAL
        }

        fun delayMinutes(mode: SyncMode, charging: Boolean, batteryPercent: Int): Long = when (mode) {
            SyncMode.PRE_MATCH -> if (charging && batteryPercent >= 20) 10 else 15
            SyncMode.POST_MATCH -> 30
            SyncMode.NORMAL -> 120
        }
    }
}
