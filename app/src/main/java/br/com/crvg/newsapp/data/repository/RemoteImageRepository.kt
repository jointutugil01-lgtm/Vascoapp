package br.com.crvg.newsapp.data.repository

import android.content.Context
import android.util.Log
import br.com.crvg.newsapp.BuildConfig
import br.com.crvg.newsapp.data.local.DefaultSources
import br.com.crvg.newsapp.domain.filter.TextNormalizer
import br.com.crvg.newsapp.domain.model.SourceProfile
import br.com.crvg.newsapp.domain.model.SourceProfiles
import br.com.crvg.newsapp.domain.util.ClubWikiTitles
import br.com.crvg.newsapp.domain.util.ProfileImageParser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Descobre e guarda o endereço da foto de perfil de cada fonte e do escudo de cada clube.
 * A imagem em si fica no cache do Coil. Uma falha mantém o último endereço conhecido.
 */
class RemoteImageRepository(context: Context, private val client: OkHttpClient) {
    private val preferences = context.getSharedPreferences("remote_images", Context.MODE_PRIVATE)
    private val locks = ConcurrentHashMap<String, Mutex>()
    private val failedAt = ConcurrentHashMap<String, Long>()

    fun profile(sourceId: String?, sourceName: String): SourceProfile {
        val rssUrl = DefaultSources.all.firstOrNull { it.id == sourceId }?.rssUrl
        val channelId = rssUrl?.toHttpUrlOrNull()?.queryParameter("channel_id")
        return SourceProfiles.of(sourceId, sourceName, channelId, preferences.getString(outletKey(sourceName), null))
    }

    fun rememberOutlets(outlets: Map<String, String>) {
        if (outlets.isEmpty()) return
        preferences.edit().apply {
            outlets.forEach { (name, url) -> if (url.startsWith("https://")) putString(outletKey(name), url) }
        }.apply()
    }

    fun cachedAvatar(profile: SourceProfile): String? = preferences.getString(avatarKey(profile), null)
    fun cachedCrest(club: String): String? = preferences.getString(crestKey(club), null)

    suspend fun avatar(profile: SourceProfile): String? {
        val page = profile.avatarPageUrl ?: return null
        return resolve(avatarKey(profile)) {
            if (profile.isYouTube) ProfileImageParser.youTubeAvatar(download(page, APP_USER_AGENT))
            else {
                val icon = try { ProfileImageParser.siteIcon(download(page), page) } catch (_: IOException) { null }
                icon ?: page.toHttpUrlOrNull()?.let { "https://www.google.com/s2/favicons?domain=${it.host}&sz=256" }
            }
        }
    }

    suspend fun crest(club: String): String? {
        val title = ClubWikiTitles.of(club) ?: return null
        return resolve(crestKey(club)) {
            val url = "https://pt.wikipedia.org/w/api.php".toHttpUrl().newBuilder()
                .addQueryParameter("action", "query").addQueryParameter("prop", "pageimages")
                .addQueryParameter("piprop", "thumbnail").addQueryParameter("pithumbsize", "240")
                .addQueryParameter("pilicense", "any").addQueryParameter("redirects", "1")
                .addQueryParameter("format", "json").addQueryParameter("formatversion", "2")
                .addQueryParameter("titles", title).build()
            JSONObject(download(url.toString(), APP_USER_AGENT)).optJSONObject("query")?.optJSONArray("pages")
                ?.optJSONObject(0)?.optJSONObject("thumbnail")?.optString("source")
                ?.substringBefore('?')?.takeIf { it.startsWith("https://") }
        }
    }

    private suspend fun resolve(key: String, load: () -> String?): String? = withContext(Dispatchers.IO) {
        locks.getOrPut(key) { Mutex() }.withLock {
            val now = System.currentTimeMillis()
            val known = preferences.getString(key, null)
            if (known != null && now - preferences.getLong("$key@", 0) < REFRESH_MS) return@withLock known
            if (now - (failedAt[key] ?: 0) < RETRY_MS) return@withLock known
            try {
                val found = load() ?: throw IOException("imagem não encontrada")
                preferences.edit().putString(key, found).putLong("$key@", now).apply()
                found
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) {
                failedAt[key] = now
                Log.w(TAG, "Sem imagem para $key: ${e.message}")
                known
            }
        }
    }

    private fun download(url: String, userAgent: String? = null): String {
        val request = Request.Builder().url(url).apply { userAgent?.let { header("User-Agent", it) } }.build()
        return client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
            val source = response.body?.source() ?: throw IOException("resposta vazia")
            source.request(MAX_PAGE_BYTES)
            source.buffer.readString(minOf(source.buffer.size, MAX_PAGE_BYTES), Charsets.UTF_8)
        }
    }

    private fun outletKey(name: String) = "outlet:" + TextNormalizer.normalize(name)
    private fun avatarKey(profile: SourceProfile) = "avatar:" + profile.key
    private fun crestKey(club: String) = "crest:" + TextNormalizer.normalize(club)

    private companion object {
        const val TAG = "RemoteImages"
        const val MAX_PAGE_BYTES = 4L * 1024 * 1024
        val REFRESH_MS = TimeUnit.DAYS.toMillis(7)
        val RETRY_MS = TimeUnit.MINUTES.toMillis(15)
        val APP_USER_AGENT = "ColinaNews/${BuildConfig.VERSION_NAME} (https://github.com/jointutugil01-lgtm/Vascoapp)"
    }
}
