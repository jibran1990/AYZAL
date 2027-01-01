# AYZAL

**One cinematic streaming shell for Nuvio add-ons, Stremio add-ons and CloudStream extensions — on Android phone and Android TV.**

AYZAL is an original, GPL-3.0 Android app that unifies three provider ecosystems behind a
single provider manager, one home screen, one search, one details page and one Media3
player. It ships with original AYZAL branding (red/black cinematic UI), no bundled media, no
bundled add-ons and no bundled extensions.

- **Phone APK:** `app.ayzal.phone` — for Android phones and tablets (Android 7.0+)
- **TV APK:** `app.ayzal.tv` — for Android TV / Google TV (Leanback launcher + TV banner, remote-friendly focus navigation)

## Download

Every green CI run publishes a GitHub Release on this repository with both APKs, SHA-256
checksums and release notes:

**→ [Latest release](https://github.com/jibran1990/AYZAL/releases)**

| File | Device |
| --- | --- |
| `AYZAL-<version>-phone-release.apk` | Phones / tablets |
| `AYZAL-<version>-tv-release.apk` | Android TV / Google TV |
| `SHA256SUMS.txt` | Checksums for both APKs |

See [`docs/INSTALL.md`](docs/INSTALL.md) for side-loading instructions and first-run setup.

## What works in v0.1.0

### Provider manager (Nuvio · Stremio · CloudStream)

- **Add-ons (Nuvio & Stremio):** add any add-on by manifest URL (the input is normalised —
  `host/path`, `.../manifest.json`, query tokens are all accepted). AYZAL validates the
  manifest, reads its resources/catalogs, and shows capabilities plus honest limitations
  (for example P2P add-ons are flagged because v1 has no torrent engine).
- **Nuvio protocol extensions:** landscape posters, `app_extras` (certification, cast with
  characters and photos, directors, writers, season posters), per-episode `videos[].streams`
  (used directly for playback), per-catalog `pageSize` and `showInHome`, `extraRequired` /
  `extraSupported`, subtitle headers.
- **Stremio protocol:** manifest, catalogs (including `search` / `skip` extras and default
  extra values), meta (videos become episodes, trailers, cast, links), streams (HTTP/HLS/
  DASH URLs, `proxyHeaders` request/response headers, magnet links listed read-only,
  YouTube/external links listed read-only, subtitles, `behaviorHints`), subtitles resource
  with `videoHash` / `videoSize` / `filename` request form.
- **CloudStream extensions (`.cs3`):** add extension repositories by URL, refresh
  repositories, see available extensions with repository/status/language info, install or
  update extensions, enable/disable, uninstall. Extensions are loaded from app-private
  read-only copies with an isolated class loader, a registry snapshot/rollback guard and
  crash-loop quarantine so one broken extension does not take down the provider registry.
- **Home layout:** every catalog/extension home row can be reordered, enabled or disabled;
  reconcile picks up new rows automatically.
- **Provider isolation:** each provider call runs in its own coroutine with a timeout; one
  failing provider shows an inline error on its own row/group and never blocks the others.
  Latency, last error and state are tracked per provider in Provider Manager → Logs.

### Unified experience

- **Home:** hero carousel (auto-rotates, can be disabled in Settings), Continue Watching,
  provider rows with paging ("Load more"), pull-to-refresh style Refresh action, stale-cache
  fallback, onboarding card when no provider is installed.
- **Search:** debounced (350 ms) search across every enabled add-on catalog that supports
  `search` and every enabled CloudStream extension; per-provider result rails with inline
  errors, type filter chips (All / Movies / Series), recent searches per profile.
- **Details:** metadata merged from the origin provider, other add-ons and Cinemeta, plus
  optional TMDB enrichment (credits, certification, recommendations, season episodes when no
  provider lists episodes). My List toggle, trailer button (opens YouTube), season chips,
  episode list with lazy loading, resume state, recommendations. Episode streams are
  gathered when playback starts.
- **Player:** one Media3 (ExoPlayer) player for every ecosystem:
  - HLS, DASH and progressive HTTP playback with per-stream request headers (Referer,
    Cookie, User-Agent, …) applied to manifests and segments via `DefaultHttpDataSource`;
  - sources picker ranked by playability, resolution, protocol and size, with automatic
    fallback to the next playable source when a source fails;
  - embedded and add-on subtitles; subtitle on/off, track picker and preferred subtitle
    language; audio track picker and preferred audio language; playback speed (0.25×–2×);
  - episodes sheet with Next Episode; resume from saved position; progress saved every 15 s
    (and on pause/stop) with history recording at 95 % watched; auto-play next episode
    toggle; end-of-playback overlay with Next Episode / Replay / Details / Back.
- **Library:** My List, Continue Watching (per profile) and History (with "remove from
  continue watching" for finished items).
- **Profiles:** up to 8 profiles, avatars, kids flag, optional PIN lock (salted SHA-256
  hash), PIN-protected switching, per-profile list/progress/history/searches.
- **Settings:** every control is wired to a real behaviour — provider manager, profiles,
  auto-play next episode, default subtitle language, default audio language, preferred
  quality, hero auto-rotation, clear history, clear recent searches, about/licence.

### What is intentionally not in v0.1.0

See [`docs/LIMITATIONS.md`](docs/LIMITATIONS.md) for the full, honest list. In short:
no torrent/P2P playback (magnet links are listed but not played), no Nuvio `player` /
`library` tracking events, no Nuvio Server API / account sync, no Trakt integration, no
downloads/offline cache, and no in-app web browser (external/YouTube links are shown but
opened outside the player).

## Install

1. Open the [latest release](https://github.com/jibran1990/AYZAL/releases) and download the
   APK for your device.
2. Allow installation from unknown sources for your file manager / browser.
3. Install **AYZAL Phone** (`app.ayzal.phone`) or **AYZAL TV** (`app.ayzal.tv`).
4. Open AYZAL → **Manage providers** → add an add-on manifest URL or a CloudStream
   repository, install/enable what you want, then return to Home.

Both APKs can be installed side by side (different application ids). Android 7.0 (API 24) or
newer is required; Android TV devices also need the Leanback launcher support they already
ship with.

## Build from source

AYZAL is designed to be built **entirely in the cloud on GitHub Actions** — no local JDK or
Android SDK is required. See [`docs/DEVELOPMENT_PHONE_ONLY.md`](docs/DEVELOPMENT_PHONE_ONLY.md).

- Toolchain: Gradle 8.9, AGP 8.7.3, Kotlin 2.0.21, KSP 2.0.21-1.0.28, JDK 17, compileSdk 35, minSdk 24.
- `push` to `main` (or manual `workflow_dispatch`) runs
  [`.github/workflows/android.yml`](.github/workflows/android.yml): unit tests → release
  builds for both flavors → APK signature verification + checksums → artifacts → GitHub
  Release `v<version>`.
- Release signing uses the repository secrets `ANDROID_KEYSTORE_B64` and
  `ANDROID_KEYSTORE_PASS` (key alias `phone`, or `ANDROID_KEY_ALIAS` if set). If they are
  missing the workflow generates an ephemeral keystore so the APKs are still installable, and
  says so in the release notes.
- Optional `TMDB_API_KEY` GitHub secret enables TMDB enrichment at build time. Without it
  the app builds and works normally with TMDB disabled.

## Repository layout

| Path | Contents |
| --- | --- |
| `app/` | Application module: `AyzalApplication`, `MainActivity`, `AyzalApp` navigation shell, phone/TV flavors, launcher icons, splash, TV banner. |
| `core/` | Unified models (`UnifiedMedia`, `UnifiedStream`, …), stream ranking/quality utilities, text normalisation, playback hand-off store. |
| `core-network/` | OkHttp wrapper with coroutine cancellation and per-request timeouts, shared JSON config. |
| `core-database/` | Room database, DAOs, repositories (library, progress, history, profiles, search history), DataStore settings and home-layout config. |
| `core-metadata/` | Cinemeta fallback client and optional TMDB enrichment client. |
| `core-player/` | Media3 ExoPlayer wrapper: headers, track selection, subtitle/audio preferences, speed. |
| `core-ui/` | Theme/palette, AYZAL logo, focusable controls, cards, rails, hero carousel, shared components. |
| `provider-api/` | Provider contracts: capabilities, descriptors, health/status, stream result, provider exceptions. |
| `provider-stremio/` | Shared add-on protocol engine (URLs, manifest parser, protocol client, Stremio mapper/client). |
| `provider-nuvio/` | Nuvio extensions on top of the shared engine (mapper, embedded episode streams, page sizes). |
| `provider-cloudstream/` | CloudStream runtime host: compat shims, `.cs3` manager, registry guard, title resolver, result mapper, engine. |
| `provider-manager/` | `AyzalContainer` (manual DI), `UnifiedProviderManager`, catalog/search/details/stream engines, provider logger. |
| `feature-home/`, `feature-search/`, `feature-details/`, `feature-player/`, `feature-library/`, `feature-profiles/`, `feature-settings/` | Compose screens (no ViewModels; state lives in composables and engines). |
| `tools/` | Pure-Python branding generator and verification helpers. |
| `docs/` | Research, architecture, compatibility, install, development, testing and limitations documents. |
| `.github/workflows/android.yml` | Phone-only cloud CI: tests, signed APKs, artifacts, GitHub Release. |

## Documentation

- [`docs/PHASE1_RESEARCH.md`](docs/PHASE1_RESEARCH.md) — upstream research, licensing, risks and architecture decisions made before coding.
- [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) — modules, data flow, provider abstractions, storage and player design.
- [`docs/PROVIDER_COMPATIBILITY.md`](docs/PROVIDER_COMPATIBILITY.md) — what is supported per ecosystem, protocol URL rules, add-on statuses, extension notes.
- [`docs/INSTALL.md`](docs/INSTALL.md) — install, first run, providers, profiles, updating.
- [`docs/DEVELOPMENT_PHONE_ONLY.md`](docs/DEVELOPMENT_PHONE_ONLY.md) — developing and releasing with no local toolchain.
- [`docs/LIMITATIONS.md`](docs/LIMITATIONS.md) — known limitations and compatibility matrix.
- [`docs/TESTING.md`](docs/TESTING.md) — test strategy, what is covered, and latest verified CI results.
- [`NOTICE.md`](NOTICE.md) — licensing and attribution.

## License

AYZAL is licensed under the **GNU General Public License v3.0** — see [`LICENSE`](LICENSE)
and [`NOTICE.md`](NOTICE.md). AYZAL links against the GPL-3.0 CloudStream library, and its
CloudStream plugin-host code is adapted from GPL-3.0 sources.

AYZAL is not affiliated with Nuvio, Stremio, CloudStream or TMDB. It contains no media and
no provider credentials, and it does not scrape any website. You choose which add-ons and
extensions to install; you are responsible for how you use them.
