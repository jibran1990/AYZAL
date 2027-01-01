# Install and First-Run Guide

## 1. Requirements

- Android 7.0 (API 24) or newer.
- Phone APK: Android phone or tablet.
- TV APK: Android TV / Google TV with the Leanback launcher (the TV APK declares a
  `LEANBACK_LAUNCHER` activity and a 320×180 banner).
- Both APKs are pure Kotlin/Java (no native `lib/` code) and work on any CPU architecture
  Android supports (`arm64-v8a`, `armeabi-v7a`, `x86_64`, …).
- Network access. `http://` provider URLs and local-network add-ons are permitted because
  the manifest enables cleartext traffic; prefer `https://` for public add-ons/repositories.

Both packages can be installed side by side because they use different application ids:

| Flavor | Application id | Launcher name |
| --- | --- | --- |
| Phone | `app.ayzal.phone` | AYZAL |
| TV | `app.ayzal.tv` | AYZAL |

## 2. Download the APKs

1. Open the releases page: <https://github.com/jibran1990/AYZAL/releases>.
2. Pick the latest release (tag `v<version>`, e.g. `v0.1.0`).
3. Download:
   - `AYZAL-<version>-phone-release.apk` for your phone/tablet;
   - `AYZAL-<version>-tv-release.apk` for Android TV;
   - `SHA256SUMS.txt` (optional, for verification).
4. Optional checksum verification:
   - Phone/Termux: `sha256sum AYZAL-<version>-phone-release.apk` and compare with
     `SHA256SUMS.txt`.
   - Windows: `certutil -hashfile AYZAL-<version>-phone-release.apk SHA256`.
   - The same checksums are also printed in the release notes.

Each release is built by GitHub Actions from the tagged commit, unit-tested, and verified
with `apksigner verify` before publishing.

## 3. Install on a phone / tablet

1. Copy the phone APK to the device (or download it directly on the device).
2. Open it with your file manager or browser.
3. When prompted, allow **Install unknown apps** for the app doing the install
   (Files, Chrome, …), then tap **Install**.
4. Launch **AYZAL** from the launcher or app drawer.

## 4. Install on Android TV

**Option A — Downloader app (no PC):**

1. Install *Downloader* (by AFTVnews) or a similar browser/downloader from the Play Store.
2. Enable **Developer options → Install unknown apps** for Downloader:
   Settings → Device Preferences → About → click *Build* 7 times, then Security &
   restrictions → Unknown sources → enable for Downloader.
3. In Downloader enter the direct URL of the TV APK
   (`https://github.com/jibran1990/AYZAL/releases/download/v<version>/AYZAL-<version>-tv-release.apk`),
   download it and choose **Install**.

**Option B — ADB from another machine:**

```bash
adb connect <tv-ip>:5555      # if network debugging is enabled
adb install -r AYZAL-<version>-tv-release.apk
```

After installation, **AYZAL** appears in the Android TV launcher's apps row with its
original AYZAL banner.

## 5. First run

1. **Profile:** on first launch AYZAL creates a default profile ("You"). Open
   **Settings → Profiles** (or the "Switch profile" action) to add up to 8 profiles with
   avatars, a kids flag and an optional PIN. Profile switching is protected by the profile's
   PIN when one is set.
2. **Add providers:** tap **Manage providers** on the Home onboarding card (or
   **Settings → Provider Manager**).
   - **Installed tab:** shows every configured provider with its health dot, state, latency,
     last error, capabilities and compatibility notes. Use the switch to enable/disable,
     Refresh / Update / Check / Configure / Remove.
   - **Add-ons tab:** choose **Nuvio** or **Stremio**, paste the add-on manifest URL (for
     example `https://example.com/manifest.json` — `example.com`, `example.com/manifest.json`
     and URLs with `?token=...` are all accepted) and tap **Add**. AYZAL fetches and
     validates the manifest, shows validation warnings if any, and registers the add-on's
     catalogs, search, meta, streams and subtitles.
   - **CloudStream tab:** paste an extension repository URL (CloudStream repos in
     `https://.../repo.json`, `cloudstreamrepo://...` or `https://cs.repo/?...` form) and
     tap **Add repository**. Tap **Refresh all** to load the repository index, then use
     **Install** / **Update** on the extensions you want. AYZAL does not pre-install any
     repository; add the ones you trust.
   - **Home layout tab:** reorder or disable the Home rows from every catalog/extension.
     **Reload rows** re-discovers rows after adding/removing providers.
   - **Logs tab:** recent provider requests (time, OK/FAIL, provider, action, latency,
     error) and the CloudStream runtime log. Provider credentials and request headers are
     not logged.
3. **Return to Home.** Rows load from every enabled provider. Pull the Refresh action (top
   right) to refetch; each row pages with **Load more** when the provider supports it. A
   failing provider shows an error on its own row without blocking other rows.
4. **Search:** type at least 2 characters; AYZAL queries every enabled add-on catalog that
   supports `search` and every enabled CloudStream provider. Filter with the type chips and
   filter per provider; recent searches are stored per profile.
5. **Play something:** open a title → Details → Play. AYZAL gathers streams from all enabled
   providers, ranks them, and starts the best playable one. Use the in-player buttons for
   Episodes, Sources, Subtitles, Audio and Speed. If a source fails, AYZAL automatically
   tries the next playable one.

## 6. Updating

- Install the newer APK over the old one (same application id) — profiles, lists,
  progress, provider configuration and downloaded `.cs3` extensions are preserved.
- Release builds in this repository are signed with the persistent CI keystore when the
  `ANDROID_KEYSTORE_B64` / `ANDROID_KEYSTORE_PASS` secrets are configured (alias `phone`).
  If a release note says the build used an *ephemeral* keystore, Android will refuse to
  install it over a differently signed build; uninstall the previous AYZAL (phone/TV) first,
  which removes app data.
- Provider updates (add-on manifests and `.cs3` extensions) are **never** installed
  automatically. The daily background job only checks for updates; open Provider Manager to
  see "Update available" badges and apply them individually or with **Update all**.

## 7. Permissions and data

- `INTERNET`, `ACCESS_NETWORK_STATE`: provider requests and image loading.
- `WAKE_LOCK`: held by Media3/ExoPlayer during playback.
- No storage, location, contacts or media permissions are requested.
- `.cs3` extensions and provider configuration live in app-private storage
  (`filesDir/extensions`, SharedPreferences, Room database `ayzal.db`).
- `allowBackup=false`: Android cloud backup is disabled. Copying data between devices
  (phone ↔ TV) is not supported in v0.1.0 — add providers and profiles on each device.
- Clearing app data or uninstalling removes all local profiles, progress, providers and
  installed extensions.

## 8. Troubleshooting

| Symptom | Likely cause / fix |
| --- | --- |
| "Manifest is missing 'id' / 'name' / 'version'" | The URL is not an add-on manifest. Use the add-on's `manifest.json` URL. |
| Add-on added but no rows on Home | The manifest has no catalog without required extras, or its Home rows are disabled in **Home layout**. |
| Add-on streams listed but nothing plays | The streams may be magnet/torrent/YouTube/external links (listed read-only, not played in v0.1.0). Open **Sources** to see the type label. |
| A CloudStream extension shows "Failed: …" | The extension uses APIs the AYZAL host does not emulate, needs resources, or crashed while loading. Disable it, check Logs, and try another extension. |
| The app disabled an extension "after crashing during load" | Crash-loop quarantine: the extension crashed the process while loading on the previous run. It was disabled automatically so AYZAL can start; inspect Logs and leave it disabled or update it. |
| Playback error "Source failed" with fallback | AYZAL tried the next playable source automatically. Pick a different one from **Sources**, or add more providers. |
| TV remote cannot reach some controls | Use D-pad arrows and the centre/OK button; focusable cards and chips highlight in red. Press Back to leave the player overlay/sheets. |
| Update APK won't install ("App not installed") | Signature mismatch (ephemeral-signed earlier build) or insufficient storage. Uninstall the old AYZAL flavor and install the new APK. |
| `adb: failed to install ... INSTALL_FAILED_UPDATE_INCOMPATIBLE` | Same as above: uninstall the previous package (`adb uninstall app.ayzal.tv`) and reinstall. |
