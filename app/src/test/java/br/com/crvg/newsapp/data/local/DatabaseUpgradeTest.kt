package br.com.crvg.newsapp.data.local

import android.app.Application
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import br.com.crvg.newsapp.data.repository.SettingsRepository
import br.com.crvg.newsapp.domain.model.ThemePreset
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Quem atualiza o app não pode perder ajustes nem ver o app fechar ao abrir. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class DatabaseUpgradeTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()

    private fun strings(db: SQLiteDatabase, sql: String): List<String> =
        db.rawQuery(sql, null).use { c -> generateSequence { if (c.moveToNext()) c.getString(0) else null }.toList() }

    /** O SQLite dos testes não tem DROP COLUMN: recria a tabela sem as colunas e devolve as linhas. */
    private fun removeColumns(db: SQLiteDatabase, table: String, vararg removed: String) {
        val create = strings(db, "SELECT sql FROM sqlite_master WHERE type = 'table' AND name = '$table'").single()
        val indexes = strings(db, "SELECT sql FROM sqlite_master WHERE type = 'index' AND tbl_name = '$table' AND sql IS NOT NULL")
        val kept = strings(db, "SELECT name FROM pragma_table_info('$table')").filter { it !in removed }.joinToString()
        db.execSQL("CREATE TABLE copia AS SELECT $kept FROM $table")
        db.execSQL("DROP TABLE $table")
        db.execSQL(removed.fold(create) { sql, column -> sql.replace(Regex(", `$column` [^,)]*"), "") })
        db.execSQL("INSERT INTO $table ($kept) SELECT $kept FROM copia")
        db.execSQL("DROP TABLE copia")
        indexes.forEach(db::execSQL)
    }

    @Test fun oldVersionsUpgradeWithoutLosingData() = runBlocking {
        val name = "upgrade.db"
        ClubNewsDatabase.build(context, name).apply {
            SettingsRepository(this).setThemePreset(ThemePreset.THIRD_KIT)
            newsSourceDao().setEnabled("netvasco", false)
            close()
        }
        // Desfaz no arquivo tudo o que as versões 8 a 11 acrescentaram.
        SQLiteDatabase.openDatabase(context.getDatabasePath(name).path, null, SQLiteDatabase.OPEN_READWRITE).use { db ->
            db.execSQL("DROP TABLE article_sources")
            removeColumns(db, "match_events", "dateLabel")
            removeColumns(db, "news_sources", "failureCount", "nextRetryEpochMs", "lastError")
            removeColumns(db, "news_articles", "sourceCount")
            db.version = 7
        }
        val upgraded = ClubNewsDatabase.build(context, name)
        // O Room confere todas as tabelas ao abrir e falha se alguma migração estiver incompleta.
        assertEquals(ThemePreset.THIRD_KIT, SettingsRepository(upgraded).get().themePreset)
        val enabled = upgraded.newsSourceDao().getEnabled().map { it.id }
        assertEquals(DefaultSources.all.map { it.id }.toSet() - "netvasco", enabled.toSet())
        upgraded.close()
    }
}
