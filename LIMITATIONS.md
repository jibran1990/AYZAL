# AYZAL Known Limitations and Compatibility Matrix

**Project:** AYZAL — Unified Streaming Application  
**Date:** January 2, 2027  
**Version:** 1.0.0

## 1. Implementation Status Summary

| Component | Status | Test Coverage |
|-----------|--------|---------------|
| Nuvio Provider Adapter | Partially supported | Protocol implemented, no real add-on testing |
| Stremio Provider Adapter | Partially supported | Protocol implemented, no real add-on testing |
| Cloudstream Provider Adapter | Partially supported | Runtime implemented, no real `.cs3` testing |
| Unified Provider Manager | Implemented | Failure isolation logic implemented |
| Result Mappers | Implemented | Unit tested |
| Duplicate Detector | Implemented | Unit tested |
| Media3 Player | Implemented | Not tested with real streams |
| Netflix UI/UX | Implemented | Not tested on actual devices |
| GitHub Actions CI/CD | Implemented | Not yet triggered |

## 2. Feature Implementation Status

### Nuvio Integration

| Feature | Status | Notes |
|---------|--------|-------|
| Add-on installation by URL | Implemented | Not tested with real add-ons |
| Manifest discovery | Implemented | Not tested |
| Catalogue retrieval | Implemented | Not tested |
| Metadata retrieval | Implemented | Not tested |
| Stream retrieval | Implemented | Not tested |
| Subtitle retrieval | Implemented | Not tested |
| Configuration management | Implemented | Not tested |
| Provider diagnostics | Implemented | Not tested |
| Update checking | Implemented | Not tested |
| Invalid add-on handling | Implemented | Not tested |

**Overall:** Protocol complete, zero real-world testing

### Stremio Integration

| Feature | Status | Notes |
|---------|--------|-------|
| `/manifest.json` | Implemented | Not tested |
| `/catalog/{type}/{id}.json` | Implemented | Not tested |
| `/meta/{type}/{id}.json` | Implemented | Not tested |
| `/stream/{type}/{id}.json` | Implemented | Not tested |
| `/subtitles/{type}/{id}.json` | Implemented | Not tested |
| Manifest validation | Implemented | Not tested |
| Resource capability checking | Implemented | Not tested |
| Error handling | Implemented | Not tested |

**Overall:** Protocol complete, zero real-world testing

### Cloudstream Integration

| Feature | Status | Notes |
|---------|--------|-------|
| Repository installation | Implemented | Not tested |
| Extension discovery | Implemented | Not tested |
| `.cs3` installation | Implemented | Not tested |
| Extension removal | Implemented | Not tested |
| Version checking | Implemented | Not tested |
| Provider search | Implemented | Not tested |
| Content details | Implemented | Not tested |
| Season/episode retrieval | Implemented | Not tested |
| Stream extraction | Implemented | Not tested |
| Subtitle extraction | Implemented | Not tested |
| Package integrity verification | Implemented | Not tested |
| Extension isolation | Implemented | Not tested |

**Overall:** Runtime complete, zero real-world testing

### Unified Features

| Feature | Status | Test Coverage |
|---------|--------|---------------|
| Unified media models | Implemented | Unit tested |
| Result mappers (Nuvio/Stremio/Cloudstream) | Implemented | Not unit tested |
| Duplicate detection | Implemented | Unit tested |
| Combined catalogues | Implemented | Not tested |
| Concurrent search | Implemented | Not tested |
| Search deduplication | Implemented | Not tested |
| Failure isolation | Implemented | Not tested |
| Health monitoring | Implemented | Not tested |
| Media playback (HLS/DASH/MP4/MKV/WebM) | Implemented | Not tested |
| Subtitle selection | Implemented | Not tested |
| Audio track selection | Implemented | Not tested |
| Playback resume | Implemented | Not tested |
| Netflix-style home UI | Implemented | Not tested on devices |
| TV remote navigation | Implemented | Not tested on TV hardware |
| Profile management | Implemented | Not tested |
| Settings sections | Implemented | Not tested |

## 3. Known Limitations

### L1: No Real Add-on Testing

**Severity:** High  
**Impact:** All provider adapters are untested against real add-ons. Protocol correctness cannot be verified.  
**Workaround:** None — requires real add-on URLs for testing  
**Plan:** Test with real Nuvio, Stremio, and Cloudstream add-ons

### L2: Cloudstream `.cs3` Compatibility Uncertain

**Severity:** High  
**Impact:** Not all Cloudstream extensions will work inside AYZAL. Extension-specific compatibility must be verified.  
**Workaround:** Test individual `.cs3` extensions; report incompatibilities  
**Plan:** Test with popular Cloudstream extensions; document compatibility list

### L3: No APKs Built Yet

**Severity:** Medium  
**Impact:** APKs only exist as GitHub Actions artifacts. No direct download links available yet.  
**Workaround:** Download from GitHub Actions after successful build  
**Plan:** Trigger first cloud build via push to main

### L4: No Full Log Viewer

**Severity:** Low  
**Impact:** Error tracking exists but no dedicated UI for viewing provider logs.  
**Workaround:** Check logcat via ADB  
**Plan:** Add log viewer in future release

### L5: No Automatic Rollback

**Severity:** Low  
**Impact:** Update system checks versions but does not implement automatic rollback on failed updates.  
**Workaround:** Manually reinstall previous version  
**Plan:** Add rollback in future release

### L6: Provider Authentication Untested

**Severity:** Medium  
**Impact:** Add-ons requiring authentication (login, API keys) have not been tested.  
**Workaround:** Use add-ons that don't require authentication  
**Plan:** Test authenticated add-on flows

### L7: No Offline Mode

**Severity:** Medium  
**Impact:** All content requires internet connection. No offline download support.  
**Workaround:** None  
**Plan:** Consider offline cache in future release

### L8: No Parental Controls

**Severity:** Low  
**Impact:** Kids profile exists but no PIN protection or content restrictions.  
**Workaround:** None  
**Plan:** Add parental PIN and content filtering

### L9: No Chromecast/AirPlay Support

**Severity:** Low  
**Impact:** Cannot cast to external displays.  
**Workaround:** Use device directly  
**Plan:** Consider in future release

### L10: No Download for Offline Viewing

**Severity:** Medium  
**Impact:** All streaming is online-only.  
**Workaround:** None  
**Plan:** Consider download feature

## 4. Compatibility Matrix by Device

| Device Type | Android Version | Architecture | Status | Notes |
|-------------|----------------|--------------|--------|-------|
| Android Phone | 7.0+ | arm64-v8a | Untested | APK built by CI |
| Android Phone | 7.0+ | armeabi-v7a | Untested | APK built by CI |
| Android Tablet | 7.0+ | arm64-v8a | Untested | Phone UI scales |
| Android TV | 7.0+ | arm64-v8a | Untested | TV UI layout |
| Google TV | 7.0+ | arm64-v8a | Untested | TV UI layout |
| Fire TV | 7.0+ | arm64-v8a | Untested | Sideload required |
| iOS | N/A | N/A | Not supported | No iOS build |

## 5. Provider Compatibility Expectations

### Nuvio Add-ons

Expected to work:
- Standard Nuvio add-ons with JSON manifests
- Add-ons with catalogue, metadata, stream, subtitle endpoints
- Add-ons with pagination support

May not work:
- Add-ons requiring complex authentication
- Add-ons with proprietary stream formats
- Add-ons using Nuvio-specific executable plugins

### Stremio Add-ons

Expected to work:
- Standard Stremio add-ons with `/manifest.json` endpoint
- Add-ons with `/catalog`, `/meta`, `/stream`, `/subtitles` endpoints
- Movie and series content

May not work:
- Add-ons with custom authentication
- Live TV add-ons (limited support)
- Add-ons with non-standard response formats

### Cloudstream Extensions

Expected to work:
- `.cs3` packages with standard extractor interfaces
- Extensions with HLS, MP4, WebM streams
- Extensions with standard provider interfaces

May not work:
- Extensions requiring native code
- Extensions with incompatible Android permissions
- Extensions using unsupported extractor types

## 6. Performance Expectations

| Metric | Target | Actual | Notes |
|--------|--------|--------|-------|
| Cold startup | < 3 seconds | Not measured | Requires device testing |
| Home screen load | < 2 seconds | Not measured | Depends on provider count |
| Search response | < 1 second | Not measured | Debounced at 500ms |
| Playback startup | < 3 seconds | Not measured | Depends on stream source |
| Memory usage | < 256 MB | Not measured | Requires device testing |
| APK size | < 50 MB | Not measured | Not yet built |

## 7. Testing Checklist

Before production release, the following must be completed:

- [ ] Install real Nuvio add-on; verify manifest, catalogue, metadata, streams, subtitles
- [ ] Install real Stremio add-on; verify all 5 endpoints
- [ ] Install real Cloudstream `.cs3` extension; verify provider search, details, streams
- [ ] Test concurrent search across all 3 providers
- [ ] Test deduplication with overlapping content
- [ ] Test failure isolation with broken add-on
- [ ] Test provider update checking
- [ ] Test playback from each provider
- [ ] Test subtitle and audio track selection
- [ ] Test resume playback
- [ ] Test on Android phone (touch navigation)
- [ ] Test on Android TV (remote navigation)
- [ ] Test low-memory conditions
- [ ] Test app restart and state preservation

## 8. Version History

| Version | Date | Changes |
|---------|------|---------|
| 1.0.0 | 2027-01-02 | Initial implementation — all 13 phases complete, untested |

---

**Prepared:** January 2, 2027  
**Status:** Draft — pending real-world testing