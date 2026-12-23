package br.com.crvg.newsapp.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import br.com.crvg.newsapp.domain.util.MatchVenueClassifier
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
    version = 2,
    exportSchema = false
)
@TypeConverters(ClubTypeConverters::class)
abstract class ClubNewsDatabase : RoomDatabase() {
    abstract fun newsArticleDao(): NewsArticleDao
    abstract fun newsSourceDao(): NewsSourceDao
    abstract fun matchEventDao(): MatchEventDao
    abstract fun appSettingsDao(): AppSettingsDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE match_events ADD COLUMN isHome INTEGER NOT NULL DEFAULT 1")
                db.query("SELECT id, opponent, venue FROM match_events").use { cursor ->
                    while (cursor.moveToNext()) {
                        if (!MatchVenueClassifier.isHome(cursor.getString(1), cursor.getString(2))) {
                            db.execSQL("UPDATE match_events SET isHome = 0 WHERE id = ?", arrayOf(cursor.getString(0)))
                        }
                    }
                }
            }
        }

        @Volatile private var instance: ClubNewsDatabase? = null

        fun getInstance(context: Context): ClubNewsDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    ClubNewsDatabase::class.java,
                    "club_news.db"
                ).addMigrations(MIGRATION_1_2).addCallback(SeedCallback()).build().also { instance = it }
            }
    }

    private class SeedCallback : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            db.execSQL("INSERT INTO app_settings (id) VALUES (1)")
            for (source in DefaultSources.all) {
                db.execSQL(
                    "INSERT INTO news_sources (id, name, rssUrl, tier, enabled) VALUES (?, ?, ?, ?, 1)",
                    arrayOf(source.id, source.name, source.rssUrl, source.tier.name)
                )
            }
        }
    }
}
