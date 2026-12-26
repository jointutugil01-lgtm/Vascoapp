package br.com.crvg.newsapp.data.local

import androidx.sqlite.db.SupportSQLiteDatabase
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.Proxy

class ArticleSourceMigrationTest {
    @Test fun migrationCreatesAssociationTableAndBackfillsExistingArticleSources() {
        val statements = mutableListOf<String>()
        val database = Proxy.newProxyInstance(
            SupportSQLiteDatabase::class.java.classLoader,
            arrayOf(SupportSQLiteDatabase::class.java)
        ) { _, method, args ->
            if (method.name == "execSQL") statements += args?.firstOrNull()?.toString().orEmpty()
            null
        } as SupportSQLiteDatabase

        ClubNewsDatabase.MIGRATION_8_9.migrate(database)

        assertTrue(statements.any { it.contains("CREATE TABLE IF NOT EXISTS article_sources") })
        assertTrue(statements.any { it.contains("INSERT OR IGNORE INTO article_sources") && it.contains("SELECT id, sourceId, fetchedAt") })
        assertTrue(statements.any { it.contains("index_article_sources_sourceId") })
    }
}
