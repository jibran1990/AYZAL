# AYZAL Architecture

AYZAL v0.1.0 is a multi-module Kotlin/Jetpack Compose Android application targeting phones
and Android TV from one code base, with two product flavors (`phone`, `tv`).

## 1. Design goals

1. **One provider abstraction, three ecosystems.** Nuvio add-ons, Stremio add-ons and
   CloudStream extensions are normalised into `UnifiedMedia`, `UnifiedStream`,
   `UnifiedEpisode` and `UnifiedSubtitle` (module `core`). Provider identities, URLs and
   required headers are always preserved.
2. **Isolated failures.** Every provider request is wrapped in per-provider timeouts and
   error handling; one failing provider produces an inline error on its own row/group/entry
   and never blocks the rest of the screen.
3. **No local build dependency.** No Android Studio-only features, no local AARs, no NDK.
   Everything builds through GitHub Actions (JDK 17 + Gradle 8.9 + Android SDK 35).
4. **Honesty over fake completeness.** Capabilities and limitations are derived from the
   provider's own manifest/extension status and displayed to the user. Unsupported protocol
   features (e.g. P2P streaming, `player`/`library` tracking events) are surfaced, not
   silently dropped.
5. **GPL-3.0 compliance.** Only original AYZAL branding is used; GPL-3.0 sources are
   attributed in `NOTICE.md`; the CloudStream runtime is linked as a library.

## 2. Module graph

```
app (phone/tv flavors)
 ├─ feature-home, feature-search, feature-details, feature-player,
 │  feature-library, feature-profiles, feature-settings
 │    └─ provider-manager  (engines + AyzalContainer DI)
 │         ├─ provider-api          (contracts, ProviderStatus, StreamResult)
 │         ├─ provider-stremio      (shared add-on protocol engine + Stremio adapter)
 │         ├─ provider-nuvio        (Nuvio extensions on provider-stremio)
 │         ├─ provider-cloudstream  (CloudStream runtime host + .cs3 manager)
 │         ├─ core-database         (Room + DataStore repositories)
 │         ├─ core-metadata         (Cinemeta fallback + optional TMDB)
 │         ├─ core-network          (OkHttp wrapper, shared Json)
 │         └─ core                  (unified models, stream ranking, text utilities)
 ├─ core-ui                         (theme, AYZAL logo, shared Compose components)
 ├─ core-player                     (Media3 ExoPlayer wrapper)
 └─ core-* (already listed above)
```

Dependencies flow in one direction: features → provider-manager → providers/core. Feature
modules never talk to a specific provider directly; they only use engines and repositories.

## 3. Dependency injection: `AyzalContainer`

AYZAL uses **manual dependency injection** (no Hilt/Dagger, no Koin). `AyzalApplication`
creates one `AyzalContainer` per process:

- `AyzalHttp` (OkHttp client) and shared `AddonProtocolClient`;
- `NuvioAddonFactory`;
- `AyzalDatabase`, `SettingsStore`, `CatalogConfigStore`, and repositories (`LibraryRepository`,
  `ProgressRepository`, `ProfileRepository`, `SearchHistoryRepository`);
- `CinemetaClient` and `TmdbClient` (TMDB disabled when `BuildConfig.TMDB_API_KEY` is blank);
- `CsPluginManager` and `CloudstreamEngine` (CloudStream runtime);
- `UnifiedProviderManager` and the four engines: `CatalogEngine`, `SearchEngine`,
  `DetailsEngine`, `StreamEngine`;
- `ProviderLogger`: in-memory ring buffer (StateFlow) of provider events shown in Provider
  Manager → Logs. Secrets and header values are never logged (only actions, provider names,
  durations, HTTP codes / short error messages).

`container.bootstrap()` runs once (mutex-protected): ensures the default profile exists,
loads stored add-ons and CloudStream extensions, and syncs registry rows. A
`ProviderUpdateWorker` (unique daily periodic WorkManager job with network constraint, `KEEP`
policy) calls `bootstrap()`, `providerManager.checkUpdates()` and
`catalogEngine.invalidateCache()`. It **never** installs updates automatically — updates are
shown as badges and applied by the user.

## 4. UI architecture

- **Compose only** (Material 3, Compose BOM 2024.12.01). No XML layouts. Android TV uses the
  same composables with `LocalIsTv = true` and custom focusable components
  (`FocusableScale`, `TvTopBar`) — there is no `tv-material` dependency.
- **No ViewModels.** Every screen is a `@Composable` taking `container: AyzalContainer`,
  `profileId: Long` (where relevant) and navigation lambdas. State lives in `remember`,
  `mutableStateOf`, `LaunchedEffect` and `collectAsState`; long-running work uses
  `rememberCoroutineScope()` or `container.appScope` when it must survive screen disposal
  (e.g. saving playback progress).
- **Theme:** `AyzalTheme(isTv)` with the palette `#000000`, `#141414`, `#181818`, `#E50914`,
  `#FFFFFF`, `#B3B3B3`, `#808080`, `#333333`. Typography and spacing adapt to TV
  (`AyzalDimens`).
- **App shell (`AyzalApp.kt`):**
  - top-level routes (`home`, `search`, `library`, `settings`) get a phone bottom
    `NavigationBar` or a TV `TvTopBar` (logo + focusable nav chips + profile avatar) and
    consume system-bar insets;
  - fullscreen routes (`details?...`, `player`, `profiles`, `providers`) render edge-to-edge
    with their own `statusBarsPadding()`;
  - the player hides system bars while playing and restores them on leave.
- **Navigation routes:** `home`, `search?query=`, `details?providerId=&mediaId=&type=&title=&poster=&year=&autoplay=`,
  `player` (no arguments), `library`, `profiles`, `settings`, `providers`.
- **Playback hand-off:** screens never pass streams through navigation arguments. They set a
  `PlaybackRequest(media, episode, episodes, preferredStreamId, startOver, autoPlay)` in the
  in-memory `PlaybackRequestStore` and navigate to `player`. `PlayerScreen` reads the request,
  gathers streams itself through `StreamEngine`, ranks them, and starts playback in the
  unified Media3 player.

## 5. Unified model (`core`)

- `MediaType`: `MOVIE`, `SERIES`, `CHANNEL`, `OTHER`; `fromKey()` maps `tv` → `CHANNEL`,
  `anime`/`show`/`ova` → `SERIES`.
- `Ecosystem`: `NUVIO`, `STREMIO`, `CLOUDSTREAM`.
- `UnifiedMedia`: identity (`id`, `providerId`, `providerName`, `ecosystem`), artwork
  (`poster`, `background`, `logo`, `landscapePoster`), metadata, `externalIds`, cast
  (`UnifiedCredit`), `episodes`, `trailerYtId`, `defaultVideoId`. Helpers: `imdbId`, `tmdbId`,
  `dedupeKey`, `seasons()`, `episodesOf(season)`.
- `UnifiedEpisode`: `id` (provider-native, e.g. `tt0903747:1:1` or a CloudStream data URL),
  title, season, episode, overview, thumbnail, release date, runtime, availability, rating.
- `UnifiedStream`: `id` (`<providerId>#s<index>`), `providerId`, `providerName`, `ecosystem`,
  `sourceName`, `url`, `requestHeaders`, `responseHeaders`, `mimeType`, `quality`,
  `streamType` (`HLS`, `DASH`, `HTTP`, `MAGNET`, `YOUTUBE`, `OTHER`), subtitles, audio track
  labels, description, filename, video size/hash, binge group, `notWebReady`, `externalUrl`.
  `isDirectlyPlayable` is true only for HTTP(S) HLS/DASH/progressive/OTHER streams that are
  not external web links; magnet, YouTube and external links are listed read-only.
- `UnifiedSubtitle`: language, display name, URL, MIME type, format, optional headers.
- `StreamUtils`, `StreamRanker`, `TimeUtils`, `TextNormalizer`: quality/size extraction,
  deterministic ranking (playability first; resolution, protocol, no extra headers, HTTPS,
  size, CAM penalty; optional preferred quality), title normalisation and fuzzy match
  scoring, CloudStream query variants (`raw`, cleaned, short, `Title S01E02`).

## 6. Provider layer

### 6.1 Contracts (`provider-api`)

- `ProviderCapability` (`CATALOG`, `HOME`, `SEARCH`, `META`, `STREAM`, `SUBTITLES`,
  `TRACKING`, `LIBRARY`, `P2P`, `CONFIG`, `PROGRESS`) with display labels.
- `ProviderDescriptor` (id, ecosystem, name, version, description, logo, capabilities,
  limitations, manifest URL, …), `ProviderStatus` (descriptor + enabled/health/state/latency/
  last error/update available/installed version/remote version).
- `StreamResult` / `MetaResult`; `ProviderException(providerId, message, cause)`.

### 6.2 Add-on protocol engine (`provider-stremio`)

Shared by both Nuvio and Stremio adapters:

- `AddonUrls`: base URL = manifest URL minus `/manifest.json` and minus query; the manifest
  query string is appended to every resource request; path segments and extra values are
  URL-encoded with spaces as `%20`; extras are joined with `&` as `key=value` inside a single
  path segment; `normalizeManifestUrl()` accepts `host/path`, full URLs, URLs with query
  tokens and existing `/manifest.json`; `catalogUrl`, `metaUrl`, `streamUrl`,
  `subtitlesUrl` (including the `videoHash/videoSize/filename` form) and `configureUrl`.
- `AddonManifestParser`: tolerant JSON parsing, required fields (`id`, `name`, `version`),
  resources as strings or objects with per-resource `types`/`idPrefixes`, catalogs with
  extras (string or object form, `options`, `isRequired`, `default`), Nuvio extras
  (`pageSize`, `showInHome`, `extraRequired`, `extraSupported`), behavior hints, relative
  logo resolution, `validationWarnings`, `capabilities`, `limitations`.
- `AddonMatcher.matches(manifest, resource, type, id)`: resource-level types/prefixes or
  manifest-level fallback.
- `AddonProtocolClient`: manifest/catalog/meta/stream/subtitles HTTP requests with per-type
  timeouts (manifest 15 s, catalog/meta/stream 20 s, search 8 s, subtitles 12 s); response
  parsers `parseCatalogItems`, `parseMeta`, `parseStreams`, `parseSubtitles` resolve relative
  URLs against the add-on base path and parse Stremio + Nuvio fields (including
  `videos[].streams`, `app_extras`, `proxyHeaders`, `behaviorHints`, subtitle headers).
- `StremioResultMapper` + `StremioAddonClient`: mapping to unified models, magnet URI
  synthesis from `infoHash` + `sources`, YouTube/external read-only entries, subtitle
  format/MIME detection, de-duplication by id/url.

### 6.3 Nuvio (`provider-nuvio`)

`NuvioAddonClient` extends `StremioAddonClient` with `NuvioResultMapper` and:

- raw meta cache; when `streams(type, id)` is called for an episode-shaped id
  (`<baseId>:<season>:<episode>`), AYZAL looks for `videos[].streams` in the meta response
  (fetching series meta if needed) and uses those streams directly instead of calling the
  stream resource;
- `pageSizeOf(catalogId, type)` (clamped 1..100, fallback 20) for paged catalogs;
- `NuvioAddonFactory.install(url)` normalises the manifest URL and fetches it.

### 6.4 CloudStream (`provider-cloudstream`)

- Links `com.github.recloudstream.cloudstream:library:v4.9.1` (JitPack) + Jackson Kotlin
  module.
- Compat shims for host classes the CloudStream runtime expects
  (`com.lagradost.cloudstream3.{CloudStreamApp, AcraApplication, CommonActivity}`,
  `plugins.Plugin`, `utils.DataStore`) adapted from AYZAL's GPL-3.0 `clouDStremio-TV`
  project.
- `CsPluginManager`:
  - stores `.cs3` files in app-private storage, read-only (`0444`), with SHA-256 checksums;
  - installs from repository JSON (CloudStream repo format), refreshes repos, supports
    enable/disable, uninstall, update detection;
  - loads extensions with a `PathClassLoader` and the host class loader as parent; guards
    the global `APIHolder.allProviders` / `extractorApis` registries with a lock;
  - snapshots registries before loading, rolls back on failure, and quarantines extensions
    that crash the loader repeatedly in the same session (crash-loop quarantine);
  - records per-extension load info (`loaded`, provider names, extractor count, error) and
    log lines.
- `CloudstreamTitleResolver`: maps an IMDb id (+ type) to title/year via Cinemeta so
  CloudStream providers can be searched by title. `CloudstreamEngine` handles home rows,
  search (with query variants and deep search), meta (`cs:<apiName>:<dataUrl>` ids), streams
  and aggregation for IMDb ids. `CloudstreamResultMapper` maps CloudStream
  `SearchResponse`/`LoadResponse`/links to unified models and builds a synthetic
  `UnifiedMedia`.

### 6.5 Provider management (`provider-manager`)

- **IDs:** persisted provider id for add-ons is `addon:<manifestUrl>`; for CloudStream
  extensions `cloudstream:<internalName>`. Unified stream/media provider ids for CloudStream
  content are `cloudstream:<apiName>`; CloudStream media ids are
  `cs:<urlencoded apiName>:<urlencoded dataUrl>`.
- `UnifiedProviderManager`: loads providers from Room at startup (`loadAll()`), keeps live
  `StremioAddonClient`/`NuvioAddonClient` instances in a map, syncs CloudStream extension
  rows into the database, handles add/remove/enable/refresh/install-update, CloudStream
  repositories/install/uninstall, update checks and update-all.
- **Ecosystem label:** a Nuvio add-on keeps `Ecosystem.NUVIO` when installed via the Nuvio
  option; otherwise Stremio. Provider ids/headers are preserved end-to-end.
- **Engines:**
  - `CatalogEngine`: reconciles enabled providers' catalogs into user-orderable
    `HomeRowConfig`s (`CatalogConfigStore`); loads Home rows with bounded concurrency, 5-min
    page-0 cache, stale-cache fallback and per-row error reporting; paged `loadMore(row, page)`.
  - `SearchEngine`: runs every enabled add-on catalog eligible for search and every enabled
    CloudStream provider with text search concurrently; returns per-provider `SearchGroup`s
    plus a merged list (ranked by `TextNormalizer.scoreMatch`), errors and elapsed time.
  - `DetailsEngine`: merges metadata from the origin provider, other enabled add-ons that
    support meta, Cinemeta fallback and optional TMDB enrichment; builds recommendations;
    `ensureSeasonEpisodes()` lazily fills a season from TMDB or the add-on episode list.
  - `StreamEngine`: gathers streams from add-ons (respecting per-resource matching rules),
    Nuvio embedded episode streams, and CloudStream providers; merges add-on subtitles and
    embedded subtitles; ranks with `StreamRanker` using the user's preferred quality; per-
    provider errors collected in `StreamBundle.errors`. Returns quickly with what is playable.

## 7. Storage (`core-database`)

Room database `ayzal.db`:

- `profiles` — name, avatar key, kids flag, salted SHA-256 PIN hash, timestamps (max 8 enforced
  in UI/repository).
- `library` — per profile, keyed by media identity (provider/media id), full media snapshot.
- `progress` — per profile + media + episode; position/duration; progress ratio; updated_at.
  `saveProgress()` updates history only when requested or when completion ≥ 95 %; continue
  watching returns items between 1 % and 95 % in reverse-chronological order.
- `history` — per profile, provider id, media/episode identity, title/poster, season/episode,
  position/duration, watched flag; trimmed to a bounded size.
- `search_history` — per profile, most recent queries.
- `providers` — persisted add-on/extension records with ecosystem, enabled, manifest/version,
  health snapshot, remote version/update flag, CloudStream metadata.

DataStore preferences:

- `SettingsStore` (`AppSettings`): `activeProfileId`, `autoPlayNext`, `defaultSubtitleLang`
  (`"en"`), `defaultAudioLang` (`""`), `preferredQuality` (`""` = best), `heroRotation`.
- `CatalogConfigStore`: enabled flag, order and title for every Home row key.

## 8. Player (`core-player`, `feature-player`)

- `AyzalPlayer` wraps `ExoPlayer` with HLS + DASH + progressive data source factories built
  from `DefaultHttpDataSource.Factory` so provider-required headers (`Referer`, `Cookie`,
  `User-Agent`, …) are attached to manifests, segments and files. `AyzalPlayer.play(stream,
  startPositionMs, subtitles, playWhenReady)` sets up the media item, external/embedded
  subtitles and releases the previous source. Track helpers expose audio/text choices and
  apply overrides or language preferences; `setSpeed`; `USER_AGENT`.
- `PlayerScreen`:
  - resolves the `PlaybackRequest`; gathers streams via `StreamEngine.gather`; picks the
    preferred stream id or the best ranked playable stream;
  - `PlayerView` in `AndroidView` with default controller; Compose overlay with Back, title/
    episode line, Episodes, Sources, Subtitles, Audio, Speed;
  - `ModalBottomSheet` pickers for episodes, sources, subtitle tracks (incl. off + preferred
    language), audio tracks and speed;
  - `onPlayerError` marks the source failed and automatically tries the next playable source,
    showing an error card with Retry/Back when none remain;
  - loading overlay while sources are gathered / buffered; ended overlay with Next Episode,
    Replay, Details and Back;
  - progress saved every 5 s while playing (first save after 5 s of playback) and on pause/stop/end via `container.appScope`;
    history recorded at start and at ≥ 95 % watched;
  - restores resume position from `ProgressRepository.latestFor` unless started over or
    finished; respects `autoPlayNext`, preferred subtitle/audio languages from Settings.

## 9. Branding pipeline

`tools/generate_branding.py` is a pure standard-library Python script (zlib + struct, no
Pillow or ImageMagick) that rasterises the original AYZAL mark into legacy launcher icons
(`mipmap-{m,h,xh,xxh,xxxh}dpi/ic_launcher[_round].png`) and the Android TV banner
(`drawable-xhdpi/tv_banner.png`, 320×180). Vector assets (`ic_launcher_foreground.xml`,
`ic_splash_logo.xml`) and the in-app `AyzalMark`/`AyzalLogo` composables use the same
geometry: a white geometric "A" with a red crossbar slash and a red "Z" notch on black.

## 10. CI and release pipeline

`.github/workflows/android.yml` (push to `main` or manual dispatch):

1. JDK 17 (Temurin), Gradle 8.9 via `gradle/actions/setup-gradle@v4`, Android SDK platform 35
   + build-tools 35.0.0 ensured.
2. Signing keystore prepared from `ANDROID_KEYSTORE_B64`/`ANDROID_KEYSTORE_PASS` (alias
   `phone`) or an ephemeral fallback; exported as the env vars read by `app/build.gradle.kts`.
3. `gradle testDebugUnitTest` (unit tests for all modules). Reports uploaded as artifacts.
4. `gradle assemblePhoneRelease assembleTvRelease`.
5. APKs verified with `apksigner verify`, renamed to `AYZAL-<version>-{phone,tv}-release.apk`,
   checksummed (`SHA256SUMS.txt`) and uploaded as workflow artifacts / dist files.
6. GitHub Release `v<version>` created/updated with both APKs, checksums and detailed notes
   (including commit, run link, signing mode, sizes, test status and certificate info from
   the log).
