# Known Limitations and Compatibility Matrix

AYZAL v0.1.0 is a complete, working client for the provider types listed below, with the
following deliberate scope limits. Nothing here is hidden in the UI: unsupported provider
features are shown as compatibility notes in Provider Manager.

## 1. Cross-ecosystem compatibility matrix

| Feature | Stremio add-on | Nuvio add-on | CloudStream `.cs3` |
| --- | --- | --- | --- |
| Manifest validation and install by URL | ✅ | ✅ | n/a (repository install) |
| Home catalogs | ✅ | ✅ | ✅ (`mainPage`, one row per provider) |
| Catalog extras (genre/year/skip/search) | ✅ search/skip/genre/year | ✅ + `extraRequired`/`extraSupported` | provider-defined paging only |
| Paged catalogs | ✅ (`skip`) | ✅ (`skip`, `pageSize` 1–100, default 20) | ✅ where provider paginates |
| Search | ✅ eligible catalogs | ✅ eligible catalogs | ✅ text search + deep search from IMDb titles |
| Details / meta | ✅ | ✅ + `app_extras`, `landscapePoster` | ✅ via `load()` |
| Episodes | ✅ `videos[]` | ✅ `videos[]` + `videos[].streams` | ✅ via `LoadResponse` |
| HTTP / HLS / DASH playback | ✅ | ✅ | ✅ |
| Per-stream request headers | ✅ `proxyHeaders.request` | ✅ | ✅ link headers |
| Response headers | parsed and stored | parsed and stored | n/a |
| Subtitles | ✅ resource + embedded | ✅ + `headers` (parsed; see §2.2) | ⚠️ only if exposed by extension |
| Trailers | ✅ opens YouTube externally | ✅ | ❌ |
| Magnet / torrent links | listed read-only | listed read-only | not surfaced as playable |
| YouTube links | listed read-only (`YOUTUBE`) | listed read-only (`YOUTUBE`) | n/a |
| External web links (`externalUrl`) | listed read-only | listed read-only | n/a |
| `player` / `library` tracking resources | ❌ not sent (noted) | ❌ not sent (noted) | n/a |
| Auto-update | ❌ manual only | ❌ manual only | ❌ manual only (manual Update) |
| Background update check | ✅ daily WorkManager check, badge only | ✅ | ✅ (checks repo versions) |

## 2. Media3 player limits

### 2.1 Not played in v0.1.0
- **Torrent / magnet / P2P streams.** There is no torrent engine in v0.1.0. Magnet streams are
  parsed, synthesised from `infoHash` + `sources[]` and shown in the Sources sheet with a
  `MAGNET` label, but they are not handed to the player. P2P add-ons are flagged at install
  time.
- **YouTube links.** Shown with a `YOUTUBE` label; not played in-app. Trailers open in the
  YouTube app/browser. In-app YouTube playback (e.g. via an embedded WebView player) is not
  implemented.
- **`externalUrl` links.** Shown read-only; never handed to Media3.
- **DRM-protected streams** (Widevine/PlayReady) are not configured.

### 2.2 Subtitles
- Add-on and embedded subtitles are mapped and shown in the subtitle picker (off, preferred
  language, per-track choice). External subtitle files are loaded by Media3's default
  `DefaultMediaSourceFactory` without a custom HTTP data source, so **provider-required headers
  for sidecar subtitle files are not forwarded in v0.1.0**. Embedded subtitles from the media
  container and public subtitle URLs work; header-protected sidecar files may fail to load.
- Subtitle rendering uses Media3's default `PlayerView` subtitle view (no custom styling
  options such as font size/background in v0.1.0).

### 2.3 Other player scope
- No audio-only/background playback, no PiP, no Chromecast, no downloads/offline cache, no
  playback queue beyond Next Episode, no frame-rate/resolution lock, no subtitle delay
  controls.
- Playback speed 0.25×–2× (Media3 `PlaybackParameters`); pitch is preserved by ExoPlayer's
  default sonic audio processor.
- Resume state is stored per profile + media + episode; progress is saved every 5 s while
  playing and on pause/stop/end. Devices killed hard before 5 s of playback lose that
  position.
- Android TV boxes with weak hardware may struggle with 4K HEVC/HDR sources; AYZAL makes no
  codec claims — playback depends on the device's MediaCodec support and the source itself.
  There is no software decoder fallback beyond what Media3 does automatically.

## 3. Add-on protocol limits

- **No `player` or `library` resource calls.** Manifests that declare Nuvio's `player`
  (progress events) or `library` (watchlist sync) resources are flagged with a compatibility
  note; AYZAL does not send those events, so add-ons relying on them for scrobbling or
  server-side library updates will not receive them.
- **No Nuvio Server API / Nuvio account login / Nuvio sync.** Only add-ons themselves are
  supported (protocol-level).
- **No Trakt, Simkl, AniList, MAL or other tracker integration.**
- **No add-on configuration UI** beyond opening the manifest's `/configure` URL in the
  browser when `behaviorHints.configurable` is true. Configuration done in the browser is
  stored by the add-on (usually via the URL or a server session), not by AYZAL.
- **Extras support** is limited to the extras AYZAL knows how to build URLs for: `search`,
  `skip`, `genre`, `year`. Other custom extras (e.g. `season`, `episode`, `sort`) are parsed
  from the manifest but AYZAL's UI does not expose pickers for them; catalogs whose only
  required extra is one of those are treated as not eligible for Home (so they do not fail
  noisily).
- **Catalog paging**: Home rows request pages via `skip`; an add-on that ignores `skip` will
  return the same page. "Load more" hides itself when a page returns fewer than 20 items.
- **Search** only queries catalogs that declare a `search` extra and where every required
  extra is `search`.
- **Meta merging** is best-effort: origin add-on meta wins; other add-ons and Cinemeta only
  fill missing fields or provide episodes when the origin has none. Conflicting episode
  numbering across add-ons is possible for irregular anime numbering.
- **Add-on update check** compares the manifest `version` string; add-ons that do not bump
  their version string are not detected.

## 4. CloudStream extension limits

CloudStream extensions are arbitrary JVM code written for the full CloudStream app. AYZAL
provides the `:library` runtime and a minimal host shim; it does **not** reimplement the
entire CloudStream app. Consequently:

- Extensions that depend on native libraries (`.so`), Android resources via CloudStream's
  resource system, other CloudStream modules (e.g. Tracker, Chromecast, Downloads,
  Recommendations UI), custom activities or `requireResources = true` features that expect
  full app resources may fail to load or fail at runtime.
- Extensions that rely on CloudStream's account systems, Trakt integration, or
  `app.getUserData`/settings UI run without that UI; behaviour varies.
- **No extension settings screens.** Extensions that require configuration before they return
  links may return nothing.
- **Subtitle extraction** from CloudStream's `SubtitleFile`/`newSub` helpers is only mapped
  where the extension exposes it in its load response/links; full CloudStream subtitle
  pipelines are not emulated.
- **No live TV / IPTV channels** integration beyond what maps to `UnifiedMedia` (channels are
  represented as `MediaType.CHANNEL`, but there is no EPG or TV guide UI).
- The CloudStream provider registry is **global**. AYZAL serialises plugin loads with a lock,
  snapshots/rolls back on exception, and quarantines an extension that crashed the process
  during loading (detected by a pre-load marker on next launch). A native crash *while
  playing* a link from a misbehaving extension is not attributable through this mechanism and
  may still crash the app; disable the extension if that happens.
- Installing an extension executes its plugin class in-process. Only install repositories and
  extensions you trust, and understand that each extension may carry its own license.
- **Version compatibility** is tied to the CloudStream `:library` v4.9.1 API. Extensions
  built against newer CloudStream library versions that rely on new APIs may fail with
  `NoSuchMethodError`/`NoClassDefFoundError`; they are reported as failed to load rather than
  taking down other extensions.
- AYZAL ships **no default repositories** and does not recommend any.

## 5. Metadata

- **Cinemeta** is queried as a public metadata fallback for IMDb-id lookup (title/year
  resolution for CloudStream deep search and sparse add-on meta). If Cinemeta is unreachable,
  titles not originating from CloudStream cannot be deep-searched on CloudStream providers.
- **TMDB** enrichment only exists if the APK was built with a `TMDB_API_KEY` repository
  secret. Without it (the default for public builds unless the owner configures it), details
  rely on provider metadata + Cinemeta. The key is embedded in `BuildConfig` and visible to
  anyone who decompiles the APK — as with any client-side TMDB key.
- Episode lists for series that come only from TMDB (no provider episodes) are fetched per
  season on demand (`seasonEpisodes`); if TMDB is disabled and the provider lists no
  episodes, the series cannot be played episode-by-episode beyond whatever the provider
  returned.

## 6. Platform and UI

- **minSdk 24** (Android 7.0). Android TV: Leanback launcher support is declared in the TV
  APK; Google TV "Continue watching" rows and Assistant integrations are not implemented.
- **No tablet-specific layout**: phones/tablets use the same phone UI; on large screens rows
  simply show more cards.
- **TV focus:** custom focusable composables (scale + red border highlight) are used with the
  D-pad; text input (search, add-on URLs, PIN, CloudStream repository URLs) uses the system
  on-screen keyboard. No voice search.
- **Cleartext HTTP is enabled** (`usesCleartextTraffic="true"`) so self-hosted/local-network
  add-ons work; prefer HTTPS for public add-ons.
- **Backup disabled** (`allowBackup=false`): no cloud backup and no cross-device sync of
  profiles, lists, progress, providers or extensions between phone and TV in v0.1.0.
- **No import/export** of provider configuration or `.cs3` files yet.
- **No crash reporting / analytics** — AYZAL sends no telemetry anywhere.
- **Up to 8 profiles**; profile deletion removes its library/progress/history/search rows.
- **Dark theme only** (cinematic red/black palette). No light theme or Material You colors.

## 7. Build/signing limits

- When `ANDROID_KEYSTORE_B64` / `ANDROID_KEYSTORE_PASS` secrets are absent, CI generates an
  **ephemeral** signing key. APKs from different ephemeral runs cannot be installed over each
  other; uninstall first. The release notes always state which mode was used.
- `isMinifyEnabled = false` in v0.1.0: APKs are larger than an optimized build. ProGuard/R8
  rules for CloudStream entry points are already kept in `app/proguard-rules.pro` for later.
- No Gradle wrapper JAR in the repo: CI installs Gradle 8.9 via
  `gradle/actions/setup-gradle@v4`; local builds need Gradle 8.9 + JDK 17 installed separately.

## 8. Legal / content

- AYZAL contains **no media, no scraping code, no bundled add-ons, no bundled repositories
  and no credentials**.
- Users choose and install providers; users are responsible for complying with the laws and
  the terms of service applicable to them and to the providers they install.
- AYZAL is not affiliated with Nuvio, Stremio, CloudStream or TMDB. All trademarks belong to
  their respective owners.
