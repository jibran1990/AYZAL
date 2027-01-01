# AYZAL v0.1.0 — first release

AYZAL is an original GPL-3.0 Android client that unifies **Nuvio add-ons**, **Stremio add-ons**
and **CloudStream `.cs3` extensions** in one provider manager, one home, one search, one
details page and one Media3 player — on Android phone and Android TV.

## Download

| File | Device | Package |
| --- | --- | --- |
| `AYZAL-0.1.0-phone-release.apk` | Android phones and tablets (Android 7.0+) | `app.ayzal.phone` |
| `AYZAL-0.1.0-tv-release.apk` | Android TV / Google TV (Leanback launcher) | `app.ayzal.tv` |
| `SHA256SUMS.txt` | SHA-256 checksums for both APKs | — |

The two APKs can be installed side by side. See
[`docs/INSTALL.md`](https://github.com/jibran1990/AYZAL/blob/main/docs/INSTALL.md) for
side-loading steps. AYZAL ships **no** add-ons, repositories, extensions, media or provider
credentials — you add providers you trust.

## What's in v0.1.0

### Providers
- **Unified provider manager** with health dots, state, latency, last error, capability badges
  and honest compatibility notes per provider, plus a diagnostics log (no secrets/headers
  logged).
- **Nuvio & Stremio add-ons:** add by manifest URL (normalised input), manifest validation
  with warnings, enable/disable/refresh/remove, manual update checks and "Update all".
  Stremio protocol: catalogs with search/skip/genre extras, meta (videos → episodes,
  trailers, cast, links), streams (HTTP/HLS/DASH, proxy headers, embedded subtitles,
  magnet/YouTube/external links listed read-only), subtitles resource including the
  `videoHash/videoSize/filename` form. Nuvio extensions: `landscapePoster`, `app_extras`
  (certification, cast with characters/photos, directors, writers, season posters),
  per-catalog `pageSize`/`showInHome`, `extraRequired`/`extraSupported`, per-episode
  `videos[].streams` used directly for playback, subtitle headers.
- **CloudStream `.cs3` runtime:** add repositories by URL, refresh, install/update/uninstall,
  enable/disable extensions. Extensions are stored read-only (`0444`) in app-private storage,
  loaded in an isolated `PathClassLoader`, guarded by a registry snapshot/rollback and
  crash-loop quarantine so a broken extension cannot take down the registry.

### Experience
- **Home:** auto-rotating hero carousel (can be disabled), Continue Watching, provider rows
  with paging ("Load more"), stale-cache fallback, per-row inline errors, onboarding card,
  user-orderable/disableable Home layout.
- **Search:** debounced unified search across every eligible add-on catalog and every enabled
  CloudStream extension, per-provider rails with inline errors, type filter chips, recent
  searches per profile.
- **Details:** merged metadata from origin provider, other enabled add-ons, Cinemeta and
  optional TMDB enrichment; My List; trailer link; season chips; lazy episode loading;
  resume state; recommendations.
- **Player:** one Media3 ExoPlayer for every ecosystem with HLS/DASH/progressive playback and
  per-stream request headers applied to manifests and segments; ranked sources picker with
  automatic fallback when a source fails; embedded + add-on subtitles; audio track picker;
  playback speed 0.25×–2×; episodes sheet with Next Episode; resume; progress save every 5 s
  and on pause/stop; auto-play next episode; end-of-playback overlay.
- **Library:** My List, Continue Watching and History per profile.
- **Profiles:** up to 8 profiles with avatars, kids flag and optional PIN lock (salted
  SHA-256), per-profile lists/progress/history/searches.
- **Settings:** auto-play next episode, default subtitle/audio language, preferred quality,
  hero rotation, clear history, clear recent searches.
- **Phone & TV:** phone bottom-navigation shell and TV top bar with D-pad focusable controls;
  original AYZAL red/black branding, adaptive launcher icons, splash mark and Android TV
  banner. TV APK declares the Leanback launcher; both APKs are architecture-independent.

### Not in v0.1.0 (honest limitations)
- No torrent/P2P playback: magnet links are listed read-only; P2P add-ons are flagged.
- No YouTube/external link playback in-app (opened outside the player).
- No Nuvio `player`/`library` tracking events, Nuvio Server API/account sync or Trakt.
- No downloads/offline cache, no Chromecast, no in-app web browser.
- Sidecar subtitle files are loaded without custom provider headers in v0.1.0.
- CloudStream extensions are arbitrary JVM code: extensions relying on APIs the AYZAL host
  does not emulate may fail to load or play. AYZAL does not guarantee every extension works.
- TMDB enrichment only exists in builds that were given a `TMDB_API_KEY` secret.

See [`docs/LIMITATIONS.md`](https://github.com/jibran1990/AYZAL/blob/main/docs/LIMITATIONS.md)
and [`docs/PROVIDER_COMPATIBILITY.md`](https://github.com/jibran1990/AYZAL/blob/main/docs/PROVIDER_COMPATIBILITY.md).

## Verification
- Built from source by GitHub Actions (`.github/workflows/android.yml`): JDK 17, Gradle 8.9,
  AGP 8.7.3, Kotlin 2.0.21.
- Unit tests (`gradle testDebugUnitTest`) run before the APKs; reports are attached to the
  workflow run.
- Both release APKs are verified with `apksigner verify` in CI.

## License
GPL-3.0. AYZAL links against the GPL-3.0 CloudStream library; third-party attribution is in
[`NOTICE.md`](https://github.com/jibran1990/AYZAL/blob/main/NOTICE.md). AYZAL is not
affiliated with Nuvio, Stremio, CloudStream or TMDB and contains no media and no scraping
code.
