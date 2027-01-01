# AYZAL - Unified Streaming Application

## Mobile-Only Development and Cloud Build Pipeline

This project is designed for mobile-only development, primarily using an Android phone. The complete build pipeline runs in the cloud via GitHub Actions, so no PC with Android Studio is required for basic development.

## Development Workflow

### 1. Editing Files

All project files are located in `/data/user/0/ai.antigem/files/home/projects/ayzal/`:

- **Build configuration**: `build.gradle.kts` (root), module-specific `build.gradle.kts` files
- **Kotlin source**: `*/src/main/kotlin/com/ayzal/...`
- **Android resources**: `*/src/main/res/`
- **Manifests**: `*/src/main/AndroidManifest.xml`

To edit a file:
1. Use a terminal editor (nano, vim, or ed) on the Android phone
2. Example: `nano build.gradle.kts` to modify build configuration
3. Edit the file, save with `Ctrl+O`, `Enter`, exit with `Ctrl+X`
4. Files are automatically tracked by Git

### 2. Committing Changes

All changes must be committed to Git for version control and cloud build triggering:

```bash
# Stage all changed files
git add -A

# Commit with descriptive message
git commit -m "Descriptive commit message explaining the change"

# View commit history
git log --oneline -5

# Push to GitHub (if remote is configured)
git push origin main
```

### 3. Running Cloud Builds

The cloud build pipeline is configured in `.github/workflows/cloud-build.yml`. To trigger a build:

```bash
# Push changes to GitHub
git push origin main

# Or manually trigger via GitHub web interface:
# 1. Go to the Actions tab in the GitHub repo
# 2. Select the "AYZAL Cloud Build Pipeline" workflow
# 3. Click "Run workflow" and select the branch
```

The cloud build will:
1. Set up JDK 17 and Android SDK
2. Cache Gradle dependencies
3. Build the Android Phone APK (`ayzal-app-debug.apk`)
4. Build the Android TV APK (`ayzal-tv-app-debug.apk`)
5. Upload both APKs as workflow artifacts

### 4. Downloading Generated APKs

After a successful build, download the APKs from:

1. **GitHub Actions page**: Go to the "AYZAL Cloud Build Pipeline" workflow run
2. **Artifacts section**: Click "Download" for `ayzal-phone-apk` or `ayzal-tv-apk`
3. **Direct path**: APKs are located at `ayzal/app/build/outputs/apk/debug/`

### 5. Installing and Testing APKs

#### Installing on Android Phone:
```bash
# Using adb (if phone is connected via USB/ADB)
adb install -r path/to/ayzal-debug.apk

# Using Termux (if phone is not rooted but has storage access):
# 1. Download the APK to /sdcard/Download/
# 2. Navigate to the directory: cd /sdcard/Download/
# 3. Install: pkg install -y ayzal-debug.apk

# Using ADB from the phone (if Termux has ADB privileges):
adb install -r ayzal-debug.apk
```

#### Installing on Android TV:
```bash
# Using adb with Android TV connected:
adb install -r path/to/ayzal-tv-debug.apk

# Or sideload via network:
# 1. Enable "USB debugging" on Android TV
# 2. Connect both devices to the same network
# 3. Use: adb connect <tv-ip-address>
# 4. Install: adb install -r ayzal-tv-debug.apk
```

### 6. Development Tips for Android Phone

#### File Management
- Use `$TMPDIR` for temporary files: `/data/user/0/ai.antigem/files/usr/tmp`
- Project home is at `$HOME/projects/ayzal`
- Phone storage is at `/sdcard`

#### Network Access
- The project requires internet access for provider connections
- Ensure WiFi is enabled on the phone
- Some provider add-ons may require specific network configurations

#### Debugging
- Log output appears in the terminal
- Use `echo "debug message"` to trace execution
- Check Gradle build logs in the GitHub Actions workflow

#### Updating the Project
```bash
# Pull latest changes
git pull origin main

# Run a new cloud build to test changes
git push origin main
```

### 6. Project Structure Overview

```
ayzal/
├── build.gradle.kts          # Root build configuration
├── settings.gradle.kts       # Module includes
├── gradle/                   # Gradle wrapper (will be created by builds)
├── app/                      # Main application module
├── core/                     # Core business logic and models
├── core-ui/                  # Jetpack Compose UI components
├── core-network/             # Network layer (Retrofit, OkHttp)
├── core-database/            # Room database and DataStore
├── provider-api/             # Provider interface definitions
├── provider-nuvio/           # Nuvio add-on adapter
├── provider-stremio/         # Stremio add-on adapter
├── provider-cloudstream/     # Cloudstream extension adapter
├── provider-manager/         # Unified provider management
├── feature-home/             # Netflix-style home screen
├── .github/workflows/        # Cloud build pipeline
└── README.md                 # Project documentation
```

### 7. Licensing and Compliance

This project uses clean-room implementations of the Nuvio, Stremio, and Cloudstream protocols.
- All upstream projects (NuvioMobile, stremio-origin/android-phone, recloudstream/cloudstream) are GPL-3.0 licensed
- AYZAL implements compatible adapters without copying protected code
- See `LICENSE` file for full licensing terms

### 8. Known Issues and Limitations

- Full provider compatibility requires upstream add-on/extension testing
- Cloudstream ".cs3" extension compatibility varies by extension
- Media playback depends on device codec support
- TMDB metadata integration requires API key configuration (optional)

### 9. Next Steps in Development

The project follows this phased approach (per AYZAL specification):

1. ✅ Phase 1: Upstream research (completed)
2. ✅ Phase 2: Project foundation (in progress)
3. Phase 3: Nuvio engine implementation
4. Phase 4: Stremio compatibility
5. Phase 5: Cloudstream runtime
6. Phase 6: Universal provider bridge
7. Phase 7: Unified media layer
8. Phase 8: Catalogue and search
9. Phase 9: Universal player (Media3 ExoPlayer)
10. Phase 10: AYZAL visual experience (Netflix-style UI)
11. Phase 11: Provider management
12. Phase 12: Performance optimization
13. Phase 13: Final delivery

Check the `CHANGES.md` file for what was completed in each session.