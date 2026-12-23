package br.com.crvg.newsapp.worker

import android.content.Context
import android.database.sqlite.SQLiteException
import androidx.room.withTransaction
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import br.com.crvg.newsapp.di.ClubNewsApplication
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

class CleanupWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val container = (applicationContext as ClubNewsApplication).container
        val database = container.database
        val now = System.currentTimeMillis()
        try {
            database.withTransaction {
                database.newsArticleDao().clearExpiredContent(now - TimeUnit.HOURS.toMillis(48))
                database.newsArticleDao().deleteExpired(now - TimeUnit.DAYS.toMillis(7))
                database.matchEventDao().deleteExpired(now - TimeUnit.DAYS.toMillis(3))
            }
            container.cache.invalidate()
            try {
                database.openHelper.writableDatabase.execSQL("VACUUM")
            } catch (_: SQLiteException) {
                // Vacuum can be deferred while another connection is busy.
            } catch (_: IllegalStateException) {
                // The database may have been closed.
            }
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            container.cache.invalidate()
            Result.retry()
        }
    }
}
