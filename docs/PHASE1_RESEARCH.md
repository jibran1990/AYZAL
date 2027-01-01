# AYZAL — Phase 1: Upstream Research, Licensing, Risks and Architecture

Research date: 2027-01-01. All repository facts below were fetched live from the GitHub API,
raw.githubusercontent.com and the official docs sites during this session. Nothing is assumed.

## 1. Upstream repositories inspected

| Project | Repo | Default branch | Licence (SPDX) | Language | Last push | Stars | Notes |
| --- | --- | --- | --- | --- | --- | --- | --- |
| Nuvio Mobile | `NuvioMedia/NuvioMobile` | `cmp-rewrite` | GPL-3.0 | Kotlin (KMP + Compose Multiplatform) | 2027-01-01 | 5,340 | Latest release `1.1.0` (2026-12-31), Android + iOS artifacts |
| Nuvio TV | `NuvioMedia/NuvioTV` | `dev` | GPL-3.0 | Kotlin (Compose) | 2027-01-01 | 4,064 | Separate TV codebase |
| Nuvio engine | `NuvioMedia/nuvio-engine` | — | GPL-3.0 | C++ | — | — | Torrent streaming engine (not needed for v1 playback) |
| CloudStream | `recloudstream/cloudstream` | `master` | GPL-3.0 | Kotlin | 2027-01-01 | 11,845 | Latest stable release `v4.9.1` (2026-11-09), `versionCode 68`, `minSdk 23`, `compileSdk 37`; master has a pre-release tag `pre-release` |
| Stremio add-on SDK | `Stremio/stremio-addon-sdk` | `master` | MIT | JavaScript | 2026-12-21 | 1,515 | Reference implementation of the Stremio add-on protocol |
| Media3 | `androidx/media` | — | Apache-2.0 | Java/Kotlin | — | — | Used as a Maven dependency only |

Nuvio Mobile toolchain at research time (`gradle/libs.versions.toml`): AGP 9.2.0, Kotlin 2.4.10,
Compose Multiplatform 1.13.0, Media3 1.8.0, minSdk 24, compileSdk 37, targetSdk 36, applicationId
`com.nuvio.app`. Its repository ships a copy of the Stremio add-on reference docs under
`Docs/Stremio addons refer/`.

CloudStream toolchain at research time: AGP 9.5.3, Kotlin 2.4.0, Jackson 2.13.1 (strictly pinned —
newer versions crash on API < 26), minSdk 23, compileSdk 37, targetSdk 36. The `:library` module
(published through JitPack as `com.github.recloudstream.cloudstream:library:<tag>`) is the extension
API surface (namespace `com.lagradost.api`).

## 2. Nuvio add-on protocol (verified from https://nuvio.tv/docs/addon-protocol, fetched 2027-01-01)

Applies to Nuvio Mobile 1.1.0-beta.2, Desktop 0.1.38-alpha, TV 1.2.0-beta.3 / 1.4.4.

**Key finding: the Nuvio add-on protocol is the Stremio add-on protocol plus documented Nuvio
extensions.** A Nuvio add-on is a web service exposing `manifest.json` plus JSON resources for
catalogs, metadata, streams ("playback items") and subtitles. There is no separate executable
plugin format.

- Base URL = manifest URL without `/manifest.json` and without query string. **The manifest URL's
  query string is appended to every resource request** (so URL-configured add-ons keep working).
- Every request is `GET`. Path segments are URL-encoded (e.g. `tt0000002%3A1%3A3`).
- Endpoints: `/manifest.json`, `/catalog/{type}/{id}.json`,
  `/catalog/{type}/{id}/{extra}.json` (extras `search`, `genre`, `skip` joined with `&`, values
  URL-encoded with spaces as `%20`), `/meta/{type}/{id}.json`, `/stream/{type}/{id}.json`,
  `/subtitles/{type}/{id}.json` (optional extras `videoHash`, `videoSize`, `filename`).
- Manifest required: `id`, `name`, `version`, `types`, `resources`, `catalogs` (may be empty).
  Optional: `description`, `logo`, `idPrefixes`, `behaviorHints.configurable`,
  `behaviorHints.configurationRequired` (plus `adult`, `p2p` observed in Nuvio's parser).
- `resources`: strings (inherit top-level `types`/`idPrefixes`) or objects `{name, types?, idPrefixes?}`.
  Matching: resource name exact, type included, id matches one of the prefixes (or no prefixes at all).
- Catalog object: `type`, `id`, `name`, `extra[]` (`name`, `isRequired`, `options`, `optionsLimit`,
  `default`), `pageSize` (Nuvio extension), `showInHome` (Nuvio extension), `extraRequired` (legacy array).
- Home shows catalogs with no required extra; Search queries catalogs supporting `search` without
  other required extras; Discover uses `genre` options. Paging advances `skip` by the previous page size
  until an empty page is returned.
- Combining results: **meta** — add-ons asked one at a time in user order, first valid meta wins;
  **streams** — all matching add-ons asked concurrently, grouped per add-on in order; if a series
  meta carries `videos[].streams`, those are used for that episode; **subtitles** — concurrent, merged;
  **catalogs** — de-duplicated by `id`.
- Response targets: search 3 s, subtitles 10 s, everything else 30 s. No retries. Use `Cache-Control`
  headers (Nuvio ignores `cacheMaxAge` / `staleRevalidate` / `staleError`). Manifests are re-fetched
  every few hours; last good copy kept on failure. Requests carry no cookies/credentials.
- Meta fields: `id`, `type`, `name` required; `poster`, `background`, `logo`, `description`,
  `releaseInfo`, `released`, `runtime`, `genres`, `imdbRating`, `cast`, `director`, `writer`,
  `country`, `language`, `status`, `links`, `trailers`, `behaviorHints.defaultVideoId`, `videos`.
- Video fields: `id` (`{metaId}:{season}:{episode}`), `title`, `season`, `episode`, `released`,
  `thumbnail`, `overview`, `runtime`, `available`, `rating`, `streams`.
- Stream fields: `url`, `externalUrl`, `ytId`, `name`, `title`, `description`, `subtitles[]`,
  `behaviorHints.bingeGroup`, `behaviorHints.proxyHeaders.{request,response}`,
  `behaviorHints.filename`, `videoSize`, `videoHash`.
- Subtitle fields: `url`, `lang` (ISO 639-2), `id`, `label`, Nuvio extension `headers`.
- Nuvio-only extensions: `player` / `library` resources (tracking events — AYZAL does not implement
  these and reports the limitation), `catalogs[].pageSize`, `catalogs[].showInHome`,
  `landscapePoster`, `app_extras.certification`, `app_extras.cast/directors/writers` (objects with
  `name`, `character`, `photo`), `app_extras.seasonPosters`, `videos[].seasonPoster`.
- Nuvio Server API (https://api.nuvio.tv, v1.3): Supabase-style REST/RPC for profiles, addons, library,
  watch progress/history, settings, collections, avatars. Requires Nuvio account auth; **not used by
  AYZAL v1** (optional future sync). Its docs explicitly state the licence grants no rights to Nuvio
  branding or the hosted service.

## 3. Stremio add-on protocol

The Stremio add-on protocol is the common ancestor of the Nuvio protocol. Standard endpoints are the
same: `/manifest.json`, `/catalog/{type}/{id}.json`, `/meta/{type}/{id}.json`,
`/stream/{type}/{id}.json`, `/subtitles/{type}/{id}.json` (`/subtitles/{type}/{id}/{videoHash}/{videoSize}/{filename}.json`
exists in the reference SDK for hash-based subtitle add-ons).

Differences that AYZAL preserves explicitly:

- Stremio manifests use only the standard fields; they never require Nuvio extensions.
- Stremio catalog rows with `extra` entries are written either as objects or legacy strings; both are
  parsed. `extraRequired` / `extraSupported` legacy arrays are honoured.
- `behaviorHints.proxyHeaders` is supported by Stremio clients for playback headers (common in
  torrent/debrid add-ons) and is mapped to Media3 request headers by AYZAL.
- Stremio add-ons can declare `resources` as strings only; Nuvio requires objects to be accepted too.
- Add-on configuration is URL-embedded (config path or query string), so the exact installed manifest
  URL is stored verbatim and reused for every request.

## 4. CloudStream extension system

- Extensions are `.cs3` archives (a DEX/JAR zip with `manifest.json` containing at least
  `pluginClassName`; optional `requiresResources`, `isP2P`, etc.) compiled against the CloudStream
  `:library` plugin API (`BasePlugin`, `MainAPI`, `ExtractorApi`, `newExtractorLink`, `loadLinks`,
  `SearchResponse`, `LoadResponse` subtypes, `Qualities`, `SubtitleFile`, …).
- Extensions are **real executable Android DEX code**, not data. They are loaded inside the host app
  process via `dalvik.system.PathClassLoader(file, hostClassLoader)` after the archive is made
  read-only (Android 14+ requirement for dynamic code loading). Loading requires host compatibility
  shims for classes extensions reference statically (`CloudStreamApp`, legacy `AcraApplication`,
  `CommonActivity`, `DataStore`, `Plugin`), plus Jackson 2.13.1 and the upstream `:library` AAR.
- Extension repositories: a repo URL returns JSON `{name, description, iconUrl, pluginLists[]}`; each
  plugin list is a JSON array of entries `{url, internalName, name, version, apiVersion, status,
  authors, description, tvTypes, language, iconUrl, fileSize, fileHash}` (some repos nest repo JSON
  up to a few levels; `fileHash` may be `sha256-<hex>`).
- Each extension registers providers (`MainAPI`: `name`, `mainPage`, `search`, `quickSearch`,
  `load`, `loadLinks`) and extractors (`ExtractorApi`) into process-global registries (`APIHolder`,
  `extractorApis`). Failure isolation must snapshot the registries before load and roll back on throw,
  and quarantine a plugin that crashed the process during the previous load.
- Runtime requirements: Android device with ART (minSdk 24), `filesDir` writable, network. No
  extension can be loaded in a desktop JVM unit test; CloudStream integration tests are instrumented
  or manual on-device.
- Compatibility caveat: only extensions built against an API version compatible with `:library v4.9.1`
  and regular Android extensions can work. P2P extensions that need CloudStream's torrent server or
  JS-runtime-only extensions may not fully work inside AYZAL; these are reported per extension.
- **Prior verified implementation**: the user's existing `clouDStremio-TV` app (GPL-3.0) already runs
  this exact runtime on Android TV using `com.github.recloudstream.cloudstream:library:v4.9.1`
  (JitPack), a `PathClassLoader` plugin manager with crash-loop quarantine, and a Stremio-compatible
  bridge. AYZAL ports that layer (same licence family and same author) as the starting point for
  `provider-cloudstream`.

## 5. Licensing audit

| Component | Licence | Reuse decision |
| --- | --- | --- |
| NuvioMobile / NuvioTV | GPL-3.0 | No source copied. Protocol re-implemented from public docs; GPL-3.0 AYZAL is licence-compatible anyway. |
| CloudStream `:library` (JitPack `v4.9.1`) + compat shims | GPL-3.0 | Linked as a library and combined into the app. AYZAL as a whole is therefore distributed under **GPL-3.0** with full source and notices. |
| Ported CloudStream runtime layer (plugin manager, storage, mapper) from `clouDStremio-TV` | GPL-3.0 | Reused within GPL-3.0; attribution kept in NOTICE. |
| Stremio add-on SDK docs | MIT | Protocol implemented from public docs. |
| AndroidX Media3, Compose, Room, WorkManager, DataStore, Lifecycle, Navigation, Activity | Apache-2.0 | Maven dependencies only. |
| OkHttp | Apache-2.0 | Maven dependency. |
| Coil | Apache-2.0 | Maven dependency. |
| kotlinx.serialization / coroutines | Apache-2.0 | Maven dependencies. |
| Jackson 2.13.1 / jackson-module-kotlin | Apache-2.0 | Maven dependency, pinned to 2.13.1 to match CloudStream's requirement for API < 26. |
| JitPack build of CloudStream library | GPL-3.0 | Built from the public upstream tag; source available upstream. |
| AYZAL branding, icons, splash, avatars | original | Created for this project; no Netflix or Nuvio/Stremio/CloudStream marks or artwork used. |

Consequences of GPL-3.0:

1. AYZAL is distributed under GPL-3.0. Combined APKs trigger GPL obligations (source availability,
   licence notices, no additional restrictions). Publishing the complete source on GitHub satisfies
   the source-offer obligation for our own distribution.
2. Merely isolating GPL code in a separate Gradle module does **not** avoid GPL obligations when the
   modules are linked into one APK. AYZAL accepts GPL-3.0 as the project licence.
3. Nuvio/Stremio/CloudStream names and logos are not used as AYZAL branding. "Nuvio", "Stremio" and
   "CloudStream" appear only as factual compatibility labels.
4. Third-party libraries are attributed in `NOTICE.md`; the full GPL-3.0 text is in `LICENSE`.

## 6. Reusable component inventory

| Component | Decision |
| --- | --- |
| Nuvio Mobile UI / KMP architecture | Not reused. KMP + Compose Multiplatform + Supabase backend is far heavier than needed and would add iOS/desktop build surface. Protocol learned from docs. |
| Nuvio add-on protocol | Implemented natively in `provider-stremio` (shared engine) + `provider-nuvio` (Nuvio extensions & ordering semantics). |
| Stremio add-on protocol | Same shared engine; independent from any upstream code. |
| CloudStream `:library v4.9.1` | Reused as Maven dependency (JitPack). |
| CloudStream host shims + plugin manager | Ported from the user's GPL-3.0 `clouDStremio-TV` code into `provider-cloudstream`. |
| Media3 | Used directly (exoplayer, hls, dash, ui). |
| `clouDStremio`/`clouDStremio-TV` C apps | Not modified; AYZAL is a new Kotlin/Compose app. |

## 7. Risk assessment

| Risk | Severity | Mitigation |
| --- | --- | --- |
| CloudStream `.cs3` plugins crash host process | High | Snapshot/rollback registries, crash-loop quarantine, load off main thread, per-call timeouts, catch `Throwable`, never let a provider failure escape. |
| Android 14+ blocks writable DEX loading | High | Make `.cs3` read-only (0444) before loading; mark `extractNativeLibs` irrelevant for DEX. |
| Plugin API drift vs `:library v4.9.1` | Medium | Pin `v4.9.1`; report load errors per extension; update decision left to user. |
| Manifest URL config (query/path) lost | Medium | Store exact manifest URL; append manifest query to every resource request per Nuvio docs. |
| Slow/hanging add-ons blocking UI | Medium | Per-request timeouts, bounded concurrency, partial results, stale cache fallback. |
| Missing TMDB key | Low | Optional enrichment; everything works without it; key read from build config/env, never logged or hard-coded. |
| Low-memory phones/TV boxes | Medium | Bounded image sizes, Coil memory/disk cache limits, Lazy lists, small in-memory catalog cache, no unbounded caches. |
| Phone-only development | Medium | Everything builds in GitHub Actions; releases published with APKs automatically. |
| Legal / branding | Low | GPL-3.0 project, original AYZAL branding, attribution file. |
| Unverified claims | High (trust) | Docs and release notes mark each feature as Implemented / Tested / Partial / Not tested; no fabricated test results. |

## 8. Proposed architecture (implemented in this repository)

```
AYZAL app (phone + TV flavours)
   │
   ├── feature-home / search / details / player / library / settings / profiles
   │
   ├── provider-manager  (UnifiedProviderManager, CatalogEngine, SearchEngine,
   │                      DetailsEngine, StreamEngine, UpdateChecker, AyzalContainer)
   │        │
   │        ├── provider-nuvio        ─┐
   │        ├── provider-stremio (shared Add-on protocol engine) ─┤→ provider-api ← core
   │        ├── provider-cloudstream  ─┘   (CloudStream :library runtime, PathClassLoader)
   │        └── core-metadata (optional TMDB, Cinemeta resolver)
   │
   ├── core-database (Room + DataStore)
   ├── core-network  (OkHttp + JSON helpers)
   ├── core-player   (Media3 wrapper)
   ├── core-ui       (AYZAL theme + cinematic components)
   └── core          (UnifiedMedia / Episode / Stream / Subtitle, utils)
```

Key decisions:

- One shared add-on protocol engine serves both Stremio and Nuvio; `provider-nuvio` only adds
  Nuvio extension parsing and Nuvio's combination rules.
- CloudStream stays a separate executable runtime adapter, exposed upward through the same
  `provider-api` contracts via ids `cs:<providerName>:<url>`.
- All three ecosystems are stored in one Room table (`providers`) and shown in one Provider Manager UI.
- Unified models carry original provider ids, ecosystem, source name and request headers; matching
  across providers uses IMDb/TMDB ids first, then normalized title + year + type.
- Flat dependency graph, manual constructor injection (`AyzalContainer`), no annotation-processing
  DI framework; KSP is used only for Room.
