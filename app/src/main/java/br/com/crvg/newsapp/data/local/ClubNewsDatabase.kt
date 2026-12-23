package br.com.crvg.newsapp.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import br.com.crvg.newsapp.data.local.dao.AppSettingsDao
import br.com.crvg.newsapp.data.local.dao.MatchEventDao
import br.com.crvg.newsapp.data.local.dao.NewsArticleDao
import br.com.crvg.newsapp.data.local.dao.NewsSourceDao
import br.com.crvg.newsapp.data.local.entity.AppSettingsEntity
import br.com.crvg.newsapp.data.local.entity.MatchEventEntity
import br.com.crvg.newsapp.data.local.entity.NewsArticleEntity
import br.com.crvg.newsapp.data.local.entity.NewsSourceEntity

@Database(
    entities = [
        NewsArticleEntity::class, MatchEventEntity::class,
        NewsSourceEntity::class, AppSettingsEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(ClubTypeConverters::class)
abstract class ClubNewsDatabase : RoomDatabase() {
    abstract fun newsArticleDao(): NewsArticleDao
    abstract fun newsSourceDao(): NewsSourceDao
    abstract fun matchEventDao(): MatchEventDao
    abstract fun appSettingsDao(): AppSettingsDao

    companion object {
        @Volatile private var instance: ClubNewsDatabase? = null

        fun getInstance(context: Context): ClubNewsDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    ClubNewsDatabase::class.java,
                    "club_news.db"
                ).addCallback(SeedCallback()).build().also { instance = it }
            }
    }

    private class SeedCallback : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            db.execSQL(
                "INSERT INTO app_settings (id, quietHoursEnabled, quietStartMinute, quietEndMinute, syncMode, lastSyncEpochMs) VALUES (1, 1, 1380, 420, 'NORMAL', 0)"
            )
            val sources = listOf(
                Triple("google-vasco", "Google Notícias · Vasco", "https://news.google.com/rss/search?q=Vasco+da+Gama&hl=pt-BR&gl=BR&ceid=BR:pt-419"),
                Triple("ge-vasco", "ge · Vasco", "https://pox.globo.com/rss/ge/vas/"),
                Triple("ge", "ge", "https://pox.globo.com/rss/ge/")
            )
            for ((id, name, url) in sources) {
                val tier = if (id == "google-vasco") "TIER_3" else "TIER_2"
                db.execSQL(
                    "INSERT INTO news_sources (id, name, rssUrl, tier, enabled) VALUES (?, ?, ?, ?, 1)",
                    arrayOf(id, name, url, tier)
                )
            }
        }
    }
}
