package br.com.crvg.newsapp.data.local

import br.com.crvg.newsapp.data.local.entity.AppSettingsEntity
import br.com.crvg.newsapp.data.local.entity.MatchEventEntity
import br.com.crvg.newsapp.data.local.entity.NewsArticleEntity
import br.com.crvg.newsapp.data.local.entity.NewsSourceEntity
import br.com.crvg.newsapp.domain.model.AppSettings
import br.com.crvg.newsapp.domain.model.MatchEvent
import br.com.crvg.newsapp.domain.model.NewsArticle
import br.com.crvg.newsapp.domain.model.NewsSource

fun NewsArticleEntity.toDomain() = NewsArticle(
    id, title, normalizedTitle, summary, fullContent, fullContentFetchedAt,
    url, normalizedUrl, imageUrl, sourceId, sourceName, sourceTier, category,
    reliability, clickbaitScore, publishedAt, fetchedAt, isRead, isFavorite, isDismissed
)

fun NewsArticle.toEntity() = NewsArticleEntity(
    id, title, normalizedTitle, summary, fullContent, fullContentFetchedAt,
    url, normalizedUrl, imageUrl, sourceId, sourceName, sourceTier, category,
    reliability, clickbaitScore, publishedAt, fetchedAt, isRead, isFavorite, isDismissed
)

fun NewsSourceEntity.toDomain() = NewsSource(id, name, rssUrl, tier, enabled, lastFetchEpochMs, lastFetchOk)
fun NewsSource.toEntity() = NewsSourceEntity(id, name, rssUrl, tier, enabled, lastFetchEpochMs, lastFetchOk)

fun MatchEventEntity.toDomain() = MatchEvent(
    id, opponent, competition, kickoffEpochMs, estimatedEndEpochMs,
    broadcastChannel, venue, scoreSummary, notifiedPreMatch, updatedAt, isHome
)

fun MatchEvent.toEntity() = MatchEventEntity(
    id, opponent, competition, kickoffEpochMs, estimatedEndEpochMs,
    broadcastChannel, venue, scoreSummary, notifiedPreMatch, updatedAt, isHome
)

fun AppSettingsEntity.toDomain() = AppSettings(
    id, quietHoursEnabled, quietStartMinute, quietEndMinute, syncMode, lastSyncEpochMs,
    lastSyncStatus, lastSyncError, notifyCategories, mutedKeywords, themePreset
)

fun AppSettings.toEntity() = AppSettingsEntity(
    id, quietHoursEnabled, quietStartMinute, quietEndMinute, syncMode, lastSyncEpochMs,
    lastSyncStatus, lastSyncError, notifyCategories, mutedKeywords, themePreset
)
