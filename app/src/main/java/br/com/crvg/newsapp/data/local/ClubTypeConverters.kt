package br.com.crvg.newsapp.data.local

import androidx.room.TypeConverter
import br.com.crvg.newsapp.domain.model.NewsCategory
import br.com.crvg.newsapp.domain.model.ReliabilityBadge
import br.com.crvg.newsapp.domain.model.SourceTier
import br.com.crvg.newsapp.domain.model.SyncMode
import br.com.crvg.newsapp.domain.model.SyncStatus
import br.com.crvg.newsapp.domain.model.ThemePreset
import org.json.JSONArray
import org.json.JSONException

class ClubTypeConverters {
    @TypeConverter fun categoryToString(value: NewsCategory): String = value.name
    @TypeConverter fun stringToCategory(value: String): NewsCategory = NewsCategory.valueOf(value)
    @TypeConverter fun tierToString(value: SourceTier): String = value.name
    @TypeConverter fun stringToTier(value: String): SourceTier = SourceTier.valueOf(value)
    @TypeConverter fun badgeToString(value: ReliabilityBadge): String = value.name
    @TypeConverter fun stringToBadge(value: String): ReliabilityBadge = ReliabilityBadge.valueOf(value)
    @TypeConverter fun modeToString(value: SyncMode): String = value.name
    @TypeConverter fun stringToMode(value: String): SyncMode = SyncMode.valueOf(value)
    @TypeConverter fun statusToString(value: SyncStatus): String = value.name
    @TypeConverter fun stringToStatus(value: String): SyncStatus = SyncStatus.valueOf(value)
    @TypeConverter fun presetToString(value: ThemePreset): String = value.name
    @TypeConverter fun stringToPreset(value: String): ThemePreset = ThemePreset.valueOf(value)

    @TypeConverter
    @JvmSuppressWildcards
    fun categoriesToString(value: Set<NewsCategory>): String =
        JSONArray(value.sortedBy { it.ordinal }.map { it.name }).toString()

    @TypeConverter
    fun stringToCategories(value: String): Set<NewsCategory> = try {
        val array = JSONArray(value)
        (0 until array.length()).mapNotNull { index ->
            NewsCategory.entries.firstOrNull { it.name == array.optString(index) }
        }.toSet()
    } catch (_: JSONException) {
        setOf(NewsCategory.PROFISSIONAL)
    }

    @TypeConverter
    fun keywordsToString(value: List<String>): String = JSONArray(value).toString()

    @TypeConverter
    fun stringToKeywords(value: String): List<String> = try {
        val array = JSONArray(value)
        (0 until array.length()).mapNotNull { index -> array.optString(index).takeIf { it.isNotBlank() } }
    } catch (_: JSONException) {
        emptyList()
    }
}
