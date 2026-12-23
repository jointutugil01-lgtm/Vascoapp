package br.com.crvg.newsapp.data.local

import androidx.room.TypeConverter
import br.com.crvg.newsapp.domain.model.NewsCategory
import br.com.crvg.newsapp.domain.model.ReliabilityBadge
import br.com.crvg.newsapp.domain.model.SourceTier
import br.com.crvg.newsapp.domain.model.SyncMode

class ClubTypeConverters {
    @TypeConverter fun categoryToString(value: NewsCategory): String = value.name
    @TypeConverter fun stringToCategory(value: String): NewsCategory = NewsCategory.valueOf(value)
    @TypeConverter fun tierToString(value: SourceTier): String = value.name
    @TypeConverter fun stringToTier(value: String): SourceTier = SourceTier.valueOf(value)
    @TypeConverter fun badgeToString(value: ReliabilityBadge): String = value.name
    @TypeConverter fun stringToBadge(value: String): ReliabilityBadge = ReliabilityBadge.valueOf(value)
    @TypeConverter fun modeToString(value: SyncMode): String = value.name
    @TypeConverter fun stringToMode(value: String): SyncMode = SyncMode.valueOf(value)
}
