# Provider Compatibility

This document describes exactly what AYZAL v0.1.0 implements for each provider ecosystem,
how requests are built, and what is intentionally not supported. It reflects the code in
`provider-stremio`, `provider-nuvio`, `provider-cloudstream` and `provider-manager`; see
`PHASE1_RESEARCH.md` for the upstream research that informed these choices.

## 1. Compatibility matrix

| Capability | Stremio add-ons | Nuvio add-ons | CloudStream `.cs3` extensions |
| --- | --- | --- | --- |
| Install by URL | ✅ manifest URL (normalised) | ✅ manifest URL (normalised) | ✅ repository URL (CloudStream repo JSON) |
| Manifest validation + capabilities | ✅ | ✅ + Nuvio catalog fields | ✅ repository entry metadata |
| Home catalogs | ✅ catalogs without required extras | ✅ + `showInHome`, `pageSize`, `extraRequired`/`extraSupported` | ✅ home rows from loaded providers |
| Paged catalogs / Load more | ✅ `skip` extra | ✅ `skip` extra, page size clamped 1–100 (default 20) | ✅ provider pagination where offered |
| Search | ✅ catalogs that support `search` | ✅ same | ✅ text search + deep search via title resolution |
| Meta / details | ✅ | ✅ + `landscapePoster`, `app_extras`, `videos[].seasonPoster` | ✅ `load()` mapped (title, poster, description, episodes) |
| Episodes | ✅ from `meta.videos` | ✅ + per-episode `videos[].streams` preferred | ✅ from `LoadResponse` (including anime) |
| Streams | ✅ HTTP/HLS/DASH + magnet/YouTube/external listed | ✅ same + embedded `videos[].streams` | ✅ extracted links (HLS/DASH/HTTP) |
| Request headers | ✅ `behaviorHints.proxyHeaders.request` | ✅ same | ✅ headers from CloudStream links |
| Subtitles | ✅ subtitles resource + embedded stream subtitles | ✅ + subtitle `headers` | ⚠️ via CloudStream subtitle extraction when the provider exposes it |
| Per-episode subtitle request form | ✅ `videoHash/videoSize/filename` supported by URL builder | ✅ same | n/a |
| Trailers | ✅ `trailers[].source` opens YouTube | ✅ same | ❌ not mapped |
| `player` / `library` tracking resources | ❌ reported as unsupported limitation (Nuvio protocol) | ❌ reported as unsupported limitation | n/a |
| P2P / torrent playback | ❌ magnet links listed read-only, flagged | ❌ same, flagged | ❌ not played |
| Extension/Add-on configure link | ✅ "Configure" opens manifest's `/configure` in browser | ✅ same | n/a |
| Update check | ✅ manifest `version` compared to stored | ✅ same | ✅ repo `version` compared to installed |
| Auto-update | ❌ manual only (badge + Update button + Update all) | ❌ manual only | ❌ manual only |

Legend: ✅ supported, ⚠️ partial / depends on provider, ❌ not supported.

## 2. Add-on protocol (Stremio + Nuvio)

Reference: public Stremio add-on protocol and `https://nuvio.tv/docs/addon-protocol`
(checked in Phase 1; see `PHASE1_RESEARCH.md`).

### 2.1 URL construction (`AddonUrls`)

- **Base URL** = manifest URL without `/manifest.json` and without its query string or
  fragment. If the URL does not end in `/manifest.json`, trailing `/` is stripped.
- **Manifest query** (e.g. `?token=abc`) is appended to **every** resource request
  (`catalog`, `meta`, `stream`, `subtitles`). `configureUrl` is the base URL + `/configure`
  (no manifest query propagation).
- **Path segments** (`type`, `id`, catalog id) are URL-encoded with
  `URLEncoder.encode(..., "UTF-8")` and `+` replaced by `%20` (`tt0903747:1:1` →
  `tt0903747%3A1%3A1`).
- **Extras** are joined in a single path segment as `key=value` pairs with literal `&`,
  values URL-encoded with spaces as `%20` (e.g. `genre=Sci-Fi&search=star%20wars.json`).
- Examples:
  - catalog: `<base>/catalog/<type>/<id>[/<extras>].json[?<manifest query>]`
  - meta: `<base>/meta/<type>/<id>.json[?<manifest query>]`
  - stream: `<base>/stream/<type>/<id>.json[?<manifest query>]`
  - subtitles: `<base>/subtitles/<type>/<id>[.json]` or
    `<base>/subtitles/<type>/<id>/<videoHash>/<videoSize>/<filename>.json`
- **Normalisation of user input** (`normalizeManifestUrl`): trims whitespace, prepends
  `https://` when no scheme is given, preserves query strings, appends `/manifest.json`
  unless already present.

### 2.2 Manifest parsing (`AddonManifestParser`)

- Required: `id`, `name`, `version`. Missing/invalid JSON → `AddonManifestException` wrapped
  as `ProviderException` during installation with a readable message.
- Optional: `description`, `logo` (relative URLs resolved against the add-on base path),
  `types`, `idPrefixes`, `behaviorHints` (`configurable`, `configurationRequired`, `adult`,
  `p2p`).
- `resources`: entries may be strings (inherit manifest `types`; `idPrefixes` falls back to
  manifest `idPrefixes`) or objects (`name`, optional `types` overriding manifest types,
  optional `idPrefixes` overriding manifest prefixes — including an empty list meaning "any
  id").
- `catalogs`: `type`, `id`, optional `name` (defaults to id), `extra` entries as strings or
  objects (`name`, `isRequired`, `options`, `optionsLimit`, `default`), plus Nuvio fields
  `pageSize`, `showInHome`, `extraRequired`, `extraSupported`.
  - `eligibleForHome` = no required extras (from `extra[].isRequired` or `extraRequired`)
    and `showInHome != false`.
  - `eligibleForSearch` = supports `search` and every required extra is `search`.
- Unknown fields are tolerated and preserved in `raw`.
- `validationWarnings()` lists missing optional-but-useful fields (shown to the user during
  installation).
- `capabilities()` derives `CATALOG`, `HOME`, `SEARCH`, `META`, `STREAM`, `SUBTITLES`,
  `TRACKING` (`player`), `LIBRARY` (`library`), `P2P`, `CONFIG`.
- `limitations()` returns explicit user-facing notes: declaring `player`/`library` tracking
  resources (not sent by AYZAL) and `behaviorHints.p2p` (magnet streams listed but not
  playable in v1).

### 2.3 Resource matching (`AddonMatcher.matches`)

A request for `(resource, type, id)` is sent to an add-on only if:

1. the manifest declares that resource;
2. the resource's `types` (or manifest `types`) is empty or contains `type`;
3. the resource's effective `idPrefixes` (resource-level if present, else manifest-level) is
   empty or any prefix matches the beginning of `id`.

### 2.4 Request timeouts

| Request | Timeout |
| --- | --- |
| Manifest fetch | 15 s |
| Catalog (without `search`) | 20 s |
| Catalog with `search` extra | 8 s |
| Meta | 20 s |
| Stream | 20 s |
| Subtitles | 12 s |

Each request is cancellable (OkHttp call cancelled when the coroutine is cancelled) and
errors are wrapped in `ProviderException("addon:<manifestUrl>", message)`.

### 2.5 Response parsing and mapping

- **Catalog** (`metas[]`): requires `id`, `type`, `name`; reads `poster`, `posterShape`,
  `background`, `logo`, `description`, `releaseInfo`, `genres`, `runtime`, `imdbRating`
  (kept as raw string so integers/floats both parse), and Nuvio `landscapePoster`. Relative
  artwork URLs resolve against the add-on base path; protocol-relative `//host/...` becomes
  `https://host/...`.
- **Meta** (`meta` object): requires `id`, `type`, `name`; maps poster/background/logo/
  description/release info/rating/genres/cast/director/writer/country/language/status,
  `links[]` (requires `name`, `category`, `url`), `trailers[]` (requires `source`),
  `behaviorHints.defaultVideoId`, and `videos[]` (requires `id`; `title` defaults to the id,
  `available` defaults to true). Nuvio extensions:
  - `landscapePoster` (top-level or inside `app_extras`);
  - `app_extras.certification` (string, or object with `rating`);
  - `app_extras.cast[]` → name/character/photo (photos resolved relative to the add-on);
  - `app_extras.directors[]`, `app_extras.writers[]`;
  - `app_extras.seasonPosters` as `{ "1": "url" }` map or `[{season, poster|url}]` array;
  - `videos[].rating`, `videos[].seasonPoster`, `videos[].streams[]` (parsed with the same
    stream parser as the `/stream` resource).
- **Episodes mapping:** every `videos[]` entry becomes a `UnifiedEpisode` with provider id,
  title, season, episode, overview, thumbnail, release date, runtime, availability and
  rating (Nuvio mapper falls back to `videos[].seasonPoster` when `thumbnail` is missing).
  `releaseYear` comes from the first four-digit year in `releaseInfo` or `released`.
- **Streams** (`streams[]`): an entry is skipped only if it has none of `url`, `externalUrl`,
  `ytId`, `infoHash`. It may carry any combination:
  - `url` + `behaviorHints.proxyHeaders.request/response` headers, `filename`, `videoSize`,
    `videoHash`, `bingeGroup`, `notWebReady`, embedded `subtitles[]`;
  - `infoHash` + optional `fileIdx`, `sources[]` (`tracker:udp://...` / `udp://...` / `http(s)://...` / `wss://...`
    become `tr=` trackers) → synthesised magnet URI, `StreamType.MAGNET`;
  - `ytId` → `https://www.youtube.com/watch?v=<id>`, `StreamType.YOUTUBE`;
  - `externalUrl` → `StreamType.OTHER` with `externalUrl` set (not played by Media3).
  - Quality is detected from `name`, `title`, `description`, `filename`: CAM/TS/Telesync/
    Telecine → `"CAM"`; otherwise highest of 4K/1440p/1080p/720p/480p/360p. Stream type is
    detected from the URL (`.m3u8` → HLS, `.mpd` → DASH, YouTube → YOUTUBE, magnet →
    MAGNET, other http(s) → HTTP).
  - Stream ids are `<providerId>#s<index>` where index is the entry's position in the parsed
    list.
  - Request/response headers are preserved and used for playback (see Player section).
- **Subtitles** (`subtitles[]`): requires `url`; language from `lang` (or `language`, default
  `"und"`), optional `id`, `label` (or `name`), `headers`. Format and MIME type are inferred
  from the URL extension (`.srt`, `.vtt`, `.ass`, `.ssa`, `.sub`, `.ttml`/`.xml`). Embedded
  stream subtitles are mapped the same way.

### 2.6 Nuvio-specific behaviour (`NuvioAddonClient`)

- `videos[].streams` are cached as part of the raw meta response. Calling
  `streams(type, episodeId)` for an episode-shaped id (`<baseId>:<season>:<episode>`) looks
  up the matching video (by exact id, then season/episode) and, if it has embedded streams,
  uses them **without** calling the `/stream` resource. If the meta has not been fetched yet,
  AYZAL fetches `meta(series, baseId)` once. If the episode has no embedded streams (or
  the meta request fails), AYZAL falls back to the normal stream resource.
- Catalog page size from the matching Nuvio catalog definition (`pageSize`), clamped to 1–100,
  default 20.
- Ecosystem label: add-ons added through the **Nuvio** option are stored with
  `Ecosystem.NUVIO` (results show the Nuvio badge and use `NuvioResultMapper`); add-ons added
  through **Stremio** use `Ecosystem.STREMIO`. Protocol behaviour for plain Stremio manifests
  installed as Nuvio is identical except for the Nuvio extension fields and badge.
- Subtitle headers (`headers` object) are parsed; note that Media3's external subtitle loader
  in v0.1.0 does not forward custom headers for sidecar subtitle files (see Limitations).

## 3. CloudStream extensions

Reference: `recloudstream/cloudstream` v4.9.1 (GPL-3.0). AYZAL links
`com.github.recloudstream.cloudstream:library:v4.9.1` from JitPack and provides host shims in
`com.lagradost.cloudstream3` (`CloudStreamApp`, `AcraApplication`, `CommonActivity`,
`plugins.Plugin`, `utils.DataStore`).

### 3.1 Repositories and installation

- Repositories are added by URL (supports `cloudstreamrepo://...` and
  `https://cs.repo/?...` short forms, plus plain HTTP(S) URLs). AYZAL fetches the repository
  JSON, reads its name/description/icon and plugin list, and caches remote plugins.
- Each extension entry (`.cs3`) provides `internalName`, `name`, `url`, `version`,
  `apiVersion`, `status`, `authors`, `description`, `tvTypes`, `language`, `iconUrl`,
  `fileSize`, `fileHash`.
- Installing downloads the `.cs3`, verifies/stores it in app-private storage with a SHA-256
  checksum, marks the file read-only (`0444`) and records it. Reinstalling/updating replaces
  the file and reloads.
- Remote status labels: `0 = Down`, `1 = Ok`, `2 = Slow`, `3 = Beta`.
- Default repositories are **not** pre-populated; the user adds the repositories they want.

### 3.2 Loading, isolation and recovery

- Enabled extensions are loaded at startup (`bootstrap()`) and after install/enable/update.
- Loading steps: read `manifest.json` inside the `.cs3` (`pluginClassName`,
  `requiresResources`), create `PathClassLoader(file.absolutePath, appContext.classLoader)`,
  instantiate the plugin class, attach resources if required, call `Plugin.load(context)`.
- Around each load, AYZAL snapshots `APIHolder.allProviders` and `extractorApis` (under their
  locks). If loading fails, registries are rolled back to the snapshot, the extension is
  marked failed with its error and existing loaded extensions stay intact.
- Before loading an extension, AYZAL writes a `loading_plugin_quarantine` marker to
  SharedPreferences. The marker is cleared after a successful load. If the process dies
  during a load, the next launch detects the marker, disables that extension and records
  "Auto-disabled after crashing the app during load". This complements the registry rollback
  for native/JVM-level crashes that Kotlin exceptions cannot catch.
- The CloudStream library's registries are global; AYZAL never runs two plugin loads at the
  same time and never unloads classes from a live `PathClassLoader` (a reload creates a new
  loader and removes old registry entries under the lock).

### 3.3 Content flow

- CloudStream providers expose name, main page, search, load and play requests. AYZAL uses:
  - **Home rows:** one row per loaded provider (`api.mainPage`), mapped to `UnifiedMedia`
    via `CloudstreamResultMapper`.
  - **Search:** direct provider search with query variants from
    `TextNormalizer.searchVariants` (raw, cleaned, short, `Title S01E02`), scored with
    `TextNormalizer.scoreMatch`; results keep their CloudStream data URLs.
  - **Deep search from an IMDb title:** `CloudstreamTitleResolver` calls Cinemeta to turn
    an IMDb id (+ type) into a title/year, then searches CloudStream providers by title,
    keeping only good matches (`scoreMatch` threshold) and marking them
    `fromProviderSearch = true`.
  - **Details / episodes:** `load(dataUrl)` → `UnifiedMedia` with episodes; titles searchable
    by name.
  - **Streams:** `play(dataUrl)` → links mapped to `UnifiedStream` with `providerId =
    cloudstream:<apiName>`, ecosystem `CLOUDSTREAM`, preserving link URL and headers. For
    titles not originating from CloudStream, AYZAL resolves the title and tries matching
    providers.
- **CloudStream media ids** use `cs:<urlencoded apiName>:<urlencoded dataUrl>` so they survive
  navigation and database storage.
- **Limitations:** extensions are arbitrary JVM code. Those that depend on native libraries,
  Android resources not attached by the shim, other CloudStream UI modules, or CloudStream
  features AYZAL does not emulate (e.g. Tracker/account integrations, Chromecast, downloads)
  may fail to load or fail at playback. A failing extension never blocks the rest of the app.
  AYZAL does not guarantee every extension in the CloudStream ecosystem works.

## 4. Health, errors and updates

- Every provider request is timed and recorded (`ProviderLogger`, 400-entry ring buffer),
  shown in Provider Manager → Logs along with CloudStream log lines.
- Provider status in Provider Manager shows a health dot, state label (`Ready`, `Error`,
  `No catalog`, `Disabled`, `Loaded`/`Failed` for CloudStream), last latency, last error
  message (truncated, no secrets), capabilities and compatibility notes.
- **Add-on update check** re-fetches every add-on manifest and compares `version` with the
  stored version; **CloudStream update check** compares repo `version` with installed
  `version`. Results are shown as "Update available" badges. Nothing is updated automatically
  (including in the background WorkManager job, which only checks and invalidates caches).
- Adding/removing/enabling/disabling a provider invalidates the catalog cache and reconciles
  Home rows; existing user row order/enabled flags are preserved by row key
  (`<providerId>|<type>|<catalogId>` or `<providerId>|cloudstream-home`).

## 5. What AYZAL deliberately does not do

- It does not scrape any website itself; all content comes from user-installed providers.
- It does not bundle, pre-install or recommend specific third-party add-ons or repositories.
- It does not implement torrent streaming, debrid integration, Nuvio Server API, Nuvio
  account sync, Trakt scrobbling or Chromecast in v0.1.0.
- It does not send Nuvio `player` or `library` tracking events.
