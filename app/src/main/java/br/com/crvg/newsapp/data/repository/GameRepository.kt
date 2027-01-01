package br.com.crvg.newsapp.data.repository

import android.content.Context
import android.util.Log
import br.com.crvg.newsapp.data.local.CompetitionTable
import br.com.crvg.newsapp.data.local.GameFile
import br.com.crvg.newsapp.data.local.KnockoutPath
import br.com.crvg.newsapp.domain.util.ClubWikiTitles
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.CacheControl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException

/**
 * Jogos e classificação vindos de dados/jogos.json, na branch main do GitHub. O APK traz uma cópia para a
 * primeira abertura, e a última baixada fica guardada para uso sem internet. Vale sempre a mais recente.
 */
class GameRepository(
    context: Context,
    private val matches: MatchRepository,
    private val client: OkHttpClient,
    private val url: String = RAW_URL
) {
    private val assets = context.assets
    private val saved = File(context.filesDir, GameFile.NAME)
    private val mutex = Mutex()
    private var current: GameFile? = null
    private val _tables = MutableStateFlow<List<CompetitionTable>>(emptyList())
    val tables: StateFlow<List<CompetitionTable>> = _tables.asStateFlow()
    private val _paths = MutableStateFlow<List<KnockoutPath>>(emptyList())
    val paths: StateFlow<List<KnockoutPath>> = _paths.asStateFlow()

    suspend fun load() = withContext(Dispatchers.IO) { mutex.withLock { loadLocal() } }

    /** Baixa o arquivo. Sem internet ou com arquivo inválido, mantém o que já estava valendo. */
    suspend fun refresh(): Boolean = withContext(Dispatchers.IO) {
        mutex.withLock {
            loadLocal()
            try {
                val text = download()
                val remote = GameFile.parse(text)
                if (remote.updatedAt < (current?.updatedAt ?: Long.MIN_VALUE)) return@withLock false
                apply(remote)
                val partial = File(saved.path + ".tmp")
                partial.writeText(text)
                if (!partial.renameTo(saved)) throw IOException("Não foi possível guardar os jogos")
                true
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Jogos não atualizados", e)
                false
            }
        }
    }

    private suspend fun loadLocal() {
        if (current != null) return
        val embedded = GameFile.parse(assets.open(GameFile.NAME).bufferedReader().use { it.readText() })
        val stored = if (saved.exists()) runCatching { GameFile.parse(saved.readText()) }.getOrNull() else null
        apply(if (stored != null && stored.updatedAt >= embedded.updatedAt) stored else embedded)
    }

    private suspend fun apply(file: GameFile) {
        if (file == current) return
        ClubWikiTitles.extra = file.crestPages
        matches.replaceAll(file.matches)
        current = file
        _tables.value = file.tables
        _paths.value = file.paths
    }

    private fun download(): String {
        val request = Request.Builder().url(url).cacheControl(CacheControl.FORCE_NETWORK).build()
        return client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
            response.body?.string() ?: throw IOException("Resposta vazia")
        }
    }

    companion object {
        private const val TAG = "GameRepository"
        const val RAW_URL = "https://raw.githubusercontent.com/jointutugil01-lgtm/Vascoapp/main/dados/jogos.json"
    }
}
