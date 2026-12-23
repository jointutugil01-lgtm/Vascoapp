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

SPRINT_3_ALPHA_1:
  - In-app next-match card, news reader, three navigation tabs, settings and local match entry.
  - Match alerts are scheduled locally for manually entered fixtures without requiring a network connection.
  - No favorite workflows, manual read filters, home-screen widgets, source export/import or AI UI.
  - Theme presets are rendered from ClubColorPalettes.kt.
  - Treat feat/sprint-3-ui as alpha-1 pending Majesty and Tech Lead review and real-device QA. Do not merge into main.

PATCH_SOURCE:
  - All default seed feeds live exclusively in data/local/DefaultSources.kt.
  - Update that file for a fast single-commit source patch. Keep other code free of default feed URLs.

## V2_BACKLOG (Beta)

```yaml
APPENDIX_V2_ROADMAP_AND_GATE:
  rule: "DO NOT implement V2_BACKLOG items in Sprint 3. Keep Sprint 3 strictly focused on delivering a clean, compilable `alpha-1`. Record the roadmap below verbatim inside `SPEC.md` under `## V2_BACKLOG (Beta)` for future sprints."
  V2_BACKLOG:
    approved_beta:
      - "PLAYER_WATCHLIST_RADAR (Crias & Monitorados): event-triggered player rules (e.g., Rayan Vitor -> HIGH_EVENT only: gol/assistencia/lesao/convocacao/transferencia; Verreth -> IMPORTANT_ONLY). Ignore routine 'vai jogar hoje' filler. Decouple from StrictClubFilter."
      - "TRANSFER_WINDOW_TRACKER (Termometro da Janela): group transfer rumors by player with stages [SONDAGEM, PROPOSTA, AVANCADO, FECHADO, MELOU] weighted by SourceTier."
      - "MATCHDAY_MODE: countdown header (`Falta HHh MMm`) + grouped pre-match lineup & post-match blocks."
      - "COMPETITION_STANDING_SLICE: compact visual standing snapshot for Vasco (position, points, last 5, objective gap) across ALL competitions Vasco plays (not limited to Brasileirao)."
      - "PRESS_CONFERENCE_DIGEST: dedicated filter/tab separating coach & player press conference quotes from match reports."
      - "DECISIVE_DAY_PROMOTER: temporarily boost BASE (Sub-20/Sub-17), FEMININO, FUTSAL, or AREIA to top prominence on finals or classics."
      - "KIT_THEME_COLLECTION: keep seasonal palettes appendable in `ClubColorPalettes.kt` (build a collectible theme gallery rather than overwriting old kits)."
    secondary_or_optional:
      - "ANTI_SPOILER_MODE (V2 low priority): toggle hiding final scores/results from headlines and notifications until dismissed."
      - "ON_THIS_DAY_OFFLINE ('Neste dia na Colina' — optional/favorite maybe): tiny offline table of historic Vasco dates displayed discreetly on matching days."
  PERMANENTLY_EXCLUDED:
    - "TICKET_RADAR / socio / bilheteria alerts (REJECTED)."
  POST_SPRINT_REVIEW: "Tag/treat `feat/sprint-3-ui` as `alpha-1`. Do NOT merge into `main` and do NOT assume completion. Halt after push for Majesty + Tech Lead brainstorm and real-device QA."
```

## V1.5.1 — QA e interface do consumidor

- Base de interface v1.5 incorporada à branch de correção. Nome do aplicativo sempre obtido de R.string.app_name.
- Notícias, Jogos e Ajustes usam navegação por páginas e barra flutuante. O conteúdo rolável reserva espaço inferior para a barra e a área de navegação.
- Ajustes contém apenas aparência, notificações por categoria e horário silencioso. Jogos não oferece cadastro, edição ou exclusão manual.
- O gesto de dispensar exige pressão longa de 500 ms e arrasto horizontal para a direita. O fundo só aparece após o limiar de arrasto. A ação pode ser desfeita pelo aviso.
- O feed suporta atualização por gesto. URLs são normalizadas sem parâmetros de rastreamento e com a consulta ordenada. Manchetes do Google têm o sufixo do veículo separado.
- O filtro exige menção ao Vasco no título, com resumo permitido apenas para fontes TIER_1. As palavras bet, betano, apostas e cassino são bloqueadas silenciosamente.
- A fonte genérica ge é removida, ge Vasco passa a TIER_1 e Google permanece TIER_3. A abertura do banco limpa artigos inválidos e jogos manuais, preservando os jogos semeados.
- DefaultMatches contém as seis partidas do Carioca 2027 e o resultado de 2026 fornecidos na especificação. A semeadura é idempotente por adversário normalizado e horário. O próximo jogo é o primeiro com horário maior ou igual ao atual. Resultados mostram os cinco jogos anteriores mais recentes.
- Escudos fixos de 46.dp seguem mandante × visitante, sem rótulos de mando ou faixa sob a sigla. Metadados disponíveis aparecem em uma linha. A transmissão pode ser extraída de notícias relacionadas ao jogo.
- Room versão 3 preserva a migração da versão 1 para 2 e aplica a limpeza e semeadura na abertura. APK 1.5.1, versionCode 2.
- Sem testes de imagem ou ferramentas de captura visual. GitHub Actions executa testes unitários e publica somente app-debug-apk por 7 dias.

## V1.5.2 — acabamento visual e jogos

- APK 1.5.2, versionCode 3. A inicialização usa a tela de abertura do Android e um tema sem barra de ações nativa. O conteúdo Compose respeita a barra de status.
- O destaque mostra o cronômetro em segundos enquanto está visível na página Notícias e a atividade está ativa. Exibe AO VIVO durante as duas horas seguintes ao início.
- Os locais do Carioca 2027 seguem os dados fornecidos na especificação. Os locais marcados como previstos ou a definir permanecem identificados assim. A migração Room 3→4 atualiza os locais das partidas semeadas, preservando os demais campos.
- A cruz usa um VectorDrawable. Os adversários têm siglas e cores próprias e as notícias sem imagem usam siglas dos veículos. As imagens usam transição suave.
- Haze 1.1.1 fornece o efeito da barra inferior, mantendo compatibilidade com a versão do Kotlin e do Compose do projeto. Ícones vetoriais distinguem navegação, categorias, metadados e compartilhamento.
- O compartilhamento remove parâmetros de rastreamento e sufixos reconhecidos do veículo. A leitura mostra o progresso e oferece abertura no navegador. Há retorno tátil nas interações previstas.
- Testes unitários cobrem o cronômetro. O fluxo de integração executa os testes e publica somente app-debug-apk. Não há Roborazzi, Robolectric ou artefatos de capturas.
