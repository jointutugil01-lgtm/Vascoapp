package br.com.crvg.newsapp.data.repository

import android.content.Context
import android.util.Log
import br.com.crvg.newsapp.BuildConfig
import br.com.crvg.newsapp.data.remote.readAtMost
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

/** Versão publicada no GitHub mais nova que a instalada, com o endereço direto do APK. */
data class AppUpdate(val version: String, val url: String)

class UpdateRepository(
    context: Context,
    private val client: OkHttpClient,
    private val installed: String = BuildConfig.VERSION_NAME,
    private val url: String = LATEST_URL
) {
    private val preferences = context.getSharedPreferences("app_update", Context.MODE_PRIVATE)
    private val _available = MutableStateFlow(saved())
    val available: StateFlow<AppUpdate?> = _available.asStateFlow()

    private val _dismissed = MutableStateFlow(preferences.getString("dismissed", null))
    /** A que ainda merece a faixa no topo das notícias. */
    val banner: Flow<AppUpdate?> = combine(_available, _dismissed) { update, dismissed -> update?.takeIf { it.version != dismissed } }

    /** Consulta no máximo duas vezes por dia. Sem internet, vale o que já se sabia. */
    suspend fun check(now: Long = System.currentTimeMillis()) = withContext(Dispatchers.IO) {
        if (now - preferences.getLong("checkedAt", 0) in 0 until INTERVAL_MS) return@withContext
        try {
            val request = Request.Builder().url(url).header("Accept", "application/vnd.github+json").build()
            val latest = client.newCall(request).execute().use { response ->
                when {
                    response.code == 404 -> null // Nenhuma versão publicada ainda.
                    !response.isSuccessful -> throw IOException("HTTP ${response.code}")
                    else -> parse(response.body!!.readAtMost().toString(Charsets.UTF_8))
                }
            }
            preferences.edit().putLong("checkedAt", now).putString("version", latest?.version).putString("url", latest?.url).apply()
            _available.value = saved()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("UpdateRepository", "Versão nova não consultada", e)
        }
    }

    /** "Agora não": só volta a aparecer quando sair outra versão. Em Ajustes ela continua disponível. */
    fun dismiss(update: AppUpdate) {
        preferences.edit().putString("dismissed", update.version).apply()
        _dismissed.value = update.version
    }

    private fun saved(): AppUpdate? {
        val version = preferences.getString("version", null) ?: return null
        val url = preferences.getString("url", null) ?: return null
        return AppUpdate(version, url).takeIf { isNewer(version, installed) }
    }

    companion object {
        private const val REPOSITORY = "jointutugil01-lgtm/Vascoapp"
        private const val LATEST_URL = "https://api.github.com/repos/$REPOSITORY/releases/latest"
        private val INTERVAL_MS = TimeUnit.HOURS.toMillis(12)

        internal fun parse(json: String): AppUpdate? {
            val release = JSONObject(json)
            val assets = release.getJSONArray("assets")
            // Só aceita um APK publicado neste repositório.
            val url = (0 until assets.length()).map { assets.getJSONObject(it).getString("browser_download_url") }
                .firstOrNull { it.startsWith("https://github.com/$REPOSITORY/releases/download/") && it.endsWith(".apk") }
            return url?.let { AppUpdate(release.getString("tag_name").removePrefix("v"), it) }
        }

        internal fun isNewer(candidate: String, installed: String): Boolean {
            fun parts(version: String) = version.split('.').map { it.toIntOrNull() ?: 0 }
            val a = parts(candidate); val b = parts(installed)
            return (0 until maxOf(a.size, b.size)).map { a.getOrElse(it) { 0 }.compareTo(b.getOrElse(it) { 0 }) }.firstOrNull { it != 0 } == 1
        }
    }
}
