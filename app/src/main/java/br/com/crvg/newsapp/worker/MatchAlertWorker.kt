package br.com.crvg.newsapp.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import br.com.crvg.newsapp.di.ClubNewsApplication
import kotlinx.coroutines.CancellationException

class MatchAlertWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val id = inputData.getString(KEY_MATCH_ID) ?: return Result.failure()
        val container = (applicationContext as ClubNewsApplication).container
        return try {
            val match = container.matches.getById(id) ?: return Result.success()
            container.matchAlerts.dispatch(match)
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.retry()
        }
    }

    companion object {
        const val KEY_MATCH_ID = "match_id"
    }
}
