package br.com.crvg.newsapp.data.local

import br.com.crvg.newsapp.data.local.entity.*
import br.com.crvg.newsapp.domain.model.*
import br.com.crvg.newsapp.domain.util.LinkCleaner

fun NewsArticleEntity.toDomain() = NewsArticle(id, title, normalizedTitle, LinkCleaner.clean(summary), fullContent?.let(LinkCleaner::clean), fullContentFetchedAt, url, normalizedUrl, imageUrl, sourceId, sourceName, sourceTier, category, reliability, clickbaitScore, publishedAt, fetchedAt, isRead, isDismissed, isVideo, sourceCount)
fun NewsArticle.toEntity() = NewsArticleEntity(id, title, normalizedTitle, summary, fullContent, fullContentFetchedAt, url, normalizedUrl, imageUrl, sourceId, sourceName, sourceTier, category, reliability, clickbaitScore, publishedAt, fetchedAt, isRead, isDismissed, isVideo, sourceCount)
fun NewsSourceEntity.toDomain() = NewsSource(id, name, rssUrl, tier, enabled, lastFetchEpochMs, lastFetchOk, failureCount, nextRetryEpochMs, lastError)
fun NewsSource.toEntity() = NewsSourceEntity(id, name, rssUrl, tier, enabled, lastFetchEpochMs, lastFetchOk, failureCount, nextRetryEpochMs, lastError)
fun MatchEventEntity.toDomain() = MatchEvent(id, opponent, competition, kickoffEpochMs, estimatedEndEpochMs, broadcastChannel, venue, scoreSummary, notifiedPreMatch, updatedAt, isHome, dateLabel = dateLabel)
fun MatchEvent.toEntity() = MatchEventEntity(id, opponent, competition, kickoffEpochMs, estimatedEndEpochMs, broadcastChannel, venue, scoreSummary, notifiedPreMatch, updatedAt, isHome, dateLabel = dateLabel)
fun AppSettingsEntity.toDomain() = AppSettings(id, quietHoursEnabled, quietStartMinute, quietEndMinute, syncMode, lastSyncEpochMs, lastSyncStatus, lastSyncError, notifyCategories, mutedKeywords, themePreset, subtleSoundsEnabled, lastNewsNotifiedAt, lastNewsNotifiedTitle, lastNewsClusterNotifiedAt, newsNotificationDayCount, newsNotificationDayKey)
fun AppSettings.toEntity() = AppSettingsEntity(id, quietHoursEnabled, quietStartMinute, quietEndMinute, syncMode, lastSyncEpochMs, lastSyncStatus, lastSyncError, notifyCategories, mutedKeywords, themePreset, subtleSoundsEnabled, lastNewsNotifiedAt, lastNewsNotifiedTitle, lastNewsClusterNotifiedAt, newsNotificationDayCount, newsNotificationDayKey)
