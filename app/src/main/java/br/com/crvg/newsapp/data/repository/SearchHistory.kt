package br.com.crvg.newsapp.data.repository

import android.content.Context

/** As últimas buscas, só neste aparelho. */
class SearchHistory(context: Context) {
    private val preferences = context.getSharedPreferences("search_history", Context.MODE_PRIVATE)
    fun all(): List<String> = preferences.getString(KEY, null).orEmpty().lines().filter { it.isNotBlank() }
    fun add(query: String): List<String> {
        val clean = query.trim().replace('\n', ' ')
        val updated = (listOf(clean) + all().filterNot { it.equals(clean, ignoreCase = true) }).take(MAX)
        preferences.edit().putString(KEY, updated.joinToString("\n")).apply()
        return updated
    }
    fun clear() = preferences.edit().clear().apply()
    private companion object { const val KEY = "recent"; const val MAX = 5 }
}
