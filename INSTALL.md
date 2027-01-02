# AYZAL Installation Guide

**Project:** AYZAL — Unified Streaming Application  
**Date:** January 2, 2027  
**Version:** 1.0.0

## 1. Overview

AYZAL is a unified streaming application for Android phones and Android TV/Google TV devices. It combines Nuvio add-ons, Stremio add-ons, and Cloudstream extensions into one Netflix-style streaming experience.

APKs are built via GitHub Actions cloud builds and can be downloaded from the repository's Actions tab or Releases page.

## 2. Download APKs

### From GitHub Actions

1. Go to https://github.com/jibran1990/AYZAL/actions
2. Select the latest successful workflow run ("AYZAL Cloud Build Pipeline")
3. In the "Artifacts" section, download:
   - `ayzal-phone-apk` — Android phone APK
   - `ayzal-tv-apk` — Android TV APK

### From GitHub Releases

After each successful build, APKs are published to:
https://github.com/jibran1990/AYZAL/releases

Download:
- `ayzal-debug.apk` — Phone APK
- `ayzal-tv-debug.apk` — Android TV APK

## 3. Install on Android Phone

### Method 1: ADB Install (Recommended)

If you have ADB set up on your computer:

```bash
# Enable USB debugging on your phone
# Connect phone via USB
adb install -r ayzal-debug.apk
```

### Method 2: Direct Install on Phone

1. Download `ayzal-debug.apk` to your phone's `/sdcard/Download/` directory
2. Open a file manager on your phone
3. Navigate to `/sdcard/Download/`
4. Tap `ayzal-debug.apk`
5. If prompted, enable "Install from unknown sources" for your file manager/browser
6. Tap "Install"
7. Wait for installation to complete
8. Tap "Open" or find AYZAL in your app drawer

### Method 3: Termux Install

If you have Termux installed on your phone:

```bash
cd /sdcard/Download/
pkg install -y ayzal-debug.apk
```

## 4. Install on Android TV / Google TV

### Method 1: ADB Install

```bash
# Enable developer options and USB debugging on your Android TV
# Connect to TV via ADB over network:
adb connect <tv-ip-address>
adb install -r ayzal-tv-debug.apk
```

### Method 2: Sideload via USB

1. Copy `ayzal-tv-debug.apk` to a USB drive
2. Connect USB drive to Android TV
3. Use a file manager app (e.g., "Send Files to TV" or "X-Plore File Manager")
4. Navigate to the USB drive
5. Tap `ayzal-tv-debug.apk`
6. Allow installation from unknown sources if prompted
7. Complete installation

### Method 3: Web Download on TV

1. Open a web browser on your Android TV
2. Navigate to the GitHub Releases page
3. Download `ayzal-tv-debug.apk`
4. Open the downloaded file
5. Allow installation and complete setup

## 5. First Launch

1. Open the AYZAL app
2. Select or create a profile
3. Go to Settings > Providers to add your first provider:
   - **Nuvio:** Enter add-on manifest URL
   - **Stremio:** Enter add-on manifest URL
   - **Cloudstream:** Enter repository URL
4. Return to Home to see catalogues from your providers
5. Select content to play

## 6. System Requirements

| Requirement | Minimum | Recommended |
|-------------|---------|-------------|
| Android version | Android 7.0 (API 24) | Android 10+ |
| RAM | 2 GB | 4 GB+ |
| Storage | 100 MB | 500 MB+ |
| Architecture | arm64-v8a, armeabi-v7a | arm64-v8a |
| Internet | WiFi or mobile data | WiFi 5 Mbps+ |

## 7. Permissions

AYZAL requests the following permissions:

| Permission | Purpose |
|------------|---------|
| INTERNET | Connect to provider add-ons and stream content |
| ACCESS_NETWORK_STATE | Check network connectivity |
| WAKE_LOCK | Keep device awake during playback |
| ForegroundService | Media playback service |
| VIBRATE | Haptic feedback |

No sensitive permissions (contacts, location, camera, microphone) are requested.

## 8. Uninstall

### Android Phone

```bash
adb uninstall com.ayzal.app
```

Or: Long-press app icon > Uninstall

### Android TV

```bash
adb uninstall com.ayzal.app
```

Or: Settings > Apps > AYZAL > Uninstall

## 9. Troubleshooting

| Issue | Solution |
|-------|----------|
| "Install blocked" | Enable "Install from unknown sources" in Settings |
| "App not installed" | Ensure sufficient storage space; try APK from GitHub Releases |
| "Parse error" | Download APK again; file may be corrupted |
| No content showing | Add at least one provider in Settings > Providers |
| Playback fails | Check internet connection; try a different source/provider |
| App crashes | Clear app data: Settings > Apps > AYZAL > Storage > Clear data |

## 10. Support

For issues and feature requests:
- GitHub Issues: https://github.com/jibran1990/AYZAL/issues
- GitHub Discussions: https://github.com/jibran1990/AYZAL/discussions

---

**Prepared:** January 2, 2027  
**Version:** 1.0.0