package br.com.crvg.newsapp.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import br.com.crvg.newsapp.data.local.dao.*
import br.com.crvg.newsapp.data.local.entity.*
import br.com.crvg.newsapp.domain.filter.DefaultMutedKeywords
import br.com.crvg.newsapp.domain.filter.MutedKeywordsFilter
import br.com.crvg.newsapp.domain.filter.SourcePolicy
import br.com.crvg.newsapp.domain.model.SourceTier
import br.com.crvg.newsapp.domain.util.MatchVenueClassifier
import br.com.crvg.newsapp.domain.util.ShareFormatter

@Database(entities = [NewsArticleEntity::class, ArticleSourceEntity::class, MatchEventEntity::class, NewsSourceEntity::class, AppSettingsEntity::class], version = 10, exportSchema = false)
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
                val away = mutableListOf<String>()
                db.query("SELECT id, opponent, venue FROM match_events").use { c ->
                    while (c.moveToNext()) if (!MatchVenueClassifier.isHome(c.getString(1), c.getString(2))) away.add(c.getString(0))
                }
                away.forEach { db.execSQL("UPDATE match_events SET isHome = 0 WHERE id = ?", arrayOf(it)) }
            }
        }
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) { }
        }
        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                DefaultMatches.all.filter { it.competition.startsWith("Carioca") }.forEach {
                    db.execSQL("UPDATE match_events SET venue = ? WHERE id = ?", arrayOf(it.venue, it.id))
                }
            }
        }
        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE app_settings ADD COLUMN lastNewsNotifiedAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN lastNewsNotifiedTitle TEXT")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN lastNewsClusterNotifiedAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN newsNotificationDayCount INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN newsNotificationDayKey TEXT")
            }
        }
        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    UPDATE news_articles
                    SET reliability = 'NEUTRO'
                    WHERE reliability = 'RUMOR'
                      AND lower(coalesce(title, '') || ' ' || coalesce(summary, '') || ' ' || coalesce(fullContent, '')) NOT LIKE '%sond%'
                      AND lower(coalesce(title, '') || ' ' || coalesce(summary, '') || ' ' || coalesce(fullContent, '')) NOT LIKE '%negocia%'
                      AND lower(coalesce(title, '') || ' ' || coalesce(summary, '') || ' ' || coalesce(fullContent, '')) NOT LIKE '%propost%'
                      AND lower(coalesce(title, '') || ' ' || coalesce(summary, '') || ' ' || coalesce(fullContent, '')) NOT LIKE '%estaria%'
                      AND lower(coalesce(title, '') || ' ' || coalesce(summary, '') || ' ' || coalesce(fullContent, '')) NOT LIKE '%pode fechar%'
                      AND lower(coalesce(title, '') || ' ' || coalesce(summary, '') || ' ' || coalesce(fullContent, '')) NOT LIKE '%no radar%'
                      AND lower(coalesce(title, '') || ' ' || coalesce(summary, '') || ' ' || coalesce(fullContent, '')) NOT LIKE '%de olho%'
                      AND lower(coalesce(title, '') || ' ' || coalesce(summary, '') || ' ' || coalesce(fullContent, '')) NOT LIKE '%segundo jornalista%'
                      AND lower(coalesce(title, '') || ' ' || coalesce(summary, '') || ' ' || coalesce(fullContent, '')) NOT LIKE '%interess%'
                      AND lower(coalesce(title, '') || ' ' || coalesce(summary, '') || ' ' || coalesce(fullContent, '')) NOT LIKE '%procur%'
                """.trimIndent())
            }
        }
        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE news_articles_wave1 (
                        id TEXT NOT NULL PRIMARY KEY,
                        title TEXT NOT NULL,
                        normalizedTitle TEXT NOT NULL,
                        summary TEXT NOT NULL,
                        fullContent TEXT,
                        fullContentFetchedAt INTEGER,
                        url TEXT NOT NULL,
                        normalizedUrl TEXT NOT NULL,
                        imageUrl TEXT,
                        sourceId TEXT,
                        sourceName TEXT NOT NULL,
                        sourceTier TEXT NOT NULL,
                        category TEXT NOT NULL,
                        reliability TEXT NOT NULL,
                        clickbaitScore INTEGER NOT NULL,
                        publishedAt INTEGER NOT NULL,
                        fetchedAt INTEGER NOT NULL,
                        isRead INTEGER NOT NULL DEFAULT 0,
                        isDismissed INTEGER NOT NULL DEFAULT 0,
                        isVideo INTEGER NOT NULL DEFAULT 0,
                        FOREIGN KEY(sourceId) REFERENCES news_sources(id) ON UPDATE NO ACTION ON DELETE SET NULL
                    )
                """.trimIndent())
                db.execSQL("""
                    INSERT INTO news_articles_wave1 (
                        id, title, normalizedTitle, summary, fullContent, fullContentFetchedAt, url, normalizedUrl,
                        imageUrl, sourceId, sourceName, sourceTier, category, reliability, clickbaitScore,
                        publishedAt, fetchedAt, isRead, isDismissed, isVideo
                    )
                    SELECT id, title, normalizedTitle, summary, fullContent, fullContentFetchedAt, url, normalizedUrl,
                        imageUrl, sourceId, sourceName, sourceTier, category,
                        CASE reliability WHEN 'CONFIRMADO' THEN 'NEUTRO' WHEN 'SETORISTA' THEN 'NEUTRO' ELSE reliability END,
                        clickbaitScore, publishedAt, fetchedAt, isRead, isDismissed, 0
                    FROM news_articles
                """.trimIndent())
                db.execSQL("DROP TABLE news_articles")
                db.execSQL("ALTER TABLE news_articles_wave1 RENAME TO news_articles")
                db.execSQL("CREATE INDEX index_news_articles_normalizedTitle ON news_articles(normalizedTitle)")
                db.execSQL("CREATE UNIQUE INDEX index_news_articles_normalizedUrl ON news_articles(normalizedUrl)")
                db.execSQL("CREATE INDEX index_news_articles_sourceId ON news_articles(sourceId)")
                db.execSQL("CREATE INDEX index_news_articles_category ON news_articles(category)")
                db.execSQL("CREATE INDEX index_news_articles_publishedAt ON news_articles(publishedAt)")
                db.execSQL("CREATE INDEX index_news_articles_isRead ON news_articles(isRead)")
                db.execSQL("CREATE INDEX index_news_articles_isDismissed ON news_articles(isDismissed)")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN subtleSoundsEnabled INTEGER NOT NULL DEFAULT 0")
            }
        }
        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE news_articles ADD COLUMN sourceCount INTEGER NOT NULL DEFAULT 1")
            }
        }
        internal val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS article_sources (
                        articleId TEXT NOT NULL,
                        sourceId TEXT NOT NULL,
                        observedAt INTEGER NOT NULL,
                        PRIMARY KEY(articleId, sourceId),
                        FOREIGN KEY(articleId) REFERENCES news_articles(id) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS index_article_sources_sourceId ON article_sources(sourceId)")
                db.execSQL("""
                    INSERT OR IGNORE INTO article_sources(articleId, sourceId, observedAt)
                    SELECT id, sourceId, fetchedAt FROM news_articles WHERE sourceId IS NOT NULL AND trim(sourceId) <> ''
                """.trimIndent())
            }
        }
        internal val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE news_sources ADD COLUMN failureCount INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE news_sources ADD COLUMN nextRetryEpochMs INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE news_sources ADD COLUMN lastError TEXT")
            }
        }
        @Volatile private var instance: ClubNewsDatabase? = null
        fun getInstance(context: Context): ClubNewsDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, ClubNewsDatabase::class.java, "club_news.db")
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10)
                .addCallback(SeedCallback()).build().also { instance = it }
        }
    }

    private class SeedCallback : Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) { super.onCreate(db); db.execSQL("INSERT INTO app_settings (id) VALUES (1)") }
        override fun onOpen(db: SupportSQLiteDatabase) {
            super.onOpen(db)
            db.beginTransaction()
            try {
                db.execSQL("DELETE FROM news_sources WHERE rtrim(rssUrl, '/') = 'https://pox.globo.com/rss/ge'")
                // O Google Notícias não informa a foto nem o endereço da matéria: foi trocado por sites diretos.
                db.execSQL("DELETE FROM news_articles WHERE sourceId = 'google-vasco' OR url LIKE 'https://news.google.com/%'")
                db.execSQL("DELETE FROM news_sources WHERE id = 'google-vasco'")
                DefaultSources.all.forEach { s ->
                    db.execSQL("INSERT OR IGNORE INTO news_sources (id, name, rssUrl, tier, enabled) VALUES (?, ?, ?, ?, 1)",
                        arrayOf(s.id, s.name, s.rssUrl, s.tier.name))
                    db.execSQL("UPDATE news_sources SET name = ?, tier = ? WHERE id = ?", arrayOf(s.name, s.tier.name, s.id))
                }
                db.execSQL("UPDATE news_sources SET rssUrl = ? WHERE id = 'ge-vasco'",
                    arrayOf(DefaultSources.all.first { it.id == "ge-vasco" }.rssUrl))
                db.execSQL("UPDATE news_articles SET sourceTier = 'TIER_1' WHERE sourceId = 'ge-vasco'")
                db.execSQL("UPDATE app_settings SET mutedKeywords = ? WHERE id = 1", arrayOf("[\"bet\",\"betano\",\"apostas\",\"cassino\"]"))
                cleanArticles(db); seedMatches(db)
                db.execSQL("DELETE FROM news_articles WHERE publishedAt < ?", arrayOf(System.currentTimeMillis() - 14L * 24 * 60 * 60 * 1000))
                db.setTransactionSuccessful()
            } finally { db.endTransaction() }
        }
        private fun cleanArticles(db: SupportSQLiteDatabase) {
            val remove = mutableListOf<String>(); val muted = MutedKeywordsFilter()
            db.query("SELECT id, title, summary, sourceTier, sourceId FROM news_articles").use { c ->
                while (c.moveToNext()) {
                    val tier = runCatching { SourceTier.valueOf(c.getString(3)) }.getOrDefault(SourceTier.TIER_3)
                    if (!SourcePolicy.accepts(c.getString(4), c.getString(1), c.getString(2), tier) ||
                        muted.isBlocked(c.getString(1), c.getString(2), DefaultMutedKeywords.all)) remove.add(c.getString(0))
                }
            }
            remove.forEach { db.execSQL("DELETE FROM news_articles WHERE id = ?", arrayOf(it)) }
            data class Row(val id: String, val url: String, val read: Int, val dismissed: Int)
            val groups = linkedMapOf<String, MutableList<Row>>()
            db.query("SELECT id, url, isRead, isDismissed FROM news_articles ORDER BY isRead DESC, publishedAt DESC, id").use { c ->
                while (c.moveToNext()) {
                    val row = Row(c.getString(0), c.getString(1), c.getInt(2), c.getInt(3))
                    groups.getOrPut(ShareFormatter.normalizeUrl(row.url)) { mutableListOf() }.add(row)
                }
            }
            groups.forEach { (url, rows) ->
                val keep = rows.first()
                rows.drop(1).forEach { db.execSQL("DELETE FROM news_articles WHERE id = ?", arrayOf(it.id)) }
                db.execSQL("UPDATE news_articles SET normalizedUrl = ?, isRead = ?, isDismissed = ? WHERE id = ?",
                    arrayOf(url, rows.maxOf { it.read }, rows.minOf { it.dismissed }, keep.id))
            }
        }
        private fun seedMatches(db: SupportSQLiteDatabase) {
            val existing = mutableSetOf<String>()
            db.query("SELECT id FROM match_events").use { c -> while (c.moveToNext()) existing.add(c.getString(0)) }
            DefaultMatches.all.filter { it.id in existing && it.competition.startsWith("Carioca") }.forEach {
                db.execSQL("UPDATE match_events SET venue = ? WHERE id = ?", arrayOf(it.venue, it.id))
            }
            DefaultMatches.missing(existing).forEach { m ->
                db.execSQL("INSERT OR IGNORE INTO match_events (id, opponent, competition, kickoffEpochMs, estimatedEndEpochMs, broadcastChannel, venue, scoreSummary, notifiedPreMatch, updatedAt, isHome) VALUES (?, ?, ?, ?, ?, ?, ?, ?, 0, ?, ?)",
                    arrayOf(m.id, m.opponent, m.competition, m.kickoffEpochMs, m.estimatedEndEpochMs, m.broadcastChannel, m.venue, m.scoreSummary, m.updatedAt, if (m.isHome) 1 else 0))
            }
        }
    }
}
