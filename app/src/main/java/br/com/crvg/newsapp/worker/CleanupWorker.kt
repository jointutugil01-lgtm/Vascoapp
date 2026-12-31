package br.com.crvg.newsapp.worker

import android.content.Context
import android.database.sqlite.SQLiteException
import androidx.room.withTransaction
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import br.com.crvg.newsapp.data.repository.MatchRepository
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
                database.newsArticleDao().deleteExpired(now - TimeUnit.DAYS.toMillis(14))
                database.matchEventDao().deleteExpired(now - MatchRepository.RESULT_WAIT_MS)
            }
            container.cache.invalidate()
            try { database.openHelper.writableDatabase.execSQL("VACUUM") }
            catch (_: SQLiteException) { }
            catch (_: IllegalStateException) { }
            Result.success()
        } catch (e: CancellationException) { throw e }
        catch (_: Exception) { container.cache.invalidate(); Result.retry() }
    }
}
