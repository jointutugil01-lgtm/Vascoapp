ROLE: Senior Android Engineer (Kotlin/Compose)
TASK: Build local-first Android APK v1 (MVP) — exclusive Club de Regatas Vasco da Gama news & match-alert app.
PROTOCOL: Deliver strictly Sprint-by-Sprint. Start with SPRINT 1 ONLY. Output COMPLETE, compilable files with exact relative paths. NO ellipsis, NO "// rest of code", NO unrequested features. Halt after Sprint 1 for Tech Lead review.

CONSTRAINTS:
  app_name: "Provisional codename ONLY. Define display name exclusively in res/values/strings.xml (app_name). NEVER hardcode app name in UI, notifications, or themes."
  package_root: "br.com.crvg.newsapp"
  naming: "Use neutral domain names (ClubNewsDatabase, SyncWorker, AppTheme) for effortless rebranding."
  sdk: { min: 26, target: 35, compile: 35, jvm: 17 }
  timezone: "America/Sao_Paulo"
  architecture: "Single-module Clean MVVM: data/ (local, remote, repo), domain/ (model, filter, usecase, stub), worker/, ui/ (theme, components, screen, vm), di/ (manual AppContainer)."
  ai_policy: "ZERO AI/LLM calls in v1. Stub ONLY domain/stub/ArticleSummarizer.kt (suspend fun summarize(text: String): Result<String>) returning Result.failure(UnsupportedOperationException)."
  backend: "ZERO backend/servers. 100% on-device execution so APK can be sideloaded independently on multiple Android devices with zero shared cost/credentials."
  concurrency: "Dispatchers.IO for network/DB/Jsoup; Dispatchers.Default for regex/dedup/scoring. Strict main-safety. Expose UI state via StateFlow<UiState>."

DEPENDENCIES (Version Catalog libs.versions.toml):
  - Kotlin + KSP (Room compiler) + Coroutines Android
  - Jetpack Compose BOM + Material 3 + Navigation Compose + Lifecycle ViewModel/Runtime Compose
  - Room (runtime, ktx, compiler via KSP)
  - WorkManager KTX
  - OkHttp (timeouts: connect 15s, read 20s)
  - Jsoup (XML RSS parsing + HTML readability stripping)
  - Core KTX + Desugaring (if needed for java.time consistency)

DOMAIN_ENUMS:
  NewsCategory (priority: Int):
    - PROFISSIONAL (priority=3) # men's first team, lineup, matches, transfers, injuries
    - BASE         (priority=2) # Sub-20, Sub-17, youth
    - FEMININO     (priority=2) # women's team
    - FUTSAL       (priority=1)
    - AREIA        (priority=1) # beach soccer
    - OUTRAS       (priority=1) # olympic/other sports
  SourceTier: [TIER_1, TIER_2, TIER_3]
  ReliabilityBadge: [CONFIRMADO, SETORISTA, RUMOR]
  SyncMode: [NORMAL, PRE_MATCH, POST_MATCH]

ANTI_CLICKBAIT_AND_FILTER (domain/filter/):
  - StrictClubFilter: reject items lacking normalized "vasco" / "crvg" / "cruzmaltin" / "gigante da colina" tokens in title+summary.
  - CategoryClassifier: deterministic keyword scoring using accent-stripped lowercase text; tie-break by highest priority, default PROFISSIONAL.
  - AntiClickbaitFilter: compute clickbaitScore: Int (0..100) from:
      * uppercase ratio in title > 0.45 (+30)
      * exclamation count >= 2 (+20)
      * bait phrases ("bomba", "urgente", "veja quem", "nao vai acreditar", "parou a internet", "enlouqueceu", "chocou") (+25 each, capped)
      * clickbaitScore >= 50 -> flag as high clickbait
  - Deduplication: normalize URL (strip utm_*, fbclid, trailing slash) + Jaccard token similarity on normalized titles >= 0.72.
  - ReliabilityResolver:
      * CONFIRMADO if SourceTier == TIER_1 OR >= 2 distinct sources matched normalized event
      * SETORISTA if SourceTier == TIER_2 isolated (and clickbaitScore < 50)
      * RUMOR otherwise (TIER_3 isolated OR clickbaitScore >= 50)

DATA_LAYER (data/local/):
  RAM_Cache: android.util.LruCache<String, List<NewsArticle>>(maxSize = 12) # keyed by category filter/tab; invalidated on DB write.
  Room_Database: ClubNewsDatabase (version=1, exportSchema=false)
    Tables:
      news_articles:
        id: String PK (SHA-256 of normalizedUrl)
        title: String
        normalizedTitle: String (indexed)
        summary: String
        fullContent: String? # stripped plain text/paragraphs for offline reader
        fullContentFetchedAt: Long?
        url: String
        normalizedUrl: String (unique index)
        imageUrl: String?
        sourceId: String (FK -> news_sources.id, onDelete=SET_NULL or string snapshot)
        sourceName: String
        sourceTier: SourceTier
        category: NewsCategory (indexed)
        reliability: ReliabilityBadge
        clickbaitScore: Int
        publishedAt: Long (indexed)
        fetchedAt: Long
        isRead: Boolean (default false, indexed)
        isFavorite: Boolean (default false, indexed)
        isDismissed: Boolean (default false, indexed) # v2 hook, hidden from default queries
      match_events:
        id: String PK
        opponent: String
        competition: String
        kickoffEpochMs: Long (indexed)
        estimatedEndEpochMs: Long # kickoff + 125 min default
        broadcastChannel: String? # UI fallback: "Transmissão não confirmada"
        venue: String?
        scoreSummary: String? # retained if match finished
        notifiedPreMatch: Boolean (default false)
        updatedAt: Long
      news_sources:
        id: String PK
        name: String
        rssUrl: String (unique index)
        tier: SourceTier
        enabled: Boolean (default true)
        # Seed defaults: editable Vasco Google News RSS + generic major Brazilian sports RSS feeds.
      app_settings:
        id: Int PK (singleton = 1)
        quietHoursEnabled: Boolean (default true)
        quietStartMinute: Int (default 1380) # 23:00
        quietEndMinute: Int (default 420)    # 07:00
        syncMode: SyncMode (default NORMAL)
        lastSyncEpochMs: Long (default 0)

  Retention_TTL (CleanupWorker, PeriodicWorkRequest 24h):
    - SET fullContent = NULL, fullContentFetchedAt = NULL WHERE fullContentFetchedAt < now - 48h AND isFavorite = 0
    - DELETE FROM news_articles WHERE publishedAt < now - 7d AND isFavorite = 0
    - DELETE FROM match_events WHERE estimatedEndEpochMs < now - 3d AND scoreSummary IS NULL
    - Preserve: news_sources, app_settings, isFavorite = 1 articles, finished scoreSummary rows.
    - Execute PRAGMA incremental_vacuum / VACUUM safely.

NETWORK_AND_OFFLINE_READER (data/remote/ — Sprint 2):
  - RssFetcher: OkHttp GET + Jsoup XML parser supporting RSS 2.0 (<item>) and Atom (<entry>). Fail gracefully per source (one broken feed MUST NOT abort batch).
  - OfflineReaderExtractor: OkHttp GET + Jsoup HTML parser stripping [script, style, nav, footer, aside, iframe, form, noscript, .ads, .advertisement, .share, .comments]. Extract <article> or largest text <p> container; cap saved text at 25_000 chars. Gracefully keep RSS summary if paywalled/blocked/403.

ADAPTIVE_SYNC_AND_NOTIFICATIONS (worker/ — Sprint 2):
  - Use chained OneTimeWorkRequest (UniqueWorkPolicy.REPLACE) for precise intervals (avoids Android PeriodicWorkRequest 15m floor drift):
      * PRE_MATCH (now in [kickoff - 60m, kickoff]): reschedule in 15 min (or 10 min if battery >= 20% and not charging constraint violated).
      * POST_MATCH (now in [estimatedEnd, estimatedEnd + 120m]): reschedule in 30 min.
      * NORMAL (otherwise): reschedule in 120 min.
  - QuietHoursPolicy: pure domain function handling midnight wrap-around (e.g., 23:00 -> 07:00) in America/Sao_Paulo.
  - NotificationHelper: Android 13+ POST_NOTIFICATIONS safe check; channels: [match_alerts (HIGH), news_alerts (DEFAULT)]. Respect QuietHoursPolicy strictly (suppress alert sound/posting during quiet hours). Match notification payload: opponent, kickoff time (HH:mm BRT), competition, broadcastChannel or "Transmissão não confirmada".

UI_DESIGN_SYSTEM (ui/ — Sprint 3):
  Palette (strict Dark Mode, Vasco + iOS-inspired minimalism):
    background:     #0A0A0C
    surface:        #16161A
    border:         #26262C
    textPrimary:    #F5F5F7
    textSecondary:  #98989F
    accentPrimary:  #C8102E # Cruz de Malta red
    badgeConfirmed: #30D158
    badgeRumor:     #FF9F0A
  Geometry:
    cardCorner: 22.dp, pillCorner: 50%, hairBorder: 1.dp (#26262C), generous padding (16.dp–20.dp).
  Screens:
    - HomeScreen: Dynamic horizontal category pills (display unread counts; visually dim/collapse empty categories) + clean news cards with reliability badges & source name. NO chatbot UI.
    - ReaderScreen: clean offline typography view + "Open Original" external intent fallback.
    - MatchesScreen: upcoming matches + recent score summaries.
    - SettingsSourcesScreen: CRUD for RSS sources (add/edit/delete/toggle/tier) + quiet hours start/end pickers + manual "Sync Now" + manual "Clear Cache".
  Interactions:
    - Active v1: tap article -> atomically set isRead=true -> navigate to ReaderScreen. Read articles automatically sink in the feed.
    - Inactive v2 hooks (implemented in DAO/Repo/ViewModel ONLY, NOT wired to gestures/UI):
        * dismissNews(articleId: String)
        * getUnreadSince(epochMs: Long): Flow<List<NewsArticle>>
        * ArticleSummarizer stub

SPRINT_PLAN:
  Sprint 1 (NOW): Gradle setup (settings.gradle.kts, build.gradle.kts, app/build.gradle.kts, gradle/libs.versions.toml), AndroidManifest.xml, res/values/strings.xml, domain/ models+enums+filters+classifier+dedup+reliability+QuietHoursPolicy+ArticleSummarizer stub, data/local/ Room entities+DAOs+ClubNewsDatabase+FeedMemoryCache (LruCache).
  Sprint 2 (NEXT): RssFetcher, OfflineReaderExtractor, Repositories, AppContainer, AdaptiveSyncScheduler, SyncWorker, CleanupWorker, NotificationHelper.
  Sprint 3 (FINAL): Theme, MainViewModel, Compose screens + navigation, APK build checklist.

START SPRINT 1 NOW.
WORKFLOW_GITHUB:
  repo_isolation: "Use ONLY the newly connected GitHub repo for this project. Do NOT touch any other repository or folder."
  source_of_truth: "On first commit, save this specification verbatim as `SPEC.md` and create a concise `README.md` + Android `.gitignore` (exclude `local.properties`, `*.jks`, `*.keystore`, `.env`, `build/`, `.gradle/`). Always read `SPEC.md` before starting any task."
  branching: "Use one branch per sprint (`feat/sprint-1-core`, `feat/sprint-2-sync`, `feat/sprint-3-ui`). Open a PR or keep `main` untouched until Tech Lead review approves."
  commits: "Atomic conventional commits (`feat:`, `fix:`, `chore:`). Commit complete files directly to the repo instead of dumping full code walls in chat."
  handoff_format: "After pushing each sprint, reply in chat ONLY with: (1) branch/commit URL or hash, (2) list of created/modified files, (3) any build assumptions or unresolved warnings."
SPRINT_2_APPROVED_DELTA:
  - No JSON source import/export, home-screen match widget, manual read/favorite filters or favorite UI workflows.
  - Retain isFavorite internally for TTL protection when set.
  - AppSettings adds notifyCategories (default PROFISSIONAL), mutedKeywords, lastSyncStatus, lastSyncError and themePreset (DARK_HOME).
  - SyncStatus: IDLE, SUCCESS, PARTIAL, FAILED. ThemePreset: DARK_HOME, LIGHT_AWAY, THIRD_KIT.
  - NewsSource records lastFetchEpochMs and lastFetchOk.
  - Filter muted keywords before persistence and notification. Match notifications remain enabled outside quiet hours.
  - ShareFormatter strips tracking parameters and formats title and normalized URL on separate lines.
  - Default feed order: isRead ascending, category priority descending, publishedAt descending.
  - Room remains version 1 for unreleased development. Clear old development app data before installing this schema; released databases require a migration.
  - Sync uses alternating unique work lanes to avoid replacing the currently running worker. PRE_MATCH uses 10 minutes when charging with battery at least 20%, otherwise 15 minutes.
  - Gradle wrapper is absent. Use installed Gradle 8.9 until an authentic wrapper is generated.

COMMIT_POLICY:
  language: "Portuguese (PT-BR) for all commit messages."
  frequency: "One consolidated commit per sprint, maximum two when a hotfix is strictly required. No per-file commits."
  persist: "Apply this rule to subsequent sprints."
