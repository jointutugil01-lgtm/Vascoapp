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

    @Test fun oldVersionsUpgradeWithoutLosingData() = runBlocking {
        val name = "upgrade.db"
        ClubNewsDatabase.build(context, name).apply {
            SettingsRepository(this).setThemePreset(ThemePreset.THIRD_KIT)
            newsSourceDao().setEnabled("netvasco", false)
            close()
        }
        // Desfaz no arquivo tudo o que as versões 8 a 11 acrescentaram.
        SQLiteDatabase.openDatabase(context.getDatabasePath(name).path, null, SQLiteDatabase.OPEN_READWRITE).use { db ->
            listOf("ALTER TABLE match_events DROP COLUMN dateLabel", "ALTER TABLE news_sources DROP COLUMN failureCount",
                "ALTER TABLE news_sources DROP COLUMN nextRetryEpochMs", "ALTER TABLE news_sources DROP COLUMN lastError",
                "DROP TABLE article_sources", "ALTER TABLE news_articles DROP COLUMN sourceCount").forEach(db::execSQL)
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
