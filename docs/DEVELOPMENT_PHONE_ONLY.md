# Phone-Only Development and Release Guide

AYZAL is set up so that **no local JDK, Gradle or Android SDK is needed**. The repository is
edited, committed and pushed from a phone (Termux / AntiGem / any shell with `git` and `gh`),
and GitHub Actions compiles, tests, signs and publishes the APKs.

## 1. One-time setup on the phone

Requirements: `git`, `gh` (logged in with `gh auth login` or a token in `GH_TOKEN`).

```bash
gh auth status          # must show Logged in to github.com as jibran1990
git clone https://github.com/jibran1990/AYZAL.git
cd AYZAL
```

### Signing secrets

Release builds are signed with the persistent keystore stored in the repository secrets:

| Secret | Meaning |
| --- | --- |
| `ANDROID_KEYSTORE_B64` | Base64 of the PKCS12/JKS release keystore |
| `ANDROID_KEYSTORE_PASS` | Keystore/key password (alias `phone`) |
| `ANDROID_KEY_ALIAS` (optional) | Overrides the alias; defaults to `phone` |
| `TMDB_API_KEY` (optional) | Enables TMDB enrichment at build time |

The workflow maps them to the environment variables read by `app/build.gradle.kts`:

```
AYZAL_KEYSTORE_PATH, AYZAL_KEYSTORE_PASSWORD, AYZAL_KEY_ALIAS, AYZAL_KEY_PASSWORD
```

If the keystore secrets are missing, the workflow generates an **ephemeral** keystore for
that run (so the APKs are still installable) and marks this in the release notes as
`ephemeral keystore generated for this run`. Because such a build has a different signature,
you must uninstall the previous AYZAL flavor before installing another ephemeral-signed
build. To recreate the persistent secrets (e.g. on a fresh account):

```bash
keytool -genkeypair -keystore ayal-release.jks -storetype PKCS12 -alias phone \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -storepass '<strong-pass>' -keypass '<strong-pass>' \
  -dname "CN=AYZAL, O=AYZAL, C=US"
base64 -w0 ayal-release.jks | gh secret set ANDROID_KEYSTORE_B64 -R jibran1990/AYZAL
gh secret set ANDROID_KEYSTORE_PASS -R jibran1990/AYZAL --body '<strong-pass>'
rm ayal-release.jks
```

(`keytool` needs a JDK; another machine or a temporary cloud shell can do this once.)

Set optional secrets the same way:

```bash
gh secret set TMDB_API_KEY -R jibran1990/AYZAL --body '<tmdb-v3-api-key>'
```

Secrets are never printed by the workflow. `TMDB_API_KEY` is only embedded into
`BuildConfig` (as any client-side API key must be) and never logged or written to prefs.

## 2. The edit → push → build loop

```bash
# edit files ...
git add -A
git commit -m "Describe the change"
git push
gh run watch --repo jibran1990/AYZAL    # follow the newest workflow run
```

The workflow `.github/workflows/android.yml` runs on every push to `main` (and manually via
`workflow_dispatch`):

1. Checkout, JDK 17 (Temurin), Gradle 8.9 (`gradle/actions/setup-gradle@v4`).
2. Ensures Android SDK platform 35 and build-tools 35.0.0.
3. Reads `versionName` from `app/build.gradle.kts` into `APP_VERSION`.
4. Prepares the signing keystore (persistent or ephemeral) and exports `AYZAL_KEYSTORE_*`.
5. `gradle testDebugUnitTest --stacktrace --continue` — runs unit tests for **all** modules.
   Reports are uploaded as the `AYZAL-<version>-unit-test-reports` artifact (even on failure).
6. `gradle assemblePhoneRelease assembleTvRelease --stacktrace`.
7. Verifies both APKs with `apksigner verify`, renames them to
   `AYZAL-<version>-{phone,tv}-release.apk`, writes `SHA256SUMS.txt`.
8. Uploads `AYZAL-<version>-apks` artifact (APKs + checksums, 90 days).
9. Creates or updates GitHub Release `v<version>` with `.github/RELEASE_NOTES.md` plus a
   generated "Build verification" section (commit, run link, signing mode, APK sizes,
   checksums).

There is no Gradle wrapper JAR in the repository on purpose — the workflow installs Gradle
8.9 itself. Local builds, if you ever have a JDK on a desktop, are optional:

```bash
gradle testDebugUnitTest
gradle assemblePhoneDebug assembleTvDebug
```

### Where the APKs are downloaded from

Open <https://github.com/jibran1990/AYZAL/releases>. On a phone you can pull the release APK
straight to `/sdcard/Download/`:

```bash
gh release download v0.1.0 -R jibran1990/AYZAL -p 'AYZAL-0.1.0-phone-release.apk' -D /sdcard/Download
```

or with plain `curl`:

```bash
curl -L -o /sdcard/Download/AYZAL-0.1.0-phone-release.apk \
  https://github.com/jibran1990/AYZAL/releases/download/v0.1.0/AYZAL-0.1.0-phone-release.apk
```

## 3. Changing the version

Edit `versionName` (and increment `versionCode`) in `app/build.gradle.kts`, update the top of
`.github/RELEASE_NOTES.md` if needed, and push. The next green run publishes a new release
`v<versionName>`; re-running with the same version updates the existing release and replaces
its APK assets.

## 4. Reading a failed run

```bash
gh run list -R jibran1990/AYZAL --limit 3
gh run view <run-id> -R jibran1990/AYZAL --log-failed | less
```

Typical failure points:

- **Unit tests** — `testDebugUnitTest` ran with `--continue`, so every failing module is
  listed. Download the `unit-test-reports` artifact for HTML reports.
- **Kotlin compile errors** — look for `e: file:///home/runner/work/AYZAL/AYZAL/...`.
- **Gradle configuration** — look for `e: file:///.../build.gradle.kts` or
  `Could not resolve`.
- **APK verification** — look for `Missing expected APK` (check the flavor/task names in
  `app/build.gradle.kts`).

## 5. Conventions and guardrails

- **Never commit** keystores (`*.jks`, `*.keystore`, `keys/`), `local.properties`, API keys
  or downloaded `.cs3` files; `.gitignore` excludes them and the workflow never prints
  secrets.
- **Do not hard-code** provider URLs, API keys or add-on/repository defaults.
- **Provider IDs and required headers must be preserved** end-to-end; provider failures must
  stay isolated (per-provider `runCatching`/timeouts, inline error UI).
- **No fabricated results:** `docs/TESTING.md` records only what CI actually produced.
- **Branding:** all icons/splash/banner come from `tools/generate_branding.py` (pure Python
  stdlib) and the vector drawables; keep red/black palette and no third-party logos.
- **GPL-3.0:** new dependencies must be license-compatible; update `NOTICE.md` when adding
  one.
- **Docs:** update `PROVIDER_COMPATIBILITY.md` / `LIMITATIONS.md` / `README.md` when
  behaviour changes.

## 6. Optional: regenerate branding assets

```bash
python3 tools/generate_branding.py
```

This rewrites `app/src/main/res/mipmap-*/ic_launcher*.png` and
`app/src/main/res/drawable-xhdpi/tv_banner.png` from the original AYZAL mark (no Pillow or
ImageMagick needed). Vector assets (`ic_launcher_foreground.xml`, `ic_splash_logo.xml`) and
`core-ui/.../AyzalLogo.kt` carry the same geometry manually.
