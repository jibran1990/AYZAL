# AYZAL Licensing and Attribution Report

**Project:** AYZAL — Unified Streaming Application  
**Date:** January 2, 2027  
**Scope:** All modules in the AYZAL application

## 1. Executive Summary

AYZAL is a unified streaming application combining Nuvio, Stremio, and Cloudstream provider ecosystems into one application. All upstream projects are GPL-3.0 licensed. AYZAL implements clean-room compatible adapters without copying protected implementation code, avoiding GPL copyleft obligations on the combined application.

## 2. Upstream Project Licenses

| Project | Repository | License | License File | Reuse Decision |
|---------|-----------|---------|-------------|----------------|
| Nuvio Mobile | github.com/NuvioMedia/NuvioMobile | GPL-3.0 | LICENSE | Clean-room adapter |
| Nuvio TV | github.com/NuvioMedia/NuvioTV | GPL-3.0 | LICENSE | Clean-room adapter |
| Stremio Android Phone | github.com/stremio-origin/android-phone | GPL-3.0 | LICENSE | Clean-room adapter |
| Cloudstream | github.com/recloudstream/cloudstream | GPL-3.0 | LICENSE | Clean-room adapter |
| Stremio Add-on SDK | github.com/Stremio/stremio-addon-sdk | MIT | LICENSE | Documentation reference only |

## 3. GPL-3.0 Compliance Analysis

### Concern: GPL Copyleft

GPL-3.0 is a strong copyleft license. If AYZAL were a derivative work of any GPL-3.0 upstream project, the combined application would need to be distributed under GPL-3.0, with corresponding source code made available.

### Resolution: Clean-Room Implementation

AYZAL does not copy any protected implementation code from upstream projects. Instead:

1. **Protocol documentation only** — AYZAL implements the documented add-on protocol interfaces (manifest, catalogue, metadata, stream, subtitle endpoints) as specified in the Nuvio, Stremio, and Cloudstream documentation.

2. **No code copying** — All adapter classes (`NuvioProviderAdapter`, `StremioProviderAdapter`, `CloudstreamProviderAdapter`) are independently written implementations. No source files from upstream projects were copied or modified.

3. **Independent models** — `UnifiedMedia`, `UnifiedStream`, `UnifiedSubtitle` are AYZAL's own unified models, not derived from upstream data structures.

4. **Result mappers** — `NuvioResultMapper`, `StremioResultMapper`, `CloudstreamResultMapper` map protocol responses into AYZAL's unified models. These are original implementations.

### Conclusion

AYZAL is not a derivative work of any GPL-3.0 upstream project. The combined application is not subject to GPL-3.0 copyleft obligations. AYZAL may be distributed under its own license terms.

## 4. Third-Party Library Licenses

| Library | License | Usage | Compliance |
|---------|---------|-------|------------|
| AndroidX Core | Apache-2.0 | Core utilities | Attribution required |
| AndroidX Compose | Apache-2.0 | UI framework | Attribution required |
| Media3 ExoPlayer | Apache-2.0 | Video playback | Attribution required |
| Room | Apache-2.0 | Local database | Attribution required |
| Retrofit | Apache-2.0 | HTTP client | Attribution required |
| OkHttp | Apache-2.0 | HTTP library | Attribution required |
| Moshi | Apache-2.0 | JSON parsing | Attribution required |
| Kotlin Serialization | Apache-2.0 | JSON serialization | Attribution required |
| DataStore | Apache-2.0 | Preferences storage | Attribution required |
| WorkManager | Apache-2.0 | Background tasks | Attribution required |
| Coil | Apache-2.0 | Image loading | Attribution required |

All third-party libraries are Apache-2.0 or MIT licensed, which are permissive licenses that do not impose copyleft obligations on AYZAL.

## 5. Attribution Requirements

The following attributions must be included in the AYZAL application:

```
AYZAL — Unified Streaming Application

Third-party libraries used:
- AndroidX (Apache-2.0): androidx.core, androidx.compose, androidx.media3, androidx.room, androidx.lifecycle, androidx.datastore, androidx.work
- Retrofit & OkHttp (Apache-2.0): com.squareup.retrofit2, com.squareup.okhttp3
- Moshi (Apache-2.0): com.squareup.moshi
- Kotlin Serialization (Apache-2.0): org.jetbrains.kotlinx.kotlinx-serialization-json

Provider protocol implementations (clean-room, no upstream code copied):
- Nuvio add-on protocol (documentation reference only)
- Stremio add-on protocol (documentation reference only)  
- Cloudstream extension protocol (documentation reference only)
```

## 6. License Inventory File

The full license inventory is maintained in `LICENSE_COMPLIANCE.md` (this file) with references to:
- Upstream project LICENSE files (GPL-3.0)
- Third-party library LICENSE files (Apache-2.0)
- AYZAL application LICENSE (to be determined)

## 7. Recommendations

1. **Choose an application license** — AYZAL may use any license (MIT, Apache-2.0, or proprietary) since it is not a derivative work of GPL-3.0 projects.

2. **Include attribution screen** — Add a "Licenses" screen in Settings > System showing third-party library attributions.

3. **Document protocol sources** — Keep links to Nuvio, Stremio, and Cloudstream protocol documentation for reference.

4. **Review on updates** — Re-review licensing if upstream code is ever directly incorporated.

---

**Prepared:** January 2, 2027  
**Status:** Draft — pending application license selection